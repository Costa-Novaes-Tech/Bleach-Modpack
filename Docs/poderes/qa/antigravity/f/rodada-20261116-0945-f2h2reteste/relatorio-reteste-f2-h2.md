# Relatório F2 H2 — Reteste Isolado Photon 2 (NeoForge 1.21.1)

**ID da rodada:** `rodada-20261116-0945-f2h2reteste`  
**Subdiretório:** `Docs/poderes/qa/antigravity/f/rodada-20261116-0945-f2h2reteste/f2_retest_h2`  
**Data:** 2026-11-16  
**Worktree / Branch:** `antigravity_lab_qa_modpack`  
**Status de preservação:** Artefatos anteriores H1 (`rodada-20261110-2105-b19edbe8/f2_full`) e H2 (`rodada-20261110-2105-b19edbe8/f2_remediation_h2`) **preservados intactos**.

> **Escopo e restrição obrigatória:** Este resultado vale **exclusivamente** para o perfil isolado **Minecraft 1.21.1 + NeoForge 21.1.265 + Photon 2.2.11 + LDLib2 2.2.46.a**. **Não** comprova compatibilidade com **Forge 1.20.1** (`Photon 1.1.17` / `LDLib 1.0.42`) e **não** autoriza promoção de mods, assets ou código para produção do Bleach-Modpack. O relatório da frente **G1** entra aqui apenas como referência conceitual para distinguir emissividade/bloom de iluminação real sobre superfícies — **não** como prova do Photon.

---

## 1. Ambiente, Perfil, Configuração e Hashes

- **Perfil isolado:** `build/visual-lab/profiles/photon2` (diretório de runtime: `build/m2`, mundo reutilizado: `F2-Photon2-DarkRoom-20261110`)
- **Versões verificadas (F3 HUD + logs):**
  - Minecraft `1.21.1` / NeoForge `21.1.265`
  - Java `21.0.13+9` (`build/visual-lab/jdk-21/jdk-21.0.13+9/bin/java.exe`)
  - GPU / Display observados no F3: `Intel(R) Iris(R) Xe Graphics` (`4.6.0 - Build 32.0.101.7088`), resolução `1280x720`, `T: 120 vsync fancy fancy-clouds`
- **Mod JARs e SHA-256 (`build/visual-lab/profiles/photon2/mods/`):**
  - `photon-neoforge-1.21.1-2.2.11-all.jar`: `1C4B3ECAA2122196D8F84F88FABFB997A2AA7BEB0D474523CC59AD8F35138D81`
  - `ldlib2-neoforge-1.21.1-2.2.46.a-all.jar`: `5B0330F38E4A68F6C585B387C6F2F31BA7E5AF0DC07A69CCDC98731379ACBEEB`
  - `kilagraph-neoforge-1.21.1-21.1.0.16.jar`: `A57DEDE0F9C9EB015203A99CFFE0C4185618E78A915EEBE1525D355F2641DA60`
- **Configuração ativa (`f2_retest_h2/photon-client.toml`):**
  - Bloom: `enable_bloom = true`, `bloom_mip_level = 5`, `bloom_threshold = 1.001`, `bloom_intensity = 0.7`, `fx_composite_mode = "LATE"`
  - Dynamic Lights: `enabled = true`, `shadow_mode = "VOXEL"`, `soft_shadows = true`, `shadowed_lights = 8`, `resolution = 0.5`, `voxel_budget_ms = 2.0`, `albedo_max = 0.85`, `volumetric = true`, `volumetric_density = 1.0`, `volumetric_samples = 4`
