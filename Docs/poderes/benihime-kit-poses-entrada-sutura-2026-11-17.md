# Benihime — kit de poses para entrada baixa e sutura

## Piloto de geometria no cliente — 17/11/2026

Foi criado um **piloto procedural ainda não aprovado** no código da entrada da Benihime. Ele conserva 560 ticks, desloca a pega para a mão direita anatômica, faz essa mão seguir a borda da cortina, introduz dois apoios alternados e antecipa as duas mãos para a sutura. A câmera de QA da pega foi espelhada para observar a mão direita. `gradlew test` passou em 17/11; o cliente isolado `run-benihime-qa/base` gerou capturas em `run-benihime-qa/base/benihime-qa/1794942095180/screenshots/`. A execução Gradle foi interrompida manualmente após as capturas, portanto seu código de saída 1 não é prova de falha do cliente nem de aprovação da cena inteira.

A inspeção visual **reprovou** este piloto para integração final. Em `B02-00281-t00172-hand.png`, o punho já aparece, mas os dedos ainda parecem cilindros rígidos e o contato com a borda não fica claro. Em `B03-00282-t00210-hand.png`, a mão acompanha a abertura, porém não há dobra de tecido legível. Em `B06-00285-t00400-front.png`, a Benihime parece ereta, com braços junto à cintura, em vez de se apoiar no piso e se inclinar atrás do jogador. A posição dos punhos, por si só, não garante a leitura da pose nem o contato dos cotovelos. Não promover este estado a modelo homologado ou empacotar como arte final.

**Próximo gate:** construir e conferir um rig articulado separado no Blockbench Codex/8788, sem usar a sessão do Antigravity. O primeiro clipe deve mostrar, em perfil e ¾, o peito suspenso na altura intermediária, vestido no chão, cotovelos sustentando peso, rotação do antebraço/punho direito antes da pinça, dedos fechando sobre uma dobra visível e mão esquerda fixa. Só substituir o piloto quando essas provas estiverem legíveis e sem interpenetração. A sutura deve manter ambas as mãos atrás do rosto do jogador, com direita guiando e esquerda tensionando o fio.

**Ajuste de pose e pega (17/11, segunda revisão humana):** a 05 ficou alta/encurvada; a tentativa seguinte ficou deitada com peito no chão. Alvo entre ambas: quadril baixo sob o vestido, peito **sustentado e separado do piso**, cotovelos flexionados e cabeça baixa legível. [06 — altura intermediária](referencias/benihime-entrada-2026-11-17/06-avanco-altura-intermediaria.png) é **candidata visual**, ainda depende de aceite. Na pega, o usuário rejeitou a mão atravessando o pano e a orientação do punho. [07 — estudo de seis passos](referencias/benihime-entrada-2026-11-17/07-pega-ponta-cortina-estudo.png) melhora a decomposição, mas a imagem gerada **não prova ausência de interpenetração** nem a rotação correta em 3D; usar a regra geométrica abaixo como fonte de verdade, e validar em Blockbench frente/perfil/¾ antes de animar o corpo.

**Contato exigido da cortina — decisão humana:** a **mão direita da Benihime** gira o punho e pega a ponta solta; a **esquerda** sustenta o corpo no chão. (1) A personagem permanece atrás da cortina; (2) mão direita aproxima-se pelo lado da **ponta solta** do tecido, dedos abertos e palma sem contato; (3) antebraço direito gira e punho orienta a palma em direção à borda, com uma folga visível; (4) dedos direitos contornam a ponta pelo espaço livre e polegar fica do lado oposto; (5) polegar/indicador formam uma pequena dobra, demais dedos fecham em cascata **após** a dobra existir; (6) ombro/tronco puxam a borda lateralmente com pega travada. Em nenhum quadro os dedos saltam de um lado a outro do plano do tecido, nem o corpo emerge antes da abertura. Registrar nos arquivos de animação pivôs do antebraço/punho, ângulo de rotação, ponto da borda e distância mínima mão-tecido a cada keyframe. Esquerda/direita são anatômicas **da personagem**, independentes da inversão pela câmera; não confiar na lateralidade gerada pela imagem.

**Revisão humana de 17/11/2026:** as pranchas 01 e 02 e a leitura de avanço sobre joelhos expostos foram rejeitadas. Não usar essas duas imagens para modelagem. A nova referência primária é a gravação oficial fornecida pelo usuário, SHA-256 `6c253c43a560a68836695a2ef8d386d60d0264e19ea1770397ccfde440c95066`, com amostras em [QA da gravação](qa/codex/benihime-original-video-20261117/). O novo kit são as pranchas 04 e 05 abaixo; a 03 só serve de inspiração parcial para a mão de sutura. A Benihime fica **sempre baixa**, atrás da cortina durante a pega, com vestido inteiro apoiado e arrastando no chão; não se levanta nem mostra pernas/joelhos.

