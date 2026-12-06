# Estela 1.0.2-FIX — cambios

Copia de trabajo creada a partir de `EstelaRelease1.0.2`.  
No se modificaron `EstelaRelease1.0.2` ni `EstelaRelease1.0.3`.

## APK final

`release-fix/estela-1.0.2-fix-completo-v6.apk`

- Paquete: `com.estela.music`
- versionCode: `6`
- versionName: `1.0.2`
- Firma: la misma que la app instalada (Android Debug, SHA-256
  `725b045e2d644caf76db2eb70bfc71557c4754ef2b499c227dd1e3120cda6a31`).

Los demás APK de `release-fix` son versiones intermedias de las pruebas.

## Bugs corregidos en la primera ronda

- Reproducir desde el botón del mini reproductor al abrir la app.
- Fila y ExoPlayer sincronizados: añadir, quitar, mover, vaciar, “reproducir a
  continuación”, aleatorio y restaurar el orden original.
- Repetir todo / repetir una y “seguir con el resto de tu música”.
- Listas de usuario: creación y borrado persistentes; carpetas fuera de las
  listas editables.
- “Volver a escanear” conserva etiquetas editadas y reconstruye la cola.
- “Eliminar del teléfono” borra de verdad con el diálogo de MediaStore.
- Temporizador “al terminar la canción”.
- Colores de Material al cambiar de tema claro/oscuro.
- Permiso de notificaciones independiente del permiso de audio.
- Animaciones de bienvenida/escaneo acotadas en bibliotecas grandes.
- Otros: contador de Inicio, gestos de deslizar, ecualizador/velocidad
  persistentes y estado vacío sin canción falsa.

## Promesas completadas en la segunda ronda

- **Fundido de salida y entrada real**: el volumen baja al final de cada pista y
  sube al empezar la siguiente. No es un crossfade con solapamiento; la opción
  se llama ahora “Fundido de salida y entrada” para que coincida con lo que hace.
- **Nivelar volumen con ReplayGain real**: lee `REPLAYGAIN_TRACK_GAIN` y
  `REPLAYGAIN_ALBUM_GAIN` en MP3 (ID3v2), FLAC y OGG/Opus, con búsqueda de
  respaldo para otros contenedores. Atenúa los archivos con ganancia negativa y
  refuerza los de ganancia positiva. Si el archivo no trae ReplayGain, no lo
  inventa.
- **Selector de salida de audio real**: lista los dispositivos de salida del
  teléfono (altavoz, cable, Bluetooth, USB, HDMI…) y usa
  `ExoPlayer.setPreferredAudioDevice`. La elección se guarda.
- **Editar etiquetas**: título, artista y álbum. Se guardan en Estela y se pide
  al sistema escribir en la base de datos multimedia del teléfono
  (`MediaStore.createWriteRequest`). No reescribe los tags incrustados dentro
  del archivo de audio.
- **Compartir a apps concretas**: Quick Share, Bluetooth, Mensajes y Correo
  intentan abrir su app; si no está disponible, se abre el selector del sistema.
- **Notificaciones**: la fila de Ajustes abre los controles de notificación del
  sistema y se mantiene una vista previa del panel dentro de la app. La
  notificación real sigue saliendo de `MediaSessionService`.

## Compilación

Compilado con JDK 17 (Temurin), Gradle 8.10.2, compileSdk 35 y la misma firma
debug. `assembleDebug` y `assembleRelease` terminan correctamente; `lintVital`
de release pasa.

Esta segunda ronda no se instaló ni se probó en el celular ni en un emulador,
por indicación del usuario.
