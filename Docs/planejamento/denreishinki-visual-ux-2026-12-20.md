# Denreishinki e isca de Hollow: visual e experiência (20/12/2026)

Etapa só de design. Nada aqui muda código, dependências ou decisões `DECIDIDO`. O que precisa de aprovação está na seção 7.

Documento irmão: [design de sistema do Denreishinki](denreishinki-sistema-2026-12-20.md), com tipos de ordem, ritmo, SP, isca e co-op. Este documento segue os tipos e números de lá (provisórios) e a **ORD-1 `DECIDIDA`** (Rukia repassa as ordens desde a M1; aparelho próprio na M4). Os pontos que ainda dependem do sistema estão na seção 6.

**Ponto de partida:** A1 (ordens) e A3 (isca) aprovados em 18/12 ([referências externas](referencias-externas-e-licoes-2026-12-18.md)); diário J como Denreishinki (M14-01B); coluna "Ordens" no diário (M14-05A/C); bússola e marcadores (M14-03C); "segurar para fazer" (M14-02A); recompensa recebida no diário (M14-05B). O visual estava congelado até o arco do Substituto ficar jogável, e o Denreishinki é o primeiro item novo depois disso.

**Protótipos** (em [`denreishinki/`](denreishinki/)):

| Arquivo | O que mostra |
|---|---|
| `01-tela-ordens.png` | Coluna Ordens do diário, pintada sobre a captura real do diário |
| `02-alerta-hud.png` | Alerta no HUD sobre captura real, com as variantes em combate, construindo e sinal fraco |
| `03-aparelho.png` | Ícones 16×16, modelo GeckoLib, animação de abrir, poses de 1ª e 3ª pessoa e toque |
| `04-chegada-hollow-konso.png` | Storyboard de 6 quadros: aviso, pressão, rasgo, Hollow, uivo e Konsō |
| `05-isca-menos.png` | Storyboard de 6 quadros: isca, pulso, ondas, céu rachando, Garganta e Menos |

Os protótipos são esboços de intenção, não arte final. Toda arte, som e logo serão originais.

---

## 1. O que a obra mostra

"Confiança": **fonte** = achado em resumo de capítulo ou episódio (Bleach Wiki e similares); **memória** = lembrança da equipe, conferir no mangá antes de usar como texto do jogo. A wiki recusou leitura direta nesta sessão, então todos os números de capítulo pedem conferência.

