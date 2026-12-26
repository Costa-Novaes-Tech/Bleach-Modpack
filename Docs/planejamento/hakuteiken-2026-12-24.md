# Hakuteiken: o que é na obra e plano (24/12/2026)

**Estado:** aprovado pelo usuário em 24/12/2026, com as três recomendações (H-1 A, H-2 A, H-3 A). Prévia aprovada no mesmo dia (seção 6). Versão final entregue e conferida pela sessão principal no mesmo dia (seção 7): regras, vídeos, 702 GameTests em duas rodadas e 260 cenários de regressão.
Fecha a fatia 1b do [plano geral](plano-geral-2026-12-23.md). Regras e régua: [Impacto e fluidez](impacto-e-fluidez-2026-12-22.md). Pacote anterior: [rodada 2](impacto-fluidez-rodada-2a-2026-12-23.md).

## 1. O que é na obra

**Shūkei: Hakuteiken** quer dizer "cena final: espada do imperador branco". É o último estágio da Bankai do Byakuya.

| Ponto | Na obra |
|---|---|
| **O que faz** | Junta **todas as espadas do Senkei em uma só**, e o poder cresce na mesma proporção |
| **Aparência** | Lâmina branca e brilhante. A energia que sobra vira **duas asas brancas** e um **arco de luz** nas costas, e passa pela frente da cintura. O conjunto parece um grande pássaro |
| **Uso** | Contra o Ichigo, quando nenhum dos dois aguenta mais: combinam decidir no próximo golpe e **correm um contra o outro**. É um único golpe |
| **Depois do treino com a Guarda Real** | Ele passa a usar **direto da Bankai**, sem abrir o Senkei antes |

**Sequência vista nos trechos do anime:** as espadas do Senkei somem na direção dele; a lâmina acende; as asas abrem; o arco aparece; ele avança. No trecho do episódio 415, a investida tem a forma de um pássaro de luz, com pétalas em volta.

**Detalhe que guia as cores:** nos trechos vistos, o fundo é quase sempre escuro. Branco sobre céu claro some; por isso o contorno violeta.

**Fontes:** Bleach Wiki, páginas da técnica, do Byakuya e da luta, mais imagens e trechos do anime de lá (episódios 59, 252 e 415). Só para estudo: nada delas entra no repositório. O capítulo do golpe final não foi lido; vale o resumo da página do Byakuya.

## 2. Como está hoje

![Hoje](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-hoje.jpg)

**Regra atual:** custa 40 de Reiatsu, recarga de 15 s. O personagem sobe 5 blocos, espera (1,5 s no total) e avança 16 blocos em 0,5 s. Fere uma vez cada inimigo do caminho (20 de base). Depois entra na **forma**: até 90 s, +35% de dano, +1,5 de alcance e voo, gastando 5 de Reiatsu por segundo.

| Problema | Por quê |
|---|---|
| **O corte não encosta em ninguém** | O dano é medido também numa linha no chão. O corpo ainda desce do ar enquanto o inimigo já foi ferido |
| **O alvo sai da tela** | A 5 blocos de altura, em primeira pessoa, os inimigos ficam embaixo da barra |
| **A lâmina branca é cinza** | Usa a textura de quartzo e recebe a sombra do mundo |
| **As asas são placas** | Pequenas, rosadas e sem luz própria: de noite ficam roxo-escuras. O arco não existe no modelo atual |
| **Anel rosa no chão** | Fica embaixo do jogador durante toda a forma e parece área de dano, mas não fere ninguém |
| **Sem aviso no chão** | As outras técnicas de área da Bankai já têm |
| **Pétalas soltas** | Confete, e uma nuvem que cobre a mira em primeira pessoa |

## 3. Proposta

![Esboço](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-esboco.jpg)

*Desenho feito para este plano, não é captura do jogo.*

