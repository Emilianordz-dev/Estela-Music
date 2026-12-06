# Inventario de Estela

Fecha de organización: 2026-12-05.

`Estela-Music` es la raíz del repositorio. Las versiones están distribuidas en
carpetas de primer nivel; no hay una carpeta contenedora que las oculte.

## Origen → copia

| Carpeta nueva | Origen | Versión | versionCode |
|---|---|---|---|
| `history/1.0-initial/source` | `Estela` | 1.0 | 1 |
| `experiments/1.0-anim-1/source` | `EstelaAnim` | 1.0 | 1 |
| `experiments/1.0-anim-2/source` | `EstelaAnim2` | 1.0 | 1 |
| `experiments/1.0-anim-3/source` | `EstelaAnim3` | 1.0 | 1 |
| `experiments/1.0-anim-4/source` | `EstelaAnim4` | 1.0 | 1 |
| `experiments/1.0-anim-5/source` | `EstelaAnim5` | 1.0 | 1 |
| `experiments/1.0-anim-6/source` | `EstelaAnim6` | 1.0 | 1 |
| `experiments/1.0-anim-7/source` | `EstelaAnim7` | 1.0 | 1 |
| `experiments/1.0-anim-debug/source` | `EstelaAnimDebug` | 1.0 | 1 |
| `experiments/1.0-real/source` | `EstelaReal` | 1.0 | 1 |
| `releases/1.0.0/source` | `EstelaRelease1.0` | 1.0 | 1 |
| `releases/1.0.1/source` | `EstelaRelease1.0.1` | 1.0.1 | 2 |
| `releases/1.0.2/source` | `EstelaRelease1.0.2` | 1.0.2 | 3 |
| `releases/1.0.3/source` | `EstelaRelease1.0.3` | 1.0.3 | 4 |
| `releases/1.0.2-fix/source` | `EstelaRelease1.0.2-FIX` | 1.0.2-fix | 6 |

No se copiaron `.gradle`, `.kotlin`, `build` ni APK dentro de las carpetas de
código. Los APK están en la carpeta `apk/` de cada versión. Cada proyecto
conserva su `local.properties` para compilar en este PC, pero está ignorado por
Git.

## APK finales recomendados

**`1.0.2-fix` es la versión recomendada y es superior a 1.0.3.**

| Versión | APK |
|---|---|
| **1.0.2-fix** | `releases/1.0.2-fix/apk/estela-1.0.2-fix-v6-final.apk` |
| 1.0.0 | `releases/1.0.0/apk/estela-1.0.0-release-signed-debug-key.apk` |
| 1.0.1 | `releases/1.0.1/apk/estela-1.0.1-release-signed-debug-key.apk` |
| 1.0.2 | `releases/1.0.2/apk/estela-1.0.2-release-signed-debug-key.apk` |
| 1.0.3 | `releases/1.0.3/apk/estela-1.0.3-release-signed-debug-key.apk` |

## Todos los APK copiados

La firma `725b` es la clave Android Debug común. `unsigned` significa sin
firmar. `de5b` es otra clave distinta.

