package com.drmuostafa.repairx;

import java.util.LinkedHashMap;

public class ResultsStore {
    public static final int UNTESTED = 0, PASS = 1, FAIL = 2, SKIP = 3;

    public static class T {
        public final String name;
        public int status = UNTESTED;
        public String detail = "";
        T(String name) { this.name = name; }
    }

    public static final LinkedHashMap<String, T> tests = new LinkedHashMap<>();
    static {
        tests.put("screen_colors", new T("ألوان الشاشة والبكسلات"));
        tests.put("touch_grid", new T("شبكة اللمس"));
        tests.put("multitouch", new T("اللمس المتعدد"));
        tests.put("speaker", new T("السماعات"));
        tests.put("mic", new T("المايكروفون"));
        tests.put("vibration", new T("الاهتزاز"));
        tests.put("flashlight", new T("الفلاش"));
        tests.put("camera", new T("الكاميرات"));
        tests.put("buttons", new T("الأزرار"));
        tests.put("sensors_live", new T("المستشعرات الحية"));
        tests.put("bluetooth", new T("البلوتوث"));
        tests.put("wifi", new T("الواي فاي"));
        tests.put("gps", new T("GPS"));
        tests.put("charging", new T("منفذ الشحن"));
        tests.put("biometric", new T("البصمة والحماية الحيوية"));
    }

    public static synchronized void set(String key, int status, String detail) {
        T t = tests.get(key);
        if (t != null) { t.status = status; t.detail = detail == null ? "" : detail; }
    }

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
