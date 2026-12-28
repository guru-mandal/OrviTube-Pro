package com.newtube.mobile.ui.playback;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.liskovsoft.smartyoutubetv2.tv.BuildConfig;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * ORVITUBE(issue #11): Tenor GIF picker for YouTube comments.
 *
 * <p>YouTube only accepts G-rated Tenor GIF IDs on its comment write API. Provide a Tenor v2 API
 * key via {@code -PtenorApiKey=...} to enable live search. Without a key, release builds hide the
 * button; debug builds still allow pasting a Tenor link or numeric ID to test server behavior.</p>
 */
final class CommentGifPicker {
    private static final String API_KEY = BuildConfig.TENOR_API_KEY;
    private static final String TENOR_API = "https://tenor.googleapis.com/v2";
    private static final int LIMIT = 24;
    private static final long SEARCH_DEBOUNCE_MS = 350;
    private static final Pattern RAW_ID = Pattern.compile("^\\d{1,20}$");
    private static final Pattern VIEW_URL = Pattern.compile(
            "https?://(?:www\\.)?tenor\\.com/(?:[a-z]{2}(?:-[a-z]{2})?/)?view/[^/?#\\s]*?-(\\d{1,20})(?:[/?#].*)?$",
            Pattern.CASE_INSENSITIVE);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    @Nullable
    private static OkHttpClient sClient;

    static final class Gif {
        final String id;
        @Nullable
        final String previewUrl;
        final String title;

        Gif(String id, @Nullable String previewUrl, String title) {
            this.id = id;
            this.previewUrl = previewUrl;
            this.title = title;
        }
    }

    interface Listener {
        void onPicked(Gif gif);
    }

    private CommentGifPicker() {
    }

    static boolean isConfigured() {
        return API_KEY != null && !API_KEY.isEmpty();
    }

    static boolean isEnabled() {
        return isConfigured() || BuildConfig.DEBUG;
    }

    /** Extracts a numeric Tenor ID (1-20 digits) from a raw ID or Tenor view URL, else null. */
    @Nullable
    static String parseTenorId(@Nullable String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (RAW_ID.matcher(trimmed).matches()) {
            return trimmed;
        }
        Matcher m = VIEW_URL.matcher(trimmed);
        return m.matches() ? m.group(1) : null;
    }

    /** Parses Tenor v2 JSON results into {@link Gif} items. */
    static List<Gif> parseResults(String json) throws JSONException {
        List<Gif> out = new ArrayList<>();
        JSONArray results = new JSONObject(json).optJSONArray("results");
        if (results == null) {
            return out;
        }
        for (int i = 0; i < results.length(); i++) {
            JSONObject item = results.optJSONObject(i);
            if (item == null) {
                continue;
            }
            String id = parseTenorId(item.optString("id"));
            if (id == null) {
                continue;
            }
            JSONObject formats = item.optJSONObject("media_formats");
            String url = null;
            if (formats != null) {
                url = formatUrl(formats, "tinygif");
                if (url == null) {
                    url = formatUrl(formats, "gif");
                }
            }
            if (url != null) {
                out.add(new Gif(id, url, item.optString("content_description")));
            }
        }
        return out;
    }

    @Nullable
    private static String formatUrl(JSONObject formats, String key) {
        JSONObject fmt = formats.optJSONObject(key);
        String url = fmt != null ? fmt.optString("url") : "";
        return url.startsWith("https://") ? url : null;
    }

    static void show(Activity activity, Listener listener) {
        if (!isEnabled() || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (isConfigured()) {
            showSearchSheet(activity, listener);
        } else {
            showDebugIdSheet(activity, listener);
        }
    }

    private static void showDebugIdSheet(Activity activity, Listener listener) {
        BottomSheetDialog sheet = new BottomSheetDialog(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(activity, 20);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(activity);
        title.setText(R.string.orvi_comment_gif);
        title.setTextSize(18);
        title.setTextColor(ContextCompat.getColor(activity, R.color.mobile_color_on_surface));
        root.addView(title);

        EditText input = new EditText(activity);
        input.setHint(R.string.orvi_comment_gif_id_hint);
        input.setSingleLine(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(activity, 12);
        root.addView(input, lp);

        TextView error = new TextView(activity);
        error.setTextColor(0xFFFF6B6B);
        error.setTextSize(13);
        error.setVisibility(View.GONE);
        root.addView(error);

        Button use = new Button(activity);
        use.setText(R.string.orvi_comment_gif_use);
        use.setOnClickListener(v -> {
            String id = parseTenorId(input.getText().toString());
            if (id == null) {
                error.setText(R.string.orvi_comment_gif_invalid);
                error.setVisibility(View.VISIBLE);
                return;
            }
            sheet.dismiss();
            listener.onPicked(new Gif(id, null, "GIF " + id));
        });
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(-1, -2);
        btnLp.topMargin = dp(activity, 12);
        root.addView(use, btnLp);

        sheet.setContentView(root);
        sheet.show();
    }

    private static void showSearchSheet(Activity activity, Listener listener) {
        BottomSheetDialog sheet = new BottomSheetDialog(activity);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(activity, 14);
        root.setPadding(pad, pad, pad, pad);

        EditText search = new EditText(activity);
        search.setHint(R.string.orvi_comment_gif_search_hint);
        search.setSingleLine(true);
        root.addView(search, new LinearLayout.LayoutParams(-1, -2));

        TextView attribution = new TextView(activity);
        attribution.setText(R.string.orvi_comment_gif_attribution);
        attribution.setTextSize(11);
        attribution.setTextColor(ContextCompat.getColor(activity, R.color.mobile_color_on_surface_secondary));
        attribution.setPadding(dp(activity, 4), dp(activity, 4), dp(activity, 4), dp(activity, 8));
        root.addView(attribution);

        FrameLayout content = new FrameLayout(activity);
        LinearLayout.LayoutParams contentLp = new LinearLayout.LayoutParams(-1, dp(activity, 340));
        root.addView(content, contentLp);

        RecyclerView grid = new RecyclerView(activity);
        grid.setLayoutManager(new GridLayoutManager(activity, 2));
        Adapter adapter = new Adapter(gif -> {
            sheet.dismiss();
            listener.onPicked(gif);
        });
        grid.setAdapter(adapter);
        content.addView(grid, new FrameLayout.LayoutParams(-1, -1));

        ProgressBar progress = new ProgressBar(activity);
        content.addView(progress, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));

        TextView status = new TextView(activity);
        status.setGravity(Gravity.CENTER);
        status.setTextSize(14);
        status.setTextColor(ContextCompat.getColor(activity, R.color.mobile_color_on_surface_secondary));
        status.setVisibility(View.GONE);
        content.addView(status, new FrameLayout.LayoutParams(-1, -1));

        final Call[] active = {null};
        final boolean[] dismissed = {false};
        Runnable load = () -> {
            if (dismissed[0]) {
                return;
            }
            if (active[0] != null) {
                active[0].cancel();
            }
            progress.setVisibility(View.VISIBLE);
            status.setVisibility(View.GONE);
            String q = search.getText().toString().trim();
            String pastedId = parseTenorId(q);
            if (pastedId != null) {
                progress.setVisibility(View.GONE);
                sheet.dismiss();
                listener.onPicked(new Gif(pastedId, null, "GIF " + pastedId));
                return;
            }
            String url = buildUrl(q);
            Request req = new Request.Builder().url(url).build();
            Call call = client().newCall(req);
            active[0] = call;
            call.enqueue(new Callback() {
                @Override
                public void onFailure(@NonNull Call c, @NonNull IOException e) {
                    if (c.isCanceled()) {
                        return;
                    }
                    MAIN.post(() -> {
                        if (dismissed[0] || active[0] != c) {
                            return;
                        }
                        progress.setVisibility(View.GONE);
                        adapter.setItems(new ArrayList<>());
                        status.setText(R.string.orvi_comment_gif_failed);
                        status.setVisibility(View.VISIBLE);
                    });
                }

                @Override
                public void onResponse(@NonNull Call c, @NonNull Response response) {
                    try (Response r = response) {
                        if (!r.isSuccessful() || r.body() == null) {
                            throw new IOException("HTTP " + r.code());
                        }
                        List<Gif> items = parseResults(r.body().string());
                        MAIN.post(() -> {
                            if (dismissed[0] || active[0] != c) {
                                return;
                            }
                            progress.setVisibility(View.GONE);
                            adapter.setItems(items);
                            if (items.isEmpty()) {
                                status.setText(R.string.orvi_comment_gif_empty);
                                status.setVisibility(View.VISIBLE);
                            }
                        });
                    } catch (IOException | JSONException e) {
                        onFailure(c, e instanceof IOException ? (IOException) e : new IOException(e));
                    }
                }
            });
        };

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                MAIN.removeCallbacks(load);
                MAIN.postDelayed(load, SEARCH_DEBOUNCE_MS);
            }
        });

        sheet.setOnDismissListener(d -> {
            dismissed[0] = true;
            MAIN.removeCallbacks(load);
            if (active[0] != null) {
                active[0].cancel();
            }
        });
        sheet.setContentView(root);
        sheet.show();
        MAIN.post(load);
    }

    private static String buildUrl(String query) {
        String endpoint = query.isEmpty() ? "/featured" : "/search";
        StringBuilder url = new StringBuilder(TENOR_API).append(endpoint)
                .append("?key=").append(encode(API_KEY))
                .append("&contentfilter=high")
                .append("&media_filter=tinygif,gif")
                .append("&limit=").append(LIMIT);
        if (!query.isEmpty()) {
            url.append("&q=").append(encode(query));
        }
        return url.toString();
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return "";
        }
    }

    private static OkHttpClient client() {
        if (sClient == null) {
            sClient = new OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(10, TimeUnit.SECONDS)
                    .build();
        }
        return sClient;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static final class Adapter extends RecyclerView.Adapter<Adapter.Holder> {
        private final Listener mListener;
        private List<Gif> mItems = new ArrayList<>();

        Adapter(Listener listener) {
            mListener = listener;
        }

        void setItems(List<Gif> items) {
            mItems = items;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ImageView view = new ImageView(parent.getContext());
            view.setScaleType(ImageView.ScaleType.CENTER_CROP);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.argb(36, 255, 255, 255));
            bg.setCornerRadius(dp(parent.getContext(), 10));
            view.setBackground(bg);
            view.setClipToOutline(true);
            RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(-1, dp(parent.getContext(), 110));
            int m = dp(parent.getContext(), 4);
            lp.setMargins(m, m, m, m);
            view.setLayoutParams(lp);
            return new Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Gif gif = mItems.get(position);
            holder.image.setContentDescription(gif.title.isEmpty() ? "GIF" : gif.title);
            Glide.with(holder.image).asGif().load(gif.previewUrl).into(holder.image);
            holder.image.setOnClickListener(v -> mListener.onPicked(gif));
        }

        @Override
        public void onViewRecycled(@NonNull Holder holder) {
            Glide.with(holder.image).clear(holder.image);
            super.onViewRecycled(holder);
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }

        static final class Holder extends RecyclerView.ViewHolder {
            final ImageView image;

            Holder(ImageView image) {
                super(image);
                this.image = image;
            }
        }
    }
}
