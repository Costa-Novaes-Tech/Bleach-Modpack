# M12 — Sistema de quests (recorte mínimo)

## 1. Estado do módulo

| Campo | Estado em 18/12/2026 |
|---|---|
| Estado | `EM ESPECIFICAÇÃO`, **recorte mínimo** (fase 1.3 do [diagnóstico de 18/12/2026](../planejamento/diagnostico-e-direcao-2026-12-18.md)) |
| Responsável pela decisão | Equipe do Bleach Mod |
| Recorte | Só o necessário para a fatia vertical (arco Substituto) e para a economia de SP. Encontros instanciados, escolhas de party, catch-up e era do servidor ficam com o M15 ou com uma rodada futura |
| Decisões recebidas | M12-01A a D `DECIDIDOS` em 18/12/2026; tipos de missão da seção 10.2 valendo como proposta aceita |
| Realização | Somente documentação |

## 2. Objetivo

Definir as regras comuns de toda missão:
- como ela fica disponível, começa, avança, falha, é retomada e termina;
- o que ela entrega e para quem.

O M13 escreve as missões; o M12 é o sistema que as faz funcionar igual.

## 3. Fantasia do jogador

Saber sempre qual é a próxima missão e onde ela começa. Falhar numa luta difícil e tentar de novo sem refazer o que já venceu. Jogar com amigos e todos avançarem juntos. Receber o prêmio sem precisar lembrar de clicar em nada.

## 4. Base canônica

Não há regra da obra sobre missões; este módulo é **adaptação de game design**. A única base canônica é a ordem dos acontecimentos, que vem do M03 e do M13.

## 5. Adaptação para Minecraft

- O mundo é aberto e persistente, e o jogador pode largar a missão no meio, morrer, desconectar ou mudar de dimensão.
- No multiplayer, cada personagem tem o próprio progresso (M03: estado do mundo ≠ estado do personagem).
- As missões ficam em JSON (`data/bleachmod/quests/story_catalog.json`), editáveis sem recompilar.

## 6. Escopo

| Pertence ao M12 | Não pertence |
|---|---|
| Estados, ciclo de vida, falha e retomada | Texto e enredo de cada missão (M13) |
| Tipos de objetivo e de missão | Quem é o NPC e o que ele ensina (M08) |
| Prêmios: entrega e unicidade (M09-09B) | Valores de SP (M05 e [orçamento de SP](../planejamento/orcamento-sp-2026-12-18.md)) |
| Crédito no co-op | Era do servidor, catch-up e votação da party (M15) |
| Marco pessoal de era usado pelos portões de poder | Apresentação no diário e no HUD (M14) |

## 7. Modelo conceitual

```text
Trancada ──requisitos──▶ Disponível ──aceitar no NPC ou no painel──▶ Ativa
                                                                     │
                                         ┌───────────────────────────┤
                                         ▼                           ▼
                                  Falhou (volta ao              Concluída
                                  último marco) ──nova tentativa──▶ Ativa     ──▶ prêmio entregue
```

| Peça | O que é |
|---|---|
| **Missão** | Unidade com requisitos, objetivos, prêmios e tipo |
| **Etapa (marco)** | Parte da missão que, uma vez vencida, fica salva. Exemplo: a perseguição da Ururu em MAIN-SUB-PREP-01 |
| **Objetivo** | O que precisa acontecer: vencer, coletar, interagir, sobreviver, acertar, percorrer |
| **Prêmio** | SP, item, disponibilização de capacidade. Cada personagem recebe o prêmio principal uma vez (M09-09B) |
| **Marco de era pessoal** | Ponto da campanha que conta como "o personagem chegou à era X". Usado pelos portões Z2 e Z6 do [mapa de Zanpakutōs](../planejamento/mapa-zanpakutos-por-era-2026-12-18.md) |

## 8. Regras principais

- **Q1 — O servidor decide.** Início, progresso, conclusão e prêmio só acontecem no servidor (já é assim no código).
- **Q2 — Prêmio principal único por personagem** (M09-09B). Repetir ou ajudar não paga de novo.
- **Q3 — Disponibilizar não é comprar.** Prêmios de capacidade só **disponibilizam** a compra com SP. Segue da D3 da [auditoria P0](../planejamento/auditoria-p0-progressao-2026-12-18.md); a D5 (decidida em 18/12/2026) aplica isso a `SkillReward` e `TransformationReward`. Saves antigos continuam lendo.
- **Q4 — Missão não inicia sozinha.** O início é sempre deliberado, pelo NPC ou pelo painel (M13-01A/02A). Concluir uma missão não dispara a seguinte nem muda a era de todos.
- **Q5 — Conclusão não se perde.** Desconectar, morrer ou mudar de dimensão não apaga etapas vencidas.

## 9. Integrações

