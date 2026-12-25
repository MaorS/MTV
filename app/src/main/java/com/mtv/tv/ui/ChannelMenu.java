package com.mtv.tv.ui;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public final class ChannelMenu {
    public static final class Action {
        final String label;
        final String symbol;
        final Runnable run;

        public Action(String label, String symbol, Runnable run) {
            this.label = label;
            this.symbol = symbol;
            this.run = run;
        }
    }

    private ChannelMenu() {}

    public static void show(AppCompatActivity activity, String channel, List<Action> actions) {
        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = Ui.column(activity);
        int pad = Ui.dp(activity, 24);
        panel.setPadding(pad, pad, pad, pad);
        GradientDrawable surface = Ui.background(0xf5343740, Ui.dp(activity, 24));
        surface.setStroke(Ui.dp(activity, 1), 0x55ffffff);
        panel.setBackground(surface);
        panel.setElevation(Ui.dp(activity, 18));

        TextView eyebrow = Ui.text(activity, "CHANNEL OPTIONS", 11, 0xffb7bbc7, true);
        eyebrow.setLetterSpacing(.16f);
        panel.addView(eyebrow);
        TextView title = Ui.text(activity, channel, 27, Color.WHITE, true);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.setMargins(0, Ui.dp(activity, 6), 0, Ui.dp(activity, 20));
        panel.addView(title, titleParams);

        LinearLayout group = Ui.column(activity);
        group.setPadding(Ui.dp(activity, 6), Ui.dp(activity, 6),
                Ui.dp(activity, 6), Ui.dp(activity, 6));
        group.setBackground(Ui.background(0xff24262d, Ui.dp(activity, 16)));
        LinearLayout first = null;
        for (Action action : actions) {
            LinearLayout item = item(activity, action.label, action.symbol, () -> {
                dialog.dismiss();
                action.run.run();
            });
            group.addView(item);
            if (first == null) first = item;
        }
        panel.addView(group);
        LinearLayout close = item(activity, "Close", "\u00d7", dialog::dismiss);
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(-1, -2);
        closeParams.topMargin = Ui.dp(activity, 10);
        panel.addView(close, closeParams);
        TextView hint = Ui.text(activity, "Press Back to close", 12, 0xffaeb3bf, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Ui.dp(activity, 12), 0, 0);
        panel.addView(hint);

        dialog.setContentView(panel);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(.75f);
        }
        LinearLayout initialFocus = first == null ? close : first;
        dialog.setOnShowListener(ignored -> {
            Window shown = dialog.getWindow();
            if (shown != null) {
                int screen = activity.getResources().getDisplayMetrics().widthPixels;
                shown.setLayout(Math.min(Ui.dp(activity, 430), screen - Ui.dp(activity, 64)), -2);
            }
            initialFocus.requestFocus();
        });
        dialog.show();
    }

    private static LinearLayout item(AppCompatActivity activity, String label, String symbol,
                                     Runnable action) {
        LinearLayout item = new LinearLayout(activity);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(Ui.dp(activity, 16), 0, Ui.dp(activity, 16), 0);
        item.setMinimumHeight(Ui.dp(activity, 56));
        item.setFocusable(true);
        item.setClickable(true);
        item.setContentDescription(label);
        item.setAccessibilityDelegate(new android.view.View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(android.view.View view,
                    android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(view, info);
                info.setClassName(Button.class.getName());
            }
        });
        TextView text = Ui.text(activity, label, 17, Ui.WHITE, false);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setImportantForAccessibility(TextView.IMPORTANT_FOR_ACCESSIBILITY_NO);
        item.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        TextView icon = Ui.text(activity, symbol, 24, Ui.WHITE, false);
        icon.setGravity(Gravity.CENTER);
        icon.setImportantForAccessibility(TextView.IMPORTANT_FOR_ACCESSIBILITY_NO);
        item.addView(icon, new LinearLayout.LayoutParams(Ui.dp(activity, 32), -2));
        item.setOnFocusChangeListener((view, focused) -> {
            int color = focused ? 0xff17191f : Ui.WHITE;
            text.setTextColor(color);
            icon.setTextColor(color);
            item.setBackground(Ui.background(focused ? 0xfff4f4f6 : Color.TRANSPARENT,
                    Ui.dp(activity, 11)));
        });
        item.setOnClickListener(view -> action.run());
        return item;
    }
}
