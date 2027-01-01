package com.newtube.mobile.ui.playback;

import android.content.Context;

/**
 * ORVITUBE(rewind-on-resume): after a long pause, jump back 2-5 seconds on resume so context
 * isn't missed. Off by default until enabled in Settings > Playback.
 */
public final class RewindOnResume {
    private static final String PREFS = "orvitube_player";
    private static final String KEY_ENABLED = "rewind_on_resume";

    private static final long MIN_PAUSE_MS = 60_000L;      // 1 min
    private static final long MED_PAUSE_MS = 3 * 60_000L;  // 3 min
    private static final long LONG_PAUSE_MS = 10 * 60_000L; // 10 min

    private RewindOnResume() {
    }

    public static boolean isEnabled(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    /** How many milliseconds to rewind for a given pause length; 0 when pause was brief. */
    public static long rewindMsForPause(long pausedDurationMs) {
        if (pausedDurationMs >= LONG_PAUSE_MS) {
            return 5_000L;
        }
        if (pausedDurationMs >= MED_PAUSE_MS) {
            return 4_000L;
        }
        if (pausedDurationMs >= MIN_PAUSE_MS) {
            return 2_000L;
        }
        return 0L;
    }

    /** Target position clamped to 0. */
    public static long targetPositionMs(long currentPositionMs, long pausedDurationMs) {
        long rewind = rewindMsForPause(pausedDurationMs);
        if (rewind <= 0L || currentPositionMs <= 0L) {
            return currentPositionMs;
        }
        return Math.max(0L, currentPositionMs - rewind);
    }
}
