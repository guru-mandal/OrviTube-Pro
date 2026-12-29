package com.newtube.mobile.ui.orvitune;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.DialogFragment;
import androidx.media3.exoplayer.ExoPlayer;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.playback.MobilePlaybackActivity;

/**
 * In-app music touch lock styled as an ambient liquid-glass lock screen using the bundled Fraunces
 * typeface, live clock/date, animated waveform progress bars, squircle play/pause button, and a
 * slide-to-unlock gesture. Not a replacement for Android's system lock screen; stores no secrets.
 */
public final class OrviTuneMusicLock extends DialogFragment {
    private static final String TAG = "orvi_music_lock";
    static final float UNLOCK_THRESHOLD = 0.78f;

    private static final int DEFAULT_PRIMARY_GLOW = 0xFF2E5E92;
    private static final int DEFAULT_SECONDARY_GLOW = 0xFF472968;
    private static final int DEFAULT_WAVE_ACCENT = 0xFF7EC8F2;
    private static final int SQUIRCLE_FILL = 0xFFBBD8EB;
    private static final int DARK_ICON = 0xFF0C1420;

    private static final float[][] DRIFT_OFFSETS_DP = {
            {0f, 0f}, {-3f, -2f}, {3f, -2f}, {3f, 3f}, {-3f, 2f}
    };
    private static final long DRIFT_INTERVAL_MS = 60_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout rootLayout;
    private TextView title, artist, elapsed, durationText;
    private LockWaveformView waveform;
    private ImageButton playButton;
    private SlideToUnlockView slider;
    private AmbientLockDrawable background;
    private CancellationSignal biometricCancel;
    private int driftStep;
    private String lastArtUrl;
    private CustomTarget<Bitmap> artTarget;
    private Typeface fontRegular, fontMedium, fontBold;
    private boolean lastPlaying;

