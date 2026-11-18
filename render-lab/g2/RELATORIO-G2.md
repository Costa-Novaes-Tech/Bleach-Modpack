# Relatório G2 — Primeiro Shaderpack Mínimo no Oculus (Laboratório Isolado)

- **Data:** 16/11/2026
- **Frente / Fase:** Frente G — G2 (execução exclusiva de G2; G3–G8 não iniciadas)
- **Executor:** Antigravity
- **Worktree isolada:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab`
- **Branch / HEAD:** `antigravity/graphics-lab` (`HEAD 662239f1e08cdc7f838b32941daaa7f9d2b6687e`, tracking `origin/Feature-Poderes-bankais`)
- **Perfil de execução:** `build/g2-profile/` (ignorado pelo Git via `.gitignore`, **sem** Bleach Mod instalado)

---

## 1. Estado do Ambiente e Versões Confirmadas

- **Minecraft / Forge:** `1.20.1-forge-47.4.10` (`ForgeMod`: `47.4.10`, `MCP`: `20230612.114412`)
- **Java:** `OpenJDK Temurin 17.0.20.1+1` (`C:/Program Files/Eclipse Adoptium/jdk-17.0.20.101-hotspot/bin/java.exe`)
- **Hardware / GPU / SO (confirmados nos logs do Oculus):**
  - CPU: `12x 13th Gen Intel(R) Core(TM) i5-1334U`
  - GPU: `Intel(R) Iris(R) Xe Graphics (Supports OpenGL 4.6.0 - Build 32.0.101.7088)`
  - RAM: `16 GB`
  - SO: `Windows 11 (10.0)`
- **Mods instalados no perfil isolado G2 (apenas 2 JARs):**
  - `embeddium-0.3.31+mc1.20.1.jar` (`version="0.3.31+mc1.20.1"`, `license="LGPL-3.0-only"`, SHA-256: `EED3D1325F2ACC2FD4E69BB495E5CCB91D962126AC5330F0582EBC2A3DAF47FB`)
  - `oculus-mc1.20.1-1.8.0.jar` (`version="1.8.0"`, `license="LGPL-3.0-only"`, SHA-256: `0945DF0CBA0F62B3901DD80C3268E5311B770ECE78C78037A45DB12AC0425FEF`)
- **Bleach Mod:** Ausente do perfil `build/g2-profile/mods/` (nenhum código de produção alterado).

---

## 2. Arquitetura e Arquivos do Shaderpack Mínimo (`BleachGraphicsLab-G2`)

O shaderpack mínimo foi criado em `render-lab/g2/shaderpack/shaders/` seguindo as convenções Iris/Oculus/OptiFine (`#version 120`, `ftransform()`, `/* DRAWBUFFERS:0 */`, `colortex0`, `shaders.properties` e `lang/*.lang`):

| Arquivo | Função | SHA-256 |
| --- | --- | --- |
| `shaders/shaders.properties` | Define 4 perfis (`MINIMUM`, `LIGHT`, `BALANCED`, `HIGH`), `screen` e `sliders` | `23DA7B69DA8981F2D8851AA40C97F3AF1721CB4984CCDA365749B24D82149B06` |
| `shaders/gbuffers_basic.vsh` | Pass-through de vértice básico (`ftransform()`, cor e coords) | `ED5C9C70B124B54DB33F45278AF3AE1D9B36B88919191E2CFD44FBF1D00E3A68` |
| `shaders/gbuffers_basic.fsh` | Pass-through de fragmento básico (`gl_FragData[0]`) | `74D5B1D8400EC17F659D00F29EC4E62813303AB12146A6503ADFA8C321020971` |
| `shaders/gbuffers_textured.vsh` | Pass-through de geometria texturizada + `lmcoord` | `ED873BC2565E2DA23791A7C0BC573E91EACCFF26B0C4D904D6428F60ACC6CAFC` |
| `shaders/gbuffers_textured.fsh` | Amostragem de textura, lightmap e `alphaTestRef` | `DCCEA67E2E2BA1B1CBB2B2A3C1BA290E64D0C9143EA2E691B89CD7F72E72527A` |
| `shaders/final.vsh` | Quad full-screen para o passe final (`colortex0`) | `94E6C81D42A35150E51ECEFF7EE3BC5590BB1765F0DD0A34749644416DCE04BA` |
| `shaders/final.fsh` | Efeito de cor (`COLOR_EFFECT`) com fallback pass-through puro quando desativado | `1E8EA1E5E7DAEBA7A12ED6875C55E23CA21514FBCCD0B7E8E591733DC7038230` |
| `shaders/lang/en_us.lang` | Rótulos de perfis e opções em inglês para a UI do Oculus | `A4EEF42EE14E7503EE9DBECB7FE4BF2B3075A9F9706763B972104A988145AAE` |
| `shaders/lang/pt_br.lang` | Rótulos de perfis e opções em português brasileiro | `BEE149234F024F1CF4F31F92C3AE2D8D65C13233D483472D3F9EB161C93E8BF7` |

