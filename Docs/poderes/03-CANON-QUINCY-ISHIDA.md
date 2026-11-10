# Quincy e Vollständig — Guia Canônico Vigente

> **Frente Antigravity C — Documento Canônico de Poder e Combate: Quincy**  
> **Status:** `vigente (com pendência de vídeo contínuo em QA)` | **Data:** 09/11/2026 | **Base Técnica:** `codex/quincy-vollstandig-refino-v11` (`9eb6a057`)  
> **Fontes Primárias Integradas:** [quincy-pranchas-modelagem-2026-11-05.md](historico/quincy/quincy-pranchas-modelagem-2026-11-05.md), [storyboards-vollstandig-2026-11-02.md](historico/quincy/storyboards-vollstandig-2026-11-02.md), [revisao-ryujin-antigravity-lore-2026-11-09.md](revisao-ryujin-antigravity-lore-2026-11-09.md), [prompt-antigravity-a-quincy-plano-fases-2026-11-09.md](prompt-antigravity-a-quincy-plano-fases-2026-11-09.md).

---

## 1. Filosofia de Combate Quincy: Kojaku e Heilig Pfeil

Diferente dos Shinigami que canalizam poder de sua própria alma através de uma Zanpakutō, os Quincy condensam partículas espirituais (*Reishi*) do ambiente atmosférico:

1. **Arco Espiritual (*Kojaku / Heilig Bogen*):** Manifestação pura de Reishi na mão esquerda, variando entre o modelo clássico de cruz e arcos compostos em níveis elevados de maestria.
2. **Flecha Espiritual (*Heilig Pfeil*):** Projétil luminoso condensado no momento do tensionamento da corda, com velocidade supersônica e perfuração de barreiras espirituais.
3. **Vollständig:** A liberação Quincy máxima. Manifesta uma asa estilizada de luz geométrica pura nas costas e uma auréola superior de Sanrei, multiplicando a taxa de absorção de Reishi e permitindo rajadas massivas de flechas (Licht Regen).

---

## 2. Ciclo de Disparo e Poses do Arco

A animação de combate do arqueiro Quincy é decomposta em cinco marcos posturais estritos (`quincy-pranchas-modelagem-2026-11-05.md`):

```
[1. Idle] ──> [2. Nock (Armar)] ──> [3. Draw / Hold (Tensionar)] ──> [4. Aim (Mirar)] ──> [5. Release (Disparar)]
(Postura)      (Formação Flecha)      (Flexão do Arco e Corda)         (Alinhamento)       (Propulsão e Recuo)
```

1. **Idle (Postura de Guarda):** Arco inativo ou segurado relaxado na mão esquerda; silhueta corporal neutra.
2. **Nock (Municiar):** A mão direita ergue-se em direção à corda de Reishi; a flecha azul materializa-se ao contato dos dedos com a linha central do arco.
3. **Draw & Hold (Tensão Máxima):** O braço direito puxa a corda até a altura do queixo/bochecha; os membros superiores e o arco flexionam sob física de rig.
4. **Aim (Alinhamento Focal):** Amortecimento de mira acompanhando o pitch/yaw da câmera sem estiramento da malha dos braços.
5. **Release (Soltura e Recuo):** Liberação súbita da corda com vibração de retorno; a flecha é impulsionada para a frente gerando anéis de condensação de Reishi e recuo suave do torso.

---

## 3. Auditoria Técnica da Frente A e Limitação de Vídeo (09/11/2026)

### 3.1 Artefatos Verificados

- **Base de Trabalho:** Checkout em `9eb6a057` com modificações locais auditadas.
- **JAR de Testes:** SHA-256 `9c66de3bba2b3abe6f018ee0c77cd590b5bd081c6e9c1ded9a9dd85ffe91015a`.
- **Suíte Automatizada:** 298 GameTests obrigatórios aprovados no servidor Forge.
- **Manifestos em Disco:** 56 e 43 arquivos verificados com correspondência exata.

