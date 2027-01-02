# Interface: conversa em legenda, HUD, diário, ficha e missões (25/12/2026)

> **RECUSADA pelo usuário em 25/12/2026:** "Não gostei da proposta de hud, de nada [...] apenas mudou as fontes e cores, e algumas coisas, quero algo diferente e muito bem pensado em tudo". Nada daqui vai para produção. Continuam úteis o estudo (seção 2), a auditoria (seção 3) e as regras técnicas da conversa (5.4, 5.5 e 5.6). O recomeço está em [`interface-conceitos/briefing.md`](interface-conceitos/briefing.md).

Estudo, desenho e ficha de produção. **Nada foi programado.** Todas as imagens desta pasta são maquetes: [`interface/`](interface/).
As falas aprovadas não mudam. Regras de jogo (dano, custo, recarga, alcance) não mudam.

## 1. O que o jogador vai ver

1. **Conversa.** A fala sai do chat e vai para uma faixa preta embaixo, com o personagem grande à esquerda e o nome numa placa. Uma tecla completa a fala, a mesma tecla passa adiante.
2. **Interface.** HUD, diário, ficha e missão passam a falar a mesma língua: tinta preta, papel, um vermelho e letras pesadas, como as páginas e as capas de Bleach.

| Imagem | O que mostra |
|---|---|
| [A1](interface/A1-conversa-senbonzakura.jpg) / [A2](interface/A2-conversa-benihime.jpg) | Conversa com Senbonzakura e com Benihime |
| [A3](interface/A3-nome-revelado.jpg) | O nome revelado |
| [A4](interface/A4-fala-em-combate.jpg) | Fala curta em combate |
| [A5](interface/A5-estados-do-texto.jpg) | Digitando, completo, palavra coberta |
| [A6](interface/A6-telas-e-idiomas.jpg) | 4:3, texto grande, ultrawide, falas longas em inglês |
| [A7](interface/A7-retrato-tres-opcoes.jpg) | As três opções de retrato |
| [B0](interface/B0-linguagem-visual.jpg) | Prancha da linguagem: cores, letras e peças |
| [B1](interface/B1-hud-antes-depois.jpg), [estados](interface/B1-hud-estados.jpg) | HUD hoje e proposta |
| [B2](interface/B2-diario-antes-depois.jpg) | Diário hoje e proposta |
| [B3](interface/B3-ficha-antes-depois.jpg), [atributos](interface/B3-ficha-atributos.jpg) | Ficha hoje e proposta |
| [B4](interface/B4-missao-antes-depois.jpg) | Tela de missão hoje e proposta |

As versões grandes, sem comparação, terminam em `-proposta.jpg`.

**Ressalvas das maquetes:** o fundo de A2 é o desenho do mundo da Benihime, não captura. A fala de A4 é uma linha já aprovada usada como exemplo; as falas do duelo ainda não existem. Os 350 PE de B2 são exemplo: hoje essa missão tem recompensa vazia no catálogo. O "hoje" de B3 é uma captura em inglês. Níveis e preços da aba de atributos são exemplo.

## 2. Estudo

### Hades (capturas oficiais da loja Steam; só princípios, nenhuma arte)
- O personagem é grande e sai para fora da caixa. A placa do nome cobre o canto da caixa: nome grande, título menor em cor.
- Duas linhas curtas, com muito espaço vazio em volta. O mundo escurece mas continua visível, e o HUD some.
- Em luta, barras finas nos cantos com o número ao lado.
- **Não verificado:** o movimento e o tempo de entrada do texto. Só vi imagens paradas; os tempos abaixo são proposta minha.

### Bleach (quadros e capas vistos)
| Traço | Fonte vista | Uso |
|---|---|---|
| Faixa preta entre quadros, com título e número | Mangá, caps. 51 (p. 1), 131, 201, 459 | A faixa da conversa e a barra de missão |
| Corte diagonal | Mangá, cap. 411 | Bordas das placas, abas e botões |
| Letra pesada e estreita, enorme | Volumes 1, 2, 21, 37; anime eps. 394 a 414 | Nomes e títulos |
| Uma cor por volume, figura por cima do título | Volumes 57, 64, 68, 72 | Cor de quem fala; a ficha como capa |
| Retícula de pontos | Mangá, cap. 181; anime ep. 31 | Lugar do circuito neon |
| Pano preto rasgado | Mangá, caps. 339 e 480 | Borda da faixa da Benihime |

