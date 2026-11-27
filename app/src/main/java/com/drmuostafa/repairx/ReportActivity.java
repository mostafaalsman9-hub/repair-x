package com.drmuostafa.repairx;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.drmuostafa.repairx.views.GaugeView;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.FullScreenContentCallback;

public class ReportActivity extends Activity {

    public static Diagnostics.Report pendingReport;

    private LinearLayout root;
    private TextView adErrorView;
    private Diagnostics.Report r;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.bg(this);
        r = pendingReport;
        if (r == null) { finish(); return; }
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (r != null && root != null) build();
    }

    private void build() {
        ScrollView sv = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 18);
        root.setPadding(p, Ui.dp(this, 24), p, Ui.dp(this, 32));
        sv.addView(root);

        TextView title = new TextView(this);
        title.setText("تقرير REPAIR X");
        title.setTextSize(22f);
        title.setTextColor(Ui.CYAN);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView ver = new TextView(this);
        ver.setText("DrMUOSTAFA • v2.1");
        ver.setTextSize(12f);
        ver.setTextColor(Ui.DIM);
        ver.setGravity(Gravity.CENTER);
        root.addView(ver);

        int color = r.score >= 70 ? Ui.GREEN : r.score >= 50 ? Ui.AMBER : Ui.RED;
        GaugeView gauge = new GaugeView(this);
        int gs = Ui.dp(this, 220);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(gs, gs);
        glp.topMargin = Ui.dp(this, 8);
        root.addView(gauge, glp);
        gauge.setScore(r.score, r.grade, color);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button rescan = Ui.ghostButton(this, "إعادة الفحص");
        Button hwBtn = Ui.ghostButton(this, "اختبارات الهاردوير");
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        rescan.setLayoutParams(new LinearLayout.LayoutParams(hlp));
        hwBtn.setLayoutParams(new LinearLayout.LayoutParams(hlp));
        rescan.setOnClickListener(v -> { startActivity(new Intent(this, ScanActivity.class)); finish(); });
        hwBtn.setOnClickListener(v -> startActivity(new Intent(this, TestHubActivity.class)));
        row.addView(rescan);
        row.addView(hwBtn);
        root.addView(row);

        // ملخص الهاردوير
        LinearLayout sum = Ui.card(this);
        sum.addView(Ui.cardTitle(this, "🧪 ملخص اختبارات الهاردوير"));
        int total = ResultsStore.total();
        int pass = ResultsStore.count(ResultsStore.PASS);
        int fail = ResultsStore.count(ResultsStore.FAIL);
        int skip = ResultsStore.count(ResultsStore.SKIP);
        int untested = ResultsStore.count(ResultsStore.UNTESTED);
        sum.addView(Ui.line(this, "✅ ناجح: " + pass + "   ❌ فشل: " + fail + "   ⏭ متخطى: " + skip
                + "   ⚪ لم يُختبر: " + untested + "   (من " + total + ")", Ui.TEXT, true));
        sum.addView(Ui.line(this, "الاختبارات المتخطية غالبًا معناها إن مفيش عتاد للاختبار (زي NFC أو قلم) أو الجهاز ما بيدعمش القراءة من غير روت — مش معناها عطل.", Ui.DIM, false));
        root.addView(sum);

        // المشاكل والحلول
        LinearLayout issuesCard = Ui.card(this);
        issuesCard.addView(Ui.cardTitle(this, "⚠ المشاكل والحلول"));
        if (r.issues.isEmpty()) {
            issuesCard.addView(Ui.line(this, "✅ لا توجد مشاكل، الجهاز في حالة ممتازة", Ui.GREEN, true));
        } else {
            for (Diagnostics.Issue i : r.issues) {
                issuesCard.addView(Ui.line(this, "• " + i.problem, 0xFFFFB4A2, true));
                issuesCard.addView(Ui.line(this, "الحل: " + i.solution, 0xFFA5D6A7, false));
            }
        }
        root.addView(issuesCard);

        // نتائج الهاردوير مجمّعة
        for (ResultsStore.Group g : ResultsStore.groups) {
            LinearLayout c = Ui.card(this);
            c.addView(Ui.cardTitle(this, "◆ " + g.title));
            for (String key : g.keys) {
                ResultsStore.T t = ResultsStore.get(key);
                if (t == null) continue;
                c.addView(Ui.line(this, t.name + " — " + ResultsStore.statusText(t.status)
                        + (t.detail.isEmpty() ? "" : " (" + t.detail + ")"),
                        ResultsStore.statusColor(t.status), false));
            }
            root.addView(c);
        }

        // الأقسام
        for (Diagnostics.Section s : r.sections) {
            LinearLayout c = Ui.card(this);
            c.addView(Ui.cardTitle(this, "◆ " + s.title));
            for (Diagnostics.Row rw : s.rows) {
                c.addView(Ui.line(this, rw.label + ": " + rw.value, Ui.TEXT, false));
            }
            root.addView(c);
        }

        Button adButton = Ui.ghostButton(this, "🎁 شاهد إعلانًا قصيرًا لدعم DrMUOSTAFA");
        adButton.setOnClickListener(v -> {
            if (MainActivity.rewardedAd != null) {
                MainActivity.rewardedAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        MainActivity.rewardedAd = null;
                        MainActivity.loadRewarded(ReportActivity.this, adErrorView);
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(AdError adError) {
                        MainActivity.rewardedAd = null;
                        adErrorView.setText("فشل عرض الإعلان: " + adError.getMessage());
                        adErrorView.setVisibility(View.VISIBLE);
                        MainActivity.loadRewarded(ReportActivity.this, adErrorView);
                    }
                });
                MainActivity.rewardedAd.show(this, rewardItem ->
                        Toast.makeText(this, "شكرًا لدعمك DrMUOSTAFA ❤", Toast.LENGTH_LONG).show());
            } else {
                adErrorView.setText("الإعلان غير جاهز بعد، جاري إعادة المحاولة...");
                adErrorView.setVisibility(View.VISIBLE);
                MainActivity.loadRewarded(this, adErrorView);
            }
        });
        root.addView(adButton);

        adErrorView = new TextView(this);
        adErrorView.setTextSize(13f);
        adErrorView.setTextColor(Ui.RED);
        adErrorView.setGravity(Gravity.CENTER);
        adErrorView.setVisibility(View.GONE);
        root.addView(adErrorView);

        Button share = Ui.neonButton(this, "📤 مشاركة التقرير الكامل");
        share.setOnClickListener(v -> {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, fullText());
            startActivity(Intent.createChooser(send, "مشاركة التقرير"));
        });
        root.addView(share);

        setContentView(sv);
    }

    private String fullText() {
        StringBuilder sb = new StringBuilder(Diagnostics.toText(r));
        sb.append("◆ اختبارات الهاردوير:\n");
        for (ResultsStore.Group g : ResultsStore.groups) {
            sb.append("  [").append(g.title).append("]\n");
            for (String key : g.keys) {
                ResultsStore.T t = ResultsStore.get(key);
                if (t == null) continue;
                sb.append("   ").append(t.name).append(": ").append(ResultsStore.statusText(t.status));
                if (!t.detail.isEmpty()) sb.append(" (").append(t.detail).append(")");
                sb.append("\n");
            }
        }
        sb.append("\nملاحظة: الاختبارات المتخطية (⏭) معناها إن العتاد غير موجود أو القراءة ممنوعة بدون روت، مش عطل.\n");
        return sb.toString();
    }
}
