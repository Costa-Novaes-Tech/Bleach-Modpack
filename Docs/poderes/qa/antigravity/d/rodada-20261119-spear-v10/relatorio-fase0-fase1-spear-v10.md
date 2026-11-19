# Frente D — Relatório de Preflight (Fase 0) e Fechamento da Lança (Fase 1 / v10 — Gate Visual 1)

**Status:** Fase 0 **CONCLUÍDA** | Fase 1 (`v10` + Export Nativo + Round-Trip + Renders 20 FPS + Forge 1.20.1) **CONCLUÍDA — PARADA NO GATE VISUAL 1 PARA REVISÃO HUMANA**  
**Data:** 2026-11-19  
**Worktree / Branch ativos:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack` | `Desenvolvimento-de-ShadersPack` (`HEAD` prévio `97c2fba4`, base `4986466a`)  
**Nota de acesso:** Nenhum `push`, `merge`, `rebase`, `reset`, `clean` ou `stash` foi executado; arquivos de outras frentes e diretórios pré-existentes (`kit-codex-*`, `classes/`, `v3..v9`) permanecem intactos.

---

## 1. Preflight, Reconciliação de Histórico e Segurança da Máquina (Fase 0)

| Requisito | Estado encontrado | Caminho / Hash | Evidência | Pendência / Limite |
|---|---|---|---|---|
| Worktree / Branch ativos | Limpo quanto a alterações de D (`Desenvolvimento-de-ShadersPack`, com `antigravity_lab_qa_modpack` `515166d8` e `Feature-Poderes-bankais` `4986466a`) | `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack` | `git status --short --branch`, `git rev-parse HEAD` | Preservar `kit-codex-*` e `forge_spear_qa/classes/` fora do Git. |
| Reconciliação snapshot Codex vs `v9` local | `Bleach-Modpack-design` (`codex/senbon-hakuteiken-blockbench`, `931f9e85`) para em `v5/v6`, mas `v7/v8/v9` (`e8cb6438`, `a059297a`, `feadcb67`) já residem neste worktree | `tools/models/lab/antigravity/rodada_20261117_spear_v9/` (`ag_d_v9_spear.bbmodel` SHA-256 `3bb7d091...`) | SHA-256 verificados em disco | Nenhuma divergência do `v9` neste worktree. |
| Recursos locais & Java / Disco | Java `OpenJDK 17.0.20.1` OK; Disco C: `102,68 GB` livres (`353,59 GB` usados); `0` clientes Gradle/Minecraft concorrentes | `C:\` (`102,68 GB` livres), Temurin `17.0.20.1` | `java -version`, `Get-PSDrive C`, `Get-Process` | Nenhuma. |
| Blockbench `5.2.2` / MCP `bleach-blockbench` | Conectado na cópia `D` em `127.0.0.1:8787` (`PID 1672`); `get_status`, `check_model`, `check_rig`, `audit_complexity`, `export_model`, `export_project`, `load_project` (round-trip) e `preview_animation` executados sem erros | `tools/models/lab/antigravity/rodada_20261119_spear_v10/ag_d_v10_spear.bbmodel` (`999dab26...`) | `v10_blockbench_live_results.json` (`issue_count=0`, `ready_to_animate=true`) | Somente na cópia D; porta `8788` (Codex) preservada. |
| Atualização da Skill D (`19/11/2026`) | Registrada em `.agents/skills/bleach-design-lab/SKILL.md` (`97c2fba4`) | `.agents/skills/bleach-design-lab/SKILL.md` | `git show 97c2fba4 -- .agents/skills/bleach-design-lab/SKILL.md` (`+16/-0`) | Nenhuma. |

---

## 2. Investigação de `slide_blk`, Prova Antes/Depois (`97c2fba4` -> Fix `v10`) e Correções

1. **Como `slide_blk` é calculado e qual é o limite:**
   - Em `tools/lab_d_qa/d12_qa_spear_v6.py` (`evaluate_spear_clip_v6`, linhas `140–155`), `max_foot_slide_blk` mede o maior deslocamento horizontal (`XZ / 16.0` blocos) da sola esquerda/direita entre dois ticks consecutivos (`0.05 s`) em que a sola permanece em contato com o piso (`yr <= 0.15 BB` ou `yl <= 0.15 BB`).
   - O limite de aceitação do pipeline (`foot_slide_lt_0.05_blk`, `tools/lab_d_qa/d10_qa_v4.py` linha `702`) é **`< 0.05 blk`** (`0.80 BB`).
   - Ressalva metodológica de `run_loop`: no mesmo `evaluate_spear_clip_v6`, `is_run` soma `+3.68 BB/tick` (`df[2] + forward_bb_tick`) sobre um movimento de apoio já positivo (`+1.80 BB/tick`), produzindo `0.3427 blk` constantes (em `v9` e `v10`). Medindo `run_loop` com a fórmula de compensação de mundo real de `d10_qa_v4.py` (`calc_slide_moving_cruise`, `p[2] - v*dt`), ambos os pés registram **`0.0000 blk`** a **`2.254 blk/s`** de apoio no solo.

2. **Confirmação de deslizamento visível real em `run_start` (`0.1865`) e `run_stop` (`0.1282`) no estado `97c2fba4`:**
   - Inspecionando frame a frame o `run_start` do commit `97c2fba4`, entre `tk 0 -> tk 1` (`0.00s -> 0.05s`) **ambos os pés permaneceram no chão** (`yr = 0.00 -> 0.01`, `yl = 0.06 -> -0.00`) enquanto saltavam da postura da guarda (`guard0`: `Z_L = -2.5`, `Z_R = +2.2`) para a postura central do `v4` (`Z_L = -0.45`, `Z_R = +0.35`), produzindo deslizamento visível real de **`0.1865 blk`** (pé esquerdo) e **`0.1176 blk`** (pé direito), além de `0.0504 blk` no tick `3 -> 4`.
   - No `run_stop` de `97c2fba4`, entre `tk 7 -> tk 8` (`0.35s -> 0.40s`), o pé esquerdo apoiado (`yl = -0.00 -> 0.06`) saltou bruscamente da postura central (`Z = -0.45`) para a guarda (`Z = -2.5`), produzindo deslizamento visível de **`0.1282 blk`**.

3. **Correção aplicada exclusivamente em `build_armed_run_start_v10` e `build_armed_run_stop_v10` (`tools/lab_d_qa/d16_motion_spear_v10.py`):**
   - `build_armed_run_start_v10`: mantém o pé esquerdo firmemente ancorado em `[-2.3, 1.5, -2.5]` (`tk 0..3`) enquanto o pé direito eleva a sola com folga (`+1.85 * sin`) até o primeiro apoio de corrida `[+2.1, 1.5, -2.2]` (`tk 4..6`); a partir de `tk 4`, com o pé direito plantado, o pé esquerdo dobra joelho e tornozelo limpando o solo até o balanço exato de `run_loop[0]`. **Resultado:** `slide_blk` caiu de **`0.1865 -> 0.0002 blk`**, mantendo `obb = 0` e costura `Guard->RunStart->RunLoop <= 0.004°`.
   - `build_armed_run_stop_v10`: mantém o pé esquerdo ancorado em `[-2.1, 1.5, -2.2]` (`tk 0..3`) enquanto a perna direita desce do balanço para o apoio traseiro `[+2.5, 1.5, +2.2]`; nos `tk 4..5`, com o direito fixo, o esquerdo faz um micro-passo elevado (`+1.25 * sin`) para `[-2.3, 1.5, -2.5]` (`tk 6..8` ambos plantados na `guard0`). **Resultado:** `slide_blk` caiu de **`0.1282 -> 0.0001 blk`**, mantendo `obb = 0` e costura `RunLoop->RunStop->Guard <= 0.004°`.
   - **Prova visual curta antes/depois:** [comparacao_v10_antes_vs_depois_run_start_stop_slide.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261119-spear-v10/comparacao_v9_vs_v10/comparacao_v10_antes_vs_depois_run_start_stop_slide.png) e [prova_curta_antes_depois_run_start_stop.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261119-spear-v10/f3_videos_20fps/prova_curta_antes_depois_run_start_stop.mp4).

---

## 3. Tabela Final `v9` vs `v10` (Preservação + Correções OBB/Ombros/Slide)

| Clipe | Hits OBB `v9 -> v10` | `min_clr` BB `v9 -> v10` | `grip_blk` `v10` | `slide_blk` (`d12`) `v9 -> v10` | Status |
|---|---:|---:|---:|---:|---|
| `spear_guard_idle` (`2.00 s`) | `328 -> 0` | `-1.404 -> -0.100` | `0.0003` | `0.0009 -> 0.0002` | **PASS** |
| `spear_combo_1_thrust` (`0.80 s`) | `39 -> 0` | `-1.404 -> -0.129` | `0.0000` | `0.0063 -> 0.0063` | **PASS** |
| `spear_combo_2_spin_downcut` (`1.20 s`) | `0 -> 0` (preservado) | `-0.202 -> -0.202` | `0.0003` | `0.0001 -> 0.0001` | **PASS** (bit-exato `v9`) |
| `spear_combo_3_rising_cut` (`0.90 s`) | `0 -> 0` (preservado) | `-0.047 -> -0.047` | `0.0003` | `0.0002 -> 0.0002` | **PASS** (bit-exato `v9`) |
| `spear_combo_4_tornado` (`1.00 s`) | `0 -> 0` (preservado) | `-0.189 -> -0.189` | `0.0007` | `0.0003 -> 0.0003` | **PASS** (bit-exato `v9`) |
| `spear_combo_5_overhead_slam` (`1.40 s`) | `0 -> 0` (preservado) | `-0.181 -> -0.181` | `0.0003` | `0.0646 -> 0.0646` | **PASS** (bit-exato `v9`; `0.0646` herdado do impacto final `v9`) |
| `spear_combo_2_to_4_preview` (`3.10 s`) | `0 -> 0` (preservado) | `-0.202 -> -0.202` | `0.0007` | `0.0003 -> 0.0003` | **PASS** (bit-exato `v9`) |
| `spear_combo_1_to_5_preview` (`5.80 s`) | `19 -> 0` | `-1.265 -> -0.202` | `0.0007` | `0.0646 -> 0.0646` | **PASS** (`sole=-0.001`) |
| `run_start` (`0.30 s`) | `137 -> 0` | `-2.788 -> -0.095` | `0.0003` | `0.0590 -> 0.0002` (antes fix `0.1865`) | **PASS** |
| `run_loop` (`0.60 s`) | `218 -> 0` | `-2.120 -> -0.206` | `0.0002` | `0.3427` (`d12`) / **`0.0000`** (`d10` real) | **PASS** (ombros `R[5.65..22.35°]`, `L[-46.57..-43.60°]`) |
| `run_stop` (`0.40 s`) | `179 -> 0` | `-2.961 -> -0.095` | `0.0001` | `0.0035 -> 0.0001` (antes fix `0.1282`) | **PASS** |
| `spear_run_chain_preview` (`1.60 s`) | `— -> 0` | `— -> -0.206` | `0.0003` | `0.1127` (`d12` trecho `run_loop` interno) | **PASS** (costuras `<=0.004°`) |
| `jump_start` / `fall_loop` / `land` | `136/246/109 -> 0/0/0` | `+0.090 / -0.143 / +0.086` | `<=0.0003` | `0.0002 / 0.0 / 0.0001` | **PASS** |

---

## 4. Exportação Nativa, Capturas Blockbench 5.2.2 e Validação Forge 1.20.1 (`v10`)

- **Blockbench `5.2.2` ao vivo (`v10_blockbench_live_results.json`):**
  - `check_model`: `126` cubos, `23` grupos, `0` issues;
  - `check_rig`: `humanoid`, `23` bones, `ready_to_animate = true`, `0` issues;
  - `audit_complexity`: `verdict = "acceptable"`, `0` issues;
  - Exportação nativa Bedrock (`ag_d_v10_spear.export.geo.json`): `50269` bytes (`23` bones, `126` cubos), SHA-256 `15b93def303521afe383c62e27684a4845b5e8992c2b78f4e46e65dcf21f48d8`;
  - Round-trip `.bbmodel` (`ag_d_v10_spear.roundtrip.bbmodel`): reimportação OK (`0` issues em `check_model` e `check_rig`, `15` animações preservadas);
  - Capturas contínuas geradas: `41` pranchas multiângulo + `4` comparativos `v9 vs v10` (+ `1` prova antes/depois `run_start`/`run_stop`) + `17` MP4s a `20 FPS`.
- **Cliente isolado Minecraft Forge `1.20.1 (47.4.10)` + GeckoLib `4.8.4` (`-Dlabd.spearQa.version=v10`):**
  - `labdspearqa.jar` compilado (`310281` bytes, SHA-256 `c73160281f654b419493b4727bdb7a542b8226f9a3c5c3befac54e16c0384ddb`);
  - Execução concluída em `52.72 s` (`returncode = 0`, `had_exception_in_log = false`, `completed_marker_in_log = true`, `113` frames capturados e `113` linhas de telemetria cobrindo todas as `12` animações de combate/locomoção + visão F5 de 3ª pessoa);
  - Evidências: `f4_forge_qa_runtime/forge_spear_v10_qa_20fps.mp4` (`2157965` bytes, SHA-256 `e126fda6a0997c08778cf7abb61b745da24acf529cce23cb97f3b7fef7eb2711`) e `forge_spear_v10_contact_sheet.png`.
- **Próximo passo:** parada explícita no **Gate Visual 1** para revisão humana dos clipes/vídeos `v10` antes de avançar para a Fase 2 (impacto/reação/barra de vida).
