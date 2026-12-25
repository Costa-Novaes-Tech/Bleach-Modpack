# B4: desenho dos dois espíritos e dos dois Mundos Interiores (24/12/2026)

**Estado:** aprovado pelo usuário em 24/12/2026, com os dois ajustes da seção 11 e o jogador sem reflexo até ouvir o nome (seção 9). Em produção: passo 1 da seção 8, os dois espíritos.
Plano do bloco: [b4-questlines-shikai](../b4-questlines-shikai-2026-12-24.md). Rascunhos das texturas: pasta `rascunhos/`.

![Espíritos](espiritos.jpg)
![Mundos Interiores](mundos-interiores.jpg)

As imagens são desenho próprio, feito por um renderizador fora do jogo, com caixas, texturas e luz no estilo do Minecraft. Não são capturas.

## 1. O que a obra mostra e o que é nosso

| Ponto | Fonte |
|---|---|
| Senbonzakura: máscara **vermelha** de boca preta e dentes dourados, testeira de três pétalas de ouro, placas douradas dos lados, cabelo comprido preso no alto, armadura vermelha e ouro, quimono roxo de listras brancas | **Só anime**, arco das Zanpakutōs. Vi quadros dos eps. 231, 238, 240, 241, 252, 254, 256 e 263 |
| Ele solta a Shikai com a espada em pé diante do rosto. Orgulhoso, impaciente, nunca tira a máscara | Anime, mesmo arco; a máscara, no extra do ep. 257 |
| Benihime: olhos fechados, testa alta, pele de boneca, juntas aparentes, laços de cabelo, duas mechas até o chão, quimono vermelho, saída por uma fenda de cortina preta | Mangá, caps. 664 e 665; anime, ep. 408 |
| Benihime "não é boazinha" | Mangá, cap. 66 |
| Cada Mundo Interior é único | Bleach Wiki, que cita o cap. 110. Vi o do Ichigo (caps. 63, 110, 409 e 410) |
| Mundo Interior da Senbonzakura e da Benihime | **Não encontrei.** Os dois cenários são criação nossa |
| Benihime do tamanho de uma pessoa, fora da Bankai, com espada na mão | Adaptação nossa |

**Correção no plano do B4:** ele fala em "máscara dourada". O anime mostra a máscara vermelha; o ouro está na testeira, nas placas e nos dentes. O esboço antigo também está errado nisso.

## 2. Os espíritos

### Traços que não podem faltar

| Senbonzakura | Benihime |
|---|---|
| Vermelho no rosto e três pétalas de ouro na testa | Dois laços grandes no alto e dois pequenos ao lado do rosto |
| Boca preta com duas fileiras de dentes de ouro | Olhos fechados, sempre |
| Rabo de cavalo que passa da cintura, laço branco com duas alças | Duas mechas escuras na frente, até a barra |
| Ombreiras largas, roxo com listras brancas | Braços nus de porcelana, com linha de junta no ombro, no cotovelo e no pulso; pontinhos de costura só na cava |
| Faixa branca que termina em rosa rasgado | Quimono fechado no tronco e na saia: só rosto, pescoço, braços e mãos aparecem |

Os rostos não são os do Byakuya nem do Urahara. A Benihime usa a mesma família de cores da boneca da Bankai (marfim, carmesim, preto, ouro). A boneca não muda.

### Como construir

| Peça | Medida |
|---|---|
| Base | `HumanoidMobRenderer` com `PlayerModel`, como o `StoryRenjiRenderer` |
| Textura do corpo | 64x64, uma por espírito |
| Peças extras | Uma camada com textura própria de 128x64. Cerca de 60 caixas no samurai e 80 nela, com corpo e espada |
| Escala | Senbonzakura 1,06; Benihime 0,98; jogador 0,94 |
| Altura com o cabelo | 2,5 blocos e 2,45 blocos |
| Área de acerto (largura x altura) | 0,7 x 2,1 e 0,6 x 1,95. Cabelo e laços **não** contam |
| Ossos extras, samurai | Rabo de cavalo em 3 partes, 2 ombreiras, 2 pontas da faixa |
| Ossos extras, Benihime | 2 mechas, laços presos à cabeça, saia |

### Poses e jeito de andar

| | Senbonzakura | Benihime |
|---|---|---|
| **Parado** | Reto, espada baixa. O cabelo se mexe devagar | Imóvel. A cabeça cai de lado de vez em quando, com atraso |
| **Guarda** | Espada em pé diante do rosto: anuncia as pétalas | Mão esquerda erguida puxando a linha: anuncia a rede |
| **Andar** | Passos lentos, tronco firme. Rabo e faixa chegam depois | Desliza, sem passo e sem balanço. Os braços vão em pequenos trancos, como marionete |
| **Ataque** | Corte curto e direto, volta logo à guarda | O corpo vai antes; o braço livre, o cabelo e a cabeça chegam depois |
| **Nome dito** | Espada baixa e uma reverência curta | Solta a linha. Os olhos continuam fechados |

## 3. Mundo da Senbonzakura: o espelho que diz a verdade

**A ideia:** em cima, cerejeiras; no reflexo, espadas. O espelho mostra o que cada coisa é. O samurai reflete uma espada. O jogador não reflete nada até ouvir o nome.

| Item | Ficha |
|---|---|
| Chão | Água parada, em que se anda. **Bloco novo**, translúcido, de colisão cheia, #2A2150. As faces entre dois iguais não são desenhadas |
| Reflexo | Não é espelho real: é uma segunda construção, logo abaixo do chão |
| Avenida | 10 pares de árvores, a 19 blocos do centro de cada lado, uma a cada 14 blocos |
| Árvore | Tronco 2x2 de 8 de altura, copa até 18. Perto de 700 blocos. `cherry_log` escuro e `cherry_leaves` |
| Lâmina | 3 de largura, 1 de espessura, 16 de altura. Perto de 45 blocos. `smooth_quartz` e `calcite`, fio de `pearlescent_froglight` |
| Lua | Imensa, no fim da avenida, cortada pelo horizonte. Desenhada no céu, com o reflexo |
| Céu | Rosa #F6DCE6 no horizonte, #A487BE no meio, #141031 no alto. Hora parada |
| Névoa e luz | Névoa rosa-lilás #DBBAD6, de 42 a 190 blocos. Luz clara, um pouco fria |

