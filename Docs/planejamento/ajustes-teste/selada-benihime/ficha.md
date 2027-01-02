# Benihime selada: ficha de produção (30/12/2026)

**Estado:** aprovado e no jogo desde 30/12, a testar pelo usuário no Mac. Respostas: BS-1 vermelho, "da forma que é na obra"; BS-2 mantém 4 blocos; BS-3 folga de 1 bloco (quem está bem na mira ganha de quem está só na folga); BS-4 só o primeiro alvo.

**Pedido junto com a aprovação:** subir o nível em relação a este rascunho, com as ferramentas que forem precisas. Escolhidas: Blender sem tela (malhas, texturas e estudo das poses), um material de energia próprio (shader com ruído, faixas de cor, borda de tinta e erosão) e gravação no jogo a cada rodada. Bibliotecas de efeito de terceiros (Photon, AAA Particles) ficaram de fora para não criar dependência nova para a equipe nem risco no Mac.

**Limite dado pelo usuário em 30/12:** nada que dispute a placa de vídeo ou pese no computador dele, porque outra sessão está usando. O Blender roda só na máquina da nuvem, por processador e em renders pequenos.
[Prancha](prancha.jpg) · [Prévia em vídeo](previa.mp4) (tempo real, depois metade da velocidade) · Como é hoje: [gravação](../selada-benihime-antes.jpg)

Dano, custo, recarga, alcance, raio e tick do dano ficam como estão. As imagens são desenho nosso, feitas fora do jogo; o jogo real ainda precisa confirmar custo e leitura.

## 1. O que é na obra

O Urahara usa os três Kidō no mangá, todos contra o Aizen em Karakura.

| Técnica | Vi o quadro | Só li (Bleach Wiki) |
|---|---|---|
| **Bengala** | [M] 53, 57, 64, 65, 188, 401; [A] ep. 17, 19, 20 | Nomes dos golpes selados: Shitonegaeshi (57) e Hōzuri (65) |
| **Jūgeki Byakurai** | [M] 401; [A] ep. 297, quadro e animação | É um Kidō modificado, **sem número**. Não é o Hadō 4 comum, e sim uma versão dele |
| **Byakurai comum** | [M] 44 (Rukia), 165 e 299; [A] ep. 13, 59, 88, 131, 196, 252, 298, 327 | |
| **Rikujōkōrō** | [M] 402 (Urahara), 142 (Byakuya), 266 e 301 (Rukia); [A] ep. 52, 155, 197, 241, 300, 332, 333 | O gesto é apontar o indicador (142) |
| **Senju Kōten Taihō** | [M] 402, três quadros; [A] ep. 300 e 405 (Shinji, dourado) | São dez pontos de energia |

São quadros escolhidos pela wiki; não li os capítulos inteiros. O episódio 297 vem do nome do arquivo. O jogo *Rebirth of Souls* também mostra o Senju do Urahara, rosa; serviu só de confirmação.

**Não encontrei:** a mão do Urahara no disparo do Jūgeki Byakurai; o saque da bengala e o corte no mesmo quadro; o fim do Rikujōkōrō se desfazendo.

### Traços que não podem faltar

| Técnica | Essencial |
|---|---|
| **1. Saque** | Cabo em gancho e lâmina reta e fina saindo da madeira · corte único e preciso · aço, sem energia · risco no chão com pedra solta (65) |
| **2. Jūgeki Byakurai** | Barra reta e lisa · **vermelha**, miolo rosado e contorno de tinta · atravessa o corpo · furo pequeno no fim · rompe em fios escuros (ep. 297) |
| **3. Rikujōkōrō** | Seis pranchas largas e chatas, mais largas por fora · ponta rasgada · presas na cintura · amarelo-claro · faísca no dedo antes |
| **4. Senju** | Dez fusos maiores que o corpo, pontudos na frente e rasgados atrás · rosa com borda magenta · aponta a arma · cercam o alvo · estrela de quatro pontas |

### O que é adaptação nossa

- **1:** o corte vai de baixo para cima, porque sai da bengala; na obra é de cima para baixo. A lâmina de ar que leva o corte a 4 blocos não existe na obra: ela mostra o alcance da regra.
- **2:** os dois dedos vêm do Byakurai de Byakuya e Rukia. O feixe para 3 blocos depois do corpo.
- **3:** o disco inclina 25° para quem lançou. Na horizontal, como na obra, ele some de perfil em primeira pessoa; é parte do defeito de hoje. No ep. 300 o Urahara encosta a palma nas costas do Aizen; aqui ele lança de longe.
- **4:** a estrela para no limite da área de dano. O escurecimento do céu, do anime, ficou de fora: o quadro de impacto é reservado à Costura Final.

