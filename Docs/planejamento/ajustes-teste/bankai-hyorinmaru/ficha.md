# Bankai da Hyōrinmaru no jogo: corpo, liberação, lâmina e cauda (01/01/2027)

**Estado:** aprovado pelo Tarso em 01/01/2027, com cinco ajustes, já feitos: cauda por trás das asas, acabamento de cristal do anime atual, proteção do alvo, pose do jogador e a espada com a guarda em estrela. É a primeira entrega da Bankai. As quatro técnicas da barra não mudaram de regra nem de desenho.

**O que o jogador sente:** um menino pequeno dentro de um dragão enorme. O braço da espada é a cabeça do dragão, também em primeira pessoa. Ao bater três vezes, a lâmina chega e a cauda fecha o círculo depois.

## 1. O corpo

| Peça | Desenho | Obra |
|---|---|---|
| Asas | Osso grosso e 22 feixes de cristal por asa: 11 longos, que descem até o chão, e 11 curtos por cima das raízes. Cada feixe tem de quatro a seis cristais retos e pontudos, desiguais, que se cruzam | forma: caps. 170, 208; acabamento: anime atual |
| Braço da espada | O braço **é** o dragão: o pescoço sai do ombro e a cabeça fica no lugar da mão. O braço do boneco não é desenhado enquanto ele está lá. A estrela da guarda fica inteira na frente do focinho e a lâmina para fora | caps. 170, 234; ep. 120 |
| Cauda | Nasce nas costas, sobe **por trás** da asa da espada e aparece por cima dela, com a argola em volta da flor. Nunca atravessa uma pena. Correndo, desenrola e estica entre as duas asas fechadas | cap. 170 |
| Flores | Três, roxas, doze pétalas. Cada pétala vale um doze avos do reiatsu que falta para a forma cair | ep. 120; caps. 208, 670 |
| Outra mão, gola e pés | Manga de gelo quebrado, garras, e cristais grandes atrás do pescoço | forma: ep. 120; acabamento: anime atual |
| Espada | Guarda em estrela de **oito** pontas, bronze escuro com nervura, do tamanho da cabeça dele; cabo da selada; lâmina de aço claro. Cristais abrem em leque dos dois lados da estrela | forma: caps. 170, 208, 234; acabamento: anime atual |
| Ar em volta | Até onze cristais soltos, grandes e pequenos, que giram devagar, e agulhas de geada | anime atual |

**A estrela tem oito pontas, e não quatro.** O pedido dizia quatro, que é a guarda da espada selada. Na Bankai, a obra mostra oito no capítulo 170, e mais de quatro no 208 e no anime atual. Ficaram as quatro da selada, maiores, e mais quatro menores na diagonal. Para voltar a quatro, basta apagar as caixas `second_star_tsuba` de `gerador/espada.py`.

**Onde aparece a espada da Bankai:** na mão, nas duas mãos, em primeira e terceira pessoa, e no inventário. No chão o jogo mostra a selada, como já fazia, porque o item caído não sabe de quem é. A bainha das costas é a mesma em todas as formas. Em primeira pessoa a mão sobe um pouco na Bankai, para a estrela e o dragão caberem na tela.

**O acabamento** (pedido do Tarso, 01/01/2027: o anime atual manda em cor, material e luz; o mangá e o anime antigo mandam na forma e no gesto). Cinco tons, do azul-marinho na sombra ao quase branco na aresta. Cada face tem o seu tom. Manchas e fissuras ficam atrás da face e se movem com quem olha, o que dá profundidade. As pontas e a raiz junto das costas são mais claras. De longe sobram só os tons das faces. Vale para asas, cauda, braço, garra, gola, chão, dragão e cristais da liberação. As flores continuam violeta.

O corpo segue a pose do boneco e chega depois dele: as asas abrem no golpe, fecham na corrida e seguem as quatro técnicas. Quando a forma acaba, tudo quebra no lugar, com som de gelo, e cai.

