# Estela 1.0.2 FIX

- **versionName:** `1.0.2`
- **versionCode:** `6`
- **Origen:** `EstelaRelease1.0.2-FIX`
- **Tipo:** copia corregida local (no release original)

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