**Traços que não podem faltar:** preto com fio branco, corte diagonal, letra condensada gigante, uma cor por personagem, figura por cima da moldura. Pincel e chamas são assinatura, não fundo.

### Diferenças entre a referência e a maquete
- **Forma:** no mangá as faixas têm ângulos variados; aqui a faixa da conversa é reta e só a ponta é cortada, para o texto ficar reto. A3 usa inclinação leve (cerca de 2 graus); no ep. 406 é bem maior.
- **Cor:** as capas usam uma cor só; o busto mantém as cores do modelo do jogo.
- **Material:** o traço da obra é liso; o nosso é em pixels, para combinar com o Minecraft.
- **Tamanho:** o título das capas ocupa meia página; na ficha ocupa um terço do painel.
- Diante de Hades: não há ornamento metálico, louro ou moldura pintada. A faixa vai de borda a borda, não é uma caixa solta.

A prancha lado a lado tem arte de terceiros e por isso fica fora do repositório.

## 3. Auditoria do que existe hoje

| Tela | Funciona | Falha | Nota |
|---|---|---|---|
| Conversa (chat) | O texto | Letra pequena no canto, cobre o espírito, some com outras mensagens, não tem rosto | 3 |
| HUD de estado | Chama, orbe, barras inclinadas | Ocupa cerca de 57% da largura em 720p com três barras, uma quase sempre vazia; Reiatsu aparece duas vezes; aviso cobre o texto solto | 4 |
| Barra de combate | Disposição aprovada, ícones, estados | Só a pele destoa do resto | 8 |
| Missão no HUD e avisos | Bússola e contador | Cartão roxo chapado, outra língua visual; pode cobrir o painel e o nome do chefe | 4 |
| Diário | Três colunas, faixa vermelha, arcos, pergaminho | Nome de duas linhas vaza do botão; estado escondido sob o pincel; texto passa sobre a máscara; letras de 0,5x a 0,8x | 6 |
| Ficha | Personagem, separação caminho e atributos | Letra minúscula, dica cobre os cartões, metade da tela vazia | 5 |
| Missão do NPC | Tem tudo | Botões cinza do Minecraft, parede de texto, sem rosto | 2 |

Causa comum: três línguas visuais ao mesmo tempo (circuito neon, roxo chapado, cinza do Minecraft).

## 4. Linguagem "Página de tinta"

**Cores.** Tinta `#0B0A0F`, tinta clara `#1E1A28`, papel `#F3EDDF`, vermelho `#D3122E`, chama `#46C4FF`, ouro `#FFD75E`, verde `#7BE0A6`.
Por personagem (bloco / realce): Senbonzakura `#5A2A86` / `#FF9CCB`; Benihime `#B30F2B` / `#FF6276`; Rukia `#2C6E9E` / `#A9E3FF`; Urahara `#2F7A4B` / `#9CE3AE`.

**Contraste calculado:** fala 17,8:1; realces 6,8:1 ou mais; dica de tecla 6,7:1; branco sobre vermelho 5,4:1; texto no pergaminho 10,7:1; botão desligado 4,2:1. Estado nunca depende só da cor: há marca, cadeado, contador ou texto.

**Letras**
- Título: **Anton**, licença SIL OFL 1.1, que permite distribuir junto com o mod desde que o texto da licença vá no pacote. Cobre os acentos do português e Ō/Ū. Entra como atlas de pixels gerado por script (`bleachmod:display`), não como TTF em tempo real.
- Texto: a letra do próprio Minecraft, **só em 1x ou 2x**. Acaba com 0,5x a 0,8x.
- O `bleachmod:title` atual fica até a última tela migrar.

**Medidas** (pontos de interface): margem 8, espaço entre linhas de lista 4, linha de texto 10 a 12, fio 1,5 a 2, corte diagonal de 3 a 16.

