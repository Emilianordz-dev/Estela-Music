# Estela 1.0.2 FIX

- **versionName:** `1.0.2`
- **versionCode:** `6`
- **Origen:** `EstelaRelease1.0.2-FIX`
- **Tipo:** copia corregida local (no release original)
- **Estado:** **recomendada; superior a 1.0.3**

<p align="center">
  <img src="../../docs/screenshots/03-reproductor.png" width="240" alt="Reproductor">
  <img src="../../docs/screenshots/02-biblioteca.png" width="240" alt="Biblioteca">
</p>

## ¿Por qué es superior a 1.0.3?

La 1.0.3 solo tiene cambios menores de null-safety, un icono y colores. Esta
copia corrige y completa:

- Reproducción desde el mini reproductor y cola sincronizada con ExoPlayer.
- Repetir, aleatorio, “reproducir a continuación” y restaurar el orden.
- Listas persistentes y borrado correcto.
- “Volver a escanear” sin perder etiquetas y reconstruyendo la cola.
- Borrado real del archivo en el teléfono con confirmación.
- Temporizador “al terminar la canción”.
- Tema claro/oscuro y colores de Material.
- Permisos de audio y notificaciones separados.
- Fundido de salida/entrada, ReplayGain y selector de salida de audio.
- Edición de metadatos en Estela y MediaStore.
- Compartir a apps concretas y ajustes de notificaciones.

## APK

- `apk/estela-1.0.2-fix-v6-final.apk`
- `apk/estela-1.0.2-fix-v6-unsigned.apk`
- `apk/intermediate/estela-1.0.2-fix-v5-completo.apk`
- `apk/intermediate/estela-1.0.2-fix-v5-final.apk`
- `apk/intermediate/estela-1.0.2-fix-v5-signed.apk`
- `apk/intermediate/estela-1.0.2-fix-v5-todo.apk`
- `apk/intermediate/estela-1.0.2-fix-v5-debug.apk`

Los APK firmados usan la clave Android Debug (ver `../../docs/SIGNING.md`).
Los archivos `*-unsigned.apk` necesitan firmarse antes de instalar.

## Código fuente

El proyecto Android está en `source/`.

Para compilar:

```bash
cd source
./gradlew assembleDebug
```

Más información en `../../docs/BUILDING.md`.

Los APK de `apk/intermediate/` son versiones v5 intermedias. El APK recomendado es `apk/estela-1.0.2-fix-v6-final.apk`. El changelog está en `source/CHANGELOG-FIX.md`.

## Créditos

Desarrollo con asistencia de IA. Ver `../../CREDITS.md`.

