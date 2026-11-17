# Frente D — Relatório de Refinamento Biomecânico e Validação da Lança v9 (Combos 2, 3 e 4)

**Status:** CONCLUÍDO NO ESCOPO SOLICITADO — **PENDENTE APROVAÇÃO HUMANA** (sem merge, sem push, sem alteração em produção)  
**Data:** 2026-11-17  
**Plano seguido:** Página Notion *"Frente D — Handoff de correção da lança v8 (C2–C4)"* (`41b73e56-8a1c-8105-91c3-e170a23e6495`)  
**Worktree / Branch exclusivos:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack` | branch `antigravity_lab_qa_modpack`  
**Commit #1 (baseline v8 preservado):** `e8cb64383eaaefcaf98bf0c4eb8227a7544acb19` (`chore(frente-d): preserve v8 spear baseline (C2-C4) before biomechanical v9 refinement`)

---

## 1. Resumo Executivo

Sobre o baseline `v8` preservado em commit local próprio (`e8cb6438`), a iteração **v9** refinou exclusivamente **Combo 2**, **Combo 3** e **Combo 4**, preservando integralmente o rig (`23` bones, `126` cubos, pivôs, UVs, textura `64x128`, escala `16 BB = 1 bloco`) e os **9/9 clipes restantes** bit-a-bit idênticos ao `v8` (`all_preserved_equal = true`):

- **Combo 2 (`spear_combo_2_spin_downcut` — `24 ticks / 1.20 s`):** Mantém giro controlado com 1 mão (`dTipY max = 8.25 BB/t`, `tk 5->6 = +8.25 BB`) e troca de pegada legível (`ticks 9–10`), com recuo do centro de massa para a perna traseira (`hips.z = +0.26 BB`), acompanhamento visual da cabeça no alvo, chicote cinético `quadril -> tronco -> braço -> ponta`, acento breve de contato no alvo (`tip.z = -38.80 BB`), absorção nos joelhos e saída baixa equilibrada (`exit_low_tip_bb = [-14.50, 6.45, -34.86]`). `0` penetrações OBB severas (`min_clr = -0.202 BB`), deslize `0.0001 blk/t`, `sole_y = 0.000`, `grip_locked = 0.0003 blk`.
- **Combo 3 (`spear_combo_3_rising_cut` — `18 ticks / 0.90 s`):** Parte exatamente da saída baixa do Combo 2 (`seam C2->C3 = 0.0000° / 0.0000 BB`), executa compressão curta de joelhos/quadril, aceleração não uniforme em chicote de pernas/quadril para tronco/ponta em diagonal ascendente (`tip.y = 4.24 -> 33.79 BB`, cruzando `z = -38.11 BB` no alvo) até guarda alta pronta para o Combo 4 (`end_high_tip_bb = [1.15, 33.79, -34.23]`). `0` penetrações OBB severas (`min_clr = -0.047 BB` vs `-0.229 BB` no `v8`), deslize `0.0002 blk/t`, `sole_y = 0.000`, `grip_locked = 0.0003 blk`.
- **Combo 4 (`spear_combo_4_tornado` — `20 ticks / 1.00 s`, varredura circular rápida e plantada):** Substitui o efeito tornado/peão por varredura circular baixa de alta velocidade na altura do abdômen (`active_tip_y = [15.02, 16.09] BB`, banda de `1.07 BB`) com giro ativo de ~360° concentrado em `0.50 s` (`t=0.20..0.70 s`, picos de `~39–40°/tick` ≈ `780–800°/s`, ~2× mais rápido que o ciclo anterior de `1.00 s`). Eixo corporal permanece vertical (`hips_pitch in [-2.0°, -1.0°]`, `chest_rx in [-4.0°, +2.5°]`, `chest_rz in [-2.0°, 0.0°]`, rolamento nulo), passos circulares curtos sem cruzamento de coxas (`0` penetrações OBB severas, `min_clr = -0.189 BB`), freio em apoio duplo plantado (`0.80..1.00 s`) e retorno exato para o Combo 5 (`360.0° == 0.0° mod 360°`, `seam C4->C5 = 0.01° / 0.0000 BB`). Deslize máximo `0.0003 blk/t`, `grip_locked = 0.0007 blk`.

---

## 2. Preservação de Baseline (`v8` -> `v9`)

| Clipe | Duração | Status em `v9` | Igualdade exata vs `v8` |
|---|---:|---|---|
| `spear_guard_idle` | `2.00 s` (`40 t`) | Preservado | `true` |
| `spear_combo_1_thrust` | `0.80 s` (`16 t`) | Preservado | `true` |
| `spear_combo_5_overhead_slam` | `1.40 s` (`28 t`) | Preservado | `true` |
| `run_start` | `0.30 s` (`6 t`) | Preservado | `true` |
| `run_loop` | `0.60 s` (`12 t`) | Preservado | `true` |
| `run_stop` | `0.40 s` (`8 t`) | Preservado | `true` |
| `jump_start` | `0.35 s` (`7 t`) | Preservado | `true` |
| `fall_loop` | `0.60 s` (`12 t`) | Preservado | `true` |
| `land` | `0.35 s` (`7 t`) | Preservado | `true` |

Arquivos preservados dos ciclos anteriores (`v3..v8`, inclusive downloads de referência `f3_videos_20fps/` da rodada `v8` com hashes SHA-256 conferidos) não foram sobrescritos.

---

## 3. Tabela Quantitativa Comparativa (`v8` vs `v9`)

| Clipe / Métrica | Referência `v8` | Refinamento `v9` | Observação |
|---|---:|---:|---|
| **Combo 2** (`24 t / 1.20 s`) | | | |
| `locked_max_grip_blk` | `0.0003` | `0.0003` | `<= 0.0049 BB` nos ticks 11–24 |
| `max_foot_slide_blk` | `0.0060` | `0.0001` | Base totalmente plantada no corte |
| `min_sole_bb` | `0.000` | `-0.000` | Sem afundar piso |
| `obb_severe_hits` / `min_clr_bb` | `0` / `-0.165` | `0` / `-0.202` | `obb_collision_pass = true` |
| `twirl_max_abs_dy_bb` (1M) | `8.31` | `8.25` | Sem salto abrupto nos ticks 5–6 |
| **Combo 3** (`16 t` -> `18 t / 0.90 s`) | | | |
| `locked_max_grip_blk` | `0.0003` | `0.0003` | `max_grip_bb = 0.0049` |
| `max_foot_slide_blk` | `0.0030` | `0.0002` | Passo final estável sem deslize |
| `min_sole_bb` | `0.000` | `-0.000` | Sem afundar piso |
| `obb_severe_hits` / `min_clr_bb` | `0` / `-0.229` | `0` / `-0.047` | Ganho de folga tronco/elmo |
| `start_low_tip_bb -> end_high_tip_bb` | `6.74 -> 33.74` | `6.45 -> 33.79` | Subida contínua pela zona do alvo |
| **Combo 4** (`30 t` -> `20 t / 1.00 s`) | | | |
| `locked_max_grip_blk` | `0.0003` | `0.0007` | Pico `0.0116 BB` (`< 0.001 blk`) |
| `max_foot_slide_blk` | `0.0088` | `0.0003` | Pivôs/passos rápidos sem patinação |
| `min_sole_bb` | `0.000` | `-0.001` | Freio duplo plantado `0.80..1.00 s` |
| `obb_severe_hits` / `min_clr_bb` | `0` / `-0.184` | `0` / `-0.189` | Zero cruzamento de coxas ou toque no torso |
| `active_tip_y_min_max_bb` (banda) | `[15.55, 16.34]` (`0.79`) | `[15.02, 16.09]` (`1.07`) | Altura abdominal durante giro rápido (`0.50 s`) |
| Eixo (`hips_pitch` / `chest_rx` / `chest_rz`) | — | `[-2,-1]` / `[-4,2.5]` / `[-2,0]` | Postura vertical estável |
| Erro retorno `mod 360°` | `0.0°` | `0.0°` | `360.0° == 0.0°` |
| **Costuras de Transição** | | | |
| `c2_end -> c3_start` (`t=1.20 s`) | `0.0° / 0.0 BB` | `0.0° / 0.0 BB` | Continuidade exata |
| `c3_end -> c4_start` (`t=2.10 s`) | `0.0° / 0.0 BB` | `0.0° / 0.0 BB` | Continuidade exata |
| `c4_end -> c5_start` (`t=3.90 s`) | `0.0° / 0.0 BB` | `0.01° / 0.0 BB` | Continuidade sem salto |
| `2 -> 3 -> 4 preview` (`62 t / 3.10 s`) | — | `0` hits OBB (`-0.202 BB`) | `grip=0.0007`, `slide=0.0003` |

> **Nota transparente sobre `c1_end -> c2_start`:** No JSON independente de métricas específicas (`v9_specific_metrics.json`), `spear_combo_1_thrust` isolado (`end_to_attack2_gather=False`, preservado bit-a-bit de `v6/v7/v8`) diverge da entrada `t=0` de `Combo 2` em `45.11° / 0.40 BB` porque a cadeia encadeada `spear_combo_1_to_5_preview` usa `end_to_attack2_gather=True` no Combo 1 especificamente para unir `1 -> 2` sem corte seco.

---

## 4. Verificações em Blockbench `5.2.2` e Forge `1.20.1` (Harness Isolado)

1. **Blockbench Desktop `5.2.2` (live MCP bridge):**
   - `check_model`: `126` cubos, `23` grupos, textura `64x128`, `issue_count = 0`.
   - `check_rig`: rig humanóide (`23` bones, eixo frontal `-Z`, direita `+X`), `issue_count = 0`, `ready_to_animate = true`.
   - `audit_complexity`: `verdict = "acceptable"` (`standard mob / NPC`).
   - Exportação Bedrock (`ag_d_v9_spear.export.geo.json`): `50268` bytes, `23` bones, `126` cubos.
   - Round-trip `.bbmodel` salvo (`ag_d_v9_spear.roundtrip.bbmodel`) e recarregado: `roundtrip_import_ok = true`, `check_model issues = 0`, `check_rig issues = 0`, `14` clipes presentes.
   - Renderização visual a `20 FPS`: `21` folhas/pranchas PNG (`board_*_v9.png`, `sheet_*_all_*.png` em `front_right`, `front`, `left`, `top`, `sheet_spear_transitions_2_3_4_v9.png`, `sheet_spear_combo_1_to_5_preview.png`, regressões), `12` comparações diretas lado a lado em `comparacao_v8_vs_v9/` e `11` vídeos `.mp4` em `f3_videos_20fps/`.
2. **Minecraft Forge `1.20.1` (`47.4.10`) + GeckoLib `4.8.4` (`-Dlabd.spearQa.version=v9`):**
   - `ForgeQaHarness.java` atualizado com `C3_EXTRA = 2` e `C4_EXTRA = -4` para `v9` (`C3 = 18t`, `C4 = 20t`, mantendo `v6/v7/v8` intactos).
   - Execução limpa (`returncode = 0`, `70.70 s`, `had_exception_in_log = false`, `completed_marker_in_log = true`).
   - Reproduzidos todos os `12` clipes GeckoLib e todas as `17` fases (`guard_idle`, `combo_1..5`, `loco_*`, `interrupt_*`, `f5_third_person_check`); capturados `93` frames / `forge_spear_v9_qa_20fps.mp4` (`4.65 s` a `20 FPS`, SHA-256 `c8f3c902068a2f1109654ee039c2d41ed7c54e5c3f9bf16d126807b8a60f2997`) + `forge_spear_v9_contact_sheet.png`.
   - **Limite explícito:** Este harness valida exclusivamente carregamento de `.geo.json`/`.animation.json`/textura, transição de estados de animação no GeckoLib e câmera/renderização isolada no cliente Forge. **Não comprova** hitboxes reais de combate, detecção de dano em produção, sincronismo autoritativo em servidor multiplayer, kit Quincy ou sistemas da Frente F.

---

## 5. Pendências Reais e Próxima Ação

- **Aprovação visual humana:** Vídeos `.mp4` (`f3_videos_20fps/`, `f4_forge_qa_runtime/`), folhas todos os frames (`f1_animacoes_combate/`), pranchas biomecânicas e comparações `v8 vs v9` (`comparacao_v8_vs_v9/`) aguardam inspeção humana antes de qualquer decisão de integração em gameplay de produção.
- **Git / Integração:** Branch atual contém apenas os dois commits locais solicitados (`e8cb6438` baseline `v8` + commit da revisão `v9`); **nenhum merge, push, reset ou rebase foi executado**.

---

## 6. Inventário de Arquivos (`rodada-20261117-spear-v9`)

- **Scripts:**
  - `tools/lab_d_qa/d15_rig_spear_v9.py`
  - `tools/lab_d_qa/d15_motion_spear_v9.py`
  - `tools/lab_d_qa/d15_qa_spear_v9.py`
  - `tools/lab_d_qa/forge_spear_qa/src/com/labd/spearqa/ForgeQaHarness.java`
- **Modelos e Assets (`tools/models/lab/antigravity/rodada_20261117_spear_v9/` e cópia em `f0_rig_modelos/` e `forge_spear_qa/resources/assets/labdspearqa/`):**
  - `ag_d_v9_spear.bbmodel`, `ag_d_v9_spear.roundtrip.bbmodel`, `ag_d_v9_spear_qa_stage.bbmodel`
  - `ag_d_v9_spear.export.geo.json`, `ag_d_v9_spear.animation.json`, `ag_d_combatant_v9_spear_texture.png` (`ag_d_combatant_v9_spear.png` no harness)
- **Evidências (`Docs/poderes/qa/antigravity/d/rodada-20261117-spear-v9/`):**
  - `f1_animacoes_combate/` (pranchas biomecânicas C2–C4, gráfico `v9_tip_trajectory_chart.png`, folhas de todos os frames por ângulo, `sheet_spear_transitions_2_3_4_v9.png`, `sheet_spear_combo_2_to_4_all.png`, `sheet_spear_combo_1_to_5_preview.png`)
  - `f2_locomocao_e_regressao/` (`combo_1`, `combo_5`, `guard_idle`, `run_loop` regchecks)
  - `f3_videos_20fps/` (11 MP4s contínuos a 20 FPS + câmera lenta `0.33x`)
  - `f4_forge_qa_runtime/` (`forge_spear_v9_qa_20fps.mp4`, `forge_spear_v9_contact_sheet.png`)
  - `comparacao_v8_vs_v9/` (12 comparações visuais diretas `v8` vs `v9`)
  - `telemetria/` (`v9_geometry_hygiene.json`, `v9_specific_metrics.json`, `v9_vs_v8_metrics_delta.json`, `v9_fk_telemetry.json`, `v9_obb_telemetry.json`, `v9_blockbench_live_results.json`, `v9_forge_qa_results.json`)
  - `SHA256_MANIFEST.json`
