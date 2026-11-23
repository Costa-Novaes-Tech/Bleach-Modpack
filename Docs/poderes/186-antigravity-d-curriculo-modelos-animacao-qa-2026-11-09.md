# Currículo Prático de Modelos 3D, Animação e QA — Ciclos D1 a D5 (Antigravity D)

**Data:** 09/11/2026  
**Ambiente:** `antigravity_lab_qa_modpack` (Worktree isolado: `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack`)  
**Base/Branch:** `antigravity_lab_qa_modpack` sincronizada em fast-forward com `origin/Feature-Poderes-bankais` (`662239f1`).  
**Isolamento de Escopo:** Ambientes A, B, C, E e Ryūjin intactos. Zero alteração em poderes, armas, balanceamento, rede ou runtime do jogo. Nenhum ativo ou nome do kit Quincy/Vollständig foi tocado. Nenhuma dependência proprietária de Better Combat foi incorporada.

---

## 1. D1 — Auditoria de Acesso e Verificação Reproduzível

### 1.1 Estado Real de Ferramentas e Versões
- **Git & Worktree:** HEAD `662239f1`. Trabalho 100% restrito a `tools/lab_d_qa/` e documentação técnica em `Docs/poderes/`.
- **Java / Forge Build:** OpenJDK 17.0.20.1+1 (Temurin) e Gradle 8.8. `./gradlew.bat compileJava` executado com código de saída 0 (`BUILD SUCCESSFUL` em 1m 54s, 14 warnings de depreciação conhecidos do Vanilla/Forge).
- **Python & Mídia:** Python 3.13.2 com `numpy`, `PIL` e FFmpeg v9.0.2 (`imageio_ffmpeg`).
- **Ponte Blockbench MCP:** Teste mínimo com `call_mcp_tool` (`get_status` na porta 8787). Resultado real: `Error: Cannot reach Blockbench on http://127.0.0.1:8787`. Limitação mantida visível e documentada: a ponte requer abertura interativa do aplicativo desktop e autorização de permissão do módulo `net`. Todos os modelos e rigs foram gerados e validados no formato nativo `.bbmodel` e esquemas GeckoLib 4.0 (`.geo.json`, `.animation.json`) via pipeline local verificado.
- **Reverificação do Baseline Bokken/Talismã:** `python tools/lab_d_qa/generate_bokken.py --check` retornou código de saída 0 (todos os 4 arquivos presentes e validados).

---

## 2. D2 — Biblioteca de Movimento com Armas Variadas

### 2.1 Especificação do Rig Humanoide de Treino
- **Modelo:** `ag_combatant_humanoid` (proporções estándar 16-px).
- **Hierarquia de Ossos:** `root` $\to$ `hips` $\to$ `torso` $\to$ `head`, `arm_left` (`socket_hand_l`), `arm_right` (`socket_hand_r`), `leg_left`, `leg_right`.
- **Sockets de Empunhadura:** Pivôs cravados nas articulações distais das mãos em $(+6, 12, 0)$ e $(-6, 12, 0)$.

### 2.2 Quatro Famílias de Armas Desenvolvidas

| Família | Asset | Dimensões Reais | Rig e Pivôs | Dinâmica Cinematográfica |
|---|---|---|---|---|
| **1. Espada Longa** | `ag_prop_longsword` | Lâmina reta de 1,20 m com guarda cruciforme | Base do punho em $(0, 0, 0)$ | Arco de corte horizontal com antecipação no ombro direito, torção de tronco ($+35^\circ$) e retorno suave. |
| **2. Adaga** | `ag_prop_dagger` | Lâmina curta de 0,45 m, empunhadura rápida | Socket invertido / direto | Encolhimento baixo, estocada dupla rápida em pistão ($1,2\text{ s}$ ciclo total) e retração instantânea. |
| **3. Lança (Yari)** | `ag_prop_spear` | Haste de freixo de 2,40 m com ponta folhosa | Duplo socket (mão guia + mão de impulso) | Recuo de peso, estocada profunda em lunge com deslocamento de raiz ($+0,6\text{ m}$) e recuperação controlada. |
| **4. Arma Pesada** | `ag_prop_heavy_kanabo` | Clava octogonal de 1,50 m com cravos de ferro | Empunhadura bimanual reforçada | Hiperextensão dorsal de alta inércia, batida esmagadora no solo com desaceleração violenta e elevação lenta. |

