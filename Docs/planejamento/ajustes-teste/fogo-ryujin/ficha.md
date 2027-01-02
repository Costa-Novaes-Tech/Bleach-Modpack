# Fogo da Ryūjin Jakka: a Shikai viva e o Taimatsu (01/01/2027)

**Aprovado pelo Tarso em 01/01/2027** (chama, poses, acabamento do anime atual e parede da liberação), depois da folha 4 e do vídeo 13. Feito numa cópia à parte e juntado sobre a Bankai da Hyōrinmaru (`9c992798`). O Leque foi programado depois (última seção) e aprovado em 02/01/2027. A Rajada foi programada e aprovada em 02/01/2027 (última seção). Falta o Jōkaku, que ainda usa as partículas antigas.

## O que o jogador vê
| Momento | No jogo | De onde vem |
|---|---|---|
| Liberação, 24 ticks | Ergue a espada, ela vira uma barra de luz com duas asas; deita diante do rosto; no 15 **tudo apaga**; no 16,5 o fogo se levanta em volta e atrás dele, até uns 7 blocos, e o céu queima até o cobre. A frente fica aberta | ep. 55, 73 a 130 s |
| Espada na mão | A chama engole a lâmina e fica para trás do movimento. O chão seca sob os pés, as pegadas ficam marcadas, o ar treme por cima dele | NR 76; cap. 155 |
| Golpe comum | Uma foice de fogo no caminho da lâmina. Quem apanha queima com esta chama, e não com a do Minecraft | ep. 371 |
| Taimatsu, 200 ticks | Muro que sobe, bola de seis faixas, tocha com coroa de línguas; no fim solta do chão e sobe em cone. O pátio racha em brasa, a poeira sai pelos lados, fagulhas caem até 16 blocos | ep. 226, 232 a 239 s |
| Taimatsu por dentro | Janela livre na altura da mira e arco de fogo por cima | cap. 339 |
| A cada golpe do Taimatsu | Um tom claro sobe do chão ao topo, no tick do dano | nosso |

## Chama de perto e corpo do jogador (segunda rodada, 01/01/2027)
Pedido do Tarso: de perto a chama parecia papel com rachaduras pretas, e o corpo tem de fazer o que a obra faz. **Regra para o Leque, a Rajada e o Jōkaku: a pose do jogador faz parte do desenho de cada técnica.**

**Chama.** As rachaduras eram o traço do desenho entrando pelos veios; apareciam também no muro da liberação e em quem queima. Agora o traço de dentro só existe além de uns 10 blocos, e de perto sobra um contorno fino. Na mão: miolo claro, borda comida primeiro, línguas que se soltam, a lâmina à vista na base. Com a ponta para baixo, o fogo nasce na ponta e sobe para a guarda. O cabo e o aço recebem a luz do próprio fogo, de noite também.

| Momento | O corpo no jogo | De onde vem |
|---|---|---|
| Liberação | Pés juntos, espada em pé ao lado; deita na altura do queixo, com a outra palma sob ela e a luz atrás do rosto; tudo para; braços escancarados quando o fogo sobe; volta | ep. 55, 73, 81, 84 e 129 s |
| Taimatsu | Duas mãos no cabo, corte com o corpo curvado, e depois **parado** enquanto gira: braços baixos, ponta para o chão, olhando em frente | ep. 226, 232 e 233 s; cap. 339 |
| Golpe 1 | Duas mãos acima da cabeça, desce até o chão | NR 104 s, extra, fora do mangá |
| Golpe 2 | Um braço todo estendido, o outro jogado para trás, passo largo | ep. 371, 352 s |
| Golpe 3 | Corte que sobe, no lugar da estocada. Só a imagem muda: caixa, alcance, tempo e dano iguais | nosso; não achei estocada dele na obra |

Qualquer ação depois do gesto devolve o corpo ao jogador: ele não fica preso à pose.

**O que o modelo não permite:** dobrar a cintura, abrir o peito, fechar os dedos no cabo e mover roupa, barba e cabelo. As mãos ficam perto do cabo, não em volta. Em primeira pessoa, a liberação e o Taimatsu têm mãos próprias, mas os golpes seguem o movimento do Better Combat.

Peças: `common/visual/RyujinShikaiChoreography` (folhas de pose), `client/model/RyujinShikaiPose`, `client/kido/FlameHands`, `mixin/client/FlameSwingMixin`.

