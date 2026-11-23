# Relatório Técnico — Gate C.2: Silhueta A-Stance Robusta, Itens/Blocos Vanilla na Mão, Ações Básicas e Combate Vanilla (`ag_d_gate_c2_humanoid_v3`)

- **Data:** 20/11/2026
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack`
- **Baseline preservada:** `v3`–`v11`, `Gate A` (`89dc735a`), `v11 Slow-Mo` (`bba8163b`), `Gate B v1` (`99966fea`), `Skills/Docs` (`5f26c922`), `Gate C.1 v2` (`4c378b0b`) — nenhum artefato anterior sobrescrito.
- **Ambiente real executado:** Minecraft `1.20.1`, Forge `47.4.10`, GeckoLib `4.8.4`, Java `17`, resolução `1280x720`, perfil descartável `run/gate-c2-humanoid-qa/`.

---

## 1. O que foi produzido

### 1.1 Modelo Humanoide v3 (`ag_d_gate_c2_humanoid_v3`)
- **Arquivos-fonte e exports:** `tools/models/lab/antigravity/rodada_20261120_gate_c2_humanoid_v3/ag_d_gate_c2_humanoid_v3.{geo.json,bbmodel,animation.json,png}` (gerados por `tools/lab_d_qa/d23_gate_c2_humanoid_v3.py`).
- **Orçamento enxuto preservado:** `20` bones, `23` cubos, `uv_oob = 0`, `uv_zone_overlaps = 0` (`2.142` texels ocupados no atlas `64x64`, `0` vazamentos na nuca).
- **Robustez e postura A-Stance (referência do usuário):**
  - Tronco/peito reforçado (`torso_upper` `8.8 x 6.0 x 4.6`, ombros e braços `4.0 px` com pivôs em `±6.4`, pernas `4.0 px` em `±2.25`).
  - Ângulo aberto nos braços em repouso (`arm_upper_right.z = +16.5°`, `arm_upper_left.z = -16.5°` com antebraço relaxado `-13.5° X`), criando o espaço negativo claro entre braços e cintura conforme a referência enviada (variações de gênero/skin ficam reservadas para a etapa futura com Skin Layers 3D).
- **Lateralidade real comprovada em Forge (`GeckoLib 4.8.4`):**
  - Validado visualmente em jogo que `-X` no `.geo.json` renderiza na **direita anatômica real** do ator (`+X` Leste olhando Norte `-Z`), enquanto `+X` renderiza na esquerda. `socket_weapon_right` está ancorado em `[-6.4, 12.0, -0.8]` (mão direita real).

### 1.2 Itens e Blocos Vanilla na Mão (`BlockAndItemGeoLayer`)
- Integrada a camada nativa `BlockAndItemGeoLayer<HumanoidDummyEntity>` em `HumanoidDummyRenderer.java`, lendo `getMainHandItem()` em `socket_weapon_right` (`THIRD_PERSON_RIGHT_HAND`) e `getOffhandItem()` em `socket_weapon_left` (`THIRD_PERSON_LEFT_HAND`).
- Transformação unificada validada em jogo: `Axis.XP.rotationDegrees(-90.0f)` alinha blocos (`STONE_BRICKS`), itens planos (`DIAMOND`, `APPLE`), ferramentas (`IRON_PICKAXE`), `IRON_SWORD` e `TRIDENT` apontando para frente (`-Z`). Para `POTION`, aplica-se `translate(0, 0.15, -0.08)` e `Axis.XP.rotationDegrees(24.0f)` para leitura nítida do frasco e líquido vermelho fora do punho.

### 1.3 Biblioteca Expandida (`20` clipes totais, `8` novos no Gate C.2)
Todos os 20 clipes passaram em `100%` das asserções anatômicas (`leg_lower.x >= 0°`, `arm_lower.x <= 0°`):
- **12 clipes base (atualizados para A-stance v3):** `calib_neutral`, `humanoid_idle` (`2.40s`), `humanoid_walk_loop` (`0.90s`), `humanoid_run_start` (`0.35s`), `humanoid_run_loop` (`0.60s`), `humanoid_run_stop` (`0.40s`), `humanoid_jump_start` (`0.35s`), `humanoid_fall_loop` (`0.60s`), `humanoid_land` (`0.40s`), `humanoid_water_tread` (`1.20s`), `humanoid_swim_loop` (`0.80s`), `humanoid_wall_push` (`0.80s`).
- **8 clipes novos do Gate C.2:**
  1. `humanoid_hold_item` (`1.60s`, loop) — sustentação natural de blocos (`STONE_BRICKS`) e itens comuns (`DIAMOND`).
  2. `humanoid_eat` (`1.20s`, loop) — 3 mordidas cadenciadas trazendo a `APPLE` à boca com inclinação da cabeça.
  3. `humanoid_drink_potion` (`1.40s`, loop) — elevação do frasco de `POTION` (Cura) à boca, cabeça inclinada para trás e goles no punho.
  4. `humanoid_punch_mine` (`0.50s`, loop) — soco/coleta de mão nua e mineração com `IRON_PICKAXE` contra `OAK_LOG` com torção de tronco e transferência de peso.
  5. `humanoid_interact` (`0.45s`, hold) — alcance de clique-direito com mão direita contra `CHEST`, `CRAFTING_TABLE` e `OAK_DOOR`.
  6. `humanoid_basic_sword_idle` (`1.80s`, loop) — guarda básica de 1 mão para espada vanilla (`IRON_SWORD`), distinta dos kits avançados de armas.
  7. `humanoid_basic_sword_swing` (`0.45s`, hold) — corte diagonal rápido de 1 mão (preparação no ombro direito, corte frontal e retorno à guarda).
  8. `humanoid_basic_trident` (`0.95s`, hold) — carga/mira acima do ombro direito (pontas à frente como dardo/lança) + arremesso/estocada frontal com `TRIDENT`.

---

## 2. O que foi executado e evidências reais

- **Comando executado:** `python -u tools/lab_d_qa/d23_run_gate_c2_forge_qa.py` (`exit 0`, duração total da execução Forge: `102.57s`).
- **Harness dedicado:** `HumanoidGateC2QaHarness.java` (`-Dlabd.humanoidQa.gateC2=true`, velocidade nativa `0.25x`, warmup `35` ticks, câmera `eyeY - 1.62`, pool PNG assíncrono em `4` threads não-daemon com `awaitTermination(120s)`).
- **Resultados medidos (rodada final validada):**
  - Vídeo completo `0.25x`: [`gate_c2_humanoid_v3_in_game_slow_025x.mp4`](gate_c2_humanoid_v3_in_game_slow_025x.mp4) — `1.155` frames, `20 FPS`, `57.75s`, `5.050.645 B`.
  - Vídeo tempo real `1.0x`: [`gate_c2_humanoid_v3_in_game_realtime_1x.mp4`](gate_c2_humanoid_v3_in_game_realtime_1x.mp4) — `269` frames, `20 FPS`, `13.45s`, `2.671.477 B`.
  - Telemetria: `1.135` linhas em [`telemetria_gate_c2.jsonl`](telemetria_gate_c2.jsonl); todos os `9` clipes previstos ativados no `AnimationController` e todos os `8` estados de item (`empty`, `stone_bricks`, `diamond`, `apple`, `potion`, `pickaxe`, `iron_sword`, `trident`) confirmados.
  - Erros inesperados em [`forge_latest.log`](forge_latest.log): `0`.

| Capítulo | Clipes / Itens | Início (`0.25x`) | Duração (`0.25x`) | Clipe individual |
| :--- | :--- | :---: | :---: | :--- |
| `01_silhueta_a_stance` | `idle` (Frente, 3/4, Perfil, Costas) | `00:00` | `8.00s` | `clipes_individuais/01_silhueta_a_stance_025x.mp4` |
| `02_itens_blocos_mao` | `hold_item` (`STONE_BRICKS`, `DIAMOND`) | `00:08` | `7.60s` | `clipes_individuais/02_itens_blocos_mao_025x.mp4` |
| `03_comer_e_beber` | `eat` (`APPLE`), `drink_potion` (`POTION`) | `00:15` | `12.80s` | `clipes_individuais/03_comer_e_beber_025x.mp4` |
| `04_socar_e_interagir` | `punch_mine` (Mão Nua + `IRON_PICKAXE` vs `OAK_LOG`), `interact` (`CHEST`/`CRAFTING_TABLE`/`OAK_DOOR`) | `00:28` | `13.60s` | `clipes_individuais/04_socar_e_interagir_025x.mp4` |
| `05_combate_basico` | `basic_sword_idle`, `basic_sword_swing` (`IRON_SWORD`), `basic_trident` (`TRIDENT`) | `00:42` | `15.75s` | `clipes_individuais/05_combate_basico_025x.mp4` |

### Pranchas de Inspeção Visual
- [`prancha_01_silhueta_itens_comer_beber.png`](prancha_01_silhueta_itens_comer_beber.png) — Silhueta A-Stance (Frente, 3/4, Costas) + `Stone Bricks` + `Diamond` + `Comer Maçã` + `Beber Poção` (3/4 e Perfil).
- [`prancha_02_socar_interagir_combate_basico.png`](prancha_02_socar_interagir_combate_basico.png) — `Socar Mão Nua` + `Minerar Picareta` (vs `OAK_LOG`) + `Interagir` (`Baú/Bancada/Porta`) + `Espada Básica` (Guarda, Corte 3/4 e Perfil) + `Tridente` (Carga/Mira 3/4 e Arremesso Perfil).

---

## 3. Defeitos detectados na inspeção visual e corrigidos antes da entrega

1. **Lateralidade invertida na 1ª rodada:** os itens apareceram na mão esquerda anatômica porque `arm_right` estava em `+X` no `.geo.json`. Corrigido definitivamente invertendo a lateralidade geométrica para `-X = direita real` e aplicando reflexão exata no plano YZ (`rot: (rx, -ry, -rz)`).
2. **Oclusão do tronco em `Socar`/`Minerar`:** na 1ª rodada, `OAK_LOG` ficou entre a câmera `front_right_3_4` e o personagem. Criada câmera dedicada `mine_3_4` (lateral frontal do lado direito) com 0% de oclusão.
3. **Frasco de Poção oculto no punho:** na 1ª rodada, apenas a rolha aparecia. Ajustados offset/rotação de `Items.POTION` em `HumanoidDummyRenderer` e abertura do antebraço em `humanoid_drink_potion`, deixando vidro e líquido vermelho totalmente visíveis.
4. **Tridente invertido (1ª rodada) e pontas para trás na carga (2ª rodada):** removida rotação `180° XP` errônea no renderer e ajustado `hand_right.x = +132°` na pose `rot_charge`, resultando nas 3 pontas ciano apontando diretamente para frente na mira (`tk 997`) e no arremesso (`tk 1106`).
5. **Flush incompleto dos últimos ~100 frames (1ª rodada):** pool de 2 threads daemon encerrava antes de gravar `frame_1052..1135`. Corrigido para `4` threads não-daemon + `awaitTermination(120s)`, entregando `100%` dos frames sem arquivos vazios.

---

## 4. Limitações e itens fora deste gate

- **Harness isolado (`labdspearqa`):** valida rig, `BlockAndItemGeoLayer` e clipes GeckoLib em entidade de teste; **não** integra o jogador real de `bleachmod`, primeira pessoa, hitboxes de combate, partículas de comida/quebra de bloco ou abertura real do baú/porta.
- **Variações de gênero/slim/skin:** mantido corpo neutro único nesta etapa conforme instrução humana; adaptações Slim/Classic e camadas 3D ficam para o Gate E (Skin Layers 3D).
- **Métricas GPU/FPS:** não medidas nesta rodada (sem `PresentMon` elevado; baseline de desempenho documentada no Gate A).
- **Estado do Gate:** **Gate C (C.1 + C.2) concluído no laboratório e aguardando revisão humana** antes de avançar para o **Gate D** (reintegração da lança sobre a base humanoide v3).
