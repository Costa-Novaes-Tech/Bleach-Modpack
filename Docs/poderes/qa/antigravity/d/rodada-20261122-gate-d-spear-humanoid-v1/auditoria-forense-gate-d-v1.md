# Auditoria Forense — Gate D v1 (`ag_d_gate_d_spear_humanoid_v1`)

- **Data:** 22/11/2026
- **Objetivo:** Inspecionar quadro a quadro todos os `13` clipes armados do Gate D v1 (FK contínuo a `0.025s` + análise de pranchas no Forge) para localizar defeitos reais, quantificá-los e eliminá-los na rodada `Gate D v2`.

---

## Tabela Forense Completa (Gate D v1)

| Clipe | `FootL_maxY` | `FootR_maxY` | `TipMinY` | `ButtMinY` | `ArmrClear` (`+0.85 px`) | `LegClear` | `MaxAngStep` (`0.025s`) | Pior Bone |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| `spear_guard_idle` | `0.00` | `0.22` | `23.75` | `10.39` | `0.04` | `3.61` | `0.3°` | `arm_lower_right[0]` |
| `spear_walk_loop` | `1.57` | `1.65` | `24.42` | `9.94` | `0.10` | `2.81` | `6.4°` | `leg_lower_left[0]` |
| `spear_run_loop` | `7.87` | `8.08` | `16.59` | `10.03` | **`0.00`** | `2.13` | `17.3°` | `leg_lower_right[0]` |
| `spear_combo_1_thrust` | `0.00` | **`2.07`** | `15.05` | `10.82` | **`0.00`** | `3.43` | `20.6°` | `hips[1]` |
| `spear_combo_2_sweep_cut` | `0.00` | **`1.21`** | `7.74` | `9.92` | **`0.00`** | `3.14` | `16.2°` | `arm_lower_right[0]` |
| `spear_combo_3_rising_cut` | `0.29` | **`1.21`** | `9.18` | `9.51` | **`0.00`** | `2.82` | `17.9°` | `arm_lower_right[0]` |
| `spear_combo_4_tornado` | `0.00` | **`2.11`** | `14.85` | `11.72` | `0.03` | `3.63` | `25.3°` | `hips[1]` |
| `spear_combo_5_overhead_slam` | `0.80` | **`3.55`** | `0.58` | `10.82` | **`0.00`** | `3.78` | **`93.3°`** | **`spear_weapon[0]@0.35s`** |

---

## 5 Defeitos Reais Identificados na v1

1. **[CRÍTICO] Gimbal Flip de `93.3°` em `0.025s` no `C5 Overhead Slam` (`spear_weapon[0]@0.35s`):**
   - Ao erguer a lança acima da cabeça, `spear_dir` se aproxima do `up_hint = [0, 1, 0]` fixo em `_aim_spear_local`, causando um giro/estalo brusco de `93.3°` na lâmina e guarda cruzada durante a descida do golpe.
2. **[CRÍTICO] Arcos de `C2` e `C3` presos no lado esquerdo (não cruzam para a direita `+X`):**
   - `C2` (`spear_combo_2_sweep_cut`): `Tip X ∈ [-28.1, -10.5]` (`span X = 17.5 px` apenas) — nunca inicia no lado alto-direito (`+X`), ficando restrito ao lado esquerdo.
   - `C3` (`spear_combo_3_rising_cut`): `Tip X ∈ [-26.9, -13.9]` (`span X = 13.0 px` apenas) e termina atrás da cabeça (`Z = +8.8 px`) em vez de cortar amplamente em diagonal à frente até alto-direita (`+X`).
3. **[ALTO] Pé traseiro (`foot_right`) flutuando no ar durante os golpes plantados:**
   - `C5`: `+3.55 px` no ar no impacto; `C4`: `+2.11 px`; `C1`: `+2.07 px`; `C2`/`C3`: `+1.21 px`.
   - Visível nos painéis de perfil `tk 478` (`C1`) e `tk 812` (`C5`) da `prancha_02`.
4. **[ALTO] Contato/clipping contra a casca da Armadura de Ferro (`+0.85 px`):**
   - Embora a folga contra a pele nua fosse `>= 1.006 px`, contra o volume real do peitoral de Ferro (`CubeDeformation 0.65F` + escala `1.07 × 1.14`), `ArmrClear` caiu para **`0.00 px`** em `spear_run_loop`, `C1`, `C2`, `C3` e `C5`.
5. **[MÉDIO] Estabilidade de base no `C4 Tornado 360°`:**
   - `foot_right` permanecia `+2.11 px` elevado durante quase todo o giro e a haste passava a `0.03 px` do peitoral de Ferro.

---

## Critérios Verificáveis de Aprovação para o Gate D v2

- `MaxAngStep <= 35°` por passo de `0.025s` em **todos os 13 clipes** (`0` gimbal flips via *parallel transport* no `up_hint` da lança).
- **Arco em "X" verdadeiro** em `C2` e `C3`: `Tip X` atravessando de `>= +18 px` (direita) até `<= -20 px` (esquerda) no `C2` (`span X >= 40 px`), e de `<= -20 px` até `>= +18 px` à frente do personagem (`Z <= -8 px`) no `C3`!
- **2 pés cravados** nos golpes plantados (`C1`, `C2`, `C3`, `C5`): `foot_left` e `foot_right` com diferença `<= 0.35 px` em toda a execução!
- **Folga contra Armadura de Ferro (`inflate = +0.85 px`):** `ArmrClear >= 0.40 px` em **100% dos frames de todos os 13 clipes**!
