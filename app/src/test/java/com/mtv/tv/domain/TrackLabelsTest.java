package com.mtv.tv.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Locale;
import org.junit.Test;

public class TrackLabelsTest {

    @Test public void theStreamsOwnLabelWins() {
        assertEquals("Director commentary",
                TrackLabels.describe("Director commentary", "en", 2, 0, Locale.US));
    }

    @Test public void aBlankLabelFallsBackToTheLanguage() {
        assertEquals("English", TrackLabels.describe("  ", "en", 2, 0, Locale.US));
        assertEquals("Hebrew", TrackLabels.describe(null, "he", 2, 0, Locale.US));
    }

    @Test public void theLanguageIsWrittenInTheViewersLanguage() {
        assertEquals("anglais", TrackLabels.describe(null, "en", 2, 0, Locale.FRANCE));
    }

    @Test public void placeholderLanguageCodesFallBackToAnIndex() {
        assertEquals("Track 1", TrackLabels.describe(null, "und", 2, 0, Locale.US));
        assertEquals("Track 3", TrackLabels.describe(null, null, 2, 2, Locale.US));
        assertEquals("Track 2", TrackLabels.describe("", "  ", 2, 1, Locale.US));
    }

    @Test public void surroundTracksSaySo() {
        assertEquals("English  \u00b7  5.1", TrackLabels.describe(null, "en", 6, 0, Locale.US));
        assertEquals("English  \u00b7  7.1", TrackLabels.describe(null, "en", 8, 0, Locale.US));
        assertEquals("English", TrackLabels.describe(null, "en", 2, 0, Locale.US));
    }

    @Test public void unknownChannelCountsAreNotCalledOut() {
        assertEquals("English", TrackLabels.describe(null, "en", Format.NO_VALUE, 0, Locale.US));
    }

    @Test public void placeholderCodesHaveNoLanguageName() {
        assertNull(TrackLabels.language("zxx", Locale.US));
        assertNull(TrackLabels.language("", Locale.US));
        assertNull(TrackLabels.language(null, Locale.US));
    }

    /** Media3 reports an unknown channel count as -1. */
    private static final class Format {
        static final int NO_VALUE = -1;
    }
}
