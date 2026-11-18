# Auditoria de R1 e Interrupção por Suspensão — Bateria G3 (`g3_full_20261117_205330`)

**Data da auditoria:** `2026-11-17`
**Execução auditada:** [g3_full_20261117_205330](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack/antigravity-graphics-lab/render-lab/g3/presentmon_full/g3_full_20261117_205330)
**Status da execução:** `FAILED` (interrupção por suspensão do sistema operacional durante `R2 / 04_g2_light / A_vila_dia`, abortado de forma fail-closed sem corromper nem sobrescrever `R1`)

---

## 1. Preservação integral dos artefatos da Sessão 1

Nenhum arquivo dentro de [g3_full_20261117_205330](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack/antigravity-graphics-lab/render-lab/g3/presentmon_full/g3_full_20261117_205330) foi alterado, movido ou apagado:
- **2 CSVs de pré-voo (`10 s`):** preservados em `raw/`.
- **16 CSVs concluídos da R1 (`60 s`):** preservados em `raw/` com hashes SHA-256 íntegros.
- **1 CSV parcial da R2 (`r2_04_g2_light_A_vila_dia_rep2.csv`):** preservado em `raw/` e formalmente classificado como **INVÁLIDO por duração** (`37.656 s`).
- **Logs, capturas, metadados e relatório original:** `19` screenshots em `screenshots/`, logs (`latest.log`, `options.txt`, `oculus.properties`, `.txt` dos shaderpacks), `profile_meta_*.json`, `ipc/helper.log`, `ipc/capture_response.json`, `suite_orchestrator_result.json`, `METRICAS-G3-PRESENTMON.csv`, `g3_presentmon_summary.json` e `RELATORIO-G3-PRESENTMON.md` preservados integralmente.

---

## 2. Linha do tempo exata da Sessão 1 e da suspensão

Fonte: [helper.log](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack/antigravity-graphics-lab/render-lab/g3/presentmon_full/g3_full_20261117_205330/ipc/helper.log), [suite_orchestrator_result.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack/antigravity-graphics-lab/render-lab/g3/presentmon_full/g3_full_20261117_205330/suite_orchestrator_result.json) e [capture_response.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack/antigravity-graphics-lab/render-lab/g3/presentmon_full/g3_full_20261117_205330/ipc/capture_response.json).

1. **Início do auxiliar PresentMon elevado (1 UAC):** `2026-11-17T20:53:33.9076988-03:00` (`orchestrator_is_elevated = false`, `mc_launched_without_elevation = true`).
2. **Pré-voo 1/2 (`01_vanilla_oculus_off`, `A_vila_dia`, `10 s`, PID `20152`):** `20:54:47.871` → `20:55:00.061-03:00` (`SUCCESS`, `5.603` linhas, `9.964 s`).
3. **Pré-voo 2/2 (`04_g2_light`, `A_vila_dia`, `10 s`, PID `23576`):** `20:56:13.727` → `20:56:25.296-03:00` (`SUCCESS`, `3.403` linhas, `9.964 s`).
4. **Rodada R1 (`16 × 60 s`):** `20:58:05.867` (`01_vanilla_oculus_off / A_vila_dia`) → `21:21:03.618-03:00` (`04_g2_light / C_agua_chuva`). Todas as `16` capturas concluíram em ordem (`01 -> 02 -> 03 -> 04`, cenários `A -> B -> D -> C`).
5. **Início de R2 (`r2_04_g2_light_A_vila_dia_rep2`, PID `13340`):** iniciado em `2026-11-17T21:22:47.8839639-03:00` (`helper.log`: `21:22:48.3713961-03:00`).
6. **Suspensão do sistema operacional e retorno:** o Windows entrou em suspensão durante a janela de captura e despertou em `2026-11-17T21:55:41.3834513-03:00` (salto de relógio de parede de **~32 min 54 s**).
7. **Detecção e aborto fail-closed:** o PresentMon registrou apenas `37.656 s` de eventos (`time_start_ms = 16.9762`, `time_end_ms = 37672.8912`, `14.631` linhas). O auxiliar retornou `status = FAILED`, `reason = "DURATION_OUT_OF_RANGE (37.656s not in [55, 65])"`, e o orquestrador encerrou a suíte (`helper_closed_cleanly = true`, `mc_exit_code = 0`) às `21:55:42.7428022-03:00`, preservando `profile_meta_r2_04_g2_light.json` com `captures: []`.

---

## 3. Inventário e Auditoria Completa dos CSVs (`18` válidos + `1` inválido)

