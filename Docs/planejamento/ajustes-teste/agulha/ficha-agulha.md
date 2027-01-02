# Ficha: a agulha e o fio no Mundo Interior da Benihime (ajuste A5)

Desenho pronto para aprovação. Nada foi programado no mod. O cenário aprovado (cortinas, costura, mão na borda do pano) fica como está.

- Prancha: `prancha-agulha.jpg`
- Vídeo, hoje e proposta lado a lado: `previa-agulha.mp4` (11,6 s, 1 MB)
- Conta exata das curvas: `referencia-Fio.java`. Verificação usada: `referencia-Prova.java`

**A ideia em uma frase:** um fio só fecha este mundo. Uma ponta está presa no alto do céu, a outra tem um nó e está na mão dela, depois de passar por dentro do olho da agulha. Ela abre a mão e o céu puxa.

## 1. O que está errado hoje

| Momento | Tick | O que se mexe | Por que parece sem causa |
|---|---|---|---|
| Repouso | sempre | nada | O fio começa no meio do vazio do olho (altura 17,3) e sai para a direita, por dentro da parede de aço. |
| Chegada | 98 a 112 | o fio cresce do olho até a mão | Cresce no ar, sem ninguém puxar, e atravessa o pano da frente. |
| Nome | 0 a 40 | a agulha sobe | Ela só abre a mão em 14,5. A agulha sai antes de qualquer puxão. |
| Nome | 8 em diante | os pontos se soltam | Também antes de a mão abrir. |
| Nome | 14 a 30 | o fio da mão encolhe | Encurta sozinho, em vez de correr pelo olho. |
| Nome | 44 a 70 | duas pontas crescem do chão | Fio não fica em pé. |
| Nome | 50 a 74 | o fio se desprende e pende do lado | Nada mais segura a agulha: ela termina flutuando. |

Conferido no código e nos vídeos do repositório. No renderizador de estudo, o fio está dentro do aço em todos os quadros do repouso, da chegada e do fim, e em 90 de 161 quadros do nome.

## 2. Referências

**Vistas (abri a imagem):**
- Mangá, cap. 664: a boneca aparece. Sem fio nem agulha à vista.
- Mangá, cap. 665, capa, ataque e rosto do Urahara: pontos pretos com risquinhos; fios finos, retos e esticados saindo do rosto.
- Mangá, cap. 666: a boneca se inclina; pontos no rosto.
- Anime, ep. 408: fios quase brancos. A mão puxa e o fio fica reto; ela solta e ele faz curva; na mão do Urahara, o fio embolado é puxado e os pontos apertam.
- Costura real, fotos (wikiHow, *Thread a Needle and Tie a Knot*, passos 2 a 13): o fio atravessa o olho, sai para o lado de quem puxa, e a ponta curta fica solta.
- Costura real, gravuras (Thérèse de Dillmont, *Encyclopedia of Needlework*, figs. 1 a 4, 10 e 18; Project Gutenberg 20776): o fio dá a volta no olho, a folga forma laço, o fio puxado franze o pano.

**Lidas:** o texto de Dillmont sobre a ordem do ponto (furar, atravessar, puxar, apertar o laço aos poucos) e os documentos do projeto.

**Não encontrei:** nenhuma agulha na Bankai. Ela costura com os dedos. A agulha e o Mundo Interior são criação nossa. Vi os quadros guardados na Bleach Wiki, não os capítulos inteiros.

**Diferenças que ficam em relação à obra:** cor (preto no mangá, quase branco no anime, carmesim aqui, já aprovado), espessura (um risco na obra, 0,10 bloco aqui) e a própria agulha.

## 3. Traços essenciais

1. O fio passa **dentro** do olho: entra por um lado, sai pelo outro.
2. O fio puxado fica reto. O fio sem puxão faz curva ou chicoteia.
3. A agulha nunca se mexe antes do fio.
4. Os pontos saem um a um, começando perto da agulha.
5. No fim, a agulha pende do nó, com o fio subindo até o céu.

Detalhe, pode mudar: tremida do nó, giro lento da agulha, furinho no pano.

## 4. Medidas

Espaço da sala: x leste, y a partir dos pés, z sul. Espaço da agulha: y a partir da ponta, z local atravessa o olho.

| Item | Valor |
|---|---|
| Agulha | 19 blocos, 1,3 enterrada, em z = -13. A malha não muda. |
| Olho | de 15,40 a 18,75; 0,54 na parte mais larga; aço de 0,40 de fundura |
| Fio | raio 0,05 (engrossa com a distância, como hoje) |
| Altura do fio no olho | 16,05 em repouso, 18,45 pendurada |
| Distância da dobra ao meio da agulha | 0,36 |
| Nó | hélice de 2 voltas, 12 pontos, raio 0,095, traço 0,075; metade do tamanho na mão |
| Alto do fio | (0; 85,3; -24) |
| Agulha pendurada | ponta em y = 4,7, z = -24 |
| Cores | as do traço atual: `#26040E`, `#8E0A2A`, `#E3143F`, `#FFD0D8` |

