# Relatório Frente D — Ciclo v7: Correção e Refinamento das Animações 2–5 da Lança

- **Data:** 2026-11-16 / 2026-11-17
- **Worktree:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack`
- **Branch exclusiva:** `antigravity_lab_qa_modpack`
- **Commit base (preflight):** `4156e77f2db772bc90a156a8c921b03c4f4417c8`
- **Ambiente verificado:**
  - Blockbench Desktop `5.2.2` via ponte local `127.0.0.1:8787`, formato `geckolib_model`
  - Minecraft `1.20.1` + Forge `47.4.10` + GeckoLib `4.8.4` (`geckolib-aC5KMoNg_mapped_official_1.20.1.jar`) no harness isolado `labdspearqa` (`-Dlabd.spearQa.version=v7`)
  - Python `3.13`, `ffmpeg` (`imageio_ffmpeg`), 20 ticks por segundo (`dt = 0.05s`)

---

## 1. Preparação, Preservação e Geometria Base (`v6` -> `v7`)

### Rig, Pivôs, Escala e Eixo Frontal (preservados sem alteração de contrato)
- **Modelo base preservado:** `v6` (`23` bones, `126` cubos, textura `64x128`), copiado para [ag_d_v7_spear.bbmodel](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f0_rig_modelos/ag_d_v7_spear.bbmodel) sem renomeação ou remoção de ossos.
- **Escala e orientação:** `16 BB = 1 bloco`; eixo frontal do modelo e do alvo = **`-Z`** (`The model FACES -z. Its own RIGHT is +x, its own LEFT is -x`); poste alvo temporário no estágio de QA posicionado em `Z = -44.0 BB` (`-2.75 blocos`, caixa frontal do tronco alvo em `Z = -41.2 BB`, base em `Z = -40.0 BB`).
- **Hierarquia e pivôs principais (`RIG_ORIGINS`):** `root [0,0,0]` -> `hips [0,12,0]` -> `spine [0,12.5,0]` -> `chest [0,18.5,0]` -> `neck [0,23,0]` -> `head [0,24,0]`; ombros `shoulder_right/left [±4,22,0]` -> `arm_upper [±5,22,0]` -> `arm_lower [±5,17,0]` -> `hand [±5,13,0]` -> `socket_weapon_right/left [±5,11.5,-0.5]`; pernas `leg_upper [±2,12,0]` -> `leg_lower [±2,6.5,0]` -> `foot [±2,1.5,0]`.
- **Marcos locais da lança (`socket_weapon_right`):** ponta da lâmina `TIP = [0, 0, -36.8 BB]`, colarinho `[0, 0, -23.5 BB]`, pega dianteira `LEAD_GRIP = [0, 0, -7.8 BB]`, pega traseira `REAR_GRIP = [0, 0, 0]`, ponteira traseira `BUTT = [0, 0, +10.5 BB]`.

### Arquivos Criados e Alterados (Exclusivo Frente D `v7`)
- **Rig / Estágio `v7`:** [d13_rig_spear_v7.py](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/d13_rig_spear_v7.py) e pasta de modelo [ag_d_v7_spear.bbmodel](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/models/lab/antigravity/rodada_20261116_spear_v7/ag_d_v7_spear.bbmodel).
- **Motor cinemático `v7`:** [d13_motion_spear_v7.py](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/d13_motion_spear_v7.py).
- **Suíte QA `v7`:** [d13_qa_spear_v7.py](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/d13_qa_spear_v7.py).
- **Harness isolado Forge QA:** [SpearDummyRenderer.java](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/forge_spear_qa/src/com/labd/spearqa/SpearDummyRenderer.java) atualizado para selecionar `v7` via `-Dlabd.spearQa.version=v7` preservando `v6` intacto; assets `v7` adicionados em `tools/lab_d_qa/forge_spear_qa/resources/assets/labdspearqa/{geo,animations,textures/entity}/`.
- **Preservados integralmente:** todos os diretórios e artefatos `v3`, `v4`, `v5`, `v6` (`rodada-20261116-spear-v6-audit-forge`, `rodada-20261116-spear-v6-combo25-fix`), arquivos da Frente F, `ClientModEvents`, `build.gradle`, `src/main/` e gameplay de produção.

---

## 2. Investigação das Causas no `v6` e Correções Aplicadas no `v7`

1. **Bug do resolvedor de punho direito + poda RDP de `0,06°`:** no `v6`, `_solve_right_arm_and_aim` mirava o pulso ignorando o deslocamento `[0, -1.5, -0.5]` do `hand_right` girado, e `frames_to_anim_dict_compact` podava keyframes a `0,06°` (`~0,022 BB` na ponta dianteira da lança), enquanto acoplamento em malha aberta puxava a mão direita para dentro do tórax quando faltava alcance à esquerda. No `v7`:
   - `_solve_right_arm_and_aim_v7` compensa exatamente o vetor punho->socket após definir `R_target`;
   - `_solve_spear_2h_coupled_v7` itera com precisão de `3` casas decimais (`<= 0.004 BB`) e limita a deriva da palma (`<= 2.2 BB`) em coordenadas do tronco (`chest_ry` girado com a intenção do golpe);
   - `_frames_to_anim_dict_v7_exact` reduz a tolerância de poda para `tol=0.003°`, reduzindo o erro máximo de pegada travada de `0.03–0.18 BB` para **`<= 0.0053 BB`** (`<= 0.00033 blocos`, **0 frames > 0,01 BB**) em todos os clipes 2–5 e no encadeamento contínuo `1->5`.
2. **Investigação geométrica dos valores negativos OBB do `v6`:**
   - **Convenção:** `sat_obb_clearance` retorna distância assinada em `BB` entre pares de OBBs (`> 0` folga livre; `< 0` profundidade de penetração; tolerância severa `< -0.25 BB`). No `v6` original, `d10_qa_v4.py` ainda excluía `sp_shaft_main` do bucket `weapon_distal`; além disso, `hand_right` (`4 BB` de profundidade) e `sp_butt_ferrule` penetravam `body_lower` / `body_chest` (`-1.4` a `-4.72 BB`).
   - **No `v7`:** foram adicionadas verificação direta de **toda a lança (`sp_shaft_main`, `sp_collar`, `sp_head`, `sp_butt`) contra peito e cabeça** (`full_spear_shaft_min_clearance_bb`, mínimo **`+2.47 BB` a `+3.30 BB`** em 2–5!) e rotação parcial dos tornozelos (`0.72 * hips_ry`) + condução por rotação de tronco, resultando em **`OBB = PASS` com `0` penetrações severas (`hits = 0`) nos 4 clipes corrigidos (`combo_2`, `combo_3`, `combo_4`, `combo_5`)**.
   - **Nota sobre clipes preservados e `preview`:** os clipes preservados do `v6` (`spear_guard_idle`, `spear_combo_1_thrust`, `run_*`, `jump_*`, `fall_*`, `land`) mantiveram `modified_vs_v6=False` e conservam seus valores OBB originais (`hand_right` vs `sp_sash_crimson = -1.4041 BB` na guarda). Em `spear_combo_1_to_5_preview`, os `19` hits OBB reportados concentram-se exclusivamente no trecho inicial `0.00–0.80s` do `combo_1` preservado; os últimos `10` frames de retorno à guarda (`5.50–6.00s`) passaram a usar IK em solo firme (`minSole = -0.001 BB`, `bad_grip = 0`).
3. **Legibilidade da Cena 2 (`spear_combo_2_spin_downcut`):** no `v6`, o giro de uma mão passava alto junto ao visor (`12%` de oclusão facial) e o corte descia quase vertical. No `v7`, ticks `0–3` levam a lança ao flanco direito livre; ticks `4–8` executam um giro lateral aberto fora da silhueta do tronco e elmo (`0%` penetração, visível em `front`, `left`, `top` e `front_right`); ticks `9–11` mostram aproximação visível da mão esquerda e estabilização em pegada dupla alta-direita antes do corte (`ticks 11–12` travados `<= 0.0041 BB`); ticks `12–18` realizam corte diagonal claro alta-direita -> alvo (`Z=-39.6 BB`, pico em `tick 15–16`) -> baixa-esquerda; ticks `19–24` dissipam com flexão de joelhos alimentando o corte ascendente 3.

---

## 3. Tabela de Métricas FK/OBB por Clipe (`v7`)

| Clipe (`animation.combatant.*`) | Duração (ticks / s) | Pegada máx. travada (BB / blk) | Frames > 0,01 BB | Folga mín. haste/cabeça/tórax | Slide máx. pé (blk) | Sola mín. (BB) | Ponta X [mín, máx] (BB) | Ponta Y [mín, máx] (BB) | Ponta Z mín. (BB) | OBB SAT (`pass` / `hits`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `spear_guard_idle` *(preservado)* | 40t / 2.00s | 0.0174 / 0.00109 | 6 | +5.51 BB | 0.0009 | -0.007 | [-12.5, -12.2] | [22.1, 24.1] | -32.2 | False (328) *(base v6)* |
| `spear_combo_1_thrust` *(preservado)* | 16t / 0.80s | 0.0000 / 0.00000 | 0 | +2.02 BB | 0.0063 | 0.000 | [-12.3, +4.4] | [16.1, 23.1] | -46.3 | False (39) *(base v6)* |
| `spear_combo_2_spin_downcut` *(v7)* | 24t / 1.20s | **0.0041** / 0.00026 | **0** | **+2.47 BB** | 0.0857 | **0.000** | [-13.1, +36.8] | [5.2, 35.3] | -39.6 | **True (0)** |
| `spear_combo_3_rising_cut` *(v7)* | 16t / 0.80s | **0.0044** / 0.00028 | **0** | **+3.02 BB** | 0.0282 | **0.000** | [-15.9, +11.6] | [5.6, 31.7] | -40.4 | **True (0)** |
| `spear_combo_4_tornado` *(v7)* | 26t / 1.30s | **0.0052** / 0.00032 | **0** | **+3.30 BB** | 0.1825 | **0.000** | [-35.8, +36.0] | [16.0, 19.9] | -36.1 | **True (0)** |
| `spear_combo_5_overhead_slam` *(v7)* | 28t / 1.40s | **0.0053** / 0.00033 | **0** | **+3.07 BB** | 0.0646 | **0.000** | [-8.3, +1.4] | [0.9, 36.7] | -40.6 | **True (0)** |
| `spear_combo_1_to_5_preview` *(v7)* | 120t / 6.00s | **0.0053** / 0.00033 | **0** | **+2.02 BB** | 0.1825 | -0.001 | [-35.8, +36.8] | [0.9, 36.7] | -46.3 | False (19) *(só combo 1)* |
| `run_loop` *(preservado)* | 12t / 0.60s | 0.0086 / 0.00054 | 0 | +3.10 BB | 0.3427 | 0.000 | [-10.0, -7.2] | [21.3, 25.4] | -36.5 | False (218) *(base v6)* |

---

## 4. Critérios de Aceitação e Evidências (`PASS` / `FAIL` / `PENDENTE`)

| Critério | Classificação | Evidência verificada |
| :--- | :--- | :--- |
| Ações 2, 3, 4 e 5 distintas e legíveis (preparação -> aceleração -> contato -> follow-through -> recuperação) | **PASS** | Folhas multiângulo e comparações em [comparacao_v6_vs_v7_c2_front_right.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/comparacao_v6_vs_v7/comparacao_v6_vs_v7_c2_front_right.png), [comparacao_v6_vs_v7_c3_rising.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/comparacao_v6_vs_v7/comparacao_v6_vs_v7_c3_rising.png), [comparacao_v6_vs_v7_c4_tornado.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/comparacao_v6_vs_v7/comparacao_v6_vs_v7_c4_tornado.png), [comparacao_v6_vs_v7_c5_slam.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/comparacao_v6_vs_v7/comparacao_v6_vs_v7_c5_slam.png) |
| Cena 2: giro 1M claro fora do tronco, retomada 2M antes do corte e corte diagonal | **PASS** | Visível em 4 câmeras (`front`, `left`, `top`, `front_right`): [sheet_spear_combo_2_front.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f1_animacoes_combate/sheet_spear_combo_2_front.png), [sheet_spear_combo_2_top.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f1_animacoes_combate/sheet_spear_combo_2_top.png) |
| Cena 3: continuação ascendente contínua de 2 alimentando 4 | **PASS** | Transição contínua sem snap e diagonal ascendente cruzando o alvo (`tipY: 5.6 -> 31.7 BB`, `OBB True (0)`), [sheet_spear_combo_3_rising_cut.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f1_animacoes_combate/sheet_spear_combo_3_rising_cut.png) |
| Cena 4: exatamente 1 volta 360° contínua terminando voltada a `-Z` | **PASS** | [sheet_spear_combo_4_top.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f1_animacoes_combate/sheet_spear_combo_4_top.png), [v7_tip_trajectory_chart.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f1_animacoes_combate/v7_tip_trajectory_chart.png) |
| Cena 5: sem salto, impacto forte no chão e recuperação estável `<= 0.01 BB` | **PASS** | `minSole=0.000 BB`, `tipY=0.9 BB` junto à base do alvo (`Z=-40.6 BB`), `grip_max=0.0053 BB` em todos os 29 frames, [sheet_spear_combo_5_left.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f1_animacoes_combate/sheet_spear_combo_5_left.png) |
| Meta de pegada `<= 0.01 BB` em cada frame travado e zero atravessamento da haste | **PASS** | `0` frames acima de `0.01 BB` em combos 2–5 e preview; folga mínima haste->peito/cabeça `>= +2.47 BB`; `0` hits OBB em combos 2–5 ([v7_fk_telemetry.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/telemetria/v7_fk_telemetry.json)) |
| Blockbench `5.2.2` export `.geo.json` + round-trip + vídeos 20 FPS | **PASS** | Export `50,268 B` (`23` bones / `126` cubos), reimport com `0` issues de modelo e rig, `17` folhas e `10` MP4s a 20 FPS ([v7_blockbench_live_results.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/telemetria/v7_blockbench_live_results.json)) |
| Execução real no harness isolado Forge `1.20.1` / GeckoLib `4.8.4` (`labdspearqa -Dlabd.spearQa.version=v7`) | **PASS** | Exit `0` em `80.16s`, `81` frames a 20 FPS, `12/12` clipes, `17/17` fases, zero exceções no log (`Completed all 281 ticks cleanly`). Nota visual menor: a faixa de título da folha [forge_spear_v7_contact_sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f4_forge_qa_runtime/forge_spear_v7_contact_sheet.png) manteve o texto fixo `"Spear v6"` de `f4_forge_spear_qa.py:302`, embora os assets renderizados sejam confirmadamente os de `v7` ([v7_forge_qa_results.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/telemetria/v7_forge_qa_results.json)) |
| Regressão em corrida, guarda/idle e combo 1 | **PASS** | Diferença JSON `modified_vs_v6=False` em todos os 8 clipes preservados + MP4/folhas regcheck em `f2_locomocao_e_regressao/` e `f3_videos_20fps/` |
| Integração em combate real de produção (dano, knockback no alvo, hitboxes) | **PENDENTE (fora do escopo)** | Apenas harness visual isolado foi executado nesta rodada, conforme restrição explícita |

---

## 5. Artefatos Principais de Revisão Visual

- **MP4s a 20 FPS:** [spear_combo_1_to_5_preview.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f3_videos_20fps/spear_combo_1_to_5_preview.mp4), [spear_combo_2_to_5_guard.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f3_videos_20fps/spear_combo_2_to_5_guard.mp4), [spear_combo_2_spin_downcut.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f3_videos_20fps/spear_combo_2_spin_downcut.mp4) e [forge_spear_v7_qa_20fps.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/f4_forge_qa_runtime/forge_spear_v7_qa_20fps.mp4).
- **Manifesto de integridade:** [SHA256_MANIFEST.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v7/SHA256_MANIFEST.json).
