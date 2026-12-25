package com.mtv.tv.data;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import com.mtv.tv.domain.GuideSchedule;
import com.mtv.tv.domain.Program;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class GuidePoller {
    private static final long INTERVAL = 30 * 60_000;
    private static final long RETRY = 5 * 60_000;
    private static final GuidePoller INSTANCE = new GuidePoller();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Map<Consumer<Map<String, Program>>, Boolean> listeners = new LinkedHashMap<>();
    private final Runnable timer = this::tick;
    private Map<String, GuideSchedule> schedules = Collections.emptyMap();
    private Map<String, Program> programs = Collections.emptyMap();
    private long nextFetch;
    private boolean loading;

    private GuidePoller() {}

    public static GuidePoller instance() { return INSTANCE; }

    public void observe(Consumer<Map<String, Program>> listener) {
        listeners.put(listener, true);
        tick();
        listener.accept(programs);
    }

    public void remove(Consumer<Map<String, Program>> listener) {
        listeners.remove(listener);
        if (listeners.isEmpty()) handler.removeCallbacks(timer);
    }

    private void tick() {
        handler.removeCallbacks(timer);
        if (listeners.isEmpty()) return;
        long now = System.currentTimeMillis();
        Map<String, Program> current = new LinkedHashMap<>();
        long delay = INTERVAL;
        for (Map.Entry<String, GuideSchedule> entry : schedules.entrySet()) {
            GuideSchedule schedule = entry.getValue();
            Program program = schedule.current(now);
            if (program != null) {
                current.put(entry.getKey(), program);
            }
            long boundary = schedule.nextChange(now);
            if (boundary != Long.MAX_VALUE) delay = Math.min(delay, Math.max(250, boundary - now));
        }
        if (!current.equals(programs)) {
            programs = current;
            notifyListeners();
        }
        long elapsed = SystemClock.elapsedRealtime();
        if (!loading && elapsed >= nextFetch) {
            loading = true;
            nextFetch = elapsed + INTERVAL;
            worker.execute(this::fetch);
        }
        if (!loading) delay = Math.min(delay, Math.max(250, nextFetch - elapsed));
        handler.postDelayed(timer, delay);
    }

    private void fetch() {
        Map<String, GuideSchedule> result = null;
        try {
            result = new GuideRepository().load();
        } catch (IOException error) {
            Log.w("MTVGuide", "Program guide unavailable", error);
        }
        Map<String, GuideSchedule> loaded = result;
        handler.post(() -> {
            loading = false;
            if (loaded != null) schedules = loaded;
            nextFetch = SystemClock.elapsedRealtime() + (loaded != null ? INTERVAL : RETRY);
            tick();
        });
    }

    public static String title(Map<String, Program> programs, String channelId) {
        Program program = programs.get(channelId);
        if (program == null) program = programs.get(channelId + "@SD");
        return program != null && program.isCurrent(System.currentTimeMillis()) ? program.title : null;
    }

    private void notifyListeners() {
        for (Consumer<Map<String, Program>> listener : new ArrayList<>(listeners.keySet())) {
            listener.accept(programs);
        }
    }
}
