package com.drmuostafa.repairx.tests;

import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.Locale;

public class BatteryTestActivity extends Base {

    private TextView chargeRow, drainRow, thermalRow;
    private volatile boolean busy;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("البطارية: الشحن والاستهلاك والحرارة");
        info("قراءات حقيقية من مستشعرات البطارية والنظام.");

        LinearLayout c1 = card("🔌 الشحن وسرعة الشحن");
        chargeRow = row(c1, "جاري القراءة...", Ui.DIM);
        Button ch = Ui.neonButton(this, "▶ قياس الشحن الآن");
        ch.setOnClickListener(v -> measureCharge());
        c1.addView(ch);
        row(c1, "أفضل نتيجة وانت موصّل الشاحن.", Ui.DIM);

        LinearLayout c2 = card("🔋 استهلاك البطارية (30 ثانية)");
        drainRow = row(c2, "لسه ما اتقاسش", Ui.DIM);
        Button dr = Ui.neonButton(this, "▶ تشغيل حمل وقياس الاستهلاك");
        dr.setOnClickListener(v -> runDrain());
        c2.addView(dr);

        LinearLayout c3 = card("🌡 الحرارة (Thermal)");
        thermalRow = row(c3, "جاري القراءة...", Ui.DIM);
        Button th = Ui.ghostButton(this, "🔄 تحديث قراءة الحرارة");
        th.setOnClickListener(v -> measureThermal());
        c3.addView(th);

        Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        measureCharge();
        measureThermal();
    }

    private Intent battery() {
        return registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    private int levelPct(Intent bi) {
        if (bi == null) return -1;
        int level = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = bi.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (level < 0 || scale <= 0) return -1;
        return Math.round(level * 100f / scale);
    }

    private void measureCharge() {
        try {
            Intent bi = battery();
            BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
            long currentUa = bm != null ? bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) : 0;
            long chargeUah = bm != null ? bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) : 0;
            int voltageMv = bi != null ? bi.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) : -1;
            int plugged = bi != null ? bi.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) : 0;
            int status = bi != null ? bi.getIntExtra(BatteryManager.EXTRA_STATUS, -1) : -1;
            int health = bi != null ? bi.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) : -1;
            float temp = bi != null ? bi.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1000) / 10f : -1000;
            int pct = levelPct(bi);

            double mA = Math.abs(currentUa) / 1000.0;
            double mW = voltageMv > 0 ? mA * (voltageMv / 1000.0) : 0;
            boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;

            StringBuilder sb = new StringBuilder();
            sb.append(plugged != 0 ? (charging ? "بيشحن" : "موصول") : "مش موصول بالشاحن");
            if (plugged != 0) sb.append(" (").append(plugName(plugged)).append(")");
            if (pct >= 0) sb.append(" • البطارية ").append(pct).append("%");
            if (currentUa != 0) sb.append(String.format(Locale.US, " • التيار %.0f مللي أمبير", mA));
            if (mW > 0) sb.append(String.format(Locale.US, " • القدرة %.2f وات", mW));
            if (voltageMv > 0) sb.append(" • ").append(voltageMv).append(" مللي فولت");
            if (temp > -100) sb.append(String.format(Locale.US, " • %.1f°م", temp));
            if (chargeUah > 0) sb.append(" • ").append(chargeUah / 1000).append(" مللي أمبير/ساعة");
            if (health >= 0) sb.append(" • الحالة: ").append(healthText(health));

            chargeRow.setText(sb.toString());
            chargeRow.setTextColor(plugged != 0 ? Ui.GREEN : Ui.DIM);

            if (plugged != 0 && currentUa != 0) {
                ResultsStore.set("battery_charge", ResultsStore.PASS,
                        String.format(Locale.US, "%s • %.0f مللي أمبير%s", plugName(plugged), mA,
                                mW > 0 ? String.format(Locale.US, " • %.2f وات", mW) : ""));
            } else if (plugged != 0) {
                ResultsStore.set("battery_charge", ResultsStore.PASS, "موصول بالشاحن (" + plugName(plugged) + ") لكن الجهاز ما بيقرأش التيار");
            } else {
                ResultsStore.set("battery_charge", ResultsStore.SKIP, "مش موصول بالشاحن — وصّل الشاحن وأعد القياس");
            }
        } catch (Exception e) {
            chargeRow.setText("تعذّرت قراءة الشحن: " + e.getMessage());
            ResultsStore.set("battery_charge", ResultsStore.SKIP, "تعذّرت القراءة");
        }
    }

    private void runDrain() {
        if (busy) return;
        busy = true;
        drainRow.setText("جاري تحميل المعالج وقياس الاستهلاك لمدة 30 ثانية...");
        drainRow.setTextColor(Ui.CYAN);
        new Thread(() -> {
            BatteryManager bm = (BatteryManager) getSystemService(BATTERY_SERVICE);
            Intent bi0 = battery();
            int startPct = levelPct(bi0);
            long startUa = bm != null ? Math.abs(bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)) : 0;
            long t0 = SystemClock.elapsedRealtime();
            long sum = 0;
            int samples = 0;
            while (SystemClock.elapsedRealtime() - t0 < 30000) {
                // حمل حقيقي على المعالج
                long x = 0;
                for (int i = 0; i < 400000; i++) x += (i * 31L) % 7;
                if (x == 12345678) System.nanoTime();
                if (bm != null) {
                    long ua = Math.abs(bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW));
                    if (ua > 0) { sum += ua; samples++; }
                }
                try { Thread.sleep(300); } catch (InterruptedException ignored) {}
            }
            int endPct = levelPct(battery());
            double avgMa = samples > 0 ? (sum / (double) samples) / 1000.0 : 0;
            int drop = startPct >= 0 && endPct >= 0 ? startPct - endPct : -1;

            StringBuilder txt = new StringBuilder("حمل 30 ثانية: ");
            if (avgMa > 0) txt.append(String.format(Locale.US, "متوسط السحب %.0f مللي أمبير", avgMa));
            else txt.append("الجهاز ما بيقرأش التيار (بعض الأجهزة بتمنعه)");
            if (drop >= 0) txt.append(" • نزلت البطارية ").append(drop).append("%");
            if (startPct >= 0) txt.append(" • من ").append(startPct).append("% لـ ").append(endPct).append("%");

            final String out = txt.toString();
            final boolean ok = avgMa > 0 || drop > 0;
            runOnUiThread(() -> {
                drainRow.setText(out);
                drainRow.setTextColor(ok ? Ui.GREEN : Ui.AMBER);
                ResultsStore.set("battery_drain", ok ? ResultsStore.PASS : ResultsStore.SKIP,
                        avgMa > 0 ? String.format(Locale.US, "%.0f مللي أمبير تحت الحمل", avgMa) : "الجهاز ما بيعرضش التيار");
                busy = false;
            });
        }).start();
    }

    private void measureThermal() {
        StringBuilder sb = new StringBuilder();
        boolean ok = false;
        int thermalStatus = -1;
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                thermalStatus = pm.getCurrentThermalStatus();
                sb.append("حالة النظام الحرارية: ").append(thermalText(thermalStatus));
                ok = true;
            } catch (Exception ignored) {}
        }
        float maxTemp = -1000;
        String maxZone = null;
        try {
            File dir = new File("/sys/class/thermal");
            File[] zones = dir.listFiles((d, name) -> name.startsWith("thermal_zone"));
            if (zones != null) {
                for (File z : zones) {
                    float t = readTemp(new File(z, "temp"));
                    if (t > maxTemp) {
                        maxTemp = t;
                        maxZone = readLine(new File(z, "type"));
                    }
                }
            }
        } catch (Exception ignored) {}
        if (maxTemp > -1000 && maxTemp > 0 && maxTemp < 200) {
            if (sb.length() > 0) sb.append(" • ");
            sb.append(String.format(Locale.US, "أعلى حرارة مستشعر: %.1f°م", maxTemp));
            if (maxZone != null && !maxZone.isEmpty()) sb.append(" (").append(maxZone).append(")");
            ok = true;
        }
        if (sb.length() == 0) {
            sb.append("النظام مش بيسمح بقراءة الحرارة من غير روت على الجهاز ده");
        }
        thermalRow.setText(sb.toString());
        thermalRow.setTextColor(ok ? (maxTemp > 45 ? Ui.AMBER : Ui.GREEN) : Ui.DIM);
        ResultsStore.set("thermal", ok ? (maxTemp > 50 ? ResultsStore.FAIL : ResultsStore.PASS) : ResultsStore.SKIP,
                ok ? (maxTemp > -1000 && maxTemp > 0
                        ? String.format(Locale.US, "%.1f°م • %s", maxTemp, thermalText(thermalStatus))
                        : thermalText(thermalStatus))
                        : "غير متاح بدون روت");
    }

    private float readTemp(File f) {
        String s = readLine(f);
        if (s == null) return -1000;
        try {
            float v = Float.parseFloat(s.trim());
            if (v > 1000) v = v / 1000f;
            return v;
        } catch (Exception e) {
            return -1000;
        }
    }

    private String readLine(File f) {
        try {
            BufferedReader r = new BufferedReader(new FileReader(f));
            String s = r.readLine();
            r.close();
            return s;
        } catch (Exception e) {
            return null;
        }
    }

    private String thermalText(int s) {
        switch (s) {
            case PowerManager.THERMAL_STATUS_NONE: return "طبيعية";
            case PowerManager.THERMAL_STATUS_LIGHT: return "دافئ شوية";
            case PowerManager.THERMAL_STATUS_MODERATE: return "دافئ";
            case PowerManager.THERMAL_STATUS_SEVERE: return "سخن";
            case PowerManager.THERMAL_STATUS_CRITICAL: return "سخن جدًا";
            case PowerManager.THERMAL_STATUS_EMERGENCY: return "خطير";
            case PowerManager.THERMAL_STATUS_SHUTDOWN: return "النظام هيفصل";
            default: return "غير معروفة";
        }
    }

    private String plugName(int p) {
        if ((p & BatteryManager.BATTERY_PLUGGED_AC) != 0) return "شاحن حائط";
        if ((p & BatteryManager.BATTERY_PLUGGED_USB) != 0) return "USB";
        if ((p & BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0) return "شحن لاسلكي";
        return "موصول";
    }

    private String healthText(int h) {
        switch (h) {
            case BatteryManager.BATTERY_HEALTH_GOOD: return "جيدة";
            case BatteryManager.BATTERY_HEALTH_OVERHEAT: return "سخونة زائدة";
            case BatteryManager.BATTERY_HEALTH_DEAD: return "تالفة";
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE: return "جهد زائد";
            case BatteryManager.BATTERY_HEALTH_COLD: return "باردة جدًا";
            default: return "غير معروفة";
        }
    }
}
