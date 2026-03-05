@echo off
set SCRIPT_DIR=d:\Project\scripts
powershell -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT_DIR%\start-frontend.ps1" %*
