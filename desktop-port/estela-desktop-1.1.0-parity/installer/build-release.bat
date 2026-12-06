@echo off
cd /d "%~dp0..\app"
cargo build --release
if errorlevel 1 exit /b 1
echo Build OK
pause