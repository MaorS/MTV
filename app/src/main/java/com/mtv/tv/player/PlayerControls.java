package com.mtv.tv.player;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.mtv.tv.ui.Ui;

/**
 * The transport overlay, laid out the way tvOS lays its own out: a scrim that
 * lifts the text off the picture, the title set large on the left, the round
 * action buttons on the right, and the live badge beneath the title.
 */
final class PlayerControls extends FrameLayout {
    /** What the buttons do. */
    interface Actions {
        void togglePlay();
        void openSubtitles();
        void openAudio();
    }

    private static final int DIM = 0xbfffffff;
    private static final int BUTTON = 0x40ffffff;
    private static final int BUTTON_FOCUSED = 0xfff5f8ff;
    private static final int ON_FOCUSED = 0xff0a0f19;

    private final TextView programLine;
    private final TextView title;
    private final LinearLayout actions;
    private final FrameLayout playPause;
    private final Glyph playPauseGlyph;
    private final FrameLayout subtitles;
    private final FrameLayout audio;
    private final LinearLayout livePill;

    PlayerControls(Context context, Actions handlers) {
        super(context);
        setVisibility(GONE);
        // A focused button grows past its 46dp box, and every ancestor clips to
        // its own bounds by default, which shaves the circle flat.
        setClipChildren(false);
        setClipToPadding(false);

        View scrim = new View(context);
        GradientDrawable shade = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {0x00000000, 0x80000000, 0xe6000000});
        scrim.setBackground(shade);
        addView(scrim, new LayoutParams(LayoutParams.MATCH_PARENT,
                Ui.dp(context, 300), Gravity.BOTTOM));

        LinearLayout content = Ui.column(context);
        content.setClipChildren(false);
        content.setClipToPadding(false);
        content.setPadding(Ui.dp(context, 52), 0, Ui.dp(context, 52), Ui.dp(context, 44));
        addView(content, new LayoutParams(LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.BOTTOM);
        header.setClipChildren(false);
        header.setClipToPadding(false);
        content.addView(header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout titles = Ui.column(context);
        titles.setGravity(Gravity.START);
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));

        programLine = Ui.text(context, "", 13, DIM, true);
        programLine.setLetterSpacing(.14f);
        programLine.setAllCaps(true);
        programLine.setMaxLines(1);
        programLine.setEllipsize(TextUtils.TruncateAt.END);
        programLine.setVisibility(GONE);
        titles.addView(programLine, new LinearLayout.LayoutParams(-2, -2));

        title = Ui.text(context, "", 34, Ui.WHITE, true);
        title.setMaxLines(1);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        // Width hugs the text rather than filling the row. A Hebrew name sets an
        // RTL paragraph, and a full-width box would align it to the far right,
        // up against the buttons; hugging leaves placement to the container.
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-2, -2);
        titleParams.topMargin = Ui.dp(context, 4);
        titles.addView(title, titleParams);

        actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.BOTTOM);
        actions.setClipChildren(false);
        actions.setClipToPadding(false);
        header.addView(actions, new LinearLayout.LayoutParams(-2, -2));

        playPause = button(context, Glyph.PAUSE, "Pause", handlers::togglePlay);
        playPauseGlyph = (Glyph) playPause.getChildAt(0);
        subtitles = button(context, Glyph.SUBTITLES, "Subtitles", handlers::openSubtitles);
        audio = button(context, Glyph.AUDIO, "Audio track", handlers::openAudio);
        subtitles.setVisibility(GONE);
        audio.setVisibility(GONE);
        actions.addView(playPause);
        actions.addView(subtitles);
        actions.addView(audio);

        livePill = livePill(context);
        livePill.setVisibility(GONE);
        LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(-2, -2);
        pillParams.topMargin = Ui.dp(context, 18);
        content.addView(livePill, pillParams);
    }

    private LinearLayout livePill(Context context) {
        LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(Ui.background(0x33ffffff, Ui.dp(context, 11)));
        pill.setPadding(Ui.dp(context, 12), Ui.dp(context, 5),
                Ui.dp(context, 13), Ui.dp(context, 5));

        View dot = new View(context);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(0xffff453a);
        dot.setBackground(shape);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                Ui.dp(context, 8), Ui.dp(context, 8));
        dotParams.setMarginEnd(Ui.dp(context, 8));
        pill.addView(dot, dotParams);

        TextView label = Ui.text(context, "LIVE", 12, Ui.WHITE, true);
        label.setLetterSpacing(.12f);
        pill.addView(label);
        pill.setContentDescription("Live stream");
        return pill;
    }

    private FrameLayout button(Context context, int kind, String description, Runnable action) {
        FrameLayout holder = new FrameLayout(context);
        int size = Ui.dp(context, 46);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
        params.setMarginStart(Ui.dp(context, 14));
        holder.setLayoutParams(params);
        holder.setFocusable(true);
        holder.setClickable(true);
        holder.setContentDescription(description);
        holder.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View view,
                    android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(view, info);
                info.setClassName(Button.class.getName());
            }
        });

        Glyph glyph = new Glyph(context, kind);
        holder.addView(glyph, new LayoutParams(size, size));
        holder.setBackground(circle(BUTTON));
        holder.setOnFocusChangeListener((view, focused) -> {
            holder.setBackground(circle(focused ? BUTTON_FOCUSED : BUTTON));
            glyph.setColor(focused ? ON_FOCUSED : Color.WHITE);
            holder.animate().scaleX(focused ? 1.12f : 1f).scaleY(focused ? 1.12f : 1f)
                    .setDuration(130).start();
        });
        holder.setOnClickListener(view -> action.run());
        return holder;
    }

    private static GradientDrawable circle(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.OVAL);
        shape.setColor(color);
        return shape;
    }

    void setChannel(String name) {
        title.setText(name == null ? "" : name);
    }

    void setProgram(String program) {
        boolean known = program != null && !program.trim().isEmpty();
        programLine.setText(known ? program.trim() : "");
        programLine.setVisibility(known ? VISIBLE : GONE);
    }

    void setPlaying(boolean playing) {
        playPauseGlyph.setKind(playing ? Glyph.PAUSE : Glyph.PLAY);
        playPause.setContentDescription(playing ? "Pause" : "Play");
    }

    void setTrackButtons(boolean hasSubtitles, boolean hasAudioChoice) {
        subtitles.setVisibility(hasSubtitles ? VISIBLE : GONE);
        audio.setVisibility(hasAudioChoice ? VISIBLE : GONE);
    }

    /**
     * The badge means the picture is the broadcast as it goes out, so it is
     * shown only while a live stream is actually running. A paused frame is
     * not live, however recently it was.
     */
    void setLive(boolean live) {
        livePill.setVisibility(live ? VISIBLE : GONE);
    }

    void focusDefault() {
        playPause.requestFocus();
    }
}
