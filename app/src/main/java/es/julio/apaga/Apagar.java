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
    private static final String KEY_AUTO_MODE = "auto_mode";

    static void ahora(Context c) { ejecutar(c, false); }

    private static Shizuku.UserServiceArgs args(Context c) {
        return new Shizuku.UserServiceArgs(
                new ComponentName(c.getPackageName(), ScreenService.class.getName()))
            .daemon(true).processNameSuffix("screen").version(4);
    }

    private static boolean listo(Context c) {
        if (!Shizuku.pingBinder()) { aviso(c, "Shizuku no está en ejecución"); return false; }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            aviso(c, "Abre la aplicación y concede el permiso"); return false;
        }
        return true;
    }

    static void ejecutar(Context c, boolean auto) {
        if (!listo(c)) return;
        Shizuku.bindUserService(args(c), new ServiceConnection() {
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
        if (!listo(c)) return;
        Shizuku.bindUserService(args(c), new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName n, IBinder b) {
                try {
                    IScreen s = IScreen.Stub.asInterface(b);
                    s.stopAuto();
                }
                catch (Exception e) { aviso(c, e.toString()); }
            }
            @Override public void onServiceDisconnected(ComponentName n) { }
        });
    }

    /** Alinea el estado del servicio con la preferencia guardada (arranque de la app). */
    static void sincronizarAuto(Context c) {
        try {
            if (!Shizuku.pingBinder()) return;
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return;
            boolean autoOn = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getBoolean(KEY_AUTO_MODE, false);
            Shizuku.bindUserService(args(c), new ServiceConnection() {
                @Override public void onServiceConnected(ComponentName n, IBinder b) {
                    try {
                        IScreen s = IScreen.Stub.asInterface(b);
                        if (autoOn) s.auto(); else s.stopAuto();
                    }
                    catch (Exception ignored) { }
                }
                @Override public void onServiceDisconnected(ComponentName n) { }
            });
        } catch (Exception ignored) { }
    }

    private static void aviso(Context c, String t) { Toast.makeText(c, t, Toast.LENGTH_LONG).show(); }
}
