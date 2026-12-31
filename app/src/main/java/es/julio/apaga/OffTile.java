package es.julio.apaga;

import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class OffTile extends TileService {
    private static final String PREFS = "apaga_prefs";
    private static final String KEY_ACTIVE = "tile_active";

    @Override
    public void onClick() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean currentlyActive = prefs.getBoolean(KEY_ACTIVE, false);

        if (currentlyActive) {
            // Desactivar: restaurar estado normal
            apagarTile(false);
        } else {
            // Activar: apagar pantalla
            Apagar.ahora(getApplicationContext());
            apagarTile(true);
        }
    }

    private void apagarTile(boolean active) {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_ACTIVE, active).apply();

        // Actualizar estado visual del tile
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            tile.setIcon(Icon.createWithResource(getApplicationContext(),
                    active ? R.drawable.ic_tile_power_on : R.drawable.ic_tile_power_off));
            tile.setLabel(active ? "Pantalla: APAGADA" : "Apagar pantalla");
            tile.updateTile();
        }
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        // Sincronizar estado del tile cuando se abre el panel
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean active = prefs.getBoolean(KEY_ACTIVE, false);
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            tile.setIcon(Icon.createWithResource(getApplicationContext(),
                    active ? R.drawable.ic_tile_power_on : R.drawable.ic_tile_power_off));
            tile.setLabel(active ? "Pantalla: APAGADA" : "Apagar pantalla");
            tile.updateTile();
        }
    }
}
