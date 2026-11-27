package com.drmuostafa.repairx;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class Ui {
    public static final int BG = 0xFF060B18;
    public static final int CYAN = 0xFF00E5FF;
    public static final int GREEN = 0xFF00E676;
    public static final int AMBER = 0xFFFFD740;
    public static final int RED = 0xFFFF5252;
    public static final int PURPLE = 0xFFB388FF;
    public static final int TEXT = 0xFFE3F2FD;
    public static final int DIM = 0xFF90A4AE;

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundResource(R.drawable.card_bg);
        int p = dp(c, 16);
        l.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 12);
        l.setLayoutParams(lp);
        return l;
    }

    public static TextView cardTitle(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(17f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(CYAN);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, 8);
        t.setLayoutParams(lp);
        return t;
    }

    /** Big neon section header used by the hub and the report. */
    public static TextView header(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(16f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(PURPLE);
        t.setLetterSpacing(0.04f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 22);
        lp.bottomMargin = dp(c, 4);
        t.setLayoutParams(lp);
        return t;
    }

    public static TextView line(Context c, String text, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(14.5f);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(color);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, 4);
        t.setLayoutParams(lp);
        return t;
    }

    /** Small rounded status chip (green/red/amber/gray). */
    public static TextView chip(Context c, String text, int color) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(12.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor((color & 0x00FFFFFF) | 0x22000000);
        g.setStroke(dp(c, 1), (color & 0x00FFFFFF) | 0x88000000);
        g.setCornerRadius(dp(c, 20));
        int px = dp(c, 10), py = dp(c, 4);
        t.setPadding(px, py, px, py);
        t.setBackground(g);
        return t;
    }

    public static android.widget.Button neonButton(Context c, String text) {
        android.widget.Button b = new android.widget.Button(c);
        b.setText(text);
        b.setTextColor(Color.parseColor("#04121F"));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackgroundResource(R.drawable.btn_neon);
        b.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 12);
        b.setLayoutParams(lp);
        return b;
    }

    public static android.widget.Button ghostButton(Context c, String text) {
        android.widget.Button b = new android.widget.Button(c);
        b.setText(text);
        b.setTextColor(CYAN);
        b.setAllCaps(false);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x00000000);
        g.setStroke(dp(c, 1), CYAN);
        g.setCornerRadius(dp(c, 24));
        b.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 8);
        b.setLayoutParams(lp);
        return b;
    }

    public static android.app.Activity bg(android.app.Activity a) {
        a.getWindow().getDecorView().setBackgroundColor(BG);
        a.getWindow().setStatusBarColor(BG);
        a.getWindow().setNavigationBarColor(BG);
        return a;
    }
}
