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
| Ombreiras largas, roxo com listras brancas | Mãos de porcelana com juntas; costura clara no ombro e na frente |
| Faixa branca que termina em rosa rasgado | Vestida por inteiro: só rosto, pescoço e mãos aparecem |

Os rostos não são os do Byakuya nem do Urahara. A Benihime usa a mesma família de cores da boneca da Bankai (marfim, carmesim, preto, ouro). A boneca não muda.

### Como construir

| Peça | Medida |
|---|---|
| Base | `HumanoidMobRenderer` com `PlayerModel`, como o `StoryRenjiRenderer` |
| Textura do corpo | 64x64, uma por espírito |
| Peças extras | Uma camada com textura própria de 128x64. Cerca de 60 caixas no samurai e 80 nela, com corpo e espada |
| Escala | Senbonzakura 1,06; Benihime 0,98; jogador 0,94 |
| Altura com o cabelo | 2,5 blocos e 2,45 blocos |
| Área de acerto (largura x altura) | 0,7 x 2,1 e 0,6 x 1,95. Cabelo, laços e mangas **não** contam |
| Ossos extras, samurai | Rabo de cavalo em 3 partes, 2 ombreiras, 2 pontas da faixa |
| Ossos extras, Benihime | 2 mechas, 2 mangas pendentes, laços presos à cabeça, saia |

### Poses e jeito de andar

| | Senbonzakura | Benihime |
|---|---|---|
| **Parado** | Reto, espada baixa. O cabelo se mexe devagar | Imóvel. A cabeça cai de lado de vez em quando, com atraso |
| **Guarda** | Espada em pé diante do rosto: anuncia as pétalas | Mão esquerda erguida puxando a linha: anuncia a rede |
| **Andar** | Passos lentos, tronco firme. Rabo e faixa chegam depois | Desliza, sem passo e sem balanço. Os braços vão em pequenos trancos, como marionete |
| **Ataque** | Corte curto e direto, volta logo à guarda | O corpo vai antes; a manga e a cabeça chegam depois |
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
3. Nenhuma pele da Benihime aparece além de rosto, pescoço e mãos, em nenhuma pose.
4. Ela combina com a boneca da Bankai lado a lado, sem mudar a boneca.
5. Cabelo, mangas e faixa não atravessam o corpo ao andar, cortar e guardar.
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
