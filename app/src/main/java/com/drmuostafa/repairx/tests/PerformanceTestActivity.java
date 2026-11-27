package com.drmuostafa.repairx.tests;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.drmuostafa.repairx.ResultsStore;
import com.drmuostafa.repairx.Ui;

import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.util.Locale;

public class PerformanceTestActivity extends Base {

    private TextView cpuRow, ramRow, storageRow;
    private volatile boolean busy;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        title("الأداء: معالج / ذاكرة / تخزين");
        info("اختبارات حقيقية بتشغّل حمل على الجهاز وبتقيس النتيجة. ممكن تاخد 10-30 ثانية.");

        LinearLayout c1 = card("⚡ المعالج (CPU)");
        cpuRow = row(c1, "لسه ما اتقاسش", Ui.DIM);
        Button cpu = Ui.neonButton(this, "▶ قياس سرعة المعالج");
        cpu.setOnClickListener(v -> runCpu());
        c1.addView(cpu);

        LinearLayout c2 = card("🧠 الذاكرة (RAM)");
        ramRow = row(c2, "لسه ما اتقاسش", Ui.DIM);
        Button ram = Ui.neonButton(this, "▶ اختبار ضغط الذاكرة");
        ram.setOnClickListener(v -> runRam());
        c2.addView(ram);

        LinearLayout c3 = card("💾 سرعة التخزين");
        storageRow = row(c3, "لسه ما اتقاسش", Ui.DIM);
        Button st = Ui.neonButton(this, "▶ قياس سرعة القراءة والكتابة");
        st.setOnClickListener(v -> runStorage());
        c3.addView(st);

