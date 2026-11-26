package com.drmuostafa.repairx;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.drmuostafa.repairx.views.RadarView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ScanActivity extends Activity {

    private static final String[] STAGES = {
            "معلومات الجهاز", "البطارية", "الذاكرة RAM", "التخزين",
            "المعالج والشاشة", "الشبكة", "المستشعرات", "الكاميرات", "التطبيقات المثبتة"
    };

    private LinearLayout doneList;
    private TextView stageView, pctView;
    private ProgressBar bar;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Diagnostics.Report report;
    private final ExecutorService ex = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.bg(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 24);
        root.setPadding(p, Ui.dp(this, 40), p, p);

        TextView title = new TextView(this);
        title.setText("جاري الفحص...");
        title.setTextSize(24f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Ui.CYAN);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        RadarView radar = new RadarView(this);
        int rs = Ui.dp(this, 220);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(rs, rs);
        rlp.topMargin = Ui.dp(this, 16);
        root.addView(radar, rlp);
        radar.start();

        stageView = new TextView(this);
        stageView.setTextSize(17f);
        stageView.setTextColor(Ui.TEXT);
        stageView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 20);
        stageView.setLayoutParams(slp);
        root.addView(stageView);

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(STAGES.length);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 8));
        blp.topMargin = Ui.dp(this, 12);
        bar.setLayoutParams(blp);
        root.addView(bar);

        pctView = new TextView(this);
        pctView.setTextSize(13f);
        pctView.setTextColor(Ui.DIM);
        pctView.setGravity(Gravity.CENTER);
        root.addView(pctView);

        doneList = new LinearLayout(this);
        doneList.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = Ui.dp(this, 16);
        doneList.setLayoutParams(dlp);
        root.addView(doneList);

        setContentView(root);

        ex.execute(() -> report = Diagnostics.run(ScanActivity.this));
        playStage(0);
    }

    private void playStage(int i) {
        if (i >= STAGES.length) {
            h.postDelayed(this::finishScan, 400);
            return;
        }
        stageView.setText("يفحص الآن: " + STAGES[i] + "...");
        bar.setProgress(i);
        pctView.setText(Math.round(i * 100f / STAGES.length) + "%");
        h.postDelayed(() -> {
            TextView done = new TextView(this);
            done.setText("✓ " + STAGES[i]);
            done.setTextSize(14f);
            done.setTextColor(Ui.GREEN);
            doneList.addView(done);
            bar.setProgress(i + 1);
            pctView.setText(Math.round((i + 1) * 100f / STAGES.length) + "%");
            playStage(i + 1);
        }, 650);
    }

    private void finishScan() {
        stageView.setText("اكتمل الفحص ✓");
        final Diagnostics.Report[] holder = {report};
        if (holder[0] == null) {
            h.postDelayed(this::finishScan, 300);
            return;
        }
        ReportActivity.pendingReport = holder[0];
        startActivity(new Intent(this, ReportActivity.class));
        finish();
    }
}