## Acabamento do anime atual (terceira rodada, 01/01/2027)
**Regra do Tarso, para todas as espadas:** onde a cena existe no anime atual, ele manda na cor, na luz e no acabamento. Onde só há mangá ou anime antigo, eles mandam na forma, no gesto e na composição, e o acabamento é o atual.

Só mudaram material, cor e luz. Formas, caminhos e poses ficaram iguais.

| O quê | Como ficou | De onde vem |
|---|---|---|
| Cor | Passagem contínua: branco-amarelado, amarelo, laranja forte, vermelho, quase preto na ponta. Sem traço e sem faixa chapada | ep. 367, 35 a 37 s |
| Borda | Línguas finas, avermelhadas, com leve transparência no último trecho | ep. 372, 44 a 50 s |
| Gente no fogo | Silhueta escura com fio laranja aceso; vale para quem queima, quem está no Taimatsu e o dono na liberação e no Taimatsu. Nunca para quem olha em primeira pessoa | ep. 371, 359 a 367 s |
| Muro da liberação | As mesmas formas, com o desenho em fios verticais | ep. 371, 364 a 369 s |
| Brasas e fumaça | Pontos de luz que sobem enquanto há fogo; fumaça escura quando acaba | ep. 371, 354 a 369 s; ep. 367, 37 a 38 s |
| Ar | Do cobre para o vermelho | ep. 372 |

Peças: `flame_body` (reescrito), `flame_shape` e `FlameShapes` (silhueta e fio), `FlameEmbers` (brasas e fumaça). O material `CURTAIN` é o das cortinas; `ALIVE`, o do que fica perto dos olhos.

**Onde ainda perde:** as línguas do anime são mais miúdas e macias; a parede dele não tem vão; o fio da silhueta lá é rasgado como a roupa; a fumaça lá tem rolo desenhado. Um bloco colado em quem queima pode escurecer junto, de leve.

**Custo,** versões medidas em seguida, na mesma máquina (mediana e 95%): mão em primeira pessoa 6,9 (12,4) e 5,1 (5,9) agora, 7,1 (13,7) antes; Taimatsu por dentro 9,6 (19,4) e 9,6 (11,8) agora, 9,4 (19,2) antes; por fora 8,9 (18,1) e 9,2 (10,8) agora, 9,1 (18,4) antes. Medir com outra sessão usando a máquina dobra os números: comparar sempre na mesma hora.

## Parede da liberação (quarta rodada, 01/01/2027)
Fogo e poses aprovados pelo Tarso, com este ajuste: a parede fechada e maior.

**Tamanho.** No ep. 371, 368 s, ele ocupa cerca de 30% da altura do quadro, e a parede passa do quadro em cima e dos dois lados. No jogo: **11 blocos de altura (6 alturas dele) e 24 de largura**, num arco de raio 13 que passa 2,6 blocos atrás dele e traz as pontas 5 blocos para a frente. Para os olhos do próprio dono o arco continua até 112 graus de cada lado, e assim as pontas aparecem nas bordas da tela com a mira livre.

**Como é feita.** Uma folha contínua e outra, aberta e mais clara, meio passo à frente; fios em pé e línguas miúdas saem do ponto da tela (`WALL` em `flame_body`). Línguas vivas no pé e pedaços que se soltam no topo. Atrás dele o fogo estoura em luz; nas pontas e no alto fica laranja.

**No mundo.** Ao abrir, cada coluna procura parede, chão e teto em volta e se ajusta: fica na frente do bloco que estiver atrás, e para no teto. É medida uma vez e não gira com ele. Só desenho: não fere, não empurra, não põe bloco. Duração e hora da troca de forma iguais.

A fumaça do fim passou a sair quando a parede se desfaz, e a silhueta dele dura enquanto ela está de pé.

**Barra de técnicas.** A peça branca vista no vídeo 11 era o brilho da virada dos ícones, que já existia e escapava da carta quando ela ficava fina. Agora o brilho fica dentro da carta (`CombatBarHud.streak`). Vale para todas as Zanpakutōs.

**Custo da liberação,** as duas versões medidas em seguida, duas vezes cada, sem pacote de shader (mediana, e 95% entre parênteses):

