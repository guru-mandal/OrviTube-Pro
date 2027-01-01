package com.newtube.mobile.ui.channel;

import android.content.Context;

import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * ORVITUBE(channel-filters): All / Unwatched / Watched filter and optional Hide members-only
 * toggle for channel grids.
 */
public final class ChannelFilters {
    public static final int ALL = 0;
    public static final int UNWATCHED = 1;
    public static final int WATCHED = 2;

    private static final String PREFS = "orvitube_channel_filters";
    private static final String KEY_HIDE_MEMBERS = "hide_members_only";
    private static final float WATCHED_THRESHOLD = 85f;

    private ChannelFilters() {
    }

    public static boolean hideMembersOnly(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_HIDE_MEMBERS, false);
    }

    public static void setHideMembersOnly(Context context, boolean hide) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_HIDE_MEMBERS, hide).apply();
    }

    public static boolean isMembersOnly(@Nullable Video video) {
        if (video == null) {
            return false;
        }
        String badge = video.badge != null ? video.badge.toLowerCase(Locale.ROOT) : "";
        return badge.contains("member");
    }

    public static boolean isWatched(@Nullable Video video) {
        return video != null && video.percentWatched >= WATCHED_THRESHOLD;
    }

    public static List<Video> apply(List<Video> input, int mode, boolean hideMembers) {
        if (input == null || input.isEmpty()) {
            return new ArrayList<>();
        }
        if (mode == ALL && !hideMembers) {
            return new ArrayList<>(input);
        }
        List<Video> out = new ArrayList<>(input.size());
        for (Video v : input) {
            if (v == null) continue;
            if (hideMembers && isMembersOnly(v)) continue;
            if (mode == UNWATCHED && isWatched(v)) continue;
            if (mode == WATCHED && !isWatched(v)) continue;
            out.add(v);
        }
        return out;
    }
}
