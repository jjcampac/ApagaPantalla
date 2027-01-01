package es.julio.apaga;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

final class Apagar {
    private static final String PREFS = "apaga_prefs";
    private static final String KEY_ACTIVE = "tile_active";

    static void ahora(Context c) { ejecutar(c, false); }

    static void ejecutar(Context c, boolean auto) {
        if (!Shizuku.pingBinder()) { aviso(c, "Shizuku no está en ejecución"); return; }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            aviso(c, "Abre la aplicación y concede el permiso"); return;
        }
        Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(
                new ComponentName(c.getPackageName(), ScreenService.class.getName()))
            .daemon(true).processNameSuffix("screen").version(3);
        Shizuku.bindUserService(args, new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName n, IBinder b) {
                try {
                    IScreen s = IScreen.Stub.asInterface(b);
                    if (auto) { s.auto(); aviso(c, "Modo automático activado"); }
                    else {
                        s.off();
                        // Marcar tile como activo
                        SharedPreferences prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                        prefs.edit().putBoolean(KEY_ACTIVE, true).apply();
                    }
                }
                catch (Exception e) { aviso(c, e.toString()); }
            }
            @Override public void onServiceDisconnected(ComponentName n) { }
        });
    }

    static void detenerAuto(Context c) {
        if (!Shizuku.pingBinder()) { aviso(c, "Shizuku no está en ejecución"); return; }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            aviso(c, "Abre la aplicación y concede el permiso"); return;
        }
        Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(
                new ComponentName(c.getPackageName(), ScreenService.class.getName()))
            .daemon(true).processNameSuffix("screen").version(3);
        Shizuku.bindUserService(args, new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName n, IBinder b) {
                try {
                    IScreen s = IScreen.Stub.asInterface(b);
                    s.stopAuto();
                    // Marcar tile como inactivo
                    SharedPreferences prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                    prefs.edit().putBoolean(KEY_ACTIVE, false).apply();
                }
                catch (Exception e) { aviso(c, e.toString()); }
            }
            @Override public void onServiceDisconnected(ComponentName n) { }
        });
    }

    private static void aviso(Context c, String t) { Toast.makeText(c, t, Toast.LENGTH_LONG).show(); }
}
