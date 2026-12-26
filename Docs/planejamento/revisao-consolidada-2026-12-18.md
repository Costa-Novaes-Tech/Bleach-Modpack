# Revisão consolidada antes do código — 18/12/2026

> **O que falta e em que ordem:** [plano geral de 23/12/2026](plano-geral-2026-12-23.md). Este documento guarda as decisões e o que já foi feito.

Pedido do usuário: "Revisar antes" de começar o código da fatia vertical (fase 1.4).

O documento tem três partes:
1. todas as decisões de hoje numa página;
2. as contradições encontradas entre os documentos e o que foi corrigido;
3. o plano do código, para revisar antes de começar.

## 1. Decisões de hoje

| Tema | Decisão | Onde está |
|---|---|---|
| Atributos | **Estilos por raça**: 4 bases comuns + estilos próprios; sem Potência única | REV-ATR-01 no [M05](../game-design/05-atributos-e-recursos.md) |
| Fonte de SP | Missões da campanha primeiro | [Auditoria P0](auditoria-p0-progressao-2026-12-18.md), D2 |
| Técnicas | A Mastery disponibiliza; o SP compra | Auditoria P0, D3 |
| Garantia de SP | A campanha cobre 100% dos essenciais de cada era | [Orçamento de SP](orcamento-sp-2026-12-18.md), O-D1 |
| Preço da Bankai | Proporcional à renda da era em que libera | Orçamento, O-D2 |
| Zanpakutōs | Cada uma abre quando faz sentido na história; Shikai e Bankai seguem a era da obra | [Mapa de Zanpakutōs](mapa-zanpakutos-por-era-2026-12-18.md), Z1–Z5 |
| Bankai | Nunca antes da era 05, com compensação na Shikai; vale também para as outras raças | Mapa, Z6; orçamento, seção 6.1 |
| Primeira janela | 5 opções no fim do Substituto: Benihime, Senbonzakura, Zabimaru, Sode no Shirayuki, Zangetsu | Mapa, Z-D5 e Z-D7 |
| Sode no Shirayuki | Shikai só na era 03 | Mapa, Z-D6 |
| Zangetsu | Kit que evolui por arco; descoberta da verdadeira na era 08; Mugetsu como sacrifício | Mapa, Z-D7 |
| Antagonistas | Gin e Tōsen como legado depois da era 05; Aizen fora | Mapa, Z-D3 |
| Troca de Zanpakutō | Por processo dentro da história, com histórico preservado | Mapa, Z-D2 |
| Comandos de combate | **A postura define o kit**: espada (1–4 da forma ativa), mãos (1–4 de Hakuda), Kidō com tecla própria | [M14](../game-design/14-interface-e-feedback.md), M14-01A; REV-CMB-01 no M06 |
| Guia | Diário único com "pele" por raça (Denreishinki para o Shinigami) | M14-01B |
| Status e caminho | Uma tela só (K) | M14-01C |
| Ensino | Campanha + dica na primeira vez | M14-01D |
| Segurar para fazer | Fora da luta com animação simples; em luta, três tipos (carga, preparo, canalização); cinemática só no topo | M14-02A |
| HUD | Adaptativo | M14-02B |
| Confirmação | Só para o irreversível | M14-02C |
| Co-op (tela) | Chamada da técnica + painel da party | M14-02D |
| Acessibilidade | Pacote básico na fatia vertical | M14-03A |
| Perda | Estado comprometido + caminho de recuperação | M14-03B |
| Orientação | Bússola, marcadores sobre NPC e local, aba de locais; mapa próprio depois | M14-03C |
| Falha em missão | Volta ao último marco | [M12](../game-design/12-sistema-de-quests.md), M12-01A |
| Prêmio | Resgatado no diário, com sinal de pendente | M12-01B |
| Co-op (missões) | Avança quem participa; cada um recebe o próprio prêmio uma vez | M12-01C |
| Era dos portões | Progresso pessoal de cada personagem | M12-01D |

## 2. Contradições encontradas

| # | Problema | O que foi feito |
|---|---|---|
| 1 | O M12 citava a **D5** como decidida (prêmios só disponibilizam), mas ela nunca foi perguntada | Corrigido no M12. **Pergunta R-1** abaixo |
| 2 | O orçamento põe o **Shunpo na era 01**, mas o M13 só traz a Yoruichi jogável na Soul Society (MAIN-SS-PREP-01, era 02). Na obra, no Substituto ela ainda é um gato na loja do Urahara | Marcado no orçamento. **Pergunta R-2** abaixo |
| 3 | A seção 5 do orçamento listava Bankais na era 02 sem dizer que era a situação **antes** do Z6 | Corrigido |
| 4 | O orçamento não contava as **4 técnicas de Hakuda** da postura de mãos livres | Acrescentado como gasto |
| 5 | O M14 não mostrava o **sinal de prêmio pendente** decidido no M12 | Acrescentado ao M14-02B |
| 6 | O documento de referências ainda tratava "segure para fazer" e o guia como **não aprovados** | Nota de atualização apontando para o M14 |
| 7 | A fase 1 do diagnóstico ainda citava **migração de atributos**, que caiu com a D1 | Corrigido, com o andamento da fase |
| 8 | O **crédito de co-op** (M12-01C) precisa de party, e o mod **não tem sistema de party** | **Pergunta R-3** abaixo |

## 3. Plano do código

### 3.1. O que a fase 1.4 prova

O laço central do jogo, de ponta a ponta:

```text
missão concluída → SP pendente → resgate no diário → requisito cumprido
→ capacidade disponível → compra com SP → Mastery pela prática
→ próxima técnica disponível, tudo visível na tela de caminho
```

O plano anterior usava o Shunpo como prova, porque o código dele já existe inteiro. Como a R-2 levou o Shunpo para a era 02, a prova passa a ser a **primeira Zanpakutō**:
- treino do Urahara (MAIN-SUB-PREP-01);
- escolha entre Benihime e Senbonzakura;
- compra da Shikai da Benihime;
- técnicas por slot.

É mais trabalho, porque a escolha da Zanpakutō hoje só existe por comando de desenvolvimento. Em troca, é o coração da fatia vertical.

### 3.2. Etapas propostas

| Etapa | O que muda | Arquivos principais | Testes |
|---|---|---|---|
| **a. Preços e compra** | Tabela de preços em JSON; Shikai e Bankai compradas **por Zanpakutō**; compra de técnica por slot; `unlockEligible` só disponibiliza | `ProgressionService`, `SkillsData`, `TechniqueProgression`, novo `data/bleachmod/progression/prices.json` | GameTests de compra, recusa por falta de SP e troca de Zanpakutō sem Shikai grátis |
| **b. Migração de save** | Schema 9 → 10: as compras atuais de Shikai e Bankai passam para a Zanpakutō ativa | `PlayerData` | GameTest com save v9 |
| **c. Prêmios das missões** | SP do orçamento no `story_catalog.json` (cerca de 2.200 SP no Substituto); prêmios de capacidade só disponibilizam (R-1) | `story_catalog.json`, `rewards/` | GameTest "a campanha cobre os essenciais da era 01" |
| **d. Etapas salvas** | Falha volta ao último marco; MAIN-SUB-PREP-01 em duas etapas | `QuestProgress`, `QuestService` | GameTest: perder para o Urahara não refaz a Ururu |
| **e. Era pessoal** | Marco de era do personagem; Bankai nunca antes da era 05 | Novo campo no personagem; `TechniqueProgression` | GameTest de portão |
| **f. Tela de caminho** | K vira a tela de caminho, com os estados do M14 (trancada, falta requisito, disponível, adquirida, comprometida), SP pendente e "acompanhar" | `StatusScreen` e `client/gui/layout` | Teste de tela no cliente de QA |
| **g. Primeira escolha de Zanpakutō** | Depois da MAIN-SUB-PREP-01, o jogador escolhe a Zanpakutō no Mundo Interior quando quiser; confirmar inicia a questline (híbrido C, 19/12) | `CharacterData.bindZanpakuto`, `StoryQuestService` | GameTest de escolha única e de troca |