| APK | Versión | Firmado |
|---|---|---|
| `releases/1.0.0/apk/estela-1.0.0-release-signed-debug-key.apk` | 1.0 / 1 | 725b |
| `releases/1.0.0/apk/estela-1.0.0-release-unsigned.apk` | 1.0 / 1 | unsigned |
| `releases/1.0.1/apk/estela-1.0.1-release-signed-debug-key.apk` | 1.0.1 / 2 | 725b |
| `releases/1.0.1/apk/estela-1.0.1-release-unsigned.apk` | 1.0.1 / 2 | unsigned |
| `releases/1.0.2/apk/estela-1.0.2-release-signed-debug-key.apk` | 1.0.2 / 3 | 725b |
| `releases/1.0.2/apk/estela-1.0.2-release-unsigned.apk` | 1.0.2 / 3 | unsigned |
| `releases/1.0.3/apk/estela-1.0.3-release-signed-debug-key.apk` | 1.0.3 / 4 | 725b |
| `releases/1.0.3/apk/estela-1.0.3-release-unsigned.apk` | 1.0.3 / 4 | unsigned |
| `releases/1.0.3/apk/build/estela-1.0.3-build-signed-debug-key.apk` | 1.0.3 / 4 | 725b |
| `releases/1.0.3/apk/build/estela-1.0.3-build-unsigned.apk` | 1.0.3 / 4 | unsigned |
| `releases/1.0.2-fix/apk/estela-1.0.2-fix-v6-final.apk` | 1.0.2-fix / 6 | 725b |
| `releases/1.0.2-fix/apk/estela-1.0.2-fix-v6-unsigned.apk` | 1.0.2-fix / 6 | unsigned |
| `releases/1.0.2-fix/apk/intermediate/estela-1.0.2-fix-v5-completo.apk` | 1.0.2-fix / 5 | 725b |
| `releases/1.0.2-fix/apk/intermediate/estela-1.0.2-fix-v5-final.apk` | 1.0.2-fix / 5 | 725b |
| `releases/1.0.2-fix/apk/intermediate/estela-1.0.2-fix-v5-signed.apk` | 1.0.2-fix / 5 | 725b |
| `releases/1.0.2-fix/apk/intermediate/estela-1.0.2-fix-v5-todo.apk` | 1.0.2-fix / 5 | 725b |
| `releases/1.0.2-fix/apk/intermediate/estela-1.0.2-fix-v5-debug.apk` | 1.0.2-fix / 5 | 725b |
| `history/1.0-initial/apk/estela-1.0.0-initial-debug.apk` | 1.0 / 1 | 725b |
| `experiments/1.0-anim-1/apk/estela-1.0-anim-1-debug.apk` | 1.0 / 1 | 725b |
| `experiments/1.0-anim-2/apk/estela-1.0-anim-2-debug.apk` | 1.0 / 1 | 725b |
| `experiments/1.0-anim-3/apk/estela-1.0-anim-3-debug.apk` | 1.0 / 1 | 725b |
| `experiments/1.0-anim-4/apk/estela-1.0-anim-4-debug.apk` | 1.0 / 1 | 725b |
| `experiments/1.0-anim-5/apk/estela-1.0-anim-5-debug.apk` | 1.0 / 1 | 725b |
| `experiments/1.0-anim-6/apk/estela-1.0-anim-6-debug.apk` | 1.0 / 1 | 725b |
| `experiments/1.0-anim-7/apk/estela-1.0-anim-7-debug.apk` | 1.0 / 1 | 725b |
| `experiments/1.0-anim-7/apk/estela-1.0-anim-7-debug-legacy.apk` | 1.0 / 1 | 725b |
| `experiments/1.0-anim-debug/apk/estela-1.0-anim-debug-build.apk` | 1.0 / 1 | 725b |
| `experiments/1.0-real/apk/estela-1.0-real-debug.apk` | 1.0 / 1 | 725b |
| `legacy/estela-1.0.0-base-alt-signature.apk` | 1.0 / 1 | de5b |
| `legacy/duplicates/estela-1.0.2-installed-backup.apk` | 1.0.2 / 3 | 725b |
| `legacy/apk-backup/estela-1.0.0-debug-copy.apk` | 1.0 / 1 | 725b |
| `legacy/apk-backup/estela-1.0.0-real-debug-copy.apk` | 1.0 / 1 | 725b |
| `legacy/apk-backup/estela-1.0.0-anim-7-debug-legacy-copy.apk` | 1.0 / 1 | 725b |
| `legacy/apk-backup/estela-1.0.0-release-signed-debug-key-copy.apk` | 1.0 / 1 | 725b |
| `legacy/apk-backup/estela-1.0.0-release-unsigned-copy.apk` | 1.0 / 1 | unsigned |

## Archivos

- `archive/original/estela-1.0.0-initial-full.zip`: ZIP original de 95 MB.
  Ignorado por Git. Contiene caches `.gradle` y el APK debug inicial.
- `archive/estela-1.0.0-initial-source.zip`: snapshot limpio del código inicial.
- `desktop-port/estela-desktop-1.1.0`: port de escritorio en Rust.
- `desktop-port/estela-desktop-1.1.0-parity`: segunda variante del port.
- `docs/`: guías de compilación, firma, publicación y checklist para GitHub.
