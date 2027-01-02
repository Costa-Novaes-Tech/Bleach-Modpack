# Orçamento da economia de SP — PROPOSTA — 18/12/2026

Pedido do usuário (D3 da [auditoria P0](auditoria-p0-progressao-2026-12-18.md)): "só tomar cuidado com a quantidade de SP dada pelas fontes não for insuficiente, pensar onde mais o SP será ou é utilizado".

**Estado:** O-D1, O-D2, Z-D7 e Z-D8 decididos em 18/12/2026. Todos os números continuam provisórios e serão calibrados em playtest. Nenhuma regra `DECIDIDO` do GDD foi alterada.

> **Revisão de 26/12/2026:** a Bankai agora vem em duas etapas. A forma e as técnicas 1 e 2 abrem no arco 5 para **todas** as Zanpakutōs, a técnica 3 no arco 6, e a técnica máxima no arco em que a obra mostra a forma completa (Ryūjin 7, Senbonzakura 8, as demais 9). Onde este documento manda esperar o arco 7 ou 9 pela Bankai, leia "pela técnica máxima". Fonte: [curva de poder](curva-de-poder-2026-12-26.md).
>
> Os atributos passaram a ser comprados em pontos, com preço e teto novos: ver o [sistema de SP](sistema-sp-2026-12-26.md).

**Regras de base, já decididas:**
- **REV-SP-01/02:** o SP compra atributos, skills e transformações.
- **M05-M01:** Mastery nunca é comprada.
- **M09-09B:** cada personagem recebe o prêmio principal de cada missão de campanha uma única vez. Atividades declaradas repetíveis podem ter SP próprio.
- **D1:** estilos por raça.
- **D2:** a primeira fonte de SP são as missões.
- **D3:** a Mastery disponibiliza e o SP compra.

## 1. Lição dos outros mods

O usuário reclamou de dois mods pelo mesmo problema: progressão presa a grind.
- **Block Clover:** as missões davam pouca XP, e foi preciso caçar bandidos, javalis e lobos até o nível 10.
- **Tensura:** a evolução só vinha matando e subindo EP, por mais de 2 horas.

Por isso este orçamento parte de uma garantia: **quem joga a campanha nunca fica travado por falta de SP.**

## 2. Onde o SP é gasto

### 2.1. O que já existe no código

| Gasto | Preço atual | Onde está | Observação |
|---|---|---|---|
| Atributo (7: Zanjutsu, Hakuda, Kidō, Vitalidade, Resistência, Reserva, Controle) | `100 × (nível + 1)` por nível, sem teto de nível | `AttributeData.cost` | É o único gasto infinito. Subir os 7 por igual até o nível L custa `350 × L × (L+1)` |
| Shunpo | 100 | `ProgressionService.purchaseSkill` | Modelo completo do PRG-06: Yoruichi a até 6 blocos e 3 esquivas |
| Shikai (skill `zanpakuto` nível 1) | 200 | `SkillsData.skillCostForNextLevel` | Exige forma descoberta |
| Bankai (skill `zanpakuto` nível 2) | 500 | idem | idem |
| Skill `zanpakuto` nível 3 | 1000 | idem | **Sem uso definido** |
| Técnicas por slot | **Grátis** | `TechniqueProgression.unlockEligible` | Hoje a Mastery libera direto. A D3 pede compra |

**Dois problemas no código:**
1. **A compra de Shikai e Bankai é do personagem, não da Zanpakutō.** Quem trocar de Zanpakutō (Z-D2) ganha a Shikai da nova de graça. O preço precisa ser por Zanpakutō.
2. **As técnicas não custam nada**, o que contraria a D3.

### 2.2. O que ainda vai existir