### 3.3. O que **não** entra na fase 1.4 (vai para a fase 2)

- Postura de combate e Combat Hotbar: é a maior mudança de input e merece etapa própria.
- Abas novas do diário, guia, bússola e marcadores.
- Segurar para fazer.
- Party e crédito de co-op (ver R-3), testados com dois clientes.
- Ordens do Denreishinki e isca Hollow.
- Kidō.

## 4. Perguntas desta revisão

| # | Pergunta | Opções | Recomendação |
|---|---|---|---|
| R-1 | D5: prêmios de missão que hoje **entregam** skill ou forma passam a só **disponibilizar** a compra? | Sim, mantendo a leitura de saves antigos · Não | **Sim**: é o que a D3 já pede |
| R-2 | Em que era o jogador aprende o Shunpo? | Era 02, com a Yoruichi na Soul Society · Era 01, com a Yoruichi ainda gato na loja do Urahara | **Era 02**, como na obra e no M13. A prova da fase 1.4 passa a ser a primeira Zanpakutō |
| R-3 | Quando entra a party do co-op? | Fase 2, com o teste de dois clientes · Fase 1.4 | **Fase 2**: a 1.4 prova o laço de um jogador |

### Respostas do usuário — 18/12/2026

- **R-1 — decidida:** "Só disponibilizar". A D5 da auditoria fica decidida.
- **R-2 — decidida:** Shunpo na **era 02**, com a Yoruichi na Soul Society. O orçamento foi ajustado: era 01 ≈ 2.200 SP, era 02 ≈ 5.800 SP. A prova da fase 1.4 é a primeira Zanpakutō.
- **R-3 — decidida:** party e crédito de co-op na **fase 2**.

Com isso, a revisão não deixa nenhuma pendência para começar a fase 1.4.

## 5. Andamento do código da fase 1.4

### Etapas a e b — feitas em 18/12/2026

A migração de save (etapa b) saiu junto da compra, porque uma não funciona sem a outra.

**O que mudou no jogo:**

- Shikai e Bankai agora são compradas **por Zanpakutō**. Trocar de Zanpakutō não dá a Shikai da nova de graça.
- Cada técnica de slot é comprada. A Mastery só disponibiliza (D3, D5).
- Os preços ficam em `<save>/bleachmod/progression/prices.json`, que é criado com os valores padrão se faltar. Também são enviados ao cliente. Para recalibrar, basta editar o arquivo e rodar `/bleachreload quests`.
- Preços padrão:
  - técnicas seladas 40/60/80/100;
  - Shikai 200;
  - técnicas da Shikai 80/120/160/200;
  - Bankai por era (O-D2): 1.200 na era 05 (padrão, Senbonzakura e Hyōrinmaru), 1.650 na era 07 (Ryūjin) e 2.230 na era 09 (Benihime e Nozarashi);
  - técnicas da Bankai em cerca de 3/4/5/6% da renda da mesma era.
- O botão do rodapé da ficha (K) mostra a próxima compra. Clique esquerdo compra, clique direito mostra a próxima opção. É provisório, até a etapa f transformar o K na tela de caminho.
- O HUD da Zanpakutō e a mensagem de bloqueio avisam quando a técnica está disponível mas falta comprar, com o preço.

**Save (schema 9 → 10):**

- Nenhum jogador perde acesso.
- Shikai e Bankai descobertas que o nível antigo da skill cobria passam a ser compradas nas Zanpakutōs que o personagem de fato usou.
- As técnicas descobertas e as que a Mastery antiga já abria também passam a ser compradas.
- Zanpakutōs que o personagem nunca usou não ganham nada.

**Detalhes técnicos:**

- O nível da skill `zanpakuto` deixou de liberar formas. Sobra só para ler saves antigos.
- O pré-requisito de missão `SKILL zanpakuto` passou a ler a compra da Zanpakutō ativa: 1 = Shikai, 2 = Bankai.
- O campo `unlockOnSkillLevel` das formas da Zanpakutō não é mais lido.

**Decisão provisória: a Asauchi.** Hoje ela tem uma liberação de protótipo, e existem testes para isso. Ela continua podendo comprar Shikai e Bankai, mas não tem técnicas. Isso sai na etapa g, quando a primeira escolha de Zanpakutō substituir a Asauchi na campanha.

**Testes:**

- 354 GameTests passando: os 349 de antes e 5 novos em `PurchaseGameTests`:
  - compra por Zanpakutō;
  - recusas;
  - compra de slot depois da Mastery;
  - migração do save v9;
  - validação da tabela de preços.
- Testes e ferramentas de QA que usam o kit completo agora chamam `grantOwnedKit()`.

### Etapa c — feita em 18/12/2026

**Prêmios de SP no Substituto** (`story_catalog.json`), 2.500 SP no total:

| Missão | SP |
|---|---|
| MAIN-SUB-01 | 450 (inclui os 300 do prólogo da era 00, que ainda não existe) |
| 02, 03 e 04 | 150 cada |
| 05 (Grand Fisher) | 350 |
| 06A | 150 |
| 06B (Menos) | 250 |
| 07 (Renji) | 350 |
| PREP-01 | 350 |
| 08 | 150 |

Isso cobre os essenciais da era 01 (K 380 + A 2.100 = 2.480), como pede a O-D1. Quando o prólogo existir, os 300 saem da MAIN-SUB-01 e vão para ele.

**Prêmios de capacidade só disponibilizam (R-1):**

- `TransformationReward` descobre a forma na Zanpakutō ligada ao personagem. Antes era sempre a Ryūjin.
- Ela também deixou de selecionar a forma sozinha.
- `SkillReward("zanpakuto", n)` descobre a Shikai (n ≥ 1) e a Bankai (n ≥ 2), sem comprar.

**Mundos que já existiam:** o catálogo é copiado para a pasta do mundo só uma vez. A cópia de cada missão agora é atualizada quando é idêntica à padrão, exceto pelos prêmios vazios. Fica um backup `.pre-rewards.bak`. Uma cópia editada por alguém fica como está.

**Testes:** 357 GameTests passando. São 3 novos em `CampaignBudgetGameTests`:

- o orçamento da saga;
- prêmios de capacidade que só descobrem;
- atualização da cópia do mundo.

Feito com subagente implementador (Sonnet). A revisão e a correção da cópia do mundo foram feitas pelo orquestrador.

### Etapa d — feita em 18/12/2026

**Marcos salvos:**

- Cada objetivo do catálogo pode ter `"checkpoint": true`. Na MAIN-SUB-PREP-01, o objetivo 0 (perseguição da Ururu) é marco. O objetivo 1 (golpe no Urahara) vem depois.
- Uma missão com marco que falha volta ao último marco concluído e continua aceita, sem status FAILED. Se o jogador falhar antes do primeiro marco, a tentativa recomeça do início da missão ("marco zero"). Os atores da cena e o waypoint são limpos. Para tentar de novo, basta falar com o NPC outra vez.
- A morte do jogador passa a falhar também as missões que têm marco (opt-in). As outras missões não mudam. A MAIN-SUB-01 continua com o tratamento próprio dela (`RukiaOpeningQuest`).
- Missões sem marco continuam falhando por inteiro, como antes.

