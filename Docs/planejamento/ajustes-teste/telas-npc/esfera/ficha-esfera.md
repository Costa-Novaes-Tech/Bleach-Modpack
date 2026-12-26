# A esfera do canhão como item

Substitui a regulagem dentro da conversa (`../canhao/`). O resto daquela ficha vale: NPC é a **Kūkaku**, missão "Entrada pelos céus". Nada programado. **Todo número de força e tempo é exemplo; quem decide é o usuário.** Tamanhos e cores são do desenho.

## Sequência
1. **Conversa.** A Kūkaku segura a esfera e explica. O pergaminho só diz a missão. "Pegar a esfera" entrega o item e fecha a tela.
2. **Na mão.** Aviso "Segure para derramar Reiryoku", até o primeiro uso.
3. **Uso.** Segurar o botão de usar aumenta a força; soltar faz cair. A barreira cresce em volta do jogador.
4. **Pronta.** O anel fica cheio, com um "certo", e o HUD manda falar com a Kūkaku.
5. **Canhão.** "Entrar no canhão" dispara.

**Segurar e soltar é melhor que dois botões:** é o gesto da obra (derramar sem parar), usa um botão só, não briga com o ataque e pede atenção o tempo todo. O ponto fraco é cansar o dedo: oferecer "um clique liga, outro desliga" nas opções de conforto.

## A obra
| Fonte | Como | O que mostra |
|---|---|---|
| Mangá 80 | visto | Bola um pouco maior que a cabeça, azul-clara, garça vermelha. Ganju segura com uma mão em cima e outra embaixo |
| Mangá 81 | visto | Ganju e Ichigo com as mãos **dos lados**, entre a barriga e o peito. Barreira do Ganju: pouco maior que o corpo. A do Ichigo: um gancho branco que não fecha |
| Mangá 82, anime 24 | visto | Força demais: umas 6 vezes a altura do corpo, branca por dentro, borda ciano (azul no anime). Na medida: cerca de 1,5 vez |
| Mangá 84, anime 25 | visto | A barreira da Yoruichi encosta no chão; no anime, dois brilhos curvos na borda |
| Mangá 84-85, anime 25 | visto | Todos com a mão na esfera, a Kūkaku na porta com espiral, a barreira no escuro, a esfera se desfazendo |
| Ordem de entrar e disparar; cansaço (81 p. 4) | **lido** (Wiki) | Ela abre a porta e manda entrar; usar a esfera cansa |

**Diferenças nossas:** forte demais para em 7 blocos, não 12; rachaduras e faíscas são nossas; a bola é facetada; o círculo branco em primeira pessoa é invenção, porque de dentro não se vê a borda.

## Item
- `reishukaku`, "Esfera de Reishi" (nome proposto), pilha de 1. Ícone 16x16, como o Denreishinki e a isca.
- Modelo: 6 caixas dentro de 6x6x6 pixels (0,35 bloco) e a garça em 2 planos, com o dobro de definição. GeckoLib, no caminho da `HollowLureItem`.
- Guardada: mão direita, 0,8 do tamanho. Usando: as duas mãos, braços 52° para a frente e 9° para dentro, bola entre elas. Primeira pessoa: os dois braços, bola no centro, acima da barra.
- Cores: `#D6E7FB` `#BCD6F2` `#9DBEE2` vidro, `#2B4668` contorno, `#B02A40` garça.

## Barreira
| Estado | Diâmetro | De fora | Em primeira pessoa |
|---|---|---|---|
| Fraca | 1,5 a 2,3 blocos | Gancho e cauda brancos, 95% | Os mesmos fiapos a 74%, centro livre |
| Na medida | 2,4 a 3,0 | Película `#AFCDF5` 20 a 36%, contorno branco, dois brilhos | 10% no centro, 34% nas bordas, círculo a 31° do centro |
| Forte demais | 3,8 a 7,0 | Miolo branco 74%, borda `#5FE0F7`, anel no chão | 26% no centro, até 80% nas bordas |

- Centro entre 1,05 e 1,3 bloco do chão. Na medida, ela encosta no chão. Entre um estado e outro, salto de tamanho em 4 ticks.
- O centro da visão fica sempre legível: nada acima de 30% a menos de 14° da mira. Bloco e chão cortam a barreira.
- Não bloqueia, não empurra e não protege.
- À noite: brilho próprio, com opacidade 30% menor (a imagem 9 está sem essa redução).

