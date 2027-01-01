package com.newtube.mobile.ui.playback;

import android.content.Context;
import android.content.SharedPreferences;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * ORVITUBE(watch-look): Settings > Customization - the watch page compact (default) or classic, and
 * which player buttons show (PlayerButton reads them).
 */
public final class WatchLook {
    private static final String PREFS = "orvitube_ui";
    private static final String KEY_CLASSIC = "watch_classic";
    private static final String KEY_HIDDEN = "player_button_hidden_";
    private static final String KEY_IN_MORE = "menu_in_more_";

    private WatchLook() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isClassic(Context context) {
        return prefs(context).getBoolean(KEY_CLASSIC, false);
    }

    /** The Up next filters stay under the player while the page scrolls. */
    public static boolean pinChips(Context context) {
        return prefs(context).getBoolean("watch_pin_chips", true);
    }

    public static void setPinChips(Context context, boolean pin) {
        prefs(context).edit().putBoolean("watch_pin_chips", pin).apply();
    }

    /**
     * How far down its page a row that starts at {@code top} moves to stay in sight at
     * {@code scrollY}: never above its own place, nor further than the {@code room} under it.
     */
    static int pinnedOffset(boolean on, int scrollY, int top, int room) {
        return on ? Math.max(0, Math.min(scrollY - top, room)) : 0;
    }

    public static void setClassic(Context context, boolean classic) {
        prefs(context).edit().putBoolean(KEY_CLASSIC, classic).apply();
    }

    /** How docked a row {@code height} tall is once it moved {@code offset}: 0 to 1 over its own height, eased. */
    static float docked(int offset, int height) {
        float t = height > 0 ? Math.max(0f, Math.min(1f, offset / (float) height)) : offset > 0 ? 1f : 0f;
        return t * t * (3f - 2f * t);
    }

    /** Settings > Player buttons > Speed button: the top bar button a speed button takes the place
     *  of ("mobile_player_cast", "mobile_player_subtitles" or "mobile_player_audio"), or "" for none. */
    public static String speedReplaces(Context context) {
        return prefs(context).getString("speed_button_for", "");
    }

    public static void setSpeedReplaces(Context context, String button) {
        prefs(context).edit().putString("speed_button_for", button).apply();
        if (!button.isEmpty()) {
            setShown(context, button, true); // picking a hidden spot would show nothing
        }
    }

    /** {@code button} is the layout id's name ("mobile_player_cast"). */
    public static boolean isShown(Context context, String button) {
        // the Yandex voice button starts hidden: the viewer turns it on in Player buttons
        return !prefs(context).getBoolean(KEY_HIDDEN + button, "mobile_player_voice_pill".equals(button));
    }

    public static void setShown(Context context, String button, boolean shown) {
        prefs(context).edit().putBoolean(KEY_HIDDEN + button, !shown).apply();
    }

    /** The speed, quality and audio track buttons by the seek bar: round icons, or text pills ("1x"). */
    public static boolean iconPills(Context context) {
        return prefs(context).getBoolean("player_pills_icons", false);
    }

    public static void setIconPills(Context context, boolean icons) {
        prefs(context).edit().putBoolean("player_pills_icons", icons).apply();
    }

    // The gear menu's rows, by label, for videos and for Shorts each: on its first level,
    // under More, or hidden. "More" itself always stays.
    public static final int MENU_MAIN = 0;
    public static final int MENU_MORE = 1;
    public static final int MENU_HIDDEN = 2;
    public static final int[] VIDEO_MENU = {R.string.mobile_player_quality, R.string.mobile_player_audio_track,
            R.string.mobile_player_subtitles, R.string.mobile_transcript,
            R.string.mobile_player_speed, R.string.mobile_player_speed_mode, R.string.mobile_settings_equalizer, R.string.mobile_settings_volume_boost,
            R.string.mobile_player_autoplay, R.string.mobile_player_sleep_timer, R.string.mobile_player_pip,
            R.string.mobile_settings_ambient};
    /** Shorts have all of those, and these. */
    public static final int[] SHORTS_MENU = {R.string.mobile_menu_watch_regular, R.string.mobile_shorts_autoscroll,
            R.string.not_interested, R.string.not_recommend_channel};
    /** The rows after those, for videos and Shorts both. */
    public static final int[] MORE_MENU = {R.string.mobile_menu_repeat, R.string.mobile_menu_shuffle,
            R.string.mobile_menu_zoom, R.string.mobile_menu_playlist_add, R.string.dialog_download,
            R.string.mobile_menu_queue, R.string.mobile_menu_stats};
    /** What starts under More: all of MORE_MENU, and these. */
    private static final int[] STARTS_IN_MORE = {R.string.mobile_ask_title, R.string.mobile_player_speed_mode,
            R.string.mobile_player_sleep_timer, R.string.mobile_player_pip};

