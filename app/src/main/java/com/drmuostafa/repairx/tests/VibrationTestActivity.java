package com.drmuostafa.repairx.tests;

import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;

import com.drmuostafa.repairx.Ui;

public class VibrationTestActivity extends Base {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار الاهتزاز");
        info("اضغط الزر ليهتز الجهاز بنمط قصير ثم طويل.");
        android.widget.Button go = Ui.neonButton(this, "📳 شغّل الاهتزاز");
        go.setOnClickListener(v -> vibrate());
        root.addView(go);
        confirmRow("vibration", "هل شعرت بالاهتزاز؟");
    }

    private void vibrate() {
        try {
            Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) {
                result("vibration", com.drmuostafa.repairx.ResultsStore.FAIL, "لا يوجد موتور اهتزاز");
                return;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createWaveform(new long[]{0, 200, 150, 600}, -1));
            } else {
                v.vibrate(new long[]{0, 200, 150, 600}, -1);
            }
        } catch (Exception e) {
            result("vibration", com.drmuostafa.repairx.ResultsStore.FAIL, "خطأ: " + e.getMessage());
        }
    }
}
