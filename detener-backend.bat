@echo off
setlocal
title Cappucare - detener microservicios
echo Deteniendo microservicios (puertos 8081, 8082 y 8083)...
for %%P in (8081 8082 8083) do (
    for /f "tokens=5" %%I in ('netstat -ano ^| findstr ":%%P " ^| findstr LISTENING') do (
        taskkill /F /PID %%I >nul 2>nul
        echo   Puerto %%P detenido ^(PID %%I^)
    )
)
echo Listo.
pause
