# Regulagem da esfera do canhão

Complementa `../ficha.md`; mesma tela, mesmas medidas. Nada programado, repositório sem mudança.

## Quem opera e como funciona hoje (lido no código)
- É a **Kūkaku Shiba**, em "Entrada pelos céus" (`MAIN-SS-02`, contexto `ss_canhao`). O Urahara não participa: a seção 7 da ficha anterior estava errada.
- Começa em 0%. Cada resposta muda um passo. A força **cai 1% sozinha** a cada intervalo e nunca sobe sozinha.
- Dentro da faixa, a estabilidade conta; saiu, volta a zero. Completou, passa a "Usar o canhão". Passar do ponto só zera a contagem, sem dano.
- Afastar-se ou perder a Kūkaku falha a tentativa. Fechar a tela não para o treino.
- **Não existem valores definitivos.** Os únicos números do projeto são os da captura automática (`AcidwireQaBootstrap`): faixa 25 a 45, passo 10, segurar 1,5 s, queda a cada 2 s. Usei esses. A missão segue "em preparação" até alguém configurar o local.

## A obra
| Fonte | Como | O que mostra |
|---|---|---|
| Mangá 80 | visto | Esfera de vidro azul-clara, do tamanho de uma bola, com uma **garça vermelha em círculo**. Ganju mostra a barreira redonda, transparente, de borda fina |
| Mangá 81, anime 24 | visto | Ichigo sem controle: fiapos brancos que não fecham |
| Mangá 82 | visto | Força demais: bola enorme, branca com borda ciano, maior que a sala. Depois, menor, calma e fechada |
| Mangá 82, a bronca | visto | Buraco no chão, fumaça e a Kūkaku pisando no Ichigo |
| Mangá 84, anime 25 | visto | Porta do canhão com espiral; o grupo dentro da bola azul; o disparo |
| Mangá 80 p. 12, 82 p. 15-16 | **lido** (Wiki) | Se a pessoa se distrai, a barreira explode |

**Toque único:** a própria esfera com a garça é o medidor, e a barreira muda como na obra.
**Diferença:** na obra a barreira do cap. 81 falha por falta de controle, não por pouca energia; usei essa forma para "fraca". A nossa garça é desenho próprio, mais simples. O anel verde da faixa é invenção de jogo.

## Desenho
- Quadro escuro 300x152 no pergaminho. Esfera (raio 20) e barreira com centro em 84, 76.
- **Anel verde fixo, raios 40 a 51.** A barreira é que cresce: abaixo da faixa, raio 26 a 40; dentro, 40 a 51; acima, 58 a 70. Assim serve para quaisquer valores do servidor.
- Fraca: arcos brancos abertos. Forte demais: clarão branco e ciano com rachaduras e faíscas paradas. Na faixa: círculo fechado e calmo.
- À direita: seta para cima, seta para baixo ou certo, a porcentagem e "certo: 25 a 45%".
- Embaixo: "Fraca: aumente", "Forte demais: diminua" ou "Na medida: segure", a régua de 0 a 100 e a barra de estabilidade.
- A resposta certa fica vermelha. Na faixa, nenhuma.
- Cores: `#081229` fundo, `#D6E7FB` esfera, `#A3283A` garça, `#6EE4FA` e `#E2FBFF` excesso, `#5BE08A` certo, `#FF6B5E` errado. Seta e texto repetem o que a cor diz.

## Comportamento
- 1 aumenta, 2 diminui; também seta para a direita e para a esquerda. Enter usa a resposta vermelha. Esc fecha.
- Passar o mouse usa o realce normal, para não confundir com a recomendação.
- A fala só troca quando o estado muda (fraca, forte, na faixa), nunca a cada clique, e aparece inteira.
- O servidor manda a estabilidade a cada 5 ticks: o cliente completa o movimento entre um e outro.
- Barreira muda de tamanho em 4 ticks. Sem piscar, sem tremer. Movimento reduzido: troca direta.
- Mandar um ajuste por vez; segurar a tecla repete no máximo a cada 4 ticks.
- Custo: fundo e esfera em textura; barreira em 3 imagens prontas, escaladas. Nada de geometria nova.

## Falas (propostas nossas)
| Quando | Texto |
|---|---|
| Antes | Ponha o seu Reiryoku na esfera e segure firme. Ela enfraquece sozinha. Se perder a forma lá em cima, você vira fogos de artifício. |
| Fraca | Só isso? Mais força! Com uma casquinha dessas você nem sai do chão. |
| Forte demais | Chega, chega! Quer derrubar a minha casa? Solte um pouco! |
| Na faixa | Isso. Segure assim e não olhe para o lado. |
| Pronta | Até que enfim! Entre no canhão antes que eu perca a paciência. |
| Tentativa perdida | Aonde pensa que vai? Volte aqui e comece de novo. |

Rótulos: Começar o treino · Treino da esfera · Força da esfera · Estabilidade · Começa ao entrar na faixa. · Pronta para disparar · Esfera estável.

## Pontos fracos e perguntas
1. **A Kūkaku não tem textura no mod: aparece como Steve.** O fundo é montagem com o que o jogo desenha hoje; gravar mostraria o mesmo. Pede desenho próprio (Jidanbō, Ganju, Hanatarō, Ururu, Kon, Tessai e Jinta estão igual).
2. Com os números de teste, bastam três cliques e 1,5 s: a tela mal aparece. Os valores finais são decisão de jogo.
3. O pergaminho usa 402 das 408 unidades de altura. Textos maiores, como em inglês, precisam ser conferidos.
