# Denreishinki: design de sistema (ordens e isca de Hollow) — 20/12/2026

Estado: **`DECIDIDO` em 20/12/2026** (ORD-1 a ORD-6 e S1–S7, com as recomendações). Números (SP, tempos, frequência) continuam provisórios até a calibragem no jogo. Ele aprovou a frente A1 (ordens) e a A3 (isca) em 18/12/2026; este documento detalha como elas funcionam.
A parte visual e de experiência está num documento irmão: `denreishinki-visual-ux-2026-12-20.md`, feito pela sessão de design visual.
No fim, os dois viram uma ficha única no M12 e no M14.

## 1. Base canônica

Os capítulos marcados "a conferir" vieram de pesquisa com a wiki inacessível e precisam de checagem antes da ficha final.

| Obra | O que mostra | Uso no mod |
|---|---|---|
| Denreishinki da Rukia (cap. 1–2, ep. 1–2) | Aparelho de Shinigami designado ao mundo humano. Recebe ordens da Soul Society com bipe, área aproximada e horário. | O diário J já é o Denreishinki do Shinigami (M14-01B). As ordens chegam nele. |
| Ordem imprecisa ou atrasada (arco do Sado; Rukia chega e o Hollow já se foi) | O aparelho falha: área vaga, Hollow que só aparece quando ataca de novo. | A ordem dá uma área e o jogador procura pela Reiatsu. Às vezes a ordem já foi resolvida por outro, uma variação rara e sem punição. |
| Designação (chūzai) | Shinigami fixo numa cidade, patrulha aberta e sem prazo; reforços no arco Arrancar. | O jogador é o designado da área onde está. |
| Alma Plus e Corrente do Destino | A corrente corrói; quando acaba, a alma vira Hollow. | Ordem de resgate com tempo visível; Konsō como ação segurada. |
| Konsō | O cabo da Zanpakutō toca a testa e a alma passa. | Primeira ação do sistema "segurar para fazer" (fase 2). |
| Isca do Uryū (cap. ~35–42, ep. 9–12, a conferir) | Atrai Hollows a Karakura numa disputa de abates. O acúmulo chama um Menos Grande pela Garganta. | A3: isca com risco crescente e Menos no topo. A disputa de abates serve ao co-op. |
| Distintivo de Substituto (fim do arco Soul Society, a conferir) | Alarme que só o dono ouve; licença de Substituto; função oculta de vigilância, revelada bem depois. | Evolução do aparelho na era 02/03. |
| Loja do Urahara | Base de apoio e suprimentos no mundo humano. | Onde se troca material por isca e se repara ou recebe o aparelho. |

## 2. O que o código já oferece (levantamento de 20/12)

- **Reaproveita:**
  - `Quest.repeatable` e `isOrder()`;
  - a coluna Ordens do diário (`QuestTimeline.ORDERS_ID`), ligada mas vazia;
  - os prêmios em `rewards/`;
  - `MissionDifficultyService` (multiplicadores e Pacífico);
  - a navegação com distância e bússola do `TrackedQuestHud`;
  - os locais em `KarakuraSites` e `StorySite`;
  - a entrada pela Garganta do `HollowBossEntity`;
  - as variantes BRUTE, SWIFT e FLYING do Hollow;
  - `StoryMenosEntity`.
- **Falta:**
  - instâncias procedurais de ordem, com local e prazo;
  - cooldown e limite por dia;
  - um ajudante de spawn de Hollow compartilhado (hoje é privado no `QuestService` e no `StoryQuestService`);
  - percepção de Reiatsu;
  - partículas além das pétalas da Senbonzakura;
  - o item do aparelho e a party.

## 3. Proposta

### 3.1. Tipos de ordem (era 01)

