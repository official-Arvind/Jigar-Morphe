package app.jigar.extension;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.widget.Toast;

/**
 * Helper actions for the Chess.com page inside the Jigar Morphe settings screen.
 */
public final class ChessPages {
    private ChessPages() {}

    public static void copyBridgeCommand(Context context) {
        try {
            ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Stockfish 19 Bridge", ChessPrefs.bridgeCommand(context)));
                Toast.makeText(context, "Termux Stockfish 19 bridge command copied", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable error) {
            JigarLog.note("chess: copy bridge failed: " + error);
        }
    }

    public static void openCustomizer(Context context) {
        if (context instanceof Activity) {
            ChessOverlay.showCustomizer((Activity) context);
        }
    }

    public static String backendLabel(Context context) {
        String mode = ChessPrefs.engineMode(context);
        if ("native".equals(mode)) return "Native Stockfish binary";
        if ("tcp".equals(mode)) return "TCP Bridge (" + ChessPrefs.tcpHost(context) + ":" + ChessPrefs.tcpPort(context) + ")";
        if ("builtin".equals(mode)) return "Built-in Jigar PeSTO Engine";
        return "Auto (TCP → Native SF → Built-in)";
    }

    public static void cycleBackend(Context context) {
        String[] order = {"auto", "native", "tcp", "builtin"};
        String cur = ChessPrefs.engineMode(context);
        int idx = 0;
        for (int i = 0; i < order.length; i++) if (order[i].equals(cur)) idx = i;
        ChessPrefs.setEngineMode(context, order[(idx + 1) % order.length]);
        ChessOverlay.reconnectEngine();
    }

    public static void cycleMultiPv(Context context) {
        ChessPrefs.setMultiPv(context, (ChessPrefs.multiPv(context) % 5) + 1);
        ChessOverlay.triggerReanalyze();
    }

    public static void cycleArrowStyle(Context context) {
        String[] order = {"glow", "clean", "classic"};
        String cur = ChessPrefs.arrowStyle(context);
        int idx = 0;
        for (int i = 0; i < order.length; i++) if (order[i].equals(cur)) idx = i;
        ChessPrefs.setArrowStyle(context, order[(idx + 1) % order.length]);
        ChessOverlay.refreshVisibility();
    }

    public static void cycleTheme(Context context) {
        String[] order = {"obsidian", "emerald", "midnight"};
        String cur = ChessPrefs.theme(context);
        int idx = 0;
        for (int i = 0; i < order.length; i++) if (order[i].equals(cur)) idx = i;
        ChessPrefs.setTheme(context, order[(idx + 1) % order.length]);
        ChessOverlay.refreshVisibility();
    }
}