**O nome:** um par de cada vez, do jogador para a lua, as árvores se desfazem em pétalas e as lâminas sobem. As árvores passam para o reflexo e surge a espada do jogador sob os pés dele. Um par a cada 8 ticks, 4 segundos ao todo. A fila de lâminas é a imagem da Bankai no anime (ep. 240), aqui só como promessa: ela não ataca.

## 4. Mundo da Benihime: o mundo costurado

**A ideia:** uma costura carmesim corta o chão, sobe pelo céu e fecha o mundo. A agulha está parada onde a costura termina, e a linha acaba na mão dela.

| Item | Ficha |
|---|---|
| Chão | Porcelana marfim #E9DFD3, em placas de 13x17 com junta fina #A08D83. `calcite`, `smooth_quartz` e `bone_block` |
| Costura no chão | Pano escuro de 2 a 3 blocos de largura, no nível do chão, com linha fina de luz. Não é buraco e **não pode parecer ferida nem sangue** |
| Céu | Cortina preta em pregas, com a costura até o alto. Só desenho, nenhum bloco |
| Pontos | Linha carmesim #E3143F com miolo #FFD0D8, um a cada 3,6 blocos, só depois da agulha. Reusa o `CrimsonThread` |
| Agulha | 19 blocos de altura, a 13 do centro. É um modelo, **sem colisão**, para não travar as técnicas |
| Passos do jogador | Cada passo deixa um ponto pequeno, que some em 5 segundos. No máximo 24 |
| Névoa e luz | Preta, de 26 a 96 blocos. Luz clara e levemente quente |

O chão claro faz a rede, os avisos e o quimono vermelho aparecerem bem.

**A chegada:** dois panos surgem do nada e ela sai pela fresta, como na Bankai.
**O nome:** a agulha sai, a linha corre pelos furos e o céu abre como porta de duas folhas, com seda clara e carmesim atrás. Dura 4 segundos.

## 5. Dimensão e área de duelo

- Duas dimensões planas, uma por espada, no modelo do `dangai`: hora fixa, sem criaturas, sem clima, altura 128.
- Cada uma precisa de céu próprio no cliente (`DimensionSpecialEffects`). Não encontrei nenhum no mod: será o primeiro.
- Cada jogador recebe um lugar só dele, a pelo menos 512 blocos do próximo.

| Técnica da Shikai | Alcance no código |
|---|---|
| Senbonzakura: corte / corrente / convergência | 8 / 14 / 11, mais 5 de raio (16) |
| Benihime: Nake / Shibari | 14 / 12, mais 10 de raio (22) |

- **Área do duelo: 26 x 32 blocos.** O espírito não sai dela.
- **Chão livre em volta:** no mínimo 34 x 60 na Senbonzakura, entre os troncos, e 80 x 80 na Benihime.
- A rede tem 20 blocos de diâmetro, então o jogador precisa poder correr **para fora** da área de 26 sem bater em parede.
- Nada sólido abaixo de 6 blocos de altura dentro da área: a menor folha da copa fica nessa altura.
- No limite do chão livre, a névoa fecha e o jogador é levado de volta com suavidade. Nunca cai no vazio.

## 6. Custo e conforto

| Ponto | Limite |
|---|---|
| Espírito | 1 por jogador, sem partícula constante |
| Blocos por lugar (Senbonzakura) | Perto de 15 mil nas árvores e lâminas, fora o chão. Montar em partes, antes da entrada |
| Troca no momento do nome | Perto de 3 mil blocos por par. **É o ponto mais caro:** medir primeiro. Se travar, trocar só os 5 pares mais próximos e esconder o resto com pétalas |
| Pétalas no ar | 150 no normal, 40 no reduzido |
| Céu da Benihime | Desenhado uma vez e guardado |

- Sem clarão: as duas cenas do nome abrem aos poucos. Vale o limite do `FlashBudget`.
- Movimento reduzido: a troca vira uma passagem suave, sem pétalas rodando nem linha correndo.
- Câmera sempre do jogador. Os avisos de área nunca se apagam e têm desenho, além da cor.

## 7. Critérios de aceite

1. A 10 blocos, em 1920x1080, dá para dizer quem é cada espírito só pela forma.
2. A máscara lê como rosto vermelho com ouro, e não como capacete dourado.
3. Nenhuma pele da Benihime aparece além de rosto, pescoço, braços e mãos, em nenhuma pose. Tronco e saia sempre cobertos.
4. Ela combina com a boneca da Bankai lado a lado, sem mudar a boneca.
5. Cabelo, braços e faixa não atravessam o corpo ao andar, cortar e guardar.
6. Uma captura parada de cada mundo, sem espírito, já diz de que espada ele é.
7. O reflexo não pisca nem some ao correr e ao pular, com gráficos rápidos e fabulosos.
8. Ninguém vê a costura do chão como sangue.
9. As técnicas da Shikai chegam ao alcance inteiro, sem parar em cenário.
10. A troca do nome não derruba os quadros abaixo de 30 no computador de teste.

## 8. Ordem sugerida

1. Os dois espíritos, só modelo e poses, num mundo plano.
2. Bloco do espelho e uma avenida de 3 pares, para medir o custo e o reflexo.
3. Céu da Benihime, agulha e costura.
4. As cenas de chegada e do nome.

Arquivos por perto: `StoryRenjiRenderer`, `CrimsonThread`, `VisualComfort`, `FlashBudget`, `AreaWarnings`, `ModBlocks`, `BleachDimensions` e os JSON do `dangai`.

## 9. Pergunta

