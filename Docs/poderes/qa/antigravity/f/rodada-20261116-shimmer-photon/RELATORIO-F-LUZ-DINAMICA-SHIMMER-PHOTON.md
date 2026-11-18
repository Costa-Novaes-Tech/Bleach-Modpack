# Relatório Técnico — Frente F: Shimmer 0.3.0 × Photon 2.2.11 e Luz Dinâmica (`rodada-20261116-shimmer-photon`)

**Data:** 2026-11-16  
**Worktree / Branch / HEAD:** `antigravity_lab_qa_modpack` / `antigravity_lab_qa_modpack` / `d099dc6f`  
**GPU / Driver:** `Intel(R) Iris(R) Xe Graphics` (`32.0.101.7088`), resolução fixa `1280x720`  
**Preservação:** Manifestos H1 (`6/6`), F2 (`16/16`), Props (`6/6`) e Glow Compare (`12/12`) verificados com `0` falhas; rodadas anteriores intactas; nenhuma dependência instalada; produção e `G2` canônico intocados.

---

## 1. Inventário de Perfis e Hashes SHA-256

- **Trilha A (`build/visual-lab/profiles/shimmer-g2`, Forge `1.20.1-47.4.10`, Java `17.0.20`):**
  - `Shimmer-forge-1.20.1-0.3.0.jar`: `cbf4e4379e6ce0dcfcedd21444fd146a9231d537a14790ec8736e4dc4c7faa9a`
  - `embeddium-0.3.31+mc1.20.1.jar`: `eed3d1325f2acc2fd4e69bb495e5ccb91d962126ac5330f0582ebc2a3daf47fb`
  - `oculus-mc1.20.1-1.8.0.jar`: `0945df0cba0f62b3901dd80c3268e5311b770ece78c78037a45db12ac0425fef`
  - Shaderpack experimental (cópia F): `BleachGraphicsLab-G2-F-Copy`
- **Trilha B (`build/visual-lab/profiles/photon2`, NeoForge `21.1.265`, Java `21.0.13+9`):**
  - `photon-neoforge-1.21.1-2.2.11-all.jar`: `1c4b3ecaa2122196d8f84f88fabfb997a2aa7beb0d474523cc59ad8f35138d81`
  - `ldlib2-neoforge-1.21.1-2.2.46.a-all.jar`: `5b0330f38e4a68f6c585b387c6f2f31ba7e5af0dc07a69ccdc98731379acbeeb`
  - `kilagraph-neoforge-1.21.1-21.1.0.16.jar`: `a57dede0f9c9eb015203a99cffe0c4185618e78a915eebe1525d355f2641da60`

---

## 2. Trilha A — Shimmer 0.3.0, Oculus 1.8.0 e Cópia Experimental G2 (Forge 1.20.1)

1. **Contrato verificado no bytecode (`Shimmer-forge-1.20.1-0.3.0.jar`):**
   - `StandardMacrosMixin` define a macro **`shimmer_installed`**; `ShaderPropertiesMixin` → `IrisHandle.analyzeShaderProperties` lê `shimmer.config.lights=<idx>` e `shimmer.config.env=<idx>` em `shaders.properties` para `ForgeOculusHandle`.
   - `FabricBlockView` foi localizado em `me/jellysquid/mods/sodium/client/world/WorldSlice.class` (`embeddium-0.3.31+mc1.20.1.jar`), ausente nos JARs do Shimmer e Oculus.
2. **Execuções isoladas (`trilha_a_shimmer_lab.py`):**
   - **`trilha_a_shimmer_solo` (`exit 0`, `26` capturas):** `00_00_dark_off.png` (`wall=4.844`) → `torch` (`14.856`, `[17.21, 14.23, 11.89]`), `soul_torch` (`7.499`, `[8.29, 7.19, 6.99]`), `lantern` (`29.971`), `soul_lantern` (`7.439`, `[8.22, 7.14, 6.94]`), `redstone_lamp_off` (`4.811`) → `on` (`8.552`), `glowstone` (`17.986`), `sea_lantern` (`5.232`), `campfire` (`17.665`). Partículas vanilla (`14_vanilla_particles_flame.png`): parede permanece escura (`4.816`). Série temporal 10 s (`15`–`24`): `min=7.369`, `max=7.457`, `stdev=0.023`. Cleanup (`25`): `4.813`.
   - **`trilha_a_shimmer_oculus_g2` (CRASH `code 4294967295`):** crash ao entrar no mundo (`crash-2026-11-16_13.57.03-client.txt`) com `NullPointerException: Cannot read field "f_108590_" because "this.f_109059_.f_91074_" is null at GameRenderer.m_109089_` (com `shimmer.mixins.json:GameRendererMixin` + `mixins.oculus.json:MixinGameRenderer`). Combinação interrompida e preservada.
   - **`trilha_a_g2_sem_shimmer` (`exit 0`, `26` capturas):** `Embeddium 0.3.31 + Oculus 1.8.0 + BleachGraphicsLab-G2-F-Copy` carregou normalmente (`29 fps`, `Client Light: 8`), mas todas as fontes quentes/frias (inclusive `soul_lantern` `11.81` `[13.36, 11.18, 10.98]`) renderizam pelo lightmap vanilla sem cor por fonte.

