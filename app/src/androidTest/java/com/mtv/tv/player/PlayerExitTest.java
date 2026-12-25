package com.mtv.tv.player;

import static org.junit.Assert.*;
import android.content.Context;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.media3.ui.PlayerView;
import androidx.lifecycle.Lifecycle;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.Stream;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class PlayerExitTest {
    private ActivityScenario<PlayerActivity> launchPlayer() {
        Context context = ApplicationProvider.getApplicationContext();
        Channel channel = new Channel("test", "Test", Collections.emptyList());
        channel.streams.add(new Stream("https://192.0.2.1/test.m3u8", null, null));
        Intent intent = new Intent(context, PlayerActivity.class);
        intent.putExtra("channel", channel);
        return ActivityScenario.launch(intent);
    }

    @Test public void playerHasNoExitButtonAndStopReleasesPlayer() {
        try (ActivityScenario<PlayerActivity> scenario = launchPlayer()) {
            scenario.onActivity(activity -> {
                assertFalse(hasExitButton(activity.findViewById(android.R.id.content)));
            });
            scenario.moveToState(Lifecycle.State.CREATED);
            scenario.onActivity(activity -> {
                ViewGroup content = activity.findViewById(android.R.id.content);
                ViewGroup root = (ViewGroup) content.getChildAt(0);
                assertNull(((PlayerView) root.getChildAt(0)).getPlayer());
            });
        }
    }

    @Test public void remoteBackExitsPlayer() {
        try (ActivityScenario<PlayerActivity> scenario = launchPlayer()) {
            scenario.onActivity(activity -> {
                assertTrue(activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)));
                assertTrue(activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)));
                assertTrue(activity.isFinishing());
            });
        }
    }

    private static boolean hasExitButton(View view) {
        if (view instanceof TextView && ((TextView) view).getText().toString().equals("Exit to channels")) {
            return true;
        }
        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                if (hasExitButton(((ViewGroup) view).getChildAt(i))) return true;
            }
        }
        return false;
    }
}
