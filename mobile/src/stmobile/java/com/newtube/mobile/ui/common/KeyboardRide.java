package com.newtube.mobile.ui.common;

import android.view.View;
import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsAnimationCompat;
import androidx.core.view.WindowInsetsCompat;
import java.util.List;

/** Keeps scroll content visible above animated IME, without moving the top search bar. */
public final class KeyboardRide {
    private KeyboardRide() {}

    public static int bottom(int ime, int bars) { return Math.max(0, Math.max(ime, bars)); }

    private static int bottom(WindowInsetsCompat insets) {
        return bottom(insets.getInsets(WindowInsetsCompat.Type.ime()).bottom,
                insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom);
    }

    public static void attachPadding(@NonNull View view) {
        final int base = view.getPaddingBottom();
        final boolean[] animating = {false};
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            if (!animating[0]) apply(v, base + bottom(insets));
            return insets;
        });
        if (BatterySaver.animationsEnabled(view.getContext())) {
            ViewCompat.setWindowInsetsAnimationCallback(view, new WindowInsetsAnimationCompat.Callback(
                    WindowInsetsAnimationCompat.Callback.DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                @Override public void onPrepare(@NonNull WindowInsetsAnimationCompat animation) {
                    if ((animation.getTypeMask() & WindowInsetsCompat.Type.ime()) != 0) animating[0] = true;
                }
                @NonNull @Override public WindowInsetsCompat onProgress(@NonNull WindowInsetsCompat insets,
                        @NonNull List<WindowInsetsAnimationCompat> running) {
                    if (animating[0]) apply(view, base + bottom(insets));
                    return insets;
                }
                @Override public void onEnd(@NonNull WindowInsetsAnimationCompat animation) {
                    if ((animation.getTypeMask() & WindowInsetsCompat.Type.ime()) == 0) return;
                    animating[0] = false;
                    WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(view);
                    if (insets != null) apply(view, base + bottom(insets));
                }
            });
        }
        ViewCompat.requestApplyInsets(view);
    }

    private static void apply(View v, int bottom) {
        if (v.getPaddingBottom() != bottom) v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), bottom);
    }
}
