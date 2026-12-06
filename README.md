# Estela Music

![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)
![Platform: Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)

Reproductor de música local para Android. Cada versión está en su propia
carpeta, con el código fuente y los APK juntos, para que puedas compilarla o
instalar el APK que quieras sin buscar entre carpetas mezcladas.

<p align="center">
  <img src="docs/screenshots/01-inicio.png" width="240" alt="Inicio de Estela">
  <img src="docs/screenshots/03-reproductor.png" width="240" alt="Reproductor de Estela">
  <img src="docs/screenshots/02-biblioteca.png" width="240" alt="Biblioteca de Estela">
</p>

## Estado rápido

| | |
|---|---|
| **Android recomendado** | **`1.0.2-fix` (versionCode 6)**, superior a 1.0.3 |
| **Port de escritorio** | **Experimental**, no recomendado para uso diario |
| **Carátulas** | Se leen de la **metadata** del archivo; incrusta la carátula en tus canciones |
| **Música de las capturas** | 10 pistas **CC0**, sin copyright |

## Elegir una versión

> **Recomendada: `1.0.2-fix` (versionCode 6).** Es **superior a 1.0.3**:
> incluye todas las correcciones de 1.0.2 y además arregla reproducción, cola,
> tema, borrado, notificaciones, fundido, ReplayGain, salida de audio,
> metadatos y ajustes. La 1.0.3 solo tiene cambios menores y no incorpora esas
> correcciones.

| Versión | Código | APK recomendado | Carpeta |
|---|---:|---|---|
| 1.0.0 | 1 | [`estela-1.0.0-release-signed-debug-key.apk`](releases/1.0.0/apk/estela-1.0.0-release-signed-debug-key.apk) | [`releases/1.0.0`](releases/1.0.0) |
| 1.0.1 | 2 | [`estela-1.0.1-release-signed-debug-key.apk`](releases/1.0.1/apk/estela-1.0.1-release-signed-debug-key.apk) | [`releases/1.0.1`](releases/1.0.1) |
| 1.0.2 | 3 | [`estela-1.0.2-release-signed-debug-key.apk`](releases/1.0.2/apk/estela-1.0.2-release-signed-debug-key.apk) | [`releases/1.0.2`](releases/1.0.2) |
| 1.0.3 | 4 | [`estela-1.0.3-release-signed-debug-key.apk`](releases/1.0.3/apk/estela-1.0.3-release-signed-debug-key.apk) | [`releases/1.0.3`](releases/1.0.3) |
| **1.0.2-fix** | 6 | [`estela-1.0.2-fix-v6-final.apk`](releases/1.0.2-fix/apk/estela-1.0.2-fix-v6-final.apk) | [`releases/1.0.2-fix`](releases/1.0.2-fix) |

- Los APK `*-signed-debug-key.apk` están firmados con clave debug: sirven para
  probar, no para publicar en tiendas.
- Los `*-unsigned.apk` no están firmados; hay que firmarlos antes de instalar.
- La versión **1.0.2-fix** es una copia local corregida de 1.0.2; no es una
  release original, pero es la más completa y la recomendada.
- Versiones históricas: [`history/1.0-initial`](history/1.0-initial).
- Variantes experimentales: [`experiments/`](experiments/).
- **Port de escritorio: [`desktop-port/`](desktop-port/) — enteramente
  experimental.** No es el producto principal, no está probado a fondo y puede
  fallar. Para usar Estela, usa el APK de Android.

## Capturas

Las capturas están hechas en MEmu Player (Android 9, vertical, 1080 px de
ancho) con la 1.0.2-fix y solo las 10 canciones CC0 de la demo. No se ven
canciones de otros artistas ni notificaciones de otras apps. En las que tenían
barra de estado se recortó la barra para eliminar cualquier icono.

| Inicio | Reproductor | Biblioteca |
|:---:|:---:|:---:|
| <img src="docs/screenshots/01-inicio.png" width="230" alt="Inicio"> | <img src="docs/screenshots/03-reproductor.png" width="230" alt="Reproductor"> | <img src="docs/screenshots/02-biblioteca.png" width="230" alt="Biblioteca"> |

[Ver todas las capturas](docs/SCREENSHOTS.md) ·
[Música de la demo (CC0)](docs/DEMO-MUSIC.md).

## Carátulas y metadatos

Estela lee la **carátula real** incrustada en la metadata del archivo (ID3
`APIC` en MP3, `PICTURE` en FLAC, `covr` en M4A, etc.) o la que Android tenga
asociada al álbum. La mayoría de las canciones ya suelen traer una; si el
archivo no la trae, la app genera una portada abstracta de respaldo.

Para ver la carátula real de **tus canciones**, incrústala en la metadata antes
de copiarlas al teléfono. Guía y ejemplos: [`docs/CARATULAS.md`](docs/CARATULAS.md).

