# Frente D — Relatório de Preflight (Fase 0) e Auditoria/Correção da Lança (Fase 1 / v10)

**Status:** Fase 0 **CONCLUÍDA** | Fase 1 **PARCIALMENTE CONCLUÍDA — BLOQUEADA NO EXPORT/CAPTURA BLOCKBENCH + AGUARDANDO GATE VISUAL 1**  
**Data:** 2026-11-19  
**Worktree / Branch ativos:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack` | `Desenvolvimento-de-ShadersPack` (`HEAD` base `4986466a`)  
**Nota de acesso:** Nenhum `push`, `merge`, `rebase`, `reset`, `clean` ou `stash` foi executado; o trabalho de outras frentes permanece preservado.

---

## 1. Preflight, Reconciliação de Histórico e Segurança da Máquina (Fase 0)

| Requisito | Estado encontrado | Caminho / Hash | Evidência | Pendência / Limite |
|---|---|---|---|---|
| Worktree / Branch ativos | Limpo quanto a alterações prévias de D (`Desenvolvimento-de-ShadersPack`, já com merge de `antigravity_lab_qa_modpack` `515166d8` e `Feature-Poderes-bankais` `4986466a`) | `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack` (`4986466a`) | `git worktree list`, `git log -n 12 --decorate`, `git status --short --branch` | Contém arquivos não rastreados pré-existentes (`kit-codex-*`, `forge_spear_qa/classes/`, Frente F); preservados fora do staging. |
| Reconciliação snapshot Codex vs `v9` local | O checkout `Bleach-Modpack-design` (`codex/senbon-hakuteiken-blockbench`, `931f9e85`) para em `v5/v6` (+ `v7` em Downloads), mas a suíte completa `v7/v8/v9` (`e8cb6438`, `a059297a`, `feadcb67`) já reside neste worktree | `tools/models/lab/antigravity/rodada_20261117_spear_v9/` (`ag_d_v9_spear.bbmodel` SHA-256 `3bb7d091ec9d606ced6a256984e6d8c836830a97d7e629c20125ea63c5bfcb29`) | SHA-256 diretos em disco (`ag_d_v9_spear.animation.json` `f021dc35...`, `.export.geo.json` `bf2b86ac...`) | Não há divergência de origem do `v9` neste worktree; o snapshot do Codex apenas inspecionou outro worktree. |
| Recursos locais & Java / Disco | Java `17.0.20.1` OK; Disco C: `102,68 GB` livres; `0` processos Gradle/Minecraft concorrentes | `C:\` (`102,68 GB` livres), Temurin `17.0.20.1` | `java -version`, `Get-PSDrive C`, `Get-Process` | Execução Forge `1.20.1` não iniciada para `v10` porque depende do export nativo `.geo.json` no Blockbench. |
| Blockbench `5.2.2` / MCP `bleach-blockbench` | **BLOQUEADO** após `load_project(ag_d_v10_spear.bbmodel)`: `get_status` inicial retornou OK (`has_project: false`), depois `127.0.0.1:8787` (`PID 1672`, `MainWindowHandle=0`) travou e `bleach-blockbench get_status` deu timeout em `61000ms` (2x) | Porta `127.0.0.1:8787` (`Blockbench.exe` PID `1672` / parent `25816`, `SessionId=2`) | `task-5226` (`TimeoutError: timed out` em 240s), 2x `call_mcp_tool(get_status)` timeout 61s, `Get-Process` | Processos externos não foram encerrados à força; aguardando reabertura/desbloqueio manual do Blockbench UI e nova verificação via `get_status`. |
| Estimativa de risco da rodada | Probabilidade de perda de dados: **Baixa** (reversível por cópia `v10`); Incompatibilidade editor/runtime: **Moderada** (Blockbench `1672` travou no `load_project`) | Política de cópias isoladas (`d16_*_spear_v10.py`, `rodada_20261119_spear_v10/`) | *Não quantificável em % numérico com amostra disponível*; adotada cópia reversível sem tocar `v3..v9` | Risco previsto de janela Blockbench oculta (`MainWindowHandle=0`) confirmou-se no bloqueio observado. |

---

## 2. Atualização Obrigatória da Skill D (`19/11/2026`)

Arquivo atualizado localmente: `.agents/skills/bleach-design-lab/SKILL.md` (acrescentada seção datada de `19/11/2026` mantendo todo o histórico anterior de `22/10` a `17/11`), registrando autorização estrita `"Allow Once"` apenas para Blockbench MCP na sessão, preflight de máquina/processos/recursos, estimativa honesta de riscos sem falsa precisão e higiene Git pós-teste.

---

## 3. Auditoria Real da `v9` e Correções Implementadas em `v10` (Cópia Isolada)

Na auditoria completa FK + OBB dos `14` clipes do source `v9` (`task-5157`), **C2 (`1.20 s`), C3 (`0.90 s`), C4 (`1.00 s` rápido / giro ~360° em `0.50 s`), C5 (`1.40 s`) e `2->3->4`** apresentaram **0 penetrações OBB severas**. Contudo, a auditoria revelou **dois defeitos reais** nos demais clipes preservados do `v9`:

1. **Defeito A — Guarda 2M (`spear_guard_idle`) e Combo 1 (`spear_combo_1_thrust`) com penetração `hand_right` vs `sp_sash_crimson`:**
   - **Sintoma:** `spear_guard_idle` tinha `328` penetrações OBB (`-1.404 BB`) e `spear_combo_1_thrust` tinha `39` penetrações (`-1.404 BB`), além de `min_sole_bb = -1.087 BB` na retomada final de `spear_combo_1_to_5_preview` (ao lerpar rotações sem reancorar pés ao piso) e discrepância `45.11°` entre `combo_1` isolado e `combo_2`.
   - **Hipótese:** `palm_pref = [4.4, 13.5, -1.5]` posicionava o punho direito dentro do volume da faixa vermelha abdominal (`sp_sash_crimson`), e o arco de retorno de `C1` passava próximo ao peitoral direito (`chest_cuirass_front`).
   - **Teste discriminante:** Deslocar a palma da guarda para `[5.55, 13.65, -2.70]`, abrir o arco lateral de retorno/estocada em `C1` e reancorar `min(yr, yl)` na volta final de `1->5->guarda`, medindo `evaluate_obb_collisions_for_clip` e `evaluate_spear_clip_v6` antes vs depois.
   - **Resultado `v10`:** `spear_guard_idle` caiu de `328 -> 0` hits (`min_clr = -0.100 BB`, `grip = 0.0003 blk`); `spear_combo_1_thrust` caiu de `39 -> 0` hits (`min_clr = -0.129 BB`, `grip = 0.0000 blk`); `spear_combo_1_to_5_preview` caiu de `19 -> 0` hits e `min_sole_bb` melhorou de `-1.087 -> -0.001 BB`. Seam `Guard <-> C1 = 0.000°`.

2. **Defeito B — Corrida e Locomoção Armadas (`run_start`, `run_loop`, `run_stop`, `jump_start`, `fall_loop`, `land`) com ombros congelados e penetração `-2.96 BB`:**
   - **Sintoma:** Em `v9` (`_apply_spear_loco_2h` herdado do `v6`), `shoulder_right` (`[2, 10, 4]`) e `shoulder_left` (`[1, -16, -4]`) eram constantes estáticas sem contrabalanço de passada, e `hand_right` penetrava `body_lower` / `sp_lamella_front` em `-2.788 BB` (`run_start`, `137` hits), `-2.120 BB` (`run_loop`, `218` hits) e `-2.961 BB` (`run_stop`, `179` hits), além de `136 / 246 / 109` hits em `jump_start / fall_loop / land`.
   - **Hipótese:** `palm_loc = [3.0..3.5, 1.4..2.0, -1.2..-1.8]` no espaço do `chest` caía dentro da armadura frontal/quadril e as rotações de clavícula sobrescreviam a cinemática da corrida.
   - **Teste discriminante:** Acoplar `shoulder_right` e `shoulder_left` à rotação oposta do `chest_ry` + ciclo da passada e posicionar a pegada 2M em `[5.65..5.85, -0.65..+0.55, -3.05..-3.50]` com mira diagonal `-X/-Z`, avaliando OBB + amplitude dos ombros + costuras (`Guard -> RunStart -> RunLoop -> RunStop -> Guard`).
   - **Resultado `v10`:** Todos os `6` clipes de locomoção + `spear_run_chain_preview` caíram para **0 penetrações OBB severas (`obb_collision_pass = true`, `15/15` clipes verdes!)**; em `run_loop`, `shoulder_right.ry` varia dinamicamente em `[5.65°, 22.35°]` e `shoulder_left.ry` em `[-46.57°, -43.60°]` sincronizados ao tronco (`chest.ry in [-11°, +11°]`), com pegada travada (`<= 0.0036 blk`), `0%` oclusão facial e costuras `<= 0.004°`.
   - **Limite honesto observado:** Ao suavizar os endpoints de `run_start` e `run_stop` com `guard_idle`, `max_foot_slide_blk` subiu em relação ao `v9` (`run_start: 0.059 -> 0.1865`; `run_stop: 0.0035 -> 0.1282`), e `run_loop` manteve `0.3427` sob a fórmula com sinal invertido em `d12_qa_spear_v6.py` (`df[2] + 3.68` em vez de subtração). Ambos permanecem visíveis na telemetria e pendentes de validação visual contínua em movimento no Blockbench/Forge.

---

## 4. Tabela Resumo `v9` vs `v10` (Verificado em Código / Telemetria `task-5263`)

| Clipe | Hits OBB `v9 -> v10` | `min_clr` BB `v9 -> v10` | `grip_blk` `v10` | `slide_blk` `v9 -> v10` | Status |
|---|---:|---:|---:|---:|---|
| `spear_guard_idle` (`2.00 s`) | `328 -> 0` | `-1.404 -> -0.100` | `0.0003` | `0.0009 -> 0.0002` | PASS (math/OBB); render PENDENTE |
| `spear_combo_1_thrust` (`0.80 s`) | `39 -> 0` | `-1.404 -> -0.129` | `0.0000` | `0.0063 -> 0.0063` | PASS (math/OBB); render PENDENTE |
| `spear_combo_2_spin_downcut` (`1.20 s`) | `0 -> 0` (preservado) | `-0.202 -> -0.202` | `0.0003` | `0.0001 -> 0.0001` | PASS (`v9` render/Forge já gerados; `v10` igual bit-a-bit) |
| `spear_combo_3_rising_cut` (`0.90 s`) | `0 -> 0` (preservado) | `-0.047 -> -0.047` | `0.0003` | `0.0002 -> 0.0002` | PASS (`v9` render/Forge já gerados; `v10` igual bit-a-bit) |
| `spear_combo_4_tornado` (`1.00 s`) | `0 -> 0` (preservado) | `-0.189 -> -0.189` | `0.0007` | `0.0003 -> 0.0003` | PASS (`v9` render/Forge já gerados; `v10` igual bit-a-bit) |
| `spear_combo_5_overhead_slam` (`1.40 s`) | `0 -> 0` (preservado) | `-0.181 -> -0.181` | `0.0003` | `0.0646 -> 0.0646` | PASS (`v9` render/Forge já gerados; `v10` igual bit-a-bit) |
| `spear_combo_1_to_5_preview` (`5.80 s`) | `19 -> 0` | `-1.265 -> -0.202` | `0.0007` | `0.0646 -> 0.0646` | PASS (math/OBB; `sole=-0.001`) |
| `run_start` (`0.30 s`) | `137 -> 0` | `-2.788 -> -0.121` | `0.0002` | `0.0590 -> 0.1865` | PASS (OBB=0); slide/render PENDENTE |
| `run_loop` (`0.60 s`) | `218 -> 0` | `-2.120 -> -0.206` | `0.0002` | `0.3427 -> 0.3427` | PASS (OBB=0, ombros dinâmicos); render PENDENTE |
| `run_stop` (`0.40 s`) | `179 -> 0` | `-2.961 -> -0.171` | `0.0036` | `0.0035 -> 0.1282` | PASS (OBB=0); slide/render PENDENTE |
| `spear_run_chain_preview` (`1.60 s`) | `— -> 0` | `— -> -0.206` | `0.0036` | `— -> 0.1865` | PASS (OBB=0, seam `<=0.004°`); render PENDENTE |
| `jump_start` / `fall_loop` / `land` | `136/246/109 -> 0/0/0` | `+0.090 / -0.143 / +0.086` | `<=0.0003` | `0.0002 / 0.0 / 0.0001` | PASS (math/OBB); render PENDENTE |

---

## 5. Compilação do Harness e Evidências Geradas até o Bloqueio

- **Harness Java (`ForgeQaHarness.java` + `labdspearqa.jar`):** compilado com sucesso em Java 17 (`239904` bytes, SHA-256 `830d518c14e1188f1d17fa68a0ae4baf2a3d5461ec267a47866ca783619dc89d`).
- **Artefatos `v10` validados estaticamente e gerados em disco:**
  - `tools/lab_d_qa/d16_rig_spear_v10.py`, `d16_motion_spear_v10.py`, `d16_qa_spear_v10.py`
  - `tools/models/lab/antigravity/rodada_20261119_spear_v10/ag_d_v10_spear.bbmodel` (SHA-256 `40265873...`, higiene estática `pass = true`, `126` cubos, `23` grupos, `0` degenerados/bad UV)
  - `ag_d_v10_spear.animation.json` (`78ef84ab...`), `ag_d_v10_spear_qa_stage.bbmodel` (`00181501...`)
  - Pranchas biomecânicas `f1_animacoes_combate/board_combo_{1..4}_biomechanics_v10.png` + `v10_tip_trajectory_chart.png`
  - Telemetrias JSON completas em `telemetria/v10_*.json`
- **Pendentes pelo bloqueio no Blockbench Desktop `5.2.2` (`PID 1672` em `127.0.0.1:8787`):**
  1. Reabrir / desbloquear a janela do Blockbench Desktop `5.2.2` na sessão interativa (conferindo eventual diálogo `"Allow Once"` visível na tela) até `bleach-blockbench get_status` responder normalmente.
  2. Executar `python tools/lab_d_qa/d16_qa_spear_v10.py` para gerar: export nativo `ag_d_v10_spear.export.geo.json`, round-trip `.bbmodel`, vídeos contínuos a `20 FPS` + pranchas multiângulo da `v10` (incluindo corrida armada `run_start/run_loop/run_stop/run_chain` em 3 vistas) e execução real do cliente Forge `1.20.1` (`-Dlabd.spearQa.version=v10`).
  3. Submeter o pacote visual completo ao **Gate Visual 1** para aprovação humana antes de iniciar a Fase 2 (impacto, reação e barra de vida).