Critérios de auditoria aplicados (todos verificados diretamente nos CSVs brutos e em [METRICAS-G3-PRESENTMON.csv](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack/antigravity-graphics-lab/render-lab/g3/presentmon_full/g3_full_20261117_205330/METRICAS-G3-PRESENTMON.csv)):
- PID único igual ao `PID` lançado sem elevação (`pid_mismatches == 0`).
- Duração temporal (`TimeInMs` max − min) dentro da tolerância (`9.5–10.5 s` no pré-voo; `55–65 s` na bateria principal).
- `100.0%` de cobertura numérica finita em `MsBetweenPresents` e `MsGPUTime`.
- Semântica obrigatória: `MsBetweenPresents` (`Composed: Copy with GPU GDI` / `Other`) é intervalo entre chamadas `Present`; `MsGPUTime` é tempo de GPU reportado pelo PresentMon. Nenhum campo é apresentado como FPS exibido ou ticktime.

### 3.1 Pré-voo (`10 s`) — VÁLIDOS (`2/2`)

| Arquivo | PID | Linhas | Duração (s) | `MsBetweenPresents` p50 / p95 / p99 (ms) | `MsGPUTime` p50 (ms) | SHA-256 | Veredito |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `preflight_01_vanilla_oculus_off_A_vila_dia_rep1.csv` | `20152` | `5603` (`0` mismatches) | `9.964` | `1.637 / 3.007 / 4.062` | `1.537` | `d735f44c2ea3e5263220267a5e66de4c1c0fb1aa9beb0f4ac82ba2075f6820f0` | **VÁLIDO (pré-voo S1)** |
| `preflight_04_g2_light_A_vila_dia_rep1.csv` | `23576` | `3403` (`0` mismatches) | `9.964` | `2.713 / 4.943 / 6.176` | `2.593` | `a6d47e4f94c4f3dba8fe3ebb64a650465e294ef44608f60e75d6184c0434d632` | **VÁLIDO (pré-voo S1)** |

### 3.2 Rodada R1 (`60 s`) — VÁLIDOS (`16/16`)

Todas as `16` capturas abaixo tiveram `pid_mismatches = 0`, `pres_valid_pct = 100.0%`, `gpu_valid_pct = 100.0%`, `PresentMode = Composed: Copy with GPU GDI` (`100%`) e `PresentRuntime = Other` (`100%`).

