package com.newtube.mobile.ui.orvitune;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.common.MobileSnackbar;
import com.newtube.mobile.ui.playback.SleepTimer;

/** Quick Fraunces-styled sleep timer selector sheet for OrviTune songs. */
public final class OrviTuneSleepPill {
    private static final int[] QUICK_PRESETS = {15, 30, 45, 60, SleepTimer.END_OF_VIDEO, SleepTimer.OFF};

    private OrviTuneSleepPill() {
    }

    public static String status(@NonNull Context context) {
        if (SleepTimer.isEndOfVideo()) {
            return context.getString(R.string.orvitune_sleep_end_of_song);
        }
        long left = SleepTimer.remainingMs();
        if (left > 0) {
            return context.getString(R.string.mobile_sleep_left, Math.max(1L, (left + 59_999L) / 60_000L));
        }
        return context.getString(R.string.mobile_menu_off);
    }

    public static void show(@NonNull Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        Typeface bold = loadFont(activity, R.font.app_fraunces_black, Typeface.DEFAULT_BOLD);
        Typeface medium = loadFont(activity, R.font.app_fraunces_medium, Typeface.DEFAULT);

        BottomSheetDialog sheet = new BottomSheetDialog(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(activity, 20);
        root.setPadding(pad, pad, pad, dp(activity, 28));
        root.setBackgroundColor(0xFF0E1420);

        TextView heading = new TextView(activity);
        heading.setText(R.string.mobile_player_sleep_timer);
        heading.setTypeface(bold);
        heading.setTextSize(22);
        heading.setTextColor(0xFFF8FAFC);
        root.addView(heading);

        TextView sub = new TextView(activity);
        sub.setText(status(activity));
        sub.setTypeface(medium);
        sub.setTextSize(13);
        sub.setTextColor(0xFF7EC8F2);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.topMargin = dp(activity, 4);
        subLp.bottomMargin = dp(activity, 16);
        root.addView(sub, subLp);

        int activeMinutes = SleepTimer.isEndOfVideo() ? SleepTimer.END_OF_VIDEO
                : SleepTimer.remainingMs() > 0 ? -99 : SleepTimer.OFF;

        for (int preset : QUICK_PRESETS) {
            boolean selected = preset == activeMinutes;
            String label = labelFor(activity, preset);
            TextView row = new TextView(activity);
            row.setText(label);
            row.setTypeface(medium);
            row.setTextSize(15);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(activity, 16), dp(activity, 14), dp(activity, 16), dp(activity, 14));
            row.setTextColor(selected ? 0xFF0C1420 : 0xFFF0F5FA);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(activity, 16));
            bg.setColor(selected ? 0xFFBBD8EB : 0x14FFFFFF);
            row.setBackground(bg);
            row.setOnClickListener(v -> {
                SleepTimer.set(preset);
                MobileSnackbar.show(activity, preset == SleepTimer.OFF
                        ? activity.getString(R.string.orvi_sleep_timer_off)
                        : activity.getString(R.string.orvi_sleep_timer_set, label));
                sheet.dismiss();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(activity, 8);
            root.addView(row, lp);
        }

        sheet.setContentView(root);
        sheet.show();
    }

    private static String labelFor(Context context, int preset) {
        if (preset == SleepTimer.OFF) return context.getString(R.string.mobile_menu_off);
        if (preset == SleepTimer.END_OF_VIDEO) return context.getString(R.string.orvitune_sleep_end_of_song);
        return context.getString(R.string.orvi_sleep_minutes, preset);
    }

    private static Typeface loadFont(Context c, int id, Typeface fallback) {
        try {
            Typeface tf = ResourcesCompat.getFont(c, id);
            return tf != null ? tf : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int dp(Context c, int value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }
}
