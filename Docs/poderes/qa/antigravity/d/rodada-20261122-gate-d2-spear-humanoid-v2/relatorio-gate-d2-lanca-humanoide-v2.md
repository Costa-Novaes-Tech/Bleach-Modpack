# Relatório Técnico — Gate D v2 (`ag_d_gate_d2_spear_humanoid_v2`): Endurecimento Forense da Lança Yari

- **Data:** 22/11/2026
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack` (`HEAD` anterior: `7a828aa3` — Gate C.6 `v7`)
- **Preservação:** `v1`–`v7`, `Gate D v1` (com seus relatórios e `auditoria-forense-gate-d-v1.md`) e `bleachmod` 100% intactos.
- **Ambiente real executado:** Minecraft `1.20.1`, Forge `47.4.10`, GeckoLib `4.8.4`, Java `17`, resolução `1280x720`, perfil descartável `run/gate-d2-spear-humanoid-qa/`.

---

## 1. Comparativo Forense: Gate D v1 × Gate D v2

Todos os **5 defeitos reais** detectados na [auditoria-forense-gate-d-v1.md](../rodada-20261122-gate-d-spear-humanoid-v1/auditoria-forense-gate-d-v1.md) foram eliminados e protegidos por asserções duras em `tools/lab_d_qa/d29_gate_d2_spear_humanoid_v2.py`:

| Critério Forense | Gate D v1 (Antes) | **Gate D v2 (Depois — Verificado em Forge)** |
| :--- | :---: | :---: |
| **Gimbal Flip em `C5 Overhead Slam` (`MaxAngStep / 0.025s`)** | **`93.3°`** (estalo no ar) | **`24.08°`** (descida contínua via Parallel Transport — redução de `3.9×`) |
| **Pé traseiro flutuando nos combos (`C1 / C2 / C3 / C4 / C5`)** | `2.07 / 1.21 / 1.21 / 2.11 / 3.55 px` | **`0.049 / 0.109 / 0.078 / 0.049 / 0.086 px`** (`_level_both_feet_planted`) |
| **Largura real do corte `C2` (`Tip X`)** | `[-28.1, -10.5]` (`17.5 px`, preso à esq.) | **`[-31.9, +17.6]` (`49.5 px`, alto-direita → baixo-esquerda)** |
| **Largura real do corte `C3` (`Tip X`)** | `[-26.9, -13.9]` (`13.0 px`, preso à esq.) | **`[-32.0, +17.0]` (`49.0 px`, baixo-esquerda → alto-direita)** |
| **Folga contra casca da Armadura de Ferro (`+0.85 px`)** | **`0.00 px`** em `5` clipes | **`>= 0.605 px`** em **todos os `13` clipes** (`0.98–1.77 px` na locomoção) |
| **Erro máximo de encaixe 2H na haste** | `<= 0.00105 px` | **`<= 0.00107 px`** (precisão sub-pixel mantida) |
| **Orçamento e UV** | `21` bones / `33` cubos / `0` UV overlaps | **`21` bones / `33` cubos / `0` UV overlaps (`128×64`)** |

---

## 2. Execução em Forge, Vídeos e Pranchas (`24/24` painéis revisados)

- **Comando executado:** `python tools/lab_d_qa/d29_run_gate_d2_forge_qa.py` (`exit 0`).
- **Resultados medidos:**
  - Vídeo `0.25x`: [`gate_d2_spear_humanoid_v2_in_game_slow_025x.mp4`](gate_d2_spear_humanoid_v2_in_game_slow_025x.mp4) — `1.078` frames, `20 FPS`, `53.90s`, `11.409.162 B`.
  - Vídeo `1.0x`: [`gate_d2_spear_humanoid_v2_in_game_realtime_1x.mp4`](gate_d2_spear_humanoid_v2_in_game_realtime_1x.mp4) — `258` frames, `20 FPS`, `12.90s`, `4.493.354 B`.
  - Telemetria: `1.068` linhas em [`telemetria_gate_d2.jsonl`](telemetria_gate_d2.jsonl); todos os `13` clipes `spear_*` e kits `none` + `iron` confirmados.
  - Erros inesperados em [`forge_latest.log`](forge_latest.log): `0`.

| Capítulo | Escopo | Clipe individual (`0.25x`) |
| :--- | :--- | :--- |
| `01_lanca_guarda_e_locomocao_d2` | Guarda 360° (2 pés cravados) + Caminhada FK + Corrida (`Start/Loop/Stop`) + Salto/Pouso | `clipes_individuais/01_lanca_guarda_e_locomocao_d2_025x.mp4` |
| `02_lanca_combo_1_a_5_d2` | Combo C1–C5 corrigido (2 pés cravados, arcos em "X" `49 px` em C2/C3, descida contínua C5) | `clipes_individuais/02_lanca_combo_1_a_5_d2_025x.mp4` |
| `03_lanca_com_armadura_ferro_d2` | Teste cruzado: Lança + Armadura de Ferro com folga limpa (`>= 0.605 px`) | `clipes_individuais/03_lanca_com_armadura_ferro_d2_025x.mp4` |

### Pranchas Multiframe (`24/24` painéis verificados visualmente)
- [`prancha_01_lanca_v2_guarda_e_locomocao.png`](prancha_01_lanca_v2_guarda_e_locomocao.png) — Guarda em 4 ângulos + locomoção/salto armados com folga limpa para armadura.
- [`prancha_02_lanca_v2_combo_corrigido.png`](prancha_02_lanca_v2_combo_corrigido.png) — `C1` (3/4 + Perfil 2 pés), `C2` (Alto-Dir `+X` -> Baixo-Esq `-X`), `C3` (Baixo-Esq -> Alto-Dir `+X`), `C4` (Tornado 2 pés), `C5` (Topo 0 flip + Impacto Perfil 2 pés).
- [`prancha_03_lanca_v2_armadura_ferro_e_c5_suave.png`](prancha_03_lanca_v2_armadura_ferro_e_c5_suave.png) — Armadura de Ferro limpa em Guarda/Corrida/C1/C5 + sequência densa `t=30%/38%/46%/56%` do `C5` comprovando `0` gimbal flip.

---

## 3. Limitações Honestas e Próximo Gate

- **Laboratório isolado (`labdspearqa`):** valida rig armado, IK 2H, combo 1–5 e compatibilidade com Armadura de Ferro sem alterar `bleachmod` nem hitboxes/dano de servidor.
- **Detalhe estético restante (opcional):** a borla carmesim (`sp_tassel_cord`) permanece rígida na haste (sem bone secundário de física de pêndulo) para preservar o orçamento enxuto de `21` bones/`33` cubos; e no `C5 Overhead Slam` a ponta chega a `+5.65 px` no impacto (em vez de `+0.58 px` na `v1`) porque manter os 2 pés cravados (`0.086 px`) + folga da Armadura de Ferro (`0.653 px`) ergue ligeiramente a base — impacto visual ainda bem claro e firme na `prancha_02`/`prancha_03`.
- **Gate aguardando revisão humana:** **Gate D v2 (`ag_d_gate_d2_spear_humanoid_v2`)** pronto para aprovação/commit local antes do **Gate E (Skin Layers 3D opt-in em ambiente SRG)**.
