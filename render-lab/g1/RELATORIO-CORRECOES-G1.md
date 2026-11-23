# RELATORIO-CORRECOES-G1.md
## Relatório de Correções Pós-Auditoria Independente do Codex — Fase G1 (Frente G)

**Autor:** Antigravity (Frente G — Bleach Graphics Pack)  
**Data:** 16/11/2026  
**Fase e Status:** **G1 — EM REVISÃO (Correções P1 e melhorias P2 concluídas; aguardando 2ª auditoria do Codex e aprovação do usuário)**  
**Worktree e Branch:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab` · Branch `antigravity/graphics-lab` · HEAD `662239f1e08cdc7f838b32941daaa7f9d2b6687e`  
**Referências no Notion:**
- Protocolo G/F: `https://app.notion.com/p/41a73e568a1c8177bc22e160640d0415`
- Parecer do Codex (Preservado Intacto): `https://app.notion.com/p/41a73e568a1c819588e6ebe8d2909c3b`
- Dossiê Canônico: `https://app.notion.com/p/41973e568a1c8132b7fcdbeb29da3587`
- Caderno GLSL G1: `https://app.notion.com/p/41a73e568a1c817ca932ec181fd42f71`
- Catálogo da Playlist G1: `https://app.notion.com/p/41a73e568a1c8144bea8ce6079ebc8d4`

---

## 1. Resumo das Correções Executadas (4 Itens P1 + Melhorias P2)

### P1.1 — Correção dos 6 usos indefinidos de `smoothstep(edge0, edge1, x)` com `edge0 >= edge1`
- **Problema apontado pelo Codex:** A especificação Khronos GLSL 3.30 define que `smoothstep(edge0, edge1, x)` possui comportamento indefinido quando `edge0 >= edge1` (`https://github.com/KhronosGroup/OpenGL-Refpages/blob/main/gl4/smoothstep.xml`). Os divisores centrais de `E02` a `E07` usavam `smoothstep(0.003, 0.0, abs(vUV.x - 0.5))`.
- **Correção aplicada:** Substituídas todas as 6 ocorrências por `1.0 - smoothstep(0.0, 0.003, abs(vUV.x - 0.5))` (`edge0 = 0.0 < edge1 = 0.003`):
  1. `render-lab/g1/EXERCICIOS-G1/shaders/e02_uv_texture.fsh` (linha 22)
  2. `render-lab/g1/EXERCICIOS-G1/shaders/e03_color_grading.fsh` (linha 54)
  3. `render-lab/g1/EXERCICIOS-G1/shaders/e04_depth_visualize.fsh` (linha 27)
  4. `render-lab/g1/EXERCICIOS-G1/shaders/e05_stylized_fog.fsh` (linha 42)
  5. `render-lab/g1/EXERCICIOS-G1/shaders/e06_emissive.fsh` (linha 37)
  6. `render-lab/g1/EXERCICIOS-G1/shaders/e07_downsample_compare.fsh` (linha 24)
- **Diff arquivado:** `render-lab/g1/backups/pre-correcao-p1-20261116/shaders_p1_fix.diff`

### P1.2 — Implementação de cadeia explícita de downsampling em `E07` e qualificação das contagens teóricas
- **Problema apontado pelo Codex:** Em `G1GlslExerciseRunner.java`, os alvos de blur `512×512` e `128×128` liam diretamente a mesma textura de máscara `64×64` (`albedoAndMask[1]`), sem executar um passe de redução a partir de uma fonte `512×512`; além disso, os números de texture fetches deviam ser explicitados como contagem teórica e não medição de desempenho.
- **Correção aplicada:**
  1. Criado o shader `render-lab/g1/EXERCICIOS-G1/shaders/e07_downsample.fsh` (filtro 4-tap box/bilinear explícito nos centros de sub-texel).
  2. Em `G1GlslExerciseRunner.java`, a máscara emissiva é primeiro materializada num FBO de resolução cheia `512×512` (`fullSource512Fbo`). O Ramo A (esquerda) executa o blur separável diretamente sobre `fullSource512Fbo` (`512×512`), enquanto o Ramo B (direita) executa **dois passes explícitos de downsampling** (`512×512 -> 256×256` em `down256Fbo` e `256×256 -> 128×128` em `down128Fbo`) antes do blur separável em `128×128`.
  3. Explicitado em `CADERNO-GLSL-G1.md` e `EXERCICIOS-G1/README.md` que os valores ($2.621.440$ fetches teóricos no blur `512×512` vs $163.840$ no blur `128×128` + $327.680$ nos 2 passes de downsample = $491.520$ fetches teóricos totais) são **contagens algorítmicas teóricas de amostragem**, e não medições de tempo de execução ou FPS.