| Módulo | Entrada | Saída |
|---|---|---|
| M03 | Eras e separação entre mundo e personagem | Marco de era pessoal |
| M05 / orçamento de SP | Valores de SP por missão (seção 4.1 do orçamento) | Entrega do SP |
| M07 | Provas de Shikai e Bankai (M07-02A), recuperação de perdas | Tipos Prova e Recuperação |
| M08 | NPC que oferece e recebe | Requisito de NPC presente |
| M09 | Encontros, prêmio único (M09-09B) | Objetivo de vencer, crédito |
| M13 | Catálogo das 28 missões do Substituto e da Soul Society | Execução |
| M14 | — | Estados para o diário, bússola, marcadores e toasts |
| M15 | Party, era do servidor, catch-up | Crédito no co-op |

## 10. Conteúdo e cobertura

### 10.1. O que já existe no código

| Peça | Estado | Onde |
|---|---|---|
| Estados `NOT_STARTED`, `ACCEPTED`, `SUCCESS`, `FAILED` | Existe | `QuestStatus` |
| Tipos `SAGA` e `SIDEQUEST` | Existe | `QuestType` |
| Requisitos: missão concluída, skill, raça, com E/OU | Existe | `QuestPrerequisites` |
| Objetivos `KILL`, `ITEM` e `STORY` (interagir, perseguição, acerto, expedição, esfera e lançamento, rota, circuito) | Existe | `objectives/` |
| Prêmios `TPS` (SP), `SKILL`, `TRANSFORMATION`, `ITEM` | Existe; **nenhuma missão do catálogo usa** | `rewards/` |
| Prêmio **resgatado à mão** no diário, um por vez ou todos | Existe | `QuestService.claimReward` |
| Início do encontro pelo NPC a até 48 blocos, com criação dos inimigos | Existe | `StoryQuestService` |
| Morte durante a missão → `FAILED` | Existe | `QuestEvents` |
| Etapas salvas dentro da missão (checkpoint) | **Não existe** de forma geral (só casos como a abertura da Rukia) | |
| Party e crédito compartilhado | **Não existe** | |
| Missão repetível com prêmio próprio (ordens, A1) | Parcial: existe `canRepeat`, sem tipo próprio | `QuestProgress` |
| Marco de era pessoal | **Não existe** | |

### 10.2. Tipos de missão propostos

| Tipo | Prêmio | Repetível | Fatia vertical? |
|---|---|---|---|
| **Campanha** (hoje `SAGA`) | SP do orçamento + disponibilizações | Não | Sim |
| **Ordem do Denreishinki** (A1) | SP repetível, cerca de metade do SP por hora da campanha (O-D1) | Sim | Sim, pelo menos uma |
| **Prova** (Shikai, Bankai e outras de M07) | Disponibiliza a forma para compra | Até passar | Sim (primeira Shikai) |
| **Recuperação** (M14-03B) | Devolve a capacidade comprometida | Até concluir | Não |
| **Secundária** (hoje `SIDEQUEST`; fillers e laterais) | Própria | Conforme a ficha | Não |

### 10.3. Amostra mínima para validar

1. MAIN-SUB-01 a 08 e PREP-01 entregando o SP do orçamento.
2. MAIN-SUB-PREP-01 com duas etapas: perder para o Urahara não refaz a Ururu.
3. Uma ordem do Denreishinki repetível.
4. A prova da primeira Shikai.
5. Dois jogadores em co-op concluindo MAIN-SUB-07 (Renji), cada um recebendo o próprio prêmio uma vez.

## 11. Visão completa

- Encontros instanciados para rever lutas passadas (M03 e M15).
- Catch-up para quem entra num servidor adiantado.
- Escolhas de party com votação.
- Missões raciais e fillers (M13, adiados).

## 12. Decisões abertas — primeiro bloco

### M12-01A — Falhar e tentar de novo

| Opção | Como funciona |
|---|---|
| **A. Volta ao último marco (recomendado)** | Morrer ou perder deixa a missão como falhou, mas as etapas vencidas ficam salvas. A nova tentativa começa pelo NPC ou pelo painel, na etapa que faltava. É o que o M13 já pede ("nova tentativa não repete Renji concluído") |
| B. Recomeça do zero | Mais simples, mas repete lutas já vencidas |
| C. Sem falha | A missão fica ativa até vencer; morrer só encerra o encontro. Menos peso, e o diário nunca mostra "falhou" |

**`DECIDIDO` em 18/12/2026:** opção A, "Volta ao último marco".

### M12-01B — Entrega do prêmio

| Opção | Como funciona |
|---|---|
| **A. Automática na conclusão (recomendado)** | O SP e as disponibilizações entram na hora, com o aviso na tela. O diário guarda o histórico. Garante a O-D1: ninguém fica sem SP por esquecer de resgatar |
| B. Resgatar no diário | Como é hoje. Dá um momento de recompensa, mas é fácil esquecer, e o SP fica parado |

