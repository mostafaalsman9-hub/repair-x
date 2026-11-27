package com.drmuostafa.repairx.tests;

import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

public class SoundTestActivity extends Base {
    private AudioManager am;
    private TextView outRow;
    private Button headsetPlay;
    private boolean hasHeadset;
    private boolean headsetWasPresent;
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean alive = true;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
        title("الصوت: خارجي / أذن / سلكي");
        info("كل مخرج صوت بنختبره لوحده. ارفع الصوت لأقصى درجة الأول.");

        LinearLayout c1 = card("🔊 السماعة الخارجية (Loudspeaker)");
        row(c1, "نغمة عالية من سماعة الموبايل العادية.", Ui.DIM);
        Button loud = Ui.neonButton(this, "▶ شغّل على السماعة الخارجية");
        loud.setOnClickListener(v -> playTone(true, "speaker"));
        c1.addView(loud);
        confirmRowIn(c1, "speaker", "هل سمعت النغمة بوضوح من السماعة الخارجية؟");

        LinearLayout c2 = card("📞 سماعة الأذن (Earpiece)");
        row(c2, "نغمة خفيفة من سماعة المكالمات. حطّ الموبايل على ودنك زي مكالمة.", Ui.DIM);
        Button ear = Ui.neonButton(this, "▶ شغّل على سماعة الأذن");
        ear.setOnClickListener(v -> playTone(false, "earpiece"));
        c2.addView(ear);
        confirmRowIn(c2, "earpiece", "هل سمعت النغمة من سماعة الأذن (مش من السماعة الكبيرة)؟");

