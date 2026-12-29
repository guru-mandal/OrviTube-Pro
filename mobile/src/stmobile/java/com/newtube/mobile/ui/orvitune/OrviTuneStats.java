package com.newtube.mobile.ui.orvitune;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * On-device listening stats for OrviTune. Respects watch-history settings and private playback.
 * Nothing is ever uploaded or synced off the device.
 */
public final class OrviTuneStats {
    private static final String PREFS = "orvitune_stats";
    private static final int MAX_SONGS = 200;
    private static final int MAX_ARTISTS = 100;
    private static final long MAX_DELTA_MS = 30_000L;

    @Nullable
    private static String sLastId;
    private static long sLastPosMs;
    private static long sLastWallMs;
    private static boolean sLastPlaying;

    static final class Entry {
        final String label;
        final String subtitle;
        final int plays;
        final long ms;

        Entry(String label, String subtitle, int plays, long ms) {
            this.label = label;
            this.subtitle = subtitle;
            this.plays = plays;
            this.ms = ms;
        }
    }

    private OrviTuneStats() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Pure helper: returns safe listened delta ms for a playback tick (clamped to avoid seeks). */
    static long safeDelta(long prevPosMs, long curPosMs, long wallDeltaMs, boolean wasPlaying) {
        if (!wasPlaying || wallDeltaMs <= 0 || curPosMs <= prevPosMs) {
            return 0L;
        }
        long posDelta = curPosMs - prevPosMs;
        // Ignore seek jumps larger than elapsed wall time (+2s slack for buffering/speed).
        if (posDelta > wallDeltaMs * 3L + 2_000L) {
            return 0L;
        }
        return Math.min(posDelta, MAX_DELTA_MS);
    }

    /** Formats listening time concisely (e.g., "12m", "2h 15m", "< 1m"). */
    public static String formatDuration(long ms) {
        long minutes = Math.max(0L, ms / 60_000L);
        if (minutes == 0L) {
            return ms > 0 ? "< 1m" : "0m";
        }
        long hours = minutes / 60L;
        long rem = minutes % 60L;
        if (hours == 0L) {
            return rem + "m";
        }
        return rem == 0L ? hours + "h" : String.format(Locale.US, "%dh %dm", hours, rem);
    }

    public static void record(@NonNull Context context, @NonNull Video video, long positionMs, boolean playing) {
        if (video.videoId == null || video.isLive || video.incognito
                || !GeneralData.instance(context).isHistorySaved()) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        boolean isNewSong = !video.videoId.equals(sLastId);
        long delta = isNewSong ? 0L : safeDelta(sLastPosMs, positionMs, now - sLastWallMs, sLastPlaying);
        sLastId = video.videoId;
        sLastPosMs = Math.max(0L, positionMs);
        sLastWallMs = now;
        sLastPlaying = playing;

        if (!isNewSong && delta <= 0L) {
            return;
        }

        SharedPreferences p = prefs(context);
        long totalMs = p.getLong("total_ms", 0L) + delta;
        int totalPlays = p.getInt("total_plays", 0) + (isNewSong ? 1 : 0);
        try {
            JSONObject songs = new JSONObject(p.getString("songs", "{}"));
            JSONObject s = songs.optJSONObject(video.videoId);
            if (s == null) {
                s = new JSONObject();
            }
            s.put("t", video.getTitle() != null ? video.getTitle() : "");
            s.put("a", video.getAuthor() != null ? video.getAuthor() : "");
            s.put("n", s.optInt("n", 0) + (isNewSong ? 1 : 0));
            s.put("ms", s.optLong("ms", 0L) + delta);
            songs.put(video.videoId, s);
            trim(songs, MAX_SONGS);

            JSONObject artists = new JSONObject(p.getString("artists", "{}"));
            String artistName = video.getAuthor() != null ? video.getAuthor().trim() : "";
            if (!artistName.isEmpty()) {
                JSONObject a = artists.optJSONObject(artistName);
                if (a == null) {
                    a = new JSONObject();
                }
                a.put("n", a.optInt("n", 0) + (isNewSong ? 1 : 0));
                a.put("ms", a.optLong("ms", 0L) + delta);
                artists.put(artistName, a);
                trim(artists, MAX_ARTISTS);
            }

            p.edit()
                    .putLong("total_ms", totalMs)
                    .putInt("total_plays", totalPlays)
                    .putString("songs", songs.toString())
                    .putString("artists", artists.toString())
                    .apply();
        } catch (JSONException ignored) {
        }
    }

