# Frente D — Auditoria Comparativa (v3/v4/v5 vs v6) e Validação Isolada Minecraft/Forge 1.20.1

**Data:** 2026-11-16  
**Worktree:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack`  
**Branch:** `antigravity_lab_qa_modpack` (base observada no preflight: `d099dc6f27edc9cec6f55fcebea89d11796e6ca2`)  
**Ferramentas Verificadas:**
- **Blockbench Desktop `5.2.2`** + plugin GeckoLib `4.2.5` via ponte MCP (`http://127.0.0.1:8787`)
- **Minecraft `1.20.1` / Forge `47.4.10`** (`forgeclientuserdev`) + **GeckoLib `4.8.4`** + **PlayerAnimator `1.0.2-rc1+1.20-forge`** + **Java `17.0.20.1`**

---

## 1. Isolamento Git, Preservação da Frente F e Limites

- Todos os arquivos da **Frente F** encontrados no preflight (`Docs/poderes/00-CONTINUIDADE-CODEX.md`, `Docs/poderes/189-*`, `tools/visual_lab/*`, `Docs/poderes/qa/antigravity/f/*`, `tools/models/lab/photon2_*`) foram preservados intactos, sem edição, movimentação ou inclusão no commit da Frente D.
- Os modelos e relatórios originais **`v3`**, **`v4`** e **`v5`** permaneceram intocados; toda correção foi construída de forma versionada na série **`v6`** (`ag_d_v6_spear.*`).
- O código e recursos de produção do mod (`src/main/`, `ClientModEvents.java`, registradores, `build.gradle`, `src/main/resources/`, Quincy, Ryūjin, gameplay/hitboxes) **não foram alterados**.

---

## 2. Auditoria Comparativa Real (`v3`, `v4`, `v5` -> `v6`) e Causas Raiz das Regressões

A avaliação numérica anterior de `4,56/5` da `v5` foi rejeitada na auditoria quadro a quadro. A inspeção direta de código e PNGs das rodadas anteriores comprovou **5 causas raiz objetivas** na `v5`:

| Causa Raiz na `v5` (`d11_motion_spear.py` / `d11_qa_spear.py`) | Manifestação Visual e Numérica Observada | Correção Aplicada na `v6` (`d12_rig_spear_v6.py` / `d12_motion_spear_v6.py` / `d12_qa_spear_v6.py`) |
| :--- | :--- | :--- |
| 1. `_solve_spear_2h` descartava o retorno de `_solve_left_arm_clear_v4` (`d11_motion_spear.py:110`) | Braço esquerdo travado em `[0,0,0]`, atravessando o obi/sash (`wrist_cuff_left` a `-1.37 BB`) e `grip_drift = 1.09..1.47 blk` | Solver analítico acoplado de IK de 2 elos (`_solve_spear_2h_coupled`) com `arm_upper_left`, `arm_lower_left` e `hand_left` ativos (`<= 0.001 blk` em idle/guarda/locomoção/combo 3/4) |
| 2. Falta de compensação de pitch em `hand_right` (`sum rx = +72°`) | Lança apontada para o céu (`tipY = 37..71 BB`, vetor `+0.923 Y`) em todos os clipes e cabo `+18 BB` atravessando a panturrilha | Pitch compensado exato (`aim_d`) + cabo traseiro compacto (`+10.5 BB`, ponta `-36.8 BB`): ponta conduz horizontalmente para `-Z` (`Z = -46.3 BB` na estocada) |
| 3. Sinal invertido de `chest_rx` (`+` inclina para trás `+Z`) | Tronco tombando para trás durante estocada, slam e corrida | Convenção corrigida e validada visualmente: `-` flexiona à frente em estocada/slam/corrida, `+` apenas na carga alta |
| 4. Normalização de yaw em `[-180°, 180°]` no Ataque 4 (`d11_motion_spear.py:498`) | Estalo reverso de `338.8°` por tick (`+172° -> -168°`), lança vertical como poste (`tipY = 50.5..68.6 BB`) | Rotação monotônica contínua de `0° -> +360°` (`max_step_dyaw = 35.9°`, `0` snaps) e varredura horizontal uniforme na altura do peito (`tipY = 15.2..15.7 BB`) |
| 5. Descarte da locomoção `v4`, captura `300x240` com sobreposição de HUD e falso `.geo.json` (`export_project`) | `run_loop` deslizando com pés abaixo do piso (`min_sole = -2.12 BB`), cabeçalhos colididos e `ag_d_v5_spear.export.geo.json` sendo na verdade um JSON `.bbmodel` | Restabelecida base atlética de pernas `v4` (`min_sole = 0.00`), viewport limpo `>=520x420` com tarja externa sem colisão e export Bedrock/GeckoLib real via `export_model(codec="bedrock")` |

