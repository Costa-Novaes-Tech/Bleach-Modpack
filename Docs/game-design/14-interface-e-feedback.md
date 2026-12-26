# M14 — Interface e feedback

## 1. Estado do módulo

| Campo | Estado em 18/12/2026 |
|---|---|
| Estado | `EM ESPECIFICAÇÃO` (aberto agora) |
| Responsável pela decisão | Equipe do Bleach Mod |
| Motivo da abertura | Fase 1.2 do [diagnóstico de 18/12/2026](../planejamento/diagnostico-e-direcao-2026-12-18.md). Por volta de 170 regras de outros módulos deixam para o M14 "comando, feedback e apresentação", e nada disso tinha dono |
| Decisões recebidas | M14-01A (opção D, postura), B, C e D e M14-02A a D e M14-03A a C `DECIDIDOS` em 18/12/2026, incluindo a lista de preparos. M14-04A e B (contato interior por raça e personalização) `DECIDIDOS` em 19/12/2026, só especificação; M14-04C (carrossel da escolha da Zanpakutō) para a etapa de design. M14-05A a F (linha de missões e dificuldade de missão) `DECIDIDOS` em 19/12/2026. M14-01A revisa o M06-01E/F (nota REV-CMB-01 no M06) |
| Congelamento visual *(acabou em 24/12/2026)* | HUD e telas são necessários para o arco Substituto ser jogável, então ficam **dentro** do escopo permitido. Efeitos, modelos e cinemáticas continuam congelados |
| Realização | Somente documentação |

## 2. Objetivo

Fazer o jogo **se explicar sozinho**. O jogador precisa saber, sem wiki nem vídeo:
- o que pode fazer agora e por que algo foi recusado;
- o que falta para a próxima conquista;
- quanto custa e o que acontece se der errado.

Também define os comandos: quais teclas fazem o quê, e como isso convive com o Minecraft comum.

## 3. Fantasia do jogador

Sentir que carrega um Denreishinki, um diário de Shinigami, a voz da própria Zanpakutō: algo que acompanha a jornada e responde dúvidas. Entrar em combate e ter as técnicas na mão, como numa luta de anime, sem perder o inventário. Ver o próprio caminho desenhado: o que já conquistou, o que está ao alcance e o que ainda está trancado.

## 4. Base canônica

- **Denreishinki** (telefone espiritual): ordens de Hollow, mensagens da Soul Society. Já aprovado como frente A1 (ordens).
- **Espírito da Zanpakutō**: diálogo interior, que ensina o nome e a liberação. Base do M07-02A.
- **Percepção espiritual** (M06-11F a H): leitura de Reiatsu como informação.

O resto deste módulo é **adaptação de game design**: HUD, telas, teclas e tutoriais não vêm da obra.

## 5. Adaptação para Minecraft

- O Minecraft já ocupa muitas teclas: movimento, inventário, hotbar 1–9, F3 e outras. Cada tecla nova precisa ser remapeável e não pode quebrar o uso comum fora do combate.
- O jogo é aberto e multiplayer. A interface não pode pausar o mundo, e outros jogadores precisam conseguir **ler** o que está acontecendo (observadores).
- O modpack usa shaders (Oculus e Photon). O HUD precisa continuar legível em qualquer iluminação.

## 6. Escopo

| Pertence ao M14 | Não pertence |
|---|---|
| HUD (recursos, forma, técnicas, missão acompanhada) | Autoridade do servidor, persistência (M16) |
| Comandos e teclas, Modo Combate e Combat Hotbar | Regras de combate e custos (M05, M06, M07) |
| Diário: missões, caminho (A2), guia, ordens (A1) | Conteúdo das missões (M12, M13) |
| Diálogos com NPC e telas de serviço/mentor | Quem ensina o quê (M08) |
| Tutoriais e dicas de primeira vez | Calibração de números (M15) |
| Feedback de recusa, risco, perda e recuperação | |
| Leitura por observadores no multiplayer (com M15) | |
| Acessibilidade e configurações de interface | |

## 7. Modelo conceitual

```text
Evento de jogo (servidor)
   ↓
Estado do personagem (o que tem, o que pode, o que falta)
   ↓
Camadas de apresentação
   ├─ HUD sempre visível (recursos, forma, técnicas, missão)
   ├─ Sinais do momento (recusa, preparo, perigo, conquista)
   ├─ Diário (missões · caminho · guia · ordens)
   └─ Diálogo/serviço com NPC
```

**Estados de uma capacidade**, todos visíveis no caminho (exigido pelo M06):

| Estado | Significado | Exemplo |
|---|---|---|
| Trancada | Ainda não há contexto ou conquista | Bankai antes da era 05 |
| Visível com requisito | Sabe-se que existe e o que falta | Shikai: falta vínculo e prova |
| Disponível para compra | Requisitos cumpridos, falta SP | Técnica do slot 2 com Mastery 20 |
| Adquirida | Comprada; Mastery cresce pela prática | |
| Temporariamente incompatível | Tem, mas não pode usar agora | Técnica de Bankai fora da Bankai |
| Incorporada | Refinamento que já faz parte do personagem | |

