# Ficha: primeira Zanpakutō (cena, carrossel e aviso)

**Situação (26/12/2026): aprovada pelo usuário com dois ajustes, carrossel de cinco cartas e queda de costas para o fundo; a nova queda está com ele para conferir.** Imagens de comparação com a obra ficam fora do repositório.

Unidades: arte 920x528; tempo em ticks. **Visto** = quadro aberto. **Lido** = só texto. Os números de cena e de tela são proposta de desenho.

## 1. Cena
A tecla, os 5 s, o teste de 11 s e os 3 ruídos não mudam. Falhar ou soltar cancela, como hoje.

| Quadro | Ticks | Onde acontece | O que se vê |
|---|---|---|---|
| 1 Sentar | 0–16 da tecla | Câmera real | Corpo desce em 10 ticks; câmera sai dos olhos e gira 35° pela frente |
| 2 Respirar | 16 até o fim (100 ou 220) | Câmera real | Avança 1 bloco. Anel do HUD vai para o pé da tela (altura - 64), para não cobrir as mãos |
| 3 Silêncio | 0–24 depois de passar | Câmera real e camada na tela | Mundo perde a cor em 8 ticks; halo claro atrás do corpo; lâmina ciano |
| 4 A lâmina se abre | 24–44 | Última câmera real; a fenda é imagem | Câmera a 1,5 bloco do colo; fenda cresce de 0 a 300 px |
| 5 Queda | 44–92 | Imagem na tela | De lado, de costas para o fundo, afundando devagar |
| 6 Chegada | 92–124 | Imagem na tela | Pés na água, lua e só as cinco espadas. As duas liberadas acesas |
| 7 As cartas | 124–144 | Imagem na tela | As cinco cartas sobem 150 px |
| 8 Carrossel | 144 | Tela | Controles liberados |

- **Pular:** depois da primeira vez, Espaço ou Esc vai ao tick 144. Clique não pula, porque é a resposta ao ruído. Guardar "já viu" só no cliente.
- **Movimento reduzido:** 20 ticks. Sem câmera, fenda, queda ou subida; escurece em 10 e o carrossel aparece em 10.
- **Dano, morte, troca de dimensão ou desconexão:** fecha em 4 ticks, devolve câmera e controles. A escolha continua pendente.
- **Multijogador:** o corpo sentado vem do estado de meditação já sincronizado (`isShownMeditating`). Câmera, halo e lâmina acesa só no cliente do jogador.
- **Parede atrás da câmera:** encurtar por raycast; com menos de 1 bloco livre, usar a versão de movimento reduzido.

**Corpo sentado.** Hoje `PostureStance.stance` devolve `NONE` ao meditar, então não há pose. O mod não conta com BendyLib, e perna reta não cruza. Proposta: esconder as duas pernas do modelo e desenhar 6 caixas com a skin do jogador (2 coxas, 2 canelas, 2 pés). Quadril desce 9,4 px; braços -43° em X e 17° em Z; cabeça 8°; espada deitada em X, a 5,4 px do chão e 7,6 px à frente. Olhos fechados: 1 quad na cor da pele.

**Queda (quadro 5).** Passou de 28 para 48 ticks, para descer devagar. Desenhos: `cena-5-sequencia.jpg` e `cena-5-queda.jpg` (o meio).

Base: corpo deitado, rosto e barriga para a superfície, costas para o fundo, cabeça à esquerda da tela. O giro é no quadril, o ponto mais baixo do tronco. Câmera de lado, 15° para o lado do rosto e 21° acima.

| Graus | Início, 44 | Meio, 68 | Fim, 92 |
|---|---|---|---|
| Tronco: ombros acima do quadril | 6 | 13 | 19 |
| Balanço, no eixo do comprimento | -3 | 3 | -2 |
| Cabeça X (para trás) | -6 | -15 | -24 |
| Cabeça Y (rosto para a câmera) | 24 | 24 | 24 |
| Braço direito X / abertura | -28 / 22 | -66 / 26 | -94 / 30 |
| Braço esquerdo X / abertura | -44 / 16 | -86 / 20 | -112 / 24 |
| Perna direita X / abertura | -10 / 5 | -31 / 7 | -46 / 9 |
| Perna esquerda X / abertura | -3 / 4 | -19 / 5 | -31 / 6 |
| Quadril na tela, y de 792 | 300 | 392 | 470 |
| Luz | 100% | 72% | 46% |

