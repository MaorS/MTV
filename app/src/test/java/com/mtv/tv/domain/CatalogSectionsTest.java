package com.mtv.tv.domain;

import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class CatalogSectionsTest {
    private static Channel channel(String id, String name, String... categories) {
        Channel channel = new Channel(id, name, Arrays.asList(categories));
        channel.streams.add(new Stream("https://example.test/" + id + ".m3u8", null, null));
        return channel;
    }

    @Test public void channelListedTwiceStaysInTheHigherPriorityRow() {
        Channel thirteen = channel("Channel13.il", "Channel 13", "news", "general");
        Channel other = channel("Other.il", "Other", "general");
        Map<String, List<Channel>> rows =
                CatalogSections.deduplicate(CatalogSections.group(Arrays.asList(thirteen, other)));
        assertEquals(Collections.singletonList(thirteen), rows.get("news"));
        assertEquals(Collections.singletonList(other), rows.get("general"));
    }

    @Test public void curatedNewsWinsOverTheCatalogCategory() {
        Channel thirteen = channel("Channel13.il", "Channel 13", "general");
        List<Channel> channels = Collections.singletonList(thirteen);
        Map<String, List<Channel>> curated =
                NewsCuration.apply("IL", channels, CatalogSections.group(channels));
        assertEquals(Collections.singletonList(thirteen), curated.get("news"));
        assertEquals(Collections.singletonList(thirteen), curated.get("general"));

        Map<String, List<Channel>> rows = CatalogSections.deduplicate(curated);
        assertEquals(Collections.singletonList(thirteen), rows.get("news"));
        assertFalse("general should be dropped once it is emptied", rows.containsKey("general"));
    }

    @Test public void otherNewsOutranksGeneralButNotNews() {
        Channel curated = channel("Kan11.il", "Kan 11", "news");
        Channel secondary = channel("Secondary.il", "Secondary", "news", "general");
        List<Channel> channels = Arrays.asList(curated, secondary);
        Map<String, List<Channel>> rows = CatalogSections.deduplicate(
                NewsCuration.apply("IL", channels, CatalogSections.group(channels)));
        assertEquals(Collections.singletonList(curated), rows.get("news"));
        assertEquals(Collections.singletonList(secondary), rows.get("other_news"));
        assertFalse(rows.containsKey("general"));
    }

    @Test public void unrankedRowsAreResolvedAlphabeticallyAndOrderIsPreserved() {
        Channel shared = channel("Shared.il", "Shared", "zulu", "alpha");
        Map<String, List<Channel>> rows =
                CatalogSections.deduplicate(CatalogSections.group(Collections.singletonList(shared)));
        assertEquals(Collections.singletonList(shared), rows.get("alpha"));
        assertFalse(rows.containsKey("zulu"));
    }

    @Test public void rowIterationOrderSurvivesDeduplication() {
        Map<String, List<Channel>> source = new LinkedHashMap<>();
        source.put("general", new java.util.ArrayList<>(
                Collections.singletonList(channel("a", "A", "general"))));
        source.put("news", new java.util.ArrayList<>(
                Collections.singletonList(channel("b", "B", "news"))));
        assertEquals(Arrays.asList("general", "news"),
                new java.util.ArrayList<>(CatalogSections.deduplicate(source).keySet()));
    }

    @Test public void singleChannelRowsAreFoldedIntoGeneral() {
        Channel knesset = channel("KnessetChannel.il", "Knesset", "legislative");
        Channel educational = channel("KanEducational.il", "Educational", "education");
        Channel plain = channel("Plain.il", "Plain", "general");
        Channel kidsOne = channel("Kid1.il", "Kid one", "kids");
        Channel kidsTwo = channel("Kid2.il", "Kid two", "kids");
        Map<String, List<Channel>> rows = CatalogSections.collapseSingleChannelRows(
                CatalogSections.deduplicate(CatalogSections.group(
                        Arrays.asList(knesset, educational, plain, kidsOne, kidsTwo))));
        assertFalse(rows.containsKey("legislative"));
        assertFalse(rows.containsKey("education"));
        assertEquals(Arrays.asList(educational, knesset, plain), rows.get("general"));
        assertEquals(Arrays.asList(kidsOne, kidsTwo), rows.get("kids"));
    }

    @Test public void curatedNewsRowsAreNeverFolded() {
        Channel curated = channel("Kan11.il", "Kan 11", "news");
        Channel secondary = channel("Channel9.il", "Channel 9", "news");
        List<Channel> channels = Arrays.asList(curated, secondary);
        Map<String, List<Channel>> rows = CatalogSections.collapseSingleChannelRows(
                CatalogSections.deduplicate(
                        NewsCuration.apply("IL", channels, CatalogSections.group(channels))));
        assertEquals(Collections.singletonList(curated), rows.get("news"));
        assertEquals(Collections.singletonList(secondary), rows.get("other_news"));
        assertFalse(rows.containsKey("general"));
    }

    @Test public void israelCategoryCorrectionsMoveChannelsToTheRightRow() {
        assertEquals(Collections.singletonList("music"),
                IsraelChannelCategories.categories("IL", "Channel24.il",
                        Collections.singletonList("general")));
        assertEquals(Collections.singletonList("documentary"),
                IsraelChannelCategories.categories("IL", "FreeTVDoco.il", Collections.emptyList()));
        assertEquals(Collections.singletonList("kids"),
                IsraelChannelCategories.categories("IL", "Baby.il", Collections.emptyList()));
        assertEquals(Collections.singletonList("sports"),
                IsraelChannelCategories.categories("IL", "5Sport.il",
                        Collections.singletonList("sports")));
        assertEquals(Collections.singletonList("general"),
                IsraelChannelCategories.categories("US", "Channel24.il",
                        Collections.singletonList("general")));
    }
}
