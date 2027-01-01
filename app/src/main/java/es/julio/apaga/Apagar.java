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
    private static final String OLD_SUFFIX = "screen";
    private static final String SUFFIX = "screen2";
    private static final int VERSION = 11;
    private static boolean oldDaemonKilled = false;

    /**
     * Mata el daemon antiguo (sufijo "screen") que pudo quedar vivo con código
     * viejo. Su destroy() usa el mismo transaction id en todas las versiones.
     */
    static void matarDaemonAntiguo(Context c) {
        if (oldDaemonKilled) return;
        oldDaemonKilled = true;
        try {
            if (!Shizuku.pingBinder()) return;
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return;
            Shizuku.bindUserService(args(c, OLD_SUFFIX), new ServiceConnection() {
                @Override public void onServiceConnected(ComponentName n, IBinder b) {
                    try { IScreen.Stub.asInterface(b).destroy(); } catch (Exception ignored) { }
                }
                @Override public void onServiceDisconnected(ComponentName n) { }
            });
        } catch (Exception ignored) { }
    }

    static void ahora(Context c) {
        matarDaemonAntiguo(c);
        if (!listo(c)) return;
        bind(c, s -> s.off());
    }

    static void activarModo(Context c) {
        matarDaemonAntiguo(c);
        if (!listo(c)) return;
        bind(c, s -> s.watch());
    }

    static void desactivarModo(Context c) {
        matarDaemonAntiguo(c);
        if (!listo(c)) return;
        bind(c, s -> s.stopWatch());
    }

    /** Alinea la vigilancia del servicio con la preferencia del tile (arranque). */
    static void sincronizarModo(Context c) {
        matarDaemonAntiguo(c);
        try {
            if (!Shizuku.pingBinder()) return;
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return;
            boolean on = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getBoolean(KEY_ACTIVE, false);
            bind(c, s -> { if (on) s.watch(); else s.stopWatch(); });
        } catch (Exception ignored) { }
    }

    private interface Accion { void on(IScreen s) throws Exception; }

    private static void bind(Context c, Accion accion) {
        Shizuku.bindUserService(args(c, SUFFIX), new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName n, IBinder b) {
                try {
                    accion.on(IScreen.Stub.asInterface(b));
                }
                catch (Exception e) { aviso(c, e.toString()); }
            }
            @Override public void onServiceDisconnected(ComponentName n) { }
        });
    }

    private static Shizuku.UserServiceArgs args(Context c, String suffix) {
        return new Shizuku.UserServiceArgs(
                new ComponentName(c.getPackageName(), ScreenService.class.getName()))
            .daemon(true).processNameSuffix(suffix).version(VERSION);
    }

    private static boolean listo(Context c) {
        if (!Shizuku.pingBinder()) { aviso(c, "Shizuku no está en ejecución"); return false; }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            aviso(c, "Abre la aplicación y concede el permiso"); return false;
        }
        return true;
    }

    private static void aviso(Context c, String t) { Toast.makeText(c, t, Toast.LENGTH_LONG).show(); }
}
