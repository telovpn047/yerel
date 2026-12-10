package com.kalem.kaydir;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Path;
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
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Set;

/**
 * Ekranda yüzen ▲ ♥ ▼ paneli gösterir ve seçili uygulamada kaydırma hareketi yapar.
 * Tetikleme yolları:
 *  - S Pen (veya parmak) ile düğmeye dokunmak
 *  - S Pen ucunu düğmenin üzerinde tutmak (dokunmadan, "hover")
 *  - Kalem havadayken yan tuşa basmak (düğme üzerindeyken)
 *  - Ses tuşları / medya / sayfa / ok tuşları (isteğe bağlı)
 */
public class KaydirService extends AccessibilityService
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    static final int SONRAKI = 1, ONCEKI = 2, BEGEN = 3;

    private static KaydirService calisan;

    private final Handler h = new Handler(Looper.getMainLooper());
    private SharedPreferences sp;
    private WindowManager wm;

    private LinearLayout panel;
    private WindowManager.LayoutParams lp;
    private boolean ekli;
    private final View[] dugmeler = new View[3];
    private TextView tutamak;

    private String onPaket = "";
    private Set<String> uygulamalar;

    // hover durumu
    private Runnable bekleyen;
    private View atesEden; // tetiklendi, kalem çıkana kadar tekrar etme

    static boolean calisiyor() { return calisan != null; }

    // ------------------------------------------------------------ yaşam döngüsü

    @Override
    protected void onServiceConnected() {
        calisan = this;
        sp = Prefs.get(this);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        uygulamalar = Prefs.apps(sp);
        sp.registerOnSharedPreferenceChangeListener(this);
        kur();
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        kapat();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        kapat();
        super.onDestroy();
    }

    private void kapat() {
        if (sp != null) sp.unregisterOnSharedPreferenceChangeListener(this);
        kaldir();
        calisan = null;
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onSharedPreferenceChanged(SharedPreferences s, String k) {
        if (k == null) { kur(); return; }
        switch (k) {
            case Prefs.X: case Prefs.Y: case Prefs.COLLAPSED: return; // panel kendisi yazıyor
            case Prefs.APPS: case Prefs.ALL_APPS: case Prefs.PANEL:
                uygulamalar = Prefs.apps(sp);
                gorunurluk();
                return;
            default:
                kur();
        }
    }

    // ------------------------------------------------------------ hangi uygulama önde

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence p = e.getPackageName();
        if (p == null) return;
        String pk = p.toString();
        // Bildirim paneli, klavye vb. ön uygulamayı değiştirmez
        if (pk.equals("com.android.systemui") || pk.contains("inputmethod")
                || pk.contains("honeyboard") || pk.contains("keyboard")
                || pk.equals("com.samsung.android.service.aircommand")
                || pk.equals("com.samsung.android.app.smartcapture")) return;
        if (!pk.equals(onPaket)) {
            onPaket = pk;
            gorunurluk();
        }
    }

    private boolean aktif() {
        if (onPaket.isEmpty() || onPaket.equals(getPackageName())) return false;
        if (Prefs.b(sp, Prefs.ALL_APPS)) return true;
        return uygulamalar.contains(onPaket);
    }

    // ------------------------------------------------------------ tuşlar

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        if (sp == null) return false;
        int islem = 0;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_VOLUME_DOWN:
                if (Prefs.b(sp, Prefs.VOLUME)) islem = SONRAKI; break;
            case KeyEvent.KEYCODE_VOLUME_UP:
                if (Prefs.b(sp, Prefs.VOLUME)) islem = ONCEKI; break;
            case KeyEvent.KEYCODE_MEDIA_NEXT:
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
            case KeyEvent.KEYCODE_PAGE_DOWN:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (Prefs.b(sp, Prefs.KEYS)) islem = SONRAKI; break;
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
            case KeyEvent.KEYCODE_MEDIA_REWIND:
            case KeyEvent.KEYCODE_PAGE_UP:
            case KeyEvent.KEYCODE_DPAD_UP:
                if (Prefs.b(sp, Prefs.KEYS)) islem = ONCEKI; break;
        }
        if (islem == 0 || !aktif()) return false;
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) yap(islem, null);
        return true; // tuşu tüket (ses değişmesin)
    }

    // ------------------------------------------------------------ hareketler

    void yap(int islem, View kaynak) {
        Rect ekran = ekranBoyutu();
        float w = ekran.width(), hh = ekran.height();
        GestureDescription.Builder b = new GestureDescription.Builder();
        if (islem == BEGEN) {
            // ortaya hızlı çift dokunma
            for (int i = 0; i < 2; i++) {
                Path p = new Path();
                p.moveTo(w * 0.5f, hh * 0.45f);
                b.addStroke(new GestureDescription.StrokeDescription(p, i * 110L, 40));
            }
        } else {
            float mesafe = hh * Prefs.i(sp, Prefs.DISTANCE) / 100f;
            float orta = hh * 0.5f;
            float alt = orta + mesafe / 2f, ust = orta - mesafe / 2f;
            float x = w * 0.5f;
            Path p = new Path();
            if (islem == SONRAKI) { p.moveTo(x, alt); p.lineTo(x, ust); }
            else { p.moveTo(x, ust); p.lineTo(x, alt); }
            b.addStroke(new GestureDescription.StrokeDescription(p, 0, Prefs.i(sp, Prefs.SPEED)));
        }
        dispatchGesture(b.build(), null, null);
        if (kaynak != null) {
            kaynak.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            parla(kaynak);
        }
    }

    @SuppressWarnings("deprecation")
    private Rect ekranBoyutu() {
        if (Build.VERSION.SDK_INT >= 30) return wm.getCurrentWindowMetrics().getBounds();
        DisplayMetrics dm = new DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        return new Rect(0, 0, dm.widthPixels, dm.heightPixels);
    }

    // ------------------------------------------------------------ panel

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics()));
    }

    private void kur() {
        if (wm == null) return;
        kaldir();
        float s = Prefs.i(sp, Prefs.SIZE) / 100f;
        int boy = dp(54 * s);

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(4 * s), dp(2 * s), dp(4 * s), dp(6 * s));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xE6181826);
        bg.setCornerRadius(boy / 2f + dp(4 * s));
        bg.setStroke(dp(1), 0x40FFFFFF);
        panel.setBackground(bg);
        panel.setAlpha(Prefs.i(sp, Prefs.ALPHA) / 100f);

        tutamak = new TextView(this);
        tutamak.setText("• • •");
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
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        Rect ekran = ekranBoyutu();
        int x = Prefs.i(sp, Prefs.X), y = Prefs.i(sp, Prefs.Y);
        int genislik = boy + dp(8 * s);
        lp.x = x < 0 ? ekran.width() - genislik - dp(6) : Math.min(x, ekran.width() - genislik);
        lp.y = y < 0 ? Math.round(ekran.height() * 0.38f) : Math.min(y, ekran.height() - dp(60));

        daralt(sp.getBoolean(Prefs.COLLAPSED, false));
        gorunurluk();
    }

    private TextView dugme(String yazi, int islem, int boy, float s) {
        TextView t = new TextView(this);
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
        t.setOnClickListener(v -> yap(islem, v));
        t.setOnHoverListener((v, e) -> hover(v, e, islem));
        return t;
    }

    private void renk(View v, int c) {
        if (v.getBackground() instanceof GradientDrawable)
            ((GradientDrawable) v.getBackground()).setColor(c);
    }

    private void parla(View v) {
        renk(v, 0xFF5B4BFF);
        h.postDelayed(() -> renk(v, v == atesEden ? 0x805B4BFF : 0x26FFFFFF), 180);
    }

    /** S Pen ucu düğmenin üstünde (dokunmadan) bekletilince tetikle. */
    private boolean hover(View v, MotionEvent e, int islem) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_HOVER_ENTER:
                iptal();
                if (Prefs.b(sp, Prefs.HOVER) && atesEden != v) {
                    renk(v, 0x595B4BFF);
                    bekleyen = () -> { bekleyen = null; atesEden = v; yap(islem, v); };
                    h.postDelayed(bekleyen, Prefs.i(sp, Prefs.HOVER_MS));
                }
                return true;
            case MotionEvent.ACTION_HOVER_MOVE:
                // kalem havadayken yan tuşa basıldı: beklemeden tetikle
                if ((e.getButtonState() & MotionEvent.BUTTON_STYLUS_PRIMARY) != 0 && atesEden != v) {
                    iptal();
                    atesEden = v;
                    yap(islem, v);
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

    private void gorunurluk() {
        boolean goster = panel != null && Prefs.b(sp, Prefs.PANEL) && aktif();
        if (goster && !ekli) {
            try { wm.addView(panel, lp); ekli = true; } catch (Exception ignored) {}
        } else if (!goster && ekli) {
            kaldir0();
        }
    }

    private void kaldir() {
        iptal();
        atesEden = null;
        kaldir0();
        panel = null;
    }

    private void kaldir0() {
        if (ekli && panel != null) {
            try { wm.removeView(panel); } catch (Exception ignored) {}
        }
        ekli = false;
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
}
