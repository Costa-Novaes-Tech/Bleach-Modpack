# Interface em esquema

**Situação (25/12/2026):** esquema aprovado com ajustes. O usuário decidiu que **o visual de hoje fica**: texturas, letras e cores não mudam, só a organização. As imagens de como fica estão em [`design-atual/`](design-atual/) e foram **aprovadas com ajustes pontuais** no mesmo dia. Os ajustes já estão nas imagens e na seção 0. A produção começa pela Conversa.

As caixas cinza desta pasta são a primeira versão. Onde elas divergirem da seção 0, vale a seção 0.

Substitui as duas propostas recusadas em 25/12: a [troca de pele](../interface-2026-12-25.md) e os [três conceitos](../interface-conceitos/comparacao.md) em estilo de HQ.

## 0. Como fica, com o visual de hoje

Imagens montadas com as texturas e as letras do próprio mod, na escala do jogo. Os números do jogador são exemplos.

| Imagem | Pedido do usuário aplicado |
|---|---|
| `01-explorando`, `01b` | Vida, Reiatsu e Stamina no canto superior esquerdo, no mesmo painel. A Stamina ocupa a terceira barra. Itens no lugar de sempre. Missão no **centro da direita, só se o jogador escolher "Acompanhar"** |
| `01c-circulo-da-transformacao` | O círculo da esquerda enche conforme a transformação avança, no lugar da barra antiga |
| `02-combate` | Barras no mesmo lugar. Quatro técnicas grandes, Kidō em F, itens de 5 a 9. Vida do chefe no topo. A missão fixada encolhe para uma linha |
| `03-missoes-historia` | **Arcos à esquerda**, linha no centro sem legenda, contador nem barra de progresso, os quatro textos à **direita**. Abre na próxima missão depois da última concluída, ou na primeira |
| `04-missoes-ramo` | Ikkaku, Yumichika e Jirōbō em qualquer ordem |
| `05-missoes-senbonzakura` | A linha é a espada: a parte feita é lâmina, a que falta se desfaz em pétalas. Fundo do Mundo Interior dela |
| `06-missoes-benihime` | A linha é um rasgo: a parte feita está costurada em vermelho, a que falta está aberta. A agulha marca a missão atual |
| `07-missoes-sem-zanpakuto` | Aba fechada, com o que falta |
| `08-personagem` | Stamina com linha própria na lista. Só Zanpakutō e Forma têm cor. O nível no heptágono aparece ao passar o mouse |
| `09-zanpakuto`, `10-conversa` | Sem mudança em relação ao esquema |

**Regras que saem daqui**
- As abas ocupam a largura toda. Raça e SP saem do topo. Onde há compra, o saldo aparece junto do preço.
- Todos os arcos usam o mesmo retângulo, com espaço para dois nomes em duas linhas. A lista rola.
- Missão feita leva o sinal de correto, fechada fica cinza, atual tem a chama. A linha anda arrastando ou com a roda do mouse, como no Dragon Mine Z (referência de organização indicada pelo usuário).
- A dificuldade fica no canto inferior direito da tela de Missões e abre a troca ao clicar.
- O círculo mostra o valor que a barra "Transformação" já usava. Proposta: enquanto a forma estiver ativa, ele fica cheio e com a cor dela; ao selar, esvazia.
- O painel da esquerda, em Missões › Zanpakutō, mostra só o espírito e o nome. Com mais de uma espada, entram duas setas para trocar.
- Cada Zanpakutō ganha quatro peças: cena de fundo, cor da moldura, desenho da linha e desenho do ponto. A posição dos quadros não muda. As outras raças recebem o equivalente do poder delas.
- A faixa vermelha do título, as abas e o pergaminho são iguais para todos.
- O texto do canto inferior esquerdo (Reiatsu, Forma, Pontos espirituais) sai do HUD: o Reiatsu já está na barra, e Forma e SP ficam nas telas.
- Arco fechado continua como "???" no jogo. Nas imagens os nomes aparecem só para conferir a ordem.
- As missões de Zanpakutō e as de Ikkaku, Yumichika e Jirōbō não dão prêmio no catálogo; a tela diz o que elas abrem.
- Em janela pequena, a barra do chefe encosta no painel de vida. Na produção, o painel encolhe para não cobrir.

### Personagem no jogo (25/12/2026)

