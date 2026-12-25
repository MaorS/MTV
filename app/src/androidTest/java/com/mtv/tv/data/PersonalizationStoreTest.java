package com.mtv.tv.data;

import static org.junit.Assert.*;
import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.ChannelMove;
import com.mtv.tv.domain.ChannelPlacement;
import com.mtv.tv.domain.PersonalizedSections;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class PersonalizationStoreTest {
    @Test public void favoritesAndRowOrderPersistAndRemainCountryScoped() {
        Context context = ApplicationProvider.getApplicationContext();
        String prefix = "test." + java.util.UUID.randomUUID();
        String first = prefix + ".first", second = prefix + ".second";
        PersonalizationStore store = new PersonalizationStore(context);
        try {
            store.toggleFavorite(first, "one");
            store.saveOrder(first, "sports", Arrays.asList("two", "one"));
            store.saveOrder(first, "@rows", Arrays.asList("movies", "news"));
            PersonalizationStore reloaded = new PersonalizationStore(context);
            assertEquals(Collections.singleton("one"), reloaded.favorites(first));
            assertEquals(Arrays.asList("two", "one"), reloaded.order(first, "sports"));
            assertEquals(Arrays.asList("movies", "news"), reloaded.order(first, "@rows"));
            assertTrue(reloaded.favorites(second).isEmpty());
            assertTrue(reloaded.order(second, "sports").isEmpty());
            assertTrue(reloaded.order(second, "@rows").isEmpty());
            assertTrue(reloaded.order(first, "news").isEmpty());
            reloaded.toggleFavorite(first, "one");
            assertTrue(new PersonalizationStore(context).favorites(first).isEmpty());
        } finally {
            context.getSharedPreferences("personalization", Context.MODE_PRIVATE).edit()
                    .remove("favorites." + first).remove("order." + first + ".sports")
                    .remove("order." + first + ".@rows").commit();
        }
    }

    @Test public void channelPlacementPersistsWithoutLosingFavoritesOrOtherCountries() {
        Context context = ApplicationProvider.getApplicationContext();
        String country = "move." + java.util.UUID.randomUUID();
        String other = country + ".other";
        PersonalizationStore store = new PersonalizationStore(context);
        Channel a = new Channel("a", "A", Collections.emptyList());
        Channel b = new Channel("b", "B", Collections.emptyList());
        Map<String, List<Channel>> catalog = new LinkedHashMap<>();
        catalog.put("news", Collections.singletonList(a));
        catalog.put("movies", Collections.singletonList(b));
        try {
        store.toggleFavorite(country, "missing");
        store.toggleFavorite(other, "a");
        Map<String, List<Channel>> rows = PersonalizedSections.build(catalog,
                store.favorites(country), key -> store.order(country, key));
        ChannelMove move = new ChannelMove(rows, "news", a);
        assertTrue(move.vertical(1));
        assertTrue(move.horizontal(1));
        assertTrue(store.saveMove(country, catalog, move));
        PersonalizationStore reloaded = new PersonalizationStore(context);
        Map<String, List<Channel>> placed = ChannelPlacement.apply(catalog, reloaded.placements(country));
        assertTrue(placed.get("news").isEmpty());
        assertEquals(Arrays.asList(b, a), com.mtv.tv.domain.ChannelOrder.arrange(
                placed.get("movies"), reloaded.order(country, "movies")));
        assertEquals(Collections.singleton("missing"), reloaded.favorites(country));
        assertEquals(Collections.singleton("a"), reloaded.favorites(other));
        assertTrue(reloaded.placements(other).isEmpty());
        } finally {
        context.getSharedPreferences("personalization", Context.MODE_PRIVATE).edit()
                .remove("favorites." + country).remove("favorites." + other)
                .remove("placements." + country).remove("order." + country + ".news")
                .remove("order." + country + ".movies").commit();
        }
    }

    @Test public void invalidPlacementIsReportedAndNotOverwritten() {
        Context context = ApplicationProvider.getApplicationContext();
        String country = "invalid." + java.util.UUID.randomUUID();
        android.content.SharedPreferences prefs =
                context.getSharedPreferences("personalization", Context.MODE_PRIVATE);
        Channel a = new Channel("a", "A", Collections.emptyList());
        Map<String, List<Channel>> catalog = new LinkedHashMap<>();
        catalog.put("news", Collections.singletonList(a));
        Map<String, List<Channel>> rows = new LinkedHashMap<>();
        rows.put("news", Collections.singletonList(a));
        try {
            prefs.edit().putString("placements." + country, "{invalid").commit();
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                    assertFalse(new PersonalizationStore(context).saveMove(country, catalog,
                            new ChannelMove(rows, "news", a))));
            assertEquals("{invalid", prefs.getString("placements." + country, ""));
        } finally {
            prefs.edit().remove("placements." + country).commit();
        }
    }
}