**Terceira pessoa:** o dono vê o gelo translúcido em volta da mira, e a cauda inteira um pouco translúcida, porque agora ela passa perto da câmera. Sem isso o inimigo sumia atrás das asas. Os outros jogadores veem o gelo inteiro.

**Recomendações aprovadas (V-1 a V-7):** saí de uma. A V-6 pedia asas de 4,0 blocos em repouso; ficaram com cerca de 6,5. Com 4,0 a silhueta não lia como a do capítulo 170. O motivo da V-6, não tapar a câmera, foi resolvido pela transparência. V-2, V-3 e V-4 entraram. V-1, V-5 e V-7 são das outras técnicas.

**O caminho da cauda** está em `common/visual/DaigurenShape` e `DaigurenMotion`, sem nada do Minecraft, e o desenho e o teste usam a mesma conta. O teste mede a distância entre a cauda e cada pena em 18 situações (parado, andando, correndo, de lado, de costas, girando, pulando, no golpe, emendando outro golpe, nas quatro técnicas e na liberação), para as duas mãos. Ele reprova o caminho antigo, que entrava 0,4 bloco na asa.

## 2. A liberação (os mesmos 400 ticks)

| Tick | O que se vê |
|---|---|
| 0 a 88 | Névoa, agulhas na guarda na hora da voz, o chão congela em placas, o céu escurece |
| 86 a 204 | Um dragão só, enorme, sai do gelo atrás dele e voa em volta |
| 204 a 220 | Para em cima dele, a luz corre da cauda à cabeça, e ruge no 216 |
| 212 a 258 | A onda de gelo sai para a frente, na mesma frente que fere |
| 220 a 240 | O dragão se enrola nele. Os anéis ficam brancos |
| 240 | A cabeça vira o braço, os anéis viram asas, o fim do corpo vira a cauda |
| 270, 285, 300 | Nasce uma flor de cada vez |
| 342 a 400 | O gelo do chão derrete e o céu abre |

**O corpo do jogador na liberação.** Até o tick 239 as duas mãos seguram a espada com a ponta para baixo, como antes. No 240 os anéis abrem e jogam os braços para os lados. Ele fica como no capítulo 170 e no episódio 60: pés bem afastados, tronco baixo, o braço do dragão aberto ao lado com a ponta da espada no chão, a garra aberta do outro lado e o olhar à frente. Solta devagar entre 345 e 400. As poses estão em `common/visual/DaigurenPose`.

Voz, rugido, troca de forma, dano e duração ficaram onde estavam. A câmera ficou mais baixa e mais perto. O céu escuro é só desenho, para quem está a até uns 60 blocos; com pacote de shader, o céu é o do pacote.

## 3. Lâmina e cauda: regra nova, depende do OK do Tarso

**Como aciona:** o terceiro golpe seguido da espada, na Bankai, chama a cauda, acerte ou não. Não há tecla nova. Nenhuma técnica sai da barra, e a cauda não gasta reiatsu nem recarga.

**Por que assim:** o terceiro golpe já gira o corpo para a direita. A cauda sai das costas, passa pela esquerda e fecha na frente, puxada pelo giro. É o círculo do capítulo 208, e o jogador escolhe a hora ao fechar a sequência.

Todos os números estão em `common/visual/DaigurenTail.java`.

| Número | Valor |
|---|---|
| Dano base | 6. Medido com tudo no máximo: 59, igual a um golpe da espada |
| Quando acerta | cerca de 13 ticks depois da lâmina, para quem está na frente |
| Alcance | 4,7 blocos, de 130 graus à esquerda a 110 à direita. Atrás dele não fere |
| Altura | de 1 bloco abaixo dos pés a 2,2 acima |
| Empurrão | varre para a direita dele, puxa um pouco e levanta |
| Frio | lentidão 1 por 30 ticks |
| Uma de cada vez | a próxima só depois de 26 ticks |