    /** Where a gear menu row is: MENU_MAIN, MENU_MORE or MENU_HIDDEN. */
    public static int menuPlace(Context context, boolean shorts, int label) {
        String key = menuKey(context, shorts, label);
        if (!isShown(context, key)) {
            return MENU_HIDDEN;
        }
        return prefs(context).getBoolean(KEY_IN_MORE + key, contains(MORE_MENU, label) || contains(STARTS_IN_MORE, label))
                ? MENU_MORE : MENU_MAIN;
    }

    public static void setMenuPlace(Context context, boolean shorts, int label, int place) {
        String key = menuKey(context, shorts, label);
        setShown(context, key, place != MENU_HIDDEN);
        if (place != MENU_HIDDEN) {
            prefs(context).edit().putBoolean(KEY_IN_MORE + key, place == MENU_MORE).apply();
        }
    }

    private static boolean contains(int[] labels, int label) {
        for (int l : labels) {
            if (l == label) return true;
        }
        return false;
    }

    /** What a gear menu row is called in {@link #isShown}. */
    public static String menuKey(Context context, boolean shorts, int label) {
        return (shorts ? "shorts_menu_" : "video_menu_") + context.getResources().getResourceEntryName(label);
    }

    // The watch page's button row in the order picked in Settings > Player buttons (#393).
    public static final String KEY_ORDER = "watch_button_order";
    /** Layout id names, in the layouts' own order; Like stands for its Like / Dislike pill. */
    public static final String[] WATCH_BUTTONS = {"mobile_watch_like", "mobile_watch_save", "mobile_watch_share",
            "mobile_watch_music", "mobile_watch_download", "mobile_watch_pin"};

    public static java.util.List<String> watchOrder(Context context) {
        return order(context, KEY_ORDER, WATCH_BUTTONS);
    }

    public static void setWatchOrder(Context context, java.util.List<String> order) {
        setOrder(context, KEY_ORDER, order);
    }

    // The Shorts player's buttons: the column on the right and the top-right row, each in its own order.
    public static final String KEY_SHORTS_SIDE = "shorts_side_order";
    public static final String KEY_SHORTS_TOP = "shorts_top_order";
    public static final String[] SHORTS_SIDE = {"mobile_shorts_like", "mobile_shorts_dislike", "mobile_shorts_comments",
            "mobile_shorts_share", "mobile_shorts_save", "mobile_shorts_more"};
    public static final String[] SHORTS_TOP = {"mobile_shorts_download", "mobile_shorts_mute", "mobile_shorts_search"};

    /** The saved order of {@code buttons}; unknown names drop out, a button added later goes last. */
    public static java.util.List<String> order(Context context, String key, String[] buttons) {
        java.util.List<String> order = new java.util.ArrayList<>();
        java.util.List<String> known = java.util.Arrays.asList(buttons);
        for (String b : prefs(context).getString(key, "").split(",")) {
            if (known.contains(b) && !order.contains(b)) order.add(b);
        }
        for (String b : buttons) {
            if (!order.contains(b)) order.add(b);
        }
        return order;
    }

    public static void setOrder(Context context, String key, java.util.List<String> order) {
        prefs(context).edit().putString(key, android.text.TextUtils.join(",", order)).apply();
    }

