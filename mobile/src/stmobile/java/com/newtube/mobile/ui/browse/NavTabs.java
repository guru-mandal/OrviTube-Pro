package com.newtube.mobile.ui.browse;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.misc.VideoDownloads;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * ORVITUBE(nav tabs, issue #7): the bottom bar defaults to Home | Shorts | Subs | Downloads | You
 * with Search up in the top bar ({@link #searchOnTop}). When Search sits in the bottom bar there
 * are two configurable slots; when Search sits on top there are three ({@link #FIRST},
 * {@link #SECOND}, {@link #THIRD}). Home and You are fixed; tabs are picked and dragged in
 * Settings > Customization > Tabs (BarEditor). Picking a tab another slot holds swaps the two.
 */
public final class NavTabs {
    public static final int NONE = -1;
    public static final int FIRST = 0;
    public static final int SECOND = 1;
    public static final int THIRD = 2;
    /** What a slot can hold, in the order Settings lists them. */
    public static final int[] CHOICES = {MediaGroup.TYPE_SHORTS, MediaGroup.TYPE_SUBSCRIPTIONS,
            VideoDownloads.SECTION_ID, MediaGroup.TYPE_HISTORY, MediaGroup.TYPE_TRENDING};
    private static final String PREFS = "orvitube_nav_tabs";
    private static final String[] KEYS = {"before_search", "after_search", "third_tab"};
    private static final String KEY_V2_SUBS_BAR = "v2_subs_bar";
    private static final String KEY_LABELS = "labels";
    private static final String KEY_HOME = "home";
    private static final String KEY_BRAND_NAME = "brand_name";
    private static final String KEY_SEARCH_ON_TOP = "search_on_top";
    private static final String KEY_SEARCH_POSITION = "search_position";
    private static final String KEY_SEARCH_FAB_LEFT = "search_fab_left";
    private static final String KEY_SCROLL_CIRCLES = "scroll_circles";
    private static final String KEY_TOP_BAR_PINNED = "top_bar_pinned";
    private static final String KEY_SHORTS_NAV = "shorts_nav";
    private static final String KEY_LIBRARY_ORDER = "library_order";
    // ORVITUBE(you order): section ids and account playlists share one Library order.
    private static final List<String> DEFAULT_LIBRARY_ORDER = Arrays.asList(
            String.valueOf(MediaGroup.TYPE_SUBSCRIPTIONS), String.valueOf(VideoDownloads.SECTION_ID), "WL", "LL",
            String.valueOf(MediaGroup.TYPE_USER_PLAYLISTS), String.valueOf(MediaGroup.TYPE_MY_VIDEOS),
            String.valueOf(MediaGroup.TYPE_PLAYBACK_QUEUE), String.valueOf(MediaGroup.TYPE_NOTIFICATIONS),
            String.valueOf(MediaGroup.TYPE_BLOCKED_CHANNELS));
    /** Default bar: Home | Shorts | Subs | Downloads | You, with Search in the top bar. */
    private static final int[] DEFAULTS = {MediaGroup.TYPE_SHORTS, MediaGroup.TYPE_SUBSCRIPTIONS, VideoDownloads.SECTION_ID};

    private NavTabs() {
    }

    private static void ensureDefaults(Context context) {
        SharedPreferences p = prefs(context);
        if (p.getBoolean(KEY_V2_SUBS_BAR, false)) {
            return;
        }
        SharedPreferences.Editor editor = p.edit().putBoolean(KEY_V2_SUBS_BAR, true);
        int first = p.getInt(KEYS[FIRST], DEFAULTS[FIRST]);
        int second = p.getInt(KEYS[SECOND], VideoDownloads.SECTION_ID);
        boolean oldTop = p.getBoolean(KEY_SEARCH_ON_TOP, false);
        if (!oldTop && first == MediaGroup.TYPE_SHORTS
                && (second == VideoDownloads.SECTION_ID || second == MediaGroup.TYPE_SUBSCRIPTIONS)) {
            editor.putInt(KEYS[FIRST], MediaGroup.TYPE_SHORTS);
            editor.putInt(KEYS[SECOND], MediaGroup.TYPE_SUBSCRIPTIONS);
            editor.putInt(KEYS[THIRD], VideoDownloads.SECTION_ID);
            editor.putBoolean(KEY_SEARCH_ON_TOP, true);
        }
        editor.apply();
    }

    /** The section id in {@code slot}, or {@link #NONE}. */
    public static int get(Context context, int slot) {
        ensureDefaults(context);
        int id = prefs(context).getInt(KEYS[slot], DEFAULTS[slot]);
        if (id != MediaGroup.TYPE_SHORTS || !com.newtube.mobile.ui.common.ShortsFilter.off(context)) {
            return id;
        }
        // ORVITUBE(profiles): one without Shorts gets Subscriptions there, unless it is on the bar already.
        return com.newtube.mobile.Profiles.hidesShorts()
                && prefs(context).getInt(KEYS[1 - slot], DEFAULTS[1 - slot]) != MediaGroup.TYPE_SUBSCRIPTIONS
                ? MediaGroup.TYPE_SUBSCRIPTIONS : NONE;
    }

    public static void set(Context context, int slot, int sectionId) {
        ensureDefaults(context);
        SharedPreferences.Editor editor = prefs(context).edit().putInt(KEYS[slot], sectionId);
        if (sectionId != NONE) {
            for (int other = 0; other < KEYS.length; other++) {
                if (other != slot && get(context, other) == sectionId) {
                    editor.putInt(KEYS[other], get(context, slot));
                }
            }
        }
        editor.apply();
    }

    /** ORVITUBE(you order): discard stale keys and append new defaults after the saved order. */
    public static List<String> libraryOrder(Context context) {
        return normalizeLibraryOrder(Arrays.asList(prefs(context).getString(KEY_LIBRARY_ORDER, "").split(",")));
    }

    public static void setLibraryOrder(Context context, List<String> order) {
        prefs(context).edit().putString(KEY_LIBRARY_ORDER, TextUtils.join(",", normalizeLibraryOrder(order))).apply();
    }

    private static List<String> normalizeLibraryOrder(List<String> keys) {
        List<String> order = new ArrayList<>();
        for (String key : keys) {
            if (DEFAULT_LIBRARY_ORDER.contains(key) && !order.contains(key)) {
                order.add(key);
            }
        }
        for (String key : DEFAULT_LIBRARY_ORDER) {
            if (!order.contains(key)) {
                order.add(key);
            }
        }
        return order;
    }

    /** ORVITUBE(you page): the You page's Liked videos ("LL") and Watch later ("WL") rows, on by default. */
    public static boolean showLibraryPlaylist(Context context, String playlistId) {
        return prefs(context).getBoolean("you_" + playlistId, true);
    }

    public static void setShowLibraryPlaylist(Context context, String playlistId, boolean show) {
        prefs(context).edit().putBoolean("you_" + playlistId, show).apply();
    }

    /**
     * ORVITUBE(issue #213): Settings > Customization > Tabs, a tap on Home - off, the bar has no Home
     * and the app opens on its first tab that is a feed (else You), for a feed-free app.
     */
    public static boolean showHome(Context context) {
        return prefs(context).getBoolean(KEY_HOME, true);
    }

    public static void setShowHome(Context context, boolean show) {
        prefs(context).edit().putBoolean(KEY_HOME, show).apply();
    }

    /**
     * The tab Home's place goes to: Home, or with Home removed the first bar tab that is a feed
     * (Shorts is a player), else {@link #NONE} (You).
     */
    public static int landingSectionId(Context context) {
        if (showHome(context)) {
            return MediaGroup.TYPE_HOME;
        }
        for (int slot : new int[] {FIRST, SECOND, THIRD}) {
            int id = get(context, slot);
            if (id != NONE && id != MediaGroup.TYPE_SHORTS) {
                return id;
            }
        }
        return NONE;
    }

    /** ORVITUBE(nav labels): Settings > Customization > Tab names - the names under the bar's icons. */
    public static boolean showLabels(Context context) {
        return prefs(context).getBoolean(KEY_LABELS, true);
    }

    public static void setShowLabels(Context context, boolean show) {
        prefs(context).edit().putBoolean(KEY_LABELS, show).apply();
    }

    /** ORVITUBE(brand name): Settings > Customization > App name in the top bar - off, the brand pill is only the icon. */
    public static boolean showBrandName(Context context) {
        return prefs(context).getBoolean(KEY_BRAND_NAME, true);
    }

    public static void setShowBrandName(Context context, boolean show) {
        prefs(context).edit().putBoolean(KEY_BRAND_NAME, show).apply();
    }

    /** ORVITUBE(app label): Settings > Customization > App label - the name in the brand pill. */
    public static String brandLabel(Context context) {
        return com.newtube.mobile.ui.common.BrandLabel.or(prefs(context).getString("brand_label", null),
                context.getString(com.liskovsoft.smartyoutubetv2.tv.R.string.app_name));
    }

    public static void setBrandLabel(Context context, String label) {
        prefs(context).edit().putString("brand_label", label).apply();
    }

    /** ORVITUBE(search place): Settings > Customization > Tabs - Search in the top bar (default on). */
    public static boolean searchOnTop(Context context) {
        ensureDefaults(context);
        return com.newtube.mobile.ui.common.YouTubeMode.isOn(context) || prefs(context).getBoolean(KEY_SEARCH_ON_TOP, true);
    }

    /** ORVITUBE(search fab): the floating Search, out while the bar is slid away, at the left corner (else the right). */
    public static boolean searchFabLeft(Context context) {
        return prefs(context).getBoolean(KEY_SEARCH_FAB_LEFT, false);
    }

    public static void setSearchFabLeft(Context context, boolean left) {
        prefs(context).edit().putBoolean(KEY_SEARCH_FAB_LEFT, left).apply();
    }

    /** ORVITUBE(issue #511): what the bar shrinks into on a scroll down: Search's bubble, the open tab's and Search's, or the tab's. */
    public static final int CIRCLES_SEARCH = 0;
    public static final int CIRCLES_BOTH = 1;
    public static final int CIRCLES_TAB = 2;

    public static int scrollCircles(Context context) {
        return prefs(context).getInt(KEY_SCROLL_CIRCLES, CIRCLES_SEARCH);
    }

    public static void setScrollCircles(Context context, int circles) {
        prefs(context).edit().putInt(KEY_SCROLL_CIRCLES, circles).apply();
    }

    /** ORVITUBE(issue #181): the top pills stay while a feed scrolls; off (default) they slide away like the bottom bar. */
    public static boolean topBarAlwaysShown(Context context) {
        return prefs(context).getBoolean(KEY_TOP_BAR_PINNED, false);
    }

    public static void setTopBarAlwaysShown(Context context, boolean shown) {
        prefs(context).edit().putBoolean(KEY_TOP_BAR_PINNED, shown).apply();
    }

    /**
     * ORVITUBE(shorts nav): the bar under a short; off, Shorts fill the screen as in older versions.
     * Untouched, it is on except on a low-end phone, where the glass bar over a scrolling short lags.
     */
    public static boolean shortsNav(Context context) {
        SharedPreferences prefs = prefs(context);
        return prefs.contains(KEY_SHORTS_NAV) ? prefs.getBoolean(KEY_SHORTS_NAV, true)
                : !com.newtube.mobile.ui.common.NavLens.lowEnd(context);
    }

    public static void setShortsNav(Context context, boolean shown) {
        prefs(context).edit().putBoolean(KEY_SHORTS_NAV, shown).apply();
    }

    /** Where Search sits in the bottom bar: how many of the two tabs come before it (0 to 2). */
    public static int searchPosition(Context context) {
        return prefs(context).getInt(KEY_SEARCH_POSITION, 1);
    }

    /** The whole bar at once, keeping the existing third slot. */
    public static void setLayout(Context context, int first, int second, int searchPosition, boolean searchOnTop) {
        setLayout(context, first, second, get(context, THIRD), searchPosition, searchOnTop);
    }

    /** The whole bar at once, as BarEditor's stack reads after a drag. */
    public static void setLayout(Context context, int first, int second, int third, int searchPosition, boolean searchOnTop) {
        prefs(context).edit().putBoolean(KEY_V2_SUBS_BAR, true)
                .putInt(KEYS[FIRST], first).putInt(KEYS[SECOND], second).putInt(KEYS[THIRD], third)
                .putInt(KEY_SEARCH_POSITION, searchPosition).putBoolean(KEY_SEARCH_ON_TOP, searchOnTop).apply();
    }

    /** ORVITUBE(nav reset): tab names shown, the Search bubble on the right. */
    public static void resetNavLook(Context context) {
        prefs(context).edit().remove(KEY_LABELS).remove(KEY_SEARCH_FAB_LEFT).remove(KEY_SCROLL_CIRCLES).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
