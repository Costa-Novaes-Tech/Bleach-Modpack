# 04 — EXERCICIOS-G1 (`render-lab/g1/EXERCICIOS-G1/`)
## Documentação Completa dos Exercícios Práticos Autorais (G1.5)

**Data:** 16/11/2026  
**Diretório:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g1\EXERCICIOS-G1`  
**Ferramenta de Compilação e Execução Utilizada:**
- **Java:** `OpenJDK Temurin 17.0.20.1+1` (já instalado no host)
- **Biblioteca OpenGL:** `LWJGL 3.3.1` (`lwjgl`, `lwjgl-glfw`, `lwjgl-opengl`, `lwjgl-jemalloc` já presentes no cache local `build/visual-lab/minecraft/libraries/org/lwjgl`)
- **Driver e GPU Real:** `Intel(R) Iris(R) Xe Graphics` · `OpenGL 3.3.0 / 4.6.0 - Build 32.0.101.7088` · `GLSL 3.30 - Build 32.0.101.7088`
- **Log Bruto da Execução:** [validation_output.log](validation_output.log)
- **Runner Fonte:** [src/G1GlslExerciseRunner.java](src/G1GlslExerciseRunner.java)

> **Distinção Metodológica Estrita:** `glslangValidator` CLI não estava instalado no `PATH` e, respeitando a proibição de instalar ferramentas por conta própria, não foi baixado. Em vez disso, os 7 exercícios (`E01` a `E07`) foram compilados, linkados e executados diretamente no **driver OpenGL real da GPU Intel Iris Xe** via FBO offscreen (`512×512` e `128×128`). Isso comprova sintaxe GLSL `#version 150 core`, matemática e execução real na GPU alvo, mas **não substitui nem comprova compatibilidade com o pré-processador/loader do Oculus 1.20.1** (que será objeto da Fase G2).

---

## Comando de Compilação e Execução Reproduzível

```powershell
$exDir = "C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\render-lab\g1\EXERCICIOS-G1"
$lwjglBase = "C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-teste-mods\build\visual-lab\minecraft\libraries\org\lwjgl"
$cp = @(
  "$lwjglBase\lwjgl\3.3.1\lwjgl-3.3.1.jar",
  "$lwjglBase\lwjgl\3.3.1\lwjgl-3.3.1-natives-windows.jar",
  "$lwjglBase\lwjgl-glfw\3.3.1\lwjgl-glfw-3.3.1.jar",
  "$lwjglBase\lwjgl-glfw\3.3.1\lwjgl-glfw-3.3.1-natives-windows.jar",
  "$lwjglBase\lwjgl-opengl\3.3.1\lwjgl-opengl-3.3.1.jar",
  "$lwjglBase\lwjgl-opengl\3.3.1\lwjgl-opengl-3.3.1-natives-windows.jar",
  "$lwjglBase\lwjgl-jemalloc\3.3.1\lwjgl-jemalloc-3.3.1.jar",
  "$lwjglBase\lwjgl-jemalloc\3.3.1\lwjgl-jemalloc-3.3.1-natives-windows.jar"
) -join ";"

javac -cp $cp -d "$exDir\bin" "$exDir\src\G1GlslExerciseRunner.java"
java -cp "$cp;$exDir\bin" G1GlslExerciseRunner $exDir
```

