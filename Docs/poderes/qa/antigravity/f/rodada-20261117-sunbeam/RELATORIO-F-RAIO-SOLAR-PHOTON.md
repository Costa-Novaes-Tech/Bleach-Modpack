# Relatório Frente F — Ensaio de Viabilidade: Raio Solar Simulado com Photon `2.2.11` (`17/11/2026`)

## 1. Setup, Inspeção do JAR e Rastreabilidade

- **Branch / HEAD**: `antigravity_lab_qa_modpack` (`5b5dc54d`).
- **Perfil isolado**: `build/visual-lab/profiles/photon2` — `Minecraft 1.21.1`, `NeoForge 21.1.265`, `Photon 2.2.11`, `LDLib2 2.2.46.a`, mundo `F2-Photon2-Matrix-20261116`, `1280×720`, `shadow_mode = "VOXEL"`, `soft_shadows = true`, `volumetric = true`.
- **Hashes SHA-256 dos artefatos usados**:
  - `build/visual-lab/profiles/photon2/mods/photon-neoforge-1.21.1-2.2.11-all.jar`: `1C4B3ECAA2122196D8F84F88FABFB997A2AA7BEB0D474523CC59AD8F35138D81`
  - `build/visual-lab/profiles/photon2/mods/ldlib2-neoforge-1.21.1-2.2.46.a-all.jar`: `5B0330F38E4A68F6C585B387C6F2F31BA7E5AF0DC07A69CCDC98731379ACBEEB`
  - `photon:fx_f2v_sun_spot_shadow` (`1121 B`): `dca73d1b053cad65f8a30126da464f11c74536e401f4d292bc63bd552ade5bc4` (`roundtrip_ok=true`)
  - `photon:fx_f2v_sun_spot_volumetric` (`1124 B`): `eb9cb96cf9928358941c034e64f66848055809878926ace25610270fd8bc5fc1` (`roundtrip_ok=true`)
- **Manifestos e scripts**: `tools/visual_lab/generate_photon2_sunbeam.py`, `tools/models/lab/photon2_sunbeam/manifest_f2_sunbeam.json`, `tools/visual_lab/f2_photon2_sunbeam_capture.py`, `Docs/poderes/qa/antigravity/f/rodada-20261117-sunbeam/sunbeam_probe/manifest.json`.
- **Processos externos preservados**: cliente Forge `1.20.1` alheio (`PID 10828`, `Bleach-Modpack-teste-mods` / Ryujin QA) preservado sem interferência.

### Validação prévia no Photon `2.2.11` instalado (`javap`)
- `LightConfig$Type` / `DynamicLight$Type` possuem apenas **`Point`** e **`Spot`** — **não há** fonte direcional global infinita nem integração com o tempo do mundo (`dayTime` / `sunAngle`).
- `LightObject.submitLights` orienta o eixo local padrão do `Spot` para **`(0, -1, 0)`** (`Matrix4f.transformDirection`), exigindo rotação explícita por quaternion (`quat_xyzw = [0.037488, 0.0, -0.524826, 0.850383]` para mirar de `(74, -53, 0)` na direção `(-14, -7, -1)`).

---

## 2. Matriz de Capacidade (Photon `2.2.11` neste perfil)

| Capacidade | Classificação | Evidência observada |
| --- | --- | --- |
| Luz direcional global ligada ao sol vanilla | **Não suportado** | `LightConfig$Type` tem apenas `Point` e `Spot`; alcance finito (`range`). |
| Sincronização automática com o ciclo do dia | **Não suportado** | Sem leitura de `dayTime` / `celestialAngle`; tempo fixado manualmente em `/time set 23200`. |
| Feixe simulado com `Spot` + sombra + volumetria | **Aproximável (limitado)** | Em céu aberto no nascer do sol (`intensity=24.0`, `range=28.0`), a contribuição sobre sky-light vanilla foi mínima (`horizon_beam` `+0.002` luma; sem shaft volumétrico visível em `C`). |
| Iluminação/sombra em `minecraft:oak_leaves` (sem SSS) | **Aproximável (superfície)** / **SSS Não suportado** | `oak_leaves` variou `+0.023` luma (`29.741 -> 29.764`); não há transporte translúcido de luz (Subsurface Scattering) no material. |
| Água (refração, reflexo ou sombra de shaderpack) | **Não suportado neste perfil/teste** | `water_surface` variou apenas `+2.87`–`+3.30` luma (`44.395 -> 47.694` / `47.261`), sem refração, reflexo especular ou caustics. |
| Alteração do passe de sombras do shaderpack G2 | **Não verificado / Não suportado** | Teste executado sem G2; documentação e arquitetura indicam passe de luz pós-render separado do shaderpack. |
| Desempenho (FPS / frametime / GPU) | **Não verificado** | VSync ativo; sem profiler de frametime/GPU dedicado. |

