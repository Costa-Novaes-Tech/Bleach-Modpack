# Plano Mestre de Evolução — Bleach Modpack (2026-11-28)

**Branches sincronizadas no marco atual:** `Feature-Poderes-bankais` e `main` em `38b315cd`.  
**Marcos já concluídos:**
- **Passo 1:** Ryūjin Jakka Bankai v21 (caveira volumétrica + fumaça orgânica + oclusão traseira).
- **Passo 2:** Benihime v8 (marionete 3D GeckoLib, câmera frontal centralizada, remoção da sutura temporária).
- **Passo 3:** Shaderpack autoral `BleachPrototype-G2.5` (G3-Proto v7) + Photon 1 + 4 perfis otimizados (`ULTRA-LEVE`, `LIGHT`, `BALANCED`, `HIGH`) + lançador CMD sem BOM + limpeza de disco Nível 1 (`+35,87 GB`).
- **Onda 1 (`acc63b0b`, aprovada em 29/11):** Itens 1–5 — chuva no shader (`gbuffers_weather`), vento orgânico direcional e rajadas, áudio/legenda Benihime, música Bankai Ryūjin Jakka e anti-obstrução inicial da Benihime.
- **Onda 2A (aprovada em 30/11):** Itens 6–8 — tempestades por bioma (nevasca na neve + paredão volumétrico FBM de tempestade de areia no deserto), Câmera RPG nativa 360° desacoplada (*Over-the-Shoulder* + zoom contextual + *Spring-Arm* em cavernas), Lock-On Híbrido (Hard Lock com retícula projetada à prova de shaders + Soft Lock melee), física fluida de cabelo por gravidade/inércia na Benihime, folga 3D completa na 3ª pessoa e correção de espaçamento no `ZanpakutoHud`.

---

## Passo 4 — Humanoide Articulado `v7`, Skin Layers 3D (Player + Criador + NPCs) e Ryūjin

### 4.1 Integração do Humanoide `v7` no `PlayerRenderer`
- Promover `ag_d_gate_c6_humanoid_v7` (`40` clipes) e `ag_d_gate_d2_spear_humanoid_v2` (`14` clipes da Lança Yari) do laboratório `labd` para o jogador real (`AbstractClientPlayer`), com toggle opt-in em `bleachmod-client.toml`.
- Preservar compatibilidade total com `SkinCompositor`, armaduras vanilla articuladas, Elytra, itens na mão e camadas existentes (`BerserkSkinLayer`, `IceArmorLayer`, `ZanpakutoSheathLayer`, `RyujinEyeFlameLayer`).
- Atualizar o protótipo da Bankai da **Ryūjin Jakka** para rodar sobre o corpo articulado `v7`.

### 4.2 Skin Layers 3D — Fluxo Completo (Criação de Personagem + Jogador + NPCs)
- **Criação de Personagem (Novo Jogo):** conectar `ArticulatedSkinLayers3DLayer` (Classic 4px + Slim 3px) e acessórios 3D modulares (cabelos, franjas, barba, tapa-olho, chifres, chapéus/acessórios de cabeça) diretamente ao fluxo de `AppearanceData` / `AppearanceCatalog` / `CharacterAppearanceScreen` (com preview 3D ao vivo) e sincronização `AppearanceSyncS2C`.
- **NPCs (`QuestNpcEntity`):** adaptar `Skin Layers 3D` + acessórios modulares também aos modelos de NPCs (Rukia, Yoruichi, mentores e futuros capitães/Sternritters), garantindo unidade visual entre jogador e NPCs.

### 4.3 Câmera RPG Nativa (*Over-the-Shoulder* Híbrida), Lock-On e *Combat Feel* (APROVADO)
- **Câmera RPG nativa (`ViewportEvent.ComputeCameraAngles`, sem conflito com Oculus/Bankais):**
  - **Padrão Exploração (OTS Leve + Afastada):** deslocamento lateral no ombro (`+0,45` a `+0,65` blocos, `+0,2` acima), distância `3,6`–`4,2` blocos, inversão de ombro e zoom configuráveis, além de opções no menu (`1ª Pessoa Vanilla`, `RPG Ombro Dinâmico` padrão, `RPG Centralizado`).
  - **Combate / Bankai / Bosses (Zoom Dinâmico Afastado):** afasta suavemente para `4,8`–`6,2` blocos com maior visão periférica 360°.
  - **Mira Quincy / Projéteis (OTS Firme + Paralaxe corrigida):** aproxima para `2,5`–`2,8` blocos com raycast direto do crosshair.
  - **Cavernas e Espaços Fechados (*Spring-Arm* Suave):** aproxima rápido ao encostar em paredes/tetos e retorna devagar ao sair; fade suave do corpo do jogador abaixo de `1,0` bloco.
  - **Anti-obstrução de Invocações Gigantes (Benihime):** offset fora do cone da câmera + fade automático por proximidade ao girar a câmera sobre a marionete.
- **Lock-On Híbrido + Liberdade de Movimento 360°:**
  - **Movimento 360° desacoplado da câmera:** fora de ataque/mira, `WASD` gira o corpo na direção do movimento; ao atacar, defender (`X`), mirar ou travar alvo, alinha instantaneamente.
  - **Hard Lock-On opcional (botão do meio do mouse / tecla configurável):** órbita/strafe suave ao redor do alvo, troca de alvo por *mouse flick* esquerda/direita e destravamento suave sem tranco.
  - **Soft Lock automático (sem Hard Lock-On):** leve assistência angular (`15°–25°`) para golpes corpo a corpo contra grupos de inimigos.