**O jogador fica sem reflexo até ouvir o nome?** É invenção nossa e diz algo sobre ele: "ainda não sou uma espada". **Recomendo que sim.** É o que dá peso à cena final, e não custa nada: basta não desenhar o reflexo.

## 10. O que está mais fraco

- **O rosto da Benihime:** em 8x8 pixels, olho fechado e olho escuro ficam parecidos. A pálpebra clara ajuda; conferir no jogo.
- **O reflexo:** só fica bom se a água translúcida se comportar. Por isso é o segundo passo, antes de construir tudo.
- **O andar de marionete:** as imagens mostram a pose, não o movimento. Só um vídeo prova.

## 11. Revisão da sessão principal (24/12)

Imagens comparadas com as referências. O desenho segue como está, com dois ajustes para a produção:

1. **A costura da Benihime parece rachadura de lava,** no chão e no céu. Precisa ler como pano costurado: menos brilho por dentro, borda de tecido dobrada e pontos de linha cruzando também o chão, não só o céu.
2. **Os olhos dela:** usar a pálpebra clara com um traço fino embaixo, e não um bloco escuro inteiro.

## 12. Passo 1 produzido: os dois espíritos no jogo (24/12)

**Aprovado pelo usuário em 24/12/2026, com cinco ajustes de aparência**, vistos na comparação com o anime e o mangá: na Senbonzakura, a flor da testa em pétalas largas, as placas douradas das bochechas e a armadura do peito continuando nos ombros; na Benihime, laços de cabelo grossos e lábios claros. Os ajustes prontos estão no fim desta seção; o passo 2 está na seção 13.

![Frente, lado, costas e rosto](espiritos-previa-quadro.jpg)
![Poses](espiritos-previa-poses.jpg)
![A 10 blocos e ao lado da boneca da Bankai](espiritos-previa-10blocos-e-boneca.jpg)

Vídeos: [Senbonzakura](espiritos-previa-senbonzakura.mp4) e [Benihime](espiritos-previa-benihime.mp4). Cada um tem parado, andar, guarda, ataque (normal e 4x mais lento), nome, 10 blocos e noite.

### O que se vê

| | Senbonzakura | Benihime |
|---|---|---|
| **Parado** | Respira pouco. De vez em quando a ponta da espada bate no ar e o rosto se vira: impaciência | Imóvel. A cabeça cai de lado, balança e é puxada de volta em dois trancos |
| **Andar** | O pé de apoio fica parado no chão; o tronco não cede | Desliza. Os braços ficam pendurados pelos cotovelos e mudam de altura em trancos, um de cada vez |
| **Guarda** | Espada em pé diante do rosto | Tira a linha carmesim do cabo da espada e puxa; dá um puxão de vez em quando |
| **Ataque** | Corte curto do ombro ao quadril; o golpe cai no tick 9,5 | O corpo gira antes; a espada, o braço livre, o cabelo e a cabeça vêm depois; o golpe cai no tick 11 |
| **Nome** | Baixa a espada e se curva | Abre a mão, a linha cai e some, a cabeça baixa |

- Cabelo, faixa e linha têm peso e colisão: nada disso é animação gravada.
- Para ver no jogo: `/bleachdev spirit summon <senbonzakura ou benihime> [pose]`, `spirit pose <idle, guard, walk, attack ou name>` e `spirit clear`.
- As peças e as quatro texturas saem de `tools/models/spirits/build_spirits.py`.

### O que mudou em relação à ficha

- **Os dois ganharam cotovelo.** Com braço reto, a espada não fica em pé diante do rosto nem os braços da boneca parecem puxados por fio.
- Rabo de cavalo em 4 partes, e não 3, para a curva não quebrar. O samurai tem também mechas e fitas soltas, vistas na imagem de referência.
- 77 e 100 caixas, contra as 60 e 80 previstas. De perto, o custo cabe no teto, com pouca folga.

### Critérios de aceite

| # | Critério | Resultado |
|---|---|---|
| 1 | A 10 blocos, em 1080p, dá para dizer quem é só pela forma | **Sim** de frente, na captura. De noite, os laços da Benihime quase somem contra o céu preto |
| 2 | A máscara lê como rosto vermelho com ouro | **Sim** |
| 3 | Só rosto, pescoço, braços e mãos aparecem na Benihime | **Sim**, depois da correção no fim desta seção. Ela não tem pernas desenhadas, e um teste confere caixa por caixa |
| 4 | Combina com a boneca da Bankai, sem mudar a boneca | **Sim**, lado a lado no jogo. Nenhum arquivo da boneca mudou |
| 5 | Cabelo, braços e faixa não atravessam o corpo | **Sim, com tolerância de 1,3 px** (0,08 bloco), conferida por teste em todas as poses. O pior caso dura poucos quadros, no ataque. O teste não olha o braço contra o próprio ombro e cotovelo, nem o rabo e o cabelo na raiz |

### Custo e testes

| Média por quadro | Senbonzakura | Benihime |
|---|---|---|
| Perto | 0,28 ms | 0,29 ms |
| 48 blocos | 0,23 ms | 0,43 ms (mediana 0,20) |

- Medido sem placa de vídeo, com tudo desenhado pelo processador, a 60 quadros. Inclui o envio ao desenho, que aqui pesa mais que num computador comum.
- **A 48 blocos ainda não é "quase nada".** Mover o corpo e desenhar as peças custa perto de 0,06 ms; o resto é o desenho comum do Minecraft e o envio, que não medi com outro personagem para comparar. A média da Benihime subiu por duas travadas em 134 quadros, de causa não encontrada.
- Depois da medição, só mudou a posição da ombreira do samurai.
- **GameTests:** 716 de 716, 6 novos (nascer, trocar de pose, andar e parar, salvar e carregar, não ferir nem ser ferido, comando). **Regressões:** 278 de 278, 6 novas (ossos e texturas, vestida, atravessamento, desenho rápido igual ao original, quem chega no meio, mesma animação a 20 e a 160 quadros).
- Com o mundo de GameTest reaproveitado, o teste das seis hastes da Benihime falhou duas vezes. Uma laje de pedra de outro teste, ainda não identificado, ficou no céu e tapou a mira. Com o mundo novo, tudo passa.

