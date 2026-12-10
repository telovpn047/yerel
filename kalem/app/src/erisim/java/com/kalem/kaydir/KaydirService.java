package com.kalem.kaydir;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Path;
import android.graphics.Rect;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/** Erişilebilirlik sürümü: hareketi dispatchGesture ile yapar, ses/medya tuşlarını da yakalar. */
public class KaydirService extends AccessibilityService
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static KaydirService calisan;

    private SharedPreferences sp;
    private Panel panel;
    private String onPaket = "";

    static boolean calisiyor() { return calisan != null; }

    @Override
    protected void onServiceConnected() {
        calisan = this;
        sp = Prefs.get(this);
        sp.registerOnSharedPreferenceChangeListener(this);
        panel = new Panel(this, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, this::yap);
        panel.kur();
        gorunurluk();
    }

    @Override public boolean onUnbind(Intent i) { kapat(); return super.onUnbind(i); }
    @Override public void onDestroy() { kapat(); super.onDestroy(); }
    @Override public void onInterrupt() {}

    private void kapat() {
        if (sp != null) sp.unregisterOnSharedPreferenceChangeListener(this);
        if (panel != null) panel.kaldir();
        calisan = null;
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences s, String k) {
        if (panel == null) return;
        if (k != null) switch (k) {
            case Prefs.X: case Prefs.Y: case Prefs.COLLAPSED: return;
            case Prefs.APPS: case Prefs.ALL_APPS: case Prefs.PANEL: gorunurluk(); return;
        }
        panel.kur();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || e.getPackageName() == null) return;
        String pk = e.getPackageName().toString();
        if (Panel.yoksay(pk) || pk.equals(onPaket)) return;
        onPaket = pk;
        gorunurluk();
    }

    private boolean aktif() { return Panel.uygun(this, sp, onPaket); }

    private void gorunurluk() {
        if (panel != null) panel.goster(Prefs.b(sp, Prefs.PANEL) && aktif());
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        if (sp == null) return false;
        int islem = 0;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_VOLUME_DOWN:
                if (Prefs.b(sp, Prefs.VOLUME)) islem = Panel.SONRAKI; break;
            case KeyEvent.KEYCODE_VOLUME_UP:
                if (Prefs.b(sp, Prefs.VOLUME)) islem = Panel.ONCEKI; break;
            case KeyEvent.KEYCODE_MEDIA_NEXT:
            case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
            case KeyEvent.KEYCODE_PAGE_DOWN:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (Prefs.b(sp, Prefs.KEYS)) islem = Panel.SONRAKI; break;
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
            case KeyEvent.KEYCODE_MEDIA_REWIND:
            case KeyEvent.KEYCODE_PAGE_UP:
            case KeyEvent.KEYCODE_DPAD_UP:
                if (Prefs.b(sp, Prefs.KEYS)) islem = Panel.ONCEKI; break;
        }
        if (islem == 0 || !aktif()) return false;
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) yap(islem);
        return true; // tuşu tüket (ses değişmesin)
    }

    void yap(int islem) {
        Rect ekran = Panel.ekran(this);
        float w = ekran.width(), hh = ekran.height();
        GestureDescription.Builder b = new GestureDescription.Builder();
        if (islem == Panel.BEGEN) {
            for (int i = 0; i < 2; i++) {
                Path p = new Path();
                p.moveTo(w * 0.5f, hh * 0.45f);
                b.addStroke(new GestureDescription.StrokeDescription(p, i * 110L, 40));
            }
        } else {
            float mesafe = hh * Prefs.i(sp, Prefs.DISTANCE) / 100f;
            float x = w * 0.5f, alt = hh * 0.5f + mesafe / 2f, ust = hh * 0.5f - mesafe / 2f;
            Path p = new Path();
            if (islem == Panel.SONRAKI) { p.moveTo(x, alt); p.lineTo(x, ust); }
            else { p.moveTo(x, ust); p.lineTo(x, alt); }
            b.addStroke(new GestureDescription.StrokeDescription(p, 0, Prefs.i(sp, Prefs.SPEED)));
        }
        dispatchGesture(b.build(), null, null);
    }
}
