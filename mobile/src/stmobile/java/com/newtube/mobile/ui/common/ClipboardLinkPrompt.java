package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.orvitune.OrviTune;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks the clipboard on app resume for a copied YouTube or YouTube Music video link and offers
 * a one-tap snackbar prompt to open it. Never auto-opens or stores clipboard contents.
 */
public final class ClipboardLinkPrompt {
    private static final String PREFS = "orvi_clipboard_prompt";
    private static final String KEY_ENABLED = "enabled";
    private static final Pattern VIDEO_URL = Pattern.compile(
            "https?://(?:(?:www|m|music)\\.)?(?:youtube\\.com/(?:watch\\?(?:[^\\s#]*&)?v=|shorts/|live/)|youtu\\.be/)([A-Za-z0-9_-]{11})(?![A-Za-z0-9_-])",
            Pattern.CASE_INSENSITIVE);
    @Nullable
    private static String sLastPromptedId;

    public static boolean isEnabled(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_ENABLED, true);
    }

    public static void setEnabled(@NonNull Context context, boolean enabled) {
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_ENABLED, enabled).apply();
        if (!enabled) sLastPromptedId = null;
    }

    static final class Match {
        final String videoId;
        final boolean music;
        final String url;

        Match(String videoId, boolean music, String url) {
            this.videoId = videoId;
            this.music = music;
            this.url = url;
        }
    }

    private ClipboardLinkPrompt() {
    }

    /** Pure helper for tests: extracts a YouTube/Music video ID from arbitrary clipboard text. */
    @Nullable
    static Match parse(@Nullable CharSequence raw) {
        if (TextUtils.isEmpty(raw)) {
            return null;
        }
        String text = raw.toString().trim();
        Matcher m = VIDEO_URL.matcher(text);
        if (!m.find()) {
            return null;
        }
        String url = m.group(0);
        String id = m.group(1);
        boolean music = url != null && url.toLowerCase(java.util.Locale.ROOT).contains("music.youtube.com");
        return new Match(id, music, url);
    }

    public static void check(@NonNull Activity activity) {
        if (!isEnabled(activity) || activity.isFinishing() || activity.isDestroyed() || AppLaunchLock.isLocked(activity)) {
            return;
        }
        activity.getWindow().getDecorView().post(() -> {
            if (activity.isFinishing() || activity.isDestroyed() || !activity.hasWindowFocus()) {
                return;
            }
            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip()) {
                return;
            }
            ClipData clip;
            try {
                clip = cm.getPrimaryClip();
            } catch (SecurityException e) {
                return;
            }
            if (clip == null || clip.getItemCount() == 0) {
                return;
            }
            Match match = parse(clip.getItemAt(0).coerceToText(activity));
            if (match == null || match.videoId.equals(sLastPromptedId)) {
                return;
            }
            sLastPromptedId = match.videoId;
            MobileSnackbar.show(activity,
                    activity.getString(match.music ? R.string.orvi_clipboard_music_prompt : R.string.orvi_clipboard_video_prompt),
                    activity.getString(R.string.orvi_clipboard_open),
                    () -> open(activity, match));
        });
    }

    private static void open(Activity activity, Match match) {
        if (match.music && !OrviTune.off(activity)) {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(match.url));
            if (OrviTune.openLink(activity, intent)) {
                return;
            }
        }
        PlaybackPresenter.instance(activity).openVideo(Video.from(match.videoId));
    }
}
