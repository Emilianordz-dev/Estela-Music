param(
    [Parameter(Mandatory = $true)]
    [string]$Part,
    [string]$Destination = "Estela-Music-part",
    [string]$Repo = "https://github.com/Emilianordz-dev/Estela-Music.git",
    [string]$Branch = "main"
)

$ErrorActionPreference = "Stop"

if (Test-Path $Destination) {
    throw "Ya existe '$Destination'. Borralo o usa otro nombre con -Destination."
}

Write-Host "Clonando solo '$Part'..."
git clone --depth 1 --filter=blob:none --no-checkout --branch $Branch $Repo $Destination
Push-Location $Destination
try {
    git sparse-checkout init --cone
    git sparse-checkout set $Part
    git checkout $Branch
    Write-Host ""
    Write-Host "Listo: $Destination"
    Write-Host "Contenido descargado:"
    git ls-files
} finally {
    Pop-Location
}