- X negativo leva o membro para a superfície, como no `xRot` do jogo. Abertura é para fora: `zRot` positivo no lado direito, negativo no esquerdo.
- Interpolar com curva suave (seno), sem parar no meio. Cada braço e cada perna têm valores próprios: não espelhar.
- Bolhas: 34 saem da boca e 26 da roupa, sobem reto com leve zigue-zague. Quadrados vazados de 3 a 15 px.
- Cabelo e faixa subindo são opcionais: 7 mechas e 2 pontas de faixa, em caixinhas de 5 gomos. Sem isso, a pose já lê.
- Olhos fechados o tempo todo. A superfície aparece só até o tick 56.

## 2. Carrossel
| Carta | Centro x (px em 1260) | Altura (px) | Escurecimento |
|---|---|---|---|
| Centro | 630 | 486 | 0 |
| Vizinha | 319 e 941 | 372 | 30% |
| Ponta | 92 e 1168 | 276 | 60% |

- Largura = 0,68 da altura; centro y 372. A lista dá a volta.
- **Sem repetir:** percorrer as cartas da lista, não as posições. Distância de cada carta ao centro: `d = (i - atual + giro + 2,5) mod 5 - 2,5`. Cada uma é desenhada uma vez, da mais longe para a mais perto. Entre 2 e 2,5 ela some aos poucos e reaparece do outro lado. Conferido por conta em 1.005 fases do giro.
- Marcas de posição: cinco, centradas na tela (x 630). O texto "1 de 5" fica à direita delas e não as empurra.
- **Controles:** setas do teclado, A/D e roda giram 1; clique numa vizinha a traz ao centro; setas na tela; Enter ou "Escolher" abre o aviso; Esc fecha. Um passo leva 6 ticks; com movimento reduzido, troca direta.
- **Ordem:** Benihime, Senbonzakura (liberadas), Hyōrinmaru, Ryūjin Jakka, Nozarashi ("Em breve"). As outras 29 ficam guardadas em `pecas/guardadas`, fora do jogo.
- **Liberada:** mundo pintado, cor cheia, botão vermelho. **Em breve:** mundo adormecido em linhas de neon, selo com cortes vermelhos, botão cinza. Enter não faz nada nela.
- A trava continua no servidor (`FirstZanpakutoChoice.OPTIONS`). Kyōka Suigetsu fica de fora.

**Aviso.** Título "Selar o pacto". Textos: "{nome} ouviu o seu chamado." / "Sua Maestria com {nome} começa do zero." / "O que você treinou na Asauchi fica na Asauchi." / "Trocar será possível mais tarde, por um caminho próprio." Botões "Voltar" (foco inicial) e "Selar o pacto". Os textos atuais de escolha única e de custo em SP saem desta tela.

## 3. Espadas
No carrossel entram só as cinco; as demais ficam registradas para depois. Todas foram vistas em quadro. O modelo das cartas é conceito; só Benihime e Senbonzakura têm arquivo de item corrigido.

| Fonte | Espadas |
|---|---|
| Mangá | Benihime 64 · Senbonzakura 116, 301, 379 · Hyōrinmaru 101, 131 · Nozarashi 104 · Ryūjin Jakka 155 · Zabimaru 140 · Sode no Shirayuki 135 · Zangetsu 67 · Hōzukimaru 202 · Fuji Kujaku 137, 203 · Tenken 138, 326 · Ashisogi Jizō 121 · Suzumebachi 154 · Sōgyo no Kotowari 134, 151 · Haineko 169, 210 · Tobiume 101, 336 · Wabisuke 168, 318 · Katen Kyōkotsu 106, 335 · Minazuki 109, 154 · Nejibana 135 · Sakanade 184, 215 · Tachikaze, Tengumaru 216 · Kinshara, Haguro Tonbo -101, 216 · Kubikiri Orochi 190 · Kazeshini 177, 318 · Shinsō 168, 213 · Suzumushi 126, 211 · Hakkyōken 651, 654 |
| Só anime | Gonryōmaru ep. 54 · Ichimonji ep. 380 · Sanpo Kenjū ep. 315 (o cap. 104 mostra pouco) |
| Parcial | Gegetsuburi cap. 330: só parte da guarda. Cabo e comprimento são nossos |

