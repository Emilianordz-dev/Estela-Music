# Estela 1.0.3 — Arquitectura y mapa de archivos

## Estructura del proyecto

```
EstelaRelease1.0.3/
├── app/
│   ├── build.gradle.kts          # dependencias, buildTypes, versionCode=4, versionName=1.0.3
│   └── src/main/
│       ├── AndroidManifest.xml   # permisos, MainActivity, MusicService
│       ├── java/com/estela/music/
│       │   ├── MainActivity.kt   # entrada: permisos, scan, setContent, EstelaTheme
│       │   ├── data/             # modelos de datos y persistencia
│       │   ├── model/            # Pista, Album, Artista, Lista (Java)
│       │   ├── playback/         # PlayerHolder (ExoPlayer), MusicService
│       │   └── ui/               # toda la UI Compose
│       └── res/                  # recursos (iconos, strings, temas)
├── docs/                         # documentacion (este folder)
├── release/                      # APKs finales + README + CHANGELOG
└── build.gradle.kts              # plugins AGP/Kotlin
```

## Paquetes y responsabilidades

### `data/`
| Archivo | Responsabilidad |
|---|---|
| `EstelaData.kt` | Estado global (pistas, albumes, artistas, listas, letras). `poblar()`, `tracksDe()`. |
| `EstelaPrefs.kt` | SharedPreferences: tema, ajustes, favoritos, listas de usuario, carpetas desactivadas, letras. |
| `MediaScanner.kt` | Escaneo de MediaStore → List<Track>. Repara mojibake. Columna `relative_path` solo en Android Q+. |
| `CoverStore.kt` | Portadas de album (MediaMetadataRetriever + cache). |
| `LyricsScanner.kt` | Busca archivos .lrc/.str junto a las canciones. |
| `LyricsMatcher.kt` | Asigna letras a pistas. |
| `Track.kt` | data class Track (id, title, artist, album, uri, folder, path...). |

### `model/` (Java)
- `Pista.java`, `Album.java`, `Artista.java`, `Lista.java` — modelos ligeros usados por la UI.

### `playback/`
- `PlayerHolder.kt` — singleton ExoPlayer: play/pause/seek/skip, speed, gapless, normalize, listeners.
- `MusicService.kt` — MediaSessionService (notificacion, Android Auto, bluetooth).

### `ui/`
- `EstelaApp.kt` — composable raiz: estado global (pistas, listas, carpetas, tab, player, sheets), Scaffold, navegacion inferior.
- `EstelaApp.kt` (funciones internas): `NavItem`, `SelectionBar`, dialogos.

### `ui/screens/`
| Archivo | Pantalla |
|---|---|
| `HomeScreen.kt` | Inicio: recientes, top, artistas, acceso rapido (Mezclar/Escanear/Favoritas). |
| `LibraryScreen.kt` | Biblioteca: canciones/albumes/artistas/listas con filtros y grid/lista. |
| `FoldersScreen.kt` | Carpetas del telefono con toggles y rutas. |
| `SearchScreen.kt` | Buscar: recientes, explorar, resultados por categoria. |
| `CollectionScreen.kt` | Detalle de album/artista/lista/carpeta. |
| `PlayerScreen.kt` | Reproductor completo: arte, controles, paneles (letra/cola/ecualizador/etc). |
| `PlayerPanels.kt` | `LyricsPanel` y `QueuePanel`. |
| `SettingsScreen.kt` | Ajustes: tema, luz, reproduccion, archivos, general. |
| `StatsScreen.kt` | Estadisticas de escucha. |
| `CollectionMenuSheet.kt` | Menu contextual de coleccion. |
| `WelcomeScreen.kt` | Pantalla de bienvenida. |
| `NotificationShade.kt` | Vista previa del shade de notificaciones. |

### `ui/components/`
| Archivo | Contenido |
|---|---|
| `Motion.kt` | `AnimatedSwitch`, `Halo`, animaciones. |
| `LightOrbit.kt` | `OrbitBorder` (borde luminoso animado). |
| `MiniPlayer.kt` | Mini reproductor inferior. |
| `TrackRow.kt` | Fila de cancion (seleccionable, swipe-to-queue). |
| `Sheet.kt` | `SheetFrame`, `SheetOption` (base de hojas). |
| `Plural.kt` | Helpers de pluralizacion (`nCanciones`, `nAlbumes`, ...). |
| `GenerativeArt.kt` | Arte generativo de fondo. |

### `ui/sheets/Sheets.kt`
Todas las hojas: EqualizerSheet, DevicesSheet (volumen), TimerSheet, SpeedSheet, FolderSheet, CollectionMenuSheet, AboutDialog, etc. + `EQ_PRESETS`.

### `ui/theme/`
- `Color.kt` — paleta oscura + clara (getters dinamicos via `ThemeState`).
- `Theme.kt` — `EstelaTheme` (MaterialTheme con DarkColors/LightColors).
- `Type.kt` — tipografia.

## Flujos clave

1. **Arranque**: `MainActivity.onCreate` → permisos → `MediaScanner.scan` (IO) → `EstelaData.poblar` → `PlayerHolder.init` → `setContent { EstelaTheme { EstelaApp() } }` → letras en segundo plano.
2. **Tema**: `ThemeState.isLight` (mutableState) leido por todos los getters de color. `SettingsScreen` actualiza `ThemeState.isLight` y persiste `aj_theme`. `MainActivity` inicializa desde prefs.
3. **Reproduccion**: `EstelaApp.alTocar` → `PlayerHolder.play(track, queue)` → ExoPlayer. Notificaciones via `MusicService`.
4. **Ajustes**: cada switch/slider persiste en `EstelaPrefs` y aplica al sistema (gapless, normalize, vibrar, etc.).

## Donde esta cada cosa (busqueda rapida)

- **Colores/tema**: `ui/theme/Color.kt`, `ui/theme/Theme.kt`
- **Plurales**: `ui/components/Plural.kt`
- **Ecualizador**: `ui/sheets/Sheets.kt` (`EqualizerSheet`, `EQ_PRESETS`, `VerticalBand`)
- **Volumen**: `ui/sheets/Sheets.kt` (`DevicesSheet`)
- **Letra**: `ui/screens/PlayerPanels.kt` (`LyricsPanel`)
- **Mini reproductor**: `ui/components/MiniPlayer.kt`
- **Navegacion inferior**: `ui/EstelaApp.kt` (`NavigationBar` + `NavItem`)
- **Escaneo de musica**: `data/MediaScanner.kt`
- **Preferencias**: `data/EstelaPrefs.kt`
- **Reproductor (ExoPlayer)**: `playback/PlayerHolder.kt`

## Notas de mantenimiento
- No mover archivos .kt entre paquetes sin actualizar `package` e imports (rompe compilacion).
- Los colores son getters dinamicos: cambiar `ThemeState.isLight` recompone toda la UI.
- `relative_path` solo se consulta en Android Q+ (ver MediaScanner).
- La version actual es 1.0.3 (versionCode 4).