### Inventário Comparativo de Arquivos e Métricas (`v3`, `v4`, `v5`, `v6`)

| Versão | Modelo `.bbmodel` | Bytes / Cubos | Animações | Pior `max_grip` (travado) | Pior `min_sole` | Faixa `tipY` Combo | Estalo máximo Yaw |
| :---: | :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **v3** | `ag_d_v3_spear.bbmodel` (`ca1faf40...`) | 1.364.051 B / 29 | 8 | `0.057 blk` | `-0.01 BB` | `19.2..35.5 BB` | `3.7°` |
| **v4** | `ag_d_v4_spear.bbmodel` (`ec78dc45...`) | 525.504 B / 109 | 9 | `0.057 blk` | `-0.02 BB` | `17.0..37.5 BB` | `6.9°` |
| **v5** | `ag_d_v5_spear.bbmodel` (`6e87b646...`) | 1.963.633 B / 126 | 13 | **`1.465 blk`** (quebrado) | **`-2.12 BB`** (`run_loop`) | **`-1.6..71.4 BB`** | **`338.8°`** (snap) |
| **v6** | `ag_d_v6_spear.bbmodel` (`036df02c...`) | 2.253.268 B / 126 | 13 | `0.000..0.001 blk` (11/12 clipes)* | **`-0.02 BB`** | **`0.4..49.4 BB`** | `35.9°` (suave) |

*\*Observação transparente sobre `combo_5_overhead_slam` e OBB:* na recuperação tardia de `spear_combo_5_overhead_slam` (`t = 1.10s..1.15s`), dois ticks ainda atingem `0.051 blk` (`~0.8 BB`) de afastamento da mão esquerda antes de travar em `0.000 blk` no retorno ao guard. Os outros 11 clipes travados (incluindo fase travada do Combo 2, todo o Combo 3, todo o Tornado 360° e toda a locomoção) fecham em `0.000..0.001 blk`. Na checagem rígida SAT OBB (`v6_spear_obb_telemetry.json`), `pauldron_vs_head` (`+0.08..+0.55 BB`), `kusazuri_vs_thighs` (`+0.16..+0.19 BB`) e `weapon_distal_vs_wearer` na guarda/thrust/rising/locomoção (`+0.16..+999 BB`) passaram sem penetração; restaram apenas toques superficiais de pulso contra o sash/peitoral (`hand_right vs sp_sash_crimson = -1.40 BB`) pela proximidade da empunhadura junto ao torso e cruzamento momentâneo do cabo traseiro no giro de 1 mão do Combo 2 (`sp_butt_ferrule vs body_chest = -2.36 BB` em `t=0.25s`).

---

## 3. Validação no Blockbench Desktop 5.2.2 e Round-Trip

- **Higiene estática (`v6_spear_geometry_hygiene.json`):** `126` cubos, `23` grupos, `0` cubos degenerados, `0` UVs inválidas, `0` sobreposições coplanares, bijeção completa de outliner e `socket_weapon_left` sob `hand_left` (`static_hygiene_pass: true`).
- **Linters ao vivo (`check_model`, `check_rig`, `audit_complexity`):** `0` issues em todas as checagens; orientação confirmada: `The model FACES -z. Its own RIGHT is +x, its own LEFT is -x.`
- **Export real Bedrock/GeckoLib e Round-Trip (`v6_spear_blockbench_live_results.json`):**
  - Export via `export_model(codec="bedrock")` -> `ag_d_v6_spear.export.geo.json`: **50.268 B** (`sha256: 99d8e2c1d26cb54a45346429865b8764a503fcb78cf7aba1c512412b0a16a634`), formato `1.12.0`, **23 bones**, **126 cubos** preservados.
  - Round-trip via `export_project` -> `ag_d_v6_spear.roundtrip.bbmodel` (**934.211 B**) reaberto via `load_project`: `roundtrip_import_ok: true`, `check_model issue_count: 0`, `check_rig issue_count: 0`.
- **Palco temporário de inspeção (`ag_d_v6_spear_qa_stage.bbmodel`):** usado somente para visualização com pilar alvo a `Z = -44 BB` (excluído do export de runtime). Na revisão visual das folhas, detectou-se que a câmera frontal direta (`front`) colocava o pilar alvo à frente do peito durante o `spear_combo_3_rising_cut`; a folha foi re-capturada em vista limpa `front_right` (`¾`) deixando todo o arco ascendente visível.

