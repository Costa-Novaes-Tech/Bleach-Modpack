# 02 — CADERNO-GLSL-G1.md
## Caderno Técnico de Computação Gráfica, OpenGL, GLSL e Arquitetura de Shaders (G1.2, G1.3 e G1.5)

**Data:** 16/11/2026  
**Projeto:** Bleach Graphics Pack / Bleach Shader Lab (Frente G)  
**Ambiente Verificado:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab` (Branch `antigravity/graphics-lab`, Base `662239f1e08cdc7f838b32941daaa7f9d2b6687e`)  
**Hardware e Driver Alvo:** `Intel(R) Iris(R) Xe Graphics` (`OpenGL 4.6.0 / 3.3.0 Core - Build 32.0.101.7088`, `GLSL 3.30`, `16 GB RAM UMA`, `Intel Core i5-1334U`)  
**Relacionado a:** [RELATORIO-SINCRONIZACAO-G1.md](RELATORIO-SINCRONIZACAO-G1.md) · [CATALOGO-PLAYLIST-G1.md](CATALOGO-PLAYLIST-G1.md) · [EXERCICIOS-G1/README.md](EXERCICIOS-G1/README.md) · [MATRIZ-EFICIENCIA-G1.md](MATRIZ-EFICIENCIA-G1.md) · [RELATORIO-FINAL-G1.md](RELATORIO-FINAL-G1.md)

---

# Parte I — Currículo Técnico de Computação Gráfica (G1.2)

## Módulo A — Pipeline Gráfico

### 1. Relação entre CPU, Driver e GPU
No pipeline de renderização em tempo real do Minecraft Java (OpenGL via LWJGL/Blaze3D/Embeddium/Oculus):
- **CPU (Aplicação Java + Driver OpenGL):** Executa a lógica do mundo, frustum culling de chunks/entidades, construção de malhas (tessellation), ordenação de translúcidos e submissão de estado e comandos de desenho (*draw calls*, bindings de texturas/FBOs e upload de uniforms).
- **Driver OpenGL (`igxelpicd64.dll` na Intel Iris Xe):** Traduz o estado OpenGL e o código-fonte GLSL em bytecode nativo das Execution Units (EUs) da GPU e gerencia alocações na memória compartilhada (UMA). Excesso de trocas de estado (`glBindTexture`, `glBindFramebuffer`, `glUseProgram`) ou excesso de draw calls torna o quadro **CPU-bound**.
- **GPU:** Executa de forma massivamente paralela (SIMD/SIMT) os estágios programáveis (Vertex Shader, Fragment Shader) e de função fixa (Primitive Assembly, Clipping, Rasterização, Teste de Profundidade e Blending).

```mermaid
flowchart LR
    A["CPU: VBO / VAO + Uniforms + Draw Call"] --> B["Vertex Shader (.vsh)"]
    B --> C["Primitive Assembly & Clipping"]
    C --> D["Perspective Divide (Clip -> NDC)"]
    D --> E["Viewport Transform & Rasterizer"]
    E --> F["Early-Z / Interpolação Baricêntrica"]
    F --> G["Fragment Shader (.fsh)"]
    G --> H["Depth Test & Alpha Blending"]
    H --> I["Framebuffer (colortexN / depthtexN)"]
