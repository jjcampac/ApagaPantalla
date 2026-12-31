package es.julio.apaga;

import android.app.Activity;
import android.app.StatusBarManager;
import android.content.ComponentName;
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
        permiso.setOnClickListener(v -> { if (Shizuku.pingBinder()) Shizuku.requestPermission(1); });
        Button off = new Button(this);
        off.setText("Apagar pantalla");
        off.setOnClickListener(v -> Apagar.ahora(getApplicationContext()));
        Button auto = new Button(this);
        auto.setText("Activar modo automático");
        auto.setOnClickListener(v -> Apagar.ejecutar(getApplicationContext(), true));
        Button tile = new Button(this);
        tile.setText("Añadir a ajustes rápidos");
        tile.setOnClickListener(v -> pedirTile());
        l.addView(permiso);
        l.addView(auto);
        l.addView(off);
        l.addView(tile);
        setContentView(l);
    }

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
