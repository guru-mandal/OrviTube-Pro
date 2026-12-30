package com.newtube.mobile.ui.playback;

import android.app.PendingIntent;
import android.app.RemoteAction;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.Build;
import java.util.HashMap;
import java.util.Map;

import androidx.annotation.RequiresApi;
import androidx.media3.common.C;
import androidx.media3.common.Player;

import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** Shared seek actions for both ways of entering Android's floating video window. */
final class PopupSeek {
    static final int SLOT_AUDIO = 0;
    static final int SLOT_PREV = 1;
    static final int SLOT_SEEK_BACK = 2;
    static final int SLOT_PLAY_PAUSE = 3;
    static final int SLOT_SEEK_FORWARD = 4;
    static final int SLOT_NEXT = 5;

    private static final Map<Integer, Icon> ICONS = new HashMap<>();

    private PopupSeek() {}

    /**
     * Picks the best combination of PiP controls allowed by {@code maxActions}:
     * 6+ shows Audio, Prev, Seek back, Play/Pause, Seek forward, and Next together;
     * 5 shows Seek + Next with either Audio or Prev;
     * 4 shows Audio, Play/Pause, and either Seek or Prev/Next;
     * 3 shows Play/Pause (or Audio) with either Seek or Prev/Next.
     */
    static int[] slots(int maxActions, boolean timeSeek, boolean audioFirst) {
        if (!timeSeek) {
            if (maxActions >= 4) {
                return new int[] {SLOT_AUDIO, SLOT_PREV, SLOT_PLAY_PAUSE, SLOT_NEXT};
            }
            return new int[] {SLOT_PREV, audioFirst ? SLOT_AUDIO : SLOT_PLAY_PAUSE, SLOT_NEXT};
        }
        if (maxActions >= 6) {
            return new int[] {SLOT_AUDIO, SLOT_PREV, SLOT_SEEK_BACK, SLOT_PLAY_PAUSE, SLOT_SEEK_FORWARD, SLOT_NEXT};
        }
        if (maxActions == 5) {
            return audioFirst
                    ? new int[] {SLOT_AUDIO, SLOT_SEEK_BACK, SLOT_PLAY_PAUSE, SLOT_SEEK_FORWARD, SLOT_NEXT}
                    : new int[] {SLOT_PREV, SLOT_SEEK_BACK, SLOT_PLAY_PAUSE, SLOT_SEEK_FORWARD, SLOT_NEXT};
        }
        if (maxActions == 4) {
            return new int[] {SLOT_AUDIO, SLOT_SEEK_BACK, SLOT_PLAY_PAUSE, SLOT_SEEK_FORWARD};
        }
        return new int[] {SLOT_SEEK_BACK, audioFirst ? SLOT_AUDIO : SLOT_PLAY_PAUSE, SLOT_SEEK_FORWARD};
    }

    static int seconds(Context context) {
        return Math.max(1, stepMs(context) / 1000);
    }

    private static int stepMs(Context context) {
        int selected = PlayerData.instance(context).getSeekIncrementMs();
        return selected > 0 ? selected : 10_000;
    }

    static boolean canSeek(Player player) {
        return player != null && player.isCurrentMediaItemSeekable()
                && player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                && !player.isPlayingAd() && player.getPlaybackState() != Player.STATE_IDLE
                && player.getDuration() != C.TIME_UNSET && player.getDuration() > 0;
    }

    /** Clamp at the start/end of the same media item, never navigate the queue. */
    static long destination(long position, long duration, int stepMs, boolean forward) {
        if (duration <= 0 || stepMs <= 0) return Math.max(0, position);
        long current = Math.max(0, Math.min(position, duration));
        return forward ? current + Math.min((long) stepMs, duration - current)
                : current - Math.min((long) stepMs, current);
    }

    static void seek(Context context, Player player, boolean forward) {
        if (!canSeek(player)) return;
        int step = stepMs(context);
        long current = player.getCurrentPosition();
        long target = destination(current, player.getDuration(), step, forward);
        if (target != current) player.seekTo(target);
    }

    @RequiresApi(Build.VERSION_CODES.O)
    static RemoteAction action(Context context, Player player, boolean forward,
                               String broadcastAction, int requestCode) {
        int seconds = seconds(context);
        String label = context.getString(forward
                ? R.string.mobile_pip_seek_forward : R.string.mobile_pip_seek_back, seconds);
        PendingIntent intent = PendingIntent.getBroadcast(context, requestCode,
                new Intent(broadcastAction).setPackage(context.getPackageName()),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        RemoteAction action = new RemoteAction(icon(seconds, forward), label, label, intent);
        action.setEnabled(canSeek(player));
        return action;
    }

    /** Monochrome circular-arrow icon, with the actual configured time inside it. */
    @RequiresApi(Build.VERSION_CODES.O)
    private static synchronized Icon icon(int seconds, boolean forward) {
        int key = seconds * 2 + (forward ? 1 : 0);
        Icon existing = ICONS.get(key);
        if (existing != null) return existing;
        Bitmap bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.WHITE);
        paint.setStrokeWidth(4.8f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        // Rotate the curved arrow in opposite directions; keep the number upright.
        canvas.save();
        if (!forward) canvas.scale(-1f, 1f, 32f, 32f);
        canvas.drawArc(new RectF(10f, 10f, 54f, 54f), -75f, 300f, false, paint);
        paint.setStyle(Paint.Style.FILL);
        Path arrow = new Path();
        arrow.moveTo(12f, 10f);
        arrow.lineTo(12f, 27f);
        arrow.lineTo(29f, 15f);
        arrow.close();
        canvas.drawPath(arrow, paint);
        canvas.restore();
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextSize(seconds > 99 ? 18f : 26f);
        paint.setTextAlign(Paint.Align.CENTER);
        float y = 35f - (paint.ascent() + paint.descent()) / 2f;
        canvas.drawText(Integer.toString(seconds), 32f, y, paint);
        Icon icon = Icon.createWithBitmap(bitmap);
        if (ICONS.size() >= 20) ICONS.clear();
        ICONS.put(key, icon);
        return icon;
    }
}
