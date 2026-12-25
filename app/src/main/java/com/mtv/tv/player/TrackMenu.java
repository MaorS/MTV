package com.mtv.tv.player;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.mtv.tv.ui.Ui;
import java.util.List;

/**
 * The floating track picker tvOS raises over the picture: a small-caps header,
 * one row per track, and the focused row drawn as a light pill with a tick.
 */
final class TrackMenu extends FrameLayout {
    /** One selectable row. */
    static final class Option {
        final String label;
        final boolean selected;
        final Runnable select;

        Option(String label, boolean selected, Runnable select) {
            this.label = label;
            this.selected = selected;
            this.select = select;
        }
    }

    private static final int SURFACE = 0xf21b1d22;
    private static final int PILL = 0xfff4f4f6;
    private static final int ON_PILL = 0xff17191f;

    private final TextView header;
    private final LinearLayout rows;
    private Runnable onDismiss = () -> {};

    TrackMenu(Context context) {
        super(context);
        setVisibility(GONE);

        LinearLayout panel = Ui.column(context);
        GradientDrawable surface = Ui.background(SURFACE, Ui.dp(context, 16));
        surface.setStroke(Ui.dp(context, 1), 0x3dffffff);
        panel.setBackground(surface);
        panel.setElevation(Ui.dp(context, 20));
        panel.setPadding(Ui.dp(context, 8), Ui.dp(context, 14),
                Ui.dp(context, 8), Ui.dp(context, 10));

        header = Ui.text(context, "", 11, 0xffb7bbc7, true);
        header.setLetterSpacing(.16f);
        header.setAllCaps(true);
        header.setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 14), Ui.dp(context, 10));
        panel.addView(header);

        rows = Ui.column(context);
        ScrollView scroller = new ScrollView(context);
        scroller.setVerticalScrollBarEnabled(false);
        scroller.addView(rows, new LinearLayout.LayoutParams(-1, -2));
        panel.addView(scroller, new LinearLayout.LayoutParams(
                -1, -2, 0));

        LayoutParams params = new LayoutParams(Ui.dp(context, 310),
                LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        params.setMarginEnd(Ui.dp(context, 52));
        params.bottomMargin = Ui.dp(context, 172);
        addView(panel, params);
    }

    boolean isShowing() {
        return getVisibility() == VISIBLE;
    }

    void show(String heading, List<Option> options, Runnable dismiss) {
        onDismiss = dismiss;
        header.setText(heading);
        rows.removeAllViews();
        View first = null;
        View chosen = null;
        for (Option option : options) {
            View row = row(option);
            rows.addView(row);
            if (first == null) first = row;
            if (option.selected && chosen == null) chosen = row;
        }
        setVisibility(VISIBLE);
        View focusTarget = chosen != null ? chosen : first;
        if (focusTarget != null) focusTarget.requestFocus();
    }

    void hide() {
        if (!isShowing()) return;
        setVisibility(GONE);
        rows.removeAllViews();
        onDismiss.run();
    }

    private View row(Option option) {
        Context context = getContext();
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(context, 46));
        row.setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 12), 0);
        row.setFocusable(true);
        row.setClickable(true);
        row.setContentDescription(option.selected ? option.label + ", selected" : option.label);
        row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View view,
                    android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(view, info);
                info.setClassName(Button.class.getName());
                info.setCheckable(true);
                info.setChecked(option.selected);
            }
        });

        TextView label = Ui.text(context, option.label, 16, Ui.WHITE, false);
        label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        label.setMaxLines(1);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));

        Glyph tick = new Glyph(context, Glyph.CHECK);
        tick.setVisibility(option.selected ? VISIBLE : INVISIBLE);
        row.addView(tick, new LinearLayout.LayoutParams(
                Ui.dp(context, 22), Ui.dp(context, 22)));

        row.setOnFocusChangeListener((view, focused) -> {
            label.setTextColor(focused ? ON_PILL : Ui.WHITE);
            tick.setColor(focused ? ON_PILL : Color.WHITE);
            row.setBackground(Ui.background(focused ? PILL : Color.TRANSPARENT,
                    Ui.dp(context, 11)));
        });
        row.setOnClickListener(view -> {
            option.select.run();
            hide();
        });
        return row;
    }
}
