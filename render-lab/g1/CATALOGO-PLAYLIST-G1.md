# 03 — CATALOGO-PLAYLIST-G1.md
## Catálogo Verificado da Playlist Obrigatória de Estudo (G1.4)

**Data da Inspeção:** 16/11/2026  
**URL Canônica da Playlist:** `https://www.youtube.com/playlist?list=PLn6IKc7V_f-Elhtj63tkLdhoc2pXJTAYX`  
**Método de Verificação:** Inspeção real via navegador integrado (`visited_origins: https://www.youtube.com`, captura de evidência copiada para a worktree auditada em [evidencias/playlist_youtube_captura_real.png](evidencias/playlist_youtube_captura_real.png), SHA-256 `C32DE204091E592A1252C737A2F53D0E9B1AA4AA444F3BB917FC36B5D8326F2B`) e cruzamento com repositórios e páginas citadas nas descrições oficiais dos vídeos.  
**Relacionado a:** [CADERNO-GLSL-G1.md](CADERNO-GLSL-G1.md) · [MATRIZ-EFICIENCIA-G1.md](MATRIZ-EFICIENCIA-G1.md) · [RELATORIO-FINAL-G1.md](RELATORIO-FINAL-G1.md)

---

## 1. Metadados Gerais da Playlist Verificados

- **Título Original da Playlist:** *How To Make Minecraft Shaders*
- **Autor / Canal:** `timetravelbeard` (`@timetravelbeard3588`)
- **Quantidade Total de Vídeos:** **18 vídeos**
- **Descrição Oficial na Página da Playlist:**
  > *"How to make a Minecraft Shader using Iris and GLSL. This is a complete course for beginners to learn to code their own shaderpack."*
- **Ferramentas e Ambiente Utilizados pelo Autor (verificados nas descrições dos vídeos 1 a 3):**
  - **Mod Loader / Shader Loader:** Iris Shaders (`https://www.irisshaders.dev/download`), seguindo a convenção de arquivos e uniforms herdada do OptiFine (`https://github.com/sp614x/optifine/tree/master/OptiFineDoc/doc`).
  - **Editor de Texto:** Notepad++ (`https://notepad-plus-plus.org/`).
  - **Linguagem:** OpenGL Shading Language (GLSL, dialeto `#version 120` / `#version 150` / `#version 330 compatibility` usado em shaderpacks Iris/OptiFine).
- **Repositórios, Templates e Licenças Exatas Verificadas por Artefato (Corrigido P1.4):**
  - **Template Base citado no Episódio 1:** `https://github.com/shaderLABS/Shadow-Tutorial` — licença verificada: **The Unlicense** (Domínio Público, arquivo `LICENSE` no GitHub).
  - **Repositório de Código Tutorial do Autor:** `https://github.com/timetravelbeard/Minecraft-Shader-Tutorials` — licença verificada: **The Unlicense** (arquivo `LICENSE` no GitHub).
  - **Projeto Complementar no Modrinth:** `https://modrinth.com/shader/make-your-own-shaders` — licença verificada: **CC0-1.0** (Creative Commons Zero v1.0 Universal, declarada na página oficial do Modrinth; distinta das licenças Unlicense dos repositórios GitHub e não deve ser rotulada como MIT).
  - **Nota sobre Proveniência e Relação entre IDs de Playlist (P2):** A URL fornecida pelo usuário (`list=PLn6IKc7V_f-Elhtj63tkLdhoc2pXJTAYX`) exibiu na sessão de navegador os 18 vídeos da série *How To Make Minecraft Shaders* de `timetravelbeard` (captura preservada em `evidencias/playlist_youtube_captura_real.png`). A página do projeto no Modrinth aponta para outro ID de playlist (`list=PLn6IKc7V_f-EeKXbz5BI44esnKqtMoXfG`). Ambos compartilham o mesmo autor (`timetravelbeard`) e os episódios iniciais (`KuAiWzlu2oo`, `_DwzgVd1PnU`, `9dtdvjQ0dLo`), porém a equivalência completa entre os dois IDs fora da sessão do navegador permanece **NÃO VERIFICADA INDEPENDENTEMENTE**.
  - **Comunidade:** ShaderLABS Discord (`https://discord.gg/S6F4r6K5yU`).

