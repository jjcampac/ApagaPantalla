package es.julio.apaga;

import android.annotation.SuppressLint;
import android.os.IBinder;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/** Se ejecuta dentro de Shizuku, con permisos de shell. */
public class ScreenService extends IScreen.Stub {
    private volatile Thread cicloThread;

    @Override public void destroy() { System.exit(0); }

    @Override public synchronized void off() {
        // Si ya hay un ciclo de apagado en curso no se relanza.
        // Se comprueba el hilo (en vez de una bandera) para que el estado
        // nunca quede "atascado" tras una recuperación.
        if (cicloThread != null && cicloThread.isAlive()) return;
        cicloThread = new Thread(this::ciclo, "apagado");
        cicloThread.start();
    }

    private volatile Thread watchThread;
    private volatile boolean vigilando;
    private volatile int delaySec = 3;

    @Override public void setDelay(int seconds) {
        if (seconds < 1) seconds = 1;
        if (seconds > 10) seconds = 10;
        delaySec = seconds;
    }

    @Override public synchronized void watch() {
        if (watchThread != null && watchThread.isAlive()) return;
        vigilando = true;
        watchThread = new Thread(this::vigilar, "vigilancia");
        watchThread.start();
    }

    @Override public synchronized void stopWatch() {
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
                boolean ahora = reproduciendo();
                // Dispara al pasar de "no reproduciendo" a "reproduciendo".
                if (ahora && !antes && vigilando) {
                    Thread.sleep(delaySec * 1000L);
                    // Re-confirmar que sigue en reproducción antes de apagar
                    // (evita apagar por estados transitorios en pausa/carga)
                    if (vigilando && reproduciendo()) off();
                }
                antes = ahora;
                Thread.sleep(2000);
            } catch (InterruptedException ie) {
                return; // stopWatch() interrumpió el hilo
            } catch (Exception ex) {
                android.util.Log.e("ApagaPantalla", "Vigilancia", ex);
                try { Thread.sleep(10000); } catch (InterruptedException ie) { return; }
            }
        }
    }

    private static String ultimaFirma = "";

    // true si alguna sesión de medios está en estado PLAYING
    private static boolean reproduciendo() throws Exception {
        String s = shell("dumpsys media_session");
        // Formato real: "state=PLAYING(3)" (nombre+número). Se acepta también
        // el formato antiguo "state=3(playing)" por compatibilidad.
        boolean playing = java.util.regex.Pattern
                .compile("state=(?:PLAYING\\(3\\)|3\\(playing\\))")
                .matcher(s).find();

        // Diagnóstico: registra los estados de las sesiones cuando cambian
        StringBuilder f = new StringBuilder("playing=").append(playing);
        java.util.regex.Matcher mb = java.util.regex.Pattern
                .compile("Media button session is (\\S+)").matcher(s);
        if (mb.find()) f.append(" | mbs=").append(mb.group(1));
        java.util.regex.Matcher st = java.util.regex.Pattern
                .compile("state=PlaybackState\\s*\\{[^}]*\\}").matcher(s);
        while (st.find()) {
            String t = st.group();
            int c = t.indexOf(',');
            f.append(" | ").append(c > 0 ? t.substring(0, c) : t);
        }
        String firma = f.toString();
        if (!firma.equals(ultimaFirma)) {
            ultimaFirma = firma;
            android.util.Log.i("ApagaPantalla", "media_session -> " + firma);
            String safe = firma.replace("'", "");
            try {
                shell("echo '" + safe + "' >> /data/local/tmp/apaga_media.txt 2>/dev/null; "
                    + "echo '" + safe + "' >> /sdcard/apaga_media.txt 2>/dev/null");
            } catch (Exception ignored) { }
        }
        return playing;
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
            // Restaurar los ajustes ANTES de encender la pantalla, para que el
            // sistema aplique el estado correcto (auto-rotación y orientación)
            // al volver a encender.
            try {
                if (espera != null && espera.matches("\\d+"))
                    shell("settings put system screen_off_timeout " + espera);
            } catch (Exception ignored) { }
            restaurar("accelerometer_rotation", giroAuto);
            restaurar("user_rotation", giro);
            try { energia(2); } catch (Exception ex) { android.util.Log.e("ApagaPantalla", "Fallo", ex); }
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

    // Misma técnica que scrcpy en Android 14 o superior.
    // Este código se ejecuta dentro del proceso de Shizuku con uid shell (2000),
    // que está exento de las restricciones de non-SDK interfaces; lint lo marca
    // como BlockedPrivateApi por el targetSdk 35 y se suprime a propósito.
    @SuppressLint("BlockedPrivateApi")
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
