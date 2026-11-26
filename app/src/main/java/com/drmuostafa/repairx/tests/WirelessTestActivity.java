package com.drmuostafa.repairx.tests;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class WirelessTestActivity extends Base {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار الشبكات والاتصالات");
        info("فحص تلقائي لحالة البلوتوث والواي فاي وGPS ومنفذ الشحن.");
        android.widget.Button run = Ui.neonButton(this, "تشغيل الفحص");
        run.setOnClickListener(v -> runChecks());
        root.addView(run);
        android.widget.Button done = Ui.ghostButton(this, "إنهاء");
        done.setOnClickListener(v -> finish());
        root.addView(done);
        runChecks();
    }

    private void runChecks() {
        // بلوتوث
        try {
            if (Build.VERSION.SDK_INT >= 31 &&
                    checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, 11);
            } else {
                checkBluetooth();
            }
        } catch (Exception e) {
            ResultsStore.set("bluetooth", ResultsStore.FAIL, "خطأ: " + e.getMessage());
        }

        // واي فاي
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            int st = wm.getWifiState();
            boolean enabled = st == WifiManager.WIFI_STATE_ENABLED || st == WifiManager.WIFI_STATE_ENABLING;
            String ssid = wm.getConnectionInfo() != null ? wm.getConnectionInfo().getSSID() : "";
            ResultsStore.set("wifi", enabled ? ResultsStore.PASS : ResultsStore.FAIL,
                    enabled ? ("مفعّل" + (ssid != null && !ssid.equals("<unknown ssid>") ? " - " + ssid : "")) : "غير مفعّل");
            addResult("الواي فاي", "wifi");
        } catch (Exception e) {
            ResultsStore.set("wifi", ResultsStore.FAIL, "خطأ: " + e.getMessage());
        }

        // GPS
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            boolean on = lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
            ResultsStore.set("gps", on ? ResultsStore.PASS : ResultsStore.FAIL, on ? "مفعّل" : "غير مفعّل — فعّله من الإعدادات");
            addResult("GPS", "gps");
        } catch (Exception e) {
            ResultsStore.set("gps", ResultsStore.FAIL, "خطأ: " + e.getMessage());
        }

        // منفذ الشحن
        Intent bi = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bi != null) {
            int plugged = bi.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            int status = bi.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;
            ResultsStore.set("charging", plugged != 0 ? ResultsStore.PASS : ResultsStore.SKIP,
                    plugged != 0 ? ("يشحن الآن (" + plugName(plugged) + ")") : "غير موصول حاليًا — وصّل الشاحن وأعد الاختبار");
            addResult("منفذ الشحن", "charging");
        }
        info("أعِد الاختبار وأنت موصل الشاحن لفحص منفذ الشحن.");
    }

    private void checkBluetooth() {
        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter ba = bm != null ? bm.getAdapter() : null;
        if (ba == null) {
            ResultsStore.set("bluetooth", ResultsStore.FAIL, "الجهاز لا يدعم بلوتوث");
        } else {
            ResultsStore.set("bluetooth", ba.isEnabled() ? ResultsStore.PASS : ResultsStore.SKIP,
                    ba.isEnabled() ? "مفعّل" : "موجود لكن غير مفعّل");
        }
        addResult("البلوتوث", "bluetooth");
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        if (req == 11) {
            if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) checkBluetooth();
            else { ResultsStore.set("bluetooth", ResultsStore.SKIP, "رفض إذن البلوتوث"); addResult("البلوتوث", "bluetooth"); }
        }
    }

    private void addResult(String label, String key) {
        ResultsStore.T t = ResultsStore.tests.get(key);
        TextView v = info(label + ": " + ResultsStore.statusText(t.status) + (t.detail.isEmpty() ? "" : " — " + t.detail));
        v.setTextColor(ResultsStore.statusColor(t.status));
    }

    private String plugName(int p) {
        if ((p & BatteryManager.BATTERY_PLUGGED_AC) != 0) return "شاحن حائط";
        if ((p & BatteryManager.BATTERY_PLUGGED_USB) != 0) return "USB";
        if ((p & BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0) return "لاسلكي";
        return "موصول";
    }
}