**Movimento:** entradas de 4 a 6 ticks, sem quicar. Nada pisca mais de 2 vezes por segundo. Movimento reduzido: tudo aparece no lugar, sem deslizar.

## 5. Parte A: a conversa

### 5.1 Peças e tamanhos (1080p, escala 4 = 480x270 pontos)
| Peça | Medida |
|---|---|
| Faixa | altura 74, colada embaixo, de borda a borda; opacidade 100% |
| Fio branco | 1,5, três pontos acima da faixa |
| Busto | altura 178 (Senbonzakura), 196 (Benihime, pelo cabelo), 150 (NPC); sai da faixa por cima |
| Placa do nome | altura 21, letra com 13 de altura, sobe 13 acima da faixa |
| Texto | começa em x 142, largura até 262, **no máximo 3 linhas**, entrelinha 12 |
| Rodapé | teclas, contador `4/5` e marca de continuar |
| Mundo | escurece para 86% no alto e 62% embaixo |

- **Senbonzakura:** corte limpo na ponta, 7 pétalas paradas ou caindo devagar. Orgulho contido: nada treme.
- **Benihime:** pano rasgado na ponta, linha vermelha costurada na borda, placa em pincel. A costura se fecha da esquerda para a direita em 8 ticks.
- **NPCs:** a peça de corte limpo com a cor deles.
- `Espírito da Zanpakutō` é um rótulo novo, não uma fala. Precisa do seu ok.

### 5.2 Retrato
| Opção | Custo de fazer | Custo por quadro | Avaliação |
|---|---|---|---|
| **A. Busto 3D vivo** | Baixo: o modelo já existe | Um modelo a mais, só durante a conversa | **Recomendado.** Fiel ao que está na sua frente, respira e muda de olhar |
| B. Ilustração em duas tintas | Uma imagem por personagem e por expressão. O exemplo saiu do nosso modelo; desenhar à mão custa bem mais e não foi feito aqui | Uma textura | Mais "capa de volume", porém parada; o rosto perde leitura |
| C. Sem retrato | Nenhum | Nenhum | Perde a presença. Serve de reserva para NPC sem modelo |

**Risco técnico da opção A:** `ZanpakutoSpiritRenderer` guarda um movimento por entidade, com física de cabelo. Desenhar a mesma entidade do mundo com `EntityPreview`, que troca a rotação do corpo, faria o cabelo chicotear nos dois lugares. Usar uma **entidade só do cliente**, fora do mundo, criada ao abrir e solta ao fechar.

### 5.3 Ritmo
- A linha inteira é medida e quebrada antes. As letras só aparecem, então nada pula de linha.
- Senbonzakura 32 letras por segundo, Benihime 40. Pausa: vírgula 3 ticks, ponto 6, reticências 10.
- `(o vento leva o resto)` e `(um riso cobre a palavra)` ficam em itálico mais apagado. No lugar do nome passa uma mancha: pétalas ou tinta, em 10 ticks. O texto da linha não muda.
- Movimento reduzido: a fala aparece inteira e a mancha já nasce pronta.

### 5.4 Controle
| Ação | Tecla |
|---|---|
| Completar, depois avançar | Clique esquerdo, Espaço ou Enter |
| Pular para a última fala | Segurar Espaço por 12 ticks, com um traço que enche |
| Sair | Esc |

- É uma `Screen` transparente que não pausa. Por isso o clique não ataca, o E não abre o inventário e nenhuma tecla do mod (X, Alt, J, R, G, V, K, Z, 1 a 4, F, C, M, Y) dispara.
- O primeiro clique é ignorado por 4 ticks, para não engolir a primeira fala.
- Pular leva **até a última fala**, nunca além: o objetivo é sempre mostrado.
- O jogador fica parado e a câmera vira para quem fala em 8 ticks (sem virada no movimento reduzido). HUD, chat e avisos somem em 4 ticks; os avisos esperam na fila.

