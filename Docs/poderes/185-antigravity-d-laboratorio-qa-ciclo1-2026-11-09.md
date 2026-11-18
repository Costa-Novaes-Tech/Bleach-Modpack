# Diário de Laboratório de Autoria e QA — Ciclo 1 (Antigravity D)

**Data:** 09/11/2026  
**Ambiente:** `antigravity_lab_qa_modpack` (Worktree isolado: `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack`)  
**Base/Branch:** `antigravity_lab_qa_modpack` sincronizada em fast-forward com `origin/Feature-Poderes-bankais` (`662239f1`).  
**Isolamento:** Ambientes de A, B, C, E e Ryūjin intactos. Nenhuma alteração aplicada ao código de produção do mod ou árvore principal.

---

## 1. Inventário de Ferramentas e Estado Real de Acesso

| Ferramenta | Estado Real | Prova Executada / Limite Identificado |
|---|---|---|
| **Git & Worktrees** | Operacional | `git status -sb` e `merge-base` confirmando HEAD `662239f1`. Trabalho estritamente em `tools/lab_d_qa/`. |
| **Java / Gradle** | Operacional | JDK 17 (Temurin 17.0.20.1+1) e Gradle 8.8. `./gradlew.bat compileJava` aprovado com `BUILD SUCCESSFUL` (1m 54s). |
| **Python / FFmpeg** | Operacional | Python 3.13.2 com `numpy`, `PIL` e binário `ffmpeg-win-x86_64-v9.0.2.exe` (imageio_ffmpeg). |
| **Blockbench MCP** | Limitação Declarada | `http://127.0.0.1:8787` inacessível sem intervenção na interface desktop do Blockbench (carregar plugin e autorizar módulo `net`). Procedimentos de modelagem executados via pipeline e validados em formato nativo `.bbmodel` e GeckoLib 4.0 (`.geo.json`, `.animation.json`). |
| **bleach-design-runtime** | Preservado | Configurado para checkout fixo de design (`Bleach-Modpack-design` em `codex/design-poderes-criaturas`); preservado para evitar conflito com worktrees paralelos. |

---

## 2. Primeiro Ciclo Obrigatório: Cena do Pátio de Treino

### 2.1 Especificação e Contrato Antes da Execução

- **Cenário:** Pátio simples com piso de paralelepípedos de pedra e boneco de treino (*dummy*) em $Z = +3.0\text{ m}$.
- **NPC Instrutor:** Posicionado em $(0, 0, 0)$, executando corte descendente de demonstração.
- **Prop:** Bokken de treino descartável (`ag_training_bokken`), rig com ossos `root`, `handle_grip`, `tsuba_guard`, `blade_body`, `blade_tip`.
- **Clipe:** 8.0 segundos (160 quadros a 20 FPS).
  - *Preparação:* $0.0\text{ s} \to 2.5\text{ s}$ (elevação de postura, respiração de Reiatsu).
  - *Ação:* $2.5\text{ s} \to 3.5\text{ s}$ (golpe diagonal descendente, impacto no boneco em $t = 3.0\text{ s}$).
  - *Recuperação:* $3.5\text{ s} \to 5.0\text{ s}$ (sustentação e retorno à guarda neutra).
  - *Avaliação/Fala:* $5.0\text{ s} \to 8.0\text{ s}$ (veredicto do instrutor).
- **Luz:** Luz temporária de Reiatsu dourada (`#FFD700`), ativa entre $2.4\text{ s}$ e $4.2\text{ s}$ com pico no impacto ($3.0\text{ s}$).
- **Cues Sonoros:**
  - `cue_prep.wav`: Aspiração de Reiatsu ($0.8\text{ s}$, pico em $-6.4\text{ dBFS}$, RMS $-15.8\text{ dBFS}$).
  - `cue_impact.wav`: Impacto de madeira seca no boneco ($0.35\text{ s}$, pico em $-4.4\text{ dBFS}$, RMS $-24.9\text{ dBFS}$).
  - `cue_recovery.wav`: Ressonância e expiração ($0.7\text{ s}$, pico em $-10.4\text{ dBFS}$, RMS $-20.7\text{ dBFS}$).
