package com.drmuostafa.repairx;

import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.Process;
import android.os.StatFs;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.WindowManager;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Diagnostics {

    public static class Row {
        public final String label, value;
        Row(String l, String v) { label = l; value = v; }
    }

    public static class Section {
        public final String title;
        public final List<Row> rows = new ArrayList<>();
        Section(String t) { title = t; }
    }

    public static class Issue {
        public final String problem, solution;
        Issue(String p, String s) { problem = p; solution = s; }
    }

    public static class Report {
        public int score;
        public String grade;
        public boolean hasUsageAccess;
        public final List<Section> sections = new ArrayList<>();
        public final List<Issue> issues = new ArrayList<>();
    }

    public static Report run(Context ctx) {
        Report r = new Report();
        int score = 0;

        // ---------- الجهاز ----------
        Section dev = new Section("معلومات الجهاز");
        dev.rows.add(new Row("الشركة المصنعة", Build.MANUFACTURER));
        dev.rows.add(new Row("الموديل", Build.MODEL));
        dev.rows.add(new Row("اسم الجهاز", Build.DEVICE));
        dev.rows.add(new Row("إصدار أندرويد", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"));
        String patch = Build.VERSION.SECURITY_PATCH;
        dev.rows.add(new Row("تصحيح الأمان", patch == null ? "غير معروف" : patch));
        dev.rows.add(new Row("مدة التشغيل منذ آخر إقلاع", formatUptime(SystemClock.elapsedRealtime())));
        boolean rooted = isRooted();
        dev.rows.add(new Row("صلاحيات Root", rooted ? "مفعّلة" : "غير مفعّلة"));
        r.sections.add(dev);

        if (patch != null) {
            try {
                Date patchDate = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(patch);
                long months = (System.currentTimeMillis() - patchDate.getTime()) / (30L * 24 * 60 * 60 * 1000);
                if (months <= 6) score += 10;
                else if (months <= 18) score += 6;
                else {
                    score += 2;
                    r.issues.add(new Issue("تصحيح الأمان قديم (" + patch + ")",
                            "حدّث النظام من الإعدادات > تحديث النظام لسد الثغرات الأمنية."));
                }
            } catch (Exception e) { score += 5; }
        } else score += 5;

        if (rooted) {
            r.issues.add(new Issue("الجهاز عليه صلاحيات Root",
                    "الروت يعرّض الجهاز لمخاطر أمنية؛ لو مش محتاجه، فكّ الروت من تطبيق إدارة الروت."));
        }

        // ---------- البطارية ----------
        Section bat = new Section("البطارية");
        Intent bi = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (bi != null) {
            int level = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scaleB = bi.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            int pct = (level >= 0 && scaleB > 0) ? Math.round(level * 100f / scaleB) : -1;
            int health = bi.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN);
            float temp = bi.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1000) / 10f;
            int voltage = bi.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1);
            int plugged = bi.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            int status = bi.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN);
            String tech = bi.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY);

            bat.rows.add(new Row("مستوى الشحن", pct >= 0 ? pct + "%" : "غير معروف"));
            bat.rows.add(new Row("حالة البطارية", healthText(health)));
            bat.rows.add(new Row("درجة الحرارة", temp > -100 ? String.format(Locale.US, "%.1f°م", temp) : "غير معروفة"));
            bat.rows.add(new Row("الجهد", voltage >= 0 ? voltage + " mV" : "غير معروف"));
            bat.rows.add(new Row("الحالة", statusText(status)));
            bat.rows.add(new Row("مصدر الطاقة", pluggedText(plugged)));
            if (tech != null) bat.rows.add(new Row("التقنية", tech));

            if (health == BatteryManager.BATTERY_HEALTH_GOOD) score += 10;
            else r.issues.add(new Issue("حالة البطارية: " + healthText(health),
                    "البطارية مش في أحسن حال؛ قلّل الشحن السريع والحرارة، ولو الانتفاخ أو النفاد السريع مستمر بدّلها في مركز صيانة."));

            if (temp > -100) {
                if (temp >= 15 && temp <= 45) score += 10;
                else if (temp > 45 && temp <= 55) {
                    score += 5;
                    r.issues.add(new Issue("درجة حرارة البطارية مرتفعة (" + String.format(Locale.US, "%.1f", temp) + "°م)",
                            "أوقف الألعاب والشحن مؤقتًا، وشيل الجراب، وسيب الجهاز يبرد بعيدًا عن الشمس."));
                } else if (temp > 55) {
                    r.issues.add(new Issue("درجة حرارة البطارية خطيرة (" + String.format(Locale.US, "%.1f", temp) + "°م)",
                            "أطفئ الجهاز فورًا وسيبه يبرد؛ الحرارة العالية بتدمّر البطارية."));
                }
            } else score += 5;

            if (pct >= 20) score += 5;
            else if (pct >= 0) r.issues.add(new Issue("مستوى البطارية منخفض (" + pct + "%)",
                    "اشحن الجهاز؛ التفريغ الكامل المتكرر بيقصّر عمر البطارية."));
        } else {
            bat.rows.add(new Row("الحالة", "تعذّر قراءة بيانات البطارية"));
        }
        r.sections.add(bat);

        // ---------- الذاكرة ----------
        Section ram = new Section("الذاكرة (RAM)");
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        long totalRam = mi.totalMem, availRam = mi.availMem;
        int availPct = totalRam > 0 ? Math.round(availRam * 100f / totalRam) : 0;
        ram.rows.add(new Row("الذاكرة الكلية", formatBytes(totalRam)));
        ram.rows.add(new Row("المتاح الآن", formatBytes(availRam) + " (" + availPct + "%)"));
        ram.rows.add(new Row("حالة الضغط", mi.lowMemory ? "النظام تحت ضغط ذاكرة" : "طبيعية"));
        r.sections.add(ram);

        if (availPct >= 30) score += 15;
        else if (availPct >= 15) score += 8;
        else r.issues.add(new Issue("الذاكرة المتاحة منخفضة جدًا (" + availPct + "%)",
                "أغلق التطبيقات اللي مش بتستخدمها من زر التطبيقات الأخيرة، أو أعد تشغيل الجهاز."));
        if (mi.lowMemory) r.issues.add(new Issue("النظام تحت ضغط ذاكرة حاليًا",
                "أعد تشغيل الجهاز لتفريغ الذاكرة، وقلّل التطبيقات اللي شغالة في الخلفية."));

        // ---------- التخزين ----------
        Section stor = new Section("التخزين");
        StatFs st = new StatFs(Environment.getDataDirectory().getPath());
        long totalSt = st.getBlockCountLong() * st.getBlockSizeLong();
        long freeSt = st.getAvailableBlocksLong() * st.getBlockSizeLong();
        int freePct = totalSt > 0 ? Math.round(freeSt * 100f / totalSt) : 0;
        stor.rows.add(new Row("المساحة الكلية", formatBytes(totalSt)));
        stor.rows.add(new Row("المتاح", formatBytes(freeSt) + " (" + freePct + "%)"));
        stor.rows.add(new Row("المستخدم", formatBytes(totalSt - freeSt)));
        r.sections.add(stor);

        if (freePct >= 25) score += 15;
        else if (freePct >= 10) {
            score += 8;
            r.issues.add(new Issue("مساحة التخزين بدأت تمتلئ (" + freePct + "% متاح)",
                    "احذف الملفات والتطبيقات غير المهمة وصور الوسائط القديمة أو انقلها للسحابة."));
        } else {
            r.issues.add(new Issue("مساحة التخزين شبه ممتلئة (" + freePct + "% متاح)",
                    "امتلاء التخزين بيبطّئ الجهاز وبيوقف التحديثات؛ احذف فورًا ملفات وتطبيقات كبيرة أو انقلها لكارت ذاكرة/سحابة."));
        }

        // ---------- المعالج والشاشة ----------
        Section cpu = new Section("المعالج والشاشة");
        cpu.rows.add(new Row("عدد أنوية المعالج", String.valueOf(Runtime.getRuntime().availableProcessors())));
        cpu.rows.add(new Row("معمارية المعالج", join(Build.SUPPORTED_ABIS)));
        try {
            DisplayMetrics dm = new DisplayMetrics();
            WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
            Display disp = wm.getDefaultDisplay();
            disp.getRealMetrics(dm);
            cpu.rows.add(new Row("دقة الشاشة", dm.widthPixels + "×" + dm.heightPixels));
            cpu.rows.add(new Row("كثافة البكسل", dm.densityDpi + " dpi"));
            cpu.rows.add(new Row("معدل التحديث", String.format(Locale.US, "%.0f هرتز", disp.getRefreshRate())));
        } catch (Exception e) {
            cpu.rows.add(new Row("الشاشة", "تعذّر قراءة بيانات الشاشة"));
        }
        r.sections.add(cpu);

        // ---------- الشبكة ----------
        Section net = new Section("الشبكة");
        ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network activeNet = cm.getActiveNetwork();
        NetworkCapabilities nc = activeNet != null ? cm.getNetworkCapabilities(activeNet) : null;
        boolean connected = nc != null;
        String type = "غير متصل";
        if (connected) {
            if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) type = "واي فاي";
            else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) type = "بيانات الهاتف";
            else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) type = "إيثرنت";
            else type = "متصل (نوع آخر)";
        }
        net.rows.add(new Row("حالة الاتصال", connected ? "متصل" : "غير متصل"));
        net.rows.add(new Row("نوع الاتصال", type));
        r.sections.add(net);

        if (connected) score += 10;
        else r.issues.add(new Issue("لا يوجد اتصال بالإنترنت حاليًا",
                "فعّل الواي فاي أو بيانات الهاتف وتأكد من التغطية؛ بعض التطبيقات مش هتشتغل بدون نت."));

        // ---------- المستشعرات ----------
        Section sen = new Section("المستشعرات");
        SensorManager sm = (SensorManager) ctx.getSystemService(Context.SENSOR_SERVICE);
        List<Sensor> all = sm.getSensorList(Sensor.TYPE_ALL);
        sen.rows.add(new Row("عدد المستشعرات", String.valueOf(all.size())));
        String[][] core = {
                {"التسارع", String.valueOf(sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null)},
                {"الجيروسكوب", String.valueOf(sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null)},
                {"التقارب", String.valueOf(sm.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null)},
                {"الإضاءة", String.valueOf(sm.getDefaultSensor(Sensor.TYPE_LIGHT) != null)},
                {"البوصلة (المغناطيسية)", String.valueOf(sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)},
        };
        for (String[] c : core) {
            boolean present = Boolean.parseBoolean(c[1]);
            sen.rows.add(new Row(c[0], present ? "موجود" : "غير موجود"));
            if (present) score += 4;
            else r.issues.add(new Issue("مستشعر " + c[0] + " غير متوفر",
                    "لو الموديل بيدعمه، جرّب إعادة التشغيل؛ ولو استمر الغياب يبقى غالبًا عطل هاردوير يحتاج مركز صيانة."));
        }
        r.sections.add(sen);

        // ---------- الكاميرا ----------
        Section cam = new Section("الكاميرا");
        int camCount = 0;
        try {
            CameraManager camMan = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            camCount = camMan.getCameraIdList().length;
        } catch (Exception ignored) {}
        cam.rows.add(new Row("عدد الكاميرات", camCount > 0 ? String.valueOf(camCount) : "تعذّر الفحص"));
        r.sections.add(cam);
        if (camCount > 0) score += 5;
        else r.issues.add(new Issue("تعذّر اكتشاف أي كاميرا",
                "أعد تشغيل الجهاز؛ ولو المشكلة مستمرة راجع مركز صيانة لفحص توصيلات الكاميرا."));

        // ---------- التطبيقات المثبتة ----------
        Section apps = new Section("التطبيقات المثبتة");
        PackageManager pm = ctx.getPackageManager();
        List<ApplicationInfo> installed;
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                installed = pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0));
            } else {
                installed = pm.getInstalledApplications(0);
            }
        } catch (Exception e) {
            installed = new ArrayList<>();
        }
        int userApps = 0, disabled = 0;
        long totalAppsSize = 0;
        List<long[]> sizes = new ArrayList<>(); // parallel to appInfos
        List<ApplicationInfo> sizable = new ArrayList<>();
        Map<String, Integer> permCounts = new HashMap<>();
        for (ApplicationInfo ai : installed) {
            boolean isSystem = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if (!isSystem) userApps++;
            if (!ai.enabled) disabled++;
            long sz = apkSize(ai);
            if (sz > 0) {
                totalAppsSize += sz;
                sizes.add(new long[]{sz});
                sizable.add(ai);
            }
            if (!isSystem && ai.enabled) {
                try {
                    PackageInfo pi;
                    if (Build.VERSION.SDK_INT >= 33) {
                        pi = pm.getPackageInfo(ai.packageName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS));
                    } else {
                        pi = pm.getPackageInfo(ai.packageName, PackageManager.GET_PERMISSIONS);
                    }
                    if (pi.requestedPermissions != null) {
                        permCounts.put(ai.packageName, pi.requestedPermissions.length);
                    }
                } catch (Exception ignored) {}
            }
        }
        apps.rows.add(new Row("إجمالي التطبيقات", String.valueOf(installed.size())));
        apps.rows.add(new Row("تطبيقات المستخدم", String.valueOf(userApps)));
        apps.rows.add(new Row("تطبيقات النظام", String.valueOf(installed.size() - userApps)));
        if (disabled > 0) apps.rows.add(new Row("تطبيقات معطّلة", String.valueOf(disabled)));
        apps.rows.add(new Row("الحجم التقريبي لكل التطبيقات", formatBytes(totalAppsSize)));

        // أكبر التطبيقات حجمًا
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < sizable.size(); i++) order.add(i);
        Collections.sort(order, (a, b) -> Long.compare(sizes.get(b)[0], sizes.get(a)[0]));
        int shown = 0;
        StringBuilder topSizes = new StringBuilder();
        for (int idx : order) {
            if (shown >= 5) break;
            ApplicationInfo ai = sizable.get(idx);
            String label;
            try { label = pm.getApplicationLabel(ai).toString(); } catch (Exception e) { label = ai.packageName; }
            if (topSizes.length() > 0) topSizes.append("، ");
            topSizes.append(label).append(" (").append(formatBytes(sizes.get(idx)[0])).append(")");
            shown++;
        }
        if (topSizes.length() > 0) apps.rows.add(new Row("أكبر التطبيقات حجمًا", topSizes.toString()));

        // أصحاب أكثر الصلاحيات
        List<Map.Entry<String, Integer>> permList = new ArrayList<>(permCounts.entrySet());
        Collections.sort(permList, (a, b) -> Integer.compare(b.getValue(), a.getValue()));
        StringBuilder topPerms = new StringBuilder();
        shown = 0;
        for (Map.Entry<String, Integer> e : permList) {
            if (shown >= 3 || e.getValue() < 10) break;
            String label;
            try { label = pm.getApplicationInfo(e.getKey(), 0) != null ? pm.getApplicationLabel(pm.getApplicationInfo(e.getKey(), 0)).toString() : e.getKey(); }
            catch (Exception ex) { label = e.getKey(); }
            if (topPerms.length() > 0) topPerms.append("، ");
            topPerms.append(label).append(" (").append(e.getValue()).append(" صلاحية)");
            shown++;
        }
        if (topPerms.length() > 0) apps.rows.add(new Row("تطبيقات تطلب صلاحيات كثيرة", topPerms.toString()));
        if (shown > 0) {
            r.issues.add(new Issue("فيه تطبيقات بتطلب صلاحيات كثيرة",
                    "راجع صلاحياتها من الإعدادات > التطبيقات > الأذونات، واقفل أي صلاحية مش ضرورية (الموقع، المايك، الكاميرا)."));
        }

        // استهلاك التطبيقات (يحتاج إذن إحصائيات الاستخدام)
        r.hasUsageAccess = hasUsageAccess(ctx);
        if (r.hasUsageAccess) {
            try {
                UsageStatsManager usm = (UsageStatsManager) ctx.getSystemService(Context.USAGE_STATS_SERVICE);
                long now = System.currentTimeMillis();
                List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 24L * 60 * 60 * 1000, now);
                if (stats != null && !stats.isEmpty()) {
                    Collections.sort(stats, (a, b) -> Long.compare(b.getTotalTimeInForeground(), a.getTotalTimeInForeground()));
                    StringBuilder topUse = new StringBuilder();
                    int c = 0;
                    for (UsageStats u : stats) {
                        if (c >= 3 || u.getTotalTimeInForeground() < 60000) break;
                        String label;
                        try { label = pm.getApplicationLabel(pm.getApplicationInfo(u.getPackageName(), 0)).toString(); }
                        catch (Exception ex) { label = u.getPackageName(); }
                        if (topUse.length() > 0) topUse.append("، ");
                        topUse.append(label).append(" (").append(u.getTotalTimeInForeground() / 60000).append(" د)");
                        c++;
                    }
                    if (topUse.length() > 0) apps.rows.add(new Row("الأكثر استخدامًا آخر ٢٤ ساعة", topUse.toString()));
                }
            } catch (Exception ignored) {}
        } else {
            apps.rows.add(new Row("استهلاك التطبيقات للبطارية", "يحتاج إذن «إحصائيات الاستخدام» من الإعدادات — اضغط الزر أسفل التقرير لتفعيله"));
        }
        r.sections.add(apps);

        // ---------- النتيجة ----------
        r.score = Math.min(score, 100);
        if (r.score >= 85) r.grade = "ممتاز";
        else if (r.score >= 70) r.grade = "جيد";
        else if (r.score >= 50) r.grade = "متوسط";
        else if (r.score >= 35) r.grade = "ضعيف";
        else r.grade = "حرج";
        return r;
    }

    public static boolean hasUsageAccess(Context ctx) {
        try {
            AppOpsManager appOps = (AppOpsManager) ctx.getSystemService(Context.APP_OPS_SERVICE);
            int mode;
            if (Build.VERSION.SDK_INT >= 29) {
                mode = appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.getPackageName());
            } else {
                mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.getPackageName());
            }
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    private static long apkSize(ApplicationInfo ai) {
        long s = 0;
        try {
            if (ai.sourceDir != null) s += new File(ai.sourceDir).length();
            if (ai.splitSourceDirs != null) for (String p : ai.splitSourceDirs) s += new File(p).length();
        } catch (Exception ignored) {}
        return s;
    }

    public static String toText(Report r) {
        StringBuilder sb = new StringBuilder();
        sb.append("REPAIR X — الطبيب الإلكتروني للأجهزة (DrMUOSTAFA)\n");
        sb.append("تقرير فحص الجهاز\n");
        sb.append("النتيجة: ").append(r.score).append("/100 — ").append(r.grade).append("\n\n");
        if (r.issues.isEmpty()) {
            sb.append("✅ لا توجد مشاكل، الجهاز في حالة ممتازة.\n\n");
        } else {
            sb.append("⚠ المشاكل والحلول:\n");
            for (Issue i : r.issues) {
                sb.append("• ").append(i.problem).append("\n  الحل: ").append(i.solution).append("\n");
            }
            sb.append("\n");
        }
        for (Section s : r.sections) {
            sb.append("◆ ").append(s.title).append(":\n");
            for (Row row : s.rows) sb.append("   ").append(row.label).append(": ").append(row.value).append("\n");
            sb.append("\n");
        }
        return sb.toString();
    }

    private static String healthText(int h) {
        switch (h) {
            case BatteryManager.BATTERY_HEALTH_GOOD: return "جيدة";
            case BatteryManager.BATTERY_HEALTH_OVERHEAT: return "سخونة زائدة";
            case BatteryManager.BATTERY_HEALTH_DEAD: return "تالفة";
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE: return "جهد زائد";
            case BatteryManager.BATTERY_HEALTH_COLD: return "باردة جدًا";
            default: return "غير معروفة";
        }
    }

    private static String statusText(int s) {
        switch (s) {
            case BatteryManager.BATTERY_STATUS_CHARGING: return "يشحن";
            case BatteryManager.BATTERY_STATUS_DISCHARGING: return "يفرغ";
            case BatteryManager.BATTERY_STATUS_FULL: return "مشحونة بالكامل";
            case BatteryManager.BATTERY_STATUS_NOT_CHARGING: return "لا يشحن";
            default: return "غير معروفة";
        }
    }

    private static String pluggedText(int p) {
        if ((p & BatteryManager.BATTERY_PLUGGED_AC) != 0) return "شاحن حائط";
        if ((p & BatteryManager.BATTERY_PLUGGED_USB) != 0) return "USB";
        if ((p & BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0) return "شحن لاسلكي";
        return "غير موصول بشاحن";
    }

    private static boolean isRooted() {
        if (Build.TAGS != null && Build.TAGS.contains("test-keys")) return true;
        String[] paths = {"/system/app/Superuser.apk", "/sbin/su", "/system/bin/su",
                "/system/xbin/su", "/data/local/xbin/su", "/data/local/bin/su",
                "/system/sd/xbin/su", "/system/bin/failsafe/su", "/data/local/su", "/su/bin/su"};
        for (String p : paths) if (new File(p).exists()) return true;
        return false;
    }

    private static String formatBytes(long b) {
        if (b >= 1L << 30) return String.format(Locale.US, "%.1f جيجا", b / (double) (1L << 30));
        if (b >= 1L << 20) return String.format(Locale.US, "%.1f ميجا", b / (double) (1L << 20));
        return b + " بايت";
    }

    private static String formatUptime(long ms) {
        long mins = ms / 60000;
        long days = mins / (60 * 24);
        long hours = (mins / 60) % 24;
        long m = mins % 60;
        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append(" يوم ");
        if (hours > 0) sb.append(hours).append(" ساعة ");
        sb.append(m).append(" دقيقة");
        return sb.toString().trim();
    }

    private static String join(String[] arr) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length; i++) { if (i > 0) sb.append(", "); sb.append(arr[i]); }
        return sb.toString();
    }
}
