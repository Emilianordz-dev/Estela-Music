# Estela — mechanics carried over from the Android build

Everything below was read out of the shipped DEX with the investigation tools. No
value here is a guess unless it is explicitly tagged **estimated**.

**Citation format.** `dex file · class->method(sig)ret` followed by the method's
instruction count and, where the rule hinges on a constant, the offset of the
installing/adjusting instruction inside that method. DEX methods have no global
file address in a multi-dex APK, so a "function address" here is the owning DEX
plus the method entry (`@0000`) and the instruction offset that carries each
value. All counts were confirmed with `android_method_show` (`coverage`).

**Tooling note.** The original main program was reopened with `core_target_open`
(`t_cb630d2b4544`, sha256 `cb630d2b…`). The requested native workflow was then
attempted exactly: `native_strings_find` (and `core_feature_find`) returned
`{"code":"not_supported","message":"An Android app is not native machine code."}`.
This target is an APK: its code is DEX, so the equivalent evidence path is
`android_classes_find` → `android_class_show`/`android_class_users_find` →
`android_method_show`, plus the original Kotlin sources shipped beside the APK.
Every value below comes from those tools; no `native_function_pseudocode` result
exists for this target and none is claimed.

The Android package is `com.estela.music`, version 1.0, minSdk 25, targetSdk 35
(Kotlin + Jetpack Compose + media3). This desktop port keeps the same data
shapes, copy, tuning rules and colour system; only the platform plumbing differs
(see *Desktop adaptations*).

---

## 1. Colour system

`classes4.dex · Lcom/estela/music/ui/theme/ColorKt;-><clinit>()V` — 41 insns.
Each colour is a `const-wide`/`const` ARGB literal immediately before a
`ColorKt.Color(...)` call.

| Token | ARGB | const @offset | Used for |
|---|---|---|---|
| Fondo | `0xff1d1228` | `0000` | app background |
| Sup | `0xff2b1c38` | `000b` | cards, panels |
| Sup2 | `0xff3a2749` | `0016` | raised surfaces |
| Linea | `0x29d6beff` | `0021` | 1 dp borders, alpha 41/255 |
| Texto | `0xfffbf4ff` | `002a` | primary text |
| Texto2 | `0xffbcaaca` | `0035` | secondary text |
| Luz | `0xffcdb2ff` | `0040` | accent, active state |
| LuzViva | `0xffefe5ff` | `004b` | bright accent |
| SobreLuz | `0xff2a1146` | `0056` | text on accent fill |
| Nav | `0xff24162f` | `0061` | navigation surfaces |

`classes4.dex · Lcom/estela/music/ui/theme/ThemeKt;->EstelaTheme(...)V` — 55
insns — builds a Material 3 `darkColorScheme` (`primary=Luz`, `onPrimary=
SobreLuz`, `secondary=LuzViva`, `background=Fondo`, `surface=Sup`). There is no
light theme; the app is dark-only.

The port installs the same values into an egui `Visuals` (`theme.rs`).
`Color32` stores premultiplied channels, so `LINEA` is built with
`from_rgba_premultiplied` and a folded alpha.

## 2. Generated cover palette

`classes9.dex · Lcom/estela/music/data/EstelaData;->paletaPara(Ljava/lang/String;)[Ljava/lang/String;`
— 38 insns.

```
h     = (seed.hashCode().toLong() and 0xFFFFFFFFL).toFloat()   @0000..@000b
hue   = h % 360.0f                                             @000c (0x43b40000)
pal[0] = tono(hue + 0)                         // s,v default  @001a
pal[1] = tono(hue + 38.0,  0.62, 0.78)                         @0021/@0024/@0027
pal[2] = tono(hue + 300.0, 0.45, 0.64)                         @0030/@0033/@0036
pal[3] = "#2b1c38"                                             @0040
```

Float literals decode as `0x3f1eb852`=0.62, `0x3f47ae14`=0.78, `0x42180000`=38.0,
`0x3ee66666`=0.45, `0x3f23d70a`=0.64, `0x43960000`=300.0.

`paletaPara$tono(FFFF)Ljava/lang/String;` — 29 insns:

