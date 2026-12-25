package com.mtv.tv.domain;

import static org.junit.Assert.*;
import org.junit.Test;

public class GuideScheduleTest {
    @Test public void returnsOnlyCurrentlyScheduledProgramsAndHandlesGaps() {
        GuideSchedule schedule = new GuideSchedule();
        schedule.add(new Program("Later", 30, 40), 10);
        schedule.add(new Program("Now", 5, 20), 10);
        schedule.add(new Program("Expired", 0, 10), 10);
        assertEquals("Now", schedule.current(10).title);
        assertNull(schedule.current(20));
        assertEquals(30, schedule.nextChange(20));
        assertEquals("Later", schedule.current(30).title);
        assertNull(schedule.current(40));
    }

    @Test public void keepsEarliestFutureEntriesWhenFeedIsUnordered() {
        GuideSchedule schedule = new GuideSchedule();
        for (int i = 30; i >= 0; i--) {
            schedule.add(new Program("Show " + i, 100 + i * 10, 110 + i * 10), 100);
        }
        assertEquals("Show 0", schedule.current(100).title);
        assertEquals("Show 15", schedule.current(250).title);
        assertNull(schedule.current(260));
    }
}