## 2. Linha do tempo

Tempos em ticks desde o uso. **Negrito** é o tick da regra.

| | Preparo | Saída | Acerto | Fim |
|---|---|---|---|---|
| **1** | 0 a 2: recolhe a lâmina e leva a bengala à cintura. 3: fechada, brilho de 1 tick no anel | 3,8 a 6: saca. O corte corre de 1,3 a 4 blocos entre 4,9 e 6 | **6**: a frente chega a 4 blocos; risco claro no corpo | Corte some até 10. Pedra e risco até 16. Lâmina no alto até 10, volta até 16 |
| **2** | 1 a 7: a luz cresce de 0,05 a 0,2 bloco nos dedos e puxa sete fios | 7,1 a 8: a cabeça branca corre até o alvo | **8**: entra no peito e sai pelas costas | Cheio até 12. De 12 a 16, some da mão para o alvo, em fios. Furo até 18 |
| **3** | 1 a 6: faísca no dedo com risco horizontal | 6,4 a 8,8: a faísca voa ao alvo. 8,8: abre em seis luzes, que vão a 3,9 blocos | As pranchas voltam e travam em 10, 10,4, 10,8, 11,2, 11,6 e **12**, em pares opostos | Paradas durante a prisão (60 ticks; 24 em jogador e chefe). Somem da ponta para dentro em 7 ticks |
| **4** | 0 a 2: fecha a lâmina na bengala. 3 a 4,6: aponta. 2,6 a 14: nasce um fuso a cada 0,85 tick, magenta e depois claro. 12,6 a 15: recuam 0,45 bloco | 15,6 a 23,9: saem um a cada 0,36 tick, abrem para os lados e fecham o cerco | **24**: estrela | Opaca até 26,2; depois abre no meio e mostra o alvo. Estilhaços e poeira até 38 |

A pose do Senju hoje acaba em 24, junto do dano. Peço 34 em `SignatureChoreography.LENGTHS`, só na imagem: o jogador continua livre no 24, e qualquer ação nova corta a pose.

## 3. Medidas (blocos)

| | Medida |
|---|---|
| **1** | Corte: plano inclinado 46°, meia altura 1,28 (cobre ±0,9 para o lado, como a regra), espessura 0,17, borda escura 0,03. Origem a 1,0 do chão. Risco no chão: 0,09 de largura, de 0,8 a 4,1. Cinco pedras de 0,10 a 0,23 |
| **2** | Diâmetro 0,37 com contorno; miolo 0,08. No tick 8, 35% mais grosso. Cabeça 0,44. Saída nas costas: 3,0, com cinco pontas. Furo 0,26. Em primeira pessoa afina perto da mão: `largura × min(1, distância / 4,2)` |
| **3** | Centro a 1,08 do chão. Prancha de 0,30 a 2,10 do centro, 0,34 de largura dentro e 0,74 fora, 0,09 de espessura, sete dentes de até 0,4. Inclinação 0,44 rad para o usuário; para quem está preso, 0 |
| **4** | Fuso de 2,5 a 3,5 de comprimento por 0,5 a 0,7. Estrela centrada a 1,85: **4,0 para os lados** (o raio da regra), 5,6 para cima, 1,85 até o chão. Anel no chão: 4,0 |

**Lugar dos dez fusos** (direita, altura, frente), na ordem em que nascem:
`(-1,55 2,55 1,5) (1,75 2,75 0,9) (-2,75 1,35 0,4) (2,95 1,45 1,3) (0,15 3,55 0) (-3,35 2,75 -1,3) (3,55 2,95 -1,0) (-2,05 0,62 1,7) (2,25 0,60 2,1) (1,15 4,15 -1,9)`
Com teto baixo ou parede perto, puxar cada um para o jogador até caber. O miolo da tela fica livre: nenhum passa a menos de 1,5 bloco da linha da mira.

## 4. Paleta