## 8. Regras principais

- **R1 — Nenhuma recusa muda.** Toda ação recusada diz o motivo em uma linha: falta de Energia, falta de requisito, forma errada, arma não empunhada.
- **R2 — Custo e risco antes do compromisso.** Antes de comprar ou iniciar algo com risco (prova, sacrifício como Letzt Stil e Mugetsu, troca de Zanpakutō), o jogador vê o custo e a consequência.
- **R3 — O jogo se explica sozinho.** Tudo o que é preciso para avançar está no jogo: no guia, no caminho ou na fala de um NPC.
- **R4 — Teclas remapeáveis**, sem roubar uso comum fora do combate.
- **R5 — O servidor decide; a interface mostra.** Nenhum estado existe só no cliente.

## 9. Integrações

| Módulo | O que entra no M14 | O que o M14 devolve |
|---|---|---|
| M05 | SP, atributos, Energia, Stamina, Vida | Barras, compra de atributos |
| M06 | Combat Hotbar (M06-01D a H), estados de técnica, percepção | Comandos, sinais de preparo e recusa |
| M07 | Formas, preparo, manutenção, perda e recuperação | Roda de formas, avisos de risco e perda |
| M08 | Mentores e serviços | Telas de diálogo e serviço |
| M10 | Lugares e rotas | Orientação de local (M10b) |
| M12/M13 | Missões, objetivos e início pelo painel | Diário e missão acompanhada no HUD |
| M15 | Party e observadores | O que os outros jogadores veem |
| Planejamento 18/12 | A1 (ordens do Denreishinki), A2 (tela de caminho), A3 (isca Hollow), A4 (técnicas reveladas por feitos), "segure para fazer", guia | Onde cada um aparece |

## 10. Conteúdo e cobertura

### 10.1. O que já existe no código

| Peça | Tecla | Estado |
|---|---|---|
| HUD de Reiatsu, Zanpakutō, Quincy, dano, guarda | — | Existe |
| Missão acompanhada no HUD (`TrackedQuestHud`) e toasts de história | — | Existe |
| Diário (`JournalScreen`): missões, objetivos, recompensas | J | Existe |
| Tela de NPC/missão (`NpcQuestScreen`) e do mentor de Shunpo | interação | Existe |
| Tela de status (`StatusScreen`): SP, BP, formas e Mastery | K | Existe, mas só lista |
| Roda de formas (`FormWheelScreen`) | Z | Existe |
| Técnicas: 4 slots que mudam com a forma | H, N, B, C | Existe; passa para 1–4 em postura (PC-10) |
| Guarda, esquiva, carregar Reiatsu, trocar forma, descer | X, Alt, R, G, V | Existe |
| Criação de personagem e confirmação de raça | — | Existe |
| Modo Combate e Combat Hotbar de 9 slots (M06-01E/F) | — | **Não existe** |
| Tela de caminho (A2), guia, ordens do Denreishinki | — | **Não existe** |

### 10.2. Divergência principal

O M06 decidiu **Modo Combate com a hotbar trocada por 9 técnicas nas teclas 1–9**. O código usa **4 teclas soltas (H, N, B, C)**, e o conjunto muda conforme a forma (selada, Shikai, Bankai). Isso é a decisão M14-01A.

### 10.3. Amostra mínima para validar (fatia vertical, arco Substituto)

1. Missão acompanhada no HUD, do início pelo NPC até a conclusão.
2. Recusa explicada em pelo menos 3 casos: sem Energia, sem requisito, arma errada.
3. Tela de caminho mostrando o Shunpo do começo ao fim: Yoruichi → esquivas → compra → Mastery.
4. Primeira escolha de Zanpakutō com custo e consequência visíveis.
5. Combate com as técnicas da Benihime ou da Senbonzakura pelo esquema escolhido em M14-01A.
6. Dicas de primeira vez nos momentos em que o jogador encontra algo novo.

## 11. Visão completa

- Interface diegética por raça: Denreishinki (Shinigami), instinto (Hollow), Cruz e registros (Quincy), o próprio objeto (Fullbringer).
- Voz do espírito da Zanpakutō como guia que comenta a evolução, inspirada no Grande Sábio do Tensura.
- Mapa de Karakura e da Soul Society com locais visitados (M10-03D/E).
- Painel da party no co-op.

## 12. Decisões abertas — primeiro bloco

### M14-01A — Modo Combate e técnicas