```
h = ((hue + delta) % 360 + 360) % 360
argb = android.graphics.Color.HSVToColor([h, sat, val])
return String.format("#%06X", argb and 0xffffff)
```

`paletaPara$tono$default` supplies the first swatch's defaults: `saturation =
0.52` (`0x3f051eb8`) and `value = 0.72` (`0x3f3851ec`).

`java_hash` in this port reproduces `String.hashCode()`: 31-based over UTF-16
code units, wrapping. `hue_of` masks to the low 32 bits before the `% 360`.

## 3. Library grouping

`classes9.dex · Lcom/estela/music/data/EstelaData;->poblar(Ljava/util/List;)V` —
463 insns.

* Empty library → one placeholder track titled **"Sin canciones en el teléfono"**,
  artist and album `"—"`, duration **60000 ms**, albumId `"ph0"`, folder
  `"Música"`, URI empty, size `0`.
* Artist id: `"ar_" + artist.hashCode().toString().replace("-", "n")`.
* Album id: the platform album id; `artistId` = the artist id of its first track;
  year `if (t.year > 0) t.year else 0`; kind `"abstracto"`; tint
  `paletaPara(t.album)[1]`.
* Extension shown: `path.substringAfterLast('.').toUpperCase().take(5)`,
  blank → `"AUDIO"`.
* Duration in seconds: `(durationMs / 1000).coerceAtLeast(1)`.
* Bitrate: `size * 8 / durationMs` (`0` when duration is 0).
* Size in MB: `size / (1024f * 1024f)`, floored at `0.1`.
* Built-in list **"Tus favoritas"**: id `fav`, description
  `"Todo lo que marcaste con corazón"`, tint `#8f5fe8`.
* One built-in list per folder: id `"folder:" + folder`, title = folder,
  description `"Canciones de " + folder`, tint `#35507a`, tracks = that folder's
  ids (single `groupBy`, not a per-folder filter).

**Scan rule.** `classes9.dex · com.estela.music.data.MediaScanner;->scan(...)`:
query `MediaStore.Audio.Media.EXTERNAL_CONTENT_URI`, sort
`DATE_ADDED DESC`, and the selection is `IS_MUSIC != 0` plus, when
`ignorarCortos` (default `true`, stored as `ignorar_cortos`), `DURATION > 30000`.
Missing title → file stem, else `"Desconocido"`; missing artist → `"Artista
desconocido"`; missing album → `"Álbum desconocido"`; `<unknown>` is treated as
missing; `dateAdded = DATE_ADDED * 1000`; year kept only when in `1900..2100`;
folder = the path's last-but-one segment, blank → `"Música"`.

## 4. Playback effects

`classes9.dex · Lcom/estela/music/playback/PlaybackFx;->apply(ILjava/util/List;Z)V`
— 134 insns.

* No-op when the audio session id is `<= 0`.
* Builds an `Equalizer` for the session and pushes each slider value into the
  device band range: `level = min + (max - min) * (v / 100)` with `v` clamped to
  `0..100` and a per-band default of `50` (`bands.getOrElse(i) { 50 }`).
* Bass boost: `BassBoost.setStrength(600)` (`0x258`) when the toggle is on.

**Five bands.** `ui/EstelaApp.kt` holds `bands = listOf(50,50,50,50,50)` and the
sheet (`ui/sheets/Sheets.kt`) labels them `60 Hz · 230 Hz · 910 Hz · 4 kHz ·
14 kHz` and shows each value `-50` (relative gain). Presets `EQ_PRESETS`:

| Preset | Bands |
|---|---|
| Plano | 50, 50, 50, 50, 50 |
| Cálido | 72, 64, 52, 44, 40 |
| Voz | 34, 46, 72, 68, 48 |
| Brillante | 40, 46, 54, 70, 82 |
| Fiesta | 82, 62, 42, 62, 76 |

**Desktop adaptation:** there is no system equalizer to attach to, so the EQ and
bass boost drive an on-screen curve only. This is a platform limit, not a ported
formula.

## 5. Lyrics parsing

`classes9.dex · Lcom/estela/music/data/LyricsParser;`

