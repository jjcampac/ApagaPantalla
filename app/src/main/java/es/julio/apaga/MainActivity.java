package es.julio.apaga;

import android.app.Activity;
import android.app.StatusBarManager;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout root = new FrameLayout(this);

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
        Button tile = new Button(this);
        tile.setText("Añadir a ajustes rápidos");
        tile.setOnClickListener(v -> pedirTile());
        l.addView(permiso);
        l.addView(off);
        l.addView(tile);
        root.addView(l, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Versión de la app, abajo a la derecha y en texto pequeño
        TextView version = new TextView(this);
        version.setText("v" + BuildConfig.VERSION_NAME);
        version.setTextSize(12);
        int m = (int) (8 * getResources().getDisplayMetrics().density);
        int mEnd = (int) (28 * getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams vlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END);
        // Más margen a la derecha y abajo para esquivar la curva de la pantalla
        vlp.setMargins(m, m, mEnd, mEnd);
        root.addView(version, vlp);

        setContentView(root);
        // Alinea la vigilancia del servicio con el estado guardado del tile
        Apagar.sincronizarModo(getApplicationContext());
    }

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