| Opção | Como funciona | Custo e risco |
|---|---|---|
| A. Seguir o M06 à risca | Modo Combate liga a Combat Hotbar; teclas 1–9 viram técnicas livremente atribuídas | Refazer todo o input atual. Atribuir 9 técnicas à mão dá trabalho, e o conjunto não muda sozinho com a forma |
| B. Revisar o M06 para o código | Sem Modo Combate; 4 teclas soltas por forma | Quatro teclas espalhadas pelo teclado (H, N, B, C). Não sobra lugar para Kidō, Hakuda e técnicas raciais |
| C. Híbrido | Modo Combate liga a Combat Hotbar de 9 slots. **1–4 = técnicas da Zanpakutō na forma ativa**, que trocam sozinhas na Shikai e na Bankai. **5–9 = técnicas livres** escolhidas pelo jogador (Kidō, Hakuda, Hohō, técnicas raciais) | Cumpre o M06-01E/F e aproveita a estrutura de 4 slots por forma do código. Precisa da tecla de ligar o Modo Combate |

**Resposta do usuário em 18/12/2026:** "Tirando o que existe e o que é planejado, como acredita que seria a forma correta de ocorrer?" A proposta abaixo responde a essa pergunta.

#### Opção D — Postura define o kit (proposta feita do zero, recomendada)

Princípios:
1. **Ergonomia.** Com a mão em WASD, alcançam-se 1–4, Q, E, R, F, G, Z, X, C, V, Shift, Ctrl, Alt e os botões laterais do mouse. As teclas 6–9, e também H, N e B do código atual, obrigam a tirar a mão do movimento no meio da luta.
2. **Poucas técnicas ativas.** Na obra, cada lutador usa poucas técnicas por forma. Quatro de cada vez é o que dá para lembrar e usar sob pressão.
3. **A forma muda o kit.** Liberar a Shikai muda tudo, então as teclas devem trocar sozinhas.
4. **O gesto liga o combate.** Sacar a arma já é o sinal de luta. Não é preciso uma tecla só para ligar o modo.

| Postura | Como entra | Teclas 1–4 |
|---|---|---|
| **Espada empunhada** (Zanjutsu) | Sacar a Zanpakutō | As 4 técnicas da forma ativa (selada, Shikai, Bankai), trocando sozinhas |
| **Mãos livres em guarda** (Hakuda) | Guardar a espada e erguer os punhos | As 4 técnicas de Hakuda adquiridas |
| **Fora de combate** | Guardar tudo | Hotbar comum do Minecraft, com inventário intacto (M06-01E) |

Os outros comandos ficam fixos e valem em qualquer postura de combate:

| Comando | Proposta | Base |
|---|---|---|
| **Kidō** | Tecla própria. Tocar lança o feitiço selecionado sem encantamento: mais rápido e mais fraco. Segurar recita o encantamento: mais lento e mais forte. Segurar um pouco mais abre uma roda pequena com os feitiços preparados na tela de caminho | Na obra, recitar fortalece o Kidō e omitir o encantamento (Eishōhaki) enfraquece. O estilo Kidō (D1) define quais números o jogador consegue usar |
| **Shunpo** e mobilidade racial | Esquiva (Alt) com a capacidade adquirida | M06-01G |
| **Liberar ou selar a forma** | Segurar G (preparo do M07) | M07-02, M07-03 |
| **Guarda** | X | Código atual |

**Outras raças**, mesma lógica com outro gesto:
- **Quincy:** materializar o arco liga a postura, e 1–4 são técnicas Quincy.
- **Fullbringer:** ativar o objeto.
- **Hollow:** postura de caça. Como o corpo é a arma, uma tecla de postura substitui o "sacar".

**Comparação com o M06-01E/F:** mantém a substituição visual da hotbar e o inventário intacto, mas troca **9 slots livres** por **4 slots por postura e forma**, mais o Kidō com tecla própria. O M06-01F diz que o número 9 só seria revisto "caso prototipagem ou playtests revelem um problema real". O protótipo atual já usa 4 por forma, e as teclas 6–9 são difíceis de alcançar durante o movimento. Adotar a opção D **revisa uma regra `DECIDIDO`** e só vale com aprovação explícita.

**Custo:** o jogador perde a liberdade de montar a própria barra com 9 técnicas. Em troca, escolhe quais Kidō preparar e quais técnicas de Hakuda comprar.

**`DECIDIDO` em 18/12/2026:** opção D, "Adotar a postura". Revisa o M06-01E/F; registrado no M06 como **REV-CMB-01**. Detalhes ainda abertos para a ficha: tecla e gesto de erguer os punhos, tecla do Kidō, quantos Kidō cabem na roda e a postura de caça do Hollow.

**Detalhes `DECIDIDOS` em 22/12/2026** (ficha: [postura de combate](../planejamento/postura-combate-2026-12-22.md), PC-1 a PC-16):

| Ponto aberto | Decisão |
|---|---|
| Gesto e tecla dos punhos (PC-2) | **C:** tocar saca e guarda; segurar ergue os punhos |
| Tecla do Kidō (PC-7) | **F**, só em postura; fora dela continua trocando de mão |
| Kidō na roda (PC-8) | **Seis** |
| Postura de caça do Hollow (PC-16) | A mesma tecla **C** |