| Gasto | Quando aparece | Nota |
|---|---|---|
| Técnicas de slot: 4 por forma (selada, Shikai, Bankai), 12 por Zanpakutō | A partir da escolha no Mundo Interior (fim do arco 01, híbrido C de 19/12) | A Mastery abre os slots com 0/20/40/60 |
| Kidō: Hadō e Bakudō | Era 02 em diante | Ainda não existe catálogo. O atributo Kidō não tem uso em gameplay hoje |
| Técnicas de Hakuda: 4 slots na postura de mãos livres (REV-CMB-01) | Era 02 em diante | Mesma lógica de compra por slot das técnicas da Zanpakutō |
| Hohō além do Shunpo; Shunkō | Eras 02 e 05 | Shunkō depende da Soi Fon e da Yoruichi |
| Nova Zanpakutō principal (troca, Z-D2) | Quando a troca por processo existir (19/12: a escolha inicial é única e as janelas por dono deixaram de existir) | É preciso recomprar o kit da nova Zanpakutō. As compras da antiga ficam guardadas |
| Outras raças: evoluções Hollow, Blut, Hirenkyaku, Vollständig, Fullbring, híbridos | Conforme o M07 | Mesma regra de orçamento (seção 6) |

### 2.3. O que nunca custa SP

Ficam fora pelo REV-SP-02 e pelo M11-01A:
- Mastery;
- uso de técnica (cada uso gasta Energia ou Stamina);
- recompra depois de morte, desconexão ou fim de forma;
- comércio material.

## 3. Preços propostos

| Item | Proposta | Motivo |
|---|---|---|
| Atributos | **Manter** `100 × (nível + 1)` | Curva crescente e simples. Funciona como gasto infinito para quem quer especializar |
| Shunpo | **Manter** 100 | Funciona como compra-tutorial |
| Técnicas da forma selada (slots 1–4) | 40 / 60 / 80 / 100 | Baratas: são as primeiras compras do kit |
| Shikai (forma) | 200, **por Zanpakutō** | Mantém o valor e corrige o problema 1 |
| Técnicas da Shikai (slots 1–4) | 80 / 120 / 160 / 200 | |
| Bankai (forma) | **≈ 10% do SP de campanha da era em que libera** (O-D2) | Na era 05, ≈ 1.100–1.200 SP. Na era 09, bem mais |
| Técnicas da Bankai (slots 1–4) | ≈ 3% / 4% / 5% / 6% do SP de campanha da mesma era | Mesma lógica: comprar continua sendo uma decisão de peso |
| Skill `zanpakuto` nível 3 | Remover ou dar uso | Ainda não tem função |

Kit completo de uma Zanpakutō sem a Bankai: 280 + 200 + 560 = **1.040 SP**.

## 4. Quanto SP cada era precisa dar

**Fórmula:** SP da campanha na era = **K**, os essenciais do kit naquela era, + **A**, o custo de subir os atributos até o nível médio que a dificuldade da campanha espera.

> **19/12/2026, M14-05D:** o SP da campanha é o mesmo em todas as dificuldades de missão (Fácil, Normal, Difícil, Infernal). A dificuldade maior dá itens, materiais, personalização e selos, nunca SP extra. A conta acima usa o Normal.

As atividades repetíveis (ordens do Denreishinki, isca Hollow, treinos) **não entram na garantia**. Elas servem para:
- especializar acima da média;
- trocar de Zanpakutō;
- alcançar amigos no co-op.

Para não virar a melhor forma de progredir, os repetíveis rendem **cerca de metade do SP por hora** que a campanha rende.

### 4.1. Eras com catálogo de missões (fatia vertical e seguinte)

| Era | Essenciais do kit (K) | Atributos (A) | Total da campanha | Missões | Média por missão |
|---|---|---|---|---|---|
| 00 Limiar | — | 3 níveis para ensinar a comprar | **300** | prólogo | — |
| 01 Substituto | 2 técnicas seladas 100 + Shikai 200 + 1 técnica da Shikai 80 = **380** | Nível médio 2 (`350 × 2 × 3` = 2.100), menos os 300 da era 00 = **1.800** | **≈ 2.200** | 10 | ≈ 220 |
| 02 Soul Society | Shunpo 100 (com a Yoruichi, R-2) + 3 técnicas da Shikai (480) + Kidō básico, ~3 feitiços (≈ 300) = **≈ 900** | Do nível 2 ao 4: **4.900** | **≈ 5.800** | 18 | ≈ 320 |

