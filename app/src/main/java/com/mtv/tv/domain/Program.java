package com.mtv.tv.domain;

public final class Program {
    public final String title;
    public final long startMillis;
    public final long endMillis;

    public Program(String title, long startMillis, long endMillis) {
        this.title = title;
        this.startMillis = startMillis;
        this.endMillis = endMillis;
    }

    public boolean isCurrent(long now) {
        return title != null && !title.trim().isEmpty()
                && startMillis <= now && now < endMillis;
    }
}