| Tipo | O que acontece | Fim | Tempo típico |
|---|---|---|---|
| **Purificação** | Um Hollow numa área de ~40 blocos. O jogador encontra o Hollow pela Reiatsu, com um sinal mais forte quanto mais perto. | Abater | 3–5 min |
| **Resgate de alma Plus** | Uma Plus com a corrente corroendo e um Hollow rondando. | Proteger e fazer o Konsō. Se demorar, a Plus vira Hollow: a luta fica mais dura e o prêmio menor, mas a ordem não falha. | 3–6 min |
| **Matilha** | 3–5 Hollows de variantes diferentes atacando um ponto de interesse (vila, caminho, local de Karakura). | Abater todos | 5–8 min |
| **Hollow em fuga** | Um Hollow SWIFT que foge quando ferido. Prepara o Shunpo da era 02. | Abater antes de ele escapar | 3–5 min |
| **Ordem já resolvida** (rara, ~1 em 12) | Ao chegar, um Shinigami NPC já purificou o Hollow. | Prêmio pequeno de presença, mais uma fala | 1–2 min |

- Cada era abre tipos e inimigos novos. A era 02 em diante pode ter Rukongai, Hollows maiores e Menos raro.
- A isca (A3) não é ordem. É uma escolha do jogador (seção 3.5).

### 3.2. Ritmo

- **Ordens que chegam sozinhas:** uma oferta a cada ~8–12 min de jogo no mundo humano. Só fora de missão de combate e nunca durante uma luta.
- **Ordens a pedido:** botão "Pedir ordem" no diário, com espera de ~3 min.
- **Limites:** no máximo 2 ofertas pendentes. A oferta expira em ~5 min sem punição; o diário só registra "perdida".
- **Não perturbe:** opção para quem está construindo. As ordens continuam chegando ao diário, mas sem alarme.

### 3.3. Onde acontecem

- **Lugar:** a ordem nasce ao redor do jogador, a 48–160 blocos, em chunk carregado, terreno seco e fora d'água. Dá preferência a pontos de interesse: vilas, caminhos, locais de Karakura e a construção mais próxima do jogador. O mundo do Minecraft é a área de designação do jogador.
- **Dimensões:** nada de ordem no Dangai e nem dentro dos locais de missão. A Soul Society usa outra tabela, a partir da era 02.

### 3.4. SP e contra grind

- **Teto:** as ordens rendem cerca de metade do SP por hora da campanha, como decidido no orçamento. Na era 01 isso dá ~350 SP/h.
- **SP por tipo** (provisório): Purificação 25, Resgate 30, Matilha 40, Em fuga 30, Já resolvida 5.
- **Repetição:** cada ordem seguida do mesmo tipo rende −25% de SP, até o mínimo de 40%. Volta ao normal com outro tipo ou com uma missão da campanha.
- **Limite por dia:** depois de 6 ordens num dia de Minecraft, o SP cai pela metade. Materiais e cosméticos continuam.
- **Campanha:** nunca exige ordem. A garantia de SP da campanha (O-D1) não depende delas.
- **Prêmios além do SP:**
  - **fragmentos de máscara**, o material dos Hollows de ordem, trocados com o Urahara por iscas e itens;
  - **relatório da Soul Society**, uma contagem por tipo, com selos cosméticos.

### 3.5. Isca de Hollow (A3)

- **Liberação:** depois da MAIN-SUB-06A, a missão em que o Uryū usa a isca.
- **Como se obtém:** troca com o Urahara por fragmentos de máscara, sem moeda nova.
- **Uso:** quebrar a isca chama ondas de Hollow num raio de ~24 blocos por ~60 s. O placar conta os abates, e a disputa de abates com amigos fica para o co-op.
- **Risco crescente:** quanto mais abates, mais forte a onda. No Normal ou acima, há chance de um Menos no fim. Os sinais vêm antes: o céu racha, há som e ~10 s para fugir.
- **Contra grind:** a isca rende menos SP por abate que as ordens e tem o mesmo limite por dia.

### 3.6. Dificuldade, Pacífico e co-op

- **Dificuldade:** usa a do jogador (M14-05D/E): dano, vida e janela de reação.
- **Pacífico:** bloqueia as ordens de combate. Resgate de Plus sem Hollow pode ser exceção, e isso fica em aberto.
- **Co-op:** quem causa dano relevante perto da ordem recebe o prêmio dela uma vez. A party completa depende do M15.

### 3.7. Arquitetura proposta (para o plano de código)

