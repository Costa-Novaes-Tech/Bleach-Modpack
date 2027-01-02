# Balanceamento: proposta no papel (26/12/2026)

**Estado:** o usuário pediu mais crescimento de poder; ver a [curva de poder](curva-de-poder-2026-12-26.md), que troca o crescimento e os chefes da Soul Society em diante. **Aprovado pelo usuário e programado em 26/12, a testar jogando.** O que saiu diferente da tabela está no fim da curva de poder. Etapa 5 da ordem aprovada (A10). Base: [pesquisa](pesquisa-balanceamento-2026-12-25.md) e simulação de lutas descrita no fim. Do Dragon Mine Z vem a lógica (a forma vale mais que a anterior, técnica cara é técnica forte, inimigo mede o jogador), não os números.

![Prancha](ajustes-teste/balanceamento/prancha-balanceamento.jpg)

## 1. O que está errado hoje
1. **Liberar a Zanpakutō quase não compensa.** No nível 4, a Benihime selada rende 7,2 de dano por segundo e a Shikai dela, 6,4. O motivo é a energia: usando as técnicas sem parar, a Shikai acaba em 14 a 32 s e a Bankai (nível 8) em 18 a 40 s, porque liberado nada recupera.
2. **Técnica pode valer menos que um golpe.** Os cortes selados da Ryūjin e da Hyōrinmaru dão 3 e gastam 8 de Reiatsu; o golpe comum dá 6 e é de graça.
3. **Técnicas de mesmo custo com danos muito diferentes.** Na Bankai, por 35 de Reiatsu, a Zona glacial chega a 88 e o Rugido dá 4.
4. **Kidō não faz nada.** O atributo é vendido e nenhum código o usa.
5. **Hollow comum bate mais que chefe.** O Brute dá 12; o chicote do Renji, 8; o cero do Menos, 9.

**Correção da pesquisa:** ela dizia que a vida dos chefes estava baixa. Não está. A Zanpakutō só é escolhida no fim do primeiro arco, então esses chefes são enfrentados com a espada comum, e as lutas estimadas vão de 23 s (abertura) a 81 s (Menos). A vida deles fica como está.

## 2. Uma regra só para o dano das técnicas
**Dano = (4 + metade do Reiatsu gasto + 0,6 × segundos de recarga) × tipo × forma**

- **Tipo:** um alvo ×1; área ×0,75; controle ×0,5.
- **Forma:** selada ×0,75; Shikai ×1,1; Bankai ×1,25.
- Custo e recarga continuam os de hoje. O bônus de forma sobre todo golpe (+20% e +50%) também.
- Dano máximo num alvo, somando todas as batidas. Fogo, terreno e congelamento ficam fora da conta.


### Selada
| Espada | Técnica | Tipo | Reiatsu | Recarga | Hoje | Proposta |
|---|---|---|---|---|---|---|
| Ryūjin | Corte | um alvo | 8 | 3 s | 3 | **7** |
| Ryūjin | Varredura | área | 8 | 4 s | 3 | **6** |
| Hyōrinmaru | Corte | um alvo | 8 | 5 s | 3 | **8** |
| Hyōrinmaru | Varredura | área | 8 | 8 s | 3 | **7** |
| Benihime | Saque | um alvo | 8 | 3 s | 8 | **7** |
| Benihime | Byakurai (Kidō) | um alvo | 12 | 5 s | 10 | **10** |
| Benihime | Hadō 91 (Kidō) | área | 30 | 14 s | 16 | **15** |
| Nozarashi | Corte brutal | um alvo | 10 | 3 s | 6 | **8** |
| Nozarashi | Kendō | um alvo | 20 | 15 s | 18 | **17** |

### Shikai
| Espada | Técnica | Tipo | Reiatsu | Recarga | Hoje | Proposta |
|---|---|---|---|---|---|---|
| Ryūjin | Barragem | um alvo | 15 | 4 s | 6 | **15** |
| Ryūjin | Leque | área | 25 | 5 s | 8 | **16** |
| Ryūjin | Tornado | um alvo | 40 | 15 s | 40 | **36** |
| Ryūjin | Jōkaku | área | 35 | 15 s | 20 | **25** |
| Hyōrinmaru | Dragão de gelo | um alvo | 15 | 5 s | 8 | **16** |
| Hyōrinmaru | Sennen | controle | 30 | 14 s | 12 | **15** |
| Hyōrinmaru | Zona glacial | área | 30 | 15 s | 14 | **23** |
| Senbonzakura | Corte | um alvo | 10 | 3 s | 7 | **12** |
| Senbonzakura | Torrente | um alvo | 15 | 5 s | 12 | **16** |
| Senbonzakura | Convergência | controle | 20 | 7 s | 9 | **10** |
| Benihime | Nake | um alvo | 12 | 3 s | 8 | **13** |
| Benihime | Hiasobi | um alvo | 25 | 10 s | 14 | **25** |
| Nozarashi | Corte | um alvo | 20 | 6 s | 10 | **19** |
| Nozarashi | Salto | área | 25 | 8 s | 9 | **18** |
| Nozarashi | Beber | um alvo | 40 | 20 s | 22 | **40** |