**Revisão da roda (PC-8):** a tabela acima dizia que segurar um pouco mais abriria a roda. Como segurar já recita, a roda passa a abrir com **F + roda do mouse**; girar cancela a recitação sem custo, e soltar só seleciona. As teclas 5–9 em postura estão no M06 (REV-CMB-02).

### M14-01B — Onde fica o guia

| Opção | Como funciona |
|---|---|
| **A. Diário único com "pele" por raça (recomendado)** | O diário (J) vira o centro: Missões · Caminho · Guia · Ordens. Para Shinigami e Substituto ele é o Denreishinki; as outras raças ganham uma versão própria depois. O guia é um códice que se preenche conforme o jogador encontra coisas, com a seção "o que fazer agora" |
| B. Guia com voz própria | Um personagem (espírito da Zanpakutō, Kon, Urahara) responde dúvidas. Mais memorável, mas exige muito texto e não serve para todas as raças desde o começo |
| C. Só dicas soltas | Mensagens curtas na tela, sem lugar para reler. Mais barato, mas repete o problema do Tensura |

A voz do espírito (B) pode vir depois, por cima do A.

**`DECIDIDO` em 18/12/2026:** opção A, "Diário com pele".

### M14-01C — Tela de caminho (A2) e tela de status

| Opção | Como funciona |
|---|---|
| **A. Juntar (recomendado)** | A tela de status (K) vira a tela de caminho: atributos, SP, formas e técnicas com os estados da seção 7 e o botão "acompanhar" no HUD. Abre por K e também pela aba Caminho do diário |
| B. Separar | Status continua listando números, e o caminho é outra tela. Duas telas para a mesma pergunta: "como fico mais forte?" |

**`DECIDIDO` em 18/12/2026:** opção A, "Juntar".

### M14-01D — Como ensinar

| Opção | Como funciona |
|---|---|
| **A. Campanha + dica de primeira vez (recomendado)** | As missões já ensinam o básico (Rukia em MAIN-SUB-01, Urahara no treino). Quando algo acontece pela primeira vez (primeira recusa por Energia, primeiro Hollow devorável, primeira técnica disponível), aparece uma dica curta, que fica guardada no guia |
| B. Missões de tutorial separadas | Um prólogo só de ensino antes da história. Mais controle, mas atrasa a ação; o usuário já pediu para ir direto à ação no M13 |
| C. Só o guia | O jogador procura sozinho. Pouca ajuda no momento em que precisa |

**`DECIDIDO` em 18/12/2026:** opção A, "Campanha + dica de primeira vez".

## 12B. Segundo bloco — decidido em 18/12/2026

### M14-02A — Segurar para fazer, dentro e fora da luta

**Resposta do usuário:** "Ações deliberadas mas em luta também existe no anime, tem certas habilidades que requerem preparação para realizar, ai seria o caso de relacionar quais seriam e como aplicar isso. As habilidades e ações irão ter animações cinematográficas quando necessário, principalmente habilidades, para as ações como devorar por exemplo não precisa de animação cinematográfica, basta uma animação a depender da forma do Hollow."

**Estado:** `DECIDIDO`. A direção e a lista de tipos e exemplos foram aprovadas em 18/12/2026 ("Aprovar a lista"). Cada ficha de técnica ainda confirma o próprio tipo e os tempos.

#### Fora da luta: ações deliberadas

Segurar a tecla mostra um anel de progresso, e o corpo faz uma animação **sem cinemática**. Ser atacado, sair do lugar ou soltar a tecla cancela a tentativa. Conquistas já feitas não se perdem (M07-05J).

| Ação | Animação |
|---|---|
| Konsō (enviar alma) | Toque com o cabo da espada |
| Jinzen (meditação com a Zanpakutō) | Sentado na postura escolhida pelo jogador (M14-04B); detalhes e equivalentes das outras raças no M14-04A |
| Devoração Hollow | **Muda conforme a forma do Hollow** (Gillian, Adjuchas, Vasto Lorde, Arrancar) |
| Forja e reposição com Ōetsu, execuções de Asauchi (M11-06) | Bancada |
| Preparar tubos de Gintō (M06-09S) | Mãos |
| Comer e beber | Animação comum do humanoide |

#### Em luta: três tipos de preparo

Regras que já existem e continuam valendo:
- **M06-02S e M06 §47:** dano isolado **não** interrompe sozinho; só um controle apropriado interrompe.
- **M06-08K:** para guardar ou esquivar, o jogador cancela a carga e cumpre a recuperação.
- **M07-02E e 03E:** o preparo da liberação pode ser cancelado para reagir.

A proposta é usar essas regras como padrão para todo preparo em luta, salvo quando a ficha da técnica disser outra coisa.

