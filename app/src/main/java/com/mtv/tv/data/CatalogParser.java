package com.mtv.tv.data;

import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.IsraelChannelCategories;
import com.mtv.tv.domain.IsraelChannelNames;
import com.mtv.tv.domain.Stream;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CatalogParser {
    public Map<String, Channel> channels(Reader input, String country) throws IOException {
        Map<String, Channel> result = new LinkedHashMap<>();
        JsonReader json = new JsonReader(input);
        json.beginArray();
        while (json.hasNext()) {
            checkCancelled();
            String id = null, name = null, region = null, closed = null;
            boolean adult = false;
            List<String> categories = new ArrayList<>();
            List<String> alternatives = new ArrayList<>();
            json.beginObject();
            while (json.hasNext()) {
                switch (json.nextName()) {
                    case "id": id = text(json); break;
                    case "name": name = text(json); break;
                    case "country": region = text(json); break;
                    case "closed": closed = text(json); break;
                    case "is_nsfw": adult = json.nextBoolean(); break;
                    case "categories":
                        json.beginArray();
                        while (json.hasNext()) categories.add(text(json));
                        json.endArray(); break;
                    case "alt_names":
                        if (json.peek() == JsonToken.NULL) { json.nextNull(); break; }
                        json.beginArray();
                        while (json.hasNext()) alternatives.add(text(json));
                        json.endArray(); break;
                    default: json.skipValue();
                }
            }
            json.endObject();
            if (id != null && name != null && country.equalsIgnoreCase(region)
                    && !adult && closed == null) {
                result.put(id, new Channel(id,
                        IsraelChannelNames.display(country, id, name, alternatives),
                        IsraelChannelCategories.categories(country, id, categories), name));
            }
        }
        json.endArray();
        return result;
    }

    public void streams(Reader input, Map<String, Channel> channels) throws IOException {
        JsonReader json = new JsonReader(input);
        json.beginArray();
        while (json.hasNext()) {
            checkCancelled();
            String id = null, url = null, agent = null, referrer = null;
            json.beginObject();
            while (json.hasNext()) {
                switch (json.nextName()) {
                    case "channel": id = text(json); break;
                    case "url": url = text(json); break;
                    case "user_agent": agent = text(json); break;
                    case "referrer": referrer = text(json); break;
                    default: json.skipValue();
                }
            }
            json.endObject();
            Channel channel = channels.get(id);
            if (channel != null && isHls(url) && channel.streams.size() < 5
                    && safeHeader(agent) && safeHeader(referrer)) {
                channel.streams.add(new Stream(url, agent, referrer));
            }
        }
        json.endArray();
    }

    private static boolean isHls(String value) {
        if (value == null) return false;
        try {
            URI uri = new URI(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getPath() != null
                    && uri.getPath().toLowerCase(Locale.ROOT).endsWith(".m3u8");
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private static boolean safeHeader(String value) {
        return value == null || (!value.contains("\r") && !value.contains("\n"));
    }

    private static String text(JsonReader json) throws IOException {
        if (json.peek() == JsonToken.NULL) { json.nextNull(); return null; }
        return json.nextString();
    }

    private static void checkCancelled() throws IOException {
        if (Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
    }
}
