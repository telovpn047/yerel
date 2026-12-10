package com.kalem.kaydir;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Ekranda yüzen ▲ ♥ ▼ paneli. Hareketin nasıl yapılacağını bilmez; {@link Eylem}'e bırakır.
 * Tetikleme: dokunma, S Pen ucunu düğme üzerinde bekletme (hover), havadayken yan tuş.
 */
final class Panel {

    static final int SONRAKI = 1, ONCEKI = 2, BEGEN = 3;

    interface Eylem { void yap(int islem); }

    private final Context c;
    private final WindowManager wm;
    private final int pencereTipi;
    private final SharedPreferences sp;
    private final Eylem eylem;
    private final Handler h = new Handler(Looper.getMainLooper());

    private LinearLayout panel;
    private WindowManager.LayoutParams lp;
    private boolean ekli, istenen;
    private final View[] dugmeler = new View[3];
    private TextView tutamak;

    private Runnable bekleyen;
    private View atesEden; // tetiklendi; kalem çıkana kadar tekrar etme

    Panel(Context c, int pencereTipi, Eylem eylem) {
        this.c = c;
        this.wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        this.pencereTipi = pencereTipi;
        this.sp = Prefs.get(c);
        this.eylem = eylem;
    }

    @SuppressWarnings("deprecation")
    static Rect ekran(Context c) {
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        if (Build.VERSION.SDK_INT >= 30) return wm.getCurrentWindowMetrics().getBounds();
        DisplayMetrics dm = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        return new Rect(0, 0, dm.widthPixels, dm.heightPixels);
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    /** Ayarlardan paneli (yeniden) oluşturur; görünürlük korunur. */
    void kur() {
        boolean goster = istenen;
        kaldir();
        istenen = goster;
        float s = Prefs.i(sp, Prefs.SIZE) / 100f;
        int boy = dp(54 * s);

        panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(4 * s), dp(2 * s), dp(4 * s), dp(6 * s));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xE6181826);
        bg.setCornerRadius(boy / 2f + dp(4 * s));
        bg.setStroke(dp(1), 0x40FFFFFF);
        panel.setBackground(bg);
        panel.setAlpha(Prefs.i(sp, Prefs.ALPHA) / 100f);

        tutamak = new TextView(c);
        tutamak.setTextColor(0xB3FFFFFF);
        tutamak.setTextSize(TypedValue.COMPLEX_UNIT_PX, dp(11 * s));
        tutamak.setGravity(Gravity.CENTER);
        tutamak.setOnTouchListener(new Surukle());
        panel.addView(tutamak, new LinearLayout.LayoutParams(boy, dp(22 * s)));

        dugmeler[0] = dugme("▲", ONCEKI, boy, s);
        dugmeler[1] = Prefs.b(sp, Prefs.LIKE) ? dugme("♥", BEGEN, boy, s) : null;
        dugmeler[2] = dugme("▼", SONRAKI, boy, s);
        for (View v : dugmeler) if (v != null) panel.addView(v);

        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                pencereTipi,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        Rect e = ekran(c);
        int x = Prefs.i(sp, Prefs.X), y = Prefs.i(sp, Prefs.Y);
        int genislik = boy + dp(8 * s);
        lp.x = x < 0 ? e.width() - genislik - dp(6) : Math.min(x, e.width() - genislik);
        lp.y = y < 0 ? Math.round(e.height() * 0.38f) : Math.min(y, e.height() - dp(60));

