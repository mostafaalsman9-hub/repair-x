package com.drmuostafa.repairx.tests;

import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class CameraTestActivity extends Base {
    private android.widget.TextView state;
    private int idx;
    private String[] ids;
    private int passCount = 0;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار الكاميرات");
        info("هنفتح كل كاميرا لحظيًا للتأكد أنها بتستجيب (بدون تصوير).");
        state = info("");
        android.widget.Button start = Ui.neonButton(this, "📷 ابدأ فحص الكاميرات");
        start.setOnClickListener(v -> {
            if (ensurePerm(Manifest.permission.CAMERA, 9)) scan();
        });
        root.addView(start);
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        if (req == 9 && grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) scan();
        else { state.setText("بدون إذن الكاميرا لا يمكن الاختبار."); result("camera", ResultsStore.SKIP, "رفض الإذن"); }
    }

    private void scan() {
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            ids = cm.getCameraIdList();
            if (ids.length == 0) { state.setText("لا توجد كاميرات."); result("camera", ResultsStore.FAIL, "لا توجد كاميرات"); return; }
            idx = 0;
            passCount = 0;
            openNext(cm);
        } catch (Exception e) {
            state.setText("خطأ: " + e.getMessage());
            result("camera", ResultsStore.FAIL, "خطأ في الفحص");
        }
    }

    private void openNext(CameraManager cm) {
        if (idx >= ids.length) {
            final int p = passCount, t = ids.length;
            state.setText("النتيجة: " + p + " من " + t + " كاميرا تعمل.");
            result("camera", p == t ? ResultsStore.PASS : (p > 0 ? ResultsStore.PASS : ResultsStore.FAIL),
                    p + "/" + t + " كاميرا تستجيب");
            return;
        }
        final String id = ids[idx];
        state.setText("يفحص كاميرا " + (idx + 1) + " من " + ids.length + "...");
        try {
            cm.openCamera(id, new CameraDevice.StateCallback() {
                @Override
                public void onOpened(CameraDevice camera) {
                    passCount++;
                    camera.close();
                    idx++;
                    h.postDelayed(() -> openNext(cm), 300);
                }

                @Override
                public void onDisconnected(CameraDevice camera) { camera.close(); idx++; h.post(() -> openNext(cm)); }

                @Override
                public void onError(CameraDevice camera, int error) { camera.close(); idx++; h.post(() -> openNext(cm)); }
            }, h);
        } catch (SecurityException se) {
            result("camera", ResultsStore.SKIP, "رفض الإذن");
        } catch (Exception e) {
            idx++;
            h.post(() -> openNext(cm));
        }
    }
}