**Distribuição dentro da era:** a missão não paga média fixa. Missões de chefe e de marco pagam mais, como MAIN-SUB-05 (Grand Fisher), MAIN-SUB-07 (Renji) e MAIN-SUB-PREP-01. A soma da era é o que precisa bater.

**Equilíbrio entre as Zanpakutōs da primeira janela:** quem escolhe Senbonzakura ou Sode no Shirayuki ainda não tem Shikai na era 01 (Z2). Esse jogador gasta os mesmos ~280 SP nas técnicas seladas 3 e 4. Em SP, todas as escolhas custam o mesmo.

### 4.2. Eras 03 a 10

Ainda não têm catálogo de missões. Fica a meta, para calibrar quando os arcos forem escritos:

| Era | Nível médio esperado dos atributos | Custo acumulado de atributos (7 por igual) |
|---|---|---|
| 03 | 5 | 10.500 |
| 04 | 6 | 14.700 |
| 05 | 8 | 25.200 |
| 06 | 9 | 31.500 |
| 07 | 11 | 46.200 |
| 08 | 13 | 63.700 |
| 09 | 15 | 84.000 |
| 10 | 17 | 107.100 |

A curva é quadrática, então a renda das eras finais precisa crescer junto. A meta de cada era continua sendo K + A.

## 5. O problema da Bankai: assimetria entre escolhas

Com o Z2 sozinho, antes do mínimo da era 05, cada Zanpakutō liberaria a Bankai do jogador numa era diferente:

| Bankai do jogador disponível | Zanpakutōs |
|---|---|
| Era 02 | Senbonzakura, Zabimaru, Hyōrinmaru, Tenken, Ashisogi Jizō, Suzumushi |
| Era 03 | Hōzukimaru |
| Era 05 | Suzumebachi, Tachikaze, Shinsō |
| Era 07 | Ryūjin Jakka |
| Era 08 | Sode no Shirayuki, Minazuki, Kinshara |
| Era 09 | Benihime, Nozarashi, Katen Kyōkotsu |

No co-op, um amigo com Senbonzakura teria Bankai na Soul Society, e o outro, com Benihime, só na Guerra de Sangue. São sete eras de diferença.

**Decidido (Z-D8, princípio Z6 do mapa):**
- **Mínimo global na era 05:** nenhuma Bankai de jogador antes da Batalha por Karakura, mesmo que a obra a mostre antes. O Z2 continua valendo como portão adicional para quem a obra mostra mais tarde.
- **Compensação na Shikai** para os kits de Bankai tardia (Benihime, Nozarashi, Ryūjin, Sode no Shirayuki): por exemplo, técnicas de Shikai mais fortes ou mais versáteis.

Com o mínimo na era 05, o preço da Bankai é medido pela renda da era em que ela abre (O-D2). Assim, a Bankai da Benihime na era 09 custa mais SP que a da Senbonzakura na era 05, mas o **esforço** é o mesmo: cerca de 10% da renda daquela era.

## 6. Regra para as outras raças

Os essenciais (K) de cada raça, em cada era, devem ficar a **±15% dos essenciais do Shinigami**. O nível médio de atributos (A) é igual para todas as raças, porque a dificuldade da campanha é a mesma. Isso evita que uma raça fique para trás em SP, como no sorteio de raça e grimório do Block Clover.

### 6.1. Mínimo da era 05 nas outras raças (Z-D8)