**`DECIDIDO` em 18/12/2026:** opção B, "Resgatar no diário", mantendo o momento de recompensa.

Para não quebrar a garantia de SP da O-D1, o M14 mostra o prêmio pendente sem deixar esquecer:
- um sinal no HUD e no ícone do diário enquanto houver prêmio a resgatar;
- o aviso de conclusão já diz "prêmio disponível no diário";
- a tela de caminho conta o SP pendente separado do SP disponível.

O prêmio não expira.

### M12-01C — Crédito no co-op

| Opção | Como funciona |
|---|---|
| **A. Compartilhado para quem participa (recomendado)** | Quem está na party, tem a mesma missão ativa e participa do encontro avança junto. Cada um recebe o próprio prêmio uma vez. Quem já concluiu pode ajudar, mas não recebe o prêmio principal de novo |
| B. Só quem iniciou | Os outros ajudam sem avançar. Cada um precisa repetir a missão sozinho |
| C. Sem co-op agora | Missões só solo até o M15. Contradiz a decisão "co-op PvE primeiro" |

**`DECIDIDO` em 18/12/2026:** opção A, "Quem participa". O M15 define o que conta como participar e a distância válida.

### M12-01D — Qual era vale para os portões de poder

O mapa de Zanpakutōs prende Shikai e Bankai à era (Z2) e põe a Bankai na era 05 ou depois (Z6). O M03 separa a era do mundo do progresso do personagem, e deixou para o M15 quem avança a era do servidor.

| Opção | Como funciona |
|---|---|
| **A. Progresso pessoal (recomendado)** | Conta a campanha do próprio personagem: chegar ao marco da era 05 libera a Bankai para **ele**. Quem entra depois num servidor adiantado não ganha poder sem jogar. Não depende da regra do M15 |
| B. Era do servidor | Quando o mundo chega à era 05, todos podem. Quem chega tarde pula etapas de poder |

**`DECIDIDO` em 18/12/2026:** opção A, "Progresso pessoal". Vale para Z2, Z6 e para o mínimo da era 05 das outras raças. A era do mundo continua com o M15.

**Tipos de missão (seção 10.2):** proposta que fica valendo, salvo objeção.

### M12-02 — Ordens do Denreishinki e isca de Hollow — `DECIDIDO` em 20/12/2026

Implementado em 22/12/2026 (andamento na seção 5 da [revisão consolidada](../planejamento/revisao-consolidada-2026-12-18.md)). Ficha: [sistema do Denreishinki](../planejamento/denreishinki-sistema-2026-12-20.md). Resumo:
- Tipos da era 01: Purificação, Resgate de alma Plus, Matilha, Hollow em fuga e "já resolvida" (rara).
- Ordens chegam sozinhas (~8–12 min) e a pedido (espera ~3 min), no máximo 2 pendentes; expiram sem punição.
- Acontecem ao redor do jogador, a 48–160 blocos, preferindo pontos de interesse.
- SP: metade do SP por hora da campanha; −25% por repetição do mesmo tipo (mínimo 40%); metade depois de 6 ordens no dia; nunca exigidas pela campanha.
- Isca (A3): depois da MAIN-SUB-06A, trocada com o Urahara por fragmentos de máscara; ondas por ~60 s; Menos possível a partir do Normal, com aviso.
- Ordens são procedurais e ficam fora do `story_catalog` (modelos em `data/bleachmod/orders/`).

## 13. Critérios de aceitação

- As missões do arco Substituto entregam exatamente o SP do orçamento, uma vez por personagem, e o prêmio pendente fica sempre sinalizado até ser resgatado.
- Morrer na etapa do Urahara não obriga a refazer a da Ururu.
- Dois jogadores em co-op concluem o mesmo encontro, e cada um recebe o próprio prêmio uma única vez.
- Nenhum prêmio de capacidade entrega a compra direto (Q3).
- O diário e o HUD mostram o estado correto em todos os casos acima (M14).

## 14. Impacto técnico conhecido

- `QuestService.claimReward`: continua manual (M12-01B); o HUD e o diário ganham o sinal de prêmio pendente (M14).
- `QuestProgress`: ganha etapas salvas (M12-01A).
- `QuestType`: ganha os tipos da seção 10.2.
- `rewards/SkillReward` e `TransformationReward`: passam a disponibilizar (Q3, D5).
- `story_catalog.json`: recebe os prêmios de SP.
- Novo: crédito de party e marco de era pessoal.
- GameTests já existentes para quests (`StoryQuestGameTests`, `QuestNavigationGameTests`, `P0RukiaPersistenceGameTests`) servem de base.

## 15. Próximos passos

1. Usuário decide M12-01A a D.
2. Fase 1.4: código da fatia vertical — economia de SP, prêmios das missões, compra por slot, tela de caminho e o Shunpo de ponta a ponta.
