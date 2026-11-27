package com.drmuostafa.repairx.tests;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class TouchTestActivity extends Base {
    private static final int GRID = 10;
    private final boolean[][] filled = new boolean[GRID][GRID];
    private int filledCount = 0;
    private int maxPointers = 0;
    private GridView grid;
    private boolean ghostTested;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار اللمس");
        info("مرّر إصبعك على كل مربعات الشبكة لتضيئها، وجرّب أكتر من إصبع مع بعض.");

        LinearLayout c = card("◆ شبكة اللمس واللمس المتعدد");
        grid = new GridView(this);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 340));
        glp.topMargin = Ui.dp(this, 8);
        c.addView(grid, glp);
        c.addView(Ui.line(this, "كل مربع بيضيء لما تلمسه. الشبكة 10×10.", Ui.DIM, false));

        Button done = Ui.neonButton(this, "✅ إنهاء الشبكة وحفظ النتيجة");
        done.setOnClickListener(v -> finishGrid());
        root.addView(done);

        LinearLayout g = card("◆ اللمس الوهمي (Ghost touch)");
        row(g, "اللمس الوهمي = الشاشة بتسجل لمسة من غير ما تلمسها (شاشة مكسورة أو رطبة أو شحن مش أصلي). هنسيب الشاشة 10 ثواني من غير لمس خالص.", Ui.DIM);
        Button ghost = Ui.ghostButton(this, "👻 ابدأ فحص اللمس الوهمي (10 ثواني)");
        ghost.setOnClickListener(v -> startGhost());
        g.addView(ghost);

        Button back = Ui.ghostButton(this, "رجوع");
        back.setOnClickListener(v -> finish());
        root.addView(back);
    }

    private void finishGrid() {
        int total = GRID * GRID;
        int pct = Math.round(filledCount * 100f / total);
        ResultsStore.set("touch_grid", pct >= 90 ? ResultsStore.PASS : ResultsStore.FAIL,
                pct + "% من الشبكة اتلمس");
        if (maxPointers >= 2) ResultsStore.set("multitouch", ResultsStore.PASS, maxPointers + " أصابع مع بعض");
        else ResultsStore.set("multitouch", ResultsStore.FAIL, "لم يُكتشف أكتر من إصبع");
    }

    private void startGhost() {
        final int[] touches = {0};
        final FrameLayout ov = new FrameLayout(this);
        ov.setBackgroundColor(0xF2060B18);
        final TextView t = new TextView(this);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(22f);
        t.setTextColor(Ui.CYAN);
        ov.addView(t, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        ov.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN
                    || e.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN) touches[0]++;
            return true;
        });
        addContentView(ov, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        new CountDownTimer(10000, 100) {
            @Override
            public void onTick(long ms) {
                t.setText("متلمسش الشاشة خالص 👆🚫\n\n" + ((ms / 1000) + 1) + " ثانية\n\nلمسات مسجّلة: " + touches[0]);
            }

            @Override
            public void onFinish() {
                try {
                    ((android.view.ViewGroup) ov.getParent()).removeView(ov);
                } catch (Exception ignored) {}
                ghostTested = true;
                if (touches[0] == 0) {
                    ResultsStore.set("ghost_touch", ResultsStore.PASS, "مفيش أي لمس وهمي في 10 ثواني");
                } else {
                    ResultsStore.set("ghost_touch", ResultsStore.FAIL, touches[0] + " لمسة وهمية");
                }
                info(touches[0] == 0
                        ? "✅ الشاشة سليمة من اللمس الوهمي."
                        : "❌ اتسجلت " + touches[0] + " لمسة من غير لمس — ده ممكن يكون عطل شاشة.", Ui.AMBER);
            }
        }.start();
    }

    class GridView extends View {
        final Paint cell = new Paint();
        final Paint gridp = new Paint();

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