### O que não foi verificado

- **Computador com placa de vídeo**, com som, sombras e outros mods.
- **Dois jogadores de verdade** na mesma cena. Quem chega no meio foi conferido só por teste do esqueleto.
- **Movimento reduzido em vídeo.** Tem versão própria e passa no teste de atravessamento, mas ninguém olhou.
- **A página da Bleach Wiki**, que recusou o acesso. A máscara, a gola e as fitas vieram de uma imagem da Senbonzakura no MyAnimeList; para a Benihime não vi imagem nova, segui a ficha.
- O `/summon` cria os espíritos, mas eles não são gravados no mundo: somem ao sair. É de propósito neste passo.

### Os cinco ajustes (24/12)

**Aprovados pelo usuário em 24/12/2026, com uma correção:** a Benihime da obra não tem mangas. Conferido no cap. 664, no ep. 408 e na arte do *Brave Souls*: os braços são nus do ombro ao pulso, com mãos articuladas. O critério 3 da ficha ("só rosto, pescoço e mãos") estava errado; passa a ser rosto, pescoço, braços e mãos, com tronco e saia cobertos.

![Depois dos ajustes](espiritos-ajuste-quadro.jpg)
![A 10 blocos, de noite, a 24 blocos e com a boneca](espiritos-ajuste-distancias.jpg)

Vídeos: [Senbonzakura](espiritos-ajuste-senbonzakura.mp4) e [Benihime](espiritos-ajuste-benihime.mp4).

Quadros vistos: Senbonzakura nos eps. 231, 252, 254 e 263 e na arte do jogo *Brave Souls*; Benihime no cap. 664, no ep. 408 e na arte do *Brave Souls*. Ficaram só na pasta temporária.

| Pedido | O que foi feito |
|---|---|
| **1. Enfeite da testa** | Placa de cinco pétalas colada na testa, com a ponta sobre o nariz. As mechas saem por baixo dela |
| **2. Máscara** | Ouro nas duas bochechas, preto da boca até as narinas, dentes de ouro com presas |
| **3. Ombros** | A armadura de lâminas do peito segue sobre o ombro e veste o braço, com friso de ouro. Ela gira junto com o braço, então não há placa para atravessar |
| **4. Cabelo da Benihime** | Laços grossos de furo pequeno, topo cheio, coques com fita lilás perto das orelhas. Quase preto, com um fio claro só no contorno |
| **5. Boca da Benihime** | Rosa pálido |

**O que ainda difere da obra:**

| | Senbonzakura | Benihime |
|---|---|---|
| **Forma** | As pétalas têm pontas em degrau, não curvas. A boca é reta; na obra, faz um arco para baixo | O rosto é quadrado e o queixo não afina. Os laços têm quinas |
| **Cor** | Os olhos são duas faixas pretas; na obra, só sombra sob a placa | A pele é porcelana clara, como a da boneca da Bankai; no mangá é mais rosada |
| **Material** | O ouro não tem o brilho liso do metal | O cabelo não tem mechas soltas nem cílios desenhados |
| **Tamanho** | Os ombros são mais estreitos que na arte do jogo | Os laços são menores, em relação à cabeça, que no mangá |

**Custo, medido ao lado de um personagem comum (o Renji da campanha), na mesma cena e pela mesma chamada:**

| Média por quadro | Senbonzakura | Benihime | Renji |
|---|---|---|---|
| Perto (4 blocos) | 0,20 ms | 0,32 ms | 0,38 ms |
| Perto, sem o envio | 0,20 ms | 0,14 ms | 0,15 ms |
| 48 blocos | 0,07 ms | 0,18 ms | 0,33 ms |
| 48 blocos, sem o envio | 0,06 ms | 0,05 ms | 0,18 ms |

- **Os dois custam menos que um personagem comum.** A 48 blocos caiu de 0,23 e 0,43 ms para 0,07 e 0,18.
- A Benihime passa um pouco do teto de 0,3 de perto. A diferença é o envio, que cobra de cada corpo o desenho do anterior: ela vem logo depois do samurai. O trabalho dela mesma é 0,14.
- Além de 30 blocos entra um corpo simples, sem dedos, laços detalhados nem física de cabelo. A troca aparece se alguém procurar por ela.
- A tabela de custo mais acima é a da primeira prévia.
- **Testes:** 728 de 728 GameTests (com mundo de teste novo) e 281 de 281 regressões.

### A Benihime sem mangas (24/12)

![Benihime sem mangas, ao lado do jogador](espiritos-ajuste2-quadro.jpg)

Vídeo: [todas as poses](espiritos-ajuste2-benihime.mp4). Revistos antes de desenhar: cap. 664, ep. 408 e a arte do *Brave Souls*.

- **Braços nus do ombro ao pulso**, na porcelana do rosto, com luz de cima, sombra atrás e nas bordas. O ombro é arredondado em degraus.
- **Jeito de boneca:** linha de junta no ombro e no cotovelo, anel fino no pulso, mãos como antes.
- **Quimono:** termina numa borda carmesim na cava, com poucos pontinhos de costura. Sem ouro no braço. Gola, tronco e saia continuam fechados.
- **Movimento:** no ataque, o braço livre atrasa em relação ao tronco. Quem chega no meio do golpe vê a mesma pose. Os trancos de marionete continuam.
- **Ombros um pouco mais perto do corpo**, para o braço fino não ficar solto.
- **De longe** (além de 30 blocos) também sem manga.

**O que ainda difere da obra:** o braço é feito de caixas, então cotovelo e ombro têm quinas; na obra são lisos e mais compridos. A pele segue mais clara que no mangá.

**Custo medido de novo, na mesma cena de antes:**

