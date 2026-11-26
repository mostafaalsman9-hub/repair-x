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

    private static class Row {
        String label; Class<?> target; String[] keys;
        Row(String l, Class<?> t, String... k) { label = l; target = t; keys = k; }
    }

    private final List<Row> rows = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.bg(this);

        rows.add(new Row("🖥 الشاشة (ألوان + بكسلات ميتة)", ScreenTestActivity.class, "screen_colors"));
        rows.add(new Row("👆 اللمس (شبكة + لمس متعدد)", TouchTestActivity.class, "touch_grid", "multitouch"));
        rows.add(new Row("🔊 السماعات", SoundTestActivity.class, "speaker"));
        rows.add(new Row("🎙 المايكروفون", MicTestActivity.class, "mic"));
        rows.add(new Row("📳 الاهتزاز", VibrationTestActivity.class, "vibration"));
        rows.add(new Row("🔦 الفلاش", FlashTestActivity.class, "flashlight"));
        rows.add(new Row("📷 الكاميرات", CameraTestActivity.class, "camera"));
        rows.add(new Row("🔘 الأزرار", ButtonsTestActivity.class, "buttons"));
        rows.add(new Row("🧭 المستشعرات الحية", SensorTestActivity.class, "sensors_live"));
        rows.add(new Row("📶 الشبكات (بلوتوث/واي فاي/GPS/شحن)", WirelessTestActivity.class, "bluetooth", "wifi", "gps", "charging"));
        rows.add(new Row("👆 البصمة والحماية الحيوية", BiometricTestActivity.class, "biometric"));

        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 20);
        root.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 32));
        sv.addView(root);

        root.addView(Ui.cardTitle(this, "🧪 اختبارات الهاردوير التفاعلية"));
        root.addView(Ui.line(this, "كل اختبار بيطلب حركة بسيطة وبيُسجَّل ناجح أو فشل في التقرير.", Ui.DIM, false));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        list.removeAllViews();
        for (Row r : rows) {
            LinearLayout card = Ui.card(this);
            card.addView(Ui.cardTitle(this, r.label));
            for (String k : r.keys) {
                ResultsStore.T t = ResultsStore.tests.get(k);
                card.addView(Ui.line(this, t.name + ": " + ResultsStore.statusText(t.status)
                        + (t.detail.isEmpty() ? "" : " — " + t.detail), ResultsStore.statusColor(t.status), false));
            }
            card.setOnClickListener(v -> startActivity(new Intent(this, r.target)));
            list.addView(card);
        }
    }
}
