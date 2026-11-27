package com.drmuostafa.repairx.tests;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

import java.io.ByteArrayOutputStream;
import java.util.Locale;

public class MicTestActivity extends Base {
    private ProgressBar meter;
    private TextView state;
    private volatile boolean busy;
    private byte[] recorded;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("المايكروفون + إعادة التشغيل");
        info("هنسجل 5 ثواني من صوتك، نقيس قوته، وبعدين نسمّعك التسجيل تاني من السماعة.");

        LinearLayout c = card("◆ مستوى الصوت");
        meter = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        meter.setMax(100);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 14));
        mlp.topMargin = Ui.dp(this, 6);
        c.addView(meter, mlp);
        state = Ui.line(this, "جاهز", Ui.DIM, false);
        c.addView(state);

        Button start = Ui.neonButton(this, "🎙 ابدأ التسجيل (5 ثواني)");
        start.setOnClickListener(v -> {
            if (ensurePerm(Manifest.permission.RECORD_AUDIO, 7)) record();
        });
        root.addView(start);

        Button again = Ui.ghostButton(this, "🔁 إعادة تشغيل آخر تسجيل");
        again.setOnClickListener(v -> {
            if (recorded != null) playback();
            else state.setText("مفيش تسجيل لسه — سجّل الأول.");
        });
        root.addView(again);

        confirmRow("mic_loop", "بعد ما تسمع التسجيل: هل سمعت صوتك بوضوح؟");

        Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        if (req == 7) {
            if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) record();
            else {
                state.setText("بدون إذن المايك مفيش اختبار.");
                result("mic", ResultsStore.SKIP, "رفض إذن المايك");
                result("mic_loop", ResultsStore.SKIP, "رفض إذن المايك");
            }
        }
    }

    private void record() {
        if (busy) return;
        busy = true;
        state.setText("جاري التسجيل... اتكلم أو صفّر قرب المايك!");
        state.setTextColor(Ui.CYAN);
        new Thread(() -> {
            int sr = 22050;
            int min = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
            if (min < 4096) min = 4096;
            AudioRecord rec = null;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            int peak = 0;
            try {
                rec = new AudioRecord(MediaRecorder.AudioSource.MIC, sr,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, min * 2);
                if (rec.getState() != AudioRecord.STATE_INITIALIZED) {
                    throw new IllegalStateException("المايك مش متاح (ممكن مستخدم في تطبيق تاني)");
                }
                rec.startRecording();
                byte[] buf = new byte[4096];
                long end = System.currentTimeMillis() + 5000;
                while (System.currentTimeMillis() < end) {
                    int n = rec.read(buf, 0, buf.length);
                    if (n > 0) {
                        out.write(buf, 0, n);
                        for (int i = 0; i + 1 < n; i += 2) {
                            int s = (short) ((buf[i] & 0xFF) | (buf[i + 1] << 8));
                            if (Math.abs(s) > peak) peak = Math.abs(s);
                        }
                        final int lvl = Math.min(100, peak * 100 / 16000);
                        runOnUiThread(() -> meter.setProgress(lvl));
                    }
                }
            } catch (SecurityException se) {
                runOnUiThread(() -> state.setText("تم رفض إذن المايك."));
                result("mic", ResultsStore.SKIP, "رفض الإذن");
                busy = false;
                return;
            } catch (Exception e) {
                final String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                runOnUiThread(() -> state.setText("خطأ: " + msg));
                result("mic", ResultsStore.FAIL, "خطأ في التسجيل: " + msg);
                busy = false;
                return;
            } finally {
                if (rec != null) {
                    try { rec.stop(); } catch (Exception ignored) {}
                    try { rec.release(); } catch (Exception ignored) {}
                }
            }
            recorded = out.toByteArray();
            final int p = peak;
            runOnUiThread(() -> {
                if (p > 500) {
                    state.setText("✅ المايك بيسجل — أعلى شدة: " + p + " (طول التسجيل " + (recorded.length / 1024) + " كيلوبايت)");
                    state.setTextColor(Ui.GREEN);
                    result("mic", ResultsStore.PASS, "شدة الصوت " + p);
                    playback();
                } else {
                    state.setText("⚠ الصوت اللي اتسجل ضعيف جدًا (" + p + "). قرّب المايك واتكلم أعلى وجرّب تاني.");
                    state.setTextColor(Ui.AMBER);
                    result("mic", ResultsStore.FAIL, "صوت ضعيف جدًا (" + p + ")");
                }
            });
            busy = false;
        }).start();
    }

    private void playback() {
        if (recorded == null || recorded.length < 2000) return;
        new Thread(() -> {
            try {
                AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
                int modeBefore = am.getMode();
                am.setMode(AudioManager.MODE_NORMAL);
                AudioTrack at = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setSampleRate(22050)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(Math.max(4096, recorded.length))
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
                at.write(recorded, 0, recorded.length);
                at.play();
                Thread.sleep(recorded.length * 1000L / (22050L * 2) + 300);
                at.release();
                am.setMode(modeBefore);
                runOnUiThread(() -> state.setText("🔁 اتشغّل التسجيل — جاوب على السؤال تحت."));
            } catch (Exception e) {
                runOnUiThread(() -> state.setText("تعذّر تشغيل التسجيل: " + e.getMessage()));
            }
        }).start();
    }
}