**Saves e mundos que já existiam:**

- O campo `checkpoint` fica fora do `progressDefinition()`. O progresso salvo antes da mudança continua valendo. Não houve schema novo.
- A cópia do catálogo no mundo também é atualizada quando a única diferença é o `checkpoint` ausente. Fica um backup `.pre-checkpoints.bak` (ou `.pre-rewards.bak`, quando faltavam prêmios). Uma cópia editada por alguém fica como está.

**Pendências:**

- A PREP-01 ainda não é jogável: os objetivos PURSUIT e HIT não têm execução e a missão segue com `pending_content`.
- ~~O aviso de falha (toast FAIL) aparece também quando o jogador volta ao marco.~~ Corrigido: ao voltar ao marco, só aparece a mensagem `message.bleachmod.quest.checkpoint_returned`.
- ~~A morte em qualquer lugar, com a PREP-01 aceita, aciona a regra do marco.~~ Corrigido: missão com marco só falha com a morte durante o encontro (`encounterStarted`). Missões com KILL continuam como antes. GameTest `deathOutsideEncounterLeavesCheckpointQuestAlone`.

**Testes:** 364 GameTests passando. São 7 novos em `QuestCheckpointGameTests`:

- perder para o Urahara não obriga a refazer a Ururu;
- falhar antes do marco reinicia sem FAILED;
- a morte do jogador aciona o marco;
- uma definição salva sem o campo continua válida;
- a cópia do mundo recebe o marco, e a editada sobrevive;
- missão sem marco continua indo para FAILED;
- a morte fora do encontro não mexe na missão com marco.

Feito com subagente implementador (Sonnet). A revisão foi feita pelo orquestrador. A aprovação do desenho veio da sessão de orquestração.

**Espada e captura (19/12):** ao confirmar a escolha, a Asauchi que o jogador carrega vira a espada escolhida no mesmo espaço do inventário. Quem perdeu a Asauchi recebe a espada nova. A captura no cliente (`-PinnerWorldQa=true`) percorreu o fluxo inteiro: linha da tela K, anel do Jinzen, ruído do teste de foco, tela de escolha, confirmação e espada na mão. 413 GameTests passando.

**HUD corrigido (19/12):** o painel lateral da Zanpakutō tinha linhas encostando umas nas outras com 4 técnicas (espaço por técnica de 25 para 29 pixels). O aviso de missão ficava no centro do topo, por cima das porcentagens das barras e do acompanhamento de missão; agora aparece logo abaixo das barras, à esquerda. A tela de escolha com carrossel ficou registrada como M14-04C, para a etapa de design.

**Próxima:** etapa e, o marco de era pessoal (Bankai nunca antes da era 05).

### Etapa e — feita em 18/12/2026

**Decisões (aprovadas com os ajustes da revisão):**

- **D-e1:** a era vem das sagas. Cada saga do catálogo diz a que era pertence (`"era"`: Substituto 1, Soul Society 2). Concluir a missão final faz a era do personagem passar para `max(era atual, era da saga + 1)`. A era nunca regride.
- **D-e2:** personagem novo começa na era 01.
- **D-e3:** a era mínima da Bankai fica em `prices.json` (`bankaiMinEra`): padrão, Senbonzakura e Hyōrinmaru 5; Ryūjin 7; Benihime e Nozarashi 9 (Z2 + Z6). O código aplica sempre o piso 05. Um `prices.json` antigo sem a chave, ou sem uma Zanpakutō, usa os valores padrão, nunca 05 para todas.
- **D-e4:** save antigo com Bankai descoberta ou comprada fica isento do portão.
- **D-e5:** a Mastery 25 não descobre a Bankai antes da era. Quando a era sobe, o jogo verifica de novo todas as Zanpakutōs: quem já tem Mastery 25, ou um prêmio pendente, descobre na hora.

**O que mudou no jogo:**

- `CharacterData.personalEra` (salvo e enviado ao cliente). O portão (`BankaiEraGate`) vale na compra (`canPurchaseForm`), na descoberta pela Mastery (`unlockEligible`) e nos prêmios `SkillReward` e `TransformationReward`. Um prêmio que chega antes da era fica pendente (`bankaiPending`).
- Bankai já comprada nunca é bloqueada de novo (`TransformationsHelper.isUnlocked` não mudou).
- Na ficha (K), a Bankai bloqueada aparece como "requer era N".
- Dev e QA: `grantOwnedKit` ignora o portão; novo `/bleachdev era set <n>`; o `BenihimeQaWorld` define a era 09.

**Save (schema 10 → 11):** a era é calculada pelas sagas concluídas (mínimo 01). Toda Zanpakutō com Bankai descoberta ou comprada entra na lista de isenção (`bankaiExempt`). Nenhum jogador perde acesso.

**Pendências:**

- A ligação em `QuestService.checkAndComplete` (concluir a saga sobe a era) não tem GameTest de ponta a ponta. O teste chama `PersonalEra.onQuestCompleted` direto.
- Não há `/bleachdev era get`. A era aparece no NBT do personagem.
- Os testes `PurchaseGameTests.formPurchaseRefusals` (era 05) e `CampaignBudgetGameTests.capabilityRewardsOnlyDiscover` (era 07, Ryūjin) passaram a definir a era antes. Nenhuma asserção foi afrouxada.

**Testes:** 374 GameTests passando. São 10 novos em `PersonalEraGameTests`:

- Bankai padrão recusada antes da era 05; Benihime recusada na 05 e aceita na 09;
- Mastery 25 na era 02 só descobre a Bankai quando a era chega;
- prêmio de Bankai fica pendente até a era;
- concluir a saga sobe a era, que nunca regride;
- save v10: Bankai comprada continua usável, Bankai descoberta continua comprável na era 01, era vinda das sagas;
- `grantOwnedKit` ignora o portão;
- `prices.json` sem `bankaiMinEra` mantém as eras padrão e o piso 05.

Feito com subagente implementador (Sonnet). A revisão foi feita pelo orquestrador.

### Etapa f — feita em 19/12/2026

O desenho foi aprovado pelo usuário com quatro recomendações e cinco ajustes da revisão.

**O que mudou no jogo:**

- A tecla K abre a **tela de caminho**, na página que tem o primeiro item disponível. Os atributos ficam a um clique, no botão do rodapé. O botão provisório de oferta saiu.
- Ordem do caminho: técnicas da forma selada → Shikai e técnicas → Bankai e técnicas → Shunpo. Os slots que não existem na Zanpakutō não aparecem; a Asauchi mostra só a liberação de protótipo e o Shunpo. São 7 cartões por página, com as setas do diário.
- Estados do M14, cada um com o motivo no cartão e no tooltip:
  - **trancada** ("Era 5");
  - **com requisito** ("falta descobrir", "compre a Shikai antes", "Mastery 12/20", "esquivas 1/3");
  - **disponível** (preço; o botão só acende se o SP dá);
  - **adquirida** (Mastery);
  - **incompatível** (técnica comprada de outra forma que não a ativa).
- **Comprometida** não entrou, porque o código ainda não tem dado de perda.
- Compra com confirmação (R2): o primeiro clique mostra "Confirmar 300 SP? (sobra 40)" na linha do cartão; o segundo, em até 3 s, compra. Um clique fora ou o tempo cancelam.
- O SP mostra o que espera no diário: "SP 340 (+200 no diário)", somando os prêmios de SP ainda não resgatados de missões concluídas.
- **Acompanhar:** o clique direito num cartão não comprado fixa o objetivo. O HUD de missões ganha um card "Caminho: Shikai — Mastery 12/20", que some quando a capacidade é adquirida. O objetivo fica só no cliente e se perde ao sair do jogo (decisão aprovada).

