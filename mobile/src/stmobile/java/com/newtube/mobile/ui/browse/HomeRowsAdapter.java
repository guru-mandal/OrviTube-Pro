package com.newtube.mobile.ui.browse;

import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * ORVITUBE(home-rows, 2.9.8, issue #4): Home as SmartTube shows it - one titled carousel per shelf
 * (Settings > General > Home layout > Rows). It mirrors the feed list the grid adapter holds
 * ({@link #submit}), grouping consecutive cards by the shelf they came from, so loading, paging and
 * filtering stay the feed's own; only the drawing differs.
 */
final class HomeRowsAdapter extends RecyclerView.Adapter<HomeRowsAdapter.RowHolder> {
    private static final int CARD_WIDTH_DP = 280;

    private static final class Row {
        final String title;
        final List<Video> videos = new ArrayList<>();
        /** Feed cards behind the row: a Shorts shelf (issue #43) is one, however many tiles it shows. */
        int feedCards;

        Row(String title) {
            this.title = title;
        }
    }

    private final VideoCardAdapter.OnVideoClickListener mClick;
    private final VideoCardAdapter.OnVideoLongClickListener mLongClick;
    private final RecyclerView.RecycledViewPool mCardPool = new RecyclerView.RecycledViewPool();
    private List<Row> mRows = new ArrayList<>();

    HomeRowsAdapter(VideoCardAdapter.OnVideoClickListener click, VideoCardAdapter.OnVideoLongClickListener longClick) {
        mClick = click;
        mLongClick = longClick;
        setHasStableIds(true);
    }

    void submit(List<Video> videos) {
        List<Row> rows = new ArrayList<>();
        Row row = null;
        for (Video video : videos) {
            if (video.communityPost != null) {
                continue; // Subscriptions' list is still here on the way to Home, and a row can't draw a post
            }
            String title = video.getGroupTitle();
            if (video.shortsShelf != null) {
                Row shelf = new Row(title);
                shelf.videos.addAll(video.shortsShelf);
                shelf.feedCards = 1;
                rows.add(shelf);
                row = null;
                continue;
            }
            if (row == null || !TextUtils.equals(row.title, title)) {
                row = new Row(title);
                rows.add(row);
            }
            row.videos.add(video);
            row.feedCards++;
        }
        final List<Row> oldRows = mRows;
        mRows = rows;
        androidx.recyclerview.widget.DiffUtil.DiffResult diff =
                androidx.recyclerview.widget.DiffUtil.calculateDiff(new androidx.recyclerview.widget.DiffUtil.Callback() {
                    @Override
                    public int getOldListSize() {
                        return oldRows.size();
                    }

                    @Override
                    public int getNewListSize() {
                        return rows.size();
                    }

                    @Override
                    public boolean areItemsTheSame(int oldPos, int newPos) {
                        return oldPos == newPos && TextUtils.equals(oldRows.get(oldPos).title, rows.get(newPos).title);
                    }

                    @Override
                    public boolean areContentsTheSame(int oldPos, int newPos) {
                        List<Video> a = oldRows.get(oldPos).videos;
                        List<Video> b = rows.get(newPos).videos;
                        if (a.size() != b.size()) return false;
                        for (int i = 0; i < a.size(); i++) {
                            if (a.get(i) != b.get(i)) return false;
                        }
                        return true;
                    }
                });
        diff.dispatchUpdatesTo(this);
    }

    /** Local header update: do not reset the network feed or its scroll state. */
    void submitSingleShelf(String title, List<Video> videos) {
        boolean hadRow = !mRows.isEmpty();
        List<Row> rows = new ArrayList<>();
        if (!videos.isEmpty()) {
            Row row = new Row(title);
            row.videos.addAll(videos);
            rows.add(row);
        }
        mRows = rows;
        if (!hadRow && !rows.isEmpty()) notifyItemInserted(0);
        else if (hadRow && rows.isEmpty()) notifyItemRemoved(0);
        else if (hadRow) notifyItemChanged(0);
    }

    /** Cards in rows [0, row]: the feed position the grid's paging logic expects. */
    int cardsThrough(int row) {
        int cards = 0;
        for (int i = 0; i <= row && i < mRows.size(); i++) {
            cards += mRows.get(i).feedCards;
        }
        return cards - 1;
    }

    @Override
    public int getItemCount() {
        return mRows.size();
    }

    @Override
    public long getItemId(int position) {
        // Stable per shelf title and place, so a new page keeps each row's sideways scroll.
        Row row = mRows.get(position);
        return (31L * position) + (row.title != null ? row.title.hashCode() : 0);
    }

    @NonNull
    @Override
    public RowHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new RowHolder(parent.getContext());
    }

    @Override
    public void onBindViewHolder(@NonNull RowHolder holder, int position) {
        Row row = mRows.get(position);
        holder.title.setText(row.title);
        holder.title.setVisibility(TextUtils.isEmpty(row.title) ? android.view.View.GONE : android.view.View.VISIBLE);
        holder.cards.submitList(new ArrayList<>(row.videos));
    }

    final class RowHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final VideoCardAdapter cards;

        RowHolder(Context context) {
            super(new LinearLayout(context));
            float density = context.getResources().getDisplayMetrics().density;
            LinearLayout root = (LinearLayout) itemView;
            root.setOrientation(LinearLayout.VERTICAL);
            root.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            root.setPadding(0, Math.round(8 * density), 0, Math.round(4 * density));

            title = new TextView(context);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            title.setTextColor(ContextCompat.getColor(context, R.color.mobile_color_on_surface));
            title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
            title.setSingleLine();
            title.setEllipsize(TextUtils.TruncateAt.END);
            int side = Math.round(16 * density);
            title.setPadding(side, 0, side, Math.round(4 * density));
            root.addView(title);

            int cardWidth = Math.round(CARD_WIDTH_DP * density);
            int shortWidth = Math.round(VideoCardAdapter.SHELF_TILE_WIDTH_DP * density);
            cards = new VideoCardAdapter(mClick, mLongClick) {
                @NonNull
                @Override
                public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                    RecyclerView.ViewHolder card = super.onCreateViewHolder(parent, viewType);
                    ViewGroup.LayoutParams lp = card.itemView.getLayoutParams();
                    lp.width = cardWidth;
                    card.itemView.setLayoutParams(lp);
                    return card;
                }

                @Override
                public void onBindViewHolder(@NonNull RecyclerView.ViewHolder card, int position) {
                    super.onBindViewHolder(card, position);
                    // A Shorts shelf's cards (issue #43) are narrow and tall; Home's other cards are not Shorts.
                    int target = isShort(position) ? shortWidth : cardWidth;
                    ViewGroup.LayoutParams lp = card.itemView.getLayoutParams();
                    if (lp.width != target) {
                        lp.width = target;
                        card.itemView.setLayoutParams(lp);
                    }
                }
            }.strip();
            RecyclerView strip = new RecyclerView(context);
            if (strip.getItemAnimator() instanceof androidx.recyclerview.widget.SimpleItemAnimator) {
                ((androidx.recyclerview.widget.SimpleItemAnimator) strip.getItemAnimator())
                        .setSupportsChangeAnimations(false);
            }
            strip.setLayoutManager(new LinearLayoutManager(context, RecyclerView.HORIZONTAL, false));
            strip.setRecycledViewPool(mCardPool);
            strip.setNestedScrollingEnabled(false);
            strip.setClipToPadding(false);
            strip.setPadding(Math.round(8 * density), 0, Math.round(8 * density), 0); // + a card's 8dp margin = the 16dp gutter
            strip.setAdapter(cards);
            root.addView(strip, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }
}