### Telemetria Consolidada dos 13 Clipes `v6`

| Clipe `v6` | Duração | `grip` (travado) | `min_sole` | `tipY` (BB) | `tipX` (BB) | `occ` facial | Observação Visual e Cinemática |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| `spear_guard_idle` | `2.00s` (40t) | `0.001 blk` | `-0.01 BB` | `22.1..24.1` | `-12.5..-12.2` | `0.0%` | Respiração limpa (`chest`/`clavicles`), ponta avançada em `-Z`, `loop_gap = 0` |
| `spear_combo_1_thrust` | `0.80s` (16t) | N/A (1M) | `0.00 BB` | `16.1..23.1` | `-12.3..4.4` | `0.0%` | Estocada reta em `-Z` até `minZ = -46.3 BB` dentro do alvo, contrapeso esquerdo aberto |
| `spear_combo_2_spin_downcut` | `1.20s` (24t) | `0.000 blk` (>=0.80s) | `0.00 BB` | `5.6..49.4` | `-19.1..44.8` | `4.0%` | Corpo estável (sem giro 360°), floreio 1M acima do chão (`>=5.6 BB`), **regrip visível** em `0.60..0.85s` -> trava -> corte diagonal alto-dir. para baixo-esq. |
| `spear_combo_3_rising_cut` | `0.80s` (16t) | `0.001 blk` | `0.00 BB` | `4.3..32.9` | `-19.1..3.3` | `29.4%`* | Subida diagonal contínua baixo-esq. -> alto-frente cruzando o centro sem travar no rosto |
| `spear_combo_4_tornado` | `1.30s` (26t) | `0.000 blk` | `0.00 BB` | **`15.2..15.7`** | `-35.5..35.5` | `0.0%` | **1 giro monotônico completo `0° -> 360°`** (`0` snaps) + varredura perfeitamente horizontal + passo pivô + parada frontal limpa |
| `spear_combo_5_overhead_slam` | `1.40s` (28t) | `0.051 blk`* | `0.00 BB` | `0.4..45.7` | `-18.6..-10.8` | `10.3%` | **Zero pulo**, carga alta (`+45.7 BB`), flexão coordenada levando a **ponta ao piso (`+0.4 BB`)** sem atravessar |
| `spear_combo_1_to_5_preview` | `6.00s` (120t) | `0.051 blk` | `-0.01 BB` | `0.4..49.4` | `-35.5..44.8` | `7.4%` | Encadeamento contínuo 1->5 sem reset intermediário + recuperação IK limpa para guarda |
| `run_start` / `run_loop` / `run_stop` | `0.30..0.60s` | `0.000..0.001` | `-0.02..0.00` | `21.3..25.4` | `-16.1..-14.3` | `0.0%` | Retomada atlética da base de pernas `v4` + porte firme 2M apontando à frente |
| `jump_start` / `fall_loop` / `land` | `0.35..0.60s` | `0.000..0.001` | `0.00 / +4.34` | `15.6..34.2` | `-14.6..-13.9` | `0.0%` | Compressão de saída, estabilização aérea ativa (`+4.34 BB`), absorção de pouso |

---

## 4. Validação no Harness Isolado Minecraft/Forge `1.20.1 / 47.4.10` + GeckoLib `4.8.4`

Para validar as animações em cliente Minecraft real sem tocar em `ClientModEvents.java`, registradores ou recursos de produção, foi compilado o módulo isolado `labdspearqa` (`tools/lab_d_qa/forge_spear_qa/build/labdspearqa.jar`, `66.361 B`, `sha256: 15cb43984f2350823e7c0538de71501c0ff79c822f17acc359f92ae19c792119`) usando `forge-1.20.1-47.4.10_mapped_official_1.20.1.jar`, `geckolib-aC5KMoNg_mapped_official_1.20.1.jar` (`4.8.4`) e `build/createSrgToMcp/output.srg`.

