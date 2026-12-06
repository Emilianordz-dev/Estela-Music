# Firmas de los APK

## Firma principal

La mayoría de APK firmados usan la clave **Android Debug**:

- DN: `C=US, O=Android, CN=Android Debug`
- SHA-256: `725b045e2d644caf76db2eb70bfc71557c4754ef2b499c227dd1e3120cda6a31`

No se incluye el keystore ni contraseñas.

## Firma alternativa

`legacy/estela-1.0.0-base-alt-signature.apk` está firmado con otra clave
debug:

- SHA-256: `de5b5dd24bd5b89c9249c8f36bec895a92c2d895f1926d49ca2b69adc444250f`

Ese APK **no se puede instalar como actualización** sobre los APK con la firma
principal; Android lo rechazará por firma distinta.

## APK sin firmar

Los archivos `*-unsigned.apk` son binarios sin firmar; hay que firmarlos antes de
instalarlos.

## Recomendación

Para una publicación real, usa una clave de release propia y no la clave debug.
Los APK de las carpetas `apk/` de cada versión están firmados con debug para
pruebas.