| Tempo | O que acontece |
|---|---|
| **0 a 0,5 s, reunir** | Com o Senkei aberto, as katanas se desfazem em luz e **entram na espada**. Sem ele, as pétalas sobem do chão e fazem o mesmo |
| **0,5 a 0,8 s, lâmina** | A espada acende do cabo à ponta, branca, com um clarão curto |
| **0,8 a 1,5 s, asas** | As asas abrem pena por pena, o arco se fecha atrás da cabeça e a energia passa pela cintura. O aviso no chão mostra o caminho e acompanha a mira |
| **1,5 a 2 s, investida** | Rente ao chão, corpo inclinado, asas para trás: o pássaro de luz. Em cada inimigo, um corte branco e pétalas **no tick do dano**, com pausa de impacto. No primeiro acerto, o quadro de impacto já aprovado (0,1 s, escurece, sem tela branca) |
| **Forma ativa** | Lâmina branca, rastro branco nos golpes e asas menores, translúcidas, que só abrem inteiras no voo. Sem anel no chão |
| **Fim** | As asas se desfazem em pétalas, que caem |

**Em primeira pessoa:** só a lâmina branca e a ponta das asas nas bordas. Nada na frente da mira.
**Não muda:** dano, custo, recarga, alcance, largura, duração da forma e o tick em que cada inimigo é ferido.

### Conforto

- Clarão e fundo escuro seguem a opção de clarões, como no Senkei: inteiros em COMPLETO, menores em REDUZIDO, nenhum em DESLIGADO.
- Movimento reduzido: sem quadro de impacto, sem tremor, asas sem batida.
- Partículas no mínimo: a lâmina, as asas e o aviso continuam.

## 4. Decisões

| | Pergunta | Opções | Recomendação |
|---|---|---|---|
| **H-1** | Subir 5 blocos antes do golpe? | A. Preparar no chão, flutuando meio bloco · B. Manter o salto e alinhar o corte ao corpo | **A.** É como na luta com o Ichigo, o corte encosta e o alvo fica na mira. **Custo:** no ar, quase ninguém alcança você; no chão, dá para ser atingido durante o preparo |
| **H-2** | A forma depois do golpe continua? | A. Continua, com as regras de hoje · B. Só o golpe, como na luta com o Ichigo | **A.** É a recompensa da técnica 4. Na gravação, com 100 de Reiatsu, ela duraria perto de 8 s (estimativa), não 90. Mudar é assunto de equilíbrio, com a equipe |
| **H-3** | De que são feitas as asas? | A. Luz desenhada por código, como as pétalas · B. Acender o modelo 3D atual | **A.** O modelo é feito de placas rígidas. Ele fica no repositório, só deixa de ser usado |

**Fora deste plano:** mergulho a partir do voo (seria regra nova), som próprio, cinemática e mudança de equilíbrio.

## 5. Execução

1. **Prévia:** asas, arco, lâmina e investida, sem mexer nas outras fases. O usuário aprova por imagem e vídeo, como nas katanas.
2. **Versão final:** reunião das espadas, aviso, impacto, forma, fim e primeira pessoa.
3. **Conferência:** gravações de dia e de noite, testes completos e a régua.

**Uma sessão, em ordem**, depois que o Senkei com katanas for aprovado, porque usa as mesmas espadas.

| Parte | Arquivos |
|---|---|
| Regra | `SenbonzakuraTechniqueService` (altura do preparo, avisos, fim dos desenhos antigos), `SenbonPolicy` |
| Tempos | `FlowTimeline`: entrada nova no fim da lista. Protocolo de rede sobe |
| Desenho | Classe nova para as asas e o arco; `SenkeiSwords` para a reunião; `SenbonHakuteikenVisuals` deixa de desenhar o modelo |
| Pose e espada | `SignatureChoreography`, modelo da lâmina branca |

### Critérios de aceite

- Régua: 10 de 12, sem nenhum zero, por ser a técnica-ápice.
- O corte chega a cada inimigo com até 1 tick de diferença do dano, a 3, 9 e 15 blocos.
- Dano total e tick de cada acerto iguais aos de hoje, comparados por registro.
- Asas legíveis de dia, de noite e contra parede clara, a 10 e a 24 blocos.
- Custo médio por quadro: 1,0 ms de perto, 0,5 a 24 blocos, 0,1 a 48 blocos. Medir também com duas formas ativas.
- Casos gravados: parede no caminho, teto baixo, degrau, atordoado no preparo, troca de forma, morte, sem inimigo e fim do Reiatsu.
- Todos os GameTests de hoje passam sem mudança, e entram novos: altura do preparo, aviso igual à área de dano, quem chega depois vê a forma, nada sobra ao cancelar.

