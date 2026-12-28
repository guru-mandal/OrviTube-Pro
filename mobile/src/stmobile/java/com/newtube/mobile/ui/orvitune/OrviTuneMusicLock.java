package com.newtube.mobile.ui.orvitune;

import android.app.Activity;
import android.app.Dialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;
import androidx.media3.exoplayer.ExoPlayer;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.playback.MobilePlaybackActivity;

/** In-app music touch lock, not an Android lock-screen replacement. No credentials are stored. */
public final class OrviTuneMusicLock extends DialogFragment {
    private static final String TAG = "orvi_music_lock";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView title, artist, time;
    private ProgressBar progress;
    private Button play;
    private final ActivityResultLauncher<Intent> credential = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && isAdded()) dismissAllowingStateLoss();
            });

    public static void show(Activity activity) {
        if (!(activity instanceof MobilePlaybackActivity)) return;
        MobilePlaybackActivity host = (MobilePlaybackActivity) activity;
        if (!OrviTune.isMusic(host.getVideo()) || host.getSupportFragmentManager().isStateSaved()
                || host.getSupportFragmentManager().findFragmentByTag(TAG) != null) return;
        new OrviTuneMusicLock().show(host.getSupportFragmentManager(), TAG);
    }

    @NonNull @Override public Dialog onCreateDialog(Bundle state) {
        setCancelable(false);
        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(false);
        ScrollView scroll = new ScrollView(requireContext());
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xFF101218);
        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        final int padH = dp(28), padV = dp(24);
        root.setPadding(padH, padV, padH, padV);
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            root.setPadding(padH + bars.left, padV + bars.top, padH + bars.right, padV + bars.bottom);
            return insets;
        });
        TextView heading = label(16, 0xFFB6C3D7);
        heading.setText(R.string.orvi_music_lock);
        root.addView(heading);
        title = label(26, Color.WHITE);
        title.setPadding(0, dp(32), 0, dp(8));
        title.setMaxLines(3);
        root.addView(title);
        artist = label(16, 0xFFBAC4D4);
        root.addView(artist);
        progress = new ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000);
        LinearLayout.LayoutParams bar = new LinearLayout.LayoutParams(-1, dp(10));
        bar.topMargin = dp(32);
        root.addView(progress, bar);
        time = label(14, 0xFFBAC4D4);
        root.addView(time);
        play = new Button(requireContext());
        play.setOnClickListener(v -> {
            ExoPlayer player = player();
            if (player != null) player.setPlayWhenReady(!player.getPlayWhenReady());
            refresh();
        });
        root.addView(play);
        Button unlock = new Button(requireContext());
        unlock.setText(R.string.orvi_music_unlock);
        unlock.setOnClickListener(v -> unlock());
        LinearLayout.LayoutParams unlockLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        unlockLp.topMargin = dp(12);
        root.addView(unlock, unlockLp);
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.setContentView(scroll);
        return dialog;
    }

    private TextView label(int sp, int color) {
        TextView label = new TextView(requireContext());
        label.setTextSize(sp);
        label.setTextColor(color);
        label.setGravity(Gravity.CENTER);
        return label;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private ExoPlayer player() {
        return getActivity() instanceof MobilePlaybackActivity
                ? ((MobilePlaybackActivity) getActivity()).getSharedPlayer() : null;
    }

    private void unlock() {
        KeyguardManager manager = (KeyguardManager) requireContext().getSystemService(Context.KEYGUARD_SERVICE);
        boolean secure = manager != null && (Build.VERSION.SDK_INT >= 23 ? manager.isDeviceSecure() : manager.isKeyguardSecure());
        if (!secure) {
            dismissAllowingStateLoss();
            return;
        }
        Intent intent = manager.createConfirmDeviceCredentialIntent(getString(R.string.orvi_music_unlock), null);
        if (intent == null) {
            Toast.makeText(requireContext(), R.string.orvi_music_unlock_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        try { credential.launch(intent); }
        catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.orvi_music_unlock_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() { if (refresh()) handler.postDelayed(this, 1000); }
    };

    private boolean refresh() {
        if (!(getActivity() instanceof MobilePlaybackActivity) || title == null) return false;
        MobilePlaybackActivity activity = (MobilePlaybackActivity) getActivity();
        ExoPlayer player = player();
        Video video = activity.getVideo();
        if (player == null || !OrviTune.isMusic(video)) {
            dismissAllowingStateLoss();
            return false;
        }
        title.setText(video.getTitle());
        artist.setText(video.getAuthor());
        long duration = player.getDuration(), position = Math.max(0, player.getCurrentPosition());
        progress.setProgress(duration > 0 ? (int) Math.min(1000, 1000.0 * position / duration) : 0);
        time.setText(android.text.format.DateUtils.formatElapsedTime(position / 1000)
                + " / " + (duration > 0 ? android.text.format.DateUtils.formatElapsedTime(duration / 1000) : "--:--"));
        play.setText(player.getPlayWhenReady() ? R.string.orvi_music_pause : R.string.orvi_music_play);
        return true;
    }

    @Override public void onStart() {
        super.onStart();
        Window window = requireDialog().getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        handler.removeCallbacks(tick);
        handler.post(tick);
    }
    @Override public void onStop() {
        handler.removeCallbacks(tick);
        super.onStop();
    }
    @Override public void onDestroyView() {
        handler.removeCallbacks(tick);
        title = artist = time = null;
        progress = null;
        play = null;
        super.onDestroyView();
    }
}