Pedido do usuário: aplicar às outras raças "não exatamente igual mas no que for plausível e tenha propósito". O propósito do mínimo é evitar que a **forma-ápice** chegue muito cedo para uns e muito tarde para outros. Por isso ele só se aplica onde esse risco existe.

| Raça | Forma-ápice | Quando a obra mostra | Proposta | Por quê |
|---|---|---|---|---|
| Shinigami | Bankai | Eras 02 a 09 | **Mínimo na era 05** + compensação na Shikai | Decidido |
| Hollow | Vasto Lorde | Hueco Mundo (era 04) | **Mínimo na era 05** | Mesmo papel da Bankai: o topo da evolução. Gillian e Adjuchas seguem a predação e os marcos do M07-04 |
| Hollow → Arrancar | Resurrección | Eras 03 a 05 | **Sem mínimo extra** para a Resurrección. Formas de topo, como uma segunda etapa, ficam na era 05 ou depois | A Resurrección é a liberação principal do Arrancar, mais perto da Shikai que da Bankai |
| Quincy | Vollständig | Era 07 | **Nada a fazer:** a obra já a coloca depois da era 05. Compensar com um kit forte antes dela (Heilig Pfeil, Hirenkyaku, Blut) | Mesmo raciocínio dos kits de Bankai tardia |
| Quincy | Letzt Stil | Era 02 | **Exceção:** sem mínimo | Já cobra o próprio preço: ao terminar, o jogador perde o acesso Quincy (M07-08). Mesma lógica vale para o Mugetsu da Zangetsu, se ele entrar |
| Fullbringer | Fullbring completo | Era 06 | **Nada a fazer:** já é depois da era 05. Compensar antes, se a raça for jogável cedo | O Fullbring está no centro do arco do Agente Perdido |

Cada linha é proposta para a ficha da raça e só vira regra quando essa ficha for feita.

### 6.2. Grind continua valendo (RAC-24)

O RAC-24 já decidiu que grind faz parte das quatro raças e dá progresso real. A garantia da O-D1 não contraria isso. A campanha cobre o caminho principal, e o grind dá progresso **além** dele: especialização, troca de Zanpakutō, kits alternativos e co-op.

## 7. O que muda no código (depois das decisões)

1. **Prêmios de SP nas missões:** `TpsReward` no `story_catalog.json` com os valores da seção 4.1. Isso é só dado, sem código novo.
2. **Compra de técnica por slot:** `unlockEligible` passa a só *disponibilizar*, e `ProgressionService` ganha a compra por slot (D3).
3. **Compra de Shikai e Bankai por Zanpakutō:** corrige o problema 1. O save precisa migrar: as compras atuais passam para a Zanpakutō ativa.
4. **Tabela de preços em JSON**, para calibrar sem recompilar.
5. **Registro de SP ganho e gasto por fonte**, consultável por comando de desenvolvimento, para medir a economia em playtest.
6. **GameTest "a campanha cobre os essenciais":** concluir as missões da era 01 dá SP ≥ K + A da era.

A D5 da auditoria entra aqui: `SkillReward` e `TransformationReward` deixam de entregar a compra e passam a só disponibilizar, mantendo a leitura dos saves antigos.

## 8. Decisões do usuário — 18/12/2026

| # | Decisão | Resultado |
|---|---|---|
| O-D1 | Garantia da campanha | **A campanha cobre 100%** dos essenciais e do nível médio de atributos de cada era |
| O-D2 | Preço das formas tardias | **Proporcional à renda da era em que a forma libera** (seção 3) |
| Z-D7 | Zangetsu | Proposta do usuário: **kit que evolui por arco**, só com habilidades da Zanpakutō e descoberta da verdadeira na era 08. Detalhes no [mapa de Zanpakutōs](mapa-zanpakutos-por-era-2026-12-18.md) |
| Z-D8 | Assimetria da Bankai | **Mínimo na era 05 + compensação na Shikai**, aplicado às outras raças onde fizer sentido (seção 6.1) |