| | Claro | Corpo | Borda | Tinta | Halo |
|---|---|---|---|---|---|
| **1** | `#F6F9FF` | `#C9D3E2` | `#8494AB` | `#1B2230` | nenhum |
| **2** | `#FFF4F0` `#FFB3B4` | `#F0384A` | `#C4142C` | `#3A0610` | `#FF2A3C` |
| **3** | `#FFFCE4` | `#FFF0A0` | `#F4D24A` | `#6E5A18` | `#ECF59A` |
| **4** | `#FFF6F9` `#FFD9E6` | `#F98FBC` | `#E0348C` | `#4A0A2C` | `#FF2F9C` |

Pedra: a cor do bloco pisado. A bengala usa a textura do mod (`benihime_cane.png`): madeira escura, como no mangá; o anime é bege.

**Por que o vermelho da 2 não é a Shikai:** a Shikai é lençol escuro e rasgado, como tinta. A 2 é barra reta, lisa, com miolo quase branco, e dura 9 ticks. A 1 é aço e não pode ganhar vermelho nenhum.

## 5. Corpo e mãos

Rotações absolutas em radianos, no padrão do `PlayerModel` (x negativo levanta para a frente). "Livre" é a mão sem espada. Canhoto: espelhar.

| | Tick | Braço da espada x / y | Braço livre x / y | Tronco (giro, inclinação) | Pernas |
|---|---|---|---|---|---|
| **1** | 3,7 fechada | -0,86 / -0,84 | -0,49 / 0,04, segura a madeira | 0,62 para o lado livre; 0,22 à frente | -0,55 / 0,50 |
| | 6 corte | -1,79 / 0,31 | -0,30 / -1,39 | 0,12 para o lado da espada; 0,18 | -0,75 / 0,60 |
| | 7,4 a 10 no alto | -2,50 / 1,05 | -0,46 / -1,80 | 0,42; 0,06 | -0,65 / 0,60 |
| **2** | 7 mira | -0,39 / 1,70, espada baixa | -1,67 / 0,06, dois dedos | 0,42 para o lado da espada; -0,05 | 0,35 / -0,42 |
| | 8,2 coice | -0,46 / 1,91 | -1,94 / -0,03 | 0,34; -0,17 | 0,42 / -0,42 |
| **3** | 5,4 dedo no alto | -0,37 / 1,63 | -2,04 / 0,25 | 0,12; -0,10 | 0,25 / -0,30 |
| | 6,6 lança | -0,44 / 1,93 | -1,65 / 0,02 | 0,45; 0,10 | 0,45 / -0,50 |
| | 12,2 trava | igual | -1,45 / 0,02 | 0,48; 0,15 | 0,50 / -0,52 |
| **4** | 4,6 a 12,5 aponta | -1,65 / -0,10, bengala na linha do braço | -0,40 / -1,80, para trás | 0,44 para o lado livre; -0,04 | -0,47 / 0,44 |
| | 15 puxa | -2,16 / -0,02 | -0,56 / -1,95 | 0,36; -0,14 | -0,45 / 0,42 |
| | 16,6 a 24 manda | -1,57 / -0,12 | -0,64 / -2,18 | 0,62; 0,14 | -0,70 / 0,60 |

**Bengala fechada:** nas técnicas 1 (ticks 1,7 a 3,8) e 4 (1,9 a 34), a mão mostra cabo e madeira, sem lâmina. As duas peças já existem: o cabo em `benihime.json` e `cane_sheath` em `ZanpakutoSheathLayer`. Na 1, a madeira fica na mão livre até o tick 12; na 4, some da cintura.

**Primeira pessoa:** o Minecraft não mostra a mão livre vazia. As técnicas 2 e 3 dependem dela, e a 1 a usa na bengala. `SignatureActionVisuals.hand` trata só a mão da espada; é preciso desenhar a outra (`SphereHandRenderer` já desenha uma mão e serve de modelo). **Sem isso, o Kidō volta a nascer solto no ar.**

## 6. Como produzir