### Bankai
| Espada | Técnica | Tipo | Reiatsu | Recarga | Hoje | Proposta |
|---|---|---|---|---|---|---|
| Ryūjin | Investida | um alvo | 20 | 5 s | 4 | **21** |
| Ryūjin | Higashi | um alvo | 25 | 8 s | 16 | **27** |
| Ryūjin | Corte de vapor | um alvo | 45 | 60 s | 48 | **78** |
| Hyōrinmaru | Ryūsenka | um alvo | 25 | 8 s | 14 | **27** |
| Hyōrinmaru | Hidra | um alvo | 30 | 12 s | 18 | **33** |
| Hyōrinmaru | Erupção | área | 35 | 16 s | 24 | **29** |
| Hyōrinmaru | Zona glacial | área | 35 | 15 s | 88 | **29** |
| Senbonzakura | Cinco cortes | um alvo | 25 | 8 s | 25 | **27** |
| Senbonzakura | Senkei + Ikka | um alvo | 25 | 12 s | 18 | **30** |
| Senbonzakura | Hakuteiken | um alvo | 40 | 15 s | 20 | **41** |
| Benihime | Dissecação | um alvo | 25 | 7 s | 12 | **26** |
| Benihime | Costura final | um alvo | 50 | 28 s | 40 | **57** |
| Nozarashi | Investida | um alvo | 25 | 5 s | 10 | **24** |
| Nozarashi | Fúria | um alvo | 30 | 8 s | 28 | **30** |
| Nozarashi | Rugido | controle | 35 | 15 s | 4 | **19** |
| Nozarashi | Fende-mundos | um alvo | 60 | 60 s | 45 | **88** |

Técnicas de defesa, cura, reforço e movimento não entram. Corrente de gelo, exército Minami e jardim de pétalas não foram medidos: recebem a mesma regra quando o bloco for programado. A Senbonzakura selada ganha técnicas de espada na etapa 6, já por esta regra.

**Diminuem:** Zona glacial da Bankai (88 → 29), Tornado (40 → 36), Saque da Benihime (8 → 7), Hadō 91 (16 → 15) e Kendō (18 → 17).

## 3. Energia com a Zanpakutō liberada
| | Hoje | Proposta |
|---|---|---|
| Gasto da Shikai por segundo | 1,6 | **0,8** |
| Gasto da Bankai por segundo | 3,2 | **2,0** |
| Reiatsu de volta por golpe comum acertado | 0 | **3** |
| Shikai parada, 100 de Reiatsu | 59 s | 119 s |
| Bankai parada, 100 de Reiatsu | 30 s | 48 s |

- Quem acerta golpes sustenta a forma; quem foge ou fica parado perde. A devolução é **uma por golpe**, não por alvo, só do golpe comum e só contra inimigo de verdade, para não virar energia infinita com animais ou várias criaturas.
- A selada continua recuperando 5 por segundo.

## 4. Resultado estimado (nível 4 em tudo, dano por segundo)
| Forma | Hoje | Proposta |
|---|---|---|
| Selada | 3,9 a 7,2 | **5,6 a 6,9** |
| Shikai | 6,4 a 6,6 | **8,0 a 8,6** |
| Bankai | 6,9 a 7,7 | **10,1 a 10,3** |

## 5. Kidō passa a valer
- O atributo Kidō aumenta os feitiços: hoje, Byakurai, as seis barras de luz e o Hadō 91 da Benihime selada; depois, o catálogo de Kidō da Soul Society. +10% por nível, como Zanjutsu.
- Quem só treinou Zanjutsu não fica sem nada: o feitiço usa o **maior** entre Kidō e metade do Zanjutsu. O dano de feitiço de quem tem só Zanjutsu cai (nível 4: de +40% para +20%).
- As técnicas próprias da Zanpakutō (fogo, gelo, pétalas, sangue) seguem no Zanjutsu.

## 6. Inimigos
**Primeiro arco:** vida dos chefes igual. Muda só o dano, para o chefe assustar mais que o Hollow comum.

| Inimigo | Golpe | Hoje | Proposta |
|---|---|---|---|
| Hollow Brute | comum | 12 | **7** |
| Hollow voador | comum | 7 | **5** |
| Hollow rápido | comum | 4 | 4 |
| Renji | chicote | 8 | **9** |
| Menos | pisão | 8 | **10** |
| Menos | cero (2,5 s de aviso) | 9 | **14** |

**Soul Society (ponto de partida para os próximos chefes):**

| Chefe | Vida | Duração estimada | Golpe leve / forte / especial |
|---|---|---|---|
| Menor | 450 | 50 a 60 s | 5 / 9 / 13 |
| Médio | 700 | 80 a 100 s | 6 / 11 / 15 |
| Final | 1.000 | 2 min | 6 / 12 / 17 |

O Minecraft limita a vida de uma criatura a 1.024. *(26/12: o mod passou a levantar esse teto para 1.000.000; vale a tabela da curva de poder.)*

## 7. O que não muda
Preço de atributos, formas e técnicas; prêmios de SP; Vitalidade, Resistência, Reserva e Controle; golpe comum; multiplicadores de dificuldade; saves.

## 8. Como foi estimado e limites
- Simulação de 120 s por espada e forma: 45% do tempo acertando golpes, 70% das técnicas acertando, técnica usada assim que recarrega, 1,2 s por uso. Repetida com 30% de acerto, a ordem entre as formas se mantém, mas a diferença encolhe: a Benihime selada (6,1) quase empata com a Shikai dela (6,2). Observar no teste.
- É conta, não teste no jogo. Depois de programado, os números precisam de uma rodada com o usuário jogando.
- Dano entre jogadores não foi tratado: com 20 a 36 de vida, uma técnica forte já derruba hoje. Precisa de redutor próprio quando o duelo entre jogadores entrar.
- Quincy fica fora desta rodada.

## 9. Decisões do usuário
1. A regra única de dano (seção 2).
2. A energia que volta com golpe acertado e o gasto menor (seção 3).
3. Kidō nos feitiços, com metade do Zanjutsu como mínimo (seção 5).
4. O dano dos inimigos (seção 6).

