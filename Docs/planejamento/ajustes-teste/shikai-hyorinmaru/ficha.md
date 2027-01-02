# Shikai da Hyōrinmaru no jogo: a forma (01/01/2027)

**Estado:** aprovada pelo Tarso em 01/01/2027, com três ajustes, já feitos: anéis mais abertos e claros, a geada da lâmina na liberação interrompida, e a geada nas bordas da tela. Os ataques (Corrente Crescente, Sennen Hyōrō, Zona e os vários dragões) **não** entraram: têm o desenho de antes.

**O que o jogador sente:** a espada mudou de natureza, e não o corpo dele. Ela ganha uma corrente com uma lua de aço que balança com cada passo, solta frio, e onde passa deixa o ar congelado.

**De onde veio:** cor, material e luz seguem o anime atual (*Thousand-Year Blood War*: contra o Bazz-B e contra o Cang Du). Forma e gesto vêm da cena atual quando existe; senão, do mangá 131 e 132 e dos episódios 48, 104, 132 e 239.

## 1. A espada

- **A guarda tem quatro pontas.** Conferido em três lugares com a espada já liberada: mangá 132, Guerra contra o Bazz-B (22,5 s) e contra o Cang Du (38,6 s). As oito são só da Bankai. As pontas são largas e planas, com um risco no meio.
- **Lâmina:** aço escuro no dorso e uma faixa clara junto do fio, como na Guerra. Um pouco de geada perto da guarda. Mesmo comprimento de antes.
- **Cabo:** o verde da selada (V-8), com uma argola no pé para a corrente.
- **Corrente:** oito elos e a lua de aço, de 0,46 bloco. Não fica reta para baixo: flutua para o lado da espada e para trás, como nos capítulos 132 e 334. Atrasa no passo, estica na corrida e chicoteia no golpe. Não atravessa o corpo nem o chão. Cai elo por elo depois do tick 16 e volta ao cabo em 6 ticks no fim da forma.
- **Na primeira pessoa** ela é menor e mais pesada, para quase não passar na frente do alvo.

## 2. O corpo
As placas de gelo saíram (V-1, FA-3), e os flocos do Minecraft também. Os 15% de defesa não mudaram.

## 3. A liberação (24 ticks, troca no 16)

| Tick | O que se vê | O corpo dele |
|---|---|---|
| 0 a 4 | O frio escorre para o chão | Leva a espada para diante do rosto, com as duas mãos. Pés afastados, olhar à frente |
| 2 a 14 | Em primeira pessoa, a geada fecha as bordas da tela. Racha do 16 ao 23 | — |
| 1 a 10 | O céu fecha e três braços de nuvem giram por cima | Parado |
| 3 a 12 | Três fitas finas de gelo correm em volta dele, cada uma de um corpo só; placas correm dos pés; geada abre na lâmina | Parado |
| 12 a 16 | Tudo para. As fitas clareiam | Junta o corpo |
| **16** | As fitas racham onde estão e viram lasca; uma coroa de cristais sobe, aberta na frente | Um braço leva a espada ao céu, e o rosto vai junto |
| 17 a 24 | A corrente cai do cabo | Desce a espada ao lado, ponta para o chão |
| 24 a 66 | Só imagem: a coroa racha, o chão derrete e o céu abre até o 42 | Fica assim até fazer qualquer coisa |

- **As fitas** (pedido do Tarso, 01/01/2027): a forma e o movimento são do ep. 48; o material é o da fita de gelo no braço dele, na Guerra (canal da VIZ, `m4cmnq86_ho`, 32 s): escamas quase brancas em cima, que varrem para trás, e o corpo liso e azul fundo embaixo. Os dentes têm tamanhos diferentes e nascem do corpo. Afinam nas duas pontas, e lascas pequenas se soltam delas. Na primeira pessoa são mais finas, e a de cima passa acima do olhar.
- **Tamanho das fitas** (ajuste aprovado em 01/01/2027): raios de 1,62, 1,76 e 1,52 bloco, como no ep. 48 (305 s), com uma volta junto dos pés, uma no peito e uma acima da cabeça. Eram 1,12, 1,30 e 1,06. São mais grossas no meio. A face de cima é quase branca, a do lado é clara e a de baixo é azul fundo.
- **Geada nas bordas da tela** (Cang Du, 15,8 a 18,4 s), só em primeira pessoa e só para quem libera: fecha da borda para dentro do tick 2 ao 14 e racha em placas do 16 ao 23. É fina e transparente, e fica por baixo de tudo o que há na tela. O meio, as barras e os espaços de técnica ficam livres. Com movimento reduzido ela só aparece e some onde está; com clarões reduzidos não há o branco da rachadura; com gráficos rápidos não aparece.
- **Liberação interrompida:** a geada da lâmina e a da tela somem no mesmo quadro em que a espada é guardada.
- **Luz do tick 16:** na primeira pessoa ela fica à frente dele e é mais fraca. Junto do braço, com o shader do projeto, deixava a manga branca.
- Nada passa de três blocos dele, e nada fere. Não há dragão nem asas, para não parecer ataque nem a Bankai.
- Debaixo de teto as nuvens não são desenhadas. Com movimento reduzido há menos peças e nenhuma nuvem. Com pacote de shader o céu é o do pacote, e as nuvens também não aparecem.
- Quem assiste vê tudo. Não há câmera presa.

