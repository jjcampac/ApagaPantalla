package es.julio.apaga;

import android.app.Activity;
import android.app.StatusBarManager;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        Button permiso = new Button(this);
        permiso.setText("Conceder permiso de Shizuku");
        permiso.setOnClickListener(v -> {
            if (!Shizuku.pingBinder()) { aviso("Shizuku no está en ejecución"); return; }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                aviso("Ya tienes el permiso de Shizuku concedido"); return;
            }
            Shizuku.requestPermission(1);
        });
        Button off = new Button(this);
        off.setText("Apagar pantalla");
        off.setOnClickListener(v -> Apagar.ahora(getApplicationContext()));
        Button auto = new Button(this);
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        auto.setText(prefs.getBoolean(KEY_AUTO_MODE, false) ? "Desactivar modo automático" : "Activar modo automático");
        auto.setOnClickListener(v -> {
            if (!Shizuku.pingBinder()) { aviso("Shizuku no está en ejecución"); return; }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                aviso("Abre la aplicación y concede el permiso"); return;
            }
            boolean active = prefs.getBoolean(KEY_AUTO_MODE, false);
            if (active) {
                prefs.edit().putBoolean(KEY_AUTO_MODE, false).apply();
                auto.setText("Activar modo automático");
                Apagar.detenerAuto(getApplicationContext());
                aviso("Modo automático desactivado");
            } else {
                prefs.edit().putBoolean(KEY_AUTO_MODE, true).apply();
                auto.setText("Desactivar modo automático");
                Apagar.ejecutar(getApplicationContext(), true);
            }
        });
        Button tile = new Button(this);
        tile.setText("Añadir a ajustes rápidos");
        tile.setOnClickListener(v -> pedirTile());
        l.addView(permiso);
        l.addView(auto);
        l.addView(off);
        l.addView(tile);
        setContentView(l);
        // Alinea el servicio con la preferencia guardada (por si el daemon se reinició)
        Apagar.sincronizarAuto(getApplicationContext());
    }

    private static final String PREFS = "apaga_prefs";
    private static final String KEY_AUTO_MODE = "auto_mode";

    private void aviso(String t) { Toast.makeText(getApplicationContext(), t, Toast.LENGTH_LONG).show(); }

    private void pedirTile() {
        // API 33+: pide al sistema que muestre un diálogo para añadir el tile
        StatusBarManager sbm = getSystemService(StatusBarManager.class);
        if (sbm == null) {
            Toast.makeText(getApplicationContext(), "StatusBar no disponible", Toast.LENGTH_LONG).show();
            return;
        }
        sbm.requestAddTileService(
                new ComponentName(this, OffTile.class),
                "Apagar pantalla",
                Icon.createWithResource(this, R.drawable.ic_tile_power_off),
                getMainExecutor(),
                result -> {
                    String msg;
                    switch (result) {
                        case StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED:
                            msg = "Tile añadido a ajustes rápidos"; break;
                        case StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED:
                            msg = "El tile ya estaba añadido"; break;
                        case StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED:
                            msg = "Tile no añadido"; break;
                        default:
                            msg = "No se pudo añadir el tile (código " + result + ")"; break;
                    }
                    Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_LONG).show();
                });
    }
}
