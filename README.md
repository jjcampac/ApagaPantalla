# ApagaPantalla

Aplicación Android que apaga la pantalla del dispositivo bajo demanda o de forma automática al detectar el inicio de una reproducción. Utiliza [Shizuku](https://shizuku.rikka.app/) para ejecutar comandos con permisos de shell sin necesidad de root.

**Versión:** 1.0.16 (`versionCode 16`)

> El `versionName` se deriva automáticamente del `versionCode` como `1.0.<versionCode>` (ver `app/build.gradle`).

## Características

- **Apagar pantalla manualmente** con un toque desde la app.
- **Tile de ajustes rápidos (Quick Settings) con modo ON/OFF:**
  - **ON** → la app vigila el inicio de una reproducción (sesión de medios en estado *playing*) y, al detectarla, pone la pantalla en horizontal y la apaga.
  - **OFF** → no hace nada.
  - **Pulsación larga (long-press)** en el tile → abre la pantalla principal de la app.
- **Detección de reproducción (no solo del cast):** detecta tanto el inicio de una reproducción tras conectar el cast como la reanudación tras una pausa. Si enciendes la pantalla con volumen y vuelves a darle a *play*, se apaga de nuevo.
- **Tiempo de espera configurable (1–10 s):** un slider en la pantalla principal controla cuánto se espera desde que se detecta el inicio de la reproducción hasta que se apaga la pantalla (por defecto 3 s).
- **Encendido con botones:** al apagar la pantalla, se enciende de nuevo al pulsar los botones de volumen o de encendido.
- **Restauración del estado:** guarda y restaura los ajustes del sistema que modifica (tiempo de apagado de pantalla, rotación automática y orientación) al volver a encender.
- **Gestión de versión y daemon:** el nombre de versión se muestra abajo a la derecha de la pantalla principal y el daemon de Shizuku se recrea en cada versión para garantizar que se ejecuta el código actual.

## Requisitos

- **Android 14 o superior** (`minSdk 34`).
- **Shizuku** instalado y en ejecución ([descargar Shizuku](https://shizuku.rikka.app/)).
- Conceder el permiso de Shizuku a la aplicación.

## Uso

1. Instala la app e inicia **Shizuku**.
2. Abre la app y pulsa **"Conceder permiso de Shizuku"** para autorizar el acceso (si ya está concedido, lo avisa).
3. Desde la pantalla principal:
   - **"Apagar pantalla"**: apaga el panel inmediatamente.
   - **"Añadir a ajustes rápidos"**: muestra el diálogo del sistema para añadir el tile al panel de ajustes rápidos.
   - **Slider "Espera antes de apagar: N s"** (1–10 s): tiempo de espera desde el inicio de la reproducción hasta el apagado.
4. Con el tile añadido, desliza desde el borde superior y actívalo (**ON**) o desactívalo (**OFF**). Con el tile en **ON**, al iniciar/reanudar una reproducción se apagará y volteará la pantalla; al encenderla con volumen se restaura el ajuste de auto-rotación que tuviera antes.
   - Mantén pulsado el tile para abrir la pantalla principal de la app.

## Cómo funciona

La app se compone de los siguientes componentes:

| Archivo | Descripción |
|---------|-------------|
| `MainActivity.java` | Pantalla principal: botones (permiso, apagar, añadir tile), slider de espera y etiqueta de versión. |
| `Apagar.java` | Conexión con Shizuku, envío de acciones al servicio y gestión de preferencias/daemon. |
| `OffTile.java` | Tile de ajustes rápidos (toggle ON/OFF, icono y etiqueta, sincronización con la app). |
| `ScreenService.java` | Servicio que se ejecuta con permisos de shell (vía Shizuku): apaga el panel, vigila la reproducción y restaura los ajustes del sistema. |
| `IScreen.aidl` | Interfaz AIDL que comunica la app con el servicio. |
| `res/drawable/ic_tile_power_on.xml` | Icono del tile en estado activo. |
| `res/drawable/ic_tile_power_off.xml` | Icono del tile en estado inactivo. |

### Interfaz AIDL (`IScreen.aidl`)

| Método | Uso |
|--------|-----|
| `destroy()` | Termina el proceso del daemon. |
| `off()` | Apaga la pantalla (pone horizontal + apagado). |
| `watch()` | Inicia la vigilancia de inicio de reproducción. |
| `stopWatch()` | Detiene la vigilancia. |
| `setDelay(int seconds)` | Fija el tiempo de espera (1–10 s) antes de apagar. |

### Preferencias (`SharedPreferences` → `apaga_prefs`)

| Clave | Uso |
|-------|-----|
| `tile_active` | Estado del tile (ON/OFF). |
| `delay_sec` | Tiempo de espera antes de apagar (1–10 s, por defecto 3). |
| `daemon_suffix` | Último sufijo de proceso de daemon usado. |

### Detalles técnicos

- **Apagado del panel:** se realiza con `SurfaceControl.setDisplayPowerMode` mediante reflexión sobre `DisplayControl` (la misma técnica que usa `scrcpy` en Android 14+).
- **Rotación a horizontal:** al apagar se ajusta `accelerometer_rotation=0` y `user_rotation=1`. Al encender se restauran ambos (auto-rotación y orientación) **antes** de encender la pantalla, para que el sistema aplique el estado correcto.
- **Detección de reproducción:** se consulta `dumpsys media_session` y se busca una sesión en estado `PLAYING(3)`. Se dispara en la transición de "no reproduciendo" a "reproduciendo"; tras la espera configurada se **re-confirma** que sigue reproduciendo antes de apagar (evita apagados por estados transitorios).
- **Daemon ligado a la versión:** el sufijo del proceso es `screen<versionCode>`; al cambiar de versión se matan los daemons antiguos (sufijos legacy y el anterior) y se arranca uno nuevo, garantizando que el código ejecutado es el actual.
- **Encendido:** el bucle espera un evento de tecla (`getevent`) y detecta volumen o encendido para reactivar la pantalla y restaurar los ajustes.
- **Long-press del tile:** se abre `MainActivity` mediante el intent-filter `android.service.quicksettings.action.QS_TILE_PREFERENCES`.

## Compilación

```bash
# Compilar la app en modo debug
./gradlew assembleDebug
```

El APK generado se encuentra en `app/build/outputs/apk/debug/app-debug.apk`.

### Requisitos de compilación

- Android SDK con **API 35** instalada.
- JDK 17 o superior (probado con JDK 21).
- Android Gradle Plugin 9.5.3 / Gradle 9.6.0.
- `local.properties` con `sdk.dir=<ruta del SDK>` (Android Studio lo crea al sincronizar; si compilas solo con `./gradlew`, créalo a mano o define `ANDROID_HOME`).

## Dependencias

- `dev.rikka.shizuku:api:13.1.5`
- `dev.rikka.shizuku:provider:13.1.5`

## Licencia

Este proyecto se distribuye tal cual, sin garantía. Consúltalo antes de reutilizarlo.
