# Conversa com NPC: Rukia (missões) e Yoruichi (treino de Shunpo)

Desenho para aprovação. Nada foi programado e o repositório não mudou. Imagens em 1260x792 (GUI 420x264), sobre capturas do jogo.

## 1. A ideia
Uma tela só para todo NPC. A caixa de Conversa fica onde já está. O pergaminho fica em pé sobre ela, à esquerda, e mostra o assunto destacado. As respostas, à direita, são as ações.
Um "assunto" é uma missão, o treino de Shunpo, a troca de isca ou a esfera do canhão.
Não desenhei outra disposição: pergaminho e respostas na mesma coluna não cabem com três respostas de duas linhas. As opções reais são o desenho da Rukia (1B) e a lista longa (3B).

## 2. A obra
| Fonte | Como | O que mostra |
|---|---|---|
| Mangá 8 | visto | Rukia explica o Hollow com um esquema colorido ao lado do rosto: setas e notas à mão |
| Mangá 1, 2, 12, 15, 17 | visto | Corpo reto, dedo em riste, bronca física. Explica séria |
| Anime 1 | visto | De joelhos, mostra um caderno em espiral: à esquerda uma figura de orelhas redondas em fundo preto; à direita um coelho cercado de corações |
| Anime 4, 6, 71 | visto | Gato, urso e coelhos em traço fino, giz de cor em faixas, setas, línguas amarelas |
| Mangá 1 p. 20, 3 p. 4, 197 p. 12 | **lido** (Bleach Wiki) | Os desenhos parecem coelhos, ninguém entende e ela se irrita. **Não encontrei os quadros do mangá** |
| Mangá 116 | visto | Yoruichi conversa com o Ichigo como gata, vira humana e provoca |
| Mangá 118; anime 42 | visto | Usa Shunpo diante do Byakuya, com o Ichigo no ombro |
| Mangá 118 p. 12-19 | **lido** | Pergunta ao Byakuya se ele já ganhou dela no pega-pega |
| Mangá 120, 126, 130, 157; anime 47, 48 | visto | No treino fica em pé, de braços cruzados; sorri quando desafia; volta a ser gata na fonte termal |
| Anime 208 | visto | Rouba a fita do jovem Byakuya para puxar um pega-pega |
| Mangá 299 p. 18 | **lido** | O Byakuya diz que aprendeu com ela uma técnica de Hohō |

**Não encontrei** cena em que ela ensine o Shunpo básico ao Ichigo. O treino dos capítulos 120 a 133 é de Bankai. As três esquivas são regra do mod.

### O que entra na tela
- **Rukia, desenho (1B):** nosso. A alma é um coelho com coração; o Hollow tem máscara e um buraco no lugar do coração, como a fala dela explica. Cabe sem reduzir o texto. Uso só em "Um Hollow na área", quando ela explica o que é um Hollow.
- **Yoruichi, pegadas de gato:** único toque dela. São o contador: pegada cheia = esquiva feita, contorno = falta.

### Diferenças do nosso desenho para o da obra
- Forma: traço regular de pixel; o dela é torto e fino. O nosso Hollow tem chifres e dentes; os dela são ursos e gatos.
- Cor: giz verde e lilás claros; no anime o verde e o azul são fortes.
- Material: nota presa no pergaminho; na obra é caderno em espiral na mão.
- Tamanho: pequeno, 198x120 unidades. Sem legendas escritas, porque a fala já explica.

## 3. Medidas
Novo layout `gui_layouts/npc_talk.json`: `size [920, 568]`, `anchor bottom_center`, `offset [0, -12]`, `art_density 2`, `max_width_fraction 0.96`, `max_height_fraction 0.97`. Unidades = pixels de arte. Na tela do usuário, 1 unidade = 1,315 px.

| Peça | Posição e tamanho | Observação |
|---|---|---|
| Caixa de fala | 150, 444 · 620x124 | igual à `conversation.json`, deslocada 306 para baixo |
| Pincelada do nome | 168, 416 · **288x48** | era 220; "Rukia Kuchiki" saía dela. Nome centrado em x=280, largura máx. 176 |
| Fala | 182, 478 · 560 de largura, 3 linhas de 19 | escala 1 (2,63 px por ponto da fonte) |
| Pergaminho | x 8, largura 344, base em y 412 | altura = conteúdo + 22, entre 200 e 408. Vai até o px 487; o braço do NPC começa no 530 |
| Folha de trás | +13, −9, brilho 72% | só com mais de um assunto |
| Texto do pergaminho | `BODY` 1,5 | mesmo do Diário (1,97 px por ponto da fonte) |
| Respostas | x 598, largura 320, última termina em y 424 | 34 de altura; **56** com segunda linha; intervalo 2 |
| Texto da resposta | número em +20, texto em +46 | duas linhas em +17 e +31,5. Nome comprido encolhe |
| Faixa das esquivas | 62 de altura; pegada 35x30, passo 40 | vermelho `#8B1A1A` ou verde `#2D6E33` a 10% |

