# Checklist para GitHub

## Regla principal

`Estela-Music` es la raíz del repositorio. Se publica su **contenido**, no la
carpeta como subcarpeta. En GitHub deben verse directamente:

```text
releases/
experiments/
history/
legacy/
desktop-port/
archive/
docs/
README.md
LICENSE
...
```

No subas `Estela-Music` ni ninguna carpeta contenedora dentro del repositorio.
Eso ocultaría las versiones y los APK.

## Incluir en un repositorio limpio

- `README.md`, `INVENTORY.md`, `versions.json`
- `LICENSE`, `NOTICE.md`, `CREDITS.md`
- `CHANGELOG.md`, `CONTRIBUTING.md`, `SECURITY.md`
- `.gitignore`, `.gitattributes`, `.github/`
- `docs/`
- `scripts/` (clonado parcial)
- Releases completas:
  - `releases/1.0.0/`
  - `releases/1.0.1/`
  - `releases/1.0.2/`
  - `releases/1.0.3/`
  - `releases/1.0.2-fix/`
- `history/1.0-initial/`
- `experiments/` si quieres conservar las variantes.
- `desktop-port/` si quieres incluir el port de escritorio.

## APK recomendados

- `releases/1.0.0/apk/estela-1.0.0-release-signed-debug-key.apk`
- `releases/1.0.1/apk/estela-1.0.1-release-signed-debug-key.apk`
- `releases/1.0.2/apk/estela-1.0.2-release-signed-debug-key.apk`
- `releases/1.0.3/apk/estela-1.0.3-release-signed-debug-key.apk`
- `releases/1.0.2-fix/apk/estela-1.0.2-fix-v6-final.apk`

## Excluir de una publicación normal

- `archive/original/`: ZIP de 95 MB con caches; ya está en `.gitignore`.
- `legacy/apk-backup/`: copias duplicadas de APK antiguos.
- `legacy/duplicates/`: duplicados como el backup instalado.
- `releases/1.0.2-fix/apk/intermediate/`: APK v5 intermedios; el final es v6.
- `releases/1.0.3/apk/build/`: APK de build alternativo; el release está en
  `apk/`.
- APK `*-unsigned.apk`: no son instalables sin firmar.
- Cualquier `.idsig`, `.jks`, `.keystore`, `local.properties`, `.gradle`,
  `.kotlin`, `build/` o `target/`.

## Tamaño

Los 35 APK ocupan aproximadamente **602 MB** en total. GitHub limita a 100 MB
por archivo y recomienda repos pequeños. Opciones:

1. Subir solo los APK finales de cada release.
2. Usar **GitHub Releases** para los APK.
3. Usar **Git LFS** para binarios.

Cada APK individual pesa entre 14 y 23 MB, así que no supera el límite por
archivo; el problema es el conjunto completo.

## Licencia

Todo el contenido se publica bajo MIT. Mantén `LICENSE`, `NOTICE.md` y
`CREDITS.md` en la raíz.
