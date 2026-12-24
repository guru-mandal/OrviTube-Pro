package com.newtube.mobile.ui.common;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.util.ArrayList;
import java.util.List;

/** Local-only persistent pins, separate from account playlists and history. */
public final class PinnedVideos {
    private PinnedVideos() {}
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("orvi_pinned_videos", Context.MODE_PRIVATE);
    }
    public static String snapshot(Context c) { return prefs(c).getString("items", "[]"); }
    private static JSONArray parse(String raw) {
        try { return new JSONArray(raw); } catch (JSONException e) { return new JSONArray(); }
    }
    public static boolean canPin(Video v) {
        return v != null && !TextUtils.isEmpty(v.videoId) && !v.isPendingDownload();
    }
    public static boolean contains(Context c, String id) {
        if (TextUtils.isEmpty(id)) return false;
        JSONArray items = parse(snapshot(c));
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item != null && id.equals(item.optString("id"))) return true;
        }
        return false;
    }
    public static synchronized boolean toggle(Context c, Video v) {
        if (!canPin(v)) return false;
        JSONArray old = parse(snapshot(c)), next = new JSONArray();
        boolean found = contains(c, v.videoId);
        if (!found) {
            try {
                JSONObject item = new JSONObject();
                item.put("id", v.videoId);
                item.put("title", v.getTitle());
                item.put("author", v.getAuthor());
                item.put("channel", v.channelId);
                item.put("art", v.getCardImageUrl());
                item.put("short", v.belongsToShorts());
                next.put(item);
            } catch (JSONException ex) { return false; }
        }
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && !v.videoId.equals(item.optString("id"))) next.put(item);
        }
        prefs(c).edit().putString("items", next.toString()).apply();
        return !found;
    }
    public static List<Video> videos(String raw) {
        List<Video> result = new ArrayList<>();
        JSONArray items = parse(raw);
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null || TextUtils.isEmpty(item.optString("id"))) continue;
            Video v = Video.from(item.optString("id"));
            v.title = item.optString("title", v.videoId);
            v.author = item.optString("author", null);
            v.channelId = item.optString("channel", null);
            v.cardImageUrl = item.optString("art", null);
            v.isShorts = item.optBoolean("short");
            result.add(v);
        }
        return result;
    }
}
