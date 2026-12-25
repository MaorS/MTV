package com.mtv.tv.player;

import static org.junit.Assert.*;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.view.WindowManager;
import androidx.media3.ui.PlayerView;
import androidx.media3.common.Player;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.Stream;
import com.mtv.tv.ui.MainActivity;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class PlaybackControlsTest {
    @Test public void screenStaysAwakeWhileActivitiesAreVisible() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> assertTrue((activity.getWindow().getAttributes().flags
                    & WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0));
        }
    }

    @Test public void selectPausesAndRevealsControlsAndMediaPlayHidesThem() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        File audio = new File(context.getCacheDir(), "control-test.wav");
        createAudio(audio);
        Channel channel = new Channel("test", "Test", Collections.emptyList());
        channel.streams.add(new Stream(Uri.fromFile(audio).toString(), null, null));
        Intent intent = new Intent(context, PlayerActivity.class).putExtra("channel", channel);
        try (ActivityScenario<PlayerActivity> scenario = ActivityScenario.launch(intent)) {
            awaitState(scenario, true, false);
            scenario.onActivity(activity -> {
                assertTrue((activity.getWindow().getAttributes().flags
                        & WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0);
                assertTrue(activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT)));
                assertTrue(activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT)));
            });
            awaitState(scenario, true, false);
            key(scenario, KeyEvent.KEYCODE_DPAD_CENTER);
            awaitState(scenario, false, true);
            scenario.onActivity(activity -> assertTrue(
                    activity.findViewById(androidx.media3.ui.R.id.exo_play_pause).hasFocus()));
            key(scenario, KeyEvent.KEYCODE_DPAD_CENTER);
            awaitState(scenario, true, false);
            key(scenario, KeyEvent.KEYCODE_MEDIA_PAUSE);
            awaitState(scenario, false, true);
            key(scenario, KeyEvent.KEYCODE_MEDIA_PLAY);
            awaitState(scenario, true, false);
        } finally {
            assertTrue(audio.delete());
        }
    }

    private static void key(ActivityScenario<PlayerActivity> scenario, int key) {
        scenario.onActivity(activity -> {
            assertTrue(activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key)));
            assertTrue(activity.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key)));
        });
    }

    private static void awaitState(ActivityScenario<PlayerActivity> scenario,
                                   boolean playing, boolean controls) {
        long deadline = SystemClock.elapsedRealtime() + 10000;
        AtomicBoolean matches = new AtomicBoolean();
        do {
            scenario.onActivity(activity -> {
                ViewGroup content = activity.findViewById(android.R.id.content);
                PlayerView view = (PlayerView) ((ViewGroup) content.getChildAt(0)).getChildAt(0);
                matches.set(view.getPlayer() != null
                        && view.getPlayer().getPlayWhenReady() == playing
                        && (!playing || view.getPlayer().getPlaybackState() == Player.STATE_READY)
                        && view.isControllerFullyVisible() == controls);
            });
            if (matches.get()) return;
            SystemClock.sleep(50);
        } while (SystemClock.elapsedRealtime() < deadline);
        fail("Playback/control state did not reach " + playing + "/" + controls);
    }

    private static void createAudio(File file) throws Exception {
        int samples = 8000 * 60;
        ByteBuffer header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
        header.put(new byte[]{'R','I','F','F'}).putInt(36 + samples * 2);
        header.put(new byte[]{'W','A','V','E','f','m','t',' '}).putInt(16);
        header.putShort((short) 1).putShort((short) 1).putInt(8000).putInt(16000);
        header.putShort((short) 2).putShort((short) 16);
        header.put(new byte[]{'d','a','t','a'}).putInt(samples * 2);
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(header.array());
            byte[] silence = new byte[8000];
            for (int i = 0; i < samples * 2 / silence.length; i++) output.write(silence);
        }
    }
}
