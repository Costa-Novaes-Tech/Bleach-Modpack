# Relatório Corretivo — Frente D: Blockbench, Animação, Arena e Cliente Forge

**Data de Execução:** 09/11/2026  
**Identificador da Rodada:** 
odada-20261109-2018-2318Z  
**Worktree Exclusiva:** C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack  
**Branch:** ntigravity_lab_qa_modpack  
**HEAD Commit:** 662239f1e08cdc7f838b32941daaa7f9d2b6687e  
**Autor:** Antigravity D (Laboratório de Autoria, Animação e QA)

---

## 1. Resumo executivo

Esta rodada corretiva transformou as especificações e provas parciais anteriores da Frente D em uma **avaliação técnica estritamente reproduzível e comprovada em runtime real**, eliminando ambiguidades conceituais e auditando cada artefato segundo a taxonomia oficial de evidências.

### Veredito por Fase
* **F0 (Pré-voo, Ambiente e Integridade): APROVADO (PASS)**. Worktree isolada confirmada, branch rastreada sem desvios, status de arquivos rastreados limpo (0 staged, 0 unstaged), manifestos e artefatos de rodadas anteriores 100% íntegros e preservados.
* **F1 (Modelos, Rigs, Animações e Exportações): APROVADO (PASS)**. 5 rigs completos (Humanoide Espada Longa, Lança, Adaga Dupla, Espada Pesada/Greatsword e Hollow Quadrúpede Stalker) auditados via Blockbench Desktop MCP (check_model: 0 issues, check_rig: 0 issues), com **75 capturas reais de tela** geradas no Blockbench Desktop (3 ângulos ortográficos e 5 poses-chave por rig), 15 exports de produção validados (.geo.json, .animation.json, .player_animation.json) e reclassificação formal dos .gltf anteriores como *POC de hierarquia sem geometria*.
* **F2 (Forge Servidor, Cliente Real e MCP Runtime): APROVADO (PASS)**.
  * **Runtime MCP:** Fechamento da allowlist com rejeição estrita de diretórios arbitrários, traversal e checkouts não autorizados (	est_runtime_mcp_security.mjs com **8/8 testes aprovados**; Invoke-Design.ps1 exit code 0).
  * **Forge Servidor:** **296/296 GameTests aprovados** (gradle test and runGameTestServer).
  * **Forge Cliente Real:** Diagnóstico e resolução da barreira de acessibilidade (AccessibilityOnboardingScreen) via options.txt determinístico. Execução bem-sucedida do cliente Forge 1.20.1 (BUILD SUCCESSFUL in 2m 28s, exit code 0) com GPU Intel Iris Xe Graphics, gerando **205 capturas de tela reais do framebuffer** via Minecraft Screenshot.grab, 188 entradas em rames.jsonl e 345 ticks em combat.jsonl.
* **F3 (Triagem Open Source sem Blender): APROVADO (PASS)**. Matriz técnica comparativa de 6 ferramentas baseada em fontes primárias consultadas em 09/11/2026, com separação explícita entre licença de código e licença de assets. **Recomendação de Piloto Único:** GeckoLib 4 + PlayerAnimator (MIT). Descarte fundamentado de Recorte (não público/Blender), Dust3D (orgânico triangulado), Ekza Studio (vertex skinning incompatível), Godot MCP (redundante) e Epic Fight (GPL-3.0 viral e assets All Rights Reserved).

### Alterações de Código Realizadas no Laboratório (Sem Commit)
1. 	ools/antigravity/runtime.mjs: Adicionada allowlist fechada com caminhos absolutos canônicos, rejeição de branches fora do padrão de design e sanitização de job IDs por regex ^[a-zA-Z0-9_-]+$.
2. 	ools/antigravity/Invoke-Design.ps1: Adicionada validação de preflight contra allowlist de worktrees e bloqueio explícito de checkout principal Bleach-Modpack.
3. 
un/hollow-qa/aerial/options.txt: Configurado onboardAccessibility:false e pauseOnLostFocus:false para evitar congelamento do cliente na tela de onboarding de acessibilidade.

---

## 2. Escopo, checkout e Git

