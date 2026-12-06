@echo off
setlocal
set INSTALLDIR=%ProgramFiles%\Estela
if not exist "%INSTALLDIR%" mkdir "%INSTALLDIR%"
copy /Y "%~dp0estela.exe" "%INSTALLDIR%\estela.exe" >nul
powershell -NoProfile -ExecutionPolicy Bypass -Command "$wsh=New-Object -ComObject WScript.Shell; $s=$wsh.CreateShortcut($env:APPDATA+'\Microsoft\Windows\Start Menu\Programs\Estela.lnk'); $s.TargetPath='%INSTALLDIR%\estela.exe'; $s.WorkingDirectory='%INSTALLDIR%'; $s.Save()"
echo Instalacion de Estela completada.
pause