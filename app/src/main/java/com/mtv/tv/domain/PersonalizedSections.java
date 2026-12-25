package com.mtv.tv.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class PersonalizedSections {
    public static final String FAVORITES = "@favorites";
    private PersonalizedSections() {}

    public static Map<String, List<Channel>> build(Map<String, List<Channel>> catalog,
                                                    Set<String> favorites,
                                                    Function<String, List<String>> order) {
        Map<String, Channel> unique = new LinkedHashMap<>();
        for (List<Channel> row : catalog.values()) {
            for (Channel channel : row) {
                if (favorites.contains(channel.id)) unique.put(channel.id, channel);
            }
        }
        List<Channel> favoriteChannels = new ArrayList<>(unique.values());
        favoriteChannels.sort(Comparator.comparing(c -> c.sortName.toLowerCase(Locale.ROOT)));
        Map<String, List<Channel>> result = new LinkedHashMap<>();
        result.put(FAVORITES, ChannelOrder.arrange(favoriteChannels, order.apply(FAVORITES)));
        List<String> sortedRows = RowOrder.arrange(new ArrayList<>(catalog.keySet()),
                order.apply(RowOrder.PREFERENCE));
        for (String key : sortedRows) {
            result.put(key, ChannelOrder.arrange(catalog.get(key), order.apply(key)));
        }
        return result;
    }

    public static String title(String row) {
        return FAVORITES.equals(row) ? "Favorites" : CatalogSections.title(row);
    }
}
