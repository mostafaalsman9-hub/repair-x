package com.drmuostafa.repairx.tests;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.drmuostafa.repairx.Ui;

public class ScreenTestActivity extends Base {
    private static final int[] COLORS = {Color.RED, Color.GREEN, Color.BLUE, Color.WHITE, Color.BLACK, 0xFF808080};
    private static final String[] NAMES = {"أحمر", "أخضر", "أزرق", "أبيض", "أسود", "رمادي 50%"};
    private int idx = 0;
    private TextView hint;

    @Override
    protected boolean scrollable() { return false; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        hideBars();
        title("اختبار الألوان والبكسلات الميتة");
        hint = info("اضغط في أي مكان للتنقل بين الألوان، وراقب أي نقطة ثابتة أو لون مشوّه.");
        showColor();
    }

    private void hideBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
    }

    private void showColor() {
        root.setBackgroundColor(COLORS[idx]);
        boolean dark = COLORS[idx] == Color.WHITE || COLORS[idx] == 0xFF808080 || COLORS[idx] == Color.GREEN;
        for (int i = 0; i < root.getChildCount(); i++) {
            View c = root.getChildAt(i);
            if (c instanceof TextView) ((TextView) c).setTextColor(dark ? 0xFF0A0A0A : 0xFF9E9E9E);
        }
        if (hint != null) hint.setText(NAMES[idx] + " — اضغط للتالي");
        root.setOnClickListener(v -> {
            idx++;
            if (idx < COLORS.length) showColor();
            else ask();
        });
    }

    private void ask() {
        root.setOnClickListener(null);
        root.setBackgroundColor(Ui.BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        hint.setTextColor(Ui.TEXT);
        hint.setText("خلصنا الألوان الستة (أحمر/أخضر/أزرق/أبيض/أسود/رمادي).");
        confirmRow("screen_colors", "هل الشاشة سليمة بدون بكسلات ميتة أو ألوان مشوهة؟");
    }
}