- **Técnica:** geometria por código, sem textura nem modelo novo. Classe nova no cliente, no padrão de `BenihimeWard`, desenhada por `BenihimeArts` nas três passagens que já existem (`SenkeiSwords.Types.BLADE`, `VEIL`, `LIGHT`).
- **Contorno de tinta:** casca virada, a mesma forma 0,34 maior no raio e com as faces ao contrário. Exige descarte de faces ligado; se `BLADE` não descarta, desenhar só as faces de trás na conta.
- **Reaproveitar:** `BladeTrail.point` (ponta da lâmina), `ImpactClock.struck` (reação), `FlashBudget` (clarões), `GroundGlyph` e `AreaWarnings.technique` (aviso), `CrimsonThread` (fita que olha para a câmera).
- **Rede:** `BenihimeArtS2C` ganha quatro tarefas (saque, feixe, pranchas, fusos). Um aviso no uso, um no acerto e um no fim. Saem os desenhos por tick `INCISION`, `KIDO`, `RODS` e `HADO91` do ramo selado. O protocolo sobe.
- **Servidor:** só avisos de imagem em `executeSlot` e `tickAction`. O clarão `ParticleTypes.FLASH` do Senju sai; a estrela o substitui.
- **Aviso no chão, só na 4:** motivo novo em `AreaWarningS2C`, com dez pétalas viradas para dentro. A frente toca a borda no tick 24. Quem lança vê só o contorno fino.
- **Interrupção:** atordoar, trocar de forma ou guardar a espada desfaz tudo em 4 ticks, com o aviso junto.
- **Arquivos:** `BenihimeTechniqueService`, `BenihimeArtS2C`, `BenihimeArts` e a classe nova, `BenihimeChoreography`, `SignatureChoreography`, `SignatureActionVisuals`, `ZanpakutoSheathLayer`, `AreaWarningS2C`, `GroundGlyph`. Conferir se outra coisa usa os desenhos antigos antes de apagá-los.

### Custo por quadro

Faces contadas no nosso desenho. Os ms são tetos, não medidas.

| | Faces no pico, perto | Teto perto | 24 blocos | 48 blocos |
|---|---|---|---|---|
| **1** | 500 | 0,20 ms | 0,10 | 0,05 |
| **2** | 360 | 0,15 ms | 0,10 | 0,05 |
| **3** | 550 | 0,25 ms | 0,12 | 0,05 |
| **4** | 1.500 | 0,60 ms | 0,30 | 0,10 |

A 24 blocos: fuso de seis lados e uma casca só, sem riscos de pena nem pedras. A 48: silhueta em fita. Acima de 64: nada.

## 7. Conforto

- Clarão: um por uso na 2, um na 3 e um na 4, todos pelo `FlashBudget`. Na 1, só o brilho do anel, que não ilumina a tela.
- **O branco cobre o alvo só na 4, por 2,2 ticks.** Depois a estrela abre no meio.
- **Clarões desligados:** sem halo nem faíscas; a estrela fica rosa, sem branco.
- **Movimento reduzido:** sem recuo dos fusos, sem estilhaços e sem tremor. As pranchas aparecem no lugar em 3 ticks. Com clarões reduzidos (de fábrica), halo a 40%.
- **Partículas no mínimo:** sem pedra e sem poeira; o risco no chão fica.
- **De noite:** 2, 3 e 4 com brilho próprio; 1 recebe a luz do lugar, com o fio um pouco mais claro.

## 8. Critérios de aceite

1. Em qualquer quadro, dá para apontar de onde a imagem saiu: lâmina, dedo ou ponta da bengala. Vale em primeira pessoa e de lado.
2. No tick da regra, a imagem está no corpo do alvo (até 1 tick de diferença). Os testes de dano atuais passam sem mudança.
3. **1:** no tick 3 a bengala aparece fechada. O corte nunca passa de 4 blocos. Nenhum pixel vermelho além do alvo ferido.
4. **2:** o feixe entra e sai do primeiro alvo e termina 3 blocos depois. Sem alvo, vai até a parede ou 22 blocos.
5. **3:** em primeira pessoa, com o alvo a 6 e a 16 blocos, contam-se seis pranchas. Elas seguem o alvo e somem quando a prisão acaba.
6. **4:** contam-se dez fusos de lado. A largura da estrela é igual ao anel do chão. O alvo aparece de novo até o tick 28.
7. Captura de cada técnica: primeira pessoa, de lado, pelo alvo, a 24 blocos, de noite e com as três opções de conforto.
8. Régua de fluidez: 9 de 12 na 1, 2 e 3, e 10 na 4, sem zero. Notas esperadas pelo desenho: **10, 11, 11 e 11**. Na 1, a antecipação vale 1, porque são 6 ticks.
9. Lado a lado com os quadros da obra antes de chamar de fiel.