- ***Game Feel* de Combate Action-RPG:**
  - **Input Buffering seletivo** (1 slot nos últimos ~20% de recuperação do golpe).
  - **Cancelamento defensivo** com **Shunpo** ou **Guarda (`X`)** nos frames finais de ataque.
  - **Parry Perfeito na Guarda (`X`)** em janela curta (`4–6` ticks) com faísca, som metálico, zero dano e stagger/contra-ataque.
  - **Hitstop leve (2–4 frames) + pulso de câmera** em golpes pesados, finalizadores, parries e Bankais + pequeno avanço (*forward lunge*) em combos.

---

## Passo 5 — Clima/Biomas no Shaderpack, VFX/Explosões, Áudio e Desempenho

### 5.1 Clima, Ventos e Tempestades por Bioma no `BleachPrototype-G2.5`
- **Correção da chuva ausente:** criar programas dedicados `gbuffers_weather.vsh` / `gbuffers_weather.fsh` (atualmente inexistentes no shaderpack, motivo de os pingos de chuva não renderizarem corretamente).
- **Animação de vento no cenário:** adicionar deslocamento procedural de vértices em `gbuffers_terrain.vsh` para folhas, grama, flores, colheitas e ondulação da água, variando com direção do vento e intensidade (`rainStrength` / tempestade).
- **Tempestades individuais por bioma:**
  - **Biomas temperados/floresta:** chuva inclinada pelo vento, neblina úmida, reflexo molhado no chão e relâmpagos dramáticos.
  - **Neve / Biomas frios:** **nevasca** com flocos densos empurrados lateralmente pelo vento, névoa gélida branca-azulada e redução controlada de visibilidade.
  - **Deserto / Badlands:** **tempestade de areia** com partículas/véus de poeira ocre carregados pelo vento, atenuação solar quente e vento seco distinto (em vez de chuva comum).

### 5.2 Sistema de Explosões, Cores e VFX Adaptado ao Shaderpack
- Criar biblioteca unificada de efeitos de **explosão, ondas de choque, cores de Reiatsu/Reishi e animações de impacto** calibrada para o pipeline do `BleachPrototype-G2.5` (emissivo seletivo em `colortex1`, bloom controlado, luz/calor dinâmico e integração com Photon 1), funcionando de dia e à noite sem estourar ou lavar a cena.

### 5.3 Correções de Áudio das Bankais (registradas em 24/11)
- **Ryūjin Jakka:** corrigir o bug restante na música da Bankai durante a invocação manual (`RyujinBankaiAudio` + packs `RyujinAudio15Local.zip` / `RyujinAudio15HeavyMusicLocal.zip`).
- **Benihime:** corrigir a dessincronização entre a fala do nome da Bankai (*Kannonbiraki Benihime Aratame*) e o áudio/legenda (`BenihimeEntranceAudio` + `BenihimeAudioTimeline` + `BenihimeEntranceClient`).

### 5.4 Eficiência Geral (Mod + Minecraft) e Menu Gráfico
- Criar menu in-game de configurações gráficas/qualidade para alternar perfis (`ULTRA-LEVE`, `LIGHT`, `BALANCED`, `HIGH`) e recursos individuais (nuvens, sombras, clima, bloom, godrays, Photon).
- Profiling real de CPU/GPU e otimizações mais amplas tanto no mod (culling de partículas/entidades, menos alocações nos renderizadores customizados) quanto no cliente Minecraft.

---

## Passo 6 — Expansão da Raça Quincy e Novos Personagens / Poderes

### 6.1 Expansão da Raça Quincy (2º Kit Reaproveitando Animações)
- Desenvolver um **segundo kit Quincy jogável** reaproveitando a base de animações e estrutura técnica do kit Quincy atual, diferenciando **paleta de cores de Reishi, VFX/explosões adaptados ao shader e comportamento das técnicas** (acelerando entrega sem duplicar rigs do zero).

### 6.2 Novos Poderes Planejados no Horizonte Futuro
1. **Shunsui Kyōraku (*Katen Kyōkotsu* + Bankai *Katen Kyōkotsu: Karamatsu Shinjū*):**
   - Combate dual-wield (duas lâminas curvas), acessórios 3D (chapéu *kasa*, tapa-olho, barba, haori) e **Bankai teatral em Atos** com sombras negras de pinheiro se espalhando pelo chão + atmosfera dourada/sombria integrada diretamente ao shaderpack.
2. **Gremmy Thoumeaux (*The Visionary*):**
   - Kit baseado em manifestações de imaginação culminando no **meteoro gigante incandescente** descendo no céu, utilizando o novo sistema de explosões, bloom e iluminação atmosférica do shaderpack.
3. **Yhwach (*The Almighty* — para discussão futura):**
   - Reservado para sessão dedicada de game design, balanceamento e direção visual (*The Almighty*, habilidades de Rei Quincy) após consolidação da base Quincy.
4. *(Mantidos conforme decisões anteriores: Aizen adiado, Gin removido, Mentor e Proficiências alinhados com a equipe.)*

---

## Mapa de Animações — O que Já Existe vs. O que Falta Criar e Polir

### Já existentes no repositório (verificado)
- **Humanoide `v7` (`40` clipes):** `idle`, `walk_loop`, `run_{start,loop,stop}`, `jump_start`, `fall_loop`, `land`, `crouch_{enter,idle,walk,exit}`, `slide_{start,loop,exit_run,exit_crouch}`, `swim_loop`, `water_tread`, `elytra_glide`, `wall_push`, `shunpo_launch` + `shunpo_arrive_{fwd,back,left,right}`, `hold_item`, `interact`, `eat`, `drink_potion`, `punch_bare`, `mine_pickaxe`, `chop_axe`, `dig_shovel`, `till_hoe`, `basic_sword_{idle,swing,swing_2}`, `basic_trident_{idle,throw}`.
- **Lança Yari (`14` clipes):** locomoção completa + guarda + combo de 5 golpes (`thrust`, `sweep_cut`, `rising_cut`, `tornado`, `overhead_slam`).
- **Entidades / Bankais (`10` arquivos):** `benihime_marionete`, `ryujin_bankai_skull`, `ryujin_bankai_sun`/`v10`, `senbon_hakuteiken`, `quincy_manifestation`, `ice_dragon`, `ice_hydra`, `hollow`, `hollow_boss`.

