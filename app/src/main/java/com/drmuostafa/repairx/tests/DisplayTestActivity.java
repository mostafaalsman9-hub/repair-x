package com.drmuostafa.repairx.tests;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

import java.util.Locale;

public class DisplayTestActivity extends Base {

    private static final int[] BURN_COLORS = {0xFFFFFFFF, 0xFF9E9E9E, 0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFF000000};
    private static final String[] BURN_NAMES = {"أبيض", "رمادي 50%", "أحمر", "أخضر", "أزرق", "أسود"};

    private FrameLayout overlay;
    private int burnIdx;
    private TextView stylusRow;
    private boolean stylusSeen;
    private boolean stylusSupported;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("الشاشة: العرض والاحتراق والقلم");
        info("بنقرأ مواصفات العرض، وبنعرض ألوان كاملة لفحص احتراق الشاشة، وبنختبر القلم لو الجهاز بيدعمه.");

        readDisplay();
        buildBurnIn();
        buildStylus();

        Button done = Ui.ghostButton(this, "إنهاء");
        done.setOnClickListener(v -> finish());
        root.addView(done);
    }

    private void readDisplay() {
        LinearLayout c = card("◆ مواصفات العرض");
        try {
            DisplayManager dm = (DisplayManager) getSystemService(DISPLAY_SERVICE);
            Display d = dm.getDisplay(Display.DEFAULT_DISPLAY);
            DisplayMetrics m = new DisplayMetrics();
            d.getRealMetrics(m);
            float cur = d.getRefreshRate();
            float max = cur;
            if (Build.VERSION.SDK_INT >= 23) {
                for (Display.Mode mode : d.getSupportedModes()) {
                    if (mode.getRefreshRate() > max) max = mode.getRefreshRate();
                }
            }
            String hdr = hdrText(d);
            int br = -1;
            try {
                br = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS);
            } catch (Exception ignored) {}
            int bmode = -1;
            try {
                bmode = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE);
            } catch (Exception ignored) {}

            row(c, "الدقة: " + m.widthPixels + "×" + m.heightPixels + " بكسل", Ui.TEXT);
            row(c, "الكثافة: " + m.densityDpi + " dpi", Ui.TEXT);
            row(c, String.format(Locale.US, "معدل التحديث الحالي: %.0f هرتز • الأقصى المدعوم: %.0f هرتز", cur, max), Ui.TEXT);
            row(c, "HDR: " + hdr, Ui.TEXT);
            row(c, "سطوع النظام: " + (br >= 0 ? Math.round(br * 100f / 255f) + "%" : "غير معروف")
                    + " • الوضع: " + (bmode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC ? "تلقائي" : "يدوي"), Ui.TEXT);

            ResultsStore.set("display_info", ResultsStore.PASS,
                    String.format(Locale.US, "%.0f هرتز (حتى %.0f) • HDR: %s", cur, max, hdr));
        } catch (Exception e) {
            row(c, "تعذّر قراءة بيانات العرض على هذا الجهاز", Ui.RED);
            ResultsStore.set("display_info", ResultsStore.SKIP, "تعذّر قراءة بيانات العرض");
        }
    }

    private String hdrText(Display d) {
        if (Build.VERSION.SDK_INT < 24) return "غير معروف";
        try {
            int[] types = d.getHdrCapabilities().getSupportedHdrTypes();
            if (types == null || types.length == 0) return "غير مدعوم";
            StringBuilder sb = new StringBuilder();
            for (int t : types) {
                String n;
                switch (t) {
                    case 1: n = "HDR10"; break;
                    case 2: n = "HDR10+"; break;
                    case 3: n = "HLG"; break;
                    case 4: n = "Dolby Vision"; break;
                    default: n = "نوع " + t;
                }
                if (sb.length() > 0) sb.append(" + ");
                sb.append(n);
            }
            return sb.toString();
        } catch (Exception e) {
            return "غير معروف";
        }
    }

    private void buildBurnIn() {
        LinearLayout c = card("◆ احتراق الشاشة (Burn-in / صورة محترقة)");
        row(c, "هنعرض 6 ألوان كاملة الشاشة واحد ورا التاني. دوّر على أي ظل ثابت أو صورة قديمة باهتة (زي شريط الحالة أو الكيبورد أو أيقونات).", Ui.DIM);
        Button go = Ui.neonButton(this, "▶ ابدأ اختبار الاحتراق");
        go.setOnClickListener(v -> startBurnIn());
        c.addView(go);
    }

    private void startBurnIn() {
        burnIdx = 0;
        overlay = new FrameLayout(this);
        overlay.setBackgroundColor(BURN_COLORS[0]);
        TextView t = new TextView(this);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(20f);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setText("اضغط للتنقل\n\n" + BURN_NAMES[0]);
        t.setTextColor(Color.BLACK);
        overlay.addView(t, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        overlay.setOnClickListener(v -> nextBurn());
        addContentView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    private void nextBurn() {
        burnIdx++;
        if (burnIdx < BURN_COLORS.length) {
            overlay.setBackgroundColor(BURN_COLORS[burnIdx]);
            TextView t = (TextView) overlay.getChildAt(0);
            t.setText("اضغط للتنقل\n\n" + BURN_NAMES[burnIdx]);
            boolean lightBg = BURN_COLORS[burnIdx] == 0xFFFFFFFF || BURN_COLORS[burnIdx] == 0xFF9E9E9E || BURN_COLORS[burnIdx] == 0xFF00FF00;
            t.setTextColor(lightBg ? Color.BLACK : Color.WHITE);
        } else {
            try {
                ((android.view.ViewGroup) overlay.getParent()).removeView(overlay);
            } catch (Exception ignored) {}
            overlay = null;
            confirmRow("screen_burnin", "هل الشاشة نظيفة بدون أي ظل ثابت أو صورة محترقة؟");
        }
    }

    private void buildStylus() {
        LinearLayout c = card("◆ القلم (Stylus / S-Pen)");
        stylusSupported = getPackageManager().hasSystemFeature("android.hardware.stylus");
        stylusRow = row(c, stylusSupported
                ? "الجهاز بيعلن دعم قلم — ارسم في المربع تحت بالقلم نفسه."
                : "الجهاز مش بيعلن دعم قلم. لو عندك قلم شغّال، جرّب ترسم برضه في المربع.", Ui.TEXT);

        View pad = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x11FFFFFF);
        g.setStroke(Ui.dp(this, 1), 0xFF1F3A5F);
        g.setCornerRadius(Ui.dp(this, 16));
        pad.setBackground(g);
        pad.setOnTouchListener((v, e) -> {
            int tool = e.getToolType(0);
            if (tool == MotionEvent.TOOL_TYPE_STYLUS || tool == MotionEvent.TOOL_TYPE_ERASER) {
                stylusSeen = true;
                stylusRow.setText("القلم اتعرّف عليه ✅ — الجهاز حاسس بالقلم");
                stylusRow.setTextColor(Ui.GREEN);
                ResultsStore.set("stylus", ResultsStore.PASS, "القلم اتعرّف عليه");
            } else if (tool == MotionEvent.TOOL_TYPE_FINGER) {
                stylusRow.setText("ده لمس إصبع — جرّب بالقلم نفسه");
            }
            return true;
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 150));
        lp.topMargin = Ui.dp(this, 8);
        c.addView(pad, lp);

        if (!stylusSupported) ResultsStore.set("stylus", ResultsStore.SKIP, "الجهاز لا يدعم قلم");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (stylusSupported && !stylusSeen) {
            ResultsStore.set("stylus", ResultsStore.SKIP, "الجهاز يدعم القلم لكن لم يُستخدم في الاختبار");
        }
    }
}
