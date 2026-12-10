package com.kalem.kaydir;

import android.content.SharedPreferences;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Hızlı ayarlar kutucuğu: paneli aç / kapat. */
public class PanelTile extends TileService {
    @Override public void onStartListening() { guncelle(); }

    @Override public void onClick() {
        SharedPreferences sp = Prefs.get(this);
        sp.edit().putBoolean(Prefs.PANEL, !Prefs.b(sp, Prefs.PANEL)).commit();
        Mod.panelDegisti(this);
        guncelle();
    }

    private void guncelle() {
        Tile t = getQsTile();
        if (t == null) return;
        boolean acik = Prefs.b(Prefs.get(this), Prefs.PANEL);
        t.setState(acik ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }
}