    private static void trim(JSONObject map, int max) {
        if (map.length() <= max) return;
        List<String> keys = new ArrayList<>();
        for (Iterator<String> it = map.keys(); it.hasNext(); ) {
            keys.add(it.next());
        }
        Collections.sort(keys, (a, b) -> {
            JSONObject oa = map.optJSONObject(a);
            JSONObject ob = map.optJSONObject(b);
            long ma = oa != null ? oa.optLong("ms", 0L) : 0L;
            long mb = ob != null ? ob.optLong("ms", 0L) : 0L;
            return Long.compare(ma, mb);
        });
        int remove = map.length() - max;
        for (int i = 0; i < remove; i++) {
            map.remove(keys.get(i));
        }
    }

    static List<Entry> topEntries(JSONObject map, boolean isSongs, int limit) {
        List<Entry> list = new ArrayList<>();
        for (Iterator<String> it = map.keys(); it.hasNext(); ) {
            String key = it.next();
            JSONObject o = map.optJSONObject(key);
            if (o == null) continue;
            String label = isSongs ? o.optString("t", key) : key;
            String sub = isSongs ? o.optString("a", "") : "";
            list.add(new Entry(label, sub, o.optInt("n", 0), o.optLong("ms", 0L)));
        }
        Collections.sort(list, (a, b) -> {
            int cmp = Long.compare(b.ms, a.ms);
            return cmp != 0 ? cmp : Integer.compare(b.plays, a.plays);
        });
        return list.size() > limit ? list.subList(0, limit) : list;
    }

    public static String summary(@NonNull Context context) {
        SharedPreferences p = prefs(context);
        long ms = p.getLong("total_ms", 0L);
        int plays = p.getInt("total_plays", 0);
        if (plays == 0 && ms == 0L) {
            return context.getString(R.string.orvi_stats_summary);
        }
        return formatDuration(ms) + " · " + context.getString(R.string.orvi_stats_plays_fmt, plays);
    }

    public static void clear(@NonNull Context context) {
        prefs(context).edit().clear().apply();
        sLastId = null;
        sLastPosMs = 0L;
        sLastWallMs = 0L;
        sLastPlaying = false;
    }

    public static void show(@NonNull Activity activity) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        SharedPreferences p = prefs(activity);
        long totalMs = p.getLong("total_ms", 0L);
        int totalPlays = p.getInt("total_plays", 0);
        List<Entry> songs;
        List<Entry> artists;
        try {
            songs = topEntries(new JSONObject(p.getString("songs", "{}")), true, 5);
            artists = topEntries(new JSONObject(p.getString("artists", "{}")), false, 5);
        } catch (JSONException e) {
            songs = Collections.emptyList();
            artists = Collections.emptyList();
        }

        Typeface bold = loadFont(activity, R.font.app_fraunces_black, Typeface.DEFAULT_BOLD);
        Typeface medium = loadFont(activity, R.font.app_fraunces_medium, Typeface.DEFAULT);
        Typeface regular = loadFont(activity, R.font.app_fraunces, Typeface.DEFAULT);

        BottomSheetDialog sheet = new BottomSheetDialog(activity);
        ScrollView scroll = new ScrollView(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(activity, 20);
        root.setPadding(pad, pad, pad, dp(activity, 28));
        root.setBackgroundColor(0xFF0E1420);

        TextView heading = text(activity, activity.getString(R.string.orvi_stats_title), bold, 24, 0xFFF8FAFC);
        root.addView(heading);

        // Summary KPI row
        LinearLayout kpis = new LinearLayout(activity);
        kpis.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams kpiLp = new LinearLayout.LayoutParams(-1, -2);
        kpiLp.topMargin = dp(activity, 16);
        kpis.addView(kpiCard(activity, formatDuration(totalMs), activity.getString(R.string.orvi_stats_total_time), bold, medium),
                weighted(activity, 0, dp(activity, 6)));
        kpis.addView(kpiCard(activity, String.valueOf(totalPlays), activity.getString(R.string.orvi_stats_total_plays), bold, medium),
                weighted(activity, dp(activity, 6), 0));
        root.addView(kpis, kpiLp);

        if (songs.isEmpty() && artists.isEmpty()) {
            TextView empty = text(activity, activity.getString(R.string.orvi_stats_empty), regular, 14, 0xFFB4C3D6);
            empty.setPadding(0, dp(activity, 24), 0, dp(activity, 16));
            root.addView(empty);
        } else {
            if (!songs.isEmpty()) {
                addSection(root, activity, activity.getString(R.string.orvi_stats_top_songs), songs, medium, regular);
            }
            if (!artists.isEmpty()) {
                addSection(root, activity, activity.getString(R.string.orvi_stats_top_artists), artists, medium, regular);
            }
        }

        if (totalPlays > 0 || totalMs > 0L) {
            Button shareBtn = new Button(activity);
            shareBtn.setText(R.string.orvi_stats_share);
            shareBtn.setTypeface(medium);
            shareBtn.setAllCaps(false);
            shareBtn.setTextColor(0xFF0C1420);
            GradientDrawable shareBg = new GradientDrawable();
            shareBg.setCornerRadius(dp(activity, 99));
            shareBg.setColor(0xFFBBD8EB);
            shareBtn.setBackground(shareBg);
            final List<Entry> shareSongs = songs;
            final List<Entry> shareArtists = artists;
            shareBtn.setOnClickListener(v -> shareCard(activity, totalMs, totalPlays, shareSongs, shareArtists, bold, medium, regular));
            LinearLayout.LayoutParams shareLp = new LinearLayout.LayoutParams(-1, dp(activity, 46));
            shareLp.topMargin = dp(activity, 22);
            root.addView(shareBtn, shareLp);

            Button clearBtn = new Button(activity);
            clearBtn.setText(R.string.orvi_stats_clear);
            clearBtn.setTypeface(medium);
            clearBtn.setAllCaps(false);
            clearBtn.setTextColor(0xFFEAF1F8);
            GradientDrawable btnBg = new GradientDrawable();
            btnBg.setCornerRadius(dp(activity, 99));
            btnBg.setColor(0x18FFFFFF);
            btnBg.setStroke(Math.max(1, dp(activity, 1)), 0x26FFFFFF);
            clearBtn.setBackground(btnBg);
            clearBtn.setOnClickListener(v -> {
                clear(activity);
                Toast.makeText(activity, R.string.orvi_stats_cleared, Toast.LENGTH_SHORT).show();
                sheet.dismiss();
            });
            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(-1, dp(activity, 46));
            btnLp.topMargin = dp(activity, 10);
            root.addView(clearBtn, btnLp);
        }

        scroll.addView(root);
        sheet.setContentView(scroll);
        sheet.show();
    }

