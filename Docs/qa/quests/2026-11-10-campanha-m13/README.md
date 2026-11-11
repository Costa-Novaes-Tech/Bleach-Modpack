# Campanha Shinigami M13 — QA de etapas, IDs e bússola

10/11/2026. Branch `feat/jigui/quests`, commit de referência `5eb5d4b9`. O checkout já continha a implementação local de Kon no início. Minecraft Java 1.20.1, Forge 47.4.10, Java 17 e Gradle 8.8.

## Cenários

- Isca Quincy com Uryū contextual, aceite separado, três Hollows reais, troca de alvo, interrupção de onda e Menos ainda bloqueado.
- Contato e libertação de Rukia com instâncias distintas. As fixtures do GameTest usam o Overworld plano para validar o contrato do encontro. A definição de produção conserva a Soul Society.
- Galerias com pontos em ordem, ensaio com tempo e interação final, treino de Ururu com limite de Vida e duelo com o ator de Urahara, e estabilidade e lançamento separados em Kūkaku.
- Configuração de mapa inválida, migração v1 com backup, preservação de vitória de onda completa e recusa de partida quando o mundo não tem a dimensão Soul Society.

O roteiro da validação gráfica prepara apenas os marcos anteriores que dependem de chefes pendentes no save descartável. Uryū, os três Hollows, os comandos da esfera, a chegada de Kūkaku e o HUD são exercitados pelo cliente real. A fixture gráfica de Kūkaku usa um ponto plano no Overworld. O mapa definitivo, a travessia entre dimensões em mapa autorado, a calibração de sobrevivência e o crédito cooperativo ficam fora desse ensaio.

## Reprodução

```powershell
.\gradlew.bat check build runGameTestServer --offline -PstoryQuestQa=true --console=plain
.\gradlew.bat runClient --offline -PacidwireQa=true --console=plain
```

Os comandos são sequenciais. O GameTestServer usa `run-gametest/story-quest-start`. O cliente cria um mundo novo em `run/acidwire-qa`. A configuração para um mapa real está no [guia de implantação](../../../planejamento/implantacao-missoes-shinigami-m13.md).

## Servidor observado

Compilação, `build` e `check` passaram, incluindo 165 regressões Java. A primeira rodada do servidor passou em 251 de 252 cenários. A chegada do canhão falhou porque o `FakePlayer` do Forge descarta o teleporte local. A fixture passou a representar a chegada local e também testou um destino obstruído, mantendo a etapa da esfera aprovada.

A reexecução terminou com exit code 0 e **252 GameTests obrigatórios aprovados**, incluindo os sete cenários novos de campanha. O log da execução fica em `run-gametest/campaign-stages-server-final.log`. A auditoria do catálogo verificou 28 missões, todos os IDs de NPC e as chaves em português e inglês, e 17 alvos de chefe reservados e ainda ausentes do registro de entidades.

## Cliente observado

`runClient` terminou com exit code 0. O save descartável `Acidwire-QA-1794349325667` registrou `Quincy wave and cannon verified` às 19:23:49 em `run/acidwire-qa/campaign-stages-client.log`.

O framebuffer de 1280 × 720 em escala 2 mostrou Uryū a 3 m antes do início, um Hollow a 8 m no começo da onda e outro a 13 m após o primeiro abate. Na primeira captura do combate, um aviso do objetivo ocupa parte do cabeçalho, com a seta e a distância legíveis. A esfera mostrou o marcador, a faixa, o tempo de estabilidade e os dois controles. O botão de lançamento apareceu após a aprovação da esfera, e a chegada real na fixture concluiu a missão.

- [Oferta de Uryū](screenshots/25-uryu-offer.png)
- [Bússola antes do confronto](screenshots/26-uryu-compass.png)
- [Bússola com a onda ativa](screenshots/27-quincy-wave-compass.png)
- [Bússola após o primeiro abate](screenshots/28-quincy-wave-remaining.png)
- [Desfecho da isca Quincy](screenshots/29-quincy-wave-epilogue.png)
- [Controle da esfera](screenshots/30-kukaku-sphere-controls.png)
- [Lançamento disponível](screenshots/31-kukaku-launch-ready.png)
- [Chegada](screenshots/32-kukaku-arrival.png)
- [Manifesto de ticks](frames.jsonl)
