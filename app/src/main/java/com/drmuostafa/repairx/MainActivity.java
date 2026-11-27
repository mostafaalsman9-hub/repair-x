package com.drmuostafa.repairx;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.drmuostafa.repairx.views.RadarView;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

public class MainActivity extends Activity {

    public static RewardedAd rewardedAd;

    public static void loadRewarded(Activity a, TextView adErrorView) {
        RewardedAd.load(a, BuildConfig.AD_UNIT_ID, new AdRequest.Builder().build(),
                new RewardedAdLoadCallback() {
                    @Override
                    public void onAdLoaded(RewardedAd ad) {
                        rewardedAd = ad;
                        if (adErrorView != null) adErrorView.setVisibility(View.GONE);
                    }

                    @Override
                    public void onAdFailedToLoad(LoadAdError e) {
                        rewardedAd = null;
                        if (adErrorView != null) {
                            adErrorView.setText("تعذّر تحميل الإعلان: " + e.getMessage());
                            adErrorView.setVisibility(View.VISIBLE);
                        }
                    }
                });
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.bg(this);

        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 24);
        root.setPadding(p, Ui.dp(this, 36), p, p);
        sv.addView(root);

        TextView title = new TextView(this);
        title.setText("REPAIR X");
        title.setTextSize(40f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Ui.CYAN);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("الطبيب الإلكتروني للأجهزة");
        sub.setTextSize(19f);
        sub.setTextColor(Ui.TEXT);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        TextView brand = new TextView(this);
        brand.setText("DrMUOSTAFA • v2.1");
        brand.setTextSize(13f);
        brand.setTextColor(Ui.DIM);
        brand.setGravity(Gravity.CENTER);
        root.addView(brand);

        RadarView radar = new RadarView(this);
        int rs = Ui.dp(this, 240);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(rs, rs);
        rlp.topMargin = Ui.dp(this, 24);
        root.addView(radar, rlp);
        radar.start();

        Button scan = Ui.neonButton(this, "⚡ ابدأ الفحص الشامل");
        scan.getLayoutParams().width = LinearLayout.LayoutParams.MATCH_PARENT;
        scan.setOnClickListener(v -> startActivity(new Intent(this, ScanActivity.class)));
        ((LinearLayout.LayoutParams) scan.getLayoutParams()).topMargin = Ui.dp(this, 20);
        root.addView(scan);

        Button hw = Ui.ghostButton(this, "🧪 اختبارات الهاردوير الشاملة (40 اختبار)");
        hw.setOnClickListener(v -> startActivity(new Intent(this, TestHubActivity.class)));
        root.addView(hw);

        TextView note = new TextView(this);
        note.setText("فحص كامل للجهاز (بطارية، ذاكرة، تخزين، معالج، شاشة، شبكة، مستشعرات، كاميرات، تطبيقات) + 40 اختبار هاردوير تفاعلي: سماعات وأذن وجاك، مايك، شاشة ولمس، اهتزاز، فلاش، كاميرا وفيديو، مستشعرات، واي فاي وبلوتوث وNFC وGPS وSIM وUSB، أزرار، بصمة، وأداء وحرارة ، مع تقييم من 100 وحلول لكل مشكلة.");
        note.setTextSize(13f);
        note.setTextColor(Ui.DIM);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = Ui.dp(this, 24);
        note.setLayoutParams(nlp);
        root.addView(note);

        setContentView(sv);

        new Thread(() -> MobileAds.initialize(this, s -> {})).start();
        loadRewarded(this, null);
    }
}