## 4. Parado e no golpe
- **Parado:** fitas finas de ar frio saem da lâmina (Guerra, 78 s), agulhas de geada caem, e uma luz corre pelo aço de vez em quando.
- **Golpe comum:** o caminho da lâmina vira uma fileira de cristais no ar, que fica cerca de meio segundo, racha e cai (Guerra, contra o Cang Du, 31,4 s). É só imagem.

## 5. O Dragão de Gelo
Só a cor e o material: passou para o cristal da Bankai (`SHARD`), um tom mais escuro. Forma, caminho, tempo e dano são os mesmos. Nas duas gravações, os três alvos levam 31,488 nos mesmos ticks. **Depois disso o desenho foi refeito:** ver a seção 13 da [ficha do dragão](../dragao-hyorinmaru/ficha.md).

## 6. Onde está

| Parte | Arquivo |
|---|---|
| A conta da corrente, sem nada do Minecraft | `common/visual/CrescentChain` |
| O corpo e a mão na liberação | `common/visual/CrescentPose` |
| Quem está na forma, onde está a espada, o caminho do corte | `client/kido/CrescentBody` |
| Corrente, lua, frio e cristais do golpe | `client/kido/CrescentShow` |
| Liberação | `client/kido/CrescentRelease` |
| Geada na tela | `client/kido/CrescentFrost` e o programa `shaders/core/crescent_frost` |
| Modelo e textura da espada | `hyorinmaru_shikai.json` e `.png`, por `gerador/espada.py` |
| Malhas do elo, da lua, da fita de ar e da fita de gelo (`cr_band`) | `kido/hyorinmaru_crescent.kdm`, por `gerador/malhas.py` |
| Gravação | `tools/sessao/casos/hyorinmaru-shikai.txt` |
| Testes novos | `CrescentRegression` (2): a corrente e a pose |

**Arquivos de outros que mudaram poucas linhas:** `BleachClient`, `ModEntityRenderers`, `FluxoQaBootstrap`, `BladeTrail` (um método), `DaigurenBody` (o céu), `DragonShow` (a cor), `KidoMesh` (um nome), `ZanpakutoReleaseAnimation`, `HeldBladeMixin`, `HyorinmaruReleaseEffects`, `IceArmorLayer`, `MvpRegressionTest`. O fogo também mexe em quatro deles, em poucas linhas: `BladeTrail`, `ZanpakutoReleaseAnimation`, `FluxoQaBootstrap` e `MvpRegressionTest`.

**Protocolo de rede:** não mudou. O 2.67 continua livre.

**Sobra:** `IceArmorLayer` ficou só com as medidas das peças antigas, porque um teste ainda monta o modelo. `IceManifestation` ficou pelo mesmo motivo. Nada no jogo usa os dois. Apagar exige mudar os testes, e por isso não apaguei.

## 7. Custo medido
Mac M5, janela de 2520×1584, sem pacote de shader. Quadro inteiro, mediana (e 95%), duas rodadas de cada versão, alternadas. A máquina estava ocupada com outros programas: a oscilação entre rodadas iguais chega a 2 ms.

