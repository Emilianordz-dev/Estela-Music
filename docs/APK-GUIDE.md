# Guía rápida de APK

## Si solo quieres instalar Estela

Elige el APK final de la versión que quieras:

| Versión | APK |
|---|---|
| 1.0.0 | `releases/1.0.0/apk/estela-1.0.0-release-signed-debug-key.apk` |
| 1.0.1 | `releases/1.0.1/apk/estela-1.0.1-release-signed-debug-key.apk` |
| 1.0.2 | `releases/1.0.2/apk/estela-1.0.2-release-signed-debug-key.apk` |
| 1.0.3 | `releases/1.0.3/apk/estela-1.0.3-release-signed-debug-key.apk` |
| 1.0.2-fix | `releases/1.0.2-fix/apk/estela-1.0.2-fix-v6-final.apk` |

Todos esos APK están firmados con la misma clave debug y se pueden instalar
directamente para probar.

## Firmado frente a unsigned

- `*-signed-debug-key.apk`: instalable; firmado con clave debug.
- `*-unsigned.apk`: no instalable hasta que lo firmes.
- Los APK `debug` de experimentos son builds de prueba.

## Versiones

- `1.0.0`, `1.0.1`, `1.0.2`, `1.0.3`: releases originales.
- `1.0.2-fix`: copia local corregida de 1.0.2, versionCode 6.
- `history/1.0-initial`: snapshot inicial, no release.
- `experiments/`: variantes de animación y pruebas.
- `legacy/`: copias antiguas y APK con otra firma.

## Instalar por ADB

```bash
adb install -r ruta/al/apk.apk
```

Si vienes de una versión con otra firma, Android rechazará la actualización.
En ese caso hay que desinstalar la app anterior; eso borra sus datos.