| De onde se vê | Antes | Agora |
|---|---|---|
| De perto | 6,2 (8,9) e 8,0 ms (17,7) | 8,2 (17,8) e 8,5 ms (18,2) |
| De longe, a parede inteira | 5,5 (6,9) e 6,7 ms (14,9) | 7,9 (17,4) e 7,0 ms (9,0) |
| Primeira pessoa | 8,4 (14,2) e 7,6 ms (14,6) | 7,9 (14,9) e 7,8 ms (15,9) |

Com o pacote de shader, a mão em primeira pessoa estourava de branco pela luz da própria espada. As luzes do fogo para os olhos do dono caem para 28% só nesse caso.

Peças: `common/visual/RyujinWallPath` (medidas, com teste de regressão), `FlameBlade.raise` e `FlameBlade.wall`. Cena de conferência nova no gravador: `block=behind`.

## O que não mudou
Dano, custo, recarga, alcance, ticks e ids. O `flame_tornado` passou a se chamar **Taimatsu** na tela (V-1). A Bankai não foi tocada, mas o golpe comum dela continua com o fogo antigo.

## R-1, para comparar no jogo
`/bleachdev taimatsu_preparo on` dá 4 ticks antes do primeiro golpe; `off` volta. Começa desligado e desliga quando o servidor para. São os mesmos 20 golpes, 4 ticks depois. Só vale para o Taimatsu; a Investida fica para a Bankai.

## Onde está
| Peça | Arquivo |
|---|---|
| Material: cor, veio e línguas da borda, por ponto da tela | `client/kido/FlameMaterial`, `shaders/core/flame_body` |
| Ar de cobre, tremor e chão queimado, num passe só | `client/kido/FlameAir`, `shaders/core/flame_air` |
| Halo que aparece de dia | `shaders/core/flame_halo`, ligado em `OwnLight.afterGlow` |
| Lâmina, golpe e liberação · corpo que queima · Taimatsu · som | `FlameBlade` · `FlameBody` · `FlameTaimatsu` · `FlameSound` |
| Caminho do Taimatsu e pose da liberação, sem cliente | `common/visual/TaimatsuPath`, `RyujinReleasePose` (só os tempos) |
| Aviso de rede | `FlameArtS2C`, `FlameArtService` |
| Textura dos veios | `gerador/veios.py`, nesta pasta |

Servem para as outras três: `FlameMaterial.sheet`, `FlameBody.flame` (fita sempre virada para quem olha), `FlameAir.mark`, `heat` e `burn`.

## Medido (01/01/2027, no Mac M5, imagem de 2520 × 1584, sem pacote de shader)
| Cena | Quadro inteiro, mediana (95%) | Comparação |
|---|---|---|
| Espada na mão, primeira pessoa | 7,6 ms (13,1); na primeira rodada, 5,5 (9,9) | selada: 5,3 ms (6,0) |
| Golpe, primeira pessoa | 7,6 ms (14,0) | |
| Espada na mão, terceira pessoa, de perto | 7,2 ms (13,7) | selada: 3,4 ms (4,4) |
| Liberação | 6,7 ms (16) | |
| Taimatsu por dentro | 9,1 ms (18,1); na primeira rodada, 9,2 (15,6) | dragão da Hyōrinmaru: 8,1 ms (12,7) |
| Taimatsu por fora, longe e colado | 7,8 e 9,3 ms (15,7) | |

**Mira, medida na gravação,** do tick 13 ao 199, parado: o alvo a 6 blocos fica 72% livre na mediana (pior, 46%), contando como tampado o fogo do próprio corpo; o alvo a 14 fica 98% livre, com menos da metade livre em 4 de 187 ticks.

**Testes antes da junção:** 1.019 do jogo (4 novos, `FlameGameTests`) e 321 de regressão (4 novos, `FlameRegression`).

**Não testado:** dois jogadores; outro pacote de shader além do do projeto; placa fraca; custo com pacote de shader; vários Taimatsu ao mesmo tempo; o som, que só foi medido e não ouvido.

## Aprendido
- Com pacote de shader, a direção das faces é recalculada. O lado de dentro tem de ser lido pela ordem dos cantos (`gl_FrontFacing`).
- O passe do ar vem **antes** de `OwnLight` e lê uma cópia da profundidade. Depois dele, a placa do Mac devolve quadradinhos.
- Esperar a placa a cada passe infla o quadro leve. Para o custo verdadeiro: `-Dbleachmod.fluxoQaWhole=true`.
- `OwnLight` agora escolhe as 12 luzes que mais contam e só calcula as que existem.