---

## 3. Trilha B — Photon 2.2.11 Matriz Causal (NeoForge 1.21.1)

- **Separação causal (`trilha_b_photon2_matrix`, `25` capturas, `fx_err=0`, `exit 0`):**
  - `00_00_dark_off.png`: `wall_right=3.873`, `behind_pillar=3.792`, `clip=0.0015`.
  - `01_01_sprite_only_amber.png` (sprite emissivo sem luz): `wall_right=3.895` (`+0.022`, não ilumina parede), `clip=0.0674`.
  - `02_02_light_only_invisible.png` (luz sem halo de sprite, `clip=0.0008`): `wall_right=5.538` (`+1.665` com sombra `VOXEL` atrás de obsidiana/cerca/folhas/vidro/água).
  - `03_03_lit_particle_dark.png` vs `04_04_lit_particle_under_light.png` (`TextureMaterial.litParticles.enable=1`): `wall_right` sobe `3.876 -> 18.546`.
  - `05_05_vanilla_flame_under_light.png`: `minecraft:flame` não é colorido/iluminado pelo passe Photon (`wall_right=5.518`, igual a `light_only`).
- **6 Cores combinadas (`06`–`11`):** `amber` (`[5.6, 5.32, 6.32]`), `gold` (`[5.6, 5.83, 7.03]`), `cyan` (`[3.79, 6.01, 8.57]`), `neutral` (`[5.51, 6.13, 8.54]`), `red` (`[5.61, 4.35, 6.09]`), `violet` (`[4.41, 4.52, 8.52]`).
- **Sombras independentes (`fx_f2m_light_only_amber`, mesma cena/câmera/ROI `behind_pillar_left`):**
  - `OFF` (`trilha_b_shadow_off`): `wall_right=5.833`, **`behind_pillar=8.692`** (vazamento total).
  - `SCREEN` (`trilha_b_shadow_screen`): `wall_right=5.501`, **`behind_pillar=5.470`** (reduz oclusão em tela).
  - `VOXEL` (`trilha_b_photon2_matrix`): `wall_right=5.538`, **`behind_pillar=5.256`** (oclusão mais profunda).
  - Controle distante `far_control_top` permaneceu constante (`1.529`–`1.534`).
- **Estabilidade temporal (10 s, `n=10`) e cleanup:** `min=5.615`, `max=5.652`, `stdev=0.0115`; pós-cleanup (`24_post_cleanup_off.png`): `wall_right=3.865`.

---

## 4. Quadro Comparativo Shimmer × Photon 2 (Sem Falso A/B Entre Loaders)

| Critério | Shimmer `0.3.0` (Forge `1.20.1`) | Photon `2.2.11` (NeoForge `21.1.265`) |
|---|---|---|
| **Iluminação colorida em superfície** | Sim (solo, blocos configurados) | Sim (`LightObject`, 6 cores testadas) |
| **Partículas vanilla iluminadas** | Não comprovado (`flame` não ilumina parede) | Não (`flame` sem resposta ao passe Photon) |
| **Partículas próprias iluminadas** | N/A | Sim (`TextureMaterial.litParticles.enable=1`) |
| **Sombras dinâmicas** | Não suportado (`shimmer.glsl` sem shadow pass) | Sim (`SCREEN` e `VOXEL` comprovados sem halo) |
| **Integração com Shaderpack G2** | **BLOQUEADO** (`GameRenderer.m_109089_` NPE com Oculus `1.8.0`) | N/A (stack NeoForge `1.21.1`, fora do alvo Forge `1.20.1`) |
| **Desempenho (frametime / GPU time)** | **Desempenho não verificado** (sem profiler de frametime) | **Desempenho não verificado** nesta rodada (VSync ativo; histórico `f2_perf30` tem apenas CPU/WS/TPS) |

---

## 5. Respostas Diretas e Próxima Ação

