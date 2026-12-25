package com.mtv.tv.ui;

import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.ChannelMove;
import java.util.List;
import java.util.Map;

final class ChannelFocus {
    private final RecyclerView list;
    private final SectionAdapter adapter;
    private final int descendants;
    private int generation;

    ChannelFocus(RecyclerView list, SectionAdapter adapter) {
        this.list = list;
        this.adapter = adapter;
        this.descendants = list.getDescendantFocusability();
    }

    void hold() {
        list.setFocusable(true);
        list.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        list.requestFocus();
    }

    void restore(Map<String, List<Channel>> rows, String row, String id) {
        if (ChannelMove.indexOf(rows.get(row), id) < 0) {
            for (Map.Entry<String, List<Channel>> entry : rows.entrySet()) {
                if (ChannelMove.indexOf(entry.getValue(), id) >= 0) {
                    row = entry.getKey();
                    break;
                }
            }
        }
        int rowPosition = adapter.rowPosition(row);
        int channelPosition = ChannelMove.indexOf(rows.get(row), id);
        int current = ++generation;
        if (rowPosition < 0 || channelPosition < 0) { release(); return; }
        list.scrollToPosition(rowPosition);
        list.post(() -> {
            if (current != generation) return;
            RecyclerView.ViewHolder holder = list.findViewHolderForAdapterPosition(rowPosition);
            if (!(holder instanceof SectionAdapter.Holder)) { release(); return; }
            RecyclerView channelRow = ((SectionAdapter.Holder) holder).row;
            channelRow.scrollToPosition(channelPosition);
            channelRow.post(() -> {
                if (current != generation) return;
                RecyclerView.ViewHolder card = channelRow.findViewHolderForAdapterPosition(channelPosition);
                list.setDescendantFocusability(descendants);
                if (card != null) card.itemView.requestFocus(); else channelRow.requestFocus();
            });
        });
    }

    private void release() {
        list.setDescendantFocusability(descendants);
        list.requestFocus();
    }
}
