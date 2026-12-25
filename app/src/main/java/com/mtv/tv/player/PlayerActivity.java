package com.mtv.tv.player;

import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.TrackGroup;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.Timeline;
import androidx.media3.common.Tracks;
import androidx.media3.datasource.DefaultDataSource;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;
import com.mtv.tv.data.GuidePoller;
import com.mtv.tv.domain.Channel;
import com.mtv.tv.domain.Program;
import com.mtv.tv.domain.Stream;
import com.mtv.tv.domain.TrackLabels;
import com.mtv.tv.ui.Ui;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class PlayerActivity extends AppCompatActivity implements PlayerControls.Actions {
    private static final long AUTO_HIDE_MS = 5000;


    private Channel channel;
    private PlayerView playerView;
    private FrameLayout root;
    private ExoPlayer player;
    private int sourceIndex;
    private boolean failed;
    private boolean consumedSelect;
    private PlayerControls controls;
    private TrackMenu trackMenu;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autoHide = this::hideControls;
    private final Consumer<Map<String, Program>> guideListener = programs ->
            controls.setProgram(GuidePoller.title(programs, channel.id));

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
        // The transport is ours; ExoPlayer's own bar is the thing being replaced.
        playerView.setUseController(false);
        playerView.setKeepContentOnPlayerReset(false);
        // Nothing inside the video surface is reachable any more, and leaving it
        // focusable lets D-pad focus fall out of the button row into the picture.
        playerView.setFocusable(false);
        playerView.setFocusableInTouchMode(false);
        playerView.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        playerView.setContentDescription("Video player. Press Select to pause and show controls.");
        root.addView(playerView, new FrameLayout.LayoutParams(-1, -1));

        controls = new PlayerControls(this, this);
        controls.setChannel(channel.name);
        root.addView(controls, new FrameLayout.LayoutParams(-1, -1));
        trackMenu = new TrackMenu(this);
        root.addView(trackMenu, new FrameLayout.LayoutParams(-1, -1));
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
            @Override public void onTimelineChanged(Timeline timeline, int reason) {
                updateLive();
            }
            @Override public void onPlayWhenReadyChanged(boolean ready, int reason) {
                controls.setPlaying(ready);
                updateLive();
                if (ready) {
                    scheduleHide();
                } else {
                    handler.removeCallbacks(autoHide);
                    showControls();
                }
            }
            @Override public void onTracksChanged(Tracks tracks) {
                controls.setTrackButtons(count(tracks, C.TRACK_TYPE_TEXT) > 0,
                        count(tracks, C.TRACK_TYPE_AUDIO) > 1);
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
        controls.setPlaying(true);
        updateLive();
        hideControls();
    }

    /** The badge tracks whether a live stream is actually running. */
    private void updateLive() {
        controls.setLive(player != null && player.isCurrentMediaItemLive()
                && player.getPlayWhenReady());
    }

    private static int count(Tracks tracks, int type) {
        int total = 0;
        for (Tracks.Group group : tracks.getGroups()) {
            if (group.getType() != type || !group.isSupported()) continue;
            for (int i = 0; i < group.length; i++) {
                if (group.isTrackSupported(i)) total++;
            }
        }
        return total;
    }

    private void showControls() {
        if (failed) return;
        boolean wasHidden = controls.getVisibility() != View.VISIBLE;
        controls.setVisibility(View.VISIBLE);
        if (wasHidden) controls.focusDefault();
        scheduleHide();
    }

    private void hideControls() {
        trackMenu.hide();
        controls.setVisibility(View.GONE);
        handler.removeCallbacks(autoHide);
    }

    /** Controls fade out on their own while playing, and stay put while paused. */
    private void scheduleHide() {
        handler.removeCallbacks(autoHide);
        if (player != null && player.getPlayWhenReady() && !trackMenu.isShowing()) {
            handler.postDelayed(autoHide, AUTO_HIDE_MS);
        }
    }

    @Override public void togglePlay() {
        if (player == null) return;
        if (player.getPlayWhenReady()) player.pause(); else resume();
    }

    /**
     * Resuming a broadcast rejoins it rather than picking up the frozen frame:
     * what ran while the picture was paused has been and gone, and carrying on
     * from there would leave playback permanently behind.
     */
    private void resume() {
        if (player == null) return;
        if (player.isCurrentMediaItemLive() && player.isCurrentMediaItemSeekable()) {
            player.seekToDefaultPosition();
        }
        player.play();
    }

    @Override public void openSubtitles() {
        openTracks(C.TRACK_TYPE_TEXT, "Subtitles", true);
    }

    @Override public void openAudio() {
        openTracks(C.TRACK_TYPE_AUDIO, "Audio", false);
    }

    private void openTracks(int type, String heading, boolean offerOff) {
        if (player == null) return;
        Tracks tracks = player.getCurrentTracks();
        List<TrackMenu.Option> options = new ArrayList<>();
        boolean anySelected = false;
        int index = 0;
        for (Tracks.Group group : tracks.getGroups()) {
            if (group.getType() != type || !group.isSupported()) continue;
            for (int i = 0; i < group.length; i++) {
                if (!group.isTrackSupported(i)) continue;
                Format format = group.getTrackFormat(i);
                // An adaptive group reports every one of its tracks as selected,
                // so only the first gets the tick: the list is a choice of one.
                boolean selected = !anySelected && group.isTrackSelected(i);
                anySelected |= selected;
                TrackGroup mediaGroup = group.getMediaTrackGroup();
                int track = i;
                options.add(new TrackMenu.Option(
                        TrackLabels.describe(format.label, format.language,
                                format.channelCount, index++),
                        selected, () -> select(type, mediaGroup, track)));
            }
        }
        if (offerOff) {
            options.add(0, new TrackMenu.Option("Off", !anySelected, () -> turnOff(type)));
        }
        if (options.isEmpty()) return;
        handler.removeCallbacks(autoHide);
        // Hold focus inside the menu while it is up, as tvOS does.
        controls.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        trackMenu.show(heading, options, () -> {
            controls.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
            if (controls.getVisibility() == View.VISIBLE) controls.focusDefault();
            scheduleHide();
        });
    }

    private void select(int type, TrackGroup group, int track) {
        if (player == null) return;
        player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
                .setOverrideForType(new TrackSelectionOverride(group, track))
                .setTrackTypeDisabled(type, false)
                .build());
    }

    private void turnOff(int type) {
        if (player == null) return;
        player.setTrackSelectionParameters(player.getTrackSelectionParameters().buildUpon()
                .clearOverridesOfType(type)
                .setTrackTypeDisabled(type, true)
                .build());
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
        boolean fresh = down && event.getRepeatCount() == 0;

        if (key == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
                // Back peels one layer at a time, as Menu does on tvOS.
                if (trackMenu.isShowing()) trackMenu.hide();
                else if (controls.getVisibility() == View.VISIBLE) hideControls();
                else finish();
            }
            return true;
        }
        if (failed || player == null) return super.dispatchKeyEvent(event);

        if (key == KeyEvent.KEYCODE_MEDIA_PLAY || key == KeyEvent.KEYCODE_MEDIA_PAUSE
                || key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
            if (fresh) {
                if (key == KeyEvent.KEYCODE_MEDIA_PLAY) resume();
                else if (key == KeyEvent.KEYCODE_MEDIA_PAUSE) player.pause();
                else togglePlay();
            }
            return true;
        }

        boolean select = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER;
        if (controls.getVisibility() == View.VISIBLE) {
            if (down) scheduleHide();
            return super.dispatchKeyEvent(event);
        }
        if (select) {
            if (event.getAction() == KeyEvent.ACTION_UP && consumedSelect) {
                consumedSelect = false;
                return true;
            }
            if (fresh) {
                player.pause();
                showControls();
                consumedSelect = true;
            }
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (fresh) showControls();
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) return true;
        return super.dispatchKeyEvent(event);
    }

    private void showFailure() {
        failed = true;
        hideControls();
        controls.setVisibility(View.GONE);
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
        handler.removeCallbacks(autoHide);
        releasePlayer();
        super.onStop();
    }
}
