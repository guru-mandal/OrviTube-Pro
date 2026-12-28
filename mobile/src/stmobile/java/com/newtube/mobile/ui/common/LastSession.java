package com.newtube.mobile.ui.common;

import android.content.Context;
import android.content.SharedPreferences;

/** Opt-in launcher navigation restore: never stores media IDs, queries, or playback state. */
public final class LastSession {
    private static boolean armed, claimed;
    private static int pendingTune = -1;
    private LastSession() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("orvi_last_session", Context.MODE_PRIVATE);
    }

    public static boolean enabled(Context c) { return prefs(c).getBoolean("enabled", false); }
    public static void setEnabled(Context c, boolean enabled) {
        prefs(c).edit().clear().putBoolean("enabled", enabled).apply();
        pendingTune = -1;
    }
    public static void clear(Context c) {
        prefs(c).edit().remove("mode").remove("tube").remove("tune").apply();
        pendingTune = -1;
    }
    public static void armLauncher() { if (!claimed) armed = true; }
    public static final class Snapshot {
        public final boolean tune;
        public final int tab;
        Snapshot(boolean tune, int tab) { this.tune = tune; this.tab = tab; }
    }
    public static Snapshot claim(Context c) {
        if (!armed || claimed) return null;
        armed = false;
        claimed = true;
        if (!enabled(c)) return null;
        SharedPreferences p = prefs(c);
        if (!p.contains("mode")) return null;
        boolean tune = p.getBoolean("mode", false);
        return new Snapshot(tune, p.getInt(tune ? "tune" : "tube", -1));
    }
    public static boolean validTab(int tab, int search, int shorts) {
        return tab >= 0 && tab != search && tab != shorts;
    }
    public static void saveTube(Context c, int tab) {
        if (enabled(c) && !armed) prefs(c).edit().putBoolean("mode", false).putInt("tube", tab).apply();
    }
    public static void saveTune(Context c, int tab) {
        if (enabled(c) && !armed) prefs(c).edit().putBoolean("mode", true).putInt("tune", tab).apply();
    }
    public static void prepareTune(int tab) { pendingTune = tab; }
    public static int takeTune() { int tab = pendingTune; pendingTune = -1; return tab; }
}