| Média por quadro | Senbonzakura | Benihime | Renji |
|---|---|---|---|
| Perto (4 blocos) | 0,23 ms | 0,34 ms | 0,42 ms |
| Perto, sem o envio | 0,22 ms | 0,15 ms | 0,17 ms |
| 48 blocos | 0,09 ms | 0,19 ms | 0,35 ms |

Os três subiram perto de 10%, inclusive o Renji, que não mudou: a máquina estava mais lenta nesta rodada. Em relação a ele, a Benihime custa o mesmo que antes, e continua um pouco acima do teto de 0,3 ms de perto.

**Testes:** 759 de 759 GameTests e 282 de 282 regressões. O teste de roupa aceita pele nos braços e agora também confere que o tronco só abre na garganta. O teste de atravessamento passou a olhar os braços contra tronco, cabeça, saia, cabelo e o outro braço, com o mesmo limite de 1,3 px.

## 13. Passo 2 produzido: o espelho e três pares de árvores (24/12)

![A avenida de quatro pontos, de dia e de noite](espelho-previa-quadro.jpg)
![O mesmo ponto sem e com o reflexo](espelho-previa-comparacao.jpg)

Vídeo: [a avenida, com e sem reflexo, de dia e de noite](espelho-previa-avenida.mp4).

**Como ver no jogo:** `/bleachdev mirror open` sobe a avenida no ar, perto do jogador. `open plain` sobe sem o reflexo. `clear` desfaz tudo e devolve o jogador ao lugar de antes. Sair ou fechar o servidor também desfaz; se o jogo travar com ela aberta, os blocos ficam lá em cima. Não há missão, entrada pelo Jinzen, dimensão nem save.

**O que se vê**
- Cada árvore continua, embaixo da água, numa espada de 16 blocos, com o fio virado para dentro da avenida. O samurai continua na espada dele. O jogador não tem reflexo.
- O reflexo é uma segunda construção, como na seção 3. Ele fica certo de qualquer ponto, porque está mesmo ali.
- A espada do samurai acompanha quando ele anda. É desenhada junto com ele, sem entidade nova.

**Medida, mesmo ponto e mesma cena** (tempo do quadro inteiro, mediana de 52 quadros, média de duas rodadas, 854 x 480):

| Olho | Com reflexo | Sem reflexo | Chão de pedra no lugar do espelho |
|---|---|---|---|
| Do alto | 20,9 ms | 19,9 ms | 20,2 ms |
| Rente ao chão | 16,9 ms | 17,2 ms | 18,6 ms |
| De longe | 16,8 ms | 15,6 ms | 17,4 ms |
| Primeira pessoa | 17,3 ms | 16,8 ms | 19,3 ms |
| Andando | 19,0 ms | 19,1 ms | 18,8 ms |
| Rente ao chão, de noite | 18,5 ms | 17,8 ms | 20,7 ms |
| **Média** | **18,2 ms** | **17,7 ms** | **19,2 ms** |

O reflexo custa em média 0,5 ms (3%). A mesma cena variou até 4 ms entre uma rodada e outra, então a diferença está dentro do ruído: dá para dizer que o reflexo é barato, não o valor exato dele. O chão de espelho também não saiu mais caro que um chão de pedra.

**Contra os limites da seção 6**

| Ponto | Limite | Aqui |
|---|---|---|
| Blocos de árvores e lâminas | Perto de 15 mil | 3.822 em três pares (593 por árvore, 44 por lâmina). Dez pares dão perto de 12,7 mil, por conta |
| Montagem | Em partes, antes da entrada | 900 blocos por tick no comando. A avenida inteira de uma vez, com 7.543 blocos: 15 ms típicos, 109 ms na primeira |
| Troca no momento do nome | Perto de 3 mil por par | Perto de 2,5 mil por par, por conta. **A troca em si não foi feita nem medida:** é do passo 3 |
| Espírito | 1 por jogador, sem partícula constante | Cumprido |

Nada passou do limite, então não proponho corte agora. Se a troca do nome travar, vale o que a seção 6 já diz: trocar só os 5 pares mais próximos.

**O que está mais fraco ou não foi visto**
- O céu, a lua, a névoa rosa e a luz são do passo 3. Aqui aparece o céu comum do mundo: de dia a água fica azul-acinzentada, e não o roxo-escuro do desenho. De noite ela já fica como no desenho.
- Do alto e de longe se vê a borda do chão. Na dimensão a névoa cobre isso.
- As espadas não têm o halo rosa do desenho. Só o fio brilha. O halo seria desenho extra por cima dos blocos e não foi feito nem medido.
- O reflexo não mostra pétalas, golpes nem o ataque do samurai: a espada dele fica parada, em pé.
- Só três pares foram medidos. A avenida completa, com dez, ainda não.
- Não testei com shaders nem numa placa de vídeo de verdade: aqui o desenho é feito pelo processador, o que pesa muito mais. Vale a comparação entre as colunas, não o número absoluto.

**Testes:** 731 de 731 GameTests, 3 novos (o bloco, o tamanho e o espaço livre da avenida, subir só no ar e não deixar nada). 282 de 282 regressões, 1 nova (faces no mesmo plano).

**Junto, dois consertos da parte A:** o broche dourado do ombro piscava em listras por estar no mesmo plano do quimono, e foi afastado. As ombreiras voltaram ao teste de atravessamento, contra tudo menos o próprio braço. O teste passou a usar o tamanho desenhado das peças, e a junta do ombro tem folga própria de 2,8 px, porque gira dentro do tronco. No ataque a ombreira entrava um pouco demais na cabeça; ficou mais baixa. Os vídeos dos espíritos são de antes desses dois consertos; o quadro parado é de depois.

**Aprovado pelo usuário em 24/12**, junto da construção do mundo completo da Senbonzakura com três ajustes, achados na comparação com o desenho:

1. **As lâminas parecem postes.** Têm de se ler como katanas: fio limpo, ponta inclinada e brilho rosa, como no desenho.
2. **As árvores estão simples demais.** Falta a base alargada do tronco e uma copa irregular e pendente.
3. **A água fica azul-acinzentada de dia.** Na dimensão ela é sempre roxo-escura.