**O corpo do jogador no golpe** (cap. 208 e ep. 104): a lâmina passa e ele vai junto, baixo, com um pé bem à frente. Termina de ombro para o inimigo, com a espada para trás e o outro braço cruzado no peito, e olha para ele por cima do ombro enquanto a cauda fecha. As asas sobem em V e a cauda corre por baixo delas. Antes o corpo girava para a esquerda, ao contrário da cauda. Quem emenda outro golpe solta os braços, e fica só um giro menor do tronco.

Cada alvo apanha uma vez, no instante em que a cauda passa por ele. Parede protege. Aliado não apanha. Bloquear, esquivar, ser atordoado, usar técnica ou perder a forma cancela. A cauda não protege o alvo do golpe seguinte. Quem ela não feriu, porque ainda estava protegido por um golpe mais forte, sai com a proteção que tinha. Para canhoto, tudo é espelhado.

## 4. Onde está

| Parte | Arquivo |
|---|---|
| Regra da cauda e contagem das pétalas | `common/technique/DaigurenTailService`, `common/visual/DaigurenTail` |
| Aviso aos clientes | `common/network/s2c/DaigurenS2C`. Protocolo 2.65: cliente e servidor precisam da mesma versão |
| Onde fica cada pena e cada trecho da cauda | `common/visual/DaigurenShape`, `DaigurenMotion` |
| O corpo do jogador na liberação e no golpe | `common/visual/DaigurenPose`; quem aplica é `ZanpakutoReleaseAnimation` e `DaigurenBody` |
| Quem está na forma | `client/kido/DaigurenBody` |
| Desenho do corpo e do golpe | `client/kido/DaigurenShow`, com `IceBrush` |
| Liberação | `client/kido/DaigurenRelease`, `common/visual/HyorinmaruCameraPath` |
| Espada | `models/item/hyorinmaru_bankai.json` e `textures/item/zanpakuto/hyorinmaru_bankai.png`, feitos por `gerador/espada.py` |
| Malhas | `kido/hyorinmaru_bankai.kdm`, feitas por `gerador/malhas.py` (só Python e numpy). A cabeça e as lascas são as da Shikai |
| Material | roxo das pétalas, cristal da Bankai (`SHARD`) e transparência por pontos em `KidoMaterial` e `kido_energy`. O gelo inteiro usa `kido_whole`, sem furos, que pesa menos; os dois leem `shaders/include/kido_ice.glsl` |
| Gravação | `tools/sessao/casos/hyorinmaru-bankai.txt` |
| Testes | `DaigurenTailGameTests` (8) e `DaigurenRegression` (3) |

**Sai de cena:** na Bankai, as asas, a cauda e as flores de `IceArmorLayer`; a hidra de três cabeças na liberação (a entidade continua, sem desenho); os flocos do Minecraft em volta dele; o sopro antigo.

**Erro antigo corrigido:** a pose da Ryūsenka empurrava o boneco 4,2 blocos para baixo do chão, porque usava pixel onde a biblioteca espera bloco. Ele sumia na investida. Dano, alcance e tempo não mudaram.

## 5. Custo medido

Mac M5, janela de 2520×1584, sem pacote de shader, câmera do jogo nas costas do dono. Médias de 240 quadros por cena, em seis a oito rodadas.

| O que pesa | Versão aprovada | Versão final |
|---|---|---|
| Faces por quadro | cerca de 9.400 | cerca de 7.700 |
| Montar o gelo | 0,9 ms | 0,9 ms |
| Desenhar o gelo, de dia, média | 5,3 ms | 5,4 ms |
| Desenhar o gelo, de noite, média | 4,9 ms | 5,0 e 5,9 ms |
| Quadro inteiro, de dia, média | 8,9 ms | 9,8 ms |
| Quadro inteiro, de noite, média | 14,9 ms | 16,3 e 19,0 ms |
| Mesma cena sem a Bankai, média | 3,6 ms | 4,0 ms |

