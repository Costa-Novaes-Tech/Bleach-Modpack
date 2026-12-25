# Interface do zero: briefing (25/12/2026)

## O pedido
O usuário recusou a primeira proposta: "apenas mudou as fontes e cores, e algumas coisas, quero algo diferente e muito bem pensado em tudo". Vale para **tudo**: HUD, diário, ficha, missão de NPC e conversa.

**Por que falhou:** partiu da tela atual e trocou a pele. Painel no canto, barras deitadas, janela com três colunas e cartão de missão continuaram no lugar.

## A pergunta certa
Se a interface nascesse de Bleach, e não de um RPG comum, **que forma ela teria?** O que segura a informação, como ela entra, como reage à luta, como se passa de uma tela a outra.

## O que o jogador precisa, por momento
| Momento | Precisa | Não precisa |
|---|---|---|
| Explorando | direção e distância do objetivo; sinal de prêmio a receber; ordem de Hollow chegando | barras cheias, técnicas, números |
| Vai lutar (saca a espada, C) | Vida, Reiatsu, 4 técnicas da forma, Kidō (F), itens 5–9 | texto do objetivo por extenso |
| No meio da luta | ler de relance, sem tirar o olho do inimigo: posso usar a técnica? estou para morrer? acabou o fôlego? | qualquer coisa que exija leitura |
| Liberando Shikai ou Bankai | sentir que tudo mudou; progresso do preparo (segurar G); as técnicas novas | |
| Depois | o que ganhei (PE, Maestria), o que abriu | |
| Diário (J) | onde estou na história, próximo passo, o que recebi; ordens (Denreishinki) | |
| Ficha (K) | quem sou, forma e Maestria, o que falta para a próxima técnica, comprar com PE, atributos, Kidō | |
| NPC e espírito | quem fala, o que quer, o que ganho, aceitar | |

Estados de uma técnica: pronta, em recarga, sem Reiatsu, bloqueada, dá para comprar.

## Decisões do usuário que continuam valendo
- **HUD adaptativo** (M14-02B): explorando, só o objetivo; recursos aparecem quando mudam ou ficam baixos; em postura, tudo o que é de luta.
- Teclas e regras não mudam: C postura, 1–4 técnicas, 5–9 itens, F Kidō (segurar recita, F + roda escolhe), G libera, X guarda, Alt esquiva, J diário, K ficha. Dano, custo, recarga e preços também não.
- Textos aprovados não mudam. Conversa sai do chat, com a força de apresentação do Hades.
- Fidelidade à obra primeiro. Cobrir a tela não é problema.
- Acessibilidade: escala, fundo atrás de texto, sinal com forma além da cor, movimento reduzido.
- Não pausa o mundo; funciona em português e inglês, de 427x240 pontos a ultrawide; legível com shader, na neve e no escuro.
- O Denreishinki já tem visual aprovado na aba Ordens (`denreishinki-visual-ux-2026-12-20.md`).
- O nome da espada não é segredo (o jogador a escolhe pelo nome). `???` na conversa quer dizer que o espírito ainda não disse o nome a você.

**Não está preso a:** posição da barra de combate, orbe com chama, faixa vermelha, pergaminho, três colunas, moldura, fontes atuais.

## Três conceitos, um por pessoa
Cada um cobre tudo e segue a sua ideia até o fim. Se o estudo mostrar uma forma melhor **dentro do mesmo território**, troque e explique.

- **A. A espada.** A interface é a sua Zanpakutō. Lâmina, guarda, cabo, bainha e cordão carregam a informação; liberar a espada transforma o próprio HUD (a lâmina de Senbonzakura se desfaz em pétalas e volta conforme o Reiatsu volta; Benihime é outra peça). Diário e ficha nascem do mesmo objeto, por exemplo a espada desmontada sobre o pano de manutenção.
- **B. A página.** O jogador vive um volume de Bleach. Quadros que entram cortando a tela, onomatopeia e enquadramento no lugar de painel. O diário são volumes na estante: cada arco tem a sua capa, e as páginas têm quadros em branco que se preenchem com o que ele viveu. A ficha é uma página dupla de apresentação.
- **C. O mundo.** Nenhuma janela. A informação mora no corpo, no Reiatsu e nos objetos da obra: a pressão espiritual em volta do personagem e nas bordas da visão, a borboleta do inferno que traz e guia as missões, o Denreishinki na mão, a ficha como uma visita ao mundo interior com as formas da espada plantadas no chão.

## Prova de que não é troca de pele
1. **Teste do esqueleto:** as telas em cinza chapado, sem letra e sem cor, ao lado da atual, da recusada e entre si. Quem olha tem de ver formas e lugares diferentes.
2. **Teste do segundo:** a tela de luta vista por um segundo. Dá para dizer vida, Reiatsu e qual técnica está pronta?
3. **Teste da obra:** cada peça aponta para um quadro visto (capítulo ou episódio), não para "estilo Bleach".
4. **Teste da troca:** se a ideia servisse igual para outro anime, falta ideia.

## Entrega por conceito
Em `Docs/planejamento/interface-conceitos/`, com o prefixo da letra (`a-`, `b-`, `c-`):
1. `X-1-explorando.jpg` 2. `X-2-luta.jpg` (Shikai da Senbonzakura, vida em 60%, técnica 2 em recarga, 4 bloqueada)
3. `X-3-liberacao.jpg`: sequência de 4 a 6 quadros, selada → Shikai → Bankai 4. `X-4-diario.jpg` 5. `X-5-ficha.jpg`
6. `X-6-conversa.jpg`: espírito falando e, ao lado, missão da Rukia com objetivo, recompensa e aceitar
7. `X-7-esqueleto.jpg` 8. `X-movimento.mp4`: 5 a 8 s, sacar a espada, gastar Reiatsu, tomar golpe, liberar
9. `X-conceito.md`, até 120 linhas: a ideia em três frases, mapa momento → peça, como se navega, fontes vistas, custo e risco técnico no Forge 1.20.1, o que perde em relação às outras duas ideias, nota sincera nos quatro testes.

Imagens em 1920x1080 sobre capturas reais do mod, com "MAQUETE" no canto. Referências da obra e de jogos ficam fora do repositório.