### Implementação Real dos Perfis e Opções (sem opções falsas)

Todas as opções alteradas pelos 4 perfis em `shaders.properties` são efetivamente consumidas em `final.fsh`:
- `profile.MINIMUM=!COLOR_EFFECT` → desativa o bloco `#ifdef COLOR_EFFECT`, executando **pass-through puro** (`gl_FragColor = vec4(texture2D(colortex0, texcoord).rgb, 1.0)`).
- `profile.LIGHT=COLOR_EFFECT BLEACH_EXPOSURE=1.08 BLEACH_SATURATION=1.18 BLEACH_TINT_STRENGTH=0.20`
- `profile.BALANCED=COLOR_EFFECT BLEACH_EXPOSURE=1.12 BLEACH_SATURATION=1.25 BLEACH_TINT_STRENGTH=0.35`
- `profile.HIGH=COLOR_EFFECT BLEACH_EXPOSURE=1.15 BLEACH_SATURATION=1.32 BLEACH_TINT_STRENGTH=0.50`

Quando `COLOR_EFFECT` está ativo, `final.fsh` converte `colortex0` para espaço linear (`pow(col, vec3(2.2))`), aplica exposição (`BLEACH_EXPOSURE`), ajuste de saturação (`BLEACH_SATURATION`), tint anime quente (`mix(vec3(1.0), vec3(1.06, 1.01, 0.90), BLEACH_TINT_STRENGTH)`), compressão Reinhard suave (`linearCol / (0.85 + linearCol)`) e retorna a gama (`pow(..., vec3(1.0 / 2.2))`). Nenhuma técnica de G4+ (volumétricos, SSR, GI, água ou Photon) foi incluída.

---

## 3. Evidências de Execução Real no Cliente Minecraft + Oculus

O script `render-lab/g2/run_g2_client.py` gerou um mundo plano determinístico (`g2_lab_world`, seed `12345`, `DayTime=6000`, `doDaylightCycle=false`, `doWeatherCycle=false`), teleportou a câmera para `(0, -55, 0)` com pitch `15°`, capturou screenshots nativos via `F2` em `1280x720` e salvou os logs completos por execução.