Capturas em [`producao/`](producao/) (`personagem-*`). A tecla K abre esta tela.

- **Comprar:** `+` e `-` escolhem níveis (com Shift, de 5 em 5). O preço sobe a cada nível, e a lista mostra a soma. Só **Confirmar** gasta: o servidor recebe a lista inteira e compra tudo pelo total mostrado, ou nada.
- **Heptágono:** o anel de fora acompanha o maior atributo, em múltiplos de 4 e nunca abaixo de 8, para a figura não sumir no começo nem estourar depois.
- **Texto do meio:** explica o último atributo mexido, com os números que o combate usa.
- **Aba Zanpakutō:** por enquanto mostra a lista de formas e técnicas que ficava na ficha, sem perder nada. A tela nova dela entra no lugar.
- **Guia** aparece apagada, e o Quincy tem a aba de poder fechada, até existirem.
- O nome da espada segue a regra do "???" quando a questline dela estiver ligada.
- Os preços em português passam a dizer **SP**; antes diziam PE, a mesma sigla da energia do Quincy.

### Missões no jogo (25/12/2026)

Capturas em [`producao/`](producao/) (`missoes-*`). A tecla J abre esta tela.

- **História:** os 11 arcos ficam à esquerda, todos do mesmo tamanho, com "???" e cadeado nos que não abriram. O mapa do arco se move arrastando ou pela roda do mouse, e clicar num ponto abre a missão no pergaminho.
- **Ramos:** o mapa sai dos pré-requisitos do catálogo (`MissionGraph`), sem posição escrita à mão. Ikkaku, Yumichika e Jirōbō abrem juntos depois da missão 3 e podem ser feitos em qualquer ordem; a 7 pede os três.
- **Zanpakutō:** cada espada pronta tem fundo, moldura, retrato e linha próprios (`textures/gui/missions/<espada>`). As setas trocam de espada quando há mais de uma. Sem espada, a aba diz o que falta e leva à missão.
- **Ordens:** as mesmas funções de antes na casca nova. Quem ainda não recebe ordens vê por quê.
- **Pergaminho:** o que aconteceu, o que fazer, onde e a recompensa. Quando o texto não cabe, os espaços apertam primeiro e só depois ele rola.
- A dificuldade fica no rodapé, e o clique nela abre a troca.
- A aba Formação fica escondida enquanto não houver missão dela.

## 1. O que muda e para quem

| Camada | O que é | Quantas versões |
|---|---|---|
| **Estrutura** | Posição de cada quadro, funções, teclas | **Uma só** |
| **Raça** | Moldura, cores, ícones, nome das abas e termos | Uma por raça |
| **Poder** | A tela do poder e a aba de missões dele: fundo, cor da moldura, linha e emblema | Uma camada leve por Zanpakutō (e equivalente) |

O HUD **não** muda por Zanpakutō. Só trocam os ícones das quatro técnicas e o nome da forma.

## 2. As raças

| | Shinigami | Quincy | Hollow e Arrancar | Fullbringer |
|---|---|---|---|---|
| Aba do poder | Zanpakutō | Arco espiritual (depois, Schrift) | Máscara e evolução (depois, Resurrección) | Fullbring |
| O menu é | Denreishinki | Registro Quincy | Instinto | O objeto pessoal |
| Estilos na figura | Zanjutsu, Hakuda, Kidō | A definir | A definir | A definir |
| Hoje no código | Completo | Tem poderes; não tem missões | Não existe | Não existe |

Vitalidade, Resistência, Reserva e Controle são iguais para todos. Os três vértices de estilo são de cada raça e serão definidos quando ela for trabalhada (M05). Os nomes desta tabela são propostas. Toda missão do catálogo hoje exige a raça Shinigami: a tela aceita as outras, mas o conteúdo delas ainda precisa ser escrito.

## 3. Telas