### 5.5 Interrupções e multijogador
- **Dano, morte, distância acima de 8 blocos, troca de dimensão ou NPC ausente:** a conversa fecha na hora. Não há invulnerabilidade. Falar de novo retoma na mesma fala.
- O servidor manda: `ConversationS2C` (quem fala, chaves das falas, índice) e `ConversationC2S` (avançar, pular, sair). Ele confere distância, fala atual e intervalo mínimo. A missão só avança quando o servidor aceita a última fala, como hoje.
- Cada jogador vê só a sua. Quem está ao lado vê o personagem parado, sem faixa.
- Cliente e servidor precisam da mesma versão: aumentar `Reference.NETWORK_PROTOCOL` (hoje `2.55`).
- Corrigir junto: `SewnWorldService` e `ZanpakutoQuestEvents.attend` criam um espírito cada um. Só um pode ficar.

### 5.6 Acessibilidade e telas
- Narrador do Minecraft lê "nome: fala" uma vez por linha, com o texto completo.
- Opção `Registrar falas no chat`, desligada por padrão.
- Opção de velocidade: lenta, normal, instantânea.
- Tela larga: a faixa vai até as bordas e o conjunto fica no meio. Abaixo de 400 pontos de largura, texto em x 104 a 112, corte da ponta cai de 50 para 14 e o busto encolhe.
- Medi todas as falas das duas, em PT e EN, com a letra do jogo: cabem em 3 linhas nas larguras 262 (1080p) e 192 (4:3). Na largura 184 (1080p com interface na escala 6), só a quinta fala da Benihime em inglês dá 4 linhas. Regra: passou de 3, a fala vira duas páginas, cortada na frase.

### 5.7 O nome revelado (A3)
- Faixa inclinada de 86 pontos no meio da tela, nome com 50 de altura e cor em 6 degraus. Entra em 6 ticks, fica 38, sai em 6 e encolhe até a placa, que troca `???` pelo nome.
- Sem fala nova: o texto desse momento ainda precisa ser escrito e aprovado.
- Sem clarão. No movimento reduzido, aparece e some sem deslizar.
- Benihime tem 8 letras: usar a mesma altura e deixar a tinta ocupar o resto.

### 5.8 Fala em combate (A4)
- Tira de 28 pontos acima da barra de combate: rosto de 20, nome e uma linha (duas no máximo).
- Não usa tecla e não para o jogo. Dura 40 ticks mais 1 tick por letra; fila de 2, a terceira substitui a mais velha.
- Some se um aviso de perigo precisar do lugar. O rosto é imagem pronta, não modelo vivo.

### 5.9 Custo e aceite
Teto: até 0,3 ms por quadro com a conversa aberta, medido em 1080p; zero com ela fechada; nenhuma textura acima de 1024x256; quebra de linha calculada uma vez por fala, não por quadro.

- [ ] As 5 falas, `waiting`, `mastery` e `done` das duas, em PT e EN, em 1280x720, 1920x1080, 1024x768 e 2560x1080: nenhuma página passa de 3 linhas nem encosta na ponta.
- [ ] Segurar o clique esquerdo durante a conversa não ataca; E não abre o inventário.
- [ ] Tomar dano fecha em até 1 tick; falar de novo volta na mesma fala.
- [ ] Dois jogadores no mesmo espírito, em falas diferentes, sem trocar texto.
- [ ] Pular mostra a fala do objetivo; a missão começa uma única vez.
- [ ] O cabelo do espírito no mundo não se mexe quando o busto abre.
- [ ] Nenhuma fala no chat com a opção desligada; todas com ela ligada.
- [ ] Capturas de dia, de noite, no mundo claro da Senbonzakura e no escuro da Benihime, com e sem movimento reduzido.

**Arquivos:** `server/events/ZanpakutoQuestEvents.java`, `server/world/SewnWorldService.java`, `common/network/NetworkHandler.java`, novos `common/network/s2c/ConversationS2C.java` e `c2s/ConversationC2S.java`, novo `client/gui/ConversationScreen.java`, novo `client/hud/BattleLineHud.java`, `client/BleachClient.java`, `client/comfort/VisualComfort.java`, lang PT e EN, `font/display.json` com atlas e licença.

## 6. Parte B: o resto