| Tipo | Como funciona | Exemplos (base na obra) |
|---|---|---|
| **1. Carga** | Segura e solta quando quiser. Mais tempo dá mais força, até o máximo. Soltar cedo dá um golpe mais fraco | Cero e Gran Rey Cero (M06-08K); Heilig Pfeil carregado (M06-09B); **Kidō com encantamento** (REV-CMB-01). Adaptação possível: Getsuga Tenshō maior quanto mais segura |
| **2. Preparo** | Segura até completar. Soltar antes cancela, e o efeito só sai completo. Durante o preparo, caminhada lenta e mira livre | Liberação de Shikai e Bankai (M07-02E/03E). Técnicas-ápice da frente A4: Senkei e Shūkei: Hakuteiken (Senbonzakura); Hyōten Hyakkasō (Hyōrinmaru, depende da neve caindo); formas de Zanka no Tachi (Ryūjin); Jakuhō Raikōben (Suzumebachi, exige firmar o corpo); **Shunkō** (Hakuda). Sacrifícios: **Letzt Stil e Mugetsu**. Resurrección e Vollständig (M07) |
| **3. Canalização** | O efeito dura enquanto segura, gastando Energia | Kaidō (M06-07KI-L); leitura de percepção espiritual (M06-11H) |

**Cinemática:** reservada para o tipo 2 de topo: liberação da Bankai, técnicas-ápice e sacrifícios. Regras propostas:
- a câmera cinematográfica é só de quem usa a técnica;
- o mundo não pausa;
- os outros jogadores veem o efeito e a chamada (M14-02D);
- dá para desligar nas opções (o código já tem `EXECUTION_CAMERA`);
- a proteção durante a cinemática segue o que a ficha disser (o código já tem uma para a ativação da Bankai).

O congelamento visual vale aqui: as cinemáticas novas ficam especificadas agora e só são produzidas depois que o arco Substituto estiver jogável.

**Leitura pelo adversário:** toda carga e todo preparo têm sinal visível (aura, anel, som), para que o oponente possa reagir. Isso vale também para os chefes, que precisam avisar os golpes fortes para o jogador.

### M14-02B — HUD adaptativo — `DECIDIDO`

- **Explorando:** só a missão acompanhada; os recursos aparecem quando mudam ou ficam baixos.
- **Em postura de combate:** barras, os 4 slots, Kidō e forma ativa.
- O jogador pode fixar qualquer elemento nas opções.
- **Prêmio pendente** (M12-01B): enquanto houver prêmio de missão a resgatar, um sinal fica no HUD e no ícone do diário, em qualquer modo.

### M14-02C — Confirmação só para o irreversível — `DECIDIDO`

Pedem confirmação:
- sacrifícios: Letzt Stil e Mugetsu;
- troca de Zanpakutō principal;
- compras caras, com limite definido pelo M15.

Riscos comuns ganham um aviso curto na tela, sem travar a ação (R2).

### M14-02D — Co-op: chamada e painel — `DECIDIDO`

- **Chamada:** o nome da liberação ou da técnica aparece sobre o personagem para quem está perto, como no anime: "Bankai! Senbonzakura Kageyoshi". Vale também para técnicas-ápice e sacrifícios.
- **Painel da party:** Vida e Energia de cada membro.
- O alcance da chamada e quais técnicas a mostram ficam com o M15.

## 12C. Terceiro bloco — decidido em 18/12/2026

### M14-03A — Pacote básico de acessibilidade na fatia vertical — `DECIDIDO`

- Opção de **apertar uma vez** em vez de segurar, para todo "segurar para fazer" e toda carga.
- Escala do HUD e do texto.
- Fundo atrás dos textos do HUD, para ler com shaders.
- Sinais com forma e ícone, não só cor.
- Legenda nos sons de aviso: carga inimiga, perigo, chamada de técnica.

### M14-03B — Perda mostrada como estado e caminho de recuperação — `DECIDIDO`

- **Na hora:** aviso claro do que foi perdido (Bankai quebrada, poderes perdidos depois do Letzt Stil ou do Mugetsu).
- **Na tela de caminho:** a capacidade aparece como **comprometida**, com o motivo e o caminho de recuperação.
- **No HUD:** a recuperação pode ser acompanhada como uma missão.
- As regras de perda e recuperação continuam com o M07 (M07-03M/N, M07-08); o M14 só apresenta.

### M14-03C — Bússola, locais e marcadores; mapa próprio depois — `DECIDIDO`

**Resposta do usuário:** "Gostei do recomendado mas podemos ter um mapa próprio também, depois claro, vamos de Bússola + locais, poderia aparecer um simbolo marcando o local ou npc da missão e afins."

Agora (fatia vertical):
- **Bússola no HUD:** direção e distância da missão acompanhada.
- **Marcador no mundo:** símbolo sobre o NPC que oferece ou recebe a missão e sobre o local do objetivo, visível a distância.
- **Aba de locais no diário:** lugares conhecidos e destinos registrados (M10-03E).

Depois:
- **Mapa próprio** de Karakura, da Soul Society e de Hueco Mundo dentro do diário. Fica para depois do congelamento visual. Os mapas são feitos pela própria equipe.