## Indicador na mira
Mesmo lugar do anel da isca. Anel verde fixo, raio 12 a 15 pontos; círculo branco é a força (quebrado, inteiro ou serrilhado); anel externo, raio 20, enche com a estabilidade. Embaixo, "Segure", "Solte" ou "Na medida", com o mouse. Usar a tecla que o jogador configurou. Só aparece durante o uso.

## Som (sugestão, do próprio Minecraft)
Começo `beacon.activate` baixo; contínuo `beacon.ambient`, mais agudo com a força; forte demais, estalos de vidro a cada 10 ticks ou mais; pronta `amethyst_block.resonate`. Soltar: `beacon.deactivate`.

## Conforto e custo
- O branco de "forte demais" entra em 6 ticks e não pisca. Clarões reduzidos: bordas até 35%. Desligados: só o contorno ciano.
- Movimento reduzido: fiapos parados, sem tremor, tamanho muda em 1 tick.
- Partículas: só faíscas em "forte demais", até 6 por segundo. Nenhuma nos outros estados.
- Por jogador: malha 24x12 em duas passadas (576 quadriláteros), 1 contorno, a bola; até 4 chamadas de desenho e 3 texturas de 256x128. Sem shader. Só o contorno além de 32 blocos; nada além de 64.

## Se algo sai do caminho (proposta)
| Caso | O que acontece |
|---|---|
| Solta, troca de item ou abre tela | A força cai até apagar; a estabilidade zera ao sair da faixa |
| Joga fora ou guarda em baú | Não deixa: volta para a mão |
| Morre ou perde | Não cai no chão. A Kūkaku oferece "Pegar outra esfera" |
| Inventário cheio | Resposta apagada: "Libere um espaço no inventário" |
| Afasta-se | A barreira apaga. Hoje isso falha a tentativa (raio de 3 a 6 blocos) |
| Sai do jogo | Fica com o item; força e estabilidade voltam a zero |
| Missão acaba ou é abandonada | O item some |

**Multijogador:** cada um tem a sua. Os outros veem braços, bola e barreira, sem o indicador. O servidor já sabe quem está usando o item: não precisa de pacote de aumentar e diminuir. Falta avisar a força a quem está perto, no máximo a cada 4 ticks.

## Canhão: o mais fiel e o mais simples
- **Fiel:** entrar pela porta com a esfera e refazer a barreira lá dentro. Precisa do canhão construído; não encontrei nenhum no mod.
- **Simples, recomendado agora:** falar com a Kūkaku com a esfera; a barreira fecha sozinha, a tela clareia em 10 ticks e o transporte atual acontece. A porta entra depois, sem refazer nada.

## Para programar
- Saem `adjustSphere`, `SPHERE_UP`, `SPHERE_DOWN` e os dois botões. `tickSphere` passa a ler se o jogador está usando a esfera.
- A configuração só tem passo e queda. Falta "quanto sobe por tick". Exemplo que usei: faixa 50 a 70, sobe 25% por segundo, cai 15%, segurar 4 s: uns 2 s para chegar e toques curtos depois.
- O clique na Kūkaku ou num baú vem antes do item. O Minecraft já deixa o jogador lento enquanto usa: combina.
- Aceite: comparar com as imagens 3 a 7 na mesma posição; jogador visível a 24 blocos; ler um cartaz a 5 blocos por dentro de cada estado.

## Falas (propostas nossas)
- Entrega: "Esta é a esfera do canhão. Segure com as duas mãos e ponha o seu Reiryoku nela. Largou, ela apaga. Exagerou, voa tudo pelos ares."
- Perdeu: "Perdeu a minha esfera?! Tome outra. Esta é a última vez que eu sou boazinha."
- Pronta: "Até que enfim! Entre no canhão com a esfera, antes que eu perca a paciência."

> **Decidido em 26/12/2026:** faixa 50 a 70, sobe 25%/s, cai 15%/s, **10 s** seguidos; perto da Kūkaku; sem gasto de Reiryoku; exagero longo estoura sem dano.

## Decisões do usuário
1. Faixa, velocidade de subida e queda, tempo de segurar.
2. Treinar só perto da Kūkaku (como hoje) ou em qualquer lugar?
3. Usar gasta Reiryoku? Na obra cansa. Desenhei sem gasto.
4. Exagerar por muito tempo estoura a barreira, sem dano, como no mangá 82? Hoje só zera a contagem.

## Pontos fracos
- Imagens montadas fora do jogo, com as medidas acima; não são capturas.
- A Kūkaku segue como Steve, sem textura própria.
- De dentro, o círculo branco passa por trás do painel de vida.
