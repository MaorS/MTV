package com.mtv.tv.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class GuideSchedule {
    private static final int MAX_PROGRAMS = 16;
    private final List<Program> programs = new ArrayList<>();

    public void add(Program program, long now) {
        if (program.title == null || program.title.trim().isEmpty()
                || program.endMillis <= now || program.endMillis <= program.startMillis) return;
        programs.add(program);
        programs.sort(Comparator.comparingLong(p -> p.startMillis));
        if (programs.size() > MAX_PROGRAMS) programs.remove(programs.size() - 1);
    }

    public Program current(long now) {
        for (Program program : programs) if (program.isCurrent(now)) return program;
        return null;
    }

    public long nextChange(long now) {
        long next = Long.MAX_VALUE;
        for (Program program : programs) {
            if (program.startMillis > now) next = Math.min(next, program.startMillis);
            if (program.endMillis > now) next = Math.min(next, program.endMillis);
        }
        return next;
    }
}
