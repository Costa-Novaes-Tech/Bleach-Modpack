# Referência Frente F — Laboratório Photon 2 e Shimmer (Diagnósticos Verificados)

> Escopo: regras operacionais extraídas das rodadas de laboratório F2/F (`16–17/11/2026`) na branch `antigravity_lab_qa_modpack`. Não autoriza promoção para produção nem infere compatibilidade entre loaders.

## 1. Segregação de Perfis e Limites
- **Trilha A (`Forge 1.20.1-47.4.10`)**: `build/visual-lab/profiles/shimmer-g2` (`Shimmer 0.3.0 + Embeddium 0.3.31 + Oculus 1.7.0 / 1.8.0 + G2-F-Copy`). Reproduziu `NullPointerException` em `GameRenderer.m_109089_` (`f_91074_` null, exit `4294967295`) tanto no `Oculus 1.8.0` quanto no `Oculus 1.7.0`. Manter separada sem instalar dependências.
- **Trilha B (`NeoForge 1.21.1-21.1.265`)**: `build/visual-lab/profiles/photon2` (`Photon 2.2.11 + LDLib2 2.2.46.a`, mundo `F2-Photon2-Matrix-20261116`). Resultados válidos apenas neste perfil isolado.

## 2. Regras Técnicas Photon `2.2.11` (Sintoma → Causa → Correção → Evidência → Limite)
1. **Emissividade vs Iluminação de Superfície (`litParticles` × `LightObject`)**
   - *Sintoma*: partícula emissiva ou `litParticles` confundida com luz ambiente; núcleo branco saturado em ciano (`clip=0.0905`).
   - *Causa*: `LightObject` é o único que ilumina blocos (`exposed_wall_right` `3.881 -> 5.625`); `litParticles` não ilumina superfícies (`3.878` vs `3.881`) e `hdr_intensity=2.5` satura o núcleo para branco independentemente de `LightObject.intensity`.
   - *Correção*: separar `LightObject` em FX/âncora própria e calibrar `hdr_intensity=0.65`, `startSize=0.10`, `emissionRate=2` (`fx_f2l_cyan_combined_lowclip`), reduzindo clipping para `0.0000`–`0.0011` (`<= 2%`).
   - *Evidência*: `Docs/poderes/qa/antigravity/f/rodada-20261117-lit2x2/f2_lit_2x2/manifest.json` e `Docs/poderes/qa/antigravity/f/rodada-20261117-moving-lights/causal_matrix/manifest.json`.
   - *Limite*: luminância/RGB de framebuffer não é lux; `ParticleConfig.lightEmission` via NBT carregou com `0` erros mas sem emissão mensurável na serialização atual; `TrailConfig` possui apenas `LightOverLifetimeSetting` (exige `LightObject` separado no Protótipo D).
2. **Eixo Local de `Spot` (`LightObject`)**
   - *Sintoma*: `Spot` com quaternion identidade `(0,0,0,1)` aponta para `-Y` (chão).
   - *Causa* (`javap` em `LightObject.submitLights`): vetor local padrão é `(0, -1, 0)` transformado por `Matrix4f.transformDirection`.
   - *Correção*: gerar `localRotation` via `quat_from_neg_y_to(dx, dy, dz)` (`tools/visual_lab/generate_photon2_sunbeam.py`).
3. **Limites Solares, Folhas, Água e Ambiente (Handoff G4/G5)**
   - *Evidência*: `LightConfig$Type` tem apenas `Point` e `Spot` (sem fonte direcional global nem sync com `dayTime`). `Spot` no nascer do sol foi encerrado como aproximação fraca (`horizon_beam` `+0.002` luma, sem SSS em `oak_leaves` nem refração/reflexo em `water`). `LightObject` é aditivo sobre `daylight` (`courtyard_wall` clipping `5.16% -> 13.57%`).
   - *Handoff*: sol direcional, god-rays globais, SSS em folhas e refração/reflexo em água pertencem ao shaderpack **G4/G5** (não alterar `G2` canônica nesta trilha).
4. **Movimento Determinístico e Sombras (`OFF` / `SCREEN` / `VOXEL`)**
   - *Sintoma*: `armor_stand` com `Marker:1b` permaneceu imóvel sob `Motion`.
   - *Correção*: usar `/tp` escalonado determinístico (ou entidade sem `Marker:1b`) com `/photon fx <id> entity <seletor>`; `VOXEL` acompanhou sem desprendimento/ghosting em `10 s` (`Docs/poderes/qa/antigravity/f/rodada-20261117-moving-lights/motion_matrix/manifest.json`).
   - *Regra*: alternar `shadow_mode` em `photon-client.toml` exige reiniciar o cliente; restaurar `"VOXEL"` em `finally:`.

## 3. Higiene de Harness, Processos e Desempenho
- **Fechamento seguro**: usar `base.user32.PostMessageW(hwnd, base.WM_CLOSE, 0, 0)` + `proc.wait(timeout=25)` + fallback `terminate`/`kill` em `finally:` (evitar helpers inexistentes como `base.quit_cleanly`, que gerou `code 1` em `task-1830` e exigiu `Stop-Process` no `PID 14812`).
- **CSV de processo**: colunas reais de `process_metrics.csv` são `t_wall`, `elapsed_s`, `pid`, `cpu_pct_total_cores`, `working_set_mb`, `private_mb`.
- **Desempenho**: sem `PresentMon` validado no host, marcar `MsBetweenPresents`, `MsGPUTime` e `ticktime` como `NÃO MEDIDO`; não usar F3 sob VSync como benchmark sustentado.
- **Preservar processos alheios**: verificar `Get-CimInstance Win32_Process -Filter "Name='java.exe'"` antes de encerrar qualquer `java.exe` (ex.: `PID 10828` de QA Forge alheia).