| Method | insns |
|---|---|
| `leerTexto(String)LetraLeida` | driver: metadata → LRC → STR → plain |
| `parsearLrc(List,long)Letra` | 252 |
| `parsearStr(List)Letra` | 253 |
| `aSegundos(String,String,String)D` | 42 |
| `aSegundosSrt(String,String,String,String)D` | 47 |
| `decodificar([B)String` | 108 |
| `duracionDesde(String)Long` | parses `[length:]` |

Regexes (exact source):

| Field | Pattern |
|---|---|
| TAG_TIEMPO | `\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]` |
| TAG_META | `^\[([A-Za-z][A-Za-z0-9_#]*)\s*:\s*([^\]]*)]` |
| TAG_PALABRA | `<\s*\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?\s*>` |
| LINEA_SRT | `^\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{1,2})[,.](\d{1,3})\s*-->\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{1,2})[,.](\d{1,3}).*$` |
| LINEA_STR_CORCHETE | `^\s*\[(?:(\d{1,2}):)?(\d{1,2}):(\d{1,2})[,.](\d{1,3})]\s*(.*)$` |

Rules:

* A leading `\uFEFF` BOM is stripped; lines split on `\n` after normalising
  `\r\n`/`\r`.
* Metadata `[ti:]`, `[ar:]`, `[al:]`, `[length:]`, `[offset:]` are captured, not
  displayed; keys are matched case-insensitively.
* **LRC**: timestamps `[mm:ss]`, `[mm:ss.xx]`, `[mm:ss:xx]`; several stamps on
  one line repeat the text. `TAG_PALABRA` word tags are removed. Every mark is
  shifted by `offset / 1000 s` and clamped at `0`. Untimed lines are **dropped**;
  a file with no timed line at all falls through to STR and then to plain text.
* **STR/SRT**: a `-->` range line starts a cue; following non-blank, non-pure-
  number lines join with spaces. Bracket form `[hh:mm:ss,mmm]text` also accepted.
  Times: `h*3600 + m*60 + s + ms/1000`.
* **Plain text**: every line that is not blank, not `#`/`//` and not a
  `[key:value]` metadata line.
* `decodificar`: UTF-8 BOM, UTF-16LE/BE BOM, then a **strict** decode pass over
  `UTF-8`, `GB18030`, `GBK`, `Big5`, `Shift_JIS`, `windows-1252`, finally
  `ISO-8859-1`.
* `Letra.sincronizada` is true when `tiempos` is non-empty and the same length
  as `lineas`; `indiceEn(t)` is the last index whose time is `<= t` (or `-1`
  when `lineas` is empty or the lyric is not synchronised).

`classes9.dex · Lcom/estela/music/data/Letra;->indiceEn(D)I` — 31 insns.

## 6. Lyrics matching

`classes9.dex · Lcom/estela/music/data/LyricsMatcher;`

| Method | insns |
|---|---|
| `<clinit>()V` (regexes + RUIDO set) | 238 |
| `normalizar(String,boolean)String` | 146 |
| `variantes(String)List` | 38 |
| `similitud(String,String)D` | 66 |
| `contencion(String,String)D` | 57 |
| `jaccard(String,String)D` | 56 |
| `jaroWinkler(String,String)D` | 57 |
| `levenshteinRatio(String,String)D` | 20 |
| `similitudNombre(String,String)D` | 35 |
| `notas(PistaClave,LetraArchivo)Notas` | 199 |
| `esCandidato(Notas)Z` | 109 |
| `asignar(List,List)Map` | 178 |
| `$Notas->getTotal()D` | 18 |

Regexes (exact source strings):

| Field | Pattern |
|---|---|
| DIACRITICOS | `\p{Mn}+` |
| NO_ALFANUM | `[^\p{L}\p{N}]+` |
| NUMERO_INICIAL | `^\s*\d{1,3}\s*[-._)]\s*` |
| CORCHETES | `[\[(]([^\)]*)[\])]` |

`RUIDO` is a 53-word set: official, oficial, lyric, lyrics, letra, letras, lrc,
audio, video, vid, music, musica, visualizer, visualiser, mv, hd, 4k, hq, uhd,
remaster, remastered, remasterizado, master, masterizado, full, completo,
complete, version, sped, slowed, reverb, nightcore, instrumental, karaoke, cover,
live, vivo, acoustic, acustico, unplugged, extended, edit, feat, ft, featuring,
prod, produced, remix, bootleg, demo, take, session, radio.

