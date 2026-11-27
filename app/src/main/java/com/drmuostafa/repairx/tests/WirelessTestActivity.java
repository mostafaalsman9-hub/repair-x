package com.drmuostafa.repairx.tests;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class WirelessTestActivity extends Base {

    private TextView wifiRow, speedRow, dataRow, simRow, btRow, usbRow;
    private boolean running;
    private boolean asked;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("الشبكات: واي فاي / بيانات / SIM / بلوتوث / USB");
        info("فحص حقيقي لحالة الاتصالات على الجهاز.");

        LinearLayout c1 = card("📡 الواي فاي");
        wifiRow = row(c1, "جاري الفحص...", Ui.DIM);
        speedRow = row(c1, "سرعة النت: لسه ما اتقاستش", Ui.DIM);
        Button sp = Ui.ghostButton(this, "⚡ قياس سرعة النت (تحميل 2 ميجا)");
        sp.setOnClickListener(v -> speedTest());
        c1.addView(sp);

        LinearLayout c2 = card("📶 بيانات الهاتف و SIM");
        dataRow = row(c2, "جاري الفحص...", Ui.DIM);
        simRow = row(c2, "جاري الفحص...", Ui.DIM);

        LinearLayout c3 = card("🔵 البلوتوث");
        btRow = row(c3, "جاري الفحص...", Ui.DIM);
        Button bt = Ui.ghostButton(this, "🔍 فحص أجهزة بلوتوث قريبة (8 ثواني)");
        bt.setOnClickListener(v -> scanBluetooth());
        c3.addView(bt);

        LinearLayout c4 = card("🔌 منفذ USB");
        usbRow = row(c4, "جاري الفحص...", Ui.DIM);

        Button run = Ui.neonButton(this, "🔄 إعادة الفحص");
        run.setOnClickListener(v -> checkAll());
        root.addView(run);

        Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (asked) { checkAll(); return; }
        String[] perms;
        if (Build.VERSION.SDK_INT >= 31) {
            perms = new String[]{Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT};
        } else {
            perms = new String[]{Manifest.permission.READ_PHONE_STATE, Manifest.permission.ACCESS_FINE_LOCATION};
        }
        if (ensurePerms(perms, 51)) { asked = true; checkAll(); }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        if (req == 51) { asked = true; checkAll(); }
    }

    private void checkAll() {
        checkWifi();
        checkCellular();
        checkUsb();
        checkBluetoothState();
    }

    // ---------------- Wi-Fi ----------------
    private void checkWifi() {
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm == null) {
                wifiRow.setText("الواي فاي: غير مدعوم");
                ResultsStore.set("wifi", ResultsStore.SKIP, "الجهاز ما بيدعمش واي فاي");
                return;
            }
            boolean enabled = wm.isWifiEnabled();
            WifiInfo info = wm.getConnectionInfo();
            StringBuilder sb = new StringBuilder();
            boolean connected = enabled && info != null && info.getNetworkId() != -1;
            int rssi = info != null ? info.getRssi() : 0;
            int level = WifiManager.calculateSignalLevel(rssi, 5);
            int link = info != null ? info.getLinkSpeed() : 0;
            int freq = info != null ? info.getFrequency() : 0;
            String ssid = info != null ? info.getSSID() : null;

            sb.append(connected ? "متصل" : (enabled ? "مفعّل بس مش متصل" : "مقفول"));
            if (connected) {
                sb.append(String.format(Locale.US, " • الإشارة %d dBm (%d/4)", rssi, level));
                if (link > 0) sb.append(" • سرعة الرابط ").append(link).append(" ميجابت");
                if (freq > 0) sb.append(" • ").append(freq).append(" ميجاهرتز");
                if (ssid != null && !ssid.contains("unknown") && !ssid.equals("<unknown ssid>")) {
                    sb.append(" • ").append(ssid.replace("\"", ""));
                }
            }
            wifiRow.setText(sb.toString());
            wifiRow.setTextColor(connected ? Ui.GREEN : Ui.AMBER);

            if (connected) {
                ResultsStore.set("wifi", level >= 2 ? ResultsStore.PASS : ResultsStore.FAIL,
                        String.format(Locale.US, "%d dBm • %d/4 • %d ميجابت", rssi, level, link));
            } else if (enabled) {
                ResultsStore.set("wifi", ResultsStore.SKIP, "مفعّل بس مش متصل بشبكة");
            } else {
                ResultsStore.set("wifi", ResultsStore.SKIP, "الواي فاي مقفول");
            }
        } catch (SecurityException se) {
            wifiRow.setText("الواي فاي: محتاج صلاحيات إضافية على النسخة دي");
            ResultsStore.set("wifi", ResultsStore.SKIP, "صلاحيات ناقصة");
        } catch (Exception e) {
            wifiRow.setText("الواي فاي: خطأ " + e.getMessage());
            ResultsStore.set("wifi", ResultsStore.SKIP, "خطأ في القراءة");
        }
    }

    private void speedTest() {
        if (running) return;
        running = true;
        speedRow.setText("جاري القياس... (تحميل 2 ميجا)");
        speedRow.setTextColor(Ui.CYAN);
        new Thread(() -> {
            long t0 = System.currentTimeMillis();
            long total = 0;
            String err = null;
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL("https://speed.cloudflare.com/__down?bytes=2000000").openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(15000);
                c.setRequestProperty("User-Agent", "REPAIRX/2.1");
                InputStream in = c.getInputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) total += n;
                in.close();
            } catch (Exception e) {
                err = e.getClass().getSimpleName();
            } finally {
                if (c != null) c.disconnect();
            }
            double secs = (System.currentTimeMillis() - t0) / 1000.0;
            final long bytes = total;
            final String error = err;
            runOnUiThread(() -> {
                running = false;
                if (error != null || bytes < 100000) {
                    speedRow.setText("تعذّر قياس السرعة (" + (error == null ? "بيانات قليلة" : error) + ") — ممكن النت ضعيف أو مقفول");
                    speedRow.setTextColor(Ui.AMBER);
                    ResultsStore.T t = ResultsStore.get("wifi");
                    if (t != null && t.status == ResultsStore.UNTESTED) ResultsStore.set("wifi", ResultsStore.SKIP, "تعذّر قياس السرعة");
                } else {
                    double mbps = (bytes * 8.0 / 1e6) / Math.max(secs, 0.1);
                    speedRow.setText(String.format(Locale.US, "سرعة التحميل: %.1f ميجابت/ثانية (%.0f كيلوبايت في %.1f ثانية)", mbps, bytes / 1024.0, secs));
                    speedRow.setTextColor(Ui.GREEN);
                    ResultsStore.T t = ResultsStore.get("wifi");
                    String base = t == null || t.detail.isEmpty() ? "" : t.detail + " • ";
                    ResultsStore.set("wifi", ResultsStore.PASS, base + String.format(Locale.US, "%.1f ميجابت", mbps));
                }
            });
        }).start();
    }

    // ---------------- Cellular / SIM ----------------
    private void checkCellular() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            boolean cellAvailable = false;
            boolean cellActive = false;
            for (Network n : cm.getAllNetworks()) {
                NetworkCapabilities nc = cm.getNetworkCapabilities(n);
                if (nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                    cellAvailable = true;
                    if (nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) cellActive = true;
                }
            }
            TelephonyManager tm = (TelephonyManager) getSystemService(TELEPHONY_SERVICE);

            String simText;
            int simState = tm != null ? tm.getSimState() : TelephonyManager.SIM_STATE_UNKNOWN;
            boolean simReady = simState == TelephonyManager.SIM_STATE_READY;
            String operator = "";
            try { operator = tm != null ? tm.getNetworkOperatorName() : ""; } catch (Exception ignored) {}

            if (simReady) {
                simText = "الشريحة شغالة" + (operator != null && !operator.isEmpty() ? " • " + operator : "");
                String netType = "";
                try {
                    int t = Build.VERSION.SDK_INT >= 24 ? tm.getDataNetworkType() : tm.getNetworkType();
                    netType = netTypeName(t);
                } catch (SecurityException ignored) {}
                String sig = "";
                try {
                    if (Build.VERSION.SDK_INT >= 28 && tm != null) {
                        SignalStrength ss = tm.getSignalStrength();
                        if (ss != null) sig = " • قوة الإشارة " + ss.getLevel() + "/4";
                    }
                } catch (Exception ignored) {}
                if (!netType.isEmpty()) simText += " • " + netType;
                simText += sig;
                ResultsStore.set("sim", ResultsStore.PASS, simText);
            } else if (simState == TelephonyManager.SIM_STATE_ABSENT) {
                simText = "مفيش شريحة في الجهاز";
                ResultsStore.set("sim", ResultsStore.SKIP, "مفيش شريحة SIM");
            } else if (simState == TelephonyManager.SIM_STATE_PIN_REQUIRED || simState == TelephonyManager.SIM_STATE_PUK_REQUIRED) {
                simText = "الشريحة موجودة ومحتاجة كود PIN/PUK";
                ResultsStore.set("sim", ResultsStore.SKIP, "الشريحة مقفولة بكود");
            } else {
                simText = "حالة الشريحة: " + simState;
                ResultsStore.set("sim", ResultsStore.SKIP, "حالة الشريحة غير معروفة");
            }
            simRow.setText(simText);
            simRow.setTextColor(simReady ? Ui.GREEN : Ui.AMBER);

            if (cellAvailable) {
                dataRow.setText("بيانات الهاتف: متاحة" + (cellActive ? " ومتصلة بالإنترنت" : " بس مش متصلة"));
                dataRow.setTextColor(cellActive ? Ui.GREEN : Ui.AMBER);
                ResultsStore.set("mobile_data", ResultsStore.PASS, cellActive ? "بيانات الهاتف متصلة" : "شبكة موجودة بدون إنترنت");
            } else {
                dataRow.setText("بيانات الهاتف: مفيش شبكة موبايل متاحة دلوقتي (لو على الواي فاي ده طبيعي)");
                dataRow.setTextColor(Ui.DIM);
                ResultsStore.set("mobile_data", ResultsStore.SKIP, "مفيش شبكة موبايل متاحة");
            }
        } catch (Exception e) {
            dataRow.setText("بيانات الهاتف: خطأ " + e.getMessage());
            ResultsStore.set("mobile_data", ResultsStore.SKIP, "تعذّرت القراءة");
            ResultsStore.set("sim", ResultsStore.SKIP, "تعذّرت القراءة");
        }
    }

    private String netTypeName(int t) {
        switch (t) {
            case TelephonyManager.NETWORK_TYPE_GPRS:
            case TelephonyManager.NETWORK_TYPE_EDGE:
            case TelephonyManager.NETWORK_TYPE_CDMA:
            case TelephonyManager.NETWORK_TYPE_1xRTT:
            case TelephonyManager.NETWORK_TYPE_IDEN: return "2G";
            case TelephonyManager.NETWORK_TYPE_UMTS:
            case TelephonyManager.NETWORK_TYPE_EVDO_0:
            case TelephonyManager.NETWORK_TYPE_EVDO_A:
            case TelephonyManager.NETWORK_TYPE_HSDPA:
            case TelephonyManager.NETWORK_TYPE_HSUPA:
            case TelephonyManager.NETWORK_TYPE_HSPA:
            case TelephonyManager.NETWORK_TYPE_EVDO_B:
            case TelephonyManager.NETWORK_TYPE_EHRPD:
            case TelephonyManager.NETWORK_TYPE_HSPAP: return "3G";
            case TelephonyManager.NETWORK_TYPE_LTE: return "4G LTE";
            case TelephonyManager.NETWORK_TYPE_NR: return "5G";
            default: return "";
        }
    }

    // ---------------- Bluetooth ----------------
    private void checkBluetoothState() {
        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter ba = bm != null ? bm.getAdapter() : null;
        if (ba == null) {
            btRow.setText("البلوتوث: الجهاز ما بيدعمهوش");
            btRow.setTextColor(Ui.AMBER);
            ResultsStore.set("bluetooth", ResultsStore.SKIP, "الجهاز ما بيدعمش بلوتوث");
            return;
        }
        boolean on;
        try {
            on = ba.isEnabled();
        } catch (SecurityException se) {
            btRow.setText("البلوتوث: محتاج إذن البلوتوث");
            return;
        }
        btRow.setText(on ? "البلوتوث مفعّل — اضغط فحص الأجهزة" : "البلوتوث مقفول — افتحه من الإعدادات وجرّب");
        btRow.setTextColor(on ? Ui.GREEN : Ui.AMBER);
        if (!on) ResultsStore.set("bluetooth", ResultsStore.SKIP, "البلوتوث مقفول");
    }

    private void scanBluetooth() {
        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter ba = bm != null ? bm.getAdapter() : null;
        if (ba == null || !ba.isEnabled()) {
            btRow.setText("لازم تشغّل البلوتوث الأول.");
            btRow.setTextColor(Ui.AMBER);
            ResultsStore.set("bluetooth", ResultsStore.SKIP, "البلوتوث مقفول");
            return;
        }
        btRow.setText("جاري البحث عن أجهزة قريبة... (8 ثواني)");
        btRow.setTextColor(Ui.CYAN);
        final Set<String> found = new HashSet<>();
        final BluetoothLeScanner scanner;
        try {
            scanner = ba.getBluetoothLeScanner();
        } catch (SecurityException se) {
            btRow.setText("محتاج إذن فحص البلوتوث.");
            ResultsStore.set("bluetooth", ResultsStore.SKIP, "رفض إذن الفحص");
            return;
        }
        if (scanner == null) {
            btRow.setText("البلوتوث مش جاهز للفحص — اقفله وافتحه وجرّب.");
            ResultsStore.set("bluetooth", ResultsStore.SKIP, "الماسح غير متاح");
            return;
        }
        final ScanCallback cb = new ScanCallback() {
            @Override
            public void onScanResult(int type, ScanResult result) {
                if (result != null && result.getDevice() != null) found.add(result.getDevice().getAddress());
            }

            @Override
            public void onBatchScanResults(java.util.List<ScanResult> results) {
                for (ScanResult r : results) {
                    if (r != null && r.getDevice() != null) found.add(r.getDevice().getAddress());
                }
            }

            @Override
            public void onScanFailed(int errorCode) {
                runOnUiThread(() -> {
                    btRow.setText("فحص البلوتوث فشل (كود " + errorCode + ")");
                    btRow.setTextColor(Ui.RED);
                    ResultsStore.set("bluetooth", ResultsStore.SKIP, "فحص البلوتوث فشل");
                });
            }
        };
        try {
            ScanSettings settings = new ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build();
            scanner.startScan(null, settings, cb);
        } catch (SecurityException se) {
            btRow.setText("محتاج إذن فحص البلوتوث.");
            ResultsStore.set("bluetooth", ResultsStore.SKIP, "رفض إذن الفحص");
            return;
        }
        new android.os.Handler(getMainLooper()).postDelayed(() -> {
            try { scanner.stopScan(cb); } catch (Exception ignored) {}
            int n = found.size();
            if (n > 0) {
                btRow.setText("✅ اتلقى " + n + " جهاز بلوتوث قريب — البلوتوث شغال");
                btRow.setTextColor(Ui.GREEN);
                ResultsStore.set("bluetooth", ResultsStore.PASS, n + " جهاز قريب");
            } else {
                btRow.setText("ما اتلقاش أجهزة — ممكن مفيش أجهزة قريبة. جرّب تاني جانب جهاز بلوتوث شغال.");
                btRow.setTextColor(Ui.AMBER);
                ResultsStore.set("bluetooth", ResultsStore.SKIP, "ما اتلقاش أجهزة قريبة");
            }
        }, 8000);
    }

    // ---------------- USB ----------------
    private void checkUsb() {
        try {
            UsbManager um = (UsbManager) getSystemService(USB_SERVICE);
            Map<String, UsbDevice> devs = um != null ? um.getDeviceList() : null;
            int n = devs != null ? devs.size() : 0;

            Intent bi = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int plugged = bi != null ? bi.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) : 0;
            boolean usbPower = (plugged & BatteryManager.BATTERY_PLUGGED_USB) != 0;

            StringBuilder sb = new StringBuilder();
            if (n > 0) {
                sb.append(n).append(" جهاز USB موصول");
                int shown = 0;
                for (UsbDevice d : devs.values()) {
                    if (shown >= 3) break;
                    sb.append(" • ").append(d.getProductName() == null ? d.getDeviceName() : d.getProductName());
                    shown++;
                }
            } else {
                sb.append("مفيش جهاز بيانات USB موصول");
            }
            if (usbPower) sb.append(" • الجهاز بياخد كهرباء من USB");
            else if (plugged != 0) sb.append(" • الشاحن موصول (مش USB بيانات)");

            usbRow.setText(sb.toString());
            usbRow.setTextColor(n > 0 || usbPower ? Ui.GREEN : Ui.DIM);

            if (n > 0) ResultsStore.set("usb", ResultsStore.PASS, n + " جهاز USB موصول");
            else if (usbPower) ResultsStore.set("usb", ResultsStore.PASS, "منفذ USB بيشحن وشغال");
            else ResultsStore.set("usb", ResultsStore.SKIP, "مفيش جهاز USB موصول");
        } catch (Exception e) {
            usbRow.setText("USB: تعذّرت القراءة");
            ResultsStore.set("usb", ResultsStore.SKIP, "تعذّرت القراءة");
        }
    }
}
