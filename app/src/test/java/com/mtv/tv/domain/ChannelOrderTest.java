package com.mtv.tv.domain;

import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.Test;

public class ChannelOrderTest {
    private final Channel a = new Channel("a", "Alpha", Collections.emptyList());
    private final Channel b = new Channel("b", "Beta", Collections.emptyList());
    private final Channel c = new Channel("c", "Charlie", Collections.emptyList());

    private List<String> ids(List<Channel> channels) {
        return channels.stream().map(channel -> channel.id).collect(Collectors.toList());
    }

    @Test public void ordersKnownChannelsAndAppendsNewOnes() {
        assertEquals(Arrays.asList("b", "a", "c"),
                ids(ChannelOrder.arrange(Arrays.asList(a, b, c), Arrays.asList("missing", "b", "a"))));
    }

    @Test public void movingPreservesUnavailableChannelsAndBounds() {
        List<String> saved = Arrays.asList("a", "missing", "b");
        assertEquals(Arrays.asList("b", "missing", "a", "c"),
                ChannelOrder.move(Arrays.asList(a, b, c), saved, "a", 1));
        assertEquals(saved, ChannelOrder.move(Arrays.asList(a, b), saved, "a", -1));
        assertEquals(saved, ChannelOrder.move(Arrays.asList(a, b), saved, "missing", 1));
    }

    @Test public void favoritesAreFirstDeduplicatedAndOrderedSeparately() {
        Map<String, List<Channel>> catalog = new LinkedHashMap<>();
        catalog.put("sports", Arrays.asList(a, b));
        catalog.put("news", Arrays.asList(a, c));
        Map<String, List<Channel>> rows = PersonalizedSections.build(catalog,
                new java.util.HashSet<>(Arrays.asList("a", "c")),
                row -> row.equals(PersonalizedSections.FAVORITES)
                        ? Arrays.asList("c", "a") : Collections.emptyList());
        assertEquals(PersonalizedSections.FAVORITES, rows.keySet().iterator().next());
        assertEquals(Arrays.asList("c", "a"), ids(rows.get(PersonalizedSections.FAVORITES)));
        assertEquals(Arrays.asList("a", "b"), ids(rows.get("sports")));
        assertTrue(PersonalizedSections.build(catalog, Collections.emptySet(),
                row -> Collections.emptyList()).get(PersonalizedSections.FAVORITES).isEmpty());
    }
}