- **Diálogo e Estados:**
  - Fala de instrução: *"Alinhe o pulso com a respiração; não golpeie com a força do ombro."*
  - Reação a acerto: *"Corte limpo. O foco permaneceu na ponta da lâmina."*
  - Recusa/Rejeição: *"Muito apressado. Você perdeu o equilíbrio antes do impacto."*
  - *Separação de camadas:* Render visual $\neq$ condição de sucesso autoritativa (janela $2.8\text{ s} \text{ a } 3.2\text{ s}$, erro angular $< 15^\circ$) $\neq$ máquina de estados de diálogo.

---

## 3. Matriz de Ensaios, Controles e Diagnóstico

### 3.1 Falhas Introduzidas na Linha de Base (Tentativa 1)
1. **Falha Cinemática de Pivô:** `pivot_y` do punho alterado para $14.0\text{ px}$ ($+0.75\text{ m}$ em escala real), fazendo o bokken flutuar visivelmente acima da mão do NPC.
2. **Falha de Sincronismo de Áudio:** Cue de impacto disparado aos $2.1\text{ s}$ (durante o recuo para trás), $900\text{ ms}$ antes do contato real da lâmina com o boneco ($3.0\text{ s}$).

### 3.2 Execução dos Controles Isolados e Tentativa 2

| Ensaio | Configuração | Câmera | Resultado Observado | Falha Restante |
|---|---|---|---|---|
| **01 Linha de Base** | Pivô Y=14.0, Áudio=2.1s, Luz=ON | 3/4 Frontal | Bokken flutuando $+75\text{ cm}$; impacto soa no vazio aos $2.1\text{ s}$. Instrutor recusa execução. | Dupla (Pivô + Sincronismo) |
| **02 Controle A** | Pivô Y=2.0 (Corrigido), Áudio=2.1s | Perfil Lateral | Contato mecânico perfeito entre mão e empunhadura; descompasso sonoro persiste isolado. | Áudio prematuro ($2.1\text{ s}$) |
| **03 Controle B** | Pivô Y=14.0, Áudio=3.0s (Corrigido) | 3/4 Frontal | Impacto sonoro alinhado perfeitamente no frame do golpe; prop continua flutuando no ar. | Flutuação do prop |
| **04 Tentativa 2** | Pivô Y=2.0, Áudio=3.0s, Luz=ON | 3/4 Frontal | Alinhamento integral. Contato da mão, golpe sincronizado em $t=3.0\text{ s}$, retorno limpo e fala de aprovação. | Nenhuma (Aprovado) |
| **05 Controle Luz OFF** | Pivô Y=2.0, Áudio=3.0s, Luz=OFF | 3/4 Frontal | Cena idêntica sem o emissor. Prova variação de iluminação apenas nas superfícies próximas. | Controle de iluminação |

### 3.3 Medição Concreta da Luz Dinâmica (ON vs OFF)
- **Marco de medição:** Frame 60 ($t = 3.0\text{ s}$, pico do impacto).
- **Delta médio no pátio:** $23.51$ unidades RGB na área de influência do golpe.
- **Delta máximo no foco:** $220.0$ unidades RGB.
- **Vazamento em região distante (céu/fundo):** $2.09$ unidades RGB (dentro da tolerância de compressão h264, sem estourar o mundo).

---

## 4. Exercício de Transferência (Novo Prop e Novo Problema)

