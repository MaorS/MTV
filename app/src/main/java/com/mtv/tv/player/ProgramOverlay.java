package com.mtv.tv.player;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.mtv.tv.ui.Ui;

final class ProgramOverlay extends TextView {
    private String title;
    private boolean controlsVisible;

    ProgramOverlay(Context context) {
        super(context);
        setTextSize(20);
        setTextColor(Ui.WHITE);
        setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        setMaxLines(2);
        setPadding(Ui.dp(context, 20), Ui.dp(context, 12),
                Ui.dp(context, 20), Ui.dp(context, 12));
        setBackground(Ui.background(0xcc111824, Ui.dp(context, 12)));
        setVisibility(View.GONE);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        params.setMargins(Ui.dp(context, 36), Ui.dp(context, 36),
                Ui.dp(context, 36), Ui.dp(context, 36));
        setLayoutParams(params);
    }

    void setProgram(String title) {
        this.title = title;
        update();
    }

    void setControlsVisible(boolean visible) {
        controlsVisible = visible;
        update();
    }

    private void update() {
        boolean available = title != null && !title.trim().isEmpty();
        setText(available ? "Now playing\n" + title : "");
        setVisibility(available && controlsVisible ? View.VISIBLE : View.GONE);
    }
}