### Animações que FALTAM criar
| Categoria | Animações faltantes | Prioridade |
|---|---|---|
| **Combate Katana / Zanpakutō** | Combo 3º golpe + finalizador, saque *Iaijutsu* da bainha, guarda/parry com lâmina, postura de carga (`R`), **dual-wield** (2 espadas — essencial para Shunsui) | Alta |
| **Combate Quincy** | `bow_draw`, `bow_hold_aim`, `bow_release`, `bow_volley` (rajada 5 flechas), `hirenkyaku_dash`, `seele_schneider_slash`, **voo/pairar em Vollständig** | Alta |
| **Voo Espiritual (Reishi no ar)** | `air_hover_idle`, `air_sprint/dash`, `air_descend` (tecla `V`) | Alta |
| **Reações de Combate** | `hurt_light`, `hurt_heavy`, `knockback/stagger`, `guard_active` (tecla `X`), `guard_break`, `dodge_roll` (`Alt`), `death_fall` | Alta |
| **Invocações de Bankai no `v7`** | Poses articuladas de invocação (Ryūjin, Benihime, Senbonzakura, Hyōrinmaru, e futuras Shunsui / Gremmy / Yhwach) | Média-Alta |
| **NPCs e Vida no Mundo** | `npc_idle_talk`, `npc_gesture`, `npc_mentor_stance`, `climb_ladder`, `sit_mount`, `sleep` | Média |
| **Ambiente / Clima (Shader)** | Vento em folhas/grama/plantas, chuva inclinada, nevasca e tempestade de areia por bioma | Média-Alta |

### Animações existentes que precisam de POLIMENTO
- **Transições de locomoção no `v7`:** blend suave entre `walk ↔ run ↔ slide ↔ shunpo ↔ ataque` no runtime real do `PlayerRenderer`.
- **Hollows / Hollow Boss:** fechar prova de ataque real `PREPARE → IMPACT → RECOVERY` no cliente Forge (pendência histórica da Frente D).
- **Benihime v8:** subdividir as duas mechas frontais de cabelo (`3 → 5` segmentos no Blockbench `.geo.json`) para suavizar ainda mais a curvatura na dobra máxima da onda fluida (registrado em 30/11/2026).
- **Ryūjin Jakka:** transição da pose do jogador (quando migrar para o `v7`) com a abertura da caveira e selamento na lâmina.

### Polimentos visuais futuros registrados na validação da Onda 2A (30/11/2026)
- **Tempestade de Areia v2 (Deserto):** adicionar maior variedade de partículas, camadas de nuvens/poeira correndo rente ao chão e **modulação dinâmica da visibilidade pelas rajadas de vento** (alternando momentos em que o jogador consegue enxergar adiante com rajadas densas que fecham a visão temporariamente, deixando o evento ainda mais orgânico e realista) + áudio ambiente dedicado de vento/tempestade de areia.
- **Identidade visual própria do Lock-On:** evoluir a retícula protótipo de losango para arte/símbolo espiritual autoral de Bleach (ex.: assinatura visual por raça/Reiatsu).
- **Revisão direcionada dos VFX/Explosões (Onda 2B — registrado em 30/11/2026):** revisar e reconstruir a direção visual das explosões/impactos do `BleachVfxRenderer` em uma onda futura conforme apontamentos específicos do usuário.
- **Onda 3A concluída e auditada visualmente em Oculus + Photon (30/11/2026 — Itens 12 e 13):** Humanoide Articulado `v7` (Classic 4px & Slim 3px remapeados para UV padrão 64×64/128×128, 20 ossos, 53 clipes com Lança Yari, armadura segmentada + Elytra + handoff seguro para Bankais legadas), Skin Layers 3D + 5 acessórios 3D modulares na tela de Criação/Edição de Personagem (NBT + sync multiplayer) e `NpcSkinLayers3DLayer` nos `QuestNpcEntity`.
- **Onda 3B concluída e auditada em bateria de 8 cenas Oculus + Photon (30/11/2026 — Itens 14, 15 e 16):**
  - **Item 14:** `bleach_humanoid_v7.animation.json` expandido de `53 → 69` clipes (+16 animações: Katana 3º golpe/guarda/carga/dual-wield, Quincy arco/release/Vollständig hover/barrage, voo Reishi e reações de dano/quebra de guarda/esquiva/morte).
  - **Item 15:** Crossfade suave no `ArticulatedPlayerAnimatable` (sem `forceAnimationReset` entre clipes diferentes), restauração da bainha da Zanpakutō (`ZanpakutoSheathLayer`) + flash de dano (`hurtTime`) no `v7`, correção de acúmulo de rotação na cabeça (`ArticulatedPlayerModel`), correção dos sinais de braço em `katana_guard_idle` e `quincy_bow_aim`, e eliminação de sobreposição no `QuincyHud`.
  - **Item 16:** 2º Kit Quincy (`Sternritter Carmesim` via `/bleachdev kit quincy crimson`) com paleta carmesim/dourada, flechas tingidas e 4 técnicas (`Blut Lanze`, `Sternenregen`, `Blut Vene Step`, `Heilig Nova`) + HUD carmesim.
  - **Pendências críticas registradas na auditoria da Onda 3 + cruzamento com playtest humano (30/11/2026 — Onda 3C de Consolidação):**
    - **Bloco A (Combate, Armas & Mira 3ª Pessoa no `v7`):** (1) Desacoplar duração dos ataques do `player.swinging` (6 ticks) para combos de 5 golpes da Yari, 3 golpes de Katana, espadas, tridente e Dual-Wield rodarem completos (substituindo a perda do Better Combat no `v7`); (2) Promover o modelo 3D real da Lança Yari (`ag_d_v11_spear`) no lugar do item 2D pixelizado; (3) Implementar modo de mira ADS em 3ª pessoa livre para Arco/Quincy Bow (zoom suave no ombro + retícula de mira + indicador de carga + alinhamento do corpo), corrigir pose `quincy_bow_aim` / arco no idle e criar variante visual carmesim do arco para o 2º Kit Quincy; (4) Corrigir `katana_charge_stance` (lâmina atravessando cabeça), `air_sprint` (pernas encolhidas), `swim_loop`, bainha de Zanpakutō aparecendo em Quincy, e espelhar Camadas 3D/Acessórios no `PlayerRenderer` vanilla para não sumirem em cinemáticas legadas.
    - **Bloco B (Acessórios 3D sem conflito + Tempestade de Areia envolvente):** (1) Resolver conflitos entre acessórios 3D e skins prontas do mod (supressão inteligente da camada `Hat` sob cabelo/franja 3D, cor automática compatível e tingimento consistente no `SkinCompositor`); (2) Aproximar a Tempestade de Areia para envolver o jogador no deserto com rajadas dinâmicas de visibilidade (além do paredão no horizonte).
    - **Bloco C (VFX Emissivos/"LED" com Photon + Explosão de Luz da Vollständig + Animações por Zanpakutō):** (1) Adicionar explosão de luz radiante no commit da Vollständig; (2) Reconstruir VFX com núcleos emissivos intensos (estilo "LED" reagindo ao Bloom do shaderpack) + partículas Photon 1 variadas; (3) Criar conjuntos individuais de animação no `v7` para cada Zanpakutō (e, em onda futura, migrar as entradas de Bankai do vanilla para o `v7`); (4) Provas em Survival/vídeo do Parry contra Hollow, inventário Survival e multiplayer 2 clientes.

