# Estela 1.0.3 — Release

App de reproduccion de musica local (com.estela.music).

## APKs
- estela-1.0.3-unsigned.apk  -> binario crudo (debe firmarse antes de instalar)
- estela-1.0.3-signed.apk    -> firmado con keystore de debug (para pruebas en emulador)

## Instalar en dispositivo
1. Firmar el unsigned con tu keystore de release (o usar el signed de debug para pruebas).
2. adb install -r <apk>

## Requisitos
- Android 7.0+ (minSdk 25)
- Permisos: audio, notificaciones, almacenamiento

## Version
- versionCode = 4
- versionName = 1.0.3