## Junção com a Bankai da Hyōrinmaru (01/01/2027)
Sobre `9c992798`. Protocolo de rede **2.66**; o `FlameArtS2C` entra depois do `DaigurenS2C`.

| Arquivo que os dois mudaram | O que ficou |
|---|---|
| `Reference` | 2.66, com o comentário citando os dois |
| `NetworkHandler` | os dois avisos, o da Bankai primeiro |
| `FluxoQaBootstrap` | a câmera pelos olhos do alvo serve aos dois; as duas linhas de custo |
| `own_fall.fsh` | da Bankai: sair cedo com luz apagada e com o ponto que já brilha. Do fogo: só somar as luzes que existem (`Many`, também no `.json`) |
| `ElementalActionVisuals` | o da Bankai; do fogo, uma palavra (`stance` deixou de ser `private`) |
| `ZanpakutoReleaseAnimation`, `bleachmod.mixins.json`, `MvpRegressionTest` | o da Bankai mais as linhas do fogo |

O fogo também muda `OwnLight`, `BladeTrail`, `ImpactClock` e `CombatBarHud`, que a Bankai não tocou.

**Conferido em jogo:** as mesmas cenas da Bankai gravadas com a branch pura e com a junção (liberação, corpo de dia e de noite, golpe com cauda por fora e em primeira pessoa, e com o pacote de shader), e as do fogo contra a versão aprovada. Sem diferença de desenho.

**Cuidado ao comparar gravações:** a 20 quadros por segundo o rastro da lâmina às vezes não aparece, nas duas versões, porque há uma só amostra da espada por tick. Repetir a cena antes de chamar de defeito.

**Tempo de quadro, para registro** (sem pacote de shader, mediana e 95%; a máquina oscilou entre as rodadas):

| Cena | Junção, duas rodadas | Só a Bankai, uma rodada |
|---|---|---|
| Bankai de dia | 9,3 (13,3) e 4,8 ms (7,8) | 11,1 ms (14,6) |
| Bankai de noite | 9,7 (18,1) e 8,0 ms (14,9) | 13,2 ms (26,0) |
| Taimatsu por fora | 10,1 (19,3) e 10,9 ms (17,3) | |
| Taimatsu por dentro | 9,5 (18,6) e 9,4 ms (10,4) | |

**Testes:** 1.027 do jogo (1.023 da Bankai e 4 do fogo) e 324 de regressão (320 e 4), depois da última edição de código. O `PASS` do script mostra 325, porque conta a linha do resumo.

## Leque de Fogo (01/01/2027, aprovado pelo Tarso em 02/01/2027)
Um corte só, e o fogo faz o resto. Vem do ep. 372 (VIZ `maVUOkAYlb0`, 44,8 a 46,2 s: um corte abre uma onda de borda branca; 57,3 a 58,6 s: o rio que passa por cima do alvo) e do ep. 367 (35,2 a 37,8 s: a onda que toma o salão). O gesto é do ep. 371 (351,7 s), e o giro do corpo, das cenas extras (NRIL 125 s, só para forma).

**A regra de hoje não mudou:** custa 25, recarga de 100; do tick 6 ao 20 uma frente varre 140 graus, da direita para a esquerda dele, até 14 blocos e 3 para cima e para baixo; fere 16 uma vez; parede protege; o gesto prende por 22.

| Tick | O que se vê |
|---|---|
| 0 a 5 | Ele recolhe a espada à direita e o fogo corre para trás do ombro dele |
| 5 a 6 | A pisada, com fogo baixo em volta do pé |
| 6 a 10 | O corte, de um lado ao outro. Depois ele para, com o braço onde o golpe o deixou |
| 6 a 20 | A **crista**: uma onda que enrola e varre. A borda da frente está no primeiro ângulo ferido naquele tick. De 2,9 blocos perto dele a 9,8 na ponta |
| logo atrás dela | Três **paredes em arco**, a 6,4, 10,2 e 14,2 blocos, de 1,0, 1,9 e 10 de altura: as de perto são baixas para o dono ver por cima |
| 20 a 28 | A ponta fecha à esquerda e rasga |
| 21 a 62 | As paredes caem, sobe fumaça escura, e o chão queimado mostra só o setor atingido |

**Onde fere e onde é sobra:** fere da frente da crista para trás, até 14 blocos e 3 de altura, e ali o fogo é mais claro. Acima de 3 blocos, e atrás do ombro dele antes do tick 6, é só chama. Um teste de regressão confere a frente com a regra em cada ângulo.

