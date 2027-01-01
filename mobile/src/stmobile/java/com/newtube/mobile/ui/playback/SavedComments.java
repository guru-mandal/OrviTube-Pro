package com.newtube.mobile.ui.playback;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * ORVITUBE(saved-comments): persists bookmarked comments locally so users can re-read useful
 * timestamps, tips, or quotes offline.
 */
public final class SavedComments {
    private static final String PREFS = "orvitube_saved_comments";
    private static final String KEY_ITEMS = "items_json";
    private static final int MAX_ITEMS = 250;

    public static final class SavedEntry {
        public final String key;
        public final String videoId;
        public final String author;
        public final String text;
        public final long savedAtMs;

        public SavedEntry(String key, String videoId, String author, String text, long savedAtMs) {
            this.key = key;
            this.videoId = videoId;
            this.author = author;
            this.text = text;
            this.savedAtMs = savedAtMs;
        }
    }

    private SavedComments() {
    }

    public static String makeKey(@Nullable String videoId, @Nullable String commentId,
                                 @Nullable String author, @Nullable String text) {
        String v = videoId != null ? videoId : "";
        if (!TextUtils.isEmpty(commentId)) {
            return v + "|" + commentId;
        }
        String a = author != null ? author.trim() : "";
        String t = text != null ? text.trim() : "";
        return v + "|" + a.hashCode() + "|" + t.hashCode();
    }

    public static boolean isSaved(Context context, String key) {
        List<SavedEntry> items = loadAll(context);
        for (SavedEntry e : items) {
            if (key.equals(e.key)) {
                return true;
            }
        }
        return false;
    }

    /** Toggles saved state; returns true if now saved, false if removed. */
    public static boolean toggle(Context context, String videoId, @Nullable String commentId,
                                 @Nullable String author, @Nullable String text) {
        String key = makeKey(videoId, commentId, author, text);
        List<SavedEntry> items = loadAll(context);
        for (int i = 0; i < items.size(); i++) {
            if (key.equals(items.get(i).key)) {
                items.remove(i);
                saveAll(context, items);
                return false;
            }
        }
        items.add(0, new SavedEntry(
                key,
                videoId != null ? videoId : "",
                author != null ? author.trim() : "",
                text != null ? text.trim() : "",
                System.currentTimeMillis()
        ));
        while (items.size() > MAX_ITEMS) {
            items.remove(items.size() - 1);
        }
        saveAll(context, items);
        return true;
    }

    public static List<SavedEntry> listForVideo(Context context, @Nullable String videoId) {
        List<SavedEntry> out = new ArrayList<>();
        String target = videoId != null ? videoId : "";
        for (SavedEntry e : loadAll(context)) {
            if (target.isEmpty() || target.equals(e.videoId)) {
                out.add(e);
            }
        }
        return out;
    }

    public static void remove(Context context, String key) {
        List<SavedEntry> items = loadAll(context);
        boolean changed = false;
        for (int i = items.size() - 1; i >= 0; i--) {
            if (key.equals(items.get(i).key)) {
                items.remove(i);
                changed = true;
            }
        }
        if (changed) {
            saveAll(context, items);
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static List<SavedEntry> loadAll(Context context) {
        List<SavedEntry> out = new ArrayList<>();
        String raw = prefs(context).getString(KEY_ITEMS, null);
        if (TextUtils.isEmpty(raw)) {
            return out;
        }
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String key = o.optString("k", "");
                if (key.isEmpty()) continue;
                out.add(new SavedEntry(
                        key,
                        o.optString("v", ""),
                        o.optString("a", ""),
                        o.optString("t", ""),
                        o.optLong("s", 0L)
                ));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    private static void saveAll(Context context, List<SavedEntry> items) {
        JSONArray arr = new JSONArray();
        for (SavedEntry e : items) {
            JSONObject o = new JSONObject();
            try {
                o.put("k", e.key);
                o.put("v", e.videoId);
                o.put("a", e.author);
                o.put("t", e.text);
                o.put("s", e.savedAtMs);
                arr.put(o);
            } catch (JSONException ignored) {
            }
        }
        prefs(context).edit().putString(KEY_ITEMS, arr.toString()).apply();
    }
}
