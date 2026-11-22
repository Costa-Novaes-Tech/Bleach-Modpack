# Relatório Técnico — Gate D: Integração Armada da Lança Yari sobre o Humanoide v7 (`ag_d_gate_d_spear_humanoid_v1`)

- **Data:** 22/11/2026
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack` (`HEAD` anterior: `7a828aa3` — Gate C.6 `v7` aprovado)
- **Baseline preservada:** `v1`–`v7` e `bleachmod` 100% intactos.
- **Ambiente real executado:** Minecraft `1.20.1`, Forge `47.4.10`, GeckoLib `4.8.4`, Java `17`, resolução `1280x720`, perfil descartável `run/gate-d-spear-humanoid-qa/`.

---

## 1. Arquitetura e Auditoria Matemática (`ag_d_gate_d_spear_humanoid_v1`)

- **Gerador e assets:** `tools/lab_d_qa/d28_gate_d_spear_humanoid_v1.py` -> `tools/models/lab/antigravity/rodada_20261122_gate_d_spear_humanoid_v1/ag_d_gate_d_spear_humanoid_v1.{geo.json,bbmodel,animation.json,png}`.
- **Orçamento enxuto (`3.8×` mais leve que o antigo `v11` de `126` cubos):**
  - `21` bones (`20` bones do humanoide `v7` + `spear_weapon` filho de `socket_weapon_right` em `-X` geo = mão direita anatômica).
  - `33` cubos totais (`23` cubos corpo + `10` cubos da Lança Yari Shinigami: ponteira traseira, virola dourada, haste laca carmesim-ébano, 2 faixas *tsuka-ito*, colar e guarda-cruzada *Jūmonji* dourados, borla carmesim e lâmina/ponta de aço forjado; comprimento total `49.4 px ≈ 3.09 blocos`).
- **Textura `128×64` sem sobreposição UV (`box_uv: false`):**
  - Metade esquerda `[0..64)`: textura `v7` do humanoide intacta (`uv_oob = 0`, `uv_zone_overlaps = 0`).
  - Metade direita `[64..128)`: ilhas dedicadas da lança (`spear_uv_oob = 0`, `spear_uv_overlaps = 0`, `1.040` texels).
- **Solver IK Analítico de 2 Mãos travado na haste (`_solve_arm_ik_socket` + `_solve_2h_spear_pose`):**
  - Erro máximo de encaixe da mão esquerda na haste em **todos os 13 clipes:** **`<= 0.00105 px`** (`0` flutuação de mão).
  - Folga mínima da haste contra tronco/cabeça (`hips`, `spine`, `chest`, `head`) em **todos os 13 clipes:** **`>= 1.006 px`** (`0` atravessamentos).
  - Asserções anatômicas: `0` joelhos invertidos (`leg_lower.x >= 0°`), `0` cotovelos para trás (`arm_lower.x <= 0°`).

### Catálogo Completo dos `13` Clipes Armados (+ `calib_neutral`)

| Grupo | Clipes (`animation.humanoid.*`) | Duração | Loop | Erro 2H máx. | Folga tronco mín. |
| :--- | :--- | :---: | :---: | :---: | :---: |
| **Guarda & Marcha** | `spear_guard_idle`, `spear_walk_loop` (`0.0744` blk/t) | `2.00s`, `0.90s` | Sim | `0.00102 px` | `1.603 px` |
| **Corrida Armada** | `spear_run_start`, `spear_run_loop` (`0.1559` blk/t), `spear_run_stop` | `0.30s`, `0.60s`, `0.35s` | Hold / Loop | `0.00099 px` | `1.290 px` |
| **Salto / Pouso** | `spear_jump_start`, `spear_fall_loop`, `spear_land` | `0.30s`, `0.60s`, `0.35s` | Hold / Loop | `0.00105 px` | `1.717 px` |
| **Combo C1 — Estocada** | `spear_combo_1_thrust` (`tip = [+2.18, +15.05, -35.98]`) | `0.55s` | Hold | `0.00094 px` | `1.102 px` |
| **Combo C2 — Corte Desc.** | `spear_combo_2_sweep_cut` (alto-dir -> baixo-esq) | `0.65s` | Hold | `0.00097 px` | `1.152 px` |
| **Combo C3 — Corte Asc.** | `spear_combo_3_rising_cut` (baixo-esq -> alto-dir) | `0.65s` | Hold | `0.00096 px` | `1.313 px` |
| **Combo C4 — Tornado 360°** | `spear_combo_4_tornado` (giro completo `360°` limpo) | `0.85s` | Hold | `0.00089 px` | `1.618 px` |
| **Combo C5 — Overhead Slam** | `spear_combo_5_overhead_slam` (`tip = [-6.21, +0.58, -31.93]`) | `0.95s` | Hold | `0.00105 px` | `1.006 px` |

---

## 2. Execução em Forge, Vídeos e Pranchas (`24/24` painéis verificados)

- **Comando executado:** `python tools/lab_d_qa/d28_run_gate_d_forge_qa.py` (`exit 0`).
- **Polimentos aplicados durante a própria bateria QA:**
  1. `C1 Estocada Frontal`: alinhamento de lanceiro (`+38° Y`, ombro esquerdo à frente) disparando a ponta `100%` reta em `-Z`.
  2. `C5 Overhead Slam`: ajuste de impacto descendente para cravar a lâmina rente ao piso (`+0.58 px`, sem atravessar bloco).
  3. Harness `HumanoidGateDQaHarness.java`: inserção de `_gap` de reset entre vistas `3/4` e `Perfil` de `C1` e `C5` para reiniciar `thenPlayAndHold` no perfil.
- **Resultados medidos:**
  - Vídeo `0.25x`: [`gate_d_spear_humanoid_v1_in_game_slow_025x.mp4`](gate_d_spear_humanoid_v1_in_game_slow_025x.mp4) — `1.078` frames, `20 FPS`, `53.90s`, `11.348.459 B`.
  - Vídeo `1.0x`: [`gate_d_spear_humanoid_v1_in_game_realtime_1x.mp4`](gate_d_spear_humanoid_v1_in_game_realtime_1x.mp4) — `258` frames, `20 FPS`, `12.90s`, `4.472.333 B`.
  - Telemetria: `1.068` linhas em [`telemetria_gate_d.jsonl`](telemetria_gate_d.jsonl); todos os `13` clipes `spear_*` e kits `none` + `iron` confirmados.
  - Erros inesperados em [`forge_latest.log`](forge_latest.log): `0`.

| Capítulo | Escopo | Clipe individual (`0.25x`) |
| :--- | :--- | :--- |
| `01_lanca_guarda_e_locomocao_d1` | Guarda 360° + Caminhada FK + Corrida (`Start/Loop/Stop`) + Salto/Queda/Pouso | `clipes_individuais/01_lanca_guarda_e_locomocao_d1_025x.mp4` |
| `02_lanca_combo_1_a_5_d1` | Combo Completo C1–C5 (`3/4` e `Perfil`) | `clipes_individuais/02_lanca_combo_1_a_5_d1_025x.mp4` |
| `03_lanca_com_armadura_ferro_d1` | Teste cruzado: Lança + Armadura de Ferro Vanilla (Guarda, Corrida, C1, C5) | `clipes_individuais/03_lanca_com_armadura_ferro_d1_025x.mp4` |

### Pranchas Multiframe (`24/24` painéis revisados visualmente)
- [`prancha_01_lanca_guarda_e_locomocao.png`](prancha_01_lanca_guarda_e_locomocao.png) — Guarda em 4 ângulos + Caminhada, Corrida, Salto/Queda e Pouso com 2 mãos travadas na haste.
- [`prancha_02_lanca_combo_1_a_5.png`](prancha_02_lanca_combo_1_a_5.png) — Picos de todos os 5 golpes (`C1` 3/4 + Perfil, `C2` início + varredura, `C3` pico, `C4` meio giro 360°, `C5` topo + impacto Perfil).
- [`prancha_03_lanca_armadura_ferro_e_detalhes.png`](prancha_03_lanca_armadura_ferro_e_detalhes.png) — Integração cruzada **Lança + Armadura de Ferro Vanilla** (Guarda, Corrida, C1, C5 topo/impacto) + `C4` 90°/270° e `C5` impacto 3/4.

---

## 3. Limitações e Próximo Gate

- **Laboratório isolado (`labdspearqa`):** valida rig armado, IK 2H, combo 1–5 e compatibilidade com Armadura de Ferro sem alterar código de produção do `bleachmod` nem hitboxes/dano em servidor.
- **Limitação visual menor observada:** a borla carmesim (`sp_tassel_cord`) é estática em relação à haste (ainda sem bone secundário de física de pêndulo); mantida assim de propósito para preservar orçamento enxuto de `21` bones/`33` cubos.
- **Gate aguardando revisão humana:** **Gate D (`ag_d_gate_d_spear_humanoid_v1`)** pronto para aprovação/commit local antes do **Gate E (Skin Layers 3D opt-in em ambiente SRG)** ou integração/expansão para outras armas/NPCs.
