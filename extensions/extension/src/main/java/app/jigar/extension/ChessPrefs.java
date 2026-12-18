package app.jigar.extension;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Live-customizable settings for the Jigar Morphe Chess suite.
 * Stored in SharedPreferences so every change applies immediately mid-game.
 */
public final class ChessPrefs {
    private static final String PREF_NAME = "jigar_chess_stockfish";

    public static final String KEY_ENABLED = "enabled";
    public static final String KEY_ENGINE_MODE = "engine_mode"; // auto, native, tcp, builtin
    public static final String KEY_UCI_PATH = "uci_path";
    public static final String KEY_TCP_HOST = "tcp_host";
    public static final String KEY_TCP_PORT = "tcp_port";
    public static final String KEY_USE_ROOT = "use_root_exec";

    public static final String KEY_SEARCH_MODE = "search_mode"; // depth, movetime, infinite
    public static final String KEY_DEPTH = "depth";
    public static final String KEY_MOVETIME_MS = "movetime_ms";
    public static final String KEY_THREADS = "threads";
    public static final String KEY_HASH_MB = "hash_mb";
    public static final String KEY_MULTIPV = "multipv";
    public static final String KEY_SKILL_LEVEL = "skill_level";
    public static final String KEY_LIMIT_STRENGTH = "limit_strength";
    public static final String KEY_UCI_ELO = "uci_elo";
    public static final String KEY_CONTEMPT = "contempt";

    public static final String KEY_SHOW_ARROWS = "show_arrows";
    public static final String KEY_SHOW_THREAT = "show_threat_arrow";
    public static final String KEY_SHOW_EVAL_BAR = "show_eval_bar";
    public static final String KEY_SHOW_WDL_BAR = "show_wdl_bar";
    public static final String KEY_SHOW_HUD = "show_hud";
    public static final String KEY_SHOW_BADGES = "show_arrow_badges";
    public static final String KEY_SHOW_OPENING = "show_opening";
    public static final String KEY_SHOW_MOVE_QUALITY = "show_move_quality";
    public static final String KEY_KEEP_SCREEN_ON = "keep_screen_on";
    public static final String KEY_ARROW_STYLE = "arrow_style"; // glow, clean, classic
    public static final String KEY_ARROW_OPACITY = "arrow_opacity";
    public static final String KEY_ARROW_THICKNESS = "arrow_thickness";
    public static final String KEY_MANUAL_FLIP = "manual_flip";
    public static final String KEY_AUTO_FLIP = "auto_flip";
    public static final String KEY_ONLY_MY_TURN = "only_my_turn";
    public static final String KEY_THEME = "hud_theme"; // classic, obsidian, amoled, midnight
    public static final String KEY_HUD_COLLAPSED = "hud_collapsed";
    public static final String KEY_HUD_Y = "hud_y";
    public static final String KEY_HUD_X = "hud_x";

