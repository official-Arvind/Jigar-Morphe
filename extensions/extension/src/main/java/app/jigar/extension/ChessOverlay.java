package app.jigar.extension;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import app.linkedin.extension.SettingsActivity;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;

/**
 * Native Chess.com-styled live Stockfish HUD and Jigar Morphe Settings row injector.
 * Zero overlay permissions (attaches directly to Activity DecorView) and zero OCR (hooks ChessBoardView directly).
 */
public final class ChessOverlay {
    private static final String TAG_ROOT = "jigar_chess_hud_root";
    private static final String TAG_SETTINGS_ROW = "jigar_chess_settings_row";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final int[] PV_CLASSIC = {0xFF81B64C, 0xFF5DA9E9, 0xFFF2B84B, 0xFFA78BFA, 0xFFE07A5F};
    private static final int[] PV_OBSIDIAN = {0xFF00E5C4, 0xFF38BDF8, 0xFFFBBF24, 0xFFA78BFA, 0xFFFB7185};
    private static final int THREAT_COLOR = 0xFFE85D5D;

    private static final class Palette {
        final int bg;
        final int card;
        final int chip;
        final int stroke;
        final int accent;
        final int accentText;
        final int text;
        final int sub;
        final int danger;
        final int[] pv;

        Palette(int bg, int card, int chip, int stroke, int accent, int accentText, int text, int sub, int danger, int[] pv) {
            this.bg = bg;
            this.card = card;
            this.chip = chip;
            this.stroke = stroke;
            this.accent = accent;
            this.accentText = accentText;
            this.text = text;
            this.sub = sub;
            this.danger = danger;
            this.pv = pv;
        }
    }

    private static Palette palette(Context c) {
        String t = ChessPrefs.theme(c);
        if ("amoled".equals(t)) {
            return new Palette(0xFF000000, 0xFF101010, 0xFF1C1C1C, 0xFF2C2C2C, 0xFF22C55E, 0xFF05200E,
                    0xFFF5F5F5, 0xFF9CA3AF, 0xFFEF4444, PV_CLASSIC);
        } else if ("obsidian".equals(t)) {
            return new Palette(0xFF0F1419, 0xFF182028, 0xFF222D38, 0xFF304050, 0xFF00E5C4, 0xFF05221E,
                    0xFFF1F5F9, 0xFF94A3B8, 0xFFFF5C72, PV_OBSIDIAN);
        } else if ("midnight".equals(t)) {
            return new Palette(0xFF0D111C, 0xFF161E31, 0xFF212C45, 0xFF33415C, 0xFF38BDF8, 0xFF071B2A,
                    0xFFF1F5F9, 0xFF93A4BE, 0xFFFB7185, PV_OBSIDIAN);
        }
        // Default: Exact Chess.com dark warm charcoal & signature green
        return new Palette(0xFF262421, 0xFF312E2B, 0xFF3D3935, 0xFF4A4641, 0xFF81B64C, 0xFF14210A,
                0xFFF4F2EF, 0xFFABA8A4, 0xFFE85D5D, PV_CLASSIC);
    }

    private static WeakReference<Activity> currentActivity = new WeakReference<>(null);
    private static WeakReference<View> currentBoardView = new WeakReference<>(null);
    private static ChessUciEngine engine;
    private static String lastFen = "";
    private static boolean boardFlipped = false;
    private static boolean paused = false;
    private static ChessUciEngine.AnalysisSnapshot lastSnapshot;
    private static String lastStatus = "Ready";

    private static FrameLayout overlayRoot;
    private static ArrowView arrowView;
    private static EvalBarView evalBarView;
    private static HudCardView hudCard;
    private static ViewTreeObserver.OnGlobalLayoutListener layoutListener;

    private ChessOverlay() {}

    // -------------------------------------------------------------------------
    // Hooks invoked by Morphe patches
    // -------------------------------------------------------------------------

    public static void ensureWarm(final Activity activity) {
        if (activity == null) return;
        ensureEngine(activity);
    }