## 9. Perguntas

| Nº | Pergunta | Recomendação |
|---|---|---|
| **BS-1** | O Jūgeki Byakurai é vermelho, como na obra, ou azul-claro, como o Byakurai comum? | **Vermelho.** É a cor do 401 e do ep. 297, e o que separa da Shikai é a matéria |
| **BS-2** | A 1 continua com 4 blocos, ou ganha um passo de 1 bloco à frente? | **Continua com 4.** Ela não falhou: o alvo do teste estava a 5. O golpe comum alcança 3. O desenho novo mostra onde o corte acaba |
| **BS-3** | A 3 falha sem alvo na mira. Aumento a folga da mira de 0,5 para 1 bloco? | **Sim**, sem mudar alcance nem duração. Sem alvo, continua recusando e sem cobrar, mas a faísca acende no dedo e apaga. Hoje parece quebrada |
| **BS-4** | O Byakurai fere só o primeiro alvo. Deve ferir quem está atrás? | **Não.** Seria aumento de poder. O feixe para 3 blocos depois do corpo para não prometer isso |

**Outro ponto da 3:** se o alvo sai da vista entre o uso e o tick 12, a técnica cobra e não prende, sem avisar. O desenho mostra: as seis luzes não voltam e se apagam no ar.

## 10. O que ainda me incomoda

- **1:** a lâmina de ar pode lembrar um Nake sem cor. Se incomodar no jogo, tirar a lâmina e deixar só o risco no chão, que é da obra.
- **4:** em primeira pessoa aparecem de quatro a oito fusos por vez; os outros ficam atrás. De lado, os dois mais altos saem do quadro perto da câmera.
- **3:** de lado e longe, as pranchas do fundo ficam finas.
- **2:** o feixe passa rente ao braço livre em primeira pessoa; a mão precisa ficar baixa e à esquerda.
- **Não testado:** placa de vídeo, shaders, som, outro jogador, canhoto, teto baixo. Os sons de hoje continuam; som próprio de Kidō é outro pedido.

## 11. Como ficou no jogo (30/12)
![Antes, rascunho e agora](jogo-antes-rascunho-agora.jpg)

[Sequência em primeira pessoa e de lado](jogo-sequencia.jpg) · Vídeos gravados no jogo: [Saque](jogo-1-saque.mp4), [Byakurai](jogo-2-byakurai.mp4), [Rikujōkōrō](jogo-3-rikujokoro.mp4), [Senju](jogo-4-senju.mp4)

| Parte | Onde |
|---|---|
| Efeitos | `client/kido`: `SealedArts` (o que o servidor contou), `SealedShow` (como cada um aparece), `KidoMesh` e `KidoMaterial` |
| Material de energia | `shaders/core/kido_energy`: faixas de cor por calor, fluxo, rasgo com borda de tinta, contorno de pincel seco e halo. Com pacote do Oculus, ou se o shader falhar, as mesmas malhas saem em cor simples |
| Peças e texturas | `kido/benihime.kdm`, `textures/kido`. Geradores: `gerador/malhas.py` (rodar com o Python do Blender, `pip install bpy`) e `gerador/texturas.py`, cada um com o arquivo ou a pasta de saída como argumento |
| Mãos e bengala | `client/kido/KidoHands` (mão livre em primeira pessoa, ponta dos dedos e da bengala), `benihime_cane_closed.json` |
| Corpo | `BenihimeChoreography`, `SignatureActionVisuals` |
| Servidor | `BenihimeTechniqueService`: avisos de imagem e folga de 1 bloco na mira da 3. Protocolo 2.59 |

**Diferente da ficha:** o centro da estrela subiu de 1,85 para 2,2 blocos, com a mesma altura total. O Senju usa 2.600 faces, não 1.500.

**Custo medido** (mediana de processador por quadro, sem placa de vídeo): Saque 0,18 ms; Byakurai 0,18; Rikujōkōrō 0,26; Senju 0,39, e 0,45 em primeira pessoa. A 2 e a 3 passam do teto da ficha por 0,03 e 0,01 ms.

**Não testado:** placa de vídeo real, Oculus com pacote de shader, segundo jogador, movimento reduzido em jogo para o tremor do Senju, teto baixo.

**Limites conhecidos:** a 24 blocos, de lado, as pranchas ficam finas; de costas, a cabeça cobre parte do braço que dispara.
