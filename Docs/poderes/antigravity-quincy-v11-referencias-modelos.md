# Entrega Antigravity A — Quincy / Vollständig: Referências, Modelos, Rig e QA (v11 / Ciclo 1)

**Data:** 06/11/2026  
**Frente:** Antigravity A (Modelagem, Rig e Avaliação Visual Quincy / Vollständig)  
**Branch de Trabalho:** `codex/quincy-vollstandig-refino-v11` (derivada de `Feature-Poderes-bankais` em `9eb6a057b757e6b3e477ebaff447d8379922ffa1`)  
**Checkout:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-quincy-refino-v11`  
**Status da Entrega:** **PARCIAL (Bancada de Testes de Desenvolvimento & Assets de Laboratório GeckoLib 4.8.4)**  
*Nota de Governança:* Lógica de produção de gameplay, ativação por teclas H/N/B/C, consumo de Reiatsu, voo e sincronização autoritativa de rede permanecem sob responsabilidade e desenvolvimento do Codex em `Bleach-Modpack`.

---

## 1. Calibração Rigorosa e Alcance do QA (Revisão das Evidências)

Em conformidade com a auditoria de 06/11/2026 (`revisao-ryujin-v13-e-entregas-antigravity-2026-11-06.md`) e as diretrizes de `bleach-antigravity-entrega/SKILL.md`, realizou-se a calibração epistemológica das asserções automatizadas:

### 1.1 O que as asserções medem vs. O que deixam passar

| Teste / Asserção | O que a asserção efetivamente mede | Defeito relevante que a asserção deixaria passar |
| :--- | :--- | :--- |
| **`QuincyVollstandigV11GameTests.quincyVollstandigV11ModelAndRigHierarchy`** | Parsing sintático do arquivo JSON, presença de 11 strings de nomes de bones e contagem escalar de cubos (`totalCubes == 52`, `wings == 28`, `satellites == 24`). | **Não mede geometria no espaço 3D.** Os 52 cubos poderiam estar invertidos, colidindo com o crânio do jogador ou deslocados a 50 blocos de distância, e o teste passaria com sucesso total. |
| **`QuincyVollstandigV11GameTests.quincyVollstandigV11SatelliteAlignmentWithServerFormation`** | Cálculo algébrico de posições teóricas retornadas por `QuincyFormation.star(...)` em Java puro. | **Não compara os satélites transformados do modelo.** Se os pivôs dos satélites no `.geo.json` fossem movidos arbitrariamente para outro ponto, a função Java continuaria passando sem detectar a divergência visual. |
| **Bancada em Jogo (`QuincyManifestationQa`) — Checagem Estrutural** | Atribuição da raça `"quincy"` na capability do cliente, ausência de crash no carregamento do modelo GeckoLib e presença dos 11 bones no `BakedGeoModel`. | **Não mede qualidade estética, silhueta ou contato dorsal.** Se as asas estivessem tapando completamente a visão em terceira pessoa (F5) ou apresentando descontinuidades de iluminação, o status seria marcado como OK. |
| **GIFs de 3 Quadros (Histórico v11 Inicial)** | Amostras pontuais de pose nos marcos de 10 ticks (0.5s), 20 ticks (1.0s) e 30 ticks (1.5s). | **Não constituem vídeo contínuo nem provam fluidez.** Descontinuidades angulares (pops de interpolação), inversões de eixos e travamento de locomoção entre os frames amostrados passam totalmente despercebidos. |

*Correção no relatório e etiquetas:* Foram removidas todas as etiquetas textuais "PASS" que sugerissem aprovação de silhueta, contato anatômico ou fluidez de animação. O registro de log em disco foi padronizado para:
`emergence-arc STRUCTURAL_OK stage=0 clip=emergence ticks=40 bones=11 cubes=52 satellites=4 renderMode=DUAL_LAYER note=artistic_silhouette_and_fluidity_pending_human_inspection failure=null`

---

## 2. Isolamento Estrito do Gerador e Idempotência Local

Identificou-se e corrigiu-se a quebra de propriedade entre checkouts presente na versão anterior do gerador:

1. **Remoção de Escrita Fora da Raiz:**
   - Removida a linha 1403 de `quincy_manifestation_v11_pipeline.py` que espelhava automaticamente `quincy_manifestation_v11.bbmodel` para `Bleach-Modpack-design`.
   - Todas as saídas de arquivos agora resolvem rigorosamente dentro de `ROOT` (`Bleach-Modpack-quincy-refino-v11`).
   - A cópia preexistente no worktree B (`Bleach-Modpack-design`) foi preservada intocada conforme determinação expressa do usuário.
2. **Correção de `--check` com Validação de Hashes do Modelo Lab:**
   - O comando `--check` passou a ler e comparar estruturalmente o arquivo de laboratório `tools/models/lab/antigravity/quincy_vollstandig/refino_v11/quincy_manifestation_v11.bbmodel`.
   - Comprovada a idempotência matemática absoluta sem escrita residual.

### Hashes SHA-256 dos Assets de Produção e Laboratório
- `geo.json`: `08c2b55f773e39ac` (`src/main/resources/assets/bleachmod/geo/quincy_manifestation.geo.json`)
- `animation.json`: `2cac11a148157883` (`src/main/resources/assets/bleachmod/animations/quincy_manifestation.animation.json`)
- `diffuse.png`: `6d30093955078ca1` (`src/main/resources/assets/bleachmod/textures/entity/quincy_manifestation.png`)
- `glow.png`: `6c8fec51535ea2ff` (`src/main/resources/assets/bleachmod/textures/entity/quincy_manifestation_glow.png`)
- `lab.bbmodel`: `54565ca672f9dedc` (`tools/models/lab/antigravity/quincy_vollstandig/refino_v11/quincy_manifestation_v11.bbmodel`)

---

## 3. Verificação da Instância Blockbench MCP (Porta 8787)

Em atendimento ao requisito de validação real da ferramenta:
1. Foi realizada a chamada nativa à ferramenta `mcp_bleach-blockbench_get_status`.
2. **Resultado Observado:** Falha de conexão:
   `Error: Cannot reach Blockbench on http://127.0.0.1:8787. Is Blockbench open with the BlockbenchMCP plugin installed and its server started? (fetch failed)`