1. **O que Shimmer já comprova no Forge 1.20.1?** Iluminação colorida por bloco em runtime solo (`soul_torch`/`soul_lantern` frios vs `torch`/`lantern` quentes), com estabilidade temporal (`stdev=0.023`) e cleanup limpo, **sem** sombras dinâmicas e **bloqueado** ao combinar com `Embeddium 0.3.31 + Oculus 1.8.0` (`GameRenderer.m_109089_` NPE).
2. **O que Photon 2 comprova somente no NeoForge 1.21.1?** Separação causal completa entre sprite emissivo, `LightObject` sem halo, `litParticles`, 6 tonalidades e sombras `OFF` × `SCREEN` × `VOXEL` sobre obstáculos sólidos e translúcidos.
3. **Recomendação sobre integração conjunta F/G:** **Ainda não há base** para propor integração conjunta `Shimmer + G2` enquanto `Shimmer 0.3.0 + Oculus 1.8.0` falhar no `GameRenderer.m_109089_` no Forge `1.20.1`. Manter F e G separados.
4. **Próximo teste que dá mais informação sem repetir trabalho:** No lado Forge `1.20.1`, testar em cópia isolada `Shimmer 0.3.0 + Oculus 1.7.0` (JAR já presente em `build/visual-lab/downloads/oculus-mc1.20.1-1.7.0.jar`) para verificar se o NPE `GameRenderer.m_109089_` é específico do `Oculus 1.8.0`, e no lado NeoForge rodar ablação de variável única (`volumetric=false` em `f2_perf30`).

---

## 6. Continuidade — Isolamento de Versão Oculus (`1.7.0`) e Partícula `litParticles` Compacta (`16/11/2026`)

- **Trilha A (`trilha_a_shimmer_oculus170_g2`, Forge `1.20.1-47.4.10`):**
  - Testado `Shimmer 0.3.0 + Embeddium 0.3.31 + oculus-mc1.20.1-1.7.0.jar + BleachGraphicsLab-G2-F-Copy` (`sha256` `4b3df65f47e7fb2ce6db5426be339044b2acbe6680c58c4a3ca18df55bc233b8`).
  - **Resultado (`code 4294967295`):** reproduziu o mesmo `NullPointerException` em `GameRenderer.m_109089_` (`f_91074_` nulo) em [`crash-2026-11-16_19.54.35-client.txt`](trilha_a_shimmer_oculus170_g2/crash-reports/crash-2026-11-16_19.54.35-client.txt), descartando que a falha seja exclusiva do `Oculus 1.8.0`.
- **Trilha B (`trilha_b_lit_compact`, NeoForge `21.1.265 + Photon 2.2.11`):**
  - Criado o FX [`fx_f2m_lit_particle_compact`](../../../tools/models/lab/photon2_matrix/manifest_f2_matrix.json) (`startSize=0.10`, `emissionRate=3`, blending `ONE_MINUS_SRC_ALPHA`, `hdr.intensity=1.0`, `litParticles.enable=1`), eliminando a esfera branca superdimensionada anterior.
  - **Resultado (`exit 0`, `5` capturas, `fx_err=0`):**
    - `00_00_dark_off.png`: `src_luma=6.794`, `wall=3.866`, `clip=0.0015`.
    - `01_01_lit_compact_dark.png`: `src_luma=10.097`, `wall=3.886`, `clip=0.0110` (nuvem compacta sem encobrir obstáculos).
    - `02_02_lit_compact_under_amber_light.png`: `src_luma=32.011`, `wall=5.522`, `clip=0.0104`.
    - `03_03_lit_compact_under_cyan_light.png`: `src_luma=76.815`, `wall=5.627`, `clip=0.0905`.
    - `04_04_post_cleanup_off.png`: `src_luma=6.795`, `wall=3.869`, `clip=0.0015`.


---

## 7. Matriz Causal 2×2 (`litParticles` × `LightObject` ciano) e Calibração de Clipping (`17/11/2026`)