Entram também os 10 pares, o céu com a lua, a névoa e a luz, e a cena do nome, medida antes do acabamento. O resultado vai para a seção 14.

## 14. Mundo da Senbonzakura completo (24 e 25/12)

**Estado:** aprovado pelo usuário em 25/12, com dois ajustes (no fim desta seção). Sem missão, sem duelo e com a trava da Shikai ainda desligada.

![Desenho aprovado e jogo, lado a lado](mundo-senbonzakura-comparacao.jpg)

| Vídeo | Normal | Movimento reduzido |
|---|---|---|
| Chegada | [ver](mundo-senbonzakura-chegada.mp4) | [ver](mundo-senbonzakura-chegada-reduzido.mp4) |
| Avenida em primeira pessoa | [ver](mundo-senbonzakura-avenida.mp4) | [ver](mundo-senbonzakura-avenida-reduzido.mp4) |
| Cena do nome | [de trás](mundo-senbonzakura-nome.mp4), [primeira pessoa](mundo-senbonzakura-nome-primeira-pessoa.mp4) | [de trás](mundo-senbonzakura-nome-reduzido.mp4) |

**Como ver no jogo:** `/bleachdev innerworld scene arrival` monta o lugar, leva o jogador e põe o samurai à frente. `scene name` toca a cena do nome, uma vez por visita. `scene trees` volta às árvores. `/bleachdev innerworld leave` sai.

### A cena do nome, medida antes do acabamento

Protótipo: todos os blocos da cena trocados de verdade, em cima e embaixo, de 2,7 a 3,2 mil por par.

| 854 x 480, desenho pelo processador | Mediana | 95% | Pior |
|---|---|---|---|
| Quadro parado | 42,1 ms | 50,4 ms | 77,6 ms |
| Quadro durante a troca | 42,4 ms | 52,2 ms | 74,3 ms |
| Tick do servidor durante a troca | 3,2 ms | 7,5 ms | 11,2 ms |

**A troca cabia inteira.** Não foi preciso cortar para 5 pares. O caro era a cena parada: só o chão custava 15 ms.

**Solução escolhida:** as árvores de cima são blocos; as lâminas e tudo o que se vê na água são malhas prontas, desenhadas no cliente. Motivos:
- Uma lâmina de blocos nunca teria fio limpo nem ponta inclinada, que era o primeiro ajuste pedido.
- A malha sobe sem degraus. Com blocos, ela apareceria de uma vez.
- O servidor troca só a parte de cima. As árvores se desfazem por cima da troca, que assim não aparece.

### Medida da versão final

| Cena | Mediana | 95% | Pior |
|---|---|---|---|
| Parado, 10 pares | 20,7 ms | 26,8 ms | 34,2 ms |
| Cena do nome | 28,9 ms | 44,3 ms | 59,2 ms |
| Cena do nome, reduzido | 25,9 ms | 33,7 ms | 40,2 ms |
| Tick do servidor na cena do nome | 3,2 ms | 7,2 ms | 11,6 ms |

- **Critério 10 (30 quadros por segundo, 33 ms):** a mediana passa. Nesta máquina sem placa de vídeo, parte dos quadros da cena normal passa de 33 ms.
- **Chão:** é a própria dimensão, até onde a vista alcança, desenhado em placas de 2 x 2. Por isso não tem borda.
- **Montagem:** 900 blocos por tick, começando na meditação do Jinzen. A fatia mais lenta levou 3,5 ms. Se faltar algo na hora de entrar, o resto é posto de uma vez: de 14 a 95 ms, e perto de 1 s na primeira entrada depois de abrir o mundo, que inclui criar o terreno.
- **Sem clarão:** a média de brilho nunca muda mais de 1% de um quadro para o outro, nas duas cenas. Nada pisca, então o `FlashBudget` não precisou entrar.
- **Pétalas:** no máximo 150, e 40 no reduzido. Os quadradinhos em que a árvore se desfaz são a própria árvore e não entram nessa conta.

### As lâminas e a obra

Vi, na galeria da Bleach Wiki, quadros dos eps. 52, 58, 240, 289 e 371 e dos caps. 142, 161 e 301. A comparação lado a lado foi entregue fora do repositório.

| Ponto | Obra | Aqui |
|---|---|---|
| Fio e ponta | Fio para fora, ponta caindo para dentro da avenida | Igual |
| Curva | Corpo quase reto, curva só no alto | Igual |
| Faixa clara | Acompanha o fio até a ponta | Igual |
| Pé | Anéis na água (ep. 240) | Igual, ao subir |
| Proporção | Perto de 1 para 14 | 1 para 7,5, mais larga |
| Quantidade | Fila cerrada, dezenas por lado | 10 por lado, a 14 blocos |
| Cor | Aço cinza; rosa só quando se desfazem | Aço azulado com contorno rosa sempre |

O cenário é criação nossa. Só a forma e a posição das lâminas seguem a obra.

### O que ficou diferente do desenho e da ficha

- **Fio:** a seção 13 o punha para dentro da avenida. Ficou para fora, como na obra.
- **Lâmina:** 2,4 de largura por 18 de altura, no lugar de 3 por 16, para não parecer poste.
- **Folhas:** bloco próprio (`inner_blossom`), porque o `cherry_leaves` tem salpicos verdes.
- **Árvores:** a 20 blocos do centro, e não a 19. Com as raízes largas, só assim sobram os 34 livres.
- **Primeiro par:** fica 15 blocos atrás do jogador, para o mundo não acabar às costas dele.
- **Cena do nome:** 86 ticks (4,3 s). O último par começa em 3,6 s e precisa de tempo para terminar.
- **Pétalas:** menos que no desenho, que mostra centenas. Vale o limite de 150.
- **A espada no reflexo do samurai** não tem o brilho do desenho. É da sessão dos espíritos.
- **Vista de cima da comparação:** a câmera do jogo está mais alta que a do desenho.

### Entrada, saída e testes

