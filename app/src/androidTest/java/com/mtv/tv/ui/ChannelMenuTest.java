package com.mtv.tv.ui;

import static org.junit.Assert.*;
import android.app.Instrumentation;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ChannelMenuTest {
    @Test public void remoteMovesFocusSelectsActionAndBackDismisses() {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        AtomicInteger choice = new AtomicInteger();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> ChannelMenu.show(activity, "Example",
                    Arrays.asList(new ChannelMenu.Action("Favorite", "*", () -> choice.set(1)),
                            new ChannelMenu.Action("Move right", ">", () -> choice.set(2)))));
            instrumentation.waitForIdleSync();
            awaitFocus(instrumentation, "Favorite");
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN);
            awaitFocus(instrumentation, "Move right");
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER);
            instrumentation.waitForIdleSync();
            assertEquals(2, choice.get());

            scenario.onActivity(activity -> ChannelMenu.show(activity, "Example",
                    Arrays.asList(new ChannelMenu.Action("Favorite", "*", () -> choice.set(1)))));
            instrumentation.waitForIdleSync();
            awaitFocus(instrumentation, "Favorite");
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);
            instrumentation.waitForIdleSync();
            assertEquals(2, choice.get());
            awaitClosed(instrumentation);

            scenario.onActivity(activity -> ChannelMenu.show(activity, "Example",
                    Arrays.asList(new ChannelMenu.Action("Favorite", "*", () -> choice.set(1)))));
            instrumentation.waitForIdleSync();
            awaitFocus(instrumentation, "Favorite");
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN);
            awaitFocus(instrumentation, "Close");
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER);
            instrumentation.waitForIdleSync();
            assertEquals(2, choice.get());
            awaitClosed(instrumentation);
        }
    }

    private static void awaitFocus(Instrumentation instrumentation, String expected) {
        long deadline = SystemClock.elapsedRealtime() + 5000;
        do {
            if (expected.equals(focusedDescription(instrumentation))) return;
            SystemClock.sleep(50);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Focus did not reach " + expected);
    }

    private static void awaitClosed(Instrumentation instrumentation) {
        long deadline = SystemClock.elapsedRealtime() + 5000;
        do {
            AccessibilityNodeInfo root = instrumentation.getUiAutomation().getRootInActiveWindow();
            if (root != null) {
                boolean closed = root.findAccessibilityNodeInfosByText("CHANNEL OPTIONS").isEmpty();
                root.recycle();
                if (closed) return;
            }
            SystemClock.sleep(50);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Menu did not close");
    }

    private static String focusedDescription(Instrumentation instrumentation) {
        AccessibilityNodeInfo root = instrumentation.getUiAutomation().getRootInActiveWindow();
        if (root == null) return "";
        AccessibilityNodeInfo focus = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (focus == null) { root.recycle(); return ""; }
        CharSequence description = focus.getContentDescription();
        String result = description == null ? "" : description.toString();
        focus.recycle();
        root.recycle();
        return result;
    }
}