| Elemento | O que a obra mostra | Onde | Confiança | Como usamos |
|---|---|---|---|---|
| Denreishinki: formato | Comunicador disfarçado de celular de abrir (flip); também recebe ligações | Arco do Substituto; Renji atende ligação | fonte | Aparelho de abrir, com animação de abrir e fechar |
| Como a ordem chega | Bip característico e mensagem de texto. Ichigo pede "diz que não é uma ordem" e Rukia confirma: Hollow a cinco minutos dali | Eps. iniciais (ex.: "Goodbye Parakeet…", ep. 5–6) | fonte | Três bipes e vibração; a ordem diz o **local** e **quando** |
| O que a tela mostra | Função de mapa com os Hollows da área, tipo GPS. Uma ordem mostra um parque e "meio-dia, ±15 min" | Arco do Substituto | fonte | Radar na tela do aparelho e **janela de horário** em cada ordem |
| Limite do aparelho | A Soul Society só detecta o Hollow quando ele aparece no Mundo dos Vivos atrás de almas. Rukia às vezes sente um Hollow que o aparelho não avisou | Arco do Substituto | fonte | **Sinal fraco:** o aparelho dá a área, a percepção espiritual do jogador acha o ponto |
| Quem manda | Ordens da Soul Society; o Departamento de P&D (12ª Divisão) cuida do aparelho. No pós-guerra Quincy sai um modelo tipo smartphone, com ajuda do Urahara | Geral; one-shot pós-guerra | fonte (smartphone); memória (12ª) | Remetente "Soul Society"; modelo novo como progressão distante |
| Gentei Kaijo pelo aparelho | No arco Arrancar, o time do Hitsugaya pede pelo aparelho a liberação do limitador | Arco Arrancar | memória | Fora do escopo agora; registro para o futuro |
| Distintivo de Substituto | Ukitake entrega na saída da Soul Society como licença para caçar Hollows na área. Tem **alarme de Hollow que só o dono ouve** (Ichigo leva um susto na aula). Fica invisível para humanos comuns. Separa a alma do corpo | Fim do arco Soul Society; "The Lost Agent" | fonte | Segundo aparelho do Substituto: alarme só no cliente do dono, radar curto |
| Segredo do distintivo | Ginjō revela que o distintivo também monitora e limita o portador | Caps. 470–476 (arco Fullbring) | fonte | Só gancho de história; nada no MVP |
| Isca de Hollow | Uryū espalha a isca e propõe a disputa: quem matar mais Hollows. Surgem Hollows por toda a cidade | Ep. 12; caps. ~42–45 | fonte | A3: item que chama ondas e termina no Menos |
| Céu rachando | O céu racha e os Hollows restantes vão para um ponto só | Cap. 45 | fonte | Fase "céu racha" antes do Menos |
| Menos Grande | Primeira aparição: rasga o céu (o *Kumon*, que depois se chama Garganta) e sai pela fenda. Rukia diz que é feito de centenas de Hollows | Caps. 47–48; ep. 14 | fonte | Chegada do Menos pela Garganta, com dedos afastando as bordas da fenda |
| Konsō | Golpe com o cabo da Zanpakutō na testa da alma, que deixa um selo; a alma some em luz rumo à Soul Society | Cap. 1 e arco do Substituto | memória | Ação segurada: cabo na testa, selo aceso, alma vira luz |
| Corrente do Destino | A corrente no peito da alma Plus se corrói; quando acaba, a alma vira Hollow | Arco do Substituto | memória | Urgência do resgate: a corrente encurta na tela da ordem |
| Hollow surgindo | Máscara branca, buraco no peito, uivo | Geral | memória | O Hollow comum surge de um rasgo baixo no ar (adaptação nossa; a obra não detalha) |

**Adaptação nossa:** HUD, faixa de Reiatsu, toast, marcador no mundo, pílula de combate, cartões de ordem, contador de ondas e o rasgo baixo do Hollow comum. Nada disso vem da obra.

## 2. Comparativo e o que fazer melhor

| Jogo | Como avisa e guia | Ponto fraco | Lição para nós |
|---|---|---|---|
| Block Clover (Beosti, 1.16.5) | Quadro de missões | Recompensa irrisória, grind de mob genérico (experiência do usuário) | A ordem é um acontecimento com lugar e motivo, nunca "mate 10 lobos" |
| Tensura: Reincarnated (+ addons) | Livro e menu central de quests (no addon Restricted, ~600 quests num menu só) | Vago sobre onde e como; catálogo passivo que não leva ninguém ao evento | Toda ordem diz o quê, onde e até quando, com navegação |
| BleachCraft: Rebirth | Não divulga quests nem alerta de Hollow | Sem tutorial nem história | Espaço livre: nenhum mod de Bleach achado tem ordens por celular |
| Outros mods de Bleach (Bleach Reborn, Awaken…) | Resumos sem pager nem alerta | — | Idem |
| Bleach: Brave Souls | Missões em lista; eventos com banner e notificação push (memória) | Excesso de aviso, tudo em menu | Pouco aviso, e só o que importa |
| Bleach: Rebirth of Souls | Modo história com cenas, sem mundo aberto (memória) | Não há alerta em mundo aberto | A cena de chegada (Garganta, uivo) é onde podemos ter o "momento anime" |
| Spider-Man (PS4 / Miles) | Rádio da polícia anuncia o crime e vira ícone; dá para ignorar (memória) | Vira checklist repetitivo no fim do jogo | Aviso diegético e dispensável; ignorar não pune. Variar as situações |
| Destiny 2 (eventos públicos) | Ícone e cronômetro antes de começar; de perto o evento se anuncia (memória) | — | **Janela de horário antes do evento** é a mesma ideia da obra ("meio-dia ±15 min") |
| Assassin's Creed (contratos) | Quadro e marcador (memória) | Quadro vira lista de tarefas sem alma | O cartão da ordem conta o que está acontecendo, não só o alvo |
| Monster Hunter (World / Rise) | Quadro de missões, missão de emergência, sinalizador SOS (memória) | — | Urgência com motivo e prazo claros; "pedir apoio" no co-op (pergunta S8) |

