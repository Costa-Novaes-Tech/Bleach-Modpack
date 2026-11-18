# 05 — MATRIZ-EFICIENCIA-G1.md
## Aprendizagem Orientada à Eficiência e Matriz Preliminar de Custo Visual (G1.6)

**Data:** 16/11/2026  
**Hardware de Referência Arquitetural (identificado na G0):** Notebook `Dell Inspiron 15 3530` · CPU `Intel Core i5-1334U` (10C/12T) · GPU integrada `Intel(R) Iris(R) Xe Graphics` (driver `32.0.101.7088`, memória compartilhada UMA com `16 GB RAM`).  
**Regra Metodológica:** Os custos abaixo são **hipóteses técnicas fundamentadas** na complexidade algorítmica (número de passes, resolução de buffers, texture fetches por fragmento e overdraw). **Nenhum valor de FPS, VRAM ou percentual de ganho foi inventado**, pois os benchmarks reais pertencem exclusivamente à Fase G3.  
**Relacionado a:** [CADERNO-GLSL-G1.md](CADERNO-GLSL-G1.md) · [EXERCICIOS-G1/README.md](EXERCICIOS-G1/README.md) · [RELATORIO-FINAL-G1.md](RELATORIO-FINAL-G1.md)

---

## 1. Análise das 10 Perguntas de Eficiência por Técnica Estudada

### 1.1 Color Grading, Exposição e Tonemapping Simples
1. **Problema visual que resolve:** Corrige o aspecto lavado do Minecraft vanilla, evita estouro de branco em efeitos intensos (Bankais/Reiatsu) e confere atmosfera cromática anime/RPG (tarde dourada na Soul Society, noite fria no Hueco Mundo).
2. **Etapa do pipeline:** Pós-processamento final (`composite` / `final`).
3. **Passes adicionais:** **0 passes extras** (integra-se diretamente ao passe final de apresentação já existente).
4. **Buffers/texturas extras:** Nenhum buffer extra; lê apenas o `colortex0` já produzido.
5. **Dependência de resolução:** Escala linearmente com a resolução da janela ($W \times H$), porém apenas com operações ALU escalares/vetoriais.
6. **Produz overdraw?** Não (1 único quad fullscreen sem transparência).
7. **Artefatos possíveis:** *Color banding* em gradientes escuros se operado em buffers 8-bit (`RGBA8`) sem dithering, ou desvio de matiz se aplicado fora do espaço linear.
8. **Alternativa mais barata:** Curva polinomial/Reinhard analítica em vez de leitura de LUT 3D externa (economiza texture fetch dependente).
9. **Como desativar/simplificar:** Diretiva `#define TONEMAP_MODE 0` em `shaders.properties`.
10. **Como verificar o custo na G3:** Comparar frametime `p50`/`p95`/`p99` entre shader pass-through puro e shader com color grading ativo na mesma cena estática.

---

### 1.2 Fog Estilizado por Profundidade e Altura
1. **Problema visual que resolve:** Cria profundidade atmosférica cinematográfica, destaca silhuetas em camadas e esconde o corte abrupto do limite de chunks (`border fog`), permitindo jogar com menor distância de renderização sem parecer vazio.
2. **Etapa do pipeline:** Passe `composite` (ou `deferred` para opacos + `gbuffers_water` para translúcidos).
3. **Passes adicionais:** **0 passes extras** quando fundido ao mesmo passe `composite` do color grading.
4. **Buffers/texturas extras:** Nenhum buffer novo; lê `depthtex0`/`depthtex1` já preenchidos pelo loader.
5. **Dependência de resolução:** Sim ($W \times H$), com 1 leitura adicional do buffer de profundidade por pixel.
6. **Produz overdraw?** Não quando aplicado em tela cheia via `depthtex`.
7. **Artefatos possíveis:** Halo incorreto ao redor de objetos translúcidos (água/vidro/partículas) se usar apenas `depthtex0` sem distinguir `depthtex1`.
8. **Alternativa mais barata:** Calcular a distância no vertex shader (`gbuffers_*`) e interpolar o fator de fog para o fragment shader (custo quase zero, embora menos flexível para efeitos pós-processados).
9. **Como desativar/simplificar:** Trocar `exp2` + altura por `smoothstep` linear simples no perfil `MINIMUM`.
10. **Como verificar o custo na G3:** Medir delta de frametime nos cenários A (Soul Society dia) e B (floresta noite) com fog ligado vs desligado.