`normalizar(entrada, quitarCorchetes)`:

```
NFD → drop \p{Mn} → lowercase(Locale.ROOT)
→ NUMERO_INICIAL → " "
→ CORCHETES:  false: drop the group
              true:  drop it if it contains a RUIDO word, else keep its text
→ NO_ALFANUM → " " → trim
→ split on spaces, drop RUIDO tokens; if every token was noise, keep them all
→ join with " "
```

`contieneRuido(bloque)` = after NFD/lowercase/non-alphanumeric→space, true when
the block is empty or any token is in `RUIDO`.

`sinExtension(nombre)`: strips the last `.ext` only when the dot is not first,
the extension is 2..6 chars and all alphanumeric.

`variantes(nombre)` = `{normalizar(sinExtension(nombre), false),
normalizar(sinExtension(nombre), true)}`, de-duplicated, falling back to `[""]`.

`similitud(a, b)` — **not** a weighted blend, it is a maximum:

```
if a and b both empty      -> 1
if either empty            -> 0
if a == b                  -> 1
max( levenshteinRatio(a,b),
     jaroWinkler(a,b),
     0.97 * contencion(a,b),
     jaccard(a,b) )
```

* `contencion` (57): `|A∩B| / min(|A|, |B|)` over space-split token sets.
* `jaccard` (56): `|A∩B| / |A∪B|`; both empty → 1.
* `jaroWinkler` (57): if Jaro `< 0.7` return it unchanged; otherwise
  `J + prefix*0.1*(1-J)` with prefix capped at `min(4, shorter length)`.
* `levenshteinRatio` (20): `1 - levenshtein/max(len)`.

`similitudNombre(a, b)` = best `similitud` over every pair of
`variantes(a) × variantes(b)` (short-circuits at 1).

`notas(pista, archivo)` builds six scores:

| Field | Formula |
|---|---|
| nombre | `max(simNombre(base, archivo), simNombre(base, titulo))` |
| tituloMeta | `simNombre(lrc[ti], titulo)` if present else `0` |
| meta | weighted mean of available `[ti]`(1.0), `[ar]`(0.6), `[al]`(0.4); `0.5` if none |
| dur | `\|lrc[length]/1000 - durSeg\|`: `<=2s → 1`, `>=12s → 0`, else `1-(d-2)/10`; `0.5` if unknown |
| carpeta | same directory `1.0`; same folder name `0.8`; else `0.3` |
| fecha | `\|mtime diff\|/86400000`: `<=0.5d → 1`, `>=30d → 0`, else `1-days/30`; `0.5` if unknown |

`Notas.getTotal()` — 18 insns:

```
total = 0.55*nombre + 0.12*meta + 0.12*dur + 0.09*carpeta + 0.12*fecha
```
constants: `0.55` @0000, `0.12` (meta, reused for dur) @000a/@0013, `0.09`
(carpeta) @0015, `0.12` (fecha) @0020. The five weights sum to `1.00`.

`esCandidato(n)` — 109 insns — returns true when any of:

```
nombre >= 0.97                                                        @0074
nombre >= 0.82 && (carpeta >= 0.79 || dur >= 0.8  || meta >= 0.75)    @0004
nombre >= 0.62 && dur >= 0.8                                          @0016
nombre >= 0.62 && meta >= 0.75 && dur >= 0.5                          @0097
carpeta >= 0.79 && fecha >= 0.85 && nombre >= 0.45                    @00a7
tituloMeta >= 0.90 && dur >= 0.8                                      @0053
dur >= 0.8 && meta >= 0.75 && nombre >= 0.35                          @00c0
```

(thresholds live at `carpeta@0026=0.79`, `dur@0036=0.8`, `meta@0046=0.75`,
`fecha@0063=0.85`.)

`asignar(pistas, archivos)` — 178 insns — clears the `variantes`/`similitud`
caches, keeps each `(pista, archivo)` pair only when `total >= 0.55` **and**
`esCandidato(n)`, sorts by `total` descending then `nombre` descending, and
greedily assigns one lyric file per track (and one track per file).