### Pranchas corrigidas

| Prancha | Uso | Limite da imagem gerada |
|---|---|---|
| [04 — silhueta baixa e cortina](referencias/benihime-entrada-2026-11-17/04-cortina-baixa-revisao.png) | Referência de altura do rosto, mãos grandes no chão, robe acumulado e escala do jogador. | A renderização põe parte do corpo **à frente** da cortina em alguns quadros. No rig real, a massa do corpo fica atrás até a abertura; mão e borda são a única exceção inicial. |
| [05 — mãos alternadas, perfil](referencias/benihime-entrada-2026-11-17/05-maos-alternadas-perfil.png) | A mão de apoio fica fixa enquanto a outra viaja; dedos pousam em sequência; tronco desliza baixo e o vestido arrasta. | A prancha esquematiza uma extensão de movimento solicitada pelo usuário, não um ciclo completo diretamente visível no corte do vídeo. Ajustar distância do passo pela escala em jogo. |
| [03 — sutura, uso parcial](referencias/benihime-entrada-2026-11-17/03-agachada-sutura.png) | Apenas elevação da mão, fio e contato com a face. | Descartar os joelhos aparentes, adereços inventados e a silhueta de criatura diferente; recobrir tudo com o vestido longo do modelo oficial. |

Na [amostragem 14–26 s](qa/codex/benihime-original-video-20261117/detalhe-14-26/contato.png) do arquivo do usuário, os quadros de 19–22 s revelam cabeça/ombros em cortes; a partir de 23 s há enquadramento frontal de Benihime muito baixa, com dois braços inclinados, mãos articuladas próximas ao piso e manto vermelho acumulado até o chão. O rosto permanece inclinado e olhos fechados. Os cortes **não provam** um ciclo inteiro mão a mão nem a sutura: são a coreografia nova pedida pelo usuário, a ser construída sem alterar essa silhueta.

Correção da decupagem abaixo: em 138–235, pega e abertura ocorrem com raiz/quadril baixos e corpo oculto; em 236–339, o avanço é pela alternância de **mãos**, deslocamento discreto da raiz e arrasto contínuo do robe, sem exibir joelhos. Em 340–559, permanece agachada para a sutura e a acomodação. Qualquer menção antiga a levantar quadril/peito ou mostrar joelhos/feet na prancha 02 está invalidada.

17/11/2026. Este trecho registra o estado inicial do estudo; o piloto de geometria no cliente e sua reprovação visual estão descritos no topo. Não houve alteração da cena Ryūjin nem validação de um novo rig no Blockbench. A frente de fumaça da caveira está com o Antigravity.

## Fontes e fidelidade

