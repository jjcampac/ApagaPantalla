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
        boolean active = prefs.getBoolean(KEY_ACTIVE, false);

        // Alternar estado y sincronizar la vigilancia con la preferencia
        actualizarTile(!active);
        Apagar.sincronizarModo(getApplicationContext());
    }

    @Override
    public void onTileAdded() {
        super.onTileAdded();
        // Estado inicial al añadir el tile: desactivado
        actualizarTile(false);
    }

    @Override
    public void onTileRemoved() {
        super.onTileRemoved();
        // Al quitar el tile del panel se detiene la vigilancia
        actualizarTile(false);
        Apagar.sincronizarModo(getApplicationContext());
    }

    private void actualizarTile(boolean active) {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        prefs.edit().putBoolean(KEY_ACTIVE, active).apply();

        Tile tile = getQsTile();
        if (tile != null) {
            tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            tile.setIcon(Icon.createWithResource(getApplicationContext(),
                    active ? R.drawable.ic_tile_power_on : R.drawable.ic_tile_power_off));
            tile.setLabel(active ? "Auto apagado: ON" : "Auto apagado: OFF");
            tile.updateTile();
        }
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        // Sincronizar el estado visual del tile cuando se abre el panel
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean active = prefs.getBoolean(KEY_ACTIVE, false);
        Tile tile = getQsTile();
        if (tile != null) {
            tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            tile.setIcon(Icon.createWithResource(getApplicationContext(),
                    active ? R.drawable.ic_tile_power_on : R.drawable.ic_tile_power_off));
            tile.setLabel(active ? "Auto apagado: ON" : "Auto apagado: OFF");
            tile.updateTile();
        }
        // Asegura que el servicio esté vigilando si el tile está ON (p. ej. tras reinicio del daemon)
        Apagar.sincronizarModo(getApplicationContext());
    }
}
