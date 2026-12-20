@echo off
cd /d "%~dp0"
powershell.exe -NoProfile -File "%~dp0start-easm.ps1" -Demo
if errorlevel 1 pause
