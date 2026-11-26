package com.drmuostafa.repairx.tests;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class TouchTestActivity extends Base {
    private static final int GRID = 10;
    private boolean[][] filled = new boolean[GRID][GRID];
    private int filledCount = 0;
    private int maxPointers = 0;
    private GridView grid;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار اللمس");
        info("مرّر إصبعك على كل مربعات الشبكة لتضيئها، وجرب أكثر من إصبع معًا.");
        grid = new GridView(this);
        root.addView(grid, new android.widget.LinearLayout.LayoutParams(-1, 0, 1f));
        android.widget.Button done = Ui.ghostButton(this, "إنهاء الاختبار");
        done.setOnClickListener(v -> finishTest());
        root.addView(done);
    }

    private void finishTest() {
        int total = GRID * GRID;
        int pct = Math.round(filledCount * 100f / total);
        ResultsStore.set("touch_grid", pct >= 90 ? ResultsStore.PASS : ResultsStore.FAIL,
                pct + "% من الشبكة");
        if (maxPointers >= 2) ResultsStore.set("multitouch", ResultsStore.PASS, maxPointers + " أصابع معًا");
        else ResultsStore.set("multitouch", ResultsStore.FAIL, "لم يُكتشف أكثر من إصبع");
        finish();
    }

    class GridView extends View {
        Paint cell = new Paint(), gridp = new Paint();

        GridView(Context c) {
            super(c);
            cell.setColor(0xFF00E5FF);
            gridp.setColor(0xFF1F3A5F);
            gridp.setStyle(Paint.Style.STROKE);
            gridp.setStrokeWidth(2f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cw = getWidth() / (float) GRID, ch = getHeight() / (float) GRID;
            for (int y = 0; y < GRID; y++)
                for (int x = 0; x < GRID; x++) {
                    if (filled[y][x]) canvas.drawRect(x * cw, y * ch, (x + 1) * cw, (y + 1) * ch, cell);
                    canvas.drawRect(x * cw, y * ch, (x + 1) * cw, (y + 1) * ch, gridp);
                }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            maxPointers = Math.max(maxPointers, e.getPointerCount());
            for (int i = 0; i < e.getPointerCount(); i++) {
                int x = (int) (e.getX(i) / (getWidth() / (float) GRID));
                int y = (int) (e.getY(i) / (getHeight() / (float) GRID));
                if (x >= 0 && x < GRID && y >= 0 && y < GRID && !filled[y][x]) {
                    filled[y][x] = true;
                    filledCount++;
                }
            }
            invalidate();
            return true;
        }
    }
}
