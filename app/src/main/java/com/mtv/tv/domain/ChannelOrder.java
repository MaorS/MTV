package com.mtv.tv.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ChannelOrder {
    private ChannelOrder() {}

    public static List<Channel> arrange(List<Channel> channels, List<String> saved) {
        Map<String, Integer> rank = new HashMap<>();
        for (int i = 0; i < saved.size(); i++) {
            if (!rank.containsKey(saved.get(i))) rank.put(saved.get(i), i);
        }
        List<Channel> result = new ArrayList<>(channels);
        Collections.sort(result, (a, b) -> Integer.compare(
                rank.getOrDefault(a.id, Integer.MAX_VALUE),
                rank.getOrDefault(b.id, Integer.MAX_VALUE)));
        return result;
    }

    public static List<String> move(List<Channel> visible, List<String> saved,
                                    String channelId, int direction) {
        List<Channel> arranged = arrange(visible, saved);
        int position = -1;
        for (int i = 0; i < arranged.size(); i++) {
            if (arranged.get(i).id.equals(channelId)) { position = i; break; }
        }
        int destination = position + direction;
        if (position < 0 || Math.abs(direction) != 1
                || destination < 0 || destination >= arranged.size()) return new ArrayList<>(saved);
        Set<String> merged = new LinkedHashSet<>(saved);
        for (Channel channel : arranged) merged.add(channel.id);
        List<String> result = new ArrayList<>(merged);
        Collections.swap(result, result.indexOf(channelId), result.indexOf(arranged.get(destination).id));
        return result;
    }
}