Cores: todas existentes, mais a pegada `#2B1B2E` e o giz `#BFE3A6`, `#A29BD0`, `#5D5474`, `#D8344A`, `#F2C530`.
Arte nova: `npc/paw.png` (28x12, duas células de 14x12) e `npc/rukia_note.png` (132x80). O gerador já desenha as duas.
Os enfeites do pergaminho (máscara e castelo) ficam a 50-55%, para o texto passar por cima.

Texto mais comprido testado: "Ensaio de resgate" (104 letras), "Grand Fisher" (100) e a resposta "Renji, determinação na Soul Society" (3B). **Não testei** as duas missões "O vínculo" (até 113 letras) nem textos em inglês. Se passar de 408, vale a compressão e a rolagem que `MissionPaper` já tem.

## 4. Comportamento
1. A fala se escreve; o primeiro clique completa. O pergaminho aparece junto com a fala. As respostas só aparecem no fim da última página.
2. Fala longa vira páginas. **Cortar no fim de uma frase**, não no meio.
3. Mouse sobre a resposta, ou setas / W e S, destaca. Com vários assuntos, destacar troca o pergaminho. Clique, Enter, Espaço ou 1-3 confirma. Esc fecha.
4. Roda do mouse rola o pergaminho, se ele não couber.
5. Resposta trancada: dá para destacar, mostra o motivo na segunda linha e não faz nada ao confirmar. O destaque começa na primeira resposta ativa.
6. Depois de aceitar ou aprender, a mesma caixa segue com a próxima fala. Esperar o servidor confirmar antes de trocar.
7. Fecha se o NPC sumir ou o jogador se afastar. **Hoje a tela fecha a 8 blocos, mas o servidor recusa a 6:** usar 6 nos dois.
8. Sem HUD, sem mão e sem escurecer o mundo, como na Conversa. Sem partículas nem clarões. Movimento reduzido: o texto aparece inteiro.

### Escolha com vários assuntos
- 1 assunto: vai direto a ele. 2: os dois e "Agora não". 3: os três; Esc fecha.
- 4 ou mais: dois por página e "Outros pedidos", que dá a volta.
- Depois da escolha: a ação, "Outro pedido" e "Agora não".
- Ordem: em andamento, disponível, trancado. Concluídas saem daqui e ficam no Diário.

**Atenção:** no catálogo de hoje cada missão oferecida por NPC tem um local próprio, então nenhum NPC mostra duas ao mesmo tempo. As telas 3 e 3B são casos montados. O caso real é a Yoruichi (6) e o Urahara com a isca.

## 5. Textos
Mantidos: `sub_01.dialogue_0`, `_1`, `_2`, sem o "Rukia: " do começo, que o nome na pincelada já diz.

**Propostas nossas (nenhuma é fala da obra):**

| Quando | Texto |
|---|---|
| Rukia, pergaminho da oferta | Rukia sentiu um Hollow perigoso por perto. Ele ataca outras almas. |
| Rukia, dois pedidos | São dois pedidos, e nenhum deles vai esperar muito. Por qual você começa? |
| Rukia, vários | São vários pedidos. Escolha um de cada vez. |
| Rukia, nada a oferecer | Por enquanto, nada. Fique atento e não baixe a guarda. |
| Yoruichi, 0/3 | Quer aprender Shunpo? Então mostre que sabe sair da frente. Três esquivas, com os pés no chão. |
| Yoruichi, 1/3 | Uma só? Assim você não alcança nem a minha sombra. Faltam duas esquivas. Vá, eu espero. |
| Yoruichi, 2/3 | Falta uma. Não vá tropeçar logo agora. |
| Yoruichi, sem SP | As pernas estão prontas. O resto de você, ainda não. Junte mais SP e volte. |
| Yoruichi, sem fôlego | Respire primeiro. Ninguém corre sem ar. |
| Yoruichi, não é Shinigami | Este passo é dos Shinigami. Para você, só posso mostrar de longe. |
| Yoruichi, pronto | Três, e nenhum tropeço. Suas pernas já entenderam. Agora vou ensinar você a sumir da vista dos outros. |
| Yoruichi, acabou de aprender | Pronto. Agora corra. Se um dia me alcançar, eu pago a comida. |
| Yoruichi, já aprendido | Você já sabe o passo. O que falta é velocidade, e isso só vem correndo. |
| Yoruichi, treino e missão | Treino ou resgate? Tenho os dois para você. Escolha logo, que eu não gosto de ficar parada. |

Rótulos novos: Aceitar · Agora não · Vou treinar · Outro pedido · Outros pedidos · Pronta para concluir · O que falta · Já está pronto · Requisitos · O que você aprende · Faltam %s esquivas · Falta 1 esquiva · Esquivas prontas · Você é Shinigami · %s SP · você tem %s.
O nome da tecla vem da configuração do jogador, não do texto fixo "Alt Esquerdo".

