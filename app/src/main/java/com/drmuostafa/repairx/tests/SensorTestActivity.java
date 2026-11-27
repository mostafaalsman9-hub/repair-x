package com.drmuostafa.repairx.tests;

import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

import java.util.Locale;

public class SensorTestActivity extends Base implements SensorEventListener {

    private SensorManager sm;
    private TextView accelRow, gyroRow, lightRow, proxRow, compassRow, baroRow, stepRow, calibRow;

    private final float[] accelVals = new float[3];
    private final float[] magVals = new float[3];
    private boolean haveAccel, haveMag;

    private float baseX = Float.NaN, baseY, baseZ;
    private boolean accelMoved, gyroSeen, lightSeen, proxNear, proxFar;
    private float proxMax = -1;
    private float firstAzimuth = Float.NaN;
    private float compassDelta = 0;
    private boolean baroOk;
    private float lastPressure;
    private float firstSteps = -1, stepDelta = 0;
    private boolean stepSensorPresent;

    private boolean calibrating;
    private long calibStart;
    private double calibSum;
    private int calibCount;
    private float calibMax;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private long lastPaint;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("المستشعرات الحية");
        info("حرّك الموبايل، غطّي المستشعر اللي فوق الشاشة بإيدك، لفّ الموبايل في الهوا للبوصلة، وامشي شوية لعداد الخطوات.");

        LinearLayout c = card("◆ قراءات حية");
        accelRow = row(c, "التسارع: ...", Ui.TEXT);
        gyroRow = row(c, "الجيروسكوب: ...", Ui.TEXT);
        lightRow = row(c, "الإضاءة: ...", Ui.TEXT);
        proxRow = row(c, "التقارب: ...", Ui.TEXT);
        compassRow = row(c, "البوصلة: ...", Ui.TEXT);
        baroRow = row(c, "الضغط الجوي: ...", Ui.TEXT);
        stepRow = row(c, "عداد الخطوات: ...", Ui.TEXT);

        LinearLayout c2 = card("◆ معايرة الجيروسكوب");
        row(c2, "سيب الموبايل ثابت على ترابيزة ومتلمسوش، واضغط الزر. بنقيس انحراف الجيروسكوب وهو ساكن — الانحراف العالي معناه محتاج معايرة.", Ui.DIM);
        calibRow = row(c2, "لسه ما اتقاسش", Ui.DIM);
        Button calib = Ui.neonButton(this, "🎯 ابدأ المعايرة (ثانيتين)");
        calib.setOnClickListener(v -> startCalib());
        c2.addView(calib);

        Button done = Ui.ghostButton(this, "✅ إنهاء وحفظ النتائج");
        done.setOnClickListener(v -> finish());
        root.addView(done);

        sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sm == null) {
            info("تعذّر الوصول للمستشعرات على الجهاز ده.", Ui.RED);
            return;
        }
        register(Sensor.TYPE_ACCELEROMETER);
        register(Sensor.TYPE_GYROSCOPE);
        register(Sensor.TYPE_LIGHT);
        register(Sensor.TYPE_PROXIMITY);
        register(Sensor.TYPE_MAGNETIC_FIELD);
        register(Sensor.TYPE_PRESSURE);
        registerSteps();
    }

    private void registerSteps() {
        if (sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) == null) {
            stepSensorPresent = false;
            stepRow.setText("عداد الخطوات: غير موجود في الجهاز");
            ResultsStore.set("step_counter", ResultsStore.SKIP, "الجهاز ما فيهوش عداد خطوات");
            return;
        }
        stepSensorPresent = true;
        if (Build.VERSION.SDK_INT >= 29
                && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION}, 41);
        } else {
            sm.registerListener(this, sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER), SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        if (req == 41) {
            if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) {
                Sensor s = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
                if (s != null) sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI);
            } else {
                stepRow.setText("عداد الخطوات: محتاج إذن النشاط البدني");
                ResultsStore.set("step_counter", ResultsStore.SKIP, "رفض إذن النشاط البدني");
            }
        }
    }

    private void register(int type) {
        Sensor s = sm.getDefaultSensor(type);
        if (s != null) sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI);
        else {
            switch (type) {
                case Sensor.TYPE_ACCELEROMETER: accelRow.setText("التسارع: غير موجود"); break;
                case Sensor.TYPE_GYROSCOPE: gyroRow.setText("الجيروسكوب: غير موجود"); break;
                case Sensor.TYPE_LIGHT: lightRow.setText("الإضاءة: غير موجود"); break;
                case Sensor.TYPE_PROXIMITY: proxRow.setText("التقارب: غير موجود"); break;
                case Sensor.TYPE_MAGNETIC_FIELD: compassRow.setText("البوصلة: غير موجود"); break;
                case Sensor.TYPE_PRESSURE: baroRow.setText("الضغط الجوي: غير موجود"); break;
            }
            if (type == Sensor.TYPE_MAGNETIC_FIELD) ResultsStore.set("compass", ResultsStore.SKIP, "الجهاز ما فيهوش مغناطيسية");
            if (type == Sensor.TYPE_PRESSURE) ResultsStore.set("barometer", ResultsStore.SKIP, "الجهاز ما فيهوش مقياس ضغط");
            if (type == Sensor.TYPE_PROXIMITY) ResultsStore.set("proximity", ResultsStore.SKIP, "الجهاز ما فيهوش مستشعر تقارب");
        }
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        switch (e.sensor.getType()) {
            case Sensor.TYPE_ACCELEROMETER:
                System.arraycopy(e.values, 0, accelVals, 0, 3);
                haveAccel = true;
                if (Float.isNaN(baseX)) { baseX = e.values[0]; baseY = e.values[1]; baseZ = e.values[2]; }
                float delta = Math.abs(e.values[0] - baseX) + Math.abs(e.values[1] - baseY) + Math.abs(e.values[2] - baseZ);
                if (delta > 3f) accelMoved = true;
                paint(accelRow, String.format(Locale.US, "التسارع: %.1f, %.1f, %.1f m/s²", e.values[0], e.values[1], e.values[2]),
                        accelMoved ? Ui.GREEN : Ui.TEXT);
                break;
            case Sensor.TYPE_GYROSCOPE:
                float mag = (float) Math.sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]);
                if (mag > 0.3f) gyroSeen = true;
                if (calibrating) {
                    calibSum += mag;
                    calibCount++;
                    if (mag > calibMax) calibMax = mag;
                }
                paint(gyroRow, String.format(Locale.US, "الجيروسكوب: %.2f, %.2f, %.2f rad/s", e.values[0], e.values[1], e.values[2]),
                        gyroSeen ? Ui.GREEN : Ui.TEXT);
                break;
            case Sensor.TYPE_LIGHT:
                lightSeen = true;
                paint(lightRow, String.format(Locale.US, "الإضاءة: %.0f لوكس", e.values[0]), Ui.GREEN);
                break;
            case Sensor.TYPE_PROXIMITY:
                if (proxMax < 0) proxMax = e.sensor.getMaximumRange();
                float v = e.values[0];
                if (v < 5f) proxNear = true;
                if (proxMax > 5f ? v >= proxMax * 0.8f : v > 5f) proxFar = true;
                paint(proxRow, String.format(Locale.US, "التقارب: %.1f (أقصى مدى %.1f)", v, proxMax),
                        (proxNear && proxFar) ? Ui.GREEN : Ui.TEXT);
                break;
            case Sensor.TYPE_MAGNETIC_FIELD:
                System.arraycopy(e.values, 0, magVals, 0, 3);
                haveMag = true;
                float az = azimuth();
                if (!Float.isNaN(az)) {
                    if (Float.isNaN(firstAzimuth)) firstAzimuth = az;
                    float d = Math.abs(az - firstAzimuth);
                    if (d > 180) d = 360 - d;
                    if (d > compassDelta) compassDelta = d;
                    paint(compassRow, String.format(Locale.US, "البوصلة: %.0f° (اتحركت %.0f°)", az, compassDelta),
                            compassDelta > 15 ? Ui.GREEN : Ui.TEXT);
                } else {
                    paint(compassRow, String.format(Locale.US, "البوصلة: %.1f, %.1f, %.1f µT", e.values[0], e.values[1], e.values[2]), Ui.TEXT);
                }
                break;
            case Sensor.TYPE_PRESSURE:
                lastPressure = e.values[0];
                baroOk = lastPressure > 300 && lastPressure < 1100;
                paint(baroRow, String.format(Locale.US, "الضغط الجوي: %.1f hPa", lastPressure), baroOk ? Ui.GREEN : Ui.RED);
                break;
            case Sensor.TYPE_STEP_COUNTER:
                if (firstSteps < 0) {
                    firstSteps = e.values[0];
                } else {
                    stepDelta = e.values[0] - firstSteps;
                }
                paint(stepRow, "عداد الخطوات: " + (int) stepDelta + " خطوة من بداية الاختبار (امشي شوية)",
                        stepDelta >= 3 ? Ui.GREEN : Ui.TEXT);
                break;
        }
    }

    private float azimuth() {
        if (!haveAccel || !haveMag) return Float.NaN;
        float[] r = new float[9];
        float[] out = new float[3];
        if (!SensorManager.getRotationMatrix(r, null, accelVals, magVals)) return Float.NaN;
        SensorManager.getOrientation(r, out);
        float deg = (float) Math.toDegrees(out[0]);
        return deg < 0 ? deg + 360 : deg;
    }

    private void paint(TextView v, String text, int color) {
        long now = System.currentTimeMillis();
        if (now - lastPaint < 80) return;
        lastPaint = now;
        v.setText(text);
        v.setTextColor(color);
    }

    private void startCalib() {
        if (calibrating) return;
        calibrating = true;
        calibStart = System.currentTimeMillis();
        calibSum = 0;
        calibCount = 0;
        calibMax = 0;
        calibRow.setText("جاري القياس... سيب الموبايل ثابت");
        calibRow.setTextColor(Ui.CYAN);
        ui.postDelayed(() -> {
            calibrating = false;
            if (calibCount == 0) {
                calibRow.setText("الجيروسكوب ما بعتش قراءات — مش موجود أو مش شغال");
                calibRow.setTextColor(Ui.RED);
                ResultsStore.set("gyro_calib", ResultsStore.FAIL, "لا توجد قراءات من الجيروسكوب");
                return;
            }
            double mean = calibSum / calibCount;
            boolean good = mean < 0.08;
            calibRow.setText(String.format(Locale.US, "انحراف ساكن: %.3f rad/s (أقصى %.3f) — %s",
                    mean, calibMax, good ? "ممتاز، الجيروسكوب معاير" : "مرتفع، محتاج معايرة"));
            calibRow.setTextColor(good ? Ui.GREEN : Ui.AMBER);
            ResultsStore.set("gyro_calib", good ? ResultsStore.PASS : ResultsStore.FAIL,
                    String.format(Locale.US, "انحراف %.3f rad/s", mean));
        }, 2200);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (sm != null) sm.unregisterListener(this);
        if (sm == null) return;

        int live = 0, liveTotal = 0;
        StringBuilder sb = new StringBuilder();
        liveTotal++; if (accelMoved) live++; else sb.append("التسارع لم يتحرك • ");
        liveTotal++; if (gyroSeen) live++; else sb.append("الجيروسكوب ما استجابش • ");
        liveTotal++; if (lightSeen) live++; else sb.append("الإضاءة ما استجابتش • ");
        ResultsStore.set("sensors_live", live >= 2 ? ResultsStore.PASS : ResultsStore.FAIL,
                live + " من " + liveTotal + " استجابوا" + (sb.length() == 0 ? "" : " (" + sb.toString().trim() + ")"));

        if (ResultsStore.get("proximity").status == ResultsStore.UNTESTED) {
            if (proxNear && proxFar) ResultsStore.set("proximity", ResultsStore.PASS, "اتغطى واتكشف صح");
            else if (proxNear) ResultsStore.set("proximity", ResultsStore.PASS, "اتغطى واتكشف (ما اتأكدش من الرجوع)");
            else ResultsStore.set("proximity", ResultsStore.FAIL, "المستشعر ما حسّش بالتغطية");
        }

        if (ResultsStore.get("compass").status == ResultsStore.UNTESTED) {
            if (compassDelta > 15) ResultsStore.set("compass", ResultsStore.PASS, String.format(Locale.US, "اتحركت %.0f°", compassDelta));
            else ResultsStore.set("compass", ResultsStore.FAIL, "البوصلة ما اتحركتش (لف الموبايل في الهوا)");
        }

        if (ResultsStore.get("barometer").status == ResultsStore.UNTESTED) {
            if (baroOk) ResultsStore.set("barometer", ResultsStore.PASS, String.format(Locale.US, "%.1f hPa", lastPressure));
            else ResultsStore.set("barometer", ResultsStore.SKIP, "لا توجد قراءة صالحة");
        }

        if (stepSensorPresent && ResultsStore.get("step_counter").status == ResultsStore.UNTESTED) {
            if (stepDelta >= 3) ResultsStore.set("step_counter", ResultsStore.PASS, (int) stepDelta + " خطوة");
            else ResultsStore.set("step_counter", ResultsStore.SKIP, "ما اتسجلتش خطوات (امشي شوية وجرّب تاني)");
        }

        if (ResultsStore.get("gyro_calib").status == ResultsStore.UNTESTED) {
            ResultsStore.set("gyro_calib", ResultsStore.SKIP, "المعايرة ما اتعملتش");
        }
    }
}