### Riscos

- **Branch do João Pedro:** ela acrescenta 93 linhas em `SenbonHakuteikenVisuals`, para o corpo articulado. Trocar as asas torna parte disso desnecessária. **Avisar antes de começar.**
- **Aviso que gira:** os avisos de hoje têm direção fixa. É preciso confirmar se dá para acompanhar a mira sem piscar.
- **Transparência:** asas grandes e translúcidas podem brigar com água, vidro e shaders. Placa de vídeo real continua sem teste.

## 6. Entrega da prévia

**Aprovada pelo usuário em 24/12/2026**, com uma correção para a etapa 2: a investida passa a andar os 16 blocos de verdade. As asas do preparo ficam como estão, também para quem usa. Conferida pela sessão principal: 699 GameTests em duas rodadas e 260 cenários de regressão.

![Antes e depois](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-previa-antes-e-depois.jpg)

![Momentos](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-previa-momentos.jpg)

**Vídeos:** lado a lado em [terceira pessoa](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-previa-terceira-pessoa-lado-a-lado.mp4) e em [primeira pessoa](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-previa-primeira-pessoa-lado-a-lado.mp4); [aviso que segue a mira](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-previa-aviso-segue-a-mira.mp4), como o inimigo vê.

### O que se vê

| Parte | Prévia |
|---|---|
| **Preparo** | Flutua meio bloco. Algumas pétalas entram na espada |
| **Lâmina** | Branca, com luz própria e contorno violeta, igual de dia e de noite |
| **Asas** | 26 pontas de energia por asa, de tamanhos desiguais, que abrem uma por uma do corpo para fora. Prontas no tick 27 |
| **Arco e cintura** | O arco fecha das duas pontas para o alto. A energia da cintura vem das costas e se encontra na frente |
| **Investida** | Corpo inclinado, espada à frente, asas para trás. Um corte branco e pétalas em cada ferido |
| **Primeira pessoa** | Lâmina e pontas das asas nas bordas. O corte aparece sobre o alvo ferido |
| **Aviso** | Faixa de 16 blocos que gira com a mira e trava na saída |

Saíram o anel rosa do chão, o rastro no chão, o confete das asas e a nuvem de pétalas na frente da mira. O modelo 3D antigo ficou no repositório, sem ser desenhado.

### O aviso que gira

**O sistema de antes não permitia:** a direção era fixa, e refazer o aviso a cada giro recomeçaria o desenho. Agora a faixa é montada uma vez e só gira, sem piscar nas gravações. A regra da mira não mudou. Na diagonal a faixa fica mais larga porque a área de dano também fica: já era assim.

### Regra, antes e depois

Registro do servidor, contado a partir do uso, com alvos na linha:

| | 3 blocos | 9 blocos | 15 blocos | Fim |
|---|---|---|---|---|
| Antes | tick 30, 29,04 | tick 34, 29,04 | tick 38, 29,04 | tick 39, a 16 blocos |
| Prévia | tick 30, 29,04 | tick 34, 29,04 | tick 38, 29,04 | tick 39, a 16 blocos |

**Consequência da altura nova:** antes, a descida também feria quem estivesse no ar perto da saída, até uns 5 blocos. Agora só fere perto do chão.

### Contato, em ticks

Diferença até o aviso do dano no cliente, em 17 acertos gravados:

- **Corte sobre o alvo:** 0, porque começa quando o aviso chega.
- **Ponta da espada:** de -0,7 a +0,7 em 15 acertos; **+1,3 em dois**, acima do limite de 1 tick.

### Custo

Cálculo por quadro em ms, média / p95, sem o desenho da placa. Uma técnica, três alvos.

| Distância | Meta (média) | Asas, corte e rastro | Aviso no chão |
|---|---|---|---|
| Perto | 1,0 | 0,41 / 0,73 | 0,20 / 0,58 |
| 24 blocos | 0,5 | 0,13 / 0,23 | 0,10 / 0,17 |
| 48 blocos | 0,1 | 0,07 / 0,14 | 0,09 / 0,12 |

A 48 blocos, a soma dos dois (0,16) passa da meta. Perto, houve um pico isolado de 3,8 ms, sem causa investigada.

