package com.drmuostafa.repairx;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private LinearLayout results;
    private TextView statusView, adErrorView;
    private Button scanButton, adButton, shareButton;
    private ProgressBar progress;
    private RewardedAd rewardedAd;
    private String lastReportText = "";
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        results = findViewById(R.id.results);
        statusView = findViewById(R.id.status);
        adErrorView = findViewById(R.id.adError);
        scanButton = findViewById(R.id.scanButton);
        adButton = findViewById(R.id.adButton);
        shareButton = findViewById(R.id.shareButton);
        progress = findViewById(R.id.progress);

        scanButton.setOnClickListener(v -> startScan());

        adButton.setOnClickListener(v -> {
            if (rewardedAd != null) {
                rewardedAd.show(this, rewardItem ->
                        Toast.makeText(this, "شكرًا لدعمك DrMUOSTAFA ❤", Toast.LENGTH_LONG).show());
            } else {
                adErrorView.setText("الإعلان غير جاهز بعد، جاري إعادة المحاولة...");
                adErrorView.setVisibility(View.VISIBLE);
                loadRewarded();
            }
        });

        shareButton.setOnClickListener(v -> {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, lastReportText);
            startActivity(Intent.createChooser(send, "مشاركة التقرير"));
        });

        new Thread(() -> MobileAds.initialize(this, status -> {})).start();
        loadRewarded();
    }

    private void loadRewarded() {
        RewardedAd.load(this, BuildConfig.AD_UNIT_ID, new AdRequest.Builder().build(),
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(RewardedAd ad) {
                        rewardedAd = ad;
                        adErrorView.setVisibility(View.GONE);
                        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                            @Override
                            public void onAdDismissedFullScreenContent() {
                                rewardedAd = null;
                                loadRewarded();
                            }

                            @Override
                            public void onAdFailedToShowFullScreenContent(AdError adError) {
                                rewardedAd = null;
                                adErrorView.setText("فشل عرض الإعلان: " + adError.getMessage());
                                adErrorView.setVisibility(View.VISIBLE);
                                loadRewarded();
                            }
                        });
                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError loadAdError) {
                        rewardedAd = null;
                        adErrorView.setText("تعذّر تحميل الإعلان: " + loadAdError.getMessage());
                        adErrorView.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void startScan() {
        scanButton.setEnabled(false);
        progress.setVisibility(View.VISIBLE);
        statusView.setText("جاري فحص الجهاز بالكامل...");
        statusView.setVisibility(View.VISIBLE);
        results.removeAllViews();
        adButton.setVisibility(View.GONE);
        shareButton.setVisibility(View.GONE);

        executor.execute(() -> {
            Diagnostics.Report report = Diagnostics.run(this);
            runOnUiThread(() -> renderReport(report));
        });
    }

    private void renderReport(Diagnostics.Report r) {
        progress.setVisibility(View.GONE);
        statusView.setVisibility(View.GONE);
        scanButton.setEnabled(true);
        scanButton.setText("إعادة الفحص");

        TextView score = new TextView(this);
        score.setText(r.score + "/100 — " + r.grade);
        score.setTextSize(30f);
        score.setTypeface(Typeface.DEFAULT_BOLD);
        score.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        int color = r.score >= 70 ? Color.parseColor("#00C853")
                : r.score >= 50 ? Color.parseColor("#FFC107")
                : Color.parseColor("#EF5350");
        score.setTextColor(color);
        results.addView(score);

        TextView scoreLabel = new TextView(this);
        scoreLabel.setText("تقييم حالة الجهاز");
        scoreLabel.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        scoreLabel.setTextColor(Color.parseColor("#B0BEC5"));
        results.addView(scoreLabel);

        if (!r.issues.isEmpty()) {
            addHeader("⚠ المشاكل والحلول");
            for (Diagnostics.Issue i : r.issues) {
                addLine("• " + i.problem, "#FFCCBC", true);
                addLine("الحل: " + i.solution, "#A5D6A7", false);
            }
        } else {
            addHeader("✅ لا توجد مشاكل، الجهاز في حالة ممتازة");
        }

        for (Diagnostics.Section s : r.sections) {
            addHeader("◆ " + s.title);
            for (Diagnostics.Row row : s.rows) {
                addLine(row.label + ": " + row.value, "#ECEFF1", false);
            }
            if (s.title.equals("التطبيقات المثبتة") && !r.hasUsageAccess) {
                Button usageBtn = new Button(this);
                usageBtn.setText("فتح إعدادات إحصائيات الاستخدام");
                usageBtn.setOnClickListener(v -> {
                    try {
                        startActivity(new Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS));
                    } catch (Exception e) {
                        Toast.makeText(this, "تعذّر فتح الإعدادات", Toast.LENGTH_SHORT).show();
                    }
                });
                results.addView(usageBtn);
            }
        }

        lastReportText = Diagnostics.toText(r);
        adButton.setVisibility(View.VISIBLE);
        shareButton.setVisibility(View.VISIBLE);
    }

    private void addHeader(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(18f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Color.parseColor("#00C853"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(20);
        lp.bottomMargin = dp(6);
        t.setLayoutParams(lp);
        results.addView(t);
    }

    private void addLine(String text, String color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(15f);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(Color.parseColor(color));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(4);
        t.setLayoutParams(lp);
        results.addView(t);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