### 3.2 Limitação Material Obrigatória: Amostras vs Fluidez Contínua

A auditoria de 09/11 identificou formalmente a seguinte lacuna comprobatória:
- A entrega da Frente A forneceu folhas de contato estáticas e arquivos GIF com apenas 5 e 3 quadros codificados. Não foram gerados vídeos MP4 de captura contínua.
- **Análise da Telemetria de Disparo:**
  - No tick 224, a captura registrou 0 projéteis.
  - No tick 225, a captura subsequente registrou 5 projéteis.
  - No tick 231, o retorno registrou o projétil ID 3.
- **Conclusão Técnica:** Essa telemetria comprova que o sistema instancia e detecta as entidades nos ticks amostrados, mas **não comprova o movimento contínuo da flecha nem a fluidez da corda a partir do nock**.

### 3.3 Requisitos para Fechamento e Homologação de A

Para que a Frente A atinja homologação definitiva de gameplay, é obrigatório:
1. Gravar tomada contínua no cliente Forge a 60 FPS (câmera próxima em frente/¾).
2. Marcar com precisão: o frame exato do comando (*input*), a primeira renderização visual da flecha e a translação contínua da corda.
3. Medir posição inicial renderizada, vetor de velocidade e impacto nos ticks $0\text{--}8$ após a soltura.
4. Entregar o diff reproduzível do JAR e o arquivo de vídeo original.

---

## 4. Rastreabilidade e Histórico de Revisões

| Arquivo Fonte | Data | Decisão Extraída / Papel | Status |
|---|---|---|---|
| [`storyboards-vollstandig-2026-11-02.md`](historico/quincy/storyboards-vollstandig-2026-11-02.md) | 02/11/2026 | Storyboards da ativação do Vollständig e asas geométricas | `vigente` (incorporado) |
| [`quincy-pranchas-modelagem-2026-11-05.md`](historico/quincy/quincy-pranchas-modelagem-2026-11-05.md) | 05/11/2026 | Pranchas das 5 poses do arco e limites de rotação | `vigente` (incorporado) |
| [`revisao-ryujin-antigravity-lore-2026-11-09.md`](revisao-ryujin-antigravity-lore-2026-11-09.md) | 09/11/2026 | Auditoria de 298 GameTests, análise de ticks 224/225 e limitação de vídeo | `vigente` (incorporado) |
| [`prompt-antigravity-a-quincy-plano-fases-2026-11-09.md`](prompt-antigravity-a-quincy-plano-fases-2026-11-09.md) | 09/11/2026 | Plano de execução em fases da Frente A para fechamento do vídeo | `vigente (ativo)` |
| [`prompt-antigravity-v11-quincy-vollstandig-refino-2026-11-06.md`](historico/prompts-encerrados/prompt-antigravity-v11-quincy-vollstandig-refino-2026-11-06.md) | 06/11/2026 | Ordem de refino do modelo Vollständig e malha de Reishi | `prompt passado` |
| [`prompt-antigravity-v12-quincy-qa-e-isolamento-2026-11-06.md`](historico/prompts-encerrados/prompt-antigravity-v12-quincy-qa-e-isolamento-2026-11-06.md) | 06/11/2026 | Isolamento da bancada de testes de arco e projéteis | `prompt passado` |
| [`prompt-antigravity-a-quincy-qa-2026-11-07.md`](historico/prompts-encerrados/prompt-antigravity-a-quincy-qa-2026-11-07.md) | 07/11/2026 | Preparação da matriz de testes do arco e empacotamento | `prompt passado` |
| [`continuidade-quincy-senbon-xerj-2026-10-31.md`](continuidade-quincy-senbon-xerj-2026-10-31.md) | 31/10/2026 | Registro de contato e direitos de assets de terceiros | `histórico útil (ver Licenças)` |
