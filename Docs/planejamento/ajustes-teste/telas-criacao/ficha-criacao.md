# Ficha: criação de personagem (4 telas)

Janela de referência: 420x264 pontos de GUI (1260x792, escala 3). Layout de 920x528 pixels de arte, `art_density 2`, centrado por `LayoutGeometry.place`, como a tela Personagem. Todas as medidas abaixo são nesses pixels de arte. Nada foi programado.

## 0. O que decide a obra

**Visto** (abri o quadro) e **lido** (só o texto da wiki) estão separados.

| Tela | Traços que não podem faltar | Fonte |
|---|---|---|
| Raça: Shinigami | quimono preto, gola e faixa brancas atadas na frente, espada | visto: cap. 1, 187, 202 |
| Raça: Quincy | uniforme branco, arco de luz ciano, cruz com anel presa ao pulso | visto: cap. 34, 46, 91, 486; anime 28 |
| Raça: Hollow | máscara de osso com dentes, buraco que atravessa o corpo, Hueco Mundo claro com lua fina | visto: cap. 1, 190, 227, 244; tabela do databook UNMASKED (a maioria dos Espada tem o buraco no peito) |
| Raça: Fullbringer | braço direito preto, faixa vinho, borda branca, aba no ombro; roupa comum | visto: cap. 39, 102, 191, 242; pingente do Ginjō no 432 |
| Aparência | o personagem inteiro, vestido, grande | visto: cap. 52, 202, 424 |
| Zanpakutō: Benihime | bengala de cabo curvo que esconde a lâmina | visto: cap. 16, 64; anime 19 |
| Zanpakutō: Senbonzakura | guarda retangular de quatro vãos, como janela | visto: cap. 116, 301 |
| Zanpakutō: Mundo Interior | um lugar que pertence a quem luta | visto: cap. 63, 110; anime 19 (o do Ichigo) |
| Conforto | riscos retos que saem do contato, clarão branco | visto: cap. 109, 340, 344, 346 |

- **Lido:** a Asauchi é uma Zanpakutō sem nome, emprestada ao entrar na Academia, e a alma do dono fica gravada nela; Nimaiya forjou todas (cap. 529).
- **Não encontrei:** quadro da entrega de uma Asauchi a um aluno; o Mundo Interior da Benihime e o da Senbonzakura. Os dois fundos usados são criação do mod, já aprovada no B4.
- Não há emblema novo. O uniforme identifica a raça e a espada selada identifica a Zanpakutō.

## 1. Escolha da raça

**Funções preservadas**
- Abre sozinha quando não há personagem; Esc não fecha; não pausa o jogo.
- Quatro cartas na mesma ordem. Só Shinigami e Quincy respondem a clique, Enter e Espaço, e levam à Aparência.
- Hollow e Fullbringer mostram cadeado e "Em breve".
- Foco por mouse ou Tab, zoom de 3%, narrador, aviso de futuras atualizações.

**O que muda**
- Uma faixa embaixo explica a origem em foco, inclusive a bloqueada. Hoje a bloqueada não recebe foco: ela passa a receber, só para leitura, sem ação.
- "Hollow / Arrancar" vira "Hollow", porque a carta mostra um Hollow. A fonte de título também não tem a barra.

**Medidas**
- Placa do título: x 240, y 0, 440x62.
- Cartas: 214x310, x = 2 + 234 x índice, y 66. Arte recuada 8 em cada lado. Moldura `portrait_frame` (corte 56, 152, 56, 78).
- Botão da carta: 198x32, y da carta + 318 (`quest_row`: normal, vermelho no foco, bloqueado).
- Faixa: 720x88 em (100, 424), até 2 linhas. Rodapé em y 516.

**Duas saídas para o usuário**
- **A, recomendada:** avatares de Minecraft vestidos, cada um na sua cena. Combina com o que o jogador vai ver no jogo e mostra os traços certos.
- **B:** os retratos que o mod já tem. São mais detalhados, mas o do Grimmjow não tem o buraco no abdômen (cap. 229) e o do Ichigo tem farrapos vermelhos e lâmina quebrada que o mangá não mostra.

**Textos propostos**
- Shinigami: "Guardião das almas, de quimono preto. Luta com a Zanpakutō e segue o caminho da Soul Society."
- Quincy: "Humano que junta o Reishi do ar e dispara flechas de luz. Uniforme branco e cruz de prata."
- Hollow: "Alma que perdeu o coração: máscara branca e um buraco no corpo. Caça, evolui e pode virar Arrancar."
- Fullbringer: "Humano que puxa a alma das coisas. O poder nasce de algo que ele tem orgulho de carregar."
- Rodapé: "Outras origens serão liberadas em futuras atualizações."
- "SUA JORNADA COMEÇA AQUI" e "Escolha a origem do seu personagem." vão para a faixa enquanto nada tem foco.