```

### 2. Cadeia de Espaços de Coordenadas e Matrizes de Transformação
Um vértice com posição local $\vec{P}_{\text{obj}} = (x, y, z, 1)^T$ percorre seis sistemas de coordenadas até virar um pixel na tela:

1. **Object Space (Espaço do Objeto/Modelo):** Coordenadas locais relativas ao pivô do bloco, entidade GeckoLib ou quad de partícula.
2. **World Space (Espaço do Mundo / Câmera Relativa):** Aplicada a matriz de modelo $\mathbf{M}_{\text{model}}$ (no Minecraft/Iris frequentemente centrada na câmera `cameraPosition` para evitar perda de precisão `float32` em coordenadas distantes):
   $$\vec{P}_{\text{world}} = \mathbf{M}_{\text{model}} \cdot \vec{P}_{\text{obj}}$$
3. **View / Eye Space (Espaço de Visão):** Aplicada a matriz de visão $\mathbf{M}_{\text{view}}$ (ou combinada `gbufferModelView` / `ModelViewMat`). A câmera está na origem $(0,0,0)$ olhando na direção $-Z$:
   $$\vec{P}_{\text{view}} = \mathbf{M}_{\text{view}} \cdot \vec{P}_{\text{world}} = \mathbf{M}_{MV} \cdot \vec{P}_{\text{obj}}$$
4. **Clip Space (Espaço de Recorte):** Aplicada a matriz de projeção $\mathbf{M}_{\text{proj}}$ (`gbufferProjection` / `ProjMat`), que codifica o campo de visão ($FOV$), aspect ratio ($a = W/H$) e os planos de corte $z_{\text{near}}$ e $z_{\text{far}}$:
   $$\vec{P}_{\text{clip}} = (x_c, y_c, z_c, w_c)^T = \mathbf{M}_{\text{proj}} \cdot \vec{P}_{\text{view}}$$
   Em projeção perspectiva padrão, $w_c = -z_{\text{view}}$. O hardware descarta ou recorta primitivas fora do volume $-w_c \le x_c, y_c, z_c \le +w_c$.
5. **NDC (Normalized Device Coordinates):** O hardware executa a **divisão perspectiva** por $w_c$:
   $$\vec{P}_{\text{ndc}} = \left(\frac{x_c}{w_c}, \frac{y_c}{w_c}, \frac{z_c}{w_c}\right) \in [-1, 1]^3$$
6. **Window / Screen Space (Espaço de Tela):** Mapeia $[-1, 1]^2$ para $[0, W] \times [0, H]$ e $z_{\text{ndc}} \in [-1, 1]$ para `gl_FragCoord.z` $\in [0, 1]$:
   $$x_s = \frac{W}{2}(x_{\text{ndc}} + 1), \quad y_s = \frac{H}{2}(y_{\text{ndc}} + 1), \quad d = \frac{1}{2}(z_{\text{ndc}} + 1)$$

### 3. Transformação de Vetores Normais
Vetores normais $\vec{N}$ representam orientação perpendicular à superfície e não sofrem translação ($w = 0$). Sob escalas não-uniformes, multiplicar $\vec{N}$ diretamente por $\mathbf{M}_{MV}$ distorce a perpendicularidade; deve-se usar a **matriz normal** (inversa transposta da submatriz $3\times 3$):
$$\vec{N}_{\text{view}} = \text{normalize}\left(\left(\mathbf{M}_{MV, 3\times 3}^{-1}\right)^T \cdot \vec{N}_{\text{obj}}\right)$$

### 4. Rasterização e Interpolação com Correção de Perspectiva
Para cada triângulo com vértices $A, B, C$, o rasterizador gera fragmentos nos centros de pixel $(x + 0.5, y + 0.5)$ usando coordenadas baricêntricas $(\lambda_0, \lambda_1, \lambda_2)$ com $\lambda_0 + \lambda_1 + \lambda_2 = 1$. Como a projeção perspectiva não preserva proporções afins em 2D, o hardware interpola linearmente em tela os atributos divididos por $w_c$ e $1/w_c$:
$$f_{\text{frag}} = \frac{\sum_{i=0}^2 \lambda_i \frac{f_i}{w_i}}{\sum_{i=0}^2 \lambda_i \frac{1}{w_i}}$$
Isso evita que texturas (UVs) entortem na diagonal dos blocos ([comprovado em E01 e E02](EXERCICIOS-G1/README.md)).

### 5. Testes de Profundidade e Escrita de Cores
- **Depth Test (`GL_DEPTH_TEST`):** Compara `gl_FragCoord.z` do fragmento atual com o valor já armazenado no depth buffer (`GL_LEQUAL` / `GL_LESS`).
- **Early-Z Optimization:** Se o fragment shader **não** modifica `gl_FragDepth` e não executa `discard` (alpha test), a GPU descarta fragmentos ocultos *antes* de executar o fragment shader. Usar `discard` indiscriminadamente desativa o Early-Z naquele draw call!

---

## Módulo B — Fundamentos de GLSL

### 1. Sintaxe, Tipos e Operações Vetoriais
- **Tipos principais:** `float`, `int`, `bool`, `vec2`, `vec3`, `vec4`, `ivec2..4`, `mat3`, `mat4`, `sampler2D`, `sampler2DShadow`.
- **Swizzling:** Acesso e reordenação livre de componentes até 4 elementos: `col.rgb`, `pos.xy`, `mask.rrr`.
- **Qualificadores de interface:**
  - `attribute` / `varying` (legado `#version 120`).
  - `in` / `out` / `uniform` (`#version 150 core` e `#version 330`).

