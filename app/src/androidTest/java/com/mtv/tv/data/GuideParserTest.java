package com.mtv.tv.data;

import static org.junit.Assert.*;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.mtv.tv.domain.GuideSchedule;
import com.mtv.tv.domain.Program;
import java.io.IOException;
import java.io.StringReader;
import java.time.Instant;
import java.util.Map;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class GuideParserTest {
    @Test public void parsesUtcOffsetsAndTransitionsWithoutResolvingDoctype() throws Exception {
        String xml = "<?xml version=\"1.0\"?><!DOCTYPE tv SYSTEM \"file:///does-not-exist\">"
                + "<tv><programme channel=\"Keshet12.il@SD\" start=\"20261225100000 +0200\" "
                + "stop=\"20261225110000 +0200\"><title>תוכנית ראשונה</title></programme>"
                + "<programme channel=\"Keshet12.il@SD\" start=\"20261225090000 +0000\" "
                + "stop=\"20261225100000 +0000\"><title>תוכנית הבאה</title></programme>"
                + "<programme channel=\"Other.il@HD\" start=\"20261225080000 +0000\" "
                + "stop=\"20261225100000 +0000\"><title>Wrong feed</title></programme></tv>";
        long first = Instant.parse("2026-12-25T08:30:00Z").toEpochMilli();
        long boundary = Instant.parse("2026-12-25T09:00:00Z").toEpochMilli();
        Map<String, GuideSchedule> parsed = new GuideParser().parse(new StringReader(xml), first);
        GuideSchedule schedule = parsed.get("Keshet12.il@SD");
        assertNotNull(schedule);
        assertEquals("תוכנית ראשונה", schedule.current(first).title);
        assertEquals(boundary, schedule.nextChange(first));
        assertEquals("תוכנית הבאה", schedule.current(boundary).title);
        assertFalse(parsed.containsKey("Other.il@HD"));
        Program current = schedule.current(first);
        assertEquals("תוכנית ראשונה",
                GuidePoller.title(java.util.Collections.singletonMap("Keshet12.il@SD",
                        new Program(current.title, 0, Long.MAX_VALUE)), "Keshet12.il"));
        assertNull(GuidePoller.title(java.util.Collections.emptyMap(), "Other.il"));
    }

    @Test public void invalidRootAndMalformedXmlFail() throws Exception {
        for (String xml : new String[]{"<html/>", "<tv><programme"}) {
            try {
                new GuideParser().parse(new StringReader(xml), 0);
                fail("Expected invalid guide to fail");
            } catch (IOException expected) {
                assertNotNull(expected.getMessage());
            }
        }
    }
}