**Produção:** um atlas de 1568x572 com as quatro artes prontas (`cenas.py` gera). Um desenho por carta; bloqueada usa versão apagada no próprio atlas (altura total 1144) ou tinta por código.

## 2. Aparência

**Funções preservadas**
- Modelo, Traje, Cabelo, Olhos, Boca, "Nenhum" em todas, Cor da pele, Cor do cabelo, Cor dos olhos com "Original".
- Skin do Minecraft, Aleatório (desliga a skin do Minecraft), Padrão (mantém a skin), Voltar ou Cancelar, Confirmar, arrastar para girar.
- Ao criar: Esc não fecha, Confirmar espera o servidor e fica apagado. Ao editar: Esc fecha sem gravar.
- A linha "Corpo" continua escondida enquanto houver uma só opção. Quando houver mais, entra como quinta faixa e as faixas passam de 52 para 42 de altura.

**O que muda:** nove opções visíveis por linha, em miniatura clicável, e todas as cores à vista. A linha escolhida fica no centro.

**Medidas**
- Janela: moldura 920x460 em (0, 42).
- Avatar: 250x350 em (18, 74). Fundo `portrait_bg`.
- Coluna de opções: x 282, largura 622. Linha de modelo e skin: y 74, altura 30.
- Faixas de peça: 52 de altura, passo 56, a partir de y 110. Miniatura 42x42, passo 46. Setas 26x30.
- Faixas de cor: 28 de altura, passo 32. Amostra 32x18, passo 38. "Original": 96x18.
- Botões de baixo: y 450, altura 36. Confirmar: 246x40 em (622, 448).

**Miniaturas:** recortes diretos da textura da peça (rosto 8x8 ou tronco 16x12), na camada de base e na de fora. Não precisa compor 41 skins.

**Texto novo:** "Com a sua skin, peças e cores não aparecem." e "Minha skin do Minecraft: Sim / Não".

**Achado:** `catalog.json` só tem aparência inicial para Shinigami. Um Quincy novo começa de quimono preto. Proposta: `outfit:uryuu`, `hair:uryuu`, `eyes:uryuu`, pele `#F3D2B5`.

## 3. Primeira Zanpakutō

**Funções preservadas**
- Abre pelo pacote do servidor, com as mesmas condições. Não pausa. Esc e "Voltar (sem custo)" deixam a escolha pendente.
- Só Benihime e Senbonzakura. "Escolher" apagado até selecionar.
- Segundo clique em até 3 segundos; trocar de lado desarma.
- As quatro consequências: escolha única, Maestria do zero, treino da Asauchi, preço do Shikai lido do servidor (ou "ainda não foi definido").

**O que muda:** a tela inteira se divide nos dois Mundos Interiores, com a Asauchi no meio. O lado escolhido acende e o outro perde a cor. A barra amarela mostra os 3 segundos, que hoje são invisíveis.

**Medidas**
- Cada lado: metade da tela, clicável inteiro. Fundos `missions/*/background.png`, ajustados pela altura, terminando atrás da caixa.
- Espada selada: modelo do item, cerca de 260 de altura, centro de cada lado. Asauchi: 200 de altura, no centro.
- Nome: `title_brush` 250x48, y 330. Caixa: 840x126 em (40, 398). Botões: 220x40 e 220x34.
- Barra do tempo: 204x5, sob o botão.
- Com três ou quatro Zanpakutōs, cada uma vira uma coluna. A partir de cinco, a tela precisa de rolagem.

**Cores:** Benihime `#F0304E` e `#FF9AA6`; Senbonzakura `#E0559A` e `#FFB7D6`; Asauchi `#A8E6FF`.

**Textos novos:** "Lâmina escondida em uma bengala", "Guarda em forma de janela", "Clique de novo para selar o pacto.", "Fechar não custa nada: a escolha espera."

**Defeito fora desta tela:** no modelo da Senbonzakura a guarda é dourada e vazada, sem a cruz da janela, e o cabo é malva. No mangá é tudo aço cinza e o cabo é cinza-azulado. O gancho da Benihime é dourado; no mangá é marrom com ponta de aço.

## 4. Conforto visual

