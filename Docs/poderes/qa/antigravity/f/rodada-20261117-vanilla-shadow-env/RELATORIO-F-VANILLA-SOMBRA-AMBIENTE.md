# Relatório Frente F — Fontes Vanilla, Matriz de Sombra (`OFF`/`SCREEN`/`VOXEL`) e Condições Ambientais (`17/11/2026`)

## 1. Setup, Escopo e Rastreabilidade

- **Branch / HEAD**: `antigravity_lab_qa_modpack` (`5b5dc54d`).
- **Perfil isolado (Trilha B)**: `build/visual-lab/profiles/photon2` — `Minecraft 1.21.1`, `NeoForge 21.1.265`, `Photon 2.2.11` (`photon-neoforge-1.21.1-2.2.11-all.jar`), `LDLib2 2.2.46.a` (`ldlib2-neoforge-1.21.1-2.2.46.a-all.jar`), `Kilagraph 21.1.0.16`, mundo `F2-Photon2-Matrix-20261116`, `1280×720`.
- **Segregação**: Trilha A (`Shimmer 0.3.0` / `Oculus` em `Forge 1.20.1`) mantida separada; `G2` canônica, arquivos de produção e FXs históricos preservados intactos.
- **Hipóteses testadas**:
  1. Fontes vanilla iluminam por lightmap escalar sem cor real de emissão ou sombra dinâmica direcional, enquanto `LightObject` Photon entrega cor direcional e sombra, e partículas vanilla (`flame`, `soul_fire_flame`) não iluminam superfícies.
  2. Os modos `OFF`, `SCREEN` e `VOXEL` produzem respostas distintas de oclusão atrás de um pilar sólido conforme o ângulo da fonte e permanecem temporalmente estáveis por `10 s`.
  3. O `LightObject` Photon soma-se aditivamente ao ambiente vanilla (`daylight`, `dusk`, `night`, `rain`) sem atenuação automática pela luz solar.

### Artefatos e Hashes SHA-256 dos FXs (`fx_f2v_*`)

- **Gerador**: `tools/visual_lab/generate_photon2_vanilla_shadow_env.py` (`exit 0`, `roundtrip_ok=true` em todos os 8 FXs).
- **Manifesto FX**: `tools/models/lab/photon2_vanilla_shadow_env/manifest_f2_vanilla_shadow_env.json`:
  - `photon:fx_f2v_light_torch`: `1093 B`, SHA-256 `e60fa1bd18192a2e7db8be246299d04c3d23e7243e38f2cab57a3ea97803ee46`
  - `photon:fx_f2v_light_soul`: `1103 B`, SHA-256 `ad62c67ae48100ed6f0d37405535a4d09f8a72ecbdceffd1387bac65b97e931f`
  - `photon:fx_f2v_light_redstone`: `1104 B`, SHA-256 `f6b9765232757ad4f13823e51dadab5784ab65d5d99f4a5f7e41c8931d0cfe17`
  - `photon:fx_f2v_light_glowstone`: `1099 B`, SHA-256 `639a4da310a14c21c789cc739c5b24962e8c1b665ac55118e929d23144139e9a`
  - `photon:fx_f2v_light_sealantern`: `1105 B`, SHA-256 `290543d63b1d002bfc20d4cf38fa6f91070fe588b5b3378e4475ae9296764684`
  - `photon:fx_f2v_light_lava`: `1100 B`, SHA-256 `d9da6b6cc9234d702dd38e6c075e02fcbd2f9ff0b098250f27a7f30d6d5c956e`
  - `photon:fx_f2v_shadow_probe`: `1110 B`, SHA-256 `dab980477d780a70830c28a3a1bedd45f166c7a90feece7678b81bf7225a99b7`
  - `photon:fx_f2v_env_probe`: `1110 B`, SHA-256 `b9a3b769931cad3d68eb4cbce055c462911bd34e5877cf1ad4a8eb08792f6b33`
- **Harness**: `tools/visual_lab/f2_photon2_vanilla_shadow_env_capture.py` (`client_stopped: code 0` e `fx_load_errors_count=0` nas 5 sessões).

---

## 2. Fontes Vanilla vs `LightObject` Photon + Partículas Isoladas (`vanilla_sources`)

- **Diretório**: `Docs/poderes/qa/antigravity/f/rodada-20261117-vanilla-shadow-env/vanilla_sources/` (`72` capturas, `24` condições, `n=3`, `VOXEL`, câmera `-3.5 -59.0 -0.5 -88 10`).

