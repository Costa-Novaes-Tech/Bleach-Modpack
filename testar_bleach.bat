@echo off
chcp 65001 >nul
title Bleach Modpack - Central de Testes (Feature-Poderes-bankais)
set "PROJECT_DIR=C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack"

if not exist "%PROJECT_DIR%" (
    echo [ERRO] O diretorio do projeto nao foi encontrado em:
    echo %PROJECT_DIR%
    pause
    exit /b 1
)

cd /d "%PROJECT_DIR%"

:MENU
cls
echo ===============================================================================
echo                 BLEACH MODPACK - PAINEL DE TESTES DA BRANCH
echo                          (Feature-Poderes-bankais)
echo ===============================================================================
echo.
echo Escolha a modalidade de teste que deseja executar:
echo.
echo   [1] TESTES DE REGRESSAO OFFLINE (Rapido, ~40s)
echo       Valida 225 cenarios (Quincy, Vollstandig, Shunpo, Ryujin, Benihime, Saves)
echo.
echo   [2] FORGE GAMETESTS SERVER (Intermediario, ~1-2m)
echo       Executa 301 testes oficiais de servidor Forge em ambiente simulado
echo.
echo   [3] ABRIR MINECRAFT CLIENT INTERATIVO (Playtest manual completo)
echo       Abre o cliente Forge com todas as mecânicas, modelos e comandos ativos
echo.
echo   [4] EXECUTAR SEQUENCIA AUTOMATIZADA DE QA VISUAL DO QUINCY
echo       Abre o cliente Forge e roda a captura automatica de matriz de poses
echo.
echo   [5] SAIR
echo.
echo ===============================================================================
set /p OPCAO="Digite a opcao desejada [1-5] e pressione ENTER: "

if "%OPCAO%"=="1" goto OP_REGRESSAO
if "%OPCAO%"=="2" goto OP_GAMETEST
if "%OPCAO%"=="3" goto OP_CLIENT
if "%OPCAO%"=="4" goto OP_QA_AUTO
if "%OPCAO%"=="5" goto OP_SAIR

echo Opcao invalida. Tente novamente.
timeout /t 2 >nul
goto MENU

:OP_REGRESSAO
cls
echo [INFO] Executando MvpRegressionTest (225 cenarios)...
call gradlew.bat regressionTest --console=plain
echo.
echo ===============================================================================
echo Testes de regressao finalizados.
pause
goto MENU

:OP_GAMETEST
cls
echo [INFO] Executando runGameTestServer (301 cenarios)...
call gradlew.bat runGameTestServer --console=plain
echo.
echo ===============================================================================
echo Forge GameTests finalizados.
pause
goto MENU

:OP_CLIENT
cls
echo [INFO] Iniciando o Minecraft Client interativo (runClient)...
echo.
echo DICAS PARA O JOGO:
echo   - Use '/bleachdev kit quincy' para receber o arco e kit completo.
echo   - Use '/bleachdev progress vollstandig' para desbloquear a forma.
echo   - Pressione 'G' para ativar/desativar o Vollstandig (asas/aureola).
echo   - Pressione 'H', 'N', 'B', 'C' para testar as habilidades Quincy.
echo   - Clique com o botao direito com o arco Kojaku para disparar flechas Reishi.
echo.
call gradlew.bat runClient --console=plain
echo.
echo ===============================================================================
echo Cliente Minecraft encerrado.
pause
goto MENU

:OP_QA_AUTO
cls
echo [INFO] Iniciando cliente com sequencia automatizada de QA Quincy Vollstandig...
call gradlew.bat runClient -PquincyVollstandigQa=true -PbenihimeQa=true --console=plain
echo.
echo ===============================================================================
echo Sequencia de QA encerrada.
pause
goto MENU

:OP_SAIR
echo Encerrando central de testes.
exit /b 0