**Código:** `PathModel` (puro, em `common/progression`) calcula os estados; `StatusScreen`, `PathTexts`, `PathTracker` e `TrackedQuestHud` só desenham. O layout `character.json` reaproveita as texturas que já existiam. Nenhuma mudança de save.

**Pendências:**

- A R-2 pôs o Shunpo na era 02, mas o código não tem essa trava. A tela mostra só o requisito da Yoruichi.
- A tela de caminho ainda não abre pela aba Caminho do diário (M14-01C); essa aba é da fase 2.
- O estado **comprometida** espera as regras de perda do M07.

**Testes:** 383 GameTests passando. São 9 novos em `PathModelGameTests`: trancada pela era, requisitos com motivo, disponível com e sem SP (compra recusada sem SP), adquirida com Mastery, incompatível, Shunpo, Asauchi, ordem do caminho e SP pendente.

**Captura no cliente de QA:** feita com `./gradlew runClient -PpathScreenQa=true` sob Xvfb (`PathScreenQaBootstrap`, Senbonzakura com Shikai comprada). Três capturas, em `run/path-screen-qa/evidence/` (fora do git):
- vista Caminho, página 1/3, com adquirida, requisito de Mastery e incompatível;
- vista Atributos;
- card "Caminho: … — Mastery 0/20" no HUD.

Os cliques de confirmação e a compra pela tela não foram exercitados no cliente; a compra e a recusa estão cobertas pelos GameTests do modelo. Nomes longos de técnica aparecem cortados no cartão (o tooltip mostra inteiro).

**Polimento da tela (19/12):** o botão do cartão só aparece quando a capacidade está disponível. Nos outros estados, a linha do cartão usa a largura toda e mostra o estado e o que falta, legível ("Requisito pendente · Maestria 12/20", "Adquirida · Maestria 12", "Bloqueada · Era 5"). O painel da Zanpakutō do HUD não aparece mais por trás das janelas do mod. Conferido com nova captura no cliente de QA. Para rodar sob Xvfb pela primeira vez, o `run/path-screen-qa/options.txt` precisa de `onboardAccessibility:false`.

Feito com subagente implementador (Sonnet). A revisão foi feita pelo orquestrador.

**Conquista das Zanpakutōs revista (19/12):** o usuário aprovou o híbrido C. A escolha acontece no Mundo Interior depois da MAIN-SUB-PREP-01, nada é imposto, o dono entra como capítulo da questline, a Shikai tem janela padrão nos arcos 02–03 e os mestres tardios ensinam lições compradas com SP. Detalhes na seção Revisão 19/12 do [mapa das Zanpakutōs](mapa-zanpakutos-por-era-2026-12-18.md).

**Entrada pelo Jinzen (19/12):** o usuário decidiu que o Mundo Interior se abre por meditação com teste de foco na primeira vez, não por botão na tela K (H10 no mapa).

### Etapas g e g2 — feitas em 19/12/2026

**Etapa g: a escolha no Mundo Interior.**

- Concluir a MAIN-SUB-PREP-01 abre o Mundo Interior, com a escolha única da primeira Zanpakutō. Na fatia vertical as opções são Benihime e Senbonzakura.
- A lista fica em `FirstZanpakutoChoice.OPTIONS`. Para acrescentar uma Zanpakutō, basta uma entrada nova com a espada e o esboço de questline.
- A confirmação é em dois cliques e avisa:
  - a escolha é única;
  - a Mastery começa do zero;
  - o treino da Asauchi fica na Asauchi;
  - o preço da Shikai.
- Confirmar vincula a forma selada e inicia o esboço da questline (`zanpakuto_benihime:1` ou `zanpakuto_senbonzakura:1`, com `pending_content`).
- Confirmar não descobre a Shikai. Uma segunda escolha é recusada no servidor.
- A abertura passa por um único ponto do servidor, `FirstZanpakutoChoice.openInnerWorld`.
- A tela K ganha a linha "Primeira Zanpakutō", com os estados:
  - requisito (antes da PREP-01);
  - disponível;
  - adquirida.
- A liberação da Asauchi saiu para personagens novos.

**Etapa g2: a entrada pelo Jinzen (H10).**

- A tecla nova é "Meditar (Jinzen)", com o padrão M.
- Para começar, o jogador precisa:
  - ter concluído a PREP-01;
  - estar com a Asauchi na mão;
  - estar no chão e parado;
  - estar há 3 s sem levar dano.
- O jogador segura a tecla por 5 s e o anel do HUD vai enchendo. Soltar a tecla, se mexer, levar dano ou trocar de item cancela a meditação.
- A primeira entrada é o teste de foco: 11 s, com 3 ruídos e uma janela de 0,7 s para responder com o clique esquerdo.
- Errar a janela, ou clicar fora dela, rompe a concentração, sem perda. Passar no teste grava `innerWorldAwakened` e abre a escolha.
- O servidor decide tudo (`JinzenSession`, uma classe pura, e `JinzenService`). O cliente só desenha.
- Depois da escolha, meditar mostra uma mensagem neutra. Isso fica reservado para a prova da Shikai.
- O botão da tela K saiu. A linha mostra "Medite com a Asauchi: segure M".

**Decisões:** a Mastery e o SP gastos na Asauchi ficam nela, sem reembolso.

**Save (schema 11 → 12):**

- Quem já tinha descoberto ou comprado a liberação da Asauchi recebe a marca `asauchiReleaseLegacy` e mantém tudo.
- Um Shinigami com Zanpakutō vinculada pelo dev conta como escolha feita e já passou pelo teste de foco.

**QA:** no `/bleachdev`, os comandos novos são:

- `quest complete "<chave>"`;
- `zanpakuto choose <id>`;
- `zanpakuto open`;
- `zanpakuto choice reset`, que só zera as marcas da escolha e do teste e não apaga compras nem Mastery.

**Testes:** 411 GameTests passando.

- `PathModelGameTests.asauchiShowsOnlyWhatExists` foi trocado por dois testes:
  - personagem novo, depois da PREP-01, vê a escolha disponível e não vê a liberação da Asauchi;
  - save legado mantém a liberação.
- `PersonalEraGameTests.schemaTenEraComesFromCompletedSagas` passou a esperar o schema 12.
- São 11 testes novos em `FirstZanpakutoGameTests` e 16 em `JinzenGameTests`.
- Nenhum teste foi desativado nem afrouxado.

**Pendências:**

- A PREP-01 ainda não é jogável, porque PURSUIT e HIT não têm execução. No jogo, o laço só fecha com o `/bleachdev quest complete`.
- A escolha não troca a espada física no inventário.
- Falta conferir no cliente de QA a tela de escolha, o anel e o aviso de ruído.
- A interceptação do clique (Better Combat) também não foi testada no cliente.
- Não verifiquei se a tecla M conflita com teclas de outros mods.
- A janela da Shikai (H6) e os capítulos dos donos ficam para depois.

**Fase 1.4:** as etapas de código a até g estão concluídas. O laço da fatia vertical ainda depende da PREP-01 jogável.

Feito com subagente implementador (Sonnet). A revisão foi feita pelo orquestrador.

### Integração da branch `feat/jigui/quests` — 19/12/2026