### 6.1 HUD (B1)
- **Painel:** cerca de 213x50 pontos com os números, contra os 240x59 de hoje no tamanho cheio. Duas barras no lugar de três.
- Orbe com chama continua, com a espada da forma atual dentro e a cor da forma na chama.
- Vida em cima com rastro claro do golpe (some em 12 ticks); Reiatsu embaixo com o número. Fundo escuro atrás dos números para o céu claro.
- Fôlego só aparece quando não está cheio. A transformação vira anel no orbe, só enquanto carrega.
- Sai o texto solto de Reiatsu, Forma, Pontos e Recargas. Ponto ganho aparece como `+150 PE` por 40 ticks; o total mora na ficha.
- **Missão:** uma por vez, no canto direito, com contador e seta. Fica abaixo do nome do chefe quando houver um.
- **Avisos:** no pincel vermelho, no alto e no meio, um por vez, 60 ticks, abaixo da barra de chefe.
- **Barra de combate:** mesma posição e mesmos tamanhos, aprovados. Só muda a pele. O losango verde de "dá para comprar" continua.

### 6.2 Diário (B2)
- Ficam: três colunas, faixa vermelha centralizada, arcos com a Zanpakutō, chamas, pergaminho, pincel e a máscara de Hollow, agora como marca d'água atrás do texto.
- Sai a moldura de circuito. Linhas altas o bastante para duas linhas de nome, com o estado embaixo.
- Estado da missão logo abaixo do pincel. Contador com barra. Escolhido é vermelho com barra branca; feito tem marca.
- Sem recompensa, o bloco inteiro some, em vez de ficar vazio como hoje.
- Janela de 420x212: cabe em 720p (427x240). Abaixo de 400 de largura, os arcos viram abas no alto.
- A aba Ordens mantém o conteúdo e os quatro estados; só troca a pele.

### 6.3 Ficha (B3)
- Esquerda: o jogador na frente do nome da espada, como capa de volume. Sem espada escolhida, o fundo mostra `ASAUCHI`. Nomes longos quebram em duas linhas ou encolhem em degraus inteiros.
- Direita: abas Caminho e Atributos no alto, pontos sempre à vista, as três formas com maestria, uma técnica por linha com ícone.
- A explicação fica fixa embaixo e não cobre mais nada. Clique duplo para confirmar e botão direito para acompanhar continuam.

### 6.4 Missão do NPC (B4)
- É a mesma peça da conversa, com um cartão de papel: objetivos, recompensas e os botões. A conversa vem primeiro; cartão e botões entram na última página.
- Texto longo é dividido **por frase**, sem mudar palavra. O prefixo `Rukia:` sai da fala porque o nome já está na placa.
- Várias missões: setas no cartão, com `1/3`. Os botões do Urahara (isca, esfera, canhão, duelo) entram no mesmo lugar, com a mesma lógica.
- `Agora não` é rótulo novo no lugar de `Concluído`, que hoje parece encerrar a missão.

### 6.5 Técnica e custo
- Tudo continua em `gui_layouts/*.json`. O motor precisa de três acréscimos: polígono inclinado, altura que segue o texto e imposição de escala inteira. Os JSON antigos seguem funcionando.
- Peças em um atlas de 512x512, com 9 fatias. Retícula é textura pronta, não pontos desenhados por quadro.
- Teto: HUD inteiro até 0,2 ms por quadro; não pode custar mais que o atual. Textos só são refeitos quando o valor muda.

**Aceite**
- [ ] Nenhum texto fora de 1x ou 2x; nenhum nome vazando do botão, em PT e EN.
- [ ] HUD em 720p: painel, missão, barra de chefe e aviso ao mesmo tempo, sem se tocar.
- [ ] Números legíveis sobre neve, céu, noite e o mundo da Senbonzakura.
- [ ] Imagens convertidas para tons de cinza ainda mostram escolhido, feito, bloqueado e disponível.
- [ ] Todos os botões de hoje continuam alcançáveis, inclusive os do Urahara.
- [ ] GameTests existentes passando.

**Arquivos:** `client/hud/ReiatsuHud.java`, `TrackedQuestHud.java`, `client/hud/posture/`, `client/gui/{StoryToastManager,JournalScreen,StatusScreen,NpcQuestScreen}.java`, `client/gui/layout/`, `assets/bleachmod/gui_layouts/*.json`, `textures/gui/`.

