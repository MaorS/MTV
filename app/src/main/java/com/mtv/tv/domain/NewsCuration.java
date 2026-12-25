package com.mtv.tv.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class NewsCuration {
    private static final List<String> IDS = Arrays.asList("Kan11.il", "Keshet12.il",
            "Channel13.il", "Now14.il", "i24NEWSHebrew.il", "Channel16.il");
    private static final List<String> NAMES = Arrays.asList("כאן 11", "קשת 12",
            "ערוץ 13", "עכשיו 14", "איי 24 ניוז עברית", "ערוץ 16");
    private NewsCuration() {}

    public static Map<String, List<Channel>> apply(String country, List<Channel> channels,
                                                  Map<String, List<Channel>> grouped) {
        if (!"IL".equals(country)) return grouped;
        Map<String, Channel> available = new LinkedHashMap<>();
        for (Channel channel : channels) {
            if (!channel.streams.isEmpty() && IDS.contains(channel.id)) {
                available.put(channel.id, channel);
            }
        }
        List<Channel> news = new ArrayList<>();
        for (String id : IDS) {
            if (available.containsKey(id)) news.add(available.get(id));
        }
        Map<String, List<Channel>> result = new LinkedHashMap<>(grouped);
        List<Channel> otherNews = new ArrayList<>();
        if (grouped.containsKey("other_news")) otherNews.addAll(grouped.get("other_news"));
        for (Channel channel : grouped.getOrDefault("news", new ArrayList<>())) {
            if (!IDS.contains(channel.id) && !contains(otherNews, channel.id)) otherNews.add(channel);
        }
        result.put("news", news);
        if (!otherNews.isEmpty()) result.put("other_news", otherNews);
        return result;
    }

    public static List<String> missing(List<Channel> news) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < IDS.size(); i++) {
            if (!contains(news, IDS.get(i))) result.add(IsraelChannelNames.rebrand(NAMES.get(i)));
        }
        return result;
    }

    private static boolean contains(List<Channel> channels, String id) {
        if (channels == null) return false;
        for (Channel channel : channels) if (channel.id.equals(id)) return true;
        return false;
    }
}
