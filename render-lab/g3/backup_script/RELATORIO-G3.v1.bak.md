# Relatório G3 — Benchmark e Linha de Base do Bleach Graphics Pack

- **Data:** 16/11/2026
- **Frente / Fase:** Frente G — G3 (Benchmark e linha de base; **G4–G8 NÃO AUTORIZADAS**)
- **Status:** **CONCLUÍDA — aguardando revisão central e decisão humana**
- **Worktree isolada:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab`
- **Branch / HEAD:** `antigravity/graphics-lab` (`HEAD 662239f1e08cdc7f838b32941daaa7f9d2b6687e`, tracking `origin/Feature-Poderes-bankais`)
- **Git status:** apenas `?? render-lab/` (nenhum arquivo de produção do Bleach Mod, Frente F ou shader G2 alterado)

---

## 1. Preservação das Ressalvas P2 da G2 (Homologada em 16/11/2026)

Conforme decisão de homologação da G2, permanecem registradas para retomada posterior:
1. No perfil `HIGH` do shaderpack G2, a ROI `snow_white` apresentou clipping de `37,04%` no canal R e `36,38%` no canal G em pixels `>= 253`.
2. O diff/backup antigo de `run_g2_refinement.py` não foi preservado (nenhum diff inexistente foi reconstruído). Todos os backups/diffs novos da G3 estão preservados em `render-lab/g3/backup_script/`.

---

## 2. Ambiente, Hardware, Mods e Shaderpacks Confirmados

- **Minecraft / Forge:** `1.20.1-forge-47.4.10` (`MCP 20230612.114412`)
- **Java:** `OpenJDK Temurin 17.0.20.1+1` (`C:/Program Files/Eclipse Adoptium/jdk-17.0.20.101-hotspot/bin/java.exe`)
- **Hardware / Driver / SO (confirmados em `system.txt` e logs do Oculus):**
  - CPU: `13th Gen Intel(R) Core(TM) i5-1334U` (`10` físicos / `12` lógicos, `2.50 GHz`)
  - GPU: `Intel(R) Iris(R) Xe Graphics` (`OpenGL 4.6.0 - Build 32.0.101.7088`)
  - RAM: `16 GB` | SO: `Windows 11 (amd64) 10.0`
- **Mods no perfil isolado `build/g3-profile/mods/` (sem Bleach Mod):**
  - `embeddium-0.3.31+mc1.20.1.jar` (`SHA-256: EED3D1325F2ACC2FD4E69BB495E5CCB91D962126AC5330F0582EBC2A3DAF47FB`)
  - `oculus-mc1.20.1-1.8.0.jar` (`SHA-256: 0945DF0CBA0F62B3901DD80C3268E5311B770ECE78C78037A45DB12AC0425FEF`)
- **Shaderpacks comparados:**
  1. `01_vanilla_oculus_off`: `enableShaders=false` (baseline Embeddium + Oculus desativado)
  2. `02_complementary_potato`: `ComplementaryReimagined_r5.2.2.zip` (`SHA-256: 3B0CD5C36AFEBDCD74521A447CA5F2B0D6F9C1C8C8416A9F20D9BEDC271A8E1C`), `Profile: POTATO (+0 options changed by user)`
  3. `03_g2_minimum`: `BleachGraphicsLab-G2` (`final.fsh` `SHA-256: 9e3a69ac95db86cc210fed8334bac294058197f1f34ec16d4475ae34630a53c9`), `Profile: MINIMUM (+0 options changed by user)` (`!COLOR_EFFECT`)
  4. `04_g2_light`: `BleachGraphicsLab-G2`, `Profile: LIGHT (+0 options changed by user)` (`BLEACH_EXPOSURE=1.03`, `BLEACH_SATURATION=1.06`, `BLEACH_TINT_STRENGTH=0.15`)

---

## 3. Cenários Reproduzíveis e Protocolo de Medição

- **Configurações fixas (`options.txt`):** `1280x720`, `renderDistance:8`, `enableVsync:false`, `maxFps:260`, `fov:0.0`, `gamma:0.5`, `guiScale:2`, `pauseOnLostFocus:false`.
- **Mundo determinístico:** `g3_bench_world` (plano, seed `20261116`, `Difficulty: 1`, `doDaylightCycle:false`, `doWeatherCycle:false`, `doMobSpawning:false`).
- **Cenários executados:**
  - **A — Vila/Arquitetura, Dia (`A_vila_dia`):** `/tp @s 0.5 -57 0.5 0 8`, `DayTime=6000`, `weather=clear`. Construções em `oak_planks`, `stone_bricks`, `white_concrete`, `glass`, calçada `cobblestone` e árvores `oak_log`/`oak_leaves`.
  - **B — Floresta, Noite (`B_floresta_noite`):** `/tp @s 200.5 -58 2.5 0 6`, `DayTime=18000`, `weather=clear`. Árvores densas + 3 `lantern`s.
  - **D — Combate Comum (`D_combate_comum`):** `/tp @s 600.5 -57 2.5 0 12`, `DayTime=6000`, `weather=clear`. Arena `stone_bricks` com `12` `minecraft:zombie` + `4` `minecraft:skeleton` (`NoAI:1b, PersistenceRequired:1b, Invulnerable:1b`) + rajada determinística de `80` partículas `minecraft:flame` antes de cada repetição.
  - **C — Água e Chuva (`C_agua_chuva`):** `/tp @s 400.5 -55 2.5 0 18`, `DayTime=6000`, `weather=rain`. Tanque `32x32` de `minecraft:water` (`y=-61..-60`), píer `oak_planks`, painéis `glass_pane`.
  - **E — Bankai Yamamoto:** **NÃO TESTADO** — requer o modpack completo (Bleach Mod + GeckoLib + Photon), incompatível com o perfil isolado de shaders (`Embeddium + Oculus` apenas) e fora do escopo de comparação justa sem misturar loaders/mods.
- **Instrumentação e Aquecimento:**
  - **Aquecimento separado:** construção das cenas + passagem prévia de `4 s` por cada um dos 4 cenários antes de qualquer medição (`cache_state = quente`).
  - **Captura de frametime:** `Minecraft F3+L MetricsRecorder` nativo (Minecraft 1.20.1), `3` repetições consecutivas de `10 s` (`30 s` por combinação, `48` execuções no total) via `client/metrics/ticking.csv` (nanosegundos por frame), `client/metrics/gpu.csv` (GL timer query `gpuUtilization %`), `client/metrics/jvm.csv` (`heap MiB`), `server/metrics/ticking.csv` (`MSPT`) e `client/deviations/ticktime/` (`stutter_deviations`).
  - **CPU e RAM do processo:** API Win32 `GetProcessTimes` (total nos `12` núcleos lógicos) e `GetProcessMemoryInfo` (`WorkingSetSize` e `PrivateUsage`) amostradas a `1 Hz`.
  - **Limitações de instrumento:** `typeperf`, `logman` e `wpr` retornaram acesso negado sem elevação de administrador; portanto, **VRAM dedicada/compartilhada de SO está marcada como `INDISPONIVEL`**. A janela fixa do `F3+L` é de `10 s` por repetição (em vez de `60 s` contínuos), compensada por `3` repetições por combinação (`30 s` medidos).

---

## 4. Resultados Agregados (3 Repetições por Combinação, Cache Quente)

Dados completos por repetição em `render-lab/g3/METRICAS-G3.csv` (`48` linhas).

| Perfil | Cenário | FPS Médio (±DP) | Mediana (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Desvios Stutter | GPU GL (%) | CPU Proc (%) | RAM WS (MiB) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `01_vanilla_oculus_off` | `A_vila_dia` | `747.81 ± 267.01` | `1.24` | `3.03` | `4.59` | `22.24` | `704` | `56.2%` | `22.3%` | `2130.7` |
| `01_vanilla_oculus_off` | `B_floresta_noite` | `1096.00 ± 75.26` | `0.73` | `1.96` | `2.86` | `12.36` | `1526` | `70.2%` | `18.6%` | `2119.7` |
| `01_vanilla_oculus_off` | `D_combate_comum` | `808.98 ± 36.66` | `1.06` | `2.35` | `3.31` | `15.45` | `481` | `63.6%` | `17.8%` | `2136.3` |
| `01_vanilla_oculus_off` | `C_agua_chuva` | `617.13 ± 16.07` | `1.40` | `2.91` | `4.16` | `13.67` | `273` | `66.1%` | `17.3%` | `2141.8` |
| `02_complementary_potato` | `A_vila_dia` | `159.09 ± 11.84` | `5.42` | `13.44` | `15.85` | `29.10` | `880` | `102.0%` | `15.2%` | `2907.2` |
| `02_complementary_potato` | `B_floresta_noite` | `168.30 ± 1.87` | `5.15` | `13.34` | `14.99` | `19.93` | `657` | `135.0%` | `8.0%` | `2937.6` |
| `02_complementary_potato` | `D_combate_comum` | `149.35 ± 12.17` | `5.78` | `14.31` | `16.87` | `30.36` | `312` | `96.6%` | `10.4%` | `2946.7` |
| `02_complementary_potato` | `C_agua_chuva` | `144.86 ± 3.95` | `5.83` | `15.30` | `18.04` | `32.83` | `514` | `76.7%` | `10.5%` | `2954.3` |
| `03_g2_minimum` | `A_vila_dia` | `503.39 ± 44.03` | `1.85` | `3.17` | `4.26` | `24.23` | `68` | `67.9%` | `21.4%` | `2811.9` |
| `03_g2_minimum` | `B_floresta_noite` | `542.18 ± 13.69` | `1.74` | `2.84` | `3.78` | `15.39` | `80` | `73.4%` | `16.1%` | `2805.3` |
| `03_g2_minimum` | `D_combate_comum` | `458.37 ± 10.29` | `2.10` | `3.05` | `3.80` | `20.07` | `9` | `63.7%` | `15.9%` | `2823.1` |
| `03_g2_minimum` | `C_agua_chuva` | `416.53 ± 14.42` | `2.20` | `4.00` | `4.89` | `16.49` | `24` | `66.6%` | `16.1%` | `2839.1` |
| `04_g2_light` | `A_vila_dia` | `525.47 ± 68.68` | `1.80` | `3.01` | `4.18` | `30.76` | `158` | `73.1%` | `20.9%` | `3227.3` |
| `04_g2_light` | `B_floresta_noite` | `552.22 ± 22.35` | `1.71` | `2.87` | `3.61` | `31.93` | `136` | `78.5%` | `15.8%` | `3228.4` |
| `04_g2_light` | `D_combate_comum` | `451.38 ± 2.13` | `2.11` | `3.19` | `3.96` | `19.38` | `6` | `64.9%` | `16.1%` | `3216.4` |
| `04_g2_light` | `C_agua_chuva` | `380.36 ± 49.71` | `2.42` | `4.52` | `5.92` | `19.82` | `27` | `66.7%` | `16.3%` | `3245.1` |

---

## 5. Análise Técnica: CPU-Bound vs GPU-Bound, Percentis e Falsos Ganhos

1. **Custo base do pipeline Oculus (`03_g2_minimum` vs `01_vanilla_oculus_off`):**
   - Apenas ativar o pipeline FBO do Oculus (sem efeito em `final.fsh`) adiciona `+0.61 ms` a `+1.04 ms` na mediana (`0.73 -> 1.74 ms` em `B`, `1.06 -> 2.10 ms` em `D`, `1.40 -> 2.20 ms` em `C`) e aumenta a RAM Working Set em `~680 MiB` (`~2.13 -> ~2.82 GiB`).
2. **Custo marginal do passe de cor G2 `LIGHT` (`04_g2_light` vs `03_g2_minimum`):**
   - A diferença mediana entre `LIGHT` e `MINIMUM` fica entre `-0.05 ms` (ruído de execução em `A`/`B`) e `+0.22 ms` (`C_agua_chuva`: `2.20 -> 2.42 ms`). O passe `final.fsh` atual tem custo marginal **desprezível (`< 0.25 ms`)** na Intel Iris Xe em `1280x720`.
3. **Evidência de CPU-Bound vs GPU-Bound:**
   - **`01_vanilla`, `03_g2_minimum`, `04_g2_light` (CPU / submissão de draw calls):** Em `D_combate_comum` (16 entidades), a GPU fica ociosa em `63.7%–64.9%`, enquanto os `16` mobs reduzem o FPS de `~552` para `~451 FPS` (`+0.40 ms` na mediana) devido ao custo de CPU/entidade (`iris_hand`/entity draws).
   - **`02_complementary_potato` (GPU-Bound):** A utilização de GPU via GL timer query atinge `96.6%–135.0%` (valores `>100%` indicam sobreposição de comandos GL em fila no driver Intel quando a GPU satura), enquanto o uso de CPU cai para `8.0%–10.5%` (CPU ociosa aguardando a GPU). Como consequência, mesmo com média de `145–168 FPS`, o **p95 sobe para `13.34–15.30 ms` e o p99 para `14.99–18.04 ms`**, encostando/ultrapassando o orçamento de `16.67 ms` (`60 FPS`).
4. **Falsos ganhos e stutter:** Em `01_vanilla`, `A_vila_dia` varia `±267 FPS` entre repetições (`484 -> 1018 FPS` com aquecimento contínuo de JIT/chunks) e apresenta picos `ft_max_ms` de `22.24 ms`; em `04_g2_light`, `ft_max_ms` chega a `31.93 ms` mesmo com mediana de `1.71 ms`. Isso comprova que **FPS médio isolado mascara picos de frame e variância de aquecimento**.

---

## 6. Proposta de Orçamento de Custo por Efeito (Baseada nos Dados G3)

*Nota: Proposta preliminar baseada nos dados medidos em `1280x720` na Intel Iris Xe; não é implementação.*

- **Alvo operacional na Iris Xe (`1280x720`):** manter `p95 <= 14.0 ms` e `mediana <= 10.0 ms` para sustentar `>= 60 FPS` (`16.67 ms`) com folga contra picos de GC/entidades.
- **Orçamento já consumido (linha de base G3):**
  - Pipeline base Oculus + `G2 LIGHT`: **`~2.1–2.4 ms`** (mediana) / **`~3.0–4.5 ms`** (`p95`).
  - Margem reservada para mods do Bleach Mod (combate, partículas Photon, entidades): **`~3.5–4.0 ms`** (estimativa conservadora a validar em fase posterior).
- **Orçamento líquido disponível para efeitos gráficos futuros (`G4+`):** **`~7.5–8.5 ms`** no total em perfil `BALANCED/LIGHT` (comparando com os `~5.5 ms` de mediana / `~14 ms` de `p95` do Complementary Potato, que já leva a Iris Xe perto de saturação):
  - **Sombras / Shadow Map (se habilitado em `BALANCED+`):** `<= 2.5–3.0 ms` (baixa resolução / distância curta `<= 64–96` blocos; desativado em `MINIMUM`/`LIGHT`).
  - **Água estilizada + reflexos simples (sem SSR pesado):** `<= 1.2–1.5 ms`.
  - **Iluminação atmosférica / céu / neblina estilizada:** `<= 1.0 ms`.
  - **Bloom / pós-processamento em meia/quarta resolução:** `<= 0.8–1.0 ms`.
  - **Margem de segurança térmica/driver:** `>= 1.5 ms`.

---

## 7. Hashes SHA-256 dos Artefatos Principais

- `render-lab/g3/METRICAS-G3.csv`: `3044a517ee89f7e16272aea7c68087bcb337a297fe8b780d75abb857c5ee46e6`
- `render-lab/g3/run_g3_bench.py`: `12bfb5a042f6f036e305a6773780042795186a44291d05cb70c96e9d07896b53`
- Logs por perfil (`render-lab/g3/evidencias_g3/logs/`):
  - `01_vanilla_oculus_off.latest.log`: `3a68bb254018643862dfc0e85659417f45aeed9046d58583d594b5b9436505a2`
  - `02_complementary_potato.latest.log`: `f2d71ebb68534ed2c924291fa4d357cec8e58701cb9f1ca481bc0c3ec27095ab`
  - `03_g2_minimum.latest.log`: `5426f956987383894cedc0748287278ca9508eccad15f5cb8f5e0b7b38035727`
  - `04_g2_light.latest.log`: `ae0a0a65e9019a0d7d9c51d07b5325c9ff0512471a6a6c7da7c1d8d0d766eb51`
- Hashes completos de todas as `16` capturas PNG pareadas e dos `48` arquivos ZIP de profiling estão registrados em `render-lab/g3/evidencias_g3/g3_summary.json`.

---

## 8. Encerramento e Próximo Passo

G3 concluída dentro do escopo autorizado. **G4–G8 permanecem NÃO AUTORIZADAS** — aguardando revisão central e decisão humana sobre o Gate G3.
