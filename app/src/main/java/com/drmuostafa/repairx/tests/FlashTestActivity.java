package com.drmuostafa.repairx.tests;

import android.hardware.camera2.CameraManager;
import android.os.Bundle;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class FlashTestActivity extends Base {
    private boolean on;
    private String camId;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار الفلاش");
        info("اضغط لتشغيل الفلاش الخلفي ثم إطفائه.");
        android.widget.Button toggle = Ui.neonButton(this, "🔦 تشغيل / إطفاء");
        toggle.setOnClickListener(v -> toggle());
        root.addView(toggle);
        confirmRow("flashlight", "هل اشتغل الفلاش وأطفئ بشكل صحيح؟");
    }

    private void toggle() {
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            if (camId == null) {
                for (String id : cm.getCameraIdList()) {
                    android.hardware.camera2.CameraCharacteristics c = cm.getCameraCharacteristics(id);
                    Boolean flash = c.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    Integer facing = c.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING);
                    if (Boolean.TRUE.equals(flash) && facing != null
                            && facing == android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK) {
                        camId = id;
                        break;
                    }
                }
            }
            if (camId == null) { result("flashlight", ResultsStore.FAIL, "لا يوجد فلاش خلفي"); return; }
            on = !on;
            cm.setTorchMode(camId, on);
        } catch (Exception e) {
            result("flashlight", ResultsStore.FAIL, "خطأ: " + e.getMessage());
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
