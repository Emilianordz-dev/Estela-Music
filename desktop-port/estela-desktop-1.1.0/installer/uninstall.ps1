# Desinstalador de Estela
$installDir = Join-Path $env:ProgramFiles "Estela"
$startMenu = Join-Path $env:APPDATA "Microsoft\Windows\Start Menu\Programs\Estela.lnk"

if (Test-Path $startMenu) { Remove-Item $startMenu -Force }
if (Test-Path $installDir) { Remove-Item $installDir -Recurse -Force }

Write-Host "Estela desinstalado." -ForegroundColor Green