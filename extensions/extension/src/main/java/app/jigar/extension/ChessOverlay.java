package app.jigar.extension;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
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
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Live, zero-permission Stockfish HUD attached directly to Chess.com's Activity DecorView.
 * Receives exact FEN strings from hooked ChessBoardView.setPosition() calls — zero OCR, zero lag.
 */
public final class ChessOverlay {
    private static final String TAG_ROOT = "jigar_chess_hud_root";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final int[] PV_COLORS = {
        0xFF00F5D4, // #1 best — cyan
        0xFF38BDF8, // #2 — electric blue
        0xFFFBBF24, // #3 — amber
        0xFFA78BFA, // #4 — violet
        0xFFFB7185, // #5 — rose
    };
    private static final int THREAT_COLOR = 0xFFFF4D6D;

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
    // Hooks called from patched com.chess bytecode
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
                    Activity cur = currentActivity.get();
                    if (cur == activity) {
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

    /** Hook for com.chess.chessboard.v2.ChessBoardView.setPosition(variants.e) */
    public static void onBoardPositionV2(final View boardView, final Object positionObj) {
        if (boardView == null || positionObj == null) return;
        final String fen = extractFen(positionObj);
        if (fen == null || fen.isEmpty()) return;
        dispatchPosition(boardView, fen);
    }

    /** Hook for com.chess.chessboard.view.ChessBoardView.setPosition(vm.movesinput.z) */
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

    /** Hook for setBoardFlipped(boolean) / setFlipBoard(boolean) */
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

    private static String extractFen(Object pos) {
        try {
            Method m = pos.getClass().getMethod("p");
            Object res = m.invoke(pos);
            if (res instanceof String && ((String) res).contains("/")) {
                return (String) res;
            }
        } catch (Throwable ignored) {}
        try {
            String s = pos.toString();
            if (s != null && s.contains("/")) {
                int idx = s.indexOf("fen=");
                if (idx >= 0) {
                    String tail = s.substring(idx + 4);
                    int end = tail.indexOf(',');
                    if (end < 0) end = tail.indexOf(')');
                    if (end > 0) return tail.substring(0, end).trim();
                }
            }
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
                    ensureEngine(act);
                    installViewsIfNeeded(act);
                    syncOverlayBounds();
                    refreshVisibility();

                    if (!fen.equals(lastFen)) {
                        lastFen = fen;
                        lastSnapshot = null;
                        if (arrowView != null) arrowView.invalidate();
                        if (hudCard != null) hudCard.updateFromSnapshot(null, "Analyzing...");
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
        root.addView(evalBarView, new FrameLayout.LayoutParams(dp(act, 10), 0));

        hudCard = new HudCardView(act);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int sx = ChessPrefs.hudX(act);
        int sy = ChessPrefs.hudY(act);
        hlp.leftMargin = sx >= 0 ? sx : dp(act, 12);
        hlp.topMargin = sy >= 0 ? sy : dp(act, 96);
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
        boolean on = ChessPrefs.enabled(act);
        overlayRoot.setVisibility(on ? View.VISIBLE : View.GONE);
        if (arrowView != null) arrowView.setVisibility(on && ChessPrefs.showArrows(act) ? View.VISIBLE : View.GONE);
        if (evalBarView != null) evalBarView.setVisibility(on && ChessPrefs.showEvalBar(act) ? View.VISIBLE : View.GONE);
        if (hudCard != null) {
            hudCard.setVisibility(on && ChessPrefs.showHud(act) ? View.VISIBLE : View.GONE);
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
        if (engine == null) return ChessPrefs.enabled(c) ? "Idle (waiting for board)" : "Disabled";
        return engine.engineName() + " [" + engine.backendTag() + "]";
    }

    // -------------------------------------------------------------------------
    // Arrow Canvas (Non-touchable, MultiPV glow, threat arrow, eval badges)
    // -------------------------------------------------------------------------

    private static final class ArrowView extends View {
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shaftPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint headPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint threatPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sqPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint badgeBg = new Paint(Paint.ANTI_ALIAS_FLAG);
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
            threatPaint.setPathEffect(new DashPathEffect(new float[]{18f, 12f}, 0f));
            headPaint.setStyle(Paint.Style.FILL);
            sqPaint.setStyle(Paint.Style.FILL);
            badgeBg.setStyle(Paint.Style.FILL);
            badgeText.setColor(0xFF0A0F14);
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

            boolean flipped = effectiveFlipped(c);
            float sqW = bw / 8f;
            float sqH = bh / 8f;
            int opacity = ChessPrefs.arrowOpacity(c);
            int alpha = Math.round((opacity / 100f) * 255f);
            float thickness = ChessPrefs.arrowThickness(c) * (sqW / 120f);
            String style = ChessPrefs.arrowStyle(c);
            boolean glow = "glow".equals(style);

            List<ChessBuiltinEngine.Line> lines = lastSnapshot.lines;
            // Draw lower-ranked PVs first so #1 sits cleanly on top
            for (int i = lines.size() - 1; i >= 0; i--) {
                ChessBuiltinEngine.Line ln = lines.get(i);
                if (ln.uciMoves.isEmpty()) continue;
                String mv = ln.uciMoves.get(0);
                int fr = ChessBoardModel.parseSq(mv, 0);
                int to = ChessBoardModel.parseSq(mv, 2);
                if (fr < 0 || to < 0) continue;

                int baseColor = PV_COLORS[Math.min(i, PV_COLORS.length - 1)];
                int rankAlpha = i == 0 ? alpha : Math.max(60, (int) (alpha * (0.72f - i * 0.10f)));
                float x1 = sqCenterX(fr, flipped, sqW);
                float y1 = sqCenterY(fr, flipped, sqH);
                float x2 = sqCenterX(to, flipped, sqW);
                float y2 = sqCenterY(to, flipped, sqH);

                if (i == 0) {
                    sqPaint.setColor(withAlpha(baseColor, (int) (rankAlpha * 0.22f)));
                    canvas.drawRect(sqLeft(fr, flipped, sqW), sqTop(fr, flipped, sqH),
                            sqLeft(fr, flipped, sqW) + sqW, sqTop(fr, flipped, sqH) + sqH, sqPaint);
                    canvas.drawRect(sqLeft(to, flipped, sqW), sqTop(to, flipped, sqH),
                            sqLeft(to, flipped, sqW) + sqW, sqTop(to, flipped, sqH) + sqH, sqPaint);

                    // Draw opponent threat reply arrow (2nd move in best PV)
                    if (ChessPrefs.showThreat(c) && ln.uciMoves.size() >= 2) {
                        String opp = ln.uciMoves.get(1);
                        int ofr = ChessBoardModel.parseSq(opp, 0);
                        int oto = ChessBoardModel.parseSq(opp, 2);
                        if (ofr >= 0 && oto >= 0) {
                            drawDashedArrow(canvas,
                                    sqCenterX(ofr, flipped, sqW), sqCenterY(ofr, flipped, sqH),
                                    sqCenterX(oto, flipped, sqW), sqCenterY(oto, flipped, sqH),
                                    withAlpha(THREAT_COLOR, Math.max(80, (int) (alpha * 0.72f))),
                                    Math.max(4f, thickness * 0.55f));
                        }
                    }
                }

                float w = i == 0 ? thickness : Math.max(5f, thickness * 0.68f);
                drawArrow(canvas, x1, y1, x2, y2, baseColor, rankAlpha, w, glow && i <= 1);

                if (i == 0 && ChessPrefs.showBadges(c)) {
                    String badge = formatScore(ln, ChessBoardModel.isWhiteToMove(lastSnapshot.fen));
                    badgeText.setTextSize(Math.max(18f, sqW * 0.20f));
                    float tw = badgeText.measureText(badge) + sqW * 0.18f;
                    float th = sqW * 0.28f;
                    float cx = Math.min(bx + bw - tw / 2f - 4f, Math.max(bx + tw / 2f + 4f, x2));
                    float cy = Math.max(by + th / 2f + 4f, y2 - sqH * 0.36f);
                    RectF rf = new RectF(cx - tw / 2f, cy - th / 2f, cx + tw / 2f, cy + th / 2f);
                    badgeBg.setColor(withAlpha(baseColor, Math.min(255, alpha + 25)));
                    canvas.drawRoundRect(rf, th / 2f, th / 2f, badgeBg);
                    canvas.drawText(badge, cx, cy - (badgeText.descent() + badgeText.ascent()) / 2f, badgeText);
                }
            }
        }

        private void drawArrow(Canvas canvas, float x1, float y1, float x2, float y2, int color, int alpha, float width, boolean glow) {
            float dx = x2 - x1, dy = y2 - y1;
            float len = (float) Math.hypot(dx, dy);
            if (len < 8f) return;
            float ux = dx / len, uy = dy / len;
            float headLen = width * 2.35f;
            float ex = x2 - ux * (headLen * 0.62f);
            float ey = y2 - uy * (headLen * 0.62f);

            if (glow) {
                glowPaint.setColor(withAlpha(color, (int) (alpha * 0.28f)));
                glowPaint.setStrokeWidth(width * 2.1f);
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

        private float sqLeft(int sq, boolean flipped, float sqW) {
            int f = sq & 7;
            return bx + (flipped ? (7 - f) : f) * sqW;
        }
        private float sqTop(int sq, boolean flipped, float sqH) {
            int r = sq >>> 3;
            return by + (flipped ? r : (7 - r)) * sqH;
        }
        private float sqCenterX(int sq, boolean flipped, float sqW) { return sqLeft(sq, flipped, sqW) + sqW / 2f; }
        private float sqCenterY(int sq, boolean flipped, float sqH) { return sqTop(sq, flipped, sqH) + sqH / 2f; }
    }

    // -------------------------------------------------------------------------
    // Vertical Animated Eval Bar
    // -------------------------------------------------------------------------

    private static final class EvalBarView extends View {
        private final Paint darkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint whitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint midPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float targetFrac = 0.5f;
        private float currentFrac = 0.5f;

        EvalBarView(Context c) {
            super(c);
            darkPaint.setColor(0xD8141A21);
            whitePaint.setColor(0xF0F1F5F9);
            midPaint.setColor(0x9900F5D4);
            midPaint.setStrokeWidth(2f);
        }

        void update(ChessUciEngine.AnalysisSnapshot snap) {
            if (snap == null || snap.lines.isEmpty()) return;
            ChessBuiltinEngine.Line best = snap.lines.get(0);
            boolean whiteSide = ChessBoardModel.isWhiteToMove(snap.fen);
            int whiteCp = whiteSide ? best.scoreCp : -best.scoreCp;
            if (best.isMate) {
                targetFrac = whiteCp > 0 ? 0.98f : 0.02f;
            } else {
                // Smooth sigmoid mapping from centipawns to bar height
                targetFrac = (float) (1.0 / (1.0 + Math.exp(-whiteCp / 260.0)));
                targetFrac = Math.max(0.03f, Math.min(0.97f, targetFrac));
            }
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            currentFrac += (targetFrac - currentFrac) * 0.25f;
            boolean flipped = effectiveFlipped(getContext());
            float whiteH = h * currentFrac;
            canvas.drawRect(0, 0, w, h, darkPaint);
            if (flipped) {
                canvas.drawRect(0, 0, w, whiteH, whitePaint);
            } else {
                canvas.drawRect(0, h - whiteH, w, h, whitePaint);
            }
            canvas.drawLine(0, h / 2f, w, h / 2f, midPaint);
            if (Math.abs(targetFrac - currentFrac) > 0.005f) postInvalidateOnAnimation();
        }
    }

    // -------------------------------------------------------------------------
    // Sleek Draggable Glassmorphic Floating HUD Card
    // -------------------------------------------------------------------------

    private static final class HudCardView extends LinearLayout {
        private final TextView badgeView;
        private final TextView metaView;
        private final TextView bestMoveView;
        private final TextView evalView;
        private final TextView pvView;
        private final LinearLayout bodyRow;
        private final LinearLayout expandedBox;
        private final TextView pauseBtn;
        private final TextView pvBtn;
        private float downX, downY;
        private int startL, startT;
        private boolean dragged;

        HudCardView(final Context c) {
            super(c);
            setOrientation(VERTICAL);
            int pad = dp(c, 9);
            setPadding(pad, dp(c, 6), pad, dp(c, 6));
            setElevation(dp(c, 8));

            LinearLayout header = new LinearLayout(c);
            header.setOrientation(HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);

            badgeView = new TextView(c);
            badgeView.setText("JIGAR");
            badgeView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            badgeView.setTypeface(Typeface.DEFAULT_BOLD);
            badgeView.setTextColor(0xFF0A0F14);
            badgeView.setPadding(dp(c, 6), dp(c, 2), dp(c, 6), dp(c, 2));
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(0xFF00F5D4);
            pill.setCornerRadius(dp(c, 6));
            badgeView.setBackground(pill);
            header.addView(badgeView);

            metaView = new TextView(c);
            metaView.setText("  Ready");
            metaView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            metaView.setTextColor(0xFFB8C7D9);
            metaView.setSingleLine(true);
            header.addView(metaView);

            pauseBtn = iconBtn(c, paused ? "▶" : "⏸");
            pauseBtn.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    paused = !paused;
                    pauseBtn.setText(paused ? "▶" : "⏸");
                    if (paused && engine != null) engine.stop();
                    else triggerReanalyze();
                }
            });
            header.addView(pauseBtn);

            TextView flipBtn = iconBtn(c, "⇅");
            flipBtn.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    ChessPrefs.setManualFlip(c, !ChessPrefs.manualFlip(c));
                    if (arrowView != null) arrowView.invalidate();
                    if (evalBarView != null) evalBarView.invalidate();
                }
            });
            header.addView(flipBtn);

            pvBtn = iconBtn(c, ChessPrefs.multiPv(c) + "PV");
            pvBtn.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    int next = (ChessPrefs.multiPv(c) % 5) + 1;
                    ChessPrefs.setMultiPv(c, next);
                    pvBtn.setText(next + "PV");
                    triggerReanalyze();
                }
            });
            header.addView(pvBtn);

            TextView gearBtn = iconBtn(c, "⚙");
            gearBtn.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    Activity act = currentActivity.get();
                    if (act != null && !act.isFinishing()) showCustomizer(act);
                }
            });
            header.addView(gearBtn);

            final TextView foldBtn = iconBtn(c, ChessPrefs.hudCollapsed(c) ? "+" : "–");
            foldBtn.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean col = !ChessPrefs.hudCollapsed(c);
                    ChessPrefs.setHudCollapsed(c, col);
                    expandedBox.setVisibility(col ? GONE : VISIBLE);
                    foldBtn.setText(col ? "+" : "–");
                }
            });
            header.addView(foldBtn);
            addView(header);

            expandedBox = new LinearLayout(c);
            expandedBox.setOrientation(VERTICAL);
            expandedBox.setVisibility(ChessPrefs.hudCollapsed(c) ? GONE : VISIBLE);

            bodyRow = new LinearLayout(c);
            bodyRow.setOrientation(HORIZONTAL);
            bodyRow.setGravity(Gravity.CENTER_VERTICAL);
            bodyRow.setPadding(0, dp(c, 3), 0, dp(c, 1));

            bestMoveView = new TextView(c);
            bestMoveView.setText("—");
            bestMoveView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            bestMoveView.setTypeface(Typeface.DEFAULT_BOLD);
            bestMoveView.setTextColor(0xFFFFFFFF);
            bodyRow.addView(bestMoveView);

            evalView = new TextView(c);
            evalView.setText("  0.00");
            evalView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            evalView.setTypeface(Typeface.DEFAULT_BOLD);
            evalView.setTextColor(0xFF00F5D4);
            bodyRow.addView(evalView);
            expandedBox.addView(bodyRow);

            pvView = new TextView(c);
            pvView.setText("Waiting for board position...");
            pvView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            pvView.setTextColor(0xFF94A3B8);
            pvView.setSingleLine(true);
            pvView.setEllipsize(TextUtils.TruncateAt.END);
            pvView.setMaxWidth(dp(c, 260));
            expandedBox.addView(pvView);

            addView(expandedBox);
            applyTheme();
        }

        private TextView iconBtn(Context c, String label) {
            TextView tv = new TextView(c);
            tv.setText(label);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setTextColor(0xFFE2E8F0);
            tv.setPadding(dp(c, 7), dp(c, 2), dp(c, 4), dp(c, 2));
            return tv;
        }

        void applyTheme() {
            String t = ChessPrefs.theme(getContext());
            int bg = 0xE60B1016;
            int stroke = 0x5500F5D4;
            if ("emerald".equals(t)) {
                bg = 0xE6071A14;
                stroke = 0x6610B981;
            } else if ("midnight".equals(t)) {
                bg = 0xE60A0F24;
                stroke = 0x6638BDF8;
            }
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(bg);
            gd.setCornerRadius(dp(getContext(), 12));
            gd.setStroke(dp(getContext(), 1), stroke);
            setBackground(gd);
            pvBtn.setText(ChessPrefs.multiPv(getContext()) + "PV");
            pauseBtn.setText(paused ? "▶" : "⏸");
        }

        void updateFromSnapshot(ChessUciEngine.AnalysisSnapshot snap, String status) {
            if (snap == null || snap.lines.isEmpty()) {
                metaView.setText("  " + (status == null ? "Idle" : status));
                bestMoveView.setText("—");
                evalView.setText("");
                pvView.setText(paused ? "Analysis paused" : "Scanning live position...");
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
            evalView.setText("  " + sc);
            int whiteCp = whiteSide ? best.scoreCp : -best.scoreCp;
            evalView.setTextColor(whiteCp >= 50 ? 0xFF00F5D4 : (whiteCp <= -50 ? 0xFFFF6B6B : 0xFFE2E8F0));

            StringBuilder sb = new StringBuilder();
            int limit = Math.min(6, best.uciMoves.size());
            for (int i = 0; i < limit; i++) {
                if (i > 0) sb.append(' ');
                sb.append(best.uciMoves.get(i));
            }
            if (snap.lines.size() > 1) {
                sb.append("   |  #2 ").append(snap.lines.get(1).uciMoves.isEmpty() ? "" : snap.lines.get(1).uciMoves.get(0));
            }
            pvView.setText(sb.toString());
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) getLayoutParams();
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getRawX();
                    downY = ev.getRawY();
                    startL = lp.leftMargin;
                    startT = lp.topMargin;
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
                    if (dragged) {
                        ChessPrefs.setHudPos(getContext(), lp.leftMargin, lp.topMargin);
                    }
                    return true;
            }
            return super.onTouchEvent(ev);
        }
    }

    // -------------------------------------------------------------------------
    // Full Live In-Game Customizer Dialog
    // -------------------------------------------------------------------------

    public static void showCustomizer(final Activity act) {
        ScrollView sv = new ScrollView(act);
        LinearLayout root = new LinearLayout(act);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(act, 18), dp(act, 14), dp(act, 18), dp(act, 18));
        root.setBackgroundColor(0xFF0E141B);
        sv.addView(root);

        TextView title = new TextView(act);
        title.setText("Jigar Stockfish HUD");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(0xFF00F5D4);
        root.addView(title);

        TextView sub = new TextView(act);
        sub.setText(statusSummary(act));
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        sub.setTextColor(0xFF94A3B8);
        sub.setPadding(0, dp(act, 2), 0, dp(act, 10));
        root.addView(sub);

        // Quick Presets Row
        HorizontalScrollView hsv = new HorizontalScrollView(act);
        LinearLayout presets = new LinearLayout(act);
        presets.setOrientation(LinearLayout.HORIZONTAL);
        String[][] ps = {{"⚡ Bullet", "bullet"}, {"⏱ Rapid", "rapid"}, {"🔥 Beast", "beast"}, {"🧠 Human", "human"}};
        for (final String[] p : ps) {
            Button b = new Button(act);
            b.setText(p[0]);
            b.setAllCaps(false);
            b.setTextColor(0xFFFFFFFF);
            b.setBackgroundColor(0xFF1E293B);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ChessPrefs.applyPreset(act, p[1]);
                    Toast.makeText(act, "Preset: " + p[0], Toast.LENGTH_SHORT).show();
                    triggerReanalyze();
                }
            });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.rightMargin = dp(act, 8);
            presets.addView(b, blp);
        }
        hsv.addView(presets);
        root.addView(hsv);

        addSection(act, root, "Engine");
        addCycleRow(act, root, "Backend", new String[]{"auto", "native", "tcp", "builtin"},
                new String[]{"Auto", "Native SF", "TCP Bridge", "Built-in"},
                ChessPrefs.engineMode(act), new ValueCb() {
                    @Override public void onValue(String v) { ChessPrefs.setEngineMode(act, v); reconnectEngine(); }
                });
        addCycleRow(act, root, "Search Mode", new String[]{"depth", "movetime", "infinite"},
                new String[]{"Depth", "Move Time", "Infinite"},
                ChessPrefs.searchMode(act), new ValueCb() {
                    @Override public void onValue(String v) { ChessPrefs.setSearchMode(act, v); triggerReanalyze(); }
                });
        addSlider(act, root, "Depth", 1, 30, ChessPrefs.depth(act), "d", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setDepth(act, v); triggerReanalyze(); }
        });
        addSlider(act, root, "Move Time", 100, 8000, ChessPrefs.moveTimeMs(act), "ms", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setMoveTimeMs(act, v); triggerReanalyze(); }
        });
        addSlider(act, root, "Threads", 1, 8, ChessPrefs.threads(act), "", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setThreads(act, v); triggerReanalyze(); }
        });
        addSlider(act, root, "Hash Memory", 16, 512, ChessPrefs.hashMb(act), "MB", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setHashMb(act, v); triggerReanalyze(); }
        });
        addSlider(act, root, "MultiPV Lines", 1, 5, ChessPrefs.multiPv(act), " lines", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setMultiPv(act, v); triggerReanalyze(); }
        });
        addSlider(act, root, "Skill Level", 0, 20, ChessPrefs.skillLevel(act), "", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setSkillLevel(act, v); triggerReanalyze(); }
        });
        addSwitch(act, root, "Limit Strength (Elo)", ChessPrefs.limitStrength(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setLimitStrength(act, v); triggerReanalyze(); }
        });
        addSlider(act, root, "Target Elo", 1320, 3190, ChessPrefs.uciElo(act), "", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setUciElo(act, v); triggerReanalyze(); }
        });

        addSection(act, root, "Visuals & Board");
        addSwitch(act, root, "Show MultiPV Arrows", ChessPrefs.showArrows(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setShowArrows(act, v); refreshVisibility(); }
        });
        addSwitch(act, root, "Show Threat Arrow (opponent reply)", ChessPrefs.showThreat(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setShowThreat(act, v); refreshVisibility(); }
        });
        addSwitch(act, root, "Show Eval Bar", ChessPrefs.showEvalBar(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setShowEvalBar(act, v); refreshVisibility(); }
        });
        addSwitch(act, root, "Show Eval Badge on Best Move", ChessPrefs.showBadges(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setShowBadges(act, v); refreshVisibility(); }
        });
        addSwitch(act, root, "Only Analyze My Turn", ChessPrefs.onlyMyTurn(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setOnlyMyTurn(act, v); triggerReanalyze(); }
        });
        addSwitch(act, root, "Manual Board Flip", ChessPrefs.manualFlip(act), new BoolCb() {
            @Override public void onValue(boolean v) { ChessPrefs.setManualFlip(act, v); refreshVisibility(); }
        });
        addCycleRow(act, root, "Arrow Style", new String[]{"glow", "clean", "classic"},
                new String[]{"Glow", "Clean", "Classic"},
                ChessPrefs.arrowStyle(act), new ValueCb() {
                    @Override public void onValue(String v) { ChessPrefs.setArrowStyle(act, v); refreshVisibility(); }
                });
        addCycleRow(act, root, "HUD Theme", new String[]{"obsidian", "emerald", "midnight"},
                new String[]{"Obsidian", "Emerald", "Midnight"},
                ChessPrefs.theme(act), new ValueCb() {
                    @Override public void onValue(String v) { ChessPrefs.setTheme(act, v); refreshVisibility(); }
                });
        addSlider(act, root, "Arrow Opacity", 20, 100, ChessPrefs.arrowOpacity(act), "%", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setArrowOpacity(act, v); refreshVisibility(); }
        });
        addSlider(act, root, "Arrow Thickness", 6, 24, ChessPrefs.arrowThickness(act), "px", new IntCb() {
            @Override public void onValue(int v) { ChessPrefs.setArrowThickness(act, v); refreshVisibility(); }
        });

        AlertDialog.Builder b = new AlertDialog.Builder(act)
                .setView(sv)
                .setPositiveButton("Done", null)
                .setNeutralButton("Jigar Menu", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            act.startActivity(new Intent(act, MenuActivity.class));
                        } catch (Throwable ignored) {}
                    }
                })
                .setNegativeButton("Reconnect", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        reconnectEngine();
                    }
                });
        b.show();
    }

    private interface IntCb { void onValue(int v); }
    private interface BoolCb { void onValue(boolean v); }
    private interface ValueCb { void onValue(String v); }

    private static void addSection(Context c, LinearLayout root, String title) {
        TextView tv = new TextView(c);
        tv.setText(title.toUpperCase(Locale.US));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(0xFF38BDF8);
        tv.setPadding(0, dp(c, 14), 0, dp(c, 4));
        root.addView(tv);
    }

    private static void addSwitch(Context c, LinearLayout root, String label, boolean initial, final BoolCb cb) {
        Switch sw = new Switch(c);
        sw.setText(label);
        sw.setTextColor(0xFFE2E8F0);
        sw.setChecked(initial);
        sw.setPadding(0, dp(c, 6), 0, dp(c, 6));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                cb.onValue(isChecked);
            }
        });
        root.addView(sw);
    }

    private static void addSlider(Context c, LinearLayout root, final String label, final int min, int max,
                                  int current, final String unit, final IntCb cb) {
        final TextView tv = new TextView(c);
        tv.setText(label + ": " + current + unit);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTextColor(0xFFE2E8F0);
        tv.setPadding(0, dp(c, 6), 0, 0);
        root.addView(tv);

        SeekBar sb = new SeekBar(c);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, current - min));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int v = min + progress;
                tv.setText(label + ": " + v + unit);
                if (fromUser) cb.onValue(v);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        root.addView(sb);
    }

    private static void addCycleRow(Context c, LinearLayout root, final String label,
                                    final String[] values, final String[] labels, String current, final ValueCb cb) {
        int idx = 0;
        for (int i = 0; i < values.length; i++) if (values[i].equals(current)) idx = i;
        final int[] cur = {idx};
        final Button btn = new Button(c);
        btn.setAllCaps(false);
        btn.setText(label + ": " + labels[idx]);
        btn.setTextColor(0xFFFFFFFF);
        btn.setBackgroundColor(0xFF1E293B);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cur[0] = (cur[0] + 1) % values.length;
                btn.setText(label + ": " + labels[cur[0]]);
                cb.onValue(values[cur[0]]);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 4);
        lp.bottomMargin = dp(c, 2);
        root.addView(btn, lp);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static String formatScore(ChessBuiltinEngine.Line line, boolean whiteToMove) {
        if (line.isMate) {
            int m = whiteToMove ? line.mateIn : -line.mateIn;
            return (m >= 0 ? "M" : "-M") + Math.abs(m);
        }
        float pawns = (whiteToMove ? line.scoreCp : -line.scoreCp) / 100f;
        return String.format(Locale.US, "%+.2f", pawns);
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
