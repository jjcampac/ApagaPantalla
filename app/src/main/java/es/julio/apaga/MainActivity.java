package es.julio.apaga;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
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
        l.addView(permiso);
        l.addView(auto);
        l.addView(off);
        setContentView(l);
    }
}
