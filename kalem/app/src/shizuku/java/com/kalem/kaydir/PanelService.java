package com.kalem.kaydir;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.WindowManager;
import android.widget.Toast;

import java.util.Locale;

/**
 * Shizuku sürümü: paneli "diğer uygulamaların üzerinde" penceresi olarak gösterir,
 * hareketi Shizuku kabuğunda "input swipe" ile yapar. Ön uygulamayı kullanım
 * istatistiklerinden bulur (izin verilmemişse panel her yerde görünür).
 */
public class PanelService extends Service implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final String KANAL = "panel";
    private static PanelService calisan;

    private final Handler h = new Handler(Looper.getMainLooper());
    private SharedPreferences sp;
    private Panel panel;
    private ShizukuGirdi girdi;
    private UsageStatsManager usm;
    private String onPaket = "";
    private long sonSorgu;

    static boolean calisiyor() { return calisan != null; }

    static void guncelle(Context c) {
        SharedPreferences sp = Prefs.get(c);
        boolean gerek = Prefs.b(sp, Prefs.PANEL) && Settings.canDrawOverlays(c);
        if (gerek && calisan == null) {
            try {
                c.startForegroundService(new Intent(c, PanelService.class));
            } catch (Exception ignored) {} // arka plandan başlatma kısıtı: uygulama açılınca tekrar denenir
        } else if (!gerek && calisan != null) {
            calisan.stopSelf();
        }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        calisan = this;
        on();
        sp = Prefs.get(this);
        sp.registerOnSharedPreferenceChangeListener(this);
        usm = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        girdi = new ShizukuGirdi();
        panel = new Panel(this, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, this::yap);
        panel.kur();
        sonSorgu = System.currentTimeMillis() - 60_000;
        h.post(yokla);
    }

    @Override
    public int onStartCommand(Intent i, int f, int id) {
        on();
        return START_STICKY;
    }

    private void on() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm.getNotificationChannel(KANAL) == null) {
            NotificationChannel ch = new NotificationChannel(KANAL, "Kaydırma paneli", NotificationManager.IMPORTANCE_MIN);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        PendingIntent ac = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, KANAL)
                .setSmallIcon(R.drawable.ic_tile)
                .setContentTitle("Kalem Kaydır açık")
                .setContentText("Ayarlar için dokun")
                .setContentIntent(ac)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
    }

    @Override
    public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        if (sp != null) sp.unregisterOnSharedPreferenceChangeListener(this);
        if (panel != null) panel.kaldir();
        if (girdi != null) girdi.kapat();
        calisan = null;
        super.onDestroy();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences s, String k) {
        if (k != null) switch (k) {
            case Prefs.X: case Prefs.Y: case Prefs.COLLAPSED: return;
            case Prefs.PANEL:
                if (!Prefs.b(sp, Prefs.PANEL)) { stopSelf(); return; }
                gorunurluk(); return;
            case Prefs.APPS: case Prefs.ALL_APPS: gorunurluk(); return;
        }
        panel.kur();
    }

    // ------------------------------------------------------------ ön uygulama

    private final Runnable yokla = new Runnable() {
        @Override public void run() {
            onUygulamayiBul();
            gorunurluk();
            h.postDelayed(this, 700);
        }
    };

    static boolean kullanimIzni(Context c) {
        android.app.AppOpsManager ao = (android.app.AppOpsManager) c.getSystemService(APP_OPS_SERVICE);
        int m = Build.VERSION.SDK_INT >= 29
                ? ao.unsafeCheckOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                        android.os.Process.myUid(), c.getPackageName())
                : ao.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                        android.os.Process.myUid(), c.getPackageName());
        return m == android.app.AppOpsManager.MODE_ALLOWED;
    }

    private void onUygulamayiBul() {
        long simdi = System.currentTimeMillis();
        try {
            UsageEvents ev = usm.queryEvents(sonSorgu, simdi);
            UsageEvents.Event e = new UsageEvents.Event();
            while (ev.hasNextEvent()) {
                ev.getNextEvent(e);
                if (e.getEventType() == UsageEvents.Event.ACTIVITY_RESUMED && !Panel.yoksay(e.getPackageName()))
                    onPaket = e.getPackageName();
            }
            sonSorgu = simdi;
        } catch (Exception ignored) {}
    }

    private boolean aktif() {
        if (!kullanimIzni(this)) return true; // hangi uygulamada olduğunu bilemiyoruz: her yerde göster
        return Panel.uygun(this, sp, onPaket);
    }

    private void gorunurluk() {
        if (panel != null) panel.goster(Prefs.b(sp, Prefs.PANEL) && aktif());
    }

    // ------------------------------------------------------------ hareket

    void yap(int islem) {
        if (!ShizukuGirdi.hazir()) {
            Toast.makeText(this, "Shizuku çalışmıyor — Kalem Kaydır'ı açıp kurulumu tamamla",
                    Toast.LENGTH_LONG).show();
            return;
        }
        Rect ekran = Panel.ekran(this);
        int w = ekran.width(), hh = ekran.height();
        int x = w / 2;
        if (islem == Panel.BEGEN) {
            int y = Math.round(hh * 0.45f);
            // iki "input tap" neredeyse aynı anda başlar → çift dokunma
            girdi.calistir(String.format(Locale.US, "(input tap %d %d &); sleep 0.09; input tap %d %d &", x, y, x, y));
            return;
        }
        int mesafe = hh * Prefs.i(sp, Prefs.DISTANCE) / 100;
        int alt = hh / 2 + mesafe / 2, ust = hh / 2 - mesafe / 2;
        int sure = Prefs.i(sp, Prefs.SPEED);
        if (islem == Panel.SONRAKI)
            girdi.calistir(String.format(Locale.US, "input swipe %d %d %d %d %d &", x, alt, x, ust, sure));
        else
            girdi.calistir(String.format(Locale.US, "input swipe %d %d %d %d %d &", x, ust, x, alt, sure));
    }
}