### Testes

- GameTests: **699 de 699**. Três são novos: tick e dano de cada acerto, altura do preparo e aviso igual à área de dano na diagonal. Nenhum teste antigo mudou.
- `regressionTest`: 260 de 260.
- Protocolo de rede: **2.51**, por causa do pacote novo `HakuteikenS2C`. `FlowTimeline` não mudou.

### Problema antigo, para decidir

**No jogo real, a investida costuma andar menos de 16 blocos.** A posição atrasada do cliente puxa o jogador um passo para trás. Nas quatro investidas medidas, a perda foi de 1,6 a 4,8 blocos, e o alvo a 15 blocos escapou em duas de três. Isso também aconteceu na gravação de antes. Os testes não mostram porque usam um jogador sem cliente. Não corrigi: mudaria o alcance real. **Aval dado pelo usuário em 24/12/2026: corrigir na etapa 2.**

### O que falta (etapa 2)

Reunião das espadas do Senkei, lâmina que acende do cabo à ponta, pausa e quadro de impacto, forma translúcida que abre no voo, rastro branco nos golpes e fim em pétalas. A forma atual usa asas menores e opacas.

**Decidido:** na câmera normal de terceira pessoa, as asas abertas cobrem parte do que está à frente por cerca de meio segundo. O usuário preferiu deixar assim.

### Não verificado

Outro jogador vendo a técnica (o corpo segue um relógio próprio, não a posição do servidor), placa de vídeo real, shaders, rede lenta, duas formas ativas, parede, teto baixo, degrau, atordoamento, troca de forma, morte e fim do Reiatsu em vídeo. Parede e cancelamento são cobertos pelos GameTests. Movimento reduzido com partículas no mínimo foi gravado e conferido.

## 7. Entrega da versão final

**Pronta e conferida em 24/12/2026.**

![Antes e depois](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-final-antes-e-depois.jpg)

![Momentos](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-final-momentos.jpg)

| Arquivo | O que mostra |
|---|---|
| [Completo](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-final-completo.mp4) | Com e sem o Senkei, noite, forma, voo e fim |
| Lado a lado: [terceira pessoa](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-final-terceira-pessoa-lado-a-lado.mp4), [primeira pessoa](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-final-primeira-pessoa-lado-a-lado.mp4) | Antes e versão final |
| Casos: [vídeo](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-final-casos.mp4), [quadro](impacto-e-fluidez/rodada-2-bankai-senbonzakura/hakuteiken-final-casos.jpg) | Os casos da seção 5, mais 16 alvos, visto pelo alvo e movimento reduzido |

### O que entrou depois da prévia

| Momento | O que se vê |
|---|---|
| **Reunião** | Com o Senkei aberto, as katanas ficam brancas e voam para dentro da espada. Sem ele, pétalas. O Senkei termina na mesma hora de antes |
| **Lâmina** | Acende do cabo à ponta, do tick 10 ao 16, com um clarão curto (só em terceira pessoa) |
| **Primeiro acerto** | Pausa de 0,1 s na pose e no corte. O cenário escurece e perde cor por 0,1 s, só para quem bate e quem apanha. Sem tela branca |
| **Forma** | Asas menores e translúcidas, que abrem inteiras no voo. Rastro branco nos golpes |
| **Fim** | As asas se desfazem em pétalas, que caem até o chão |
| **Aviso** | Fecha onde uma parede ou um degrau para a investida |

A pausa não segura o movimento, a câmera nem o dano. Com movimento reduzido, não há quadro de impacto nem batida de asa. Tremor não existe em nenhum modo.

### Alcance corrigido

**Causa, confirmada no código e por teste:** no fim de cada tick, o Minecraft devolve o jogador ao ponto onde o tick começou. O avanço só voltava quando o cliente confirmava. Quanto mais lenta a conexão, maior a perda: sem nenhuma resposta do cliente, só o alvo a 3 blocos era ferido.

**Correção:** cada passo da investida sai de onde o anterior terminou, e o servidor guarda esse ponto. O que o cliente diz sobre a própria posição não encurta nem alonga o caminho.