**Onde passamos à frente:**
1. **O aviso é da obra e é diegético:** bip, aparelho que treme na mão ou no cinto, o alarme do distintivo que só o dono ouve. Nenhum concorrente tem.
2. **Tempo e lugar com sentido:** janela de horário e sinal que se refina pela própria Reiatsu. Ir até o local vira parte do jogo, não um ponto no mapa.
3. **Respeito ao que o jogador está fazendo:** em combate ou construindo, o aviso espera.
4. **Chegada cinematográfica curta:** rasgo, máscara, uivo; Garganta para o Menos. Com 30 a 40 s do aviso ao fim, cada ordem tem um "momento".
5. **Fechamento no lugar certo:** Konsō com ação segurada e recompensa no diário, sem item caindo no chão.

## 3. Design dos seis itens

### 3.1. O aparelho (`03-aparelho.png`)

| Peça | Proposta |
|---|---|
| Ícone 16×16 | Flip fechado, cinza-escuro, telinha externa azul, cordão vermelho com borla. Três quadros: fechado, tocando (tela vermelha e ondas) e aberto |
| Modelo na mão | GeckoLib (`GeoItem`), 2 ossos (tampa e base). Tela com radar e quatro linhas de cor: classe (vermelho), local e janela (azul), recompensa (dourado) |
| Abrir e consultar | Segurar o uso: tampa abre em 8 quadros (~0,4 s), estalo curto, tela acende do centro para fora. Soltar fecha com estalo grave. J abre o diário direto na ordem |
| 1ª pessoa | A câmera não muda. O braço leva o aparelho ao canto da tela; a tela do item mostra a ordem atual (textura dinâmica é opcional, ver D4) |
| 3ª pessoa | Consulta: braço direito dobrado à altura do rosto (playerAnimator). Fechado, o aparelho fica no cinto (camada de render, sem ocupar a mão) |
| Toque | Três bipes (0,00 / 0,18 / 0,36 s), item treme 1 px, ondas azuis no cinto ou na mão; outros jogadores veem as ondas e ouvem o bipe baixo |
| Distintivo | Placa de madeira com máscara entalhada e cordão dourado (desenho nosso, não o da obra). O alarme é som **só do cliente do dono**, não posicional, como na obra |

### 3.2. A tela das ordens (`01-tela-ordens.png`)

Base: `gui_layouts/journal.json` e `JournalScreen`, que já têm a entrada "Ordens" na coluna esquerda e o texto de lista vazia.

| Coluna | Conteúdo |
|---|---|
| Esquerda | Arcos, Zanpakutō e **Ordens**, com um número de ordens ativas no botão |
| Centro | Cartões de ordem (os mesmos 5 slots de linha do layout), ordenados por urgência. Cada um tem ícone da classe, nome, local e uma etiqueta: **AGORA 1:30** (vermelho), **EM 0:40** (âmbar), **RECEBER** (chama dourada, como nas missões) ou **PERDIDA** (cinza) |
| Direita | Sobre o pergaminho, uma **tela do aparelho** (moldura escura): radar com você, o leque do sinal e o Hollow. Abaixo, os campos Classe, Local, Janela, Sinal (fixado ou fraco), Alma em risco (só em resgate, com a Corrente do Destino encurtando) e Recompensa. Botões Acompanhar e Receber, iguais aos das missões |

