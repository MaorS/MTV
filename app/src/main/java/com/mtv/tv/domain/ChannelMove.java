package com.mtv.tv.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ChannelMove {
    private final Map<String, List<Channel>> original;
    private final String origin;
    private final Channel channel;
    private String row;
    private int index;

    public ChannelMove(Map<String, List<Channel>> rows, String row, Channel channel) {
        this.original = copy(rows);
        this.origin = row;
        this.row = row;
        this.channel = channel;
        this.index = indexOf(original.get(row), channel.id);
        if (index < 0) throw new IllegalArgumentException("Channel is not in the selected row");
    }

    public String origin() { return origin; }
    public String row() { return row; }
    public String channelId() { return channel.id; }

    public boolean horizontal(int direction) {
        if (Math.abs(direction) != 1) return false;
        int next = index + direction;
        if (next < 0 || next > withoutChannel(row).size()) return false;
        index = next;
        return true;
    }

    public boolean vertical(int direction) {
        if (Math.abs(direction) != 1) return false;
        List<String> keys = new ArrayList<>(original.keySet());
        int next = keys.indexOf(row) + direction;
        if (next < 0 || next >= keys.size()) return false;
        row = keys.get(next);
        index = Math.min(index, withoutChannel(row).size());
        return true;
    }

    public Map<String, List<Channel>> preview() {
        Map<String, List<Channel>> result = copy(original);
        if (!row.equals(PersonalizedSections.FAVORITES) || origin.equals(row)) {
            remove(result.get(origin), channel.id);
        }
        remove(result.get(row), channel.id);
        result.get(row).add(index, channel);
        return result;
    }

    public static int indexOf(List<Channel> channels, String id) {
        if (channels == null) return -1;
        for (int i = 0; i < channels.size(); i++) {
            if (channels.get(i).id.equals(id)) return i;
        }
        return -1;
    }

    private List<Channel> withoutChannel(String key) {
        List<Channel> channels = new ArrayList<>(original.get(key));
        remove(channels, channel.id);
        return channels;
    }

    private static void remove(List<Channel> channels, String id) {
        int position = indexOf(channels, id);
        if (position >= 0) channels.remove(position);
    }

    private static Map<String, List<Channel>> copy(Map<String, List<Channel>> rows) {
        Map<String, List<Channel>> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<Channel>> entry : rows.entrySet()) {
            result.put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        return result;
    }
}