| Tela | Imagem | Resumo |
|---|---|---|
| Explorando | `02a` | Barras no canto superior esquerdo; missão à direita só se fixada |
| Combate | `02b` | Barras no mesmo lugar; embaixo, quatro técnicas (1–4), Kidō (F) e itens (5–9). Nada em volta da mira |
| Missões › História | `03a`, `03b` | Arcos e fillers à esquerda, linha do tempo no centro, missão escolhida à direita |
| Missões › Zanpakutō | `03c` | Bloqueada até ter a espada, dizendo o que falta. Depois, espírito à esquerda e linha personalizada |
| Personagem | `04` | Personagem à esquerda, figura de sete vértices no centro, atributos e SP à direita |
| Zanpakutō | `05` | Formas, técnicas, Maestria e vínculo. Personalizada por espada |
| Conversa | `06` | Caixa de fala com o nome na etiqueta. Serve a espíritos e NPCs |
| Raças | `07` | A mesma estrutura com quatro molduras |

**Abas de Missões:** História · Zanpakutō (ou o poder da raça) · Formação (campanha da raça, STR-08; some enquanto não houver missão) · Ordens (visual do Denreishinki já aprovado).

**Guia:** dicas já vistas e lugares conhecidos (M14-01B e M14-03C). Sem imagem própria nesta rodada.

## 4. Ordem dos arcos na barra

Fillers ficam onde o anime os exibiu, com a etiqueta "anime", e nunca bloqueiam a história.

| Ordem | Arco | Tipo | Temporada do anime |
|---|---|---|---|
| 1 | Shinigami Substituto | Principal | 1 |
| 2 | Resgate na Soul Society | Principal | 2 e 3 |
| ◇ | Bount | Filler | 4 e 5 |
| 3 | Chegada dos Arrancar | Principal | 6 |
| 4 | Hueco Mundo | Principal | 7, 8 e 10 |
| ◇ | Capitão Amagai | Filler | 9, no meio do Hueco Mundo |
| 5 | Batalha por Karakura (e o passado dos Visored) | Principal | 11, 12 e 14 |
| ◇ | Zanpakutōs rebeldes | Filler | 13, no meio de Karakura |
| ◇ | Exército Invasor do Gotei 13 | Filler | 15 |
| 6 | Agente Perdido | Principal | 16 |
| 7 | Guerra Sangrenta dos Mil Anos | Principal, com três partes (eras M07 a M09) | Série de 2022 a 2026 |

Fonte: [lista de episódios de Bleach](https://en.wikipedia.org/wiki/List_of_Bleach_episodes). Só os arcos 1 e 2 têm missões hoje. Arco ainda não liberado continua como "???" no jogo (M14-05A); nas imagens os nomes aparecem para dar para conferir a ordem.

## 5. Ramos da linha do tempo

- **Ramo da principal** (linha cheia, abre e fecha): missões que acontecem ao mesmo tempo. O jogador escolhe a ordem e precisa fazer todas. Exemplo: Ikkaku, Yumichika e Jirōbō, hoje em fila no catálogo.
- **Ramo secundário** (tracejado, losango): opcional. Exemplo: Don Kanonji, que o M13 já põe entre Grand Fisher e a isca Quincy. A missão ainda não existe.

## 6. Decisões anteriores que este esquema muda

| Antes | Agora |
|---|---|
| M14-01C: ficha e caminho juntos | Personagem (atributos) e Zanpakutō (formas e técnicas) em abas separadas |
| Compra de atributo na hora do clique | O jogador distribui, vê a figura prevista e confirma |
| Ikkaku, Yumichika e Jirōbō em fila | Ramo aberto, em qualquer ordem |
| HUD adaptativo: barras só quando mudam | Vida, Reiatsu e Stamina sempre visíveis no canto superior esquerdo |
| Barra de Transformação e Stamina solta embaixo | Círculo que enche e Stamina na terceira barra |
| Missão aceita aparece sozinha no HUD | Só aparece a que o jogador escolheu acompanhar |

Continuam valendo: arcos à esquerda e missão à direita (M14-05A), teclas da postura, recompensa recebida no diário, dificuldade de missão, acessibilidade e o "???" do nome da espada.

## 7. Depois da aprovação

1. Nenhum redesenho: as texturas de hoje são reaproveitadas.
2. Base comum: componentes, abas, linha do tempo e figura.
3. ~~Conversa primeiro, porque o B4 precisa dela~~ **(feita em 25/12, imagens em [`producao/`](producao/))**. Depois Personagem, Missões, Zanpakutō e HUD.
4. Ramo da principal: dados do catálogo e migração leniente com GameTest, para quem já está no meio da fila.
5. Quincy, quando o trabalho do João Pedro estiver conciliado. As outras raças, quando existirem.
