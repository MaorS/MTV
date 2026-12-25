package com.mtv.tv.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Ui {
    public static final int BACKGROUND = Color.rgb(10, 15, 25);
    public static final int WHITE = Color.rgb(245, 248, 255);
    public static final int MUTED = Color.rgb(162, 175, 195);
    private Ui() {}

    public static int dp(Context context, int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + .5f);
    }

    /** Density pixels kept fractional, for code that draws rather than lays out. */
    public static float dpf(Context context, float value) {
        return value * context.getResources().getDisplayMetrics().density;
    }

    public static GradientDrawable background(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(radius);
        return shape;
    }

    public static TextView text(Context context, String value, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    public static TextView button(Context context, String label, Runnable action) {
        TextView button = text(context, label, 16, WHITE, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(context, 22), dp(context, 13), dp(context, 22), dp(context, 13));
        focus(button, 0xff26344a, 0xffe6f0ff);
        button.setOnClickListener(v -> action.run());
        return button;
    }

    public static void focus(TextView view, int normal, int focused) {
        view.setFocusable(true);
        view.setBackground(background(normal, dp(view.getContext(), 12)));
        view.setOnFocusChangeListener((v, hasFocus) -> {
            view.setTextColor(hasFocus ? BACKGROUND : WHITE);
            view.setBackground(background(hasFocus ? focused : normal, dp(view.getContext(), 12)));
            view.animate().scaleX(hasFocus ? 1.03f : 1f).scaleY(hasFocus ? 1.03f : 1f)
                    .setDuration(120).start();
        });
    }

    public static LinearLayout column(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }
}