- **Modelos:** `data/bleachmod/orders/*.json` define os modelos de ordem: tipo, era, inimigos, pesos e prêmio. Eles carregam no `RegistryReload` e são sincronizados com o cliente.
- **Instâncias:** a instância (local, prazo, estado) fica no capability do jogador, com schema 14 e migração leniente. Não usa o `story_catalog`, porque o catálogo é fixo e a ordem é procedural.
- **Spawn:** um `HollowSpawner` compartilhado é extraído do `QuestService` e do `StoryQuestService`, com marca de dono, dificuldade e Garganta.
- **HUD e diário:** a navegação do `TrackedQuestHud` ganha o modo "área aproximada" (quente e frio). A coluna Ordens do diário passa a mostrar as ofertas, a ordem ativa e o relatório.

## 4. Decisões para o usuário

| # | Pergunta | Opções | Recomendação |
|---|---|---|---|
| ORD-1 | Quando as ordens começam e de quem vêm? | a) Depois da M1, repassadas pela Rukia · b) Na M4, quando o Urahara entrega um Denreishinki recondicionado · c) As duas: Rukia a partir da M1, aparelho próprio na M4 | **c**. É canônico (Ichigo caça com a Rukia desde o começo) e o aparelho vira marco: na M4 ganha radar e o botão "Pedir ordem". O distintivo de Substituto, no fim da era 02, é a evolução seguinte. **`DECIDIDO` em 20/12/2026: opção c.** |
| ORD-2 | Como as ordens chegam? | Só sozinhas · Só a pedido · As duas, com "não perturbe" | **As duas.** |
| ORD-3 | Onde acontecem? | Ao redor do jogador, onde ele estiver · Só em Karakura | **Ao redor do jogador**, com preferência por pontos de interesse. Combina com a sobrevivência e a construção. |
| ORD-4 | A Plus vira Hollow se o jogador demorar? | Sim, com luta mais dura e prêmio menor · Não, só falha | **Sim.** É a obra e não pune com falha. |
| ORD-5 | Moeda da loja do Urahara | Fragmentos de máscara como troca · Moeda nova (Kan) agora · Moeda depois | **Fragmentos.** Não cria economia nova antes da hora. |
| ORD-6 | A isca pode chamar um Menos? | Sim, a partir do Normal, com aviso · Só no Difícil · Não | **Sim, a partir do Normal, com aviso.** |

### 4.1. Respostas às perguntas do visual (S1–S7) — `DECIDIDO` em 20/12/2026

| # | Pergunta | Decisão |
|---|---|---|
| ORD-2 a ORD-6 | Tabela acima | Recomendações aprovadas: as duas formas de chegada com "não perturbe"; ao redor do jogador; a Plus vira Hollow; fragmentos de máscara como troca; Menos a partir do Normal, com aviso |
| S1 | Janela em relógio do jogo ou cronômetro? | **Cronômetro** ("1:30"). Uma hora do Minecraft dura 50 s reais, então "até 13:30" não serve. O cartão mostra a hora do jogo em que a ordem chegou, como sabor |
| S2 | "Não perturbe" manual ou automático? | **Os dois:** o aviso se adia sozinho enquanto o jogador constrói (só adia, não silencia); o "não perturbe" manual, no diário, silencia o alarme até ser desligado |
| S3 | O radar do distintivo cria ordens? | **Não.** Só avisa Hollows que já existem por perto, inclusive os que nascem naturalmente |
| S4 | Pedir apoio e aliados vendo a ordem | **Fica para o M15** (party). Até lá, vale o crédito por dano relevante da seção 3.6 |
| S5 | Isca e construções; servidor | A isca e os Hollows de ordem **não quebram blocos**. A isca só chama Hollows contra quem a usou (e a party, quando existir). Uma opção de servidor desliga a isca |
| S6 | Resgate no Pacífico | **Sim, sem Hollow:** no Pacífico só aparece o resgate da Plus (corrente e Konsō), com o mesmo SP |
| S7 | Shinigami da ordem "já resolvida" | **Um Shinigami genérico** com várias falas sorteadas. Personagens com nome entram em eras futuras |

## 5. Perguntas em aberto (para calibrar no jogo)

- Os valores de SP, os tempos e a frequência são provisórios.
- A percepção espiritual (M06-11F a H) ainda não existe no código. O "quente e frio" da faixa de Reiatsu é a primeira versão dela.