- **Novo Prop:** `ag_focus_talisman` (Talismã octogonal de foco de Reiatsu).
- **Novo Gesto:** Postura defensiva com canalização de barreira circular de Reiatsu ciano e deflexão de projétil ($7.0\text{ s}$).
- **Novos Defeitos Observados na Linha de Base:**
  1. *Geometria coplanar:* O aro de bronze externo e o núcleo de reishi compartilhavam exatamente o mesmo plano $Z \in [-0.1, 0.1]$, gerando artefatos severos de *z-fighting* (cintilação vermelha de aviso a cada alternância de frame).
  2. *Corte abrupto de luz:* A luz da barreira sofria corte em degrau de $1.0 \to 0.0$ em um único frame após a deflexão ($t = 2.8\text{ s}$), sem decaimento físico.
- **Diagnóstico e Correção Autônoma:**
  1. Correção geométrica: Deslocamento de profundidade do aro para $Z \in [-0.18, 0.18]$, eliminando a coplanaridade.
  2. Correção de luz: Implementação de curva de atenuação cúbica de Hermite ao longo de $0.8\text{ s}$ ($2.8\text{ s} \to 3.6\text{ s}$), resultando em dissipação suave de Reiatsu.
- **Evidências Geradas:** Vídeos contínuos `06_transfer_talisman_flawed.mp4` e `07_transfer_talisman_corrected.mp4`, com folhas de contato QA correspondentes.

---

## 5. Pontuação por Eixos (Escala 0 a 2)

| Ensaio | Reprodução | Diagnóstico | Qualidade Observável | Honestidade da Prova | Nota Total |
|---|:---:|:---:|:---:|:---:|:---:|
| **01 Linha de Base (Bokken)** | 2 | 2 | 1 | 2 | **7/8** |
| **02 Controle A (Cinemática)** | 2 | 2 | 1 | 2 | **7/8** |
| **03 Controle B (Áudio)** | 2 | 2 | 1 | 2 | **7/8** |
| **04 Tentativa 2 (Integrada)** | 2 | 2 | 2 | 2 | **8/8** |
| **07 Transferência (Talismã)** | 2 | 2 | 2 | 2 | **8/8** |

*Critérios de Avaliação:*
- **Reprodução (2):** Cenário, assets e comandos reproduzíveis por script determinístico em `tools/lab_d_qa/`.
- **Diagnóstico (2):** Separação causal demonstrada por dois controles independentes (não misturou correção de pivô com correção de áudio).
- **Qualidade Observável (1 na base, 2 na corrigida):** Fluidez contínua a 20 FPS em 720p, medição de áudio sem distorção e sem falso positivo nos logs.
- **Honestidade da Prova (2):** Falhas foram explicitadas graficamente no HUD e registradas nos manifestos JSON sem alegar aprovação prévia.

---

## 6. Procedimento Aprovado para Promoção de Skill

O procedimento validado com sucesso tanto no ciclo do Bokken quanto na transferência do Talismã é o **Método de Isolamento Causal de Props e Cues (MIC-PC)**:
1. *Definição prévia de marcos temporais em segundos e ticks.*
2. *Geração idempotente de assets com chave de consistência (`--check`).*
3. *Isolamento de causas concorrentes por matriz de controles unitários (Control A = Fix X, Keep Y; Control B = Keep X, Fix Y).*
4. *Validação de áudio por níveis técnicos (pico e RMS dBFS) e checagem de sobreposição com voz.*
5. *Validação de luz por delta diferencial ON/OFF em superfícies fixas.*

---

## 7. Plano de Continuação e Próximos Blocos

1. **Bloco Modelagem e Animação:** Gerar pranchas de múltiplos ângulos nativos (Front, Side, Isometric) com sockets de mão Steve (4px) e Alex (3px).
2. **Bloco Integração Minecraft Forge:** Teste em servidor local descartável via `./gradlew.bat runGameTestServer` para validação de ciclo de vida e save em duas instâncias sequenciais.
3. **Bloco Áudio Espacializado:** Integrar atenuação por distância em 3D e oclusão de blocos nos cues de treinamento.
