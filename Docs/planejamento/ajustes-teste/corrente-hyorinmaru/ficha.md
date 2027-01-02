# Corrente Crescente da Hyōrinmaru (Shikai, `crescent_chain`): ficha (02/01/2027)

**Estado:** programada, testada e aprovada pelo Tarso em 02/01/2027.

**Em uma frase:** a mão livre pega a corrente que já pende do cabo, gira a lua por cima da cabeça e solta; ela dá a volta no alvo, o gelo nasce nas voltas, a corrente estica a cada puxão e depois volta para o cabo.

**A regra não mudou:** custa 20, recarga de 160. No tick 8 pega um inimigo, o mais perto, até 12 blocos, num cone de 23 graus para cada lado, sem parede no meio. Fere 10 e esfria por 50 ticks (20 em jogador ou em quem tem 100 de vida ou mais). Puxa em 12, 16, 20, 24, 28, 32, 36 e 40, se ele estiver a mais de 2 blocos. Acaba no 60. O gesto prende por 18.

## 1. De onde veio cada parte

No anime atual não achei a corrente: não aparece nos onze vídeos da Guerra vistos inteiros. Por isso a forma vem do mangá e do anime antigo, e só a cor, o material e a luz seguem a Guerra.

| Parte | Fonte que valeu | O que mostra |
|---|---|---|
| Pegar e girar | Ep. 104, 90,7 a 92,0 s | A mão livre segura a corrente diante do peito, passa por cima da cabeça e solta |
| Voo | Ep. 104, 92,0 a 92,8 s | A lua voa deitada, com o encaixe para trás. A corrente sai em laços e se estica |
| A volta no corpo | Ep. 104, 92,6 a 93,4 s; ep. 48, 276,7 a 277,9 s | A lua dá duas voltas, sempre de ponta para fora, com a corrente reta até a mão |
| O gelo | Mangá 132; ep. 132, 7,3 a 8,2 s | O gelo nasce nas voltas e fecha em bloco sobre o que elas prendem |
| O puxão | Ep. 132, 7,3 a 8,6 s; mangá 132; ep. 104, 95,8 s | Pernas muito abertas, corpo baixo, o braço livre vem para trás. Entre um puxão e outro ela faz barriga |
| A volta para a mão | Ep. 48, 283,2 a 284,4 s | Solta em laço aberto e cai |
| Aço | Ep. 48 e ep. 104 | Corrente e lua são de aço cinza com brilho branco |
| Cor, corte e luz do gelo | Guerra | O cristal da Shikai e da Bankai |

O número "104" vem do nome de uma imagem da wiki. O vídeo (KOGA, no mapa da obra) não diz o episódio.

**O gelo corre pela corrente?** Não achei isso. Nos quadros vistos ele nasce só onde ela prende, e é assim que está no jogo. Se um dia ele corresse do alvo até a mão, mudaria só a imagem: os elos do lado do alvo ficariam brancos do tick 10 ao 18. Nenhuma regra muda.

## 2. Linha do tempo (ticks)

| Tick | O que se vê | O corpo dele |
|---|---|---|
| 0 a 1,7 | A corrente do cabo vai para a mão livre | Traz a mão para diante do peito; a espada desce e recua |
| 1,7 a 5 | A lua cresce e gira por cima da cabeça. Um arco fino de aço | Peso atrás, braço no alto |
| 5 a 8 | Voo | Joga o corpo à frente |
| **8** | Pega. Faísca curta de aço | |
| 8 a 12,5 | Uma volta e três quartos; a lua para de frente para ele, pendurada na própria corrente | Abre as pernas e baixa |
| 9 a 15 | O gelo brota das voltas; geada no corpo e no chão | |
| **12, 16 … 40** | A corrente fica reta, uma luz corre da mão ao alvo, lascas saltam, ele cede | O braço e o tronco vêm para trás |
| entre eles | Barriga | |
| 28 | Em quem resiste ao frio, os cristais grandes caem. Ficam os menores | |
| 40 a 45 | Silêncio, com a corrente esticada | |
| **45** | O gelo estala e cai. A lua desenrola | Levanta o corpo |
| 45 a 56 | Ela volta em laços, rente ao chão | Estende a mão para receber |
| 56 a 60 | É de novo a corrente que pende do cabo | Descanso |

