@echo off
chcp 65001 >nul
setlocal EnableDelayedExpansion
title Bleach Modpack - Playtest Interativo (G3-Proto v7 Otimizado + Photon 1 + Bankais)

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
    echo #Bleach Modpack - Oculus 1.8.0 Shader Config ^(G3-Proto v7^)
    echo colorSpace=SRGB
    echo disableUpdateMessage=false
    echo enableDebugOptions=false
    echo maxShadowRenderDistance=16
    echo shaderPack=BleachPrototype-G2.5
    echo enableShaders=true
)

REM Garante que as teclas do Oculus (R/K/O) nunca conflitem com Transformacao (R) e Status (K) do Bleach Mod
powershell -NoProfile -Command "$p='run\options.txt'; if(Test-Path $p){ $lines=Get-Content $p | Where-Object { $_ -notmatch '^key_iris\.keybind\.' }; $lines += 'key_iris.keybind.toggleShaders:key.keyboard.f7'; $lines += 'key_iris.keybind.reload:key.keyboard.f8'; $lines += 'key_iris.keybind.shaderPackSelection:key.keyboard.f9'; Set-Content -Path $p -Value $lines -Encoding UTF8 }" >nul 2>&1

:MENU
cls
echo ===============================================================================
echo      BLEACH MODPACK - PLAYTEST INTERATIVO (G3-Proto v7 Otimizado)
echo   Ryujin v21/v16 + Benihime v8 Frontal + Shader Otimizado + Photon 1
echo ===============================================================================
echo.
echo  [1] JOGAR COMPLETO (Recomendado)
echo      Embeddium + Oculus 1.8.0 (BleachPrototype G3-Proto v7) + Photon 1
echo.
echo  [2] JOGAR SEM SHADERS (Base + Photon 1)
echo      Vanilla + efeitos Photon 1 + Ryujin v21/v16 + Benihime v8
echo.
echo  [3] JOGAR BASE PURO (Sem Oculus e Sem Photon)
echo      Teste limpo de paridade de iluminacao e Bankais
echo.
echo  [4] SELECIONAR PERFIL DO SHADER (ULTRA-LEVE / LIGHT / BALANCED / HIGH)
echo      Ajusta qualidade e FPS do BleachPrototype G3-Proto v7 antes de abrir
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
echo   PERFIL DE QUALIDADE / PERFORMANCE (BleachPrototype G3-Proto v7)
echo ===============================================================================
echo   [1] ULTRA-LEVE (iGPU Max FPS) - Nuvens FBM (3) + Ceu + Agua (SEM sombras/bloom)
echo   [2] LIGHT      (Equilibrio)   - Sombras 1-tap + Nuvens FBM (3) + Ceu (sem bloom)
echo   [3] BALANCED   (Padrao)       - Sombras 4-tap IGN + Nuvens FBM (5) + Bloom + Godrays
echo   [4] HIGH       (Cinema)       - Sombras 9-tap + Nuvens FBM (8) + Bloom forte
echo   [5] VOLTAR
echo ===============================================================================
set /p PROF="Perfil [1-5]: "
if "%PROF%"=="1" (
    > "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_SHADOWS=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_BLOOM=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_GODRAYS=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_CLOUD_STEPS=3
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_BLOOM_STRENGTH=0.00
    echo [OK] Perfil ULTRA-LEVE salvo.
    timeout /t 2 >nul
)
if "%PROF%"=="2" (
    > "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_BLOOM=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_GODRAYS=false
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_CLOUD_STEPS=3
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_SHADOW_TAPS=1
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_BLOOM_STRENGTH=0.00
    echo [OK] Perfil LIGHT salvo.
    timeout /t 2 >nul
)
if "%PROF%"=="3" (
    del /q "run\shaderpacks\BleachPrototype-G2.5.txt" 2>nul
    echo [OK] Perfil BALANCED ^(padrao otimizado^) restaurado.
    timeout /t 2 >nul
)
if "%PROF%"=="4" (
    > "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_CLOUD_STEPS=8
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_SHADOW_TAPS=9
    >> "run\shaderpacks\BleachPrototype-G2.5.txt" echo BLEACH_EXPOSURE=1.10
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
echo  TECLAS IMPORTANTES ^(SEM CONFLITO^):
echo    R  ^(segurar^) - Transformar Shikai / Bankai ^(Bleach Mod^)
echo    K            - Menu de Status / Personagem ^(Bleach Mod^)
echo    F7           - Liga/Desliga Shaders no Oculus
echo    F8           - Recarrega Shaders no Oculus
echo    F9           - Menu de Shaders / Configuracoes ao vivo
echo.
echo  COMANDOS RAPIDOS:
echo    /time set 6000  ^(Dia^)  /time set 12500 ^(Por-do-sol^)  /time set 18000 ^(Noite^)
echo ===============================================================================
echo.
goto :eof

:RUN_FULL
cls
echo [INFO] Iniciando Minecraft Client COMPLETO ^(Embeddium + Oculus G3-Proto v7 + Photon 1^)...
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
