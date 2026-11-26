package com.drmuostafa.repairx.views;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class RadarView extends View {
    private final Paint circle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sweep = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blip = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float angle = 0f;
    private float[][] blips = {{0.3f, 40f}, {0.55f, 160f}, {0.75f, 250f}, {0.45f, 310f}, {0.85f, 100f}};
    private ValueAnimator anim;

    public RadarView(Context c) { super(c); init(); }
    public RadarView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        circle.setStyle(Paint.Style.STROKE);
        circle.setStrokeWidth(2f);
        circle.setColor(0x331F6F8B);
        blip.setColor(0xFF00E5FF);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f - 8;
        for (int i = 1; i <= 4; i++) canvas.drawCircle(cx, cy, r * i / 4f, circle);
        canvas.drawLine(cx - r, cy, cx + r, cy, circle);
        canvas.drawLine(cx, cy - r, cx, cy + r, circle);

        sweep.setShader(new SweepGradient(cx, cy, new int[]{Color.TRANSPARENT, 0x0000E5FF, 0x6600E5FF, 0xCC00E5FF}, new float[]{0f, 0.75f, 0.95f, 1f}));
        canvas.save();
        canvas.rotate(angle, cx, cy);
        canvas.drawCircle(cx, cy, r, sweep);
        canvas.restore();

        for (float[] b : blips) {
            float a = (float) Math.toRadians(b[1] + angle * 0.4f);
            float bx = cx + (float) Math.cos(a) * r * b[0];
            float by = cy + (float) Math.sin(a) * r * b[0];
            blip.setAlpha(120 + (int) (100 * Math.abs(Math.sin((angle + b[1]) / 90f))));
            canvas.drawCircle(bx, by, 5f, blip);
        }
    }

    public void start() {
        stop();
        anim = ValueAnimator.ofFloat(0f, 360f);
        anim.setDuration(2600);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(a -> { angle = (float) a.getAnimatedValue(); invalidate(); });
        anim.start();
    }

    public void stop() { if (anim != null) anim.cancel(); }

    @Override
    protected void onDetachedFromWindow() { stop(); super.onDetachedFromWindow(); }
}
