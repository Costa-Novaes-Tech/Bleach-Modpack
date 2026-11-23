# Relatório Diagnóstico Visual — G2 no Perfil Isolado G3 (17/11/2026)

- **Escopo:** Verificação visual diagnóstica do shaderpack `BleachGraphicsLab-G2` no perfil isolado `build/g3-profile/` (sem alterar o código do shaderpack, sem executar `run_g3_bench.py`, sem sobrescrever `g3_bench_world`, `METRICAS-G3.csv` ou logs/capturas da G3, e sem misturar este diagnóstico às métricas de desempenho da G3). **G4 não iniciada.**
- **Worktree / Git:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab`, branch `antigravity/graphics-lab`, `HEAD 662239f1e08cdc7f838b32941daaa7f9d2b6687e`, `git status` com apenas `?? render-lab/`.
- **Arquivos relevantes do perfil `build/g3-profile/`:**
  - Mods: `embeddium-0.3.31+mc1.20.1.jar`, `oculus-mc1.20.1-1.8.0.jar`
  - Shaderpack: `shaderpacks/BleachGraphicsLab-G2`
  - Mundo preservado: `saves/g3_bench_world` (cena `A_vila_dia`: `/tp @s 0.5 -57 0.5 0 8`, `/time set 6000`, `/weather clear`)
  - Parâmetros fixos em `options.txt` (confirmados nos arquivos salvos em `logs/*.options.txt`): `1280x720`, `renderDistance:8`, `fov:0.0`, `gamma:0.5`, `guiScale:2`, `tutorialStep:none`, `enableVsync:false`, `maxFps:260`.

---

## 1. Confirmação de Carregamento e Perfil nos Logs (`latest.log`)

| Condição | `oculus.properties` | `BleachGraphicsLab-G2.txt` | Confirmação no `latest.log` | Screenshot SHA-256 | Log SHA-256 |
| --- | --- | --- | --- | --- | --- |
| `01_shaders_off` | `enableShaders=false` | *(ausente)* | `Shaders are disabled because enableShaders is set to false` | `bda67c247845e1bc...` | `63ad93521c1acb56...` |
| `02_MINIMUM` | `enableShaders=true` | `COLOR_EFFECT=false` | `Profile: MINIMUM (+0 options changed by user)` / `Using shaderpack: BleachGraphicsLab-G2` | `3bc4236f88d62f7f...` | `4fac5c69757ef37c...` |
| `03_LIGHT` | `enableShaders=true` | `COLOR_EFFECT=true`, `E=1.03, S=1.06, T=0.15` | `Profile: LIGHT (+0 options changed by user)` / `Using shaderpack: BleachGraphicsLab-G2` | `d627ca95195b886f...` | `8ad17737354a0bd7...` |
| `04_BALANCED` | `enableShaders=true` | `COLOR_EFFECT=true`, `E=1.08, S=1.12, T=0.35` | `Profile: BALANCED (+0 options changed by user)` / `Using shaderpack: BleachGraphicsLab-G2` | `772689740f01a25e...` | `27477fd3f68016d4...` |
| `05_HIGH` | `enableShaders=true` | `COLOR_EFFECT=true`, `E=1.13, S=1.18, T=0.55` | `Profile: HIGH (+0 options changed by user)` / `Using shaderpack: BleachGraphicsLab-G2` | `1ebb290f8320594c...` | `fb1fddd3b47ce581...` |

*(Observação de cena: em `01_shaders_off.png`, resquícios finais de chuva do estado anterior de `g3_bench_world` ainda estavam desaparecendo após `/weather clear`; de `02_MINIMUM` a `05_HIGH`, o clima já estava completamente limpo.)*

---

## 2. Análise Comparativa por Pixels e ROIs Fixas (`1280x720`)

| ROI (`x, y, w, h`) | `01_shaders_off` RGB | `02_MINIMUM` RGB (`MAD vs off`) | `03_LIGHT` RGB (`MAD vs min`) | `04_BALANCED` RGB (`MAD vs min`) | `05_HIGH` RGB (`MAD vs min`) |
| --- | --- | --- | --- | --- | --- |
| `full_frame` `(0,0,1280,720)` | `[93.16, 107.40, 93.77]` | `[108.59, 126.79, 112.17]` (`20.08`) | `[125.86, 145.92, 120.71]` (`14.98`) | `[125.45, 146.44, 118.29]` (`14.21`) | `[125.01, 147.12, 115.43]` (`14.41`) |
| `sky` `(520,20,240,70)` | `[126.00, 155.71, 213.38]` | `[120.00, 167.00, 255.00]` (`19.95`) | `[139.00, 186.00, 255.00]` (`12.67`) | `[138.00, 186.00, 255.00]` (`12.33`) | `[137.00, 187.00, 255.00]` (`12.33`) |
| `stone_house_left` `(190,110,120,80)` | `[80.81, 82.06, 87.39]` | `[118.33, 119.08, 119.77]` (`35.67`) | `[137.46, 138.37, 139.31]` (`19.32`) | `[137.80, 138.59, 140.28]` (`19.83`) | `[137.89, 138.98, 141.12]` (`20.27`) |
| `white_concrete_center` `(580,160,120,120)` | `[142.36, 147.19, 153.39]` | `[204.13, 210.10, 211.09]` (`60.79`) | `[217.13, 222.10, 222.36]` (`12.09`) | `[217.39, 222.36, 222.10]` (`12.18`) | `[218.13, 222.73, 222.09]` (`12.54`) |
| `wood_house_right` `(900,120,120,80)` | `[97.56, 82.71, 57.60]` | `[144.12, 120.98, 78.82]` (`35.81`) | `[162.18, 138.58, 89.52]` (`15.45`) | `[163.35, 138.91, 86.74]` (`15.03`) | `[164.42, 139.08, 83.54]` (`14.54`) |
| `cobblestone_path` `(540,355,200,35)` | `[110.59, 110.59, 114.91]` | `[125.75, 125.25, 125.61]` (`13.67`) | `[145.73, 145.35, 146.09]` (`20.18`) | `[146.11, 145.76, 146.98]` (`20.75`) | `[146.25, 145.99, 147.82]` (`21.15`) |
| `grass_foreground` `(240,520,200,120)` | `[72.46, 94.59, 46.04]` | `[82.12, 107.00, 50.34]` (`9.16`) | `[97.84, 126.89, 57.31]` (`14.19`) | `[96.96, 127.76, 52.56]` (`12.61`) | `[96.06, 128.59, 46.97]` (`12.97`) |

---

## 3. Conclusão Diagnóstica

- **Classificação:** **`ATIVO COM DIFERENÇA`** (entre `01_shaders_off`/`02_MINIMUM` e os perfis com `COLOR_EFFECT=true`: `MAD` de `12.09` a `21.15` níveis vs `MINIMUM` nas ROIs medidas, com elevação de meios-tons em pedra, calçada, madeira, grama e céu), sendo **`ATIVO MAS SUTIL`** na gradação entre `LIGHT → BALANCED → HIGH` (variação progressiva de `~2` a `10` níveis por canal na grama/madeira/pedra, preservando branco em `white_concrete_center`).
- **Escopo estrito:** O G2 atual é exclusivamente um pós-processamento de cor mínimo em `final.fsh`; não há melhoria de texturas, geometria, sombras ou iluminação física.
- **Estado restaurado:** `oculus.properties` e `BleachGraphicsLab-G2.txt` pré-diagnóstico foram restaurados em `build/g3-profile/` a partir de `pre_diag_backup/`.