| | Antes | Agora |
|---|---|---|
| Cliente real, gravando | 11,2 a 14,4 blocos em 4 investidas | 16,00 em todas as de caminho livre |
| Cliente real, sem gravar | 14,25 a 15,98 em 6 | 16,00 em 6 |
| Servidor, cliente que nunca responde | Só o alvo a 3 blocos | 3, 9 e 15 blocos, nos ticks 30, 34 e 38 |
| Servidor, cliente que mente a posição | **26,8 blocos** | 16,00 |

A última linha era uma brecha antiga, que a mesma correção fechou. Dano, custo, recarga, largura e fim no tick 39 não mudaram. Ser levado para longe continua encerrando a investida.

**Diferença pequena:** um deslocamento de até 3 blocos no meio da investida, que antes desviava a linha, agora é ignorado. Acima disso, ela termina, como antes.

### Contato, em ticks

Nas gravações entregues, 43 acertos: o corte aparece junto com o aviso do dano, e a ponta da espada fica entre -0,7 e +0,7. Numa gravação anterior do degrau, um acerto ficou em +1,3, no alvo a 3 blocos; ao gravar de novo, deu 0,7. A 30 quadros por segundo, a medida tem passo de 0,67 tick.

### Régua

Notas minhas: antecipação 2, caminho 2, contato 2, acomodação 2, ritmo 2, **leitura 1**. **Total: 11 de 12.** Com muitos alvos em fila, as asas e os cortes cobrem parte deles durante a investida.

### Custo

Cálculo por quadro em ms, média / p95, sem o desenho da placa. O aviso agora também é medido sem ele; na seção 6, vinha junto.

| | Meta (média) | Asas, corte e rastro | Aviso | Soma das médias |
|---|---|---|---|---|
| Perto | 1,0 | 0,54 / 1,17 | 0,12 / 0,21 | 0,66 |
| 24 blocos | 0,5 | 0,18 / 0,24 | 0,06 / 0,15 | 0,24 |
| 48 blocos | 0,1 | 0,05 / 0,09 | 0,04 / 0,10 | **0,09** |
| Duas formas, perto | 1,0 | 0,28 / 0,32 | 0,04 / 0,12 | 0,32 |

**Os picos isolados continuam:** até 8,7 ms perto. Quase todos caem no primeiro uso da sessão, quando o Java ainda está otimizando o código; no segundo uso, o p95 cai para 0,33. O desenho passou a ser ensaiado na entrada do mundo, mas isso não os eliminou.

### Testes

- GameTests: **702 de 702**. Três são novos: cliente lento, cliente que mente e técnica interrompida. Os dois primeiros falham com o código de antes. Nenhum teste antigo nem da prévia mudou.
- `regressionTest`: 260 de 260.
- Protocolo de rede: continua **2.51**. Nenhum pacote mudou desde a prévia.

### Não verificado

- Outro jogador real vendo a técnica. Para ele, o corpo segue um relógio próprio durante a investida.
- Conexão lenta de verdade: só foi simulada no servidor.
- Placa de vídeo real, shaders, água e vidro atrás das asas translúcidas.
- Duas pessoas usando a técnica ao mesmo tempo: medi a técnica de um jogador ao lado de outra forma ativa.
- No quadro de impacto, as nuvens não escurecem, e quem está em volta continua nítido.


## 8. Acabamento pela referência do usuário

**Aprovado em 24/12/2026.** O usuário mandou um vídeo da técnica no anime e pediu a comparação. A sequência já era a mesma; a força, não. O vídeo é só para estudo e não entra no repositório.

**Direção do usuário:** ser fiel à obra e fazer uma adaptação bem feita, funcional e bonita, com o melhor desempenho possível. **Cobrir a tela não é problema.** Vale para este acabamento e para as próximas técnicas.

| | O que muda | Como fica |
|---|---|---|
| **1** | Investida | O corpo some dentro de um **pássaro de luz**: cabeça e bico, espada saindo na ponta, asas para trás |
| **2** | Asas nascendo | Uma onda de pétalas vem do chão e dos lados, toma a forma das asas e vira luz, no mesmo tempo de preparo |
| **3** | Asas abertas | Penas soltas, com espaço entre elas, duas caudas longas e contorno roxo mais fino |
| **4** | Rastro e fim | Muitas pétalas brancas ficam no caminho e caem; mais pétalas no fim |
| **5** | Arco | ~~Dourado claro~~ Da mesma luz da ave (correção do usuário, 24/12) |

