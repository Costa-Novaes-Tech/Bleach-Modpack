# M14 — Interface e feedback

## 1. Estado do módulo

| Campo | Estado em 18/12/2026 |
|---|---|
| Estado | `EM ESPECIFICAÇÃO` (aberto agora) |
| Responsável pela decisão | Equipe do Bleach Mod |
| Motivo da abertura | Fase 1.2 do [diagnóstico de 18/12/2026](../planejamento/diagnostico-e-direcao-2026-12-18.md). Por volta de 170 regras de outros módulos deixam para o M14 "comando, feedback e apresentação", e nada disso tinha dono |
| Decisões recebidas | M14-01A (opção D, postura), B, C e D `DECIDIDOS` em 18/12/2026. M14-01A revisa o M06-01E/F (nota REV-CMB-01 no M06) |
| Congelamento visual | HUD e telas são necessários para o arco Substituto ser jogável, então ficam **dentro** do escopo permitido. Efeitos, modelos e cinemáticas continuam congelados |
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
| Técnicas: 4 slots que mudam com a forma | H, N, B, C | Existe |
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

**Próximo bloco (depois deste):** "segure para fazer" (Konsō, Jinzen, devoração Hollow, forja), HUD em combate versus exploração, avisos de risco e perda, leitura por observadores no co-op, acessibilidade.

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
