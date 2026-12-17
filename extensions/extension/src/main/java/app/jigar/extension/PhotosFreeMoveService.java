package app.jigar.extension;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.util.List;

/**
 * Keeps Move to free storage running on any phone, the way Photos keeps its own Free up space and downloads running:
 * a foreground service of type dataSync with a notification, for as long as a move has work. If Android or the
 * phone's maker stops it anyway, a persisted job (Restart) starts the work again within about 15 minutes, after a
 * reboot too. Progress is in PhotosFreeMove's file, so nothing restarts from zero.
 *
 * The one step Android allows only from a screen - moving the old phone file to the phone's Trash - turns the
 * notification into "tap to finish", which opens the progress page.
 */
public final class PhotosFreeMoveService extends Service {
    static final String CHANNEL = "jigar_free_move";
    static final int NOTIFICATION = 0x4C0F;
    static final int JOB = 0x4C0F;
    /** Extra for the Jigar screen: open the Move to free progress page. */
    public static final String OPEN_PAGE = "jigar.photos.page";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;

    /** Starts the service; allowed while Photos is on screen (a Jigar page calls it). */
    public static void start(Context context) {
        Context app = context.getApplicationContext();
        try {
            if (!PhotosFreeMove.hasWork(app)) return;
            app.startForegroundService(new Intent(app, PhotosFreeMoveService.class));
        } catch (Throwable error) {
            // Not allowed from the background on Android 12+: the Restart job carries on instead.
            JigarLog.note("photos free move service: " + error);
        }
        schedule(app);
    }

    /** The safety net: a persisted job every ~15 minutes while there is work. */
    static void schedule(Context context) {
        try {
            JobScheduler jobs = context.getSystemService(JobScheduler.class);
            if (jobs == null || jobs.getPendingJob(JOB) != null) return;
            jobs.schedule(new JobInfo.Builder(JOB, new ComponentName(context, Restart.class))
                    .setPeriodic(15 * 60_000L)
                    .setPersisted(true)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .build());
        } catch (Throwable error) {
            JigarLog.note("photos free move job: " + error);
        }
    }