### 2. Funções Intrínsecas Essenciais e sua Matemática
- `dot(a, b)`: $\sum_i a_i b_i = \|a\|\|b\|\cos\theta$. Base para iluminação difusa ($\vec{N}\cdot\vec{L}$) e cálculo de luminância ($\vec{c}\cdot\vec{w}_{\text{luma}}$).
- `normalize(v)`: $\frac{\vec{v}}{\|\vec{v}\|}$. Obrigatório após interpolação de normais no fragment shader, pois a combinação baricêntrica de vetores unitários tem comprimento $\le 1$.
- `mix(x, y, a)`: $x(1 - a) + y \cdot a$.
- `clamp(x, minVal, maxVal)`: $\min(\max(x, \text{minVal}), \text{maxVal})$.
- `smoothstep(edge0, edge1, x)`: Interpolação polinomial de Hermite $3t^2 - 2t^3$ com $t = \text{clamp}\left(\frac{x - e_0}{e_1 - e_0}, 0, 1\right)$, derivada zero nas extremidades (transições suaves de fog, borda de aura e cel-shading sem serrilhado). **Regra estrita da especificação Khronos GLSL 3.30:** `edge0` deve ser estritamente menor que `edge1` (`edge0 < edge1`), caso contrário o resultado é indefinido pela especificação; para inverter uma rampa suave, deve-se escrever `1.0 - smoothstep(edge0, edge1, x)` com `edge0 < edge1`.

### 3. Pré-processamento vs Condicionais Dinâmicas
- **Pré-processador (`#define`, `#ifdef`, `#if`, `#include`):** Avaliado na compilação do shader. Código dentro de um bloco `#ifdef` inativo é removido do binário da GPU — **custo zero em runtime**.
- **Branching dinâmico (`if (cond)`):** Se `cond` depende de um valor que varia por pixel (ex: textura ou posição), todas as threads de um *subgroup/warp* (8, 16 ou 32 pixels na Intel Iris Xe) que divergirem precisam executar ambos os ramos serialmente (*branch divergence*). Preferir `mix()`, `step()` e `smoothstep()` para seleções curtas ou `#ifdef` para opções de perfil.

### 4. Dialetos GLSL no Ecossistema Minecraft
| Ambiente | Versão GLSL Típica | Características |
|---|---|---|
| **Core Shaders Vanilla / Forge 1.20.1** | `#version 150` | Usa `in`/`out`, `#moj_import <fog.glsl>`, `Sampler0`, `ModelViewMat`, `ProjMat`. |
| **Shaderpacks Iris / Oculus (Legado OptiFine)** | `#version 120` a `#version 330 compatibility` | Permite `gl_Vertex`, `gl_MultiTexCoord0`, `gbufferModelView`, `colortex0..15`, `depthtex0..2` e diretivas `/* DRAWBUFFERS:01 */` ou `/* RENDERTARGETS: 0,1 */`. |

