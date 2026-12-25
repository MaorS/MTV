package com.mtv.tv.data;

import static org.junit.Assert.*;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.CatalogSections;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Map;
import org.junit.Test;

public class CatalogParserTest {
    @Test public void filtersCountryAdultAndClosedChannelsAndJoinsHttpsHls() throws Exception {
        String metadata = "["
                + "{\"id\":\"one\",\"name\":\"One\",\"country\":\"AD\",\"categories\":[\"sports\"],"
                + "\"is_nsfw\":false,\"closed\":null},"
                + "{\"id\":\"adult\",\"name\":\"Adult\",\"country\":\"AD\",\"categories\":[],"
                + "\"is_nsfw\":true,\"closed\":null},"
                + "{\"id\":\"closed\",\"name\":\"Old\",\"country\":\"AD\",\"categories\":[],"
                + "\"is_nsfw\":false,\"closed\":\"2020-01-01\"},"
                + "{\"id\":\"other\",\"name\":\"Other\",\"country\":\"US\",\"categories\":[],"
                + "\"is_nsfw\":false,\"closed\":null}]";
        String streams = "[{\"channel\":\"one\",\"url\":\"http://example.org/a.m3u8\"},"
                + "{\"channel\":\"one\",\"url\":\"https://example.org/video.mp4\"},"
                + "{\"channel\":\"one\",\"url\":\"https://example.org/a.m3u8?x=1\","
                + "\"user_agent\":\"Agent\",\"referrer\":\"https://example.org/\"},"
                + "{\"channel\":null,\"url\":\"https://example.org/a.m3u8\"}]";
        CatalogParser parser = new CatalogParser();
        Map<String, Channel> channels = parser.channels(new StringReader(metadata), "AD");
        parser.streams(new StringReader(streams), channels);
        assertEquals(1, channels.size());
        assertEquals(1, channels.get("one").streams.size());
        assertEquals("Agent", channels.get("one").streams.get(0).userAgent);
        assertEquals("https://example.org/", channels.get("one").streams.get(0).referrer);
        assertEquals(1, CatalogSections.group(new ArrayList<>(channels.values())).get("sports").size());
    }

    @Test public void skipsUnsafeHeadersAndLimitsFallbackSources() throws Exception {
        CatalogParser parser = new CatalogParser();
        String metadata = "[{\"id\":\"one\",\"name\":\"One\",\"country\":\"AD\","
                + "\"categories\":[],\"is_nsfw\":false,\"closed\":null}]";
        Map<String, Channel> channels = parser.channels(new StringReader(metadata), "AD");
        StringBuilder streams = new StringBuilder("[")
                .append("{\"channel\":\"one\",\"url\":\"https://example.org/bad.m3u8\",")
                .append("\"user_agent\":\"bad\\nheader\"},");
        for (int i = 0; i < 7; i++) {
            if (i > 0) streams.append(',');
            streams.append("{\"channel\":\"one\",\"url\":\"https://example.org/")
                    .append(i).append(".m3u8\"}");
        }
        streams.append(']');
        parser.streams(new StringReader(streams.toString()), channels);
        assertEquals(5, channels.get("one").streams.size());
        assertEquals("https://example.org/0.m3u8", channels.get("one").streams.get(0).url);
        assertEquals(1, CatalogSections.group(new ArrayList<>(channels.values())).get("general").size());
    }

    @Test public void malformedCatalogFailsInsteadOfReturningPartialResults() throws Exception {
        try {
            new CatalogParser().channels(new StringReader("[{"), "AD");
            fail("Expected malformed input to fail");
        } catch (java.io.IOException expected) {
            assertNotNull(expected);
        }
    }

    @Test public void israelDisplayNamePreservesIdCategoriesAndStreams() throws Exception {
        String metadata = "[{\"id\":\"Kan11.il\",\"name\":\"Kan 11\",\"country\":\"IL\","
                + "\"categories\":[\"news\"],\"alt_names\":[\"כאן 11\"],"
                + "\"is_nsfw\":false,\"closed\":null}]";
        CatalogParser parser = new CatalogParser();
        Map<String, Channel> channels = parser.channels(new StringReader(metadata), "IL");
        parser.streams(new StringReader("[{\"channel\":\"Kan11.il\","
                + "\"url\":\"https://example.org/live.m3u8\"}]"), channels);
        assertEquals("כאן 11", channels.get("Kan11.il").name);
        assertEquals("Kan11.il", channels.get("Kan11.il").id);
        assertEquals("news", channels.get("Kan11.il").categories.get(0));
        assertEquals(1, channels.get("Kan11.il").streams.size());
    }
}