- Cada visita confere o lugar bloco a bloco antes de o jogador entrar, inclusive o emprestado. Cena cortada por saída, morte, queda ou travamento do servidor é consertada aí.
- Quem já tinha a dimensão num mundo antigo tem o piso de pedra trocado por água quando o trecho carrega.
- **Testes:** 785 de 785 GameTests, 8 deles deste mundo (área livre, montagem antes da entrada, um par de cada vez, cena cortada por saída, morte, queda ou outra dimensão, travamento, lugar emprestado sujo, dois jogadores, piso antigo). 288 de 288 regressões, 1 nova (a forma da lâmina).

### O que não foi verificado

- Placa de vídeo de verdade, shaders (Oculus) e gráficos rápidos ou fabulosos.
- Os sons da chegada e do nome: a máquina de teste não tem áudio.
- Dois clientes reais ao mesmo tempo, morte e queda reais no meio da cena, e um mundo antigo real. Isso foi testado só com jogadores falsos.
- A entrada pelo Jinzen num cliente, porque a trava está desligada.
- As técnicas da Shikai batendo no cenário (critério 9): fica para o duelo.
- Distância de visão abaixo de 12: a névoa fecha antes, por conta, mas não vi.

### Revisão da sessão principal (25/12)

- Sete vídeos vistos quadro a quadro e comparados com o ep. 240 e o cap. 301: lado do fio, ponta para dentro e fila até o fundo iguais. Diferem a cor (brilho rosa, pedido do usuário) e o tamanho.
- 786 de 786 GameTests e **287** regressões. O 288 acima contou também a linha do resumo.

### Os dois ajustes depois da aprovação (25/12)

O usuário aprovou o mundo com dois ajustes.

**1. Ondas ao andar: feito.** Vídeos: [terceira pessoa](mundo-senbonzakura-andar-terceira-pessoa.mp4), [de lado](mundo-senbonzakura-andar-de-lado.mp4), [primeira pessoa](mundo-senbonzakura-andar-primeira-pessoa.mp4), [salto](mundo-senbonzakura-andar-salto.mp4), [movimento reduzido](mundo-senbonzakura-andar-reduzido.mp4).
- Uma onda por passada, no pé que pisa, no mesmo ritmo da animação das pernas. Nasce pequena, cresce, afina e some.
- Alcance: 0,8 bloco agachado, 1,9 andando, 2,5 correndo. Queda de salto, de 2,4 a 5. Shunpo, uma onda na saída e outra na chegada.
- Vale para todo jogador e para o espírito. Parado, só a onda lenta. No movimento reduzido, metade das passadas e quase sem crescer.
- **Em primeira pessoa, olhando para a frente, ninguém vê os próprios pés.** Só para o próprio jogador, a onda nasce 2,7 blocos à frente. Olhando para baixo, ela volta para o pé.
- O bloco da água deixou de soltar farelos quando alguém corre ou cai nele.

| Custo do quadro (mediana, 854 x 480) | Antes | Depois |
|---|---|---|
| Parado | 19,3 ms | 18,8 ms |
| Andando | 19,6 ms | 19,8 ms |
| Correndo | 18,7 ms | 19,8 ms |

A diferença está dentro do ruído. O limite de anéis subiu de 36 para 110. Só cliente, sem pacote novo.

**2. Fundo mais escuro: teste, à espera da escolha do usuário.** Vídeos da cena do nome: [B](mundo-senbonzakura-fundo-b-nome.mp4), [C](mundo-senbonzakura-fundo-c-nome.mp4).

![A atual, B um pouco mais escuro, C mais escuro](mundo-senbonzakura-fundo-abc.jpg)

- Mudam só o céu, a névoa, o halo da lua e o reflexo do céu. A lua, as lâminas, as árvores e o samurai não mudam.
- **O padrão continua A.** No jogo, `/bleachfundo a`, `b` ou `c` troca na hora, até fechar o jogo. Também vale `-Dbleachmod.mirrorBackdrop=B`.
- Nos quadros, as árvores do fundo continuam rosadas em B e C, e o fio das lâminas aparece mais do que em A.
- Depois da escolha, tirar o comando e as variantes que sobrarem.

**Testes:** 786 de 786 GameTests e 291 cenários de regressão, 3 novos (ritmo e lado das passadas, queda e Shunpo, forma da onda). `groundSlamRespectsWallsAndElevatedVictims` falhou em duas rodadas com o mundo de teste reaproveitado e passou com ele limpo. Parece sobra de rodada antiga, mas a causa exata não foi achada.

**Não verificado neste ajuste:** ondas de outro jogador real e do samurai andando, Shunpo de verdade (o vídeo usa um salto de posição de 7 blocos), e B e C na chegada com a névoa abrindo.

## 15. O mundo da Benihime no jogo (25/12)

![O desenho aprovado e o jogo, nos mesmos ângulos](mundo-benihime-comparacao.jpg)
![A costura do chão, na altura dos olhos e do alto](mundo-benihime-costura.jpg)

Vídeos, sempre da câmera do jogador: [chegada](mundo-benihime-chegada.mp4), [andando](mundo-benihime-andando.mp4), [cena do nome](mundo-benihime-nome.mp4). Com movimento reduzido: [chegada](mundo-benihime-chegada-reduzido.mp4), [cena do nome](mundo-benihime-nome-reduzido.mp4).

**Como ver no jogo:** `/bleachdev innerworld scene benihime arrival`, `name` e `close`. O comando leva o jogador até lá se ele estiver fora. `close` fecha o céu para ver de novo. Nenhuma missão chama as cenas ainda, e `ShikaiTrial.READY` continua vazio.

