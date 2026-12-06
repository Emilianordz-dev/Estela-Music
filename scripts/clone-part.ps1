param(
    [Parameter(Mandatory = $true)]
    [string]$Part,
    [string]$Destination = "Estela-Music-part",
    [string]$Repo = "https://github.com/Emilianordz-dev/Estela-Music.git",
    [string]$Branch = "main"
)

$ErrorActionPreference = "Continue"

if (Test-Path $Destination) {
    throw "Ya existe '$Destination'. Borralo o usa otro nombre con -Destination."
}

Write-Host "Clonando solo '$Part'..."
git clone --depth 1 --filter=blob:none --no-checkout --branch $Branch $Repo $Destination
if ($LASTEXITCODE -ne 0) { throw "git clone fallo con codigo $LASTEXITCODE" }

Push-Location $Destination
try {
    git sparse-checkout init --cone
    if ($LASTEXITCODE -ne 0) { throw "git sparse-checkout init fallo con codigo $LASTEXITCODE" }

    git sparse-checkout set $Part
    if ($LASTEXITCODE -ne 0) { throw "git sparse-checkout set fallo con codigo $LASTEXITCODE" }

    git checkout $Branch
    if ($LASTEXITCODE -ne 0) { throw "git checkout fallo con codigo $LASTEXITCODE" }

    Write-Host ""
    Write-Host "Listo: $Destination"
    Write-Host "Contenido descargado:"
    Get-ChildItem -Force | Where-Object { $_.Name -ne ".git" } | ForEach-Object {
        if ($_.PSIsContainer) {
            Get-ChildItem $_.FullName -Recurse -File | ForEach-Object { $_.FullName.Replace((Get-Location).Path + "\", "") }
        } else {
            $_.Name
        }
    }
} finally {
    Pop-Location
}
