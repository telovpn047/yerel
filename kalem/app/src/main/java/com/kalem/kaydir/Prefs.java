package com.kalem.kaydir;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Ayarlar ve varsayılan değerler tek yerde. */
final class Prefs {
    static final String PANEL = "panel";      // paneli göster
    static final String HOVER = "hover";      // kalem yaklaşınca tetikle
    static final String HOVER_MS = "hoverMs"; // bekleme süresi
    static final String LIKE = "like";        // ♥ düğmesi
    static final String VOLUME = "volume";    // ses tuşları
    static final String KEYS = "keys";        // medya / sayfa / ok tuşları
    static final String ALL_APPS = "allApps"; // her uygulamada
    static final String APPS = "apps";        // seçili uygulamalar
    static final String SIZE = "size";        // panel boyutu %
    static final String ALPHA = "alpha";      // görünürlük %
    static final String SPEED = "speed";      // kaydırma süresi ms
    static final String DISTANCE = "distance"; // kaydırma mesafesi % (ekran yüksekliği)
    static final String X = "x", Y = "y", COLLAPSED = "collapsed";

    static final Set<String> VARSAYILAN_UYGULAMALAR = new HashSet<>(Arrays.asList(
            "com.zhiliaoapp.musically",      // TikTok
            "com.ss.android.ugc.trill",      // TikTok (bazı bölgeler)
            "com.zhiliaoapp.musically.go",   // TikTok Lite
            "com.ss.android.ugc.tiktok.lite",
            "com.instagram.android",         // Instagram Reels
            "com.google.android.youtube",    // YouTube Shorts
            "com.facebook.katana",           // Facebook Reels
            "com.snapchat.android",
            "com.kwai.video",                // Kwai
            "video.like",                    // Likee
            "com.pinterest"
    ));

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE);
    }

    static boolean b(SharedPreferences sp, String k) {
        switch (k) {
            case PANEL: case HOVER: case LIKE: case KEYS: return sp.getBoolean(k, true);
            default: return sp.getBoolean(k, false);
        }
    }

    static int i(SharedPreferences sp, String k) {
        switch (k) {
            case HOVER_MS: return sp.getInt(k, 450);
            case SIZE: return sp.getInt(k, 100);
            case ALPHA: return sp.getInt(k, 80);
            case SPEED: return sp.getInt(k, 220);
            case DISTANCE: return sp.getInt(k, 45);
            case X: case Y: return sp.getInt(k, -1);
            default: return sp.getInt(k, 0);
        }
    }

    static Set<String> apps(SharedPreferences sp) {
        return new HashSet<>(sp.getStringSet(APPS, VARSAYILAN_UYGULAMALAR));
    }

    private Prefs() {}
}
