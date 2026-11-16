# Relatório Técnico — Frente D (`v4` / `d10`): Refinamento de Rig, Locomoção, Ataques e QA Local

**Data:** 2026-11-11  
**Worktree:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack`  
**Branch:** `antigravity_lab_qa_modpack`  
**Commit base (`HEAD`):** `c290f5cd56c2efeb5445a9b54e94df0a62893e8e` (sem `commit`, `push`, `merge` ou `rebase`)  
**Escopo preservado:** Atuação estritamente isolada na Frente D (`ag_d_v4_*`, scripts `tools/lab_d_qa/d10_*.py` e documentação em `Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/`). Assets `v3`, worktrees paralelas, kit Quincy/Vollständig, arquivos não commitados da Frente F, frentes A/B/C/E e código de produção do mod permaneceram intocados.

---

## 1. Resumo Executivo

| Gate / Verificação | Resultado observado | Evidência principal |
| :--- | :--- | :--- |
| Higiene estática e complexidade (`>= 80` cubos) | **5/5 PASS** (`109–151` cubos, `0` pares coplanares, `0` UVs ruins) | `telemetria/v4_geometry_hygiene.json` |
| Cinemática ZYX FK (`39` clipes: `35` base + `4` `attack_primary`) | **39/39 PASS** (slide `<= 0,0143` blk, grip `<= 0,0187` blk, gap loop `0,0`) | `telemetria/v4_fk_kinematics_telemetry.json` |
| Auto-colisão 3D SAT OBB (15 eixos, 6 regras anatômicas) | **39/39 PASS** (`0` hits `< -0,25 BB`; pior folga `-0,2062 BB` / `-12,9 mm`) | `telemetria/v4_obb_clearance_telemetry.json` |
| Comparativo `v3` animado -> `v4` animado | **58,8%–67,7%** de redução de payload `.bbmodel` (subindo de `29–56` para `109–151` cubos) | `telemetria/v3_vs_v4_comparison.json` |
| Blockbench Desktop 5.2.2 (`http://127.0.0.1:8787`, `--full`) | **BLOQUEADO / OFFLINE** (`fetch failed` na sonda MCP) | `telemetria/v4_blockbench_live_results.json` |

> **Separação estrita de evidências:** O gráfico [`v4_fk_and_obb_telemetry_summary.png`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/f2_colisao_obb_e_metricas/v4_fk_and_obb_telemetry_summary.png) representa exclusivamente telemetria numérica (ZYX FK + 3D SAT OBB + delta de payload) e **não substitui** renderização 3D no Blockbench Desktop 5.2.2 nem execução em cliente Forge.

---

## 2. Estado do Ambiente e Arquivos da Rodada

### 2.1 Scripts adicionados (`tools/lab_d_qa/`)
- [`d10_rig_v4.py`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/d10_rig_v4.py): construtor de malha e armadura `v4` com detalhamento segmentado (`kabuto`, `menpo`, ombreiras em camadas, `cuirass`/`obi`, `kusazuri` articulado, manoplas e armas `longsword`, `spear`, `kanabo`, `offhand` e `swap`).
- [`d10_motion_v4.py`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/d10_motion_v4.py): gerador de animação com solver IK 4-DOF ZYX consciente de folga peitoral (`_solve_left_arm_clear_v4`), guardas Chudan frontais em locomoção/combate e `4` novos clipes `animation.combatant.attack_primary` (`longsword`, `spear`, `kanabo`, `offhand`).
- [`d10_qa_v4.py`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/d10_qa_v4.py): suíte `--local-tests` (higiene geométrica, FK exato ZYX, detector 3D SAT OBB por OBB real de cada cubo, comparativo contra `.bbmodel` animados `v3` e gráfico diagnóstico) + modo `--full` pronto para captura no Blockbench MCP.

