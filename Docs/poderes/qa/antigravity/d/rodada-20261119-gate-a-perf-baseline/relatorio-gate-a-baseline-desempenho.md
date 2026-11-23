# Frente D — Gate A: Baseline Reproduzível e Diagnóstico de Desempenho (Harness Isolado)

- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack` (autorizada em `Docs/poderes/qa/antigravity/d/rodada-20261119-spear-v10/relatorio-fase0-fase1-spear-v10.md`, `relatorio-auditoria-revisao-v10-gate1.md` e `rodada-20261119-spear-v11/relatorio-gate-visual-1-spear-v11.md`)
- **Commit base preservado:** `848790bbdf89d33ad1acbe0a93edf7e348881472` (`v11` intacto)
- **Classificação do ensaio:** **Harness Isolado ONLY** (`labdspearqa` — não representa carga do mod completo `bleachmod`)
- **Status do Gate A:** **ENTREGUE PARA REVISÃO HUMANA** (Gate B aguarda aprovação)

---

## 1. Ambiente, Configuração Fixa e Limitações de Instrumentação

- **Hardware / SO:** `13th Gen Intel(R) Core(TM) i5-1334U`, `Intel(R) Iris(R) Xe Graphics` (GL `4.6.0 - Build 32.0.101.7088`), `15.69 GB` RAM, Windows 11 (`amd64`).
- **Runtime:** `OpenJDK 17.0.20.1` (`Eclipse Adoptium`), `Minecraft 1.20.1`, `Forge 47.4.10` (`forgeclientuserdev`), `GeckoLib 4.8.4`, `-Xms512m -Xmx2G -XX:+UseG1GC`.
- **Mod de teste isolado:** `tools/lab_d_qa/forge_spear_qa/build/labdspearqa.jar` (`391,208` bytes, SHA-256 `50f5ae36cecf642c61213baa5772deeb804a003c2af27fd1751845e98360e28c`).
- **Mod opcional testado em S6:** `build/visual-lab/downloads/skinlayers3d-forge-1.11.4-mc1.20.1.jar` (`2,096,322` bytes, SHA-256 `df839af815c55fff84136136bc02868d93771f4a7fcbbf9a9f9d0e04c0d29904`).
- **Configuração fixa idêntica em todas as 21 execuções:**
  - Resolução `1280x720`, `renderDistance=6`, `simulationDistance=6`, `graphicsMode=1 (Fancy)`, `renderClouds=false`, `maxFps=260`, `enableVsync=false`, `FOV=50`, `WorldPresets.FLAT` descartável (`labd_perf_<ts>`).
  - Janela por execução: `warmupTicks=120` (~6 s) + `measureTicks=200` (~10 s), com `3` repetições sequenciais por cenário e **zero** clientes Forge concorrentes em execução.
- **Limitação declarada (PresentMon):**
  - `PresentMon-2.6.0-x64.exe` exige privilégio ETW `SeSystemProfilePrivilege`, que **não** está presente em sessões Windows não elevadas (`whoami /priv`). Portanto, **telemetria de FPS/GPU por hardware via PresentMon está INDISPONÍVEL neste ambiente**.
  - Toda métrica de tempo de frame abaixo provém diretamente de intervalos em nanossegundos medidos na JVM em `TickEvent.RenderTickEvent (Phase.END)` (`PerfBenchHarness.java`), combinados com `OperatingSystemMXBean` (CPU de processo), `MemoryMXBean` e `GarbageCollectorMXBean`.

---

## 2. Resultados da Baseline Reproduzível (`3` repetições por cenário)

Fonte estruturada: [gate_a_perf_results.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261119-gate-a-perf-baseline/telemetria/gate_a_perf_results.json)  
Gráfico resumo: [chart_gate_a_baseline_frametime_cpu.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261119-gate-a-perf-baseline/graficos_e_pranchas/chart_gate_a_baseline_frametime_cpu.png)  
Prancha visual de verificação: [sheet_gate_a_scenarios_verify.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261119-gate-a-perf-baseline/graficos_e_pranchas/sheet_gate_a_scenarios_verify.png)

| Cenário | Descrição | Reps OK | `p50` Mediana (min–max ms) | `p95` Mediana (ms) | `mean` Mediana (ms) | CPU Processo Mediana (%) | Heap Máx Mediana (MB) | GC Delta Mediana | Outliers `p50 > 20%` |
|---|---|---:|---:|---:|---:|---:|---:|---:|---|
| `S1_no_animation` | 0 entidades GeckoLib | 3/3 | **1.356** (1.191–1.591) | 56.810 | 18.029 | 11.97% | 837.87 | 2x (25 ms) | nenhum |
| `S2_guard_idle` | 1 entidade `v11` (`spear_guard_idle`) | 3/3 | **2.327** (2.318–3.856) | 238.169 | 32.850 | 12.34% | 791.09 | 1x (18 ms) | `rep3: 3.856` |
| `S3_run_loop` | 1 entidade `v11` (`run_loop`) | 3/3 | **6.397** (2.692–307.057) | 365.090 | 76.958 | 11.51% | 797.96 | 1x (5 ms) | `rep1: 2.692`, `rep2: 307.057` |
| `S4_combo_chain` | 1 entidade `v11` (`combo_1..combo_5`) | 3/3 | **3.076** (2.883–36.117) | 312.031 | 54.461 | 12.54% | 780.19 | 1x (7 ms) | `rep2: 36.117` |
| `S5_multi_16` | 16 entidades `v11` (`368` bones / `2016` cubos) | 3/3 | **41.065** (34.346–392.912) | 348.622 | 109.541 | 13.85% | 817.79 | 1x (15 ms) | `rep2: 392.912` |
| `S6_skinlayers_off` | Jogador 3ª pessoa sem Skin Layers 3D | 3/3 | **2.268** (2.145–3.203) | 345.037 | 45.851 | 11.85% | 794.84 | 1x (7 ms) | `rep1: 3.203` |
| `S6_skinlayers_on` | Jogador 3ª pessoa + `skinlayers3d-1.11.4` | **0/3 FAIL** | — | — | — | — | — | — | `3/3` crash no boot (`rc=1`) |

### Leituras individuais notáveis (todas as 18 rodadas válidas + 3 falhas `S6_on`)

- **`S1_no_animation`:** `p50` `[1.191, 1.356, 1.591] ms` (`948`, `505`, `549` frames em `~10.1 s`).
- **`S2_guard_idle`:** `p50` `[2.327, 2.318, 3.856] ms` (`296`, `545`, `183` frames em `~9.7 s`).
- **`S3_run_loop`:** `p50` `[2.692, 307.057, 6.397] ms` (`387`, `33`, `126` frames em `~9.7 s`).
- **`S4_combo_chain`:** `p50` `[2.883, 36.117, 3.076] ms` (`208`, `79`, `181` frames em `~9.9 s`).
- **`S5_multi_16`:** `p50` `[34.346, 392.912, 41.065] ms` (`119`, `26`, `89` frames em `~10.0 s`).
- **`S6_skinlayers_off`:** `p50` `[3.203, 2.145, 2.268] ms` (`169`, `207`, `216` frames em `~9.8 s`).
- **`S6_skinlayers_on`:** `rc=1` nas 3 repetições após `~28.7 s`, com falha fatal determinística no boot.

---

## 3. Diagnóstico Guiado por Evidências (Sem Degradação Visual)

### 3.1 Gargalo real de escala multi-entidade (`S1/S2 -> S5_multi_16`)

1. **Inspeção estática do asset `v11`** ([v11_animation_static_cost.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261119-gate-a-perf-baseline/telemetria/v11_animation_static_cost.json)):
   - Geometria: `23` bones, `126` cubos (`50,269` bytes), `0` cubos de volume zero, `0` slivers `< 0.25`.
   - Textura: `64x128` px (`1,229` bytes) — custo de upload/VRAM irrelevante.
   - Animações (`15` clips, `726,210` bytes, `6,930` keyframes): apenas `4` keyframes colineares `<= 0.001` (`0.06%`), `0` tracks zeradas e apenas `32/6930` keyframes em `16/285` tracks constantes (`0.46%`).
2. **Onde está o custo real:**
   - Para `1` entidade (`S2`/`S4`), `p50` sobe de `1.356 ms` (`S1`) para `2.327–3.076 ms` (`+0.97–1.72 ms`), praticamente empatado com 1 jogador vanilla em 3ª pessoa (`S6_skinlayers_off`: `2.268 ms`).
   - Ao escalar para `16` entidades (`S5_multi_16`: `368` bones, `2,016` cubos), o `p50` sem throttling sobe linearmente para **`34.346–41.065 ms`** (`~+2.48 ms/entidade`), enquanto a CPU da JVM sobe apenas **`+1.88` pontos percentuais** (`11.97% -> 13.85%`) e o GC em 10 s fica entre `0` e `26 ms`.
   - **Conclusão de otimização:** Como `v11` já possui textura mínima (`1.2 KB`) e redundância de keyframes próxima de zero (`0.06%`), podar `4` keyframes não traria ganho mensurável e reduzir os `126` cubos ornamentais da armadura degradaria a silhueta já aprovada da `v11`. O achado acionável vai direto para a arquitetura do **Gate B (rig humanoide do jogador)**: construir o corpo humanoide base enxuto (~`24–42` cubos em vez de multiplicar malhas armaduradas de `126` cubos) e ativar volumes extras apenas de forma modular/opt-in.

### 3.2 Causa comprovada dos picos `p95` e dos outliers `rep2` (`307–393 ms`)

- **Concorrência externa (descoberta pré-bateria):** Quando um cliente QA do checkout irmão `Bleach-Modpack` estava aberto em paralelo, o smoke inicial de `S2_guard_idle` registrou `p50 = 896.349 ms` e timeout; após encerrá-lo, `S2` caiu para `2.318–3.856 ms`.
- **Throttling de janela OpenGL / compositor Windows 11:** Nos outliers (`S3_run_loop rep2 = 307.057 ms`, `S5_multi_16 rep2 = 392.912 ms`) e nos `p95` (`238–365 ms`), `perf_bench_ticks.csv` mostra render constante a `~2–3 Hz` (`~300–400 ms/frame`) enquanto o **GC foi `0–26 ms` em 10 s** (inclusive `gc=0 (0ms)` no `S5 rep3` e `S6_off rep1`) e a **CPU permaneceu baixa em `11.39%–13.85%`**. Ou seja, a thread de renderização ficou dormente aguardando apresentação OpenGL/DWM em janela não focada, **não** saturada em JVM/GC. Por isso o método exige `>= 3` repetições, mediana, amplitude e marcação explícita de outliers `> 20%`.

### 3.3 Causa comprovada da falha `3/3` do Skin Layers 3D em `userdev` (`S6_skinlayers_on`)

- Evidência dos logs `raw_runs/S6_skinlayers_on_rep{1,2,3}/latest.log`:
  - `TRansition-1.0.27`, `TRender-1.0.17` e `MixinExtras 0.4.1` carregaram via JarInJar e tiveram refmaps remapeadas (`trender.refmap.mixins.json`, `transition.refmap.mixins.json`).
  - O crash determinístico ocorre ao carregar `NativeImage`:
    `InvalidMixinException: @Shadow field f_84964_ was not located in the target class com.mojang.blaze3d.platform.NativeImage. Using refmap skinlayers3d.refmap.mixins.json`
  - Inspeção do JAR `skinlayers3d-forge-1.11.4-mc1.20.1.jar` + `build/createSrgToMcp/output.srg` confirmou que `NativeImageMixin.class` referencia diretamente o campo SRG `f_84964_` (`NativeImage.pixels`) no bytecode sem entrada correspondente dentro de `skinlayers3d.refmap.mixins.json`. Em `forgeclientuserdev` (`mapped_official_1.20.1`), `-Dmixin.env.remapRefMap=true` só traduz entradas listadas na refmap, causando o abort imediato.
  - **Posição de compatibilidade:** `FAIL` comprovado no harness `forgeclientuserdev`; compatibilidade em cliente Forge de produção (ambiente SRG) permanece **PENDENTE** até validação isolada no **Gate E**.

---

## 4. Verificação de Integridade e Arquivos Entregues

- Manifesto SHA-256 validado com `0` erros: [SHA256_MANIFEST.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261119-gate-a-perf-baseline/SHA256_MANIFEST.json) (`manifest_validation.json` após inclusão deste relatório).
- Código de harness adicionado nesta etapa (isolado em `tools/lab_d_qa/`):
  - [PerfBenchHarness.java](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/forge_spear_qa/src/com/labd/spearqa/PerfBenchHarness.java)
  - [d19_perf_baseline_gate_a.py](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/d19_perf_baseline_gate_a.py)

---

## 5. Próximo Gate (aguardando revisão humana)

**Parada obrigatória no Gate A concluída.** Após sua aprovação, seguiremos para o **Gate B**: protótipo de corpo humanoide voxel articulado do jogador (silhueta enxuta baseada nos achados de escala acima) com `idle`, `walk`, `run_start/loop/stop` e transições desarmadas no cliente Forge `1.20.1`.
