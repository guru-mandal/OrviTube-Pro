package com.newtube.mobile.player;

import android.content.Context;

/**
 * ORVITUBE(data-saver): optional 30 fps frame rate ceiling to save battery and mobile data on Auto
 * quality selection. Read by {@link Media3TrackAdapter} without needing a Context.
 */
public final class PlaybackDataSaver {
    private static final String PREFS = "orvitube_player";
    private static final String KEY_CAP_30_FPS = "cap_30_fps";

    public static volatile boolean sCap30Fps = false;

    private PlaybackDataSaver() {
    }

    public static boolean isCap30Fps(Context context) {
        sCap30Fps = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_CAP_30_FPS, false);
        return sCap30Fps;
    }

    public static void setCap30Fps(Context context, boolean cap) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_CAP_30_FPS, cap).apply();
        sCap30Fps = cap;
    }

    /** Effective max frame rate passed to TrackSelector for Auto quality. */
    public static int maxFrameRateForAuto(float presetFps) {
        int presetMax = presetFps > 0 ? Math.round(presetFps) + 1 : Integer.MAX_VALUE;
        if (!sCap30Fps) {
            return presetMax;
        }
        return Math.min(presetMax, 31);
    }
}