---

### 1.3 Emissividade Seletiva (Glow Mask / Canal Emissivo)
1. **Problema visual que resolve:** Faz olhos de Hollows, lâminas espirituais, brasas da Ryūjin Jakka e arcos Quincy brilharem no escuro sem sofrer o escurecimento direcional das faces.
2. **Etapa do pipeline:** `gbuffers_entities` / `gbuffers_terrain` / `gbuffers_textured_lit` (gravação de máscara) + `composite` (composição).
3. **Passes adicionais:** **0 passes extras** (apenas lógica de iluminação no fragment shader da geometria e/ou gravação de 1 canal auxiliar).
4. **Buffers/texturas extras:** Pode usar 1 canal livre de um `colortex` existente ou máscara de textura.
5. **Dependência de resolução:** Limitada apenas aos pixels efetivamente cobertos pela geometria emissiva na tela.
6. **Produz overdraw?** Somente se implementada duplicando a geometria em uma segunda passagem de renderização (como faz o `AutoGlowingGeoLayer` padrão se não for unificado num único shader). **Unificar no mesmo passe elimina o segundo draw call.**
7. **Artefatos possíveis:** Bordas serrilhadas (*hard edges*) se usar `discard` abrupto ou se não for acompanhada de bloom leve.
8. **Alternativa mais barata:** Multiplicador de luminância baseado em cor/canal no próprio passe da entidade sem criar segundo render layer.
9. **Como desativar/simplificar:** Reduzir a apenas bypass de `lmcoord` sem passe de bloom no perfil `MINIMUM`.
10. **Como verificar o custo na G3:** Comparar o cenário D/E (combate e poderes emissivos) com camada unificada vs dupla passagem.

---

