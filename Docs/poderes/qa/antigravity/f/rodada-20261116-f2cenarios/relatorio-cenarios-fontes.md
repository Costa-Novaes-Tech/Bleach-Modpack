# Relatório F2 — Cenários Extras, Fontes Dinâmicas (Tocha/Lanterna) e Conflitos (`rodada-20261116-f2cenarios`)

**Diretório:** `Docs/poderes/qa/antigravity/f/rodada-20261116-f2cenarios/f2_cenarios`  
**Mundo isolado:** `F2-Photon2-Scenarios-20261116` (`NeoForge 21.1.265 + Photon 2.2.11 + LDLib2 2.2.46.a`)  
**Escopo:** Laboratório isolado NeoForge 1.21.1; sem promoção a produção e sem comprovação para Forge 1.20.1.

## 1. Fontes Dinâmicas Criadas (`generate_photon2_props.py`)
- `fx_f2_prop_torch_light` (âmbar `0xFFFF9E3A`, `intensity=12.0`, `range=11.0`, `castShadows=true`)
- `fx_f2_prop_lantern_light` (dourado `0xFFFFD878`, `intensity=13.5`, `range=12.5`, `castShadows=true`)
- `fx_f2_prop_soul_lantern_light` (ciano `0xFF3CE8FF`, `intensity=13.0`, `range=12.0`, `castShadows=true`)

## 2. Resultados Observados (`14` capturas, `0` erros de carga, `client_stopped: code 0`)
- **Salão escuro (`00` = luma `11.443`):**
  - Tocha + Soul Lantern vanilla (`01`): `33.579`.
  - `fx_f2_prop_torch_light` isolada (`03`): `34.559` com sombra VOXEL atrás do pilar e armor stand.
  - `fx_f2_prop_soul_lantern_prop_only` (`04`): `41.349` com luz ciano e sombra VOXEL.
  - Ambas Photon 2 juntas (`05`): `64.636` (mistura âmbar + ciano sem artefatos).
- **Conflito multi-luz (`06` e `07`):** 2 luzes vanilla (`torch` + `lantern`) + 3 props Photon 2 + rastro `fx_f2_sword_trail_light` em movimento ativos juntos (`mean_luma = 89.799`; F3 `Client Light: 8 (0 sky, 8 block)`, `27 fps`, `GPU: 8%`), sem z-fighting, flicker ou erro de shader.
- **Dia (`08` vs `09`, `time=6000`, `15 sky`) e Chuva ao entardecer (`11` vs `12`, `time=12500`, `/weather rain`):** Dia `99.124 -> 171.944`; Chuva `72.998 -> 859 758 B` (`12`), sem quebra de transparência ou conflito com gotas de chuva.
- **Achado visual honesto:** O núcleo `soft_circle.png` (`start_size = 0.38–0.45`, `emission_rate = 8–10`) somado ao bloom gera um halo branco superdimensionado para props pequenos como tocha/lanterna; recomenda-se reduzir `start_size` (`~0.12–0.18`) e `emission_rate` (`~3–4`) em iterações futuras.
