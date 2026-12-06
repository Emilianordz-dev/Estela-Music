# Descargar solo una parte del repositorio

El repositorio está separado por versiones para que no tengas que descargar
todo. Puedes usar **clonado parcial + sparse checkout** de Git.

> Requiere Git 2.25 o superior.

## Solo una versión completa (código + APK)

```bash
git clone --depth 1 --filter=blob:none --no-checkout \
  https://github.com/Emilianordz-dev/Estela-Music.git
cd Estela-Music
git sparse-checkout init --cone
git sparse-checkout set releases/1.0.2-fix
git checkout main
```

## Solo los APK de una versión

```bash
git clone --depth 1 --filter=blob:none --no-checkout \
  https://github.com/Emilianordz-dev/Estela-Music.git
cd Estela-Music
git sparse-checkout init --cone
git sparse-checkout set releases/1.0.2-fix/apk
git checkout main
```

## Solo el código fuente de una versión

```bash
git sparse-checkout set releases/1.0.2-fix/source
```

## Varias versiones a la vez

```bash
git sparse-checkout set releases/1.0.2 releases/1.0.3 releases/1.0.2-fix
```

## Si ya clonaste todo

```bash
git sparse-checkout init --cone
git sparse-checkout set releases/1.0.2-fix
```

Para volver a tener todo:

```bash
git sparse-checkout disable
```

## Scripts incluidos

- Windows/PowerShell: `scripts/clone-part.ps1`
- Linux/macOS/Git Bash: `scripts/clone-part.sh`

Ejemplo:

```powershell
.\scripts\clone-part.ps1 releases/1.0.2-fix
```

```bash
bash scripts/clone-part.sh releases/1.0.2-fix
```

## Descarga directa de un APK

También puedes abrir la carpeta `apk/` de la versión en GitHub y descargar el
archivo con el botón **Download**. Los enlaces directos están en
[`DOWNLOADS.md`](DOWNLOADS.md).
