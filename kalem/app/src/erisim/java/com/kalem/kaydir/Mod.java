package com.kalem.kaydir;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Erişilebilirlik sürümüne özel kurulum kartı. */
final class Mod {
    static final boolean TUSLAR = true; // ses / medya tuşu desteği var

    static Runnable kartKur(MainActivity a, LinearLayout kart) {
        TextView durum = a.metin("", 16);
        durum.setTypeface(Typeface.DEFAULT_BOLD);
        kart.addView(durum);
        Button servis = a.dugme("Erişilebilirlik ayarlarını aç",
                () -> a.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        kart.addView(servis);
        TextView ipucu = a.metin("Ayarlar'da \"Yüklü uygulamalar → Kalem Kaydır\" yolunu izleyip aç.\n"
                + "\"Kısıtlanmış ayar\" uyarısı çıkarsa: aşağıdaki düğme → sağ üstteki ⋮ → "
                + "\"Kısıtlanmış ayarlara izin ver\", sonra tekrar dene.", 13);
        ipucu.setAlpha(0.75f);
        kart.addView(ipucu);
        kart.addView(a.dugme("Uygulama bilgisi", () -> a.startActivity(new Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName())))));
        return () -> {
            boolean acik = servisAcik(a);
            durum.setText(acik ? "✓ Servis açık" : "✗ Servis kapalı — kaydırma için aç");
            arka(a, kart, acik);
            servis.setText(acik ? "Erişilebilirlik ayarları" : "Erişilebilirlik ayarlarını aç");
        };
    }

    static void panelDegisti(Context c) {} // servis tercihleri kendisi dinliyor

    static void arka(MainActivity a, LinearLayout kart, boolean iyi) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(a.dp(18));
        g.setColor(iyi ? 0x332E7D32 : 0x33C62828);
        kart.setBackground(g);
    }

    private static boolean servisAcik(Context c) {
        if (KaydirService.calisiyor()) return true;
        String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (s == null) return false;
        ComponentName ben = new ComponentName(c, KaydirService.class);
        TextUtils.SimpleStringSplitter bol = new TextUtils.SimpleStringSplitter(':');
        bol.setString(s);
        for (String p : bol) if (ben.equals(ComponentName.unflattenFromString(p))) return true;
        return false;
    }

    private Mod() {}
}
