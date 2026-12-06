# Estela — desktop port

A native desktop rebuild of the Android music player **Estela**
(`com.estela.music`), made with Rust and `egui`/`eframe`. The window opens in
landscape and keeps the original dark look, navigation, library grouping,
generated cover art, lyrics handling and Spanish copy.

## Credits

* Original Android app: **Estela** (`com.estela.music`). All visual design,
  wording and behaviour reproduced here come from that app; this project is an
  independent desktop reimplementation for it.
* The constants, formulas and thresholds carried over are documented in
  [`MECHANICS.md`](MECHANICS.md) and mirrored machine-readably in
  [`mechanics.json`](mechanics.json), each with the DEX method it was read from.
* Original app code is not included; every source file here is written fresh.

## Build

```
cargo build
```

The pinned toolchain is `stable-x86_64-pc-windows-gnu` (see
`rust-toolchain.toml`). On Windows the GNU target needs `dlltool.exe` (and the
`as.exe` it spawns) for `raw-dylib` crates; the small wrapper
`tools/rustc-launcher.exe` (source in `tools/rustc-launcher.c`) puts a full
MinGW-w64 `bin` directory on PATH for rustc, so a clean build works from any
shell. Set `ESTELA_MINGW_BIN` to point the wrapper at a different toolchain.

## Run

```
cargo run --release
```

Or run the built binary directly. Use **Trae tu música** / **Buscar mi música**
to choose a folder; ID3v1/v2, Vorbis, MP4 and RIFF tags plus embedded covers are
read directly.

Optional real audio output (a simulated transport clock is used otherwise):

```
cargo run --release --features audio
```

## Instalador

El directorio `installer/` contiene scripts para instalar Estela en Windows:

- `build-release.bat`: compila en modo release (con audio).
- `install.ps1`: copia el binario a `Program Files\Estela` y crea acceso directo.
- `uninstall.ps1`: desinstala.
- `EstelaSetup.iss`: plantilla Inno Setup (requiere ISCC.exe).
- `EstelaInstaller.exe`: instalador autocontenido (generado con `installer/crate`).

Ejecuta `EstelaInstaller.exe` como administrador, o `build-release.bat` + `install.ps1`.

## Screenshot mode

```
estela --screenshot out.png [--frames 150]
```

Opens without focus and behind other windows, draws the requested number of
frames, writes the window image, and exits. The checked-in render is
[`screenshots/estela-inicio.png`](screenshots/estela-inicio.png).