# Compilar Estela

Cada versión tiene su propio proyecto Android independiente en:

```text
releases/<versión>/source/
experiments/<variante>/source/
history/1.0-initial/source/
```

## Requisitos

- JDK 17.
- Android SDK con la plataforma `android-35`.
- Android Build Tools (para firmar/alinear APK).
- Gradle Wrapper incluido en el proyecto.

## Preparar el SDK

Cada proyecto trae un `local.properties` con la ruta del SDK de este PC; está
ignorado por Git. Si no existe o cambias de equipo:

```properties
sdk.dir=C\:\\ruta\\a\\tu\\Android\\Sdk
```

## Compilar

Desde la carpeta `source/` de la versión:

```bash
cd releases/1.0.2/source
./gradlew assembleDebug
```

Para release:

```bash
./gradlew assembleRelease
```

El APK sin firmar queda en:

```text
app/build/outputs/apk/release/app-release-unsigned.apk
```

## Firmar un APK release

Ejemplo con la clave debug (solo pruebas):

```bash
zipalign -p -f 4 app-release-unsigned.apk app-release-aligned.apk
apksigner sign \
  --ks "%USERPROFILE%\.android\debug.keystore" \
  --ks-key-alias androiddebugkey \
  --ks-pass pass:android \
  --key-pass pass:android \
  --out estela-signed.apk \
  app-release-aligned.apk
```

No se incluye ningún keystore en este repositorio.

## Versiones

Consulta el README de cada carpeta:

- `releases/1.0.0/`
- `releases/1.0.1/`
- `releases/1.0.2/`
- `releases/1.0.3/`
- `releases/1.0.2-fix/`
- `experiments/`
- `history/1.0-initial/`
