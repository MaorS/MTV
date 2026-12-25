package com.mtv.tv.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public final class CatalogSections {
    private CatalogSections() {}

    public static Map<String, List<Channel>> group(List<Channel> channels) {
        Map<String, List<Channel>> sections = new TreeMap<>();
        for (Channel channel : channels) {
            if (channel.streams.isEmpty()) continue;
            List<String> categories = channel.categories.isEmpty()
                    ? Collections.singletonList("general") : channel.categories;
            for (String category : categories) {
                String key = category.trim().toLowerCase(Locale.ROOT);
                if (!key.isEmpty()) {
                    if (!sections.containsKey(key)) sections.put(key, new ArrayList<>());
                    sections.get(key).add(channel);
                }
            }
        }
        Map<String, List<Channel>> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<Channel>> entry : sections.entrySet()) {
            Collections.sort(entry.getValue(),
                    Comparator.comparing(c -> c.sortName.toLowerCase(Locale.ROOT)));
            result.put(entry.getKey(), entry.getValue());
        }
        return result;
    }

    public static String title(String key) {
        if (key.isEmpty()) return "General";
        String s = key.replace('_', ' ').replace('-', ' ');
        return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
    }
}
