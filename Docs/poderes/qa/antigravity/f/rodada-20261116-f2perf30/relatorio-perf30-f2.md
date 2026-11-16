# Relatório F2 — Rodada Isolada de Desempenho (`rodada-20261116-f2perf30 / f2_perf30`)

**ID da rodada:** `rodada-20261116-f2perf30`  
**Subdiretório:** `Docs/poderes/qa/antigravity/f/rodada-20261116-f2perf30/f2_perf30`  
**Data:** 2026-11-16  
**Worktree / Branch:** `antigravity_lab_qa_modpack`  
**Preservação:** Artefatos H1 (`f2_full`), `f2_remediation_h2` e `f2_retest_h2` preservados intactos; histórico anterior mantido sem sobrescrita.

> **Escopo:** Resultado válido **exclusivamente** para o perfil isolado **Minecraft 1.21.1 + NeoForge 21.1.265 + Photon 2.2.11 + LDLib2 2.2.46.a**. **Não** comprova compatibilidade com **Forge 1.20.1** e **não** autoriza promoção a produção.

---

## 1. Correção no Harness e Diff

- **Problema identificado na revisão Codex (`f2_retest_h2`)**: as janelas OFF duravam ~`30.0 s` enquanto as janelas ON duravam `41.23–41.31 s` (6 ciclos síncronos), e os checks automatizados validavam apenas a contagem (`3` OFF / `3` ON), não a duração real.
- **Alteração aplicada em [`f2_photon2_runtime_capture.py`](../../../../tools/visual_lab/f2_photon2_runtime_capture.py)**:
  - Extraído `_run_perf_windows(..., window_s=30.0)` com `deadline = time.monotonic() + 30.0` tanto para OFF quanto para ON; os disparos de FX são agendados dentro da janela (`while time.monotonic() < deadline - 4.5`) e a captura do HUD F3 ocorre **fora** de `[t_start, t_end]`.
  - Adicionado o critério `perf_windows_duration_match` (`28.0 <= duration_s <= 32.0` para todas as 6 janelas).
  - Adicionado `--perf-only` (`run_perf_only`) para reexecutar apenas a medição OFF/ON na mesma câmara/câmera/configuração sem repetir as capturas visuais.
- **Diff salvo:** [`harness_f2_perf30.diff`](harness_f2_perf30.diff) (`SHA-256`: `7A0D67D58AE1B225631802DEC28973B2BB9F75F5207AC61C98CA68212032FCD1`, `1 file changed, 216 insertions(+), 56 deletions(-)`).

---

## 2. Ambiente, Execução e Hashes dos Artefatos

- **Comando:** `python tools/visual_lab/f2_photon2_runtime_capture.py --perf-only --round-id rodada-20261116-f2perf30 --subdir f2_perf30`
- **Código de saída:** `0` (`client_stopped: code 0`)
- **Perfil/Configuração:** `build/visual-lab/profiles/photon2` (`build/m2`), `1280x720`, `T: 120 vsync`, `shadow_mode = "VOXEL"`, `soft_shadows = true`, `shadowed_lights = 8`, `volumetric = true`.
- **SHA-256 dos artefatos (`f2_perf30/`):**
  - `client_console.log`: `3953479408314816F4E638CD5D842D3B845FE37ECF7888E7C1CDE817A1806A93`
  - `events.json`: `DC5679F3F8922778188EC7797591E35471ACBCC6EC64CE55E3B45CB504D3AB8A`
  - `f2_summary.json`: `00EBCDA0A64260A71871A67B9F086C0DDE27F4867227F20CC133718CDB7B6F7A`
  - `mc_latest.log`: `A010FFC5E7A85DFDECE4248F7EE4D3C3B2ABEC08CE3FA5D995B87EBCD410AFB6`
  - `photon-client.toml`: `25ED8085735CCCF3E20E44EB98C5A4091CF1A3764C4B120B7B53A0F2A06418B7`
  - `process_metrics.csv`: `7602383927EDFD143C42C5E8413ABC9056DEBC4FB60054722BDF6A7649B2B12B`

---

## 3. Comparação OFF vs ON com Janelas Equivalentes (`30.0 s`)