| Arquivo | Perfil | Cenário | PID | Linhas | Dur (s) | `MsBetweenPresents` p50 / p95 / p99 (ms) | `MsGPUTime` p50 (ms) | SHA-256 | Veredito |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `r1_01_vanilla_oculus_off_A_vila_dia_rep1.csv` | `01_vanilla_oculus_off` | `A_vila_dia` | `28056` | `33090` | `59.969` | `1.5671 / 3.5436 / 5.3234` | `1.5084` | `90951b902de638028c1f2c34a4131af391ed0498ea3d1fa8a3045fdb458684a9` | **VÁLIDO (S1 R1)** |
| `r1_01_vanilla_oculus_off_B_floresta_noite_rep1.csv` | `01_vanilla_oculus_off` | `B_floresta_noite` | `28056` | `36758` | `59.980` | `1.4790 / 3.0151 / 4.1040` | `1.3712` | `2709a6e226d3e0db1ab2578b83022530b158a0c899ceb70c59d6b78c59e6c417` | **VÁLIDO (S1 R1)** |
| `r1_01_vanilla_oculus_off_D_combate_comum_rep1.csv` | `01_vanilla_oculus_off` | `D_combate_comum` | `28056` | `27157` | `59.991` | `1.9719 / 3.8950 / 5.1832` | `1.9557` | `72f857dcba38973bc1687d01c276792ac781eab624089f86ffc1d88e0db99df0` | **VÁLIDO (S1 R1)** |
| `r1_01_vanilla_oculus_off_C_agua_chuva_rep1.csv` | `01_vanilla_oculus_off` | `C_agua_chuva` | `28056` | `23019` | `59.982` | `2.3654 / 5.1717 / 6.1691` | `2.3281` | `2cd4cd3d74f2034ef2771ffe17bb791b339aa3be6ac2e538d5ef6dd1e7c1c6d4` | **VÁLIDO (S1 R1)** |
| `r1_02_complementary_potato_A_vila_dia_rep1.csv` | `02_complementary_potato` | `A_vila_dia` | `25416` | `7111` | `59.933` | `7.9254 / 13.8517 / 16.2374` | `8.2796` | `dc84cb90c48f2c03aaab26eb0e007482056c826773140d8d34e4c901c9c4d729` | **VÁLIDO (S1 R1)** |
| `r1_02_complementary_potato_B_floresta_noite_rep1.csv` | `02_complementary_potato` | `B_floresta_noite` | `25416` | `7335` | `59.936` | `7.7188 / 13.8220 / 16.8630` | `7.9953` | `41c128ae88d5aa2c342607c15a5a9268ed36de492288c7f3697e573e8651f707` | **VÁLIDO (S1 R1)** |
| `r1_02_complementary_potato_D_combate_comum_rep1.csv` | `02_complementary_potato` | `D_combate_comum` | `25416` | `6802` | `59.936` | `8.0357 / 14.9829 / 19.0386` | `8.5357` | `6f2b2d803cb92792c5a33c69818ea692a96091d0eab65cbb1988fb627e54be60` | **VÁLIDO (S1 R1)** |
| `r1_02_complementary_potato_C_agua_chuva_rep1.csv` | `02_complementary_potato` | `C_agua_chuva` | `25416` | `6696` | `59.934` | `7.9082 / 16.2346 / 20.2650` | `8.6774` | `d0379f9c4a05cc249dc8d20a3313b940e9b0a7fa518304e7327c7aa26a24bb3f` | **VÁLIDO (S1 R1)** |
| `r1_03_g2_minimum_A_vila_dia_rep1.csv` | `03_g2_minimum` | `A_vila_dia` | `23316` | `23425` | `59.961` | `2.3595 / 4.2269 / 5.4743` | `2.2946` | `97a255b8d0c0248c06309e2380454357e5724e6bb97deb245d6a92db3ce1aa37` | **VÁLIDO (S1 R1)** |
| `r1_03_g2_minimum_B_floresta_noite_rep1.csv` | `03_g2_minimum` | `B_floresta_noite` | `23316` | `22873` | `59.981` | `2.4099 / 4.4230 / 5.9198` | `2.3160` | `9b64033ea498a0ded65da1bf29a5970c488b0203a966305692ab77f99c1ebea9` | **VÁLIDO (S1 R1)** |
| `r1_03_g2_minimum_D_combate_comum_rep1.csv` | `03_g2_minimum` | `D_combate_comum` | `23316` | `18274` | `59.965` | `3.0170 / 5.2162 / 6.9189` | `2.9894` | `d828eded9d4f45ce4aeec577f85cf8632f082ab54b3ebc3c7823e3606f978268` | **VÁLIDO (S1 R1)** |
| `r1_03_g2_minimum_C_agua_chuva_rep1.csv` | `03_g2_minimum` | `C_agua_chuva` | `23316` | `16310` | `59.958` | `3.1925 / 6.4659 / 9.3952` | `3.2005` | `cbacb13cb3efec54cede07d903a87abfecf5a7e516a4bfd80f76ac0f0bdd7f37` | **VÁLIDO (S1 R1)** |
| `r1_04_g2_light_A_vila_dia_rep1.csv` | `04_g2_light` | `A_vila_dia` | `2732` | `22850` | `59.973` | `2.4123 / 4.4127 / 5.6757` | `2.3567` | `e7e7baef07e7036be6e49034e8417193d50ad43b9d7ca6f8f864f63254eccc9f` | **VÁLIDO (S1 R1)** |
| `r1_04_g2_light_B_floresta_noite_rep1.csv` | `04_g2_light` | `B_floresta_noite` | `2732` | `23467` | `59.957` | `2.3426 / 4.3160 / 5.6393` | `2.2773` | `0260faec95a058cfa252987a3e1f3ee52bf1fd5a6f0953697b73ee879a8c7936` | **VÁLIDO (S1 R1)** |
| `r1_04_g2_light_D_combate_comum_rep1.csv` | `04_g2_light` | `D_combate_comum` | `2732` | `20228` | `59.989` | `2.7566 / 4.7498 / 6.0513` | `2.7166` | `ff7d47cbb447e1e6f53898b2a95a9dcbff96129adc52b1fe21080ec4f88de411` | **VÁLIDO (S1 R1)** |
| `r1_04_g2_light_C_agua_chuva_rep1.csv` | `04_g2_light` | `C_agua_chuva` | `2732` | `16985` | `59.933` | `3.1702 / 6.3240 / 8.3510` | `3.1607` | `7a76aae5ac1305db6590720f9bef37b84131ff23980903ade0438a665a4b78bd` | **VÁLIDO (S1 R1)** |

