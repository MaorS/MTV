package com.mtv.tv.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;

public final class SettingsButton extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SettingsButton(Context context, Runnable action) {
        super(context);
        setFocusable(true);
        setClickable(true);
        setContentDescription("Settings");
        setOnClickListener(view -> action.run());
        setOnFocusChangeListener((view, focused) -> {
            invalidate();
            animate().scaleX(focused ? 1.06f : 1f).scaleY(focused ? 1.06f : 1f)
                    .setDuration(120).start();
        });
    }

    @Override protected void onMeasure(int width, int height) {
        int size = Ui.dp(getContext(), 52);
        setMeasuredDimension(resolveSize(size, width), resolveSize(size, height));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float unit = Math.min(getWidth(), getHeight()) / 52f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(hasFocus() ? 0xfff2f3f5 : 0xff303641);
        canvas.drawCircle(cx, cy, 25 * unit, paint);
        paint.setColor(hasFocus() ? 0xff17191f : Color.WHITE);
        canvas.save();
        canvas.translate(cx, cy);
        for (int i = 0; i < 8; i++) {
            canvas.drawRoundRect(new RectF(-2.2f * unit, -13 * unit, 2.2f * unit, -8 * unit),
                    unit, unit, paint);
            canvas.rotate(45);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3.2f * unit);
        canvas.drawCircle(0, 0, 8.5f * unit, paint);
        canvas.drawCircle(0, 0, 2.2f * unit, paint);
        canvas.restore();
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(Button.class.getName());
    }
}
