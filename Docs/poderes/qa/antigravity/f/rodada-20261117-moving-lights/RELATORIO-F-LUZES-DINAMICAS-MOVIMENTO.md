# Relatório Frente F — Luzes Dinâmicas Locais em Movimento (`Photon 2.2.11` / `NeoForge 1.21.1`, `17/11/2026`)

## 1. Escopo, Isolamento e Handoff Solar Corrigido

- **Branch / HEAD**: `antigravity_lab_qa_modpack` (`5b5dc54d`).
- **Perfil isolado**: `build/visual-lab/profiles/photon2` (`Minecraft 1.21.1`, `NeoForge 21.1.265`, `Photon 2.2.11`, `LDLib2 2.2.46.a`, mundo `F2-Photon2-Matrix-20261116`, `1280×720`, `shadow_mode = "VOXEL"`).
- **Segregação e encerramentos**: Trilha A (`Shimmer`/`Oculus` `Forge 1.20.1`), `G2` canônica, produção e o processo externo `PID 10828` preservados intactos. O ensaio anterior de `Spot` no nascer do sol fica classificado como **aproximação fraca e encerrada**, com handoff solar/água/SSS em folhas direcionado a **G4/G5** (conforme o plano canônico, não ao G2).
- **Inspeção no JAR instalado**: `ParticleConfig` possui `lightEmission` (`LightEmissionSetting`), enquanto `TrailConfig` possui apenas `lights` (`LightOverLifetimeSetting`), sem emissor de luz próprio — justificando o Protótipo D (rastro visual + `LightObject` separado).

### FXs gerados (`tools/visual_lab/generate_photon2_moving_lights.py`, `exit 0`, `roundtrip_ok=true`)
Manifesto: `tools/models/lab/photon2_moving_lights/manifest_f2_moving_lights.json`:
- `fx_f2dyn_proj_emissive_only` (`952 B`, SHA-256 `7e623732e94529906c042a143f710ede4e434eaecf01c8dd196884157f3697cd`)
- `fx_f2dyn_proj_light_only` (`1111 B`, SHA-256 `e7fdb5c5c286fcdbbfe397208e9a3bf90b17c1b6d2465781450a4aba495f636e`)
- `fx_f2dyn_proj_attached_shadow` (`1141 B`, SHA-256 `beb287fe27ffb71b0933084470dccf72b4c18d2a2abcee3e0fdd189289383a55`)
- `fx_f2dyn_proj_attached_noshadow` (`1139 B`, SHA-256 `bee96b879fff5f9caed6c9cc4d43a0779c8bf0a6254f681426745a0e100bcc27`)
- `fx_f2dyn_emitter_light_emission_on` (`1093 B`, SHA-256 `5ca722756061d0d5aadb985e76474a820eab073d2555c1486a6944283b795dac`)
- `fx_f2dyn_emitter_light_emission_off` (`992 B`, SHA-256 `7aa966a6202af70583f817ccddcb1a9097111a3340971b683749369e4aca380f`)
- `fx_f2dyn_lit_receiver_on` (`938 B`, SHA-256 `15a0e6bbc1cb842428b60c2f33eac7163b6df62853833ef2ef4308f2d4aa6cd3`)
- `fx_f2dyn_lit_receiver_off` (`937 B`, SHA-256 `9e431aee7d4975e9b0211af3b97b0639c48ef511acc802ed9991205c91123ff5`)
- `fx_f2dyn_trail_visual` (`940 B`, SHA-256 `46192956cfcc167122be19f6a35d6276e815f6dcb1d61a29208a9c495d8a86c2`)

---

## 2. Matriz Causal (`causal_matrix/`, `27` capturas, `fx_err=0`, `n=3`)

| Condição | `particle_core` (`clip`) | `prev_pos_left` | `curr_pos_right` | `shadow_behind_pillar` | `exposed_wall_right` | `far_control_top` |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `00_baseline_off` | `7.10` (`0.0049`) | `5.46` | `7.60` | `4.54` | `1.76` | `0.84` |
| `01_emissive_only` | `21.78` (`0.0049`) | `5.50` | `8.32` | `4.55` | `1.77` | `0.72` |
| `02_light_only` | `27.47` (`0.0003`) | `8.83` | `21.42` | `11.21` | `3.29` | `1.35` |
| `03_lit_recv_off_under_light` | `36.85` (`0.0003`) | `11.82` | `16.35` | `14.29` | `2.62` | `1.65` |
| `04_lit_recv_on_under_light` | `36.95` (`0.0003`) | `11.81` | `16.34` | `14.29` | `2.61` | `1.64` |
| `05_light_emission_off` | `17.97` (`0.0049`) | `5.47` | `8.26` | `4.55` | `1.72` | `0.63` |
| `06_light_emission_on` | `17.95` (`0.0049`) | `5.47` | `8.26` | `4.55` | `1.72` | `0.63` |
| `07_static_attached_shadow_voxel` | `16.43` (`0.0049`) | `19.00` | `12.97` | `28.74` | `2.18` | `2.07` |
| `08_cleanup_post_causal` | `7.09` (`0.0049`) | `5.47` | `8.26` | `4.55` | `1.72` | `0.63` |

- **Conclusões causais**:
  - **Emite luz de superfície**: exclusivamente `LightObject` (`02_light_only`: parede `1.76 -> 3.29`, `curr_pos_right` `7.60 -> 21.42`).
  - **Apenas aparência local**: partícula emissiva sem `LightObject` (`01_emissive_only`) eleva apenas `particle_core` (`7.10 -> 21.78`), com parede inalterada (`1.77` vs `1.76`).
  - **`litParticles` (`03` vs `04`)**: não emite luz de superfície (`wall` `2.62` vs `2.61`) e, com `hdr_intensity=0.80`, diferença em `particle_core` foi mínima (`36.85` vs `36.95`).
  - **`LightEmissionSetting` via NBT (`05` vs `06`)**: carregou com `0` erros, mas não produziu emissão de luz mensurável nas superfícies (`wall=1.72` igual ao baseline) nesta serialização NBT de laboratório.

