package com.kalem.kaydir;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {

    private SharedPreferences sp;
    private LinearLayout kok;
    private TextView durum;
    private Button servisDugme, uygulamaDugme;
    private LinearLayout durumKart;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = Prefs.get(this);

        ScrollView sv = new ScrollView(this);
        kok = new LinearLayout(this);
        kok.setOrientation(LinearLayout.VERTICAL);
        kok.setPadding(dp(20), dp(28), dp(20), dp(32));
        sv.addView(kok);
        setContentView(sv);

        TextView baslik = metin("Kalem Kaydır", 28);
        baslik.setTypeface(Typeface.DEFAULT_BOLD);
        kok.addView(baslik);
        TextView alt = metin("S Pen ile TikTok, Reels ve Shorts'ta video kaydır.", 15);
        alt.setAlpha(0.7f);
        kok.addView(alt);

        // --- servis durumu
        durumKart = new LinearLayout(this);
        durumKart.setOrientation(LinearLayout.VERTICAL);
        durumKart.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(-1, -2);
        kp.topMargin = dp(20);
        kok.addView(durumKart, kp);
        durum = metin("", 16);
        durum.setTypeface(Typeface.DEFAULT_BOLD);
        durumKart.addView(durum);
        servisDugme = new Button(this);
        servisDugme.setText("Erişilebilirlik ayarlarını aç");
        servisDugme.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        durumKart.addView(servisDugme);
        TextView ipucu = metin("Ayarlar'da \"Yüklü uygulamalar → Kalem Kaydır\" yolunu izleyip aç.\n"
                + "\"Kısıtlanmış ayar\" uyarısı çıkarsa: aşağıdaki düğme → sağ üstteki ⋮ → "
                + "\"Kısıtlanmış ayarlara izin ver\", sonra tekrar dene.", 13);
        ipucu.setAlpha(0.75f);
        durumKart.addView(ipucu);
        Button bilgi = new Button(this);
        bilgi.setText("Uygulama bilgisi");
        bilgi.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName()))));
        durumKart.addView(bilgi);

        // --- panel
        bolum("Panel");
        anahtar(Prefs.PANEL, "Kaydırma panelini göster",
                "Hızlı ayarlara \"Kalem paneli\" kutucuğunu ekleyerek de açıp kapatabilirsin.");
        anahtar(Prefs.HOVER, "Kalemi yaklaştırınca kaydır",
                "Dokunmana gerek yok: kalem ucunu ▲ / ▼ üzerinde ekrana değdirmeden tut. "
                        + "Kalem havadayken yan tuşa basmak da anında kaydırır.");
        kaydirici(Prefs.HOVER_MS, "Yaklaştırma bekleme süresi", 150, 1500, 50, " ms");
        anahtar(Prefs.LIKE, "Beğen (♥) düğmesi", "Videonun ortasına çift dokunur.");
        kaydirici(Prefs.SIZE, "Panel boyutu", 60, 160, 10, "%");
        kaydirici(Prefs.ALPHA, "Panel görünürlüğü", 25, 100, 5, "%");

        // --- kaydırma
        bolum("Kaydırma");
        kaydirici(Prefs.SPEED, "Kaydırma süresi (kısa = hızlı)", 100, 500, 10, " ms");
        kaydirici(Prefs.DISTANCE, "Kaydırma mesafesi", 25, 70, 5, "%");
        anahtar(Prefs.VOLUME, "Ses tuşlarıyla kaydır",
                "Ses kısma = sonraki video, ses açma = önceki. Sadece seçili uygulamalarda; "
                        + "diğer yerlerde ses tuşları normal çalışır.");
        anahtar(Prefs.KEYS, "Medya / sayfa tuşlarıyla kaydır",
                "Bluetooth kumanda, klavye veya S Pen Air Actions'ın gönderdiği "
                        + "Sonraki/Önceki, Page Up/Down ve ok tuşları.");

        // --- uygulamalar
        bolum("Uygulamalar");
        anahtar(Prefs.ALL_APPS, "Her uygulamada göster", "Kapalıyken sadece seçtiğin uygulamalarda görünür.");
        uygulamaDugme = new Button(this);
        uygulamaDugme.setOnClickListener(v -> uygulamaSec());
        kok.addView(uygulamaDugme);
        Button sifirla = new Button(this);
        sifirla.setText("Panel konumunu sıfırla");
        sifirla.setOnClickListener(v -> sp.edit().remove(Prefs.X).remove(Prefs.Y)
                .remove(Prefs.COLLAPSED).putLong("sifirla", System.currentTimeMillis()).apply());
        kok.addView(sifirla);

        // --- yardım
        bolum("Nasıl kullanılır");
        TextView yardim = metin(
                "• ▼ sonraki video, ▲ önceki video, ♥ beğen.\n"
                        + "• Paneli taşımak için üstteki • • • kısmından sürükle.\n"
                        + "• • • • kısmına uzun basınca panel küçülür; küçükken dokununca açılır.\n"
                        + "• TikTok'u aç: panel kendiliğinden belirir, uygulamadan çıkınca kaybolur.\n"
                        + "• S Pen Air Actions: Ayarlar → Gelişmiş özellikler → S Pen → Air Actions. "
                        + "Medya için \"Sonraki / Önceki\" hareketleri tanımlıysa ve yukarıdaki "
                        + "medya tuşu seçeneği açıksa uzaktan da kaydırabilirsin (telefon modeline göre değişir).", 14);
        yardim.setLineSpacing(dp(3), 1f);
        kok.addView(yardim);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean acik = servisAcik();
        durum.setText(acik ? "✓ Servis açık" : "✗ Servis kapalı — kaydırma için aç");
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(18));
        g.setColor(acik ? 0x332E7D32 : 0x33C62828);
        durumKart.setBackground(g);
        servisDugme.setText(acik ? "Erişilebilirlik ayarları" : "Erişilebilirlik ayarlarını aç");
        uygulamaYazisi();
    }

    private boolean servisAcik() {
        if (KaydirService.calisiyor()) return true;
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (s == null) return false;
        ComponentName ben = new ComponentName(this, KaydirService.class);
        TextUtils.SimpleStringSplitter bol = new TextUtils.SimpleStringSplitter(':');
        bol.setString(s);
        for (String p : bol) {
            ComponentName c = ComponentName.unflattenFromString(p);
            if (ben.equals(c)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------ uygulama seçici

    private void uygulamaYazisi() {
        uygulamaDugme.setText("Uygulamaları seç (" + Prefs.apps(sp).size() + " seçili)");
    }

    private void uygulamaSec() {
        uygulamaDugme.setEnabled(false);
        new Thread(() -> {
            PackageManager pm = getPackageManager();
            Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> list = pm.queryIntentActivities(i, 0);
            Map<String, String> adlar = new HashMap<>();
            for (ResolveInfo r : list) {
                String p = r.activityInfo.packageName;
                if (p.equals(getPackageName())) continue;
                adlar.put(p, r.loadLabel(pm).toString());
            }
            Set<String> secili = Prefs.apps(sp);
            List<String> paketler = new ArrayList<>(adlar.keySet());
            Collator col = Collator.getInstance(Locale.forLanguageTag("tr"));
            // seçililer üstte, sonra alfabetik
            paketler.sort((a, b) -> {
                boolean sa = secili.contains(a), sb = secili.contains(b);
                if (sa != sb) return sa ? -1 : 1;
                return col.compare(adlar.get(a), adlar.get(b));
            });
            runOnUiThread(() -> {
                uygulamaDugme.setEnabled(true);
                if (isFinishing()) return;
                String[] etiket = new String[paketler.size()];
                boolean[] isaret = new boolean[paketler.size()];
                for (int k = 0; k < paketler.size(); k++) {
                    etiket[k] = adlar.get(paketler.get(k));
                    isaret[k] = secili.contains(paketler.get(k));
                }
                new AlertDialog.Builder(this)
                        .setTitle("Panel hangi uygulamalarda görünsün?")
                        .setMultiChoiceItems(etiket, isaret, (d, k, c) -> isaret[k] = c)
                        .setPositiveButton("Kaydet", (d, w) -> {
                            // yüklü olmayan ama listede olanları koru
                            Set<String> yeni = new HashSet<>();
                            for (String p : secili) if (!adlar.containsKey(p)) yeni.add(p);
                            for (int k = 0; k < paketler.size(); k++) if (isaret[k]) yeni.add(paketler.get(k));
                            sp.edit().putStringSet(Prefs.APPS, yeni).apply();
                            uygulamaYazisi();
                        })
                        .setNeutralButton("Varsayılan", (d, w) -> {
                            sp.edit().remove(Prefs.APPS).apply();
                            uygulamaYazisi();
                        })
                        .setNegativeButton("Vazgeç", null)
                        .show();
            });
        }).start();
    }

    // ------------------------------------------------------------ arayüz yardımcıları

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private TextView metin(String s, int boyut) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, boyut);
        return t;
    }

    private void bolum(String ad) {
        TextView t = metin(ad, 14);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(getColor(R.color.vurgu));
        t.setAllCaps(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(26);
        p.bottomMargin = dp(4);
        kok.addView(t, p);
    }

    private void anahtar(String k, String ad, String aciklama) {
        LinearLayout satir = new LinearLayout(this);
        satir.setOrientation(LinearLayout.VERTICAL);
        satir.setPadding(0, dp(8), 0, dp(8));
        Switch s = new Switch(this);
        s.setText(ad);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        s.setChecked(Prefs.b(sp, k));
        s.setOnCheckedChangeListener((v, c) -> sp.edit().putBoolean(k, c).apply());
        satir.addView(s);
        if (aciklama != null) {
            TextView a = metin(aciklama, 13);
            a.setAlpha(0.65f);
            a.setPadding(0, dp(2), dp(56), 0);
            satir.addView(a);
        }
        kok.addView(satir);
    }

    private void kaydirici(String k, String ad, int min, int max, int adim, String birim) {
        LinearLayout satir = new LinearLayout(this);
        satir.setOrientation(LinearLayout.VERTICAL);
        satir.setPadding(0, dp(8), 0, dp(4));
        TextView t = metin("", 16);
        satir.addView(t);
        SeekBar sb = new SeekBar(this);
        sb.setMax((max - min) / adim);
        int deger = Math.max(min, Math.min(max, Prefs.i(sp, k)));
        sb.setProgress((deger - min) / adim);
        t.setText(ad + ": " + deger + birim);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean u) {
                t.setText(ad + ": " + (min + p * adim) + birim);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                sp.edit().putInt(k, min + s.getProgress() * adim).apply();
            }
        });
        satir.addView(sb);
        kok.addView(satir);
    }
}
