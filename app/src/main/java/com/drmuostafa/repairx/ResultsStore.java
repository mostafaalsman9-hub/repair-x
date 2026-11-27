package com.drmuostafa.repairx;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public class ResultsStore {
    public static final int UNTESTED = 0, PASS = 1, FAIL = 2, SKIP = 3;

    public static class T {
        public final String name;
        public int status = UNTESTED;
        public String detail = "";
        T(String name) { this.name = name; }
    }

    public static class Group {
        public final String title;
        public final List<String> keys = new ArrayList<>();
        Group(String title) { this.title = title; }
    }

    public static final LinkedHashMap<String, T> tests = new LinkedHashMap<>();
    public static final List<Group> groups = new ArrayList<>();

    private static void g(String title, String... entries) {
        Group gr = new Group(title);
        for (String e : entries) {
            int i = e.indexOf('|');
            String key = e.substring(0, i);
            String name = e.substring(i + 1);
            tests.put(key, new T(name));
            gr.keys.add(key);
        }
        groups.add(gr);
    }

    static {
        g("الشاشة والعرض",
                "screen_colors|ألوان الشاشة والبكسلات الميتة",
                "screen_burnin|احتراق الشاشة (Burn-in)",
                "touch_grid|شبكة اللمس",
                "multitouch|اللمس المتعدد",
                "ghost_touch|اللمس الوهمي (Ghost touch)",
                "display_info|معدل التحديث والسطوع وHDR",
                "stylus|القلم (Stylus)");

        g("الصوت",
                "speaker|السماعة الخارجية (Loudspeaker)",
                "earpiece|سماعة الأذن (Earpiece)",
                "headset|الجاك / السماعة السلكية",
                "mic|المايكروفون",
                "mic_loop|تسجيل وإعادة تشغيل الصوت");

        g("الاهتزاز",
                "vibration|الاهتزاز الأساسي",
                "haptics|قوة الاهتزاز (Haptic strengths)");

        g("الكاميرا والفلاش",
                "flash|الفلاش",
                "camera_rear|الكاميرا الخلفية (صورة + فوكس + زوم)",
                "camera_front|الكاميرا الأمامية",
                "video_rec|تسجيل فيديو");

        g("المستشعرات",
                "sensors_live|المستشعرات الحية (تسارع/جايرو/إضاءة)",
                "proximity|مستشعر التقارب (الأذن)",
                "compass|البوصلة (المغناطيسية)",
                "gyro_calib|معايرة الجيروسكوب",
                "barometer|مقياس الضغط الجوي",
                "step_counter|عداد الخطوات");

        g("الاتصال والشبكات",
                "wifi|الواي فاي (إشارة وسرعة)",
                "mobile_data|بيانات الهاتف",
                "sim|شريحة SIM والشبكة",
                "bluetooth|البلوتوث (فحص أجهزة)",
                "nfc|NFC",
                "gps|GPS (تثبيت وأقمار)",
                "usb|منفذ USB");

        g("الأزرار والحماية",
                "buttons|أزرار الصوت",
                "power_button|زر الطاقة",
                "biometric|البصمة / الوجه");

        g("الأداء والبطارية والحرارة",
                "cpu|اختبار المعالج (CPU)",
                "ram|اختبار الذاكرة (RAM)",
                "storage_speed|سرعة التخزين (قراءة/كتابة)",
                "battery_charge|الشحن وسرعة الشحن",
                "battery_drain|استهلاك البطارية",
                "thermal|الحرارة (Thermal)");
    }

    public static int total() { return tests.size(); }

    public static int count(int status) {
        int n = 0;
        for (T t : tests.values()) if (t.status == status) n++;
        return n;
    }

    public static int done() { return total() - count(UNTESTED); }

    public static synchronized void set(String key, int status, String detail) {
        T t = tests.get(key);
        if (t != null) { t.status = status; t.detail = detail == null ? "" : detail; }
    }

    public static T get(String key) { return tests.get(key); }

    public static String statusText(int s) {
        switch (s) {
            case PASS: return "✅ ناجح";
            case FAIL: return "❌ فشل";
            case SKIP: return "⏭ تم تخطيه";
            default: return "⚪ لم يُختبر";
        }
    }

    public static int statusColor(int s) {
        switch (s) {
            case PASS: return 0xFF00E676;
            case FAIL: return 0xFFFF5252;
            case SKIP: return 0xFFFFD740;
            default: return 0xFF78909C;
        }
    }
}
