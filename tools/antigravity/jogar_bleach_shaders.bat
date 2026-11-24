@echo off
chcp 65001 >nul
setlocal EnableDelayedExpansion
title Bleach Modpack - Playtest Interativo (G3-Proto Shaders + Photon 1 + Bankais)

set "PROJECT_DIR=%~dp0..\.."
for %%I in ("%PROJECT_DIR%") do set "PROJECT_DIR=%%~fI"

if not exist "%PROJECT_DIR%\gradlew.bat" (
    set "PROJECT_DIR=C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack"
)

if not exist "%PROJECT_DIR%\gradlew.bat" (
    echo [ERRO] Diretorio do projeto nao encontrado em:
    echo %PROJECT_DIR%
    pause
    exit /b 1
)

cd /d "%PROJECT_DIR%"

:SYNC_SHADER
if not exist "run\shaderpacks" mkdir "run\shaderpacks"
if not exist "run\config" mkdir "run\config"
if exist "run\shaderpacks\BleachPrototype-G2.5" rmdir /s /q "run\shaderpacks\BleachPrototype-G2.5"
xcopy /e /i /y /q "render-lab\g2_5\shaderpack" "run\shaderpacks\BleachPrototype-G2.5" >nul

> "run\config\oculus.properties" (
    echo #Bleach Modpack - Oculus 1.8.0 Shader Config ^(G3-Proto^)
    echo colorSpace=SRGB
    echo disableUpdateMessage=false
    echo enableDebugOptions=false
    echo maxShadowRenderDistance=32
    echo shaderPack=BleachPrototype-G2.5
    echo enableShaders=true
)

:MENU
cls
echo ===============================================================================
echo        BLEACH MODPACK - PLAYTEST INTERATIVO (Feature-Poderes-bankais)
echo   Ryujin v21/v16 + Benihime v8 Frontal + Shader G3-Proto + Photon 1
echo ===============================================================================
echo.
echo  [1] JOGAR COMPLETO (Recomendado)
echo      Embeddium + Oculus 1.8.0 (BleachPrototype G3-Proto) + Photon 1
echo.
echo  [2] JOGAR SEM SHADERS (Base + Photon 1)
echo      Vanilla + efeitos Photon 1 + Ryujin v21/v16 + Benihime v8
echo.
echo  [3] JOGAR BASE PURO (Sem Oculus e Sem Photon)
echo      Teste limpo de paridade de iluminacao e Bankais
echo.
echo  [4] SELECIONAR PERFIL DO SHADER (MINIMUM / LIGHT / BALANCED / HIGH)
echo      Ajusta a qualidade do BleachPrototype G3-Proto antes de abrir
echo.
echo  [5] SAIR
echo.
echo ===============================================================================
set /p OPCAO="Escolha [1-5] e pressione ENTER: "

if "%OPCAO%"=="1" goto RUN_FULL
if "%OPCAO%"=="2" goto RUN_PHOTON
if "%OPCAO%"=="3" goto RUN_BASE
if "%OPCAO%"=="4" goto CHOOSE_PROFILE
if "%OPCAO%"=="5" exit /b 0
goto MENU

:CHOOSE_PROFILE
cls
echo ===============================================================================
echo   ESCOLHA O PERFIL DE QUALIDADE DO SHADER (BleachPrototype G3-Proto)
echo ===============================================================================
echo   [1] MINIMUM  - Passo Vanilla (mais leve possivel)
echo   [2] LIGHT    - Sombras PCF + Nuvens FBM + Ceu Procedural (sem bloom/godrays)
echo   [3] BALANCED - Padrao recomendado (Sombras + Nuvens FBM + Bloom + Godrays)
echo   [4] HIGH     - Cinematografico (contraste e bloom reforcados)
echo   [5] VOLTAR
echo ===============================================================================
set /p PROF="Perfil [1-5]: "
if "%PROF%"=="1" (
    del /q "run\shaderpacks\BleachPrototype-G2.5.txt" 2>nul
    > "run\shaderpacks\BleachPrototype-G2.5.txt" echo COLOR_EFFECT=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_SHADOWS=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_VOLUMETRIC_CLOUDS=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_PROCEDURAL_SKY=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_GODRAYS=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_BLOOM=false
    echo [OK] Perfil MINIMUM salvo.
    timeout /t 2 >nul
)
if "%PROF%"=="2" (
    > "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_BLOOM=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_GODRAYS=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_BLOOM_STRENGTH=0.00
    echo [OK] Perfil LIGHT salvo.
    timeout /t 2 >nul
)
if "%PROF%"=="3" (
    del /q "run\shaderpacks\BleachPrototype-G2.5.txt" 2>nul
    echo [OK] Perfil BALANCED ^(padrao^) restaurado.
    timeout /t 2 >nul
)
if "%PROF%"=="4" (
    > "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_EXPOSURE=1.10
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_SATURATION=1.15
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_TINT_STRENGTH=0.50
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_BLOOM_STRENGTH=0.65
    echo [OK] Perfil HIGH salvo.
    timeout /t 2 >nul
)
goto MENU

:PRINT_TIPS
echo.
echo ===============================================================================
echo  COMANDOS RAPIDOS DENTRO DO JOGO:
echo    /time set 6000   - Dia ^(nuvens cumulos + sombras solares^)
echo    /time set 12500  - Por-do-sol Soul Society ^(nuvens douradas/magenta^)
echo    /time set 18000  - Noite ^(estrelas + lua procedural + sombras lunares^)
echo    /weather rain    - Chuva ^(nuvens densas + brilho molhado no chao^)
echo    Tecla K          - Liga/Desliga Shaders no Oculus a qualquer momento
echo    Opcoes ^> Video ^> Shader Packs ^> Shader Pack Settings ^(ajustes ao vivo^)
echo ===============================================================================
echo.
goto :eof

:RUN_FULL
cls
echo [INFO] Iniciando Minecraft Client COMPLETO ^(Embeddium + Oculus G3-Proto + Photon 1^)...
call :PRINT_TIPS
call gradlew.bat runClient -PryujinManualV21=true -PrenderPilot=true -PshaderPilot=true -PphotonPilot=true --no-daemon
echo.
pause
goto MENU

:RUN_PHOTON
cls
echo [INFO] Iniciando Minecraft Client ^(Base + Photon 1, sem Shaders^)...
call :PRINT_TIPS
call gradlew.bat runClient -PryujinManualV21=true -PphotonPilot=true --no-daemon
echo.
pause
goto MENU

:RUN_BASE
cls
echo [INFO] Iniciando Minecraft Client ^(Base Puro^)...
call :PRINT_TIPS
call gradlew.bat runClient -PryujinManualV21=true --no-daemon
echo.
pause
goto MENU