**Não entra:** o quadro branco com desenho em tinta e o fundo vermelho-escuro, que é o cenário daquela batalha.
**Não muda:** dano, custo, recarga, alcance, largura, tempos e o tick de cada acerto. Continuam as opções de clarões, de movimento reduzido e de partículas.

### Entrega do acabamento (24/12/2026)

**Aprovado pelo usuário em 24/12/2026, com uma correção já feita:** o anel não é dourado na obra; tem a cor da ave. Os vídeos `hakuteiken-acabamento-` são de antes da correção e ainda o mostram dourado; `hakuteiken-anel-branco.jpg` e `.mp4` mostram como ficou.

**O que se vê**
- **Preparo:** pétalas brancas e rosadas saem do chão e dos lados, tomam a forma das asas e viram luz, com fios brancos do peito às pontas. Em primeira pessoa, elas passam pelos dois lados.
- **Asas abertas:** 30 lanças de luz por lado, com céu entre as pontas, peito em V, duas caudas longas, contorno roxo mais fino e o arco, da mesma luz da ave. Na forma ativa, as mesmas asas menores e translúcidas.
- **Investida:** ave de luz com bico, olho, crista, asas em camadas e leque de cauda. A espada sai da ponta do bico. Em primeira pessoa, o bico e a lâmina ficam à frente e as asas dos dois lados.
- **Rastro e fim:** pétalas brancas ficam no caminho e caem; a ave e as asas se desfazem em pétalas.

**Escala do projeto (avaliação própria, pelas gravações): 11/12.** Antecipação 2, caminho 2, contato 2, acomodação 2, ritmo 2, leitura 1. A leitura perde um ponto porque, da câmera logo atrás do jogador, a ave cobre boa parte da tela e o corpo ainda parece arredondado.

**Custo médio por quadro, sem o desenho da placa de vídeo, em três rodadas**

| Caso | Meta | Medido | Mediana |
|---|---|---|---|
| Perto | 1,0 ms | 0,62 a 0,84 | 0,49 a 0,54 |
| 24 blocos | 0,5 ms | 0,25 a 0,47 | 0,25 |
| 48 blocos | 0,1 ms | 0,07 a 0,22 | 0,07 a 0,09 |
| Duas formas | 1,0 ms | 0,47 a 1,04 | 0,40 a 0,47 |

A meta de 48 blocos e a de duas formas foram passadas em uma medição cada, com picos isolados. A causa provável é a máquina, dividida com outro cliente do jogo; não foi confirmada. A primeira rodada é anterior às penas do dorso. O primeiro uso depois de abrir o jogo custa mais: 1,2 a 2,8 ms de média.

**Testes:** 707 GameTests e 271 de regressão, cinco deles novos (`HakuteikenRegression`). Dano, ticks dos acertos e distância percorrida iguais aos da versão anterior nas gravações; corte e dano no mesmo instante.

**Diferenças em relação ao pedido**
- O corpo some porque deixa de ser desenhado durante a investida: as pernas não cabem dentro da ave.
- Se a câmera fica dentro da ave, como na visão do alvo atravessado, o corpo dela não é desenhado naquele instante, para não tapar a tela com uma cor só.
- Nos dois primeiros quadros da investida, a espada ainda está erguida e aparece ao lado da cabeça.

**Casos gravados:** dia, noite, lado, frente, cima, primeira pessoa, visão do alvo, com e sem Senkei, 3 e 16 alvos, forma, voo, fim, movimento reduzido, partículas no mínimo, parede e interrupção no preparo. Os de 16 alvos, parede, opções e interrupção são de antes dos dois últimos ajustes (penas do dorso e pétalas em primeira pessoa).

**Não verificado:** placa de vídeo real (só renderização por software), servidor com vários jogadores, e shaders ou outros mods visuais.

**Mídia:** `hakuteiken-acabamento-antes-e-depois.jpg`, `-momentos.jpg`, `-completo.mp4` e `-lado-a-lado.mp4`, em `impacto-e-fluidez/rodada-2-bankai-senbonzakura/`.