**Medida final, com a máquina livre (01/01/2027):** de dia, mediana de 8,1 ms (95%: 14,6), igual à versão aprovada. De noite, 17,4 ms (95%: 26,4), cerca de 2 ms a mais na média; 16% dos quadros da noite passam de 21 ms. O excesso vem do brilho e da luz próprios do mod, não do gelo: sem os dois, a noite fica em 7,6 ms. Não há cópia da versão aprovada para comparar em seguida. O conserto fica para um trabalho separado, porque atinge todas as técnicas que usam esse brilho.

**Brilho e luz mais leves (02/01/2027):** quadro inteiro da Bankai à noite, de costas, versão antiga e nova medidas uma logo após a outra: 19,2 para 12,5 ms (95%: 25,8 para 14,0) com a máquina ocupada, e 8,9 para 6,7 ms (95%: 10,0 para 7,4) com ela mais livre. O valor absoluto depende muito do estado da máquina; compare só dentro do mesmo par. Medidos à parte, brilho e luz caíram de 3,7 para 2,0 ms por quadro. O que mudou: o gelo escreve a imagem e a máscara do que brilha no mesmo desenho, em vez de ser desenhado duas vezes (`OwnLight.shineToo`, `kido_energy_lit`, `kido_whole_lit`); luz e brilho saem numa passada só, com uma cópia da tela em vez de duas (`own_both`); o desfoque lê 10 pontos no lugar de 19, com a mesma curva; e a luz não é calculada onde nenhuma alcança. Cristal com furo continua em dois desenhos. As passadas finais usam um alvo sem profundidade: sem isso apareciam quadrados escuros no chão iluminado. Na comparação do mesmo quadro, a diferença máxima foi de 1 em 255 no gelo e 4 em 255 no fogo.

**Decidido pelo usuário em 01/01/2027:** guarda com oito pontas e silhueta do cap. 170.

Para caber: o gelo inteiro usa um programa sem furos, que deixa a placa pular o que está escondido; a luz que cai no chão não é calculada onde o próprio gelo cobre a tela (`own_fall`, mesmo resultado); e quem joga em terceira pessoa não recebe a face da frente das asas nem cristal solto perto da câmera. O brilho da noite desliga com "gráficos rápidos". Falta medir vários jogadores na forma ao mesmo tempo e uma placa fraca.

## 6. Ainda perde para a obra

- **Brilho de dia:** no anime atual a aresta do gelo brilha também de dia. O nosso brilho próprio só liga de noite, na liberação e no golpe.
- **De longe:** os cristais finos se juntam e a asa lembra uma franja. De perto e a meia distância isso não aparece.
- **Lâmina:** no mangá ela é escura; segui o aço claro do anime.
- **Pontas da diagonal:** o modelo de item do jogo só gira em um eixo, então as quatro pontas do meio são em degraus.
- **Shikai:** o dragão dela ainda tem o azul pálido do anime antigo, e agora destoa da Bankai.
- **Corpo:** sem cintura nem cotovelo, o golpe não vira uma linha só da cauda à lâmina, como no capítulo 208: o boneco gira inteiro. Sem joelho, a base baixa é só perna aberta. A garra não fecha os dedos.
- **Golpe emendado:** quem segura o botão começa outro golpe antes de a cauda chegar, e a pose inteira não aparece.
- **Técnicas:** Ryūsenka, Hidra, Erupção e Zona ainda têm o desenho antigo, e a diferença agora aparece.
- **Boneco das telas:** no inventário e na ficha do personagem a Bankai aparece sem asas.

## 7. Para o Tarso decidir: a silhueta das asas

Nos trechos da Guerra dos Mil Anos (canal da VIZ), as asas são outras: curtas, na horizontal, em três faixas, com a borda de baixo serrilhada, e não chegam ao chão. As nossas seguem o capítulo 170: manto grande, até o chão, tamanho já aprovado. Não mudei. A comparação está na última linha da folha, no rascunho.