### 2.2 Comando executado após a edição final
```powershell
python tools/lab_d_qa/d10_motion_v4.py; if ($LASTEXITCODE -eq 0) { python tools/lab_d_qa/d10_qa_v4.py --local-tests } else { exit $LASTEXITCODE }
```
Saída observada (código de saída `0`):
- `[d10_motion_v4] longsword : 9 clips | 2825 kfs | 563613 B -> ag_d_v4_longsword.bbmodel`
- `[d10_motion_v4] spear     : 9 clips | 2624 kfs | 525504 B -> ag_d_v4_spear.bbmodel`
- `[d10_motion_v4] kanabo    : 9 clips | 2618 kfs | 525540 B -> ag_d_v4_kanabo.bbmodel`
- `[d10_motion_v4] offhand   : 9 clips | 2762 kfs | 554144 B -> ag_d_v4_offhand.bbmodel`
- `[d10_motion_v4] swap      : 3 clips | 1052 kfs | 276630 B -> ag_d_v4_swap.bbmodel`
- `[d10_qa_v4] Hygiene Models : 5/5 PASS`
- `[d10_qa_v4] FK Kinematics  : 39/39 PASS (includes 4 attack_primary)`
- `[d10_qa_v4] 3D SAT OBB QA  : 39/39 PASS`
- `[d10_qa_v4] Manifest files : 17` (`10` artefatos `.bbmodel`/`.animation.json` em `Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261111_v4\` + `7` artefatos de QA listados em [`SHA256_MANIFEST.json`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/SHA256_MANIFEST.json)).

---

## 3. Modelos `v4`, Higiene Estática e Delta vs `v3` Animado

As comparações abaixo usam os arquivos `ag_d_v3_<familia>.bbmodel` já animados da rodada `rodada_20261110_2115` (`v3_bytes`) como linha de base correta (registrando também `v3_base_bytes` do rig base sem keyframes apenas para referência histórica).

| Modelo | Cubos (`v3 -> v4`) | Grupos (`v4`) | Keyframes (`v4`) | `v3` Base F0 | `v3` Animado (`B`) | `v4` Animado (`B`) | Redução Payload | Coplanares (`v3 -> v4`) |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `ag_d_v4_longsword` | `30 -> 113` | `23` | `2.825` (`9` clipes) | `69.476` | `1.367.147` | `563.613` | **58,8%** | `0 -> 0` |
| `ag_d_v4_spear` | `29 -> 109` | `22` | `2.624` (`9` clipes) | `66.992` | `1.364.051` | `525.504` | **61,5%** | `0 -> 0` |
| `ag_d_v4_kanabo` | `30 -> 110` | `22` | `2.618` (`9` clipes) | `68.469` | `1.366.434` | `525.540` | **61,5%** | `0 -> 0` |
| `ag_d_v4_offhand` | `32 -> 115` | `23` | `2.762` (`9` clipes) | `72.489` | `1.369.124` | `554.144` | **59,5%** | `0 -> 0` |
| `ag_d_v4_swap` | `56 -> 151` | `28` | `1.052` (`3` clipes) | `112.989` | `855.272` | `276.630` | **67,7%** | `10 -> 0` |

Todos os `5` modelos cumprem `meets_complexity_floor_80 = true`, `degenerate_cubes = 0`, `bad_uv_faces = 0`, `outliner_bijection_ok = true` e `socket_weapon_left_under_hand_left = true`.

### Ajustes geométricos aplicados para zerar z-fighting e colisões de armadura
- **Ombreiras e gola (`kb_neck_flange`, `pauldron_*`, `shd_*`):** reescalonadas para folga limpa lateral (`pauldron_*` `±5.50..±8.45`, `shd_cap_*` `±5.65..±8.65`, `kb_neck_flange` `z=[3.45, 4.35]`), eliminando pares coplanares e mantendo `pauldron_vs_head >= +0,1708 BB`.
- **`Kusazuri` (`hp_tasset_side_r/l` e `hp_apron_front`):** invertido o sinal da abertura lateral (`+14°` direita / `-14°` esquerda) e rebatido o avental frontal para `rot=[56, 0, 0]` em `y=[12.58, 13.26], z=[-3.76, -2.98]` sem coplanaridade com `hp_obi_gem`.
- **Exclusão de empunhadura no detector OBB:** tag `"menuki"` adicionada à exclusão anatômica de volumes envolvidos pela palma fechada em `d10_qa_v4.py`.

---

## 4. Cinemática ZYX FK e Auto-Colisão 3D SAT OBB

### 4.1 Cinemática ZYX FK (`39/39 PASS`)
- **Deslizamento plantar máximo (`foot_sliding_max_blocks`):** `0,0143` blocos (`spear` — `run_start`; teto `< 0,05`).
- **Deriva máxima de empunhadura (`hand_socket_drift_max_blocks`):** `0,0187` blocos (`longsword` / `swap` — `weapon_swap_recovery`; teto `< 0,02`).
- **Piso e altura de ponta da arma:** `sole_y_min_bb = -0,015` BB (`kanabo` — `combo_kanabo`); `weapon_tip_y_min_bb = 12,44` BB (`offhand` — `combo_offhand`).
- **Fechamento de loops (`loop = true`):** `loop_pos_gap_blocks = 0,0` e `loop_ang_gap_deg = 0` em todos os clipes contínuos.
- **Oclusão da projeção frontal do rosto (`face_occlusion_pct`):**
  - **0,0%** em todos os `idle`, `run_start`, `run_loop`, `run_stop` e `jump_start` das `4` famílias (`longsword`, `spear`, `kanabo`, `offhand`) e em `weapon_swap_run`.
  - Travessias transitórias da câmera frontal ocorrem em clipes de golpe/queda/aterrissagem/saque (`longsword`: `fall_loop 100,0%`, `land 25,0%`, `attack_primary 22,2%`, `combo_longsword 13,9%`, `weapon_swap_idle 31,0%`, `weapon_swap_recovery 47,1%`; `kanabo`: `land 25,0%`, `attack_primary 27,8%`, `combo_kanabo 4,6%`), sem colisão física contra a cabeça ou tronco (conforme métricas OBB 3D abaixo).

### 4.2 Pior folga 3D SAT OBB por regra anatômica (`39/39 PASS`, `0` hits severos)

Critério de aprovação aplicado: `severe_penetration_hits == 0` com limiar `< -0,25 BB` (`-15,625 mm`).

| Regra anatômica | Pior folga (`BB`) | Em mm | Clipe / par crítico observado |
| :--- | :---: | :---: | :--- |
| `pauldron_vs_head` | `+0,1708` | `+10,7 mm` | `animation.combatant.fall_loop` (`shd_cap_l` × `head_box`) |
| `kusazuri_vs_thighs` | `+0,1570` | `+9,8 mm` | `animation.combatant.run_stop` (`hp_tasset_side_r` × `thigh_outer_band_r`) |
| `weapon_distal_vs_wearer` | `+2,6012` | `+162,6 mm` | `animation.combatant.attack_primary` (`ls_crossguard` × `head_visor_band`) |
| `sheath_vs_left_leg_arm` | `-0,0506` | `-3,2 mm` | `animation.combatant.attack_primary` (`sh_collar` × `thigh_outer_band_l`) |
| `forearm_vs_head_torso` | `-0,2053` | `-12,8 mm` | `animation.combatant.run_loop` (`arm_lower_left` × `chest_cuirass_front`) |
| `right_leg_vs_left_leg` | `-0,2062` | `-12,9 mm` | `animation.combatant.run_loop` e `combo_kanabo` (`leg_upper_right` × `leg_upper_left`) |

Pior caso global do conjunto: `-0,2062 BB` (`-12,89 mm`), dentro da margem permitida em todos os `39` clipes.

---

## 5. Estado da Ponte Blockbench MCP (`127.0.0.1:8787`) e Pendências

- **Sonda direta executada:** `bleach-blockbench:get_status` em `2026-11-11T08:40:41-03:00` retornou erro: `Cannot reach Blockbench on http://127.0.0.1:8787 ... (fetch failed)`.
- **Modo registrado em `v4_blockbench_live_results.json`:** `{"executed": false, "reason": "local-tests mode"}`.
- **Itens pendentes de execução visual real (`--full`) e homologação:**
  1. Abrir o Blockbench Desktop 5.2.2 e iniciar o servidor MCP em **`Tools -> MCP Server`** (`http://127.0.0.1:8787`);
  2. Executar `python tools/lab_d_qa/d10_qa_v4.py --full` para validar no aplicativo real `check_model`, `check_rig`, `audit_complexity`, round-trip `export_project`, gerar `f0_rig_modelos/v4_*_multiview.png`, folhas de contato `f1_locomocao_e_combate/contact_sheets/v4_*.png`, vídeos contínuos a 20 FPS `f1_locomocao_e_combate/videos_20fps/v4_*.mp4` e comparativos lado a lado `f3_comparativo_v3_vs_v4/`;
  3. Validar a exibição e leitura dos comparativos `v3` × `v4` e eventual rodada runtime no cliente Forge em fase posterior.

---

## 6. Inventário SHA-256 dos Artefatos Gerados

Consulte o manifesto completo em [`SHA256_MANIFEST.json`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/SHA256_MANIFEST.json) (`17` arquivos validados após a última execução de `--local-tests`):
- Modelos e animações em `C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261111_v4\`:
  - [`ag_d_v4_longsword.bbmodel`](file:///C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/models/lab/antigravity/rodada_20261111_v4/ag_d_v4_longsword.bbmodel) (`563.613 B`) e `.animation.json` (`300.330 B`)
  - [`ag_d_v4_spear.bbmodel`](file:///C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/models/lab/antigravity/rodada_20261111_v4/ag_d_v4_spear.bbmodel) (`525.504 B`) e `.animation.json` (`278.407 B`)
  - [`ag_d_v4_kanabo.bbmodel`](file:///C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/models/lab/antigravity/rodada_20261111_v4/ag_d_v4_kanabo.bbmodel) (`525.540 B`) e `.animation.json` (`278.398 B`)
  - [`ag_d_v4_offhand.bbmodel`](file:///C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/models/lab/antigravity/rodada_20261111_v4/ag_d_v4_offhand.bbmodel) (`554.144 B`) e `.animation.json` (`293.953 B`)
  - [`ag_d_v4_swap.bbmodel`](file:///C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/models/lab/antigravity/rodada_20261111_v4/ag_d_v4_swap.bbmodel) (`276.630 B`) e `.animation.json` (`112.363 B`)
- Artefatos em `Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/`:
  - [`ag_d_combatant_v4_texture.png`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/f0_rig_modelos/ag_d_combatant_v4_texture.png) (`1.227 B`)
  - [`v4_fk_and_obb_telemetry_summary.png`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/f2_colisao_obb_e_metricas/v4_fk_and_obb_telemetry_summary.png) (`91.370 B`)
  - [`v4_geometry_hygiene.json`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/telemetria/v4_geometry_hygiene.json) (`2.405 B`)
  - [`v4_fk_kinematics_telemetry.json`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/telemetria/v4_fk_kinematics_telemetry.json) (`39.407 B`)
  - [`v4_obb_clearance_telemetry.json`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/telemetria/v4_obb_clearance_telemetry.json) (`64.931 B`)
  - [`v3_vs_v4_comparison.json`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/telemetria/v3_vs_v4_comparison.json) (`12.126 B`)
  - [`v4_blockbench_live_results.json`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261111-v4-refinamento/telemetria/v4_blockbench_live_results.json) (`58 B`)
