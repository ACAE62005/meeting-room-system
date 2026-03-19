@echo off
setlocal EnableExtensions EnableDelayedExpansion

cd /d "%~dp0"

echo Checking services...

call :check_port 8080
if defined PORT_IN_USE (
    echo Backend already running at http://localhost:8080
) else (
    echo Starting backend...
    start "meeting-room-backend" cmd /k "cd /d ""%~dp0meeting-room-backend"" && mvn spring-boot:run"
)

call :check_port 5173
if defined PORT_IN_USE (
    echo Frontend already running at http://localhost:5173
) else (
    echo Starting frontend...
    start "meeting-room-frontend" cmd /k "cd /d ""%~dp0meeting-room-frontend"" && npm run dev"
)

echo.
echo Done.
echo Backend: http://localhost:8080
echo Frontend: http://localhost:5173
goto :eof

:check_port
set "PORT=%~1"
set "PORT_IN_USE="
for /f "tokens=5" %%P in ('netstat -ano ^| findstr /r /c:":%PORT% .*LISTENING"') do (
    set "PORT_IN_USE=1"
    goto :eof
)
goto :eof
