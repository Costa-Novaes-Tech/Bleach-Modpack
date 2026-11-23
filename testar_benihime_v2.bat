@echo off
setlocal
title Teste Benihime Marionete v2 (Pass 6 GeckoLib) - Bleach Mod

cd /d "C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design"
if errorlevel 1 (
    echo [ERRO] Nao foi possivel acessar o diretorio do projeto.
    pause
    exit /b 1
)

echo ====================================================================
echo  BENIHIME MARIONETE v2 (PASS 6 GECKOLIB) - TESTE NO CLIENTE FORGE
echo ====================================================================
echo  Branch: antigravity/benihime-marionete-v2
echo  O que testar dentro do jogo:
echo   1. Crie um mundo novo (ou entre no mundo de teste) e equipe Benihime
echo   2. Ative a Bankai (ou use /benihimeqa release em mundo Benihime-QA-68-)
echo      - Entrada 560t (28s): mao esquerda na cortina, giro do pulso,
echo        puxao, engatinhar baixo e sutura fina 3D
echo   3. Apos a entrada:
echo      - Idle vivo (respiracao, cabelo e onda nos 10 dedos)
echo      - Slot 1 (Incisao) / Slot 3 (Corredor) -> postura elevada imperial
echo      - Slot 2 (Cura/Sutura) / Slot 4 (Grande Cirurgia) -> sutura baixa 3D
echo      - Desativar Bankai -> animacao dismiss (2.5s) recolhendo na cortina
echo ====================================================================
echo.

call gradlew.bat runClient --no-daemon
if errorlevel 1 (
    echo.
    echo [ERRO] Falha ao iniciar o cliente Minecraft. Verifique o log acima.
    pause
    exit /b 1
)

endlocal
