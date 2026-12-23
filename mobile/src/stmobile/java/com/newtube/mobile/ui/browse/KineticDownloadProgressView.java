package com.newtube.mobile.ui.browse;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.common.BatterySaver;

/** Matte segmented download overlay. All progress and completion come from the registry. */
public final class KineticDownloadProgressView extends View {
    private static final int SEGMENTS = 26;
    private static final int MATTE = 0xff1c1d21;
    private static final int BORDER = 0xff45464c;
    private static final int INACTIVE = 0xff3b3d43;
    private static final int FOREGROUND = 0xfff1f2f4;
    private static final int GREEN = 0xff79dc9c;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
    @Nullable private String downloadId;
    private String label = "";
    @Nullable private String speed;
    private boolean active;
    private boolean complete;
    private boolean frost;
    private int target = -1;
    private float progress = -1f;
    private float morph;
    @Nullable private ValueAnimator animator;
    private final Runnable hideCompletion = this::reset;

    public KineticDownloadProgressView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    private boolean canAnimate() {
        return isAttachedToWindow() && !BatterySaver.lite()
                && BatterySaver.animationsEnabled(getContext());
    }

    void showProgress(String id, int percent, String label, @Nullable String speed, boolean frost) {
        boolean same = active && id.equals(downloadId);
        if (!same) reset();
        this.downloadId = id;
        this.label = label;
        this.speed = speed;
        this.frost = frost;
        active = true;
        setVisibility(VISIBLE);
        setContentDescription(speed == null ? label : label + ", " + speed);
        int next = percent < 0 ? -1 : Math.min(100, percent);
        if (!same || next < 0 || target < 0 || next < target || !canAnimate()) {
            stopAnimator();
            progress = next;
        } else if (next != target) {
            stopAnimator();
            animator = ValueAnimator.ofFloat(progress, next);
            animator.setDuration(220);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(value -> {
                progress = (float) value.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }
        target = next;
        invalidate();
    }

    void finish(@Nullable String id, boolean done) {
        if (complete && done && id != null && id.equals(downloadId)) return;
        if (!active || !done || id == null || !id.equals(downloadId) || !isAttachedToWindow()) {
            reset();
            return;
        }
        stopAnimator();
        active = false;
        complete = true;
        frost = false;
        progress = 100f;
        label = getResources().getString(R.string.mobile_download_done);
        speed = null;
        setContentDescription(label);
        morph = 1f;
        if (canAnimate()) {
            morph = 0f;
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(350);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(value -> {
                morph = (float) value.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }
        postDelayed(hideCompletion, 950);
        invalidate();
    }

    void reset() {
        stopAnimator();
        removeCallbacks(hideCompletion);
        downloadId = null;
        active = false;
        complete = false;
        target = -1;
        progress = -1f;
        setContentDescription(null);
        setVisibility(GONE);
    }

    private void stopAnimator() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    @Override protected void onDetachedFromWindow() {
        stopAnimator();
        if (complete) reset();
        else progress = target;
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!active && !complete) return;
        if (active) canvas.drawColor(frost ? 0x59000000 : 0x45000000);
        float density = getResources().getDisplayMetrics().density;
        float scale = Math.min(Math.min(getWidth() * 0.78f / 234f,
                getHeight() * 0.82f / 84f), density * 1.2f);
        if (scale <= 0f) return;
        canvas.save();
        canvas.translate(getWidth() / 2f, getHeight() / 2f);
        canvas.scale(scale, scale);
        float transition = complete ? morph : 0f;
        float w = 234f - 76f * transition;
        float h = 84f - 30f * transition;
        rect.set(-w / 2f, -h / 2f, w / 2f, h / 2f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(MATTE);
        canvas.drawRoundRect(rect, 29f - 2f * transition, 29f - 2f * transition, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1f);
        paint.setColor(BORDER);
        canvas.drawRoundRect(rect, 29f - 2f * transition, 29f - 2f * transition, paint);
        paint.setStyle(Paint.Style.FILL);
        if (complete) {
            if (transition < 0.5f) {
                drawProgress(canvas, "100%", null, 1f - 2f * transition);
            } else {
                drawCompletion(canvas, Math.min(1f, (transition - 0.5f) * 2f));
            }
        } else {
            drawProgress(canvas, label, speed, 1f);
        }
        canvas.restore();
    }

    private void drawProgress(Canvas canvas, String head, @Nullable String rate, float opacity) {
        if (opacity <= 0f) return;
        paint.setColor(FOREGROUND);
        paint.setAlpha(Math.round(255 * opacity));
        if (rate == null) {
            drawText(canvas, head, 0f, -11f, 28f, 190f, medium, Paint.Align.CENTER);
        } else {
            drawText(canvas, head, -98f, -11f, 28f, 110f, medium, Paint.Align.LEFT);
            drawText(canvas, rate, 98f, -11f, 13f, 83f, regular, Paint.Align.RIGHT);
        }
        float pitch = 7.56f;
        float start = -((SEGMENTS - 1) * pitch + 5.4f) / 2f;
        float units = Math.max(0f, progress) * SEGMENTS / 100f;
        for (int i = 0; i < SEGMENTS; i++) {
            float x = start + i * pitch;
            paint.setColor(INACTIVE);
            paint.setAlpha(Math.round(255 * opacity));
            canvas.drawRoundRect(x, 11f, x + 5.4f, 24f, 2.7f, 2.7f, paint);
            float fill = Math.max(0f, Math.min(1f, units - i));
            if (fill > 0f) {
                paint.setColor(FOREGROUND);
                paint.setAlpha(Math.round(255 * opacity));
                canvas.drawRoundRect(x, 24f - 13f * fill, x + 5.4f, 24f,
                        2.7f, Math.min(2.7f, 6.5f * fill), paint);
            }
        }
        paint.setAlpha(255);
    }

    private void drawCompletion(Canvas canvas, float opacity) {
        if (opacity <= 0f) return;
        paint.setColor(GREEN);
        paint.setAlpha(Math.round(255 * opacity));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawCircle(-53f, 0f, 12f, paint);
        canvas.drawLine(-59f, 0f, -55f, 4f, paint);
        canvas.drawLine(-55f, 4f, -47f, -4f, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(FOREGROUND);
        paint.setAlpha(Math.round(255 * opacity));
        drawText(canvas, label, -33f, 0f, 15f, 96f, medium, Paint.Align.LEFT);
        paint.setAlpha(255);
    }

    private void drawText(Canvas canvas, String text, float x, float y, float size, float maxWidth,
                          Typeface font, Paint.Align align) {
        paint.setTypeface(font);
        paint.setTextAlign(align);
        paint.setTextSize(size);
        float width = paint.measureText(text);
        if (width > maxWidth) paint.setTextSize(size * maxWidth / width);
        Paint.FontMetrics metrics = paint.getFontMetrics();
        canvas.drawText(text, x, y - (metrics.ascent + metrics.descent) / 2f, paint);
    }
}
