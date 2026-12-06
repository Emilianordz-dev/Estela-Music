# Guía rápida de APK

## Si solo quieres instalar Estela

**Usa `1.0.2-fix` (versionCode 6).** Es la versión recomendada y es **superior
a 1.0.3**: incorpora todas las correcciones de reproducción, cola, tema,
borrado, notificaciones, fundido, ReplayGain, salida de audio, metadatos y
ajustes. La 1.0.3 solo tiene cambios menores.

| Versión | APK | Nota |
|---|---|---|
| **1.0.2-fix** | `releases/1.0.2-fix/apk/estela-1.0.2-fix-v6-final.apk` | **Recomendada; superior a 1.0.3** |
| 1.0.0 | `releases/1.0.0/apk/estela-1.0.0-release-signed-debug-key.apk` | Histórica |
| 1.0.1 | `releases/1.0.1/apk/estela-1.0.1-release-signed-debug-key.apk` | Histórica |
| 1.0.2 | `releases/1.0.2/apk/estela-1.0.2-release-signed-debug-key.apk` | Base del fix |
| 1.0.3 | `releases/1.0.3/apk/estela-1.0.3-release-signed-debug-key.apk` | Solo cambios menores |

Todos esos APK están firmados con la misma clave debug y se pueden instalar
directamente para probar.

## Firmado frente a unsigned

- `*-signed-debug-key.apk`: instalable; firmado con clave debug.
- `*-unsigned.apk`: no instalable hasta que lo firmes.
- Los APK `debug` de experimentos son builds de prueba.

## Versiones

- `1.0.0`, `1.0.1`, `1.0.2`, `1.0.3`: releases originales.
- `1.0.2-fix`: copia local corregida de 1.0.2, versionCode 6. **Es superior a
  1.0.3** porque incluye las correcciones que 1.0.3 no tiene.
- `history/1.0-initial`: snapshot inicial, no release.
- `experiments/`: variantes de animación y pruebas.
- `legacy/`: copias antiguas y APK con otra firma.

## Instalar por ADB

```bash
adb install -r ruta/al/apk.apk
```

Si vienes de una versión con otra firma, Android rechazará la actualización.
En ese caso hay que desinstalar la app anterior; eso borra sus datos.
