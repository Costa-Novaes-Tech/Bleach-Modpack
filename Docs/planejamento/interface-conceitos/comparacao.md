# Interface: os três conceitos e a recomendação

**Situação (25/12/2026): RECUSADOS pelo usuário.** O estilo de HQ foi descartado por poder confundir quem joga, e um HUD por Zanpakutō não é viável. O caminho novo está em [`../interface-esquema/esquema.md`](../interface-esquema/esquema.md). O texto abaixo fica só como histórico. Nada foi programado. A proposta anterior (`../interface-2026-12-25.md`) foi recusada por ser só troca de fonte e cor.

Folha com os três lado a lado: `tres-conceitos.jpg`. Detalhes: `a-conceito.md`, `b-conceito.md`, `c-conceito.md`. O que cada momento precisa responder: `briefing.md`.

## O que cada um faz melhor
| | A, a espada | B, a página | C, o mundo |
|---|---|---|---|
| Ideia | O HUD é a sua Zanpakutō: cabo = Vida, guarda = técnicas, lâmina = Reiatsu | A tela é uma página do mangá cortada em quadros | Não há janela: fita, borboleta, aparelho e mundo interior |
| Melhor em | Luta e liberação | Impacto e memória do que você viveu | Explorar, diário e conversa |
| Pior em | Diário ainda é um bloco de texto; em 1ª pessoa há duas espadas na tela | Um desenho por técnica, forma e espada; cobre um quarto da tela | As lâminas da luta cercam o inimigo e disputam com as pétalas de verdade |
| Custo | Médio: uma textura por espada | O mais alto: 12 cenas só na Senbonzakura | Médio, e alto na ficha: um mundo por espada |

## Recomendação: "a espada e a fita"
A espada é você. A fita vermelha (Reiraku) liga você às pessoas e às missões.

| Momento | De onde vem | Por quê |
|---|---|---|
| Explorando | C | Tela limpa. A borboleta do inferno guia, e pousa na mão quando há prêmio |
| Luta | A | Um objeto só responde a tudo, e a guarda de quatro janelas é da própria Senbonzakura |
| Liberação | A | A lâmina do HUD se desfaz em pétalas e, no Bankai, vira as duas fileiras |
| Primeira liberação de cada forma | B | A página de título aparece uma vez só, para não tapar a luta depois |
| Diário | C, com uma peça da B | Fita da história e Denreishinki já aprovado. Missão feita mostra a imagem do momento vivido |
| Ficha | A, com o fundo da C | A espada desmontada serve a qualquer Zanpakutō. Atrás dela, o mundo interior, quando a espada já tem um |
| Conversa | C, com uma peça da B | Rosto na tela inteira e fala na fita. As pétalas passam por cima do nome que você não ouve |

**Ficam de fora:** a tira de quadros e o som como barra (B), as lâminas em volta da mira e a pressão nas bordas (C).

## O que ainda precisa de cuidado
- **Quincy e Hollow** não têm Zanpakutō. O sistema precisa de outro objeto para eles.
- **Hakuteiken e Grand Fisher** (B) foram desenhados sem quadro do mangá ao lado. Se entrarem, estudar antes.
- **Não testado em nenhum dos três:** inglês, shader, ultrawide e custo real no jogo.
- **Regra nova a decidir na hora da conversa:** se levar golpe fecha a fala.

## Ordem de produção, se aprovado
1. Conversa, que pertence ao B4 e já tem os textos aprovados.
2. Depois do B4: luta e liberação, exploração, diário e ficha, uma por vez.