## 7. Preferences

`classes9.dex · Lcom/estela/music/data/EstelaPrefs;` — a single
`SharedPreferences` file named `estela_prefs`.

| Key | Stored as | Meaning |
|---|---|---|
| `liked` | string set | favourite track ids |
| `recientes` | `\n`-joined string | search history |
| `plays` | JSON array `{id,n}` | play count per track |
| `daily` | JSON array `{d,s}` | seconds per day (`yyyy-MM-dd`) |
| `lists` | JSON array `{id,title,desc,tint,tracks}` | user lists |
| `folders_off` | string set | disabled folders |
| `titles` | JSON object | id → user title override |
| `lyrics` | JSON object `{id:{l:[...],t:[...]}}` | chosen lyrics (old `{id:[...]}` still read) |
| `lyrics_index` | JSON object `{full,dirs}` | last full scan time + folders that had lyrics |
| `ignorar_cortos` | boolean, default `true` | drop tracks `<= 30 s` |
| `aj_*` | bool/float/string | generic settings accessors |

The port mirrors these under a single `prefs.json` (`model.rs::Prefs`), plus its
own keys for volume, speed, shuffle, repeat, gapless, lyrics-auto and the EQ
bands (`eq`, 5 values).

## 8. Transport

`classes9.dex · Lcom/estela/music/playback/PlayerHolder;`

| Method | insns | Rule |
|---|---|---|
| `play(Track)V` | 20 | single track, `prepare()` + `play()` |
| `playList(List,I)V` | 67 | clear queue, add all, `seekTo(index,0)`, play |
| `setSpeed(F)V` | 17 | `coerceIn(0.25, 3.0)` (`0.25` @000e, `3.0` @0010) |
| `setGapless(Z)V` | — | `pauseAtEndOfMediaItems(!gapless)` |

* **Speed picker**: the sheet (`ui/sheets/Sheets.kt`) offers exactly
  `{0.75, 1.0, 1.25, 1.5, 2.0}`; the engine clamp is the wider `0.25..3.0`.
* **Previous** (`ui/EstelaApp.kt::saltar(-1)`): when `pos > 3f` (seconds) it
  restarts the current song (`seekTo(0)`); otherwise it moves one index back.
* **Repeat** mode `1` wraps forward from the end to index `0`; mode `2` repeats
  the current item.
* **Auto-follow**: when the queue runs out with `autoSeguir`, it appends up to
  **4** random not-yet-queued tracks before restarting.
* `currentTrack`, `positionMs`, `durationMs`, `currentIndex`, `isPlaying`,
  `audioSessionId` are the derived getters the UI reads.

Behaviour mirrored by `player.rs`: single-track play, list play from an index,
toggle/pause/resume, seek, speed, gapless, and the derived getters. The port
keeps the `3 s` previous threshold and the five speed choices.

## 9. Navigation and copy

The original bottom `NavigationBar` has exactly **four** destinations, in order:

1. `inicio` — "Inicio"
2. `biblioteca` — "Biblioteca"
3. `carpetas` — "Carpetas"
4. `buscar` — "Buscar"

Everything else (Favoritas, Listas, Ajustes, Estadísticas, Colección, the
Ecualizador sheet, the collection screen) is reached by buttons, sheets or
card taps, not by a fixed bar. Home offers quick-access cards **Favoritas** and
**Listas**; its header has **Estadísticas** and **Ajustes** icons.

The port maps the four destinations to a left rail and additionally exposes
Favoritas, Listas, Estadísticas and Ajustes as rail entries, plus an
always-visible now-playing bar. Authentic strings reused verbatim include:
"Tu música deja estela", "¿Qué quieres escuchar?",
"Título, artista, álbum, lista o carpeta", "Reproducir todo", "Aleatorio",
"Recientes", "Añadidas hace poco", "Las que más suenan", "Mezcla de tu música",
"Aún no tienes favoritas", "La fila está vacía", "Añadir a la fila",
"Ya está en la fila", "Toca un verso para saltar ahí", "Letras automáticas",
"Pon un archivo .lrc junto a la canción o elígelo a mano.",
"Velocidad de reproducción", "Ver como cuadrícula",
"Mantén y arrastra para reordenar",
"Estela siempre se ve de noche; el tema claro llegará después".