O usuário decidiu integrar a branch do João Guilherme em vez de refazer a PREP-01. O merge foi `--no-ff`, com os commits e a autoria do João preservados. Entram:
- as missões da Orihime (Acidwire), do Chad e do Kon;
- a casa do Ichigo gerada em mundo novo;
- `CampaignMission`/`CampaignActivities` com a PREP-01 (atores `story_training_ururu` e `story_training_urahara`);
- `CampaignSites` (`campaign_sites.json`).

**Decisões do merge:**
- **Retenção da etapa A da PREP-01 (M13-09B), um mecanismo só:** vale o marco do catálogo (`checkpoint: true` no objetivo 0). A repetição das atividades do João (`CampaignMission.retry`) passa a usar `failToCheckpoint` quando a missão tem marco, e esse método agora também limpa o estado das atividades. Na morte, a atividade viva é interrompida primeiro; o ramo do marco só age se não havia atividade, então a morte conta uma vez só.
- **Catálogo:** a versão do João (v2, etapas novas) somada aos prêmios de SP, ao marco da PREP-01, às eras das sagas e aos esboços da Benihime e da Senbonzakura. Na Orihime (missão 2) ficam os dois prêmios: 150 SP e 100 de XP.
- **Cópias do catálogo no mundo:** primeiro vem a migração de etapas do João (`.pre-stages.bak`), depois a nossa atualização de prêmios e marcos (`.pre-rewards.bak` e `.pre-checkpoints.bak`). A comparação das etapas antigas também aceita cópias de antes dos prêmios e marcos.
- **Protocolo de rede:** 2.41.
- **Traduções:** mantidas as chaves dos dois lados.
- **Save:** o João só acrescentou campos opcionais no `QuestProgress`. O save antigo carrega com eles vazios (GameTest novo). O schema do `PlayerData` segue 12.

**Testes:**
- **Resultado:** 436 GameTests passando: os 413 nossos, os 20 do João e 3 novos. Antes do terceiro teste novo, foram três rodadas seguidas estáveis, com 435.
- **Novos testes (`CampaignIntegrationGameTests`):**
  - a PREP-01 concluída pela atividade passa por `QuestService.checkAndComplete` e abre o Mundo Interior, sem teleporte nem troca de forma;
  - a morte no duelo volta ao marco uma vez só;
  - o save anterior ao merge carrega.
- **Ajustes de teste, nenhum afrouxado:**
  - Os testes do João usam até 15 blocos de área e invadiam testes vizinhos, o que dava falhas que mudavam a cada rodada. Eles passaram para um template vazio maior, `campaign_arena` (18×10×12), que só reserva o espaço.
  - Os testes P0 da Asauchi agora recolhem, ao terminar, a Asauchi largada no raio que eles mesmos conferem. O item dura 10 minutos, era salvo no mundo de teste e aparecia na conferência "nada no chão" de outra rodada.

**O que fica jogável sem comando:** a abertura (casa do Ichigo e Rukia em mundo novo), a Orihime, o Chad, o Kon (Urahara da loja e Kon colocados perto do jogador) e a isca Quincy do Uryuu.

**Pendências:**
- **Missão 5 (cemitério):** sem NPC colocado automaticamente.
- **Renji (missão 8):** sem entidade registrada (`story_renji_karakura`).
- **PREP-01:** precisa do Urahara de `karakura_campo` e da posição da arena em `campaign_sites.json`, que vem do mapa. A versão do João não tem a defesa frontal do Urahara, a interrupção do golpe mortal no duelo, o limite para quem se esconde, o dano proporcional à Vida nem o HUD antes do início (ver a comparação enviada ao orquestrador).
- **Regressão:** o `regressionTest` (`MvpRegressionTest`) já falhava antes do merge, porque espera o schema 9 e o save está no 12.
- **Tradução:** a chave `entity.bleachmod.story_orihime_brother` está duplicada nos arquivos de tradução, como já estava na branch do João; vale o último valor ("Acidwire").

### PREP-01: lacunas corrigidas sobre o código integrado — 19/12/2026

O usuário pediu para corrigir as 5 lacunas da versão integrada. Os valores ficam em `PrepTrainingBalance`, e o dano também pode vir do `campaign_sites.json`.

1. **Golpe válido no Urahara:**
   - Ele aproxima-se, prepara o corte por 12 ticks, golpeia e fica 25 ticks aberto.
   - Gira no máximo 12° por tick e guarda um cone frontal de 120°.
   - Conta só o corpo a corpo direto do dono, na brecha ou de fora do cone.
   - O golpe de frente é aparado: o acerto é cancelado, toca o som do escudo e aparece um aviso na actionbar.
   - Terceiros, o NPC de serviço e golpes indiretos não contam.
2. **Interrupção antes do golpe mortal:** um golpe do Urahara que deixaria o jogador com 20% da Vida de referência ou menos vira dano zero. O duelo falha e volta ao marco, com a etapa A guardada. Não passa pela falha por morte.
3. **Esconder:** o relógio continua pausando. Depois de 10 s seguidos sem alcance, a tentativa recomeça sem contar falha (`QuestProgress.abandonEncounterAttempt`), com mensagem.
4. **Dano proporcional:**
   - É % da Vida máxima medida no início de cada etapa: Ururu 10% a cada 30 ticks, Urahara 12%.
   - Sem investida.
   - O `campaign_sites.json` aceita `ururu_damage_pct` e `urahara_damage_pct`, e o campo em % ganha do antigo. Arquivos só com `ururu_damage` e `urahara_damage` (HP) continuam carregando e mantêm o HP fixo.
5. **Antes do início:** perto do Urahara de serviço, com a etapa A disponível, a actionbar mostra 60 s e o limite de Vida em HP e %.

**Testes:** 445 GameTests passando em duas rodadas seguidas (436 + 9 novos em `PrepTrainingGameTests`). Os dois testes de duelo existentes, o do João e o de integração, agora abrem a brecha antes do golpe, porque o golpe de frente passou a ser aparado. As outras asserções não mudaram.

**Pendências:**
- O golpe do Urahara passa pela armadura, então o jogador pode perder menos que os 12%.
- Calibrar os valores em jogo.
- Não houve captura de QA no cliente do aparo e do aviso antes do início.
- Continuam valendo as pendências da integração: missão 5, Renji e o local do campo no mapa.

### Chefes do arco Substituto: Shrieker, Grand Fisher, Menos e Renji — 19/12/2026

O catálogo já reservava as 4 entidades, e a campanha travava na missão 3. Decisão do usuário: **comportamento definitivo agora, modelo provisório**. As fichas foram aprovadas com dois ajustes: nenhum golpe tira mais de 45% da vida base (20, ou seja, até 9 de dano) e o Menos só nasce com 9 blocos livres para cima.

**O que vale para os 4:**
- Base comum em `StoryBossEntity`, no padrão do Acidwire.
- Só o dono da tentativa vira alvo, vê a barra de chefe e ganha o crédito.
- O dano só sai no tick de impacto, e as recargas são salvas no save.
- O encontro, a nova tentativa e a falha usam o `spawnEncounter` genérico.

**Golpes** (preparo, momento do impacto e dano em ticks e HP, na dificuldade Normal):

