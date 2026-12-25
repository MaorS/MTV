package com.mtv.tv.data;

import com.mtv.tv.domain.GuideSchedule;
import com.mtv.tv.domain.Program;
import java.io.IOException;
import java.io.Reader;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

public final class GuideParser {
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss xx", Locale.US);
    private static final int MAX_CHANNELS = 3000;

    public Map<String, GuideSchedule> parse(Reader reader, long now) throws IOException {
        try {
            XmlPullParser parser = XmlPullParserFactory.newInstance().newPullParser();
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false);
            parser.setInput(reader);
            Map<String, GuideSchedule> result = new LinkedHashMap<>();
            String id = null, title = null;
            long start = 0, end = 0;
            boolean root = false;
            for (int event = parser.next(); event != XmlPullParser.END_DOCUMENT;
                 event = parser.next()) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("Cancelled");
                if (event == XmlPullParser.START_TAG && parser.getDepth() == 1) {
                    if (!"tv".equals(parser.getName())) throw new IOException("Invalid guide root");
                    root = true;
                }
                if (event == XmlPullParser.START_TAG && "programme".equals(parser.getName())) {
                    id = validId(parser.getAttributeValue(null, "channel"));
                    start = time(parser.getAttributeValue(null, "start"));
                    end = time(parser.getAttributeValue(null, "stop"));
                    title = null;
                } else if (event == XmlPullParser.START_TAG && id != null
                        && title == null && "title".equals(parser.getName())) {
                    title = parser.nextText().trim();
                } else if (event == XmlPullParser.END_TAG && "programme".equals(parser.getName())) {
                    if (id != null && title != null && title.length() <= 300
                            && end > now && start > 0 && end > start
                            && (result.containsKey(id) || result.size() < MAX_CHANNELS)) {
                        if (!result.containsKey(id)) result.put(id, new GuideSchedule());
                        result.get(id).add(new Program(title, start, end), now);
                    }
                    id = null;
                }
            }
            if (!root) throw new IOException("Empty program guide");
            return result;
        } catch (XmlPullParserException error) {
            throw new IOException("Invalid program guide", error);
        }
    }

    private static String validId(String id) {
        if (id == null || id.length() > 160 || id.isEmpty()) return null;
        int at = id.indexOf('@');
        return at < 0 || (at == id.length() - 3 && id.endsWith("@SD")) ? id : null;
    }

    private static long time(String value) {
        if (value == null) return 0;
        try {
            return OffsetDateTime.parse(value.trim(), TIME).toInstant().toEpochMilli();
        } catch (DateTimeParseException error) {
            return 0;
        }
    }
}