---

## Matriz Priorizada e Pontuada (do Mais Simples e Prioritário ao Mais Complexo / Futuro)

Critérios: **Prioridade** (`P1` Crítica → `P4` Horizonte futuro) e **Facilidade** (`5/5` Muito simples/rápido → `1/5` Alta complexidade/multi-sprint).

| Ordem | Item | Prioridade | Facilidade | Complexidade | Dependência principal |
|---:|---|---:|---:|---|---|
| 1 | **Corrigir pingos de chuva no shader (`gbuffers_weather.vsh/.fsh`)** | P1 (Alta) | 5/5 | Baixa | Nenhuma (shaderpack atual) |
| 2 | **Sincronizar fala/áudio/legenda do nome da Bankai da Benihime** | P1 (Alta) | 5/5 | Baixa | Nenhuma |
| 3 | **Corrigir bug restante na música da Bankai da Ryūjin Jakka** | P1 (Alta) | 4/5 | Baixa | Nenhuma |
| 4 | **Anti-obstrução da Benihime na câmera do jogador (offset + fade por proximidade)** | P1 (Alta) | 4/5 | Baixa-Média | `BenihimeRenderer` / câmera |
| 5 | **Animação de vento em vegetação/água no shaderpack (`gbuffers_terrain.vsh`)** | P1 (Alta) | 4/5 | Baixa-Média | Nenhuma |
| 6 | **Tempestades individuais por bioma (nevasca na neve + tempestade de areia no deserto)** | P1 (Alta) | 3/5 | Média | Item 1 + Item 5 |
| 7 | **Câmera RPG nativa *Over-the-Shoulder* + zoom dinâmico (combate/Bankai/arco) + *spring-arm* em cavernas** | P1 (Alta) | 3/5 | Média | Item 4 (base de câmera nativa) |
| 8 | **Movimento 360° desacoplado + Lock-On Híbrido (Hard Lock opcional + Soft Lock + *mouse flick*)** | P1 (Alta) | 3/5 | Média | Item 7 |
| 9 | **Menu próprio in-game de Shaders, Câmera e Qualidade (perfis + toggles ao vivo)** | P2 (Alta-Média) | 4/5 | Baixa-Média | Motor `LayoutScreen` já existente |
| 10 | ***Combat Feel* Action-RPG (Input Buffering, Shunpo/Guard Cancel, Parry Perfeito em `X`, Hitstop leve, Forward Lunge)** | P1 (Alta) | 3/5 | Média | Item 8 (e sinergia com Item 12) |
| 11 | **Sistema unificado de explosões, cores e VFX adaptado ao shaderpack + Photon 1** | P2 (Média-Alta) | 3/5 | Média | Shaderpack G3-Proto v7 |
| 12 | **Integrar Humanoide Articulado `v7` + Lança Yari no `PlayerRenderer` real + Ryūjin no `v7`** | P1 (Alta) | 2/5 | Média-Alta | Assets `v7`/Yari já prontos |
| 13 | **Skin Layers 3D + acessórios 3D no fluxo completo de criação de personagem (novo jogo) e NPCs** | P1 (Alta) | 2/5 | Média-Alta | Item 12 (`PlayerRenderer` `v7`) |
| 14 | **Animações faltantes essenciais (Katana 3º golpe/guarda/dual-wield, Quincy arco/voo, voo Reishi, hit/guard/dodge)** | P2 (Média-Alta) | 2/5 | Média-Alta | Item 12 (rig `v7` no player) |
| 15 | **Polimento de animações existentes (blends `v7`, ataque real de Hollow/Boss no cliente)** | P2 (Média) | 3/5 | Média | Item 12 |
| 16 | **2º Kit da Raça Quincy (reaproveitando animações + novas cores/explosões/técnicas)** | P2 (Média) | 3/5 | Média | Item 11 + Item 14 (base Quincy) |
| 17 | **Otimização profunda de desempenho (mod + Minecraft: profiling CPU/GPU, culling, draw calls)** | P2 (Média) | 2/5 | Alta | Transversal (melhor após Item 11 e 12) |
| 18 | **Progressão, Quests e Mentores (reconciliação 5 atributos vs 7, `MAIN-SUB-01` ponta a ponta, equipe)** | P3 (Média) | 2/5 | Alta | Alinhamento GDD / equipe |
| 19 | **Multiplayer dedicado (2 clientes/observadores) + QA do JAR empacotado + Limpeza Nível 2 (`~16,3 GB`)** | P3 (Média) | 2/5 | Média-Alta | Após fechamento Passos 4 e 5 |
| 20 | **Shunsui Kyōraku (dual-wield + acessórios 3D + Bankai *Karamatsu Shinjū* no shader)** | P3 (Futuro) | 1/5 | Alta | Itens 11, 12, 13 e dual-wield (14) |
| 21 | **Gremmy Thoumeaux (*The Visionary* + meteoro gigante incandescente no shader)** | P4 (Futuro) | 1/5 | Alta | Itens 11 e 16 |
| 22 | **Yhwach (*The Almighty*) e expansões futuras (Aizen, arco Arrancar)** | P4 (Futuro) | 1/5 | Muito Alta | Discussão de design + base Quincy |
| 23 | **Piloto autoral de Horizonte Distante (LOD leve integrado ao `BleachPrototype-G2.5`)** | P4 (Futuro) | 1/5 | Alta | Shaderpack G3-Proto v7 + otimizações Onda 4A |
---