        Button back = Ui.ghostButton(this, "إنهاء");
        back.setOnClickListener(v -> finish());
        root.addView(back);
    }

    // ---------------- CPU ----------------
    private void runCpu() {
        if (busy) return;
        busy = true;
        cpuRow.setText("جاري القياس...");
        cpuRow.setTextColor(Ui.CYAN);
        final int cores = Runtime.getRuntime().availableProcessors();
        new Thread(() -> {
            final int n = 4000000;
            // تسخين
            sieve(400000);
            long t0 = System.nanoTime();
            int primes = sieve(n);
            long single = System.nanoTime() - t0;

            long t1 = System.nanoTime();
            Thread[] ts = new Thread[Math.max(2, Math.min(cores, 8))];
            final int per = 2000000;
            for (int i = 0; i < ts.length; i++) {
                ts[i] = new Thread(() -> sieve(per));
                ts[i].start();
            }
            for (Thread t : ts) {
                try { t.join(); } catch (InterruptedException ignored) {}
            }
            long multi = System.nanoTime() - t1;

            double singleSec = single / 1e9;
            double multiSec = multi / 1e9;
            double opsPerSec = n / Math.max(singleSec, 0.001);
            double totalMultiOps = per * (double) ts.length;
            double multiOpsPerSec = totalMultiOps / Math.max(multiSec, 0.001);
            double speedup = multiOpsPerSec / Math.max(opsPerSec, 1);

            final String txt = String.format(Locale.US,
                    "أنوية: %d • نواة واحدة: %.0f مليون عملية/ثانية (%.0f مللي) • متعدد الأنوية: %.0f مليون/ثانية • تسريع %.1f× • أعداد أولية: %d",
                    cores, opsPerSec / 1e6, singleSec * 1000, multiOpsPerSec / 1e6, speedup, primes);
            final boolean ok = singleSec < 5.0;
            runOnUiThread(() -> {
                cpuRow.setText(txt);
                cpuRow.setTextColor(ok ? Ui.GREEN : Ui.RED);
                ResultsStore.set("cpu", ok ? ResultsStore.PASS : ResultsStore.FAIL,
                        String.format(Locale.US, "%.0f مليون عملية/ثانية • %d نواة", opsPerSec / 1e6, cores));
                busy = false;
            });
        }).start();
    }

    private static int sieve(int n) {
        boolean[] comp = new boolean[n + 1];
        int count = 0;
        for (int i = 2; i <= n; i++) {
            if (!comp[i]) {
                count++;
                if ((long) i * i <= n) {
                    for (long j = (long) i * i; j <= n; j += i) comp[(int) j] = true;
                }
            }
        }
        return count;
    }

    // ---------------- RAM ----------------
    private void runRam() {
        if (busy) return;
        busy = true;
        ramRow.setText("جاري ضغط الذاكرة...");
        ramRow.setTextColor(Ui.CYAN);
        new Thread(() -> {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            long targetBytes = Math.min(mi.availMem / 3, 160L * 1024 * 1024);
            int chunk = 4 * 1024 * 1024;
            int chunks = (int) Math.max(4, targetBytes / chunk);
            java.util.ArrayList<byte[]> blocks = new java.util.ArrayList<>();
            long t0 = System.nanoTime();
            long checksum = 0;
            boolean oom = false;
            try {
                for (int i = 0; i < chunks; i++) {
                    byte[] b = new byte[chunk];
                    java.util.Arrays.fill(b, (byte) (i & 0xFF));
                    blocks.add(b);
                    checksum += b[0];
                }
            } catch (OutOfMemoryError e) {
                oom = true;
            }
            long allocMs = (System.nanoTime() - t0) / 1000000;
            long t1 = System.nanoTime();
            long verify = 0;
            for (int i = 0; i < blocks.size(); i++) verify += blocks.get(i)[0];
            long readMs = (System.nanoTime() - t1) / 1000000;
            int mb = (int) (blocks.size() * (long) chunk / (1024 * 1024));
            blocks.clear();

            final boolean ok = !oom && mb >= 32 && verify == checksum;
            final String txt = String.format(Locale.US,
                    "اتخصص %d ميجا في %d مللي • قراءة/تحقق في %d مللي • المتاح قبل الاختبار %d ميجا%s",
                    mb, allocMs, readMs, (int) (mi.availMem / (1024 * 1024)), oom ? " • نفدت الذاكرة أثناء الاختبار" : "");
            runOnUiThread(() -> {
                ramRow.setText(txt);
                ramRow.setTextColor(ok ? Ui.GREEN : Ui.RED);
                ResultsStore.set("ram", ok ? ResultsStore.PASS : ResultsStore.FAIL, mb + " ميجا مخصصة وسليمة");
                busy = false;
            });
        }).start();
    }

    // ---------------- Storage ----------------
    private void runStorage() {
        if (busy) return;
        busy = true;
        storageRow.setText("جاري القياس... (كتابة وقراءة 32 ميجا)");
        storageRow.setTextColor(Ui.CYAN);
        new Thread(() -> {
            File f = new File(getCacheDir(), "repairx_speed.bin");
            int mb = 32;
            byte[] buf = new byte[1024 * 1024];
            new java.util.Random(7).nextBytes(buf);
            long writeMs = -1, readMs = -1;
            String err = null;
            try {
                long t0 = System.nanoTime();
                FileOutputStream fo = new FileOutputStream(f);
                for (int i = 0; i < mb; i++) fo.write(buf);
                fo.getFD().sync();
                fo.close();
                writeMs = (System.nanoTime() - t0) / 1000000;

                long t1 = System.nanoTime();
                RandomAccessFile raf = new RandomAccessFile(f, "r");
                byte[] rb = new byte[1024 * 1024];
                long total = 0;
                int n;
                while ((n = raf.read(rb)) > 0) total += n;
                raf.close();
                readMs = (System.nanoTime() - t1) / 1000000;
                if (total < (long) mb * 1024 * 1024) err = "الملف اللي اتقرأ أصغر من المتوقع";
            } catch (Exception e) {
                err = e.getMessage();
            }
            try { f.delete(); } catch (Exception ignored) {}

            final long w = writeMs, r = readMs;
            final String error = err;
            double wSpeed = w > 0 ? mb / (w / 1000.0) : 0;
            double rSpeed = r > 0 ? mb / (r / 1000.0) : 0;
            final boolean ok = error == null && wSpeed >= 5;
            final String txt = error != null
                    ? ("فشل الاختبار: " + error)
                    : String.format(Locale.US, "كتابة: %.0f ميجا/ثانية (%d مللي) • قراءة: %.0f ميجا/ثانية (%d مللي)",
                    wSpeed, w, rSpeed, r);
            runOnUiThread(() -> {
                storageRow.setText(txt);
                storageRow.setTextColor(ok ? Ui.GREEN : Ui.RED);
                ResultsStore.set("storage_speed", ok ? ResultsStore.PASS : ResultsStore.FAIL,
                        error != null ? error : String.format(Locale.US, "كتابة %.0f / قراءة %.0f ميجا/ث", wSpeed, rSpeed));
                busy = false;
            });
        }).start();
    }
}
