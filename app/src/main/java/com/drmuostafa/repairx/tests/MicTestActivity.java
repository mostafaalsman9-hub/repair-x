package com.drmuostafa.repairx.tests;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.widget.ProgressBar;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class MicTestActivity extends Base {
    private ProgressBar meter;
    private android.widget.TextView state;
    private volatile boolean recording;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار المايكروفون");
        info("هنسجل 5 ثواني من صوتك ونقيس قوته. اتكلم أو اصفّر قرب المايك.");
        meter = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        meter.setMax(100);
        root.addView(meter, new android.widget.LinearLayout.LayoutParams(-1, Ui.dp(this, 12)));
        state = info("");
        android.widget.Button start = com.drmuostafa.repairx.Ui.neonButton(this, "🎙 ابدأ التسجيل");
        start.setOnClickListener(v -> {
            if (ensurePerm(Manifest.permission.RECORD_AUDIO, 7)) record();
        });
        root.addView(start);
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        if (req == 7 && grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) record();
        else { state.setText("بدون إذن المايك لا يمكن الاختبار."); result("mic", ResultsStore.SKIP, "رفض الإذن"); }
    }

    private void record() {
        if (recording) return;
        recording = true;
        state.setText("جاري التسجيل... اتكلم الآن!");
        new Thread(() -> {
            int sr = 22050;
            int min = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            AudioRecord rec = null;
            int peak = 0;
            try {
                rec = new AudioRecord(MediaRecorder.AudioSource.MIC, sr,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min);
                rec.startRecording();
                short[] buf = new short[1024];
                long end = System.currentTimeMillis() + 5000;
                while (System.currentTimeMillis() < end) {
                    int n = rec.read(buf, 0, buf.length);
                    for (int i = 0; i < n; i++) {
                        int a = Math.abs(buf[i]);
                        if (a > peak) peak = a;
                    }
                    final int lvl = Math.min(100, peak * 100 / 16000);
                    runOnUiThread(() -> meter.setProgress(lvl));
                }
            } catch (SecurityException se) {
                runOnUiThread(() -> state.setText("تم رفض إذن المايك."));
                result("mic", ResultsStore.SKIP, "رفض الإذن");
                return;
            } catch (Exception e) {
                runOnUiThread(() -> state.setText("خطأ: " + e.getMessage()));
                result("mic", ResultsStore.FAIL, "خطأ في التسجيل");
                return;
            } finally {
                if (rec != null) try { rec.stop(); rec.release(); } catch (Exception ignored) {}
            }
            final int p = peak;
            runOnUiThread(() -> {
                if (p > 500) { state.setText("المايك يعمل! أعلى شدة: " + p); result("mic", ResultsStore.PASS, "شدة الصوت " + p); }
                else { state.setText("لم يُلتقط صوت كافٍ. حاول مرة أخرى أعلى."); result("mic", ResultsStore.FAIL, "صوت ضعيف جدًا"); }
            });
            recording = false;
        }).start();
    }
}
