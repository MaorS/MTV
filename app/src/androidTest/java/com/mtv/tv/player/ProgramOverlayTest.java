package com.mtv.tv.player;

import static org.junit.Assert.*;
import android.content.Context;
import android.view.View;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ProgramOverlayTest {
    @Test public void showsOnlyKnownProgramWithControls() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = ApplicationProvider.getApplicationContext();
            ProgramOverlay overlay = new ProgramOverlay(context);
            overlay.setProgram("Current show");
            assertEquals(View.GONE, overlay.getVisibility());
            overlay.setControlsVisible(true);
            assertEquals(View.VISIBLE, overlay.getVisibility());
            assertEquals("Now playing\nCurrent show", overlay.getText().toString());
            overlay.setProgram(null);
            assertEquals(View.GONE, overlay.getVisibility());
            overlay.setProgram("Next show");
            overlay.setControlsVisible(false);
            assertEquals(View.GONE, overlay.getVisibility());
        });
    }
}
