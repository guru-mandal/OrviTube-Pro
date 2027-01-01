package com.newtube.mobile.player;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.newtube.mobile.ui.common.MobileSnackbar;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * ORVITUBE(alt-stream-fallback): optional fallback stream resolver via a user-configured Invidious
 * or Piped server when direct YouTube playback fails on restricted networks.
 */
public final class AltStreamFallback {
    public static final int TYPE_INVIDIOUS = 0;
    public static final int TYPE_PIPED = 1;

    private static final String PREFS = "orvitube_alt_stream";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_TYPE = "server_type";
    private static final String KEY_URL = "server_url";

    public interface Callback {
        void onResolved(@Nullable String streamUrl);
    }

    private AltStreamFallback() {
    }

    public static boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, false) && !getServerUrl(context).isEmpty();
    }

    public static int getServerType(Context context) {
        return prefs(context).getInt(KEY_TYPE, TYPE_INVIDIOUS);
    }

    public static String getServerUrl(Context context) {
        return normalizeBaseUrl(prefs(context).getString(KEY_URL, ""));
    }

    public static void save(Context context, boolean enabled, int type, String rawUrl) {
        String clean = normalizeBaseUrl(rawUrl);
        prefs(context).edit()
                .putBoolean(KEY_ENABLED, enabled && !clean.isEmpty())
                .putInt(KEY_TYPE, type)
                .putString(KEY_URL, clean)
                .apply();
    }

    public static String normalizeBaseUrl(@Nullable String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.isEmpty()) return "";
        if (!s.startsWith("https://") && !s.startsWith("http://")) {
            return "";
        }
        return s;
    }

    @Nullable
    public static String buildApiUrl(String baseUrl, int type, String videoId) {
        String base = normalizeBaseUrl(baseUrl);
        if (base.isEmpty() || videoId == null || videoId.trim().isEmpty()) {
            return null;
        }
        String id = videoId.trim();
        return type == TYPE_PIPED
                ? base + "/streams/" + id
                : base + "/api/v1/videos/" + id;
    }

    /** Extracts a playable stream URL from either an Invidious or Piped JSON response. */
    @Nullable
    public static String extractStreamUrl(String json, int type) {
        if (json == null || json.isEmpty()) return null;
        try {
            JSONObject root = new JSONObject(json);
            if (type == TYPE_PIPED) {
                String hls = root.optString("hls", "");
                if (hls.startsWith("http")) return hls;
                JSONArray videoStreams = root.optJSONArray("videoStreams");
                if (videoStreams != null) {
                    for (int i = 0; i < videoStreams.length(); i++) {
                        JSONObject s = videoStreams.optJSONObject(i);
                        if (s == null) continue;
                        if (s.optBoolean("videoOnly", false)) continue;
                        String url = s.optString("url", "");
                        if (url.startsWith("http")) return url;
                    }
                }
            } else {
                JSONArray formatStreams = root.optJSONArray("formatStreams");
                if (formatStreams != null && formatStreams.length() > 0) {
                    // Pick the highest-index muxed stream (usually 720p mp4) first.
                    for (int i = formatStreams.length() - 1; i >= 0; i--) {
                        JSONObject s = formatStreams.optJSONObject(i);
                        if (s == null) continue;
                        String url = s.optString("url", "");
                        if (url.startsWith("http")) return url;
                    }
                }
                String hls = root.optString("hlsUrl", "");
                if (hls.startsWith("http")) return hls;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static void resolveAsync(Context context, String videoId, Callback callback) {
        String base = getServerUrl(context);
        int type = getServerType(context);
        String apiUrl = buildApiUrl(base, type, videoId);
        if (apiUrl == null) {
            callback.onResolved(null);
            return;
        }
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            String streamUrl = null;
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(apiUrl).openConnection();
                conn.setConnectTimeout(10_000);
                conn.setReadTimeout(10_000);
                conn.setRequestProperty("Accept", "application/json");
                if (conn.getResponseCode() == 200) {
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            sb.append(line);
                        }
                    }
                    streamUrl = extractStreamUrl(sb.toString(), type);
                }
            } catch (Exception ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
            final String resolved = streamUrl;
            main.post(() -> callback.onResolved(resolved));
        }, "OrviTubeAltStream").start();
    }

    public static String summary(Context context) {
        if (!isEnabled(context)) {
            return context.getString(R.string.mobile_settings_alt_stream_off);
        }
        String label = getServerType(context) == TYPE_PIPED ? "Piped" : "Invidious";
        return label + " · " + getServerUrl(context);
    }

    public static void showConfigDialog(Context context) {
        if (!(context instanceof Activity) || ((Activity) context).isFinishing()) {
            return;
        }
        int pad = Math.round(20 * context.getResources().getDisplayMetrics().density);
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(pad, pad / 2, pad, 0);

        RadioGroup group = new RadioGroup(context);
        group.setOrientation(LinearLayout.HORIZONTAL);
        RadioButton inv = new RadioButton(context);
        inv.setText("Invidious");
        RadioButton piped = new RadioButton(context);
        piped.setText("Piped");
        group.addView(inv);
        group.addView(piped);
        int currentType = getServerType(context);
        if (currentType == TYPE_PIPED) {
            piped.setChecked(true);
        } else {
            inv.setChecked(true);
        }
        layout.addView(group);

        EditText urlInput = new EditText(context);
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setHint("https://inv.example.org");
        urlInput.setText(getServerUrl(context));
        layout.addView(urlInput);

        new MaterialAlertDialogBuilder(context, R.style.MobileAlertDialog)
                .setTitle(R.string.mobile_settings_alt_stream)
                .setView(layout)
                .setPositiveButton(android.R.string.ok, (d, i) -> {
                    int pickedType = piped.isChecked() ? TYPE_PIPED : TYPE_INVIDIOUS;
                    String url = normalizeBaseUrl(urlInput.getText().toString());
                    if (!TextUtils.isEmpty(urlInput.getText().toString().trim()) && url.isEmpty()) {
                        MobileSnackbar.show((Activity) context, R.string.mobile_settings_alt_stream_invalid);
                        return;
                    }
                    save(context, !url.isEmpty(), pickedType, url);
                })
                .setNeutralButton(R.string.mobile_settings_alt_stream_disable, (d, i) ->
                        save(context, false, getServerType(context), getServerUrl(context)))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
