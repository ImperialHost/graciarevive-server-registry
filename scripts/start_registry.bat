@echo off
chcp 65001 >nul
setlocal EnableExtensions
cd /d "%~dp0"
cls

title GraciaRevive Server Registry

:: 1. Check if Java exists in PATH
where java >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java 21+ was not found in your system PATH.
    pause
    exit /b 1
)

:: 2. Verify that Java version is 21 or newer
set "JAVA_VER="
for /f "tokens=3" %%g in ('java -version 2^>^&1 ^| findstr /i "version"') do set "JAVA_VER=%%~g"
for /f "tokens=1 delims=.-+" %%v in ("%JAVA_VER%") do set "JAVA_MAJOR=%%v"

if defined JAVA_MAJOR (
    if %JAVA_MAJOR% LSS 21 (
        echo [ERROR] Java 21 or newer is required. Detected version: %JAVA_VER%
        pause
        exit /b 1
    )
)

:: 3. Check if the compiled JAR file exists
set "JAR_FILE=server_registry.jar"
if not exist "%JAR_FILE%" (
    echo [ERROR] Missing %JAR_FILE%. Run 'mvn clean package' first.
    pause
    exit /b 1
)

:: 4. Load environment variables from .env if present
if exist ".env" (
    for /f "usebackq eol=# tokens=1,* delims==" %%A in (".env") do (
        set "ENV_KEY=%%A"
        set "ENV_VAL=%%B"
        call :set_env_var
    )
)

:: 5. Optional language override via CLI argument ('ro', 'en', 'es', 'el', 'ru', 'pt', 'it', 'de', 'nl'); defaults to OS locale
set "LANG_OPT="
for %%L in (ro en es el ru pt it de nl) do (
    if /i "%~1"=="%%L" set "LANG_OPT=-Dapp.language=%%L"
)

cls

echo ===============================
echo   GraciaRevive Server Registry
echo ===============================
echo.

:: 6. Launch application
java ^
 -Xms32M -Xmx128M ^
 -Dfile.encoding=UTF-8 ^
 -Duser.timezone=UTC ^
 %LANG_OPT% ^
 -Dlogback.statusListenerClass=ch.qos.logback.core.status.NopStatusListener ^
 -jar "%JAR_FILE%" %*

set "EXIT_CODE=%ERRORLEVEL%"

echo.
if %EXIT_CODE% neq 0 (
    echo [ERROR] Application exited with error code %EXIT_CODE%.
) else (
    echo Application stopped.
)

pause
exit /b %EXIT_CODE%

:: ============================================================================
:: Helper subroutine to safely parse .env without breaking on &, |, (, )
:: ============================================================================
:set_env_var
for /f "tokens=* delims= " %%K in ("%ENV_KEY%") do set "ENV_KEY=%%K"
if "%ENV_KEY%"=="" goto :eof
if "%ENV_KEY:~0,1%"=="#" goto :eof
if not defined ENV_VAL goto :set_empty_val

set "ENV_VAL=%ENV_VAL:"=%"
if "%ENV_VAL:~0,1%"=="'" if "%ENV_VAL:~-1%"=="'" set "ENV_VAL=%ENV_VAL:~1,-1%"
set "%ENV_KEY%=%ENV_VAL%"
goto :eof

:set_empty_val
set "%ENV_KEY%="
goto :eof