- **Diff arquivado:** `render-lab/g1/backups/pre-correcao-p1-20261116/runner_p1_fix.diff`

### P1.3 — Retirada da afirmação "espessura exata de água" em `depthtex1`/`depthtex0`
- **Problema apontado pelo Codex:** `CADERNO-GLSL-G1.md` afirmava que `linearize(depthtex1) - linearize(depthtex0)` fornecia "exatamente a espessura de água atravessada pelo raio de visão".
- **Correção aplicada:** Texto corrigido no Módulo D.3 de `CADERNO-GLSL-G1.md` (e na página correspondente do Notion), explicando que a diferença mede apenas a **separação de profundidade no eixo de visão ($\Delta z_{\text{view}}$)** entre a primeira superfície translúcida (`depthtex0`) e o primeiro fundo opaco (`depthtex1`) no mesmo UV, exigindo correção pelo ângulo do raio ($\|\vec{P}_{\text{view}}\| / |z_{\text{view}}|$), não distinguindo múltiplas transparências empilhadas, falhando sob refração com UVs deslocados e permanecendo **estimativa dependente do loader (NÃO VERIFICADA no Oculus 1.8.0)**.

### P1.4 — Correção das licenças por artefato e fonte
- **Problema apontado pelo Codex:** `CATALOGO-PLAYLIST-G1.md` e `CADERNO-GLSL-G1.md` agrupavam as fontes sob "MIT / Domínio Público".
- **Correção aplicada:** Licenças separadas e corrigidas individualmente em `CADERNO-GLSL-G1.md` e `CATALOGO-PLAYLIST-G1.md`:
  - Projeto Modrinth `https://modrinth.com/shader/make-your-own-shaders`: **CC0-1.0**.
  - Repositório do autor `https://github.com/timetravelbeard/Minecraft-Shader-Tutorials`: **The Unlicense**.
  - Template `https://github.com/shaderLABS/Shadow-Tutorial`: **The Unlicense**.

### Melhorias P2 Incorporadas
1. **Evidência da playlist dentro da worktree e relação entre os dois IDs:** A captura real do navegador foi copiada para `render-lab/g1/evidencias/playlist_youtube_captura_real.png` (`SHA-256: C32DE204091E592A1252C737A2F53D0E9B1AA4AA444F3BB917FC36B5D8326F2B`), e documentada a distinção entre o ID fornecido pelo usuário (`PLn6IKc7V_f-Elhtj63tkLdhoc2pXJTAYX`) e o ID citado no Modrinth (`PLn6IKc7V_f-EeKXbz5BI44esnKqtMoXfG`), marcando a equivalência fora da sessão de navegador como **NÃO VERIFICADA INDEPENDENTEMENTE**.
2. **Asserções automáticas de pixels (`PIXEL_ASSERTIONS=PASS (7/7)`):** Adicionadas verificações programáticas em `G1GlslExerciseRunner.java` comprovando matematicamente a presença da linha divisória central (`x = 256`) e a diferença estatística entre as metades esquerda e direita nas imagens geradas.
3. **Limpeza explícita de recursos OpenGL em `try/finally` (`GL_RESOURCES_CLEANUP=PASS`):** Todos os `9` programas, `18` shaders, `9` FBOs, `22` texturas, `7` VAOs e `7` VBOs são liberados explicitamente antes de encerrar a janela GLFW.

