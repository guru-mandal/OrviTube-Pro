package com.newtube.mobile.ui.common;

import android.content.Context;
import android.content.SharedPreferences;

/** Opt-in launcher navigation and independently opt-in public video resume. Never stores queries. */
public final class LastSession {
    private static boolean armed, claimed;
    private static int pendingTune = -1;
    private static String lastWriteId;
    private static long lastWriteAt;
    private LastSession() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("orvi_last_session", Context.MODE_PRIVATE);
    }

    public static boolean enabled(Context c) { return prefs(c).getBoolean("enabled", false); }
    public static void setEnabled(Context c, boolean enabled) {
        prefs(c).edit().clear().putBoolean("enabled", enabled).apply();
        clearMedia(c);
        pendingTune = -1;
    }
    public static void clear(Context c) {
        prefs(c).edit().remove("mode").remove("tube").remove("tune").apply();
        clearMedia(c);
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
    /** ORVITUBE(profiles): opened from its icon in a new process, and nothing was restored yet. */
    public static boolean isColdLauncherStart() {
        return !armed;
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
    public static boolean mediaEnabled(Context c) {
        return enabled(c) && prefs(c).getBoolean("resume_video", false);
    }

    public static void setMediaEnabled(Context c, boolean on) {
        prefs(c).edit().putBoolean("resume_video", on).apply();
        if (!on) clearMedia(c);
    }

    public static void clearMedia(Context c) {
        prefs(c).edit().remove("video_id").remove("video_position").apply();
        lastWriteId = null;
        lastWriteAt = 0;
    }

    static boolean resumable(String id, long position, long duration) {
        return id != null && id.matches("[A-Za-z0-9_-]{11}") && position >= 3000
                && duration > 0 && position < duration - 3000;
    }

    /** Called only for a matched, public video from the media service. No titles or URLs on disk. */
    public static void recordVideo(Context c, String id, long position, long duration, boolean playing) {
        if (!mediaEnabled(c) || armed || !com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData.instance(c).isHistorySaved()) return;
        if (duration <= 0) return; // transient unknown duration must not erase prior progress
        if (!resumable(id, position, duration)) {
            if (id != null && id.equals(prefs(c).getString("video_id", null))) clearMedia(c);
            return;
        }
        long now = android.os.SystemClock.elapsedRealtime();
        if (playing && id.equals(lastWriteId) && now - lastWriteAt < 10_000) return;
        lastWriteId = id;
        lastWriteAt = now;
        prefs(c).edit().putString("video_id", id).putLong("video_position", position).apply();
    }

    /** Never auto-plays on launch. The user explicitly chooses whether to resume or forget. */
    public static void offerResume(android.app.Activity activity) {
        if (!mediaEnabled(activity) || AppLaunchLock.isLocked(activity)
                || !com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData.instance(activity).isHistorySaved()
                || activity.isFinishing() || activity.isDestroyed()) return;
        SharedPreferences p = prefs(activity);
        String id = p.getString("video_id", null);
        long position = p.getLong("video_position", 0);
        if (id == null || !id.matches("[A-Za-z0-9_-]{11}") || position < 3000) return;
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(activity,
                com.liskovsoft.smartyoutubetv2.tv.R.style.MobileAlertDialog)
                .setTitle(com.liskovsoft.smartyoutubetv2.tv.R.string.orvi_resume_video)
                .setMessage(activity.getString(com.liskovsoft.smartyoutubetv2.tv.R.string.orvi_resume_video_prompt,
                        android.text.format.DateUtils.formatElapsedTime(position / 1000)))
                .setPositiveButton(com.liskovsoft.smartyoutubetv2.tv.R.string.orvi_resume_continue, (dialog, which) -> {
                    if (!mediaEnabled(activity) || !id.equals(prefs(activity).getString("video_id", null))
                            || !com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData.instance(activity).isHistorySaved()) return;
                    com.liskovsoft.smartyoutubetv2.common.app.models.data.Video video =
                            com.liskovsoft.smartyoutubetv2.common.app.models.data.Video.from(id);
                    video.pendingPosMs = position;
                    video.pendingPosResume = true;
                    com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter.instance(activity).openVideo(video);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(com.liskovsoft.smartyoutubetv2.tv.R.string.orvi_resume_forget, (dialog, which) -> clearMedia(activity))
                .show();
    }

    public static void prepareTune(int tab) { pendingTune = tab; }
    public static int takeTune() { int tab = pendingTune; pendingTune = -1; return tab; }
}