| Execução | Exit Code | Perfil detectado pelo Oculus nos logs | Mean RGB (`1280x720`) | MAD vs Vanilla | Screenshot SHA-256 | Log SHA-256 |
| --- | --- | --- | --- | --- | --- | --- |
| `01_vanilla_oculus_off` | `0` | `Shaders are disabled` (`enableShaders=false`) | `[109.04, 130.82, 111.76]` | `—` | `4323ebf22396b4d4fd76ce33c9efc98b1b676a841a2430a20763ec8e6632684f` | `93433a1e2d003cc583d7fc0b900655d0cef608e7b802975e6d20f61685635e44` |
| `02_profile_MINIMUM` | `0` | `Profile: MINIMUM (+0 options changed by user)` | `[102.35, 130.03, 117.89]` | `12.815` | `f51d809e1468a9a854bd1310edb665c37f8169007d9a6ccdaa7ddccef6fcda8f` | `7b0b75a3300360c3525534170f667562e64b71ba3b40e1ed1ee5fc0474598b33` |
| `03_profile_LIGHT` | `0` | `Profile: LIGHT (+0 options changed by user)` | `[100.1, 127.47, 90.96]` | `20.712` | `99f22d41c735a661ddb285c23930bab452c04fe8de16fe40b59718072bff1de0` | `3a2cb0c8846c1c5e61c0d6388f0d884ac670190ca9f6c1ab59cebd62006d0e4f` |
| `04_profile_BALANCED` | `0` | `Profile: BALANCED (+0 options changed by user)` | `[99.81, 129.03, 83.26]` | `23.733` | `28470df5ae7e03849984636d4b155536b01a0d5c0b79860a7b05eeea24142c46` | `241aa89ac313007ffca820e23e7a75c533176844852bb4236865f1dfe1657f99` |
| `05_profile_HIGH` | `0` | `Profile: HIGH (+0 options changed by user)` | `[99.0, 130.57, 69.62]` | `28.634` | `3bb34842da17275048da89649fe5c14bdce2c6107702b717ee269fe053caecd6` | `0c52d85776fc9ee0f4754eab60df415a488a756939cee3116ac86f6fea8c47ca` |

### Verificação Visual e Quantitativa
1. **Pass-through (`02_profile_MINIMUM`) e Fallback (`!COLOR_EFFECT`):** Renderiza terreno, céu, mão do jogador e HUD sem tela preta, sem artefatos e sem erros de compilação GLSL. A diferença residual de `MAD = 12.815` contra `01_vanilla_oculus_off` ocorre na faixa de neblina/horizonte do céu (onde o pipeline do Oculus aplica seu fallback padrão para programas não sobrescritos como `gbuffers_skybasic`/`gbuffers_clouds`).
2. **Efeito de cor e progressão entre perfis (`LIGHT` → `BALANCED` → `HIGH`):** A inspeção visual dos 3 screenshots e a queda monotônica do canal azul médio (`117.89` → `90.96` → `83.26` → `69.62`) + aumento monotônico do MAD (`12.815` → `20.712` → `23.733` → `28.634`) comprovam que os 4 perfis produzem diferenças reais e progressivas no framebuffer final.

### Erros, Warnings e Limitações Observadas
- **Zero erros de compilação/linkagem GLSL ou carregamento de shaderpack** nos logs do Oculus.
- **Warnings observados nos logs (não fatais):**
  - `Embeddium-MixinTaintDetector`: warnings padrão de mixins do Oculus sobre classes do Embeddium (`SodiumOptionsGUI`, `SodiumWorldRenderer`, etc.).
  - `Shader clouds could not find uniform named ModelViewMat/ProjMat/...`: ocorre nos 4 runs com shaders ativos porque o shaderpack mínimo G2 não define `gbuffers_clouds` customizado, usando o fallback do Oculus.
  - `AccountProfileKeyPairManager: Failed to retrieve profile key pair`: erro esperado em conta offline de laboratório (`GraphicsLabG2`).
- **Limitações de escopo G2:**
  - Não foram executados benchmarks formais de FPS/frame time (pertencem à G3).
  - Testado apenas no Overworld (mundo plano); Nether, End, entidades complexas e água não fazem parte do escopo mínimo G2.
  - Os perfis foram selecionados via arquivo de opções (`BleachGraphicsLab-G2.txt`) e verificados pelo detector nativo de perfil do Oculus (`Profile: <NOME> (+0 options changed by user)`), sem automação de cliques dentro da GUI de configurações do shaderpack.

---

## 4. Artefatos Locais Produzidos

- `render-lab/g2/shaderpack/` — Shaderpack `BleachGraphicsLab-G2`
- `render-lab/g2/run_g2_client.py` — Runner determinístico de validação no cliente
- `render-lab/g2/evidencias/g2_run_summary.json` — Sumário estruturado com hashes, métricas e trechos de log
- `render-lab/g2/evidencias/screenshots/` — 5 capturas `1280x720` via `F2`
- `render-lab/g2/evidencias/logs/` — 5 `latest.log` + cópias de `oculus.properties` e `BleachGraphicsLab-G2.txt`
- `render-lab/g2/RELATORIO-G2.md` — Este relatório
