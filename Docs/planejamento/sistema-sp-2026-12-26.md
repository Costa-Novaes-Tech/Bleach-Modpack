# Sistema de SP: proposta no papel (26/12/2026)

**Estado:** aprovado pelo usuário e programado em 26/12, a testar jogando. Pedido de 26/12: balancear quanto SP se gasta e se ganha, com um sistema parecido com o do Dragon Mine Z. Ajusta o [orçamento de 18/12](orcamento-sp-2026-12-18.md) sem desfazer as decisões dele (O-D1, O-D2, Z-D8) e anda junto com a [curva de poder](curva-de-poder-2026-12-26.md).

![Prancha](ajustes-teste/balanceamento/prancha-sp.jpg)

## 1. Como o Dragon Mine Z faz (lido no código, commit a49f3856)
- **Preço:** cada ponto custa `16 + 1,25 × total de pontos`, com desconto até 140 pontos. O preço olha o total, não o atributo. O jogador compra centenas de pontos pequenos.
- **Ganho:** 2 por golpe; abate paga 2 + 25% da vida do alvo; missão paga valor fixo que sobe a cada saga (36 mil na primeira, 5,5 milhões na última); 1 a cada 5 s parado, 1 a cada 20 blocos andados, 1 por bloco minerado e por item feito; o grupo recebe metade do que um membro ganha.
- **Treinos:** pagam por minuto `62 × preço do ponto^0,6`, ou seja, acompanham o avanço do jogador.

Corrige a pesquisa de 25/12, que não tinha achado o intervalo do ganho passivo nem a fórmula dos treinos.

## 2. O que está errado no nosso
1. **As 18 missões da Soul Society pagam zero SP** (era para somar 5.800).
2. Fora de ordem e isca, **lutar não paga nada**.
3. **Ordem paga de 25 a 40 para sempre.** No começo vale um terço de nível; no fim, um cinquenta avos.
4. **Poucas compras e grandes.** No primeiro arco inteiro são cerca de 21 níveis no total.

## 3. Gasto
- **Cada nível vira 10 pontos.** Nível 4 passa a ser 40. Save antigo: nível × 10, ninguém perde nada.
- **Preço do ponto = 5 + total de pontos ÷ 14 + pontos daquele atributo ÷ 2.** Quem distribui por igual gasta o mesmo que hoje (diferença de até 5%); quem insiste num só paga mais caro, mas pode.
- **Teto por atributo:** 60 pontos no primeiro arco, 80 na Soul Society; depois, o dobro do esperado para o arco (160 no arco 5, 340 no fim). Sobe ao concluir o arco. Quem já passou do teto no save antigo mantém os pontos e só espera para comprar mais.
- Preços de Shunpo, Shikai, Bankai e técnicas não mudam.

| Fase | Esperado por atributo | Próximo ponto | SP acumulado |
|---|---|---|---|
| Primeiro arco | 20 | 25 | 2.100 |
| Soul Society | 40 | 45 | 7.000 |
| Arco 5 (Bankai) | 80 | 85 | 25.200 |
| Fim | 170 | 175 | 107.100 |

## 4. Ganho
- **Missões:** continuam cobrindo 100% do caminho principal. A Soul Society passa a pagar 5.800 no total, em média 320 por missão, com mais para chefe e marco. A divisão por missão vem na ficha.
- **Inimigos:** `0,45 × raiz da vida`, no mínimo 1. Hollow comum 2, Menos 9, chefe da Soul Society 21, chefe final 103, além do prêmio da missão. Só paga inimigo que luta: animal, aliado, jogador, invocação e criatura de gerador não pagam. Depois de 40 abates no dia do jogo, paga metade. A isca mantém a regra dela, sem pagar duas vezes.
- **Ordens:** de 1 a 1,6 ponto por ordem no preço atual do jogador (25 a 40 no primeiro arco, como hoje; 175 a 280 no fim). Queda por repetição e limite diário continuam.
- **Em grupo:** recebe quem participou da luta.

## 5. O que não copiamos, e por quê
- **SP por andar, minerar, fabricar ou ficar parado:** o M05 pede que a progressão não seja farmada de forma trivial ou automática, e uma máquina de redstone daria poder.
- **SP por golpe:** criatura presa numa armadilha viraria fonte infinita. O abate cobre isso.
- **Números em milhões:** o que dá sensação de poder é o dano, que já cresce na curva.

## 6. Limites
- Contas no papel. Falta medir quanto tempo cada arco dura jogando, para confirmar que repetir conteúdo rende cerca de metade da história por hora.
- Os treinos com SP (como os do Dragon Mine Z) ficam para quando houver treinos de mestre além da esfera da Rukia e da Yoruichi.

## 7. Decisões do usuário
1. Nível vira 10 pontos, com o preço novo.
2. Teto por arco.
3. Inimigo paga SP e ordem acompanha o preço.
