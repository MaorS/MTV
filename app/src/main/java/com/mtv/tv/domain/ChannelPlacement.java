package com.mtv.tv.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ChannelPlacement {
    private ChannelPlacement() {}

    public static Map<String, List<Channel>> apply(Map<String, List<Channel>> catalog,
            Map<String, Map<String, Boolean>> overrides) {
        Map<String, Channel> available = new LinkedHashMap<>();
        Map<String, List<Channel>> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<Channel>> entry : catalog.entrySet()) {
            result.put(entry.getKey(), new ArrayList<>(entry.getValue()));
            for (Channel channel : entry.getValue()) available.put(channel.id, channel);
        }
        for (Map.Entry<String, Map<String, Boolean>> entry : overrides.entrySet()) {
            if (PersonalizedSections.FAVORITES.equals(entry.getKey())) continue;
            List<Channel> channels = result.get(entry.getKey());
            for (Map.Entry<String, Boolean> change : entry.getValue().entrySet()) {
                Channel channel = available.get(change.getKey());
                if (channel == null) continue;
                if (channels == null) {
                    if (!change.getValue()) continue;
                    channels = new ArrayList<>();
                    result.put(entry.getKey(), channels);
                }
                int index = ChannelMove.indexOf(channels, channel.id);
                if (change.getValue() && index < 0) channels.add(channel);
                if (!change.getValue() && index >= 0) channels.remove(index);
            }
        }
        return result;
    }

    public static void update(Map<String, Map<String, Boolean>> overrides,
            Map<String, List<Channel>> catalog, String row, String id, boolean present) {
        if (PersonalizedSections.FAVORITES.equals(row)) return;
        boolean defaultPresent = ChannelMove.indexOf(catalog.get(row), id) >= 0;
        Map<String, Boolean> changes = overrides.get(row);
        if (present == defaultPresent) {
            if (changes != null) {
                changes.remove(id);
                if (changes.isEmpty()) overrides.remove(row);
            }
        } else {
            if (changes == null) {
                changes = new LinkedHashMap<>();
                overrides.put(row, changes);
            }
            changes.put(id, present);
        }
    }
}
