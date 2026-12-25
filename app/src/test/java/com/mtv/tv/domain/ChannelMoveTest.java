package com.mtv.tv.domain;

import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class ChannelMoveTest {
    private final Channel a = new Channel("a", "A", Collections.emptyList());
    private final Channel b = new Channel("b", "B", Collections.emptyList());
    private final Channel c = new Channel("c", "C", Collections.emptyList());

    @Test public void previewMovesWithinAndAcrossRowsWithoutChangingOriginal() {
        Map<String, List<Channel>> rows = rows(Collections.emptyList(),
                Arrays.asList(a, b), Arrays.asList(c));
        ChannelMove move = new ChannelMove(rows, "news", a);
        assertTrue(move.horizontal(1));
        assertEquals(Arrays.asList(b, a), move.preview().get("news"));
        assertTrue(move.vertical(1));
        assertEquals(Collections.singletonList(b), move.preview().get("news"));
        assertEquals(Arrays.asList(c, a), move.preview().get("movies"));
        assertEquals(Arrays.asList(a, b), rows.get("news"));
        assertTrue(move.vertical(-1));
        assertEquals(Arrays.asList(b, a), move.preview().get("news"));
    }

    @Test public void favoritesKeepCategoryOnEntryAndRemoveFavoriteOnExit() {
        Map<String, List<Channel>> rows = rows(Collections.emptyList(),
                Arrays.asList(a, b), Arrays.asList(c));
        ChannelMove add = new ChannelMove(rows, "news", a);
        assertTrue(add.vertical(-1));
        assertEquals(Collections.singletonList(a), add.preview().get("@favorites"));
        assertEquals(Arrays.asList(a, b), add.preview().get("news"));
        ChannelMove remove = new ChannelMove(add.preview(), "@favorites", a);
        assertTrue(remove.vertical(1));
        assertTrue(remove.preview().get("@favorites").isEmpty());
        assertEquals(Arrays.asList(a, b), remove.preview().get("news"));
    }

    @Test public void existingDestinationIsReorderedWithoutDuplicates() {
        Map<String, List<Channel>> rows = rows(Collections.emptyList(),
                Arrays.asList(a, b), Arrays.asList(c, a));
        ChannelMove move = new ChannelMove(rows, "news", a);
        assertTrue(move.vertical(1));
        assertEquals(Arrays.asList(a, c), move.preview().get("movies"));
        assertEquals(Collections.singletonList(b), move.preview().get("news"));
        assertFalse(move.horizontal(-1));
    }

    @Test public void placementsFollowAvailableChannelsAndRestoreDefaults() {
        Map<String, List<Channel>> catalog = rows(Collections.emptyList(),
                Arrays.asList(a, b), Arrays.asList(c));
        catalog.remove("@favorites");
        Map<String, Map<String, Boolean>> changes = new LinkedHashMap<>();
        ChannelPlacement.update(changes, catalog, "news", "a", false);
        ChannelPlacement.update(changes, catalog, "movies", "a", true);
        assertEquals(Collections.singletonList(b), ChannelPlacement.apply(catalog, changes).get("news"));
        assertEquals(Arrays.asList(c, a), ChannelPlacement.apply(catalog, changes).get("movies"));
        Map<String, List<Channel>> unavailable = rows(Collections.emptyList(),
                Collections.singletonList(b), Collections.singletonList(c));
        unavailable.remove("@favorites");
        assertEquals(Collections.singletonList(c), ChannelPlacement.apply(unavailable, changes).get("movies"));
        assertEquals(Arrays.asList(c, a), ChannelPlacement.apply(catalog, changes).get("movies"));
        ChannelPlacement.update(changes, catalog, "news", "a", true);
        ChannelPlacement.update(changes, catalog, "movies", "a", false);
        assertTrue(changes.isEmpty());
    }

    private static Map<String, List<Channel>> rows(List<Channel> favorites,
                                                    List<Channel> news, List<Channel> movies) {
        Map<String, List<Channel>> result = new LinkedHashMap<>();
        result.put("@favorites", new ArrayList<>(favorites));
        result.put("news", new ArrayList<>(news));
        result.put("movies", new ArrayList<>(movies));
        return result;
    }
}