- **Contexto de execução**: branch `antigravity_lab_qa_modpack` (HEAD `4156e77f`), perfil isolado `build/visual-lab/profiles/photon2` (`Minecraft 1.21.1`, `NeoForge 21.1.265`, `Photon 2.2.11`, mundo `F2-Photon2-Matrix-20261116`, modo de sombra `VOXEL`, `1280×720`). O efeito histórico `fx_f2m_lit_particle_compact` foi preservado intacto.
- **Gerador e manifesto dos FX novos**: `tools/visual_lab/generate_photon2_lit_2x2.py` -> `exit 0`, manifesto `tools/models/lab/photon2_lit_2x2/manifest_f2_lit_2x2.json`:
  - `photon:fx_f2l_unlit_particle`: `940 B`, SHA-256 `004c38186f2cd37318b4d49dc87c7e6429d953df3458de8c6cb4db71815fbb4b`, `roundtrip_ok=true`.
  - `photon:fx_f2l_cyan_light_only`: `1125 B`, SHA-256 `172ca93e36b148b47922f4c5f980d69a7e981452e0aa9c21d10a2a11e701c8ff`, `roundtrip_ok=true` (âncora sem partícula visível + `LightObject` ciano `intensity=12.0`).
  - `photon:fx_f2l_cyan_light_int06`: `1119 B`, SHA-256 `933dd78f5230226bb9c8dfc11a2c4485094b1d19ceea57a81cd9257bdab4259d`, `roundtrip_ok=true` (`LightObject` ciano `intensity=6.0`).
  - `photon:fx_f2l_cyan_combined_lowclip`: `1145 B`, SHA-256 `19054f19c80538e94f511937c8de39e1660ebe84915358190629fe0ce3266ec8`, `roundtrip_ok=true` (emissor ciano calibrado: `hdr_intensity=0.65`, `startSize=0.10`, `emissionRate=2`, `color_argb=0xCC3CE8FF`, `emitter_position=(-0.35, 0.2, 0.0)`, `LightObject.intensity=8.0`).
- **Execução do harness**: `python tools/visual_lab/f2_photon2_lit_2x2_capture.py` -> `exit 0`, `client_stopped: code 0`, `37` capturas (`00`..`36`), `79` eventos em `events.json`, `fx_load_errors_count=0`. Artefatos em `Docs/poderes/qa/antigravity/f/rodada-20261117-lit2x2/f2_lit_2x2/`.

### 7.1 Métricas agregadas por ROI (`clipped_frac_ge245` com limiar `>= 245`)

| Condição | `n` | `particle_core` luma (`clip`) | `particle_halo` luma (`clip`) | `source_center` luma (`clip`) | `exposed_wall_right` luma | `far_control_top` luma |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `00_baseline_off` | 3 | `6.401 ± 0.0000` (`0.0000`) | `7.527 ± 0.0015` (`0.0019`) | `6.808 ± 0.0113` (`0.0015`) | `3.881 ± 0.0096` | `0.642 ± 0.0000` |
| `01_caseA_litOFF_lightOFF` | 3 | `27.826 ± 0.5393` (`0.0630`) | `11.506 ± 0.1019` (`0.0132`) | `10.012 ± 0.0666` (`0.0107`) | `3.877 ± 0.0153` | `0.642 ± 0.0000` |
| `02_caseB_litON_lightOFF` | 3 | `27.997 ± 0.1335` (`0.0638`) | `11.541 ± 0.0291` (`0.0133`) | `10.035 ± 0.0377` (`0.0108`) | `3.878 ± 0.0141` | `0.642 ± 0.0000` |
| `03_caseC_litOFF_lightON` | 3 | `64.221 ± 0.1083` (`0.0669`) | `34.367 ± 0.0235` (`0.0121`) | `32.705 ± 0.0133` (`0.0098`) | `5.625 ± 0.0047` | `1.621 ± 0.0000` |
| `04_caseD_litON_lightON` | 3 | `63.462 ± 0.2783` (`0.0639`) | `34.214 ± 0.0601` (`0.0115`) | `32.582 ± 0.0502` (`0.0094`) | `5.617 ± 0.0112` | `1.621 ± 0.0000` |
| `05_temporal_caseD` (10s) | 10 | `63.877 ± 0.3812` (`0.0659`) | `34.300 ± 0.0751` (`0.0119`) | `32.652 ± 0.0596` (`0.0097`) | `5.625 ± 0.0103` | `1.621 ± 0.0000` |
| `06_cleanup_post_2x2` | 3 | `6.401 ± 0.0000` (`0.0000`) | `7.528 ± 0.0021` (`0.0019`) | `6.805 ± 0.0146` (`0.0015`) | `3.877 ± 0.0100` | `0.642 ± 0.0000` |
| `07_cal_cyan_light_int06` | 3 | `47.767 ± 0.3256` (`0.0651`) | `23.630 ± 0.0670` (`0.0132`) | `22.432 ± 0.0500` (`0.0107`) | `4.756 ± 0.0140` | `1.100 ± 0.0000` |
| `08_cal_cyan_combined_lowclip` | 3 | `32.845 ± 0.0000` (`0.0000`) | `25.405 ± 0.0471` (`0.0011`) | `24.534 ± 0.0389` (`0.0009`) | `5.069 ± 0.0059` | `1.287 ± 0.0000` |
| `09_final_cleanup_off` | 3 | `6.401 ± 0.0000` (`0.0000`) | `7.527 ± 0.0020` (`0.0019`) | `6.811 ± 0.0144` (`0.0015`) | `3.880 ± 0.0118` | `0.642 ± 0.0000` |

