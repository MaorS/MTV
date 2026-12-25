package com.mtv.tv.ui;

import static org.junit.Assert.*;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.Program;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MoveFocusTest {
    @Test public void movingBetweenRowsNeverFocusesSettings() {
        Context context = ApplicationProvider.getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences("preferences", Context.MODE_PRIVATE);
        boolean hadCountry = prefs.contains("country");
        String oldCountry = prefs.getString("country", "");
        String testCountry = "focus." + java.util.UUID.randomUUID();
        prefs.edit().remove("country").commit();
        Channel one = new Channel("test-one", "One", Collections.emptyList());
        Channel two = new Channel("test-two", "Two", Collections.emptyList());
        Map<String, List<Channel>> catalog = new LinkedHashMap<>();
        catalog.put("news", Arrays.asList(one, two));
        catalog.put("movies", Collections.singletonList(two));
        AtomicReference<BrowseScreen> screen = new AtomicReference<>();
        AtomicInteger settingsFocus = new AtomicInteger();
        AtomicInteger settingsOpened = new AtomicInteger();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                BrowseScreen browse = new BrowseScreen(activity, testCountry, catalog,
                        settingsOpened::incrementAndGet, channel -> {});
                screen.set(browse);
                browse.show();
                View content = activity.findViewById(android.R.id.content);
                content.getViewTreeObserver().addOnGlobalFocusChangeListener((oldView, newView) -> {
                    if (newView instanceof SettingsButton) settingsFocus.incrementAndGet();
                });
            });
            awaitCard(scenario, false, "News");
            scenario.onActivity(activity -> {
                View focused = activity.getCurrentFocus();
                long now = System.currentTimeMillis();
                screen.get().setPrograms(Collections.singletonMap("test-one@SD",
                        new Program("Current show", now - 1000, now + 60_000)));
                assertSame(focused, activity.getCurrentFocus());
                assertTrue(focused.getContentDescription().toString().contains("Current show"));
            });
            scenario.onActivity(activity -> screen.get().beginMove("news", one));
            awaitCard(scenario, true, "News");
            press(scenario, screen.get(), KeyEvent.KEYCODE_DPAD_UP);
            awaitCard(scenario, true, "Favorites");
            press(scenario, screen.get(), KeyEvent.KEYCODE_DPAD_DOWN);
            awaitCard(scenario, true, "News");
            press(scenario, screen.get(), KeyEvent.KEYCODE_DPAD_DOWN);
            awaitCard(scenario, true, "Movies");
            press(scenario, screen.get(), KeyEvent.KEYCODE_BACK);
            awaitCard(scenario, false, "News");
            scenario.onActivity(activity -> screen.get().beginMove("news", one));
            awaitCard(scenario, true, "News");
            press(scenario, screen.get(), KeyEvent.KEYCODE_DPAD_DOWN);
            awaitCard(scenario, true, "Movies");
            press(scenario, screen.get(), KeyEvent.KEYCODE_DPAD_CENTER);
            awaitCard(scenario, false, "Movies");
            SystemClock.sleep(300);
            assertEquals("Settings received transient focus during a move", 0, settingsFocus.get());
            awaitSettings(scenario);
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER);
            assertEquals(1, settingsOpened.get());
        } finally {
            SharedPreferences.Editor editor = prefs.edit();
            if (hadCountry) editor.putString("country", oldCountry); else editor.remove("country");
            editor.commit();
            context.getSharedPreferences("personalization", Context.MODE_PRIVATE).edit()
                    .remove("placements." + testCountry).remove("favorites." + testCountry)
                    .remove("order." + testCountry + ".news").remove("order." + testCountry + ".movies")
                    .commit();
        }
    }

    private static void press(ActivityScenario<MainActivity> scenario, BrowseScreen screen, int key) {
        scenario.onActivity(activity -> {
            assertTrue(screen.handleKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key)));
            assertTrue(screen.handleKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key)));
        });
    }

    private static void awaitSettings(ActivityScenario<MainActivity> scenario) {
        long deadline = SystemClock.elapsedRealtime() + 5000;
        AtomicReference<Boolean> focused = new AtomicReference<>(false);
        AtomicReference<String> description = new AtomicReference<>("");
        do {
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_UP);
            SystemClock.sleep(250);
            scenario.onActivity(activity -> {
                View current = activity.getCurrentFocus();
                focused.set(current instanceof SettingsButton);
                description.set(String.valueOf(current));
            });
            if (focused.get()) return;
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Settings is not reachable after canceling a move: " + description.get());
    }

    private static void awaitCard(ActivityScenario<MainActivity> scenario, boolean moving, String row) {
        long deadline = SystemClock.elapsedRealtime() + 5000;
        AtomicReference<String> description = new AtomicReference<>("");
        AtomicReference<String> section = new AtomicReference<>("");
        do {
            scenario.onActivity(activity -> {
                View focus = activity.getCurrentFocus();
                CharSequence label = focus == null ? null : focus.getContentDescription();
                description.set(label == null ? "" : label.toString());
                ViewParent parent = focus == null ? null : focus.getParent();
                parent = parent == null ? null : parent.getParent();
                if (parent instanceof ViewGroup && ((ViewGroup) parent).getChildAt(0) instanceof TextView) {
                    section.set(((TextView) ((ViewGroup) parent).getChildAt(0)).getText().toString());
                } else section.set("");
            });
            if (description.get().startsWith("One") && description.get().contains("moving") == moving
                    && row.equals(section.get())) return;
            SystemClock.sleep(50);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Channel did not receive focus in " + row + ": " + description.get() + " / " + section.get());
    }
}