- **Miolo da onda** (material `WAVE`): campo amarelo e laranja, manchas vermelhas em lente, foices claras que giram, borda branca acesa. Some em lóbulos, e não em fios.
- **Corte:** fios finos em volta dele. Nada largo passa na frente do corpo.
- **Pé da parede:** irregular, com línguas brancas baixas dos dois lados e o chão aceso embaixo.
- **Aos olhos do dono** a onda é 32% mais fina, para o alvo aparecer através dela.
- **Parede e teto:** ele mede o lugar enquanto recolhe; o fogo para onde a regra para, e nenhum pedaço sobra atrás de um muro.
- **Canhoto:** a regra varre sempre da direita para a esquerda, e por isso a mão esquerda corta de revés.
- **Quem apanha** vira silhueta com fio aceso, e vê o túnel da onda passar por cima. Nada queima a menos de 1 bloco dos olhos de ninguém.
- **Som** próprio: fôlego, pisada, e a onda que passa de um ouvido ao outro.
- **Luz:** duas, na crista.

Peças: `common/visual/FanPath` (medidas), `client/kido/FlameFan`, folhas `FAN` e `FAN_BACK` em `RyujinShikaiChoreography`. O chão em setor é `Arc` em `flame_air`. O servidor só deixou de tocar o som antigo. Protocolo igual (2.66).

**Tempo de quadro** (sem pacote de shader, mediana e 95%, em ms; uma rodada de cada, seguidas, em 02/01, sobre 5407bc8c). "Antes" é o Leque de partículas. O Taimatsu serve de controle, porque o desenho dele não mudou.

| Cena | Agora | Antes |
|---|---|---|
| Primeira pessoa | 14,7 (20,6) | 8,8 (11,4) |
| Por fora | 14,4 (20,2) | 9,6 (12,3) |
| Por fora, de noite | 14,4 (21,2) | 12,4 (16,5) |
| Taimatsu por fora | 17,9 (24,0) | 17,2 (25,9) |

O controle ficou quase igual, então o custo a mais é do Leque: de 2 a 6 ms no quadro típico, enquanto há fogo. O quadro típico fica abaixo de 16,7 ms, e os piores 5% passam. Se pesar em placa fraca, o primeiro corte é a camada de foices pequenas, e depois os pontos da onda vista de perto.

**Mira** em primeira pessoa, alvo a 6 blocos, enquanto há fogo: metade do tempo o alvo está mais de 60% livre; no pior quadro, 27%; menos da metade livre por cerca de 7 ticks. O fogo no corpo do próprio alvo conta como tapado. Em volta da mira: 60%, pior 25%, menos da metade por 16 ticks. Igual à versão anterior, com a onda bem maior.

**Som:** não mudou no ajuste. Na pisada o pico encosta no máximo (até 7 amostras seguidas, 0,15 ms), como no Taimatsu visto por quem apanha.

**Testes:** 1.027 do jogo e 327 de regressão (326 da base 5407bc8c e um novo, do Leque), depois da junção. O `PASS` do script mostra 328. A liberação e o golpe da Shikai de gelo foram gravados na mesma cópia e seguem inteiros.

**O que foi visto da obra** (em quadros, sem som; segundos do vídeo)
- *Visto inteiro, e o fogo da Shikai de 0,2 em 0,2 s ou menos:* ep. 367 `kgZrejYc1L4`; ep. 371 `NEoiEAloJtc`; ep. 372 `maVUOkAYlb0` (VIZ) e `7gXSaCa53f0` (cor mexida pelo fã, só forma); mil anos atrás `mlEptwvjgTw`; extras `NRILc9mvK08` (ampliado em 73 a 87 e 102 a 130 s) e `gfA9FcRBw48` (44 a 62, de 0,25 em 0,25 s, e 122 a 136 s).
- *Visto inteiro, sem ampliar, porque é Bankai:* `tfcjj96Egaw` (VIZ) e `uz00EAhCZPU`.
- *Visto em parte:* `a_WmudrE9tg`, 0 a 178 de 355 s. É Bankai.
- *Achado e não aberto:* `4ExN-vzD4D4`, `04dx4YpZ8Mw` e `jALC_h9ELiA`, da cena de mil anos atrás.
- *Não encontrado:* outra cena da Guerra com a Ryūjin em Shikai, em duas buscas.