    public static void attachActivity(final Activity activity) {
        if (activity == null) return;
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    currentActivity = new WeakReference<>(activity);
                    applyScreenAwake(activity);
                    ensureEngine(activity);
                    installViewsIfNeeded(activity);
                    refreshVisibility();
                    if (!lastFen.isEmpty() && !paused && ChessPrefs.enabled(activity)) {
                        engine.analyze(lastFen);
                    }
                } catch (Throwable error) {
                    JigarLog.note("chess hud: attach failed: " + error);
                }
            }
        });
    }

    public static void detachActivity(final Activity activity) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    if (currentActivity.get() == activity) {
                        if (engine != null) engine.stop();
                        removeLayoutListener();
                        overlayRoot = null;
                        arrowView = null;
                        evalBarView = null;
                        hudCard = null;
                    }
                } catch (Throwable ignored) {}
            }
        });
    }

    /** Injects a native Chess.com-styled "Jigar Morphe" banner card into SettingsFragment. */
    public static void injectSettingsRow(final View fragmentRoot) {
        if (!(fragmentRoot instanceof ViewGroup)) return;
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    if (fragmentRoot.findViewWithTag(TAG_SETTINGS_ROW) != null) return;
                    final Context c = fragmentRoot.getContext();
                    Palette pal = palette(c);

                    LinearLayout card = new LinearLayout(c);
                    card.setTag(TAG_SETTINGS_ROW);
                    card.setOrientation(LinearLayout.HORIZONTAL);
                    card.setGravity(Gravity.CENTER_VERTICAL);
                    card.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
                    card.setBackground(roundBg(pal.card, pal.accent, dp(c, 12), dp(c, 1)));
                    card.setElevation(dp(c, 4));

                    // Badge icon
                    TextView icon = new TextView(c);
                    icon.setText("JM");
                    icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                    icon.setTypeface(Typeface.DEFAULT_BOLD);
                    icon.setTextColor(pal.accentText);
                    icon.setGravity(Gravity.CENTER);
                    icon.setBackground(roundBg(pal.accent, 0, dp(c, 10), 0));
                    LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(c, 38), dp(c, 38));
                    ilp.rightMargin = dp(c, 12);
                    card.addView(icon, ilp);

                    LinearLayout textCol = new LinearLayout(c);
                    textCol.setOrientation(LinearLayout.VERTICAL);
                    TextView title = new TextView(c);
                    title.setText("Jigar Morphe");
                    title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                    title.setTypeface(Typeface.DEFAULT_BOLD);
                    title.setTextColor(pal.text);
                    textCol.addView(title);

                    TextView desc = new TextView(c);
                    desc.setText("Stockfish HUD, themes, privacy & live controls");
                    desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                    desc.setTextColor(pal.sub);
                    textCol.addView(desc);
                    card.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    TextView chev = new TextView(c);
                    chev.setText("›");
                    chev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
                    chev.setTextColor(pal.accent);
                    card.addView(chev);

                    card.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Activity host = activityOf(c);
                            if (host == null) return;
                            try {
                                host.startActivity(new Intent(host, MenuActivity.class));
                            } catch (android.content.ActivityNotFoundException e) {
                                SettingsActivity.showAsDialog(host);
                            } catch (Throwable err) {
                                JigarLog.note("chess: could not open Jigar menu: " + err);
                            }
                        }
                    });

                    ViewGroup target = findBestContainer((ViewGroup) fragmentRoot);
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    clp.setMargins(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 6));
                    if (target instanceof LinearLayout) {
                        target.addView(card, 0, clp);
                    } else if (target instanceof FrameLayout) {
                        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        flp.gravity = Gravity.TOP;
                        flp.setMargins(dp(c, 12), dp(c, 10), dp(c, 12), 0);
                        target.addView(card, flp);
                    } else {
                        ((ViewGroup) fragmentRoot).addView(card, clp);
                    }
                } catch (Throwable error) {
                    JigarLog.note("chess: settings row failed: " + error);
                }
            }
        });
    }

    private static ViewGroup findBestContainer(ViewGroup root) {
        if (root instanceof LinearLayout && ((LinearLayout) root).getOrientation() == LinearLayout.VERTICAL) {
            return root;
        }
        for (int i = 0; i < root.getChildCount(); i++) {
            View child = root.getChildAt(i);
            if (child instanceof ScrollView && ((ScrollView) child).getChildCount() > 0) {
                View inner = ((ScrollView) child).getChildAt(0);
                if (inner instanceof ViewGroup) return (ViewGroup) inner;
            }
        }
        return root;
    }

    public static void onBoardPositionV2(final View boardView, final Object positionObj) {
        if (boardView == null || positionObj == null) return;
        final String fen = extractFen(positionObj);
        if (fen == null || fen.isEmpty()) return;
        dispatchPosition(boardView, fen);
    }

    public static void onBoardPositionV1(final View boardView, final Object wrapperObj) {
        if (boardView == null || wrapperObj == null) return;
        try {
            Object pos = null;
            try {
                Field f = wrapperObj.getClass().getDeclaredField("a");
                f.setAccessible(true);
                pos = f.get(wrapperObj);
            } catch (Throwable ignored) {}
            if (pos == null) pos = wrapperObj;
            final String fen = extractFen(pos);
            if (fen == null || fen.isEmpty()) return;
            dispatchPosition(boardView, fen);
        } catch (Throwable ignored) {}
    }

    public static void onBoardFlipped(final View boardView, final boolean flipped) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                boardFlipped = flipped;
                if (arrowView != null) arrowView.invalidate();
                if (evalBarView != null) evalBarView.invalidate();
            }
        });
    }

    public static String lastFen() { return lastFen; }

    public static void copyCurrentFen(Context c) {
        if (lastFen == null || lastFen.isEmpty()) {
            Toast.makeText(c, "No active board position yet", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Chess FEN", lastFen));
            Toast.makeText(c, "FEN copied to clipboard", Toast.LENGTH_SHORT).show();
        }
    }

    private static String extractFen(Object pos) {
        try {
            Method m = pos.getClass().getMethod("p");
            Object res = m.invoke(pos);
            if (res instanceof String && ((String) res).contains("/")) return (String) res;
        } catch (Throwable ignored) {}
        return null;
    }

    private static void dispatchPosition(final View boardView, final String fen) {
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    currentBoardView = new WeakReference<>(boardView);
                    Activity act = activityOf(boardView.getContext());
                    if (act == null) act = currentActivity.get();
                    if (act == null || act.isFinishing()) return;

                    currentActivity = new WeakReference<>(act);
                    applyScreenAwake(act);
                    ensureEngine(act);
                    installViewsIfNeeded(act);
                    syncOverlayBounds();
                    refreshVisibility();

                    if (!fen.equals(lastFen)) {
                        lastFen = fen;
                        lastSnapshot = null;
                        if (arrowView != null) arrowView.invalidate();
                        if (hudCard != null) hudCard.updateFromSnapshot(null, "Analyzing…");
                        if (!paused && ChessPrefs.enabled(act)) {
                            if (ChessPrefs.onlyMyTurn(act)) {
                                boolean whiteTurn = ChessBoardModel.isWhiteToMove(fen);
                                boolean myWhite = !effectiveFlipped(act);
                                if (whiteTurn != myWhite) {
                                    engine.stop();
                                    if (hudCard != null) hudCard.updateFromSnapshot(null, "Opponent's turn");
                                    return;
                                }
                            }
                            engine.analyze(fen);
                        }
                    }
                } catch (Throwable error) {
                    JigarLog.note("chess hud: dispatch failed: " + error);
                }
            }
        });
    }

    private static void applyScreenAwake(Activity act) {
        if (act == null || act.getWindow() == null) return;
        if (ChessPrefs.keepScreenOn(act)) {
            act.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            act.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private static void ensureEngine(Context c) {
        if (engine != null) return;
        final Context app = c.getApplicationContext();
        engine = new ChessUciEngine(app, new ChessUciEngine.Listener() {
            @Override
            public void onAnalysis(final ChessUciEngine.AnalysisSnapshot snapshot) {
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        lastSnapshot = snapshot;
                        if (arrowView != null) arrowView.invalidate();
                        if (evalBarView != null) evalBarView.update(snapshot);
                        if (hudCard != null) hudCard.updateFromSnapshot(snapshot, lastStatus);
                    }
                });
            }

            @Override
            public void onStatus(final String status) {
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        lastStatus = status;
                        if (hudCard != null) hudCard.updateFromSnapshot(lastSnapshot, status);
                    }
                });
            }
        });
    }

    private static boolean effectiveFlipped(Context c) {
        return ChessPrefs.manualFlip(c) ? !boardFlipped : boardFlipped;
    }

    private static void installViewsIfNeeded(final Activity act) {
        View decor = act.getWindow() == null ? null : act.getWindow().getDecorView();
        if (!(decor instanceof FrameLayout)) return;
        FrameLayout decorFrame = (FrameLayout) decor;
        View existing = decorFrame.findViewWithTag(TAG_ROOT);
        if (existing instanceof FrameLayout) {
            overlayRoot = (FrameLayout) existing;
            return;
        }

        FrameLayout root = new FrameLayout(act);
        root.setTag(TAG_ROOT);
        root.setClipChildren(false);
        root.setClipToPadding(false);

        arrowView = new ArrowView(act);
        arrowView.setClickable(false);
        arrowView.setFocusable(false);
        root.addView(arrowView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        evalBarView = new EvalBarView(act);
        evalBarView.setClickable(false);
        root.addView(evalBarView, new FrameLayout.LayoutParams(dp(act, 9), 0));

        hudCard = new HudCardView(act);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int sx = ChessPrefs.hudX(act);
        int sy = ChessPrefs.hudY(act);
        hlp.leftMargin = sx >= 0 ? sx : dp(act, 14);
        hlp.topMargin = sy >= 0 ? sy : dp(act, 98);
        root.addView(hudCard, hlp);

        decorFrame.addView(root, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlayRoot = root;

        removeLayoutListener();
        layoutListener = new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                syncOverlayBounds();
            }
        };
        decorFrame.getViewTreeObserver().addOnGlobalLayoutListener(layoutListener);
        syncOverlayBounds();
    }

    private static void removeLayoutListener() {
        Activity act = currentActivity.get();
        if (act != null && layoutListener != null && act.getWindow() != null) {
            try {
                act.getWindow().getDecorView().getViewTreeObserver().removeOnGlobalLayoutListener(layoutListener);
            } catch (Throwable ignored) {}
        }
        layoutListener = null;
    }

    private static void syncOverlayBounds() {
        View board = currentBoardView.get();
        if (board == null || overlayRoot == null) return;
        int[] bloc = new int[2];
        int[] rloc = new int[2];
        board.getLocationInWindow(bloc);
        overlayRoot.getLocationInWindow(rloc);
        int bx = bloc[0] - rloc[0];
        int by = bloc[1] - rloc[1];
        int bw = board.getWidth();
        int bh = board.getHeight();
        if (bw > 0 && bh > 0) {
            arrowView.setBoardRect(bx, by, bw, bh);
            FrameLayout.LayoutParams elp = (FrameLayout.LayoutParams) evalBarView.getLayoutParams();
            elp.leftMargin = Math.max(0, bx);
            elp.topMargin = by;
            elp.width = dp(overlayRoot.getContext(), 9);
            elp.height = bh;
            evalBarView.setLayoutParams(elp);
        }
    }

    public static void refreshVisibility() {
        Activity act = currentActivity.get();
        if (act == null || overlayRoot == null) return;
        applyScreenAwake(act);
        boolean on = ChessPrefs.enabled(act);
        overlayRoot.setVisibility(on ? View.VISIBLE : View.GONE);
        if (arrowView != null) arrowView.setVisibility(on && ChessPrefs.showArrows(act) ? View.VISIBLE : View.GONE);
        if (evalBarView != null) evalBarView.setVisibility(on && ChessPrefs.showEvalBar(act) ? View.VISIBLE : View.GONE);
        if (hudCard != null) {
            hudCard.setVisibility(on && ChessPrefs.showHud(act) ? View.VISIBLE : View.GONE);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) hudCard.getLayoutParams();
            if (ChessPrefs.hudX(act) < 0 && ChessPrefs.hudY(act) < 0) {
                lp.leftMargin = dp(act, 14);
                lp.topMargin = dp(act, 98);
                hudCard.setLayoutParams(lp);
            }
            hudCard.applyTheme();
            hudCard.updateFromSnapshot(lastSnapshot, lastStatus);
        }
    }

    public static void triggerReanalyze() {
        Activity act = currentActivity.get();
        if (act == null) return;
        ensureEngine(act);
        refreshVisibility();
        if (!paused && !lastFen.isEmpty() && ChessPrefs.enabled(act)) {
            engine.analyze(lastFen);
        }
    }

    public static void reconnectEngine() {
        if (engine != null) engine.resetConnection();
        triggerReanalyze();
    }

    public static String statusSummary(Context c) {
        if (engine == null) return ChessPrefs.enabled(c) ? "Idle · waiting for board" : "HUD disabled";
        return engine.engineName() + " · " + engine.backendTag();
    }

    // -------------------------------------------------------------------------
    // Arrow Canvas
    // -------------------------------------------------------------------------

    private static final class ArrowView extends View {
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shaftPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint headPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint threatPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sqPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint badgeBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint badgeStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint badgeText = new Paint(Paint.ANTI_ALIAS_FLAG);

        private float bx, by, bw, bh;

        ArrowView(Context c) {
            super(c);
            glowPaint.setStyle(Paint.Style.STROKE);
            glowPaint.setStrokeCap(Paint.Cap.ROUND);
            shaftPaint.setStyle(Paint.Style.STROKE);
            shaftPaint.setStrokeCap(Paint.Cap.ROUND);
            threatPaint.setStyle(Paint.Style.STROKE);
            threatPaint.setStrokeCap(Paint.Cap.ROUND);
            threatPaint.setPathEffect(new DashPathEffect(new float[]{16f, 11f}, 0f));
            headPaint.setStyle(Paint.Style.FILL);
            sqPaint.setStyle(Paint.Style.FILL);
            badgeBg.setStyle(Paint.Style.FILL);
            badgeStroke.setStyle(Paint.Style.STROKE);
            badgeStroke.setStrokeWidth(2f);
            badgeText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            badgeText.setTextAlign(Paint.Align.CENTER);
        }

        void setBoardRect(float x, float y, float w, float h) {
            this.bx = x; this.by = y; this.bw = w; this.bh = h;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            Context c = getContext();
            if (!ChessPrefs.enabled(c) || !ChessPrefs.showArrows(c)) return;
            if (bw <= 10 || bh <= 10 || lastSnapshot == null || lastSnapshot.lines.isEmpty()) return;

            Palette pal = palette(c);
            boolean flipped = effectiveFlipped(c);
            float sqW = bw / 8f;
            float sqH = bh / 8f;
            int opacity = ChessPrefs.arrowOpacity(c);
            int alpha = Math.round((opacity / 100f) * 255f);
            float thickness = ChessPrefs.arrowThickness(c) * (sqW / 120f);
            boolean glow = "glow".equals(ChessPrefs.arrowStyle(c));

            List<ChessBuiltinEngine.Line> lines = lastSnapshot.lines;
            for (int i = lines.size() - 1; i >= 0; i--) {
                ChessBuiltinEngine.Line ln = lines.get(i);
                if (ln.uciMoves.isEmpty()) continue;
                String mv = ln.uciMoves.get(0);
                int fr = ChessBoardModel.parseSq(mv, 0);
                int to = ChessBoardModel.parseSq(mv, 2);
                if (fr < 0 || to < 0) continue;

                int baseColor = pal.pv[Math.min(i, pal.pv.length - 1)];
                int rankAlpha = i == 0 ? alpha : Math.max(65, (int) (alpha * (0.72f - i * 0.10f)));
                float x1 = sqCenterX(fr, flipped, sqW);
                float y1 = sqCenterY(fr, flipped, sqH);
                float x2 = sqCenterX(to, flipped, sqW);
                float y2 = sqCenterY(to, flipped, sqH);

                if (i == 0) {
                    sqPaint.setColor(withAlpha(baseColor, (int) (rankAlpha * 0.24f)));
                    canvas.drawRect(sqLeft(fr, flipped, sqW), sqTop(fr, flipped, sqH),
                            sqLeft(fr, flipped, sqW) + sqW, sqTop(fr, flipped, sqH) + sqH, sqPaint);
                    canvas.drawRect(sqLeft(to, flipped, sqW), sqTop(to, flipped, sqH),
                            sqLeft(to, flipped, sqW) + sqW, sqTop(to, flipped, sqH) + sqH, sqPaint);

                    if (ChessPrefs.showThreat(c) && ln.uciMoves.size() >= 2) {
                        String opp = ln.uciMoves.get(1);
                        int ofr = ChessBoardModel.parseSq(opp, 0);
                        int oto = ChessBoardModel.parseSq(opp, 2);
                        if (ofr >= 0 && oto >= 0) {
                            drawDashedArrow(canvas,
                                    sqCenterX(ofr, flipped, sqW), sqCenterY(ofr, flipped, sqH),
                                    sqCenterX(oto, flipped, sqW), sqCenterY(oto, flipped, sqH),
                                    withAlpha(THREAT_COLOR, Math.max(90, (int) (alpha * 0.74f))),
                                    Math.max(4f, thickness * 0.52f));
                        }
                    }
                }

                float w = i == 0 ? thickness : Math.max(5f, thickness * 0.66f);
                drawArrow(canvas, x1, y1, x2, y2, baseColor, rankAlpha, w, glow && i <= 1);

                if (i == 0 && ChessPrefs.showBadges(c)) {
                    String badge = formatScore(ln, ChessBoardModel.isWhiteToMove(lastSnapshot.fen));
                    badgeText.setTextSize(Math.max(18f, sqW * 0.19f));
                    badgeText.setColor(pal.accentText);
                    float tw = badgeText.measureText(badge) + sqW * 0.20f;
                    float th = sqW * 0.29f;
                    float cx = Math.min(bx + bw - tw / 2f - 4f, Math.max(bx + tw / 2f + 4f, x2));
                    float cy = Math.max(by + th / 2f + 4f, y2 - sqH * 0.36f);
                    RectF rf = new RectF(cx - tw / 2f, cy - th / 2f, cx + tw / 2f, cy + th / 2f);
                    badgeBg.setColor(withAlpha(baseColor, Math.min(255, alpha + 24)));
                    badgeStroke.setColor(withAlpha(pal.bg, 140));
                    canvas.drawRoundRect(rf, th / 2f, th / 2f, badgeBg);
                    canvas.drawRoundRect(rf, th / 2f, th / 2f, badgeStroke);
                    canvas.drawText(badge, cx, cy - (badgeText.descent() + badgeText.ascent()) / 2f, badgeText);
                }
            }
        }

        private void drawArrow(Canvas canvas, float x1, float y1, float x2, float y2, int color, int alpha, float width, boolean glow) {
            float dx = x2 - x1, dy = y2 - y1;
            float len = (float) Math.hypot(dx, dy);
            if (len < 8f) return;
            float ux = dx / len, uy = dy / len;
            float headLen = width * 2.3f;
            float ex = x2 - ux * (headLen * 0.62f);
            float ey = y2 - uy * (headLen * 0.62f);
            if (glow) {
                glowPaint.setColor(withAlpha(color, (int) (alpha * 0.28f)));
                glowPaint.setStrokeWidth(width * 2.0f);
                canvas.drawLine(x1, y1, ex, ey, glowPaint);
            }
            shaftPaint.setColor(withAlpha(color, alpha));
            shaftPaint.setStrokeWidth(width);
            canvas.drawLine(x1, y1, ex, ey, shaftPaint);
            float px = -uy * (headLen * 0.56f);
            float py = ux * (headLen * 0.56f);
            Path p = new Path();
            p.moveTo(x2, y2);
            p.lineTo(ex + px, ey + py);
            p.lineTo(ex - px, ey - py);
            p.close();
            headPaint.setColor(withAlpha(color, alpha));
            canvas.drawPath(p, headPaint);
        }

        private void drawDashedArrow(Canvas canvas, float x1, float y1, float x2, float y2, int color, float width) {
            float dx = x2 - x1, dy = y2 - y1;
            float len = (float) Math.hypot(dx, dy);
            if (len < 8f) return;
            float ux = dx / len, uy = dy / len;
            float headLen = width * 2.4f;
            float ex = x2 - ux * (headLen * 0.6f);
            float ey = y2 - uy * (headLen * 0.6f);
            threatPaint.setColor(color);
            threatPaint.setStrokeWidth(width);
            canvas.drawLine(x1, y1, ex, ey, threatPaint);
            float px = -uy * (headLen * 0.55f);
            float py = ux * (headLen * 0.55f);
            Path p = new Path();
            p.moveTo(x2, y2);
            p.lineTo(ex + px, ey + py);
            p.lineTo(ex - px, ey - py);
            p.close();
            headPaint.setColor(color);
            canvas.drawPath(p, headPaint);
        }

        private float sqLeft(int sq, boolean flipped, float sqW) { return bx + (flipped ? (7 - (sq & 7)) : (sq & 7)) * sqW; }
        private float sqTop(int sq, boolean flipped, float sqH) { return by + (flipped ? (sq >>> 3) : (7 - (sq >>> 3))) * sqH; }
        private float sqCenterX(int sq, boolean flipped, float sqW) { return sqLeft(sq, flipped, sqW) + sqW / 2f; }
        private float sqCenterY(int sq, boolean flipped, float sqH) { return sqTop(sq, flipped, sqH) + sqH / 2f; }
    }

    // -------------------------------------------------------------------------
    // Animated Vertical Eval Bar
    // -------------------------------------------------------------------------

    private static final class EvalBarView extends View {
        private final Paint darkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint whitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint midPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float targetFrac = 0.5f;
        private float currentFrac = 0.5f;

        EvalBarView(Context c) {
            super(c);
            darkPaint.setColor(0xEE262421);
            whitePaint.setColor(0xFFF4F2EF);
            midPaint.setColor(0xCC81B64C);
            midPaint.setStrokeWidth(2f);
        }

        void update(ChessUciEngine.AnalysisSnapshot snap) {
            if (snap == null || snap.lines.isEmpty()) return;
            ChessBuiltinEngine.Line best = snap.lines.get(0);
            boolean whiteSide = ChessBoardModel.isWhiteToMove(snap.fen);
            int whiteCp = whiteSide ? best.scoreCp : -best.scoreCp;
            if (best.isMate) targetFrac = whiteCp > 0 ? 0.98f : 0.02f;
            else targetFrac = Math.max(0.03f, Math.min(0.97f, (float) (1.0 / (1.0 + Math.exp(-whiteCp / 250.0)))));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            Palette pal = palette(getContext());
            midPaint.setColor(withAlpha(pal.accent, 210));
            currentFrac += (targetFrac - currentFrac) * 0.25f;
            boolean flipped = effectiveFlipped(getContext());
            float whiteH = h * currentFrac;
            canvas.drawRect(0, 0, w, h, darkPaint);
            if (flipped) canvas.drawRect(0, 0, w, whiteH, whitePaint);
            else canvas.drawRect(0, h - whiteH, w, h, whitePaint);
            canvas.drawLine(0, h / 2f, w, h / 2f, midPaint);
            if (Math.abs(targetFrac - currentFrac) > 0.005f) postInvalidateOnAnimation();
        }
    }

    // -------------------------------------------------------------------------
    // Native Chess.com-Matched Floating HUD Card
    // -------------------------------------------------------------------------

    private static final class HudCardView extends LinearLayout {
        private final TextView badgeView;
        private final TextView metaView;
        private final TextView bestMoveView;
        private final TextView evalPill;
        private final TextView pvView;
        private final View wdlWin, wdlDraw, wdlLoss;
        private final LinearLayout wdlRow;
        private final LinearLayout expandedBox;
        private final TextView pauseBtn, flipBtn, pvBtn, fenBtn, gearBtn, foldBtn;
        private float downX, downY;
        private int startL, startT;
        private boolean dragged;

        HudCardView(final Context c) {
            super(c);
            setOrientation(LinearLayout.VERTICAL);
            setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 8));
            setElevation(dp(c, 10));

            LinearLayout header = new LinearLayout(c);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);

            badgeView = new TextView(c);
            badgeView.setText("JIGAR");
            badgeView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            badgeView.setTypeface(Typeface.DEFAULT_BOLD);
            badgeView.setPadding(dp(c, 7), dp(c, 3), dp(c, 7), dp(c, 3));
            header.addView(badgeView);

            metaView = new TextView(c);
            metaView.setText("  Ready");
            metaView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            metaView.setSingleLine(true);
            header.addView(metaView);

            pauseBtn = chipBtn(c, "⏸");
            pauseBtn.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    paused = !paused;
                    pauseBtn.setText(paused ? "▶" : "⏸");
                    if (paused && engine != null) engine.stop();
                    else triggerReanalyze();
                }
            });
            header.addView(pauseBtn);

            flipBtn = chipBtn(c, "⇅");
            flipBtn.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    ChessPrefs.setManualFlip(c, !ChessPrefs.manualFlip(c));
                    if (arrowView != null) arrowView.invalidate();
                    if (evalBarView != null) evalBarView.invalidate();
                }
            });
            header.addView(flipBtn);

            pvBtn = chipBtn(c, ChessPrefs.multiPv(c) + "PV");
            pvBtn.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    int next = (ChessPrefs.multiPv(c) % 5) + 1;
                    ChessPrefs.setMultiPv(c, next);
                    pvBtn.setText(next + "PV");
                    triggerReanalyze();
                }
            });
            header.addView(pvBtn);

            fenBtn = chipBtn(c, "FEN");
            fenBtn.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { copyCurrentFen(c); }
            });
            header.addView(fenBtn);

            gearBtn = chipBtn(c, "⚙");
            gearBtn.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    Activity act = currentActivity.get();
                    if (act != null && !act.isFinishing()) showCustomizer(act);
                }
            });
            header.addView(gearBtn);

            foldBtn = chipBtn(c, ChessPrefs.hudCollapsed(c) ? "+" : "–");
            foldBtn.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    boolean col = !ChessPrefs.hudCollapsed(c);
                    ChessPrefs.setHudCollapsed(c, col);
                    expandedBox.setVisibility(col ? GONE : VISIBLE);
                    foldBtn.setText(col ? "+" : "–");
                }
            });
            header.addView(foldBtn);
            addView(header);

            expandedBox = new LinearLayout(c);
            expandedBox.setOrientation(LinearLayout.VERTICAL);
            expandedBox.setVisibility(ChessPrefs.hudCollapsed(c) ? GONE : VISIBLE);

            LinearLayout hero = new LinearLayout(c);
            hero.setOrientation(LinearLayout.HORIZONTAL);
            hero.setGravity(Gravity.CENTER_VERTICAL);
            hero.setPadding(0, dp(c, 5), 0, dp(c, 3));

            bestMoveView = new TextView(c);
            bestMoveView.setText("—");
            bestMoveView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
            bestMoveView.setTypeface(Typeface.DEFAULT_BOLD);
            hero.addView(bestMoveView);

            evalPill = new TextView(c);
            evalPill.setText("0.00");
            evalPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            evalPill.setTypeface(Typeface.DEFAULT_BOLD);
            evalPill.setPadding(dp(c, 8), dp(c, 3), dp(c, 8), dp(c, 3));
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.leftMargin = dp(c, 8);
            hero.addView(evalPill, elp);
            expandedBox.addView(hero);

            wdlRow = new LinearLayout(c);
            wdlRow.setOrientation(LinearLayout.HORIZONTAL);
            wdlWin = new View(c);
            wdlDraw = new View(c);
            wdlLoss = new View(c);
            wdlRow.addView(wdlWin, new LinearLayout.LayoutParams(0, dp(c, 4), 1f));
            wdlRow.addView(wdlDraw, new LinearLayout.LayoutParams(0, dp(c, 4), 1f));
            wdlRow.addView(wdlLoss, new LinearLayout.LayoutParams(0, dp(c, 4), 1f));
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 4));
            wlp.bottomMargin = dp(c, 4);
            expandedBox.addView(wdlRow, wlp);

            pvView = new TextView(c);
            pvView.setText("Waiting for board position…");
            pvView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            pvView.setSingleLine(true);
            pvView.setEllipsize(TextUtils.TruncateAt.END);
            pvView.setMaxWidth(dp(c, 280));
            expandedBox.addView(pvView);

            addView(expandedBox);
            applyTheme();
        }

        private TextView chipBtn(Context c, String label) {
            TextView tv = new TextView(c);
            tv.setText(label);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setPadding(dp(c, 6), dp(c, 3), dp(c, 6), dp(c, 3));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(c, 4);
            tv.setLayoutParams(lp);
            return tv;
        }

        void applyTheme() {
            Palette pal = palette(getContext());
            setBackground(roundBg(withAlpha(pal.bg, 238), pal.stroke, dp(getContext(), 14), dp(getContext(), 1)));
            badgeView.setBackground(roundBg(pal.accent, 0, dp(getContext(), 6), 0));
            badgeView.setTextColor(pal.accentText);
            metaView.setTextColor(pal.sub);
            bestMoveView.setTextColor(pal.text);
            pvView.setTextColor(pal.sub);
            evalPill.setBackground(roundBg(pal.chip, pal.stroke, dp(getContext(), 8), dp(getContext(), 1)));
            evalPill.setTextColor(pal.accent);
            wdlRow.setVisibility(ChessPrefs.showWdlBar(getContext()) ? VISIBLE : GONE);
            wdlWin.setBackgroundColor(pal.accent);
            wdlDraw.setBackgroundColor(0xFF7B7873);
            wdlLoss.setBackgroundColor(pal.danger);
            int chipBg = pal.chip;
            for (TextView b : new TextView[]{pauseBtn, flipBtn, pvBtn, fenBtn, gearBtn, foldBtn}) {
                b.setBackground(roundBg(chipBg, 0, dp(getContext(), 6), 0));
                b.setTextColor(pal.text);
            }
            pvBtn.setText(ChessPrefs.multiPv(getContext()) + "PV");
            pauseBtn.setText(paused ? "▶" : "⏸");
        }

        void updateFromSnapshot(ChessUciEngine.AnalysisSnapshot snap, String status) {
            Palette pal = palette(getContext());
            if (snap == null || snap.lines.isEmpty()) {
                metaView.setText("  " + (status == null ? "Idle" : status));
                bestMoveView.setText("—");
                evalPill.setText("0.00");
                pvView.setText(paused ? "Analysis paused" : "Scanning live board…");
                return;
            }
            badgeView.setText(snap.backendTag);
            String npsStr = snap.nps >= 1000 ? (snap.nps / 1000) + "k/s" : (snap.nps + "/s");
            metaView.setText("  d" + snap.depth + " · " + npsStr + (snap.finished ? " ✓" : "…"));

            ChessBuiltinEngine.Line best = snap.lines.get(0);
            boolean whiteSide = ChessBoardModel.isWhiteToMove(snap.fen);
            String bestUci = best.uciMoves.isEmpty() ? "" : best.uciMoves.get(0);
            ChessBoardModel model = ChessBoardModel.fromFen(snap.fen);
            bestMoveView.setText(model != null ? model.formatUciShort(bestUci) : bestUci);

            String sc = formatScore(best, whiteSide);
            evalPill.setText(sc);
            int whiteCp = whiteSide ? best.scoreCp : -best.scoreCp;
            int pillText = whiteCp >= 40 ? pal.accent : (whiteCp <= -40 ? pal.danger : pal.text);
            evalPill.setTextColor(pillText);

            // Smooth WDL proportion estimate from centipawns
            float winP = best.isMate ? (whiteCp > 0 ? 0.96f : 0.02f) : (float) (1.0 / (1.0 + Math.exp(-whiteCp / 230.0)));
            float lossP = best.isMate ? (whiteCp < 0 ? 0.96f : 0.02f) : (float) (1.0 / (1.0 + Math.exp(whiteCp / 230.0)));
            float drawP = Math.max(0.02f, 1f - Math.abs(winP - lossP));
            float sum = winP + drawP + lossP;
            ((LinearLayout.LayoutParams) wdlWin.getLayoutParams()).weight = Math.max(0.04f, winP / sum);
            ((LinearLayout.LayoutParams) wdlDraw.getLayoutParams()).weight = Math.max(0.04f, drawP / sum);
            ((LinearLayout.LayoutParams) wdlLoss.getLayoutParams()).weight = Math.max(0.04f, lossP / sum);
            wdlRow.requestLayout();

            StringBuilder sb = new StringBuilder();
            int limit = Math.min(6, best.uciMoves.size());
            for (int i = 0; i < limit; i++) {
                if (i > 0) sb.append(' ');
                sb.append(best.uciMoves.get(i));
            }
            if (snap.lines.size() > 1 && !snap.lines.get(1).uciMoves.isEmpty()) {
                sb.append("  ·  #2 ").append(snap.lines.get(1).uciMoves.get(0));
            }
            pvView.setText(sb.toString());
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) getLayoutParams();
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getRawX(); downY = ev.getRawY();
                    startL = lp.leftMargin; startT = lp.topMargin;
                    dragged = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int dx = (int) (ev.getRawX() - downX);
                    int dy = (int) (ev.getRawY() - downY);
                    if (Math.abs(dx) > 6 || Math.abs(dy) > 6) dragged = true;
                    if (dragged) {
                        lp.leftMargin = Math.max(0, startL + dx);
                        lp.topMargin = Math.max(0, startT + dy);
                        setLayoutParams(lp);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (dragged) ChessPrefs.setHudPos(getContext(), lp.leftMargin, lp.topMargin);
                    return true;
            }
            return super.onTouchEvent(ev);
        }
    }

    // -------------------------------------------------------------------------
    // Fully Polished Customizer Sheet Dialog
    // -------------------------------------------------------------------------

    public static void showCustomizer(final Activity act) {
        final Palette pal = palette(act);
        final AlertDialog[] holder = new AlertDialog[1];

        LinearLayout outer = new LinearLayout(act);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(roundBg(pal.bg, pal.stroke, dp(act, 20), dp(act, 1)));
        outer.setPadding(dp(act, 16), dp(act, 14), dp(act, 16), dp(act, 14));

        // Header
        LinearLayout header = new LinearLayout(act);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(act, 10));

        TextView badge = new TextView(act);
        badge.setText("JM");
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setTextColor(pal.accentText);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(roundBg(pal.accent, 0, dp(act, 8), 0));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(act, 32), dp(act, 32));
        blp.rightMargin = dp(act, 10);
        header.addView(badge, blp);

        LinearLayout titleCol = new LinearLayout(act);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(act);
        title.setText("Stockfish Studio");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(pal.text);
        titleCol.addView(title);
        TextView sub = new TextView(act);
        sub.setText(statusSummary(act));
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        sub.setTextColor(pal.sub);
        titleCol.addView(sub);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView closeBtn = new TextView(act);
        closeBtn.setText("✕");
        closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        closeBtn.setTextColor(pal.sub);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setBackground(roundBg(pal.chip, 0, dp(act, 16), 0));
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (holder[0] != null) holder[0].dismiss(); }
        });
        header.addView(closeBtn, new LinearLayout.LayoutParams(dp(act, 30), dp(act, 30)));
        outer.addView(header);

        ScrollView sv = new ScrollView(act);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(act);
        body.setOrientation(LinearLayout.VERTICAL);
        sv.addView(body);

        // Quick Presets Row
        HorizontalScrollView hsv = new HorizontalScrollView(act);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout presets = new LinearLayout(act);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        String[][] ps = {{"Bullet", "bullet"}, {"Rapid", "rapid"}, {"Beast", "beast"}, {"Human", "human"}};
        for (final String[] p : ps) {
            TextView chip = new TextView(act);
            chip.setText(p[0]);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            chip.setTextColor(pal.text);
            chip.setPadding(dp(act, 14), dp(act, 8), dp(act, 14), dp(act, 8));
            chip.setBackground(roundBg(pal.card, pal.stroke, dp(act, 18), dp(act, 1)));
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ChessPrefs.applyPreset(act, p[1]);
                    Toast.makeText(act, p[0] + " preset applied", Toast.LENGTH_SHORT).show();
                    triggerReanalyze();
                    if (holder[0] != null) holder[0].dismiss();
                    showCustomizer(act);
                }
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = dp(act, 8);
            presets.addView(chip, clp);
        }
        hsv.addView(presets);
        body.addView(hsv);

        // ENGINE CARD
        LinearLayout engCard = addCard(act, body, pal, "ENGINE");
        addChipSelector(act, engCard, pal, "Backend",
                new String[]{"auto", "native", "tcp", "builtin"},
                new String[]{"Auto", "Native", "TCP", "Built-in"},
                ChessPrefs.engineMode(act), new ValueCb() {
                    @Override public void onValue(String v) { ChessPrefs.setEngineMode(act, v); reconnectEngine(); }
                });
        addChipSelector(act, engCard, pal, "Search Mode",
                new String[]{"depth", "movetime", "infinite"},
                new String[]{"Depth", "Time", "Live"},
                ChessPrefs.searchMode(act), new ValueCb() {
                    @Override public void onValue(String v) { ChessPrefs.setSearchMode(act, v); triggerReanalyze(); }
                });
        addSlider(act, engCard, pal, "Depth", 1, 30, ChessPrefs.depth(act), "", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setDepth(act, v); triggerReanalyze(); }
        });
        addSlider(act, engCard, pal, "Move Time", 100, 8000, ChessPrefs.moveTimeMs(act), "ms", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setMoveTimeMs(act, v); triggerReanalyze(); }
        });
        addSlider(act, engCard, pal, "Threads", 1, 8, ChessPrefs.threads(act), "", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setThreads(act, v); triggerReanalyze(); }
        });
        addSlider(act, engCard, pal, "Hash", 16, 512, ChessPrefs.hashMb(act), " MB", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setHashMb(act, v); triggerReanalyze(); }
        });
        addSlider(act, engCard, pal, "MultiPV", 1, 5, ChessPrefs.multiPv(act), " lines", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setMultiPv(act, v); triggerReanalyze(); }
        });
        addSlider(act, engCard, pal, "Skill Level", 0, 20, ChessPrefs.skillLevel(act), "", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setSkillLevel(act, v); triggerReanalyze(); }
        });
        addSwitchRow(act, engCard, pal, "Limit Strength (Elo)", "Cap engine rating naturally", ChessPrefs.limitStrength(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setLimitStrength(act, v); triggerReanalyze(); }
        });
        addSlider(act, engCard, pal, "Target Elo", 1320, 3190, ChessPrefs.uciElo(act), "", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setUciElo(act, v); triggerReanalyze(); }
        });

        // VISUALS CARD
        LinearLayout visCard = addCard(act, body, pal, "VISUALS & BOARD");
        addChipSelector(act, visCard, pal, "Theme",
                new String[]{"classic", "obsidian", "amoled", "midnight"},
                new String[]{"Chess", "Obsidian", "AMOLED", "Night"},
                ChessPrefs.theme(act), new ValueCb() {
                    @Override public void onValue(String v) {
                        ChessPrefs.setTheme(act, v);
                        refreshVisibility();
                        if (holder[0] != null) holder[0].dismiss();
                        showCustomizer(act);
                    }
                });
        addChipSelector(act, visCard, pal, "Arrow Style",
                new String[]{"glow", "clean", "classic"},
                new String[]{"Glow", "Clean", "Classic"},
                ChessPrefs.arrowStyle(act), new ValueCb() {
                    @Override public void onValue(String v) { ChessPrefs.setArrowStyle(act, v); refreshVisibility(); }
                });
        addSlider(act, visCard, pal, "Arrow Opacity", 20, 100, ChessPrefs.arrowOpacity(act), "%", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setArrowOpacity(act, v); refreshVisibility(); }
        });
        addSlider(act, visCard, pal, "Arrow Width", 6, 24, ChessPrefs.arrowThickness(act), "px", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setArrowThickness(act, v); refreshVisibility(); }
        });
        addSwitchRow(act, visCard, pal, "MultiPV Arrows", "Show ranked candidate move arrows", ChessPrefs.showArrows(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setShowArrows(act, v); refreshVisibility(); }
        });
        addSwitchRow(act, visCard, pal, "Opponent Threat Arrow", "Dashed crimson reply indicator", ChessPrefs.showThreat(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setShowThreat(act, v); refreshVisibility(); }
        });
        addSwitchRow(act, visCard, pal, "Vertical Eval Bar", "Animated board-edge advantage bar", ChessPrefs.showEvalBar(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setShowEvalBar(act, v); refreshVisibility(); }
        });
        addSwitchRow(act, visCard, pal, "Win / Draw / Loss Strip", "Compact probability bar in HUD", ChessPrefs.showWdlBar(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setShowWdlBar(act, v); refreshVisibility(); }
        });
        addSwitchRow(act, visCard, pal, "Eval Badge on Tip", "Score chip on best move square", ChessPrefs.showBadges(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setShowBadges(act, v); refreshVisibility(); }
        });
        addSwitchRow(act, visCard, pal, "Only My Turn", "Pause when opponent is thinking", ChessPrefs.onlyMyTurn(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setOnlyMyTurn(act, v); triggerReanalyze(); }
        });
        addSwitchRow(act, visCard, pal, "Keep Screen Awake", "Prevent display timeout on board", ChessPrefs.keepScreenOn(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setKeepScreenOn(act, v); refreshVisibility(); }
        });
        addSwitchRow(act, visCard, pal, "Manual Board Flip", "Invert overlay orientation", ChessPrefs.manualFlip(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setManualFlip(act, v); refreshVisibility(); }
        });

        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        svLp.topMargin = dp(act, 6);
        outer.addView(sv, svLp);

        // Footer Action Bar
        LinearLayout footer = new LinearLayout(act);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setPadding(0, dp(act, 10), 0, 0);

        TextView reconBtn = footerBtn(act, "Reconnect", pal.chip, pal.text);
        reconBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { reconnectEngine(); Toast.makeText(act, "Reconnecting engine…", Toast.LENGTH_SHORT).show(); }
        });
        footer.addView(reconBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView menuBtn = footerBtn(act, "Jigar Menu", pal.chip, pal.text);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        mlp.leftMargin = dp(act, 8);
        menuBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                try { act.startActivity(new Intent(act, MenuActivity.class)); }
                catch (android.content.ActivityNotFoundException e) { SettingsActivity.showAsDialog(act); }
            }
        });
        footer.addView(menuBtn, mlp);

        TextView doneBtn = footerBtn(act, "Done", pal.accent, pal.accentText);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        dlp.leftMargin = dp(act, 8);
        doneBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (holder[0] != null) holder[0].dismiss(); }
        });
        footer.addView(doneBtn, dlp);
        outer.addView(footer);

        AlertDialog dialog = new AlertDialog.Builder(act).setView(outer).create();
        holder[0] = dialog;
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    private interface IntCb { void onValue(int v); }
    private interface BoolCb { void onValue(boolean v); }
    private interface ValueCb { void onValue(String v); }

    private static LinearLayout addCard(Context c, LinearLayout parent, Palette pal, String heading) {
        TextView tv = new TextView(c);
        tv.setText(heading);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setLetterSpacing(0.08f);
        tv.setTextColor(pal.accent);
        tv.setPadding(dp(c, 4), dp(c, 12), 0, dp(c, 5));
        parent.addView(tv);

        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 10));
        card.setBackground(roundBg(pal.card, pal.stroke, dp(c, 14), dp(c, 1)));
        parent.addView(card);
        return card;
    }

    private static void addChipSelector(final Context c, LinearLayout card, final Palette pal, String label,
                                        final String[] values, final String[] labels, String current, final ValueCb cb) {
        TextView tv = new TextView(c);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTextColor(pal.text);
        tv.setPadding(0, dp(c, 6), 0, dp(c, 4));
        card.addView(tv);

        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final TextView[] chips = new TextView[values.length];
        for (int i = 0; i < values.length; i++) {
            final int idx = i;
            final boolean active = values[i].equals(current);
            TextView ch = new TextView(c);
            ch.setText(labels[i]);
            ch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            ch.setTypeface(Typeface.DEFAULT_BOLD);
            ch.setGravity(Gravity.CENTER);
            ch.setPadding(dp(c, 6), dp(c, 7), dp(c, 6), dp(c, 7));
            ch.setBackground(roundBg(active ? pal.accent : pal.chip, 0, dp(c, 10), 0));
            ch.setTextColor(active ? pal.accentText : pal.sub);
            ch.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    for (int j = 0; j < chips.length; j++) {
                        boolean sel = j == idx;
                        chips[j].setBackground(roundBg(sel ? pal.accent : pal.chip, 0, dp(c, 10), 0));
                        chips[j].setTextColor(sel ? pal.accentText : pal.sub);
                    }
                    cb.onValue(values[idx]);
                }
            });
            chips[i] = ch;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(c, 5);
            row.addView(ch, lp);
        }
        card.addView(row);
    }

    private static void addSwitchRow(Context c, LinearLayout card, Palette pal, String title, String sub,
                                     boolean initial, final BoolCb cb) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 7), 0, dp(c, 7));

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(c);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setTextColor(pal.text);
        col.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = new TextView(c);
            s.setText(sub);
            s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            s.setTextColor(pal.sub);
            col.addView(s);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(c);
        sw.setChecked(initial);
        if (sw.getThumbDrawable() != null) sw.getThumbDrawable().setColorFilter(pal.accent, PorterDuff.Mode.SRC_IN);
        if (sw.getTrackDrawable() != null) sw.getTrackDrawable().setColorFilter(withAlpha(pal.accent, 110), PorterDuff.Mode.SRC_IN);
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) { cb.onValue(isChecked); }
        });
        row.addView(sw);
        card.addView(row);
    }

    private static void addSlider(Context c, LinearLayout card, Palette pal, String label, final int min, int max,
                                  int current, final String unit, final IntCb cb) {
        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(0, dp(c, 8), 0, dp(c, 2));

        TextView lbl = new TextView(c);
        lbl.setText(label);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        lbl.setTextColor(pal.text);
        top.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView val = new TextView(c);
        val.setText(current + unit);
        val.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        val.setTypeface(Typeface.DEFAULT_BOLD);
        val.setTextColor(pal.accent);
        val.setPadding(dp(c, 8), dp(c, 2), dp(c, 8), dp(c, 2));
        val.setBackground(roundBg(pal.chip, 0, dp(c, 8), 0));
        top.addView(val);
        card.addView(top);

        SeekBar sb = new SeekBar(c);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, current - min));
        if (sb.getProgressDrawable() != null) sb.getProgressDrawable().setColorFilter(pal.accent, PorterDuff.Mode.SRC_IN);
        if (sb.getThumb() != null) sb.getThumb().setColorFilter(pal.accent, PorterDuff.Mode.SRC_IN);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int v = min + progress;
                val.setText(v + unit);
                if (fromUser) cb.onValue(v);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        card.addView(sb);
    }

    private static TextView footerBtn(Context c, String label, int bg, int fg) {
        TextView tv = new TextView(c);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(fg);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(c, 8), dp(c, 10), dp(c, 8), dp(c, 10));
        tv.setBackground(roundBg(bg, 0, dp(c, 12), 0));
        return tv;
    }

    private static GradientDrawable roundBg(int color, int strokeColor, int radiusPx, int strokePx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0 && strokeColor != 0) gd.setStroke(strokePx, strokeColor);
        return gd;
    }

    private static String formatScore(ChessBuiltinEngine.Line line, boolean whiteToMove) {
        if (line.isMate) {
            int m = whiteToMove ? line.mateIn : -line.mateIn;
            return (m >= 0 ? "M" : "-M") + Math.abs(m);
        }
        return String.format(Locale.US, "%+.2f", (whiteToMove ? line.scoreCp : -line.scoreCp) / 100f);
    }

    private static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    private static Activity activityOf(Context c) {
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity) return (Activity) c;
            c = ((ContextWrapper) c).getBaseContext();
        }
        return null;
    }
}
