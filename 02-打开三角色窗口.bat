@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\unified.ps1" windows
set "rc=%errorlevel%"
pause
exit /b %rc%
