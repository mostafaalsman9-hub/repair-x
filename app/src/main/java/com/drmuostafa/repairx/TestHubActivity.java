package com.drmuostafa.repairx;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.drmuostafa.repairx.tests.*;

import java.util.ArrayList;
import java.util.List;

public class TestHubActivity extends Activity {

    private LinearLayout list;
    private TextView progress;
    private final List<Item> items = new ArrayList<>();

    static class Item {
        final String group, label, hint;
        final Class<?> target;
        final String[] keys;
        Item(String group, String label, String hint, Class<?> target, String... keys) {
            this.group = group; this.label = label; this.hint = hint; this.target = target; this.keys = keys;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.bg(this);
        buildItems();

        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 18);
        root.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 32));
        sv.addView(root);

        TextView t = new TextView(this);
        t.setText("🧪 اختبارات الهاردوير الشاملة");
        t.setTextSize(21f);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setTextColor(Ui.CYAN);
        root.addView(t);

        root.addView(Ui.line(this, "كل اختبار بيتسجل ناجح أو فشل في التقرير النهائي. الاختبارات اللي محتاجة حركة منك مكتوب جنبها.", Ui.DIM, false));

        progress = Ui.line(this, "", Ui.GREEN, true);
        root.addView(progress);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);

        LinearLayout rootCard = Ui.card(this);
        rootCard.addView(Ui.cardTitle(this, "🔒 اختبارات مستحيلة بدون Root"));
        rootCard.addView(Ui.line(this, "دي حاجات نظام أندرويد بيمنع أي تطبيق عادي من قراءتها أو التحكم فيها، فالتطبيق بيقولها بصراحة بدل ما يدّعي إنه بيفحصها:", Ui.DIM, false));
        String[] blocked = {
                "عدد دورات الشحن الحقيقية وصحة البطارية التقديرية (mAh المصنع) — محتاجة صلاحيات نظام",
                "قراءة سجلات الأعطال الداخلية للشاشة/اللمس (touch IC logs)",
                "فحص حالة ذاكرة التخزين الداخلية UFS/eMMC (SMART / bad blocks)",
                "تشغيل/إيقاف البلوتوث أو NFC برمجيًا بدون تدخّل منك (أندرويد 13+)",
                "قياس استهلاك كل مكوّن لوحده (energy profiler) وقراءة عدادات الطاقة الداخلية",
                "معايرة مستشعرات الكاميرا/الجيروسكوب منخفضة المستوى (sensor calibration)",
                "اختبار قوة إرسال الواي فاي/البلوتوث (TX power) وحرارة المعالج التفصيلية لكل نواة",
        };
        for (String b : blocked) rootCard.addView(Ui.line(this, "• " + b, Ui.DIM, false));
        root.addView(rootCard);

        setContentView(sv);
    }

    private void buildItems() {
        String g1 = "الشاشة والعرض";
        items.add(new Item(g1, "🖥 الشاشة والبكسلات الميتة", "ألوان كاملة لفحص أي بكسلات ميتة أو تشويه",
                ScreenTestActivity.class, "screen_colors"));
        items.add(new Item(g1, "✨ احتراق الشاشة + السطوع/التحديث/HDR + القلم", "مواصفات العرض + فحص الصورة المحترقة + القلم",
                DisplayTestActivity.class, "screen_burnin", "display_info", "stylus"));
        items.add(new Item(g1, "👆 اللمس: الشبكة + المتعدد + الوهمي", "شبكة 10×10 + أصابع متعددة + كشف اللمس الوهمي",
                TouchTestActivity.class, "touch_grid", "multitouch", "ghost_touch"));

        String g2 = "الصوت";
        items.add(new Item(g2, "🔊 السماعة الخارجية وسماعة الأذن والجاك", "كل مخرج صوت لوحده + كشف السماعة السلكية",
                SoundTestActivity.class, "speaker", "earpiece", "headset"));
        items.add(new Item(g2, "🎙 المايكروفون + إعادة تشغيل التسجيل", "تسجيل 5 ثواني وقياس الشدة وسماع الصوت تاني",
                MicTestActivity.class, "mic", "mic_loop"));

        String g3 = "الاهتزاز";
        items.add(new Item(g3, "📳 الاهتزاز وقوته", "نبضات بثلاث قويات مختلفة لو الجهاز بيدعمها",
                VibrationTestActivity.class, "vibration", "haptics"));

        String g4 = "الكاميرا والفلاش";
        items.add(new Item(g4, "🔦 الفلاش", "تشغيل وإطفاء فلاش الكاميرا الخلفية",
                FlashTestActivity.class, "flash"));
        items.add(new Item(g4, "📷 الكاميرات (صورة + فوكس + زوم)", "صورة حقيقية من الخلفية 1x و2x والأمامية",
                CameraTestActivity.class, "camera_rear", "camera_front"));
        items.add(new Item(g4, "🎬 تسجيل فيديو", "تسجيل 5 ثواني والتأكد إن الملف سليم",
                VideoTestActivity.class, "video_rec"));

        String g5 = "المستشعرات";
        items.add(new Item(g5, "🧭 المستشعرات: تسارع/جايرو/إضاءة/تقارب/بوصلة/ضغط/خطوات", "كل مستشعر بيتقاس حي وقدامك",
                SensorTestActivity.class, "sensors_live", "proximity", "compass", "gyro_calib", "barometer", "step_counter"));

        String g6 = "الاتصال والشبكات";
        items.add(new Item(g6, "📶 واي فاي + بيانات + SIM + بلوتوث + USB", "إشارة وسرعة النت وفحص أجهزة بلوتوث حقيقي",
                WirelessTestActivity.class, "wifi", "mobile_data", "sim", "bluetooth", "usb"));
        items.add(new Item(g6, "🛰 GPS + NFC", "تثبيت أقمار GPS فعلي وقراءة كارت NFC",
                GpsNfcTestActivity.class, "gps", "nfc"));

        String g7 = "الأزرار والحماية";
        items.add(new Item(g7, "🔘 أزرار الصوت والطاقة", "رفع/خفض الصوت + زر الطاقة",
                ButtonsTestActivity.class, "buttons", "power_button"));
        items.add(new Item(g7, "👆 البصمة / الوجه", "التحقق من المستشعر الحيوي",
                BiometricTestActivity.class, "biometric"));

        String g8 = "الأداء والبطارية والحرارة";
        items.add(new Item(g8, "⚡ المعالج + الذاكرة + سرعة التخزين", "بنشمارك حقيقي وقراءة/كتابة فعلية",
                PerformanceTestActivity.class, "cpu", "ram", "storage_speed"));
        items.add(new Item(g8, "🔋 الشحن والاستهلاك والحرارة", "تيار الشحن وسرعته + استهلاك 30 ثانية + حرارة",
                BatteryTestActivity.class, "battery_charge", "battery_drain", "thermal"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        list.removeAllViews();
        progress.setText("تم اختبار " + ResultsStore.done() + " من " + ResultsStore.total()
                + "  •  ✅ " + ResultsStore.count(ResultsStore.PASS)
                + "   ❌ " + ResultsStore.count(ResultsStore.FAIL)
                + "   ⏭ " + ResultsStore.count(ResultsStore.SKIP));

        String current = null;
        for (Item it : items) {
            if (!it.group.equals(current)) {
                current = it.group;
                list.addView(Ui.header(this, "◆ " + current));
            }
            LinearLayout card = Ui.card(this);
            card.addView(Ui.cardTitle(this, it.label));
            card.addView(Ui.line(this, it.hint, Ui.DIM, false));
            for (String k : it.keys) {
                ResultsStore.T tt = ResultsStore.get(k);
                if (tt == null) continue;
                card.addView(Ui.line(this, tt.name + ": " + ResultsStore.statusText(tt.status)
                        + (tt.detail.isEmpty() ? "" : " — " + tt.detail), ResultsStore.statusColor(tt.status), false));
            }
            card.setOnClickListener(v -> startActivity(new Intent(this, it.target)));
            list.addView(card);
        }
    }
}
