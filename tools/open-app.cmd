@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0unified.ps1" start
exit /b %errorlevel%
