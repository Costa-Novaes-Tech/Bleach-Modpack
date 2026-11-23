@echo off
setlocal EnableExtensions
chcp 65001 >nul
cd /d "%~dp0"

echo ============================================================
echo   Bleach Mod - Teste Direto da Branch (Shunpo / Mentor)
echo ============================================================
for /f "delims=" %%b in ('git rev-parse --abbrev-ref HEAD 2^>nul') do set "BRANCH=%%b"
for /f "delims=" %%h in ('git rev-parse --short HEAD 2^>nul') do set "COMMIT=%%h"
echo Pasta:  %CD%
echo Branch: %BRANCH% (%COMMIT%)
echo.

if /i "%~1"=="check" goto run_check
if /i "%~1"=="gametest" goto run_gametest

:run_client
echo ------------------------------------------------------------
echo   Comandos uteis dentro do jogo (mundo Shinigami + cheats):
echo     /bleachdev progress shunpo         (desbloqueia Shunpo)
echo     /bleachdev skill set @p shunpo 0   (volta a esquiva comum)
echo     /bleachdev skill set @p shunpo 1   (reativa o Shunpo)
echo   Tecla de uso: Left Alt (+ W/A/S/D ou parado)
echo ------------------------------------------------------------
echo.
call "%~dp0gradlew.bat" runClient --console=plain
set "RESULT=%ERRORLEVEL%"
goto end

:run_check
call "%~dp0gradlew.bat" check --console=plain
set "RESULT=%ERRORLEVEL%"
goto end

:run_gametest
call "%~dp0gradlew.bat" runGameTestServer --console=plain
set "RESULT=%ERRORLEVEL%"
goto end

:end
echo.
if not "%RESULT%"=="0" (
    echo [ERRO] Execucao finalizada com codigo %RESULT%.
) else (
    echo [OK] Execucao finalizada com sucesso.
)
pause
exit /b %RESULT%