    /** Moves the row's buttons into the saved order and hides the hidden ones; the first keeps the row's lead-in margin. */
    static void arrangeWatchButtons(android.app.Activity activity) {
        android.view.View save = activity.findViewById(com.liskovsoft.smartyoutubetv2.tv.R.id.mobile_watch_save);
        if (save == null || !(save.getParent() instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup row = (android.view.ViewGroup) save.getParent();
        java.util.List<android.view.View> chips = new java.util.ArrayList<>();
        boolean dock = activity.findViewById(R.id.mobile_watch_actions_dock) != null;
        boolean matte = com.newtube.mobile.ui.common.NavStyle.isAurora(activity)
                && !com.newtube.mobile.ui.common.Glass.isLiquid(activity);
        android.view.View comments = activity.findViewById(R.id.mobile_watch_comments_entry);
        if (comments != null) comments.setBackgroundResource(matte ? R.drawable.bg_watch_matte_card : R.drawable.bg_watch_card);
        for (String name : watchOrder(activity)) {
            android.view.View v = activity.findViewById(activity.getResources().getIdentifier(name, "id", activity.getPackageName()));
            while (v != null && v.getParent() != row) {
                v = v.getParent() instanceof android.view.View ? (android.view.View) v.getParent() : null;
            }
            if (v != null && !chips.contains(v)) {
                chips.add(v);
                if (dock) {
                    if ("mobile_watch_like".equals(name)) {
                        v.setBackground(null);
                        v.setPaddingRelative(0, 0, 0, 0);
                        sizeDockTile(activity.findViewById(R.id.mobile_watch_like), activity);
                        sizeDockTile(activity.findViewById(R.id.mobile_watch_dislike), activity);
                    } else {
                        sizeDockTile(v, activity);
                    }
                } else {
                    // Inset backgrounds report their own padding; swapping the theme must not collapse
                    // an action chip down to its bare icon, or change the layout when revisiting Settings.
                    int start = v.getPaddingStart(), top = v.getPaddingTop();
                    int end = v.getPaddingEnd(), bottom = v.getPaddingBottom();
                    v.setBackgroundResource(matte ? R.drawable.bg_watch_matte_action : R.drawable.mobile_watch_pill_bg_touch);
                    v.setPaddingRelative(start, top, end, bottom);
                    v.setMinimumHeight(dp(activity, 60)); // 48dp visible surface + 6dp inset on either edge
                    v.setMinimumWidth(dp(activity, 48));
                    if (v instanceof android.widget.LinearLayout) {
                        ((android.widget.LinearLayout) v).setGravity(android.view.Gravity.CENTER);
                    }
                    if ("mobile_watch_like".equals(name)) {
                        sizeRatingHalf(activity.findViewById(R.id.mobile_watch_like), activity);
                        sizeRatingHalf(activity.findViewById(R.id.mobile_watch_dislike), activity);
                    } else {
                        // Keep the explicit minimum even if the previous theme's inset had no side padding.
                        v.setPaddingRelative(Math.max(start, dp(activity, 12)), top,
                                Math.max(end, dp(activity, 12)), bottom);
                    }
                }
                // #400: a button hidden in Settings > Player buttons. Music and Download come and go
                // with the video, so their own code checks isShown too.
                if (!isShown(activity, name)) v.setVisibility(android.view.View.GONE);
                else if (!"mobile_watch_music".equals(name) && !"mobile_watch_download".equals(name) && !"mobile_watch_pin".equals(name)) {
                    v.setVisibility(android.view.View.VISIBLE);
                }
            }
        }
        if (chips.size() < 2) return;
        int first = dock ? 0 : margin(row.getChildAt(0)), rest = dock ? 0 : dp(activity, 8);
        for (android.view.View chip : chips) {
            row.removeView(chip);
            row.addView(chip);
        }
        for (int i = 0; i < row.getChildCount(); i++) {
            android.view.View chip = row.getChildAt(i);
            if (chip.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams) {
                ((android.view.ViewGroup.MarginLayoutParams) chip.getLayoutParams()).setMarginStart(i == 0 ? first : rest);
            }
        }
    }

    private static void sizeDockTile(android.view.View tile, Context context) {
        if (tile == null) return;
        tile.setBackgroundResource(R.drawable.bg_watch_dock_item);
        tile.setMinimumHeight(dp(context, 52));
        tile.setMinimumWidth(dp(context, 52));
        tile.setPaddingRelative(dp(context, 4), dp(context, 7), dp(context, 4), dp(context, 7));
        if (tile instanceof android.widget.LinearLayout) {
            ((android.widget.LinearLayout) tile).setGravity(android.view.Gravity.CENTER);
        }
    }

    private static int dp(Context context, int value) {
        return Math.round(context.getResources().getDisplayMetrics().density * value);
    }

    private static void sizeRatingHalf(android.view.View half, Context context) {
        if (half == null) return;
        half.setMinimumHeight(dp(context, 60));
        half.setMinimumWidth(dp(context, 48));
        // Retain count and custom icon while giving both halves independently usable tap targets.
        half.setPaddingRelative(dp(context, 12), half.getPaddingTop(),
                dp(context, 12), half.getPaddingBottom());
        if (half instanceof android.widget.LinearLayout) {
            ((android.widget.LinearLayout) half).setGravity(android.view.Gravity.CENTER);
        }
    }

    private static int margin(android.view.View v) {
        return v.getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams
                ? ((android.view.ViewGroup.MarginLayoutParams) v.getLayoutParams()).getMarginStart() : 0;
    }
}
