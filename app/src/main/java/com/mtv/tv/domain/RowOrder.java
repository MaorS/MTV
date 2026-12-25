package com.mtv.tv.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class RowOrder {
    public static final String PREFERENCE = "@rows";
    private static final List<String> DEFAULTS =
            Arrays.asList("news", "movies", "series", "entertainment", "general", "music");
    /** Rows pinned below every other row, whatever the catalog supplies. */
    private static final List<String> LAST = Collections.singletonList("religious");
    private RowOrder() {}

    private static int rank(String row) {
        int index = DEFAULTS.indexOf(row);
        if (index >= 0) return index;
        return LAST.contains(row) ? DEFAULTS.size() + 1 : DEFAULTS.size();
    }

    public static List<String> arrange(List<String> available, List<String> saved) {
        List<String> base = new ArrayList<>(available);
        base.remove(PersonalizedSections.FAVORITES);
        Collections.sort(base, (a, b) -> {
            int comparison = Integer.compare(rank(a), rank(b));
            return comparison != 0 ? comparison : a.compareTo(b);
        });
        List<String> result = new ArrayList<>();
        for (String id : saved) if (base.contains(id) && !result.contains(id)) result.add(id);
        for (String id : base) if (!result.contains(id)) result.add(id);
        return result;
    }

    public static List<String> move(List<String> available, List<String> saved,
                                    String row, int direction) {
        List<String> visible = arrange(available, saved);
        int index = visible.indexOf(row), target = index + direction;
        if (index < 0 || Math.abs(direction) != 1 || target < 0 || target >= visible.size()) {
            return new ArrayList<>(saved);
        }
        Set<String> merged = new LinkedHashSet<>(saved);
        merged.remove(PersonalizedSections.FAVORITES);
        merged.addAll(visible);
        List<String> result = new ArrayList<>(merged);
        Collections.swap(result, result.indexOf(row), result.indexOf(visible.get(target)));
        return result;
    }
}