## Descargar solo una parte

No hace falta clonar los 602 MB de APK. Puedes bajar solo una versión, solo su
APK o solo su código con **sparse checkout**:

```bash
git clone --depth 1 --filter=blob:none --no-checkout \
  https://github.com/Emilianordz-dev/Estela-Music.git
cd Estela-Music
git sparse-checkout init --cone
git sparse-checkout set releases/1.0.2-fix
git checkout main
```

También hay scripts listos:

```powershell
.\scripts\clone-part.ps1 releases/1.0.2-fix
```

```bash
bash scripts/clone-part.sh releases/1.0.2-fix
```

Guía completa: [`docs/PARTIAL-CLONE.md`](docs/PARTIAL-CLONE.md).
Descargas directas de APK: [`docs/DOWNLOADS.md`](docs/DOWNLOADS.md).

## Estructura

`Estela-Music` es la **raíz del repositorio**. Lo que se publica es su
contenido: las carpetas de primer nivel son `releases/`, `experiments/`,
`history/`, etc. No se debe subir `Estela-Music` como una carpeta dentro de otro
repositorio.

```text
Estela-Music/  ← raíz del repositorio
├── releases/
│   ├── 1.0.0/     README + source/ + apk/
│   ├── 1.0.1/
│   ├── 1.0.2/
│   ├── 1.0.3/
│   └── 1.0.2-fix/
├── history/
│   └── 1.0-initial/
├── experiments/
│   ├── 1.0-anim-1/ … 1.0-anim-7/
│   ├── 1.0-anim-debug/
│   └── 1.0-real/
├── legacy/        Copias antiguas, duplicados y APK con otra firma
├── desktop-port/  Port nativo en Rust 1.1.0 (EXPERIMENTAL)
├── archive/       ZIP histórico y snapshot limpio
├── docs/          Compilación, firma, inventario y checklist
├── scripts/       Clonado parcial por versión
├── LICENSE
├── NOTICE.md
├── CREDITS.md
├── CONTRIBUTING.md
├── SECURITY.md
└── CHANGELOG.md
```

Cada carpeta de versión contiene:

```text
1.0.2/
├── README.md      Qué es, APK, notas y enlaces
├── source/        Proyecto Android Gradle
└── apk/           APK de esa versión
```

## Compilar

Requisitos: JDK 17, Android SDK con `compileSdk 35` y Android Build Tools.

```bash
cd releases/1.0.2/source
./gradlew assembleDebug
```

Cada proyecto conserva su `local.properties` para compilar en este PC; Git lo
ignora. Si cambias de equipo, actualiza la ruta del SDK. Instrucciones completas
en [`docs/BUILDING.md`](docs/BUILDING.md).

## Firmas

La mayoría de los APK firmados usan la clave Android Debug:

```text
SHA-256: 725b045e2d644caf76db2eb70bfc71557c4754ef2b499c227dd1e3120cda6a31
```

Hay un APK antiguo con otra firma en `legacy/`. No se incluye ningún keystore.
Detalles en [`docs/SIGNING.md`](docs/SIGNING.md).

## Documentación

- [`INVENTORY.md`](INVENTORY.md): mapa completo de origen → copia.
- [`versions.json`](versions.json): versiones y rutas en formato JSON.
- [`docs/APK-INVENTORY.csv`](docs/APK-INVENTORY.csv): APK con tamaño, firma y SHA-256.
- [`docs/BUILDING.md`](docs/BUILDING.md): compilar y firmar.
- [`docs/APK-GUIDE.md`](docs/APK-GUIDE.md): qué APK elegir.
- [`docs/DOWNLOADS.md`](docs/DOWNLOADS.md): enlaces directos a los APK.
- [`docs/PARTIAL-CLONE.md`](docs/PARTIAL-CLONE.md): clonar solo una versión o parte.
- [`docs/SCREENSHOTS.md`](docs/SCREENSHOTS.md): galería completa de capturas.
- [`docs/DEMO-MUSIC.md`](docs/DEMO-MUSIC.md): las 10 canciones CC0 de las capturas.
- [`docs/CARATULAS.md`](docs/CARATULAS.md): carátulas en la metadata de tus canciones.
- [`docs/GITHUB-CHECKLIST.md`](docs/GITHUB-CHECKLIST.md): qué incluir al publicar.
- [`docs/GITHUB-METADATA.md`](docs/GITHUB-METADATA.md): descripción, temas y tags sugeridos.
- [`docs/PUBLISHING.md`](docs/PUBLISHING.md): publicar desde la raíz correcta.

## Licencia y créditos

Todo el contenido de este repositorio se distribuye bajo la licencia **MIT**.
Consulta [`LICENSE`](LICENSE) y [`NOTICE.md`](NOTICE.md).

Desarrollo realizado con asistencia de IA. Consulta [`CREDITS.md`](CREDITS.md).