## 10. Desktop adaptations (deliberate, not ported formulas)

* **Window**: landscape 1280×720 (scales with DPI), 900×520 minimum.
* **Metadata**: the phone reads `MediaStore`; the desktop walks a folder and
  parses ID3v1/v2, Vorbis comments, MP4 `ilst` and RIFF headers directly
  (`scan.rs`). Embedded covers come from ID3 `APIC`, FLAC `PICTURE` and MP4
  `covr`. The desktop does not apply the phone's `DURATION > 30 s` filter.
* **Deleting** a selected song removes it from the library for the session; the
  file on disk is never destroyed.
* **Audio output** is optional (`--features audio`, `rodio`). Without it the
  transport clock still drives the UI and lyrics.
* **Screenshot mode** (`--screenshot <file.png> [--frames N]`) opens unfocused
  behind other windows, draws N frames (default 120/150), writes the framebuffer
  and exits.
* **Build**: the Windows GNU target needs `dlltool.exe` (and the `as.exe` it
  calls) for `raw-dylib` crates. rustup ships `dlltool` inside the toolchain's
  `self-contained` folder but keeps it off PATH, and Cargo cannot override PATH
  for rustc. `tools/rustc-launcher.exe` — a small wrapper built from
  `tools/rustc-launcher.c` — prepends a full MinGW-w64 `bin` directory and runs
  the real rustc with Cargo's original arguments, so a clean `cargo build` works
  from any shell. It honours `ESTELA_MINGW_BIN`, then falls back to the installed
  MinGW-w64 locations.

## 11. First-run welcome overlay (source-verified)

The original Kotlin sources sit beside the APK, so these values are read from
source rather than inferred from bytecode. They are mirrored in
`mechanics.json` under the `welcome` group.

* `EstelaApp.kt:196` starts with `ver_bienvenida = true`; finishing the intro
  writes `false` (`EstelaApp.kt:1544-1547`). The desktop `Prefs` carries the
  same key.
* `WelcomeScreen.kt:98-102` paints a vertical gradient
  `#241534 -> #1d1228 -> #1d1228`. The desktop draws the same three-stop mesh.
* `WelcomeScreen.kt:113-124` shows three progress dots; the active one is 28 dp
  wide, the others 8 dp, with 6 dp gaps and an 8 dp height.
* `WelcomeScreen.kt:139-144` changes pages with `fadeIn(320 ms) + slideIn(1/5
  width)` against `fadeOut(160 ms) + slideOut(-1/5 width)`. The desktop uses a
  320 ms fade and a 0.2-width slide.
* `WelcomeScreen.kt:154-166` lays out six covers in two rows of three, 112 dp
  tall with 10 dp gaps and an 18 dp top offset on the middle column; even
  indices are circles, odd ones 26 dp rounded squares.
* `WelcomeScreen.kt:170-175` renders the headline at `34 sp * 1.3` with
  `lineHeight = 40 sp * 1.05`; the desktop uses 44.2 units at the same ratio.
* `WelcomeScreen.kt:83-93` advances the scan counter every 80 ms per track,
  updates the displayed path, then waits 650 ms before closing.
* `WelcomeScreen.kt:358-371` animates the scan circle with a 2200 ms linear
  phase and an 1800 ms reversed pulse; `WelcomeScreen.kt:231-235` animates the
  intro orbit over 6000 ms. `LightOrbit.kt:61-65` gives the five dash shares
  34/22/12/5/3 % of the perimeter. The desktop reproduces all five strokes
  and both scan timings.

---

## 12. Motion constants (DEX + source verified)

All four components below are in `com.estela.music.ui.components.MotionKt`.
Compose's `tween(ms)` is linear in the animated value; the desktop port drives
the same piecewise-linear curves from `ctx.input().time`.

### LikeHeart / SparkBurst

`classes6.dex · MotionKt$LikeHeart$1$1;->invokeSuspend(Object)Object` — 119 insns:

