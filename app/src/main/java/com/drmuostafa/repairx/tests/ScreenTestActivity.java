package com.drmuostafa.repairx.tests;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class ScreenTestActivity extends Base {
    private static final int[] COLORS = {Color.RED, Color.GREEN, Color.BLUE, Color.WHITE, Color.BLACK};
    private static final String[] NAMES = {"أحمر", "أخضر", "أزرق", "أبيض", "أسود"};
    private int idx = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        hideBars();
        title("اختبار الألوان والبكسلات الميتة");
        info("اضغط في أي مكان للتنقل بين الألوان الخمسة، وراقب أي نقاط ثابتة أو بكسلات ميتة.");
        showColor();
    }

    private void hideBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
    }

    private void showColor() {
        root.setBackgroundColor(COLORS[idx]);
        root.setOnClickListener(v -> {
            idx++;
            if (idx < COLORS.length) showColor();
            else ask();
        });
        for (int i = 0; i < root.getChildCount(); i++) {
            View c = root.getChildAt(i);
            if (c instanceof TextView) ((TextView) c).setTextColor(Color.GRAY);
        }
    }

    private void ask() {
        root.setBackgroundColor(Ui.BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        info("انتهى عرض الألوان (أحمر/أخضر/أزرق/أبيض/أسود).");
        confirmRow("screen_colors", "هل الشاشة سليمة بدون بكسلات ميتة أو ألوان مشوهة؟");
    }
}