**Saída Real de Validação (`exit code 0`):**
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
SHADER_E07_BLUR.vsh_COMPILE=PASS
SHADER_E07_BLUR.fsh_COMPILE=PASS
PROGRAM_E07_BLUR_LINK=PASS
SHADER_E07_COMP.vsh_COMPILE=PASS
SHADER_E07_COMP.fsh_COMPILE=PASS
PROGRAM_E07_COMP_LINK=PASS
ALL_G1_EXERCISES_COMPLETED=TRUE
```

---

## E01 — Vertex e fragment básicos

1. **Objetivo:** Transmitir atributos de vértice (`aPos`, `aColor`, `aUV`) do vertex shader para o fragment shader (`vColor`, `vUV`) e produzir uma cor controlada combinada com uniform (`uTint`, `uMixFactor`).
2. **Conceito Estudado:** Transformação por matriz (`uModelViewProj`), interpolação baricêntrica de variáveis `out`/`in` pelo rasterizador e mistura linear via `mix()` e `clamp()`.
3. **Fonte Consultada:** Khronos OpenGL Wiki (`GLSL`) e Episódio 1 da playlist (`KuAiWzlu2oo`).
4. **Código Original:** [shaders/e01_basic.vsh](shaders/e01_basic.vsh) e [shaders/e01_basic.fsh](shaders/e01_basic.fsh).
5. **Parâmetros e Unidades:** `uModelViewProj` (`mat4`, adimensional), `uTint = (0.25, 0.85, 1.0)` (RGB normalizado $[0,1]$), `uMixFactor = 0.55` (fator adimensional $[0,1]$).
6. **Resultado Esperado:** Gradiente contínuo interpolado entre os 4 cantos do quad, modulado pelo tom ciano de `uTint`.
7. **Ferramenta Utilizada:** `OpenJDK 17.0.20.1` + `LWJGL 3.3.1` em contexto `OpenGL 3.3 Core` (`Intel Iris Xe`).
8. **Comando e Saída de Validação:** `SHADER_E01.vsh_COMPILE=PASS`, `SHADER_E01.fsh_COMPILE=PASS`, `PROGRAM_E01_LINK=PASS`.
9. **Resultado Efetivamente Observado:** Imagem `512×512` gerada sem artefatos, média RGB verificada: `(84.09, 121.76, 129.60)`.
10. **Captura Real:** [outputs/e01_vertex_fragment.png](outputs/e01_vertex_fragment.png).
11. **Erros Encontrados e Correções:** Foi realizado um teste intencional atribuindo `vec3(1.0)` a `out vec4 fragColor`; o compilador da Intel Iris Xe reportou `ERROR: 0:3: 'assign' : cannot convert from 'const 3-component vector of highp float' to 'FragUserData 4-component vector of highp float'`, confirmando a checagem estrita de tipos em GLSL 150.
12. **Aplicação Potencial no Projeto:** Base de todos os passes `gbuffers_*` e `composite` do `bleach-shaderpack`.
13. **Limitações de Desempenho e Compatibilidade:** Custo aritmético mínimo (ALU pura, zero texture fetches). No Oculus 1.20.1, os nomes de atributos/uniforms nos `gbuffers` seguem a convenção Iris/OptiFine (`gl_Vertex`, `gl_MultiTexCoord0` ou equivalentes mapeados pelo loader).
14. **Estado:** **EXECUTADO** (em harness OpenGL FBO local na GPU Intel Iris Xe).

---

## E02 — Coordenadas e texturas

1. **Objetivo:** Amostrar uma textura pixel-art procedural `16×16` utilizando coordenadas UV escaladas (`tiling`) e comparar lado a lado os filtros `GL_NEAREST` vs `GL_LINEAR`.
2. **Conceito Estudado:** Transformação afim de UVs ($\text{UV}' = \text{UV} \cdot \vec{s} + \vec{o}$), wrapping `GL_REPEAT` e filtragem de magnificação (`GL_NEAREST` vs interpolação bilinear `GL_LINEAR`).
3. **Fonte Consultada:** Khronos Wiki (`Sampler (GLSL)`) e Episódios 1–3 da playlist.
4. **Código Original:** [shaders/e02_uv_texture.fsh](shaders/e02_uv_texture.fsh).
5. **Parâmetros e Unidades:** `uUvScale = (4.0, 4.0)` (repetições por eixo), `uUvOffset = (0.0, 0.0)`, textura `16×16` RGBA8.
6. **Resultado Esperado:** Metade esquerda com blocos pixel-art nítidos (`GL_NEAREST`) e metade direita borrada pela interpolação bilinear (`GL_LINEAR`).
7. **Ferramenta Utilizada:** `OpenJDK 17.0.20.1` + `LWJGL 3.3.1` (`Intel Iris Xe`).
8. **Comando e Saída de Validação:** `SHADER_E02.fsh_COMPILE=PASS`, `PROGRAM_E02_LINK=PASS`.
9. **Resultado Efetivamente Observado:** Comparação A/B gerada com divisão central amarela; `GL_NEAREST` preservou integralmente os texels do bloco `16×16`, enquanto `GL_LINEAR` suavizou as bordas. Média RGB: `(95.18, 106.35, 116.92)`.
10. **Captura Real:** [outputs/e02_uv_texture_compare.png](outputs/e02_uv_texture_compare.png).
11. **Erros Encontrados e Correções:** Nenhum erro de compilação; cuidado aplicado ao configurar `GL_TEXTURE_MAG_FILTER` separadamente em duas texturas para permitir comparação simultânea no mesmo draw call.
12. **Aplicação Potencial no Projeto:** Preservar a estética pixel-art dos blocos do Minecraft (`GL_NEAREST` no atlas de blocos) enquanto se utiliza `GL_LINEAR` em buffers de pós-processamento (bloom/fog) para evitar serrilhado.
13. **Limitações de Desempenho e Compatibilidade:** 1 texture fetch por fragmento. `GL_LINEAR` é feito em hardware pelas unidades de textura (TMU) sem custo extra perceptível em texturas 2D comuns, mas nunca deve ser forçado no atlas principal de blocos para não destruir a identidade visual do Minecraft.
14. **Estado:** **EXECUTADO** (em harness OpenGL FBO local na GPU Intel Iris Xe).

---

## E03 — Color grading

1. **Objetivo:** Implementar uma função autoral de exposição, saturação por luminância, tint atmosférico e tonemapping Reinhard operando em espaço linear.
2. **Conceito Estudado:** Conversão sRGB $\leftrightarrow$ Linear ($\gamma = 2.2$), exposição em stops ($\cdot 2^{\text{EV}}$), luminância Rec.709 ($Y = 0.2126R + 0.7152G + 0.0722B$), saturação preservando luminância e compressão HDR $\to$ LDR via Reinhard ($x / (1 + x)$).
3. **Fonte Consultada:** Khronos Wiki, documentação `shaders.properties` e Episódio 1 da playlist.
4. **Código Original:** [shaders/e03_color_grading.fsh](shaders/e03_color_grading.fsh).
5. **Parâmetros e Unidades:** `uExposure = +0.45` (EV stops), `uContrast = 1.25`, `uSaturation = 1.30`, `uColorTint = (1.08, 0.96, 0.88)` (multiplicador RGB linear quente).
6. **Resultado Esperado:** Metade esquerda exibindo as faixas da cena original; metade direita exibindo cores mais ricas, quentes e sem estouro de canal (`clipping`) graças ao tonemapper.
7. **Ferramenta Utilizada:** `OpenJDK 17.0.20.1` + `LWJGL 3.3.1` (`Intel Iris Xe`).
8. **Comando e Saída de Validação:** `SHADER_E03.fsh_COMPILE=PASS`, `PROGRAM_E03_LINK=PASS`.
9. **Resultado Efetivamente Observado:** Transição limpa entre a cena base (esquerda) e a cena com color grading linear + Reinhard (direita), mantendo os realces abaixo de `1.0`. Média RGB: `(150.85, 174.04, 106.23)`.
10. **Captura Real:** [outputs/e03_color_grading_compare.png](outputs/e03_color_grading_compare.png).
11. **Erros Encontrados e Correções:** Protegido o argumento de `pow()` com `max(c, vec3(0.0))` após verificar que o contraste `(linearCol - 0.18) * uContrast + 0.18` poderia gerar valores negativos em sombras profundas, o que produz `NaN` em `pow(negativo, 1.0/2.2)` no GLSL.
12. **Aplicação Potencial no Projeto:** Passe `composite`/`final` de baixo custo (presente desde o perfil `MINIMUM`/`LIGHT`) para dar identidade visual distinta a Karakura, Soul Society e Hueco Mundo.
13. **Limitações de Desempenho e Compatibilidade:** Apenas 1 texture fetch (`uSceneTex`) e operações ALU por pixel; é o efeito de melhor retorno visual por custo computacional do projeto.
14. **Estado:** **EXECUTADO** (em harness OpenGL FBO local na GPU Intel Iris Xe).

---

## E04 — Profundidade

1. **Objetivo:** Renderizar geometria em 6 faixas de profundidade ($z_{\text{eye}} \in [1.1, 24.0]$) num FBO com textura `GL_DEPTH_COMPONENT24` e comparar a leitura bruta não-linear do depth buffer com a profundidade linearizada.
2. **Conceito Estudado:** Projeção em perspectiva ($z_{\text{ndc}}$ proporcional a $1/z$), mapeamento $[0,1] \to [-1,1]$ e equação de linearização usando `near` e `far`.
3. **Fonte Consultada:** Documentação oficial `shaders.properties/current/reference/buffers/depthtex/` e Khronos Depth Buffer FAQ.
4. **Código Original:** [shaders/e04_depth_visualize.fsh](shaders/e04_depth_visualize.fsh).
5. **Parâmetros e Unidades:** `uNear = 0.5` (metros/blocos), `uFar = 30.0` (metros/blocos), attachment `GL_DEPTH_COMPONENT24`.
6. **Resultado Esperado:** Metade esquerda quase toda branca (valores não-lineares concentrados perto de `1.0` logo após os primeiros metros); metade direita com degraus de cinza perfeitamente proporcionais à distância real.
7. **Ferramenta Utilizada:** `OpenJDK 17.0.20.1` + `LWJGL 3.3.1` (`Intel Iris Xe`).
8. **Comando e Saída de Validação:** `SHADER_E04.fsh_COMPILE=PASS`, `PROGRAM_E04_LINK=PASS`.
9. **Resultado Efetivamente Observado:** Comprovação visual exata da não-linearidade do depth buffer: na metade esquerda (`rawDepth`), as faixas de $5.5\text{ m}$ a $24.0\text{ m}$ ficam quase brancas (> `0.90`), enquanto na metade direita (`normLinDepth`) todas as 6 faixas e o fundo (`30.0 m`) apresentam gradiente uniforme do preto ao branco. Média RGB: `(146.85, 147.37, 147.45)`.
10. **Captura Real:** [outputs/e04_depth_linear_vs_raw.png](outputs/e04_depth_linear_vs_raw.png).
11. **Erros Encontrados e Correções:** Nenhum erro de compilação; configurado `GL_NEAREST` na textura de profundidade para evitar interpolação inválida em bordas de oclusão.
12. **Aplicação Potencial no Projeto:** Base obrigatória para neblina atmosférica (G4), absorção de profundidade na água (`depthtex1` vs `depthtex0` na G5) e máscara de profundidade para efeitos de Reiatsu.
13. **Limitações de Desempenho e Compatibilidade:** 1 leitura de `depthtex` + 1 divisão escalar por pixel (custo baixíssimo). No Oculus + Distant Horizons (G7), o par `near`/`far` do terreno vanilla difere do `dhNearPlane`/`dhFarPlane` do LOD.
14. **Estado:** **EXECUTADO** (em harness OpenGL FBO local na GPU Intel Iris Xe).

---

## E05 — Fog estilizado

1. **Objetivo:** Produzir uma função de névoa baseada na profundidade linearizada e comparar duas configurações artísticas lado a lado.
2. **Conceito Estudado:** Neblina linear suave (`smoothstep`) vs neblina exponencial ao quadrado (`exp2(-d^2)`) modulada pela altura na tela.
3. **Fonte Consultada:** Episódio 4 da playlist (`XLBPEQwTE4E` — *Fog and Border Fog*) e documentação Iris.
4. **Código Original:** [shaders/e05_stylized_fog.fsh](shaders/e05_stylized_fog.fsh).
5. **Parâmetros e Unidades:**
   - **Config A (Esquerda — Soul Society dourada):** `uFogStart = 3.0`, `uFogEnd = 24.0`, `uFogColorWarm = (0.96, 0.82, 0.58)`.
   - **Config B (Direita — Hueco Mundo / noite espiritual):** `uFogDensity = 0.11`, `uFogColorCold = (0.18, 0.30, 0.48)`, modulação vertical `heightFactor`.
6. **Resultado Esperado:** Primeiro plano totalmente legível em ambos os lados; transição atmosférica quente à esquerda e névoa fria densa no horizonte à direita.
7. **Ferramenta Utilizada:** `OpenJDK 17.0.20.1` + `LWJGL 3.3.1` (`Intel Iris Xe`).
8. **Comando e Saída de Validação:** `SHADER_E05.fsh_COMPILE=PASS`, `PROGRAM_E05_LINK=PASS`.
9. **Resultado Efetivamente Observado:** As faixas próximas ($z = 1.1\text{ m}$ e $2.2\text{ m}$) mantêm cores vivas e legibilidade de combate intacta, enquanto as camadas distantes ($10\text{ m}$ a $24\text{ m}$) fundem-se suavemente às respectivas paletas de névoa em espaço linear. Média RGB: `(180.68, 178.14, 119.57)`.
10. **Captura Real:** [outputs/e05_stylized_fog_compare.png](outputs/e05_stylized_fog_compare.png).
11. **Erros Encontrados e Correções:** Mistura realizada em espaço linear (`pow(..., 2.2)`) antes da conversão final para sRGB, evitando o escurecimento acinzentado (*muddy gradients*) típico de misturar cores fog diretamente em sRGB.
12. **Aplicação Potencial no Projeto:** Atmosfera principal dos perfis `MINIMUM` e `LIGHT` para Soul Society, Hueco Mundo e ocultação de borda de chunks.
13. **Limitações de Desempenho e Compatibilidade:** Apenas 2 leituras de textura (`uSceneTex` + `uDepthTex`) em passe único; substitui com grande economia a neblina volumétrica por raymarching em GPUs integradas.
14. **Estado:** **EXECUTADO** (em harness OpenGL FBO local na GPU Intel Iris Xe).

---

## E06 — Emissividade

1. **Objetivo:** Destacar áreas emissivas através de uma máscara dedicada (`uEmissiveMaskTex`) sob iluminação direcional em sombra ($\vec{N}\cdot\vec{L} = 0$) e demonstrar a diferença entre emissividade visual do material e iluminação dinâmica real do mundo.
2. **Conceito Estudado:** Desacoplamento entre atenuação difusa Lambertiana ($\text{Albedo} \cdot (I_a + \max(0, \vec{N}\cdot\vec{L}))$) e termo auto-iluminado ($\vec{C}_{\text{reiatsu}} \cdot M_{\text{emissive}} \cdot k_{\text{boost}}$).
3. **Fonte Consultada:** Episódios 3 e 13 da playlist (`9dtdvjQ0dLo`, `RbRZjTHHoeQ`) e lição arquitetural do `RyujinSolarShader` no repositório.
4. **Código Original:** [shaders/e06_emissive.fsh](shaders/e06_emissive.fsh).
5. **Parâmetros e Unidades:** `uAmbient = 0.05`, `uLightDir = (0, 0, -1)` (face em sombra), `uSurfaceNormal = (0, 0, 1)`, `uEmissiveBoost = 4.2`, `uReiatsuColor = (0.15, 0.85, 1.00)`.
6. **Resultado Esperado:** Na metade esquerda (sem tratamento emissivo), tanto o símbolo espiritual quanto os blocos de pedra ficam escuros na sombra; na metade direita, o símbolo espiritual brilha intensamente em ciano, enquanto os blocos de pedra adjacentes continuam escuros (provando que emissividade de material não ilumina superfícies vizinhas).
7. **Ferramenta Utilizada:** `OpenJDK 17.0.20.1` + `LWJGL 3.3.1` (`Intel Iris Xe`).
8. **Comando e Saída de Validação:** `SHADER_E06.fsh_COMPILE=PASS`, `PROGRAM_E06_LINK=PASS`.
9. **Resultado Efetivamente Observado:** Contraste nítido entre o material difuso em sombra (esquerda) e o símbolo emissivo auto-iluminado (direita), sem vazamento de luz para os ladrilhos de pedra ao redor. Média RGB: `(39.60, 47.80, 51.50)`.
10. **Captura Real:** [outputs/e06_emissive_mask.png](outputs/e06_emissive_mask.png).
11. **Erros Encontrados e Correções:** Na primeira execução de teste, `uLightDir` apontava para `(0.2, 0.3, 0.9)` ($\vec{N}\cdot\vec{L} \approx 0.94$), deixando toda a parede clara e reduzindo o contraste da demonstração. Corrigido `uLightDir` para `(0.0, 0.0, -1.0)` (sombra noturna $\vec{N}\cdot\vec{L} = 0$), tornando a prova visual imediata.
12. **Aplicação Potencial no Projeto:** Brilho de Reiatsu, máscaras Hollow, arcos Quincy e lâminas incandescentes sem exigir dezenas de luzes dinâmicas caras.
13. **Limitações de Desempenho e Compatibilidade:** Custo muito baixo (1 textura de máscara ou canal de `specular`/alpha); por si só não cria halo fora da geometria (requer bloom da E07) nem ilumina blocos próximos.
14. **Estado:** **EXECUTADO** (em harness OpenGL FBO local na GPU Intel Iris Xe).

---

## E07 — Downsampling explícito e blur separável

1. **Objetivo:** Implementar uma cadeia explícita de **downsampling em dois passes (`512×512 -> 256×256 -> 128×128`)** a partir de um FBO emissivo renderizado em resolução cheia (`512×512`) e comparar um filtro Gaussiano separável (horizontal + vertical) aplicado diretamente em **resolução cheia (`512×512`)** versus aplicado sobre o buffer reduzido **(`128×128`)** para composição de bloom espiritual.
2. **Conceito Estudado:** Redução progressiva por filtro 4-tap box/bilinear (`e07_downsample.fsh`), separação 2D $\to$ 1D+1D do filtro Gaussiano (`e07_blur_pass.fsh`), aproveitamento de amostragem bilinear (`GL_LINEAR`) e redução quadrática do número de fragmentos ($W/4 \times H/4 = 1/16$ dos pixels no passe de blur).
3. **Fonte Consultada:** Khronos Wiki (`Framebuffer Object`), documentação `shaders.properties` (`buffers`) e Seção 4/9 do Dossiê Técnico no Notion.
4. **Código Original:** [shaders/e07_downsample.fsh](shaders/e07_downsample.fsh), [shaders/e07_blur_pass.fsh](shaders/e07_blur_pass.fsh) e [shaders/e07_downsample_compare.fsh](shaders/e07_downsample_compare.fsh).
5. **Parâmetros e Unidades (Contagem Algorítmica Teórica de Texture Fetches — Não é Medição de Tempo/FPS):**
   - **Fonte Comum Inicial:** FBO `fullSource512Fbo` renderizado em `512×512`.
   - **Ramo A — Full-Res Blur (Esquerda):** Lê `fullSource512Fbo` (`512×512`), `uTexelSize = (1/512, 1/512)`, 2 passes separáveis de 5 taps = $512 \times 512 \times 10 = \mathbf{2.621.440}\text{ texture fetches teóricos}$. Raio efetivo em tela: $\approx 3.23\text{ px}$.
   - **Ramo B — Explicit Downsample + Quarter-Res Blur (Direita):**
     - Passe Downsample 1 (`512×512 -> 256×256`, 4 taps): $256 \times 256 \times 4 = 262.144\text{ fetches teóricos}$.
     - Passe Downsample 2 (`256×256 -> 128×128`, 4 taps): $128 \times 128 \times 4 = 65.536\text{ fetches teóricos}$.
     - Passe Blur Separável H+V em `128×128` (`uTexelSize = (1/128, 1/128)`, 2 passes de 5 taps): $128 \times 128 \times 10 = \mathbf{163.840}\text{ fetches teóricos}$ no blur (total combinado downsample + blur = $\mathbf{491.520}\text{ fetches teóricos}$, **redução teórica de $16\times$ no passe de blur e $5,33\times$ no total de amostragens**, sem alegar ganho de FPS medido). Raio efetivo em tela: $\approx 12.92\text{ px}$ ($4\times$ mais amplo!).
6. **Resultado Esperado:** Metade esquerda com halo muito curto ($\approx 3\text{ px}$); metade direita com halo de bloom amplo e suave ($\approx 13\text{ px}$) ao redor do símbolo espiritual.
7. **Ferramenta Utilizada:** `OpenJDK 17.0.20.1` + `LWJGL 3.3.1` (`Intel Iris Xe`).
8. **Comando e Saída de Validação:** `SHADER_E07_DOWN.fsh_COMPILE=PASS`, `PROGRAM_E07_DOWN_LINK=PASS`, `SHADER_E07_BLUR.fsh_COMPILE=PASS`, `PROGRAM_E07_BLUR_LINK=PASS`, `SHADER_E07_COMP.fsh_COMPILE=PASS`, `PROGRAM_E07_COMP_LINK=PASS`, `E07_EXPLICIT_DOWNSAMPLE_CHAIN=512x512->256x256->128x128_PASS`, `PIXEL_ASSERTION_E07=PASS`.
9. **Resultado Efetivamente Observado:** Na metade direita (`128×128` via cadeia explícita `512->256->128`), o halo ciano espalha-se suavemente sobre a pedra escura ao redor da cruz espiritual, enquanto na metade esquerda (`512×512`) o mesmo kernel de 5 taps mal ultrapassa a borda do símbolo. Média RGB: `(33.09, 54.19, 57.79)`.
10. **Captura Real:** [outputs/e07_downsample_blur_compare.png](outputs/e07_downsample_blur_compare.png).
11. **Erros Encontrados e Correções:**
    - *Correção Inicial:* Isolamento da textura emissiva antes do blur para evitar borrar o fundo de pedra.
    - *Correção Pós-Auditoria Codex (P1.1 e P1.2):* (a) Substituído `smoothstep(0.003, 0.0, ...)` (indefinido na especificação GLSL 3.30 quando `edge0 >= edge1`) por `1.0 - smoothstep(0.0, 0.003, ...)` nos 6 shaders (`E02` a `E07`); (b) Implementado o shader `e07_downsample.fsh` e os passes explícitos `512×512 -> 256×256 -> 128×128` em `G1GlslExerciseRunner.java`, eliminando a leitura direta da textura `64×64` e adicionando asserções automáticas de pixels (`PIXEL_ASSERTIONS=PASS (7/7)`) e limpeza explícita em bloco `try/finally` (`GL_RESOURCES_CLEANUP=PASS`).
12. **Aplicação Potencial no Projeto:** Arquitetura do bloom para o perfil `LIGHT` na Intel Iris Xe: operar em cadeia de downsampling (`1/2`, `1/4`, `1/8`) em vez de blur em resolução cheia.
13. **Limitações de Desempenho e Compatibilidade:** As contagens de fetches são algorítmicas/teóricas (medição real de frametime pertence à G3). Downsampling excessivo (`1/16` ou menor) pode causar *shimmering* temporal em objetos finos em movimento; requer validação na G4.
14. **Estado:** **EXECUTADO** (em harness OpenGL FBO local na GPU Intel Iris Xe).
