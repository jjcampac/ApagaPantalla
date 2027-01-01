package es.julio.apaga;

import android.os.IBinder;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/** Se ejecuta dentro de Shizuku, con permisos de shell. */
public class ScreenService extends IScreen.Stub {
    private volatile Thread cicloThread;
    private volatile Thread watchThread;
    private volatile boolean vigilando;

    @Override public synchronized void destroy() {
        stopAuto();
        System.exit(0);
    }

    @Override public synchronized void off() {
        // Si ya hay un ciclo de apagado en curso no se relanza.
        // Se comprueba el hilo (en vez de una bandera) para que el estado
        // nunca quede "atascado" tras una recuperación.
        if (cicloThread != null && cicloThread.isAlive()) return;
        cicloThread = new Thread(this::ciclo, "apagado");
        cicloThread.start();
    }

    @Override public synchronized void auto() {
        if (watchThread != null && watchThread.isAlive()) return;
        vigilando = true;
        watchThread = new Thread(this::vigilar, "vigilancia");
        watchThread.start();
    }

    @Override public synchronized void stopAuto() {
        vigilando = false;
        if (watchThread != null) {
            watchThread.interrupt();
            watchThread = null;
        }
    }

    private void vigilar() {
        boolean antes = false;
        while (vigilando) {
            try {
                boolean ahora = transmitiendo();
                if (ahora && !antes && vigilando) {
                    Thread.sleep(3000);
                    if (vigilando) off();
                }
                antes = ahora;
                Thread.sleep(3000);
            } catch (InterruptedException ie) {
                return; // stopAuto() interrumpió el hilo
            } catch (Exception ex) {
                android.util.Log.e("ApagaPantalla", "Vigilancia", ex);
                try { Thread.sleep(10000); } catch (InterruptedException ie) { return; }
            }
        }
    }

    // Duplicado por Cast (MediaProjection) o por Miracast (segunda pantalla)
    private static boolean transmitiendo() throws Exception {
        if (java.util.regex.Pattern.compile("Media Projection:\\s*\\(")
                .matcher(shell("dumpsys media_projection")).find()) return true;
        Class<?> g = Class.forName("android.hardware.display.DisplayManagerGlobal");
        Object dm = g.getMethod("getInstance").invoke(null);
        return ((int[]) g.getMethod("getDisplayIds").invoke(dm)).length > 1;
    }

    private void ciclo() {
        String espera = null, giroAuto = null, giro = null;
        try {
            // Evita que el móvil se bloquee por inactividad (cortaría el envío)
            espera = shell("settings get system screen_off_timeout").trim();
            shell("settings put system screen_off_timeout 86400000");
            shell("cmd statusbar collapse");
            // Fija la orientación horizontal
            giroAuto = shell("settings get system accelerometer_rotation").trim();
            giro = shell("settings get system user_rotation").trim();
            shell("settings put system accelerometer_rotation 0");
            shell("settings put system user_rotation 1");
            Thread.sleep(800);
            energia(0); // panel apagado
            while (true) {
                String e = shell("getevent -qlc 1");
                if (e.contains("KEY_VOLUME") || e.contains("KEY_POWER")) break;
            }
        } catch (Exception ex) {
            android.util.Log.e("ApagaPantalla", "Fallo", ex);
        } finally {
            try { energia(2); } catch (Exception ex) { android.util.Log.e("ApagaPantalla", "Fallo", ex); }
            try {
                if (espera != null && espera.matches("\\d+"))
                    shell("settings put system screen_off_timeout " + espera);
            } catch (Exception ignored) { }
            restaurar("user_rotation", giro);
            restaurar("accelerometer_rotation", giroAuto);
        }
    }

    private static void restaurar(String ajuste, String valor) {
        try {
            if (valor != null && valor.matches("\\d+")) shell("settings put system " + ajuste + " " + valor);
        } catch (Exception ignored) { }
    }

    private static String shell(String cmd) throws Exception {
        Process p = new ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start();
        StringBuilder s = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String l;
            while ((l = r.readLine()) != null) s.append(l).append('\n');
        }
        p.waitFor();
        return s.toString();
    }

    private static Class<?> control;

    // Misma técnica que scrcpy en Android 14 o superior
    private static synchronized Class<?> displayControl() throws Exception {
        if (control != null) return control;
        ClassLoader cl = (ClassLoader) Class.forName("com.android.internal.os.ClassLoaderFactory")
            .getDeclaredMethod("createClassLoader", String.class, String.class, String.class,
                ClassLoader.class, int.class, boolean.class, String.class)
            .invoke(null, System.getenv("SYSTEMSERVERCLASSPATH"), null, null,
                ClassLoader.getSystemClassLoader(), 0, true, null);
        Class<?> c = cl.loadClass("com.android.server.display.DisplayControl");
        java.lang.reflect.Method load = Runtime.class.getDeclaredMethod("loadLibrary0", Class.class, String.class);
        load.setAccessible(true);
        load.invoke(Runtime.getRuntime(), c, "android_servers");
        return control = c;
    }

    private static void energia(int modo) throws Exception {
        Class<?> dc = displayControl();
        Class<?> sc = Class.forName("android.view.SurfaceControl");
        for (long id : (long[]) dc.getMethod("getPhysicalDisplayIds").invoke(null)) {
            Object token = dc.getMethod("getPhysicalDisplayToken", long.class).invoke(null, id);
            sc.getMethod("setDisplayPowerMode", IBinder.class, int.class).invoke(null, token, modo);
        }
    }
}