| Cena | Antes | Agora |
|---|---|---|
| Parado, de dia | 4,2 (11,4) e 6,2 ms (12,7) | 5,7 (10,3) e 6,6 ms (11,2) |
| Parado, de noite | 3,7 (7,4) e 6,5 ms (15,2) | 5,9 (10,7) e 4,9 ms (10,3) |
| Golpe, de dia | 5,8 (10,6) e 5,9 ms (18,2) | 7,1 (25,6) e 6,4 ms (17,0) |
| Golpe, de noite | 6,3 (12,8) e 6,0 ms (21,2) | 10,3 (30,7) e 7,6 ms (23,3) |
| Liberação, de dia | 6,2 (11,9) e 6,5 ms (13,7) | 11,3 (27,7) e 14,5 ms (25,9) |
| Liberação, de noite | 5,4 (11,2) e 6,5 ms (12,2) | 10,3 (23,2) e 11,0 ms (24,2) |
| Dragão, de dia | 14,2 (31,4) e 14,5 ms (30,5) | 13,6 (24,3) e 13,4 ms (27,2) |
| Dragão, de noite | 14,6 (30,1) e 14,4 ms (30,1) | 14,6 (26,4) e 12,1 ms (24,1) |

**Com as fitas de gelo (01/01/2027, à noite):** liberação de dia 19,6 (34,3) e 13,5 ms (27,2); de noite 7,5 (20,9) e 12,4 ms (25,1). Os números da coluna "Agora" acima são da primeira versão dos anéis. Entre uma rodada e outra a diferença é maior do que entre as duas versões: **sem diferença clara**. A primeira rodada de dia passou de 16,7 ms, e por isso repeti uma vez. A máquina estava ocupada.

Medido à parte, na primeira versão, só o nosso desenho: parado, cerca de 0,6 ms e 1.100 faces; golpe, 1 ms e até 4.000 faces; liberação, cerca de 2,8 ms e até 6.700 faces. O resto do aumento na liberação e no golpe de noite é o brilho e a luz próprios do mod. Por isso eles só ligam por 1,5 s na liberação e por 12 ticks no golpe de noite. Parado, nunca ligam.

Os três ajustes não foram medidos de novo, por combinação.

**Testes, já junto com a Shikai da Ryūjin e a Bankai da Hyōrinmaru, depois da última edição do código:** 1.027 do jogo e 326 de regressão (324 da branch e 2 novos). Nenhum teste mudou. Protocolo de rede 2.66.

## 8. Ainda perde para a obra
- **Corrente na Guerra:** não aparece nos trechos vistos. A forma é do mangá e do ep. 104; só o aço segue o anime atual.
- **Corpo:** sem cotovelo nem joelho, as mãos juntas no cabo ficam duras, e o rosto sobe pouco no tick 16.
- **Céu:** as nuvens quadradas do Minecraft continuam na frente das nossas.
- **As fitas:** em corredor de menos de quatro blocos elas entram na parede.
- **Lâmina:** a curva é feita de quatro degraus, como nas outras espadas.
- **Luz branca no contorno do corpo** (ep. 104): ficou de fora. Pediria um brilho novo.
- **Primeira pessoa:** no golpe, a lua ainda passa na frente do tronco do alvo por um ou dois quadros.
- **Técnicas:** a Corrente Crescente ainda é uma fileira de pontos, e agora a corrente de verdade aparece ao lado dela.

## 9. Não visto ou não testado
- Dois jogadores, servidor dedicado, placa fraca e vários na forma ao mesmo tempo.
- A geada da tela com outros pacotes de shader, e em telas muito largas ou estreitas.
- O dragão e as fitas com o shader do projeto foram gravados e saem inteiros.
- O som foi conferido pelo registro e pelo volume do vídeo, não pelo ouvido.

**Visto inteiro em 01/01/2027** (um quadro por segundo, e de 0,1 a 0,4 s nos trechos usados): `m4cmnq86_ho`, `nuNaup-htto`, `R4gY724j-TY`, `gTpLXhthsk4`, `YYk2-Qlykxw` e `HeefsPEUn1U`, todos da VIZ; `3G18V4j1IlM`, `xeFPm5t-ijc`, `vNaaFhteKkg`, `MXLXAovN2gQ` e `KIuCMWl0-6Y` (este a cada 2 s), de fã.
**Visto em parte:** eps. 48, 104, 132 e 239 e a luta com a Halibel.
**Não encontrado nos vídeos vistos inteiros:** a liberação da Shikai (ele já aparece com a espada liberada), a corrente com a lua, e o dragão lançado como ataque. O dragão aparece só como espírito, atrás dele, em `m4cmnq86_ho`, 44,9 a 47,1 s.