        LinearLayout c3 = card("🎧 الجاك / السماعة السلكية");
        outRow = row(c3, "جاري فحص المخارج...", Ui.DIM);
        row(c3, "وصّل سماعة سلكية أو هيدسِت في الجاك، والبرنامج هيلاحظها لوحده.", Ui.DIM);
        headsetPlay = Ui.ghostButton(this, "🔈 شغّل نغمة على السماعة السلكية");
        headsetPlay.setEnabled(false);
        headsetPlay.setOnClickListener(v -> playTone(true, "headset"));
        c3.addView(headsetPlay);
        confirmRowIn(c3, "headset", "هل سمعت النغمة من السماعة السلكية؟");

        Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);

        ResultsStore.set("headset", ResultsStore.SKIP, "لم يتم توصيل سماعة سلكية");
        h.post(refresh);
    }

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            if (!alive) return;
            refreshOutputs();
            h.postDelayed(this, 1500);
        }
    };

    private void refreshOutputs() {
        if (Build.VERSION.SDK_INT < 23) { outRow.setText("فحص المخارج يحتاج أندرويد 6+"); return; }
        StringBuilder sb = new StringBuilder();
        hasHeadset = false;
        String wiredName = null;
        try {
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                String n = null;
                switch (d.getType()) {
                    case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER: n = "سماعة الجهاز"; break;
                    case AudioDeviceInfo.TYPE_BUILTIN_EARPIECE: n = "سماعة الأذن"; break;
                    case AudioDeviceInfo.TYPE_WIRED_HEADSET: n = "هيدسِت سلكي"; hasHeadset = true; wiredName = "هيدسِت"; break;
                    case AudioDeviceInfo.TYPE_WIRED_HEADPHONES: n = "سماعة سلكية"; hasHeadset = true; wiredName = "سماعة سلكية"; break;
                    case AudioDeviceInfo.TYPE_USB_HEADSET: n = "سماعة USB"; hasHeadset = true; wiredName = "USB"; break;
                    case AudioDeviceInfo.TYPE_USB_DEVICE: n = "USB صوتي"; hasHeadset = true; wiredName = "USB"; break;
                    case AudioDeviceInfo.TYPE_BLUETOOTH_A2DP: n = "بلوتوث"; break;
                    default: n = null;
                }
                if (n != null) {
                    if (sb.length() > 0) sb.append(" • ");
                    sb.append(n);
                }
            }
        } catch (Exception e) {
            outRow.setText("تعذّر فحص المخارج: " + e.getMessage());
            return;
        }
        outRow.setText("المخارج المتاحة: " + (sb.length() == 0 ? "غير معروف" : sb.toString()));
        outRow.setTextColor(hasHeadset ? Ui.GREEN : Ui.DIM);
        headsetPlay.setEnabled(hasHeadset);
        if (hasHeadset && !headsetWasPresent) {
            headsetWasPresent = true;
            ResultsStore.set("headset", ResultsStore.UNTESTED, "");
            outRow.setText("✅ " + (wiredName == null ? "سماعة سلكية" : wiredName) + " متوصّلة — شغّل النغمة وجاوب.");
        } else if (!hasHeadset && headsetWasPresent) {
            headsetWasPresent = false;
            ResultsStore.set("headset", ResultsStore.SKIP, "تم فصل السماعة السلكية");
        }
    }

    private void playTone(final boolean loud, final String key) {
        new Thread(() -> {
            int modeBefore = AudioManager.MODE_NORMAL;
            try {
                modeBefore = am.getMode();
                if (Build.VERSION.SDK_INT >= 31) {
                    am.setMode(AudioManager.MODE_IN_COMMUNICATION);
                    AudioDeviceInfo target = findDevice(loud
                            ? AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                            : AudioDeviceInfo.TYPE_BUILTIN_EARPIECE);
                    if (target != null) am.setCommunicationDevice(target);
                } else {
                    if (loud) {
                        am.setMode(AudioManager.MODE_NORMAL);
                        am.setSpeakerphoneOn(true);
                    } else {
                        am.setMode(AudioManager.MODE_IN_COMMUNICATION);
                        am.setSpeakerphoneOn(false);
                    }
                }
                int sr = 22050;
                int dur = sr; // 1 ثانية
                short[] buf = new short[dur];
                for (int i = 0; i < dur; i++) {
                    double t = i / (double) sr;
                    double env = Math.min(1.0, Math.min(i / 400.0, (dur - i) / 2000.0));
                    buf[i] = (short) (Math.sin(2 * Math.PI * 660 * t) * 14000 * env);
                }
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(Build.VERSION.SDK_INT >= 31 ? AudioAttributes.USAGE_VOICE_COMMUNICATION
                                : (loud ? AudioAttributes.USAGE_MEDIA : AudioAttributes.USAGE_VOICE_COMMUNICATION))
                        .setContentType(loud ? AudioAttributes.CONTENT_TYPE_MUSIC : AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build();
                AudioTrack at = new AudioTrack.Builder()
                        .setAudioAttributes(attrs)
                        .setAudioFormat(new AudioFormat.Builder()
                                .setSampleRate(sr)
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(buf.length * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
                at.write(buf, 0, buf.length);
                at.play();
                Thread.sleep(dur * 1000L / sr + 250);
                at.release();
            } catch (Exception e) {
                runOnUiThread(() -> info("خطأ في التشغيل: " + e.getMessage(), Ui.RED));
            } finally {
                try {
                    if (Build.VERSION.SDK_INT >= 31) am.clearCommunicationDevice();
                    am.setMode(modeBefore == AudioManager.MODE_IN_COMMUNICATION ? AudioManager.MODE_NORMAL : modeBefore);
                    if (Build.VERSION.SDK_INT < 31) am.setSpeakerphoneOn(false);
                } catch (Exception ignored) {}
            }
        }).start();
    }

    private AudioDeviceInfo findDevice(int type) {
        try {
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                if (d.getType() == type) return d;
            }
        } catch (Exception ignored) {}
        return null;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        alive = false;
        h.removeCallbacksAndMessages(null);
        try { am.setMode(AudioManager.MODE_NORMAL); } catch (Exception ignored) {}
    }
}
