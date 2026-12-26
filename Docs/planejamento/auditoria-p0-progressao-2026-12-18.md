# Auditoria P0 — progressão: código atual × GDD — 18/12/2026

Passo 1.1 da fase de fundações ([diagnóstico e direção](diagnostico-e-direcao-2026-12-18.md)).

- **Só leitura:** nenhum código, save ou dado foi alterado.
- **Base:** branch `claude/trusting-mccarthy-ntn87h`, idêntica à `main` no código (`38b315cd`).
- **Design comparado:**
  - [M02](../game-design/02-trilhas-de-progressao.md): PRG-01 a PRG-08, regras contra grind vazio.
  - [M05](../game-design/05-atributos-e-recursos.md): M05-01, M05-01C, REV-SP-01/02, M05-M01, REV-M02-01 a 05.

## 1. Achados principais

1. **No jogo normal não existe nenhuma fonte de Spiritual Points (SP).**
   - A única entrada de SP fora de comandos de teste é a recompensa `TPS` de quest (`TpsReward`).
   - As 28 missões de `story_catalog.json` não têm recompensa nenhuma, por decisão de 29/10 ("o roteiro ainda não define recompensas").
   - Consequência: atributos, compra de Shikai/Bankai e compra do Shunpo são **inalcançáveis sem comando de operador**.
2. **O jogador não tem como obter uma Zanpakutō canônica.**
   - `CharacterData.bindZanpakuto` só é chamado por comandos de dev e sequências de QA.
   - Na criação, o Shinigami fica com a Asauchi, que não tem técnicas.
   - O RAC-20 diz que os poderes canônicos vêm de questlines, e essas questlines não existem.
3. **O Vollständig do Quincy também só sai por comando** (`grantVollstandig`, só em `DevCommandTree`).
4. **Os atributos do código não batem com o M05.**
   - O código tem 7 ranks comprados: Zanjutsu, Hakuda, Kidō, Vitalidade, Resistência, Reserva e Controle.
   - O M05 define 5 atributos universais: **Potência**, Vitalidade, Resistência, Reserva e Controle.
   - Zanjutsu, Hakuda e Kidō são **disciplinas** (M02/T3), que avançam por aquisição e Mastery, sem rank comprado (REV-M02-02).
5. **O progresso integrado do M05-01C não existe.** No GDD, SP (fonte principal) e prática (secundária) alimentam a mesma barra até o próximo ponto. No código, o atributo só sobe por compra.
6. **Duas recompensas de quest contornam as regras.**
   - `TransformationReward` grava Mastery direto e fixa a identidade Ryūjin, violando M05-M01 e RAC-20.
   - `SkillReward` dá nível de skill sem compra (REV-SP-02).
   - Nenhuma das duas está no catálogo atual, mas o parser aceita, e saves antigos podem conter.
7. **A prática está certa.** O `MasteryPracticeService` é autoritativo no servidor, tem intervalo global e por alvo, ignora o modo de teste e não dá XP passivo. Bate com M05-M01 e com as regras contra grind.
8. **O Shunpo já é o modelo completo do PRG-06:**
   - um mentor (Yoruichi, a até 6 blocos) disponibiliza;
   - a prática (3 esquivas) é requisito;
   - SP compra (100);
   - a Mastery fica em `hoho/shunpo`.

   Só falta a fonte de SP.

## 2. Matriz — atributos

| Campo atual (`AttributeData`) | Uso no código | Regra desejada (M05) | Migração proposta |
|---|---|---|---|
| `zanjutsu` | Dano armado (`CombatEvents`) | Componente de **Potência** + disciplina Zanjutsu (Mastery) | Converter o SP investido (ver 2.1) |
| `hakuda` | Dano desarmado (`CombatEvents`) | Componente de **Potência** + disciplina Hakuda (Mastery) | Converter o SP investido |
| `kidou` | Comprável; nenhum consumidor encontrado fora da UI e do BP | Componente de **Potência** + disciplina Kidō (Mastery) | Converter o SP investido |
| `vitality` | Vida máxima (`ProgressionService.applyVitality`), HUD | Vitalidade | Direto, mesmo valor |
| `resistance` | Stamina máxima e mitigação | Resistência | Direto |
| `reserve` | Reiatsu máximo (+20 por rank) | Reserva | Direto |
| `control` | `TickHandler` (eficiência) | Controle | Direto |
| — | — | Progresso fracionário até o próximo ponto (M05-01C) | Campo novo `progress` por atributo, começando em 0 |
| `power` (legado da v2) | Já migrado para `zanjutsu` | — | Manter a leitura legada |

**Custo atual:** `100 × (nível + 1)` SP por rank, até 1.000.000. É provisório; o M05 deixa as fórmulas para depois.

### 2.1 Conversão Zanjutsu/Hakuda/Kidō → Potência

O custo cresce a cada rank: gastar N ranks custa `100 × N(N+1)/2`. Por isso, **somar os níveis não preserva o SP investido**. Duas opções:

| Opção | Como funciona | Efeito |
|---|---|---|
| **A. Preservar o SP investido** (recomendada) | Soma o SP gasto nos três, compra a maior Potência que esse total paga e devolve o resto como SP | Ninguém perde investimento; a build vira só Potência |
| B. Maior dos três | Potência = maior nível; o SP dos outros dois é devolvido | Simples, mas devolve muito SP de uma vez |

Exemplo da opção A com Zanjutsu 3 (600 SP), Hakuda 2 (300) e Kidō 0: total de 900 SP. Potência 3 custa 600 e Potência 4 custa 1.000. Resultado: **Potência 3 e 300 SP devolvidos**.

### 2.2 Diferença entre armado e desarmado depois da migração

Hoje Zanjutsu e Hakuda separam o dano com e sem arma. No M05/M06, a Potência é universal e a diferença vem das **disciplinas** (Mastery por prática e técnicas). O código já tem o embrião: `CharacterData.setMastery("hoho", "shunpo", …)`.

Proposta: registrar a Mastery de disciplina para `zanjutsu`, `hakuda`, `hoho` e `kido`, alimentada pelo mesmo `MasteryPracticeService`. O bônus de dano fica moderado: o M05 diz que Mastery não substitui Potência.

## 3. Matriz — Spiritual Points

| Aspecto | Hoje | GDD | Lacuna |
|---|---|---|---|
| Armazenamento | `ResourcesData.trainingPoints` (float, até 1.000.000) | Moeda universal (PRG-03) | OK |
| Fontes | Só `TpsReward` e comandos | Quests, mentores, minigames, mobs próprios e espaços de treino (PRG-04) | **Nenhuma fonte em jogo** |
| Gastos | Atributos, `zanpakuto` (200/500) e `shunpo` (100) | Atributos, skills e transformações (REV-SP-02) | Técnicas por slot e Kidō sem compra (ver 4) |
| Proteção contra grind | — | Retorno decrescente e recompensa ligada à ameaça (M02) | Precisa nascer junto com as fontes |

## 4. Matriz — skills, formas e técnicas

| Item | Hoje | GDD | Lacuna ou proposta |
|---|---|---|---|
| Identidade da Zanpakutō | `bindZanpakuto` só por comando | Questline do personagem canônico (RAC-20) | **Bloqueio de conteúdo:** a fatia vertical precisa de uma rota jogável para ao menos uma Zanpakutō |
| Descobrir Shikai | Mastery selada ≥ 20 (`TechniqueProgression`, provisório) | Revelação + vínculo + prova (M07, PRG-06) | Manter o gatilho por prática como provisório até a ficha do M07 |
| Comprar Shikai/Bankai | Skill `zanpakuto` nível 1/2 por 200/500 SP, exige a forma descoberta | Transformação comprada com SP após os requisitos (REV-SP-02) | Bate com o GDD |
| Descobrir Bankai | Mastery de Shikai ≥ 25 | Prova própria (M07) | Provisório |
| Técnicas por slot (1–4) | Liberadas de graça quando a Mastery da forma chega ao requisito | Skills compradas com SP depois de disponíveis (REV-SP-02) | **Decisão D3** |
| Shunpo | Yoruichi + 3 esquivas + 100 SP | PRG-06 | Modelo pronto |
| Quincy: técnicas e Vollständig | Prática por slot (`QuincyData`); Vollständig por comando | Mesmo contrato (PRG-07) | Sem compra e sem rota jogável |
| `SkillReward` | Dá nível direto | Compra com SP | Restringir a "disponibilizar" ou remover |
| `TransformationReward` | Grava Mastery e Ryūjin fixa | Mastery não comprável nem concedida (M05-M01) | Restringir a "revelar forma", sem Mastery e sem identidade fixa |

## 5. Matriz — Mastery

| Aspecto | Hoje | GDD | Situação |
|---|---|---|---|
| Ganho por prática | Servidor, intenção de combate, intervalo de 20 ticks global e 100 por alvo, até 128 alvos | Prática válida, sem AFK (M05-M01, M02) | OK |
| Alvos válidos | `Enemy` ou jogador permitido; sem ganho em modo de teste | Inimigos relevantes | OK; rever mobs vanilla na política do Denreishinki |
| Mastery passiva | Campo `passiveMasteryEveryFiveSeconds` existe e é lido pelo registro, sem chamada de concessão encontrada | Proibida | Remover o campo ou garantir que é sempre 0 |
| Concessão por recompensa | `TransformationReward` | Proibida | Ver seção 4 |
| Disciplinas | Só `hoho/shunpo` | Zanjutsu, Hakuda, Hohō, Kidō | Ampliar (2.2) |

## 6. Plano de migração do save (schema 9 → 10)

