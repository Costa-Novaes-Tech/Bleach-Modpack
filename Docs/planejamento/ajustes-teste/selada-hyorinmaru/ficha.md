# Hyōrinmaru selada: ficha de produção (30/12/2026)

**Estado:** aprovado pelo usuário em 30/12 com as recomendações (SH-1 só frio, SH-2 nas costas, SH-3 geada, SH-4 empurrão, SH-5 mira no tick 6); programado em 31/12, à espera do teste dele ([seção 11](#11-como-ficou-no-jogo-3112)).
**Três ajustes na aprovação:** na 1, a geada do chão não pode parecer raio (mais larga e suave); na 2, muito menos pó na frente dos alvos; na 4, o arco fica só com o fio, sem miolo branco. O texto e a prancha abaixo são de antes deles.
[Prancha](prancha.jpg) · [Prévia em vídeo](previa.mp4) (tempo real, depois metade da velocidade) · Como é hoje: [gravação](../selada-hyorinmaru-antes.jpg)

| Espaço | Hoje | Proposta | Papel, igual ao de hoje |
|---|---|---|---|
| 1 | Corte Frontal | **Saque das Costas** | Faixa estreita até 6 blocos, dano 8 |
| 2 | Corte Amplo | **Corte Amplo** | Faixa aberta até 6 blocos, dano 7 |
| 3 | Revestimento de Geada | **Revestimento de Geada** | 25% menos dano por 6 s |
| 4 | Choque Glacial | **Choque Frio** | O mais próximo até 5 blocos: esfria e empurra |

Dano, custo, recarga, alcance e tick do dano não mudam. Uma pergunta pede mudança de regra: a SH-5 (de onde sai o corte).

**O que conferi no código e difere do pedido**
- **A compra da Hyōrinmaru é guardada pelo id da técnica, não pelo número do espaço** (`CharacterData.techniqueKey`: Ryūjin, Hyōrinmaru e Benihime usam o id). **Trocar um id apaga a compra.** Por isso os quatro ids ficam, e só mudam nome e imagem.
- **A técnica 4 causa dano hoje.** `IceControlService` congela o alvo como a neve fofa do jogo, e o jogo tira 1 de vida a cada 2 segundos. São 1 ou 2 pontos por uso. O teste `sealedDuelFreezesOnlyNearestTargetAndDealsVanillaColdDamage` exige isso.
- **A proteção já desenha algo:** placas de gelo da Shikai no ombro e no braço esquerdo (`IceArmorLayer`, estágio 1) e alguns flocos. Por dentro não se vê nada.
- **Os cortes saem do lugar e da direção do tick 0**, mesmo que o jogador ande ou vire até o tick 6.

## 1. O que é na obra

**A obra não dá nome a nenhuma técnica dele com a espada selada.** Os quatro nomes são nossos, em português. Segundo a wiki, ele luta quase sempre com ela selada e só libera quando aperta.

| Técnica | Vi o quadro | Só li (Bleach Wiki) |
|---|---|---|
| **1. Saque das Costas** | [M] 130 (mão no cabo), 131 (saca agachado; **a bainha se desfaz em lascas verdes**), 101 (chega já com a mão no cabo), 102 e 316; [A] ep. 47, 381 | A bainha "se dissolve" quando ele saca |
| **2. Corte Amplo** | [M] 593 (corte com rajadas rasgadas), 592; [A] ep. 48 (braço aberto, Ichimaru salta) | |
| **3. Revestimento de Geada** | [M] -16 (**geada fina na coberta da avó**, ele criança, dormindo, sem espada); [A] ep. 48, dois quadros (brilho branco-azulado, espada aberta para o lado, ainda selada), 47, e 239 (a cena da avó, no escuro) | A Rangiku manda ele parar de vazar reiatsu. O reiatsu dele é "frio" e branco |
| **4. Choque Frio** | [M] 200 (antebraço atrás da lâmina, contra o Shawlong), 593 (mão na ponta da lâmina), 329 e 334; [A] ep. 48, 117, 221, 226. Opção B: ep. 104 (estocada) | |
| **Espada** | [M] 101, 102, 130, 131, 168, 170, 316, 329; [A] ep. 60, 104, 138, 316 e o filme *DiamondDust* | 1,4 m, mais alta que ele; por isso vai nas costas |

São os quadros escolhidos pela wiki, não os capítulos inteiros. No 592 e no 593 ele está controlado pela Giselle; não há corrente à vista, então li a espada como selada. Shikai e Bankai (132, 170, 206, 230, 358, 467) foram vistos só para saber o que **não** usar.

**Não encontrei:** bafo ou geada saindo da espada selada em combate no mangá; golpe dela que congele alguém; o texto do cap. 132 em que ele manda o Izuru se afastar (só li o resumo).

### Quanto gelo a selada pode ter

| Situação | O que o quadro mostra |
|---|---|
| Sem espada, dormindo (-16) | Camada branca fina, com pelos curtos na borda, por cima do pano |
| Espada selada em luta (101, 131, 200, 329) | **Nenhum gelo.** Só aço, tinta e vento |
| Espada selada, com raiva (ep. 47 e 48) | Luz branca-azulada no corpo e na lâmina. Só no anime |
| Liberada (132 em diante) | Dragão, cristal solto no ar, corrente, corpo coberto de gelo grosso |

**Regra proposta:** a selada tem **frio, não gelo**.
- **Pode:** geada fina grudada em algo que já existe (lâmina, roupa, chão, alvo), ar branco, bafo.
- **Não pode:** cristal, nada sólido em pé, nada solto no ar maior que uma lasca, corrente, dragão, azul forte.
- **Onde é nosso:** a obra sustenta que o frio vaza dele sem liberar. Usar isso em golpe, como proteção e em alvo escolhido é adaptação.

### Traços que não podem faltar

| | Essencial |
|---|---|
| **1** | Mão direita atrás da cabeça · corpo agachado · lascas verdes da bainha · lâmina longa que desce |
| **2** | Corpo enrolado e base muito larga · termina de braço aberto · rajadas rasgadas com tinta |
| **3** | Espada aberta para o lado, cabeça baixa · camada fina com pelos na borda · bafo |
| **4** | Lâmina atravessada, a outra mão atrás do aço · ele é menor e empurra com o corpo todo |

### O que separa uma da outra

- **Entre si:** uma linha reta (1), um leque varrido (2), nada fora do corpo (3), um alvo só (4).
- **Do Byakuya:** ele usa um braço, para em pé e não se mexe depois. Hitsugaya usa o corpo inteiro, abaixa e sai rápido. Sem arco deitado de uma linha, sem anel e sem lâmina em pé.
- **Da Benihime:** o Saque dela sobe na diagonal, em vermelho. O dele desce das costas, com verde.
- **Da Shikai:** nela o gelo é azul, grosso e fica em pé. Aqui nada passa do tornozelo depois do golpe.

## 2. Linha do tempo

Ticks desde o uso. **Negrito** é o tick da regra, igual ao de hoje.

| | Preparo | Saída | Acerto | Fim |
|---|---|---|---|---|
| **1** | 0 a 1,9: a mão vai ao cabo, a lâmina está na bainha. Até 4,4: agacha mais | 4,4 a 6,3: a lâmina passa por cima do ombro e desce. 4,5: a bainha vira lascas | **6**: corta. 5,7 a 7,6: a linha de vento corre até 6 blocos | Fica baixo até 12,5, livre em 18. Lascas até 21. A geada assenta de 6 a 9,5 e derrete de 26 a 46. A bainha volta no 30 |
| **2** | 0 a 2,9: enrola para a esquerda. Até 3,9: segura | 3,9 a 6,7: varre da esquerda para a direita. 4,4 a 5,3: nascem as sete rajadas | **6**: corta todos | Braço aberto até 12, livre em 18. Rajadas até 13. A geada varrida derrete de 24 a 43 |
| **3** | **0**: já protege. 0 a 2,6: abre a espada para o lado; colunas de luz pálida até 11 | 0,6 a 5: a geada sobe pela lâmina. 1 a 13: braço, tronco, cabelo, pernas | Golpe recebido: a geada estala onde bateu, ele cede um palmo e volta em 3 ticks | Pose até 13, livre em 19. A geada da lâmina recua da ponta à guarda de 22 a 116. 113 a **120**: o resto cai |
| **4** | 0 a 3,2: lâmina atravessada, a outra mão no aço. Até 4,6: recua | 4,6 a 6: empurra. 5,2 a 6: três arcos de ar | **6**: bate no alvo, que recua. 6 a 11: a geada abre do peito para fora | Pose até 11,5, livre em 18. A geada derrete das pontas para o peito até **66** |

- **Poses** 1, 2 e 4 passam do gesto de hoje (16 e 14 ticks) e vão a 18; a 3, a 19. Não travam nada: atacar, andar ou usar outra técnica desfaz a pose.
- **Alvo resistente na 4** (jogador ou 100+ de vida, até 20 ticks): a mesma geada, só no peito e nos braços, e some em 26.
- **O dano no tick 6 é cedo?** É, para quem quer reagir. Recomendo manter: rápido é o traço dele e o contraste com o Byakuya (8 a 14). A leitura vem do que fica: mais de um segundo de geada no lugar do corte.

## 3. Medidas (blocos)

| | Medida |
|---|---|
| **1** | Fio da lâmina: até 0,13, só do último tick. Vento: de 1,35 a 6,0 à frente, até 0,3 de altura. Geada em pena: eixo de 1,3 a 6,0, 0,07 de largura, galhos de até 1,3 para cada lado. Lascas: 44, de 0,10 a 0,30 |
| **2** | Sete rajadas de 1,0 a 6,0 blocos, que terminam entre 39° à esquerda e 40° à direita. São curvas: cada uma nasce mais à esquerda, de 30° na primeira a 62° na última. A regra vai a cerca de 42°. Largura de 0,16 a 0,21, altura de 0,2 a 0,5. Quatro penas de geada na mesma curva |
| **3** | Geada: 0,02 por cima da roupa. Pelos: 0,06 na lâmina, 0,06 nos ombros, 0,045 no cabelo. Bafo: de 0,05 a 0,16, até 0,5 da boca, a cada 26 ticks (o último no 104) |
| **4** | Três arcos de até 1,8 de largura e 0,3 de espessura, inclinados como a lâmina, de 0,95 até o alvo. O alvo recua cerca de 0,5 (a força de hoje) |

**A geada do chão acompanha o terreno:** cada trecho assenta na altura do chão embaixo dele, some em degrau maior que 1 bloco e para na parede.
**Em primeira pessoa**, o que passa perto do olho afina: `largura × min(1, distância / 2,2)`.

## 4. Paleta

| | Claro | Corpo | Sombra | Risco | Tinta |
|---|---|---|---|---|---|
| **Geada e ar** | `#FBFDFF` | `#D5E6F2` | `#93B0C6` | `#2C4862` | `#14202E` |
| **Lascas da bainha** | `#4B8F84` | `#26544F` | | | |
| **Espada** | cabo `#2F6B66` | losango, guarda `#B9995A` | bainha `#2F6A66` | faixa `#3F7A5C` | |
| **Luz do início da 3** | `#BFE4F7` | | | | |

**Contorno sempre.** Toda linha clara tem borda escura: `#14202E` no ar, `#2C4862` no chão. É o que segura a leitura no céu, na pedra clara e na neve. **Azul forte só na Shikai.**

## 5. Corpo e mãos

Mesma convenção da ficha da Senbonzakura: radianos, braço x negativo levanta, giro positivo é para a esquerda, lâmina (direita, frente, cima). Canhoto: espelhar.

| | Tick | Braço da espada x / y | Lâmina | Tronco: giro, inclinação | Braço livre x / y | Pernas (direita, esquerda) |
|---|---|---|---|---|---|---|
| **1** | 3,2 | -2,61 / -2,70 | na bainha: -0,60 · -0,12 · -0,79 | -0,43; 0,23 | -0,93 / 0,87 | atrás 0,55, à frente 0,52; desce 0,17 |
| | 5,3 | -2,69 / -0,15 | -0,21 · -0,80 · 0,56 | -0,41; 0,28 | -0,94 / 0,99 | iguais |
| | 6,3 a 12,5 | -1,09 / 0,22 | -0,10 · 0,89 · -0,44 | 0,34; 0,42 | -1,26 / 2,01, para trás | atrás 0,86, à frente 0,62; desce 0,27 |
| **2** | 3,5 | -1,00 / 0,90 | -0,56 · -0,80 · -0,22 | 0,70; 0,26 | segura o cabo | à frente 0,50, atrás 0,42; desce 0,20 |
| | 6 | -1,39 / -1,05 | 0,95 · 0,30 · -0,03 | -0,05; 0,24 | solta | trocam |
| | 9 a 12 | -1,51 / -0,95 | 0,99 · 0,10 · 0,12 | -0,62; 0,21 | -0,99 / 1,94 | atrás 0,64, à frente 0,66 |
| **3** | 2,6 a 13 | -1,47 / -1,47 | 0,99 · 0,10 · 0,10 | -0,08; 0,10; cabeça baixa 0,2 | solto | juntas |
| **4** | 3,6 | -0,80 / -0,23 | -0,86 · 0,12 · 0,50 | -0,21; -0,05 | -1,76 / -0,36, atrás do aço | atrás 0,46, à frente 0,40; desce 0,14 |
| | 6 a 11,5 | -1,41 / 0,08 | -0,86 · 0,16 · 0,48 | 0,16; 0,36 | -1,79 / -0,26 | atrás 0,92, à frente 0,66; desce 0,25 |

**Primeira pessoa** (mão: direita, frente, cima; depois a lâmina):
- **1:** mão no alto à direita (0,69 · 0,73 · 0,19) até o 4,4; passa por 0,46 · 0,70 · 0,30; termina em 0,26 · 0,84 · -0,35, com a lâmina para a frente.
- **2:** de -0,06 · 0,65 · -0,40 (lâmina à esquerda) a 0,53 · 0,56 · -0,29 (à direita).
- **3:** 0,48 · 0,78 · -0,33, lâmina 0,72 · 0,47 · 0,51; depois a pose de descanso, com a manga branca.
- **4:** mão da espada 0,46 · 0,59 · -0,42 e a outra em -0,22 · 0,65 · -0,40; empurram até 0,86 e 0,92 de frente. A lâmina passa abaixo da mira.
- **A mão fica acima da barra** em todas. Na 3, a mão branca é o aviso de que a proteção está ativa.

## 6. Como produzir

| Reaproveitar | Para quê |
|---|---|
| `KidoMaterial` e `KidoMesh` | Material, contorno de tinta, rasgo, luz do lugar (`STEEL`, `INK`, `PEN`, `DUST`) |
| `KidoMaterial.Rail` | Vento da 1, rajadas curvas da 2, arcos da 4: a mesma tira, com outra curva |
| `SteelShow` (`body`, `chip`, `puff`, `mark`) | Riscos no alvo, lascas, pó |
| `SteelHands` | Mão e lâmina em primeira pessoa. Falta a segunda mão da 4: já existe em `KidoHands.arm` |
| `SteelChoreography` | As folhas de pose da seção 5, e `sheathed` para a lâmina na bainha |
| `SenbonArtS2C` e `SenbonArtService` | Mesma mensagem: uso, acerto, golpe segurado, fim. Generalizar o nome ou criar a irmã; o protocolo sobe |
| `carryBare` em `ZanpakutoSheathLayer` | Espada nas costas (a Nozarashi já usa) |

**Novo**
- **Geada no corpo** (3, e alvo da 4): o modelo é desenhado de novo, 0,02 maior, com uma textura de geada própria que aparece por limiar. A ordem dos pixels é: bordas de cima e barras primeiro, em manchas, nunca salpicado. No jogador, textura 64×64. Em qualquer criatura, a mesma ideia com ruído repetido e corte por altura. Se o modelo não deixar, só os pelos e o pó. **É a parte com mais risco: provar primeiro.**
- **Pena de geada no chão:** uma malha de galhos (gerador do Blender), revelada pela distância. Uma peça só, usada na 1 e na 2.
- **Lascas da bainha:** três malhas curvas.
- **Pelos da lâmina:** uma malha com 30, cortada por comprimento. É ela que serve de relógio.

**Sai:** as placas da Shikai (`IceArmorLayer`, estágio 1) e os flocos (`HyorinmaruReleaseEffects`) quando a forma é selada; o vidro quebrado (`GLASS_BREAK`), que é som de gelo grosso.
**Origem de cada efeito:** 1, bainha e lâmina. 2, lâmina. 3, a mão que segura a espada, a boca e a roupa. 4, a face da lâmina.
**Interrupção:** morrer, trocar de forma ou guardar a espada desfaz tudo em 4 ticks. A geada da 3 some junto com a proteção, mesmo antes da hora.
**Som:** 1, madeira que estala e lâmina longa; 2, vento grave; 3, estalo baixo e contínuo no começo, uma expiração a cada bafo, estalo seco no fim; 4, aço empurrado e sopro. Só sons do mod ou do jogo.
**Arquivos:** `ElementalTechniqueService`, `IceArmorService`, `ElementalActionVisuals` (o ramo selado do gelo sai daqui), `SignatureActionVisuals`, `SteelChoreography`, `ZanpakutoSheathLayer`, `IceArmorLayer`, `HyorinmaruReleaseEffects`, `NetworkHandler`, `client/kido` (classe nova), `models/item/hyorinmaru.json`, lang, quatro ícones.

### Nomes, textos e ícones

| Espaço | id, **não muda** | pt_br | en_us | Ícone (18×18, na prancha) |
|---|---|---|---|---|
| 1 | `front_cut` | Saque das Costas | Over-Shoulder Draw | Lâmina que desce, lascas verdes |
| 2 | `wide_cut` | Corte Amplo | Wide Cut | Riscos varridos |
| 3 | `frost_armor` | Revestimento de Geada | Frost Coating | Ombros brancos e bafo |
| 4 | `duel_control` | Choque Frio | Cold Shove | Lâmina atravessada e o arco |

- **Saves:** nada a migrar, desde que os ids fiquem.
- **Atenção:** `duel_control` também aparece em regra antiga da Shikai (`CharacterData`, linha 340). Não mexer.
- **Testes:** `ElementalReworkGameTests` e `IceRefinementGameTests` usam espaço, dano e custo. Continuam valendo. Novos: a compra antiga abre as quatro; a proteção acaba no 120 e a imagem também.

### A espada

| | Hoje | Obra | Proposta |
|---|---|---|---|
| Guarda | Duas barras cruzadas, amarelo de bloco de ouro | Estrela de quatro pontas afiadas, com nervura, bronze (101, ep. 60) | Estrela, `#B9995A` |
| Cabo | Lã azul com listras brancas | Verde-azulado com losangos (mangá colorido); lilás (anime) | Mangá |
| Lâmina | Mesmo tamanho da do Byakuya | Maior que ele (só li 1,4 m) | 3 pixels a mais, só no modelo |
| Bainha | `#1F5261`, na cintura | Verde-azulada, **nas costas**, com faixa verde e fecho em flor | `#2F6A66`, nas costas, com a faixa |

A lâmina maior não muda alcance. A Shikai e a Bankai têm modelo próprio: conferir o encaixe na troca.

### Custo por quadro

Faces contadas no nosso desenho. Os ms são tetos, não medidas. O Corte Único mede 0,29 ms.

| | Faces no pico | Teto perto | 24 blocos | 48 blocos |
|---|---|---|---|---|
| **1** | 2.800 | 0,30 ms | 0,15 | 0,05 |
| **2** | 4.500 (na malha final, até 2.500) | 0,35 ms | 0,15 | 0,06 |
| **3** | 1.450 | 0,25 ms, e 0,05 depois do tick 20 | 0,10 | 0,03 |
| **4** | 1.550 | 0,30 ms | 0,12 | 0,05 |

A 24 blocos: sem galho fino, sem pelos e um terço do pó. A 48: só o vento, as rajadas, os arcos e a geada do corpo. Acima de 64: nada. Na 3, os 6 segundos precisam ser baratos: depois do tick 20 sobram a geada, os pelos da lâmina e um bafo.

## 7. Conforto

- **Nenhum clarão de tela.** A luz pálida da 3 dura 11 ticks e fica no corpo.
- **Nada na borda da tela na 3.** O jogo já usa geada na borda para dizer que você está congelando; usar de novo confundiria.
- **Movimento reduzido:** 16 lascas em vez de 44, metade do pó, sem tremor no alvo. Vento, rajadas, arcos e geada ficam.
- **Partículas no mínimo:** sem pó, sem lascas de geada e sem bafo. A geada da lâmina e da manga fica, porque diz o tempo.
- **De noite:** a geada recebe a luz do lugar, com um mínimo para não sumir. **Na neve:** o contorno escuro segura a forma.

## 8. Critérios de aceite

1. Nenhum cristal, dragão, corrente ou azul forte nas quatro. Depois do golpe, nada fica em pé no chão.
2. Em qualquer quadro dá para apontar de onde a imagem saiu.
3. No tick 6 a imagem está no alvo, com até 1 tick de diferença. Os testes atuais passam sem mudança.
4. **1:** no tick 3 a mão está atrás da cabeça e a lâmina na bainha; no 5 há lascas verdes e nenhuma bainha.
5. **2:** nenhuma rajada passa mais de 0,4 bloco da faixa da regra. Lado a lado com um golpe comum da Shikai, a Shikai parece mais forte.
6. **3:** só pela tela, em primeira pessoa, dá para dizer se está ativa e se falta mais ou menos da metade. No tick 121 não sobra geada.
7. **4:** só um alvo fica branco, e a cor sai junto com a lentidão.
8. A mão fica acima da barra e nada cobre a mira por mais de 2 ticks.
9. Capturas: primeira pessoa, de lado, pelo alvo, 24 blocos, noite, **neve** e opções de conforto.
10. Régua de fluidez: 9 de 12, sem zero. Notas esperadas: **10, 10, 9 e 11**. A antecipação vale 1 na 1, na 2 e na 3, porque o efeito vem no tick 6 ou no 0.
11. Quem comprou qualquer espaço antes continua com ele.

## 9. Perguntas

| Nº | Pergunta | Recomendação |
|---|---|---|
| **SH-1** | Quanto gelo? **A.** Só frio, geada fina. **B.** Só aço. **C.** Gelo no chão | **A.** A B é o que o mangá mostra em luta, mas deixa a 3 e a 4 sem imagem. A C é a Shikai |
| **SH-2** | Espada nas costas, com faixa verde, e o modelo corrigido? | **Sim.** É a silhueta dele, e a técnica 1 depende disso. Vale para as três formas. Risco: cruzar com capa ou mochila de outro mod |
| **SH-3** | A 3 mostra geada no corpo ou só a luz branca do anime? | **Geada.** Lê de dia e diz quanto falta |
| **SH-4** | A 4 é empurrão com a lâmina ou estocada? | **Empurrão.** Não corta, como a regra |
| **SH-5** | **Muda regra.** Os cortes 1 e 2 saem de onde você estava e para onde olhava no tick 0. Passar para o tick 6? | **Sim.** Quem anda vê a mão num lugar e o corte em outro, a até 1,7 bloco. A Senbonzakura já faz assim. Risco: dá para corrigir a mira por 0,3 s. Alcance e dano não mudam |

## 10. O que ainda me incomoda

- **1:** em primeira pessoa, a bainha se desfaz fora da tela. Quem joga vê poucas lascas; quem olha vê todas.
- **1:** a obra se contradiz: a bainha some no 131 e aparece inteira nas costas em outras lutas (200, 329). Usei as duas: some e volta no tick 30.
- **2:** é a mais larga das quatro. Já afinei as rajadas uma vez, porque lado a lado chegavam perto da Shikai. Se pesar no jogo, tirar as penas do chão primeiro.
- **3:** é a mais distante da obra. Lá o frio dele machuca quem ama; não o protege.
- **3:** na prévia, o relógio da lâmina é fino em primeira pessoa; a manga que volta a ficar escura avisa melhor. No jogo, engrossar os pelos se preciso. Em roupa branca, a geada aparece pouco.
- **4:** o empurrão a 5 blocos sem encostar é nosso. De perto parece choque de lâminas; de longe parece sopro.
- **Geada em qualquer criatura** é promessa de desenho. Não provei no jogo.
- **Desenho x jogo:** luz e sombra aqui são do Blender. As poses não têm cotovelo.

## 11. Como ficou no jogo (31/12)
![Antes, desenho e agora](jogo-antes-desenho-agora.jpg)

[Sequência em primeira pessoa e de lado](jogo-sequencia.jpg), com o shader do projeto · Vídeos com o som do jogo: [Saque das Costas](jogo-1-saque-das-costas.mp4), [Corte Amplo](jogo-2-corte-amplo.mp4), [Revestimento de Geada](jogo-3-revestimento-de-geada.mp4), [Choque Frio](jogo-4-choque-frio.mp4)

| Parte | Onde |
|---|---|
| Efeitos | `client/kido`: `FrostArts` (o que o servidor contou), `FrostShow` (como cada um aparece), `FrostGround`, `FrostBlade`, `FrostSheet` |
| Geada no corpo | `client/frost`: serve em qualquer criatura, inclusive as do GeckoLib. A geada é pintada pelo código, sem textura nova |
| Peças | `kido/hyorinmaru.kdm`. Gerador: `gerador/malhas.py`, com o Python do Blender |
| Corpo e mãos | `FrostChoreography`, `ElementalActionVisuals`, `FrostHands`, `ZanpakutoSheathLayer` (nas costas, com a faixa) |
| Espada | `models/item/hyorinmaru.json` e `hyorinmaru_sealed.png` |
| Servidor | `ElementalTechniqueService`, `IceArmorService`, `IceControlService`, `BladeArtService` e `BladeArtS2C` (já servem para a Ryūjin e a Nozarashi). Protocolo 2.61 |
| Testes | `FrostSealedGameTests` (17), `FrostSealedSaveGameTests` (6) e `BladeArtRegression` (1). Rodada completa: 964 no jogo e 312 de regressão |

**Decidido ao programar**
- **Mira no tick 6 (SH-5):** só o Saque das Costas e o Corte Amplo. Os cortes da Ryūjin continuam no tick 0.
- **Choque Frio:** a geada do alvo dura o tempo real da lentidão. Se ele ainda se recupera do frio anterior, é empurrado e não ganha geada nova. Trocar de forma não limpa o alvo, porque a lentidão continua.
- **Interrupção** (morte, troca de forma, espada guardada, outra dimensão): a imagem some em 4 ticks.
- **As placas de gelo da Shikai** saíram da proteção selada.
- **Geada varrida do Corte Amplo:** redesenhada no fim, porque a primeira lembrava uma pena.
- **Alto da cabeça sem pelos de gelo:** pareciam uma coroa.

**Critérios da seção 8**

| Critério | Resultado |
|---|---|
| 1. Sem cristal, dragão, corrente ou azul forte | Sim |
| 2. Dá para apontar de onde a imagem saiu | Sim |
| 3. Imagem no alvo no tick 6; testes atuais sem mudança | Sim. Os testes antigos passam sem alteração |
| 4. Saque das Costas | Sim: mão atrás da cabeça no 3, lascas verdes e nenhuma bainha a partir do saque |
| 5. Corte Amplo | **Em parte.** As rajadas passam até 0,38 da faixa (limite 0,4). A Shikai ganha na cor e no gelo, mas o Corte Amplo ocupa mais espaço que um golpe comum dela |
| 6. Revestimento | Sim. No 121 ainda caem alguns flocos soltos, sem geada no corpo |
| 7. Choque Frio | Sim. A geada some cerca de 2 ticks antes do fim da lentidão |
| 8. Mão acima da barra, mira livre | Sim nos quadros vistos |
| 9. Capturas | Primeira pessoa, lado e conforto nas quatro; neve e noite na 1 e na 4; pelo alvo na 2, na 3 e na 4; 24 blocos na 2 |
| 10. Régua de fluidez | Nota minha, a conferir pelo usuário: 10, 10, 9 e 11, como esperado |
| 11. Compras antigas | Sim, com teste para cada espaço |

**Custo medido** (processador por quadro, neste Mac, na versão final; poucas dezenas de quadros por técnica)

| | Mediana | 5% piores quadros | Teto da ficha |
|---|---|---|---|
| Saque das Costas | 0,06 ms | 0,39 | 0,30 |
| Corte Amplo | 0,09 ms | 0,64 | 0,35 |
| Revestimento de Geada | 0,09 ms | 0,19 | 0,25 |
| Revestimento, depois do tick 20 | 0,09 ms de fora, 0,05 em primeira pessoa | 0,11 e 0,06 | 0,05 |
| Choque Frio | 0,07 ms | 0,35 | 0,30 |

A mediana cabe no teto, menos a do Revestimento visto de fora depois do tick 20. Os 5% piores passam do teto na 1, na 2 e na 4. O pior quadro isolado foi 2,38 ms, na 4. Faces no pico: 2.983, 3.237, 881 e 1.880; a 1 e a 4 passam um pouco do previsto.

**Não testado:** segundo jogador e servidor dedicado de verdade; armadura por cima da geada; capa e élitros com a bainha nas costas (pela medida, atravessam); bloquear ou esquivar no meio do golpe; combate de verdade, fora do gravador.

**Limites conhecidos:** em primeira pessoa, o vento do Saque das Costas parece uma tábua fina por um instante; com o shader, a geada do chão fica mais pontilhada.

**Cor do cabo:** fica o verde `#2F6B66`, do mangá colorido (decisão do usuário, 31/12). No anime o cabo é lilás. [As duas lado a lado](jogo-espada-cabo.jpg).
