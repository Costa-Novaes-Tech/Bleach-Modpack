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