    private static void shareCard(Activity activity, long totalMs, int totalPlays,
                                  List<Entry> songs, List<Entry> artists,
                                  Typeface bold, Typeface medium, Typeface regular) {
        try {
            android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(1080, 1350, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
            android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            p.setColor(0xFF090E17);
            canvas.drawRect(0, 0, 1080, 1350, p);
            p.setShader(new android.graphics.RadialGradient(180, 150, 900,
                    new int[] {0xD82E5E92, 0x442E5E92, 0x00090E17}, new float[] {0f, 0.5f, 1f},
                    android.graphics.Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, 1080, 1350, p);
            p.setShader(new android.graphics.RadialGradient(980, 480, 820,
                    new int[] {0xBA472968, 0x33472968, 0x00090E17}, new float[] {0f, 0.5f, 1f},
                    android.graphics.Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, 1080, 1350, p);
            p.setShader(null);

            p.setTypeface(medium);
            p.setTextSize(34);
            p.setColor(0xFFC2CFE0);
            canvas.drawText("OrviTune · Listening Stats", 84, 128, p);

            p.setTypeface(bold);
            p.setTextSize(108);
            p.setColor(0xFF7EC8F2);
            canvas.drawText(formatDuration(totalMs), 84, 286, p);

            p.setTypeface(medium);
            p.setTextSize(38);
            p.setColor(0xFFF0F5FA);
            canvas.drawText(activity.getString(R.string.orvi_stats_plays_fmt, totalPlays), 84, 348, p);

            float y = 456;
            if (!songs.isEmpty()) {
                p.setTypeface(medium);
                p.setTextSize(30);
                p.setColor(0xFF9FB0C7);
                canvas.drawText(activity.getString(R.string.orvi_stats_top_songs).toUpperCase(Locale.ROOT), 84, y, p);
                y += 56;
                for (int i = 0; i < Math.min(5, songs.size()); i++) {
                    Entry e = songs.get(i);
                    p.setTypeface(medium);
                    p.setTextSize(36);
                    p.setTextAlign(android.graphics.Paint.Align.LEFT);
                    p.setColor(0xFF7EC8F2);
                    canvas.drawText((i + 1) + ".", 84, y, p);
                    p.setColor(0xFFF8FAFC);
                    String t = fitText(e.label, p, 690f);
                    canvas.drawText(t, 146, y, p);
                    p.setTypeface(regular);
                    p.setTextSize(30);
                    p.setTextAlign(android.graphics.Paint.Align.RIGHT);
                    p.setColor(0xFFB4C3D6);
                    canvas.drawText(formatDuration(e.ms), 996, y, p);
                    y += 68;
                }
                y += 30;
            }
            if (!artists.isEmpty()) {
                p.setTypeface(medium);
                p.setTextSize(30);
                p.setTextAlign(android.graphics.Paint.Align.LEFT);
                p.setColor(0xFF9FB0C7);
                canvas.drawText(activity.getString(R.string.orvi_stats_top_artists).toUpperCase(Locale.ROOT), 84, y, p);
                y += 56;
                for (int i = 0; i < Math.min(5, artists.size()); i++) {
                    Entry e = artists.get(i);
                    p.setTypeface(medium);
                    p.setTextSize(36);
                    p.setTextAlign(android.graphics.Paint.Align.LEFT);
                    p.setColor(0xFFF8FAFC);
                    String a = fitText((i + 1) + ".  " + e.label, p, 750f);
                    canvas.drawText(a, 84, y, p);
                    p.setTypeface(regular);
                    p.setTextSize(30);
                    p.setTextAlign(android.graphics.Paint.Align.RIGHT);
                    p.setColor(0xFFB4C3D6);
                    canvas.drawText(formatDuration(e.ms), 996, y, p);
                    y += 62;
                }
            }

            final android.content.Context app = activity.getApplicationContext();
            final String shareTitle = activity.getString(R.string.orvi_stats_share);
            new Thread(() -> {
                java.io.File out = new java.io.File(app.getCacheDir(), "orvitune_stats_card.png");
                try (java.io.FileOutputStream fos = new java.io.FileOutputStream(out)) {
                    bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 95, fos);
                } catch (Exception e) {
                    bmp.recycle();
                    activity.runOnUiThread(() -> Toast.makeText(app, R.string.orvi_stats_share_failed, Toast.LENGTH_SHORT).show());
                    return;
                }
                bmp.recycle();
                activity.runOnUiThread(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    try {
                        android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(
                                activity, activity.getPackageName() + ".update_provider", out);
                        android.content.Intent send = new android.content.Intent(android.content.Intent.ACTION_SEND)
                                .setType("image/png")
                                .putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        activity.startActivity(android.content.Intent.createChooser(send, shareTitle));
                    } catch (Exception e) {
                        Toast.makeText(app, R.string.orvi_stats_share_failed, Toast.LENGTH_SHORT).show();
                    }
                });
            }, "orvi-stats-share").start();
        } catch (Exception e) {
            Toast.makeText(activity, R.string.orvi_stats_share_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private static String fitText(String value, android.graphics.Paint paint, float maxWidth) {
        if (value == null) return "";
        if (paint.measureText(value) <= maxWidth) return value;
        int end = value.length();
        while (end > 0) {
            int cp = value.codePointBefore(end);
            end -= Character.charCount(cp);
            String candidate = value.substring(0, end) + "…";
            if (paint.measureText(candidate) <= maxWidth) return candidate;
        }
        return "…";
    }

    private static View kpiCard(Context c, String value, String label, Typeface bold, Typeface medium) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(c, 18));
        bg.setColor(0x18FFFFFF);
        bg.setStroke(Math.max(1, dp(c, 1)), 0x26FFFFFF);
        card.setBackground(bg);
        card.addView(text(c, value, bold, 26, 0xFF7EC8F2));
        TextView lbl = text(c, label, medium, 12, 0xFFC2CFE0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = dp(c, 2);
        card.addView(lbl, lp);
        return card;
    }

    private static void addSection(LinearLayout root, Context c, String heading, List<Entry> items,
                                   Typeface medium, Typeface regular) {
        TextView h = text(c, heading, medium, 13, 0xFFB4C3D6);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(-1, -2);
        hLp.topMargin = dp(c, 20);
        hLp.bottomMargin = dp(c, 8);
        root.addView(h, hLp);
        for (int i = 0; i < items.size(); i++) {
            Entry e = items.get(i);
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
            GradientDrawable rowBg = new GradientDrawable();
            rowBg.setCornerRadius(dp(c, 14));
            rowBg.setColor(0x12FFFFFF);
            row.setBackground(rowBg);

            TextView rank = text(c, String.valueOf(i + 1), medium, 14, 0xFF7EC8F2);
            rank.setMinWidth(dp(c, 24));
            row.addView(rank);

            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView title = text(c, e.label, medium, 14, 0xFFF8FAFC);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(title);
            if (!e.subtitle.isEmpty()) {
                TextView sub = text(c, e.subtitle, regular, 12, 0xFF9FB0C7);
                sub.setSingleLine(true);
                sub.setEllipsize(TextUtils.TruncateAt.END);
                col.addView(sub);
            }
            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, -2, 1f);
            colLp.setMarginEnd(dp(c, 8));
            row.addView(col, colLp);

            TextView meta = text(c, formatDuration(e.ms), medium, 12, 0xFFC2CFE0);
            meta.setFontFeatureSettings("tnum");
            row.addView(meta);

            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(-1, -2);
            rLp.bottomMargin = dp(c, 6);
            root.addView(row, rLp);
        }
    }

    private static LinearLayout.LayoutParams weighted(Context c, int start, int end) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMarginStart(start);
        lp.setMarginEnd(end);
        return lp;
    }

    private static TextView text(Context c, String value, Typeface tf, int sp, int color) {
        TextView view = new TextView(c);
        view.setText(value);
        view.setTypeface(tf);
        view.setTextSize(sp);
        view.setTextColor(color);
        return view;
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