Regras de tela: a ordem não entra na linha do tempo (M14-05C); a lista vazia mantém o texto atual; oferta perdida fica cinza com a etiqueta **PERDIDA**, sem punição, e some no dia seguinte do jogo; o número no botão Ordens só conta ordens ativas. Na aba Ordens, o botão de baixo do diário vira **Pedir ordem**, com a espera (ORD-2; só depois da M4, com o aparelho próprio). Abaixo da lista, o **relatório da Soul Society** (contagem por tipo e selos) do doc. de sistema.

### 3.3. O alerta no mundo (`02-alerta-hud.png`)

| Elemento | Proposta |
|---|---|
| Toast | Topo, no centro, entre o painel de status e as missões aceitas. Ícone do aparelho tremendo, "ORDEM · classe", local e distância, janela, e as teclas `[J] diário` e `[G] acompanhar`. Dura 6 s, com barra de tempo, e depois vira a **pílula** "● Ordem" na borda |
| Faixa de Reiatsu | Abaixo do toast: faixa de direção (O–N–L). Missão acompanhada em dourado (já existe, M14-03C) e ordem em vermelho pulsando, com a distância. Pulsa mais rápido quando perto |
| Sinal fraco | A ordem dá uma área (~40 blocos no doc. de sistema). A faixa mostra um **leque** com "área ~40 blocos". Perto do local, a faixa pulsa mais rápido (o "quente e frio" do sistema) e a percepção (M06-11F a H) estreita o leque até virar ponto |
| Marcador no mundo | Losango vermelho com a distância sobre o local (M14-03C), e partículas escuras subindo do chão, visíveis de longe |
| Painel de missões | Se a ordem for acompanhada, ela ocupa o painel "rastreada" com a mesma bússola do NPC |

| Situação | O que acontece |
|---|---|
| Explorando | Bipe, vibração e toast completo. Se nenhuma missão estiver acompanhada, a ordem entra sozinha na faixa (ver D2) |
| Em combate | Sem toast e sem bipe: um pulso de vibração e a pílula. O toast completo aparece 3 s depois do fim da luta |
| Construindo, menu aberto ou "não perturbe" (ORD-2) | Só o ícone do aparelho tremendo acima da hotbar, sem bipe. A ordem vai para o diário; o toast vem após 5 s sem colocar blocos, ao fechar o menu ou nunca, se o "não perturbe" estiver ligado |
| Em cena ou diálogo | Nada aparece; o aviso entra na fila e vem depois |
| Várias ordens | Uma de cada vez, a mais urgente primeiro; as outras só somam no número da pílula |

### 3.4. A chegada e a resolução (`04-chegada-hollow-konso.png`)

| Fase | Tempo | Visual e som |
|---|---|---|
| Chegada ao local | T−30 s | Partículas escuras e zumbido grave crescendo |
| Pressão | T−5 s | Vinheta roxa leve; a faixa de Reiatsu vira ponto; quem tem percepção alta sente antes |
| Rasgo | T−1 s | Linhas brancas finas a 3–4 blocos do chão, som de vidro trincando |
| O Hollow atravessa | T0 | Fenda escura; a máscara aparece primeiro, o corpo em ~1 s. Toast curto "Hollow apareceu" |
| Uivo | T0+1 s | Anel de choque, tremor de câmera de 0,3 s (desligável) e barra de vida do alvo no topo (roadmap 1.10) |
| Konsō (resgate) | após a luta | Ação segurada (M14-02A): cabo na testa, selo azul aceso, a alma vira luz e sobe, uma borboleta escura passa |
| Fim | — | Toast dourado "Ordem concluída · diário"; o cartão ganha a chama de RECEBER (M14-05B) |

Variações por tipo (tipos do doc. de sistema):

