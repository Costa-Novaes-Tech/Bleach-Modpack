# Ryūjin v21 — integração experimental da fumaça

## Estado

Em 17/11/2026, o laboratório de fumaça v21 do Antigravity foi portado seletivamente para a branch `Feature-Poderes-bankais`. A origem era um conjunto de arquivos ainda não commitados no worktree `Bleach-Modpack-documentacao`; por isso não houve merge de branch inteira. Nenhum arquivo daquela frente foi alterado. O experimento permanece **desligado por padrão** e o visual v20 funciona como retorno automático se o material v21 falhar.

Para o QA local, usar `-PryujinSmokeV21=true` no `runClient` junto de `-PryujinBankaiQa=true`. A opção `false` faz a comparação no mesmo checkout. O teste não altera a câmera nem a lógica de combate/servidor. Não foram adicionados shaders de terceiros.

## Material integrado

- Renderizador de cabeça, garganta e conexões de fumaça, campo de vento e leitura da malha OBJ do laboratório.
- Dois materiais GLSL e quatro texturas de fumaça/máscara no namespace `bleachmod`.
- Opacidade sincronizada com `RyujinSkullPresentation` e posição ancorada no mundo; observadores devem ver a composição no mesmo instante. Esse comportamento de múltiplos clientes ainda requer prova real.
- Instrumentação de QA identifica o perfil v21 e inclui os triângulos da malha e da fumaça, evitando o valor zero enganoso do primeiro ensaio.

## Prova local e limites

`gradlew test --offline` passou após a primeira integração. O cliente QA completou `night_front` nos dois perfis, com capturas em `run-benihime-qa/base/ryujin-bankai-qa/cycle118-1794964885818/02_night_front` (v21) e `cycle118-1794965315994/02_night_front` (v20). Em `frame-t193.png` e `frame-t199.png`, sol, jogador e paredão ocupam posições semelhantes nos dois perfis. O sol menor que nas capturas antigas v20 já aparece na comparação atual sem v21; portanto, não se atribui essa mudança ao novo material.

O profiler registra p50 de 25,26 ms no trecho sustentado do v21 e 42,48 ms no v20 atual, mas as amostras têm variação alta, captura automática e inicialização de cliente. Esses números não comprovam ganho de desempenho. A cabeça v21 ainda precisa de avaliação visual em movimento, frente, ¾ e câmera distante, inclusive com Shimmer. O rosto e a garganta devem continuar legíveis durante a mordida, e a fumaça não pode ocultar espada, sol e dentes. O experimento não está homologado.

## Próxima revisão

Executar uma cena contínua com um segundo cliente e comparar a leitura do rosto, da garganta e das conexões com o paredão em dia e noite. Medir novamente sem captura de quadros no trecho cronometrado. Manter o seletor experimental até essa revisão visual e de custo.

## Correção do playtest manual — 18/11/2026

A gravação do usuário revelou `resourcePacks:[]` no `run/options.txt`. O comando manual anterior ativava Java/Shimmer, mas não selecionava `RyujinSunV16Full.zip`, `RyujinAudio15Local.zip` nem `RyujinAudio15HeavyMusicLocal.zip`. Assim, o sol usava o atlas antigo e a trilha B não tinha seu arquivo de som. O log confirmava `Reloading ResourceManager: vanilla, mod_resources` apesar de o Shimmer estar carregado. A cena gravada não representava o candidato visual e sonoro completo.

`tools/visual_lab/prepare_ryujin_playtest.py --apply` agora verifica os três ZIPs, preserva a seleção de outros packs, salva `options.txt.before-ryujin-v21` e ativa sol, áudio base e música B nessa ordem. Uma segunda execução não reescreve o arquivo. A mesma preparação pode receber `--run-dir run-benihime-qa/base` para comparação QA. O teste QA também precisa de `-PryujinV14Pilot=true -PryujinContinuousSolar=true`, além de `-PryujinSmokeV21=true` e `-PshimmerPilot=true`, para corresponder ao perfil manual.

O perfil manual agora falha na configuração do Gradle se os packs não estiverem selecionados, evitando outro teste silencioso com sol/áudio antigos. Com o perfil completo, `night_front` foi concluído em `run-benihime-qa/base/ryujin-bankai-qa/cycle118-1795006732455/02_night_front`: o log registra os três packs, `music.ryujin_entrance` e a API de luz Shimmer; as capturas de `t148`, `t175` e `t199` recuperam o disco solar contínuo e o sol retido na boca da caveira. Essa captura antecede o reforço posterior de densidade dos cartões de fumaça.

A v21 anterior animava cartões externos, mas mantinha a textura principal do rosto parada. O material do rosto agora desloca apenas a cor interna nas regiões mascaradas e aplica pequena deformação temporal na malha, preservando alfa/profundidade dos olhos, nariz e dentes. Esta correção exige nova comparação visual em movimento e observador; não basta o teste de compilação.

O QA seguinte, com o mesmo perfil completo e fumaça reforçada, concluiu `night_front` em `run-benihime-qa/base/ryujin-bankai-qa/cycle118-1795007192844/02_night_front`. As capturas `frame-t175.png`, `frame-t187.png`, `frame-t193.png` e `frame-t199.png` mostram o sol inteiro e luminoso, o paredão e uma face de fumaça mais legível atrás do sol; no instante da mordida, a boca ainda contém o disco. O evento de música e a inicialização da luz Shimmer constam no log. A limpeza após o selo e após a cena foi verdadeira, sem erro de compilação de shader nesse ensaio. A inspeção de capturas comprova a composição estática nesses marcos; audição, movimento contínuo e visão de observador ainda requerem teste humano.

O custo da v21 continua aberto: no trecho de sol sustentado com captura automática e outro processo que mantinha o log ocupado, o profiler registrou p50 de 29,12 ms e p95 de 56,92 ms (83 amostras). Não usar essa medição como prova de desempenho estável; repetir em cliente isolado e sem capturas antes de homologar. O seletor v21 permanece desligado por padrão.