> **Nota Metodológica de Rastreabilidade:** Na listagem da playlist do YouTube, os títulos, IDs, URLs, canal e durações dos 18 vídeos foram **observados diretamente**. As datas exatas de upload individual não são exibidas na grade resumida da playlist sem abrir cada vídeo individualmente (marcadas como `NÃO EXIBIDA NA GRADE` onde não abertas). Para os vídeos 1 a 3, as caixas de descrição foram inspecionadas diretamente; para os vídeos 4 a 18, o detalhamento matemático/GLSL abaixo distingue explicitamente o **tema confirmado pelo título/série** da **síntese técnica de engenharia gráfica (inferência fundamentada na documentação Iris/Khronos)**. Nenhuma transcrição foi copiada ou inventada.

---

## 2. Inventário Completo dos 18 Vídeos e Fichas Técnicas

### Vídeo 01 — *How to Make Minecraft Shaders: Basics*
- **URL / ID:** `https://www.youtube.com/watch?v=KuAiWzlu2oo` (`KuAiWzlu2oo`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** ~35 min · **Data:** Verificada na série inicial (descrição inspecionada)
- **Tema Técnico:** Estrutura mínima de um shaderpack (`shaders/`), sintaxe básica de GLSL, manipulação de cores RGB, funções `mix()` e depuração visual em jogo.
- **Ferramentas e Linguagem:** Iris Shaders, Notepad++, GLSL (`gbuffers_*`, `composite`, `final`), template `shaderLABS/Shadow-Tutorial`.
- **Conceitos Matemáticos e Parâmetros:** Vetores normalizados de cor $\vec{c} \in [0, 1]^3$, interpolação linear $\text{mix}(a, b, t) = a(1-t) + bt$, funções customizadas em GLSL.
- **Cores, Iluminação e Efeitos:** Alteração de canais RGB e tint global de tela para comprovar que o shaderpack está ativo.
- **Recursos e Licença:** Template `shaderLABS/Shadow-Tutorial` (Unlicense) e links da documentação OptiFine/Khronos.
- **Aplicação ao Bleach Graphics Pack:** Base para a estrutura de diretórios do `bleach-shaderpack` na G2 e funções utilitárias de cor.
- **Exercício de Validação Associado:** [E01 — Vertex e fragment básicos](EXERCICIOS-G1/README.md#e01--vertex-e-fragment-básicos) e [E03 — Color grading](EXERCICIOS-G1/README.md#e03--color-grading).

### Vídeo 02 — *How to make Minecraft Shaders (2): What's Where and Why*
- **URL / ID:** `https://www.youtube.com/watch?v=_DwzgVd1PnU` (`_DwzgVd1PnU`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** 55:07 · **Data:** Descrição inspecionada
- **Tema Técnico:** Ordem de execução do pipeline (`gbuffers_skybasic`, `gbuffers_terrain`, `gbuffers_entities`, `deferred`, `composite`, `final`), escopo de arquivos, diretivas de pré-processador (`#if`, `#define`, `#include`) vs condicionais em tempo de execução (`if ()`).
- **Ferramentas e Linguagem:** Iris Shaders, GLSL, pré-processador de shaderpacks.
- **Conceitos Matemáticos e Parâmetros:** Separação entre ramificação estática em tempo de compilação (`#ifdef`) — custo zero em tempo de execução na GPU — e branching dinâmico por fragmento (`if`), que pode reduzir ocupação de warps/subgroups na GPU.
- **Cores, Iluminação e Efeitos:** Tratamento separado de céu, sol/lua, terreno e entidades.
- **Recursos e Licença:** Documentação `OptiFineDoc/doc` e arquivos de biblioteca modular (`lib/`).
- **Aplicação ao Bleach Graphics Pack:** Organização modular em `lib/` e uso de `#ifdef` para desligar passes caros nos perfis `MINIMUM` e `LIGHT` sem custo residual na Intel Iris Xe.
- **Exercício de Validação Associado:** Estudo de passes no Módulo A/D do [CADERNO-GLSL-G1.md](CADERNO-GLSL-G1.md).

### Vídeo 03 — *How to make Minecraft Shaders (3): Lighting and vertex shaders*
- **URL / ID:** `https://www.youtube.com/watch?v=9dtdvjQ0dLo` (`9dtdvjQ0dLo`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** 43:24 · **Data:** Descrição inspecionada
- **Tema Técnico:** Vertex shaders (atributos de vértice, matrizes de transformação, normais, coordenadas de textura e lightmap vanilla `lmcoord`), diferença entre luz de bloco (tocha) e luz do céu, cores de bioma (`gl_Color`) e iluminação direcional sol/lua.
- **Ferramentas e Linguagem:** Iris Shaders, GLSL (`gbuffers_terrain.vsh/.fsh`).
- **Conceitos Matemáticos e Parâmetros:** Produto escalar de Lambert $I_d = \max(0, \vec{N} \cdot \vec{L})$, transformação de normais pela `gl_NormalMatrix`, combinação de `lmcoord.x` (block light) e `lmcoord.y` (sky light) com atenuação quadrática/exponencial.
- **Cores, Iluminação e Efeitos:** Luz quente alaranjada para tochas/fontes pontuais e luz direcional do sol/lua substituindo o sombreamento fixo vanilla.
- **Recursos e Licença:** Repositório tutorial `timetravelbeard/Minecraft-Shader-Tutorials` (**The Unlicense**) e projeto Modrinth `make-your-own-shaders` (**CC0-1.0**).
- **Aplicação ao Bleach Graphics Pack:** Iluminação estilizada anime/RPG para Soul Society (pôr do sol dourado) e Hueco Mundo (luar frio azul-branco), preservando o tint de bioma dos blocos.
- **Exercício de Validação Associado:** [E01 — Vertex e fragment básicos](EXERCICIOS-G1/README.md#e01--vertex-e-fragment-básicos) e [E06 — Emissividade](EXERCICIOS-G1/README.md#e06--emissividade).

### Vídeo 04 — *How to make Minecraft Shaders (4): Fog and Border Fog*
- **URL / ID:** `https://www.youtube.com/watch?v=XLBPEQwTE4E` (`XLBPEQwTE4E`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** ~25 min · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Neblina atmosférica por distância/profundidade e *border fog* (ocultação suave do limite de chunks `far`).
- **Conceitos Matemáticos e Fórmulas (Síntese Técnica):** Reconstrução de distância a partir do depth buffer ($z_{\text{linear}}$) ou distância euclidiana no espaço de visão $\|\vec{P}_{\text{view}}\|$; fator de mistura $f = \text{smoothstep}(d_{\text{start}}, d_{\text{end}}, d)$ ou exponencial $f = 1 - e^{-(\rho \cdot d)^k}$.
- **Aplicação ao Bleach Graphics Pack:** Essencial para esconder a borda de renderização em hardware modesto e criar a névoa espiritual de Karakura/Hueco Mundo com baixíssimo custo (1 passe ou integrado ao composite).
- **Exercício de Validação Associado:** [E04 — Profundidade](EXERCICIOS-G1/README.md#e04--profundidade) e [E05 — Fog estilizado](EXERCICIOS-G1/README.md#e05--fog-estilizado).

### Vídeo 05 — *How to make Minecraft Shaders (5): Waving Plants*
- **URL / ID:** `https://www.youtube.com/watch?v=Uve7JjpFVPA` (`Uve7JjpFVPA`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** ~36 min · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Deslocamento de vértices no vertex shader (`gbuffers_terrain.vsh`) identificado por ID de bloco (`mc_Entity.x`) para animar folhas, grama e vegetação ao vento.
- **Conceitos Matemáticos e Fórmulas (Síntese Técnica):** Ondas senoidais defasadas pela posição no mundo: $\Delta x = A \sin(\omega \cdot \text{frameTimeCounter} + \vec{P}_{\text{world}} \cdot \vec{k})$, executado por vértice (muito mais leve que por fragmento).
- **Aplicação ao Bleach Graphics Pack:** Vento espiritual e tempestades na G5, com flag de desligamento no perfil `MINIMUM`.
- **Exercício de Validação Associado:** Transformação espacial no vertex shader ([E01](EXERCICIOS-G1/README.md#e01--vertex-e-fragment-básicos)).

### Vídeo 06 — *How to make Minecraft Shaders (6): Menus & Redundancy*
- **URL / ID:** `https://www.youtube.com/watch?v=CoINfqgCJLw` (`CoINfqgCJLw`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** 14:24 · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Configuração de `shaders.properties` (`screen`, `sliders`, `profile`), opções `#define` ajustáveis pelo menu nativo do Iris/Oculus e eliminação de código redundante com `#include`.
- **Aplicação ao Bleach Graphics Pack:** Base direta para os 4 perfis (`MINIMUM`, `LIGHT`, `BALANCED`, `HIGH`) na G2 e integração com o `Bleach Graphics Manager` na G8.
- **Exercício de Validação Associado:** Seção G1.3 do [CADERNO-GLSL-G1.md](CADERNO-GLSL-G1.md).

### Vídeo 07 — *How to make Minecraft Shaders (7): Normal Maps*
- **URL / ID:** `https://www.youtube.com/watch?v=HEyZN7CyIyw` (`HEyZN7CyIyw`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** ~36 min · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Uso de normal maps (`normals`) e matriz TBN (Tangent, Bitangent, Normal) para detalhamento de superfície por fragmento.
- **Conceitos Matemáticos (Síntese Técnica):** Transformação do vetor normal amostrado $\vec{n}_{\text{tex}} \in [-1, 1]^3$ do espaço tangente para espaço de visão/mundo via matriz $\mathbf{TBN} = [\vec{T}, \vec{B}, \vec{N}]$.
- **Aplicação ao Bleach Graphics Pack:** Ondulação estilizada da superfície da água (G5) sem exigir resource packs PBR pesados nos blocos comuns.
- **Exercício de Validação Associado:** Amostragem de texturas e iluminação difusa ([E02](EXERCICIOS-G1/README.md#e02--coordenadas-e-texturas) e [E06](EXERCICIOS-G1/README.md#e06--emissividade)).

### Vídeo 08 — *How to Make Minecraft Shaders (8): Clouds part 1*
- **URL / ID:** `https://www.youtube.com/watch?v=icPH--DXF14` (`icPH--DXF14`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** ~36 min · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Projeção de plano de nuvens no céu e amostragem de ruído 2D.
- **Aplicação ao Bleach Graphics Pack:** Nuvens cúbicas/estilizadas de baixo custo para Soul Society e Karakura (preferidas sobre nuvens volumétricas pesadas no perfil `LIGHT`).
- **Exercício de Validação Associado:** Transformação e scroll de UVs ([E02](EXERCICIOS-G1/README.md#e02--coordenadas-e-texturas)).

### Vídeo 09 — *How to make Minecraft Shaders (9): Clouds part 2*
- **URL / ID:** `https://www.youtube.com/watch?v=25BqcrbnBG0` (`25BqcrbnBG0`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** ~55 min · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Modelagem de camadas/volume de nuvens e sombreamento solar nas nuvens.
- **Aplicação ao Bleach Graphics Pack:** Referência de custo de raymarching de nuvens (restrito ao perfil `HIGH`; simplificado em 2D/blocos no `LIGHT`).
- **Exercício de Validação Associado:** Análise de custo de passes/samples na [MATRIZ-EFICIENCIA-G1.md](MATRIZ-EFICIENCIA-G1.md).

### Vídeo 10 — *How to make Minecraft Shaders (10): Clouds part 3*
- **URL / ID:** `https://www.youtube.com/watch?v=j5Qz3dKFW3c` (`j5Qz3dKFW3c`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** 1h 05m · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Refinamento de iluminação, dispersão e integração de nuvens com neblina/horizonte.
- **Aplicação ao Bleach Graphics Pack:** Integração suave entre céu, horizonte e fog dimensional (G4/G5).
- **Exercício de Validação Associado:** [E05 — Fog estilizado](EXERCICIOS-G1/README.md#e05--fog-estilizado).

### Vídeo 11 — *How to make Minecraft Shaders (11): Volumetric Lighting*
- **URL / ID:** `https://www.youtube.com/watch?v=z3q7Ub8l7iM` (`z3q7Ub8l7iM`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** 1h 22m · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** *God rays* / iluminação volumétrica por raymarching no shadow map ou em espaço de tela.
- **Aplicação ao Bleach Graphics Pack:** Classificado como efeito de **custo alto** (múltiplas amostras de textura por pixel em loop); nos perfis `LIGHT`/`BALANCED`, substituir por fog estilizado + bloom reduzido.
- **Exercício de Validação Associado:** Análise de eficiência em [MATRIZ-EFICIENCIA-G1.md](MATRIZ-EFICIENCIA-G1.md).

### Vídeo 12 — *Tutorial Correction: Normal Maps*
- **URL / ID:** `https://www.youtube.com/watch?v=ah3-z4rTlu0` (`ah3-z4rTlu0`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** 2:58 · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Errata/correção curta sobre construção da matriz TBN e orientação de normais do Vídeo 7.
- **Aplicação ao Bleach Graphics Pack:** Prevenção de inversão de iluminação em superfícies orientadas (água/gelo).
- **Exercício de Validação Associado:** Módulo C/D do [CADERNO-GLSL-G1.md](CADERNO-GLSL-G1.md).

### Vídeo 13 — *How to make Shaders (12): PBR Textures & Effects*
- **URL / ID:** `https://www.youtube.com/watch?v=RbRZjTHHoeQ` (`RbRZjTHHoeQ`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** ~38 min · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Leitura de textura especular (`specular`, formato LabPBR: smoothness, metallic/F0, emissividade no canal alpha/blue).
- **Aplicação ao Bleach Graphics Pack:** Uso seletivo de emissividade e reflexo especular simples em gelo (Hyōrinmaru) e lâminas espirituais, sem obrigar resource pack PBR completo.
- **Exercício de Validação Associado:** [E06 — Emissividade](EXERCICIOS-G1/README.md#e06--emissividade).

### Vídeo 14 — *Voxelization: How to make Minecraft Shaders (13)*
- **URL / ID:** `https://www.youtube.com/watch?v=BajAbytB8oc` (`BajAbytB8oc`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** ~30 min · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Voxelização da cena para iluminação global / floodfill lighting.
- **Aplicação ao Bleach Graphics Pack:** Conforme Dossiê do Notion (Seção 9), Voxel GI possui **custo muito alto** e está fora da linha de base para Intel Iris Xe; estudado apenas para compreender por que shaders como Bliss/Rethinking Voxels pesam em GPUs integradas.
- **Exercício de Validação Associado:** Justificativa de descarte para hardware modesto na [MATRIZ-EFICIENCIA-G1.md](MATRIZ-EFICIENCIA-G1.md).

### Vídeo 15 — *How to make Shaders (14): Reflections*
- **URL / ID:** `https://www.youtube.com/watch?v=YMbuV2B8tGw` (`YMbuV2B8tGw`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** 1h 10m · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Reflexos por Screen-Space Raytracing (SSR) e reflexo do céu/ambiente com efeito Fresnel.
- **Conceitos Matemáticos (Síntese Técnica):** Vetor refletido $\vec{R} = \text{reflect}(\vec{I}, \vec{N}) = \vec{I} - 2(\vec{N}\cdot\vec{I})\vec{N}$ e aproximação de Schlick para Fresnel: $F(\theta) = F_0 + (1 - F_0)(1 - \max(0, \vec{N}\cdot\vec{V}))^5$.
- **Aplicação ao Bleach Graphics Pack:** No perfil `LIGHT`, usar reflexo analítico do céu + Fresnel suave na água/gelo; SSR apenas opcional no perfil `HIGH`.
- **Exercício de Validação Associado:** Módulo C do [CADERNO-GLSL-G1.md](CADERNO-GLSL-G1.md).

### Vídeo 16 — *How to make Shaders (15): Water*
- **URL / ID:** `https://www.youtube.com/watch?v=SF8IqrTbAkA` (`SF8IqrTbAkA`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** ~31 min · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Renderização de água translúcida (`gbuffers_water`), absorção de luz por profundidade (`depthtex1` vs `depthtex0`), ondulação de normais e refração.
- **Conceitos Matemáticos (Síntese Técnica):** Diferença entre a profundidade do fundo opaco (`depthtex1`) e a superfície da água (`depthtex0` / `gl_FragCoord.z`) para calcular a espessura da coluna d'água $\Delta z$ e aplicar lei de Beer-Lambert $\vec{c}_{\text{water}} = \vec{c}_{\text{bg}} \cdot e^{-\vec{\sigma} \Delta z}$.
- **Aplicação ao Bleach Graphics Pack:** Água estilizada RPG na G5 (rios e oceanos com gradiente de profundidade e espuma leve sem perder a identidade de blocos).
- **Exercício de Validação Associado:** Leitura de depth buffer em [E04 — Profundidade](EXERCICIOS-G1/README.md#e04--profundidade).

### Vídeo 17 — *All about Shadow Maps (How to make shaders 16)*
- **URL / ID:** `https://www.youtube.com/watch?v=EAzcJKya69c` (`EAzcJKya69c`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** ~48 min · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Passe `shadow` (`shadow.vsh/.fsh`), projeção ortográfica do sol (`shadowProjection`, `shadowModelView`), distorção de mapa de sombra (shadow distortion para concentrar texels perto do jogador), shadow bias (combate a *shadow acne* e *peter-panning*) e filtragem PCF.
- **Aplicação ao Bleach Graphics Pack:** Sombras suaves de baixo custo na G4 (`shadowMapResolution` reduzida e PCF de poucas amostras no perfil `BALANCED`; desligada no `MINIMUM`).
- **Exercício de Validação Associado:** Módulo D do [CADERNO-GLSL-G1.md](CADERNO-GLSL-G1.md) e [MATRIZ-EFICIENCIA-G1.md](MATRIZ-EFICIENCIA-G1.md).

### Vídeo 18 — *Compute Shaders: How to make Minecraft Shaders (17)*
- **URL / ID:** `https://www.youtube.com/watch?v=DQcMdbFJRSw` (`DQcMdbFJRSw`)
- **Autor / Canal:** `timetravelbeard` · **Duração:** 1h 09m · **Data:** `NÃO EXIBIDA NA GRADE`
- **Tema Técnico:** Uso de Compute Shaders (`.csh`, grupos de trabalho `local_size_x/y/z`, `imageStore`/`imageLoad`) no pipeline Iris.
- **Aplicação ao Bleach Graphics Pack:** Cautela máxima de compatibilidade: nem todo recurso de compute shader do Iris moderno tem suporte idêntico no Oculus 1.20.1 (`1.8.0`). Nosso pipeline base (G2–G5) usará exclusivamente passes vertex/fragment padrão para garantir compatibilidade e estabilidade na Intel Iris Xe.
- **Exercício de Validação Associado:** Análise de compatibilidade e limites de loader em [CADERNO-GLSL-G1.md](CADERNO-GLSL-G1.md).