| Chefe | Vida | Golpes | Desfecho |
|---|---|---|---|
| Shrieker (`story_shrieker`, 1,6×3,2) | 200 | garra t10, 6 · sanguessugas-bomba, marca em t16 e explode em t46 com raio 2, 5 · grito t20, raio 5, 3 e lentidão | morre; o texto o manda ao Inferno |
| Grand Fisher (`story_grand_fisher`, 2,6×4,2) | 320 | varredura de 120° t14, 7 · investida t18–30, 8 · isca a 6 blocos: em t40 fecha, puxa e dá 6; um golpe nela atordoa o GF por 40 ticks | retirada: some em fumaça, e o texto diz que escapou |
| Menos Grande (`story_menos`, 3,2×9,0) | 420 | pisão t24, 8 · cero: mira trava em t35, dispara em t50 num feixe de 24 blocos, 9 · sucção t20–60, 1 a cada 10 ticks | recua em texto |
| Renji (`story_renji_karakura`, 0,6×1,95) | 380 | fase 1: combo t8 e t16, 5+5, e shunpo · a 60% de vida, "Hoero, Zabimaru" por 30 ticks · fase 2: chicote t16 com alcance 9, 8, e varredura de 180° t22, 7 | sem morte; o texto fala de Byakuya e da prisão da Rukia |

**Visual provisório:** um renderer isolado por chefe, todos com modelos que já existem.
- Shrieker: Hollow voador escalado.
- Grand Fisher e Menos: hollow_boss escalado.
- Isca: humanoide.
- Renji: humanoide com a skin dele e uma Asauchi.

**Testes:** 482 GameTests passando, com cerca de 45 novos em `StoryBossGameTests`. Eles cobrem:
- tempos de cada golpe e esquiva;
- o comportamento especial de cada chefe;
- o teto de dano;
- o "no_space" do Menos;
- o fluxo real de missão de cada chefe;
- o catálogo sem pendência.

Três testes antigos afirmavam que o chefe não existia: o do Chad, o da missão 5 e o do Menos. Eles passaram a usar `UnregisteredBossFixture`, que troca o chefe por um id não registrado, então o mecanismo de "chefe pendente" continua provado. Também afirmam que o catálogo real não está mais pendente.

**Pendências:**
- ~~Na dificuldade Difícil, o vanilla multiplica o dano de monstro por 1,5.~~ Resolvido em 19/12 pelo M14-05E: inimigos de missão ignoram a dificuldade do mundo e usam a dificuldade de missão; o teto de 45% vale no Normal de missão.
- Modelos, animações e cinemáticas definitivos devem seguir os tempos desta tabela.
- O cânone ainda precisa ser conferido: grito do Shrieker, como a isca funciona, sucção do Menos e Higa Zekkō fora.
- Não houve captura de QA no cliente.
- Calibrar os valores em jogo.
- Na missão do Chad, a morte do dono falha a missão e o Chad a oferece de novo. Esse comportamento já existia e não é a nova tentativa automática.

### Linha de missões e dificuldade de missão — decidido em 19/12/2026

Proposta do usuário, com 6 recomendações aprovadas (M14-05A a F no [M14](../game-design/14-interface-e-feedback.md)):
- a aba Missões do diário vira a lista de arcos com linha do tempo e painel da missão;
- a recompensa é recebida no diário, depois da cena com o personagem;
- tipos Principal, Secundária, Filler (nunca bloqueia) e Original;
- dificuldade Fácil, Normal e Difícil escolhida na primeira abertura, Infernal depois; SP da campanha igual em todas;
- inimigos de missão ignoram a dificuldade do mundo;
- dificuldade por jogador; grupo fica para o M15.

**Feito em 19/12/2026.** Também valem as recomendações do plano aprovadas pelo usuário. Os 505 GameTests passam (eram 483). O `regressionTest` (230 cenários) e o `check` também passam.

**Dados**
- O catálogo ganhou `line` (MAIN/SIDE/FILLER/ORIGINAL) nas missões e `section`/`arc_order` nas sagas. O campo `type` antigo não mudou.
- Catálogo sem esses campos carrega com padrão: missão de história vira MAIN, sidequest vira SIDE, saga com era vira arco e saga sem era vai para a seção Zanpakutō.
- `line` não entra em `progressDefinition`, então saves antigos continuam batendo.
- O filler nunca bloqueia: o parser recusa uma MAIN que dependa de filler, e o `QuestAvailabilityChecker` pula o filler anterior.

**Save (schema 13)**
- A dificuldade de missão e a marca de escolha ficam em `PlayerQuestData`.
- Cada tentativa grava a sua dificuldade em `QuestProgress`, e essa dificuldade vira o selo ao concluir.
- Save antigo fica no Normal, sem escolha, e o painel aparece na próxima abertura. A missão em andamento conclui no Normal. Missões concluídas antes não têm selo.
- A primeira escolha é sempre aceita. Depois disso, uma missão não repetível aceita bloqueia a troca (ordens não bloqueiam). O Infernal existe, mas é recusado.

**Recompensa no diário**
- O diálogo fecha a missão e a recompensa fica no diário. Saíram o recebimento automático da Orihime e a queda da Asauchi no chão.
- O botão Receber entrega o que cabe. Um item que não cabe fica pendente com aviso, e nada cai no chão.
- A Asauchi inicial é uma recompensa sintética, ligada a `starterAsauchiGranted`, sem mexer no catálogo.
- Os contratos de queda da Asauchi em `P0RukiaPersistenceGameTests` e `StoryQuestGameTests` foram reescritos para o fluxo novo, com asserções iguais ou mais estritas.

**Inimigos de missão**
- O dano usa o tipo `bleachmod:mission_attack`: não escala com a dificuldade do mundo, continua reduzido pela armadura e o atacante é a causa, para knockback e crédito.
- Os 4 chefes do Substituto, o hollow_boss, o Acidwire e a Ururu usam a dificuldade da tentativa do dono.
- O preparo dos golpes é escalado por um relógio lógico, idêntico ao atual no Normal. A vida é aplicada quando o dono está online.
- O teto de 45% continua no Normal.

**Tela**
- A aba Missões tem três colunas: arcos, depois Zanpakutō, depois Ordens; a linha do tempo com 5 estados; e o painel com O que aconteceu / O que fazer / Onde / Recompensa.
- Escolha de dificuldade na primeira abertura, com Trocar e o selo da missão.
- Modelo puro em `QuestTimeline`.

**Pendências**
- Conferir a tela no jogo: posições, quebra de texto e textos longos não foram vistos.
- "Onde" não tem os casos especiais do HUD (Kon, Shrieker, campanha).
- O preparo e a vida da Ururu e do Urahara não escalam. O golpe do Urahara continua passando pela armadura, como já registrado.
- Pacífico, feito em 19/12/2026, conforme a decisão de bloquear no M14-05E:
  - Nenhum encontro de combate de missão começa no Pacífico, e isso inclui chefes, Hollows de missão, Acidwire, hollow_boss e a PREP-01. A missão continua aceita, sem falha.
  - Se o mundo vai para o Pacífico no meio do encontro, a tentativa para sem contar falha (`abandonEncounterAttempt`), com aviso. Voltando a outra dificuldade, o encontro recomeça normalmente.
  - O diário mostra o motivo no painel da missão.
  - Missões só de conversa ou deslocamento não mudam.
  - Sidequest que cria os mobs ao ser aceita tem o próprio aceite recusado no Pacífico.
  - 8 GameTests novos (513 no total).
- Itens e personalização exclusivos por dificuldade, e o Infernal por arco, ficam para depois.

### Arco do Substituto jogável num mundo novo — 20/12/2026

Os personagens nascem onde aparecem no anime, e o arco vai da MAIN-SUB-01 à MAIN-SUB-08 sem nenhum comando.

