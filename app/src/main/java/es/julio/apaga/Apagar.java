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
    private static final String KEY_DELAY = "delay_sec";
    private static final String KEY_DAEMON_SUFFIX = "daemon_suffix";
    // El sufijo depende del versionCode: cada versión usa un proceso/daemon nuevo,
    // garantizando que se ejecuta el código actual.
    private static final String SUFFIX = "screen" + BuildConfig.VERSION_CODE;
    private static boolean oldDaemonsKilled = false;

    /**
     * Mata cualquier daemon de versiones anteriores que pueda seguir vivo con
     * código viejo. Su destroy() usa el mismo transaction id en todas las versiones.
     */
    static void matarDaemonsAntiguos(Context c) {
        if (oldDaemonsKilled) return;
        oldDaemonsKilled = true;
        try {
            if (!Shizuku.pingBinder()) return;
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return;
            SharedPreferences prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String prev = prefs.getString(KEY_DAEMON_SUFFIX, null);
            java.util.ArrayList<String> aMatar = new java.util.ArrayList<>();
            aMatar.add("screen");   // sufijos legacy
            aMatar.add("screen2");
            if (prev != null) aMatar.add(prev);
            for (String suf : aMatar) {
                if (suf == null || suf.equals(SUFFIX)) continue;
                matar(c, suf);
            }
            prefs.edit().putString(KEY_DAEMON_SUFFIX, SUFFIX).apply();
        } catch (Exception ignored) { }
    }

    private static void matar(Context c, String suffix) {
        Shizuku.bindUserService(args(c, suffix), new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName n, IBinder b) {
                try { IScreen.Stub.asInterface(b).destroy(); } catch (Exception ignored) { }
            }
            @Override public void onServiceDisconnected(ComponentName n) { }
        });
    }

    static void ahora(Context c) {
        matarDaemonsAntiguos(c);
        if (!listo(c)) return;
        bind(c, s -> s.off());
    }

    /** Espera (en segundos) desde el inicio de la reproducción hasta el apagado. */
    static int getDelaySec(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_DELAY, 3);
    }

    static void setDelaySec(Context c, int seconds) {
        if (seconds < 1) seconds = 1;
        if (seconds > 10) seconds = 10;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_DELAY, seconds).apply();
        aplicarDelay(c);
    }

    /** Envía al servicio el tiempo de espera guardado. */
    private static void aplicarDelay(Context c) {
        matarDaemonsAntiguos(c);
        try {
            if (!Shizuku.pingBinder()) return;
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return;
            bind(c, s -> s.setDelay(getDelaySec(c)));
        } catch (Exception ignored) { }
    }

    /**
     * Alinea la vigilancia del servicio con la preferencia del tile.
     * La preferencia se lee en el momento de aplicar (dentro del callback) para
     * evitar condiciones de carrera: si se lanzan watch() y stopWatch() casi a
     * la vez, ambas aplicaciones acaban usando el estado actual real.
     */
    static void sincronizarModo(Context c) {
        matarDaemonsAntiguos(c);
        try {
            if (!Shizuku.pingBinder()) return;
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return;
            bind(c, s -> {
                SharedPreferences prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
                boolean on = prefs.getBoolean(KEY_ACTIVE, false);
                s.setDelay(getDelaySec(c));
                if (on) s.watch(); else s.stopWatch();
            });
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
            .daemon(true).processNameSuffix(suffix).version(BuildConfig.VERSION_CODE);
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
