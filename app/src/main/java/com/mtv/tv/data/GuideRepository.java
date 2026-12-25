package com.mtv.tv.data;

import com.mtv.tv.domain.GuideSchedule;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.GZIPInputStream;

public final class GuideRepository {
    private static final String URL = "https://broadcastatlas.com/guide.xml.gz";

    public Map<String, GuideSchedule> load() throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(URL).openConnection();
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(15000);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept-Encoding", "identity");
        try {
            int status = connection.getResponseCode();
            if (status != 200) throw new IOException("Program guide returned HTTP " + status);
            try (InputStream compressed = new LimitedStream(connection.getInputStream(), 4 * 1024 * 1024);
                 InputStream xml = new LimitedStream(new GZIPInputStream(compressed), 16 * 1024 * 1024);
                 InputStreamReader reader = new InputStreamReader(xml, StandardCharsets.UTF_8)) {
                return new GuideParser().parse(reader, System.currentTimeMillis());
            }
        } finally {
            connection.disconnect();
        }
    }

    private static final class LimitedStream extends FilterInputStream {
        private final long limit;
        private long count;
        LimitedStream(InputStream input, long limit) { super(input); this.limit = limit; }
        @Override public int read() throws IOException {
            int value = in.read();
            if (value >= 0) check(1);
            return value;
        }
        @Override public int read(byte[] buffer, int offset, int length) throws IOException {
            int read = in.read(buffer, offset, length);
            if (read > 0) check(read);
            return read;
        }
        private void check(int amount) throws IOException {
            count += amount;
            if (count > limit) throw new IOException("Program guide exceeds size limit");
        }
    }
}