| Tipo | O que muda na chegada |
|---|---|
| Purificação | A sequência acima, com um Hollow |
| Resgate de alma Plus | A Plus aparece antes, com a corrente no peito brilhando e encurtando; o Hollow ronda. Se a corrente acabar, a Plus racha e vira Hollow com o mesmo uivo (ORD-4), e a ordem continua |
| Matilha | Dois a cinco rasgos em volta do ponto de interesse, um contador "Hollows 0/4" no toast e setas na borda para os que estão fora da tela |
| Hollow em fuga | Ferido, ele corre e deixa rastro de partículas escuras; a faixa de Reiatsu segue o rastro e a barra do alvo mostra "fugindo" |
| Já resolvida | Ao chegar, um Shinigami NPC guarda a espada perto de partículas se apagando; fala curta e toast "Ordem já resolvida" |

### 3.5. A isca de Hollow, A3 (`05-isca-menos.png`)

| Peça | Proposta |
|---|---|
| Objeto | Pílula ou disco pequeno, vermelho-escuro, com brilho pulsando no inventário. Ícone 16×16 e modelo simples |
| Uso | Segurar 1,5 s para esmagar (anel de progresso). Na primeira vez, uma confirmação diz que a isca atrai Hollows num raio de ~24 blocos por ~60 s (números do doc. de sistema) |
| Aviso de perigo | Barra vermelha "PERIGO · abates 7 · 0:31" no topo; anéis vermelhos saindo a cada 3 s; o aparelho toca sem parar enquanto a isca dura |
| Ondas | Hollows chegam de várias direções, com setas na borda da tela. O placar de abates sobe e a onda fica mais forte (risco crescente) |
| Céu racha | Do Normal para cima, pode vir um Menos (ORD-6). Rachaduras no céu, os Hollows param e olham para cima (cap. 45), a música cai e um som grave cresce. São os ~10 s para fugir do doc. de sistema |
| Garganta | Fenda negra no céu, dedos enormes afastando as bordas (cap. 47). Tremor leve contínuo e aviso "Menos Grande" |
| Menos | Silhueta escura, enorme (×6 do jogador), máscara branca com desenho nosso e barra de chefe no topo. Ao vencer, a isca fica gasta |

### 3.6. Progressão do aparelho

A ORD-1 (`DECIDIDA`) define o caminho do Substituto; o visual acompanha cada degrau.

| Degrau | Quando | Visual e experiência | Base na obra |
|---|---|---|---|
| 1. Ordens pela Rukia | Desde a M1 | Toast com o retrato da Rukia e "<nome do jogador>, uma ordem!" (o personagem é original; a Rukia usa o nome do jogador); o diário já usa a pele de Denreishinki. Sem Pedir ordem nem radar | Rukia recebe as ordens |
| 2. Denreishinki recondicionado | M4 (Urahara) | Item na mão, com modelo, toque e animação; radar na tela das ordens e botão Pedir ordem. Visual mais gasto que o padrão (fita na tampa, risco na tela) | Equipamento padrão; a loja do Urahara como apoio |
| 3. Distintivo de Substituto | Fim da era 02 | Placa de madeira; **alarme só do dono** quando um Hollow surge perto (radar curto) | Alarme do distintivo |
| Raça Shinigami | Desde o início | Aparelho próprio, padrão, sem degrau 1 | Equipamento padrão |
| Modelo novo (cosmético) | Bem depois | Tela maior, só visual | Modelo tipo smartphone pós-guerra |

## 4. Ferramentas propostas

GPL-3.0 aceita MIT e LGPL. ARR e licenças NC não entram no pacote.