### 5. Erros Comuns de Compilação e Diagnóstico Real
No [Exercício E01](EXERCICIOS-G1/README.md), verificamos no próprio driver da Intel Iris Xe que GLSL **não faz promoção implícita de dimensão vetorial**: atribuir `vec3(1.0)` a `out vec4 fragColor` falha imediatamente com:
`ERROR: 0:3: 'assign' : cannot convert from 'const 3-component vector of highp float' to 'FragUserData 4-component vector of highp float'`.

---

## Módulo C — Cor e Iluminação

### 1. Espaço sRGB vs Espaço Linear e Gamma Correction
Texturas de cor (PNGs do Minecraft) são armazenadas codificadas em **sRGB** (curva não-linear aproximada por $\gamma \approx 2.2$) para aproveitar melhor os 8 bits por canal na faixa escura percebida pelo olho humano. Entretanto, no mundo físico a energia luminosa é **aditiva e linear**.
- **Erro clássico:** Somar luzes, aplicar fog ou fazer blur diretamente sobre valores sRGB escurece os tons médios e altera a saturação.
- **Pipeline fisicamente/visualmente consistente ([implementado em E03, E05 e E06](EXERCICIOS-G1/README.md)):**
  1. Decodificar sRGB $\to$ Linear: $\vec{C}_{\text{lin}} = (\vec{C}_{\text{sRGB}})^{2.2}$
  2. Executar iluminação, exposição ($\cdot 2^{\text{EV}}$), fog, emissividade e bloom em espaço linear.
  3. Aplicar **Tonemapping** (comprimir $[0, \infty) \to [0, 1]$), ex. Reinhard:
     $$\vec{C}_{\text{mapped}} = \frac{\vec{C}_{\text{lin}}}{1.0 + \vec{C}_{\text{lin}}}$$
  4. Codificar Linear $\to$ sRGB na saída final: $\vec{C}_{\text{out}} = (\vec{C}_{\text{mapped}})^{1 / 2.2}$.

### 2. Luminância, Saturação e Color Grading
A sensibilidade humana é maior ao verde, depois ao vermelho e por último ao azul. A luminância linear padrão Rec.709 / sRGB é:
$$Y = 0.2126 R + 0.7152 G + 0.0722 B = \text{dot}(\vec{C}_{\text{lin}}, \vec{w}_{\text{luma}})$$
Para ajustar a saturação $S$ sem alterar o brilho percebido do pixel:
$$\vec{C}_{\text{sat}} = \text{mix}\left(\vec{Y}, \vec{C}_{\text{lin}}, S\right)$$

### 3. Iluminação Difusa, Especular, Fresnel e Emissividade
- **Difusa (Lambert / Toon):** $I_d = \max(0, \vec{N}\cdot\vec{L})$. Em estética anime/Bleach, pode-se suavizar ou quantizar a transição sombra-luz com `smoothstep(-0.05, 0.15, dot(N, L))` para criar sombras limpas sem custo de raytracing.
- **Especular (Blinn-Phong) com vetor Halfway $\vec{H} = \text{normalize}(\vec{L} + \vec{V})$:**
  $$I_s = \left(\max(0, \vec{N}\cdot\vec{H})\right)^{\text{shininess}}$$
- **Fresnel (Aproximação de Schlick):** Reflexo aumenta em ângulos rasantes ($\vec{N}\cdot\vec{V} \to 0$), fundamental para água estilizada e *rim light* de Reiatsu:
  $$F = F_0 + (1 - F_0)\left(1 - \max(0, \vec{N}\cdot\vec{V})\right)^5$$
