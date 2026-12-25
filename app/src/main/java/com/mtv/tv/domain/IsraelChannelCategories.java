package com.mtv.tv.domain;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Corrects the catalog categories of Israeli channels.
 *
 * <p>The upstream directory leaves many Israeli channels without any category, which
 * lands them in "general", and files a few under a category that does not describe
 * what they broadcast. Each entry here names the single row the channel belongs in
 * and replaces whatever the catalog supplied. Channels the catalog already files
 * correctly are absent, so they keep their own categories.
 */
public final class IsraelChannelCategories {
    static final String DOCUMENTARY = "documentary";
    private static final Map<String, String> CATEGORIES = new HashMap<>();
    static {
        // Music channels the catalog files elsewhere or not at all.
        CATEGORIES.put("Channel24.il", "music");
        CATEGORIES.put("FreeTVMusic.il", "music");
        CATEGORIES.put("PatefonaTV.il", "music");

        // Documentary channels, all uncategorised upstream.
        CATEGORIES.put("ArutzHaTeva.il", DOCUMENTARY);
        CATEGORIES.put("FreeTVDoco.il", DOCUMENTARY);
        CATEGORIES.put("OneDoco.il", DOCUMENTARY);

        // Drama and telenovela channels belong with the other series.
        CATEGORIES.put("FreeTVDrama.il", "series");
        CATEGORIES.put("VivaIstanbul.il", "series");

        CATEGORIES.put("Baby.il", "kids");
        CATEGORIES.put("HalaTV.il", "religious");
        CATEGORIES.put("ComedyChannel.il", "entertainment");
        CATEGORIES.put("FreeTVFood.il", "cooking");
        CATEGORIES.put("OneEdge.il", "sports");
    }

    private IsraelChannelCategories() {}

    public static List<String> categories(String country, String id, List<String> original) {
        if (!"IL".equalsIgnoreCase(country)) return original;
        String corrected = CATEGORIES.get(id);
        return corrected == null ? original : Collections.singletonList(corrected);
    }
}