**Locais de Karakura**
- O registro `KarakuraSites` fica salvo no mundo, e o cliente o recebe por um pacote S2C.
- Locais: casa do Ichigo (âncora), loja do Urahara, subsolo, cemitério e corredor do Dangai.
- Cada local é um NBT provisório com marcadores DATA nomeados (`door`, `hatch`, `npc:urahara`, `arena_center`, `senkaimon`, `npc:rukia`, `return_gate`...). Para trocar pela versão caprichada, basta manter os nomes dos marcadores.
- A colocação só aceita terreno natural, então construção do jogador e a cidade do Modo História nunca são destruídas. O subsolo aceita caverna e aquífero, e a casca do template veda o espaço.

**Loja e subsolo**
- Na loja ficam Urahara, Tessai, Ururu e Jinta. Tessai e Jinta são NPCs novos, de ambiente, com skin provisória.
- A loja fica a 120–220 blocos da casa. O subsolo fica embaixo dela, com alçapão e escada, e é a arena da PREP-01.
- Ao ser colocado, o subsolo grava `preparation` no `campaign_sites.json` (sem sobrescrever o que já existe), e a PREP-01 deixa de ficar pendente.
- Se o subsolo for recusado, ele vai para a superfície ao lado da loja (fallback). O Kon e o Urahara da missão 04 usam a loja.

**Cemitério e NPCs da campanha**
- O cemitério fica a 250–400 blocos da casa, em terreno alto, com o túmulo da Masaki. A Rukia espera lá, e o Grand Fisher nasce no encontro.
- O Uryū da 06B fica num campo aberto e o Kon da 07 na rua da casa, onde o Renji aparece.

**MAIN-SUB-08 (versão mínima)**
- O Urahara abre o Senkaimon no subsolo. O corredor fica na dimensão vazia nova `bleachmod:dangai`, vinda de datapack, que não muda o `isHistoryMode`; a travessia leva cerca de 30 s.
- Chegada no Modo História: no spawn do mapa da Soul Society.
- Chegada no mundo normal: na plataforma provisória "Portão do Rukongai", que tem um Senkaimon de retorno para o subsolo, ou para o respawn quando não há subsolo.
- A morte ou o login dentro do Dangai têm saída segura. O Pacífico não bloqueia a 08.

**Diário**
- O "Onde" e o Rastrear apontam os locais reais.
- A missão oferecida mostra "Fale com X — N m".

**Saves antigos**
- Colocação preguiçosa: cada local é colocado na primeira vez que a missão precisa dele, em terreno natural perto da âncora. Se falhar, tenta de novo em 5 minutos.
- Sem terreno, fica o comportamento antigo, com o NPC perto do jogador. O arco nunca trava e nada é removido.
- A 08 pendente passa a poder ser jogada quando o subsolo e o corredor existem.

**Testes:** 556 GameTests passando em duas rodadas seguidas (eram 514). Também passam o `regressionTest` e o `check`. As classes novas são:
- `StorySiteGameTests`
- `UraharaShopGameTests`
- `CemeteryAndCampaignNpcGameTests`
- `DangaiPassageGameTests`
- `ArcWorldFixGameTests`
- e acréscimos em `QuestTimelineGameTests`.

**Captura (`-ParcQa`):** as missões 1–10 passaram pelos fluxos reais em mundo plano e em dois mundos normais (sementes 7 e 99). Imagens em `run/arc-qa/screenshots/arc-normal-7/` e `arc-normal-99/`. Atalhos da captura:
- vida dos chefes reduzida a 1;
- teleporte até os locais e pelos checkpoints do Dangai;
- jogador invulnerável.

**Pendências**
- **A casa do Ichigo não gerou em nenhuma das 21 sementes normais testadas.** O critério (relevo ≤ 6 em 72×63, com só 4 inspeções) quase nunca acha lugar. Nesse caso, o arco usa o fallback, com a âncora na posição do jogador. Isso já existia antes; precisa de decisão.
- Tessai, Ururu e Jinta estão com a skin padrão.
- O `ShunpoMentorEvents` (Yoruichi) e o fallback da Rukia escolhem a mesma vaga perto do jogador.
- A chegada real na Soul Society no Modo História não foi capturada.
- Os testes de loja dependem do estado do mundo de GameTest. Uma rodada falhou por um Urahara que sobrou de outra rodada.

**Casa do Ichigo em mundo normal (20/12/2026, pendência 1 resolvida):**
- A casa prepara o próprio chão:
  - aceita relevo até 22 e escolhe a candidata mais plana entre 12 (amostra do gerador), com no máximo 4 inspeções que carregam chunks;
  - preenche por baixo com terra e grama, limpa árvores, nivela a rua da frente e faz a borda em rampa.
- Gerou em 20 de 21 sementes (7, 99, 1–20; só a 17 falhou). A geração leva 6,1–15,1 s no início do servidor (média 9,7 s).
- Saves antigos continuam no fallback. A casa não gera no servidor de GameTest, cujo mundo tem semente aleatória.
- A loja ganhou um anel reserva de 60–360 blocos.
- Teste novo: `IchigoHouseTerrainGameTests`. 557 GameTests passando.
- Capturas com a casa, sementes 7 e 99, até FINISH complete: `run/arc-qa/screenshots/house-7/` e `house-99/`.

**Pendências pequenas fechadas (20/12/2026):**
- **Yoruichi × Rukia:** os NPCs de missão colocados perto do jogador pulam colunas a menos de 4 blocos de outro NPC (`QuestNpcEntity.crowded`). A ordem de busca continua determinística. GameTests nas duas ordens.
- **Restos no mundo de teste:** a causa era o `KonSchoolQuestGameTests`, que deixava um Urahara no índice, e o `ShunpoGameTests`, que deixava a Yoruichi viva. Os testes agora limpam o próprio estado (`TestWorldReset`, `QuestNpcLocations.removeContexts`). Prova: 559 GameTests passando em quatro rodadas, duas sem apagar o mundo e duas com ele apagado.
- **Modo História, missão 08:** captura com `-ParcQaWorld=history`. A chegada foi real, em `bleachmod:soul_society` (282,121,-34). Imagens em `run/arc-qa/screenshots/history-08/`. Para preparar o estado, as missões 1–9 foram concluídas por `/bleachdev quest complete` (intervenção); a 08 foi jogada de verdade.
  - Correção: a loja, no Modo História, inspeciona até 250 terrenos e só aceita onde o subsolo também cabe. A semente muda a cada nova tentativa, também no mundo normal.
  - Pendências:
    - o custo dessas 250 inspeções pode causar um travamento único quando a loja é colocada;
    - o spawn da Soul Society fica colado numa parede;
    - o retorno no Modo História usa o item `travel_human_world` e leva à cidade, não ao subsolo.

### Denreishinki jogável: ordens, isca e Menos — 22/12/2026

Contratos: [sistema](denreishinki-sistema-2026-12-20.md) e [visual](denreishinki-visual-ux-2026-12-20.md). Schema do `PlayerData`: 14 (tag `orders`; save antigo começa vazio e nada é perdido).

**Onde está cada parte:**
- `common/order`: `OrderService` (ritmo, estados, crédito por dano), `OrderSitePicker` (local), `OrderRewards` (SP e contra grind), `OrderProgression` (aparelho na M4 e troca com o Urahara), `LureService` e `lure/` (isca), `arrival/` (chegada, alma Plus e Konsō).
- `client/order`, `client/hud/OrderHud`, `client/hud/LureHud`, `client/gui/order`: aviso, faixa de Reiatsu, aba Ordens, aparelho e efeitos.
- Modelos de ordem em `data/bleachmod/orders/*.json`, copiados para `<save>/bleachmod/orders`; `/bleachreload quests` recarrega.
- Teste no jogo: `/bleachdev order offer|here <tipo>`, `/bleachdev order clear`, `/bleachdev lure start|menos`. Opção de servidor `lureEnabled` em `bleachmod-server.toml`.
- Captura: `xvfb-run -a ./gradlew runClient -PorderQa=true`; as 34 imagens estão em [`denreishinki/captura-2026-12-22/`](denreishinki/captura-2026-12-22/).

