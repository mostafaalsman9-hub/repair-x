package com.drmuostafa.repairx.tests;

import android.app.KeyguardManager;
import android.content.Context;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.hardware.fingerprint.FingerprintManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class BiometricTestActivity extends Base {
    private TextView state;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار البصمة والحماية الحيوية");
        state = info("جاري التحقق من وجود مستشعر...");

        if (Build.VERSION.SDK_INT >= 29) {
            BiometricManager bm = getSystemService(BiometricManager.class);
            int can = bm.canAuthenticate();
            if (can == BiometricManager.BIOMETRIC_SUCCESS) {
                state.setText("المستشعر جاهز. اضغط الزر وجرّب بصمتك.");
                addPromptButton();
            } else {
                String why = can == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ? "لا يوجد مستشعر حيوي في الجهاز"
                        : can == BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ? "المستشعر غير متاح حاليًا"
                        : "لا توجد بصمة مسجلة — سجّل بصمة من إعدادات الجهاز أولًا";
                state.setText(why);
                ResultsStore.set("biometric", can == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ? ResultsStore.FAIL : ResultsStore.SKIP, why);
            }
        } else if (Build.VERSION.SDK_INT >= 23) {
            FingerprintManager fm = getSystemService(FingerprintManager.class);
            if (fm != null && fm.isHardwareDetected() && fm.hasEnrolledFingerprints()) {
                state.setText("مستشعر بصمة موجود وبصمات مسجلة. (الاختبار التفاعلي يتطلب أندرويد 9+)");
                ResultsStore.set("biometric", ResultsStore.PASS, "مستشعر موجود وبصمات مسجلة");
            } else if (fm != null && fm.isHardwareDetected()) {
                state.setText("المستشعر موجود لكن لا توجد بصمات مسجلة.");
                ResultsStore.set("biometric", ResultsStore.SKIP, "لا توجد بصمات مسجلة");
            } else {
                state.setText("لا يوجد مستشعر بصمة في الجهاز.");
                ResultsStore.set("biometric", ResultsStore.FAIL, "لا يوجد مستشعر");
            }
        } else {
            state.setText("إصدار أندرويد قديم لا يدعم واجهة البصمة.");
            ResultsStore.set("biometric", ResultsStore.SKIP, "إصدار قديم");
        }
    }

    private void addPromptButton() {
        android.widget.Button go = Ui.neonButton(this, "👆 جرّب البصمة الآن");
        go.setOnClickListener(v -> prompt());
        root.addView(go);
    }

    private void prompt() {
        if (Build.VERSION.SDK_INT < 28) return;
        BiometricPrompt bp = new BiometricPrompt.Builder(this)
                .setTitle("REPAIR X")
                .setSubtitle("تأكيد البصمة لاختبار المستشعر")
                .setNegativeButton("إلغاء", getMainExecutor(), (d, w) -> {})
                .build();
        bp.authenticate(new CancellationSignal(), getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                state.setText("البصمة تعمل ✅");
                ResultsStore.set("biometric", ResultsStore.PASS, "تم التحقق من البصمة بنجاح");
            }

            @Override
            public void onAuthenticationError(int code, CharSequence err) {
                state.setText("خطأ: " + err);
                ResultsStore.set("biometric", ResultsStore.FAIL, String.valueOf(err));
            }

            @Override
            public void onAuthenticationFailed() {
                state.setText("البصمة غير متطابقة، حاول مرة أخرى.");
            }
        });
    }
}
