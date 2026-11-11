# Relatório Técnico — Frente D: Correção de Rig, Locomoção Biomecânica 3D e Renderização Blockbench Desktop (`rodada-20261110-2115-rig-locomocao-visual`)

- **Data:** 10 de Novembro de 2026
- **Frente:** Antigravity D (Laboratório de Modelos 3D, Rigging, Animação e QA Visual)
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch:** `antigravity_lab_qa_modpack`
- **HEAD de Partida:** `b19edbe897d5a88a665c9ce30870258eb51bbcf1` (commit da Frente F `a4b2995` ancestral preservado; alterações paralelas preexistentes de F preservadas sem execução concorrente de F/Gradle)
- **Diretório de Assets de Laboratório (`Bleach-Modpack-design`):** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/models/lab/antigravity/rodada_20261110_2115/`
- **Diretório de Evidências QA:** `Docs/poderes/qa/antigravity/d/rodada-20261110-2115-rig-locomocao-visual/`
- **Baseline Reprovado Substituído (preservado intacto):** `Docs/poderes/qa/antigravity/d/rodada-20261110-1925-locomocao-poses-gates/`

---

## 1. Resumo Executivo e Veredito por Fase

A rodada anterior em `b19edbe8` foi reprovada pelo usuário por apresentar renderização stick-figure em Python, falhas na árvore do Blockbench, rigidez articular e ausência de armas 3D integradas. Nesta rodada, todos os modelos, animações, folhas de contato e vídeos contínuos a **20 FPS** foram reconstruídos sobre personagens 3D texturizados e renderizados diretamente no **Blockbench Desktop 5.2.2** com plugin **GeckoLib 4.2.5**.

| Fase | Escopo Executado | Status | Critério & Evidência Principal |
| :--- | :--- | :--- | :--- |
| **Calibração** | Eixos `ZYX` empíricos no Blockbench 5.2.2, sinais de joelho/cotovelo/torso, simetria UV e keyframe `scale=[0,0,0]` (`step`) | **APROVADO** | `calib/calib_neutral_*.png`, `calib/calib_pose_t*.png`, `calib/euler_order_probe.png`, `calib/rz_sign_probe.png` |
| **FASE D0** | Rig versionado `ag_d_v3_*`, `socket_weapon_left` aninhado em `hand_left` (`groups` e `outliner`), texturas simétricas e 4 armas 3D + `swap` | **APROVADO (4 variantes) / RESSALVA DOCUMENTADA (`swap`)** | `check_model=0`, `check_rig=0`, `roundtrip_ok=True` em `longsword`, `spear`, `kanabo`, `offhand`; `ag_d_v3_swap` tem 10 alertas estáticos esperados por coplanaridade de props alternáveis em repouso (`scale=0` em runtime) |
| **FASE D1** | Ciclos fechados `idle_<familia>` (60 ticks / 3,0s @ 20 FPS, keyframes `0, 15, 30, 45, 60`) nas 4 classes | **APROVADO** | `loop_gap=0.0`, `foot_slide <= 0.0004 blk`, `hand_grip <= 0.0187 blk`; 4 sheets + 4 MP4s 20 FPS |
| **FASE D2** | `run_start` (6t / 0,30s), `run_loop` (12t / 0,60s) e `run_stop` (8t / 0,40s) com contrarotação escapular, cotovelos flexionados e suporte plantar IK | **APROVADO** | `run_loop` `foot_slide = 0.0022–0.0024 blk` (comp. velocidade mundial `2.126–2.127 blk/s`); `run_start <= 0.0137 blk`; `run_stop <= 0.0107 blk` |
| **FASE D3** | Estados separados `jump_start` (7t / 0,35s), `fall_loop` (12t / 0,60s) e `land` (7t / 0,35s) | **APROVADO** | `jump_start` prep `<= 0.0036 blk`; `fall_loop` aéreo puro (`soleY=[4.404, 5.701] BB`, `loop_gap=0`); `land <= 0.0027 blk` |
| **FASE D4** | Overlays distintos por classe, combos completos `combo_<familia>` (4,5s) e 3 trocas de arma (`ag_d_v3_swap`) + comparação vs `b19edbe8` | **APROVADO** | **35 / 35 clipes PASS** na telemetria FK exata; 18 contact sheets e 20 MP4s reais de Blockbench + `side_by_side_vs_rejected_b19edbe8.png` |
| **Forge Runtime / Produção** | Integração em classes do mod, Gradle, Client/GameTests, Frente F | **PENDENTE (fora do escopo autorizado)** | Nenhum arquivo de produção, kit Quincy/Vollständig ou Frente F foi alterado |

> **Escopo de homologação:** As aprovações desta rodada cobrem **autoria 3D em Blockbench Desktop 5.2.2, export/re-import GeckoLib `.geo.json` e QA cinemático/visual em preview 20 FPS**. Não equivalem a homologação em runtime Minecraft 1.20.1 / Forge nem integração em gameplay.

---

## 2. Causas-Raiz Encontradas e Correções Aplicadas

### 2.1 Falhas Estruturais do Baseline `b19edbe8` Corrigidas em D0–D4
1. **Screenshots vazios em `d7`:** `d7_natural_locomotion_poses.py` acessava `res_views["result"]["views"]` enquanto a API Blockbench MCP retorna `res_views["result"]["shots"]`. Os scripts `d9_*` corrigem a leitura e renderizam folhas multi-ângulo reais e quadros individuais a `20 Hz` diretamente da viewport Blockbench Desktop.
2. **Hierarquia `outliner` dessincronizada:** Antes, `socket_weapon_left` fora movido apenas na lista `groups` sem atualizar a árvore `"outliner"`. Nesta rodada, `build_d0_model` constrói simultaneamente `groups` e `"outliner"` garantindo `socket_weapon_left` sob `hand_left` e ausência de erros no `check_rig`.
3. **Ordem e sinais de rotação `ZYX` (`R = Rz @ Ry @ Rx`):** Validados empiricamente por sondas no Blockbench (`d9_rig_calibration_and_d0.py`):
   - Personagem aponta para **`-Z`**, direita anatômica em **`+X`**, esquerda em **`-X`**, cima em **`+Y`**.
   - Joelhos dobram anatomicamente para trás com **`rx < 0`**; cotovelos e quadris dobram para frente com **`rx > 0`**; inclinação lateral `rz > 0` tomba topo do tronco para `-X` e abduz braço direito (`+X`).
4. **Hipersaturacão de alcance e inversão da ponta do pé em corrida:**
   - A soma femoral+tibial (`L1=5.5 + L2=5.0 = 10.5 BB`) sofria clamping quando `hips_y` subia acima de `0.0` durante a fase de voo; o perfil pélvico foi recalibrado para `-1.40 - 0.65 * sin(2*ang + 0.55)` (`[-2.05, -0.75] BB`) garantindo flexão contínua do apoio sem hiperextensão.
   - Na fase de balanço (*swing*), manter `foot_rx` negativo somava com o joelho `-104°`, apontando a biqueira `-3.4 BB` para baixo contra o piso. O solver passou a especificar **`foot_world_rx`** e cancelar `hips_rx + thigh_rx + knee_rx`, mantendo a sola paralela/levemente dorsiflexionada (`+1.2` a `+2.1 BB` de folga acima do piso, inclusive com o deslocamento pélvico extra `-0.35 BB` do `kanabo`).
5. **Empunhadura bimanual (`hand_grip < 0.02 blk`):** O solver iterativo de 4 graus (`arm_upper_left` ZYX + `arm_lower_left` X + protração escapular dinâmica de `shoulder_left`) aproxima `socket_weapon_left` ao vetor exato da segunda empunhadura em `socket_weapon_right` (`+3.3 Z` na longsword, `-7.2 Z` no envoltório frontal da lança, `+3.6 Z` no kanabo).

---

## 3. Fórmulas Explícitas da Telemetria Cinemática (`1 bloco = 16 unidades BB`)

Todos os 35 clipes gerados em `.animation.json` foram reamostrados a **`dt = 0.025s` (40 Hz)** usando o solver exato `fk_solve` em matrizes `ZYX`:

1. **Posição mundial de cada junta:**
   $$p_i = p_{\text{pai}(i)} + R_{\text{pai}(i)} \cdot ((o_i - o_{\text{pai}(i)}) + \Delta p_i), \quad R_i = R_{\text{pai}(i)} \cdot R_z(z_i) R_y(y_i) R_x(x_i)$$
2. **Altura mínima da sola (`sole_y_min`):** mínimo da coordenada $Y$ entre os 5 pontos de referência locais da sola (`cantos dos dedos ±1.65, -1.5, -3.4`, `calcanhares ±1.65, -1.5, +1.6` e `centro de apoio 0, -1.5, -1.2`) convertidos por `R_foot`.
3. **Deslizamento de pé (`foot_sliding_max_blocks`):**
   - **Clipes estacionários (`idle_*`, `land`, `weapon_swap_idle`, `weapon_swap_recovery`):** distância horizontal máxima $\|\mathbf{xz}(t) - \mathbf{xz}(t_0)\|_2 / 16$ entre quadros com `sole_y <= 0.35 BB`.
   - **Pré-salto (`jump_start`):** avaliado exclusivamente na janela de agachamento em solo ($t \in [0, 0.15\text{ s}]$) antes da decolagem.
   - **Corrida contínua (`run_loop`, `weapon_swap_run`):** em cada bloco de apoio contínuo (`sole_y <= 0.45 BB`), estima-se a velocidade média de cruzeiro no mundo $v = \text{mean}(\Delta z / \Delta t)$ (`2.126–2.127 blocos/s`), medindo o desvio máximo em trajetória compensada $\|\mathbf{xz}(t) - (0, v(t-t_0)) - \bar{\mathbf{w}}\|_2 / 16$.
   - **Sequências compostas (`combo_*`):** avaliadas por janelas exatas da máquina de estados (`idle [0..1.50s]`, `run_start [1.50..1.80s]`, `run_loop [1.80..3.00s]`, `run_stop [3.00..3.40s]`, `jump_crouch [3.40..3.55s]`, `land [4.20..4.50s]`) para evitar misturar apoio estacionário de `idle` com aceleração de `run_start`.
4. **Deriva bimanual (`hand_socket_drift_max_blocks`):** distância Euclidiana entre a origem mundial de `socket_weapon_left` e o alvo $p_{\text{socket\_right}} + R_{\text{socket\_right}} \cdot \Delta_{\text{arma}}$, dividido por `16`. Limite de aprovação: **`< 0.0200 blocos`** (`0.32 BB`).
5. **Fechamento de loop (`loop_gap`):** diferença máxima de posição (`< 0.02 blocos`) e rotação (`< 1.0°`) entre $t=0$ e $t=T$ nos clipes cíclicos.
6. **Deriva de raiz e atividade articular por canal:** `root_drift_max_blocks` mede deslocamento horizontal residual de `root` em relação ao esperado; `pelvis_offset_y_range_bb`, `elbow_r_rx_range_deg`, `elbow_l_rx_range_deg`, `chest_rx_range_deg`, `chest_ry_range_deg` e `clavicle_activity_span_deg` isolam separadamente os dois braços, o tórax e a soma das amplitudes de `clavicle_left`/`clavicle_right`.

---

## 4. Resultados Consolidados

### 4.1 Validação Estrutural no Blockbench Desktop 5.2.2 (`f0_rig_modelos/d0_validation_summary.json`)

| Variante (`ag_d_v3_*`) | Cubos | Bones | `check_model` | `check_rig` | Round-trip `.geo.json` | Tamanho `.geo.json` |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `ag_d_v3_longsword` | 30 | 23 | 0 | 0 (`Rig looks good.`) | **PASS (`0/0`)** | 29.508 B |
| `ag_d_v3_spear` | 29 | 22 | 0 | 0 (`Rig looks good.`) | **PASS (`0/0`)** | 28.484 B |
| `ag_d_v3_kanabo` | 30 | 22 | 0 | 0 (`Rig looks good.`) | **PASS (`0/0`)** | 29.041 B |
| `ag_d_v3_offhand` | 32 | 23 | 0 | 0 (`Rig looks good.`) | **PASS (`0/0`)** | 30.661 B |
| `ag_d_v3_swap` | 56 | 28 | 10 (props em repouso) | 0 (`Rig looks good.`) | `roundtrip_ok=False` (10 coplanares estáticos) | 47.086 B |

> *Observação sobre `ag_d_v3_*`:* Os `.geo.json` acima foram exportados e reimportados via Blockbench Desktop 5.2.2 antes da gravação das trilhas de animação dentro dos `.bbmodel` finais por `d9_motion_library.py` (os `.bbmodel` finais com animações pesam `1.364.051`–`1.369.124 B`, e `ag_d_v3_swap.bbmodel` pesa `855.272 B`). Em `ag_d_v3_swap`, os 10 alertas estáticos decorrem da coplanaridade das 5 armas montadas nos mesmos sockets quando não estão ocultas por keyframes `step` `[0, 0, 0]`.

### 4.2 Telemetria Cinemática Completa — 35 / 35 Clipes APROVADOS (`telemetria/rig_exact_kinematics_telemetry.json`)

| Família | Clipe | Slide máx (blk) | Deriva mão esq. (blk) | Faixa sola Y (BB) | Joelho X (deg) | Cotovelo X (deg) | Vel. cruzeiro (blk/s) | Veredito |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `longsword` | `idle_longsword` | `0.0003` | `0.0187` | `[-0.000, 0.011]` | `[-26.4, -23.3]` | `[6.0, 42.0]` | `0.000` | **PASS** |
| `longsword` | `run_start` | `0.0137` | `0.0003` | `[-0.011, 2.102]` | `[-98.0, -22.0]` | `[9.5, 53.7]` | `0.856` | **PASS** |
| `longsword` | `run_loop` | `0.0022` | `0.0003` | `[-0.000, 2.109]` | `[-103.5, -40.1]` | `[6.4, 53.7]` | `2.127` | **PASS** |
| `longsword` | `run_stop` | `0.0107` | `0.0123` | `[-0.000, 2.027]` | `[-95.4, -23.3]` | `[6.0, 43.5]` | `0.018` | **PASS** |
| `longsword` | `jump_start` | `0.0033` | `0.0003` | `[-0.000, 6.596]` | `[-83.9, -22.0]` | `[6.4, 52.0]` | `0.000` | **PASS** |
| `longsword` | `fall_loop` | `0.0000` | `0.0003` | `[4.404, 5.701]` | `[-72.0, -44.0]` | `[15.4, 52.0]` | `0.000` | **PASS** |
| `longsword` | `land` | `0.0027` | `0.0003` | `[-0.000, 0.038]` | `[-89.0, -22.0]` | `[35.2, 56.7]` | `0.000` | **PASS** |
| `longsword` | `combo_longsword` | `0.0107` | `0.0187` | `[-0.011, 6.596]` | `[-103.5, -22.0]` | `[6.0, 56.7]` | `2.127` | **PASS** |
| `spear` | `idle_spear` | `0.0003` | `0.0002` | `[-0.000, 0.011]` | `[-26.4, -23.3]` | `[42.0, 52.0]` | `0.000` | **PASS** |
| `spear` | `run_start` | `0.0137` | `0.0003` | `[-0.011, 2.102]` | `[-98.0, -22.0]` | `[38.2, 53.3]` | `0.856` | **PASS** |
| `spear` | `run_loop` | `0.0022` | `0.0003` | `[-0.000, 2.109]` | `[-103.5, -40.1]` | `[20.6, 54.8]` | `2.127` | **PASS** |
| `spear` | `run_stop` | `0.0107` | `0.0003` | `[-0.000, 2.027]` | `[-95.4, -23.3]` | `[38.3, 53.3]` | `0.018` | **PASS** |
| `spear` | `jump_start` | `0.0033` | `0.0003` | `[-0.000, 6.596]` | `[-83.9, -22.0]` | `[43.9, 52.0]` | `0.000` | **PASS** |
| `spear` | `fall_loop` | `0.0000` | `0.0003` | `[4.404, 5.701]` | `[-72.0, -44.0]` | `[56.0, 59.2]` | `0.000` | **PASS** |
| `spear` | `land` | `0.0027` | `0.0003` | `[-0.000, 0.038]` | `[-89.0, -22.0]` | `[41.0, 52.0]` | `0.000` | **PASS** |
| `spear` | `combo_spear` | `0.0107` | `0.0003` | `[-0.011, 6.596]` | `[-103.5, -22.0]` | `[20.6, 59.2]` | `2.127` | **PASS** |
| `kanabo` | `idle_kanabo` | `0.0004` | `0.0003` | `[-0.000, 0.009]` | `[-35.5, -33.5]` | `[15.6, 58.0]` | `0.000` | **PASS** |
| `kanabo` | `run_start` | `0.0089` | `0.0003` | `[-0.011, 1.889]` | `[-99.4, -32.3]` | `[16.4, 61.1]` | `1.005` | **PASS** |
| `kanabo` | `run_loop` | `0.0024` | `0.0114` | `[-0.000, 1.766]` | `[-103.5, -49.6]` | `[6.0, 63.9]` | `2.126` | **PASS** |
| `kanabo` | `run_stop` | `0.0104` | `0.0003` | `[-0.001, 1.686]` | `[-99.3, -33.5]` | `[18.0, 60.1]` | `0.017` | **PASS** |
| `kanabo` | `jump_start` | `0.0036` | `0.0003` | `[-0.000, 6.596]` | `[-83.9, -32.3]` | `[24.4, 58.0]` | `0.000` | **PASS** |
| `kanabo` | `fall_loop` | `0.0000` | `0.0003` | `[4.404, 5.701]` | `[-72.0, -44.0]` | `[24.6, 58.0]` | `0.000` | **PASS** |
| `kanabo` | `land` | `0.0027` | `0.0003` | `[-0.000, 0.039]` | `[-89.2, -32.3]` | `[29.1, 60.0]` | `0.000` | **PASS** |
| `kanabo` | `combo_kanabo` | `0.0104` | `0.0114` | `[-0.011, 6.596]` | `[-103.5, -32.3]` | `[6.0, 63.9]` | `2.126` | **PASS** |
| `offhand` | `idle_offhand` | `0.0003` | `0.0000` | `[-0.000, 0.011]` | `[-26.4, -23.3]` | `[41.2, 56.0]` | `0.000` | **PASS** |
| `offhand` | `run_start` | `0.0137` | `0.0000` | `[-0.011, 2.102]` | `[-98.0, -22.0]` | `[42.0, 68.0]` | `0.856` | **PASS** |
| `offhand` | `run_loop` | `0.0022` | `0.0000` | `[-0.000, 2.109]` | `[-103.5, -40.1]` | `[54.2, 96.0]` | `2.127` | **PASS** |
| `offhand` | `run_stop` | `0.0107` | `0.0000` | `[-0.000, 2.027]` | `[-95.4, -23.3]` | `[42.0, 68.0]` | `0.018` | **PASS** |
| `offhand` | `jump_start` | `0.0033` | `0.0000` | `[-0.000, 6.596]` | `[-83.9, -22.0]` | `[42.0, 56.0]` | `0.000` | **PASS** |
| `offhand` | `fall_loop` | `0.0000` | `0.0000` | `[4.404, 5.701]` | `[-72.0, -44.0]` | `[51.0, 57.0]` | `0.000` | **PASS** |
| `offhand` | `land` | `0.0027` | `0.0000` | `[-0.000, 0.038]` | `[-89.0, -22.0]` | `[42.0, 63.0]` | `0.000` | **PASS** |
| `offhand` | `combo_offhand` | `0.0107` | `0.0000` | `[-0.011, 6.596]` | `[-103.5, -22.0]` | `[41.2, 96.0]` | `2.127` | **PASS** |
| `swap` | `weapon_swap_idle` | `0.0021` | `0.0000` | `[-0.000, 0.007]` | `[-47.4, -22.4]` | `[6.0, 75.8]` | `0.000` | **PASS** |
| `swap` | `weapon_swap_run` | `0.0022` | `0.0000` | `[-0.000, 2.109]` | `[-103.5, -40.1]` | `[20.6, 96.0]` | `2.127` | **PASS** |
| `swap` | `weapon_swap_recovery` | `0.0027` | `0.0000` | `[-0.000, 0.039]` | `[-89.2, -22.0]` | `[6.4, 60.0]` | `0.000` | **PASS** |

*Todos os ciclos fechados (`idle_*`, `run_loop`, `fall_loop`) apresentaram `loop_pos_gap = 0.00000 blk` e `loop_ang_gap = 0.0000°`. Nenhuma amostra apresentou inversão de joelho (`max <= -22.0° <= 0.5°`), inversão de cotovelo (`min >= 6.0° >= -1.0°`) ou penetração no solo (`sole_y_min >= -0.011 BB`, ponta da arma >= `13.0 BB`).*

**Métricas adicionais registradas por clipe em `rig_exact_kinematics_telemetry.json`:**
- **`root_drift_max_blocks`:** `0.0000` em todos os **35 / 35** clipes avaliados.
- **Cotovelos isolados (`elbow_r_rx_range_deg` vs `elbow_l_rx_range_deg`):** nas armas de duas mãos (`longsword`, `spear`, `kanabo`), o cotovelo direito percorre `41.0–63.9°` enquanto o esquerdo (solver IK) percorre `6.0–59.2°`; em `offhand/run_loop`, o braço direito com espada curta oscila `68.0–96.0°` e o esquerdo com talismã mantém guarda em `54.2–61.8°`.
- **Tórax e clavículas ativos:** `chest_rx_range_deg` varia globalmente em `[-10.0°, +3.9°]`; `chest_ry_range_deg` percorre `[-6.5°, +6.5°]` em todos os `run_loop`s; `clavicle_activity_span_deg` registra `0.26–1.80°` em `idle_*`, `4.78–8.29°` em `run_loop` e máximo de `28.42°` em `weapon_swap_run` (`0.0°` apenas nas poses de ombro fixo como `fall_loop` 2H e `offhand` `jump_start`/`land`).

### 4.3 Comparação Direta vs. Baseline Reprovado `b19edbe8`
O arquivo visual `comparacao_baseline_b19edbe8/side_by_side_vs_rejected_b19edbe8.png` contrapõe os contact sheets stick-figure de `rodada-20261110-1925-locomocao-poses-gates/` com os novos renders multi-ângulo reais do Blockbench Desktop:
- **Apresentação:** substituição integral do renderer linear 2D por personagem completo com armadura indigo/dourada, núcleo frontal em ciano, botas simétricas e 5 modelos de armas 3D.
- **Mecânica articular:** contrarrotação de clavícula/tórax, flexão contínua de joelhos (`-22°` a `-103.5°`) e cotovelos (`6°` a `96°`), suporte plantar compensado sem deslizamento (`<= 0.0137 blk`) e empunhadura bimanual travada (`<= 0.0187 blk`).
- **Vídeos contínuos reais:** **20 MP4s** em `videos_20fps/` codificados a **20.0 FPS reais** (`h264`, `yuv420p(progressive)` em `Left + Front-Right`, quadros fonte `960x380` em `videos_manifest.json` alinhados pelo muxer `macro_block_size=8` para fluxo `960x384`, entre `16.196 B` e `94.195 B`, todos catalogados em `videos_20fps/videos_manifest.json` e `manifesto-sha256.json`).

---

## 5. Inventário de Artefatos e Comandos Reprodutíveis

- **Scripts autorais:**
  - `tools/lab_d_qa/d9_rig_calibration_and_d0.py`
  - `tools/lab_d_qa/d9_rig_and_weapons.py`
  - `tools/lab_d_qa/d9_motion_library.py`
  - `tools/lab_d_qa/d9_qa_videos_and_metrics.py`
- **Modelos e Animações de Laboratório (`Bleach-Modpack-design/tools/models/lab/antigravity/rodada_20261110_2115/`):**
  - `ag_d_v3_{longsword,spear,kanabo,offhand,swap}.{bbmodel,geo.json,animation.json}` (+ arquivos de sonda de calibração `ag_d_v3_calib*`, `ag_d_v3_rz_probe*`).
- **Comandos executados com exit code 0:**
  - `python tools\lab_d_qa\d9_rig_and_weapons.py` (Blockbench D0 export + `check_model`/`check_rig`/round-trip + 4 multiviews)
  - `python tools\lab_d_qa\d9_motion_library.py` (injeção das bibliotecas de movimento e export `.animation.json`)
  - `python tools\lab_d_qa\d9_qa_videos_and_metrics.py --full` (telemetria FK, 18 contact sheets multi-ângulo, comparação `b19edbe8` e 20 MP4s a 20 FPS no Blockbench Desktop 5.2.2)
  - `python tools\lab_d_qa\d9_qa_videos_and_metrics.py --metrics-only` (regeração da telemetria FK estendida nos 35 clipes com captura das métricas separadas de raiz, cotovelos, tórax e clavículas)
- **Integridade:** Todas as **85 entradas** com somas SHA-256 e tamanhos exatos em bytes estão consolidadas em `Docs/poderes/qa/antigravity/d/rodada-20261110-2115-rig-locomocao-visual/manifesto-sha256.json`.
