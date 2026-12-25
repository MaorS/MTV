package com.mtv.tv.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class CatalogSections {
    private static final String GENERAL = "general";
    private static final List<String> PROTECTED = Arrays.asList("news", "other_news");
    private static final List<String> PRIORITY = Arrays.asList(
            "news", "other_news", "movies", "entertainment", GENERAL, "music");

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

    /**
     * Keeps every channel in a single row. A channel the catalog lists under several
     * categories, or that curation has pulled into "news", stays in whichever of its
     * rows ranks highest below and is dropped from the others; rows left empty are
     * removed. Row iteration order is otherwise preserved.
     */
    public static Map<String, List<Channel>> deduplicate(Map<String, List<Channel>> sections) {
        List<String> rows = new ArrayList<>(sections.keySet());
        Collections.sort(rows, (a, b) -> {
            int ai = PRIORITY.indexOf(a), bi = PRIORITY.indexOf(b);
            if (ai < 0) ai = PRIORITY.size();
            if (bi < 0) bi = PRIORITY.size();
            int comparison = Integer.compare(ai, bi);
            return comparison != 0 ? comparison : a.compareTo(b);
        });
        Set<String> placed = new HashSet<>();
        Map<String, List<Channel>> kept = new LinkedHashMap<>();
        for (String row : rows) {
            List<Channel> channels = new ArrayList<>();
            for (Channel channel : sections.get(row)) {
                if (placed.add(channel.id)) channels.add(channel);
            }
            if (!channels.isEmpty()) kept.put(row, channels);
        }
        Map<String, List<Channel>> result = new LinkedHashMap<>();
        for (String row : sections.keySet()) {
            if (kept.containsKey(row)) result.put(row, kept.get(row));
        }
        return result;
    }

    /**
     * Folds rows left holding a single channel into "general", so the catalog shows
     * fewer, fuller rows instead of a long tail of one-channel categories. The
     * curated "news" and "other_news" rows are never folded, however few channels
     * they hold.
     */
    public static Map<String, List<Channel>> collapseSingleChannelRows(
            Map<String, List<Channel>> sections) {
        List<Channel> folded = new ArrayList<>();
        Map<String, List<Channel>> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<Channel>> entry : sections.entrySet()) {
            boolean protectedRow = PROTECTED.contains(entry.getKey()) || GENERAL.equals(entry.getKey());
            if (!protectedRow && entry.getValue().size() == 1) {
                folded.addAll(entry.getValue());
            } else {
                result.put(entry.getKey(), entry.getValue());
            }
        }
        if (folded.isEmpty()) return result;
        List<Channel> general = new ArrayList<>(
                result.containsKey(GENERAL) ? result.get(GENERAL) : new ArrayList<Channel>());
        general.addAll(folded);
        Collections.sort(general, Comparator.comparing(c -> c.sortName.toLowerCase(Locale.ROOT)));
        if (result.containsKey(GENERAL)) {
            result.put(GENERAL, general);
            return result;
        }
        Map<String, List<Channel>> withGeneral = new LinkedHashMap<>(result);
        withGeneral.put(GENERAL, general);
        return withGeneral;
    }

    public static String title(String key) {
        if (key.isEmpty()) return "General";
        String s = key.replace('_', ' ').replace('-', ' ');
        return s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1);
    }
}