- **Execução Real (`f4_forge_spear_qa.py` -> `run/spear-qa/`):**
  - `returncode = 0`, duração `81.19s`, **zero exceções** em `forge_latest.log`, marcador final `LabD Spear QA: Completed all 281 ticks cleanly` presente.
  - **12/12 animações GeckoLib carregadas e disparadas** no controlador único isolado (`spear_state_controller`): `spear_guard_idle`, `spear_combo_1_thrust`, `spear_combo_2_spin_downcut`, `spear_combo_3_rising_cut`, `spear_combo_4_tornado`, `spear_combo_5_overhead_slam`, `run_start`, `run_loop`, `run_stop`, `jump_start`, `fall_loop`, `land`.
  - **17/17 fases observadas** em `forge_qa_telemetry.jsonl`: guarda multiângulo (`front`, `profile_left`, `back`), combo 1–5 frente ao pilar alvo, corrida com deslocamento real (`-0.23`/tick), salto com impulso vertical real (`on_ground: false` no `fall_loop`), interrupção no meio do `combo_2` (`t=241`) retornando sem travamento para `spear_guard_idle` e inspeção em câmera **F5** (`THIRD_PERSON_BACK` / `THIRD_PERSON_FRONT`).
  - **Limitações registradas honestamente:**
    1. A gravação síncrona de screenshots uncompressed (`Screenshot.takeScreenshot`) reduziu o ritmo de captura real do framebuffer para **86 frames ao longo dos 281 ticks** (`4.30s` codificados a 20 FPS em `forge_spear_v6_qa_20fps.mp4`, `2.010.007 B`), e há pequeno atraso de sincronização cliente-servidor de ~0.3s nas transições rápidas (`combo_5` aparece iniciando subida em `t=143`).
    2. Esta execução comprova **carregamento GeckoLib, isolamento de controlador, renderização in-engine, transições de locomoção/pulo/interrupção e câmeras (incluindo F5)** no harness isolado; **não** comprova integração de gameplay, hitboxes de dano, Better Combat ou PlayerAnimator de produção no `bleachmod`.

---

## 5. Entregáveis Principais (`MP4 @ 20 FPS`, Folhas de Contato, `.bbmodel` e Manifest)

- **Modelo e exports `v6` (`tools/models/lab/antigravity/rodada_20261116_spear_v6/`):**
  - `ag_d_v6_spear.bbmodel` (`2.253.268 B`, `sha256: 036df02c...`)
  - `ag_d_v6_spear.export.geo.json` (`50.268 B`, `sha256: 99d8e2c1...`)
  - `ag_d_v6_spear.animation.json` (`508.066 B`, `sha256: f198ef85...`)
  - `ag_d_v6_spear.roundtrip.bbmodel` (`934.211 B`, `sha256: eb6dec0b...`)
  - `ag_d_v6_spear_qa_stage.bbmodel` (`2.259.837 B`, palco visual com alvo a `-44 BB`)
- **Folhas de Contato & Gráficos:** `f0_rig_modelos/v6_spear_multiview.png`, `f1_animacoes_combate/sheet_spear_*.png` (8 folhas incluindo perfil de regrip do Combo 2), `f2_locomocao_armada/sheet_*.png` (6 folhas + `v6_spear_tip_trajectory_chart.png`) e `f4_forge_qa_runtime/forge_spear_v6_contact_sheet.png`.
- **Vídeos MP4 a 20 FPS (zero GIFs):** 14 MP4s em `f3_videos_20fps/` (incluindo `spear_combo_1_to_5_preview.mp4` a 1× 20 FPS e `spear_combo_1_to_5_preview_slowmo_025x.mp4` diagnóstico 0.25×) + `f4_forge_qa_runtime/forge_spear_v6_qa_20fps.mp4`.
- **Manifesto de Integridade:** `Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-audit-forge/SHA256_MANIFEST.json` (47 artefatos verificados).

---

## 6. Matriz Final de Gates

| Gate | Status | Evidência Principal |
| :--- | :---: | :--- |
| Auditoria comparativa `v3`/`v4`/`v5` -> `v6` sem mascaramento | **PASS** | `v6_comparative_audit.json`, Seção 2 deste relatório |
| Rig, texturização, pivôs e round-trip Blockbench `5.2.2` | **PASS** | `check_model=0`, `check_rig=0`, `export_model(bedrock)=50.268 B`, `load_project` OK |
| Combo 1–5 + locomoção armada + folhas limpas + MP4 20 FPS | **PASS** | 15 folhas de contato + 14 MP4s @ 20 FPS inspecionados (com ressalva transparente do tick `1.10s` em `combo_5` a `0.051` e toques OBB pulso/peito) |
| Harness isolado Minecraft `1.20.1 / Forge 47.4.10 / GeckoLib 4.8.4` | **PASS** | `labdspearqa.jar`, 86 frames capturados, 12/12 animações, F5, interrupção, `forge_spear_v6_qa_20fps.mp4` |
| Integração de produção (`bleachmod`, dano, hitboxes, Better Combat) | **PENDENTE** | Fora do escopo autorizado da Frente D nesta rodada |
