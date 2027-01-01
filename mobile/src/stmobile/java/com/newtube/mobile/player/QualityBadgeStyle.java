package com.newtube.mobile.player;

import android.content.Context;

import androidx.annotation.NonNull;

/**
 * ORVITUBE(quality-badge): lets users choose between numeric resolution labels ("1080p", "1440p",
 * "2160p") and short quality badges ("FHD", "QHD", "4K", "HD", "SD"). Formatting only affects
 * display text; saved per-channel quality matching continues using canonical numeric labels.
 */
public final class QualityBadgeStyle {
    public static final int STYLE_RESOLUTION = 0; // 1080p, 720p, 2160p
    public static final int STYLE_SHORT_BADGE = 1; // FHD, HD, 4K

    private static final String PREFS = "orvitube_player";
    private static final String KEY_STYLE = "quality_badge_style";

    public static volatile int sStyle = STYLE_RESOLUTION;

    private QualityBadgeStyle() {
    }

    public static int get(Context context) {
        sStyle = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_STYLE, STYLE_RESOLUTION);
        return sStyle;
    }

    public static void set(Context context, int style) {
        int clean = style == STYLE_SHORT_BADGE ? STYLE_SHORT_BADGE : STYLE_RESOLUTION;
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(KEY_STYLE, clean).apply();
        sStyle = clean;
    }

    /** Formats a canonical label like "1080p", "1080p60", or "2160p60 HDR" using the current mode. */
    @NonNull
    public static String format(@NonNull String canonicalLabel) {
        return format(canonicalLabel, sStyle);
    }

    /** Pure helper for unit testing and explicit mode rendering. */
    @NonNull
    public static String format(@NonNull String canonicalLabel, int style) {
        if (style != STYLE_SHORT_BADGE || canonicalLabel.isEmpty()) {
            return canonicalLabel;
        }
        boolean hdr = canonicalLabel.endsWith(" HDR");
        String core = hdr ? canonicalLabel.substring(0, canonicalLabel.length() - 4) : canonicalLabel;
        boolean highFps = core.endsWith("60");
        String rung = highFps ? core.substring(0, core.length() - 2) : core;

        String mapped;
        switch (rung) {
            case "4320p":
                mapped = "8K";
                break;
            case "2160p":
                mapped = "4K";
                break;
            case "1440p":
                mapped = "QHD";
                break;
            case "1080p":
                mapped = "FHD";
                break;
            case "720p":
                mapped = "HD";
                break;
            case "480p":
                mapped = "SD";
                break;
            default:
                return canonicalLabel;
        }
        StringBuilder out = new StringBuilder(mapped);
        if (highFps) {
            out.append("60");
        }
        if (hdr) {
            out.append(" HDR");
        }
        return out.toString();
    }
}