| Ferramenta | Para quê | 1.20.1 Forge | Licença | Peso e risco | Proposta |
|---|---|---|---|---|---|
| GeckoLib (já usa) | Modelo e animação do aparelho, do distintivo e do Menos | Sim | MIT | Nenhum novo | **Usar** |
| playerAnimator (já usa) | Poses de consulta e de Konsō | Sim | MIT | Nenhum novo | **Usar** |
| Partículas e sons próprios (vanilla) | Rasgo, partículas escuras, anéis, alma subindo | — | Nossa | Trabalho de arte; sem dependência | **Usar** |
| Evento de câmera do Forge | Tremor de câmera do uivo e da Garganta | — | — | Pouco código; precisa de opção para desligar | **Usar** |
| Lodestone | Partículas com brilho e formas melhores (fenda, anéis) | Sim (1.20.1-1.6.4) | LGPL-3.0 | Dependência obrigatória; compatibilidade com Oculus não testada | Depois, só se as próprias não bastarem |
| AAA Particles | Efeitos prontos estilo Effekseer | Sim (2.x) | MIT | 2.x quebrou compatibilidade com 1.x; Oculus não confirmado | Avaliar num protótipo |
| JourneyMap (API) | Marcador da ordem no mapa de quem usa JourneyMap | Sim | ARR (API à parte) | Só integração opcional, sem exigir | Depois, opcional |
| Photon (LDLib) | Editor de efeitos | Sim | Licença própria, possivelmente NC | Pode impedir distribuição | **Não usar** |
| Veil (FoundryMC) | Shaders e pós-processamento | Não confirmado | LGPL-3.0 | Mexe no render | Não agora |
| ModernUI | Interface | Sim (linha encerrada) | LGPL-3.0 | Troca o visual inteiro do jogo | Não usar |

Ferramentas de produção (fora do jogo): sons originais sintetizados (bipes, estalos, uivo) e a captura automática do diário (`-PjournalQa`) para conferir cada tela.

**Ponto de partida no código** (levantamento da sessão principal, 20/12):

| Peça do design | Reaproveita | Trabalho novo |
|---|---|---|
| Toast e pílula | `StoryToastManager` (toasts de história) | Variante "ordem" com ícone que treme, barra de tempo e fila (combate, construção) |
| Faixa de Reiatsu e marcador | `TrackedQuestHud` (distância e bússola) | Modo área ("quente e frio") e o leque |
| Tela das ordens | Layout JSON (image, text, rect, button, bar, entity; repeat, visible_if, state_if) e `QuestTimeline.ORDERS_ID` | Tela do aparelho com o radar (desenho próprio ou elemento novo) |
| Aparelho na mão | GeckoLib e playerAnimator no projeto | Primeiro item com modelo GeckoLib na mão: renderizador de item novo |
| Rasgo, anéis, alma subindo | Só existem as pétalas da Senbonzakura | Tipos de partícula próprios |
| Avisos de erro ou recusa | `ActionFeedbackS2C` (chat e aviso no diário) | Nenhum: a ordem não usa esse canal |

## 5. Ordem de produção sugerida

1. Toast, pílula e faixa de Reiatsu no HUD (usa a bússola que já existe).
2. Coluna Ordens no diário com a tela do aparelho.
3. Ícone, modelo e animações do aparelho; sons.
4. Sequência de chegada do Hollow comum e Konsō.
5. Isca, ondas, céu rachando, Garganta e Menos.
6. Distintivo de Substituto e radar curto.

## 6. Perguntas para o design de sistema

O [doc. de sistema](denreishinki-sistema-2026-12-20.md) já responde tipos, ritmo, SP, isca e dificuldade. Sobram estas, que mudam o visual:

| # | Pergunta | Por que o visual depende |
|---|---|---|
| S1 | A janela da ordem aparece no relógio do jogo ("até 13:30") ou como cronômetro ("1:30")? | Texto do toast e do cartão. A obra usa hora ("meio-dia ±15 min") |
| S2 | O "não perturbe" (ORD-2) liga à mão, no diário, ou também sozinho ao detectar construção? | Se o HUD precisa do estado "construindo" automático |
| S3 | O radar curto do distintivo cria ordens novas ou só avisa Hollows que já existem? | Diferença entre alarme e toast |
| S4 | Co-op: haverá "pedir apoio" (como o SOS do Monster Hunter) e os aliados veem a ordem do outro no HUD? | Botão no cartão e marcador para aliados |
| S5 | A isca pode danificar construções? Há regra para servidor (griefing)? | Texto da confirmação |
| S6 | Resgate no Pacífico: a Plus aparece sem Hollow? | Se a sequência de chegada tem versão sem luta |
| S7 | Cada Shinigami NPC da ordem "já resolvida" tem fala e aparência própria? | Quantos modelos e retratos são necessários |