## 5. Tempos

`suave(x)` é o `smooth` que já existe em `SewnScene`.

### Chegada (124 ticks)

| Tick | O que acontece | Quem causa |
|---|---|---|
| 0 a 28 | O nó está encostado no olho. Fio da costura frouxo. | ninguém puxa |
| 28 a 36 | O nó desce por trás da cortina até a mão dela. | ela, escondida |
| 36 a 98 | Ela anda com o fio na mão. O fio passa por cima do varão e pela fresta. | o passo dela |
| 98 a 124 | O pano sobe. A barra solta o fio e ele estica direto até a mão. | o pano |

### Repouso
Agulha parada. O fio vai da mão ao fundo do olho e de lá ao primeiro furo da costura. Os puxões que ela já dá (a cada 64 ticks) mexem só a mão e o fio.

### Nome (80 ticks)

| Tick | O que acontece | Quem causa |
|---|---|---|
| 0 a 14,5 | Nada. | ela segura |
| 14,5 a 20 | A mão abre. O fio corre pelo olho, a ponta chicoteia, a costura estica. | o céu puxa |
| 20 | O nó bate no olho. A agulha treme 1,1 grau e para em poucos ticks. | o nó |
| 20 a 45,5 | Os 38 pontos saem um a um. | o fio |
| 20 a 34 | A agulha tomba de -3 para -14 graus, girando onde o pano a segura. | o fio, puxando para o norte |
| 28 a 78 | O céu abre, de baixo para cima (relógio atual, sem mudança). | os pontos saíram |
| 33,5 a 37,5 | O fio corre do fundo para o alto do olho. | o puxão passou a vir de cima |
| 34 a 60 | A agulha sobe, primeiro no eixo do corpo e depois para trás. | o fio |
| 40,5 | A ponta sai do pano. Fica um furinho. | o fio |
| 40,5 a 80 | Balança e perde força. Gira até 30 graus, o que escurece um lado do aço contra a seda clara. | o próprio peso |
| 80 em diante | Pende como um prumo, com balanço de 0,55 grau. | o peso |

## 6. Curvas

Tudo é função do tick e da posição da agulha. Nada guarda estado entre quadros, então quem entra no meio vê a cena certa.

**Relógios em `SewnScene`:**
- `lift(t) = suave((t - 34) / 26)`
- `loose(i, n, t) = suave((t - 20 - 23 * i / n) / 2,5)`

**Matriz da agulha:**
- Até 34: `T(-0,192; 0; -13,067) · Rz(inclinação) · Rx(tombo) · T(0; -1,3; 0)`. A inclinação vai de 8,5 a 3 graus e o tombo de -3 a -14, com `suave((t - 20) / 14)`.
- Depois: quem é posicionado é o **olho**, não a ponta. x e y usam `lift`; z usa `lift²`. O resto gira em volta do olho.
- Balanço, com `s = t - 40,5`: tombo `-14 · e^(-s/11) · cos(2π s/26)`; lado `-6,5 · e^(-s/13) · sin(2π s/28)`. Os dois somem entre 62 e 80.

**Fio da costura, 24 pontos:**
1. Meio do olho, na altura do assento.
2. Quatro pontos de curva: z local -0,22, controle em -0,36, saída 0,45 bloco adiante.
3. Dezenove pontos de curva quadrática até o ponto puxado. Controle = meio do caminho + (-1,5; -3,0; -0,6) × folga.

Folga: 1 sem ela, 0,3 com ela segurando, 0 a partir de t = 20. O ponto puxado começa no furo direito do primeiro ponto (2,62; 0), segue o ponto que está saindo entre 21,5 e 44,5 e vai ao alto do céu entre 43 e 51.

**Fio dela, 24 pontos:** igual, saindo pelo lado sul (+0,22 e +0,36) até os dedos (`SpiritHands.left`). A barriga é a de uma corda 0,3% mais longa que o caminho. Com o pano presente, o caminho ganha dois pontos: por cima do varão e dentro da fresta.

**Ponta solta:** percorre o mesmo caminho. Sobra `1 - ((t - 14,5) / 5,5)^1,7`. O chicote soma até 0,55 bloco de lado e 0,5 para baixo na ponta. Distribua os pontos com expoente 1,6, mais juntos perto do olho; com espaçamento igual aparece uma quina ali.

