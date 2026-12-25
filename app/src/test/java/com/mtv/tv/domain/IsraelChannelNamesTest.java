package com.mtv.tv.domain;

import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.List;
import org.junit.Test;

public class IsraelChannelNamesTest {
    @Test public void israelUsesKnownNamesAndCatalogHebrewAlternatives() {
        assertEquals("כאן 11", IsraelChannelNames.display("IL", "Kan11.il", "Kan 11",
                Collections.emptyList()));
        assertEquals("ערוץ 16", IsraelChannelNames.display("IL", "Channel16.il", "Channel 16",
                Collections.emptyList()));
        assertEquals("ערוץ לדוגמה", IsraelChannelNames.display("IL", "new", "Example",
                Arrays.asList("English", "ערוץ לדוגמה")));
        assertEquals("Unknown", IsraelChannelNames.display("IL", "new", "Unknown",
                Collections.emptyList()));
    }

    @Test public void otherCountriesKeepOriginalNames() {
        assertEquals("Kan 11", IsraelChannelNames.display("US", "Kan11.il", "Kan 11",
                Collections.singletonList("כאן 11")));
    }

    @Test public void localizedNamesKeepOriginalDefaultAndSavedOrder() {
        Channel a = new Channel("a", "זד", Collections.singletonList("news"), "Alpha");
        Channel b = new Channel("b", "אלף", Collections.singletonList("news"), "Beta");
        a.streams.add(new Stream("https://example.test/a.m3u8", null, null));
        b.streams.add(new Stream("https://example.test/b.m3u8", null, null));
        Map<String, List<Channel>> rows = CatalogSections.group(Arrays.asList(b, a));
        assertEquals(Arrays.asList(a, b), rows.get("news"));
        Map<String, List<Channel>> favorites = PersonalizedSections.build(rows,
                new java.util.HashSet<>(Arrays.asList("a", "b")), key -> Collections.emptyList());
        assertEquals(Arrays.asList(a, b), favorites.get(PersonalizedSections.FAVORITES));
        assertEquals(Arrays.asList(b, a), ChannelOrder.arrange(rows.get("news"),
                Collections.singletonList("b")));
    }
}