| Janela | Modo | `t_start` | `t_end` | Duração (`s`) | Amostras | Ciclos FX | CPU Média (`%`) | WS Médio (`MB`) | Private Médio (`MB`) | F3 HUD (`fps` / server / GPU) |
|---|---|---|---|---|---|---|---|---|---|---|
| **OFF W1** | `off` | `1794836100.479` | `1794836130.480` | `30.0` | `30` | `0` | `1.70` | `1911.97` | `2110.31` | `30 fps` / `1.6 ms` |
| **OFF W2** | `off` | `1794836131.420` | `1794836161.421` | `30.0` | `30` | `0` | `1.56` | `1912.50` | `2112.11` | `29 fps` / `1.2 ms` / `GPU: 8%` |
| **OFF W3** | `off` | `1794836162.258` | `1794836192.262` | `30.0` | `30` | `0` | `1.64` | `1903.48` | `2103.54` | `31 fps` / `1.3 ms` / `GPU: 7%` |
| **ON W1** | `on` | `1794836197.732` | `1794836227.732` | `30.0` | `30` | `5` | `3.16` | `2001.15` | `2197.31` | `27 fps` / `1.3 ms` / `GPU: 48%` |
| **ON W2** | `on` | `1794836228.617` | `1794836258.617` | `30.0` | `30` | `5` | `2.23` | `1989.34` | `2184.86` | `29 fps` / `1.5 ms` / `GPU: 14%` |
| **ON W3** | `on` | `1794836259.490` | `1794836289.490` | `30.0` | `30` | `5` | `2.22` | `1987.25` | `2177.40` | `29 fps` / `0.9 ms` / `GPU: 44%` |

- **Agregado OFF (`90` amostras):** CPU média **`1.63%`**, Working Set médio **`1909.32 MB`** (pico `1937.54 MB`), Private médio **`2108.65 MB`** (pico `2128.58 MB`). `/debug`: `93.76 s / 1876 ticks` (**`20.01 TPS`**).
- **Agregado ON (`90` amostras):** CPU média **`2.54%`** (**`+0.91 p.p.`**), Working Set médio **`1992.58 MB`** (pico `2044.70 MB`, **`+83.26 MB`**), Private médio **`2186.52 MB`** (pico `2242.35 MB`, **`+77.87 MB`**). `/debug`: `95.52 s / 1911 ticks` (**`20.01 TPS`**).
- **Checks automatizados (`f2_summary.json`):** `all_checks_passed = true` (`6/6` checks aplicáveis aprovados, incluindo `perf_windows_duration_match: true`).

---

## 4. Conclusão (Fato, Limitação e Hipótese)

- **Fato:** Sob janelas idênticas de `30.0 s` (`3` OFF / `3` ON, `90` amostras cada) na mesma cena, câmera e configuração (`NeoForge 21.1.265 + Photon 2.2.11 + VOXEL soft_shadows`), a carga ativa de aura contínua + 5 ciclos de impacto/rastro por janela elevou a CPU média de `1.63%` para `2.54%` (`+0.91 p.p.`), o Working Set médio de `1909.32 MB` para `1992.58 MB` (`+83.26 MB`) e a utilização de GPU reportada no F3 de `7–8%` (OFF W2–W3) para `14–48%` (ON W1–W3), mantendo o servidor integrado em `20.01 TPS`.
- **Limitação:** O cliente operou com `T: 120 vsync` e teto observado ao redor de `29–31 fps` no display/driver Intel Iris Xe (`1280x720`), impedindo medir frametime bruto ou ganho/perda real de FPS destravado. Os valores históricos de `f2_retest_h2` (`41.23–41.31 s` ON) permanecem preservados apenas como referência histórica não equivalente em duração.
- **Hipótese:** O aumento de GPU no F3 (`14–48%` vs `7–8%`) e de memória (`+83.26 MB` WS) decorre do pipeline de luz dinâmica `VOXEL` + bloom/volumétrico do Photon 2 durante múltiplos emissores simultâneos; confirmar o impacto em frametime exigiria execução futura sem `vsync` ou com profiler de frame GPU dedicado.