| Condição (`n=3`) | `source_center` luma | `exposed_wall_right` luma | `floor_front` luma | `far_control_top` luma |
| --- | ---: | ---: | ---: | ---: |
| `00_baseline_off` | `6.30 ± 0.009` | `3.88 ± 0.014` | `14.79 ± 2.660` | `0.64 ± 0.000` |
| `01_torch_vanilla` / `photon` | `34.81` / `19.37` | `15.54` / `6.08` | `69.45` / `42.37` | `1.48` / `1.02` |
| `02_soul_torch_vanilla` / `photon` | `19.45` / `14.67` | `8.23` / `4.93` | `49.74` / `35.55` | `0.73` / `0.76` |
| `03_lantern_vanilla` / `photon` | `39.47` / `19.36` | `18.14` / `6.07` | `90.67` / `42.88` | `1.81` / `1.03` |
| `04_soul_lantern_vanilla` / `photon` | `19.49` / `14.66` | `8.20` / `4.92` | `49.07` / `35.92` | `0.73` / `0.76` |
| `05_redstone_torch_vanilla` / `photon` | `11.24` / `8.14` | `5.33` / `4.05` | `31.16` / `22.80` | `0.64` / `0.64` |
| `06_glowstone_vanilla` / `photon` | `48.78` / `25.70` | `17.98` / `7.75` | `89.93` / `52.11` | `1.80` / `1.46` |
| `07_sea_lantern_vanilla` / `photon` | `56.06` / `28.25` | `18.08` / `8.31` | `90.05` / `56.02` | `1.82` / `1.63` |
| `08_shroomlight_vanilla` / `photon` | `53.17` / `25.70` | `18.31` / `7.75` | `91.53` / `51.67` | `1.84` / `1.46` |
| `09_campfire_vanilla` / `photon` | `53.86` / `18.72` | `18.00` / `6.30` | `90.35` / `39.44` | `1.82` / `1.13` |
| `10_lava_vanilla` (embutida) / `photon` | `7.97` / `24.07` | `3.89` / `5.89` | `15.48` / `42.59` | `0.65` / `0.99` |
| `11_particle_flame` (isolada) | `7.90 ± 0.168` | `3.89 ± 0.007` | `14.87 ± 2.091` | `0.64 ± 0.000` |
| `12_particle_soul_flame` (isolada) | `7.73 ± 0.335` | `3.88 ± 0.011` | `14.08 ± 0.188` | `0.64 ± 0.000` |
| `99_final_cleanup_off` | `6.31 ± 0.015` | `3.89 ± 0.015` | `14.32 ± 0.608` | `0.64 ± 0.000` |

- **Achados**:
  - Fontes vanilla (`torch`, `lantern`, `glowstone`, `sea_lantern`, `shroomlight`, `campfire`) elevam mais a luminância global via block-light (`exposed_wall_right` `15.54–18.31`), porém sem cor ciano/vermelha real (`soul_torch` / `soul_lantern` ficam neutros-quentes) e sem sombra projetada do pilar (`03_003_01_torch_vanilla_r0.png`).
  - `LightObject` Photon (`06_006_01_torch_photon_r0.png`) projeta sombra direcional nítida atrás do pedestal e do pilar de obsidiana e aplica cromaticidade própria.
  - `10_lava_vanilla` embutida na bacia nivelada do piso (`y=-61`) teve sua luz de bloco parcialmente ocluída pelo piso adjacente (`wall=3.89`), enquanto `fx_f2v_light_lava` acima do piso atingiu `wall=5.89`.
  - **Partículas vanilla isoladas (`11_particle_flame`, `12_particle_soul_flame`)**: brilham em `source_center` (`7.90` / `7.73` vs `6.30` baseline, `63_063_11_particle_flame_r0.png`), mas produzem **zero** iluminação de superfície (`exposed_wall_right` `3.89` / `3.88` vs `3.88` baseline).

---

## 3. Matriz de Sombra (`OFF` / `SCREEN` / `VOXEL`) — 3 Ângulos + Série Temporal `10 s`

- **Objeto de teste**: pilar de obsidiana `1×3` em `(4, -60..-58, -2)`.
- **Fonte fixa**: `photon:fx_f2v_shadow_probe` (`intensity=12.0`, `range=11.0`, `cast_shadows=true`, `source_radius=0.14`) a distância fixa `d = 2.0` blocos:
  - `01_angle_000_front`: `(2, -59, -2)` (`dx=-2, dz=0`)
  - `02_angle_090_right`: `(4, -59, 0)` (`dx=0, dz=+2`)
  - `03_angle_270_left`: `(4, -59, -4)` (`dx=0, dz=-2`)
- **Diretórios**: `shadow_off/`, `shadow_screen/`, `shadow_voxel/` (`25` capturas cada, `fx_err=0`).

