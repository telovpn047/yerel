package com.kalem.kaydir;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;

import rikka.shizuku.Shizuku;

/** Shizuku sürümüne özel kurulum kartı (erişilebilirlik izni yok → Play Protect engellemez). */
final class Mod {
    static final boolean TUSLAR = false; // ses tuşu yakalama erişilebilirlik ister

    private static WeakReference<Runnable> yenileRef = new WeakReference<>(null);
    private static boolean dinliyor;

    static Runnable kartKur(MainActivity a, LinearLayout kart) {
        TextView baslik = a.metin("", 16);
        baslik.setTypeface(Typeface.DEFAULT_BOLD);
        kart.addView(baslik);

        TextView adim1 = a.metin("", 14);
        Button d1 = a.dugme("", () -> shizukuAdimi(a));
        TextView adim2 = a.metin("", 14);
        Button d2 = a.dugme("İzni ver", () -> a.startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.getPackageName()))));
        TextView adim3 = a.metin("", 14);
        Button d3 = a.dugme("İzni ver", () -> a.startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        TextView not = a.metin("3. adım isteğe bağlı: izin verilmezse panel her uygulamada görünür "
                + "(hızlı ayarlardaki \"Kalem paneli\" kutucuğuyla kapatabilirsin).", 12);
        not.setAlpha(0.65f);
        for (android.view.View v : new android.view.View[]{adim1, d1, adim2, d2, adim3, d3, not}) kart.addView(v);

        Runnable yenile = () -> {
            boolean yuklu = yuklu(a), calisiyor = ShizukuGirdi.calisiyor(), izin = ShizukuGirdi.izinVar();
            boolean ustte = Settings.canDrawOverlays(a);
            boolean kullanim = PanelService.kullanimIzni(a);

            adim1.setText((izin ? "✓ " : "1. ") + (!yuklu ? "Shizuku'yu yükle (Play Store, ücretsiz)"
                    : !calisiyor ? "Shizuku'yu başlat (Kablosuz hata ayıklama ile)"
                    : !izin ? "Kalem Kaydır'a Shizuku izni ver" : "Shizuku hazır"));
            d1.setText(!yuklu ? "Play Store'da aç" : !calisiyor ? "Shizuku'yu aç" : "İzin ver");
            d1.setVisibility(izin ? android.view.View.GONE : android.view.View.VISIBLE);

            adim2.setText((ustte ? "✓ " : "2. ") + "Diğer uygulamaların üzerinde gösterme izni");
            d2.setVisibility(ustte ? android.view.View.GONE : android.view.View.VISIBLE);

            adim3.setText((kullanim ? "✓ " : "3. ") + "Kullanım erişimi (panel sadece TikTok vb.'de görünsün)");
            d3.setVisibility(kullanim ? android.view.View.GONE : android.view.View.VISIBLE);

            boolean hazir = izin && ustte;
            baslik.setText(hazir ? "✓ Hazır — TikTok'u açabilirsin" : "Kurulum (bir kez)");
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(a.dp(18));
            g.setColor(hazir ? 0x332E7D32 : 0x33F9A825);
            kart.setBackground(g);
            PanelService.guncelle(a);
        };
        yenileRef = new WeakReference<>(yenile);
        if (!dinliyor) {
            dinliyor = true;
            Shizuku.addBinderReceivedListenerSticky(Mod::yenile);
            Shizuku.addBinderDeadListener(Mod::yenile);
            Shizuku.addRequestPermissionResultListener((kod, sonuc) -> yenile());
        }
        return yenile;
    }

    private static void yenile() {
        Runnable r = yenileRef.get();
        if (r != null) new android.os.Handler(android.os.Looper.getMainLooper()).post(r);
    }

    private static void shizukuAdimi(MainActivity a) {
        if (!yuklu(a)) {
            try {
                a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + ShizukuGirdi.PAKET)));
            } catch (Exception e) {
                a.startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=" + ShizukuGirdi.PAKET)));
            }
        } else if (!ShizukuGirdi.calisiyor()) {
            Intent i = a.getPackageManager().getLaunchIntentForPackage(ShizukuGirdi.PAKET);
            if (i != null) a.startActivity(i);
        } else if (!ShizukuGirdi.izinVar()) {
            try { Shizuku.requestPermission(7); } catch (Throwable ignored) {}
        }
    }

    private static boolean yuklu(Context c) {
        try {
            c.getPackageManager().getPackageInfo(ShizukuGirdi.PAKET, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    static void panelDegisti(Context c) { PanelService.guncelle(c); }

    private Mod() {}
}
