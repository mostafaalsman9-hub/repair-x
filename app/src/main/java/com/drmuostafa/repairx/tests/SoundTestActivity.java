package com.drmuostafa.repairx.tests;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Bundle;

import com.drmuostafa.repairx.Ui;

public class SoundTestActivity extends Base {
    private boolean played;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("اختبار السماعات");
        info("هيتم تشغيل نغمة قصيرة على السماعة اليسرى ثم اليمنى.");
        android.widget.Button play = Ui.neonButton(this, "▶ تشغيل النغمة");
        play.setOnClickListener(v -> { playTones(); });
        root.addView(play);
        confirmRow("speaker", "هل سمعت النغمة بوضوح من السماعتين؟");
    }

    private void playTones() {
        new Thread(() -> {
            try {
                playTone(660f, true);
                Thread.sleep(500);
                playTone(880f, false);
                played = true;
            } catch (Exception e) {
                result("speaker", com.drmuostafa.repairx.ResultsStore.FAIL, "خطأ في التشغيل: " + e.getMessage());
            }
        }).start();
    }

    private void playTone(float freq, boolean left) throws Exception {
        int sr = 22050, dur = sr / 2;
        short[] buf = new short[dur];
        for (int i = 0; i < dur; i++) {
            double t = i / (double) sr;
            double env = Math.min(1.0, Math.min(i / 500.0, (dur - i) / 2000.0));
            buf[i] = (short) (Math.sin(2 * Math.PI * freq * t) * 12000 * env);
        }
        short[] stereo = new short[dur * 2];
        for (int i = 0; i < dur; i++) {
            stereo[i * 2] = left ? buf[i] : 0;
            stereo[i * 2 + 1] = left ? 0 : buf[i];
        }
        AudioTrack at = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setSampleRate(sr)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                .setBufferSizeInBytes(stereo.length * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build();
        at.write(stereo, 0, stereo.length);
        at.play();
        Thread.sleep(dur * 1000L / sr + 200);
        at.release();
    }
}
