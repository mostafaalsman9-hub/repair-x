package com.drmuostafa.repairx.views;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

public class GaugeView extends View {
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint prog = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sub = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float shown = 0f;
    private int target = 0;
    private String grade = "";
    private int color = 0xFF00E676;

    public GaugeView(Context c) { super(c); init(); }
    public GaugeView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(26f);
        track.setStrokeCap(Paint.Cap.ROUND);
        track.setColor(0xFF16233A);
        prog.setStyle(Paint.Style.STROKE);
        prog.setStrokeWidth(26f);
        prog.setStrokeCap(Paint.Cap.ROUND);
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeWidth(30f);
        glow.setStrokeCap(Paint.Cap.ROUND);
        txt.setTextAlign(Paint.Align.CENTER);
        txt.setFakeBoldText(true);
        txt.setColor(0xFFE3F2FD);
        sub.setTextAlign(Paint.Align.CENTER);
    }

    public void setScore(int score, String grade, int color) {
        this.target = Math.max(0, Math.min(100, score));
        this.grade = grade;
        this.color = color;
        prog.setColor(color);
        glow.setColor(color);
        glow.setShadowLayer(28f, 0f, 0f, color);
        sub.setColor(color);
        ValueAnimator a = ValueAnimator.ofFloat(0f, target);
        a.setDuration(1400);
        a.setInterpolator(new DecelerateInterpolator());
        a.addUpdateListener(v -> { shown = (float) v.getAnimatedValue(); invalidate(); });
        a.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float pad = 46f;
        RectF oval = new RectF(pad, pad, w - pad, h - pad);
        float start = 135f, total = 270f;
        canvas.drawArc(oval, start, total, false, track);
        float sweepAngle = total * shown / 100f;
        prog.setShader(new LinearGradient(pad, h / 2, w - pad, h / 2, 0xFF00E5FF, color, Shader.TileMode.CLAMP));
        canvas.drawArc(oval, start, sweepAngle, false, glow);
        canvas.drawArc(oval, start, sweepAngle, false, prog);
        txt.setTextSize(h * 0.22f);
        canvas.drawText(String.valueOf(Math.round(shown)), w / 2f, h / 2f + h * 0.02f, txt);
        sub.setTextSize(h * 0.085f);
        sub.setFakeBoldText(true);
        canvas.drawText("/100 — " + grade, w / 2f, h / 2f + h * 0.16f, sub);
    }
}
