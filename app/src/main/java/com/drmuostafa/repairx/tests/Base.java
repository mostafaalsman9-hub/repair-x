package com.drmuostafa.repairx.tests;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

import java.util.ArrayList;
import java.util.List;

public abstract class Base extends Activity {
    protected LinearLayout root;
    protected ScrollView scroll;

    /** Activities that paint the whole screen (color tests) override this. */
    protected boolean scrollable() { return true; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.bg(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 18);
        root.setPadding(p, Ui.dp(this, 26), p, Ui.dp(this, 32));
        if (scrollable()) {
            scroll = new ScrollView(this);
            scroll.setFillViewport(true);
            scroll.addView(root);
            setContentView(scroll);
        } else {
            setContentView(root);
        }
    }

    protected TextView title(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(20f);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextColor(Ui.CYAN);
        v.setGravity(Gravity.CENTER);
        root.addView(v);
        return v;
    }

    protected TextView info(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(14.5f);
        v.setTextColor(Ui.TEXT);
        v.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 10);
        v.setLayoutParams(lp);
        root.addView(v);
        return v;
    }

    protected TextView info(String t, int color) {
        TextView v = info(t);
        v.setTextColor(color);
        return v;
    }

    /** Adds a neon card with a heading to the screen and returns it for content. */
    protected LinearLayout card(String heading) {
        LinearLayout c = Ui.card(this);
        if (heading != null && !heading.isEmpty()) c.addView(Ui.cardTitle(this, heading));
        root.addView(c);
        return c;
    }

    protected TextView row(LinearLayout parent, String text, int color) {
        TextView v = Ui.line(this, text, color, false);
        parent.addView(v);
        return v;
    }

    protected void confirmRow(String key, String question) {
        confirmRowIn(root, key, question);
    }

    protected void confirmRowIn(LinearLayout parent, String key, String question) {
        TextView q = Ui.line(this, question, Ui.AMBER, true);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(-1, -2);
        qlp.topMargin = Ui.dp(this, 10);
        q.setLayoutParams(qlp);
        parent.addView(q);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button yes = Ui.neonButton(this, "نعم ✅");
        Button no = Ui.ghostButton(this, "لا ❌");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.topMargin = Ui.dp(this, 8);
        yes.setLayoutParams(new LinearLayout.LayoutParams(lp));
        no.setLayoutParams(new LinearLayout.LayoutParams(lp));
        yes.setOnClickListener(v -> {
            ResultsStore.set(key, ResultsStore.PASS, "أكد المستخدم أنه يعمل");
            afterConfirm();
        });
        no.setOnClickListener(v -> {
            ResultsStore.set(key, ResultsStore.FAIL, "أكد المستخدم أنه لا يعمل");
            afterConfirm();
        });
        row.addView(yes);
        row.addView(no);
        parent.addView(row);
    }

    /** Override to finish the screen right after a yes/no answer. */
    protected void afterConfirm() {}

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

    /** Requests only the permissions that are still missing. Returns true when all were already granted. */
    protected boolean ensurePerms(String[] perms, int req) {
        List<String> missing = new ArrayList<>();
        for (String p : perms) {
            if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) missing.add(p);
        }
        if (missing.isEmpty()) return true;
        requestPermissions(missing.toArray(new String[0]), req);
        return false;
    }

    protected void setStatusLine(TextView v, String label, String key) {
        ResultsStore.T t = ResultsStore.get(key);
        if (t == null) return;
        v.setText(label + ": " + ResultsStore.statusText(t.status)
                + (t.detail.isEmpty() ? "" : " — " + t.detail));
        v.setTextColor(ResultsStore.statusColor(t.status));
    }
}
