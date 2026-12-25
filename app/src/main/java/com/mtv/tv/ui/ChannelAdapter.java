package com.mtv.tv.ui;

import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.mtv.tv.data.GuidePoller;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.Program;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public final class ChannelAdapter extends RecyclerView.Adapter<ChannelAdapter.Holder> {
    private final String row;
    private final List<Channel> channels;
    private final Set<String> favorites;
    private final Consumer<Channel> onSelect;
    private final BiConsumer<String, Channel> onOptions;
    private final String movingId;
    private Map<String, Program> programs;

    public ChannelAdapter(String row, List<Channel> channels, Set<String> favorites,
                          Consumer<Channel> onSelect, BiConsumer<String, Channel> onOptions,
                          String movingId, Map<String, Program> programs) {
        this.row = row;
        this.channels = channels;
        this.favorites = favorites;
        this.onSelect = onSelect;
        this.onOptions = onOptions;
        this.movingId = movingId;
        this.programs = programs;
    }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        ChannelCard view = new ChannelCard(parent.getContext());
        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                Ui.dp(parent.getContext(), 226), Ui.dp(parent.getContext(), 140));
        params.setMargins(Ui.dp(parent.getContext(), 8), Ui.dp(parent.getContext(), 10),
                Ui.dp(parent.getContext(), 12), Ui.dp(parent.getContext(), 10));
        view.setLayoutParams(params);
        return new Holder(view);
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        Channel channel = channels.get(position);
        holder.card.bind(channel, favorites.contains(channel.id), channel.id.equals(movingId));
        holder.card.setProgram(GuidePoller.title(programs, channel.id));
        holder.card.setOnClickListener(v -> onSelect.accept(channel));
        holder.card.setOnLongClickListener(v -> { onOptions.accept(row, channel); return true; });
    }

    @Override public int getItemCount() { return channels.size(); }

    void setPrograms(RecyclerView rowView, Map<String, Program> programs) {
        this.programs = programs;
        for (int i = 0; i < rowView.getChildCount(); i++) {
            if (rowView.getChildAt(i) instanceof ChannelCard) {
                ChannelCard card = (ChannelCard) rowView.getChildAt(i);
                card.setProgram(GuidePoller.title(programs, card.channelId()));
            }
        }
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ChannelCard card;
        Holder(ChannelCard view) { super(view); card = view; }
    }
}
