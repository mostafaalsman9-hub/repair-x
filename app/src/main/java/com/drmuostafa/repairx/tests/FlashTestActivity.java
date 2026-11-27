package com.drmuostafa.repairx.tests;

import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class FlashTestActivity extends Base {
    private boolean on;
    private String camId;
    private TextView state;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار الفلاش");
        info("اضغط لتشغيل الفلاش الخلفي ثم إطفائه.");

        LinearLayout c = card("🔦 فلاش الكاميرا الخلفية");
        state = row(c, "الفلاش مطفأ", Ui.DIM);
        Button toggle = Ui.neonButton(this, "🔦 تشغيل / إطفاء");
        toggle.setOnClickListener(v -> toggle());
        c.addView(toggle);
        confirmRowIn(c, "flash", "هل اشتغل الفلاش وأطفئ بشكل صحيح؟");

        Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);
    }

    private void toggle() {
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            if (camId == null) {
                for (String id : cm.getCameraIdList()) {
                    CameraCharacteristics ch = cm.getCameraCharacteristics(id);
                    Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
                    if (Boolean.TRUE.equals(flash) && facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                        camId = id;
                        break;
                    }
                }
            }
            if (camId == null) {
                state.setText("الجهاز ما فيهوش فلاش خلفي.");
                state.setTextColor(Ui.AMBER);
                result("flash", ResultsStore.SKIP, "لا يوجد فلاش خلفي");
                return;
            }
            on = !on;
            cm.setTorchMode(camId, on);
            state.setText(on ? "الفلاش شغال 💡 — بص على الكاميرا الخلفية" : "الفلاش مطفأ");
            state.setTextColor(on ? Ui.GREEN : Ui.DIM);
        } catch (Exception e) {
            state.setText("خطأ: " + e.getMessage());
            state.setTextColor(Ui.RED);
            result("flash", ResultsStore.FAIL, "خطأ: " + e.getMessage());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (on && camId != null) {
            try {
                CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
                cm.setTorchMode(camId, false);
            } catch (Exception ignored) {}
        }
    }
}
