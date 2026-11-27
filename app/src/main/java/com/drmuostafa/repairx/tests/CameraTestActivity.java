package com.drmuostafa.repairx.tests;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Size;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.Locale;

public class CameraTestActivity extends Base {

    private TextView state;
    private LinearLayout logCard;
    private HandlerThread ht;
    private Handler h;
    private CameraManager cm;
    private String backId, frontId;
    private float maxZoomBack = 1f;
    private volatile int okCount;
    private volatile boolean back1Ok, backZoomOk, frontOk;
    private volatile boolean back1Tried, backZoomTried, frontTried;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("الكاميرا: صورة + فوكس + زوم");
        info("هنصوّر صور تجريبية بالكاميرا الخلفية (1x و2x) وبالأمامية، ونتأكد إن المستشعر بيرجّع صورة سليمة.");
        state = info("جاهز");
        logCard = card("◆ سجل الاختبار");

        Button go = Ui.neonButton(this, "📷 ابدأ اختبار الكاميرا");
        go.setOnClickListener(v -> start());
        root.addView(go);

        Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        if (req == 21) {
            if (grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) start();
            else {
                state.setText("بدون إذن الكاميرا مفيش اختبار.");
                result("camera_rear", ResultsStore.SKIP, "رفض إذن الكاميرا");
                result("camera_front", ResultsStore.SKIP, "رفض إذن الكاميرا");
            }
        }
    }

    private void start() {
        if (!ensurePerm(Manifest.permission.CAMERA, 21)) return;
        cm = (CameraManager) getSystemService(CAMERA_SERVICE);
        if (ht == null) {
            ht = new HandlerThread("repairx-cam");
            ht.start();
            h = new Handler(ht.getLooper());
        }
        try {
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics ch = cm.getCameraCharacteristics(id);
                Integer f = ch.get(CameraCharacteristics.LENS_FACING);
                if (f == null) continue;
                if (f == CameraCharacteristics.LENS_FACING_BACK && backId == null) {
                    backId = id;
                    Float mz = ch.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
                    maxZoomBack = mz == null ? 1f : mz;
                }
                if (f == CameraCharacteristics.LENS_FACING_FRONT && frontId == null) frontId = id;
            }
        } catch (Exception e) {
            state.setText("تعذّر قراءة الكاميرات: " + e.getMessage());
            return;
        }
        state.setText("الكاميرات: خلفية=" + (backId == null ? "لا" : "نعم")
                + " • أمامية=" + (frontId == null ? "لا" : "نعم")
                + String.format(Locale.US, " • أقصى زوم %.1fx", maxZoomBack));
        log("بدأنا — أقصى زوم خلفي: " + String.format(Locale.US, "%.1fx", maxZoomBack));
        step(0);
    }

    private void step(final int i) {
        if (i == 0) {
            capture(backId, 1f, "الخلفية 1x", () -> step(1));
        } else if (i == 1) {
            if (maxZoomBack >= 1.9f) capture(backId, 2f, "الخلفية زوم 2x", () -> step(2));
            else {
                log("⏭ الزوم: الجهاز ما بيدعمش زوم رقمي 2x");
                backZoomOk = true;
                step(2);
            }
        } else if (i == 2) {
            capture(frontId, 1f, "الأمامية 1x", () -> step(3));
        } else {
            finishAll();
        }
    }

    private void finishAll() {
        if (back1Tried) {
            ResultsStore.set("camera_rear", back1Ok ? ResultsStore.PASS : ResultsStore.FAIL,
                    back1Ok ? ("صورة سليمة" + (backZoomTried ? (backZoomOk ? " + زوم 2x شغال" : " + الزوم فشل") : ""))
                            : "تعذّر التقاط صورة");
        } else {
            ResultsStore.set("camera_rear", ResultsStore.SKIP, "لا توجد كاميرا خلفية");
        }
        if (frontTried) {
            ResultsStore.set("camera_front", frontOk ? ResultsStore.PASS : ResultsStore.FAIL,
                    frontOk ? "صورة سليمة" : "تعذّر التقاط صورة");
        } else {
            ResultsStore.set("camera_front", ResultsStore.SKIP, "لا توجد كاميرا أمامية");
        }
        state.setText("خلصنا — " + okCount + " صورة ناجحة");
        log("انتهى الاختبار — " + okCount + " صورة ناجحة");
    }

    private Size pick(Size[] sizes) {
        Size best = sizes[0];
        long bestScore = Long.MAX_VALUE;
        for (Size s : sizes) {
            if (s.getWidth() > 1920 || s.getHeight() > 1080) continue;
            long score = Math.abs(s.getWidth() - 1280L) + Math.abs(s.getHeight() - 720L);
            if (score < bestScore) { bestScore = score; best = s; }
        }
        return best;
    }

    private void capture(final String id, final float zoom, final String label, final Runnable next) {
        if (id == null) {
            log("⏭ " + label + ": الكاميرا غير موجودة");
            if (label.startsWith("الخلفية")) back1Tried = true;
            if (label.startsWith("الأمامية")) frontTried = true;
            next.run();
            return;
        }
        if (label.startsWith("الخلفية 1")) back1Tried = true;
        if (label.contains("زوم")) backZoomTried = true;
        if (label.startsWith("الأمامية")) frontTried = true;

        final CameraDevice[] dev = new CameraDevice[1];
        final CameraCaptureSession[] ses = new CameraCaptureSession[1];
        final ImageReader[] rd = new ImageReader[1];

        class Ctx {
            boolean done;
            void complete(final boolean success, final String detail) {
                if (done) return;
                done = true;
                log((success ? "✅ " : "❌ ") + label + ": " + detail);
                if (success) {
                    okCount++;
                    if (label.startsWith("الخلفية 1")) back1Ok = true;
                    if (label.contains("زوم")) backZoomOk = true;
                    if (label.startsWith("الأمامية")) frontOk = true;
                }
                try { if (ses[0] != null) ses[0].close(); } catch (Exception ignored) {}
                try { if (dev[0] != null) dev[0].close(); } catch (Exception ignored) {}
                try { if (rd[0] != null) rd[0].close(); } catch (Exception ignored) {}
                h.postDelayed(next, 400);
            }
        }
        final Ctx ctx = new Ctx();

        h.post(() -> {
            try {
                CameraCharacteristics ch = cm.getCameraCharacteristics(id);
                StreamConfigurationMap map = ch.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
                Size[] sizes = map != null ? map.getOutputSizes(ImageFormat.JPEG) : null;
                if (sizes == null || sizes.length == 0) {
                    ctx.complete(false, "الكاميرا ما بتدعمش JPEG");
                    return;
                }
                Size size = pick(sizes);
                rd[0] = ImageReader.newInstance(size.getWidth(), size.getHeight(), ImageFormat.JPEG, 2);
                final Rect active = ch.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
                final Float mz = ch.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
                final float z = Math.min(zoom, mz == null ? 1f : mz);

                rd[0].setOnImageAvailableListener(r -> {
                    Image img = null;
                    try {
                        img = r.acquireNextImage();
                    } catch (Exception ignored) {}
                    if (img == null) return;
                    int n = img.getPlanes()[0].getBuffer().remaining();
                    byte[] data = new byte[n];
                    img.getPlanes()[0].getBuffer().get(data);
                    img.close();
                    boolean jpeg = n > 1024 && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8;
                    try {
                        File f = new File(getCacheDir(), "repairx_cap_" + System.currentTimeMillis() + ".jpg");
                        FileOutputStream fo = new FileOutputStream(f);
                        fo.write(data);
                        fo.close();
                    } catch (Exception ignored) {}
                    ctx.complete(jpeg, (n / 1024) + " كيلوبايت" + (jpeg ? " • JPEG سليم" : " • الملف تالف")
                            + (z > 1.01f ? String.format(Locale.US, " • زوم %.1fx", z) : "")
                            + " • " + size.getWidth() + "×" + size.getHeight());
                }, h);

                cm.openCamera(id, new CameraDevice.StateCallback() {
                    @Override
                    public void onOpened(CameraDevice camera) {
                        dev[0] = camera;
                        try {
                            camera.createCaptureSession(Arrays.asList(rd[0].getSurface()),
                                    new CameraCaptureSession.StateCallback() {
                                        @Override
                                        public void onConfigured(CameraCaptureSession session) {
                                            ses[0] = session;
                                            try {
                                                CaptureRequest.Builder rb = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE);
                                                rb.addTarget(rd[0].getSurface());
                                                rb.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO);
                                                rb.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                                                rb.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON);
                                                rb.set(CaptureRequest.CONTROL_CAPTURE_INTENT, CaptureRequest.CONTROL_CAPTURE_INTENT_STILL_CAPTURE);
                                                if (z > 1.01f && active != null) {
                                                    int w = (int) (active.width() / z);
                                                    int hh = (int) (active.height() / z);
                                                    int cx = active.centerX(), cy = active.centerY();
                                                    rb.set(CaptureRequest.SCALER_CROP_REGION,
                                                            new Rect(cx - w / 2, cy - hh / 2, cx + w / 2, cy + hh / 2));
                                                }
                                                session.capture(rb.build(), new CameraCaptureSession.CaptureCallback() {}, h);
                                            } catch (Exception e) {
                                                ctx.complete(false, "فشل إرسال طلب التصوير");
                                            }
                                        }

                                        @Override
                                        public void onConfigureFailed(CameraCaptureSession session) {
                                            ctx.complete(false, "فشل إعداد جلسة الكاميرا");
                                        }
                                    }, h);
                        } catch (Exception e) {
                            ctx.complete(false, "خطأ: " + e.getMessage());
                        }
                    }

                    @Override
                    public void onDisconnected(CameraDevice camera) {
                        camera.close();
                        ctx.complete(false, "انقطع الاتصال بالكاميرا");
                    }

                    @Override
                    public void onError(CameraDevice camera, int error) {
                        camera.close();
                        ctx.complete(false, "خطأ كاميرا رقم " + error);
                    }
                }, h);

                h.postDelayed(() -> ctx.complete(false, "انتهت المدة بدون صورة"), 9000);
            } catch (SecurityException se) {
                ctx.complete(false, "إذن الكاميرا مرفوض");
            } catch (Exception e) {
                ctx.complete(false, "خطأ: " + e.getMessage());
            }
        });
    }

    private void log(final String s) {
        runOnUiThread(() -> {
            logCard.addView(Ui.line(this, s, Ui.TEXT, false));
            state.setText(s);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ht != null) {
            ht.quitSafely();
            ht = null;
        }
    }
}