    static void cancel(Context context) {
        try {
            JobScheduler jobs = context.getSystemService(JobScheduler.class);
            if (jobs != null) jobs.cancel(JOB);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification first = notification(this);
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION, first, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(NOTIFICATION, first);
            }
        } catch (Throwable error) {
            JigarLog.note("photos free move service: could not go foreground: " + error);
            stopSelf();
            return START_NOT_STICKY;
        }
        PhotosFreeMove.start(this);
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 5_000L);
        return START_STICKY;
    }

    private void tick() {
        if (!PhotosFreeMove.hasWork(this)) {
            JigarLog.debug("photos free move service: nothing left, stopping");
            cancel(this);
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return;
        }
        PhotosFreeMove.start(this);
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) manager.notify(NOTIFICATION, notification(this));
        handler.postDelayed(tick, 5_000L);
    }

    /** Android 15+: dataSync services get about 6 hours a day; stop cleanly, the job continues later. */
    @Override
    public void onTimeout(int startId, int fgsType) {
        JigarLog.note("photos free move service: Android's daily limit reached; continuing later");
        handler.removeCallbacks(tick);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /** Posts/updates the persistent live progress notification directly (works even under root mount). */
    public static void updateNotification(Context context, boolean ongoing) {
        try {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager == null) return;
            manager.notify(NOTIFICATION, buildNotification(context, ongoing));
        } catch (Throwable ignored) {
        }
    }

    public static void clearNotification(Context context) {
        try {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) manager.cancel(NOTIFICATION);
        } catch (Throwable ignored) {
        }
    }

    static Notification notification(Context context) {
        return buildNotification(context, true);
    }

    private static Notification buildNotification(Context context, boolean ongoing) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null && manager.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Move to free storage",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Shown while Jigar moves photos to free storage");
            manager.createNotificationChannel(channel);
        }
        List<PhotosFreeMove.Job> jobs = PhotosFreeMove.snapshot(context);
        int total = 0, done = 0, ready = 0, failed = 0, inFlight = 0;
        long freedBytes = 0L;
        PhotosFreeMove.Job current = null;
        for (PhotosFreeMove.Job j : jobs) {
            if (j.state == PhotosFreeMove.FAILED) {
                failed++;
                continue;
            }
            total++;
            if (!PhotosFreeMove.open(j)) {
                done++;
                freedBytes += j.chargedBytes;
            } else if (j.state == PhotosFreeMove.DONE) {
                ready++;
            } else if (j.state > PhotosFreeMove.QUEUED) {
                inFlight++;
                if (current == null) current = j;
            } else if (current == null) {
                current = j;
            }
        }
        long avail = PhotosFreeMove.availableStorageBytes();
        String freeStr = avail >= 0 ? PhotosLibrary.size(avail) + " free" : "";
        String halted = PhotosFreeMove.halted(context);

        String title;
        String text;
        boolean showProgress = ongoing && total > 0 && done < total && halted.isEmpty();

        if (!halted.isEmpty()) {
            title = "Move to free storage stopped";
            text = halted;
        } else if (!ongoing && ready == 0) {
            title = done > 0 ? "Moved " + done + (done == 1 ? " item" : " items") + " to free storage"
                    : "Move to free storage finished";
            text = (freedBytes > 0 ? PhotosLibrary.size(freedBytes) + " freed" : "No items moved")
                    + (failed > 0 ? " \u00b7 " + failed + " skipped" : "")
                    + (freeStr.isEmpty() ? "" : " \u00b7 " + freeStr);
        } else if (ready > 0 && inFlight == 0) {
            title = ready + (ready == 1 ? " photo" : " photos") + " ready \u2014 tap to finish";
            text = "Open Photos to move old phone files to Trash"
                    + (freeStr.isEmpty() ? "" : " \u00b7 " + freeStr);
        } else {
            int remaining = Math.max(0, total - done);
            title = "Moving to free storage (" + done + "/" + total + ")";
            String stepInfo = current != null
                    ? PhotosFreeMove.step(current) + (current.name != null ? ": " + current.name : "")
                    : remaining + " remaining";
            text = stepInfo + (inFlight > 1 ? " (+" + (inFlight - 1) + " active)" : "")
                    + (freeStr.isEmpty() ? "" : " \u00b7 " + freeStr);
        }

        // Under root mount MenuActivity is not in PackageManager; fall back to Photos' launcher intent.
        Intent open = new Intent(context, MenuActivity.class).putExtra(OPEN_PAGE, "free")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (context.getPackageManager().resolveActivity(open, 0) == null) {
            Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
            if (launch != null) open = launch;
        }
        PendingIntent tap = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = new Notification.Builder(context, CHANNEL)
                .setSmallIcon(ongoing ? android.R.drawable.stat_sys_upload : android.R.drawable.stat_sys_upload_done)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setOngoing(ongoing && halted.isEmpty())
                .setOnlyAlertOnce(true)
                .setAutoCancel(!ongoing)
                .setContentIntent(tap);
        if (showProgress) {
            builder.setProgress(Math.max(total, 1), done, inFlight == 0 && done == 0);
        }
        return builder.build();
    }

    /** Persisted periodic job: starts the work again after Android or the maker stopped it, or after a reboot. */
    public static final class Restart extends JobService {
        @Override
        public boolean onStartJob(JobParameters params) {
            if (!PhotosFreeMove.hasWork(this)) {
                cancel(this);
                return false;
            }
            PhotosFreeMove.start(this);
            // Jobs may start a foreground service while running (Android allows it from a job).
            try {
                startForegroundService(new Intent(this, PhotosFreeMoveService.class));
            } catch (Throwable error) {
                JigarLog.note("photos free move job: " + error);
            }
            // Keep the job alive while the worker runs, at most Android's job window.
            new Thread(() -> {
                long until = System.currentTimeMillis() + 9 * 60_000L;
                while (PhotosFreeMove.running() && System.currentTimeMillis() < until) {
                    try {
                        Thread.sleep(5_000L);
                    } catch (InterruptedException e) {
                        break;
                    }
                }
                jobFinished(params, false);
            }, "jigar-photos-free-move-job").start();
            return true;
        }

        @Override
        public boolean onStopJob(JobParameters params) {
            return false;
        }
    }
}
