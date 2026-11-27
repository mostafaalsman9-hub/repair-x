package com.drmuostafa.repairx.tests;

import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

import java.io.File;
import java.util.Arrays;

public class VideoTestActivity extends Base {

    private TextView state;
    private LinearLayout logCard;
    private HandlerThread ht;
    private Handler h;
    private boolean busy;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("تسجيل فيديو");
        info("هنسجل 5 ثواني فيديو بالكاميرا الخلفية ونتأكد إن الملف اتكتب سليم.");
        state = info("جاهز");
        logCard = card("◆ سجل الاختبار");

        Button go = Ui.neonButton(this, "🎬 ابدأ تسجيل 5 ثواني");
        go.setOnClickListener(v -> {
            String[] perms = {Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO};
            if (ensurePerms(perms, 31)) record();
        });
        root.addView(go);

        Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        if (req == 31) {
            if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) record();
            else {
                state.setText("بدون إذن الكاميرا مفيش تسجيل.");
                result("video_rec", ResultsStore.SKIP, "رفض إذن الكاميرا");
            }
        }
    }

    private void record() {
        if (busy) return;
        busy = true;
        if (ht == null) {
            ht = new HandlerThread("repairx-vid");
            ht.start();
            h = new Handler(ht.getLooper());
        }
        state.setText("جاري التسجيل 5 ثواني...");
        final File out = new File(getCacheDir(), "repairx_video_" + System.currentTimeMillis() + ".mp4");
        final boolean withAudio = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;

        h.post(() -> {
            MediaRecorder mr = new MediaRecorder();
            final CameraDevice[] dev = new CameraDevice[1];
            final CameraCaptureSession[] ses = new CameraCaptureSession[1];
            try {
                CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
                String id = null;
                for (String cid : cm.getCameraIdList()) {
                    Integer f = cm.getCameraCharacteristics(cid).get(CameraCharacteristics.LENS_FACING);
                    if (f != null && f == CameraCharacteristics.LENS_FACING_BACK) { id = cid; break; }
                }
                if (id == null && cm.getCameraIdList().length > 0) id = cm.getCameraIdList()[0];
                if (id == null) {
                    finishWith(false, "مفيش كاميرا في الجهاز", null);
                    busy = false;
                    return;
                }

                if (withAudio) {
                    mr.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);
                }
                mr.setVideoSource(MediaRecorder.VideoSource.SURFACE);
                mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                if (withAudio) mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                mr.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
                mr.setVideoEncodingBitRate(8000000);
                mr.setVideoFrameRate(30);
                try {
                    mr.setVideoSize(1280, 720);
                } catch (Exception e) {
                    mr.setVideoSize(640, 480);
                }
                mr.setOutputFile(out.getAbsolutePath());
                mr.prepare();

                final MediaRecorder rec = mr;
                final String camId = id;
                final long[] sizeAtStart = {0};

                cm.openCamera(camId, new CameraDevice.StateCallback() {
                    @Override
                    public void onOpened(CameraDevice camera) {
                        dev[0] = camera;
                        try {
                            camera.createCaptureSession(Arrays.asList(rec.getSurface()),
                                    new CameraCaptureSession.StateCallback() {
                                        @Override
                                        public void onConfigured(CameraCaptureSession session) {
                                            ses[0] = session;
                                            try {
                                                CaptureRequest.Builder rb = camera.createCaptureRequest(CameraDevice.TEMPLATE_RECORD);
                                                rb.addTarget(rec.getSurface());
                                                rb.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO);
                                                session.setRepeatingRequest(rb.build(), null, h);
                                                rec.start();
                                                log("🎥 التسجيل بدأ (" + (withAudio ? "بصوت" : "بدون صوت") + ")");
                                                h.postDelayed(() -> stop(session, rec, camera, out, sizeAtStart), 5000);
                                            } catch (Exception e) {
                                                finishWith(false, "فشل بدء التسجيل: " + e.getMessage(), null);
                                            }
                                        }

                                        @Override
                                        public void onConfigureFailed(CameraCaptureSession session) {
                                            finishWith(false, "فشل إعداد جلسة التسجيل", null);
                                        }
                                    }, h);
                        } catch (Exception e) {
                            finishWith(false, "خطأ: " + e.getMessage(), null);
                        }
                    }

                    @Override
                    public void onDisconnected(CameraDevice camera) {
                        camera.close();
                        finishWith(false, "انقطع الاتصال بالكاميرا", null);
                    }

                    @Override
                    public void onError(CameraDevice camera, int error) {
                        camera.close();
                        finishWith(false, "خطأ كاميرا رقم " + error, null);
                    }
                }, h);
            } catch (Exception e) {
                try { mr.reset(); mr.release(); } catch (Exception ignored) {}
                finishWith(false, "تعذّر تجهيز التسجيل: " + e.getMessage(), null);
            }
        });
    }

    private void stop(CameraCaptureSession session, MediaRecorder rec, CameraDevice dev, File out, long[] sizeAtStart) {
        try { session.stopRepeating(); } catch (Exception ignored) {}
        try { session.close(); } catch (Exception ignored) {}
        boolean ok = false;
        String detail;
        try {
            rec.stop();
            ok = true;
            detail = null;
        } catch (Exception e) {
            detail = "التسجيل اتوقف بخطأ: " + e.getMessage();
        }
        try { rec.reset(); } catch (Exception ignored) {}
        try { rec.release(); } catch (Exception ignored) {}
        try { dev.close(); } catch (Exception ignored) {}

        long len = out.length();
        boolean good = ok && len > 20000;
        String msg = good ? ("ملف فيديو " + (len / 1024) + " كيلوبايت — سليم") : (detail != null ? detail : "الملف صغير جدًا (" + len + " بايت)");
        finishWith(good, msg, out);
        try { out.delete(); } catch (Exception ignored) {}
    }

    private void finishWith(final boolean success, final String detail, File f) {
        runOnUiThread(() -> {
            state.setText((success ? "✅ " : "❌ ") + detail);
            state.setTextColor(success ? Ui.GREEN : Ui.RED);
            log((success ? "✅ " : "❌ ") + detail);
            ResultsStore.set("video_rec", success ? ResultsStore.PASS : ResultsStore.FAIL, detail);
            busy = false;
        });
    }

    private void log(final String s) {
        runOnUiThread(() -> logCard.addView(Ui.line(this, s, Ui.TEXT, false)));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ht != null) { ht.quitSafely(); ht = null; }
    }
}
