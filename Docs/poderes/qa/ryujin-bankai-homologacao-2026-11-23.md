# Ryūjin Bankai — fechamento técnico da caveira e fumaça v21 (23/11/2026)

## Escopo e estado

Execução do Passo 1 sobre `Feature-Poderes-bankais` a partir do commit consolidado `7fb8c95a`, atendendo à auditoria `ryujin-auditoria-falhas-2026-11-23.md`.

Arquivos alterados:
- `src/main/java/com/bleachmod/client/model/RyujinSmokeV21Material.java`
- `src/main/java/com/bleachmod/client/model/RyujinSmokeV21Renderer.java`
- `src/main/resources/assets/bleachmod/shaders/core/ryujin_skull_base_v21.vsh`
- `src/main/resources/assets/bleachmod/shaders/core/ryujin_skull_base_v21.fsh`
- `src/test/java/com/bleachmod/client/model/RyujinSmokeGrowthRegression.java`

## Correções implementadas

1. **P1 — Isolamento de shader experimental (`RyujinSmokeV21Material`)**
   - `ready()` agora exige somente os shaders produtivos (`ryujin_smoke_v21` e `ryujin_skull_base_v21`).
   - O experimento reprovado `ryujin_smoke_core` foi desacoplado em `try/catch` próprio e só é carregado se `bleachmod.ryujinOpaqueCoreExperiment=true` (mantido desligado por padrão).
   - Ausência ou falha de `ryujin_smoke_core` não derruba mais o renderer v21 produtivo.
2. **P0 — Cobertura traseira ligada à mandíbula e máscara orgânica de oclusão (`RyujinSmokeV21Renderer` + `ryujin_skull_base_v21`)**
   - Adicionados patches conformais traseiros acoplados a `lower_jaw_depth` (`rear_jaw_base`, `rear_jaw_inner`, `rear_jaw_wisp`) e ampliada a sobreposição vertical com `rear_lower`, fechando a nuca inferior numa nuvem contínua sem rosto duplicado.
   - Adicionado passe `SKULL_OCCLUDER` em `DEPTH_WRITE` (`colorMask=false`, `depthMask=true`) com borda erodida por turbulência multi-frequência animada no `ryujin_skull_base_v21.fsh` (`isOccluder > 0.5`).
   - Geometria do oclusor acoplada a `cranium_rear`, `lower_jaw_depth` e flancos laterais (`|X| >= 15.5`), preservando 100% da leitura frontal enquanto bloqueia vazamentos do Sol e da Corona pela nuca, mandíbula inferior e laterais na mordida (`196`, `199`, `206`), sem criar oval/disco preto sólido sobre o céu.
   - Reutilização de buffers temporários (`scratchSamples`, `SCRATCH_NORMAL`, `SCRATCH_VIEW`) para reduzir alocações por quadro.

## Evidências coletadas

| Prova | Cenário / Comando | Resultado | Caminho |
|---|---|---|---|
| Regressões Java + contratos P0/P1 | `./gradlew.bat test regressionTest --offline --console=plain` | **PASS** (`228/228`, `BUILD SUCCESSFUL`) | `src/test/java/com/bleachmod/client/model/RyujinSmokeGrowthRegression.java` |
| Matriz 5 pontos de vista (noite, Shimmer, v21) | `runClient` com `ryujinQaViewSequence="0:0,35:32,90:36,180:64,180:96"`, `ryujinQaRepeats=5` | **PASS** — ticks `193, 196, 199, 206` verificados em frente, ¾, lateral, traseira 64m e traseira 96m; zero fresta solar, zero oval preto, frente preservada | `run-benihime-qa/base/ryujin-bankai-qa/cycle118-1795462586798/` |
| Vídeo contínuo `0–320` + áudio real + music probe | `runClient` com `ryujinQaVideo=true`, `ALSOFT_DRIVERS=wave`, `ryujinQaMusicProbe=true`, `qaNoScreenshots=true` | **PASS** — `1280×720`, `20 fps`, `17.40 s`, `309` frames, `0` drops; WAV estéreo `44.1 kHz` com `20 s` ativos (pico `0.447`, sem clipping); música vanilla `started=true blocked=true released=true canResume=true sliderPreserved=true` | `run-benihime-qa/base/ryujin-bankai-qa/cycle118-1795462967940/02_night_front/scene-video.mp4` e `engine_pcm16.wav` |
| Benchmark pareado v21 × v20 (sem captura) | `runClient` com `qaNoScreenshots=true`, `ryujinQaVideo=false`, `ryujinQaRepeats=3`, `1280×720`, `vsync=false`, `maxFps=120`, `HIGH`, Shimmer | **v20 (4398 tris):** steady p50 `8.32–8.57 ms`, p95 `11.31–13.45 ms`<br>**v21 (5640 tris):** steady p50 `8.70–9.15 ms`, p95 `12.41–14.04 ms`, `post_end_clean=true` (+0.4 ms p50, >109 FPS) | `run-benihime-qa/base/ryujin-bankai-qa/cycle118-1795463270033/` (v21) e `cycle118-1795463397244/` (v20) |
| Recarga gráfica durante sol sustentado (tick 144) | `runClient` com `ryujinSmokeV21=true`, `ryujinQaReload=true` | **PASS** — reload concluído sem erro, `smoke_v21_enabled=true` mantido, `post_end_clean=true` | `run-benihime-qa/base/ryujin-bankai-qa/cycle118-1795463522556/` |

## Limitações abertas (declaradas explicitamente)

- **Multiplayer 2 clientes reais (P1 #4):** ainda não foi executado um ensaio com dois processos cliente conectados simultaneamente a um servidor dedicado (ativação em cliente 1 e gravação em cliente 2). A validação 360° acima usa câmera observadora local no mesmo processo.
- **Shaderpack Photon / Oculus:** a comparação base × Photon e iluminação da cena Ryūjin pertence ao **Passo 3** do plano acordado.