### 3.3 Captura parcial de R2 — INVÁLIDA (`1/1`, excluída das agregações)

| Arquivo | Perfil | Cenário | PID | Linhas | Duração (s) | Motivo da invalidação | SHA-256 | Veredito |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `r2_04_g2_light_A_vila_dia_rep2.csv` | `04_g2_light` | `A_vila_dia` | `13340` | `14631` (`0` mismatches) | `37.656` (`16.9762..37672.8912 ms`) | Suspensão do SO (`21:22:48` → `21:55:42`); `DURATION_OUT_OF_RANGE (37.656s not in [55, 65])` | `980d18a9e15b6cbb6991d43f71ed0fed445fdab3093b0c72a2b788f28953c292` | **INVÁLIDO (excluir das médias)** |

---

## 4. Leitura técnica preliminar de R1 (N = 1 por combinação) e impacto da mudança de sessão

- **Custo do pipeline Oculus (`03_g2_minimum - 01_vanilla_oculus_off`, apenas R1):**
  - `A_vila_dia`: `+0.7924 ms` em `MsBetweenPresents` p50 (`+0.7862 ms` em `MsGPUTime` p50)
  - `B_floresta_noite`: `+0.9309 ms` (`+0.9448 ms` GPU p50)
  - `D_combate_comum`: `+1.0451 ms` (`+1.0337 ms` GPU p50)
  - `C_agua_chuva`: `+0.8271 ms` (`+0.8724 ms` GPU p50)
- **Custo marginal `04_g2_light - 03_g2_minimum` apenas em R1:**
  - `A_vila_dia`: `+0.0528 ms` (`2.4123 - 2.3595 ms`)
  - `B_floresta_noite`: `-0.0673 ms` (`2.3426 - 2.4099 ms`)
  - `C_agua_chuva`: `-0.0223 ms` (`3.1702 - 3.1925 ms`)
  - `D_combate_comum`: `-0.2604 ms` (`2.7566 - 3.0170 ms`)
  - **Observação crítica:** em R1 (`N = 1`), a diferença `04_g2_light` vs `03_g2_minimum` é sub-`0.1 ms` em `A/B/C` (e negativa em `B/C/D`), enquanto `preflight_04_g2_light` em `A_vila_dia` (`2.7133 ms`) diferiu de `r1_04_g2_light` em `A_vila_dia` (`2.4123 ms`) em `0.3010 ms` — ordem de grandeza superior à diferença marginal entre `LIGHT` e `MINIMUM`.
- **Consequência para a continuação (`R2` e `R3` na Sessão 2):**
  1. `R1` (`Sessão 1`) e `R2/R3` (`Sessão 2`) **não podem** ser apresentadas como execução contínua.
  2. Como a continuação executará **todas as `4` configurações completas em `R2` e `R3` dentro da Sessão 2** (na ordem balanceada prevista: `R2: 04 -> 03 -> 02 -> 01`; `R3: 02 -> 04 -> 01 -> 03`), os deltas pareados entre perfis (`03 - 01`, `04 - 03`, `02 - 04`) terão comparação **intra-sessão** válida em `R2` e `R3`, evitando misturar baseline térmico/OS da Sessão 1 com a Sessão 2.
  3. Se o desvio entre `Sessão 1 (R1)` e `Sessão 2 (R2/R3)` em um perfil de controle (`01_vanilla_oculus_off` ou `03_g2_minimum`) exceder a dispersão esperada ou inverter sinais entre `R2` e `R3`, o relatório combinado (`analyze_g3_combined.py`) sinalizará explicitamente qual comparação precisa ser repetida em sessão contínua única.

---

## 5. Plano de Continuação (`Sessão 2`)

- **Escopo da retomada:** executar **somente** `Round 2` (`16 × 60 s`) e `Round 3` (`16 × 60 s`) em nova pasta `render-lab/g3/presentmon_full/g3_resume_<timestamp>/`, com o mesmo pré-voo (`01_vanilla_oculus_off` `10 s` + `04_g2_light` `10 s`, funcionando também como reaquecimento e gate de saúde pós-retomada), Minecraft sem elevação e 1 único UAC para `presentmon_helper_full.ps1`.
- **Tempo restante estimado:** **~41 a 46 minutos** (`~2.5 min` pré-voo/reaquecimento + `32 min` de captura bruta PresentMon + `~7 a 10 min` de inicializações de perfil, pausas de `10 s` entre perfis e estabilização de cenas).
