# Frente D — Relatório de Auditoria v10 e Fechamento Parcial para Gate Visual 1

**Data:** 2026-11-19  
**Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`  
**Branch autorizada (Opção 1 confirmada pelo usuário):** `Desenvolvimento-de-ShadersPack` (`HEAD` base da revisão: `79250275471a82cfd5606e9a5fb34d6fc65a3aae`)  
**Pasta isolada desta revisão:** `Docs/poderes/qa/antigravity/d/rodada-20261119-revisao-v10-gate1/` (sem alterar nem sobrescrever `rodada-20261119-spear-v10/`, kits `v7`/`v8` ou `forge_spear_qa/classes/`)

---

## 1. Declaração de Integridade dos Assets e Estado Git

- **Modelo, rig, pivôs, geometria, textura, animações (`v10`) e lógica de combate/gameplay NÃO foram editados.**
- **Arquivos alterados/criados nesta revisão:**
  - `tools/lab_d_qa/d17_slide_audit_v10.py` (novo script read-only de auditoria de deslizamento + 4 testes de sanidade);
  - `tools/lab_d_qa/d17_revisao_visual_v10_gate1.py` (novo script de recaptura padronizada + validação de hashes/manifesto);
  - `tools/lab_d_qa/forge_spear_qa/src/com/labd/spearqa/ForgeQaHarness.java` (somente enquadramento de câmera `FOV=50, R=3.80m`, zeramento de interpolação `xo/yo/zo` e alternância do bloco-alvo para eliminar obstrução frontal/corrida; sem alterar duração, clipes, entidade ou renderer);
  - `tools/lab_d_qa/forge_spear_qa/build/labdspearqa.jar` (`310535` bytes, SHA-256 `8091fc0c22feda3c747f35f3dd9c06d8b9b77488f56799d3ca2d0cf3f76bf69c`);
  - Artefatos e evidências em `Docs/poderes/qa/antigravity/d/rodada-20261119-revisao-v10-gate1/`.
- **Comprovação de hashes antes vs depois (`telemetria/hashes_antes_vs_depois.json`):** `8/8` arquivos imutáveis (`ag_d_v10_spear.bbmodel`, `.animation.json`, `.export.geo.json`, `.roundtrip.bbmodel`, `_qa_stage.bbmodel`, cópias em `forge_spear_qa/resources/` e textura) permaneceram **bit-a-bit idênticos (`all_unchanged: true`)**.

---

## 2. Riscos Avaliados Antes/Depois

| Risco | Probabilidade | Impacto | Reversibilidade | Resultado observado |
|---|---|---|---|---|
| Contaminação de modelo/animação `v10` | Baixa | Alto | Alta (`git diff` + hashes) | **0 alterações** (`8/8` hashes idênticos) |
| Nova trava do Blockbench `5.2.2` (`PID 1672`, `MainWindowHandle=0`) | *Não quantificável em %* (histórico recente) | Médio | Alta (não encerrar processo à força) | **Materializou-se:** `load_project(ag_d_v10_spear.bbmodel)` expirou em `240s` e `get_status` em `61s`; captura limpa de Blockbench registrada como **PENDENTE** |
| Erro de enquadramento no Forge isolado | Baixa | Baixo | Alta (`ForgeQaHarness.java`) | **Resolvido:** vista frontal `tk 014` sem obstrução, escala padronizada e F5 separado em prancha própria |

---

## 3. Auditoria Metodológica de `slide_blk` e Testes de Sanidade

1. **Fórmula e parâmetros reais verificados (`d9_rig_and_weapons.py`, `d17_slide_audit_v10.py`):**
   - **Pontos da sola (`SOLE_LOCAL_OFFSETS_R/L`):** 5 marcadores no frame local de `foot_right`/`foot_left`: pontas internas/externas (`[±1.65, -1.5, -3.4]`), calcanhares (`[±1.65, -1.5, +1.6]`) e centro da bola do pé (`[0.0, -1.5, -1.2]`).
   - **Regra de contato:** pé em contato no tick `k` quando `min_sole_y <= 0.15 BB` (`16 BB = 1 bloco`). Pares são contados apenas quando o **mesmo pé** está em contato em `k-1` e `k` (`dt = 0.05 s`).
   - **Referencial por tipo de clipe:**
     - **Estacionário:** deslocamento horizontal `XZ / 16.0` entre ticks consecutivos de contato (avaliado tanto no pivô `foot_right/foot_left` quanto no marcador contínuo `ball_center`).
     - **Corrida com deslocamento (`run_loop`):** identifica janelas contínuas de apoio (`>= 2` ticks), estima uma única velocidade de recuo no espaço do modelo (`v_stance = +36.06 BB/s = 2.254 blk/s`) e reconstrói a posição no mundo `world_xz(t) = foot_xz(t) - [0, v_stance * (t - t0)]`, aplicando a compensação **uma única vez**.
     - **Por quê `d12` marcou `0.3427 blk` em `run_loop`:** `d12_qa_spear_v6.py` (linhas 142/148) definiu `forward_bb_tick = +3.68 BB/tk` e calculou `hypot(df[0], df[2] + 3.68)` quando `df[2]` já é `+1.80 BB/tk`, **somando** os dois e contando o avanço em dobro (`+5.48 BB = 0.3427 blk`).
     - **Cadeia mista (`spear_run_chain_preview`):** auditada por trechos compatíveis (`0.00..0.30s` estacionário; `0.30..1.20s` corrida no referencial mundo; `1.20..1.60s` estacionário).
   - **Limite aplicado:** `< 0.05 blk` (`foot_slide_lt_0.05_blk`).

2. **Testes de sanidade executados (`SANITY_TESTS_ALL_PASS: True`, exit `0`):**
   - `test_1_planted_stationary`: pé parado apoiado (`8` pares) -> `0.0000 blk` (**PASS**).
   - `test_2_translating_run_zero_world_slip`: corrida com apoio a `2.2375 blk/s` sem escorregamento no mundo -> `0.0000 blk` (**PASS**).
   - `test_3_swing_leg_off_ground`: pé esquerdo em balanço (`min_left_sole_bb = 2.299 > 0.15`), `0` eventos atribuídos ao balanço -> `0.0000 blk` (**PASS**).
   - `test_4_negative_synthetic_slip_0_12_blk`: controle negativo com escorregamento sintético no solo `+0.12 blk/tk` -> detectado **`0.1200 blk` (`4` ticks sinalizados)** (**PASS**).

3. **Tabela Completa de Classificação (`v9` vs `v10 d12` vs `Revisão Gate 1`):**

| Clipe (`v10`) | `d12` legado | Auditado (Pivô) | Auditado (`ball_center`) | Referencial / Ticks críticos | Classificação |
|---|---:|---:|---:|---|---|
| `spear_guard_idle` | `0.0002` | `0.0002` | `0.0003` | Estacionário (todos os ticks `0..40`) | **PASS** |
| `spear_combo_1_thrust` | `0.0063` | `0.0063` | `0.0105` | Estacionário (`ticks 0..16`) | **PASS** |
| `spear_combo_2_spin_downcut` | `0.0001` | `0.0001` | `0.0073` | Estacionário (`ticks 0..24`) | **PASS** |
| `spear_combo_3_rising_cut` | `0.0002` | `0.0002` | `0.0050` | Estacionário (`ticks 0..18`) | **PASS** |
| `spear_combo_4_tornado` | `0.0003` | `0.0003` | `0.0277` | Estacionário (`ticks 0..20`) | **PASS** |
| `spear_combo_5_overhead_slam` | `0.0646` | **`0.0646`** | **`0.0653`** | Estacionário: pé **esquerdo** em `yl=0.0` desliza `0.0539` (`tk 16..18`) e `0.0646` (`tk 22..24`) — herdado `v9` | **FAIL** |
| `spear_combo_2_to_4_preview` | `0.0003` | `0.0003` | `0.0277` | Estacionário (`ticks 0..62`) | **PASS** |
| `spear_combo_1_to_5_preview` | `0.0646` | **`0.0646`** | **`0.1013`** | Estacionário: além de `C5` (`tk 94..96`, `100..102`), pé **direito** desliza até `0.1013 blk` no retorno à guarda (`tk 107..115`, `yr<=0.083`) | **FAIL** |
| `run_start` | `0.0002` | `0.0002` | `0.0009` | Estacionário (`ticks 0..6`) | **PASS** |
| `run_loop` | `0.3427` | **`0.0000`** | **`0.0017`** | Mundo compensado (`2.254 blk/s` descontado 1x; `d12` somava `+3.68`) | **PASS** |
| `run_stop` | `0.0001` | `0.0001` | `0.0011` | Estacionário (`ticks 0..8`) | **PASS** |
| `spear_run_chain_preview` | `0.1127` | **`0.0002`** | **`0.0017`** | Por trechos (`0.00..0.30` estac., `0.30..1.20` mundo, `1.20..1.60` estac.) | **PASS** |
| `jump_start` | `0.0002` | `0.0002` | `0.0024` | Estacionário de decolagem (`ticks 0..7`) | **PASS** |
| `fall_loop` | `0.0000` | `0.0000` | `0.0000` | Aéreo (`0` pares de contato no piso) | **PASS** |
| `land` | `0.0001` | `0.0001` | `0.0025` | Estacionário de aterrissagem (`ticks 0..7`) | **PASS** |

---

## 4. Recaptura Visual, Limites do Harness Forge e Pendência do Blockbench

- **Recaptura Forge `1.20.1 (47.4.10)` + GeckoLib `4.8.4` (*Isolated Harness ONLY*):**
  - Executada em perfil e mundo descartáveis (`run/spear-qa/`), `returncode = 0`, `54.64 s`, `121` frames capturados e `121` linhas em `forge_qa_telemetry.jsonl`, todas as `12` animações confirmadas no log de telemetria (`fall_loop`, `jump_start`, `land`, `run_loop`, `run_start`, `run_stop`, `spear_combo_1..5`, `spear_guard_idle`). Nenhuma exceção do mod/GeckoLib em `forge_latest.log` (apenas linha informativa padrão offline do `RealmsClient` na linha 70).
  - **Enquadramento corrigido:**
    - `f4_forge_revisado/forge_v10_vistas_padronizadas_sem_obstrucao.png`: `FOV=50`, `R=3.80 m`, `0%` obstrução do bloco dourado na vista frontal (`tk 014`) e em todo o ciclo, com altura consistente.
    - `f4_forge_revisado/forge_v10_f5_terceira_pessoa_separada.png`: vista F5 isolada em prancha própria (`f5_third_person_back` / `f5_third_person_front`), sem misturar com as vistas padronizadas.
    - `f4_forge_revisado/rev_forge_v10_isolado_20fps.mp4`: `121` frames contínuos a `20 FPS` (`6.05 s`).
  - **Limite explícito do Forge:** prova carregamento e reprodução dos assets `v10` no **harness isolado (`labdspearqa`)** apenas; **não comprova** integração no mod completo (`bleachmod`), hitboxes de gameplay ou compatibilidade com outros mods/renderizadores (gate de integração permanece **PENDENTE**).
- **Recaptura frontal limpa no Blockbench (`PENDENTE / BLOQUEADO`):**
  - Em `d17_revisao_visual_v10_gate1.py`, `load_project(ag_d_v10_spear.bbmodel)` expirou em `240 s` na porta `127.0.0.1:8787` (`Blockbench.exe PID 1672`, `MainWindowHandle=0`), e a checagem seguinte `bleach-blockbench get_status` expirou em `61000 ms`.
  - Seguindo a regra operacional, parei após as falhas sem encerrar o processo externo nem simular capturas novas do Blockbench. As pranchas anteriores da `rodada-20261119-spear-v10/` continuam intactas, porém suas vistas `front` têm o poste vertical `qa_target_dummy_temp` cruzando o centro do personagem.

---

## 5. Validação do Manifesto (`SHA256_MANIFEST.json`)

O manifesto em `Docs/poderes/qa/antigravity/d/rodada-20261119-revisao-v10-gate1/SHA256_MANIFEST.json` foi revalidado por script independente lendo tamanho real em bytes e SHA-256 de cada arquivo listado (`manifest_validation.json`, erro `0`). Itens explicitamente não validados nesta revisão: captura Blockbench frontal limpa de `ag_d_v10_spear.bbmodel` (bloqueada por timeout do editor) e runtime do mod completo (além do harness isolado).