3. **Investigação em Nível de SO:**
   - Verificado via PowerShell (`Get-Process -Name "*blockbench*"` e `Get-NetTCPConnection -LocalPort 8787, 8788`).
   - Constatou-se que nenhum processo do Blockbench estava ativo no host e a porta 8787 não estava vinculada.
4. **Registro Transparente:** Em estrita observância à regra de colaboração verificável ("Falha de ferramenta deve ser relatada, não substituída por evidência inventada"), a limitação é declarada formalmente. Não foi gerado nenhum badge simulado de auditoria de Blockbench.

---

## 4. Foco em Transição Única e Diagnóstico de Camadas (Difusa vs. Emissiva)

### 4.1 Captura Contínua da Transição de Clipes
Para superar a amostragem rasa anterior (3 poses a cada 350ms):
- **Transição de Abertura (`emergence`):** Duração integral de **40 ticks (2.0 segundos)** capturada com sequência em alta densidade:
  - `t00 (0.0s)`: Postura inicial recolhida e dobrada na espinha dorsal.
  - `t08 (0.4s)`: Início do desdobramento angular das asas Reishi.
  - `t16 (0.8s)`: Extensão média com elevação dos spars secundários.
  - `t24 (1.2s)`: Abertura máxima e espalhamento das penas Reishi.
  - `t32 (1.6s)`: Flourish / overshoot de curvatura.
  - `t40 (2.0s)`: Assentamento final na envergadura completa de combate.
- **Transição de Retorno (`settle`):** Duração integral de **16 ticks (0.8 segundos)** capturada em:
  - `t00 (0.0s)`: Posição de disparo / flare aberto.
  - `t04 (0.2s)`: Início do amortecimento e retração.
  - `t08 (0.4s)`: Retração intermediária dos cubos.
  - `t12 (0.6s)`: Fechamento em arco.
  - `t16 (0.8s)`: Retorno completo à postura neutra de repouso dorsal.

### 4.2 Diagnóstico Científico das Manchas Fragmentadas (Preto / Branco)

A auditoria de 06/11 destacou: *"As capturas mostram regiões brancas saturadas e escuras fragmentando a leitura das asas. Registrar como observação artística a investigar; não atribuir causa a UV, shader ou transparência sem isolar camadas."*

Desenvolveu-se um experimento com isolamento estrito de camadas em tempo de execução no GeckoLib (`QuincyManifestationRenderer`):

#### Hipóteses Formuladas
1. **Hipótese A (Artefato Textural Difuso):** O gerador procedural inseriu bordas perimetrais duras de cor escura `(8..12, 32..42, 75..92, 255)` nas bordas de cada zona (`is_border`), contrastando abruptamente com as diagonais brancas `(255, 255, 255, 255)`.
2. **Hipótese B (Interação Emissiva FullBright):** A camada emissiva (`RenderType.eyes(GLOW)`) injeta brilho solar máximo desprovido de sombreamento direcional, mas possui alfa zero nas bordas. Assim, as bordas continuam sujeitas à iluminação difusa (escuras), enquanto o interior estoura em branco puro, gerando um salto de luminância superior a 25:1.
3. **Hipótese C (Desalinhamento de UV nos Satélites):** O cubo central `c0` das 4 estrelas satélites foi mapeado para `uv=(0,0)` na Zona 0, que ficava fora do raio do diamante e gerava pixels totalmente transparentes `(0,0,0,0)`, criando "buracos" visuais.

