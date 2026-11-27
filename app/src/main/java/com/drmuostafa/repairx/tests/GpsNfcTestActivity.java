package com.drmuostafa.repairx.tests;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.GnssStatus;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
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

public class GpsNfcTestActivity extends Base {

    private TextView gpsRow, satRow, nfcRow;
    private LocationManager lm;
    private GnssStatus.Callback gnssCb;
    private NfcAdapter nfc;
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean gpsStarted, gpsDone, nfcReading;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("GPS و NFC");
        info("هنستنى تثبيت GPS حقيقي ونعدّ الأقمار، وبنقرأ كارت NFC لو موجود.");

        LinearLayout c1 = card("🛰 GPS");
        gpsRow = row(c1, "لسه ما بدأش", Ui.DIM);
        satRow = row(c1, "الأقمار: —", Ui.DIM);
        Button g = Ui.neonButton(this, "▶ ابدأ اختبار GPS");
        g.setOnClickListener(v -> startGps());
        c1.addView(g);
        row(c1, "أفضل نتيجة في مكان مفتوح بعيد عن المباني. ممكن ياخد لحد 60 ثانية.", Ui.DIM);

        LinearLayout c2 = card("📲 NFC");
        nfcRow = row(c2, "جاري الفحص...", Ui.DIM);
        Button n = Ui.ghostButton(this, "▶ ابدأ قراءة NFC (قرّب كارت)");
        n.setOnClickListener(v -> startNfc());
        c2.addView(n);

        Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkNfcState();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopNfc();
        if (lm != null && gpsStarted && !gpsDone) {
            try { lm.removeUpdates(locationListener); } catch (Exception ignored) {}
        }
    }

    // ---------------- GPS ----------------
    private void startGps() {
        if (gpsStarted && !gpsDone) return;
        if (!ensurePerms(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 61)) return;
        gpsStarted = true;
        gpsDone = false;
        lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            gpsRow.setText("الجهاز ما بيدعمش خدمات الموقع");
            ResultsStore.set("gps", ResultsStore.SKIP, "لا يوجد GPS");
            return;
        }
        boolean providerOn;
        try {
            providerOn = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
        } catch (Exception e) {
            providerOn = false;
        }
        if (!providerOn) {
            gpsRow.setText("GPS مقفول في إعدادات الجهاز — افتح الموقع/الدقة العالية وجرّب تاني");
            gpsRow.setTextColor(Ui.AMBER);
            ResultsStore.set("gps", ResultsStore.SKIP, "GPS مقفول من الإعدادات");
            return;
        }

        gpsRow.setText("جاري البحث عن أقمار GPS...");
        gpsRow.setTextColor(Ui.CYAN);

        gnssCb = new GnssStatus.Callback() {
            @Override
            public void onSatelliteStatusChanged(GnssStatus status) {
                int total = status.getSatelliteCount();
                int used = 0;
                for (int i = 0; i < total; i++) if (status.usedInFix(i)) used++;
                satRow.setText("الأقمار: " + total + " ظاهر • " + used + " داخل التثبيت");
                satRow.setTextColor(used > 0 ? Ui.GREEN : Ui.TEXT);
            }
        };
        try {
            if (Build.VERSION.SDK_INT >= 30) lm.registerGnssStatusCallback(getMainExecutor(), gnssCb);
            else lm.registerGnssStatusCallback(gnssCb);
        } catch (Exception ignored) {}

        try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, locationListener, Looper.getMainLooper());
        } catch (SecurityException se) {
            gpsRow.setText("محتاج إذن الموقع.");
            ResultsStore.set("gps", ResultsStore.SKIP, "رفض إذن الموقع");
            return;
        } catch (Exception e) {
            gpsRow.setText("تعذّر تشغيل GPS: " + e.getMessage());
            ResultsStore.set("gps", ResultsStore.FAIL, "تعذّر تشغيل GPS");
            return;
        }

        h.postDelayed(() -> {
            if (!gpsDone) {
                gpsRow.setText("ما اتثبتش GPS في 60 ثانية — جرّب في مكان مفتوح أو اتأكد إن الموقع مفعّل.");
                gpsRow.setTextColor(Ui.AMBER);
                ResultsStore.set("gps", ResultsStore.FAIL, "ما اتثبتش في 60 ثانية");
                stopGps();
            }
        }, 60000);
    }

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            if (gpsDone || location == null) return;
            if (!LocationManager.GPS_PROVIDER.equals(location.getProvider())) return;
            gpsDone = true;
            String txt = String.format(Locale.US, "✅ تم التثبيت • الدقة %.0f متر", location.getAccuracy());
            gpsRow.setText(txt);
            gpsRow.setTextColor(Ui.GREEN);
            ResultsStore.set("gps", ResultsStore.PASS, String.format(Locale.US, "تثبيت ناجح بدقة %.0f متر", location.getAccuracy()));
            stopGps();
        }

        @Override
        public void onProviderDisabled(String provider) {}

        @Override
        public void onProviderEnabled(String provider) {}

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {}
    };

    private void stopGps() {
        try {
            if (lm != null) lm.removeUpdates(locationListener);
            if (lm != null && gnssCb != null) lm.unregisterGnssStatusCallback(gnssCb);
        } catch (Exception ignored) {}
    }

    // ---------------- NFC ----------------
    private void checkNfcState() {
        try {
            nfc = NfcAdapter.getDefaultAdapter(this);
        } catch (Exception e) {
            nfc = null;
        }
        if (nfc == null) {
            nfcRow.setText("الجهاز ما فيهوش NFC.");
            nfcRow.setTextColor(Ui.AMBER);
            ResultsStore.set("nfc", ResultsStore.SKIP, "الجهاز ما بيدعمش NFC");
            return;
        }
        if (!nfc.isEnabled()) {
            nfcRow.setText("NFC موجود بس مقفول — فعّله من الإعدادات (أندرويد مش بيسمح لتطبيق يفتحه لوحده).");
            nfcRow.setTextColor(Ui.AMBER);
            ResultsStore.set("nfc", ResultsStore.SKIP, "NFC مقفول من الإعدادات");
            return;
        }
        nfcRow.setText("NFC شغال — اضغط الزر وقرّب كارت أو تليفون تاني.");
        nfcRow.setTextColor(Ui.GREEN);
        if (ResultsStore.get("nfc").status == ResultsStore.UNTESTED) {
            ResultsStore.set("nfc", ResultsStore.PASS, "شريحة NFC موجودة ومفعّلة");
        }
    }

    private void startNfc() {
        if (nfc == null) { checkNfcState(); return; }
        if (!nfc.isEnabled()) {
            nfcRow.setText("فعّل NFC من الإعدادات الأول.");
            return;
        }
        nfcReading = true;
        nfcRow.setText("جاري القراءة... قرّب كارت NFC أو تليفون للكاميرا الخلفية.");
        try {
            nfc.enableReaderMode(this, this::onTag, NfcAdapter.FLAG_READER_NFC_A
                    | NfcAdapter.FLAG_READER_NFC_B
                    | NfcAdapter.FLAG_READER_NFC_F
                    | NfcAdapter.FLAG_READER_NFC_V
                    | NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK, null);
        } catch (Exception e) {
            nfcRow.setText("تعذّر تشغيل قارئ NFC: " + e.getMessage());
            ResultsStore.set("nfc", ResultsStore.SKIP, "تعذّر تشغيل القارئ");
            return;
        }
        h.postDelayed(() -> {
            if (nfcReading) {
                stopNfc();
                nfcRow.setText("ما اتقراش كارت في 20 ثانية — جرّب تقرّب الكارت للكاميرا الخلفية.");
                nfcRow.setTextColor(Ui.AMBER);
            }
        }, 20000);
    }

    private void onTag(Tag tag) {
        nfcReading = false;
        runOnUiThread(() -> {
            StringBuilder tech = new StringBuilder();
            for (String t : tag.getTechList()) {
                String simple = t.substring(t.lastIndexOf('.') + 1);
                if (tech.length() > 0) tech.append(" + ");
                tech.append(simple);
            }
            nfcRow.setText("✅ اتقرأ كارت NFC — " + (tech.length() == 0 ? "بدون تقنيات معروفة" : tech.toString()));
            nfcRow.setTextColor(Ui.GREEN);
            ResultsStore.set("nfc", ResultsStore.PASS, "قراءة كارت ناجحة");
            stopNfc();
        });
    }

    private void stopNfc() {
        nfcReading = false;
        try {
            if (nfc != null && nfc.isEnabled()) nfc.disableReaderMode(this);
        } catch (Exception ignored) {}
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        if (req == 61) {
            if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) startGps();
            else {
                gpsRow.setText("بدون إذن الموقع مفيش اختبار GPS.");
                ResultsStore.set("gps", ResultsStore.SKIP, "رفض إذن الموقع");
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopGps();
        stopNfc();
        h.removeCallbacksAndMessages(null);
    }
}
