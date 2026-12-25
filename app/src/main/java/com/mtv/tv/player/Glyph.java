package com.mtv.tv.player;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.CornerPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathEffect;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.PathInterpolator;

/**
 * The transport symbols, drawn rather than typed, in the proportions SF Symbols
 * uses: play.fill, pause.fill, captions.bubble, waveform and checkmark.
 *
 * <p>Set-top boxes ship thin fonts, and the obvious code points for play, pause
 * and the rest are missing often enough that a glyph would land as a hollow box
 * on exactly the devices this app targets.
 */
final class Glyph extends View {
    static final int PLAY = 0;
    static final int PAUSE = 1;
    static final int SUBTITLES = 2;
    static final int AUDIO = 3;
    static final int CHECK = 4;

    /** SF Symbols sit at roughly this share of the circular button around them. */
    private static final float BOX = .46f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    /** SF Symbols replaces one symbol with another over about this long. */
    private static final long REPLACE_MS = 240;
    private static final float SHRUNK = .55f;

    private int kind;
    private int outgoing = -1;
    private float transition = 1f;
    private ValueAnimator replace;
    private int color = Color.WHITE;

    Glyph(Context context, int kind) {
        super(context);
        this.kind = kind;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /**
     * Swaps the symbol the way SF Symbols does it: the old one shrinks away as
     * the new one grows in, the two overlapping, rather than cutting between
     * two frames.
     */
    void setKind(int value) {
        if (kind == value) return;
        outgoing = kind;
        kind = value;
        if (replace != null) replace.cancel();
        replace = ValueAnimator.ofFloat(0f, 1f);
        replace.setDuration(REPLACE_MS);
        replace.setInterpolator(new PathInterpolator(.2f, 0f, 0f, 1f));
        replace.addUpdateListener(animation -> {
            transition = (float) animation.getAnimatedValue();
            invalidate();
        });
        replace.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (replace != null) replace.cancel();
        super.onDetachedFromWindow();
    }

    void setColor(int value) {
        if (color != value) {
            color = value;
            invalidate();
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        float unit = Math.min(w, h) * BOX;
        if (transition < 1f && outgoing >= 0) {
            // Shrinking out, over the top of the one coming in.
            draw(canvas, outgoing, unit, w, h,
                    1f - transition, 1f - (1f - SHRUNK) * transition);
        }
        draw(canvas, kind, unit, w, h,
                transition, SHRUNK + (1f - SHRUNK) * transition);
    }

    private void draw(Canvas canvas, int symbol, float unit, float w, float h,
                      float alpha, float scale) {
        paint.reset();
        paint.setAntiAlias(true);
        paint.setColor(color);
        paint.setAlpha(Math.round(Color.alpha(color) * Math.max(0f, Math.min(1f, alpha))));
        paint.setStyle(Paint.Style.FILL);
        canvas.save();
        canvas.translate(w / 2f, h / 2f);
        canvas.scale(scale, scale);
        switch (symbol) {
            case PLAY: drawPlay(canvas, unit); break;
            case PAUSE: drawPause(canvas, unit); break;
            case SUBTITLES: drawSubtitles(canvas, unit); break;
            case AUDIO: drawAudio(canvas, unit); break;
            default: drawCheck(canvas, unit); break;
        }
        canvas.restore();
    }

    /** play.fill: a right-pointing triangle with softened corners. */
    private void drawPlay(Canvas canvas, float unit) {
        float height = unit * 1.02f;
        float width = unit * .88f;
        // A triangle looks left-heavy when centred on its bounding box.
        float nudge = unit * .08f;
        path.reset();
        path.moveTo(-width / 2f + nudge, -height / 2f);
        path.lineTo(width / 2f + nudge, 0);
        path.lineTo(-width / 2f + nudge, height / 2f);
        path.close();
        PathEffect previous = paint.getPathEffect();
        paint.setPathEffect(new CornerPathEffect(unit * .13f));
        canvas.drawPath(path, paint);
        paint.setPathEffect(previous);
    }

    /** pause.fill: two upright bars, corners softened the same way. */
    private void drawPause(Canvas canvas, float unit) {
        float height = unit * 1.02f;
        float bar = unit * .3f;
        float gap = unit * .26f;
        float radius = bar * .34f;
        rect.set(-gap / 2f - bar, -height / 2f, -gap / 2f, height / 2f);
        canvas.drawRoundRect(rect, radius, radius, paint);
        rect.set(gap / 2f, -height / 2f, gap / 2f + bar, height / 2f);
        canvas.drawRoundRect(rect, radius, radius, paint);
    }

    /** captions.bubble: an outlined speech balloon with two caption lines. */
    private void drawSubtitles(Canvas canvas, float unit) {
        float width = unit * 1.3f;
        float height = unit * 1.02f;
        float stroke = unit * .15f;
        float top = -height / 2f - unit * .06f;
        float bottom = height / 2f - unit * .06f;

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeJoin(Paint.Join.ROUND);
        rect.set(-width / 2f, top, width / 2f, bottom);
        canvas.drawRoundRect(rect, unit * .3f, unit * .3f, paint);

        paint.setStyle(Paint.Style.FILL);
        path.reset();
        path.moveTo(-width * .24f, bottom - stroke * .4f);
        path.lineTo(-width * .06f, bottom + unit * .28f);
        path.lineTo(width * .02f, bottom - stroke * .4f);
        path.close();
        canvas.drawPath(path, paint);

        float line = unit * .13f;
        float inset = width * .28f;
        rect.set(-inset, -unit * .26f, inset, -unit * .26f + line);
        canvas.drawRoundRect(rect, line, line, paint);
        rect.set(-inset, unit * .04f, inset * .4f, unit * .04f + line);
        canvas.drawRoundRect(rect, line, line, paint);
    }

    /** waveform: five capped bars rising towards the middle. */
    private void drawAudio(Canvas canvas, float unit) {
        float[] heights = {.42f, .76f, 1.12f, .64f, .34f};
        float bar = unit * .18f;
        float gap = unit * .17f;
        float total = heights.length * bar + (heights.length - 1) * gap;
        float x = -total / 2f;
        for (float fraction : heights) {
            float height = unit * fraction;
            rect.set(x, -height / 2f, x + bar, height / 2f);
            canvas.drawRoundRect(rect, bar / 2f, bar / 2f, paint);
            x += bar + gap;
        }
    }

    /** checkmark: a two-stroke tick with round joins. */
    private void drawCheck(Canvas canvas, float unit) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(unit * .22f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        path.reset();
        path.moveTo(-unit * .56f, unit * .04f);
        path.lineTo(-unit * .16f, unit * .44f);
        path.lineTo(unit * .58f, -unit * .44f);
        canvas.drawPath(path, paint);
    }
}