        daralt(sp.getBoolean(Prefs.COLLAPSED, false));
        goster(goster);
    }

    void goster(boolean g) {
        istenen = g;
        if (panel == null) return;
        if (g && !ekli) {
            try { wm.addView(panel, lp); ekli = true; } catch (Exception ignored) {}
        } else if (!g && ekli) {
            pencereyiKaldir();
        }
    }

    void kaldir() {
        iptal();
        atesEden = null;
        pencereyiKaldir();
        panel = null;
        istenen = false;
    }

    private void pencereyiKaldir() {
        if (ekli && panel != null) {
            try { wm.removeView(panel); } catch (Exception ignored) {}
        }
        ekli = false;
    }

    private void tetikle(int islem, View v) {
        eylem.yap(islem);
        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        renk(v, 0xFF5B4BFF);
        h.postDelayed(() -> renk(v, v == atesEden ? 0x805B4BFF : 0x26FFFFFF), 180);
    }

    private TextView dugme(String yazi, int islem, int boy, float s) {
        TextView t = new TextView(c);
        t.setText(yazi);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, dp(22 * s));
        t.setGravity(Gravity.CENTER);
        t.setHapticFeedbackEnabled(true);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0x26FFFFFF);
        t.setBackground(g);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(boy, boy);
        p.topMargin = dp(4 * s);
        t.setLayoutParams(p);
        t.setOnClickListener(v -> tetikle(islem, v));
        t.setOnHoverListener((v, e) -> hover(v, e, islem));
        return t;
    }

    private void renk(View v, int r) {
        if (v.getBackground() instanceof GradientDrawable)
            ((GradientDrawable) v.getBackground()).setColor(r);
    }

    /** S Pen ucu düğmenin üstünde (dokunmadan) bekletilince tetikle. */
    private boolean hover(View v, MotionEvent e, int islem) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_HOVER_ENTER:
                iptal();
                if (Prefs.b(sp, Prefs.HOVER) && atesEden != v) {
                    renk(v, 0x595B4BFF);
                    bekleyen = () -> { bekleyen = null; atesEden = v; tetikle(islem, v); };
                    h.postDelayed(bekleyen, Prefs.i(sp, Prefs.HOVER_MS));
                }
                return true;
            case MotionEvent.ACTION_HOVER_MOVE:
                // kalem havadayken yan tuşa basıldı: beklemeden tetikle
                if ((e.getButtonState() & MotionEvent.BUTTON_STYLUS_PRIMARY) != 0 && atesEden != v) {
                    iptal();
                    atesEden = v;
                    tetikle(islem, v);
                }
                return true;
            case MotionEvent.ACTION_HOVER_EXIT:
                iptal();
                if (atesEden == v) atesEden = null;
                renk(v, 0x26FFFFFF);
                return true;
        }
        return false;
    }

    private void iptal() {
        if (bekleyen != null) { h.removeCallbacks(bekleyen); bekleyen = null; }
    }

    private void daralt(boolean dar) {
        for (View v : dugmeler) if (v != null) v.setVisibility(dar ? View.GONE : View.VISIBLE);
        if (tutamak != null) tutamak.setText(dar ? "▴▾" : "• • •");
    }

    /** Tutamaktan sürükle: taşı. Uzun bas: küçült / büyüt. Küçükken dokun: büyüt. */
    private class Surukle implements View.OnTouchListener {
        float sx, sy;
        int ox, oy;
        boolean tasindi, uzunBasildi;
        final Runnable uzun = () -> {
            uzunBasildi = true;
            boolean dar = !sp.getBoolean(Prefs.COLLAPSED, false);
            sp.edit().putBoolean(Prefs.COLLAPSED, dar).apply();
            daralt(dar);
            if (tutamak != null) tutamak.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        };

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    sx = e.getRawX(); sy = e.getRawY();
                    ox = lp.x; oy = lp.y;
                    tasindi = false; uzunBasildi = false;
                    h.postDelayed(uzun, 550);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - sx, dy = e.getRawY() - sy;
                    if (!tasindi && Math.hypot(dx, dy) > dp(8)) {
                        tasindi = true;
                        h.removeCallbacks(uzun);
                    }
                    if (tasindi && ekli) {
                        lp.x = Math.max(0, ox + Math.round(dx));
                        lp.y = Math.max(0, oy + Math.round(dy));
                        try { wm.updateViewLayout(panel, lp); } catch (Exception ignored) {}
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    h.removeCallbacks(uzun);
                    if (tasindi) {
                        sp.edit().putInt(Prefs.X, lp.x).putInt(Prefs.Y, lp.y).apply();
                    } else if (!uzunBasildi && e.getActionMasked() == MotionEvent.ACTION_UP
                            && sp.getBoolean(Prefs.COLLAPSED, false)) {
                        sp.edit().putBoolean(Prefs.COLLAPSED, false).apply();
                        daralt(false);
                    }
                    return true;
            }
            return false;
        }
    }

    // ------------------------------------------------------------ ortak yardımcılar

    /** Ön uygulama "panel görünsün" listesinde mi? */
    static boolean uygun(Context c, SharedPreferences sp, String paket) {
        if (paket == null || paket.isEmpty() || paket.equals(c.getPackageName())) return false;
        if (Prefs.b(sp, Prefs.ALL_APPS)) return true;
        return Prefs.apps(sp).contains(paket);
    }

    /** Bildirim paneli, klavye vb. ön uygulamayı değiştirmez. */
    static boolean yoksay(String p) {
        return p.equals("com.android.systemui") || p.contains("inputmethod")
                || p.contains("honeyboard") || p.contains("keyboard")
                || p.equals("com.samsung.android.service.aircommand")
                || p.equals("com.samsung.android.app.smartcapture");
    }
}