**Ainda perde:** lá o fogo é um volume cheio, e aqui uma casca que enrola; a fumaça de lá sobe em bolas, e a nossa é borrada; o modelo não tem a roupa solta. Onde a onda fina passa diante do alvo escuro sobra um tom esverdeado por instantes.

**Para conferir nas partes aprovadas, sem refazer:** no ep. 372 a espada em Shikai luta muitas vezes **sem chama**, só a lâmina lisa com o fio aceso (`maVUOkAYlb0`, 25,0 a 26,0 e 51,8 a 52,1 s), e a nossa queima sempre. Nada contraria a liberação nem o Taimatsu.

**Não testado:** dois jogadores; quebra de guarda no meio do golpe (o fogo que não nasceu deixa de nascer; só lido no código); placa fraca; custo com pacote de shader.

## Rajada de Chamas (aprovada pelo Tarso em 02/01/2027)
Uma lança de fogo que corre por uma linha e estoura em quem pega. Vem do ep. 372, em Shikai (VIZ `maVUOkAYlb0`, 51,5 a 54,1 s), visto quadro a quadro: a ponta da espada toca o chão, uma linha de luz, a lança, a estrela.

**A regra de hoje não mudou:** custa 15, recarga de 80; do tick 6 ao 14 a frente anda 1 bloco por tick em linha reta, até 8; fere 15 uma vez, a 1 bloco para cada lado; para na parede; o gesto prende por 16.

| Tick | O que se vê | De onde vem |
|---|---|---|
| 0 a 5 | Um passo largo, a espada baixa atrás dele, a ponta no chão | ep. 372, 51,5 a 52,1 s |
| 4 a 6 | O fogo brota da lâmina, e uma linha de luz vai até onde o golpe chega | 52,2 a 53,0 s |
| 6 a 14 | A **lança**: ponta de agulha, corpo de até 6,6 blocos quase branco, quatro farpas para trás. A ponta está dentro do que a regra fere naquele tick | 53,0 a 53,25 s |
| no acerto | **Estrela** de nove raios atrás do alvo, que fica escuro. Só abre em quem o servidor confirmou. Sem acerto, uma menor no fim do alcance ou na parede | 53,8 a 54,1 s |
| 7 a 24 | Ele fica com a espada apontada para o alvo | nosso: a cena corta antes |
| até 46 | Poucas línguas no chão, nenhuma igual, e a faixa queimada | 52,4 s |

- **O mundo não muda.** Na obra tudo escurece por um instante. Aqui não, por decisão do Tarso: golpe simples, que volta a cada 4 segundos. Só a luz do fogo cai no chão e nos corpos.
- **De dia** quem separa a lança do céu é o contorno laranja, como no fundo claro da obra (53,2 s).
- **Quem apanha** não recebe a estrela na tela, e nada queima a menos de 1,3 bloco dos olhos de ninguém.
- **Som** próprio: a ponta que raspa, o disparo e o estouro. **Luz:** uma na lança e uma em cada estrela.

Peças: `common/visual/LancePath` (medidas), `client/kido/FlameLance`, folha `LANCE` em `RyujinShikaiChoreography`, material `LANCE` em `flame_body`. O servidor só deixou de tocar o som antigo.

**Tempo de quadro** (sem pacote de shader, mediana e 95%, em ms; uma rodada de cada, seguidas, sobre c20cc61f). O Leque serve de controle.

| Cena | Agora | Antes |
|---|---|---|
| Primeira pessoa | 5,7 (7,2) | 8,6 (13,2) |
| De lado | 8,3 (15,3) | 9,0 (13,9) |
| De lado, de noite | 6,2 (7,1) | 7,7 (13,5) |
| Leque por fora | 6,7 (9,5) | 8,7 (17,0) |

O controle também ficou mais leve na rodada nova, então não dá para dizer que a Rajada ficou mais barata. Também não há sinal de que ficou mais cara.

**Testes:** 1.027 do jogo e 328 de regressão (um novo, que prende a ponta da lança à regra e à parede). O `PASS` do script mostra 329.

**Ainda perde:** na obra a lança enche o quadro; aqui tem o tamanho da regra. As farpas ficam sempre no plano de quem olha. O modelo não tem a capa que arrasta.

**Não testado:** dois jogadores; quebra de guarda no meio do golpe; placa fraca; custo com pacote de shader.