---

## 2. Log Real de Validação Após Correções (`validation_output.log`)

```text
GL_VENDOR=Intel
GL_RENDERER=Intel(R) Iris(R) Xe Graphics
GL_VERSION=3.3.0 - Build 32.0.101.7088
GLSL_VERSION=3.30 - Build 32.0.101.7088
INTENTIONAL_ERROR_TEST=ERROR: 0:3: 'assign' :  cannot convert from 'const 3-component vector of highp float' to 'FragUserData 4-component vector of highp float'
SHADER_E01.vsh_COMPILE=PASS
SHADER_E01.fsh_COMPILE=PASS
PROGRAM_E01_LINK=PASS
SHADER_E02.vsh_COMPILE=PASS
SHADER_E02.fsh_COMPILE=PASS
PROGRAM_E02_LINK=PASS
SHADER_E03.vsh_COMPILE=PASS
SHADER_E03.fsh_COMPILE=PASS
PROGRAM_E03_LINK=PASS
SHADER_E04.vsh_COMPILE=PASS
SHADER_E04.fsh_COMPILE=PASS
PROGRAM_E04_LINK=PASS
SHADER_E05.vsh_COMPILE=PASS
SHADER_E05.fsh_COMPILE=PASS
PROGRAM_E05_LINK=PASS
SHADER_E06.vsh_COMPILE=PASS
SHADER_E06.fsh_COMPILE=PASS
PROGRAM_E06_LINK=PASS
SHADER_E07_DOWN.vsh_COMPILE=PASS
SHADER_E07_DOWN.fsh_COMPILE=PASS
PROGRAM_E07_DOWN_LINK=PASS
SHADER_E07_BLUR.vsh_COMPILE=PASS
SHADER_E07_BLUR.fsh_COMPILE=PASS
PROGRAM_E07_BLUR_LINK=PASS
SHADER_E07_COMP.vsh_COMPILE=PASS
SHADER_E07_COMP.fsh_COMPILE=PASS
PROGRAM_E07_COMP_LINK=PASS
IMAGE_e01_vertex_fragment.png_MEAN_RGB=84,09,121,76,129,60
PIXEL_ASSERTION_E01=PASS
IMAGE_e02_uv_texture_compare.png_MEAN_RGB=95,18,106,35,116,92
PIXEL_ASSERTION_E02=PASS (divider_rgb=199,172,51, diff_metric=6,84)
IMAGE_e03_color_grading_compare.png_MEAN_RGB=150,85,174,04,106,23
PIXEL_ASSERTION_E03=PASS (divider_rgb=240,221,192, diff_metric=84,18)
IMAGE_e04_depth_linear_vs_raw.png_MEAN_RGB=146,85,147,37,147,45
PIXEL_ASSERTION_E04=PASS (divider_rgb=49,183,202, diff_metric=389,60)
IMAGE_e05_stylized_fog_compare.png_MEAN_RGB=180,68,178,14,119,57
PIXEL_ASSERTION_E05=PASS (divider_rgb=241,221,209, diff_metric=73,05)
IMAGE_e06_emissive_mask.png_MEAN_RGB=39,60,47,80,51,50
PIXEL_ASSERTION_E06=PASS (divider_rgb=199,199,200, diff_metric=128,43)
E07_EXPLICIT_DOWNSAMPLE_CHAIN=512x512->256x256->128x128_PASS
IMAGE_e07_downsample_blur_compare.png_MEAN_RGB=33,09,54,19,57,79
PIXEL_ASSERTION_E07=PASS (divider_rgb=199,180,46, diff_metric=6,75)
PIXEL_ASSERTIONS=PASS (7/7)
ALL_G1_EXERCISES_COMPLETED=TRUE
GL_RESOURCES_CLEANUP=PASS (programs=9, shaders=18, fbos=9, textures=22, vaos=7, vbos=7)
```