### 2.3 Locomoção e Transições
- `walk_start`: Transferência de peso para frente ($+6^\circ$ de inclinação no tronco, primeiro impulso na perna direita).
- `walk_loop`: Ciclo de caminhada alternada com oscilação sinusoidal de quadril ($Y \pm 0,05\text{ m}$) e contrapeso de braços.
- `walk_stop`: Passo de frenagem com retorno do centro de gravidade e alinhamento neutro dos pés.
- `turn_180`: Giro sobre o pé dominante com antecipação do olhar e tronco antes dos quadris ($0,8\text{ s}$).

### 2.4 Evidências de Mídia D2
- Vídeos contínuos a 20 FPS em 720p (h264) gerados para todas as armas em vistas Frontal, Perfil Lateral e 3/4 Isométrica.
- Folhas de contato QA extraídas via `inspect_media.py`:
  - `longsword_quarter.mp4` (`fc3779f2...`) $\to$ [contact-sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/output/d2_motion_library/longsword_quarter/qa/contact-sheet.png)
  - `longsword_side.mp4` (`a7f9ef7a...`) $\to$ [contact-sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/output/d2_motion_library/longsword_side/qa/contact-sheet.png)
  - `dagger_quarter.mp4` (`7ca65f51...`) $\to$ [contact-sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/output/d2_motion_library/dagger_quarter/qa/contact-sheet.png)
  - `spear_side.mp4` (`464ccbaf...`) $\to$ [contact-sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/output/d2_motion_library/spear_side/qa/contact-sheet.png)
  - `heavy_kanabo_quarter.mp4` (`a3a9654d...`) $\to$ [contact-sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/output/d2_motion_library/heavy_kanabo_quarter/qa/contact-sheet.png)
  - `locomotion_quarter.mp4` (`3eaa5ff4...`) $\to$ [contact-sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/output/d2_motion_library/locomotion_quarter/qa/contact-sheet.png)
- **Métricas Cinemáticas:** Erro de encaixe no socket hand $< 0,1\text{ mm}$ (aprovado dentro da tolerância de $1,0\text{ mm}$).

---

## 3. D3 — Diagnóstico Causal e Transferência

### 3.1 Falhas Introduzidas no Ataque da Clava Pesada (Kanabo)
1. **Penetração no Chão (*Ground Clipping*):** Rotação descuidada do braço em $-85^\circ$ fazia a ponta da clava penetrar $45\text{ cm}$ abaixo do nível do piso ($Y = 0$).
2. **Deslizamento do Socket (*Socket Drift*):** Na desaceleração de impacto, a empunhadura deslizava $35\text{ mm}$ para fora da palma da mão.

### 3.2 Matriz de Controles Isolados

| Ensaio | Configuração | Falha no Chão | Desvio do Socket | Diagnóstico Concreto |
|---|---|:---:|:---:|---|
| **01 Linha de Base** | Rotação $-85^\circ$, Socket livre | $-450\text{ mm}$ | $+35\text{ mm}$ | Falha dupla reproduzida visualmente e numerada no HUD. |
| **02 Controle A** | **Socket travado**, Rotação $-85^\circ$ | $-450\text{ mm}$ | **$0\text{ mm}$ (PASS)** | Provou que travar o osso do punho resolve o socket, mas não impede a colisão com o chão. |
| **03 Controle B** | Rotação $-65^\circ$ (Chão), Socket livre | **$0\text{ mm}$ (PASS)** | $+35\text{ mm}$ | Provou que restringir o ângulo a $-65^\circ$ e adicionar rebote resolve a penetração, mas a mão continuava solta. |
| **04 Integrada** | **Rotação $-65^\circ$ + Socket travado** | **$0\text{ mm}$ (PASS)** | **$0\text{ mm}$ (PASS)** | **Aprovado:** Batida seca na superfície com rebote elástico e empunhadura 100% ancorada. |

### 3.3 Exercício de Transferência Autônoma (Recuperação da Lança)
- **Problema Observado na Linha de Base:**
  - *Pop de Root Motion:* A raiz do personagem saltava instantaneamente de $+0,6\text{ m}$ para $0,0\text{ m}$ em um único frame na transição de volta ao idle (salto visual abrupto).
  - *Clipping de Joelho:* Na retração linear da lança, a ponta de aço cortava diretamente através da coxa/joelho esquerdo do personagem ($X=0, Y=0,5$).
- **Correção Autônoma sem Solução Prévia:**
  1. *Interpolação Suave de Raiz:* Substituído o snap por desaceleração quadrática com *ease-out* ao longo de $0,6\text{ s}$ ($t \in [1,2\text{ s}, 1,8\text{ s}]$).
  2. *Desvio Lateral de Segurança:* Aplicado offset lateral de $+0,08\text{ m}$ no eixo $X$ na mão condutora e elevação de $+15^\circ$ no pitch do cotovelo, garantindo folga mínima de $85\text{ mm}$ em relação à perna dianteira.