## 7. Decisões para o usuário

**`DECIDIDO` em 20/12/2026:** o usuário aprovou D1–D5 com as recomendações (A em todas). As perguntas S1–S7 foram respondidas no [doc. de sistema](denreishinki-sistema-2026-12-20.md), seção 4.1.

| # | Decisão | Opções | Recomendação |
|---|---|---|---|
| D1 | Como a ordem chega | A. Bipe, vibração e toast de 6 s que vira pílula, adiado em combate e construção · B. Tela cheia ao chegar · C. Só som e a pílula | **A**: avisa sem interromper, como o rádio do Spider-Man |
| D2 | Precisão do local | A. Área primeiro, a percepção acha o ponto (sinal fraco, base na obra; já é a linha do doc. de sistema) · B. Ponto exato sempre | **A**: transforma o caminho em jogo e usa a percepção espiritual |
| D3 | Acompanhar sozinha | A. Ordem entra na bússola só se nada estiver acompanhado · B. Sempre substitui · C. Nunca, só com G | **A**: não atropela a missão da história |
| D4 | Pele do diário | A. Pergaminho com a tela do aparelho só na aba Ordens · B. Diário inteiro emoldurado como aparelho | **A**: menos arte nova e não mexe no que já está aprovado |
| D5 | Ferramentas | A. Só o que já existe (GeckoLib, playerAnimator, partículas e sons próprios) · B. Adicionar Lodestone já | **A**; Lodestone só se faltar algo no protótipo |

## Fontes

- Bleach Wiki: [Goodbye Parakeet, Goodnite My Sista](https://bleach.fandom.com/wiki/GOODBYE_PARAKEET,_GOODNITE_MY_SISTA), [The Death and the Strawberry](https://bleach.fandom.com/wiki/THE_DEATH_AND_THE_STRAWBERRY_(Volume_1)), [Rukia Kuchiki](https://bleach.fandom.com/wiki/Rukia_Kuchiki), [Ichigo Kurosaki](https://bleach.fandom.com/wiki/Ichigo_Kurosaki), [The Lost Agent](https://bleach.fandom.com/wiki/The_Lost_Agent), [Shinigami](https://bleach.fandom.com/wiki/Shinigami); [Denreishinki (Naruto-Bleach wiki)](https://naruto-bleach.fandom.com/wiki/Denreishinki)
- Capítulos 45, 47 e 48: [daddyjim.ai cap. 47](https://daddyjim.ai/bleach/manga-chapter/047-Back-to-Back-Tearing-Sky), [cap. 48](https://daddyjim.ai/bleach/manga-chapter/048), [cap. 45](https://daddyjim.ai/bleach/manga-chapter/045-Point-of-Purpose); ep. 12 em [TheTVDB](https://thetvdb.com/series/bleach/episodes/155084)
- Ferramentas: [Lodestone](https://www.curseforge.com/minecraft/mc-mods/lodestone), [AAA Particles](https://modrinth.com/mod/aaa-particles/version/svild8SE), [Photon](https://www.curseforge.com/minecraft/mc-mods/photon), [Veil](https://github.com/FoundryMC/Veil), [ModernUI](https://github.com/BloCamLimb/ModernUI-MC), [JourneyMap](https://modrinth.com/mod/journeymap/version/1.20.1-6.0.0-beta.5+forge)
- Concorrência: [Tensura Restricted](https://www.curseforge.com/minecraft/mc-mods/tensura-restricted), [Bleach Reborn](https://www.curseforge.com/minecraft/mc-mods/bleach-reborn/files/5958911) e as fontes já listadas em [referências externas](referencias-externas-e-licoes-2026-12-18.md). O que vem marcado "memória" no comparativo não foi conferido nesta sessão.