| Modo | `00_baseline_off` (`shadow_behind_pillar`) | `01_angle_000_front` (`shadow_behind_pillar` / `lit_wall_adjacent`) | `02_angle_090_right` (`shadow_behind_pillar` / `lit_wall_adjacent`) | `03_angle_270_left` (`shadow_behind_pillar` / `lit_wall_adjacent`) | `04_temporal_angle_000_10s` (`n=10`) | `05_cleanup_off` |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `OFF` | `4.52 ± 0.194` | `26.00 ± 0.000` / `6.95` | `21.80` / `12.75` | `28.14` / `5.45` | `26.00 ± 0.000` | `4.63` |
| `SCREEN` | `4.53 ± 0.193` | `16.80 ± 0.000` / `6.96` | `21.25` / `12.73` | `28.04` / `4.94` | `16.80 ± 0.000` | `4.63` |
| `VOXEL` | `4.53 ± 0.191` | `16.42 ± 0.000` / `6.96` | `21.60` / `12.72` | `28.04` / `4.95` | `16.42 ± 0.000` | `4.63` |

- **Achados**:
  - Em `01_angle_000_front`, `SCREEN` reduz `shadow_behind_pillar` em `-9.20` luma (`26.00 -> 16.80`) e `VOXEL` em `-9.58` luma (`26.00 -> 16.42`), enquanto `lit_wall_adjacent` permanece constante (`6.95–6.96`).
  - Em `03_angle_270_left`, o pilar oclui a parede direita em `SCREEN`/`VOXEL` (`4.94`/`4.95` vs `5.45` em `OFF`).
  - **Estabilidade temporal (`10 s`, `n=10`)**: `stdev = 0.000` nos três modos (`OFF`, `SCREEN`, `VOXEL`), sem flicker ou ghosting observados.

---

## 4. Condições Ambientais (`env_conditions`) e Handoff para a Frente G

- **Diretório**: `Docs/poderes/qa/antigravity/f/rodada-20261117-vanilla-shadow-env/env_conditions/` (`27` capturas, `fx_err=0`, `VOXEL`, pátio aberto `x=20..34, z=-6..6`, sonda `photon:fx_f2v_env_probe` em `26 -59 0`).

| Condição (`n=3`) | `sky_top` (OFF -> Photon) | `courtyard_wall` (OFF -> Photon, `clip`) | `courtyard_floor` (OFF -> Photon) |
| --- | ---: | ---: | ---: |
| `01_daylight` (`/time set 6000`) | `104.60 -> 120.09` | `117.54 (0.0516) -> 127.54 (0.1357)` | `94.36 -> 131.82` |
| `02_dusk` (`/time set 12500`) | `69.39 -> 84.00` | `75.66 (0.0000) -> 86.92 (0.0000)` | `62.59 -> 110.42` |
| `03_night` (`/time set 18000`) | `37.75 -> 53.93` | `32.18 (0.0000) -> 45.36 (0.0000)` | `36.15 -> 92.76` |
| `04_rain_day` (`/time set 6000, rain`) | `97.14 -> 103.96` | `95.35 (0.0000) -> 98.82 (0.0000)` | `86.76 -> 126.50` |
| `05_cleanup_night_off` | `37.69 ± 0.033` | `32.03 ± 0.043` | `35.53 ± 1.257` |

- **Requisitos de handoff para a Frente G**:
  - `LightObject` do Photon soma-se aditivamente à iluminação ambiental vanilla sem atenuação automática diurna, elevando o clipping de `courtyard_wall` de `5.16%` para `13.57%` sob `daylight`.
  - A Frente G deve prever headroom de exposição/tonemap no shaderpack G2 ao compor luz solar + luz dinâmica diurna, sem alterar `G2` nem `Forge 1.20.1` com base exclusiva neste perfil.

---

## 5. Separação Analítica e Limites

- **Efeito visual vs iluminação de superfície**: confirmado que partículas vanilla (`flame`, `soul_fire_flame`) são apenas visuais (`wall=3.89` / `3.88` vs `3.88` baseline), enquanto `LightObject` ilumina superfícies.
- **Sombra e comportamento temporal**: `SCREEN` e `VOXEL` ocluem atrás do pilar nos 3 ângulos com `stdev=0.000` em `10 s`.
- **Desempenho**: **não verificado** nesta rodada (VSync ativo, sem profiler GPU/frametime dedicado).
- **Limites finais**: resultado restrito ao laboratório isolado `NeoForge 1.21.1 + Photon 2.2.11`; não autoriza promoção a produção e não comprova compatibilidade com `Forge 1.20.1`.
