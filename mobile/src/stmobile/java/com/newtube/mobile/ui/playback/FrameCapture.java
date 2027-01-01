package com.newtube.mobile.ui.playback;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.PixelCopy;
import android.view.SurfaceView;
import android.view.TextureView;
import android.view.View;

import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.common.MobileSnackbar;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Locale;

/**
 * ORVITUBE(frame-capture): saves the current video frame as a JPEG under Pictures/OrviTube.
 * Reads TextureView directly or uses PixelCopy on SurfaceView (API 26+); never blocks the UI thread.
 */
public final class FrameCapture {
    private static final int JPEG_QUALITY = 92;

    private FrameCapture() {
    }

    public static void capture(Activity activity, @Nullable View containerOrSurface,
                               @Nullable String videoId, long positionMs) {
        if (activity == null || activity.isFinishing() || containerOrSurface == null) {
            return;
        }
        View surface = findVideoSurface(containerOrSurface);
        if (surface == null || surface.getWidth() <= 0 || surface.getHeight() <= 0) {
            MobileSnackbar.show(activity, activity.getString(R.string.mobile_frame_save_failed));
            return;
        }
        String fileName = buildFileName(videoId, positionMs);

        if (surface instanceof TextureView) {
            Bitmap bitmap = ((TextureView) surface).getBitmap();
            if (bitmap == null) {
                MobileSnackbar.show(activity, activity.getString(R.string.mobile_frame_save_failed));
                return;
            }
            saveAsync(activity, bitmap, fileName);
            return;
        }

        if (surface instanceof SurfaceView && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Bitmap bitmap = Bitmap.createBitmap(surface.getWidth(), surface.getHeight(), Bitmap.Config.ARGB_8888);
            HandlerThread copyThread = new HandlerThread("OrviTubeFrameCopy");
            copyThread.start();
            Handler copyHandler = new Handler(copyThread.getLooper());
            try {
                PixelCopy.request((SurfaceView) surface, bitmap, result -> {
                    copyThread.quitSafely();
                    if (result == PixelCopy.SUCCESS) {
                        saveAsync(activity, bitmap, fileName);
                    } else {
                        bitmap.recycle();
                        new Handler(Looper.getMainLooper()).post(() -> {
                            if (!activity.isFinishing() && !activity.isDestroyed()) {
                                MobileSnackbar.show(activity, activity.getString(R.string.mobile_frame_save_failed));
                            }
                        });
                    }
                }, copyHandler);
            } catch (IllegalArgumentException e) {
                copyThread.quitSafely();
                bitmap.recycle();
                MobileSnackbar.show(activity, activity.getString(R.string.mobile_frame_save_failed));
            }
            return;
        }

        MobileSnackbar.show(activity, activity.getString(R.string.mobile_frame_save_failed));
    }

    @Nullable
    private static View findVideoSurface(View root) {
        if (root instanceof TextureView || root instanceof SurfaceView) {
            return root;
        }
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findVideoSurface(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    static String buildFileName(@Nullable String videoId, long positionMs) {
        String id = !TextUtils.isEmpty(videoId) ? videoId.replaceAll("[^a-zA-Z0-9_-]", "") : "frame";
        long totalSec = Math.max(0L, positionMs / 1000L);
        long min = totalSec / 60L;
        long sec = totalSec % 60L;
        return String.format(Locale.US, "OrviTube_%s_%02dm%02ds_%d.jpg", id, min, sec, System.currentTimeMillis() % 10000L);
    }

    private static void saveAsync(Activity activity, Bitmap bitmap, String fileName) {
        Context app = activity.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            boolean saved = writeBitmap(app, bitmap, fileName);
            bitmap.recycle();
            main.post(() -> {
                if (!activity.isFinishing() && !activity.isDestroyed()) {
                    MobileSnackbar.show(activity, saved
                            ? app.getString(R.string.mobile_frame_saved, fileName)
                            : app.getString(R.string.mobile_frame_save_failed));
                }
            });
        }, "OrviTubeFrameSave").start();
    }

    private static boolean writeBitmap(Context context, Bitmap bitmap, String fileName) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver resolver = context.getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/OrviTube");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
            Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                return false;
            }
            try (OutputStream out = resolver.openOutputStream(uri)) {
                if (out == null || !bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                    resolver.delete(uri, null, null);
                    return false;
                }
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                resolver.update(uri, values, null, null);
                return true;
            } catch (Exception e) {
                resolver.delete(uri, null, null);
                return false;
            }
        }

        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "OrviTube");
        if (!dir.exists() && !dir.mkdirs()) {
            return false;
        }
        File outFile = new File(dir, fileName);
        try (FileOutputStream out = new FileOutputStream(outFile)) {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                return false;
            }
            MediaScannerConnection.scanFile(context, new String[]{outFile.getAbsolutePath()}, new String[]{"image/jpeg"}, null);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