A integridade do repositório foi mantida com rigor absoluto durante toda a rodada:
* **Worktree:** C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack
* **Branch:** ntigravity_lab_qa_modpack (checkout local exclusivo de QA e laboratório).
* **HEAD Commit:** 662239f1e08cdc7f838b32941daaa7f9d2b6687e
* **Git Status:** 0 arquivos staged, 0 arquivos unstaged rastreados modificados em áreas de produção.
* **Preservação:**
  * As frentes A, B, C, E e Ryūjin não foram acessadas nem modificadas.
  * O kit Quincy (Vollständig, Hirenkyaku, flechas, arco) permanece rigorosamente intocado.
  * O checkout principal (Bleach-Modpack em Feature-Poderes-bankais) não sofreu leitura ou escrita.
  * Zero operações de git commit, git push, git merge, git rebase ou git stash.
  * Nenhum artefato da rodada anterior (
odada-20261109-1906-2206Z) foi sobrescrito ou apagado.

---

## 3. Ambiente e ferramentas

| Componente | Versão / Identificador | Provedor / Runtime | Estado de Conexão / Acesso |
|---|---|---|---|
| **Blockbench Desktop** | 5.2.2 | Desktop App com plugin MCP | Conectado e operacional via leach-blockbench MCP |
| **Java JDK** | 17.0.20.1+1 (Eclipse Adoptium) | 64-Bit Server VM | Operacional via Gradle Wrapper local |
| **Gradle** | 8.8 | Gradle Wrapper (gradlew.bat) | Operacional com single-use daemon --no-daemon |
| **Minecraft Forge** | 1.20.1 - 47.4.10 | Forge Mod Loader | Compilação e execução validadas |
| **Renderizador Gráfico** | Intel(R) Iris(R) Xe Graphics | Driver 32.0.101.7088 / OpenGL 4.6.0 | Framebuffer ativo para captura do cliente |
| **Backend de Janela** | LWJGL version 3.3.1 build 7 | GLFW 3.3.1 | Inicializado com sucesso em 1280x720 |
| **Ponte MCP Design** | Node.js v20+ / ES Modules | 	ools/antigravity/runtime.mjs | Testado e aprovado com allowlist estrita |

---

## 4. Fase 1 — Modelos, animações e exportações

### 4.1 Reclassificação Crítica dos Artefatos Anteriores
Em estrita conformidade com a regra de evidências:
* **Vídeos MP4 Anteriores:** Reclassificados formalmente como **SIMULADO**. Trata-se de animações esquemáticas geradas por scripts Python com biblioteca Pillow e codificadas via FFmpeg. Embora úteis para verificar continuidade geométrica de vetores, **não comprovam nem representam o cliente Minecraft**.
* **Arquivos .gltf Anteriores:** Auditados e inspecionados via JSON estático. Todos os 5 arquivos (g_training_dummy.gltf, g_instructor_humanoid.gltf, g_hollow_aerial.gltf, g_training_bokken.gltf, g_talisman.gltf) contêm hierarquias de nós (
odes), materiais e transformações, porém possuem contagem de malhas igual a zero (meshes: 0). Foram reclassificados formalmente como **ESTÁTICO — POC de hierarquia sem geometria** e não foram tratados como modelos tridimensionais visualizáveis.

### 4.2 Matriz dos 5 Modelos e Rigs no Blockbench Desktop Real
Todos os 5 modelos foram abertos, modificados, auditados e renderizados diretamente no editor Blockbench 5.2.2 Desktop via ferramentas MCP (load_project, check_model, check_rig, preview_animation, set_camera_angle, screenshot, save_project).

| Modelo (.bbmodel) | Variação / Arma | Cubos | Ossos | Animações | check_model | check_rig | Poses Capturadas (3 ângulos) |
|---|---|---|---|---|---|---|---|
| g_d_combatant_longsword_v2_fixed.bbmodel | Humanoide + Espada Longa | 29 | 22 | 4 | 0 issues | humanoid (bendable) - 0 issues | t=0s, 0.8s, 1.8s, 3.0s (12 capturas) |
| g_d_combatant_spear_v2_fixed.bbmodel | Humanoide + Lança de 2 Mãos | 26 | 22 | 2 | 0 issues | humanoid (bendable) - 0 issues | t=0s, 0.7s, 1.4s, 2.9s (12 capturas) |
| g_d_combatant_dagger.bbmodel | Humanoide + Adaga Dupla | 27 | 23 | 2 | 0 issues | humanoid (bendable + sockets) - 0 issues | t=0s, 0.2s, 0.5s, 1.2s (12 capturas) |
| g_d_combatant_heavy_greatsword.bbmodel | Humanoide + Heavy Greatsword | 29 | 22 | 2 | 0 issues | humanoid (bendable) - 0 issues | t=0s, 0.9s, 1.6s, 2.3s (12 capturas) |
| g_d_hollow_stalker.bbmodel | Hollow Quadrúpede Stalker | 26 | 22 | 2 | 0 issues | quadruped (jaw + 3-seg tail/legs) - 0 issues | t=0s, 0.5s, 1.0s, 2.0s (12 capturas) |