---

## 3. Movimento, Seguimento e Sombras (`motion_matrix/`, `50` capturas, `fx_err=0`, sequência `10 s` / `n=11`)

- **Descoberta operacional**: `armor_stand` com `Marker:1b` ignora `Motion` no tick do servidor; a bateria final utilizou `/tp` determinístico escalonado (`0.65 b/s` lento em `z=-3.5 -> +3.0` e ping-pong rápido `3.5 b/step`) vinculado via `/photon fx ... entity @e[tag=f2_dyn_proj,limit=1]`.

| Condição (`n=11` / `10 s`) | `particle_core` (`clip`) | `prev_pos_left` | `curr_pos_right` | `shadow_behind_pillar` | `exposed_wall_right` |
| --- | ---: | ---: | ---: | ---: | ---: |
| `00_baseline_off` (`n=3`) | `7.10` (`0.0049`) | `5.41` | `7.48` | `4.54` | `1.65` |
| `01_slow_voxel_10s` (`0.65 b/s`, `VOXEL`) | `28.05` (`0.0032`) | `16.10` | `20.82` | `18.73` | `3.27` |
| `02_fast_voxel_10s` (`3.5 b/step`, `VOXEL`) | `41.41` (`0.0032`) | `16.70` | `24.72` | `15.16` | `5.62` |
| `03_slow_noshadow_10s` (`0.65 b/s`, `OFF`) | `31.08` (`0.0026`) | `16.82` | `20.75` | `21.09` | `3.26` |
| `04_trail_plus_light_10s` (`0.65 b/s`, Protótipo D) | `18.95` (`0.0096`) | `12.84` | `16.98` | `13.16` | `2.68` |
| `05_cleanup_post_motion` (`n=3`) | `7.09` (`0.0049`) | `5.47` | `8.26` | `4.55` | `1.72` |

- **Achados visuais e temporais**:
  - **Seguimento e atraso**: nos quadros `t0` (`03_003`), `t5` (`08_008`) e `t10` (`13_013`), o orbe, o `LightObject` e a sombra `VOXEL` acompanham exatamente a entidade em movimento sem desprendimento, sem ghosting e sem sombra residual atrás.
  - **Sombras `VOXEL` vs `OFF` em movimento**: em `t5` (`08_008` vs `30_030`), `VOXEL` projeta sombra nítida atrás do pilar (`shadow_behind_pillar=18.73` vs `21.09` sem sombra).
  - **Protótipo D (`04_trail_plus_light_10s`)**: rastro em fita acompanha o projétil enquanto a fonte `LightObject` separada ilumina o piso e projeta sombra (`41_041`, `46_046`).

---

## 4. Desempenho (`perf30_moving/`, `3×30 s` por condição)

- **Instrumentação**: `PresentMon` não está instalado neste host (`Get-Command` / busca local vazios) e não foi instalado por restrição de escopo. Portanto, **`MsBetweenPresents`, `MsGPUTime` e `ticktime` permanecem `NÃO MEDIDO`**.
- **Métricas de processo medidas (`process_metrics.csv`, `3 × 30.000–30.001 s`, `89–90` amostras/condição, `fx_err=0`)**:

| Condição | Janelas | CPU Média | Working Set Médio (Pico) | Private Médio (Pico) | `MsBetweenPresents` / `MsGPUTime` / `ticktime` |
| --- | ---: | ---: | ---: | ---: | --- |
| `00_baseline_off` | 3×30s | `1.62%` | `1946.30 MB` (`1961.94 MB`) | `2129.82 MB` (`2145.70 MB`) | **NÃO MEDIDO** |
| `01_1_moving_noshadow` | 3×30s | `2.82%` | `2009.80 MB` (`2070.50 MB`) | `2192.91 MB` (`2258.12 MB`) | **NÃO MEDIDO** |
| `02_1_moving_voxel_shadow` | 3×30s | `1.59%` | `2008.65 MB` (`2025.68 MB`) | `2188.77 MB` (`2207.69 MB`) | **NÃO MEDIDO** |
| `03_4_moving_voxel_shadow` | 3×30s | `2.05%` | `1989.19 MB` (`2001.39 MB`) | `2165.62 MB` (`2179.49 MB`) | **NÃO MEDIDO** |
| `04_8_moving_voxel_shadow` | 3×30s | `1.61%` | `1963.00 MB` (`1976.75 MB`) | `2132.97 MB` (`2148.93 MB`) | **NÃO MEDIDO** |

---

## 5. Tentativas, Falhas e Encerramento

- `task-1939` (`causal` + inicial `motion`): **`code 0`**, revelou que `Marker:1b` ignora `Motion`.
- `task-1956` (`motion` determinístico + `perf30`): todas as capturas e janelas `3×30 s` finalizaram com `client_stopped: code 0` e `fx_err=0`, mas o script pós-processamento saiu com **`code 1`** por `KeyError: 'cpu_pct'` ao ler `process_metrics.csv` — corrigido em `f2_photon2_moving_lights_capture.py` (`cpu_pct_total_cores`) e `perf_summary.json` gerado com sucesso.
- **Handoff à Frente G**: direcionado a **G4/G5** para sol direcional, god-rays globais, SSS em folhas e refração/reflexo em água; `G2` e produção não foram alterados e nada foi promovido a produção.