- **É a mesma corrente.** No começo e no fim ela tem os oito elos do cabo, no mesmo lugar. Os elos novos saem do cabo e crescem até 1,75 do tamanho. Enquanto ela está fora, não há outra pendurada.
- **Ela não mente.** Só fica reta quando o servidor avisa que puxou. Se um puxão não acontece, ela cai no chão. Se o alvo morre ou some, ela solta e volta na hora.
- **Errou:** vai até 12 blocos, cai e volta. Chega à mão no 20.
- **Parede:** bate, solta faísca, deixa uma estrela de gelo por cerca de um segundo e volta.
- **Alvo grande:** as voltas e o gelo seguem a largura e a altura dele.
- **Depois do 18** ele anda e luta. Só o braço livre continua estendido com a corrente. No golpe a mão larga, e ela passa a sair do cabo.
- **Mão livre ocupada:** ela sai direto do cabo.
- **Guardou a espada ou saiu da forma:** a corrente some com ela, e o gelo do alvo quebra.
- **Canhoto:** tudo espelhado.
- **Primeira pessoa:** a mão livre entra pela esquerda. A linha vai em diagonal até o alvo e não cruza a mira. Perto dos olhos os elos são menores.
- **Pelos olhos do alvo:** nada passa a menos de um bloco dos olhos.
- **Movimento reduzido:** sem o arco, menos lascas. **Partículas no mínimo:** menos cristais, sem névoa e sem faísca.

## 3. Onde está

| Parte | Arquivo |
|---|---|
| Caminho por tick, conta pura | `common/visual/CrescentPath` |
| Quem foi pego, desenho, gelo, som, mão | `client/kido/CrescentThrow` |
| Poses, tipo `crescent_chain` | `common/visual/FrostChoreography`; ligação em `ElementalActionVisuals` e `FrostHands` |
| Avisos do servidor | `BladeArtS2C.CHAIN` e `PULL`, na mensagem que já existia; `BladeArtService` |
| Elo simples para a corrente longa (`cr_loop`) | `kido/hyorinmaru_crescent.kdm`, por `shikai-hyorinmaru/gerador/malhas.py` |
| Casos de gravação | `tools/sessao/casos/hyorinmaru-corrente.txt` |
| Testes | `CrescentRegression` (2 novos) e `CrescentChainGameTests` (4 novos) |

**Servidor:** em `ElementalTechniqueService` a escolha do alvo virou uma função, chamada também no tick 4 só para a imagem saber para onde voar. Quem é pego continua decidido no 8. A fila de pontos brancos saiu.

**Espirais de lentidão:** o efeito da corrente é o mesmo, mas sem as partículas da poção. Só ela pede isso. Se o alvo já estava lento por outra técnica, as espirais dela ficam.

**Protocolo de rede: 2.67.** O servidor manda avisos que um cliente antigo recusaria. Cliente e servidor precisam da mesma versão.

## 4. Custo e testes

Testes, uma vez, depois da última edição: 1.031 do jogo (4 novos) e 329 de regressão (2 novos), sobre `c20cc61f`. Todos passaram.

Custo do quadro inteiro, uma rodada antiga (`6a4569dd`) e uma nova, na mesma máquina, com a placa de vídeo esperada, em 1260 por 792, um alvo, 210 quadros por cena:

| Cena | Antes, típico | Agora, típico | Antes, 95% dos quadros até | Agora, 95% dos quadros até |
|---|---|---|---|---|
| Dia | 3,8 ms | 5,4 ms | 4,4 ms | 15,7 ms |
| Noite | 3,9 ms | 9,4 ms | 4,4 ms | 14,5 ms |

O limite para 60 quadros por segundo é 16,7 ms. O golpe ficou mais caro porque antes quase não tinha desenho. O aumento vem mais nos trechos em que a luz do gelo está acesa: quando pega, quando quebra e, à noite, durante quase todo o golpe. Foi medido antes da junção com `c20cc61f`, que mexe no brilho e na luz.

## 5. O que ainda perde

- No mangá e no ep. 132 a corrente prende o **braço**. Aqui prende o tronco, porque cada criatura tem um corpo diferente.
- O corpo dele não tem cotovelo nem joelho: o puxão sai do tronco e do ombro.
- O alvo é puxado pouco pela regra, e de longe isso quase não se vê.
- De muito longe a corrente vira linha pontilhada.

## 6. Não testado

Dois jogadores de verdade, servidor dedicado, outra placa de vídeo, outros pacotes de shader, alvo voando e mais de uma corrente no mesmo alvo.
