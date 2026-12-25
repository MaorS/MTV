package com.mtv.tv.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class CountryAdapterTest {

    @Test public void israelIsPinnedAboveTheAlphabeticalList() {
        List<String> codes = new ArrayList<>(Arrays.asList("US", "IL", "AR", "FR"));
        Collections.sort(codes, CountryAdapter.order());
        assertEquals("IL", codes.get(0));
    }

    @Test public void everyOtherCountryStaysAlphabetical() {
        List<String> codes = new ArrayList<>(Arrays.asList("US", "IL", "AR", "FR"));
        Collections.sort(codes, CountryAdapter.order());
        List<String> rest = codes.subList(1, codes.size());
        List<String> sorted = new ArrayList<>(rest);
        Collections.sort(sorted, (a, b) ->
                CountryAdapter.name(a).compareToIgnoreCase(CountryAdapter.name(b)));
        assertEquals(sorted, rest);
    }

    @Test public void codesBecomeRegionalIndicatorFlags() {
        assertEquals("\uD83C\uDDEE\uD83C\uDDF1", CountryAdapter.flag("IL"));
        assertEquals("\uD83C\uDDFA\uD83C\uDDF8", CountryAdapter.flag("us"));
    }

    @Test public void malformedCodesProduceNoFlag() {
        assertEquals("", CountryAdapter.flag(null));
        assertEquals("", CountryAdapter.flag("I"));
        assertEquals("", CountryAdapter.flag("I1"));
    }

    @Test public void theLabelLeadsWithTheFlagAndKeepsTheCode() {
        String label = CountryAdapter.label("IL");
        assertTrue(label, label.startsWith(CountryAdapter.flag("IL")));
        assertTrue(label, label.endsWith("IL"));
        assertTrue(label, label.contains(CountryAdapter.name("IL")));
    }
}
