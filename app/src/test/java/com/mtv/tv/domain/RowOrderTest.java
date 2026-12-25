package com.mtv.tv.domain;

import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class RowOrderTest {
    @Test public void requestedRowsPrecedeOtherRowsAndFavoritesArePinnedSeparately() {
        List<String> input = Arrays.asList("sports", "music", "general", "movies", "news",
                "education", "entertainment", PersonalizedSections.FAVORITES);
        assertEquals(Arrays.asList("news", "movies", "entertainment", "general", "music",
                "education", "sports"), RowOrder.arrange(input, Collections.emptyList()));
    }

    @Test public void savedOrderPersistsAcrossMissingAndNewRows() {
        List<String> rows = Arrays.asList("news", "movies", "sports");
        List<String> saved = Arrays.asList("movies", "temporarily_missing", "news");
        assertEquals(Arrays.asList("movies", "news", "sports"), RowOrder.arrange(rows, saved));
        List<String> moved = RowOrder.move(rows, saved, "news", -1);
        assertEquals(Arrays.asList("news", "temporarily_missing", "movies", "sports"), moved);
        assertEquals(Arrays.asList("news", "temporarily_missing", "movies", "sports"),
                RowOrder.arrange(Arrays.asList("news", "movies", "sports", "temporarily_missing"), moved));
        assertEquals(saved, RowOrder.move(rows, saved, "movies", -1));
        assertEquals(saved, RowOrder.move(rows, saved, PersonalizedSections.FAVORITES, 1));
    }

    @Test public void personalizedRowsKeepFavoritesFirstWithSavedOrder() {
        java.util.Map<String, List<Channel>> rows = new java.util.LinkedHashMap<>();
        rows.put("news", Collections.emptyList());
        rows.put("movies", Collections.emptyList());
        assertEquals(Arrays.asList(PersonalizedSections.FAVORITES, "movies", "news"),
                new java.util.ArrayList<>(PersonalizedSections.build(rows, Collections.emptySet(),
                        key -> key.equals(RowOrder.PREFERENCE) ? Arrays.asList("movies", "news")
                                : Collections.emptyList()).keySet()));
    }

    @Test public void seriesFollowsMoviesAndReligiousSinksToTheBottom() {
        List<String> available = Arrays.asList("religious", "general", "kids", "series",
                "news", "movies", "entertainment", "music", "documentary");
        assertEquals(Arrays.asList("news", "movies", "series", "entertainment", "general",
                        "music", "documentary", "kids", "religious"),
                RowOrder.arrange(available, Collections.emptyList()));
    }

    @Test public void religiousStaysLastEvenWithOtherUnrankedRows() {
        List<String> available = Arrays.asList("religious", "zulu", "alpha", "news");
        assertEquals(Arrays.asList("news", "alpha", "zulu", "religious"),
                RowOrder.arrange(available, Collections.emptyList()));
    }
}