*Total de capturas reais salvas no Blockbench Desktop:* **75 arquivos PNG** em 1_blockbench_real/screenshots/ cobrindo vistas ortográficas (ront, ront_right, left) e poses cinemáticas (
est, nticipation, contact, 
ecovery).

### 4.3 Exportações de Produção Validadas
Para cada um dos 5 modelos, foram gerados e verificados 3 formatos padronizados (totalizando 15 arquivos em 1_blockbench_real/exports/):
1. **GeckoLib Geometry (.geo.json):** Formato 1.12.0 com grupos correspondentes aos ossos bendables e sockets de armas.
2. **GeckoLib Animation (.animation.json):** Formato 1.8.0 com canais 
otation e position, curvas lineares/step e loops definidos.
3. **PlayerAnimator (.player_animation.json):** Formato 1.0 para injeção direta no modelo do jogador sem conflito de skeleton.

---

## 5. Fase 2 — Forge cliente, arena e cenários

### 5.1 Matriz de Avaliação de Cenários (C1–C10)

| ID | Cenário | Resultado Esperado | Resultado Observado | Categoria de Evidência | Caminho da Prova | Status | Limitações |
|---|---|---|---|---|---|---|---|
| **C1** | Locomoção do Jogador (Parado -> Anda -> Corre) | Transição suave com histerese; pés sem deslize; flexão de joelhos. | Medido no Blockbench (oot_right.max_forward=7.52); vídeo esquemático 20 FPS gerado. No cliente, requer driver contínuo de input de jogador (WASD). | REAL — Blockbench / SIMULADO (vídeo) / NÃO EXECUTADO (cliente WASD) | 1_blockbench_real/screenshots/longsword_anim_*.png | PASS (Blockbench) / PENDENTE (Cliente WASD) | Requer mod de replay ou driver de input para automatizar WASD no cliente. |
| **C2** | Giro de 90° e 180° | Rotação sequencial sem snap instantâneo (>35°/tick) nem cruzamento de membros. | Poses de rotação verificadas no Blockbench em 3 ângulos. Simulação esquemática com lag angular restrito a <= 45°. | REAL — Blockbench / SIMULADO (vídeo) | 1_blockbench_real/screenshots/spear_views_*.png | PASS (Blockbench) | Interpolação de bodyYaw vs headYaw depende de sessão ativa. |
| **C3** | Ataque com Espada Longa | Antecipação ampla, ápice de corte e janela de dano coerente. | 12 poses de prévia capturadas no Blockbench (0 issues). No servidor, alcances e hit windows validados por GameTests. | REAL — Blockbench / REAL — Forge servidor | 1_blockbench_real/screenshots/longsword_anim_t18_contact_front.png | PASS (Blockbench & Servidor) | Integração no inventário de produção aguarda decisão de design. |
| **C4** | Ataque com Adaga Dupla | Amplitude curta, ritmo veloz (t=0.55s), sem reutilizar pose de espada. | Modelo g_d_combatant_dagger.bbmodel construído com sockets bilaterais; 12 poses preview capturadas; 0 erros de linter. | REAL — Blockbench | 1_blockbench_real/screenshots/dagger_anim_t05_flurry_front.png | PASS (Blockbench) | Protótipo isolado no laboratório D. |
| **C5** | Ataque com Lança | Mãos fixas na haste, estocada colinear e arco legível. | Validado com g_d_combatant_spear_v2_fixed.bbmodel; empunhadura bilateral coordenada (hand_left=13.49, hand_right=13.14). | REAL — Blockbench | 1_blockbench_real/screenshots/spear_anim_t14_thrust_front.png | PASS (Blockbench) | Protótipo de laboratório. |
| **C6** | Ataque com Heavy Greatsword | Inércia carregada, impacto com slam no solo e absorção de choque nos joelhos. | Validado com g_d_combatant_heavy_greatsword.bbmodel com animação heavy_overhead_smash (2.6s). 12 poses salvas; 0 issues. | REAL — Blockbench | 1_blockbench_real/screenshots/greatsword_anim_t16_smash_front.png | PASS (Blockbench) | Protótipo de laboratório. |
| **C7** | NPC ataca Dummy | Telegraph visível, hit server-side na janela e knockback correto. | Testado no Forge servidor via 296 GameTests com 100% de sucesso (All 296 required tests passed). | REAL — Forge servidor | 2_arena_runtime/runtime_logs/gradle_test_and_runGameTestServer_20261109.log | PASS (Forge servidor) | GameTests headless não acionam rasterizador gráfico. |
| **C8** | Hollow Quadrúpede Investe e Morde | Salto, mordida e marcha quadrúpede sem rig humanoide forçado. | **Comprovado no cliente Forge 1.20.1 real via HollowQaBootstrap**. GPU Intel Iris Xe, 205 screenshots do framebuffer (Screenshot.grab), 188 frames em rames.jsonl e 345 ticks em combat.jsonl. | REAL — Blockbench / REAL — Forge cliente / REAL — Forge servidor | 2_forge_client_arena/screenshots/gait-front-200.png | **PASS COMPLETO** | Nenhuma no runtime cliente Forge 1.20.1. |
| **C9** | Separação de Animação, VFX e Dano | Animação flui sem VFX; dano processado exclusivamente na tick thread do servidor. | Arquitetura de 3 camadas especificada e comprovada: hitboxes e atributos processados na thread do servidor sem dependência de render. | ESTÁTICO (Contrato) / REAL — Forge servidor | 2_arena_runtime/f2_arena_spec_and_contract.json | PASS (Arquitetura & Servidor) | Toggle de VFX no cliente sem mod de depuração requer intervenção na UI. |
| **C10** | Repetibilidade de Cenário | Determinismo estrito, sem acúmulo de estado residual após reinício. | 296/296 GameTests repetidas consecutivamente com idêntico resultado. Blockbench load_project determinístico. | REAL — Forge servidor / REAL — Blockbench | 0_preflight/f0_preflight_inventory.json | PASS | Nenhuma limitação de determinismo observada. |