### 7.2 Respostas causais da matriz 2×2 e calibração de clipping

1. **O que muda na partícula (`litParticles` OFF vs ON)**:
   - Sem `LightObject` (`02_caseB` vs `01_caseA`), `litParticles=true` não altera o brilho da partícula de forma significativa (`27.997 ± 0.1335` vs `27.826 ± 0.5393`, diferença `+0.171` luma dentro do desvio-padrão).
   - Com `LightObject` ciano (`04_caseD` vs `03_caseC`), `litParticles=true` também não produziu brilho extra sobre o núcleo autoemissivo com `hdr_intensity=2.5` (`63.462 ± 0.2783` vs `64.221 ± 0.1083`; janela temporal de 10 s `05_temporal_caseD` manteve `63.877 ± 0.3812`). Na inspeção visual (`03_01`, `06_02`, `09_03`, `12_04`), o núcleo da partícula permanece um ponto branco saturado em todos os 4 casos por causa do `hdr_intensity=2.5`.
2. **O que muda nas superfícies (`LightObject` OFF vs ON)**:
   - `litParticles` isolado (`02_caseB`) produz **zero** iluminação em superfícies (`exposed_wall_right=3.878` vs baseline `3.881`; `far_control_top=0.642`).
   - `LightObject` ciano (`03_caseC` e `04_caseD`) é o único responsável pela iluminação das superfícies: `exposed_wall_right` sobe de `3.881` para `5.625` (`+1.744` luma, RGB `[3.79, 5.99, 8.55]`) e `far_control_top` sobe de `0.642` para `1.621`.
3. **Caso D mostra interação ou soma simples?**:
   - Não há amplificação sinérgica: `04_caseD` e `03_caseC` têm superfícies praticamente idênticas (`5.617` vs `5.625` na parede; `1.621` vs `1.621` no controle distante) e núcleo dentro da faixa de dispersão. O efeito no cenário vem integralmente do `LightObject`; a flag `litParticles` não ilumina blocos e, com `hdr_intensity=2.5`, não diferencia visualmente a partícula.
4. **Limpeza vs ruído de baseline**:
   - Após os cleanups (`06_cleanup_post_2x2` e `09_final_cleanup_off`), todas as ROIs retornam ao baseline com variação `<= 0.004` luma (`particle_core=6.401`, `exposed_wall_right=3.877` / `3.880` vs `3.881`), confirmando ausência de vazamento residual.
5. **Calibração do clipping ciano**:
   - Reduzir apenas `LightObject.intensity` de `12.0` para `6.0` (`07_cal_cyan_light_int06`, varredura monoparamétrica) não reduziu o clipping do núcleo (`0.0651`, ainda `6.51%` >= 245), provando que o clipping do núcleo vinha do `hdr_intensity=2.5` da própria partícula.
   - A variante combinada calibrada `fx_f2l_cyan_combined_lowclip` (`08_cal_cyan_combined_lowclip`, `hdr_intensity=0.65`, `startSize=0.10`, `emissionRate=2`, `color_argb=0xCC3CE8FF`, `emitter_position=(-0.35, 0.2, 0.0)`, `LightObject.intensity=8.0`) reduziu o clipping para **`0.0000` (0.00%)** em `particle_core`, **`0.0011` (0.11%)** em `particle_halo` e **`0.0009` (0.09%)** em `source_center` — bem abaixo da meta de `<= 2%` (`<= 0.0200`) — mantendo a partícula visível em ciano suave (`31_08_cal_cyan_combined_lowclip_r0.png`) e a parede iluminada (`exposed_wall_right=5.069`, RGB `[3.61, 5.31, 7.65]`). Nota metodológica: como o emissor nessa variante foi deslocado para `(-0.35, 0.2, 0.0)` à esquerda da cerca e ajustou múltiplos parâmetros juntos, `particle_halo` e `source_center` são as ROIs que contêm a partícula nessa condição (`0.09%–0.11%` de clipping).
- **Limitações mantidas**: resultado restrito ao perfil isolado `NeoForge 1.21.1 + Photon 2.2.11`; não comprova compatibilidade com `Forge 1.20.1` nem autoriza promoção a produção; luminância/RGB de framebuffer não equivale a lux; desempenho de FPS/frametime/GPU continua não verificado.
