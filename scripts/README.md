# Scripts

- `clone-part.ps1`: clona solo una carpeta del repositorio en Windows.
- `clone-part.sh`: lo mismo para Linux/macOS/Git Bash.

Ejemplos:

```powershell
.\scripts\clone-part.ps1 releases/1.0.2-fix
.\scripts\clone-part.ps1 releases/1.0.2/apk -Destination solo-apk-1.0.2
```

```bash
bash scripts/clone-part.sh releases/1.0.2-fix
bash scripts/clone-part.sh releases/1.0.2/apk solo-apk-1.0.2
```

Los scripts requieren Git 2.25 o superior. El repositorio debe existir en
`https://github.com/Emilianordz-dev/Estela-Music`.
