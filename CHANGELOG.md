# Changelog

> **1.0.2-fix es la versión recomendada y es superior a 1.0.3.** Incluye las
> correcciones de reproducción, cola, tema, borrado, notificaciones, fundido,
> ReplayGain, salida de audio, metadatos y ajustes que 1.0.3 no tiene.

## 1.0.2-fix (versionCode 6)

Copia corregida local de 1.0.2, no una release oficial.

- Reproducción desde el botón del mini reproductor al abrir la app.
- Cola sincronizada con ExoPlayer: añadir, quitar, mover, vaciar, aleatorio,
  “reproducir a continuación” y restaurar el orden.
- Repetir todo / repetir una y “seguir con el resto de tu música”.
- Listas de usuario persistentes; creación y borrado correctos.
- “Volver a escanear” conserva etiquetas y reconstruye la cola.
- “Eliminar del teléfono” borra el archivo con confirmación de MediaStore.
- Temporizador “al terminar la canción”.
- Tema claro/oscuro y colores de Material.
- Permisos de audio y notificaciones separados.
- Animaciones de bienvenida y escaneo acotadas.
- Fundido de salida/entrada real.
- Nivelado con ReplayGain (MP3/FLAC/OGG/Opus).
- Selector de salida de audio real.
- Edición de título, artista y álbum en Estela y en MediaStore.
- Compartir a apps concretas y abrir ajustes de notificaciones.

## 1.0.3 (versionCode 4)

- Correcciones menores de null-safety.
- Icono ArrowBack auto-mirrored en Estadísticas.
- Ajuste del color de texto secundario en tema claro.
- Reorganización interna de paquetes de pantallas.

## 1.0.2 (versionCode 3)

- Tema claro (Día/Sistema/Noche) funcional.
- Degradados desactivados en tema claro.
- Botones, favoritos y navegación con colores claros ajustados.
- Ajustes de marco, botones, brillo, rapidez y nivelado.
- Plurales honestos, corrección de mojibake, rutas de carpetas y volumen 0 %.

## 1.0.1 (versionCode 2)

- Tema claro básico.
- Ajustes cableados.
- Optimizaciones de listas.
- Corrección de `relative_path` en Android < 29.

## 1.0.0 (versionCode 1)

- Primera release estable.
- Corrección de crash en MediaScanner.