## Onda 3C — Consolidação Pós-Auditoria (30/11/2026 — Implementada e Validada em Cliente Real)
- **Bloco A (Combate, Armas 3D e Mira Quincy):**
  - Temporizador real de ataque em `ArticulatedPlayerAnimatable` (`15–20t` no combo de 5 golpes da Lança Yari; `10–16t` em Katanas/Zanpakutōs), desacoplado dos 6 ticks do `player.swinging`.
  - Modelo 3D real da **Shinigami Yari** (`models/item/shinigami_yari.json`, 10 cubos 3D + `textures/item/shinigami_yari_3d.png`) e **Arco Quincy Carmesim 3D** (`quincy_bow_crimson*.json` + predicado `bleachmod:crimson`), ambos alinhados corretamente em `socket_weapon_right`.
  - Mira ADS de 3ª pessoa (`QuincyAimHud` com retícula de alto contraste e anel de carga circular de 24 segmentos + zoom suave em `RpgCameraController`); bainha de Zanpakutō oculta em Quincy; `VanillaPlayerSkinLayers3DLayer` espelhando camadas 3D/acessórios também no `PlayerModel` vanilla.
- **Bloco B (Acessórios 3D e Tempestade de Areia):**
  - Supressão automática da camada Hat 3D quando `accSpikyHair`/`accFaceBangs` estão ativos; resolução automática da cor do cabelo (`SkinLayers3DMeshBuilder.resolveHairColor`) no modo Original; recoloração por luminância de pixels de cabelo assados no `SkinCompositor` ao escolher cor customizada; ajuste de profundidade entre `faceBangs` e `eyepatch`.
  - Tempestade de areia (`BleachWindEffects`) atualizada para envolver o jogador em 360° com ondas dinâmicas de visibilidade/rajada (`sandstormGustWave`), nuvens FBM próximas (`2..16m`) e paredão Haboob aproximado.
- **Bloco C (Explosão Vollständig, VFX LED/Photon e Zanpakutōs Individuais):**
  - Explosão de luz celestial no `COMMIT` da Vollständig (`QuincyVollstandigService` + `QuincyVollstandigVisuals`: pilar branco-incandescente + aura ciano/carmesim + estrela Quincy 8 pontas + 3 anéis ascendentes + flash sutil + partículas Photon/End-Rod).
  - Rework completo do `BleachVfxRenderer` + `PhotonPilotBackend.startEnergyBurst` para VFX emissivos estilo "LED-neon" (anéis giroscópicos 3D inclinados de 2 camadas, hélices duplas no pilar Reishi, arcos crescentes carmesim na Benihime, coroa de raios radiais e partículas Photon finas sem quadrados brancos).
  - **Polimento de Combate v3/v4 (01/12/2026 — IK 2 braços + 90 clipes):**
    - Calibração física exata das empunhaduras em `ArticulatedPlayerRenderer` (Arco Quincy 100% vertical em todos os estágios `pulling_0/1/2`, tsuka centralizada no punho fechado, Shinigami Yari a `0.00px` do Lab D2).
    - Migração `spear_weapon → socket_weapon_right` e *time-warp* sincronizado nos 5 combos da Yari (trava de 2 mãos preservada + ritmo `coil → snap → hold`).
    - Solver analítico de IK de 2 braços gerando **90 clipes** em `bleach_humanoid_v7.animation.json` (**681 KB** compactado): combos individuais completos de **3 golpes (`_idle`, `_slash_1`, `_slash_2`, `_slash_3`)** e identidades distintas para Ryūjin Jakka (2M Kendo), Benihime (1M esgrima + mão na bainha), Hyōrinmaru (2M ágil *Waki-gamae*), Senbonzakura (1M aristocrática com mão atrás das costas), Nozarashi (1M brigador → 2M Kendo no 3º golpe), Espada/Guarda 2M e Arco Quincy (`quincy_bow_idle` + IK na corda em `quincy_bow_aim`).
    - Arcos de corte 3D emissivos, anéis sônicos de estocada, ondas de choque no solo e flash Reishi na boca do arco em `WeaponSlashTrailRenderer` + micro-impulso cinético em `CombatFeelClient`.