1. **Leitura:** se `schemaVersion < 10` e houver `zanjutsu`, `hakuda` ou `kidou`, aplicar a conversão escolhida (2.1).
2. **Backup:** guardar os valores antigos em `attributes.legacy_v9` (somente leitura) para auditoria e eventual reversão.
3. **SP devolvido:** somado a `trainingPoints`, respeitando o teto de 1.000.000. Se passar do teto, o excesso vai para o backup e é registrado em log.
4. **Escrita:** gravar os 5 atributos, o `progress` por atributo e `schemaVersion = 10`.
5. **Idempotência:** ler um save v10 não reaplica a conversão.
6. **Rede e UI:** atualizar `PurchaseAttributeC2S`, `StatusScreen`, HUD e as chaves de tradução para os 5 atributos.

### GameTests propostos

| Teste | Verifica |
|---|---|
| `legacyV9AttributesConvertPreservingSpentPoints` | Zanjutsu 3, Hakuda 2, Kidō 0 → Potência 3 + 300 SP; Vitalidade, Resistência, Reserva e Controle intactos |
| `migrationIsIdempotentAcrossRelog` | Salvar, recarregar e salvar de novo não altera valores nem SP |
| `legacyBackupKeptReadOnly` | `legacy_v9` presente e inalterado depois de compras novas |
| `refundRespectsPointCap` | Devolução acima do teto não gera SP inválido |
| `vitalityHealthUnchangedAfterMigration` | Vida máxima igual antes e depois |
| `shunpoPurchaseSurvivesRelog` | Mentor + esquivas + SP → Shunpo comprado continua comprado depois de sair e voltar |

## 7. Decisões para o usuário

| # | Decisão | Opções | Recomendação |
|---|---|---|---|
| D1 | Converter Zanjutsu/Hakuda/Kidō em Potência | A (preservar SP) · B (maior dos três) | **A** |
| D2 | Primeira fonte de SP em jogo | Recompensa fixa por missão da campanha · mentores/treinos · Denreishinki | **Missões da campanha primeiro** (fonte previsível, PRG-04), com valores provisórios. Denreishinki entra na fatia vertical com as proteções contra grind |
| D3 | Técnicas por slot: compradas com SP ou liberadas pela Mastery | Compra com SP após a Mastery disponibilizar (REV-SP-02) · manter grátis | **Compra com SP** |
| D4 | Como o jogador obtém a primeira Zanpakutō canônica na fatia vertical | Questline curta de uma Zanpakutō · adiar | **Questline curta** de uma Zanpakutō, escolhida por você, dentro do arco Substituto ou logo depois |
| D5 | Destino de `SkillReward` e `TransformationReward` | Restringir a "disponibilizar/revelar" · remover | **Restringir**, mantendo a leitura de saves antigos |

### Respostas do usuário — 18/12/2026

- **D1 — decidida: estilos por raça.** O usuário prefere **manter os estilos** em vez de uma Potência única. Argumento: com só Potência, o personagem ficaria forte em tudo ao mesmo tempo, e a especialização perderia sentido. Modelo aprovado: **4 bases comuns** (Vitalidade, Resistência, Reserva, Controle) e **estilos próprios de cada raça** (Shinigami: Zanjutsu, Hakuda, Kidō e, mais tarde, Hohō, formando o Zankensōki). Registrado no GDD como **REV-ATR-01** ([M05](../game-design/05-atributos-e-recursos.md)). **Não há migração de atributos** nos saves atuais.
- **D2 — decidida:** a primeira fonte de SP são as **missões da campanha**, com valores provisórios.
- **D3 — decidida:** **a Mastery disponibiliza e o SP compra** as técnicas por slot. Cuidado pedido pelo usuário: as fontes não podem dar SP de menos. É preciso um **orçamento da economia de SP** que liste todos os gastos (atributos, estilos, formas, técnicas, Shunpo, Kidō e futuros) contra todas as fontes.
- **D4 — reformulada:** cada Zanpakutō canônica ganha sua questline **no momento da história em que faz sentido liberá-la**. Isso vale para todas, inclusive as que ainda não estão no mod. Próxima entrega: um mapa Zanpakutō → arco → motivo narrativo.
- **D5 — decidida em 18/12/2026:** "Só disponibilizar". `SkillReward` e `TransformationReward` passam a disponibilizar a compra com SP, e saves antigos que já receberam algo continuam com ele.

## 8. Próximo passo sugerido

> **Atualização de 18/12/2026:** o Shunpo foi para a era 02 (R-2 da [revisão consolidada](revisao-consolidada-2026-12-18.md)), e a prova da fase 1.4 passou a ser a primeira Zanpakutō. O texto abaixo fica como registro.

Depois das decisões, o passo **1.4** pode usar o Shunpo como **primeira fatia completa**: a missão dá SP → Yoruichi disponibiliza → as esquivas contam → o jogador compra → a Mastery cresce → tudo aparece na **tela de caminho (A2)**. Isso prova o contrato do PRG-06 de ponta a ponta com código que já existe. Os GameTests acima entram no mesmo pacote. Não há migração para 5 atributos, porque a D1 manteve os estilos.