## 6. Estados que faltam nas imagens
- **NPC sem nada:** só a caixa e "encerrar"; sem pergaminho.
- **Missão trancada:** linha vermelha sob o título com o motivo; "Aceitar" trancado.
- **Missão em andamento:** pergaminho com o progresso; a ação é a próxima etapa ("Enfrentar o Hollow", "Tentar novamente", "Iniciar duelo") ou só "Agora não".
- **Shunpo aprendido:** pergaminho com a maestria de Hohō; respostas: missão, se houver, e "Até mais".
- **Falta mais de um requisito:** tudo o que falta fica em "O que falta", em vermelho; esquivas primeiro.
- **Dados ainda não chegaram:** só a caixa, sem respostas.

## 7. Outros NPCs
Chad, Kon, Uryū, Urahara, Jidanbō, Ganju, Kūkaku e Hanatarō usam a mesma tela sem arte nova. Quem não tem fala própria mostra a descrição da missão na caixa, e o pergaminho não repete "O que aconteceu". Escrever falas para eles é trabalho à parte.

**Urahara, isca:** vira um assunto. "Trocar por uma isca", segunda linha "6 fragmentos · você tem 4". Trancado se faltar. Só aparece quando a troca de hoje já aparece.
**Correção de 26/12: quem opera o canhão é a Kūkaku; ver [`canhao/ficha-canhao.md`](canhao/ficha-canhao.md).** Texto original: **canhão (esfera):** o pergaminho mostra "Intensidade" com uma barra de 0 a 100, a faixa certa em verde, um ponteiro, e "Estabilidade 1,2 / 3,0 s" embaixo (valores de exemplo). Respostas: "Aumentar +", "Diminuir −", "Parar". Também com as setas esquerda e direita. A caixa não se reescreve a cada clique. **Não foi desenhado; pede imagem própria antes de programar.**

## 8. Para quem programa
- Unir `NpcQuestScreen` e `ShunpoMentorScreen` em uma tela filha de `LayoutScreen`; reaproveitar `MissionPaper` (altura livre e uma linha nova para as esquivas) e o texto da `ConversationScreen`.
- Os pacotes servem: `QuestActionC2S`, `UpdateSkillC2S`, `OrderActionC2S`. Preço, requisitos e prêmios não mudam.
- `ClientPacketHandler.handleOpenNpcQuestScreen` manda **toda** Yoruichi para o Shunpo; por isso a missão some. Tirar esse desvio.
- **"Aceitar" com a Rukia não funciona hoje:** em `refresh()`, o botão de "Um Hollow na área" fica desligado antes do aceite, que só acontece no Diário. Falta ligar essa condição no cliente. Pela leitura, o servidor já aceita; confirmar com GameTest.
- `visibleObjective` esconde os passos futuros dessa missão. A oferta (tela 1) mostra os dois porque a fala já os conta.
- **"Ensaio de resgate" ainda está "em preparação"** (`pending_circuit`): o início é recusado. Até lá, a tela 6 mostra o aviso vermelho e a ação trancada.
- As capturas automáticas que dependem de `NpcQuestScreen` (`StoryQuest`, `Acidwire`, `Arc`, `Order`) precisam acompanhar.
- Custo: 2 pergaminhos, 2 folhas de texto e até 12 peças; nada por quadro além disso. Quebra de texto só quando o conteúdo muda.

### Aceite por imagem (1260x792 e 1280x720)
1. O rosto e os braços do NPC ficam livres nas seis telas.
2. Nenhum texto cortado nem fora da peça, com as missões "O vínculo" e em inglês.
3. Com 1/3, "Faltam 2 esquivas" aparece no pergaminho e na resposta.
4. A Yoruichi do treino da Soul Society mostra o treino e a missão.
5. 1, 2, 3, setas, Enter e Esc funcionam sem mouse.

## 9. Pontos fracos
- O olho faz um caminho longo: fala, pergaminho, resposta. Por isso a resposta repete o que falta.
- Com o NPC mais perto que 2,5 blocos, o braço esquerdo encosta no pergaminho; muito alto ou de lado, pode ficar atrás.
- O texto do pergaminho é menor que o da fala. Mantive o tamanho do Diário; há espaço para crescer.
- Em janelas menores que 420x264 a letra do pergaminho fica difícil, como já acontece no Diário.
- O ícone da Asauchi usado é o emblema do HUD, que está em revisão; troca junto com ele.

## 10. Decisões do usuário
1. Desenho da Rukia no pergaminho (1B): sim ou não? Recomendo sim, só na primeira missão.
2. Pegadas de gato como contador: sim ou não? Recomendo sim.
3. Aprovar ou mudar as falas da seção 5.

## Refazer
`SAIDA=<pasta> REPO=<repositório> python3 telas_npc.py` (os dois fundos ao lado do arquivo). `comparacao.jpg` e `obra/` têm quadros da obra: **nunca** vão para o repositório.