- **Zangetsu** aparece na forma de Shikai: não tem forma selada. **Hakkyōken** e **Ichimonji** não são katanas.
- **Mundos interiores:** vistos o da Zangetsu (63, 110, 409) e a planície de gelo da Hyōrinmaru (cap. -16, ep. 239). Dos outros, **não encontrei**; são criação nossa a partir do nome.
- A água escura com a lua, nos quadros 4 a 7, também é criação nossa. A posição sentada é do cap. 408; o halo, dos caps. 229 e 408; a queda na água, do cap. 409. Nele o Ichigo mergulha de cabeça, com um rastro de bolhas; aqui o corpo desce de costas, a pedido do usuário. A pose vem de fotos reais: homem boiando de costas dentro da piscina (vista) e pessoas submersas de lado (vistas). Foto de lado de alguém afundando de costas até o fundo: **não encontrei**.
- As frases das cartas são tradução livre do nome, não conferida em fonte oficial.

## 4. Diferenças em relação à obra
- **Forma:** guardas simplificadas. A mais distante é a da Ashisogi Jizō, que na obra é um bebê e aqui são espinhos. A da Haguro Tonbo perdeu o labirinto.
- **Cor:** o bronze foi corrigido para `#A3925A`. O cabo da Benihime segue o mangá (marrom); no anime é amarelo.
- **Material:** sem gravação fina nas guardas nem fio trançado em relevo.
- **Tamanho:** guardas um pouco maiores que na obra, a olho, para ler na carta. A lâmina some atrás do nome.

## 5. Modelos corrigidos
Copiar `modelos/assets` por cima de `src/main/resources/assets`.
- **Senbonzakura** (selada, shikai, bankai, senkei): guarda retangular de aço com cruz, cabo cinza-azulado com losangos, ponta de aço. 23 elementos no lugar de 25; lâmina e eixo iguais. A Hakuteiken não muda.
- **Benihime** (selada e bankai): cabo marrom, ponta e anel de aço. Posições iguais.
- O gancho usa a chave `#hook`, não `#wood`: `BenihimeStandingGripGameTests` lê `#wood` para achar o cabo. **GameTests não foram rodados.**

## 6. Produção
- Peças: `pecas/mundos` (315x240, as três "Em breve"; Benihime e Senbonzakura usam o `background.png` de missão que o mod já tem, recortado em 1,31:1 com o centro em x 404 e 396), `pecas/fundos` (80x50, os cinco mundos já borrados e escurecidos), `pecas/espadas` (PNG transparente), `pecas/molduras` (110x162, cinza, para tingir com a cor da carta), `titulos-2/`.
- Arquivos prováveis: `FirstZanpakutoScreen`, `JinzenHud`, `PosturePose`, uma classe nova de cena no cliente e uma camada de pernas. `CinematicDirector` já tem câmera e bloqueio de controles para copiar o padrão.
- Teto: até 5 mundos, 5 espadas e 5 molduras por quadro. O fundo é a textura de `pecas/fundos` esticada na tela com filtro linear, sem shader; na troca de carta, os dois fundos se misturam em 6 ticks. Cena: 1 avatar, até 60 bolhas como quads, nenhuma partícula do mundo. 
- Clarões: nenhum. A luz leva 8 ticks ou mais para subir.
- Dia e noite: o quadro 3 escurece o mundo, então a cena lê igual. De perto e a 24 blocos, os outros veem só a silhueta sentada.

**Aceite, por captura:** (1) mãos e lâmina visíveis no quadro 2, com o anel abaixo; (2) nenhum texto cortado em 420x264; (3) liberada e "Em breve" distinguíveis em tons de cinza; (4) bater no jogador em cada quadro devolve a câmera em 4 ticks; (5) segundo jogador vê só a meditação; (6) Enter em "Em breve" não abre o aviso; (7) nada fala de SP nem diz que não dá para trocar; (8) girar uma volta inteira sem carta repetida nem buraco; (9) na queda, rosto para cima e quadril abaixo da cabeça e dos pés nos três instantes.

## 7. Decisão do usuário
1. O carrossel fecha também se o jogador apanhar com ele aberto? Recomendo sim; a escolha não se perde.