#### Controles Executados (Frame Idêntico e Câmera Dorsal Travada)
- **Controle 1 (`iso-diffuse-only.png`):** Somente `RenderType.entityTranslucent(TEX)` ativo.
- **Controle 2 (`iso-glow-only.png`):** Somente `RenderType.eyes(GLOW)` ativo.
- **Controle 3 (`iso-dual-layer.png`):** Baseline com ambas as camadas combinadas.

#### Resultados Medidos (Região das Asas - Crop de Amostragem)
| Métrica Extraída | Difusa Isolada (`DIFFUSE_ONLY`) | Emissiva Isolada (`GLOW_ONLY`) | Dupla Camada Baseline (`DUAL_LAYER`) |
| :--- | :--- | :--- | :--- |
| **Pixels Brancos Puros (RGB > 240)** | **76** | **11.654** | **9.623** |
| **Pixels Escuros / Pretos (R<30, G<50, B<90)** | **8.698** | **1.528** (somente fundo) | **8.051** |
| **RGB Médio na Região da Malha** | `[114.9, 139.9, 133.8]` | `[124.2, 148.0, 141.1]` | `[117.6, 142.7, 136.4]` |

#### Conclusão Comprovada
- **Comprovação das Hipóteses A e B:** A camada difusa é a fonte exclusiva dos 8.698 pixels escuros (bordas duras desenhadas no procedural). A camada emissiva é a fonte exclusiva dos 11.654 pixels brancos saturados.
- Ao renderizá-las em conjunto, a falta de correspondência entre a máscara de brilho e as bordas perimetrais produz o efeito de "fragmentação visual xadrez", onde pixels com valor 10 estão imediatamente adjacentes a pixels com valor 255 dentro da mesma face cúbica.
- **Recomendação Técnica para o Ciclo de Arte:** Suavizar as bordas na textura difusa para gradientes suaves de azul-celeste Reishi (evitando valores RGB < 40) e garantir que a máscara de glowmask acompanhe proporcionalmente a curvatura das bordas em vez de cortar em degrau de 1 pixel.

---

## 5. Diferenciação: Bancada de Testes vs. Caminho de Produção

Para total clareza quanto ao escopo do projeto Bleach Mod:
- **Bancada de Testes de Desenvolvimento:**
  - Classe [`QuincyManifestationQa.java`](file:///src/main/java/com/bleachmod/client/cinematic/QuincyManifestationQa.java), acionada exclusivamente com as flags de JVM `-Dbleachmod.benihimeQa=true -Dbleachmod.quincyManifestationQa=true`.
  - Finalidade: validação visual de rigs, estabilização de pivôs na espinha, medição de camadas de render e captura de matrizes de teste.
- **Caminho de Produção (Intacto e Não Modificado):**
  - A ativação do Vollständig durante o jogo, integração com a árvore de habilidades Quincy, custo de Reiatsu (drain periódico), voo (impulso vertical e sustentação) e pacotes de rede permanecem governados por `QuincyVollstandigService.java`, `QuincyData.java` e `QuincyVollstandigVisuals.java`.
  - Esta frente Antigravity A não modificou nem substituiu a integração de produção, entregando o modelo e a bancada como assets auditáveis para validação e incorporação futura pela equipe central.

---

## 6. Governança de Recursos e Evidências

1. **Gestão de Processos e `session.lock`:**
   - Nenhum arquivo `session.lock` foi deletado de forma arbitrária; antes de cada invocação do Gradle, confirmou-se que não havia processos Java órfãos concorrentes.
   - Cada execução utilizou pastas descartáveis isoladas com timestamps próprios (`run-benihime-qa/base/quincy-manifestation-qa/1794005266574/`).
2. **Evidências Geradas e Disponíveis:**
   - Pasta de Evidências: [`Docs/poderes/qa/antigravity/quincy-v11/`](qa/antigravity/quincy-v11/)
   - Contact Sheet de Diagnóstico: [`quincy_v11_qa_contact_sheet.png`](qa/antigravity/quincy-v11/quincy_v11_qa_contact_sheet.png)
   - Sequência Contínua de Abertura: [`emergence_transition.gif`](qa/antigravity/quincy-v11/emergence_transition.gif)
   - Sequência Contínua de Retorno: [`settle_transition.gif`](qa/antigravity/quincy-v11/settle_transition.gif)
   - Manifesto com Hashes SHA-256: [`manifest.json`](qa/antigravity/quincy-v11/manifest.json) (46 arquivos verificados).