- **Emissividade vs Iluminação Dinâmica ([comprovado em E06](EXERCICIOS-G1/README.md#e06--emissividade)):** Um pixel emissivo ignora a atenuação por $\vec{N}\cdot\vec{L}$ e soma $\vec{E} = \vec{C}_{\text{reiatsu}} \cdot M \cdot k_{\text{boost}}$, mantendo-se visível na escuridão total, mas **não ilumina blocos adjacentes** a menos que exista um sistema de luzes pontuais ou iluminação global.

---

## Módulo D — Texturas e Buffers

### 1. Filtragem de Texturas (`GL_NEAREST` vs `GL_LINEAR`)
- No Minecraft, o atlas de blocos e entidades tem baixa resolução (`16×16` por face). Deve usar **`GL_NEAREST`** na magnificação para manter os pixels quadrados nítidos ([comprovado em E02](EXERCICIOS-G1/README.md#e02--coordenadas-e-texturas)).
- Já os buffers de tela em pós-processamento (`colortex` em `composite` / bloom) devem usar **`GL_LINEAR`** com `GL_CLAMP_TO_EDGE`, permitindo interpolação suave e amostragem entre texels.

### 2. Framebuffer Objects (FBOs) e Render Targets no Iris/Oculus
Um FBO agrupa *color attachments* (`colortex0..15`) e um *depth attachment*. Em um shaderpack Iris/Oculus:
- `colortex0`: Cor principal da cena.
- `colortex1..3`: Frequentemente usados pelo autor do shaderpack para armazenar normais codificadas, valores de `lmcoord` (luz de bloco/céu), flags de material/emissividade e buffers temporários de bloom.
- Diretiva obrigatória no comentário do fragment shader: `/* RENDERTARGETS: 0,1 */` (ou `/* DRAWBUFFERS:01 */`) indica em quais `colortex` o `gl_FragData[n]` / `out vec4` será escrito. **Importante para performance:** escrever em múltiplos buffers (`MRT`) consome banda de memória proporcional ao número e formato dos buffers ativos; nos perfis `MINIMUM`/`LIGHT`, minimizar o número de render targets simultâneos!

### 3. Os Três Depth Buffers do Iris/Oculus (`depthtex0`, `depthtex1`, `depthtex2`)
Conforme verificado na documentação oficial `shaders.properties/current/reference/buffers/depthtex/`:
- **`depthtex0`:** Contém a profundidade de **toda** a geometria renderizada (opaca + translúcida como água, vidro e partículas).
- **`depthtex1`:** Contém a profundidade **apenas da geometria opaca** (copiado antes do estágio `gbuffers_water` / translúcidos).
- **`depthtex2`:** Exclui tanto a geometria translúcida quanto a mão/item em primeira pessoa (`gbuffers_hand`).
- **Aplicação prática e limites matemáticos:** Em `gbuffers_water` ou `composite`, a diferença `linearize(depthtex1) - linearize(depthtex0)` fornece uma **estimativa em espaço de tela da separação de profundidade no eixo de visão ($\Delta z_{\text{view}}$)** entre a primeira superfície translúcida (`depthtex0`) e o primeiro fundo opaco (`depthtex1`) no mesmo UV. **Não é uma medida física exata da coluna de água**: para aproximar a distância oblíqua ao longo do raio de visão é necessário multiplicar pelo fator de inclinação $\|\vec{P}_{\text{view}}\| / |z_{\text{view}}|$, e mesmo assim a estimativa não distingue múltiplas camadas translúcidas sobrepostas (vidro colorido, partículas ou dupla camada de água em `depthtex0`), falha sob refração forte se os UVs amostrados divergirem e depende da semântica exata de cópia de buffers do loader (**NÃO VERIFICADA no Oculus 1.8.0** até os testes práticos da G2/G5).

### 4. Linearização da Profundidade
O valor $d \in [0, 1]$ lido de `depthtexN` relaciona-se com a profundidade linear $z_{\text{eye}} \in [z_{\text{near}}, z_{\text{far}}]$ de forma hiperbólica ($1/z$). Com $z_{\text{ndc}} = 2d - 1$:
$$z_{\text{linear}} = \frac{2 \cdot z_{\text{near}} \cdot z_{\text{far}}}{z_{\text{far}} + z_{\text{near}} - z_{\text{ndc}} \cdot (z_{\text{far}} - z_{\text{near}})}$$
Sem essa linearização ([demonstrada em E04](EXERCICIOS-G1/README.md#e04--profundidade)), qualquer cálculo de neblina ou absorção d'água colapsa a poucos metros da câmera.

### 5. Transparência, Alpha Blending e Ordem de Renderização
O depth buffer armazena apenas **1 valor de profundidade por pixel**. Por isso:
1. Geometria **opaca** é desenhada primeiro (`gbuffers_terrain`, `gbuffers_entities`) com escrita de profundidade ligada (`glDepthMask(true)`).
2. O passe **`deferred`** calcula iluminação de tela cheia sobre os opacos.
3. Geometria **translúcida** (`gbuffers_water`, partículas) é desenhada depois, ordenada de trás para frente (*back-to-front*), com teste de profundidade ativo (`GL_LEQUAL`) e mistura alfa:
   $$\vec{C}_{\text{out}} = \vec{C}_{\text{src}} \cdot \alpha_{\text{src}} + \vec{C}_{\text{dst}} \cdot (1 - \alpha_{\text{src}})$$

---

## Módulo E — Pós-Processamento e Eficiência

### 1. Matemática do Downsampling e Blur Separável
Um filtro Gaussiano 2D de raio $R$ (janela $(2R+1)\times(2R+1)$) em resolução cheia $W \times H$ exige:
$$N_{\text{2D, full}} = W \cdot H \cdot (2R + 1)^2 \text{ leituras de textura}$$
- **Passo 1 — Separabilidade ($O(K^2) \to O(2K)$):** Como a Gaussiana 2D é o produto de duas Gaussianas 1D ($G(x,y) = G(x)G(y)$), dividimos em 1 passe horizontal + 1 passe vertical: $(2R+1)^2 \to 2(2R+1)$.
- **Passo 2 — Amostragem Linear entre Texels:** Lendo com `GL_LINEAR` em offsets fracionários calculados pelos pesos binomiais, 1 leitura `texture()` busca a média ponderada de 2 texels adjacentes (reduzindo 9 taps para 5 taps).
- **Passo 3 — Downsampling ($W/k \times H/k$):** Reduzindo o FBO de uma fonte `512×512` por passes explícitos de downsampling (`512×512 -> 256×256 -> 128×128`, $k = 4$), o número de pixels no passe de blur cai em $k^2 = 16\times$, enquanto o raio espacial efetivo em tela cresce $4\times$ ([demonstrado em E07](EXERCICIOS-G1/README.md#e07--downsampling-e-blur): contagem teórica de $2.621.440$ texture fetches no blur full-res com halo curto de $\approx 3\text{ px}$ contra $163.840$ fetches no blur `128×128` + $327.680$ fetches nos dois passes explícitos de downsample = $491.520$ fetches teóricos totais com halo amplo de $\approx 13\text{ px}$; trata-se de contagem algorítmica teórica de amostragens, não medição de FPS/tempo de GPU).

---

# Parte II — Pesquisa Dirigida e Fontes Verificadas (G1.3)

| Fonte / Referência | URL Verificada | Licença Exata Verificada | Distinção Geral vs Minecraft/Oculus 1.20.1 |
|---|---|---|---|
| **Khronos OpenGL / GLSL Wiki & Specs** | `https://wikis.khronos.org/opengl/GLSL`<br>`https://wikis.khronos.org/opengl/Framebuffer`<br>`https://github.com/KhronosGroup/OpenGL-Refpages/blob/main/gl4/smoothstep.xml` | Documentação Oficial Khronos | Define a especificação padrão da linguagem GLSL (incluindo `smoothstep` indefinido para `edge0 >= edge1`) e dos FBOs OpenGL, independente de Minecraft. |
| **Iris Shaders Docs (`shaders.properties`)** | `https://shaders.properties/current/reference/programs/overview/`<br>`.../buffers/overview/`<br>`.../buffers/depthtex/`<br>`.../shadersproperties/shader_settings/` | Documentação Oficial Iris / ShaderLABS | Define programas (`shadow`, `gbuffers_*`, `deferred`, `composite`, `final`), `depthtex0..2` e sintaxe de `shaders.properties`. **Atenção:** Recursos recentes do Iris (compute shaders avançados, SSBOs, novos uniforms de 1.21+) não devem ser presumidos no **Oculus 1.20.1 (`1.8.0`)** sem teste em G2. |
| **Forge 1.20.1 Events Docs** | `https://docs.minecraftforge.net/en/1.20.1/concepts/events/` | Documentação Oficial MinecraftForge | Explica os barramentos `MOD` e `FORGE` usados para registrar shaders (`RegisterShadersEvent`), partículas e eventos client-side do futuro `bleach-graphics-client` (G6). |
| **Playlist do Usuário (`timetravelbeard`)** | `https://www.youtube.com/playlist?list=PLn6IKc7V_f-Elhtj63tkLdhoc2pXJTAYX` | Termos padrão do YouTube (consulta educacional; sem cópia de transcrição/assets) | Catalogada em [CATALOGO-PLAYLIST-G1.md](CATALOGO-PLAYLIST-G1.md). |
| **Template `shaderLABS/Shadow-Tutorial`** | `https://github.com/shaderLABS/Shadow-Tutorial` | **The Unlicense** (`LICENSE` verificada no repositório) | Template inicial citado no Episódio 1 da série. |
| **Repositório `Minecraft-Shader-Tutorials`** | `https://github.com/timetravelbeard/Minecraft-Shader-Tutorials` | **The Unlicense** (`LICENSE` verificada no repositório) | Repositório de código tutorial do autor `timetravelbeard`. |
| **Make Your Own Shaders (Modrinth)** | `https://modrinth.com/shader/make-your-own-shaders` | **CC0-1.0** (declarada na página oficial do Modrinth) | Projeto complementar de exercícios passo a passo no Modrinth (licença distinta dos repositórios GitHub acima). |

---

## Histórico de Revisão Documental — Correções Pós-Auditoria Codex (16/11/2026)

1. **P1.1 (`smoothstep`):** Explicada no Módulo B.2 a exigência `edge0 < edge1` da especificação Khronos GLSL 3.30 e corrigidos os 6 shaders de exercícios para `1.0 - smoothstep(0.0, 0.003, abs(vUV.x - 0.5))`.
2. **P1.2 (`E07` downsampling explícito):** Atualizado o Módulo E.1 e o runner `G1GlslExerciseRunner.java` com cadeia explícita de downsampling `512×512 -> 256×256 -> 128×128` via `e07_downsample.fsh`, esclarecendo que as contagens de texture fetches são teóricas (não medições de FPS/frametime).
3. **P1.3 (Profundidade da água em `depthtex1`/`depthtex0`):** Retirado o termo "exatamente" no Módulo D.3 e explicitadas as condições geométricas ($\Delta z_{\text{view}}$ vs distância oblíqua), limitações de múltiplas transparências/refração e dependência de validação futura no Oculus 1.8.0.
4. **P1.4 (Licenças por artefato):** Separadas na tabela da Parte II as licenças exatas de cada fonte: **CC0-1.0** para o projeto Modrinth `make-your-own-shaders` e **The Unlicense** para os repositórios GitHub `timetravelbeard/Minecraft-Shader-Tutorials` e `shaderLABS/Shadow-Tutorial`.