```
snap 1.0                         @0009  (0x3f800000)
animate 1.45, tween(140)          @0060 (0x3fb9999a), @0067 (0x8c = 140)
animate 0.9,  tween(110)          @0083 (0x3f666666), @008a (0x6e = 110)
animate 1.0,  tween(150)          @00aa (0x96 = 150)
```

Source: `Motion.kt:78-82`. The port's `motion::like_scale` reproduces
`1 → 1.45 → .9 → 1` with exactly `140/110/150 ms`.

`classes6.dex · MotionKt$SparkBurst$1$1;->invokeSuspend(Object)Object` — 51 insns:
`animateTo(1f, tween(520))` — `0x208 = 520` @003a. The draw lambda
`MotionKt;->SparkBurst_RPmYEkk$lambda$21$lambda$20(...)` — 88 insns — carries
`30 dp` @000b (`0x1e`) and the shrink factor `.7` @0047 (`0x3f333333`).
Source `Motion.kt:123-142`: **8** particles at `i * PI/4`, radius
`30.dp * p`, alpha `1-p`, particle radius `3.dp * (1 - .7*p)`. The desktop
`like_button` draws the eight sparks and the heartbeat using these values.

### AnimatedSwitch

`classes6.dex · MotionKt;->AnimatedSwitch-vZAX7A0(...)` — 565 insns:

| Value | Offset | Encoding |
|---|---|---|
| thumb target `21.dp` | @0142 | `const/16 0x15` |
| spring damping ratio `.5` | @0153 | `0x3f000000` |
| spring stiffness `600` | @0155 | `0x44160000` |
| colour `tween(220)` | @0181 | `const/16 0xdc` |
| rail `46.dp × 28.dp` | @01cf / @01d8 | `0x2e` / `0x1c` |
| thumb `22.dp` | @03ae | `const/16 0x16` |

Source `Motion.kt:159-180`: thumb off `3.dp`, on `21.dp`, `spring(dampingRatio =
.5f, stiffness = 600f)`, both colours `tween(220)`. The desktop
`motion::SwitchAnim` uses the analytic step response of that exact spring and
`motion::animated_switch` draws the 46×28 rail and 22 dp thumb; it replaces the
bass and shuffle checkboxes.

### PlayPauseIcon

`classes6.dex · MotionKt;->PlayPauseIcon_N8B1yIo$lambda$32$lambda$31(...)` — 22
insns: `fadeIn(tween(180))` @0005 (`0xb4`), `fadeOut(tween(140))` @0016
(`0x8c`). `classes6.dex · MotionKt$PlayPauseIcon$2$1$1;->invokeSuspend` —
85 insns: `1.16` @0025 (`0x3f947ae1`), `tween(170)` @002c (`0xaa`), `1.0`
@0049, `tween(130)` @004f (`0x82`), `tween(320)` @0071 (`0x140`).
Source `Motion.kt:198-220` supplies the start values `.4f` scale and `-70f`
rotation. The desktop play/pause button applies all six values: scale
`.4 → 1.16 → 1`, rotation `-70° → 0°`, fade-in 180 ms / fade-out 140 ms.

### Welcome scan and orbit (DEX confirmation of §11)

`classes9.dex · WelcomeScreenKt;->WelcomeScreen$1$1;->invokeSuspend` — 89 insns:
`delay(80)` @0045 (`const-wide/16 0x50`) and `delay(650)` @0097
(`const-wide/16 0x28a`). `WelcomeScreenKt;->ScanCircle` — 287 insns:
`0x898 = 2200` @003a (phase) and `0x708 = 1800` @0067 (pulse).
`ScanCircle$lambda$34$lambda$33$lambda$32` — 164 insns decodes to
`10 dp` @0012, `alpha .12` @0031, `TAU` @0069, `dash .2` @006e/@00c7 and
`inner radius .78` @00d2. `LightOrbit.kt:61-65` gives the five stroke shares
`34/22/12/5/3 %`, alphas `.10/.18/.42/.55/.95`, widths `1.6/1.6/1.8/5/1.9 dp`
and offsets `0/.17/.34/.51/.51`; `WelcomeScreen.kt:231-235` sets the orbit
period to `6000 ms`. These are now named constants in `motion.rs` and drive the
port's intro and scan renderer, not inline guesses.