- A [chamada oficial da VIZ para a revelação animada](https://www.youtube.com/watch?v=9EiLom_R0Ds) confirma a cena de Bankai de Urahara; a [notícia do episódio 42](https://us.oricon-group.com/news/9151/) confirma a exibição. Nesta rodada consultei páginas e metadados públicos, **não extraí uma decupagem quadro a quadro do episódio**. O arrasto pelas mãos, a parada agachada e a sutura são a direção solicitada pelo usuário e devem ser comparados com a cena em vídeo antes de declarar fidelidade literal.
- [Plano anterior de rig e contratos](plano-rosto-fumaca-ryujin-e-benihime-articulada-2026-11-12.md); [câmera da cortina e pega](102-benihime-camera-pega-cortina-revelacao-2026-10-23.md). A cena atual tem 560 ticks, 28 s. Conservar essa duração no primeiro piloto; os novos quadros são **marcos propostos**, sujeitos a leitura contínua e sincronização de áudio.
- As três imagens abaixo são **geradas para estudo original**, não frames do anime nem exportações do Blockbench. Não copiar adereços, rosto, proporções ou texto inventados pela geração quando divergirem do modelo aprovado.

## Kit de imagens

| Prancha | Uso principal | Correção obrigatória antes do rig |
|---|---|---|
| [01 — cortina e mão, rejeitada](referencias/benihime-entrada-2026-11-17/01-cortina-mao.png) | Registro do erro da primeira tentativa. | Figura ereta e visível cedo demais. Não usar para o rig. |
| [02 — avanço, rejeitada](referencias/benihime-entrada-2026-11-17/02-avanco-baixo.png) | Registro do erro da primeira tentativa. | Pernas/joelhos aparentes e identidade visual divergente. Não usar para o rig. |
| [03 — parada e sutura](referencias/benihime-entrada-2026-11-17/03-agachada-sutura.png) | Relação de escala, apoio de uma mão, elevação da outra, punho/dedos e proximidade do rosto do jogador. | Adereços florais e feições gerados são hipotéticos; remover se ausentes do design aprovado. Conferir que o fio nasce de um ponto consistente e que a mão não atravessa a cabeça. |

## Decupagem de poses proposta

| Tick | Contato e peso da Benihime | Mão, cortina e rosto do jogador | Vista a produzir |
|---|---|---|---|
| 0–137 | Oculta, centro de massa atrás da cortina. | Cortina fechada; nenhuma mão visível antes do marco da cena. | Frontal e perfil do palco. |
| 138–165 | Ombro inicia o alcance, cotovelo dobra; raiz continua oculta. | Palma aproxima da borda; dedos abertos e polegar separado. | Close de mão liso e bloco, frente/¾/perfil. |
| 166–175 | Braço estabiliza sem aumentar comprimento. | Indicador e médio pegam primeiro, demais dedos fecham em cascata; polegar faz oposição. | Três keyframes da pega com borda fixa. |
| 176–235 | Tronco recua e transfere carga; tecido atrasa. | Cortina abre pelas mãos, rosto surge progressivamente; não saltar para corpo inteiro. | Frente e ¾, mesma escala/câmera. |
| 236–259 | Corpo já baixo; primeira mão alcança o chão sob o tecido contínuo. | Mão da cortina solta em sequência, sem atravessar tecido. | Perfil do apoio e ¾ do torso. |
| 260–339 | Avanço visível por **mãos alternadas**: palma esquerda fixa → direita viaja/planta → peso avança → esquerda viaja. A raiz progride pouco; joelhos/pernas permanecem cobertos pelo robe que arrasta. | Dedos abrem antes do contato, assentam em sequência e comprimem levemente; tecido/cabelo seguem com atraso. | Quatro keyframes por ciclo, frontal/¾/perfil. |
| 340–375 | Parada **agachada atrás do jogador**: uma palma sustenta o peso; vestido todo alcança o piso. | Cabeça se inclina para ver o rosto do jogador; mão livre prepara a sutura. | Frente, perfil e ¾ incluindo ambos. |
| 376–449 | Peito/ombro avançam pouco sem perder o apoio; nenhuma mudança brusca de altura. | Punho gira, indicador/polegar conduzem o fio; pontos surgem ao longo de caminho contínuo na face; dedos ajustam a tensão e relaxam. | Detalhe da mão e do rosto em três marcos, mais vista lateral para distância. |
| 450–519 | Afastamento mínimo da mão; corpo ainda em postura baixa, salvo decisão posterior de pose final. | Fio assenta, sutura é lida, mão recolhe sem cortar através da cabeça. | Frente/¾ e perfil, antes/depois. |
| 520–559 | Acomodação do robe sobre o piso, cabelos e respiração, ainda baixa. | Sutura estável, transição contínua ao acompanhamento; nenhuma segunda manifestação. | Corpo inteiro e observador. |

**Mudança frente ao plano de 12/11:** ali os ticks 376–449 eram de *levantamento* e 450–519 de fios. Aqui passam a priorizar a sutura com Benihime agachada, conforme novo pedido. Isso ainda é um alvo de direção, **não uma alteração da timeline**. Antes de produção, confrontar o tempo da fala/música e o enquadramento já implementado; se a sutura exigir outra duração, apresentar a revisão isolada.

## Rig e próxima prova

Construir primeiro um bloco cinza separado com raiz/quadril/coluna, clavículas, ombros, cotovelos, punhos, dedos em cadeias independentes, quadril/joelhos e painéis simples do robe. Três contatos são referências estáveis: borda da cortina, chão e ponto de sutura na face do jogador. Registrar posição local e momento de fixar/soltar cada um; interpolar a raiz e resolver braço/dedos sem alongamento.

Validar um clipe curto **pega → um passo completo → parada agachada → três movimentos de sutura**, a 20 ticks/s, em frente, dois ¾ e perfil. Verificar mão plantada, joelho/robe sem clipping, rosto legível, escala constante e fio contínuo. Só após a leitura aprovada detalhar texturas, cabelo e corpo. O scaffold atual de 64 elementos/zero clipes não é runtime; a próxima prova precisa de fonte editável e export reais, em ambiente isolado do Blockbench Codex/8788, sem acessar a sessão do Antigravity.

**Estado em 17/11:** kit visual preliminar produzido e primeiro QA no cliente executado; o resultado foi reprovado visualmente. Fidelidade temporal ao episódio e rig articulado no Blockbench permanecem pendentes. Ryūjin permanece a feature produtiva prioritária.
