# Port de escritorio — ENTERAMENTE EXPERIMENTAL

> **Aviso:** este port para PC es **enteramente experimental**. No es el
> producto principal, no está probado a fondo, puede fallar o estar incompleto
> y no tiene soporte. Para usar Estela, instala el APK de Android de la versión
> recomendada (`1.0.2-fix`).

Dos variantes del port nativo en Rust de Estela (`estela-desktop`), versión
1.1.0. No son APK.

- `estela-desktop-1.1.0/`: desde `app-debug`.
- `estela-desktop-1.1.0-parity/`: desde `app-debug-parity`.

Se copiaron:

- Código Rust (`app/src`, `Cargo.toml`, `Cargo.lock`).
- Configuración y scripts de compilación.
- Instalador y ejecutable de Windows (`installer/Output/EstelaSetup.exe`,
  `installer/payload/estela.exe`).

Se excluyeron las carpetas `target/` (binarios de compilación temporal), las
capturas/investigaciones del APK y archivos de análisis.

Desarrollo con asistencia de IA. Ver [`../CREDITS.md`](../CREDITS.md).