## 7. Regras que não podem ser quebradas

1. O fio nunca entra no aço. Ele cruza a agulha só pelo buraco.
2. O fio nunca atravessa o pano da chegada.
3. Nenhum trecho começa ou termina no ar. As pontas são: mão, nó, furo da costura ou alto do céu.
4. O fio da mão e o da costura começam no mesmo ponto, no meio do olho.
5. A agulha não se mexe antes de t = 20.
6. Nenhum ponto sai antes de t = 20, e todos os do céu saem antes de a fresta passar por eles.
7. A posição da mão vem dos dedos da boneca, nunca de um número fixo.

## 8. Movimento reduzido

- Duas imagens paradas, com a troca que já existe: a fechada some de 0 a 24, a pendurada aparece de 40 a 56.
- Fechada: agulha presa, fio na mão, sem balanço. Pendurada: agulha no prumo, fio reto até o alto.
- Chegada: o fio aparece por transparência junto com ela, já no lugar.
- Sem corrida, chicote, tremida, giro nem balanço.
- Não fiz imagem própria deste modo. As duas poses são as da prancha (t = 14 e t = 80).

## 9. Como aparece

| Situação | O que se vê |
|---|---|
| Dia e noite | Igual: a sala tem luz própria. |
| Primeira pessoa, na chegada do jogador | O olho da agulha aparece por cima do pano; o fio cruza a tela da mão ao olho. |
| De perto | A dobra e o nó se leem; o fio não toca o aço. |
| 24 blocos | O traço já engrossa com a distância. O nó vira um ponto. |
| Clarões e partículas | Nenhum clarão novo, nenhuma partícula. |

## 10. Custo

Contagem no renderizador de estudo (faces dos traços por quadro, as duas passadas):

| Momento | Hoje | Proposta |
|---|---|---|
| Repouso | 972 | 1040 |
| Nome, t = 32 | 281 | 382 |
| Fim | 413 | 314 |

Teto: 1100 faces. Sem malha, textura, buffer ou chamada de desenho nova. As curvas somam cerca de 60 pontos por quadro; calcule uma vez e use nas duas passadas. **O tempo no jogo não foi medido.**

## 11. Arquivos

| Arquivo | Mudança |
|---|---|
| `client/world/sewn/SewnWorldClient.java` | `pose`: matriz nova. `threads`: dois trechos, nó e furinho; saem as duas pontas em pé e o fio pendurado do lado. |
| `common/world/sewn/SewnScene.java` | `lift` e `loose` |
| `client/world/sewn/SewnRoom.java` | `stitches`: o ponto recolhe das duas pontas para o meio (uma linha) |
| novo, sugerido: `client/world/sewn/SewnThread.java` | as contas de `referencia-Fio.java`, sem depender do Minecraft, para dar para testar |

O servidor, o tempo das cenas e as regras de jogo não mudam.

## 12. Testes sugeridos

Todos rodam sem abrir o jogo, em passos de meio tick:
1. Fio com raio 0,05 fora do aço em repouso, chegada, nome e fim.
2. Fio fora do pano em toda a chegada. Tolerância de 0,35 bloco junto do punho, que segura a borda.
3. Matriz da agulha idêntica de t = 0 a t = 20.
4. Os dois trechos começam no mesmo ponto; a ponta do fio está a menos de 0,05 da mão enquanto ela segura.
5. O olho anda no máximo 0,35 bloco por meio tick.
6. As regras atuais de `SewnWorldRegression` (pontos antes da porta, salto do `lift`) continuam.
7. Nenhum traço passa de 24 pontos.

Resultado do desenho: 0 quadro com fio no aço e 0 com fio no pano, em 932 quadros. Maior passo do olho: 0,314. As contas do item 6 passaram com os relógios novos, copiadas para o estudo. Gradle, GameTests e o `SewnWorldRegression` real não foram rodados.

## 13. Aceite, em imagem

1. Close do olho em repouso, frente e lado: o fio some atrás da borda de baixo e reaparece do outro lado.
2. Quadro em t = 14 igual ao de t = 0, fora a boneca.
3. Quadro em t = 18: ponta solta com nó entre a mão e o olho, agulha parada.
4. Quadro em t = 30: agulha tombada para o norte, ainda no pano.
5. Quadro em t = 80: agulha a prumo, fio até o alto, nada em pé no chão.
6. Chegada em t = 99 e t = 110: nenhum fio na frente do pano.

## 14. Para o usuário decidir

1. O fio continua visível até o alto do céu depois do nome. É ele que segura a agulha. Recomendo.
2. Os pontos passam a sair a partir de t = 20, em vez de 8. A cena continua com 80 ticks. Recomendo.