**Próximo bloco:** fica para quando as telas da amostra mínima forem especificadas (seção 10.3): textos de recusa, layout do diário e da tela de caminho, e tamanhos do HUD.

## 12D. Quarto bloco — decidido em 19/12/2026

### M14-04A — Contato interior: ação deliberada de cada raça — `DECIDIDO`

**Origem:** o usuário decidiu que a entrada no Mundo Interior é por meditação, com teste de foco ("Teste de foco"), e não por botão na tela de caminho. Depois aprovou estender a ideia às outras raças ("Pode registrar a especificação nos documentos"). Ligação com o [mapa das Zanpakutōs](../planejamento/mapa-zanpakutos-por-era-2026-12-18.md), regra H10.

**Regra comum:** é uma ação deliberada da M14-02A. O jogador segura a tecla de contato interior, o anel de progresso enche e o corpo faz a animação da postura escolhida. Soltar a tecla, sair do lugar, levar dano ou trocar o item cancela. Na primeira vez de cada marco há um **teste de foco**: três "ruídos" durante a ação, cada um com uma janela curta para o jogador responder. Errar só encerra a tentativa, sem perda (M14-03B), e pode tentar de novo na hora. O servidor decide; o cliente só desenha.

| Raça | Ação | Destino | Ruídos do teste de foco | Base no M02 (primeiro contato) |
|---|---|---|---|---|
| Shinigami | Jinzen, meditação com a Zanpakutō | Mundo Interior: escolha da Zanpakutō e, depois, prova da Shikai | Vozes e pressão espiritual | Voz, imagem ou mundo interior |
| Visored (depois) | Jinzen com o Hollow interior | Mundo Interior dividido | O Hollow interior invade | Mistura dos dois caminhos |
| Hollow | Contenção do instinto | Identidade preservada e poder organizado | Impulsos de fome a resistir | Confronto com impulsos e natureza Hollow |
| Quincy | Coleta de reishi | Percepção da herança | O reishi precisa ser moldado no tempo certo | Percepção, coleta e moldagem de reishi |
| Fullbringer | Sintonia com o objeto de afinidade | Resposta da alma do objeto | A alma do objeto responde e o jogador acompanha | Manipulação simples e reconhecimento da afinidade |

- O que cada ação desbloqueia em cada raça é definido no módulo racial (M04 e M07). Esta tabela só fixa a forma de interação.
- Arrancar fica para quando o M07 tratar da Resurrección.
- **Fatia vertical:** só o Jinzen do Shinigami entra (fase 1.4, etapa g2), com o anel no HUD e a pose de agachar no lugar da animação. As outras ações e as animações próprias esperam o fim do congelamento visual.

### M14-04B — Personalização do personagem por raça — `DECIDIDO`, só especificação

**Pedido do usuário:** personalização no início como a de outros jogos do gênero (cabelo, roupa, olhos, boca), mais cicatrizes, marcas e tatuagens, a postura de meditação e "tudo que fizer sentido ser escolhido". Como a raça é escolhida antes, cada raça mostra só as opções dela.

**O que já existe no código:** `CharacterAppearanceScreen`, aberta na criação e depois dela, com modelo do corpo, base, roupa, cabelo, olhos, boca e cores de pele, cabelo e olhos. O catálogo `data/bleachmod/appearance/catalog.json` (149 peças) já tem filtro por raça (`races`) e peça liberada pela progressão (`unlock`). Ampliar é acrescentar categorias, não criar sistema novo.

**Categorias novas:**

| Categoria | Opções | Nota |
|---|---|---|
| Marcas | Cicatrizes e tatuagens no rosto e no corpo | Desenhos originais. Não copiar marcas de personagens da obra (personagem original, M01) |
| Postura de contato interior | Shinigami: seiza com a espada no colo; pernas cruzadas com as mãos nos joelhos; pernas cruzadas com as mãos juntas. Posição da espada: no colo ou deitada ao lado, conforme a postura permitir (mãos juntas pedem a espada ao lado). Hollow: agachado com a mão na máscara, ou de pé. Quincy: ajoelhado com a cruz, ou de pé com a mão aberta. Fullbringer: sentado segurando o objeto, ou de pé | Uma animação por postura, mais as variações de onde fica a espada |
| Acessórios por raça | Ex.: faixa na cabeça (Shinigami), pingente ou capa (Quincy) | Insígnias de cargo, como a de tenente, vêm por progressão (`unlock`), não pela escolha inicial |
| Máscara e buraco do Hollow | Formato da máscara e posição do buraco | **A conferir com o M07:** se a máscara fizer parte da evolução, a escolha inicial só define o ponto de partida |

**Regras:**
- Cosmético nunca altera golpe, alcance ou colisão (M06).
- Poucas opções por categoria, feitas como peças combináveis: cada combinação custa animação e textura (reconciliação Hollow, opção B).
- A postura e as marcas podem ser trocadas a qualquer momento na mesma tela, não só na criação.
- Produção (texturas, peças e animações) depois do congelamento visual. Até lá, o Jinzen usa a pose de agachar e entra a animação certa no lugar dela, sem mudar a mecânica.