**Funções preservadas**
- As seis opções e seus valores: Clarões (3), Tremor 0 a 100%, Movimento (2), Pausa no acerto (2), Aviso de área (2), Tamanho do HUD.
- As seis explicações, agora no papel, sem esperar o mouse parar. As duas notas ficam sempre visíveis; a que se aplica à opção em foco fica vermelha.
- Abre pelo menu de mods e pela acessibilidade do Minecraft, com ou sem mundo. Grava ao fechar. Esc volta. Narrador lê as notas.

**Medidas**
- Seis linhas de 446x56 em (18, 76), passo 60. Botões de 28 de altura.
- Prévia: 424x242 em (478, 76). Papel: 424x164 em (478, 322). "Concluído": 220x38 em (131, 446).

**Prévia:** mostra a opção em foco. Uma figura pronta de 416x236 com o golpe e outra com a rua; clarão, riscos, círculo e painel são desenhados por cima.
- Clarões: Completos 62%, Reduzidos 25% (40% de 62), Desligados 0%. A prévia é parada e nunca pisca.
- Tremor: usa a figura do golpe, com deslocamento de até 3 pixels por 6 ticks quando o valor muda. Com movimento reduzido, não mexe.
- Pausa no acerto: a mesma figura, parada. A pausa só é sentida no combate.
- Aviso de área: normal com o vermelho do jogo; alto contraste com borda `#FFFFFF` e desenho `#FFD400`.
- Tamanho do HUD: o painel na proporção real da tela.

## Cores e letra comuns
Fundo `#030A1C`, borda `#1E6FB8`, foco `#A8E6FF`, selecionado `#FFE066`, rótulo `#A9B8CC`, papel com tinta `#3A2A1C`, nota `#6B5540`, alerta `#8B1A1A`. Letra: 1,5 por ponto (2 pixels de tela) no menor texto e 2,0 nas frases.

## Teclas
- Setas, Tab e Shift+Tab movem o foco. Enter ou Espaço ativam.
- Na Aparência, esquerda e direita trocam a peça ou a cor; a roda do mouse faz o mesmo sobre a linha.
- Nos controles deslizantes, esquerda e direita ajustam.

## Movimento reduzido
- Sem zoom de carta e sem transição de cor entre os lados. O estado muda de uma vez.
- O avatar não balança. O tremor da prévia não roda.
- A barra dos 3 segundos continua, porque informa um prazo.

## Desempenho
- Nenhuma partícula, nenhum shader, nenhuma textura criada por quadro.
- Raça: até 25 desenhos por quadro. Primeira Zanpakutō: 3 modelos de item e 2 fundos. Conforto: até 60.
- Aparência: 1 modelo de jogador e 36 miniaturas. Cada textura de peça visível é carregada ao entrar na faixa e solta ao fechar a tela. Agrupar os desenhos por textura.
- Teto: 1 ms por quadro em cada tela.

## Arquivos envolvidos na produção
`ConfirmRaceScreen`, `CharacterAppearanceScreen`, `FirstZanpakutoScreen`, `VisualComfortScreen`, quatro JSON em `gui_layouts`, `pt_br.json`, `en_us.json`, `appearance/catalog.json`, atlas `gui/character/origins.png`, `gui/comfort/preview.png`.

## Critérios de aceite
1. Em 1260x792 nenhum texto é cortado, em português e em inglês.
2. Cada função listada acima tem um lugar na tela e funciona com o teclado.
3. A origem bloqueada recebe foco e não faz nada ao clicar.
4. Um Quincy novo abre a Aparência de branco.
5. Conforto abre pelo menu principal, sem mundo, sem erro.
6. A barra da Zanpakutō zera junto com o desarme do botão.
7. A captura do jogo ao lado da imagem desta entrega não mostra diferença de posição maior que 2 pixels de arte.

## Decisões do usuário
1. Raça: saída A (avatares) ou B (retratos)?
2. Quincy começa de uniforme branco?
3. Corrigir a guarda da Senbonzakura e o cabo da Benihime no modelo das espadas?
4. "Hollow" no lugar de "Hollow / Arrancar"?

## Fraco
- As pernas e mangas do avatar são retas; a hakama e a manga larga do mangá não aparecem.
- O arco do Quincy é mais fino que o do cap. 34, e faltam os óculos.
- A capa de cabelo "Renji" do catálogo parece um gorro de Natal, e aparece assim na miniatura.
- "Pausa no acerto" não tem prévia de verdade: a figura é parada.
- As imagens são montagem fora do jogo, com desenho por programa. Nada foi medido no jogo.
