package com.mtv.tv.ui;

import static org.junit.Assert.*;
import android.content.Context;
import android.view.accessibility.AccessibilityNodeInfo;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.mtv.tv.domain.Channel;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ChannelCardTest {
    @Test public void cardExposesFavoriteAndLongPressAction() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = ApplicationProvider.getApplicationContext();
            ChannelCard card = new ChannelCard(context);
            card.bind(new Channel("one", "One", Collections.emptyList()), true);
            boolean[] opened = {false};
            card.setOnLongClickListener(view -> { opened[0] = true; return true; });
            AccessibilityNodeInfo info = card.createAccessibilityNodeInfo();
            assertEquals("android.widget.Button", info.getClassName());
            assertTrue(card.getContentDescription().toString().contains("favorite"));
            assertTrue(card.isLongClickable());
            assertTrue(card.performLongClick());
            assertTrue(opened[0]);
            info.recycle();
        });
    }

    @Test public void programIsAccessibleAndClearedOnRebind() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = ApplicationProvider.getApplicationContext();
            ChannelCard card = new ChannelCard(context);
            card.bind(new Channel("one", "One", Collections.emptyList()), false);
            card.setProgram("Current show");
            assertTrue(card.getContentDescription().toString().contains("Current show"));
            card.bind(new Channel("two", "Two", Collections.emptyList()), false);
            assertFalse(card.getContentDescription().toString().contains("Current show"));
        });
    }
}