### M14-04C — Tela de escolha da Zanpakutō com carrossel — `DECIDIDO EM PRINCÍPIO`, para a etapa de design

**Pedido do usuário (19/12/2026):** "com as espadas aparecendo apenas com um carrossel delas bem feito, com design bem feito, e dai aparecia uma tela na frente de confirmação na hora que o jogador selecionasse e clicasse em escolher [...] e dai aparece a confirmação com as instruções [...] bem personalizado também, mas isso deixa para a etapa de design".

**Hoje (fatia vertical, fase 1.4 g):** tela simples com os ícones das espadas lado a lado, os avisos no mesmo painel e confirmação em dois cliques no mesmo botão. Funciona e foi testada no cliente, mas é provisória.

**Desenho para a etapa de design (depois do congelamento visual):**
- **Carrossel das espadas:** uma espada por vez em destaque no centro, as vizinhas menores dos lados; setas, roda do mouse e teclado giram. Cada espada aparece grande e bem desenhada, com nome e uma frase curta do espírito. Mais tarde, os espíritos ou donos segurando as espadas (H9) entram nesse mesmo carrossel.
- **Ambientação do Mundo Interior:** fundo próprio, em vez do painel genérico. O cenário exato é decisão de design. Na obra o Mundo Interior reflete a alma do dono; aqui pode refletir a espada em destaque.
- **"Escolher" abre uma tela de confirmação na frente**, também personalizada, com as instruções que já existem: escolha única, Maestria do zero, treino da Asauchi fica na Asauchi e preço da Shikai. Botões "Selar o pacto" e "Voltar", sem custo para voltar (M14-02C, confirmação só para o irreversível).
- A lógica do servidor não muda: só troca a apresentação.

## 12E. Quinto bloco — decidido em 19/12/2026

**Origem:** proposta do usuário em 19/12/2026: uma linha de missões com os arcos em lista à esquerda e, ao clicar, uma linha do tempo das missões, com o acontecimento, o que fazer e a recompensa; na primeira abertura, escolha de dificuldade (Fácil, Normal, Difícil e depois Infernal), aumentando o dano dos inimigos de missão e as recompensas. Recomendações apresentadas e **aprovadas pelo usuário em 19/12/2026** ("Aprovo as 6 recomendações da linha de missões"). Telas estão dentro do escopo permitido pelo congelamento visual (seção 1); o acabamento de arte segue para a etapa de design.

### M14-05A — Linha de missões na aba Missões do diário — `DECIDIDO`

A aba Missões do diário (J, Denreishinki para Shinigami e Substituto, M14-01B) passa a ser a linha de missões. Não há tela separada.

- **Esquerda:** arcos em ordem (Substituto, Soul Society, Arrancar…). Arco ainda não liberado aparece como "???" com o requisito, sem spoiler.
- **Centro:** linha do tempo do arco. Cada missão é um ponto com estado: bloqueada, disponível, em andamento, concluída, concluída com recompensa a receber.
- **Direita:** painel da missão escolhida com quatro blocos: **O que aconteceu** (resumo, só depois de liberada), **O que fazer** (passos com marcação, por exemplo "Falar com a Rukia"), **Onde** (local e botão de acompanhar no HUD, M14-03C) e **Recompensa** (com o botão Receber, M14-05B).
- O código já tem a base: `JournalScreen` lista missões e recompensas, cada recompensa tem a marca de recebida (`QuestProgress.claimReward`) e cada missão do catálogo tem descrição.

### M14-05B — Recompensa recebida no diário — `DECIDIDO`

A história fecha na conversa com o personagem (a cena continua no NPC). A recompensa vai para o diário, e o jogador a recebe ali quando quiser. Sem espaço no inventário, o botão explica e nada se perde; o item não cai no chão. Recompensa de capacidade continua só disponibilizando (D3, D5, R-1).

### M14-05C — Tipos de missão — `DECIDIDO`

| Tipo | O que é | Regra |
|---|---|---|
| Principal | Cânone do mangá | Só ela avança a história |
| Secundária | Acontecimento do cânone fora do fio principal (Kon, Don Kanonji…) | Opcional |
| Filler | Arco só do anime (por exemplo os Bount), etiqueta "anime" (D05) | Fica no ponto certo da linha do tempo e **nunca bloqueia** a principal |
| Original | Criada pela equipe, etiqueta "Bleach Mod" | Opcional |

As ordens repetíveis do Denreishinki (A1) continuam na aba Ordens, fora da linha do tempo.

### M14-05D — Dificuldade de missão e recompensas — `DECIDIDO`

