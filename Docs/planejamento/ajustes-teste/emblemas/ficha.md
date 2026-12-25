# Emblemas do círculo da transformação

Arte própria, 38x38 px, fundo transparente, contorno de 1 px, luz do alto à esquerda. Gerador: `hud_emblemas.py`.
**[M]** mangá, **[A]** anime. Todas as fontes abaixo foram abertas; o que não foi visto está marcado. Os quadros do mangá são da versão colorida.

## Um por um

| Emblema | O que é e por que identifica | Fonte vista | Cor (2ª cor) | O que mudou da obra |
|---|---|---|---|---|
| **Senbonzakura, Shikai** | Flor de cerejeira de **cinco** pétalas, com o corte na ponta. É o nome da espada | Pétalas soltas: [M] 116; [A] 41 | `#FF6FB0` | A obra mostra pétalas soltas; a flor inteira é nossa. O rosa é do anime: no mangá colorido são quase brancas |
| **Senbonzakura, Bankai** | A mesma flor, com as espadas gigantes subindo atrás. É a chegada da Bankai, não um ataque | [M] 142 e 301; [A] 52 | `#FFC2E4` (`#C93AA6`) | Na obra são duas fileiras retas; aqui abrem em leque, porque retas viram barras |
| **Benihime, Shikai** | O chapéu listrado do Urahara, com o cabelo claro e o rosto na sombra. Só ele porta a espada (escolha do usuário, 25/12/2026) | [M] 65; [A] 20 | `#E0183C` | Só o chapéu e a ponta do rosto; o verde das listras é nosso, entre o cinza-esverdeado do mangá e o cinza do anime |
| **Benihime, Bankai** | A princesa: cabelo preso em laçadas, olhos fechados, manto carmesim | [M] 664 e capa do 665; [A] 408 | `#B4124A` (`#6B3FA8`) | Cabelo violeta-escuro (preto sumia no fundo); nó vermelho nosso |
| **Ryūjin Jakka, Shikai** | A espada dentro do próprio fogo; guarda oval e cabo roxo | [M] 155 e 316; [A] animação `RyūjinJakka.gif` | `#FF7A1E` | Lâmina mais larga |
| **Ryūjin Jakka, Bankai** | O fogo acabou: a mesma espada, queimada, com brasa no fio, na frente do sol | [M] 506 e 507; [A] 372 | `#FFE7A8` (`#F2541B`) | O disco do sol é nosso: vem do que a Bankai diz ser, não de um desenho visto. A fumaça saiu, não lia |
| **Hyōrinmaru, Shikai** | Cristal de gelo com a estrela de quatro pontas da guarda no meio | Guarda: [M] 101, 131 e 316 | `#45B4FF` | O floco de seis braços é escolha do usuário; não foi visto na obra |
| **Hyōrinmaru, Bankai** | Dragão de gelo com juba de lascas e olho vermelho | [M] 170; [A] 60, 136 e `Hyōrinmaru.gif` | `#A6F2F0` (`#2C86D8`) | O olho vermelho é do anime. Só a cabeça, sem asas nem flores de gelo |
| **Nozarashi, Shikai** | O cutelo gigante: chapa larga e preta, dorso reto e grosso, fio claro na barriga, gola dourada, borla verde, cabo enfaixado **em linha com o dorso** | [M] 577 (lâmina, gola, borla) e 669 (cabo em linha, já na Bankai); [A] 386 | `#EFC21A` | Largura medida no 577: cerca de 0,40 do comprimento; aqui 0,58, para pesar como cutelo. No 577 o cabo volta por baixo da lâmina, o que em 38 px lia como foice. Amarelo da reiatsu em [A] 39 |
| **Nozarashi, Bankai** | O rosto de oni: pele vermelha, duas pontas na testa, marcas pretas, sorriso | [M] 669; [A] 410 | `#9A45E6` (`#E0304A`) | O violeta é da aura do anime |
| **Quincy, Vollständig** | Cruz de cinco pontas com o anel, entre as asas de luz | Cruz: [M] 242. Asas: [M] 490 e 555; [A] 396 | `#3D5BFF` (`#7FE9FF`) | Cruz e asas não aparecem juntas assim. Azul mais fundo que o da obra, para não virar Hyōrinmaru |

## O dragão de gelo aparece na Shikai?
**Sim, pelo que vi.** No capítulo 132, na liberação da Shikai, um corpo enorme de gelo dá voltas em torno do Hitsugaya; a cabeça não está clara nesse quadro. No anime, episódios 48 e 136, a cabeça com olhos vermelhos aparece inteira, ainda na Shikai. Na Bankai (170) o gelo passa a fazer parte dele: asas, cauda e a cabeça do dragão no braço. A escolha do usuário foi mantida e continua boa: na Bankai o dragão é o próprio usuário.

## Segundas opções
- **Benihime, Shikai:** o usuário escolheu o chapéu. O cabo com laço e borla fica guardado em `opcao_b_benihime_shikai.png` ([M] 65 e -99; [A] 20).
- **Senbonzakura, Bankai: leque (recomendado) ou lâminas entre as pétalas** (`opcao_b_senbonzakura_bankai.png`). A segunda parece uma estrela de arremesso.

## Bankai mais limpa
- `coroa_bankai.png` (112x118): **três** chamas novas nos vãos das atuais, na 2ª cor. Nunca passam por cima do painel e cabem na mesma caixa; no rascunho a camada maior sairia da tela.
- `anel_bankai.png` (52x52): anel fino com quatro cravos, na 2ª cor.
- As duas são cinzas e recebem a cor na hora, como `status_release.png`.

## Montagem
1. Painel. 2. Coroa (só Bankai e Vollständig). 3. `status_release` na cor principal. 4. `status_orb_release` na cor principal, em (42,32). 5. Anel em (42,32) na Bankai, ou o vidro na Shikai. 6. Emblema em (49,39), sem tingir, por cima de tudo.
- O miolo precisa ser escurecido para o emblema aparecer: 34% no centro, subindo até a cor cheia na borda (função `fundo()`). Melhor já gravar isso em uma textura cinza nova.
- **Cores:** hoje `CombatBarHud.releaseColor` devolve uma cor por forma, igual para todas as espadas. Precisa virar uma por espada e forma. No Quincy a cor também vem do tema da Bankai.
- **Tela pequena:** reduzir com filtro linear. As faixas da prancha usam redução suave; sem filtro o resultado será pior.
- **Movimento:** nenhum. Custo: até 3 imagens a mais por quadro.
- **Aceite:** captura das 11 formas, de dia e de noite; emblema inteiro dentro do círculo; nenhuma chama nova sobre as barras.

## Pontos fracos
- Em 40%, sobram silhueta e cor. A princesa da Benihime é a menos legível.
- Nozarashi é o par com menos parentesco de forma: cutelo e rosto. Testei pôr o cutelo atrás do rosto e ficou confuso.
- Variações do cutelo em `nozarashi/`: v1 repete a pose do 577 e ainda lembra foice ou canivete; v3 é legível, mas parece faca. v2 é a usada.

## Não encontrei
- Quadro com a flor de cerejeira inteira ligada à Senbonzakura. As cinco pétalas vêm da flor real. A flor da 6ª Divisão, na prancha das divisões, é outra (camélia, segundo o que sei; a imagem não traz o nome).
- Quadro do mangá com a cabeça do dragão nítida na Shikai.
- Um dragão desenhado como espírito da Ryūjin Jakka.
