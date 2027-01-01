package com.newtube.mobile.ui.playback;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.EditText;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.common.MobileSnackbar;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * ORVITUBE(playlist-tools): save the current video queue as a local playlist and merge two or more
 * local playlists without duplicate video IDs.
 */
public final class LocalPlaylistTools {
    private static final String PREFS = "orvitube_local_playlists";
    private static final String KEY_MAP = "playlists_json";

    private LocalPlaylistTools() {
    }

    /** Pure helper: merges multiple video ID lists preserving first-seen order without duplicates. */
    public static List<String> mergeUnique(List<List<String>> lists) {
        Set<String> seen = new LinkedHashSet<>();
        if (lists != null) {
            for (List<String> list : lists) {
                if (list == null) continue;
                for (String id : list) {
                    if (id != null && !id.trim().isEmpty()) {
                        seen.add(id.trim());
                    }
                }
            }
        }
        return new ArrayList<>(seen);
    }

    public static Map<String, List<String>> loadAll(Context context) {
        Map<String, List<String>> map = new LinkedHashMap<>();
        String raw = prefs(context).getString(KEY_MAP, null);
        if (TextUtils.isEmpty(raw)) {
            return map;
        }
        try {
            JSONObject root = new JSONObject(raw);
            JSONArray names = root.names();
            if (names == null) return map;
            for (int i = 0; i < names.length(); i++) {
                String name = names.optString(i, "");
                if (name.isEmpty()) continue;
                JSONArray arr = root.optJSONArray(name);
                List<String> ids = new ArrayList<>();
                if (arr != null) {
                    for (int j = 0; j < arr.length(); j++) {
                        String id = arr.optString(j, "");
                        if (!id.isEmpty()) ids.add(id);
                    }
                }
                map.put(name, ids);
            }
        } catch (JSONException ignored) {
        }
        return map;
    }

    public static int saveQueue(Context context, String name, List<Video> queue) {
        String cleanName = name != null ? name.trim() : "";
        if (cleanName.isEmpty() || queue == null || queue.isEmpty()) {
            return 0;
        }
        List<String> rawIds = new ArrayList<>(queue.size());
        for (Video v : queue) {
            if (v != null && !TextUtils.isEmpty(v.videoId)) {
                rawIds.add(v.videoId);
            }
        }
        List<String> unique = mergeUnique(java.util.Collections.singletonList(rawIds));
        Map<String, List<String>> map = loadAll(context);
        map.put(cleanName, unique);
        saveAll(context, map);
        return unique.size();
    }

    /** Merges selected playlists into targetName without duplicates; returns [uniqueCount, dupesRemoved]. */
    public static int[] mergePlaylists(Context context, List<String> sourceNames, String targetName) {
        String cleanTarget = targetName != null ? targetName.trim() : "";
        if (cleanTarget.isEmpty() || sourceNames == null || sourceNames.isEmpty()) {
            return new int[]{0, 0};
        }
        Map<String, List<String>> map = loadAll(context);
        List<List<String>> lists = new ArrayList<>();
        int rawTotal = 0;
        for (String name : sourceNames) {
            List<String> ids = map.get(name);
            if (ids != null) {
                lists.add(ids);
                rawTotal += ids.size();
            }
        }
        List<String> merged = mergeUnique(lists);
        map.put(cleanTarget, merged);
        saveAll(context, map);
        return new int[]{merged.size(), Math.max(0, rawTotal - merged.size())};
    }

    public static void showSheet(Activity activity, List<Video> currentQueue) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        Map<String, List<String>> saved = loadAll(activity);
        List<String> options = new ArrayList<>();
        if (currentQueue != null && !currentQueue.isEmpty()) {
            options.add(activity.getString(R.string.mobile_playlist_save_queue));
        }
        if (saved.size() >= 2) {
            options.add(activity.getString(R.string.mobile_playlist_merge));
        }
        if (options.isEmpty()) {
            MobileSnackbar.show(activity, R.string.mobile_playlist_tools_empty);
            return;
        }
        new MaterialAlertDialogBuilder(activity, R.style.MobileAlertDialog)
                .setTitle(R.string.mobile_playlist_tools_title)
                .setItems(options.toArray(new String[0]), (d, which) -> {
                    String picked = options.get(which);
                    if (picked.equals(activity.getString(R.string.mobile_playlist_save_queue))) {
                        showSaveQueueDialog(activity, currentQueue);
                    } else {
                        showMergeDialog(activity, new ArrayList<>(saved.keySet()));
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showSaveQueueDialog(Activity activity, List<Video> currentQueue) {
        EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setHint(R.string.mobile_playlist_name_hint);
        int pad = Math.round(20 * activity.getResources().getDisplayMetrics().density);
        android.widget.FrameLayout wrap = new android.widget.FrameLayout(activity);
        wrap.setPadding(pad, pad / 2, pad, 0);
        wrap.addView(input);

        new MaterialAlertDialogBuilder(activity, R.style.MobileAlertDialog)
                .setTitle(R.string.mobile_playlist_save_queue)
                .setView(wrap)
                .setPositiveButton(android.R.string.ok, (d, i) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;
                    int count = saveQueue(activity, name, currentQueue);
                    MobileSnackbar.show(activity,
                            activity.getString(R.string.mobile_playlist_saved_count, name, count));
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static void showMergeDialog(Activity activity, List<String> names) {
        boolean[] checked = new boolean[names.size()];
        new MaterialAlertDialogBuilder(activity, R.style.MobileAlertDialog)
                .setTitle(R.string.mobile_playlist_merge)
                .setMultiChoiceItems(names.toArray(new String[0]), checked,
                        (d, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(android.R.string.ok, (d, i) -> {
                    List<String> chosen = new ArrayList<>();
                    for (int k = 0; k < names.size(); k++) {
                        if (checked[k]) chosen.add(names.get(k));
                    }
                    if (chosen.size() < 2) {
                        MobileSnackbar.show(activity, R.string.mobile_playlist_merge_pick_two);
                        return;
                    }
                    String target = chosen.get(0) + " + " + chosen.get(1);
                    int[] res = mergePlaylists(activity, chosen, target);
                    MobileSnackbar.show(activity,
                            activity.getString(R.string.mobile_playlist_merged_count, target, res[0], res[1]));
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static void saveAll(Context context, Map<String, List<String>> map) {
        JSONObject root = new JSONObject();
        for (Map.Entry<String, List<String>> e : map.entrySet()) {
            JSONArray arr = new JSONArray();
            for (String id : e.getValue()) {
                arr.put(id);
            }
            try {
                root.put(e.getKey(), arr);
            } catch (JSONException ignored) {
            }
        }
        prefs(context).edit().putString(KEY_MAP, root.toString()).apply();
    }
}
