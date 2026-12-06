@echo off
REM generate_tree.bat
REM Descubre autonomamente la estructura del proyecto y genera docs\PROJECT_TREE.txt
REM Excluye carpetas de cache/build para no ser abrumador.
REM Usa caracteres ASCII para que sea legible en cualquier editor/consola.
REM Uso: doble clic o ejecutar desde la raiz del proyecto.

setlocal enabledelayedexpansion

set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"

set "OUT=%ROOT%\docs\PROJECT_TREE.txt"
if not exist "%ROOT%\docs" mkdir "%ROOT%\docs"

powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$root='%ROOT%'; $out='%OUT%'; " ^
  "$exclude=@('.gradle','.kotlin','build','node_modules','.git'); " ^
  "function Walk($path,$prefix,$depth) { " ^
  "  if ($depth -gt 6) { return } " ^
  "  $items = Get-ChildItem -LiteralPath $path -Force -ErrorAction SilentlyContinue | Where-Object { $exclude -notcontains $_.Name } | Sort-Object { -not $_.PSIsContainer }, Name; " ^
  "  $n = $items.Count; $i = 0; " ^
  "  foreach ($it in $items) { " ^
  "    $i++; $last = ($i -eq $n); " ^
  "    $branch = if ($last) { '\-- ' } else { '|-- ' }; " ^
  "    $line = $prefix + $branch + $it.Name; " ^
  "    if (-not $it.PSIsContainer) { $line += '  (' + [math]::Round($it.Length/1KB,1) + ' KB)' } " ^
  "    [System.IO.File]::AppendAllText($out, $line + [Environment]::NewLine, [System.Text.Encoding]::UTF8); " ^
  "    if ($it.PSIsContainer) { " ^
  "      $sub = if ($last) { $prefix + '    ' } else { $prefix + '|   ' }; " ^
  "      Walk $it.FullName $sub ($depth+1) " ^
  "    } " ^
  "  } " ^
  "}; " ^
  "if (Test-Path $out) { Remove-Item $out -Force }; " ^
  "[System.IO.File]::WriteAllText($out, (Split-Path $root -Leaf) + [Environment]::NewLine, [System.Text.Encoding]::UTF8); " ^
  "Walk $root '' 0; " ^
  "Write-Host 'Arbol generado en:' $out"

echo.
echo Archivo generado: %OUT%
pause