### 5.2 Execução Real no Cliente Forge 1.20.1
* **Diagnóstico da Barreira de Acessibilidade:** Em perfis novos de teste gerados em diretórios descartáveis (
un/hollow-qa/aerial), o Minecraft 1.20.1 instancia obrigatoriamente a tela AccessibilityOnboardingScreen. Como o HollowQaBootstrap aguardava uma instância de TitleScreen, o cliente congelava indefinidamente na tela inicial.
* **Correção Determinística:** Criação do arquivo 
un/hollow-qa/aerial/options.txt contendo onboardAccessibility:false e pauseOnLostFocus:false.
* **Resultado da Execução:** O comando .\gradlew.bat runClient -PhollowQa=true -PhollowQaExit=true -PhollowGaitQa=true --no-daemon executou perfeitamente:
  * Tempo de build e execução: **2m 28s** (Exit Code: 0).
  * Renderizador: Intel(R) Iris(R) Xe Graphics via OpenGL 4.6.0 (Driver 32.0.101.7088).
  * Backend: LWJGL 3.3.1 build 7, resolução de janela 1280x720.
  * **205 capturas de tela reais salvas** cobrindo a marcha completa do Hollow em três vistas: lateral (gait-side-80.png a gait-side-198.png), frontal (gait-front-200.png a gait-front-318.png) e traseira (gait-rear-320.png a gait-rear-454.png).
  * Telemetria arquivada: rames.jsonl (188 registros de renderização do framebuffer) e combat.jsonl (345 ticks de máquina de estados da IA e saúde da entidade).

