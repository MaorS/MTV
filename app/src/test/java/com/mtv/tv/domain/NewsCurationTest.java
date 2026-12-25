package com.mtv.tv.domain;

import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.Test;

public class NewsCurationTest {
    private Channel channel(String id, String category, boolean available) {
        Channel channel = new Channel(id, id, Collections.singletonList(category));
        if (available) channel.streams.add(new Stream("https://example.test/test.m3u8", null, null));
        return channel;
    }

    @Test public void israelNewsUsesOnlyRequestedAvailableChannelsInOrder() {
        List<Channel> channels = Arrays.asList(
                channel("Channel16.il", "general", true),
                channel("Other.il", "news", true),
                channel("i24NEWSHebrew.il", "news", true),
                channel("Now14.il", "general", true),
                channel("Channel13.il", "general", true),
                channel("Keshet12.il", "general", true),
                channel("Kan11.il", "general", true));
        Map<String, List<Channel>> rows = NewsCuration.apply("IL", channels,
                CatalogSections.group(channels));
        assertEquals(Arrays.asList("Kan11.il", "Keshet12.il", "Channel13.il", "Now14.il",
                "i24NEWSHebrew.il", "Channel16.il"), ids(rows.get("news")));
        assertEquals(Collections.singletonList("Other.il"), ids(rows.get("other_news")));
        assertTrue(NewsCuration.missing(rows.get("news")).isEmpty());
        Map<String, List<Channel>> personalized = PersonalizedSections.build(rows,
                Collections.singleton("Other.il"), ignored -> Collections.emptyList());
        assertEquals(Collections.singletonList("Other.il"),
                ids(personalized.get(PersonalizedSections.FAVORITES)));
        assertEquals(Arrays.asList("Channel13.il", "Kan11.il", "Keshet12.il", "Now14.il",
                "i24NEWSHebrew.il", "Channel16.il"),
                ids(ChannelOrder.arrange(rows.get("news"), Collections.singletonList("Channel13.il"))));
    }

    @Test public void missingChannelsAreReportedWithoutInventingSources() {
        List<Channel> channels = Arrays.asList(channel("Kan11.il", "general", true),
                channel("Channel13.il", "general", false));
        Map<String, List<Channel>> result = NewsCuration.apply("IL", channels,
                CatalogSections.group(channels));
        assertEquals(Collections.singletonList("Kan11.il"), ids(result.get("news")));
        assertEquals(Arrays.asList("קשת 12", "ערוץ 13", "עכשיו 14",
                "איי 24 ניוז עברית", "ערוץ 16"), NewsCuration.missing(result.get("news")));
        Map<String, List<Channel>> normal = CatalogSections.group(channels);
        assertSame(normal, NewsCuration.apply("US", channels, normal));
    }

    private List<String> ids(List<Channel> channels) {
        return channels.stream().map(channel -> channel.id).collect(Collectors.toList());
    }
}