- **Hashes SHA-256 dos 8 FX (`tools/models/lab/photon2/manifest_f2_effects.json`):**
  - `fx_f2_sword_trail_light`: `.fx` `cd65ad695ff094a73d04ae949ecd4972670099a101a38ba6e4588b58f04c944e` (`1281 B`) | `.fxproj` `e4fa2b780bb423ddf057d9324fbf839951e6508d0fad6df4b0232e9f0bb1632d` (`1326 B`)
  - `fx_f2_sword_trail_nolight`: `.fx` `b0de5aeff0a74793da155b60e536933ae8149db654f63fd12348a5f4f6ceb94f` (`1100 B`) | `.fxproj` `e59c0a275939f95b06d76d0f52f9feaaca11efb2f8aeb00dafec5871cd2c32e7` (`1151 B`)
  - `fx_f2_projectile_impact_light`: `.fx` `e10d8f3284bc5939e3d42c79a8a68f292dc58f5e24383054fa305c81b4f4f2d0` (`1354 B`) | `.fxproj` `310280103863464cee514d2669b478be04208b96d340f165dfb92a5de2dc6be7` (`1407 B`)
  - `fx_f2_projectile_impact_nolight`: `.fx` `a35902e5d8bbfd19ad357d5bbd1215b53b97a8bd86ac5c0c053b82f2e587cbe3` (`1177 B`) | `.fxproj` `5382536c6eadba7858917fac3d64d35df6c283c84b204ab9c371c3b9a7eb9bba` (`1236 B`)
  - `fx_f2_projectile_impact_noshadow`: `.fx` `45b078e2a595674a7257ee1e876189c8b8655b772412255c7fb73317abef35a6` (`1353 B`) | `.fxproj` `f44934b11fe3e54acb690d89611f49f923660d464bd50db30de428e876250d7f` (`1411 B`)
  - `fx_f2_transformation_aura_light`: `.fx` `32fc898976fbc4ab050c1e817e02d4bb3bf56db75bf538e5fcaeda1bff0ed643` (`1312 B`) | `.fxproj` `90076fed6f08fea9d932a7e5379a28cda9a0760b57c957212723f88ae864f3d5` (`1363 B`)
  - `fx_f2_transformation_aura_nolight`: `.fx` `f78698b3cec37c78423b7995216dfef35fa63923aeb0358e5052f66c9897e20e` (`1135 B`) | `.fxproj` `9734e2a69dfb27e05cee0827ea8cbc773699db850431f703c059a36af8d2c590` (`1188 B`)
  - `fx_f2_transformation_aura_noshadow`: `.fx` `fc53d5ad5ce58168ba02a4d9dab6712eae497841a0362414eafaa14e8165703a` (`1311 B`) | `.fxproj` `1925a460af911cf6d9b5ab134d40dc8d26d18d93748310d9f6faa5fa69cb9325` (`1366 B`)

---

## 2. Logs, Códigos de Saída e Origem das Capturas

- **Comando executado:** `python tools/visual_lab/f2_photon2_runtime_capture.py --full --round-id rodada-20261116-0945-f2h2reteste --subdir f2_retest_h2`
- **Código de saída do harness e cliente:** `0` (`client_stopped: {"code": 0}`)
- **Logs completos preservados:** `mc_latest.log` (`49 455 B`), `client_console.log` (`42 691 B`), `events.json` (`36 441 B`)
- **Diagnóstico de carga no log (`mc_latest.log`):**
  - `fx_load_errors_count`: **`0`** nos 8 `.fx` autorais.
  - Reload de cache confirmado: `[CHAT] clear client cache fx: 0` (linha do log `09:46:49.526`).
  - Controle negativo intencional confirmado: `Failed to load fx photon:nao_existe_f2 (photon:fx/nao_existe_f2.fx)` (`FileNotFoundException`, `04_negative_ctrl_missing_fx.png` permaneceu escuro em `170 332 B`).
- **Capturas com origem verificável:** Todas as 25 capturas (`00_chamber_dark_off.png` a `24_post_perf_restored_off.png`) foram copiadas diretamente de `PROFILE/screenshots/` com `source`, `bytes` e `sha256` registrados em `events.json`.
- **Critérios automatizados (`f2_summary.json`):** `all_checks_passed = true` (**11/11** checks aprovados).

---

## 3. Análise Separada: Efeito Visual, Iluminação em Superfícies, Sombras e Custo

### 3.1 Efeito visual (emissividade/bloom das partículas vs. cena)
- Em modo `_nolight` (partículas/trail sem `LightObject`), cada efeito exibe brilho próprio / bloom local (`enable_bloom = true`), **sem** alterar a luminância das paredes distantes da câmara (ex.: `05_sword_trail_nolight.png` `231 910 B`, `07_projectile_impact_nolight.png` `283 690 B`, `10_transformation_aura_nolight.png` `273 888 B`).
- Conforme a distinção conceitual usada na G1, emissividade/bloom torna o próprio sprite/núcleo brilhante no framebuffer, mas **não** ilumina superfícies vizinhas por si só.
- Após remoção (`/photon fx remove ... true`), a câmara retorna exatamente ao baseline escuro (`chamber_dark_off_luma = 8.526`, `post_cleanup_chamber_luma = 8.526`, delta residual `0.0`).

### 3.2 Iluminação em superfícies (câmara escura, `1280x720`, câmera fixa `-3.5 -59.0 -2.5 -82 12`)
Comparando `_nolight` (somente partículas) contra `_light` (partículas + `LightObject` Photon 2) sobre as superfícies de concreto branco, tijolos de pedra e piso de ardósia:

| Cenário | Luma Câmara (`OFF` = `8.526`) | Luma Parede Iluminada (`_nolight`) | Luma Parede Iluminada (`_light`) | Delta Parede (`_light - _nolight`) | Delta Câmara (`_light - OFF`) |
|---|---|---|---|---|---|
| **Controle Vanilla (`glowstone`)** | `56.029` | N/A | N/A | N/A | `+47.503` |
| **`sword_trail`** | `54.750` (`_nolight`: `20.309`) | `9.883` | `52.528` | **`+42.645`** | **`+46.224`** |
| **`projectile_impact`** | `87.125` (`_nolight`: `53.717`) | `84.728` | `131.001` | **`+46.273`** | **`+78.599`** |
| **`transformation_aura`** | `118.357` (`_nolight`: `90.903`) | `115.593` | `152.100` | **`+36.507`** | **`+109.831`** |

- **Prova de iluminação render-only (sem block light vanilla):** Em `13_f3_transformation_aura_light.png`, com toda a câmara iluminada em dourado, o HUD F3 registra `Client Light: 0 (0 sky, 0 block)`.

### 3.3 Sombras (`shadow_mode = "VOXEL"`, `soft_shadows = true`)
1. **Oclusão por pilar de obsidiana (`4 -60 -2 .. 4 -58 -2`) na câmara frontal:**
   - `projectile_impact`: parede em sombra cai de `33.477` (`_noshadow`) para `17.536` (`_light`), redução de **`61.94%`** (`pillar_shadow_bleed_reduction_ratio = 0.6194`).
   - `transformation_aura`: parede em sombra cai de `80.689` (`_noshadow`) para `71.374` (`_light`), redução de **`12.77%`** (`0.1277`, menor devido ao raio/posição elevada da aura e dispersão volumétrica).
   - Visualmente (`09_projectile_impact_light.png`, `13_f3_transformation_aura_light.png`), o armor stand esquerdo projeta sombra nítida no piso e parede.
2. **Bloqueio de vazamento atrás da parede divisória (`z=1`, sala traseira `REAR_CAM`):**
   - Baseline escuro traseiro (`14_rear_room_dark_off.png`): `rear_off_luma = 6.156`.
   - Com luz sem sombra (`15_rear_room_noshadow_bleed.png`): `rear_noshadow_luma = 14.335` (vazamento visível de `+8.179` através da parede sólida).
   - Com sombra `VOXEL` ativada (`16_rear_room_voxel_shadow.png`): `rear_voxel_shadow_luma = 6.165` (`voxel_shadow_bleed_delta = 0.009`), redução de **`99.89%`** (`behind_wall_bleed_reduction_ratio = 0.9989`).

### 3.4 Custo (telemetria observada — sem estimativas ou números inventados)
- **Telemetria de processo (`process_metrics.csv`, `335` amostras totais, `ws_mb_stdev = 31.071`, `cpu_pct_stdev = 1.189`):**
  - **3 janelas OFF (`30.03s` cada, `90` amostras):** CPU média **`1.40%`** (`1.43%`, `1.32%`, `1.44%`), Working Set médio **`1996.69 MB`** (pico `2027.31 MB`), Private Bytes médio **`2180.13 MB`** (pico `2212.27 MB`).
  - **3 janelas ON (`41.23s–41.31s` cada, `123` amostras, aura contínua + bursts periódicos de impacto/trail):** CPU média **`1.90%`** (`2.07%`, `1.81%`, `1.82%`, delta `+0.50 p.p.`), Working Set médio **`2010.35 MB`** (pico `2042.38 MB`, delta `+13.66 MB`), Private Bytes médio **`2192.57 MB`** (pico `2225.08 MB`, delta `+12.44 MB`).
- **Tick profiling `/debug` (`mc_latest.log`):**
  - OFF: `91.20 s / 1825 ticks` (**`20.01 TPS`**).
  - ON: `126.68 s / 2534 ticks` (**`20.00 TPS`**).
- **Observação direta do HUD F3 (`18`–`23` PNGs):**
  - OFF (`18`, `19`, `20`): **`30 fps`** (`T: 120 vsync`), servidor integrado `0.9–1.1 / 50.0 ms`, `GPU: 4–17%`.
  - ON (`21`, `22`, `23`): **`29–30 fps`** (`T: 120 vsync`), servidor integrado `1.0–1.2 / 50.0 ms`, `GPU: 6–29%`.
- **Limitação de medição de FPS/frametime:** Como a sessão rodou com `vsync` ativo e teto observado em `30 fps` no display/driver Intel Iris Xe, a métrica de FPS no HUD F3 permaneceu próxima ao teto (`29–30 fps`), não servindo para inferir frametime bruto destravado sem vsync. O aumento de carga de GPU observável no F3 (`4–17%` OFF → `6–29%` ON) e de CPU/memória no `process_metrics.csv` são as medições diretas válidas desta rodada.
