# Instalador de Estela (PowerShell)
# Ejecutar como administrador: powershell -ExecutionPolicy Bypass -File install.ps1

$ErrorActionPreference = "Stop"

$appName = "Estela"
$installDir = Join-Path $env:ProgramFiles $appName
$startMenu = Join-Path $env:APPDATA "Microsoft\Windows\Start Menu\Programs"

# Buscar binario compilado
$exe = $null
$candidates = @(
    (Join-Path $PSScriptRoot "..\app\target\release\estela.exe"),
    (Join-Path $PSScriptRoot "..\app\target\debug\estela.exe")
)
foreach ($c in $candidates) {
    if (Test-Path $c) { $exe = (Resolve-Path $c).Path; break }
}
if (-not $exe) {
    Write-Host "No se encontro estela.exe. Compila primero: cargo build --release" -ForegroundColor Red
    exit 1
}

Write-Host "Instalando Estela en $installDir ..."
if (-not (Test-Path $installDir)) { New-Item -ItemType Directory -Path $installDir -Force | Out-Null }
Copy-Item $exe (Join-Path $installDir "estela.exe") -Force

# Acceso directo en menu inicio
$wsh = New-Object -ComObject WScript.Shell
$shortcut = $wsh.CreateShortcut((Join-Path $startMenu "Estela.lnk"))
$shortcut.TargetPath = Join-Path $installDir "estela.exe"
$shortcut.WorkingDirectory = $installDir
$shortcut.Description = "Estela - reproductor de musica"
$shortcut.Save()

Write-Host "Instalacion completada." -ForegroundColor Green
Write-Host "Puedes iniciar Estela desde el menu Inicio."