- Na primeira abertura do diário o jogador escolhe Fácil, Normal ou Difícil. Infernal vem depois e libera por arco ao concluir aquele arco no Difícil.
- **O SP da campanha é igual em todas as dificuldades** (orçamento K + A por arco). Dificuldade maior dá mais chance de itens e materiais melhores, personalização exclusiva (M14-04B: marcas, acessórios, títulos) e um selo da dificuldade em cada missão concluída.
- **Revisão de 20/12/2026 (usuário):** o diário não mostra em que dificuldade cada missão foi concluída ("não precisa deixar sinalizado normal em cada missão"). O selo continua gravado no save, sem aparecer na tela, para uso futuro.
- Pode trocar a qualquer momento, **exceto com missão aceita**. A recompensa segue a dificuldade em que a missão foi concluída.
- Save antigo sem escolha: a missão em andamento continua no Normal, e a escolha aparece na próxima abertura do diário (migração leniente com GameTest).

### M14-05E — Inimigos de missão ignoram a dificuldade do mundo — `DECIDIDO`

Inimigos de missão usam só a dificuldade de missão; a dificuldade do mundo continua valendo para mobs comuns e fome (M11-03B). Isso fecha a pendência do teto de dano dos chefes: o teto de 45% da Vida de referência vale no Normal de missão.

| Nível | Dano | Vida do inimigo | Tempo para ler o golpe |
|---|---|---|---|
| Fácil | ×0,6 | base | +30% |
| Normal | base (golpe ≤ 45% da Vida de referência) | base | base |
| Difícil | ×1,4 | ×1,3 | −15% |
| Infernal | ×1,8 | ×1,6 | menor, e um golpe extra por chefe |

Valores **provisórios**, para calibrar em jogo.

**Pacífico — decidido em 19/12/2026:** o vanilla remove os Monsters no Pacífico, e com eles os chefes de missão. O usuário escolheu **bloquear**: com o mundo no Pacífico, nenhum encontro de combate de missão começa (chefes, Hollows de missão e treinos de combate como a PREP-01), e a tela explica que é preciso mudar a dificuldade do mundo. A missão continua aceita, sem contar falha. Se o mundo passar para o Pacífico no meio de um encontro, a tentativa é interrompida sem contar falha, com aviso. Missões só de conversa e deslocamento seguem normais.

### M14-05F — Multiplayer — `DECIDIDO`

A dificuldade é de cada jogador; os inimigos de missão já só atacam o dono da tentativa. Em grupo, a regra fica para o M15, com a sugestão de valer a do líder.

## 12F. Sexto bloco: Denreishinki — decidido em 20/12/2026

Ficha completa em dois documentos: [sistema](../planejamento/denreishinki-sistema-2026-12-20.md) (ORD-1 a ORD-6, S1–S7) e [visual e experiência](../planejamento/denreishinki-visual-ux-2026-12-20.md) (D1–D5, protótipos).

| ID | Decisão |
|---|---|
| M14-06A | Aviso de ordem: bipe, vibração e toast de 6 s que vira pílula; adiado em combate, construção, menu e cena (D1, S2) |
| M14-06B | Local por área: a faixa de Reiatsu mostra um leque que a percepção estreita até virar ponto (D2) |
| M14-06C | A ordem só entra na bússola sozinha se nenhuma missão estiver acompanhada (D3) |
| M14-06D | A tela do aparelho aparece só na aba Ordens do diário; o resto do diário não muda (D4) |
| M14-06E | Progressão: ordens pela Rukia desde a M1; Denreishinki recondicionado do Urahara na M4 (radar e "Pedir ordem"); distintivo de Substituto no fim da era 02, com alarme só do dono (ORD-1) |
| M14-06F | Prazo em cronômetro (S1) |

## 13. Critérios de aceitação

- Um jogador novo completa o arco Substituto **sem consultar nada fora do jogo**.
- Toda recusa testada na amostra mostra o motivo.
- A tela de caminho responde "o que falta para a próxima conquista" para Shunpo, Shikai e técnicas.
- As teclas novas podem ser remapeadas, e fora do Modo Combate a hotbar comum funciona normalmente.
- Nada da interface concede ou altera estado sem o servidor.

## 14. Impacto técnico conhecido

- `client/input/ModKeybinds.java`: 12 teclas próprias hoje; a M14-01A mexe aqui.
- `client/gui/StatusScreen.java` (116 linhas) e `JournalScreen.java` (192 linhas): base para M14-01B/C. Já usam o sistema de layout em `client/gui/layout`.
- `client/hud/*`: HUD existente; a Combat Hotbar seria uma camada nova.
- `common/technique/TechniqueProgression.java`: os estados da seção 7 dependem da compra por slot (orçamento de SP, seção 7).
- Textos em `assets/bleachmod/lang/pt_br.json` e `en_us.json`.

## 15. Próximos passos

1. Usuário decide M14-01A a D.
2. Segundo bloco de decisões (lista na seção 12).
3. Especificar as telas da amostra mínima (seção 10.3) junto com o M12 mínimo (fase 1.3).
4. Fase 1.4: fatia completa do Shunpo, usando a tela de caminho.
