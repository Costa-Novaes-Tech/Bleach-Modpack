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
