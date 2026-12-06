# Estela 1.0.3 — Mapa de archivos fuente

Lista de todos los archivos de codigo con una descripcion de una linea.
Ordenados por carpeta.

## app/src/main/java/com/estela/music/

### Raiz
- `MainActivity.kt` — entrada: permisos, escaneo de biblioteca, setContent, init PlayerHolder.

### data/
- `EstelaData.kt` — estado global (pistas, albumes, artistas, listas, letras). `poblar()`, `tracksDe()`.
- `EstelaPrefs.kt` — SharedPreferences: tema, ajustes, favoritos, listas de usuario, carpetas, letras.
- `MediaScanner.kt` — escaneo MediaStore -> List<Track>. Repara mojibake. relative_path solo en Q+.
- `CoverStore.kt` — portadas de album (MediaMetadataRetriever + cache en disco).
- `LyricsScanner.kt` — busca archivos .lrc/.str junto a las canciones.
- `LyricsMatcher.kt` — asigna letras a pistas.
- `Track.kt` — data class Track.

### model/ (Java)
- `Pista.java` — cancion (id, titulo, dur, album, artista, carpeta, uri, ruta...).
- `Album.java` — album (id, titulo, artista, anio, tinte).
- `Artista.java` — artista (id, nombre, pal).
- `Lista.java` — lista de reproduccion (id, titulo, desc, tinte, pistas).

### playback/
- `PlayerHolder.kt` — singleton ExoPlayer: play/pause/seek/skip, speed, gapless, normalize.
- `MusicService.kt` — MediaSessionService (notificacion, Android Auto, bluetooth).

### ui/
- `EstelaApp.kt` — composable raiz: estado global, Scaffold, tabs, sheets, dialogos. ~1900 lineas.
- `EstelaApp.kt` -> `NavItem`, `SelectionBar`, `ConfirmDialog`, `EditTagDialog` (funciones internas).

### ui/components/
- `Motion.kt` — `AnimatedSwitch` (switch accesible), `Halo`, animaciones de entrada.
- `LightOrbit.kt` — `OrbitBorder` (borde luminoso animado). Lee prefs marco/botones/brillo/rapidez.
- `MiniPlayer.kt` — mini reproductor inferior (sin OrbitBorder, barra pegada al borde).
- `TrackRow.kt` — fila de cancion (seleccionable, swipe-to-queue, animaciones).
- `Sheet.kt` — `SheetFrame`, `SheetOption` (base de hojas modales).
- `Plural.kt` — helpers de pluralizacion (`nCanciones`, `nAlbumes`, `nArtistas`, ...).
- `GenerativeArt.kt` — arte generativo de fondo.

### ui/screens/
- `HomeScreen.kt` — Inicio: recientes, top, artistas, acceso rapido (Mezclar/Escanear/Favoritas).
- `LibraryScreen.kt` — Biblioteca: canciones/albumes/artistas/listas con filtros y grid/lista.
- `FoldersScreen.kt` — Carpetas del telefono con toggles y rutas padre.
- `SearchScreen.kt` — Buscar: recientes, explorar, resultados por categoria.
- `CollectionScreen.kt` — Detalle de album/artista/lista/carpeta.
- `PlayerScreen.kt` — Reproductor completo: arte, controles, paneles.
- `PlayerPanels.kt` — `LyricsPanel` (letra) y `QueuePanel` (cola).
- `SettingsScreen.kt` — Ajustes: tema, luz, reproduccion, archivos, general.
- `StatsScreen.kt` — Estadisticas de escucha.
- `CollectionMenuSheet.kt` — Menu contextual de coleccion.
- `WelcomeScreen.kt` — Pantalla de bienvenida.
- `NotificationShade.kt` — Vista previa del shade de notificaciones.

### ui/sheets/Sheets.kt
- Todas las hojas modales: `EqualizerSheet`, `DevicesSheet` (volumen), `TimerSheet`, `SpeedSheet`, `FolderSheet`, `CollectionMenuSheet`, `AboutDialog`, `EditTagDialog`, etc.
- `EQ_PRESETS` (Plano, Calido, Voz, Brillante, Fiesta).

### ui/theme/
- `Color.kt` — paleta oscura + clara (getters dinamicos via `ThemeState`). `SelectedColor`, `MezclarColor`.
- `Theme.kt` — `EstelaTheme` (MaterialTheme con DarkColors/LightColors).
- `Type.kt` — tipografia (`EstelaTypography`).

## app/src/main/
- `AndroidManifest.xml` — permisos, MainActivity, MusicService.
- `res/` — iconos, strings, temas XML.

## Raiz del proyecto
- `build.gradle.kts` — plugins.
- `settings.gradle.kts` — nombre del proyecto "Estela".
- `app/build.gradle.kts` — dependencias, buildTypes, version.
- `gradle.properties`, `local.properties` — config de Gradle/SDK.
- `docs/` — ARCHITECTURE.md, DEPENDENCIES.md, FILEMAP.md, CHANGELOG.md.
- `release/` — APKs finales + README + CHANGELOG.
