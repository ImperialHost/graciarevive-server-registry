@echo off
chcp 65001 >nul
setlocal EnableExtensions
cd /d "%~dp0"
cls

title GraciaRevive Server Registry (Docker)

:: 1. Verifică dacă Docker este instalat
where docker >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Docker was not found in your system PATH.
    pause
    exit /b 1
)

:: 2. Verifică dacă Docker Desktop / Engine rulează
docker info >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Docker Desktop is not running. Please start Docker Desktop first.
    pause
    exit /b 1
)

:: 3. Verifică dacă există docker-compose.yml
if not exist "docker-compose.yml" (
    echo [ERROR] Missing docker-compose.yml in current directory.
    pause
    exit /b 1
)

:: 4. Opțional: permite suprascrierea limbii la pornire (ex: start_docker.bat es)
set "LANG_ARG="
for %%L in (ro en es el ru pt it de nl) do (
    if /i "%~1"=="%%L" set "LANG_ARG=--lang=%%L"
)

echo ========================================
echo   GraciaRevive Server Registry (Docker)
echo ========================================
echo.

:: 5. Construiește (dacă sunt modificări) și pornește containerul interactiv
docker compose run --rm --build server-registry %LANG_ARG%

set "EXIT_CODE=%ERRORLEVEL%"

echo.
if %EXIT_CODE% neq 0 (
    echo [ERROR] Container exited with error code %EXIT_CODE%.
) else (
    echo Container stopped cleanly.
)

pause
exit /b %EXIT_CODE%
