# Publicar el repositorio

## Regla principal

La carpeta `Estela-Music` es la **raíz del repositorio**. Hay que publicar su
**contenido**, no la carpeta como subcarpeta. En GitHub deben verse en el primer
nivel:

- `releases/`
- `experiments/`
- `history/`
- `legacy/`
- `desktop-port/`
- `archive/`
- `docs/`
- `README.md`, `LICENSE`, etc.

No subas la carpeta `Estela-Music` ni ninguna carpeta contenedora dentro del
repositorio: ocultaría las carpetas y los APK.

## Comandos previstos

Desde dentro de `Estela-Music`:

```bash
cd "C:\Users\aidhy\OneDrive\Documentos\Proyecto predeterminado\Estela-Music"
git init
git add .
git commit -m "Initial import: Estela Music builds and sources"
```

Después, con GitHub CLI:

```bash
gh repo create Emilianordz-dev/Estela-Music --public --source=. --remote=origin --push
```

El comando `--source=.` usa esta carpeta como raíz del repositorio, así que
`releases/`, `experiments/`, etc. quedan en el primer nivel.

No ejecutes estos comandos hasta que el repositorio esté revisado.

## Antes de publicar

- Revisa `docs/GITHUB-CHECKLIST.md`.
- Revisa que `.gitignore` excluya `local.properties`, `build/`, `.gradle/`,
  `.kotlin/`, `target/` y `archive/original/`.
- Decide si quieres subir todos los APK o solo los finales de cada release.
- Verifica que no haya keystores ni contraseñas.
