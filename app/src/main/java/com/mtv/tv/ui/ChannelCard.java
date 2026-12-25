package com.mtv.tv.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewParent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.mtv.tv.domain.Channel;
import java.util.Locale;

public final class ChannelCard extends LinearLayout {
    private static final int[][] PALETTES = {
            {0xff536c89, 0xff1a2a3e}, {0xff856575, 0xff302332},
            {0xff517a76, 0xff1d3539}, {0xff8a715a, 0xff3d2c2d},
            {0xff69668d, 0xff282944}, {0xff607b90, 0xff213342}
    };
    private final TextView label;
    private final TextView name;
    private final TextView mark;
    private final TextView program;
    private boolean moving;
    private String description;
    private String channelId;
    private int[] palette = PALETTES[0];

    public ChannelCard(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setPadding(Ui.dp(context, 18), Ui.dp(context, 16), Ui.dp(context, 18), Ui.dp(context, 16));
        setFocusable(true);
        setClickable(true);
        setElevation(Ui.dp(context, 4));
        label = Ui.text(context, "LIVE", 11, 0xffedf5ff, true);
        label.setLetterSpacing(.15f);
        mark = Ui.text(context, "", 38, 0x99ffffff, true);
        mark.setGravity(Gravity.CENTER);
        mark.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        name = Ui.text(context, "", 18, Color.WHITE, true);
        name.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        program = Ui.text(context, "", 13, 0xffd5deeb, false);
        program.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        program.setMaxLines(1);
        program.setEllipsize(TextUtils.TruncateAt.END);
        program.setVisibility(View.GONE);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        name.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        program.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(label);
        addView(mark, new LayoutParams(-1, 0, 1));
        addView(name);
        addView(program);
        setOnFocusChangeListener((view, focused) -> {
            updateBackground(focused);
            animate().scaleX(focused ? 1.05f : 1f).scaleY(focused ? 1.05f : 1f)
                    .setDuration(150).start();
            setElevation(Ui.dp(context, focused ? 14 : 4));
            if (focused) post(this::showSectionTitle);
        });
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(Button.class.getName());
    }

    public void bind(Channel channel, boolean favorite) {
        bind(channel, favorite, false);
    }

    public void bind(Channel channel, boolean favorite, boolean moving) {
        this.moving = moving;
        channelId = channel.id;
        palette = PALETTES[(channel.id.hashCode() & 0x7fffffff) % PALETTES.length];
        name.setText(channel.name);
        String trimmed = channel.name.trim();
        String initial = trimmed.isEmpty() ? "TV" : trimmed.substring(0, trimmed.offsetByCodePoints(0, 1));
        mark.setText(initial.toUpperCase(Locale.ROOT));
        label.setText(moving ? "MOVING" : favorite ? "LIVE  ·  FAVORITE" : "LIVE");
        description = channel.name + (favorite ? ", favorite" : "")
                + (moving ? ", moving. Use arrows, Select to place, or Back to cancel."
                : ", live channel. Press and hold Select for options.");
        setProgram(null);
        updateBackground(hasFocus());
    }

    public void setProgram(String title) {
        boolean available = title != null && !title.trim().isEmpty();
        program.setText(available ? title : "");
        program.setVisibility(available ? View.VISIBLE : View.GONE);
        setContentDescription(description + (available ? " Now playing: " + title : ""));
    }

    String channelId() { return channelId; }

    private void updateBackground(boolean focused) {
        GradientDrawable shape = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, palette);
        shape.setCornerRadius(Ui.dp(getContext(), 14));
        if (moving || focused) shape.setStroke(Ui.dp(getContext(), moving ? 4 : 3),
                moving ? 0xffffd66b : Color.WHITE);
        setBackground(shape);
    }

    private void showSectionTitle() {
        if (!hasFocus()) return;
        ViewParent row = getParent();
        ViewParent section = row == null ? null : row.getParent();
        ViewParent parent = section == null ? null : section.getParent();
        if (section instanceof View && parent instanceof RecyclerView) {
            RecyclerView list = (RecyclerView) parent;
            int offset = ((View) section).getTop() - list.getPaddingTop();
            if (offset < 0) list.smoothScrollBy(0, offset);
        }
    }
}
