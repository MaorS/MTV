package com.mtv.tv.player;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;
import com.mtv.tv.data.GuidePoller;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.Program;
import com.mtv.tv.domain.Stream;
import com.mtv.tv.ui.Ui;
import java.util.Collections;
import java.util.Map;
import java.util.function.Consumer;

public final class PlayerActivity extends AppCompatActivity {
    private Channel channel;
    private PlayerView playerView;
    private FrameLayout root;
    private ExoPlayer player;
    private int sourceIndex;
    private boolean failed;
    private boolean consumedSelect;
    private ProgramOverlay programOverlay;
    private final Consumer<Map<String, Program>> guideListener = programs ->
            programOverlay.setProgram(GuidePoller.title(programs, channel.id));

    @Override public void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        Object value = getIntent().getSerializableExtra("channel");
        if (!(value instanceof Channel) || ((Channel) value).streams.isEmpty()) {
            finish(); return;
        }
        channel = (Channel) value;
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        playerView = new PlayerView(this);
        playerView.setUseController(true);
        playerView.setControllerAutoShow(false);
        playerView.setControllerShowTimeoutMs(0);
        playerView.setKeepContentOnPlayerReset(false);
        playerView.setFocusable(true);
        playerView.setContentDescription("Video player. Press Select to pause and show controls.");
        root.addView(playerView, new FrameLayout.LayoutParams(-1, -1));
        programOverlay = new ProgramOverlay(this);
        root.addView(programOverlay);
        playerView.setControllerVisibilityListener((PlayerView.ControllerVisibilityListener)
                visibility -> programOverlay.setControlsVisible(visibility == View.VISIBLE));
        setContentView(root);
    }

    @Override protected void onStart() {
        super.onStart();
        if (channel != null) {
            if (!failed) startSource();
            GuidePoller.instance().observe(guideListener);
        }
    }

    private void startSource() {
        releasePlayer();
        Stream stream = channel.streams.get(sourceIndex);
        DefaultHttpDataSource.Factory http = new DefaultHttpDataSource.Factory()
                .setConnectTimeoutMs(12000).setReadTimeoutMs(15000);
        if (stream.userAgent != null && !stream.userAgent.isEmpty()) http.setUserAgent(stream.userAgent);
        if (stream.referrer != null && !stream.referrer.isEmpty()) {
            http.setDefaultRequestProperties(Collections.singletonMap("Referer", stream.referrer));
        }
        player = new ExoPlayer.Builder(this)
                .setMediaSourceFactory(new DefaultMediaSourceFactory(
                        new DefaultDataSource.Factory(this, http))).build();
        playerView.setPlayer(player);
        player.addListener(new Player.Listener() {
            @Override public void onPlayWhenReadyChanged(boolean ready, int reason) {
                if (ready) {
                    playerView.hideController();
                    playerView.requestFocus();
                } else {
                    playerView.showController();
                    View playPause = playerView.findViewById(androidx.media3.ui.R.id.exo_play_pause);
                    if (playPause != null) playPause.requestFocus();
                }
            }
            @Override public void onPlayerError(PlaybackException error) {
                if (sourceIndex + 1 < channel.streams.size()) {
                    sourceIndex++;
                    startSource();
                } else showFailure();
            }
        });
        player.setMediaItem(MediaItem.fromUri(stream.url));
        player.prepare();
        player.play();
        playerView.hideController();
        playerView.requestFocus();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) finish();
            return true;
        }
        int key = event.getKeyCode();
        boolean select = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER;
        if (select && event.getAction() == KeyEvent.ACTION_UP && consumedSelect) {
            consumedSelect = false;
            return true;
        }
        if (player != null && !failed) {
            boolean media = key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                    || key == KeyEvent.KEYCODE_MEDIA_PAUSE || key == KeyEvent.KEYCODE_MEDIA_PLAY;
            if (media || (select && player.getPlayWhenReady())) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                    if (key == KeyEvent.KEYCODE_MEDIA_PLAY) player.play();
                    else if (key == KeyEvent.KEYCODE_MEDIA_PAUSE) player.pause();
                    else if (player.getPlayWhenReady()) player.pause(); else player.play();
                    if (select) consumedSelect = true;
                }
                return true;
            }
            if (player.getPlayWhenReady() && (key == KeyEvent.KEYCODE_DPAD_UP
                    || key == KeyEvent.KEYCODE_DPAD_DOWN || key == KeyEvent.KEYCODE_DPAD_LEFT
                    || key == KeyEvent.KEYCODE_DPAD_RIGHT)) return true;
        }
        return super.dispatchKeyEvent(event);
    }

    private void showFailure() {
        failed = true;
        programOverlay.setControlsVisible(false);
        releasePlayer();
        LinearLayout panel = Ui.column(this);
        panel.setGravity(Gravity.CENTER);
        panel.setBackgroundColor(0xee0a0f19);
        panel.addView(Ui.text(this, "Stream unavailable", 28, Ui.WHITE, true));
        TextView detail = Ui.text(this, channel.name
                + " may be offline, restricted in your region, or no longer available.",
                16, Ui.MUTED, false);
        detail.setGravity(Gravity.CENTER);
        detail.setPadding(Ui.dp(this, 40), Ui.dp(this, 12), Ui.dp(this, 40), Ui.dp(this, 24));
        panel.addView(detail);
        TextView retry = Ui.button(this, "Try again", () -> {
            root.removeView(panel); failed = false; sourceIndex = 0; startSource();
        });
        panel.addView(retry);
        panel.addView(Ui.text(this, "Press Back to return to channels", 14, Ui.MUTED, false));
        root.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        retry.requestFocus();
    }

    private void releasePlayer() {
        if (player != null) {
            playerView.setPlayer(null);
            player.release();
            player = null;
        }
    }

    @Override protected void onStop() {
        GuidePoller.instance().remove(guideListener);
        releasePlayer();
        super.onStop();
    }
}