### 1.4 Bloom em Resolução Reduzida (Downsample + Separable/Kawase Blur)
1. **Problema visual que resolve:** Produz o halo luminoso característico de anime ao redor de Reiatsu, chamas, gelo e sol, dando sensação de alta energia (HDR) mesmo num monitor LDR.
2. **Etapa do pipeline:** Passes `composite` intermediários (Threshold/Downsample $\to$ Blur H $\to$ Blur V $\to$ Upsample/Composite).
3. **Passes adicionais:** **2 a 4 passes curtos** operando em resolução reduzida (`1/4` ou `1/8`).
4. **Buffers/texturas extras:** 1 a 2 buffers auxiliares (ou regiões reduzidas de `colortex`) com filtragem `GL_LINEAR`.
5. **Dependência de resolução:** **Altamente sensível à resolução.** Como demonstrado matematicamente e na prática no [Exercício E07](EXERCICIOS-G1/README.md#e07--downsampling-e-blur), operar em `1/4` da largura e altura reduz a quantidade de fragmentos e leituras de textura em **$16\times$** em comparação à resolução cheia!
6. **Produz overdraw?** Não há overdraw geométrico, mas há tráfego de banda de memória (leitura/escrita de FBO) — o principal gargalo da GPU integrada Intel Iris Xe.
7. **Artefatos possíveis:** *Flickering*/*pulsing* temporal em faíscas finas quando a câmera se move, ou vazamento exagerado (*light bleed*) se o threshold de luminância for baixo demais.
8. **Alternativa mais barata:** Blur Dual-Kawase de 1 único nível (`1/4` res) com apenas 4 amostras bilineares por passe, ou desligamento completo no perfil `MINIMUM`.
9. **Como desativar/simplificar:** `BLOOM_QUALITY = OFF / LOW (1/4 res) / HIGH (multi-scale)` via `#ifdef` em `shaders.properties`.
10. **Como verificar o custo na G3:** Medir frametime `p95`/`p99` em `1280×720` com Bloom OFF vs Bloom `1/4` res vs Bloom Full-Res.

---

### 1.5 Água Estilizada (Profundidade, Fresnel e Perturbação Simples de Normais)
1. **Problema visual que resolve:** Substitui a textura opaca/azul chapada da água vanilla por rios e oceanos com absorção de profundidade, reflexo suave do céu nas bordas rasas (Fresnel) e movimento estilizado.
2. **Etapa do pipeline:** `gbuffers_water` (translúcidos) e leitura de `depthtex1` (fundo opaco).
3. **Passes adicionais:** **0 passes fullscreen extras** se o reflexo usar apenas a cor do céu/sol analítica + Fresnel no próprio `gbuffers_water`.
4. **Buffers/texturas extras:** Lê `depthtex1` (já existente) e 1 textura pequena de ruído/normal em repetição.
5. **Dependência de resolução:** Proporcional apenas à área de tela ocupada por blocos de água visíveis.
6. **Produz overdraw?** Sim, se houver múltiplas camadas de água/translúcidos empilhadas.
7. **Artefatos possíveis:** Conflito de profundidade na borda da água ou com LODs distantes (Distant Horizons) se `dhDepthTex` não for combinado.
8. **Alternativa mais barata:** No perfil `LIGHT`, usar gradiente de profundidade + Fresnel analítico do céu (sem raytracing SSR).
9. **Como desativar/simplificar:** Chavear entre água vanilla matizada (`MINIMUM`), água Fresnel + profundidade (`LIGHT`) e água com ondas normais + reflexo (`BALANCED`/`HIGH`).
10. **Como verificar o custo na G3:** Cenário C (água/chuva/rio) medindo frametime olhando diretamente para uma grande superfície de água.

---

### 1.6 Shadow Mapping (Mapa de Sombras Direcional do Sol/Lua)
1. **Problema visual que resolve:** Projeta sombras reais de prédios da Soul Society, árvores, pilares e personagens no chão.
2. **Etapa do pipeline:** Passe `shadow` (`shadow.vsh` / `shadow.fsh`) antes dos `gbuffers`, seguido de amostragem de `shadowtex0`/`shadowtex1` em `gbuffers`/`deferred`.
3. **Passes adicionais:** **1 passe geométrico completo extra do mundo** (sob o ponto de vista do sol/lua).
4. **Buffers/texturas extras:** `shadowtex0`, `shadowtex1` e opcionalmente `shadowcolor0` (ex: `1024×1024` ou `2048×2048`).
5. **Dependência de resolução:** Depende da resolução do shadow map (`shadowMapResolution`), da distância de sombra (`shadowDistance`) e do número de amostras do filtro PCF no fragment shader.
6. **Produz overdraw?** **Sim, alto custo de CPU (draw calls duplicados de chunks/entidades) e GPU (rasterização da cena inteira uma segunda vez + foliagem cutout).**
7. **Artefatos possíveis:** *Shadow acne* (listras nas superfícies), *peter-panning* (sombra descolada dos pés) e bordas serrilhadas em baixa resolução.
8. **Alternativa mais barata:** Nos perfis `MINIMUM` e `LIGHT`, substituir o shadow map completo por **sombreamento direcional analítico ($\vec{N}\cdot\vec{L}$ estilizado/toon) + luz de céu (`lmcoord.y`)**, que tem **custo zero de geometria extra**! No perfil `BALANCED`, usar `shadowMapResolution = 1024` e `shadowDistance` curta (ex: 48–64 blocos) com PCF de 4 amostras.
9. **Como desativar/simplificar:** Desabilitar completamente o programa `shadow` nos perfis `MINIMUM` e `LIGHT`.
10. **Como verificar o custo na G3:** Comparar CPU/GPU frametime no cenário A (vila/Soul Society) sem shadow pass vs `1024` vs `2048`.

---

### 1.7 Partículas Próprias e Efeitos de Energia Espiritual (VFX)
1. **Problema visual que resolve:** Materializa chamas da Ryūjin, pétalas da Senbonzakura, feixes Quincy, fumaça e pressão espiritual.
2. **Etapa do pipeline:** `gbuffers_textured_lit` / `AFTER_PARTICLES` (client mod).
3. **Passes adicionais:** Renderizado no passe de partículas/translúcidos, mas com centenas de quads sobrepostos.
4. **Buffers/texturas extras:** Atlas de partículas (`bleach-vfx-assets`).
5. **Dependência de resolução:** Forte impacto de **fill-rate** quando partículas grandes ficam próximas da câmera.
6. **Produz overdraw?** **Sim — é a maior fonte potencial de overdraw em combates intensos**, pois múltiplos quads transparentes escrevem e fazem alpha blending repetidas vezes sobre os mesmos pixels.
7. **Artefatos possíveis:** Queda brusca de FPS quando o jogador olha de perto para uma explosão/aura densa; problemas de ordenação alfa (*alpha sorting*).
8. **Alternativa mais barata:** Impor orçamento estrito de partículas vivas, culling por frustum/distância, recorte de área transparente nos quads e redução automática de tamanho/quantidade quando próximo da câmera.
9. **Como desativar/simplificar:** Slider de densidade de partículas (`25%` / `50%` / `100%`) e limite duro por técnica no `bleach-graphics-client`.
10. **Como verificar o custo na G3:** Cenários D (combate comum) e E (Bankai Yamamoto) monitorando p95/p99 durante picos de emissão.

---

## 2. Matriz Preliminar de Custo Visual (Hipóteses para Intel Iris Xe)

| Técnica / Efeito | Etapa no Pipeline | Passes Extras | Buffers Extras | Risco Principal na Intel Iris Xe | Custo Esperado (Hipótese) | Perfil Alvo Inicial |
|---|---|---:|---|---|---|---|
| **Color Grading + Tonemap Linear** | `final` / `composite` | 0 | 0 | Nenhum relevante (ALU pura) | **BAIXO** | `MINIMUM` / `LIGHT` |
| **Fog Estilizado (Depth + Altura)** | `composite` | 0 | 0 (`depthtex` existente) | 1 leitura de depth por pixel | **BAIXO** | `MINIMUM` / `LIGHT` |
| **Iluminação Direcional Toon / Analítica ($\vec{N}\cdot\vec{L}$)** | `gbuffers_*` | 0 | 0 | Nenhum (substitui cálculo vanilla) | **BAIXO** | `MINIMUM` / `LIGHT` |
| **Emissividade por Máscara (Unificada)** | `gbuffers_*` | 0 | 0 a 1 canal | Evitar duplicar draw call da malha | **BAIXO** | `LIGHT` |
| **Waving Plants (Vertex Displacement)** | `gbuffers_terrain.vsh` | 0 | 0 | Custo apenas por vértice de vegetação | **BAIXO** | `LIGHT` |
| **Bloom em Resolução Reduzida (`1/4` res)** | `composite` (sub-res) | 2 | 2 FBOs `1/4` res | Banda de memória controlada ($1/16$ pixels) | **BAIXO a MÉDIO** | `LIGHT` / `BALANCED` |
| **Água Estilizada (Depth + Fresnel Céu)** | `gbuffers_water` | 0 | 0 (`depthtex1`) | Overdraw em água profunda | **MÉDIO** | `LIGHT` / `BALANCED` |
| **Partículas VFX com Culling e Orçamento** | `gbuffers_textured_lit` | 0 | Atlas VFX | **Overdraw** se grandes/próximas da câmera | **MÉDIO (controlado)** | `LIGHT` (com teto) |
| **Shadow Map Seletivo (`1024px`, 4-tap PCF)** | `shadow` + `deferred` | +1 geométrico | `shadowtex0/1` | **Duplicação de geometria (CPU/GPU)** | **MÉDIO a ALTO** | `BALANCED` |
| **Luzes Dinâmicas Limitadas (Shimmer)** | Render / Light buffer | Variável | Light buffer | Custo escala com nº de luzes e raio | **MÉDIO a ALTO** | `BALANCED` (cota estrita) |
| **Iluminação Volumétrica (Raymarching)** | `composite` | 1 | `shadowtex` / ruído | Dezenas de texture fetches por pixel | **ALTO** | Apenas `HIGH` |
| **Reflexos Screen-Space (SSR)** | `deferred` / `water` | 1 | `colortex` + `depthtex` | Raymarching divergente por pixel | **ALTO** | Apenas `HIGH` |
| **Voxel GI / Path Tracing** | `setup` / `shadowcomp` | Múltiplos | Buffers 3D / SSBO | Estouro de banda e ALU em GPU integrada | **MUITO ALTO (Fora de escopo base)** | Descartado para base |
