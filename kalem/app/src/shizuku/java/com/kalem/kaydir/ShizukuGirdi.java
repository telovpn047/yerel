package com.kalem.kaydir;

import android.content.pm.PackageManager;

import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuRemoteProcess;

/**
 * Shizuku üzerinden (ADB yetkisiyle) çalışan tek bir kabuk tutar ve ona
 * "input swipe" gibi komutlar yazar. Erişilebilirlik izni gerekmez.
 */
final class ShizukuGirdi {
    static final String PAKET = "moe.shizuku.privileged.api";

    private final ExecutorService is = Executors.newSingleThreadExecutor();
    private ShizukuRemoteProcess kabuk;
    private OutputStream yaz;

    static boolean calisiyor() {
        try { return Shizuku.pingBinder() && !Shizuku.isPreV11(); } catch (Throwable t) { return false; }
    }

    static boolean izinVar() {
        try { return calisiyor() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED; }
        catch (Throwable t) { return false; }
    }

    static boolean hazir() { return izinVar(); }

    void calistir(String komut) {
        is.execute(() -> {
            for (int deneme = 0; deneme < 2; deneme++) {
                try {
                    if (kabuk == null || !kabuk.alive()) baslat();
                    yaz.write((komut + "\n").getBytes(StandardCharsets.UTF_8));
                    yaz.flush();
                    return;
                } catch (Throwable t) {
                    kapat0();
                }
            }
        });
    }

    private void baslat() throws Exception {
        // Shizuku 13'te newProcess gizli; kabuk için hâlâ en basit yol.
        Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
        m.setAccessible(true);
        kabuk = (ShizukuRemoteProcess) m.invoke(null, new String[]{"sh"}, null, null);
        yaz = kabuk.getOutputStream();
        bosalt(kabuk.getInputStream());
        bosalt(kabuk.getErrorStream());
    }

    private static void bosalt(InputStream in) {
        Thread t = new Thread(() -> {
            byte[] b = new byte[1024];
            try { while (in.read(b) >= 0) { /* çıktıyı at */ } } catch (Exception ignored) {}
        });
        t.setDaemon(true);
        t.start();
    }

    private void kapat0() {
        try { if (kabuk != null) kabuk.destroy(); } catch (Throwable ignored) {}
        kabuk = null;
        yaz = null;
    }

    void kapat() {
        is.execute(this::kapat0);
        is.shutdown();
    }
}