- **Evidências:** `gradlew test runClient` verde (incluindo `Onda3cRegression` validando 90 clipes e roteamento completo) + 8 vídeos MP4 e planilhas v4 com Forge + Embeddium + Oculus (`BleachPrototype-G2.5`) + Photon 1 em `output/onda3c_audit/`.
- **Decisão Humana (01/12/2026):** commit aprovado das Ondas 2B–3C + Polimento v4; ajustes finos adicionais das animações de combate e VFX ficam registrados para a **Onda Final de Correções e Polimento**.

## Onda 4 — Otimização Profunda (4A) e Prontidão Multiplayer / Produção (4B) (02/12/2026 — Implementada e Validada)
- **Onda 4A (Item 17 — Otimização Profunda CPU/GPU):**
  - **Greedy Meshing 2D/1D em `SkinLayers3DMeshBuilder`:** redução de **-98,7%** em faces sólidas 8×8 (`384 → 5` quads) e **-79,1%** no jogador real (`426 → 89` quads), com culling 100% de faces internas e array plano `SkinQuad[]` (1 transformação de normal por quad).
  - **Zero-Alloc & Shadow-Pass Skip:** ponte `OculusShadowState` (`MethodHandle.invokeExact` para `IrisApi.isRenderingShadowPass()`) pulando micro-voxels 3D no Shadow Pass do Oculus; LOD de distância (`28m` camadas 3D / `48m` acessórios 3D); pool reutilizável de `BoneSlot` + `IdentityHashMap` em `ArticulatedPlayerRenderer`, poda de `ANIMATABLES` em `EntityLeaveLevelEvent`, caches estáticos em `ModEntityRenderers` / `NpcSkinLayers3DLayer` / `VanillaPlayerSkinLayers3DLayer` e frustum/distância + throttling de Voronoi em `BleachWindEffects`, `BleachVfxRenderer` e `WeaponSlashTrailRenderer`.
  - **Benchmark real em cliente Forge + Embeddium + Oculus (`BleachPrototype-G2.5`) + Photon 1 (`output/onda4_perf/benchmark_optimized_settled.json`):** `v7_and_14_npcs_3d` em **133,13 FPS** médio (`7,51 ms`, 1% low `69,71 FPS`; player `89` quads, 14 NPCs `2.612` quads); `desert_sandstorm_360` em **219,70 FPS** médio (`4,55 ms`, 1% low `108,05 FPS`); `combat_vfx_storm` em **157,46 FPS** médio (`6,35 ms`, 1% low `65,31 FPS`).
- **Onda 4B (Item 19 — Auditoria Multiplayer + Servidor Dedicado + JAR de Produção):**
  - **Correção de 4 bugs de sincronização para observadores remotos:** `StatusData` e `QuincyData` passaram a emitir/ler `observerSnapshot()` (`hasCreatedCharacter`, `dodging`, `actionCharging`, `kitId` carmesim, `vollstandigActive`, `lichtRegenActive`) sem sobrescrever cooldowns/maestrias privados do dono; `SyncHelper.buildAppearanceTag` unificou `appearance()` e `appearanceTo(subject, observer)` (resolvendo `AppearanceClient.look(remotePlayer)` nulo em clientes remotos); `ClientPacketHandler` aplica `statusView` + `quincyView`; `CapabilityEvents`, `DodgeService`, `UpdateStatC2S` e `QuincyTechniqueService` propagam transições para rastreadores.
  - **Regressões e Build de Produção:** `.\gradlew.bat test build --no-daemon` **PASS** (`242` cenários de regressão incluindo `Onda4aPerfRegression` e `Onda4bMultiplayerRegression`); JAR empacotado `build/libs/bleachmod-0.2.0.jar` (**23,61 MB**, `1.469` entradas, `783` classes, `0` assets faltantes, `90` clipes `v7`, `7` mapeamentos no `bleachmod.refmap.json` e `MixinConfigs` no `MANIFEST.MF`).
  - **Boot real de Servidor Dedicado (`Dist.DEDICATED_SERVER`):** `gradlew runServer -PmpServerQa=true` iniciou em `3,696s` na porta `25575` com `Bleach Common initialized`, `Enabled Gametest Namespaces: [bleachmod]`, Better Combat (`12.088` bytes) e **0 erros** do mod ou vazamentos de classes `client`.
  - **Pendências humanas opcionais da Onda 4B:** playtest manual com 2 janelas conectadas em rede local/servidor dedicado e confirmação explícita para **Limpeza de Disco Nível 2 (`~16,3 GB`)**.
- **Item Futuro Registrado (02/12/2026):** **Piloto/Protótipo autoral de Horizonte Distante (LOD leve)** integrado diretamente ao `BleachPrototype-G2.5`, projetado para alto desempenho em notebooks (ex.: Intel Iris Xe) sem o peso completo do Distant Horizons; mantido para etapa posterior após as ondas principais.

## Manutenção e Ordem de Execução Aprovada (02/12/2026)
- **Commit Onda 4 (`f5422d9c`):** Onda 4A + 4B commitadas na branch `Feature-Poderes-bankais`.
- **Limpeza de disco Nível 2 + QAs obsoletos (CONCLUÍDA em 02/12/2026 — `+16,27 GB` livres em `C:`):**
  - Backup leve salvo em `C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\backups\design-teste-leve-2026-12-02.zip` (`4,23 MB`: 100 arquivos untracked de `design` + 9 arquivos + patch de `teste-mods`).
  - Removidas as 2 worktrees antigas (`Bleach-Modpack-design` e `Bleach-Modpack-teste-mods`) + 12 pastas efêmeras de QA (`output/*audit*`, `output/step3_shader_qa`, `run-gametest`, `run/manual-shimmer`, `run/story-quest-qa`, `run/GeoTexture Debug Printouts`).
  - Removidos 7 bootstraps efêmeros de QA das Ondas 1–3 (`Onda12/2b/3a/3b/3cQaBootstrap`, `FullAuditQaBootstrap`, `ShaderDioramaQaBootstrap`) e suas flags em `build.gradle`, mantendo `Onda4PerfQaBootstrap` para benchmarks de desempenho.