---

## 3. Cena Controlada e Métricas por ROI (`sunbeam_probe`)

- **Cena**: horizonte em deepslate (`x=74..75`) com abertura central (`z=-1..1`), árvore `oak_log` + `oak_leaves[persistent=true]` em `(65, -56..-53, -2)`, piscina `minecraft:water` em `(58..68, -61, -2..4)`, câmera fixa `53.5 -57.5 1.5 -86 2`, `/time set 23200`, `/weather clear`.
- **Parâmetros do `Spot`**: `pos=(74, -53, 0)`, `dir=(-14, -7, -1)`, `intensity=24.0`, `range=28.0`, `innerAngle=14.0`, `outerAngle=28.0`, `castShadows=true`, `sourceRadius=0.25`, `volumetric_strength=0.95` (na condição C).

| Condição | `n` | `horizon_beam` | `shaded_wall` | `oak_leaves` | `water_surface` | `far_control_top` |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `A_sunrise_vanilla_off` | 3 | `43.832 ± 0.0012` | `93.242 ± 0.0000` | `29.741 ± 0.0000` | `44.395 ± 0.4359` | `83.840 ± 0.0000` |
| `B_sunrise_spot_shadow` | 3 | `43.835 ± 0.0012` | `93.242 ± 0.0000` | `29.764 ± 0.0000` | `47.694 ± 0.4021` | `83.840 ± 0.0000` |
| `C_sunrise_spot_volumetric` | 3 | `43.834 ± 0.0021` | `93.242 ± 0.0000` | `29.764 ± 0.0000` | `47.261 ± 0.5160` | `83.840 ± 0.0000` |
| `C_temporal_10s` (`10 s`) | 10 | `43.834 ± 0.0027` | `93.242 ± 0.0000` | `29.764 ± 0.0000` | `46.321 ± 0.3325` | `83.840 ± 0.0000` |
| `D_cleanup_off` | 3 | `43.834 ± 0.0012` | `93.242 ± 0.0000` | `29.741 ± 0.0000` | `45.510 ± 0.1820` | `83.840 ± 0.0000` |

- **Nota**: luminância de pixels não equivale a lux; a variação residual em `water_surface` (`stdev=0.18–0.52`) reflete também a animação da água vanilla e o fade da caixa de chat no canto inferior esquerdo.
- **Capturas pareadas**: `Docs/poderes/qa/antigravity/f/rodada-20261117-sunbeam/sunbeam_probe/framebuffer/` (`00_000_A_..._r0.png`, `03_003_B_..._r0.png`, `06_006_C_..._r0.png`, `19_019_D_..._r0.png`).

---

## 4. Lista de Tentativas, Códigos de Saída e Limpezas de Processo

1. **`task-1830` (`f2_photon2_vanilla_shadow_env_capture.py --part vanilla`, rodada anterior)**: capturou `72` PNGs, mas encerrou com **`code 1`** por `AttributeError: module 'f2_photon2_runtime_capture' has no attribute 'quit_cleanly'`; o processo Java do cliente (`PID 14812`) permaneceu ativo e foi encerrado manualmente via `Stop-Process -Id 14812 -Force`.
2. **`task-1847` (finalização `vanilla_sources`, rodada anterior)**: **`code 0`**, gerou `manifest.json` (`72` shots, `24` grupos, `fx_err=0`).
3. **`task-1851` (`shadow-off`, `shadow-screen`, `shadow-voxel`, `env`, rodada anterior)**: **`code 0`**, `client_stopped: code 0` nas 4 sessões, `fx_err=0`.
4. **`task-1901` (`f2_photon2_sunbeam_capture.py`, esta rodada)**: **`code 0`**, `22` capturas (`00`..`21`), `fx_load_errors_count=0`, `client_stopped: code 0`.

---

## 5. Handoff Curto à Frente G e Limites

- **Requisitos para a Frente G**: sol direcional real sincronizado ao `celestialAngle`, shadowmap direcional global, volumetric scattering / god-rays ligados ao sol, Subsurface Scattering real em folhas (`oak_leaves`) e refração/reflexo especular em água pertencem ao shaderpack **G2** (Frente G), não ao `LightObject` do Photon `2.2.11`.
- **Limites e próxima hipótese**: resultado restrito a `NeoForge 1.21.1 + Photon 2.2.11`; não comprova `Forge 1.20.1`, não mede desempenho e não autoriza produção. Se houver interesse em aproximação puramente artística local em cena escura (ex.: interior de caverna/templo), a próxima hipótese testável seria combinar `Spot` de alta intensidade + `FogVolumeObject` explícito dentro de recinto fechado (sem luz solar ambiente competindo).
