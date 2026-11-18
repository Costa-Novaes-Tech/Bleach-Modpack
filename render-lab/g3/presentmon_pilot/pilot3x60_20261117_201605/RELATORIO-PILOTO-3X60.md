# Piloto PresentMon 2.6.0 (3 × 60 s) — `pilot3x60_20261117_201605`

- **Conclusão Geral:** **`SUCCESS`** *(piloto de instrumentação no cenário `A_vila_dia` / `04_g2_light`; não aprova G3 nem autoriza G4)*
- **PID Alvo:** `25540` | **Orquestrador elevado?** `False` | **Minecraft sem elevação?** `True` | **Encerrado pelo launcher?** `True` (`mc_exit_code=None`)

## Resultados por Repetição

| Rep | Status | Exit | Linhas | Duração (s) | `MsBetweenPresents` válidos | `p50 / p95 / p99` Presents (ms) | FPS equiv. (`1000/mean`) | `MsGPUTime` válidos | `p50 / p95 / p99` GPU (ms) | `MsBetweenDisplayChange` válidos |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `SUCCESS` | `0` | `13952` | `59.946` | `13952` (100.0%) | `4.0361 / 7.4556 / 10.3868` | `232.73` | `13952` (100.0%) | `3.7615 / 7.1975 / 9.8651` | `6931` (49.68%) |
| 2 | `SUCCESS` | `0` | `12496` | `59.986` | `12496` (100.0%) | `4.5644 / 8.0477 / 10.7396` | `208.3` | `12496` (100.0%) | `4.1976 / 7.7636 / 10.1889` | `6871` (54.99%) |
| 3 | `SUCCESS` | `0` | `11259` | `59.978` | `11259` (100.0%) | `5.0219 / 9.2435 / 12.9117` | `187.71` | `11259` (100.0%) | `4.6197 / 9.1548 / 12.595` | `6467` (57.44%) |

> **Nota metodológica:** `MsBetweenPresents` mede o intervalo entre chamadas `Present` no caminho OpenGL (`PresentMode=Composed: Copy with GPU GDI`, `PresentRuntime=Other`); `MsGPUTime` mede o tempo de GPU reportado pelo PresentMon para o trabalho do frame (não é o frametime total); `MsBetweenDisplayChange` possui amostras `NA` no modo composto e não é tratado como cobertura completa.

## Hashes SHA-256 dos CSVs

- Rep 1: `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_pilot\pilot3x60_20261117_201605\raw\pilot_04_g2_light__A_vila_dia__rep1.csv` -> `3e8f06dc52ef1b20abca2d62a8fa7f8e0e248661bbe9423c091a764c6ef39b4e`
- Rep 2: `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_pilot\pilot3x60_20261117_201605\raw\pilot_04_g2_light__A_vila_dia__rep2.csv` -> `c1368e19477c286c997fabe41bf4c9b16666c709022fa67417f4b3eaee19db67`
- Rep 3: `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g3\presentmon_pilot\pilot3x60_20261117_201605\raw\pilot_04_g2_light__A_vila_dia__rep3.csv` -> `f52257b6ba17209cd30085c9316426c6f92b64d6ebbf76b6b0a7dfedea0538ba`
