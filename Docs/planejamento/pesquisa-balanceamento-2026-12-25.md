# Pesquisa de balanceamento e animações (25/12/2026)

## A. DragonMine Z

Fonte principal: código público https://github.com/DragonMineZ/dragonminez, commit a49f3856 (mod_version 2.2.1). Wiki: https://github.com/DragonMineZ/dragonminez/wiki/Stats-and-Attributes. São os **padrões** de fábrica; servidor pode alterar por JSON.

### Atributos e classes
Seis atributos: STR (corpo a corpo), SKP (golpes com ki), RES (defesa e stamina), VIT (vida), PWR (rajadas), ENE (ki máximo). Os valores por ponto vêm da **classe**, não da raça ([ConfigManager.java:1122-1163](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/ConfigManager.java#L1122-L1163); a raça muda formas, preços de forma e passivas). Não encontrei multiplicador de atributo por raça nesse trecho.

| Classe | Inicial STR/SKP/RES/VIT/PWR/ENE | Por ponto: STR | SKP | DEF(RES) | STM(RES) | VIT | PWR | ENE |
|---|---|---|---|---|---|---|---|---|
| warrior | 10/0/5/5/0/0 | 1.4 | 1.0 | 0.24 | 1.6 | 1.8 | 0.5 | 1.5 |
| spiritualist | 0/0/0/0/10/10 | 0.3 | 0.5 | 0.156 | 0.7 | 1.4 | 1.9 | 3.7 |
| martialartist | 0/10/0/10/0/0 | 0.8 | 1.8 | 0.18 | 1.3 | 2.2 | 0.6 | 1.6 |
| berserker | 10/0/0/10/0/0 | 1.7 | 0.8 | 0.18 | 1.1 | 3.0 | 0.4 | 1.3 |
| paladin | 0/5/10/5/0/0 | 0.8 | 1.2 | 0.336 | 1.2 | 2.0 | 0.6 | 1.2 |
| tank | 0/0/10/10/0/0 | 0.6 | 0.7 | 0.384 | 1.5 | 2.5 | 0.5 | 0.8 |
| cleric | 0/0/5/0/0/15 | 0.5 | 0.5 | 0.168 | 2.6 | 1.2 | 0.8 | 3.0 |
| unversed | 4/3/3/4/3/3 | 0.9 | 0.9 | 0.22 | 1.35 | 1.9 | 0.85 | 1.75 |

Tank e cleric ganham TP x1,25; cleric paga x0,9.

### Fórmulas
- Vida: 20 + curva de VIT. Até o joelho (16.000) a taxa sobe de `VIT_scaling` até 4x (wiki); warrior começa 1,8/ponto ([StatsData.java:287-345](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L287-L345)).
- Ki máx.: 20 + ENE x esc. x forma. Stamina máx.: 20 + RES x STM x forma ([StatsData.java:347-366](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L347-L366)).
- Corpo a corpo: 1 + STR x esc. x multiplicador x (release/100) ([StatsData.java:515-525](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L515-L525)). Golpe de ki (strike): 1 + (SKP x esc + 0,25 x STR x esc) x release. Rajada de ki: PWR x esc x mult x release ([StatsData.java:553-610](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L553-L610)).
- Release: máximo inicial 50%, +5% por nível de Potential Unlock (wiki).
- Stamina por golpe: ceil(dano corpo a corpo sem mult. x 0,083) ([CombatConfig.java:25](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/CombatConfig.java#L25), [StatsData.java:781-785](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L781-L785)).
- Regen por segundo: vida (baseHp5+VIT x k)/5; ki (baseEp5+ENE x k)/5, x1,5 carregando; stamina (baseSp5+VIT x k1+RES x k2)/5 ([StatsData.java:375-462](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L375-L462)). Warrior: hp5 1,75+0,06/VIT; ep5 4+0,08/ENE; sp5 12+0,045 VIT+0,06 RES.
- Defesa: (RES x esc. DEF + 0,5 armadura + 0,7 toughness) x release. O dano perde primeiro a parte fixa (no máximo 82% do golpe), depois % k/(k+def) com teto 88%, depois encantamento (teto 93%) e mitigação adaptativa. Golpe é anulado se a defesa fixa >= 2,5x o dano ([StatsData.java:676-765](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L676-L765), [CombatConfig.java:38-53](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/CombatConfig.java#L38-L53)). Divergência: a wiki diz 35% de mitigação adaptativa na paridade; o código diz 15%.
- Crítico: 5%, x1,5 (wiki).

### TP (preço, ganho, teto)
- Preço do próximo ponto ([StatsData.java:1775-1813](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L1775-L1813)): `T` = soma dos 6 atributos; `base = 16 + 1,25 x T` (acima de T=300.000, 5% do teto, a curva fica com expoente 0,7); `preço = max(16, base x mult_global x mult_classe - max(0, 140 - T))`. Exemplos: T=20: 16; T=100: 101; T=140: 191; T=500: 641; T=1000: 1266; T=5000: 6266.
- Teto: `maxValue` = 1.000.000 por atributo, 6.000.000 no total ([GeneralServerConfig.java:349](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/GeneralServerConfig.java#L349), [StatsData.java:1544](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L1544)).
- Ganho: 2 TP por golpe; abate = 2 + 25% da vida máxima do alvo ([GeneralServerConfig.java:339-340](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/GeneralServerConfig.java#L339-L340), [TPGainEvents.java:184-197](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/server/events/players/TPGainEvents.java#L184-L197)); 1 passivo (intervalo não verificado), 1 por 20 blocos, 1 por bloco minerado, 1 por item fabricado; missões dão TPS fixo; minijogos de treino (fórmula não verificada: não encontrei o uso de `tpPerMinuteCoefficient`=62 nas buscas). Multiplicadores somam: fácil x1,25, difícil x1,25, HTC x1,75, morto no Outro Mundo x2.
- Exemplo derivado por mim da fórmula: os 2.400 TP da primeira missão (Raditz), partindo de warrior T=20, compram 75 pontos.

### Transformações e maestria
| Forma Saiyajin | STR/SKP/PWR | DEF | energyDrain (cru) |
|---|---|---|---|
| SSJ1 | x1,6 | x1,375 | 0,101 |
| SSJ1 dominado | x1,85 | x1,5 | 0,041 |
| SSJ2 | x2,45 | x1,94 | 0,25 |
| SSJ3 | x3,3 | x2,65 | 0,618 |
| SSJ4 | x4,75 | x3,56 | 0,523 |

Fonte: [DefaultFormsFactory.java:717-910](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/DefaultFormsFactory.java#L717-L910). Kaioken (acumula): x1,1 / 1,2 / 1,35 / 1,5 / 1,65 com dreno de vida ([DefaultFormsFactory.java:105-208](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/DefaultFormsFactory.java#L105-L208)). Multiplicadores somam (não multiplicam) por padrão.
- Maestria 0-100: +0,025 por golpe dado ou recebido, +0,004 a cada 5 s; no máximo, multiplicador x(até 1,5) e custo x0,75 ([DefaultFormsFactory.java:28-32](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/DefaultFormsFactory.java#L28-L32), [StatsData.java:1011-1025](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L1011-L1025)).
- Dreno por segundo: energyDrain x custo_maestria x release x 80 (`baselineFormDrain`) x carga x max(1, ofensiva/(5 x ki máx)) + ki máx x energyDrain x 0,0075 x maestria ([StatsData.java:848-860](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L848-L860), [StatsData.java:1207-1246](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/stats/StatsData.java#L1207-L1246)). SSJ1 sem maestria, release 100%: ~8 ki/s + parcela mínima.
- Preço da habilidade de forma (superforms) Saiyajin: 13.000, 21.000, 31.000, 42.000, 52.000, 65.000, 78.000, 104.000 TP; humano: 21.000, 42.000, 65.000, 104.000 ([ConfigManager.java:950-975](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/ConfigManager.java#L950-L975)).

### Inimigos e dificuldade
Vida e dano são **fixos por missão** no JSON; não encontrei escala pelo nível do jogador nas missões de saga. Escalam por dificuldade (fácil: vida x0,75, dano x0,5; difícil: vida x2, dano x1,5) e grupo (vida x1,25 e dano x1,1 por jogador, [GeneralServerConfig.java:389-401](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/GeneralServerConfig.java#L389-L401) e campos vizinhos; [Quest.java:180-210](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/quest/Quest.java#L180-L210)). Dados: https://github.com/DragonMineZ/dragonminez/tree/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/resources/data/dragonminez/previousQuests/quests (a pasta se chama previousQuests; assumi que são os padrões atuais, não verifiquei).

| Saga | Missões | Nível exigido | Vida / corpo a corpo: menor -> maior | TPS fixo somado |
|---|---|---|---|---|
| Saiyajin | 8 | 1-100 | 450/22 -> 3.250/182 | 36.000 |
| Freeza | 16 | 100-360 | 1.547/100 -> 37.570/1.768 | 476.640 |
| Androides | 15 | 440-1380 | 6.300/330 -> 287.000/11.700 | 978.040 |
| Buu | 35 | 1420-2320 | 175.000/7.200 -> 770.000/32.400 | 5.544.000 |

Leitura: o chefe final de cada saga tem ~7x a 45x a vida do primeiro, e o prêmio sobe junto. Raditz (450 de vida) contra warrior inicial (release 50%: dano 8) são ~57 golpes antes da defesa dele; defesa dos inimigos: não encontrei.

### HUD e mestres
- Estilo padrão `xenoverse` ([HudLayoutConfig.java:31](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/common/config/HudLayoutConfig.java#L31)): caixa 173x38 unidades, escala 1,2 x altura/360 ([HudLayout.java:29](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/client/gui/hud/layout/HudLayout.java#L29), linhas 147-157). Calculado: ~13% da altura e ~32% da largura (16:9), canto superior esquerdo. Alternativo `modern`: ~164x48, escala 1,0 (~13% x 26%). Sem medição em captura.
- Mostra: vida, ki, stamina (com números), Power Release %, radar/ícone da raça, carga de forma, barra de surge. Técnicas, reserva, raiva, grupo, scouter e avisos são elementos separados, móveis no editor ([HudElement.java:3](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/client/gui/hud/layout/HudElement.java#L3)).
- Mestres ([MastersSkillsScreen.java:376-460](https://github.com/DragonMineZ/dragonminez/blob/a49f3856a7b2541e939ac814f1fae9267b95f298/src/main/java/com/dragonminez/client/gui/MastersSkillsScreen.java#L376-L460)): dois painéis laterais de 141x213 unidades (referência de 270 de altura: ~79% da altura, ~29% da largura cada em 16:9), lista à esquerda, detalhes à direita, centro livre; abas Habilidades, Ki, Formas, Strikes, Evasão; botão comprar com custo em TPS.

## B. Bleach Mod hoje

Fontes: CombatBalance.java, PriceTable.java, AttributeData.java, ProgressionService.java, TechniqueDefinitions.java e os serviços de técnica, CombatEvents.java, TickHandler.java, entidades, story_catalog.json, orcamento-sp-2026-12-18.md. Leitura de código; nada medido em jogo.

### Atributos (preço de cada nível: 100 x (nível+1), sem teto)
| Atributo | Por nível |
|---|---|
| Zanjutsu / Hakuda | +10% de dano (soma com bônus de forma: Shikai +20%, Bankai +50%) |
| Vitalidade | +2 HP (base 20) |
| Resistência | dano físico / (1 + 0,05n); stamina 100+100n/(n+20) |
| Reserva | +20 de Reiatsu máx. (base 100) |
| Controle | dreno / (1 + 0,10n) |
| Kidō | **nenhum efeito**: `CombatBalance.kidouDamage` não tem chamador |

Reiatsu: regen 5/s só na selada; liberado não regenera. Dreno Shikai 1,6/s (~59 s de 100), Bankai 3,2/s (~30 s); reverte a 5%.
Preços: Shunpo 100; Shikai 200; slots selada 40/60/80/100; slots Shikai 80/120/160/200; Bankai 1200 (Ryūjin 1650, Benihime/Nozarashi 2230); slots Bankai 360-720 (500-990; 670-1340).

### SP
Catálogo de história hoje: **2.500 SP** (10 prêmios: 450,150,150,150,350,150,250,350,350,150), igual à meta era 00+01 (300+2.200). Era 02 (meta 5.800) sem prêmios no catálogo. Ordens repetíveis: 5 a 40 SP.

### Chefes e Hollows (Normal; Difícil: vida x1,3, dano x1,4)
Golpe de Zanpakutō: 6 de dano base, 1,6/s.

| Alvo | Vida | Dano por golpe | Golpes: selada n0 (6) | selada n2 (7,2) | Shikai n2 (8,4) | Bankai n8 (13,8) |
|---|---|---|---|---|---|---|
| Hollow chefe (abertura) | 100 | 5 (investida 10, pancada 4-16) | 17 | 14 | 12 | 8 |
| Acidwire | 160 | 6 | 27 | 23 | 20 | 12 |
| Shrieker | 200 | garra 6, bomba 5, grito 3 | 34 | 28 | 24 | 15 |
| Grand Fisher | 320 | 6 a 8 | 54 | 45 | 39 | 24 |
| Renji | 380 | 5 (x2), chicote 8 | 64 | 53 | 46 | 28 |
| Menos Grande | 420 | pisão 8, cero 9 | 70 | 59 | 50 | 31 |

Hollows comuns: Brute 20 de vida / 12 de dano; Flying 14/7; Swift 6/4. DPS do básico: n0 selada 9,6; n2 Shikai 13,4; n8 Bankai 22,1. Tempo mínimo (n2 Shikai, sem errar): abertura 7 s, Menos 31 s.

### Técnicas (dano base por uso num alvo, antes de multiplicadores)
Multiplique por (1 + 0,1 x Zanjutsu + forma): técnicas usam `playerAttack` e passam pelo mesmo bônus da espada. DPS = dano / recarga. Valores de várias batidas são o teto teórico (alvo parado, todas acertam); fogo, controle e terreno não contam.

| Espada / forma / técnica | Dano | Reiatsu | Recarga s | DPS | Dano/RP |
|---|---|---|---|---|---|
| Ryūjin selada corte | 3 | 8 | 3 | 1,0 | 0,38 |
| Ryūjin selada varredura | 3 | 8 | 4 | 0,8 | 0,38 |
| Ryūjin Shikai barragem | 6 | 15 | 4 | 1,5 | 0,40 |
| Ryūjin Shikai leque | 8 | 25 | 5 | 1,6 | 0,32 |
| Ryūjin Shikai tornado | 40 | 40 | 15 | 2,7 | 1,00 |
| Ryūjin Shikai jokaku | 20 | 35 | 15 | 1,3 | 0,57 |
| Ryūjin Bankai investida | 4 | 20 | 5 | 0,8 | 0,20 |
| Ryūjin Bankai higashi (executa <=7%) | 16 | 25 | 8 | 2,0 | 0,64 |
| Ryūjin Bankai corte de vapor | 48 | 45 | 60 | 0,8 | 1,07 |
| Hyōrin selada corte | 3 | 8 | 5 | 0,6 | 0,38 |
| Hyōrin selada varredura | 3 | 8 | 8 | 0,4 | 0,38 |
| Hyōrin Shikai dragão | 8 | 15 | 5 | 1,6 | 0,53 |
| Hyōrin Shikai sennen | 12 | 30 | 14 | 0,9 | 0,40 |
| Hyōrin Shikai zona glacial | 14 | 30 | 15 | 0,9 | 0,47 |
| Hyōrin Bankai ryūsenka | 14 | 25 | 8 | 1,8 | 0,56 |
| Hyōrin Bankai hidra (teto 18) | 18 | 30 | 12 | 1,5 | 0,60 |
| Hyōrin Bankai erupção | 24 | 35 | 16 | 1,5 | 0,69 |
| Hyōrin Bankai zona glacial | 88 | 35 | 15 | 5,9 | 2,51 |
| Senbon sel,/Shikai corte | 7 | 10 | 3 | 2,3 | 0,70 |
| Senbon sel,/Shikai torrente (3x4) | 12 | 15 | 5 | 2,4 | 0,80 |
| Senbon sel,/Shikai convergência (3x3) | 9 | 20 | 7 | 1,3 | 0,45 |
| Senbon Bankai cinco cortes (5x5) | 25 | 25 | 8 | 3,1 | 1,00 |
| Senbon Bankai Senkei + Ikka | 18 | 25 | 12 | 1,5 | 0,72 |
| Senbon Bankai Hakuteiken | 20 | 40 | 15 | 1,3 | 0,50 |
| Benihime selada saque | 8 | 8 | 3 | 2,7 | 1,00 |
| Benihime selada Byakurai | 10 | 12 | 5 | 2,0 | 0,83 |
| Benihime selada Hadō 91 | 16 | 30 | 14 | 1,1 | 0,53 |
| Benihime Shikai Nake | 8 | 12 | 3 | 2,7 | 0,67 |
| Benihime Shikai Hiasobi (com rede) | 14 | 25 | 10 | 1,4 | 0,56 |
| Benihime Bankai dissecação | 12 | 25 | 7 | 1,7 | 0,48 |
| Benihime Bankai costura final | 40 | 50 | 28 | 1,4 | 0,80 |
| Nozarashi selada corte | 6 | 10 | 3 | 2,0 | 0,60 |
| Nozarashi selada kendō (stamina cheia) | 18 | 20 | 15 | 1,2 | 0,90 |
| Nozarashi Shikai corte | 10 | 20 | 6 | 1,7 | 0,50 |
| Nozarashi Shikai salto | 9 | 25 | 8 | 1,1 | 0,36 |
| Nozarashi Shikai beber | 22 | 40 | 20 | 1,1 | 0,55 |
| Nozarashi Bankai investida | 10 | 25 | 5 | 2,0 | 0,40 |
| Nozarashi Bankai fúria (8+8+12) | 28 | 30 | 8 | 3,5 | 0,93 |
| Nozarashi Bankai rugido | 4 | 35 | 15 | 0,3 | 0,11 |
| Nozarashi Bankai fende-mundos (custa 15% da vida) | 45 | 60 | 60 | 0,8 | 0,75 |

Não medidos: corrente de gelo (3 de dano por toque lida no código), exército Minami (3 por acerto, número de acertos não apurado), jardim de pétalas, morcegos/muro de chamas.

### Cinco desequilíbrios mais claros (inferência sobre os números acima)
1. **Kidō é SP jogado fora e Zanjutsu vale por dois.** Kidō não faz nada; Zanjutsu multiplica espada e todas as técnicas, inclusive Hadō e fogo (menos o corte de vapor, que usa `indirectMagic`, e a execução).
2. **Técnicas muito fora de escala entre si.** Zona glacial Bankai (88 por 35 RP, 5,9 DPS, 2,5/RP, em área de raio 30) contra ryūsenka 14 e rugido 4; dano/RP vai de ~0,1 a 2,5.
3. **Seladas desiguais pelo mesmo preço de SP.** Ryūjin e Hyōrinmaru selados dão 3, metade de um golpe comum (6), gastando 8 RP; Benihime selada dá 8/10/16.
4. **Forma liberada se esgota.** Sem regeneração: Bankai dura ~30 s sem usar nada; uma fende-mundos gasta 60% e duas ou três técnicas derrubam a forma. +1 Reserva compra só +20.
5. **Curva de inimigos plana e fora de ordem.** Hollow Brute comum bate 12, mais que o cero do Menos (9) e o chicote do Renji (8); vida de chefe vai só de 100 a 420 e não acompanha eras, enquanto o dano do jogador chega a 2,3x na Bankai n8 sem teto de nível.

Observação extra: o DMZ atrela o prêmio ao tamanho do inimigo e o preço ao total de pontos; o nosso cobra por atributo individual, o que incentiva espalhar pontos, inclusive em atributo sem efeito.

### O que aproveitar do DMZ (sugestão)
Uma tabela de "orçamento de dano" por slot e forma (dano em múltiplos do golpe básico, por RP e por recarga); chefes por era em JSON com vida = golpes-alvo x dano esperado da era; maestria reduzindo dreno; classes e release não precisam vir junto.

## C. Mods com boas animações (ideias e técnica, sem copiar código ou assets)
Dependências conferidas pela API do Modrinth; arquivos pela árvore do repositório quando indicado.

| Mod | Técnica | O que aprender |
|---|---|---|
| Better Combat https://modrinth.com/mod/better-combat / https://github.com/ZsoltMolnarrr/BetterCombat | playerAnimator, JSON por arma, rastro de lâmina por partículas (TrailAppearance) | Já usamos: dar combo próprio por espada/forma e rastro colorido por identidade |
| Epic Fight https://modrinth.com/mod/epic-fight / https://github.com/Yesssssman/epicfightmod | Esqueleto e malha próprios, partículas de rastro presas à animação, shaders de compute | Rastro amostrado do osso da arma; antecipação-impacto-recuperação marcadas. Não misturar: troca o render do jogador |
| Celestisynth https://modrinth.com/mod/celestisynth / https://github.com/AquexTheSeal/Celestisynth | playerAnimator + GeckoLib + Better Combat; "entidades de efeito" com modelo animado | O mais próximo da nossa pilha: cada corte grande é uma entidade visual GeckoLib, separada da lógica de dano |
| Iron's Spells https://modrinth.com/mod/irons-spells-n-spellbooks / https://github.com/iron431/Irons-Spells-n-Spellbooks | playerAnimator + GeckoLib + gerenciador de tremor de câmera sincronizado | Gesto de conjuração em fases; tremor curto e configurável |
| L_Ender's Cataclysm https://modrinth.com/mod/l_enders-cataclysm | Lionfish-API + Citadel (dependências); técnica interna não inspecionada | Referência de leitura de golpe de chefe: antecipação longa e aviso claro |
| Mowzie's Mobs https://modrinth.com/mod/mowzies-mobs / https://github.com/BobMowzie/MowziesMobs | GeckoLib (dependência) | Peso: pausa antes do impacto, poeira e câmera no impacto |

Bibliotecas de efeitos a avaliar (não são mods de espada): Photon https://modrinth.com/mod/photon-editor (editor de efeitos) e Lodestone https://modrinth.com/mod/lodestonelib (VFX), ambas com versão 1.20.1. Custo de desempenho e licença não avaliados a fundo.

## Não encontrado / não verificado
- Multiplicadores de atributo por raça (só por classe).
- Defesa dos inimigos do DMZ e escala pelo nível do jogador.
- Fórmula de TP dos minijogos; intervalo do TP passivo.
- Tamanho do HUD medido em tela (calculado do código).
- A wiki não traz a fórmula de TP (veio do código).
