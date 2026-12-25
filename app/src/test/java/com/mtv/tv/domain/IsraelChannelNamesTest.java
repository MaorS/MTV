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

    @Test public void hebrewBrandsMoveToTheEndInLatinScript() {
        assertEquals("\u05e2\u05d1\u05e8\u05d9\u05ea - I24 News", IsraelChannelNames.display("IL",
                "i24NEWSHebrew.il", "i24NEWS Hebrew", Collections.emptyList()));
        assertEquals("\u05e2\u05e8\u05d1\u05d9\u05ea - I24 News", IsraelChannelNames.display("IL",
                "i24NEWSArabic.il", "i24NEWS Arabic", Collections.emptyList()));
        assertEquals("\u05e1\u05e8\u05d8\u05d9 \u05e4\u05e2\u05d5\u05dc\u05d4 - FreeTV",
                IsraelChannelNames.display("IL", "FreeTVMoviesAction.il", "FreeTV Movies Action",
                        Collections.emptyList()));
        assertEquals("\u05de\u05d5\u05d6\u05d9\u05e7\u05d4 - FreeTV", IsraelChannelNames.display("IL",
                "FreeTVMusic.il", "FreeTV Music", Collections.emptyList()));
    }

    @Test public void catalogAlternativesAreRebrandedToo() {
        assertEquals("\u05e6\u05e8\u05e4\u05ea\u05d9\u05ea - I24 News", IsraelChannelNames.display("IL",
                "unmapped", "i24NEWS French",
                Collections.singletonList("\u05d0\u05d9\u05d9 24 \u05e0\u05d9\u05d5\u05d6 \u05e6\u05e8\u05e4\u05ea\u05d9\u05ea")));
    }

    @Test public void unbrandedNamesAreLeftAlone() {
        assertEquals("\u05db\u05d0\u05df 11", IsraelChannelNames.display("IL", "Kan11.il", "Kan 11",
                Collections.emptyList()));
        assertEquals("i24NEWS Hebrew", IsraelChannelNames.display("US", "i24NEWSHebrew.il",
                "i24NEWS Hebrew", Collections.emptyList()));
    }
}