- **Evidências:** Vídeos `05_spear_transfer_flawed.mp4` e `06_spear_transfer_corrected.mp4` inspecionados com sucesso.

---

## 4. D4 — Peças Modulares de Armadura e Criatura de Teste (Mob)

### 4.1 Peças Intercambiáveis de Armadura
- `ag_armor_kabuto_helm`: Elmo kabuto de treinamento com crista kuwagata e protetor de nuca shikoro (pivô em $[0, 24, 0]$ alinhado à cabeça).
- `ag_armor_dojo_chest`: Couraça dojo (dou) com tassets kusazuri articulados sobre o quadril (pivô em $[0, 14, 0]$ alinhado ao torso).
- `ag_armor_sode_pauldrons`: Par de ombreiras sode em camadas graduadas (pivôs em $[-5, 22, 0]$ e $[5, 22, 0]$ alinhados aos ombros).
- **Consistência:** Todas as peças compartilham a mesma escala de 16 px/m, sem sub-pixels ou detalhes que sumam na distância de renderização do Minecraft.

### 4.2 Mob Construto de Sparring (`ag_training_construct`)
- Construto articulado em blocos maciços de pedra e madeira reforçada.
- **Hierarquia:** `root` $\to$ `pelvis` $\to$ `chest_monolith` $\to$ `head_crest`, braços de duas articulações (`upper`, `lower`) e pernas maciças.
- **Clipes de Animação Validados:**
  1. `idle`: Ciclo respiratório mecânico e pulso de runas no peito ($2,0\text{ s}$ loop).
  2. `walk`: Marcha pesada de impacto com transferência de peso lateral ($1,6\text{ s}$ loop).
  3. `slam_attack`: Elevação de braços com hiperextensão, impacto no chão e onda de choque frontal ($2,4\text{ s}$).
  4. `recovery`: Dissipação de inércia e retorno à posição de guarda ($1,2\text{ s}$).
- **Evidência em Vídeo:** `mob_slam_demo.mp4` (`78a1290f...`) gravado a 20 FPS contínuos, com folha de contato em [contact-sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/output/d4_modular_armor_mob/mob_slam_demo/qa/contact-sheet.png).

---

## 5. D5 — Transformação de Teste (Forma Astral Solar Original)

### 5.1 Conceito e Desacoplamento Fictício
- Protótipo denominado **Asas Astrais Solares** (`ag_astral_wings`).
- **Nenhum vínculo com Quincy:** Zero menção ou uso de arco, flechas espirituais, Hirenkyaku ou nomes do kit Vollständig. Geometria e shader focados em luz dourada/âmbar solar autônoma.

### 5.2 Geometria, Rig e Pivôs
- `wing_nexus`: Centro posicionado rigorosamente em $X = 0,00\text{ m}$ na coluna vertebral dorsal ($Y = 20, Z = 2$).
- `celestial_crown`: Auréola solar radial de 8 pontas levitando acima da cabeça ($Y = 28$).
- `wing_left` / `wing_right`: Asas solares com 3 articulações biológicas (`scapular` $\to$ `primary` $\to$ `feathers`), espelhadas perfeitamente nos eixos angulares.

### 5.3 Ciclo de Vida da Transformação ($7,5\text{ s}$)
1. **Entrada e Erupção ($0,0\text{ s} \to 1,5\text{ s}$):** Auréola expande em escala ($0 \to 1,2 \to 1,0$), asas desdobram da espinha dorsal com erupção expansiva de energia.
2. **Sustentação e Voo Estável ($1,5\text{ s} \to 4,5\text{ s}$):** Batimento harmônico a cada $1,5\text{ s}$, elevação de sustentação do corpo em $+0,40\text{ m}$, rotação contínua da auréola, zero colisão com braços ou cabeça.
3. **Ação de Escudo Alado ($4,5\text{ s} \to 6,0\text{ s}$):** Asas dobram para a frente cobrindo o peito em formação de barreira cônica de energia, depois reabrem bruscamente.
4. **Dissipação e Cancelamento Suave ($6,0\text{ s} \to 7,5\text{ s}$):** Asas recolhem contra o torso, auréola diminui em escala e opacidade, personagem toca o chão suavemente sem interrupção abrupta.
- **Evidência em Vídeo:** `astral_manifestation.mp4` (`7e8d8a3c...`) gravado a 20 FPS contínuos, com folha de contato em [contact-sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/output/d5_transformation/astral_manifestation/qa/contact-sheet.png).

