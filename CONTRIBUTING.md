# Contribuir

## Licencia

Al enviar cambios aceptas que se distribuyan bajo la licencia MIT de este
repositorio. Consulta `LICENSE`.

## Estilo

- Mantén el estilo Kotlin/Java y la estructura de paquetes existente.
- No incluyas contraseñas, keystores, tokens ni rutas personales.
- No subas `build/`, `.gradle/`, `.kotlin/`, `local.properties` ni `target/`.
- No mezcles versiones en una misma carpeta: cada release y experimento debe
  quedar en su propio directorio.

## Compilar y probar

1. Abre la carpeta de la versión que quieras modificar.
2. Entra en `source/`.
3. Comprueba `local.properties` o crea uno con la ruta del SDK.
4. Ejecuta `./gradlew assembleDebug`.

Los APK existentes están en la carpeta `apk/` de cada versión. Si generas un APK
nuevo, documenta la versión y actualiza el README de esa carpeta.

## Reportes

Usa las plantillas de issues del repositorio. Incluye versión, modelo de
teléfono, versión de Android y pasos para reproducir el problema.