## 7. Fatias de produção, por ganho para o jogador

| # | Fatia | Ganho | Risco | Depende de |
|---|---|---|---|---|
| 1 | Letra Anton em atlas, faixa, placa e conversa das duas Zanpakutōs, com busto vivo | Muito alto | Médio: rede e entidade só do cliente | Aprovação de A1, A2, A7 |
| 2 | HUD: painel novo, sem texto solto, missão e avisos | Muito alto | Baixo | 1 (letra) |
| 3 | Missão do NPC na peça da conversa | Alto | Médio: muitos botões especiais | 1 |
| 4 | Fala em combate e nome revelado | Alto | Baixo no visual; **o texto ainda precisa ser escrito** | 1 e a missão 3 |
| 5 | Diário | Alto | Médio: muitos estados e a aba Ordens | Acréscimos no motor de telas |
| 6 | Ficha | Médio | Baixo | 5 |
| 7 | Pele da barra de combate, cartões da primeira Zanpakutō, roda e limpeza da arte antiga | Médio | Baixo | 2 e 5 |

Cada fatia pode ir ao jogo sozinha. Entre a 2 e a 5, HUD novo e diário antigo convivem por um tempo.

## 8. Decisões do usuário

1. **Retrato:** busto vivo, ilustração ou sem retrato. Recomendo o busto vivo.
2. **Linguagem "Página de tinta"** para tudo, tirando a moldura de circuito neon. Recomendo sim; chama, orbe, faixa vermelha, pincel e pergaminho ficam.
3. **Jogador parado durante a conversa**, com dano fechando na hora. Recomendo sim.
4. **Título com a letra Anton** e texto com a letra do Minecraft. Recomendo sim.
5. **O nome no diário:** fica como está. O jogador escolhe a espada pelo nome (cartões da primeira Zanpakutō, mensagem "%s respondeu ao seu chamado" e o próprio item), então esconder só no diário não guarda segredo. O `???` da conversa quer dizer outra coisa: o espírito ainda não disse o nome a você. Os títulos das missões já não citam a espada desde 25/12 ("A voz da espada", "O vínculo").
6. **Rótulos novos:** "Espírito da Zanpakutō" e "Agora não". Recomendo os dois.

## 9. O que não foi verificado

- Movimento e tempo de texto do Hades, vistos só em imagens paradas.
- Custo por quadro: os números são tetos a medir, não medidas.
- Nada rodou no jogo. O busto das maquetes veio de um renderizador nosso, com a geometria e as texturas do mod; a luz do jogo pode mudar o tom.
- Benihime sobre captura real do mundo dela.
- Falas do duelo e da revelação: não existem ainda.
- Leitura em tons de cinza e simulação de daltonismo: ficam para a conferência em imagem.
- Lista completa dos textos de NPC em 3 linhas: só o da Rukia foi testado.

## 10. Revisão da sessão principal (25/12/2026)

Vistas as 18 imagens e a prancha com Hades, capas e páginas. **Pronto para o usuário decidir.** Acertos para a produção:

1. **Maquetes com texto antigo.** B2 mostra "A voz de Senbonzakura", "O vínculo com Senbonzakura" e "tirar a sua vida". O que vale é o arquivo de idioma: "A voz da espada", "O vínculo" e "nenhum inimigo ferir você".
2. **A2 com três linhas está apertada:** o rótulo encosta na costura e o rodapé encosta na terceira linha. Com três linhas, a faixa cresce para cerca de 82 pontos ou o rótulo vai para o lado da placa, acima da faixa.
3. **Resto de pixel na letra:** o primeiro `?` da placa tem um risco solto em cima. É do atlas; corrigir ao gerar o definitivo.
4. **"Sem fôlego" (B1, estado 3)** está sem fundo escuro e some no céu claro. Recebe a mesma placa dos números.
5. **A sombra `???` atrás da fala** fica no máximo no contraste da maquete: nunca disputa com o texto.
6. **Cartão com os nomes das técnicas** ao trocar de forma continua existindo; a maquete de B1 só não o mostra.
