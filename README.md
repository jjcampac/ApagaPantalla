# ApagaPantalla

Aplicación Android que apaga la pantalla del dispositivo bajo demanda o de forma automática cuando se está transmitiendo/duplicando la pantalla (Cast o Miracast). Utiliza [Shizuku](https://shizuku.rikka.app/) para ejecutar comandos con permisos de shell sin necesidad de root.

**Versión:** 1.0.0

## Características

- **Apagar pantalla manualmente** con un toque desde la app.
- **Modo automático:** vigila si hay una duplicación de pantalla activa (MediaProjection / Cast o Miracast / segunda pantalla) y apaga el panel cuando detecta que se está transmitiendo.
- **Tile de ajustes rápidos (Quick Settings):** añade un botón al panel de ajustes rápidos para activar/desactivar el modo con un toque, con estado visual (icono/color) según si está activo.
- **Redirección de teclas:** al apagar la pantalla, la enciende de nuevo automáticamente al pulsar los botones de volumen o de encendido.
- **Restauración del estado:** guarda y restaura los ajustes del sistema que modifica (tiempo de apagado de pantalla, rotación automática y orientación) tras cada uso.

## Requisitos

- **Android 14 o superior** (`minSdk 34`).
- **Shizuku** instalado y en ejecución ([descargar Shizuku](https://shizuku.rikka.app/)).
- Conceder el permiso de Shizuku a la aplicación.

## Uso

1. Instala la app e inicia **Shizuku**.
2. Abre la app y pulsa **"Conceder permiso de Shizuku"** para autorizar el acceso.
3. Desde la pantalla principal puedes:
   - **"Apagar pantalla"**: apaga el panel inmediatamente.
   - **"Activar modo automático"**: activa la vigilancia; cuando detecte una transmisión de pantalla, apagará el panel.
   - **"Añadir a ajustes rápidos"**: muestra el diálogo del sistema para añadir el tile al panel de ajustes rápidos.
4. Una vez añadido el tile, desliza desde el borde superior y pulsa **"Apagar pantalla"** para activarlo/desactivarlo.

## Cómo funciona

La app se compone de los siguientes componentes:

| Archivo | Descripción |
|---------|-------------|
| `MainActivity.java` | Pantalla principal con los botones de control. |
| `Apagar.java` | Lógica de conexión con Shizuku y envío de comandos al servicio. |
| `OffTile.java` | Implementación del tile de ajustes rápidos (toggle activar/desactivar). |
| `ScreenService.java` | Servicio que se ejecuta con permisos de shell (vía Shizuku). Apaga el panel, vigila la transmisión y restaura los ajustes del sistema. |
| `IScreen.aidl` | Interfaz AIDL que comunica la app con el servicio. |
| `res/drawable/ic_tile_power_on.xml` | Icono del tile en estado activo (pantalla apagada). |
| `res/drawable/ic_tile_power_off.xml` | Icono del tile en estado inactivo. |

### Detalles técnicos

- El apagado del panel se realiza con `SurfaceControl.setDisplayPowerMode` (la misma técnica que usa `scrcpy` en Android 14+).
- La detección de transmisión se hace comprobando `dumpsys media_projection` (Cast) y el número de pantallas activas vía `DisplayManagerGlobal` (Miracast / segunda pantalla).
- El estado del tile se persiste en `SharedPreferences` (`apaga_prefs` / `tile_active`).

## Compilación

```bash
# Compilar la app en modo debug
./gradlew assembleDebug
```

El APK generado se encuentra en `app/build/outputs/apk/debug/app-debug.apk`.

### Requisitos de compilación

- Android SDK con **API 35** instalada.
- JDK 17 o superior (probado con JDK 21).
- Android Gradle Plugin 8.7.3 / Gradle 8.14.7.

## Dependencias

- `dev.rikka.shizuku:api:13.1.5`
- `dev.rikka.shizuku:provider:13.1.5`

## Licencia

Este proyecto se distribuye tal cual, sin garantía. Consúltalo antes de reutilizarlo.
