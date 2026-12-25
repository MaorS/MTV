package com.mtv.tv.data;

import com.mtv.tv.domain.CatalogRepository;
import com.mtv.tv.domain.Channel;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class IptvCatalogRepository implements CatalogRepository {
    private static final String BASE = "https://iptv-org.github.io/api/";
    private final CatalogParser parser = new CatalogParser();

    @Override public List<Channel> load(String countryCode) throws IOException {
        HttpURLConnection channelsConnection = open("channels.json");
        Map<String, Channel> channels;
        try (BufferedReader reader = reader(channelsConnection)) {
            channels = parser.channels(reader, countryCode);
        } finally {
            channelsConnection.disconnect();
        }
        if (channels.isEmpty()) return new ArrayList<>();
        HttpURLConnection streamsConnection = open("streams.json");
        try (BufferedReader reader = reader(streamsConnection)) {
            parser.streams(reader, channels);
        } finally {
            streamsConnection.disconnect();
        }
        return new ArrayList<>(channels.values());
    }

    private HttpURLConnection open(String path) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(BASE + path).openConnection();
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(15000);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "application/json");
        return connection;
    }

    private BufferedReader reader(HttpURLConnection connection) throws IOException {
        int status = connection.getResponseCode();
        if (status != 200) throw new IOException("Catalog returned HTTP " + status);
        return new BufferedReader(new InputStreamReader(
                connection.getInputStream(), StandardCharsets.UTF_8));
    }
}
