package com.mtv.tv.ui;

import android.view.ViewGroup;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.PersonalizedSections;
import com.mtv.tv.domain.Program;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class SectionAdapter extends RecyclerView.Adapter<SectionAdapter.Holder> {
    private List<Map.Entry<String, List<Channel>>> sections;
    private Set<String> favorites;
    private String movingRow;
    private String movingId;
    private final String newsNotice;
    private final Consumer<Channel> onSelect;
    private final BiConsumer<String, Channel> onOptions;
    private final RecyclerView.RecycledViewPool pool = new RecyclerView.RecycledViewPool();
    private Map<String, Program> programs = Collections.emptyMap();

    public SectionAdapter(Map<String, List<Channel>> sections, Set<String> favorites,
                          String newsNotice, Consumer<Channel> onSelect,
                          BiConsumer<String, Channel> onOptions) {
        this.sections = new ArrayList<>(sections.entrySet());
        this.favorites = favorites;
        this.newsNotice = newsNotice;
        this.onSelect = onSelect;
        this.onOptions = onOptions;
    }

    public void update(Map<String, List<Channel>> sections, Set<String> favorites) {
        update(sections, favorites, null, null);
    }

    public void update(Map<String, List<Channel>> sections, Set<String> favorites,
                       String movingRow, String movingId) {
        this.sections = new ArrayList<>(sections.entrySet());
        this.favorites = favorites;
        this.movingRow = movingRow;
        this.movingId = movingId;
        notifyDataSetChanged();
    }

    public int rowPosition(String row) {
        for (int i = 0; i < sections.size(); i++) {
            if (sections.get(i).getKey().equals(row)) return i;
        }
        return -1;
    }

    public void setPrograms(RecyclerView list, Map<String, Program> programs) {
        this.programs = programs;
        for (int i = 0; i < list.getChildCount(); i++) {
            RecyclerView.ViewHolder holder = list.getChildViewHolder(list.getChildAt(i));
            if (holder instanceof Holder) {
                RecyclerView row = ((Holder) holder).row;
                if (row.getAdapter() instanceof ChannelAdapter) {
                    ((ChannelAdapter) row.getAdapter()).setPrograms(row, programs);
                }
            }
        }
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        LinearLayout root = Ui.column(parent.getContext());
        root.setClipChildren(false);
        TextView title = Ui.text(parent.getContext(), "", 20, Ui.WHITE, true);
        title.setPadding(Ui.dp(parent.getContext(), 8), Ui.dp(parent.getContext(), 8), 0, 0);
        TextView empty = Ui.text(parent.getContext(),
                "Press and hold Select on a channel to add it here.", 15, Ui.MUTED, false);
        empty.setPadding(Ui.dp(parent.getContext(), 8), Ui.dp(parent.getContext(), 8), 0,
                Ui.dp(parent.getContext(), 14));
        TextView notice = Ui.text(parent.getContext(), newsNotice, 14, Ui.MUTED, false);
        notice.setPadding(Ui.dp(parent.getContext(), 8), Ui.dp(parent.getContext(), 4), 0,
                Ui.dp(parent.getContext(), 10));
        RecyclerView row = new RecyclerView(parent.getContext());
        row.setLayoutManager(new LinearLayoutManager(parent.getContext(), RecyclerView.HORIZONTAL, false));
        row.setRecycledViewPool(pool);
        row.setClipToPadding(false);
        row.setClipChildren(false);
        row.setHasFixedSize(true);
        root.addView(title);
        root.addView(notice);
        root.addView(empty);
        root.addView(row, new LinearLayout.LayoutParams(-1, Ui.dp(parent.getContext(), 164)));
        return new Holder(root, title, notice, empty, row);
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        Map.Entry<String, List<Channel>> section = sections.get(position);
        holder.title.setText(PersonalizedSections.title(section.getKey()));
        boolean isEmpty = section.getValue().isEmpty();
        boolean showNotice = "news".equals(section.getKey()) && !newsNotice.isEmpty();
        holder.notice.setVisibility(showNotice ? View.VISIBLE : View.GONE);
        holder.empty.setVisibility(isEmpty && !showNotice ? View.VISIBLE : View.GONE);
        holder.empty.setText(PersonalizedSections.FAVORITES.equals(section.getKey())
                ? "Press and hold Select on a channel to add it here."
                : "No channels are currently available in this row.");
        holder.row.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        holder.row.setAdapter(new ChannelAdapter(section.getKey(), section.getValue(),
                favorites, onSelect, onOptions,
                section.getKey().equals(movingRow) ? movingId : null, programs));
    }

    @Override public void onViewRecycled(@NonNull Holder holder) {
        holder.row.setAdapter(null);
        super.onViewRecycled(holder);
    }

    @Override public int getItemCount() { return sections.size(); }
    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView notice;
        final TextView empty;
        final RecyclerView row;
        Holder(LinearLayout view, TextView title, TextView notice, TextView empty, RecyclerView row) {
            super(view); this.title = title; this.notice = notice; this.empty = empty; this.row = row;
        }
    }
}
