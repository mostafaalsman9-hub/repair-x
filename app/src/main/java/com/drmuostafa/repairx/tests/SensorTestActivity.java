package com.drmuostafa.repairx.tests;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class SensorTestActivity extends Base implements SensorEventListener {
    private SensorManager sm;
    private TextView accelView, gyroView, lightView, proxView;
    private float baseX = Float.NaN, baseY, baseZ;
    private boolean moved;
    private boolean gyroOk, lightOk, proxOk;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار المستشعرات الحية");
        info("حرّك الموبايل وغطِّ مستشعر الإضاءة/التقارب بإصبعك (أعلى الشاشة عادة).");
        accelView = info("التسارع: ...");
        gyroView = info("الجيروسكوب: ...");
        lightView = info("الإضاءة: ...");
        proxView = info("التقارب: ...");
        android.widget.Button done = Ui.ghostButton(this, "إنهاء الاختبار");
        done.setOnClickListener(v -> finish());
        root.addView(done);

        sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        reg(Sensor.TYPE_ACCELEROMETER);
        reg(Sensor.TYPE_GYROSCOPE);
        reg(Sensor.TYPE_LIGHT);
        reg(Sensor.TYPE_PROXIMITY);
    }

    private void reg(int type) {
        Sensor s = sm.getDefaultSensor(type);
        if (s != null) sm.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
        else {
            if (type == Sensor.TYPE_ACCELEROMETER) accelView.setText("التسارع: غير موجود");
            if (type == Sensor.TYPE_GYROSCOPE) gyroView.setText("الجيروسكوب: غير موجود");
            if (type == Sensor.TYPE_LIGHT) lightView.setText("الإضاءة: غير موجود");
            if (type == Sensor.TYPE_PROXIMITY) proxView.setText("التقارب: غير موجود");
        }
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        switch (e.sensor.getType()) {
            case Sensor.TYPE_ACCELEROMETER:
                if (Float.isNaN(baseX)) { baseX = e.values[0]; baseY = e.values[1]; baseZ = e.values[2]; }
                float delta = Math.abs(e.values[0] - baseX) + Math.abs(e.values[1] - baseY) + Math.abs(e.values[2] - baseZ);
                if (delta > 3f) moved = true;
                accelView.setText(String.format("التسارع: %.1f, %.1f, %.1f", e.values[0], e.values[1], e.values[2]));
                break;
            case Sensor.TYPE_GYROSCOPE:
                gyroOk = true;
                gyroView.setText(String.format("الجيروسكوب: %.2f, %.2f, %.2f", e.values[0], e.values[1], e.values[2]));
                break;
            case Sensor.TYPE_LIGHT:
                lightOk = true;
                lightView.setText("الإضاءة: " + e.values[0] + " لوكس");
                break;
            case Sensor.TYPE_PROXIMITY:
                proxOk = true;
                proxView.setText("التقارب: " + e.values[0] + " سم");
                break;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor s, int a) {}

    @Override
    protected void onDestroy() {
        super.onDestroy();
        sm.unregisterListener(this);
        StringBuilder d = new StringBuilder();
        int score = 0, total = 0;
        total++; if (moved) { score++; d.append("التسارع ✓ "); } else d.append("التسارع ✗ (لم يتحرك الجهاز) ");
        total++; if (gyroOk) { score++; d.append("جيروسكوب ✓ "); }
        total++; if (lightOk) { score++; d.append("إضاءة ✓ "); }
        total++; if (proxOk) { score++; d.append("تقارب ✓ "); }
        ResultsStore.set("sensors_live", score >= 2 ? ResultsStore.PASS : ResultsStore.FAIL,
                score + "/" + total + " استجابوا");
    }
}