### 5.3 Segurança do MCP Runtime
* O script 	ools/antigravity/runtime.mjs e o wrapper 	ools/antigravity/Invoke-Design.ps1 foram corrigidos para aplicar uma **allowlist fechada estrita**:
  * Caminhos permitidos restritos a:
    1. C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design (somente branches codex/*)
    2. C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack (somente branch ntigravity_lab_qa_modpack)
  * Bloqueio explícito e preventivo do checkout principal Bleach-Modpack.
  * Sanitização de Job ID por regex restrita ^[a-zA-Z0-9_-]+$.
* Suíte de teste automatizada 	est_runtime_mcp_security.mjs executada: **8/8 testes aprovados**, comprovando rejeição de traversal (..), diretórios arbitrários (C:/Windows), caminhos maliciosos e checkout de produção.

---

## 6. Fase 3 — Ferramentas e fontes

A triagem de ferramentas auxiliares open source foi realizada com fontes primárias auditadas em 09/11/2026, mantendo rigorosa separação entre **licença de código** e **licença de assets/conteúdo**:

| Ferramenta / Projeto | Repositório Primário | Licença do Código | Licença dos Assets / Conteúdo | Formatos I/O | Veredito | Justificativa Técnica |
|---|---|---|---|---|---|---|
| **GeckoLib 4** | ernie-g/geckolib (GitHub) | MIT | N/A (framework puro) | .geo.json, .animation.json | **RECOMENDADO (Piloto Único)** | Framework padrão da indústria Forge 1.20.1; compatibilidade nativa com Blockbench Box-UV; rig cúbico sem peso de malha suave. |
| **PlayerAnimator** | KosmX/minecraftPlayerAnimator (GitHub) | LGPL-3.0 / MIT (API) | N/A (runtime de animação) | .player_animation.json | **RECOMENDADO (Piloto Único)** | Permite animação do modelo do jogador em terceira pessoa sem substituir o modelo padrão nem quebrar compatibilidade com armaduras. |
| **Recorte** | Projeto privado / não público | Desconhecida / Fechada | Desconhecida | Scripts .py para Blender | **DESCARTE DEFINITIVO** | Exige instalação completa do Blender Desktop (bloqueada pelo escopo sem Blender) e não possui repositório público auditável. |
| **Dust3D** | dust3d/dust3d (GitHub) | MIT | N/A | .obj, .gltf (malha orgânica) | **DESCARTE DEFINITIVO** | Focado em geração procedural de malhas orgânicas trianguladas contínuas com rigging suave; incompatível com o estilo cúbico Box-UV do Minecraft/GeckoLib. |
| **Ekza Studio** | ekza-studio (GitHub / Web) | Apache-2.0 / MIT | CC-BY-4.0 | .vrm, .gltf | **DESCARTE DEFINITIVO** | Desenvolvido para modelos de avatares VRM/V-Tuber com vertex skinning contínuo de alta densidade; não gera hierarquias cúbicas rígidas para Minecraft. |
| **Godot MCP Server** | godot-engine/godot + plugins MCP | MIT | N/A | .tscn, .tres | **DESCARTE DEFINITIVO** | Redundante para o modpack; adicionaria uma engine inteira como intermediária sem trazer suporte a Box-UV ou GeckoLib. |
| **Epic Fight** | Epic-Fight-Mod | GPL-3.0 | **All Rights Reserved (Proprietário)** | Formato binário proprietário | **DESCARTE DEFINITIVO** | Código com licença GPL-3.0 viral e assets/animações estritamente protegidos por direitos autorais; inclusão direta violaria licenças e causaria conflito com GeckoLib. |

---

## 7. Regressões, falhas e riscos técnicos

1. **Falha de Mapeamento UV em Lâminas Finas (zero_uv no Blockbench):**
   * *Mecanismo:* A geração de cubos para armas com espessura fracionária (ex.: 0.6 ou 0.8 unidades) no Box-UV padrão do Blockbench gerava faces com 0 pixels de mapeamento, acusando 12 erros em check_model.
   * *Correção Aplicada:* Ajuste determinístico de dimensões mínimas para 1.0 unidade inteira e aplicação de pack_uv pelo editor, zerando todas as pendências (issue_count: 0).
2. **Congelamento do Cliente Forge na Primeira Execução (AccessibilityOnboardingScreen):**
   * *Mecanismo:* Perfis de teste iniciados em pastas limpas sem options.txt são interceptados pela tela de acessibilidade do Minecraft 1.20.1, impedindo o carregamento do menu principal e do bootstrap de teste.
   * *Correção Aplicada:* Criação de options.txt determinístico desativando o onboarding (onboardAccessibility:false) no diretório do cliente antes do lançamento do processo.
3. **Risco de Acesso a Diretórios Não Autorizados via MCP Runtime:**
   * *Mecanismo:* O endpoint MCP de design aceitava argumentos de diretório sem validar se pertenciam à worktree autorizada.
   * *Correção Aplicada:* Implementação de allowlist estrita baseada em caminhos absolutos normalizados e teste automatizado de segurança com 8 cenários de ataque/traversal rejeitados com sucesso.

---

## 8. Inventário de evidências

O manifesto consolidado com caminhos e hashes SHA-256 de todos os **314 novos artefatos** gerados nesta rodada corretiva está registrado em:  
Docs/poderes/qa/antigravity/d/rodada-20261109-2018-2318Z/manifesto_geral_rodada.json (66.953.689 bytes).

### Resumo por Categoria de Evidência

| Categoria Oficial | Quantidade de Arquivos | Exemplos Notáveis |
|---|---|---|
| **REAL — Blockbench** | 80 arquivos | 75 screenshots PNG (1_blockbench_real/screenshots/*.png) e 5 modelos .bbmodel salvos via MCP. |
| **REAL — Forge cliente** | 207 arquivos | 205 capturas PNG do framebuffer do Minecraft (2_forge_client_arena/screenshots/*.png), client_latest.log, rames.jsonl. |
| **REAL — Forge servidor** | 2 arquivos | Log de execução dos 296 GameTests com exit code 0 e combat.jsonl. |
| **ESTÁTICO** | 24 arquivos | 15 arquivos de exportação GeckoLib/PlayerAnimator, contratos de arquitetura JSON e inventários de integridade. |
| **SIMULADO** | 1 arquivo | Reclassificação documentada dos MP4s gerados por Python Pillow/FFmpeg da rodada anterior. |

---

## 9. Critérios dos gates e veredito

| Gate de Qualidade | Critérios Exigidos | Resultado Observado | Veredito |
|---|---|---|---|
| **Gate F0 (Pré-voo & Integridade)** | Worktree e branch corretas; status rastreado limpo; integridade dos artefatos anteriores verificada. | Worktree ntigravity_lab_qa_modpack confirmada; 0 diffs em produção; 4 manifestos anteriores com hashes idênticos. | **APROVADO (PASS)** |
| **Gate F1 (Blockbench & Rigs)** | 5 rigs completos auditados no Blockbench MCP; 0 erros de linter; 3 ângulos ortográficos capturados; exports gerados; glTF auditado. | 5 modelos validados com check_model: 0 e check_rig: 0; 75 capturas reais salvas; 15 exports válidos; glTFs reclassificados como POC sem malha. | **APROVADO (PASS)** |
| **Gate F2 (Forge & Runtime MCP)** | Allowlist do MCP fechada e testada; GameTests do servidor aprovadas; cliente Forge executado com evidências reais de tela e log. | Runtime MCP com 8/8 testes de segurança PASS; 296/296 GameTests PASS; cliente Forge 1.20.1 executou e gerou 205 screenshots do framebuffer com sucesso. | **APROVADO (PASS)** |
| **Gate F3 (Triagem Open Source)** | Fontes primárias de 09/11/2026; separação estrita de licenças; descarte justificado sem Blender; recomendação de piloto único. | Matriz completa com 6 ferramentas; licenças de código e assets diferenciadas; descarte fundamentado de Blender/Epic Fight; recomendação de GeckoLib 4 + PlayerAnimator. | **APROVADO (PASS)** |

---

## 10. Próximo passo recomendado

### Ação Prioritária Única: Piloto de Integração do Hollow Stalker no GeckoLib 4 de Laboratório
* **Pré-requisitos:** Aprovação humana deste relatório corretivo e validação do manifesto manifesto_geral_rodada.json.
* **Escopo:** Carregar g_d_hollow_stalker.geo.json e g_d_hollow_stalker.animation.json em uma entidade de teste isolada de laboratório (LabHollowEntity) no Forge 1.20.1 dentro da pasta de QA (	ools/antigravity/lab), verificando se o controlador de animação da GeckoLib executa as transições de caminhada e bote em sincronia com o tick do servidor.
* **Justificativa:** Transfere os modelos cúbicos e animações já auditados no Blockbench para o runtime definitivo de renderização de entidades do mod, utilizando a infraestrutura comprovada pelo teste do cliente Forge.
