package com.drmuostafa.repairx.tests;

import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.widget.Button;
import android.widget.LinearLayout;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class VibrationTestActivity extends Base {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("الاهتزاز وقوته");
        info("هنشغّل نبضات بثلاث قويات مختلفة: ضعيف، متوسط، قوي.");

        LinearLayout c1 = card("📳 اهتزاز أساسي");
        Button basic = Ui.neonButton(this, "▶ شغّل اهتزاز عادي");
        basic.setOnClickListener(v -> vibrateBasic());
        c1.addView(basic);
        confirmRowIn(c1, "vibration", "هل حسّيت بالاهتزاز؟");

        LinearLayout c2 = card("🎚 قوة الاهتزاز (Haptic strengths)");
        row(c2, "هنشغّل 3 نبضات بقويات مختلفة. لو جهازك بيدعم التحكم في الشدة هتحس بفرق واضح.", Ui.DIM);
        Button str = Ui.neonButton(this, "▶ شغّل الثلاث قويات");
        str.setOnClickListener(v -> vibrateStrengths());
        c2.addView(str);
        confirmRowIn(c2, "haptics", "هل حسّيت بفرق بين الضعيف والمتوسط والقوي؟");

        Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);
    }

    private Vibrator vibrator() {
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager vm = (VibratorManager) getSystemService(VIBRATOR_MANAGER_SERVICE);
                return vm != null ? vm.getDefaultVibrator() : null;
            }
            return (Vibrator) getSystemService(VIBRATOR_SERVICE);
        } catch (Exception e) {
            return null;
        }
    }

    private void vibrateBasic() {
        Vibrator v = vibrator();
        if (v == null || !v.hasVibrator()) {
            result("vibration", ResultsStore.FAIL, "الجهاز ما فيهوش موتور اهتزاز");
            info("الجهاز ما فيهوش موتور اهتزاز.", Ui.RED);
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createWaveform(new long[]{0, 200, 150, 500}, -1));
            } else {
                v.vibrate(new long[]{0, 200, 150, 500}, -1);
            }
        } catch (Exception e) {
            result("vibration", ResultsStore.FAIL, "خطأ: " + e.getMessage());
        }
    }

    private void vibrateStrengths() {
        Vibrator v = vibrator();
        if (v == null || !v.hasVibrator()) {
            result("haptics", ResultsStore.FAIL, "لا يوجد موتور اهتزاز");
            return;
        }
        if (Build.VERSION.SDK_INT < 26 || !v.hasAmplitudeControl()) {
            result("haptics", ResultsStore.SKIP, "الجهاز لا يدعم التحكم في شدة الاهتزاز");
            info("الجهاز ده ما بيدعمش التحكم في شدة الاهتزاز، فهنشغّل نبضات عادية.", Ui.AMBER);
            try {
                v.vibrate(VibrationEffect.createWaveform(new long[]{0, 150, 400, 150, 400, 150}, -1));
            } catch (Exception ignored) {}
            return;
        }
        try {
            long[] timings = {0, 130, 450, 130, 450, 130};
            int[] amps = {0, 40, 0, 150, 0, 255};
            v.vibrate(VibrationEffect.createWaveform(timings, amps, -1));
        } catch (Exception e) {
            result("haptics", ResultsStore.FAIL, "خطأ: " + e.getMessage());
        }
    }
}