---

## 3. Comparação Quantitativa e Visual: Imagens Antigas vs Novas (`outputs-p1-20261116/`)

As capturas atualizadas e o log de execução foram gravados em diretório dedicado (`render-lab/g1/EXERCICIOS-G1/outputs-p1-20261116/` e `render-lab/g1/EXERCICIOS-G1/validation_p1_20261116.log`), preservando as capturas e o log anteriores em `backups/pre-correcao-p1-20261116/`.

| Arquivo PNG | SHA-256 Antigo (`pre-correcao-p1`) | SHA-256 Novo (`outputs-p1-20261116`) | Pixels Alterados | Max Diff | Mean Abs Diff | Explicação Visual |
|---|---|---|---|---|---|---|
| `e01_vertex_fragment.png` | `B29DCAD8...795DF6` | `B29DCAD8...795DF6` | `0 / 262.144 (0,00%)` | `0` | `0,0000` | Inalterado (shader sem `smoothstep`). |
| `e02_uv_texture_compare.png` | `65B20963...0694F9` | `65B20963...0694F9` | `0 / 262.144 (0,00%)` | `0` | `0,0000` | `1.0 - smoothstep(0.0, 0.003, ...)` reproduz exatamente o mesmo divisor sem comportamento GLSL indefinido. |
| `e03_color_grading_compare.png` | `365BC490...1CF0B9` | `365BC490...1CF0B9` | `0 / 262.144 (0,00%)` | `0` | `0,0000` | Idêntico pixel a pixel; divisor definido pela especificação. |
| `e04_depth_linear_vs_raw.png` | `6C3AF8C2...AD0313B` | `6C3AF8C2...AD0313B` | `0 / 262.144 (0,00%)` | `0` | `0,0000` | Idêntico pixel a pixel; divisor definido pela especificação. |
| `e05_stylized_fog_compare.png` | `E2FBC65E...8553AD` | `E2FBC65E...8553AD` | `0 / 262.144 (0,00%)` | `0` | `0,0000` | Idêntico pixel a pixel; divisor definido pela especificação. |
| `e06_emissive_mask.png` | `E58F60C0...19172F` | `E58F60C0...19172F` | `0 / 262.144 (0,00%)` | `0` | `0,0000` | Idêntico pixel a pixel; divisor definido pela especificação. |
| `e07_downsample_blur_compare.png` | `F53B2DDA...A51A6` | `E4C8A226...80B90` | `73.982 / 262.144 (28,22%)` | `105` | `2,7036` | **Mudança esperada:** antes o blur lia a textura `64×64` diretamente; agora o ramo direito passa por redução explícita `512×512 -> 256×256 -> 128×128` (`e07_downsample.fsh`, filtro 4-tap `GL_LINEAR`, peso `0.25` cada), pré-suavizando o halo antes do blur separável. |
| `evidencias/playlist_youtube_captura_real.png` | `C32DE204...326F2B` | `C32DE204...326F2B` | — | — | — | Captura original preservada na worktree. |

### Parâmetros Verificados do Passe de Redução (`e07_downsample.fsh`)
- **Dimensões:** `512×512` (`fullSource512Fbo`) $\to$ `256×256` (`down256Fbo`) $\to$ `128×128` (`down128Fbo`).
- **Filtro e Wrapping dos FBOs:** `GL_LINEAR` (`MIN`/`MAG`), `GL_CLAMP_TO_EDGE` (`WRAP_S`/`WRAP_T`).
- **Kernel e Pesos:** 4 amostras (`4-tap box/bilinear`) nos deslocamentos `±0.5 * uSourceTexelSize`, peso uniforme `0.25` por amostra (soma = `1.0`).
- **Amostras por Passe:** Passe 1 (`256×256`): $256 \times 256 \times 4 = 262.144$; Passe 2 (`128×128`): $128 \times 128 \times 4 = 65.536$. *(Contagens algorítmicas teóricas, não benchmark de FPS.)*