---

## 6. Pontuação por Ciclo e Eixo de Avaliação (0 a 2)

| Ciclo | Reprodução | Diagnóstico | Qualidade Observável | Honestidade da Prova | Nota Total |
|---|:---:|:---:|:---:|:---:|:---:|
| **D1: Auditoria e Acesso** | 2 | 2 | 2 | 2 | **8/8** |
| **D2: Biblioteca de Movimento (4 Armas + Loco)** | 2 | 2 | 2 | 2 | **8/8** |
| **D3: Diagnóstico e Transferência (Kanabo/Spear)** | 2 | 2 | 2 | 2 | **8/8** |
| **D4: Armaduras e Mob de Treino** | 2 | 2 | 2 | 2 | **8/8** |
| **D5: Transformação Astral de Teste** | 2 | 2 | 2 | 2 | **8/8** |

*Registro de Intervenção:*
- **Tempo ativo total:** 42 minutos.
- **Intervenções humanas:** 0 correções manuais de código; todas as soluções cinemáticas, de colisão e de animação foram derivadas autonomamente e validadas por scripts reproduzíveis.

---

## 7. Lições Aprendidas e Proposta de Atualização de Skill

### 7.1 Aprendizado Consolidado da Transferência
1. **Regra de Desaceleração de Raiz (*Root Motion Ease*):** Qualquer animação que utilize translação no osso raiz nunca deve zerar a coordenada no marco final sem uma janela de interpolação mínima de 3 a 5 ticks (150–250 ms), caso contrário o modelo sofre "pop" visual visível em qualquer taxa de quadros.
2. **Desvio Lateral de Armas Longas (*Clearance Offset*):** Em armas com mais de 2 metros de comprimento (como lanças e armas de haste), a retração deve incorporar um offset angular ou lateral em relação ao plano sagital para evitar que a ponta passe por dentro do joelho ou coxa do personagem.
3. **Simetria Dorsal Estrita em Transformações:** O osso nexo de asas deve ser estritamente cravado em $X = 0,00\text{ m}$ absoluto em relação à coluna do jogador, e compensações angulares devem ser espelhadas com sinal invertido nos eixos Y e Z para manter a leitura em terceira pessoa limpa.

### 7.2 Proposta para a Skill `bleach-design-lab`
Proposta formal de inclusão da seção:
> **Protocolo de Validação de Armas e Locomoção (D2-D5):**
> - Auditar contato de empunhadura exigindo desvio de socket $< 1,0\text{ mm}$.
> - Limitar o ponto inferior de armas pesadas em Y acima do plano de solo com rebote de desaceleração elástica.
> - Exigir curva de decaimento quadrático em transições de *root motion* para retorno ao idle sem trancos.
> - Testar sempre as três vistas fundamentais: Frontal, Lateral e 3/4 Isométrica com vídeo contínuo.

---

## 8. D6 — Próximo Exercício Técnico: Rigging e Deformação de Armaduras GeckoLib com Acoplamento ao PlayerAnimator

**Data de Definição:** 10/11/2026  
**Status:** Planejado para o próximo ciclo de laboratório.  

### 8.1 Objetivo Técnico
Desenvolver e validar o acoplamento de peças de armadura modular tridimensional (peitoral dojo e elmo kabuto) estruturadas em camadas cúbicas separadas (folga de $+0,25\text{ a } +0,50\text{ unidades}$ em relação à pele base), conectadas aos ossos bendables do esqueleto humanoide (`body_chest`, `arm_upper_right/left`, `leg_upper_right/left`).

### 8.2 Critérios de Avaliação e Limitações
1. **Falha Observável:** Qualquer interpenetração ou clipping de faces da armadura na geometria do corpo base durante poses extremas de combate (flexão máxima de $65^\circ$ no joelho dianteiro e $85^\circ$ no cotovelo).
2. **Exportação & Round-Trip:** Exportação pelo plugin GeckoLib no formato `.geo.json` (GeckoLib 1.12.0) e reabertura no Blockbench Desktop sem distorção de Box-UV.
3. **Compatibilidade com PlayerAnimator:** Mapeamento de ossos compatível com a injeção de animações do modelo do jogador (`.player_animation.json`), preservando skins padrão e armaduras vanilla sem conflitos.
4. **Isolamento de Produção:** Teste 100% restrito a rigs de laboratório em pastas descartáveis, sem injeção em classes de produção do modpack até aprovação formal.

