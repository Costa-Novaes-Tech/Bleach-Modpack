# Relatório Frente D — Ciclo v8 (Restrito aos Combos 2, 3 e 4 sobre Base v7 Preservada)

- **Data:** 2026-11-17
- **Worktree:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack`
- **Branch exclusiva:** `antigravity_lab_qa_modpack`
- **Commit base (v7 preservado):** `5b5dc54d094f21ff0779e073a9122eecc28f5258`
- **Referência conceitual usada como intenção:** `media_1794931743080_0f0a6a65.jpg` (intenção de silhueta e fluxo, preservando rig/pivôs/escala do modelo)
- **Ambiente verificado:**
  - Blockbench Desktop `5.2.2` via ponte local `127.0.0.1:8787`, codec `bedrock` / formato `geckolib_model`
  - Minecraft `1.20.1` + Forge `47.4.10` + GeckoLib `4.8.4` (`-Dlabd.spearQa.version=v8`) no harness isolado `labdspearqa`
  - Python `3.13`, `ffmpeg` (`imageio_ffmpeg`), 20 ticks por segundo (`dt = 0.05s`)

---

## 1. Preservação Rigorosa do v7 e Contratos

- **Preservados bit-a-bit (`equal_to_v7 = True`, 9/9 clipes):** `spear_guard_idle`, `spear_combo_1_thrust`, `spear_combo_5_overhead_slam`, `run_start`, `run_loop`, `run_stop`, `jump_start`, `fall_loop`, `land` ([v8_specific_metrics.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261117-spear-v8/telemetria/v8_specific_metrics.json)).
- **Rig / Pivôs / Escala / Eixos intactos:** `23` bones, `126` cubos, textura `64x128`, `16 BB = 1 bloco`, frente `-Z`, alvo QA em `Z = -44 BB` (`check_model = 0 issues`, `check_rig = 0 issues`).
- **Escopo estrito:** alterados somente `spear_combo_2_spin_downcut`, `spear_combo_3_rising_cut`, `spear_combo_4_tornado`, e os previews compostos `spear_combo_2_to_4_preview` e `spear_combo_1_to_5_preview`. Kit Quincy, dano, hitboxes e gameplay de produção não foram tocados.

---

## 2. Correções por Clipe (`v7` -> `v8`)

### Combo 2 — `spear_combo_2_spin_downcut` (`24t / 1.20s`, 25 frames)
- **Problema no `v7`:** salto abrupto de ponta entre os ticks `5->6` (`dTipY = +23,32 BB`, `5.17 -> 28.49 BB`) no giro de uma mão e escorregamento de pés (`0,0857 blk`) durante a entrada do corte.
- **Refinamento no `v8`:**
  - Curva contínua única para o giro lateral aberto com uma mão (`ticks 0..8`), reduzindo `max |dTipY/tick|` para **`8,31 BB`** (e `tick 5->6 = +8,31 BB`, quase 3x mais suave);
  - Ampliação limpa de base por passos levantados (`ticks 0..5`) até `L_BASE = [-3.0, 1.5, -4.2]`, `R_BASE = [+3.4, 1.5, +3.3]`, mantendo **ambos os pés ancorados em `0,000 BB` sem escorregar (`slide = 0,0060 blk`)** dos ticks `5` ao `24`;
  - Carga visível na perna traseira direita (`hips_z = +0,30 BB` até `t=0,65s`, tick 13) e preservação do regrip pausado (`ticks 9..10` aproxima, **`ticks 11..24` travados `<= 0,0043 BB`**), seguida de transferência clara de peso à frente (`hips_z -> -3,30 BB` no tick 19) conduzindo o corte diagonal até saída baixa em `[-13.33, 6.74, -35.55] BB`;
  - `OBB SAT = True (0 hits)`.

### Combo 3 — `spear_combo_3_rising_cut` (`16t / 0.80s`, 17 frames)
- **Problema no `v7`:** após o pico em `t=0,40s` (`31,68 BB`), a lança caía de volta para altura de peito em `t=0,80s` (`16,10 BB`), apagando a leitura da subida em silhueta.
- **Refinamento no `v8`:**
  - Parte exatamente da saída baixa do Combo 2 (`emenda c2->c3 = 0,0000°`, `tipY = 6,74 -> 5,03 BB` na carga);
  - Sobe impulsionado por extensão de joelhos e quadril atravessando a zona do alvo em diagonal ascendente (`min tipZ = -37,86 BB`);
  - **Sustenta o final ALTO em silhueta acima do elmo/alvo (`tipY = 33,74..33,92 BB` em `t=0,60..0,80s`)**, pronto para alimentar a preparação do Combo 4, com `grip <= 0,0042 BB`, `slide = 0,0030 blk`, `minSole = 0,000` e `OBB SAT = True (0 hits)`.

### Combo 4 — `spear_combo_4_tornado` (`30t / 1.50s`, 31 frames)
- **Problema no `v7`:** preparação misturada à rotação (`hips_ry: -18° -> -30° -> +360°`) e escorregamento de pés no piso durante pivôs (`slide = 0,1825 blk`).
- **Refinamento no `v8`:**
  - **Preparação separada (`ticks 0..7`, `0,00..0,35s`):** `hips_ry` permanece estritamente em **`0,0°`** (`prep_yaw_delta = 0,0°`) enquanto baixa a lança do final alto do Combo 3 para o plano horizontal e ajusta a base de giro;
  - **Giro ativo de `360,0°` (`ticks 7..27`, `0,35..1,35s`):** `hips_ry` gira continuamente **`0,0° -> +360,0°`** mantendo a ponta em banda quase horizontal (**`[15,55, 16,34] BB`**, variação total **`0,79 BB`**!);
  - **Pivôs e passos alternados sem salto e sem escorregamento:** em todos os frames ao menos um pé fica plantado em `0,000 BB` (`minSole = 0,000`), com passos alternados visivelmente levantados (`+0,3` a `+1,2 BB`) e sincronizados à rotação (`max_foot_slide_blk = 0,0088 blk`, 20x menor que `v7`);
  - **Retorno à orientação inicial e emenda `c4->c5`:** finaliza sólido em `360,0°` (**erro mod 360° = `0,0°`**), com emenda `c3->c4 = 0,0000°`, `c4->c5 (mod 360°) = 0,01°`, `grip <= 0,0049 BB` e `OBB SAT = True (0 hits)`.

---

## 3. Métricas FK / OBB e Costuras (`v8`)

| Clipe (`animation.combatant.*`) | Ticks / s | Pegada máx. travada (BB) | Frames > 0,01 BB | Folga mín. haste/tórax/cabeça | Slide máx. pé (blk) | Sola mín. (BB) | Ponta Y [mín, máx] (BB) | Ponta Z mín. | OBB SAT (`pass` / `hits`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `spear_combo_2_spin_downcut` *(v8)* | 24t / 1.20s | **0.0043** | **0** | +1.631 BB | **0.0060** | **0.000** | [6.74, 35.32] | -38.01 | **True (0)** |
| `spear_combo_3_rising_cut` *(v8)* | 16t / 0.80s | **0.0042** | **0** | +2.962 BB | **0.0030** | **0.000** | [5.03, 33.92] | -37.86 | **True (0)** |
| `spear_combo_4_tornado` *(v8)* | 30t / 1.50s | **0.0049** | **0** | +2.976 BB | **0.0088** | **0.000** | [15.55, 33.74] | -36.30 | **True (0)** |
| `spear_combo_5_overhead_slam` *(v7 pres.)* | 28t / 1.40s | 0.0053 | 0 | +3.069 BB | 0.0646 | 0.000 | [0.90, 36.65] | -40.62 | True (0) |
| `spear_combo_1_thrust` *(v7 pres.)* | 16t / 0.80s | 0.0000 | 0 | +2.015 BB | 0.0063 | 0.000 | [16.11, 23.15] | -46.30 | False (39) *(base v6)* |
| `spear_guard_idle` *(v7 pres.)* | 40t / 2.00s | 0.0174 | 6 | +5.513 BB | 0.0009 | -0.007 | [22.13, 24.13] | -32.18 | False (328) *(base v6)* |
| `spear_combo_2_to_4_preview` *(v8)* | 70t / 3.50s | **0.0049** *(>=0.55s)* | **0** *(trav.)* | +1.631 BB | **0.0088** | **0.000** | [5.03, 35.32] | -38.01 | **True (0)** |
| `spear_combo_1_to_5_preview` *(v8)* | 124t / 6.20s | **0.0053** | **0** | +1.631 BB | 0.0646 | -0.001 | [0.90, 36.65] | -46.30 | False (19) *(só combo 1)* |

- *Nota sobre `spear_combo_2_to_4_preview` em `v8_fk_telemetry.json`:* `evaluate_spear_clip_v6` aplica a janela 1M apenas quando `"combo_2"` está no nome; na medição consciente de fase (`t >= 0,55s`), `max_grip_bb = 0,0049 BB` (`0` frames acima de `0,01 BB`).

---

## 4. Verificações Reais: Blockbench `5.2.2` & Forge `1.20.1` (`labdspearqa -Dlabd.spearQa.version=v8`)

- **Blockbench `5.2.2`:** exportou [ag_d_v8_spear.export.geo.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/models/lab/antigravity/rodada_20261117_spear_v8/ag_d_v8_spear.export.geo.json) (`50.268 B`, `23` bones, `126` cubos) e reimportou em [ag_d_v8_spear.roundtrip.bbmodel](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/models/lab/antigravity/rodada_20261117_spear_v8/ag_d_v8_spear.roundtrip.bbmodel) com **`0` issues de modelo**, **`0` issues de rig** e **`14/14`** animações presentes (`13` padrão + `spear_combo_2_to_4_preview`).
- **Forge `1.20.1` (`47.4.10`) + GeckoLib `4.8.4` (`-Dlabd.spearQa.version=v8`):**
  - Ajuste mínimo em [ForgeQaHarness.java](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/forge_spear_qa/src/com/labd/spearqa/ForgeQaHarness.java#L42) (`C4_EXTRA = 4` somente quando `labd.spearQa.version=v8`) para acomodar os `30` ticks do Combo 4 mantendo `v6` e `v7` inalterados;
  - Saída: **`returncode = 0`** em **`48,32s`**, **`119` frames** capturados a 20 FPS (`5,95s`), **`12/12`** animações executadas, **`17/17`** fases observadas, zero exceções (`Completed all 285 ticks cleanly`): [forge_spear_v8_qa_20fps.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261117-spear-v8/f4_forge_qa_runtime/forge_spear_v8_qa_20fps.mp4) e [forge_spear_v8_contact_sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261117-spear-v8/f4_forge_qa_runtime/forge_spear_v8_contact_sheet.png).

---

## 5. Artefatos Principais Entregues (`v8`)

- **Pranchas biomecânicas (caminho da ponta + contato/recuperação + pegada + apoio dos pés):**
  - [board_combo_2_biomechanics_v8.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261117-spear-v8/f1_animacoes_combate/board_combo_2_biomechanics_v8.png)
  - [board_combo_3_biomechanics_v8.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261117-spear-v8/f1_animacoes_combate/board_combo_3_biomechanics_v8.png)
  - [board_combo_4_biomechanics_v8.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261117-spear-v8/f1_animacoes_combate/board_combo_4_biomechanics_v8.png)
- **Pranchas com todos os frames (25t / 17t / 31t / 71t) e transições `2->3->4`:**
  - Combo 2: `sheet_spear_combo_2_all_{front_right,front,left,top}.png` em `f1_animacoes_combate/`
  - Combo 3: `sheet_spear_combo_3_all_{front_right,left,front}.png` em `f1_animacoes_combate/`
  - Combo 4: `sheet_spear_combo_4_all_{front_right,top,left,front}.png` em `f1_animacoes_combate/`
  - Transições `2->3->4`: [sheet_spear_transitions_2_3_4_v8.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261117-spear-v8/f1_animacoes_combate/sheet_spear_transitions_2_3_4_v8.png) e [sheet_spear_combo_2_to_4_all.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261117-spear-v8/f1_animacoes_combate/sheet_spear_combo_2_to_4_all.png)
- **Vídeos contínuos 20 FPS (`f3_videos_20fps/`):** `spear_combo_2_spin_downcut.mp4`, `spear_combo_3_rising_cut.mp4`, `spear_combo_4_tornado.mp4`, `spear_combo_4_tornado_top_left.mp4`, `spear_combo_2_to_4_transitions.mp4`, `spear_combo_1_to_5_preview.mp4`, `spear_combo_1_to_5_preview_slowmo_033x.mp4`, além dos 4 regchecks (`combo_5`, `combo_1`, `guard_idle`, `run_loop`).
- **Comparações `v7 vs v8`:** `comparacao_v7_vs_v8/`.

---

## 6. Limites Registrados e Status Honesto

- **Limites registrados:**
  1. Os vídeos/pranchas da suíte Blockbench renderizam frames discretos a 20 TPS em estágio de laboratório isolado (sem colisão física nem hitbox real no servidor Minecraft);
  2. O harness Forge valida carregamento GeckoLib e execução sem exceções com boneco isolado (`SpearDummyEntity`, `transitionLength = 0`), não combatentes de produção com IA, knockback ou dano real;
  3. No Combo 4 em giro 360°, há troca de apoio em 6 micro-passos alternados (`min_sole = 0,000 BB`, `slide = 0,0088 blk`); na inspeção humana em MP4, verificar se a cadência dos passos transmite peso suficiente ou se prefere passos menos numerosos/mais amplos.
- **Status por clipe:**
  - `spear_combo_2_spin_downcut`, `spear_combo_3_rising_cut`, `spear_combo_4_tornado`, `2->3->4`: **Pronto para revisão visual humana nos MP4s/pranchas e validação técnica de laboratório/harness concluída** — **AGUARDA APROVAÇÃO VISUAL HUMANA FINAL** e **PENDENTE de integração em combate real de produção** (revisão não declarada aprovada apenas por métricas de rig ou ausência de exceções).
  - `spear_combo_5_overhead_slam`, `spear_combo_1_thrust`, `spear_guard_idle`, `run_*`, `jump_start`, `fall_loop`, `land`: **Preservados bit-a-bit do `v7` (`9/9` idênticos)**.