    public static final String DEFAULT_UCI_PATH = "/data/data/com.termux/files/usr/bin/stockfish";
    public static final String DEFAULT_TCP_HOST = "127.0.0.1";
    public static final int DEFAULT_TCP_PORT = 5050;

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static boolean enabled(Context c) { return prefs(c).getBoolean(KEY_ENABLED, true); }
    public static void setEnabled(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_ENABLED, v).apply(); }

    public static String engineMode(Context c) { return prefs(c).getString(KEY_ENGINE_MODE, "auto"); }
    public static void setEngineMode(Context c, String v) { prefs(c).edit().putString(KEY_ENGINE_MODE, v).apply(); }

    public static String uciPath(Context c) { return prefs(c).getString(KEY_UCI_PATH, DEFAULT_UCI_PATH); }
    public static void setUciPath(Context c, String v) { prefs(c).edit().putString(KEY_UCI_PATH, v).apply(); }

    public static String tcpHost(Context c) { return prefs(c).getString(KEY_TCP_HOST, DEFAULT_TCP_HOST); }
    public static void setTcpHost(Context c, String v) { prefs(c).edit().putString(KEY_TCP_HOST, v).apply(); }

    public static int tcpPort(Context c) { return prefs(c).getInt(KEY_TCP_PORT, DEFAULT_TCP_PORT); }
    public static void setTcpPort(Context c, int v) { prefs(c).edit().putInt(KEY_TCP_PORT, clamp(v, 1, 65535)).apply(); }

    public static boolean useRootExec(Context c) { return prefs(c).getBoolean(KEY_USE_ROOT, true); }
    public static void setUseRootExec(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_USE_ROOT, v).apply(); }

    public static String searchMode(Context c) { return prefs(c).getString(KEY_SEARCH_MODE, "depth"); }
    public static void setSearchMode(Context c, String v) { prefs(c).edit().putString(KEY_SEARCH_MODE, v).apply(); }

    public static int depth(Context c) { return clamp(prefs(c).getInt(KEY_DEPTH, 16), 1, 30); }
    public static void setDepth(Context c, int v) { prefs(c).edit().putInt(KEY_DEPTH, clamp(v, 1, 30)).apply(); }

    public static int moveTimeMs(Context c) { return clamp(prefs(c).getInt(KEY_MOVETIME_MS, 1000), 100, 15000); }
    public static void setMoveTimeMs(Context c, int v) { prefs(c).edit().putInt(KEY_MOVETIME_MS, clamp(v, 100, 15000)).apply(); }

    public static int threads(Context c) {
        int def = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1));
        return clamp(prefs(c).getInt(KEY_THREADS, def), 1, 8);
    }
    public static void setThreads(Context c, int v) { prefs(c).edit().putInt(KEY_THREADS, clamp(v, 1, 8)).apply(); }

    public static int hashMb(Context c) { return clamp(prefs(c).getInt(KEY_HASH_MB, 128), 16, 512); }
    public static void setHashMb(Context c, int v) { prefs(c).edit().putInt(KEY_HASH_MB, clamp(v, 16, 512)).apply(); }

    public static int multiPv(Context c) { return clamp(prefs(c).getInt(KEY_MULTIPV, 3), 1, 5); }
    public static void setMultiPv(Context c, int v) { prefs(c).edit().putInt(KEY_MULTIPV, clamp(v, 1, 5)).apply(); }

    public static int skillLevel(Context c) { return clamp(prefs(c).getInt(KEY_SKILL_LEVEL, 20), 0, 20); }
    public static void setSkillLevel(Context c, int v) { prefs(c).edit().putInt(KEY_SKILL_LEVEL, clamp(v, 0, 20)).apply(); }

    public static boolean limitStrength(Context c) { return prefs(c).getBoolean(KEY_LIMIT_STRENGTH, false); }
    public static void setLimitStrength(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_LIMIT_STRENGTH, v).apply(); }

    public static int uciElo(Context c) { return clamp(prefs(c).getInt(KEY_UCI_ELO, 3190), 1320, 3190); }
    public static void setUciElo(Context c, int v) { prefs(c).edit().putInt(KEY_UCI_ELO, clamp(v, 1320, 3190)).apply(); }

    public static int contempt(Context c) { return clamp(prefs(c).getInt(KEY_CONTEMPT, 0), -100, 100); }
    public static void setContempt(Context c, int v) { prefs(c).edit().putInt(KEY_CONTEMPT, clamp(v, -100, 100)).apply(); }

    public static boolean showArrows(Context c) { return prefs(c).getBoolean(KEY_SHOW_ARROWS, true); }
    public static void setShowArrows(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_SHOW_ARROWS, v).apply(); }

    public static boolean showThreat(Context c) { return prefs(c).getBoolean(KEY_SHOW_THREAT, true); }
    public static void setShowThreat(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_SHOW_THREAT, v).apply(); }

    public static boolean showEvalBar(Context c) { return prefs(c).getBoolean(KEY_SHOW_EVAL_BAR, true); }
    public static void setShowEvalBar(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_SHOW_EVAL_BAR, v).apply(); }

    public static boolean showWdlBar(Context c) { return prefs(c).getBoolean(KEY_SHOW_WDL_BAR, true); }
    public static void setShowWdlBar(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_SHOW_WDL_BAR, v).apply(); }

    public static boolean showHud(Context c) { return prefs(c).getBoolean(KEY_SHOW_HUD, true); }
    public static void setShowHud(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_SHOW_HUD, v).apply(); }

    public static boolean showBadges(Context c) { return prefs(c).getBoolean(KEY_SHOW_BADGES, true); }
    public static void setShowBadges(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_SHOW_BADGES, v).apply(); }

    public static boolean showOpening(Context c) { return prefs(c).getBoolean(KEY_SHOW_OPENING, true); }
    public static void setShowOpening(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_SHOW_OPENING, v).apply(); }

    public static boolean showMoveQuality(Context c) { return prefs(c).getBoolean(KEY_SHOW_MOVE_QUALITY, true); }
    public static void setShowMoveQuality(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_SHOW_MOVE_QUALITY, v).apply(); }

    public static boolean keepScreenOn(Context c) { return prefs(c).getBoolean(KEY_KEEP_SCREEN_ON, true); }
    public static void setKeepScreenOn(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_KEEP_SCREEN_ON, v).apply(); }

    public static String arrowStyle(Context c) { return prefs(c).getString(KEY_ARROW_STYLE, "glow"); }
    public static void setArrowStyle(Context c, String v) { prefs(c).edit().putString(KEY_ARROW_STYLE, v).apply(); }

    public static int arrowOpacity(Context c) { return clamp(prefs(c).getInt(KEY_ARROW_OPACITY, 88), 20, 100); }
    public static void setArrowOpacity(Context c, int v) { prefs(c).edit().putInt(KEY_ARROW_OPACITY, clamp(v, 20, 100)).apply(); }

    public static int arrowThickness(Context c) { return clamp(prefs(c).getInt(KEY_ARROW_THICKNESS, 12), 6, 24); }
    public static void setArrowThickness(Context c, int v) { prefs(c).edit().putInt(KEY_ARROW_THICKNESS, clamp(v, 6, 24)).apply(); }

    public static boolean manualFlip(Context c) { return prefs(c).getBoolean(KEY_MANUAL_FLIP, false); }
    public static void setManualFlip(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_MANUAL_FLIP, v).apply(); }

    public static boolean autoFlip(Context c) { return prefs(c).getBoolean(KEY_AUTO_FLIP, true); }
    public static void setAutoFlip(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_AUTO_FLIP, v).apply(); }

    public static boolean onlyMyTurn(Context c) { return prefs(c).getBoolean(KEY_ONLY_MY_TURN, false); }
    public static void setOnlyMyTurn(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_ONLY_MY_TURN, v).apply(); }

    public static String theme(Context c) { return prefs(c).getString(KEY_THEME, "classic"); }
    public static void setTheme(Context c, String v) { prefs(c).edit().putString(KEY_THEME, v).apply(); }

    public static boolean hudCollapsed(Context c) { return prefs(c).getBoolean(KEY_HUD_COLLAPSED, false); }
    public static void setHudCollapsed(Context c, boolean v) { prefs(c).edit().putBoolean(KEY_HUD_COLLAPSED, v).apply(); }

    public static int hudX(Context c) { return prefs(c).getInt(KEY_HUD_X, -1); }
    public static int hudY(Context c) { return prefs(c).getInt(KEY_HUD_Y, -1); }
    public static void setHudPos(Context c, int x, int y) {
        prefs(c).edit().putInt(KEY_HUD_X, x).putInt(KEY_HUD_Y, y).apply();
    }
    public static void resetHudPos(Context c) {
        prefs(c).edit().putInt(KEY_HUD_X, -1).putInt(KEY_HUD_Y, -1).apply();
    }

    public static void applyPreset(Context c, String preset) {
        SharedPreferences.Editor e = prefs(c).edit();
        if ("bullet".equals(preset)) {
            e.putString(KEY_SEARCH_MODE, "movetime")
             .putInt(KEY_MOVETIME_MS, 250)
             .putInt(KEY_DEPTH, 12)
             .putInt(KEY_MULTIPV, 1)
             .putInt(KEY_THREADS, 4)
             .putInt(KEY_HASH_MB, 64)
             .putInt(KEY_SKILL_LEVEL, 20)
             .putBoolean(KEY_LIMIT_STRENGTH, false);
        } else if ("rapid".equals(preset)) {
            e.putString(KEY_SEARCH_MODE, "depth")
             .putInt(KEY_DEPTH, 16)
             .putInt(KEY_MOVETIME_MS, 1000)
             .putInt(KEY_MULTIPV, 3)
             .putInt(KEY_THREADS, 4)
             .putInt(KEY_HASH_MB, 128)
             .putInt(KEY_SKILL_LEVEL, 20)
             .putBoolean(KEY_LIMIT_STRENGTH, false);
        } else if ("beast".equals(preset)) {
            e.putString(KEY_SEARCH_MODE, "depth")
             .putInt(KEY_DEPTH, 22)
             .putInt(KEY_MOVETIME_MS, 3000)
             .putInt(KEY_MULTIPV, 3)
             .putInt(KEY_THREADS, 6)
             .putInt(KEY_HASH_MB, 256)
             .putInt(KEY_SKILL_LEVEL, 20)
             .putBoolean(KEY_LIMIT_STRENGTH, false);
        } else if ("human".equals(preset)) {
            e.putString(KEY_SEARCH_MODE, "movetime")
             .putInt(KEY_MOVETIME_MS, 800)
             .putInt(KEY_MULTIPV, 3)
             .putInt(KEY_SKILL_LEVEL, 12)
             .putBoolean(KEY_LIMIT_STRENGTH, true)
             .putInt(KEY_UCI_ELO, 1900);
        }
        e.apply();
    }

    public static String bridgeCommand(Context c) {
        int port = tcpPort(c);
        return "python3 -c \"import socket,subprocess,threading;"
                + "s=socket.socket();s.setsockopt(1,2,1);s.bind(('127.0.0.1'," + port + "));s.listen(2);"
                + "print('SF19 bridge on :" + port + "');"
                + "\nwhile True:\n c,_=s.accept();p=subprocess.Popen(['stockfish'],stdin=-1,stdout=-1,bufsize=0);"
                + "threading.Thread(target=lambda:[c.sendall(l) for l in iter(p.stdout.readline,b'')],daemon=True).start();"
                + "[p.stdin.write(d) or p.stdin.flush() for d in iter(lambda:c.recv(4096),b'')];p.kill();c.close()\"";
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
