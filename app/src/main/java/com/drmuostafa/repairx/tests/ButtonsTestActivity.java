package com.drmuostafa.repairx.tests;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class ButtonsTestActivity extends Base {
    private boolean volUp, volDown, screenOff, screenOn;
    private TextView upState, downState, powerState;
    private BroadcastReceiver screenRx;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("أزرار الصوت والطاقة");
        info("اضغط زر رفع الصوت، ثم خفض الصوت، وبعدين اضغط زر الطاقة مرتين (يقفل الشاشة ويفتحها).");

        LinearLayout c1 = card("🔊 أزرار الصوت");
        upState = row(c1, "زر رفع الصوت: لم يُضغط بعد", Ui.DIM);
        downState = row(c1, "زر خفض الصوت: لم يُضغط بعد", Ui.DIM);

        LinearLayout c2 = card("⏻ زر الطاقة");
        powerState = row(c2, "زر الطاقة: اضغطه مرة (الشاشة تقفل) وبعدين اضغطه تاني (تفتح)", Ui.DIM);
        row(c2, "التطبيق مش بيقدر يمنع زر الطاقة، لكن بيسمع قفل الشاشة وفتحها — ده الاختبار الحقيقي للزر.", Ui.DIM);

        LinearLayout c3 = card("🔙 أزرار التنقل");
        row(c3, "لو جهازك فيه زر رجوع/قائمة/هوم فيزيائي، جرّبهم كمان. أغلب الأجهزة الحديثة أزرار تنقلها على الشاشة.", Ui.DIM);

        android.widget.Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        screenRx = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                String a = i.getAction();
                if (Intent.ACTION_SCREEN_OFF.equals(a)) screenOff = true;
                if (Intent.ACTION_SCREEN_ON.equals(a)) screenOn = true;
                updatePower();
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        try {
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(screenRx, f, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(screenRx, f);
        } catch (Exception ignored) {}
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            volUp = true;
            upState.setText("زر رفع الصوت: يعمل ✅");
            upState.setTextColor(Ui.GREEN);
            checkVolume();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            volDown = true;
            downState.setText("زر خفض الصوت: يعمل ✅");
            downState.setTextColor(Ui.GREEN);
            checkVolume();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void checkVolume() {
        if (volUp && volDown) {
            ResultsStore.set("buttons", ResultsStore.PASS, "رفع وخفض الصوت يعملان");
        } else if (volUp || volDown) {
            ResultsStore.set("buttons", ResultsStore.FAIL, (volUp ? "رفع الصوت ✓ " : "") + (volDown ? "خفض الصوت ✓" : ""));
        }
    }

    private void updatePower() {
        if (screenOff && screenOn) {
            powerState.setText("زر الطاقة: بيفصل ويشغّل الشاشة ✅");
            powerState.setTextColor(Ui.GREEN);
            ResultsStore.set("power_button", ResultsStore.PASS, "قفل وفتح الشاشة شغال");
        } else if (screenOff) {
            powerState.setText("زر الطاقة: الشاشة اتقفلت ✓ — اضغطه تاني عشان تفتح");
            powerState.setTextColor(Ui.CYAN);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { if (screenRx != null) unregisterReceiver(screenRx); } catch (Exception ignored) {}
        if (volUp || volDown) checkVolume();
        if (ResultsStore.get("power_button").status == ResultsStore.UNTESTED) {
            ResultsStore.set("power_button", ResultsStore.SKIP, "زر الطاقة ما اتجربش");
        }
    }
}
