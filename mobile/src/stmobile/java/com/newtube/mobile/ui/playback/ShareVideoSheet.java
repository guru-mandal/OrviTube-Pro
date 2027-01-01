package com.newtube.mobile.ui.playback;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import androidx.appcompat.widget.SwitchCompat;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.common.Haptics;
import com.newtube.mobile.ui.common.MobileSnackbar;

import java.util.Locale;

/**
 * ORVITUBE(share-sheet): clean share bottom sheet with a "Start at MM:SS" toggle, live URL preview,
 * one-tap Copy link, and standard Android Share chooser.
 */
public final class ShareVideoSheet {
    private ShareVideoSheet() {
    }

    public static String buildUrl(String videoId, long positionSeconds, boolean includeStartTime) {
        String base = "https://youtu.be/" + videoId;
        if (includeStartTime && positionSeconds > 0L) {
            return base + "?t=" + positionSeconds;
        }
        return base;
    }

    public static void show(Activity activity, String videoId, @Nullable String title,
                            long positionSeconds, boolean isLive, Runnable onDialogShown) {
        if (activity == null || activity.isFinishing() || TextUtils.isEmpty(videoId)) {
            return;
        }
        boolean canIncludeTime = !isLive && positionSeconds > 0L;
        BottomSheetDialog dialog = Haptics.watch(new BottomSheetDialog(activity));

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(activity, 20);
        root.setPadding(pad, dp(activity, 18), pad, dp(activity, 24));
        root.setBackgroundColor(ContextCompat.getColor(activity, R.color.mobile_color_surface));

        TextView heading = new TextView(activity);
        heading.setText(R.string.mobile_watch_share);
        heading.setTextColor(ContextCompat.getColor(activity, R.color.mobile_color_on_surface));
        heading.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        heading.setTypeface(heading.getTypeface(), android.graphics.Typeface.BOLD);
        root.addView(heading);

        if (!TextUtils.isEmpty(title)) {
            TextView sub = new TextView(activity);
            sub.setText(title);
            sub.setMaxLines(2);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            sub.setTextColor(ContextCompat.getColor(activity, R.color.mobile_color_on_surface_secondary));
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(activity, 4);
            root.addView(sub, lp);
        }

        final boolean[] includeTime = {false};

        TextView urlView = new TextView(activity);
        urlView.setText(buildUrl(videoId, positionSeconds, false));
        urlView.setSingleLine(true);
        urlView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        urlView.setTextColor(ContextCompat.getColor(activity, R.color.mobile_color_on_surface));
        urlView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        urlView.setBackgroundResource(R.drawable.bg_watch_card);
        urlView.setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12));
        LinearLayout.LayoutParams urlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        urlLp.topMargin = dp(activity, 14);
        root.addView(urlView, urlLp);

        if (canIncludeTime) {
            LinearLayout toggleRow = new LinearLayout(activity);
            toggleRow.setOrientation(LinearLayout.HORIZONTAL);
            toggleRow.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            trLp.topMargin = dp(activity, 12);

            TextView label = new TextView(activity);
            label.setText(activity.getString(R.string.mobile_share_start_at, formatTime(positionSeconds)));
            label.setTextColor(ContextCompat.getColor(activity, R.color.mobile_color_on_surface));
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            toggleRow.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            SwitchCompat sw = new SwitchCompat(activity);
            sw.setChecked(false);
            sw.setOnCheckedChangeListener((buttonView, checked) -> {
                includeTime[0] = checked;
                urlView.setText(buildUrl(videoId, positionSeconds, checked));
            });
            toggleRow.addView(sw);
            toggleRow.setOnClickListener(v -> sw.toggle());
            root.addView(toggleRow, trLp);
        }

        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actLp.topMargin = dp(activity, 16);

        MaterialButton copyBtn = new MaterialButton(activity, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        copyBtn.setText(R.string.mobile_share_copy_link);
        copyBtn.setOnClickListener(v -> {
            String url = buildUrl(videoId, positionSeconds, includeTime[0]);
            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("url", url));
                MobileSnackbar.show(activity, activity.getString(R.string.mobile_share_link_copied));
            }
            dialog.dismiss();
        });
        LinearLayout.LayoutParams btn1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        btn1.setMarginEnd(dp(activity, 8));
        actions.addView(copyBtn, btn1);

        MaterialButton shareBtn = new MaterialButton(activity);
        shareBtn.setText(R.string.mobile_watch_share);
        shareBtn.setOnClickListener(v -> {
            String url = buildUrl(videoId, positionSeconds, includeTime[0]);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_SUBJECT, activity.getString(R.string.mobile_watch_share_subject));
            intent.putExtra(Intent.EXTRA_TEXT, url);
            activity.startActivity(Intent.createChooser(intent, activity.getString(R.string.mobile_watch_share)));
            dialog.dismiss();
        });
        LinearLayout.LayoutParams btn2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        btn2.setMarginStart(dp(activity, 8));
        actions.addView(shareBtn, btn2);

        root.addView(actions, actLp);
        dialog.setContentView(root);
        dialog.show();
        if (onDialogShown != null) {
            onDialogShown.run();
        }
    }

    private static String formatTime(long totalSeconds) {
        long h = totalSeconds / 3600L;
        long m = (totalSeconds % 3600L) / 60L;
        long s = totalSeconds % 60L;
        if (h > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        }
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