**O que se vê**
- **Chão:** porcelana marfim em placas de 13 x 17, com junta de um pixel. É a própria dimensão que o faz, então ele não acaba e nada precisa ser montado antes da visita.
- **Costura do chão:** dois panos roxo-escuros puxados um contra o outro. Os pontos são inclinados, de tamanhos e distâncias diferentes, alguns em X, e o pano repuxa em cada furo. A largura varia. A luz só aparece nas frestas entre um ponto e outro.
- **Sala de cortina:** pregas pretas que sobem e se fecham no alto, com a costura do norte até o topo. A malha é feita uma vez e guardada.
- **Agulha:** 19 blocos, sem colisão, com um fio até a mão dela e outro até o primeiro ponto. Depois dela, a costura já está fechada, com um ponto grande a cada 3,6 blocos.
- **Passos:** cada passo deixa um ponto cruzado, ligado ao anterior por um fio. Some em 5 s, no máximo 24.
- **Chegada (6,2 s):** duas cortinas altas e retas caem do escuro, de 10,6 blocos. Uma fresta acende, a mão dela agarra a borda e puxa o pano, e só então ela sai e pega a linha. As cortinas sobem de volta.
- **Nome (4 s):** a agulha sai, os pontos se soltam um a um até o alto e o céu abre de baixo para cima, com seda clara e carmesim atrás.
- **Movimento reduzido:** na chegada, os panos aparecem e somem no lugar, e ela já está lá. No nome, um céu dá lugar ao outro, sem linha correndo.

**Comparado com a obra.** Quadros vistos: cap. 664 e 665, e o trecho da Bankai no ep. 408. Ficaram só na pasta temporária.

| Na obra | Aqui |
|---|---|
| Primeiro uma fenda fina no escuro, depois ela na abertura | Mesma ordem |
| Panos quase pretos, e dentro também é escuro | Panos quase pretos, com roxo só no brilho das pregas. **Diferente:** há luz rosada dentro, como no desenho aprovado |
| A mão agarra a borda do pano antes de ela sair | Igual, em tamanho de gente: na obra a mão é gigante e enche o quadro |
| A costura é uma linha fina com tracinhos cruzando | O ponto dos passos e a linha do chão seguem isso |
| Linha clara, quase branca, no anime; preta no mangá | Carmesim, como no desenho aprovado e nas técnicas do mod |

O mundo em si é criação nossa: a obra não o mostra.

**Medida** (tempo do quadro inteiro, 854 x 480, desenhado pelo processador). "Sem" é a mesma cena sem céu, agulha, linha e cenas:

| Cena | Sem | Com | 5% piores, com |
|---|---|---|---|
| Parado, de fora | 23,4 ms | 26,1 ms | 31,3 ms |
| Parado, primeira pessoa | 21,3 ms | 26,0 ms | 35,3 ms |
| Chegada | 20,9 ms | 22,5 ms | 28,5 ms |
| Nome (rodada anterior à revisão) | 27,9 ms | 28,0 ms | 33,5 ms |
| Nome, movimento reduzido (idem) | não medido | 29,1 ms | 32,2 ms |

- São medianas de 60 a 192 quadros, uma rodada só, e a máquina varia de uma para outra. Leia como "de quase nada a 5 ms aqui".
- Todas ficam acima de 30 quadros por segundo na mediana. Nos 5% piores, a primeira pessoa e o nome passam um pouco do limite de 33,3 ms.
- O que o jogo gasta para montar o desenho, fora a placa: céu perto de 0,6 ms, resto 1,2 a 1,8 ms, com picos isolados de até 8,5 ms.
- Nada precisou ser cortado do desenho.

**O que ficou diferente do desenho**
- O chão usa dois blocos novos em vez de `calcite`, `smooth_quartz` e `bone_block`: a junta fina não cabe num bloco comum, e a cor do desenho é única.
- A costura do chão é mais escura que no desenho, sem a linha de luz contínua. É o ajuste pedido.
- No céu os pontos ficam a 6,8 blocos um do outro, e não a 3,6. De tão longe, 3,6 virava uma escada de linhas.
- A sala tem 84 blocos de raio, então a cortina parece um pouco mais longe que no desenho.
- As cortinas da chegada têm laterais e fundo, dobrados em ângulo reto, para ela não aparecer por trás nem de lado. São mais altas que no desenho.

**O que não foi verificado**
- Placa de vídeo de verdade, shaders e Embeddium.
- Servidor dedicado com dois clientes. Dois jogadores ao mesmo tempo só têm GameTest.
- As técnicas da Shikai lá dentro: ainda são recusadas. O chão livre de 80 x 80 está testado, o alcance não.
- Som: nenhuma das cenas tem.
- Se alguém ainda lê a costura como sangue: quem decide é o olho do usuário.

**Testes:** 786 de 786 GameTests, 6 deste mundo (chão livre de 80 x 80, lugar sujo, lugar emprestado sujo, chegada com a mão na borda, nome interrompido com dois jogadores ao mesmo tempo, cenas só no mundo certo). 292 de 292 regressões, 6 deste mundo (sala, portas do céu, pontos do céu, passos, cortinas sem encostar nela, pontos desiguais do chão). Contagem depois de juntar o trabalho das outras sessões.

**Um teste antigo falhou uma vez em cinco rodadas:** `clearingTargetDuringWindupCancelsTheOriginalAttack`, do chefe Hollow (o alvo perdeu 4 de vida). Na rodada seguinte, com o mesmo código, passou. A causa não foi achada, e nada deste mundo mexe nesse chefe.

### Revisão da chegada e da costura (25/12)

A sessão principal viu os vídeos quadro a quadro e pediu três correções, todas feitas:

1. **Os panos pareciam saia ou tenda.** Viraram cortinas de palco, retas, de frente para o jogador, que caem do alto e se abrem no meio.
2. **A costura do chão parecia trilho de trem.** Ganhou pontos desiguais, pano repuxado e luz só nas frestas. O pano saiu do vinho para o roxo-escuro, para não lembrar ferida.
3. **A mão na borda do pano.** Coube numa pose nova do espírito (`REACH`), só com quadros-chave: nenhum osso, caixa ou textura mudou.

No movimento reduzido, a cortina aparece fechada na frente do lugar dela e some. Ela não mostra a mão, e o pano ocupa o lado esquerdo da tela por uns 4 segundos.
