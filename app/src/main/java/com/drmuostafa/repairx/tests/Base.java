package com.drmuostafa.repairx.tests;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public abstract class Base extends Activity {
    protected LinearLayout root;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.bg(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 20);
        root.setPadding(p, Ui.dp(this, 32), p, p);
        setContentView(root);
    }

    protected void title(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(20f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(Ui.CYAN);
        v.setGravity(Gravity.CENTER);
        root.addView(v);
    }

    protected TextView info(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(15f);
        v.setTextColor(Ui.TEXT);
        v.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 10);
        v.setLayoutParams(lp);
        root.addView(v);
        return v;
    }

    protected void confirmRow(String key, String question) {
        TextView q = info(question);
        q.setTextColor(Ui.AMBER);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button yes = Ui.neonButton(this, "نعم ✅");
        Button no = Ui.ghostButton(this, "لا ❌");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        yes.setLayoutParams(new LinearLayout.LayoutParams(lp));
        no.setLayoutParams(new LinearLayout.LayoutParams(lp));
        yes.setOnClickListener(v -> { ResultsStore.set(key, ResultsStore.PASS, "أكد المستخدم"); finish(); });
        no.setOnClickListener(v -> { ResultsStore.set(key, ResultsStore.FAIL, "أكد المستخدم عدم العمل"); finish(); });
        row.addView(yes);
        row.addView(no);
        root.addView(row);
    }

    protected void result(String key, int status, String detail) {
        ResultsStore.set(key, status, detail);
    }

    protected boolean ensurePerm(String perm, int req) {
        if (checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{perm}, req);
            return false;
        }
        return true;
    }
}