- **Sequência oficial aprovada pelo usuário para as próximas etapas:**
  1. **Item 23 — Piloto/Protótipo Autoral de Horizonte Distante (`Bleach Horizon LOD v6.1` — EVOLUÍDO E COMMITADO EM 02/12/2026):**
     - Evoluído de v4 → v5 (voxels minimizados em degraus, árvores 3D, rios, `OCEAN_FLOOR_WG` zerando o anel oceânico, `blockLight` em `flags`) → **v6 / v6.1 ("Micro-Voxels 2×2 + Neblina Volumétrica Solar Mie")**: alcance otimizado mais curto (`14c / 18c padrão = 288m / 24c`), micro-voxels `8×8` (`2×2` blocos até `14c`) com carregamento progressivo em 2 estágios (`fastQueue4x4` → `refineQueue8x8`), água contínua por vértice, micro-textura procedural voxel `1×1` em `gbuffers_basic.fsh` e neblina de vale + espalhamento solar Mie unificados em `composite.fsh` (`BleachPrototype-G2.5`).
     - Benchmark real Forge + Embeddium + Oculus (`BleachPrototype-G2.5`) + Photon 1 (`output/onda4_perf/benchmark_lod_v61_oculus.json`, `RD=8`): `LOD OFF` **97,94 FPS (`10,21 ms`)** → `LOD 18c` **88,38–92,63 FPS (`0,46–0,55 ms` CPU)** → `LOD 24c` **97,64 FPS (`10,24 ms`, `+0,03 ms`, `0,71 ms` CPU)**; **`244` cenários PASS**.
     - **Avaliação Humana (02/12/2026):** *"Está bom no momento, nós vamos aprimorando com o tempo, mas ficou muito melhor agora."* Aprovado para commit e transição imediata para a auditoria rigorosa das animações/polimento.
  2. **Onda Final de Correções e Polimento (CHECKPOINT COMMITADO EM 02/12/2026, REABERTA PARA NOVA RODADA RIGOROSA):**
     - **+18 novos clipes IK `v7` (`90 → 108` clipes em `bleach_humanoid_v7.animation.json`, erro `<= 0,54px`):** habilidades dedicadas (`H`/`N`/`B`/`C`) para Ryūjin Jakka, Benihime, Hyōrinmaru, Senbonzakura e ambos os kits Quincy + liberações de Shikai e Bankai nativamente no Humanoide Articulado `v7` (`HumanoidClipResolver.resolveSkillClip` + `ArticulatedPlayerRenderer`), preservando intactas a entrada calibrada da Ryūjin v21, execução Higashi e Zaraki Bankai.
     - **Daiguren Hyōrinmaru completo no `v7`:** asas de cristal com dobra no Ryūsenka, cauda articulada de 7 juntas, armadura de gelo e 3 flores de lótus flutuantes em `ArticulatedPlayerRenderer.renderHyorinmaruIceArmor`.
     - **Benihime v8 cabelo 5 segmentos (`69 → 73` ossos, `222 → 234` cubos):** `benihime_marionete.geo.json` + física de onda fluida em 5 juntas em `BenihimeMarionetteModel`.
     - **Lock-On autoral por raça/Zanpakutō (`RpgTargetLock`):** *Heilig Kreuz* (Quincy Clássico/Carmesim), Brasão Espiritual por cor de Reiatsu (Shinigami) e anel duplo Cero (Hollow).
     - **Kits Quincy + Tempestade de Areia v2:** VFX LED-Neon + disparo de animações `v7` em `Blut Lanze`, `Heilig Nova` e `Seele Schneider` (`QuincyTechniqueService` + `BleachVfxRenderer`) + áudio ambiente de rajadas de vento no deserto (`BleachWindEffects`).
     - **Evidências do Checkpoint:** `.\gradlew.bat test build --no-daemon` **BUILD SUCCESSFUL** (**244 cenários PASS**, incluindo `OndaFinalPolishRegression`), JAR de produção `build/libs/bleachmod-0.2.0.jar` atualizado e capturas iniciais em `output/onda_final_polish/`.
     - **Avaliação Humana (02/12/2026):** polimento atual ainda **não aprovado** (*"ainda não está bom, está meio ruim o polimento e o LOD também"*). Toda a próxima fase fica dedicada a corrigir e elevar polimento, animações, LOD e limpeza **antes** de começar qualquer personagem novo.
  3. **Onda 5 — Novos Personagens & Bankais (ESTACIONADA ATÉ CONCLUSÃO DO POLIMENTO + LOD + LIMPEZA):**
     - **Item 20 — Shunsui Kyōraku (*Katen Kyōkotsu: Karamatsu Shinjū*):** proposta completa documentada em `Docs/poderes/shunsui-kyoraku-bankai-proposta-2026-12-02.md` (referências TYBW Ep. 35/401, dual-wield *Daishō*, Ohana íntima `1,35x`, kit 4 slots Selado/Shikai/4 Atos Bankai e integração nativa no `BleachPrototype-G2.5`). **Iniciar somente após corrigir todos os pontos de polimento, animações, LOD e limpeza.**
     - **Item 21 — Gremmy Thoumeaux (*The Visionary* + meteoro).**
  4. **Item 22 (Yhwach / expansões futuras)** e **Item 18 (Mentores/Proficiências/Quests, aguardando equipe)**.

## Protocolo Obrigatório de QA de Animações e Capturas (Decisão Humana — 02/12/2026)

Toda nova sequência de animação, ajuste de polimento ou captura de validação deve obedecer rigorosamente a **2 estágios sequenciais** antes de ser considerada aprovada:

1. **Estágio 1 — Avaliação do Corpo Completo em Múltiplos Ângulos (Visão Macro):**
   - Capturar a sequência completa (vídeo contínuo ou série temporal de frames) vista de **diferentes ângulos** (frente, 3/4 frente-esquerda, 3/4 frente-direita, perfil lateral, costas e vista superior/isométrica).
   - Validar silhueta geral, centro de massa, peso/impulso, fluidez de transição (`coil → snap → follow-through → recovery`) e ausência de teleporte ou travamento mecânico.
2. **Estágio 2 — Auditoria Individual por Parte do Corpo (Conexão Orgânica Micro):**
   - Com o macro validado, inspecionar **cada parte do corpo individualmente** verificando se ela está organicamente conectada ao restante do movimento:
     - **Braço direito:** ombro → cotovelo → pulso → encaixe da arma/socket (sem esticar, quebrar ângulo ou perder peso);
     - **Braço esquerdo (off-hand):** contrapeso natural, guarda/bainha ou segunda arma em sincronia com o giro do tronco (nunca "morto", rígido ou desconectado);
     - **Pernas (esquerda e direita):** base de apoio, flexão de joelho/tornozelo, transferência real de peso e passo coerente (sem deslizamento artificial);
     - **Cabeça e pescoço:** direção do olhar/foco no alvo, antecipação do golpe e equilíbrio natural com a coluna;
     - **Tronco / coluna / quadril:** torção axial contínua ligando pernas → quadril → peito → ombros → braços.


---

## Checkpoint de Pausa do Projeto — Consolidação v1–v5.2 e Push para GitHub (04/12/2026)

**Decisão Humana (04/12/2026):** pausar o desenvolvimento do Bleach Mod temporariamente, subir todos os commits, código, assets, ferramentas, planejamentos e skills atualizadas para `origin/Feature-Poderes-bankais` (`https://github.com/GabrielCNovaesDev/Bleach-Modpack.git`) e liberar espaço em disco removendo a pasta local/worktree.

### O que está CONCLUÍDO e no GitHub (`Feature-Poderes-bankais`)
1. **Polimento Corporal + Bainha + Nozarashi P2 + Benihime v8 (`v1–v3`)**: animações de locomoção, guarda, bainha, display da Nozarashi Shikai e cabelo 5 segmentos da Benihime corrigidos e validados.
2. **Solver 3D de Armas + Dual-Wield 5 Golpes (`v4`, APROVADO)**: `tools/animations/weapon_kinematics_solver.py` + `rebuild_v7_weapons_3d.py` gerando **116 clipes** em `bleach_humanoid_v7.animation.json` com alinhamento exato do fio de corte (`< 0,01°`), combo Dual-Wield de 5 golpes com trilhas próprias (`WeaponSlashTrailRenderer`) e regressão `Onda3bRegression` verde.
3. **Quincy Vollständig v5.2**: substituição das asas quadriculadas por asas fluidas de Reishi (`vollstandig_reishi_feather.png`), individualismo visual Crimson vs. Cyan, Heiligenschein 3D inclinado `28°` (estrela 6 pontas vs. 5 pontas) e **coluna de luz circular de corpo inteiro** que cobre o jogador durante a transformação e se dissipa revelando as asas erguidas.
4. **Arco Quincy v5.2**: puxada progressiva com movimento natural do cotovelo horizontal até a bochecha (`ArticulatedPlayerModel.java`), remoção da corda/flecha procedural duplicada e faísca Reishi travada na ponta da flecha 3D.
5. **Hakuteiken v5.2**: aura da lâmina alinhada `0,000°` via `makeKatanaBladePose`, halo duplo reposicionado atrás da nuca e contrabalanço frio-branco nas asas.
6. **Ryūjin Jakka Bankai — Army de 15 Esqueletos + Stance/Combo 1H**: slot 3 (`minami`) invoca **15 esqueletos carbonizados** (`6 HP`, velocidade `0.28`, dano `4.5`) em anel circular de **8 blocos**, com fala `"Zanka no Tachi"` mais baixa (`vol = 0.42`), sem sequestro de câmera, explosão de calor e novo stance/combo agressivo de 1 mão (`zanpakuto_ryujin_bankai_{idle,slash_1..3}`).
7. **Skills atualizadas**: `.agents/skills/bleach-mod-dev/SKILL.md` e `.agents/skills/bleach-model-pipeline/SKILL.md` atualizadas com as lições de GeckoLib 4.8.4, `ItemTransform`, Bloom Oculus/Photon e QA em zoom 2×.
8. **Validação técnica**: `.\gradlew.bat test --no-daemon` **BUILD SUCCESSFUL** (`exit code 0`), além de capturas reais em cliente Forge + Photon `BleachPrototype-G2.5`.

### Pendências Exatas para Retomada Futura (em Ordem de Prioridade)
1. **PRIORIDADE #1 — Redesign do Manto Solar (*Zanjitsu Gokui*, `ZanjitsuGokuiCloakRenderer.java`):** **NÃO APROVADO** pelo usuário em 04/12/2026 (o código v5.2 fica salvo na branch como base intermediária, mas o visual do manto precisa ser refeito/elevado antes de homologar).
2. **Hakuteiken Fase 2:** implementar voo próprio e golpes individuais dedicados da Hakuteiken.
3. **Onda 5 — Novos Personagens & Bankais:** iniciar **Shunsui Kyōraku (*Karamatsu Shinjū*)** pela proposta pronta em `Docs/poderes/shunsui-kyoraku-bankai-proposta-2026-12-02.md`, seguido de Gremmy Thoumeaux, Yhwach e Mentores/Proficiências (aguardando equipe).
4. **Worktree de design antiga (`Desenvolvimento-de-ShadersPack`):** conteúdo produtivo de Humanoide v7 e Skin Layers 3D já integrado em `Feature-Poderes-bankais`.
