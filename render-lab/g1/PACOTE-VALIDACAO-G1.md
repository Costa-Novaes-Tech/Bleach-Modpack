# PACOTE FINAL DE VALIDAÇÃO — FRENTE G / G1
## Preparação para a Segunda Auditoria Independente do Codex

**Data:** 16/11/2026  
**Responsável:** Antigravity (Frente G — Bleach Graphics Pack)  
**Estado:** G0 aprovada · **G1 EM REVISÃO (aguardando 2ª auditoria independente do Codex)** · G2–G8 não autorizadas  
**Página de Correções no Notion:** [Frente G — G1 — Correções e evidências (Antigravity)](https://app.notion.com/p/41a73e568a1c81e9aff6d6870e52be3f)

---

## 1. Estado da Worktree, Branch, HEAD e Git Status

- **Worktree:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab`
- **Branch / Upstream:** `## antigravity/graphics-lab...origin/Feature-Poderes-bankais`
- **HEAD:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e` (`prompt antigravity a quincy qa`)
- **Working Tree:** `?? render-lab/` (zero arquivos rastreados do Bleach Mod modificados; zero commit, push, merge, rebase, reset ou stash).
- **Nota sobre acesso do Codex:** Caso o ambiente do Codex tenha restrição de leitura Git/filesystem sobre esta worktree, os caminhos relativos abaixo identificam todos os artefatos em `render-lab/g1/` para inspeção direta ou transferência em pacote somente leitura, sem mover arquivos para produção.

---

## 2. Lista Exata de Arquivos Alterados e Novos (Caminhos Relativos à Worktree)

### 2.1 Shaders e Código Java (`render-lab/g1/EXERCICIOS-G1/`)
- **Alterados:**
  - `render-lab/g1/EXERCICIOS-G1/shaders/e02_uv_texture.fsh` (linha 22)
  - `render-lab/g1/EXERCICIOS-G1/shaders/e03_color_grading.fsh` (linha 54)
  - `render-lab/g1/EXERCICIOS-G1/shaders/e04_depth_visualize.fsh` (linha 27)
  - `render-lab/g1/EXERCICIOS-G1/shaders/e05_stylized_fog.fsh` (linha 42)
  - `render-lab/g1/EXERCICIOS-G1/shaders/e06_emissive.fsh` (linha 37)
  - `render-lab/g1/EXERCICIOS-G1/shaders/e07_downsample_compare.fsh` (linha 24)
  - `render-lab/g1/EXERCICIOS-G1/src/G1GlslExerciseRunner.java` (Cadeia E07, asserções de pixels e `try/finally`)
- **Novo Shader:**
  - `render-lab/g1/EXERCICIOS-G1/shaders/e07_downsample.fsh`

### 2.2 Documentação e Relatórios (`render-lab/g1/`)
- **Alterados:** `render-lab/g1/CADERNO-GLSL-G1.md`, `render-lab/g1/CATALOGO-PLAYLIST-G1.md`, `render-lab/g1/RELATORIO-FINAL-G1.md`, `render-lab/g1/EXERCICIOS-G1/README.md`
- **Novos:** `render-lab/g1/RELATORIO-CORRECOES-G1.md`, `render-lab/g1/PACOTE-VALIDACAO-G1.md`, `render-lab/g1/evidencias/playlist_youtube_captura_real.png`

### 2.3 Backups, Diffs, Logs e Capturas Preservadas
- **Backups pré-correção:** `render-lab/g1/backups/pre-correcao-p1-20261116/` (`shaders/`, `src/G1GlslExerciseRunner.java`, `outputs/`, `validation_output.log.bak`, `*.md.bak`)
- **Diffs preservados (sem regeneração):**
  - `render-lab/g1/backups/pre-correcao-p1-20261116/shaders_p1_fix.diff` — SHA-256: `B3DA7F93EB2A5BEA7480A521F0A44E8CC1AF9590189EA5F7032930115AFAD2AE` (**corresponde 100%** aos shaders atuais, normalizando CRLF)
  - `render-lab/g1/backups/pre-correcao-p1-20261116/caderno_p1_fix.diff` — SHA-256: `CF2DCF6E2C510C6A7D8867488E4E50C1ACFC6372CE4F93E79BE3FC4EA4B30C1D` (**corresponde 100%** ao `CADERNO-GLSL-G1.md` atual)
  - `render-lab/g1/backups/pre-correcao-p1-20261116/catalogo_p1_fix.diff` — SHA-256: `979322C74EE2F47A9C048A54261FF16DB9108BBAB39AE8300BAB66ED2D8A30F4` (**corresponde 100%** ao `CATALOGO-PLAYLIST-G1.md` atual)
  - `render-lab/g1/backups/pre-correcao-p1-20261116/exercicios_readme_p1_fix.diff` — SHA-256: `CDE55A5B9A6E18FC44DA5C5010079250CB01616DB361652930EC4FA358E5B9CC`
  - `render-lab/g1/backups/pre-correcao-p1-20261116/runner_p1_fix.diff` — SHA-256: `558ED2A102D92EE01DA932549608F9955F1F405CB281A831227F49B0AE713F37` (**Divergência pontual documentada:** após gerar este diff, foi adicionada apenas 1 linha na linha 32 de `G1GlslExerciseRunner.java` — `args.length > 1 ? args[1] : "outputs"` — para gravar no diretório preservado `outputs-p1-20261116/`)
- **Logs:**
  - Anterior (backup): `render-lab/g1/backups/pre-correcao-p1-20261116/validation_output.log.bak` — SHA-256: `29BFEB62BE020BB6649699A1B0D7B3E188DE5737DFBE3C3F58DEA998923DA66B`
  - Novo dedicado: `render-lab/g1/EXERCICIOS-G1/validation_p1_20261116.log` — SHA-256: `0DD949E765CA9EEF74A7493EE9F88DC64D27B12BFF5D7A31313864FCAD7DB76D`
- **Nova rodada de capturas:** `render-lab/g1/EXERCICIOS-G1/outputs-p1-20261116/*.png` (7 PNGs preservados sem sobrescrever o backup).

---

## 3. Mapa dos Quatro P1 para Diffs, Fontes e Evidências

| Item | Onde foi corrigido | Diff / Backup | Fonte que sustenta | Evidência de Validação |
|---|---|---|---|---|
| **P1.1 (`smoothstep`)** | `e02_uv_texture.fsh:22`, `e03_color_grading.fsh:54`, `e04_depth_visualize.fsh:27`, `e05_stylized_fog.fsh:42`, `e06_emissive.fsh:37`, `e07_downsample_compare.fsh:24` | `shaders_p1_fix.diff` + `backups/.../shaders/` | Khronos GLSL 3.30 (`smoothstep.xml`: indefinido se `edge0 >= edge1`) | Varredura estática confirma **0** ocorrências restantes de `edge0 >= edge1` nos shaders (em `e05:31`, `smoothstep(uFogStart, uFogEnd, dist)` tem `3.0 < 24.0`). Todos compilam (`PASS`) e `e02`–`e06` têm `0` pixels alterados (`0,00%`) vs capturas originais. |
| **P1.2 (`E07` downsampling)** | `e07_downsample.fsh` + `G1GlslExerciseRunner.java:166-214` + `CADERNO-GLSL-G1.md` + `EXERCICIOS-G1/README.md` | `runner_p1_fix.diff` + `caderno_p1_fix.diff` + `exercicios_readme_p1_fix.diff` | Khronos FBO / documentação `shaders.properties` | Log registra `SHADER_E07_DOWN.fsh_COMPILE=PASS`, `PROGRAM_E07_DOWN_LINK=PASS` e `E07_EXPLICIT_DOWNSAMPLE_CHAIN=512x512->256x256->128x128_PASS`. Contagens ($2.621.440$ vs $491.520$) declaradas como **teóricas**, nunca benchmark de FPS. |
| **P1.3 (Profundidade)** | `CADERNO-GLSL-G1.md` (Módulo D.3) | `caderno_p1_fix.diff` + `CADERNO-GLSL-G1.md.bak` | `shaders.properties/current/reference/buffers/depthtex/` | Texto atualizado remove "exatamente", define separação axial $\Delta z_{\text{view}}$ no mesmo UV, cita fator $\|\vec{P}_{\text{view}}\|/|z_{\text{view}}|$, múltiplas transparências, refração e marca Oculus 1.8.0 como **NÃO TESTADA**. |
| **P1.4 (Licenças)** | `CATALOGO-PLAYLIST-G1.md` (Seção 1, Vídeo 03) + `CADERNO-GLSL-G1.md` (Parte II) | `catalogo_p1_fix.diff` + `caderno_p1_fix.diff` | Modrinth (`make-your-own-shaders`: **CC0-1.0**); GitHub `timetravelbeard/Minecraft-Shader-Tutorials` (**The Unlicense**); GitHub `shaderLABS/Shadow-Tutorial` (**The Unlicense**) | Licenças separadas por fonte sem generalização cruzada. |

### Detalhamento Técnico do Passe de Redução em `E07`
- **Fonte comum:** FBO `fullSource512Fbo` (`512×512`, `GL_RGBA8`, `GL_LINEAR`, `GL_CLAMP_TO_EDGE`).
- **Ramo Esquerdo (Full-Res):** `runSeparableBlur` direto em `fullSource512Fbo` (`512×512`, 2 passes 5-tap = $2.621.440$ fetches teóricos).
- **Ramo Direito (Reduzido):**
  1. `runDownsamplePass`: `fullSource512Fbo` (`512×512`) $\to$ `down256Fbo` (`256×256`), viewport `256×256`, `uSourceTexelSize = (1/512, 1/512)`, 4-tap box/bilinear (`±0.5 * texelSize`, peso `0.25` cada), $262.144$ fetches teóricos.
  2. `runDownsamplePass`: `down256Fbo` (`256×256`) $\to$ `down128Fbo` (`128×128`), viewport `128×128`, `uSourceTexelSize = (1/256, 1/256)`, 4-tap (`0.25` cada), $65.536$ fetches teóricos.
  3. `runSeparableBlur` em `down128Fbo` (`128×128`, 2 passes 5-tap = $163.840$ fetches teóricos).
- **Comparação na imagem `e07_downsample_blur_compare.png`:** A metade esquerda aplica o blur `512×512` (halo estreito de ~3 px); a metade direita aplica a redução `512->256->128` + blur `128×128` (halo amplo e suave ao redor do símbolo espiritual).

---

## 4. Evidência de Execução e Comparação Visual

- **GPU / Driver Observado pelo Runner:** `GL_VENDOR=Intel`, `GL_RENDERER=Intel(R) Iris(R) Xe Graphics`, `GL_VERSION=3.3.0 - Build 32.0.101.7088`, `GLSL_VERSION=3.30 - Build 32.0.101.7088`.
- **Saída do Runner (`validation_p1_20261116.log`):** 9 programas compilados/linkados (`PASS`), `E07_EXPLICIT_DOWNSAMPLE_CHAIN=512x512->256x256->128x128_PASS`, `PIXEL_ASSERTIONS=PASS (7/7)`, `ALL_G1_EXERCISES_COMPLETED=TRUE`, `GL_RESOURCES_CLEANUP=PASS (programs=9, shaders=18, fbos=9, textures=22, vaos=7, vbos=7)`.
- **Comparação Pixel-a-Pixel (`PngDiff.java` usando `javax.imageio.ImageIO`, comparando `backups/pre-correcao-p1-20261116/outputs/*.png` vs `outputs-p1-20261116/*.png`):**
  - `e01_vertex_fragment.png`: `0 / 262.144 (0,00%)`, `max_ch_diff=0`, `mean_abs_diff=0,0000` (SHA-256 `B29DCAD8...` inalterado)
  - `e02_uv_texture_compare.png`: `0 / 262.144 (0,00%)`, `max_ch_diff=0`, `mean_abs_diff=0,0000` (SHA-256 `65B20963...` inalterado)
  - `e03_color_grading_compare.png`: `0 / 262.144 (0,00%)`, `max_ch_diff=0`, `mean_abs_diff=0,0000` (SHA-256 `365BC490...` inalterado)
  - `e04_depth_linear_vs_raw.png`: `0 / 262.144 (0,00%)`, `max_ch_diff=0`, `mean_abs_diff=0,0000` (SHA-256 `6C3AF8C2...` inalterado)
  - `e05_stylized_fog_compare.png`: `0 / 262.144 (0,00%)`, `max_ch_diff=0`, `mean_abs_diff=0,0000` (SHA-256 `E2FBC65E...` inalterado)
  - `e06_emissive_mask.png`: `0 / 262.144 (0,00%)`, `max_ch_diff=0`, `mean_abs_diff=0,0000` (SHA-256 `E58F60C0...` inalterado)
  - `e07_downsample_blur_compare.png`: `73.982 / 262.144 (28,22%)`, `max_ch_diff=105`, `mean_abs_diff=2,7036` (SHA-256 `F53B2DDA...A51A6` $\to$ `E4C8A226...80B90`), explicada pela introdução dos dois passes explícitos `512×512 -> 256×256 -> 128×128` (`e07_downsample.fsh`) pré-filtrando a máscara antes do blur.

---

## 5. Resumo das Melhorias P2 e Suas Limitações

1. **Asserções de pixels (`G1GlslExerciseRunner.java:261-302`):**
   - `assertGradientImage("E01")` compara apenas 2 pixels (`(32,32)` e `(480,480)`): uma imagem com 2 blocos sólidos diferentes nessas coordenadas ainda passaria sem comprovar gradiente contínuo.
   - `assertSplitComparison("E02".."E07")` verifica o pixel central `(256,256)` (`divR >= 40 || divG >= 180 || divB >= 180`) e se a diferença média de luminância (ou de variação horizontal local em `E02`) entre as metades esquerda/direita com passo de 4 px é `>= 0.05`. **Limitação:** não valida acurácia física de cor, linearidade exata do depth ou raio matemático do blur; imagens com cores invertidas ou distorcidas entre os lados ainda poderiam passar.
2. **Limpeza de recursos OpenGL (`G1GlslExerciseRunner.java:217-230`):**
   - Todos os IDs gerados são rastreados em listas (`PROGRAMS`, `SHADERS`, `FBOS`, `TEXTURES`, `VAOS`, `VBOS`). No bloco `finally`, a limpeza ocorre na ordem: `glDeleteProgram` (9) $\to$ `glDeleteShader` (18) $\to$ `glDeleteFramebuffers` (9) $\to$ `glDeleteTextures` (22) $\to$ `glDeleteVertexArrays` (7) $\to$ `glDeleteBuffers` (7) $\to$ `glfwDestroyWindow` (se `window != 0L`) $\to$ `glfwTerminate()`.
   - **Falha antes do contexto (`glfwCreateWindow == 0L`):** `PROGRAMS..VBOS` estão vazios, `glfwDestroyWindow` é pulado e `glfwTerminate()` é executado normalmente.
   - **Falha de compilação/linkagem parcial:** O shader ou programa que falhou já foi adicionado à lista antes da exceção; o `finally` libera todos os recursos criados até o ponto da falha antes de destruir o contexto.
3. **Playlist:**
   - URL fornecida pelo usuário: `https://www.youtube.com/playlist?list=PLn6IKc7V_f-Elhtj63tkLdhoc2pXJTAYX` (captura preservada em `render-lab/g1/evidencias/playlist_youtube_captura_real.png`, SHA-256 `C32DE204091E592A1252C737A2F53D0E9B1AA4AA444F3BB917FC36B5D8326F2B`).
   - URL citada no projeto do autor (Modrinth): `https://www.youtube.com/playlist?list=PLn6IKc7V_f-EeKXbz5BI44esnKqtMoXfG`.
   - Os dois IDs **não são declarados equivalentes** fora da sessão do navegador (equivalência **NÃO VERIFICADA INDEPENDENTEMENTE**). Apenas os vídeos 1–3 tiveram suas caixas de descrição inspecionadas; os vídeos 4–18 mantêm títulos/IDs/durações da grade da playlist combinados com síntese técnica baseada em Khronos/Iris.

---

## 6. Limitações que Continuam Abertas

- Compatibilidade com o pré-processador e pipeline do **Oculus 1.8.0 + Embeddium 0.3.31** no Minecraft 1.20.1 permanece **NÃO TESTADA** (escopo da G2).
- Benchmarks reais de FPS e frametimes (`p50`/`p95`/`p99`) na Intel Iris Xe permanecem **NÃO EXECUTADOS** (escopo da G3).
- `runner_p1_fix.diff` não inclui a alteração posterior de 1 linha (`args.length > 1 ? args[1] : "outputs"` na linha 32 de `G1GlslExerciseRunner.java`), pois o diff original foi preservado sem regeneração.

---

## 7. Link no Notion e Solicitação de Auditoria

- **Página de Correções no Notion:** [Frente G — G1 — Correções e evidências (Antigravity)](https://app.notion.com/p/41a73e568a1c81e9aff6d6870e52be3f)
- **Solicitação:** Encaminho este pacote para a **segunda auditoria independente (somente leitura) do Codex**. A G1 permanece em revisão; a G2 não foi iniciada nem autorizada.