    private final ActivityResultLauncher<Intent> credential = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && isAdded()) {
                    dismissAllowingStateLoss();
                } else if (slider != null) {
                    slider.reset(true);
                }
            });

    public static void show(Activity activity) {
        if (!(activity instanceof MobilePlaybackActivity)) return;
        MobilePlaybackActivity host = (MobilePlaybackActivity) activity;
        if (!OrviTune.isMusic(host.getVideo()) || host.getSupportFragmentManager().isStateSaved()
                || host.getSupportFragmentManager().findFragmentByTag(TAG) != null) return;
        new OrviTuneMusicLock().show(host.getSupportFragmentManager(), TAG);
    }

    static float clampProgress(float raw) {
        return Math.max(0f, Math.min(1f, raw));
    }

    static boolean reachedUnlock(float progress) {
        return progress >= UNLOCK_THRESHOLD;
    }

    static float[] driftOffsetDp(int step) {
        int idx = Math.floorMod(step, DRIFT_OFFSETS_DP.length);
        return new float[] {DRIFT_OFFSETS_DP[idx][0], DRIFT_OFFSETS_DP[idx][1]};
    }

    static int[] sampleAmbientColors(@NonNull Bitmap bitmap) {
        Bitmap small = Bitmap.createScaledBitmap(bitmap, 8, 8, true);
        long r1 = 0, g1 = 0, b1 = 0, n1 = 0;
        long r2 = 0, g2 = 0, b2 = 0, n2 = 0;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int c = small.getPixel(x, y);
                if (y < 4 && x < 5) {
                    r1 += Color.red(c);
                    g1 += Color.green(c);
                    b1 += Color.blue(c);
                    n1++;
                } else {
                    r2 += Color.red(c);
                    g2 += Color.green(c);
                    b2 += Color.blue(c);
                    n2++;
                }
            }
        }
        if (small != bitmap) small.recycle();
        int c1 = n1 > 0 ? Color.rgb((int) (r1 / n1), (int) (g1 / n1), (int) (b1 / n1)) : DEFAULT_PRIMARY_GLOW;
        int c2 = n2 > 0 ? Color.rgb((int) (r2 / n2), (int) (g2 / n2), (int) (b2 / n2)) : DEFAULT_SECONDARY_GLOW;
        return new int[] {
                tuneGlow(c1, DEFAULT_PRIMARY_GLOW, 0.42f, 0.52f),
                tuneGlow(c2, DEFAULT_SECONDARY_GLOW, 0.36f, 0.40f),
                tuneWaveAccent(c1)
        };
    }

    private static int tuneGlow(int color, int fallback, float minSat, float maxVal) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        if (hsv[1] < 0.08f && hsv[2] < 0.15f) {
            return fallback;
        }
        hsv[1] = Math.max(minSat, Math.min(0.68f, hsv[1]));
        hsv[2] = Math.max(0.28f, Math.min(maxVal, hsv[2]));
        return Color.HSVToColor(hsv);
    }

    private static int tuneWaveAccent(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        if (hsv[1] < 0.12f) {
            return DEFAULT_WAVE_ACCENT;
        }
        hsv[1] = Math.max(0.32f, Math.min(0.55f, hsv[1]));
        hsv[2] = 0.94f;
        return Color.HSVToColor(hsv);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle state) {
        setCancelable(false);
        Context context = requireContext();
        fontRegular = loadFont(context, R.font.app_fraunces, Typeface.SERIF);
        fontMedium = loadFont(context, R.font.app_fraunces_medium, fontRegular);
        fontBold = loadFont(context, R.font.app_fraunces_black, Typeface.create(fontRegular, Typeface.BOLD));

        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(false);

        background = new AmbientLockDrawable(DEFAULT_PRIMARY_GLOW, DEFAULT_SECONDARY_GLOW);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setBackground(background);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout root = new LinearLayout(context);
        rootLayout = root;
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        final int padH = dp(26), padTop = dp(28), padBottom = dp(28);
        root.setPadding(padH, padTop, padH, padBottom);
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            root.setPadding(padH + bars.left, padTop + bars.top, padH + bars.right, padBottom + bars.bottom);
            return insets;
        });

        // Top frosted "🔒 OrviTune" pill
        LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(16), dp(8), dp(18), dp(8));
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(dp(99));
        pillBg.setColor(0x1CFFFFFF);
        pillBg.setStroke(Math.max(1, dp(1)), 0x2EFFFFFF);
        pill.setBackground(pillBg);

        ImageView lockIcon = new ImageView(context);
        lockIcon.setImageResource(R.drawable.ic_bar_lock);
        lockIcon.setColorFilter(0xFFEAF1F8);
        LinearLayout.LayoutParams lockLp = new LinearLayout.LayoutParams(dp(14), dp(14));
        lockLp.setMarginEnd(dp(7));
        pill.addView(lockIcon, lockLp);

        TextView pillText = new TextView(context);
        pillText.setText(R.string.orvitune_name);
        pillText.setTypeface(fontMedium);
        pillText.setTextSize(13);
        pillText.setTextColor(0xFFF0F5FA);
        pillText.setLetterSpacing(0.02f);
        pill.addView(pillText);
        root.addView(pill, new LinearLayout.LayoutParams(-2, -2));

        // Large live Fraunces clock + date
        TextClock clock = new TextClock(context);
        clock.setFormat12Hour("hh:mm");
        clock.setFormat24Hour("HH:mm");
        clock.setTypeface(fontBold);
        clock.setTextSize(68);
        clock.setTextColor(0xFFEEF2F7);
        clock.setFontFeatureSettings("tnum");
        clock.setIncludeFontPadding(false);
        clock.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams clockLp = new LinearLayout.LayoutParams(-2, -2);
        clockLp.topMargin = dp(40);
        root.addView(clock, clockLp);

        TextClock date = new TextClock(context);
        date.setFormat12Hour("EEEE, d MMMM");
        date.setFormat24Hour("EEEE, d MMMM");
        date.setTypeface(fontMedium);
        date.setTextSize(15);
        date.setTextColor(0xFFC2CFE0);
        date.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dateLp = new LinearLayout.LayoutParams(-2, -2);
        dateLp.topMargin = dp(8);
        root.addView(date, dateLp);

        // Flexible spacer pushes media + unlock nicely toward the lower half
        root.addView(new Space(context), new LinearLayout.LayoutParams(0, dp(28), 1f));

        // Left-aligned song title + artist
        LinearLayout meta = new LinearLayout(context);
        meta.setOrientation(LinearLayout.VERTICAL);
        title = new TextView(context);
        title.setTypeface(fontBold);
        title.setTextSize(26);
        title.setTextColor(0xFFF8FAFC);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        meta.addView(title);

        artist = new TextView(context);
        artist.setTypeface(fontRegular);
        artist.setTextSize(15);
        artist.setTextColor(0xFFB4C3D6);
        artist.setSingleLine(true);
        artist.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams artistLp = new LinearLayout.LayoutParams(-1, -2);
        artistLp.topMargin = dp(4);
        meta.addView(artist, artistLp);
        root.addView(meta, new LinearLayout.LayoutParams(-1, -2));

        // Waveform progress bars
        waveform = new LockWaveformView(context);
        LinearLayout.LayoutParams waveLp = new LinearLayout.LayoutParams(-1, dp(52));
        waveLp.topMargin = dp(24);
        root.addView(waveform, waveLp);

        // Timestamps under waveform
        LinearLayout times = new LinearLayout(context);
        times.setOrientation(LinearLayout.HORIZONTAL);
        elapsed = timeLabel(context);
        durationText = timeLabel(context);
        durationText.setGravity(Gravity.END);
        times.addView(elapsed, new LinearLayout.LayoutParams(0, -2, 1f));
        times.addView(durationText, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams timesLp = new LinearLayout.LayoutParams(-1, -2);
        timesLp.topMargin = dp(8);
        root.addView(times, timesLp);

        // Prev / Play-Pause Squircle / Next controls row
        LinearLayout controls = new LinearLayout(context);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);

        ImageButton prevBtn = miniControlButton(context, R.drawable.ic_player_previous, R.string.orvi_music_prev, () -> {
            if (getContext() != null) {
                PlaybackPresenter.instance(requireContext()).onPreviousClicked();
                handler.postDelayed(this::refresh, 180);
            }
        });
        controls.addView(prevBtn, new LinearLayout.LayoutParams(dp(50), dp(50)));

        playButton = new ImageButton(context);
        GradientDrawable playBg = new GradientDrawable();
        playBg.setCornerRadius(dp(24));
        playBg.setColor(SQUIRCLE_FILL);
        playButton.setBackground(playBg);
        playButton.setColorFilter(DARK_ICON);
        playButton.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        playButton.setPadding(dp(20), dp(18), dp(20), dp(18));
        playButton.setImageResource(R.drawable.ic_orvitune_pause);
        playButton.setContentDescription(getString(R.string.orvi_music_pause));
        playButton.setElevation(dp(6));
        playButton.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(80)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(140).start()).start();
            ExoPlayer player = player();
            if (player != null) {
                player.setPlayWhenReady(!player.getPlayWhenReady());
            }
            refresh();
        });
        LinearLayout.LayoutParams playLp = new LinearLayout.LayoutParams(dp(76), dp(68));
        playLp.setMarginStart(dp(22));
        playLp.setMarginEnd(dp(22));
        controls.addView(playButton, playLp);

        ImageButton nextBtn = miniControlButton(context, R.drawable.ic_player_next, R.string.orvi_music_next, () -> {
            if (getContext() != null) {
                PlaybackPresenter.instance(requireContext()).onNextClicked();
                handler.postDelayed(this::refresh, 180);
            }
        });
        controls.addView(nextBtn, new LinearLayout.LayoutParams(dp(50), dp(50)));

        LinearLayout.LayoutParams controlsLp = new LinearLayout.LayoutParams(-2, -2);
        controlsLp.topMargin = dp(28);
        root.addView(controls, controlsLp);

        // Slide-to-unlock pill at the bottom
        slider = new SlideToUnlockView(context, fontMedium, this::unlock);
        LinearLayout.LayoutParams sliderLp = new LinearLayout.LayoutParams(-1, dp(58));
        sliderLp.topMargin = dp(32);
        root.addView(slider, sliderLp);

        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dialog.setContentView(scroll);
        return dialog;
    }

    private TextView timeLabel(Context context) {
        TextView view = new TextView(context);
        view.setTypeface(fontMedium);
        view.setTextSize(12);
        view.setTextColor(0xFFB4C3D6);
        view.setFontFeatureSettings("tnum");
        return view;
    }

    private static Typeface loadFont(Context context, int resId, Typeface fallback) {
        try {
            Typeface tf = ResourcesCompat.getFont(context, resId);
            return tf != null ? tf : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private ExoPlayer player() {
        return getActivity() instanceof MobilePlaybackActivity
                ? ((MobilePlaybackActivity) getActivity()).getSharedPlayer() : null;
    }

    private ImageButton miniControlButton(Context context, int iconRes, int descRes, Runnable action) {
        ImageButton btn = new ImageButton(context);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0x18FFFFFF);
        bg.setStroke(Math.max(1, dp(1)), 0x26FFFFFF);
        btn.setBackground(bg);
        btn.setImageResource(iconRes);
        btn.setColorFilter(0xFFEAF1F8);
        btn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        btn.setPadding(dp(13), dp(13), dp(13), dp(13));
        btn.setContentDescription(getString(descRes));
        btn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            v.animate().scaleX(0.90f).scaleY(0.90f).setDuration(70)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(130).start()).start();
            action.run();
        });
        return btn;
    }

    private void unlock() {
        Context context = requireContext();
        KeyguardManager manager = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
        boolean secure = manager != null && (Build.VERSION.SDK_INT >= 23
                ? manager.isDeviceSecure() : manager.isKeyguardSecure());
        if (!secure) {
            dismissAllowingStateLoss();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager bm = context.getSystemService(BiometricManager.class);
            int authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG
                    | BiometricManager.Authenticators.BIOMETRIC_WEAK
                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
            if (bm != null && bm.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS) {
                if (biometricCancel != null) biometricCancel.cancel();
                biometricCancel = new CancellationSignal();
                BiometricPrompt prompt = new BiometricPrompt.Builder(context)
                        .setTitle(getString(R.string.orvi_music_unlock))
                        .setAllowedAuthenticators(authenticators)
                        .build();
                prompt.authenticate(biometricCancel, context.getMainExecutor(),
                        new BiometricPrompt.AuthenticationCallback() {
                            @Override
                            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                                if (isAdded()) dismissAllowingStateLoss();
                            }

                            @Override
                            public void onAuthenticationError(int errorCode, CharSequence errString) {
                                if (slider != null) slider.reset(true);
                            }

                            @Override
                            public void onAuthenticationFailed() {
                                // Keep prompt open for retry
                            }
                        });
                return;
            }
        }
        Intent intent = manager.createConfirmDeviceCredentialIntent(getString(R.string.orvi_music_unlock), null);
        if (intent == null) {
            Toast.makeText(context, R.string.orvi_music_unlock_unavailable, Toast.LENGTH_SHORT).show();
            if (slider != null) slider.reset(true);
            return;
        }
        try {
            credential.launch(intent);
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(context, R.string.orvi_music_unlock_unavailable, Toast.LENGTH_SHORT).show();
            if (slider != null) slider.reset(true);
        }
    }

    private final Runnable driftTick = new Runnable() {
        @Override
        public void run() {
            if (rootLayout != null) {
                driftStep++;
                float[] offset = driftOffsetDp(driftStep);
                float d = getResources().getDisplayMetrics().density;
                rootLayout.animate().translationX(offset[0] * d).translationY(offset[1] * d)
                        .setDuration(600).start();
            }
            handler.postDelayed(this, DRIFT_INTERVAL_MS);
        }
    };

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (refresh()) {
                handler.postDelayed(this, lastPlaying ? 250 : 1000);
            }
        }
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
        long duration = player.getDuration();
        long position = Math.max(0, player.getCurrentPosition());
        float progress = duration > 0 ? clampProgress((float) position / duration) : 0f;
        lastPlaying = player.getPlayWhenReady();
        waveform.setState(progress, lastPlaying);
        elapsed.setText(DateUtils.formatElapsedTime(position / 1000));
        durationText.setText(duration > 0 ? DateUtils.formatElapsedTime(duration / 1000) : "--:--");
        playButton.setImageResource(lastPlaying ? R.drawable.ic_orvitune_pause : R.drawable.ic_orvitune_play);
        playButton.setContentDescription(getString(lastPlaying ? R.string.orvi_music_pause : R.string.orvi_music_play));
        loadArtAmbient(video);
        return true;
    }

    private void loadArtAmbient(Video video) {
        String artUrl = OrviTune.art(video);
        if (TextUtils.isEmpty(artUrl) || artUrl.equals(lastArtUrl) || !isAdded()) {
            return;
        }
        lastArtUrl = artUrl;
        clearArtTarget();
        artTarget = new CustomTarget<Bitmap>(64, 64) {
            @Override
            public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                if (!isAdded() || background == null || waveform == null) return;
                int[] colors = sampleAmbientColors(resource);
                background.setColors(colors[0], colors[1]);
                waveform.setAccent(colors[2]);
            }

            @Override
            public void onLoadCleared(@Nullable Drawable placeholder) {
            }
        };
        Glide.with(this).asBitmap().load(artUrl).into(artTarget);
    }

    private void clearArtTarget() {
        if (artTarget != null) {
            try {
                Glide.with(this).clear(artTarget);
            } catch (Exception ignored) {
            }
            artTarget = null;
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        Window window = requireDialog().getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0xFF090E17));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            WindowCompat.setDecorFitsSystemWindows(window, false);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
            WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window, window.getDecorView());
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(false);
        }
        if (slider != null) slider.reset(false);
        handler.removeCallbacks(tick);
        handler.post(tick);
        handler.removeCallbacks(driftTick);
        handler.postDelayed(driftTick, DRIFT_INTERVAL_MS);
    }

    @Override
    public void onStop() {
        handler.removeCallbacks(tick);
        handler.removeCallbacks(driftTick);
        if (biometricCancel != null) {
            biometricCancel.cancel();
            biometricCancel = null;
        }
        if (rootLayout != null) {
            rootLayout.animate().cancel();
            rootLayout.setTranslationX(0f);
            rootLayout.setTranslationY(0f);
        }
        if (waveform != null) waveform.stopPulse();
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        handler.removeCallbacks(tick);
        handler.removeCallbacks(driftTick);
        if (biometricCancel != null) {
            biometricCancel.cancel();
            biometricCancel = null;
        }
        clearArtTarget();
        rootLayout = null;
        title = artist = elapsed = durationText = null;
        waveform = null;
        playButton = null;
        slider = null;
        background = null;
        lastArtUrl = null;
        super.onDestroyView();
    }

    /** Ambient sapphire-blue/indigo-violet radial glow over midnight obsidian. */
    private static final class AmbientLockDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int primary, secondary;
        private int width, height;
        private Shader topLeft, rightGlow;

        AmbientLockDrawable(int primary, int secondary) {
            this.primary = primary;
            this.secondary = secondary;
        }

        void setColors(int primary, int secondary) {
            if (this.primary == primary && this.secondary == secondary) return;
            this.primary = primary;
            this.secondary = secondary;
            rebuildShaders();
            invalidateSelf();
        }

        @Override
        protected void onBoundsChange(@NonNull Rect bounds) {
            width = bounds.width();
            height = bounds.height();
            rebuildShaders();
        }

        private void rebuildShaders() {
            if (width <= 0 || height <= 0) {
                topLeft = rightGlow = null;
                return;
            }
            float r1 = Math.max(width, height) * 0.72f;
            float r2 = Math.max(width, height) * 0.62f;
            topLeft = new RadialGradient(width * 0.16f, height * 0.10f, r1,
                    new int[] {(primary & 0x00FFFFFF) | 0xD8000000, (primary & 0x00FFFFFF) | 0x55000000, 0x00090E17},
                    new float[] {0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
            rightGlow = new RadialGradient(width * 0.94f, height * 0.34f, r2,
                    new int[] {(secondary & 0x00FFFFFF) | 0xBA000000, (secondary & 0x00FFFFFF) | 0x44000000, 0x00090E17},
                    new float[] {0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Rect b = getBounds();
            paint.setShader(null);
            paint.setColor(0xFF090E17);
            canvas.drawRect(b, paint);
            if (topLeft != null) {
                paint.setShader(topLeft);
                canvas.drawRect(b, paint);
            }
            if (rightGlow != null) {
                paint.setShader(rightGlow);
                canvas.drawRect(b, paint);
            }
            paint.setShader(null);
        }

        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(@Nullable ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    /** Vertical rounded-bar waveform progress display (non-interactive to prevent pocket seeks). */
    private static final class LockWaveformView extends View {
        private static final float[] PATTERN = {
                0.38f, 0.58f, 0.84f, 0.44f, 0.98f, 0.62f, 0.76f, 0.92f,
                0.48f, 0.68f, 0.88f, 0.52f, 0.80f, 1.00f, 0.58f, 0.84f,
                0.44f, 0.72f, 0.92f, 0.54f, 0.66f, 0.80f, 0.50f, 0.62f,
                0.40f, 0.58f, 0.72f, 0.46f, 0.64f, 0.42f, 0.52f, 0.34f
        };
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bar = new RectF();
        private float progress;
        private boolean playing;
        private int accent = DEFAULT_WAVE_ACCENT;

        LockWaveformView(Context context) {
            super(context);
        }

        void setAccent(int color) {
            if (accent == color) return;
            accent = color;
            invalidate();
        }

        void setState(float progress, boolean playing) {
            this.progress = clampProgress(progress);
            this.playing = playing;
            invalidate();
        }

        void stopPulse() {
            playing = false;
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            int count = PATTERN.length;
            float gap = Math.max(2f, w / (count * 2.15f));
            float barW = Math.max(2.5f, (w - gap * (count - 1)) / count);
            float cy = h / 2f;
            float maxH = h * 0.90f;
            int playedBars = Math.round(progress * count);
            double phase = playing ? SystemClock.uptimeMillis() * 0.0045 : 0;

            for (int i = 0; i < count; i++) {
                float factor = PATTERN[i];
                if (playing && i < playedBars) {
                    float wave = (float) Math.sin(phase + i * 0.45);
                    factor = Math.max(0.28f, Math.min(1f, factor * (0.86f + 0.14f * wave)));
                }
                float bh = Math.max(barW, maxH * factor);
                float left = i * (barW + gap);
                bar.set(left, cy - bh / 2f, left + barW, cy + bh / 2f);
                paint.setColor(i < playedBars ? accent : 0x45FFFFFF);
                canvas.drawRoundRect(bar, barW / 2f, barW / 2f, paint);
            }
            if (playing) {
                postInvalidateOnAnimation();
            }
        }
    }

    /** Frosted Slide-to-Unlock pill with drag threshold and spring-back animation. */
    private static final class SlideToUnlockView extends FrameLayout {
        private final ImageView thumb;
        private final TextView label;
        private final Runnable onUnlock;
        private final int thumbSize;
        private final int inset;
        private float startX;
        private float currentFraction;
        private boolean dragging;
        private ValueAnimator spring;

        SlideToUnlockView(Context context, Typeface font, Runnable onUnlock) {
            super(context);
            this.onUnlock = onUnlock;
            float d = context.getResources().getDisplayMetrics().density;
            this.inset = Math.round(5 * d);
            this.thumbSize = Math.round(48 * d);

            GradientDrawable track = new GradientDrawable();
            track.setCornerRadius(99 * d);
            track.setColor(0x16FFFFFF);
            track.setStroke(Math.max(1, Math.round(d)), 0x2EFFFFFF);
            setBackground(track);

            label = new TextView(context);
            label.setText(R.string.orvi_music_slide_unlock);
            label.setTypeface(font);
            label.setTextSize(14);
            label.setTextColor(0xFFDCE6F2);
            label.setLetterSpacing(0.03f);
            label.setGravity(Gravity.CENTER);
            LayoutParams labelLp = new LayoutParams(-1, -1);
            labelLp.leftMargin = thumbSize;
            labelLp.rightMargin = Math.round(16 * d);
            addView(label, labelLp);

            thumb = new ImageView(context);
            GradientDrawable thumbBg = new GradientDrawable();
            thumbBg.setShape(GradientDrawable.OVAL);
            thumbBg.setColor(SQUIRCLE_FILL);
            thumb.setBackground(thumbBg);
            thumb.setImageResource(R.drawable.ic_player_unlocked);
            thumb.setColorFilter(DARK_ICON);
            thumb.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            int p = Math.round(13 * d);
            thumb.setPadding(p, p, p, p);
            thumb.setElevation(4 * d);
            LayoutParams thumbLp = new LayoutParams(thumbSize, thumbSize, Gravity.START | Gravity.CENTER_VERTICAL);
            thumbLp.leftMargin = inset;
            addView(thumb, thumbLp);

            setContentDescription(context.getString(R.string.orvi_music_slide_unlock));
            setClickable(true);
            setFocusable(true);
        }

        private float maxTravel() {
            return Math.max(1f, getWidth() - thumbSize - inset * 2);
        }

        private void applyFraction(float fraction) {
            currentFraction = clampProgress(fraction);
            thumb.setTranslationX(currentFraction * maxTravel());
            label.setAlpha(Math.max(0f, 1f - currentFraction * 1.6f));
        }

        void reset(boolean animate) {
            if (spring != null) {
                spring.cancel();
                spring = null;
            }
            if (!animate || currentFraction == 0f) {
                applyFraction(0f);
                return;
            }
            spring = ValueAnimator.ofFloat(currentFraction, 0f);
            spring.setDuration(220);
            spring.setInterpolator(new DecelerateInterpolator());
            spring.addUpdateListener(a -> applyFraction((float) a.getAnimatedValue()));
            spring.start();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (event.getX() <= thumbSize + inset * 3) {
                        if (spring != null) spring.cancel();
                        dragging = true;
                        startX = event.getX() - currentFraction * maxTravel();
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                        return true;
                    }
                    return false;
                case MotionEvent.ACTION_MOVE:
                    if (!dragging) return false;
                    float fraction = (event.getX() - startX) / maxTravel();
                    applyFraction(fraction);
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!dragging) return false;
                    dragging = false;
                    if (reachedUnlock(currentFraction)) {
                        applyFraction(1f);
                        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                        onUnlock.run();
                    } else {
                        reset(true);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    reset(true);
                    return true;
                default:
                    return super.onTouchEvent(event);
            }
        }

        @Override
        public boolean performClick() {
            super.performClick();
            onUnlock.run();
            return true;
        }
    }
}
