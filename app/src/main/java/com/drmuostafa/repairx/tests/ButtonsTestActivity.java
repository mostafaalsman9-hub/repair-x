package com.drmuostafa.repairx.tests;

import android.os.Bundle;
import android.view.KeyEvent;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class ButtonsTestActivity extends Base {
    private boolean volUp, volDown;
    private TextView upState, downState;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار الأزرار");
        info("اضغط زر رفع الصوت ثم زر خفض الصوت.");
        upState = info("زر رفع الصوت: لم يُضغط بعد");
        downState = info("زر خفض الصوت: لم يُضغط بعد");
        android.widget.Button skip = Ui.ghostButton(this, "إنهاء");
        skip.setOnClickListener(v -> finish());
        root.addView(skip);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            volUp = true;
            upState.setText("زر رفع الصوت: يعمل ✅");
            upState.setTextColor(Ui.GREEN);
            checkDone();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            volDown = true;
            downState.setText("زر خفض الصوت: يعمل ✅");
            downState.setTextColor(Ui.GREEN);
            checkDone();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    private void checkDone() {
        if (volUp && volDown) {
            ResultsStore.set("buttons", ResultsStore.PASS, "رفع وخفض الصوت يعملان");
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (volUp || volDown) {
            ResultsStore.set("buttons", volUp && volDown ? ResultsStore.PASS : ResultsStore.FAIL,
                    (volUp ? "رفع الصوت ✓ " : "") + (volDown ? "خفض الصوت ✓" : ""));
        }
    }
}
