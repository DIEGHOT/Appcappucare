@echo off
setlocal EnableDelayedExpansion
cd /d "%~dp0"
title Cappucare - iniciar microservicios
chcp 65001 >nul

echo ==============================================
echo   Cappucare - iniciando los 3 microservicios
echo ==============================================
echo.

rem ---------- 1. Java ----------
where java >nul 2>nul
if errorlevel 1 goto sin_java

rem ---------- 2. Maven (usa el instalado o descarga uno local, sin instalar nada) ----------
set "MVN=mvn"
where mvn >nul 2>nul
if not errorlevel 1 goto maven_listo

set "MAVEN_DIR=%~dp0backend\.maven\apache-maven-3.9.9"
if exist "%MAVEN_DIR%\bin\mvn.cmd" goto maven_local

echo Maven no esta instalado. Descargando Maven 3.9.9 (solo la primera vez, ~10 MB)...
powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; $d='%~dp0backend\.maven'; $z=$d+'\maven.zip'; New-Item -ItemType Directory -Force -Path $d | Out-Null; Invoke-WebRequest -UseBasicParsing 'https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.zip' -OutFile $z; Expand-Archive -Force $z $d; Remove-Item $z"
if not exist "%MAVEN_DIR%\bin\mvn.cmd" goto sin_maven

:maven_local
set "MVN=%MAVEN_DIR%\bin\mvn.cmd"
:maven_listo
echo Usando Maven: %MVN%
echo.

rem ---------- 3. Un servicio por ventana (VISIBLE: ahi se ve el progreso y cualquier error) ----------
rem La ventana de cada servicio debe quedar abierta mientras uses la app. Se pueden minimizar.
for %%S in (usuarios-service productos-service movimientos-service) do (
    echo Abriendo ventana de %%S ...
    start "Cappucare %%S" /d "%~dp0backend\%%S" cmd /k ""%MVN%" spring-boot:run"
)

echo.
echo Esperando a que respondan. La primera vez Maven descarga dependencias y puede tardar
echo varios minutos: mira las 3 ventanas nuevas para ver el avance.
echo Cada servicio esta listo cuando su ventana muestra "Started ...Application".
echo.
powershell -NoProfile -Command "$u=[ordered]@{'usuarios-service'='http://localhost:8083/api/auth/estado';'productos-service'='http://localhost:8081/api/productos';'movimientos-service'='http://localhost:8082/api/movimientos'}; $listos=@{}; for($i=0;$i -lt 300 -and $listos.Count -lt 3;$i++){ foreach($n in $u.Keys){ if(-not $listos.ContainsKey($n)){ try{ Invoke-WebRequest -UseBasicParsing $u[$n] -TimeoutSec 2 | Out-Null; $listos[$n]=1; Write-Host ('  LISTO          ' + $n) -ForegroundColor Green } catch {} } }; if($listos.Count -lt 3){ Start-Sleep -Seconds 2 } }; foreach($n in $u.Keys){ if(-not $listos.ContainsKey($n)){ Write-Host ('  SIN RESPUESTA  ' + $n + '  (revisa su ventana: ahi esta el error)') -ForegroundColor Red } }"

echo.
echo ----------------------------------------------
echo Ya puedes abrir la app Cappucare.
echo  - Emulador: no hay que cambiar nada (10.0.2.2).
echo  - Telefono fisico: pon tu IP en gradle.properties (cappucare.backendHost):
ipconfig | findstr /i "IPv4"
echo.
echo Para apagar todo: detener-backend.bat
echo ----------------------------------------------
pause
exit /b 0

:sin_java
echo [ERROR] No se encontro Java. Instala JDK 17 o superior y vuelve a ejecutar este archivo.
pause
exit /b 1

:sin_maven
echo [ERROR] No se pudo descargar Maven. Revisa tu conexion a internet o instala Maven manualmente.
pause
exit /b 1