**Diferenças em relação aos documentos:**
- "Acompanhar" usa a tecla **Y**: a G do protótipo já troca de forma.
- Com pouca largura de tela, o aviso aparece à esquerda, abaixo do painel de status, e não no topo.
- O Menos da isca rende 4 fragmentos de máscara, sem SP. A isca paga 3 SP por abate, até 48 abates por dia.
- Todo Shinigami segue o caminho do Substituto: o personagem ainda não guarda a origem (`OrderEligibility.isBornShinigami`).
- O Distintivo de Substituto é só um gancho (`OrderDeviceStage.SUBSTITUTE_BADGE`).

**Não verificado:** co-op com dois jogadores reais, sons (a máquina de captura não tem áudio), escolha de local em vilas e relevo natural durante o jogo, e a calibragem de SP por hora.

### Postura de combate e Combat Hotbar — feita em 22/12/2026

Ficha: [postura de combate](postura-combate-2026-12-22.md), com os desvios na seção 8.1. O usuário aprovou PC-1 a PC-16 (opção A em todas). Revisões registradas: REV-CMB-02 no M06 e a roda do Kidō no M14-01A. Nenhuma mudança de schema: a postura não é salva.

**Como jogar:** C saca e guarda; segurar C ergue os punhos. Em postura, 1–4 são as técnicas, 5–9 pegam o item, F responde pelo Kidō (ainda sem feitiços). H, N e B ficaram livres.

**Onde está cada parte:**
- `common/posture`: `PostureService` (estado no servidor), `SheathedWeapon` (marca de embainhada no item), `PostureKeys` e `SlotStatus` (regras puras de tecla e de slot).
- `common/technique`: `TechniqueRefusal` (motivos), `TechniqueInput` (fila de 6 ticks), `TechniqueCost`.
- `client/posture`, `client/input/PostureInput` e `KeyMigration`, `client/hud/posture` (barra), `client/model/PosturePose`.
- Ícones em `textures/gui/technique/<identidade>/<id>.png`; geradores de ícones e sons em `tools/posture`.
- Opções no `bleachmod-client.toml`: barra, nomes sempre, painel antigo, reduzir movimento, apertar uma vez.
- Captura: `xvfb-run -a ./gradlew runClient -PpostureQa=true` (`-PpostureQaWidth` e `-PpostureQaHeight` mudam o tamanho). Imagens em [`postura-combate/captura-2026-12-22/`](postura-combate/captura-2026-12-22/).

**Erro antigo corrigido:** o pacote de aparência passava pelas migrações de save antigo a cada envio, e o cliente mostrava como compradas técnicas que o servidor recusava. Agora ele vai marcado como parcial (`PlayerData.PARTIAL_SYNC`).

**Testes:** 650 GameTests em duas rodadas com o mundo apagado (eram 609) e `regressionTest` com 231 cenários.

**Não verificado:** sons (a máquina não tem áudio), dois jogadores reais, latência, tempos de tocar e segurar C na mão, o modpack completo e a migração de um `options.txt` personalizado de verdade (só a regra foi testada).

**Correções da revisão (22/12/2026):**
- A opção da barra (`combatBar`) é só visual: desligada, a hotbar comum fica na tela e 1–4 continuam sendo técnicas. Antes, o jogador ficava sem elas.
- O fundo cobre a barra inteira, até o item 9.
- Em tela baixa, o escudo da guarda vai para o lado da mira e não encosta mais na recusa nem nos nomes.
- O medidor de pulo do cavalo fica entre a barra e a vida da montaria.
- Durante o Jinzen, a pose de combate pausa também para os outros jogadores (não visto com dois jogadores).

**Pendência pequena:** "Ocupado" não mostra a esquiva antes do aperto; a recusa explica.

**Teste instável, causa achada e corrigida:** `hydraExplosionHitsNearbyAreaButCannotPassWall` falhava porque a hidra nasce atrás do jogador, em um chunk que ainda não tinha tick de entidade. Com o servidor atrasado, o laço de testes pula a fila de chunks e gasta os 50 ticks do teste antes de o chunk ficar ativo; a hidra fica com `tickCount` 0. O `GameTestStage` (pacote `gametest`) agora força os chunks da cena, espera em tempo real até ficarem ativos e solta tudo no fim do teste. Critérios e prazos dos testes não mudaram. **Regra:** GameTest que cria entidade longe da estrutura e conta ticks chama o `GameTestStage` antes de criar a entidade.

**Bloco aceito em 22/12/2026:** quatro rodadas conferidas pela sessão coordenadora com o mundo apagado, 650 GameTests em cada, e `regressionTest` sem falhas. O próximo bloco é o [Impacto e fluidez](impacto-e-fluidez-2026-12-22.md), etapa 2.

**Ainda sem causa provada:** `clearingTargetDuringWindupCancelsTheOriginalAttack` falhou uma vez. A suspeita é a mesma (chefe sem tick), mas ninguém reproduziu. O teste usa o `GameTestStage`, e a mensagem de falha agora mostra o ataque, a vida do alvo e o `tickCount` do chefe.

### Impacto e fluidez, etapa 2 — feita em 23/12/2026

Documento: [Impacto e fluidez](impacto-e-fluidez-2026-12-22.md), seções 15 a 18. Imagens e vídeos em [`impacto-e-fluidez/`](impacto-e-fluidez/).

| Parte | O que entrou |
|---|---|
| A | Corpo de fluxo (`client/flow`) e opções de conforto visual |
| B | Golpe comum: pausa, inclinação do alvo, marca, rastro e som na hora em que a lâmina chega |
| C | As quatro técnicas da Shikai da Senbonzakura em pétalas contínuas |
| D | Aviso de área dos chefes e de nove técnicas (`common/AreaWarnings`, `common/visual/WarningArea`, `client/ground/GroundGlyph`), linha de mira do Cero, Hidra e estacas da Hyōrinmaru |

**Mudou no jogo:** o dano do Corte sai entre os ticks 8 e 13 (antes, 0 a 5) e o da Corrente em 14, 25 e 36 (antes, 0, 12 e 24). As duas prendem o jogador por mais tempo: 14 e 38 ticks. Dano, alcance, custo e recarga continuam iguais. Protocolo de rede 2.46.

**Testes da sessão coordenadora** sobre `ccd6fc63`: 672 GameTests em duas rodadas com o mundo apagado e `regressionTest` com 248 cenários.

**Aprovado pelo usuário em 23/12/2026:** preparo de 10 ticks, com aviso, na abertura do Jardim, no Florescer do fim do prazo e na Zona Glacial, que agora conta o tempo a partir do uso. O dano total é o mesmo. O combo do Renji fica como está.

**Não verificado:** placa de vídeo real, shaders, dois jogadores, rede lenta e o equilíbrio numa luta de verdade.

**Fica para a segunda rodada:** Bankai da Senbonzakura, Ryūjin, Quincy e Benihime. Ainda há discos e arcos brancos do Minecraft no Corte que Racha o Mundo, na Costura Final e nos golpes do Renji e do Grand Fisher.

**Testes instáveis a vigiar:** `convergenceWarnsThenDamagesOnlySixteenTargetsOnce` (Quincy) falhou uma vez com o servidor atrasado, sem causa achada.
