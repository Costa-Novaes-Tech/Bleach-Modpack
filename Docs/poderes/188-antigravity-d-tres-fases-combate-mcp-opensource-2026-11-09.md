# Relatório Técnico Final — Frente D: Plano de Três Fases para Animação de Combate, Arena de Testes Minecraft/Forge, MCPs e Triagem Open Source (09/11/2026)

- **Identificador da Rodada:** `rodada-20261109-1906-2206Z`
- **Data/Hora (UTC / Local):** `2026-11-09T22:06:00Z` / `2026-11-09T19:06:00-03:00` (concluído às `19:54-03:00`)
- **Frente:** `Antigravity D — Autoria 3D, Animação de Combate, Arena de QA e Triagem de Ferramentas`
- **Pasta Exclusiva da Rodada:** `Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/`
- **Pasta Sandbox do Blockbench MCP:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/models/lab/antigravity/rodada_20261109_1906/`

---

## Seção A — Estado do Ambiente e Pré-Voo

### A.1. Git, Worktree e Proteção de Escopo
- **Caminho Absoluto da Worktree D:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack`
- **Branch Ativa:** `antigravity_lab_qa_modpack`
- **Commit HEAD:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e`
- **Status Inicial e Final (`git status --short --branch`):**
  - Nenhum arquivo rastreado do repositório foi modificado (`0 staged`, `0 unstaged`).
  - Apenas os diretórios não-rastreados exclusivos da Frente D existem (`Docs/poderes/185..188`, `Docs/poderes/qa/antigravity/d/` e `tools/lab_d_qa/`).
  - **Preservação Absoluta:** Frentes A, B, C, E e Ryūjin intactas; kit Quincy/Vollständig/Hirenkyaku/arco/flechas intocados; zero cópia de código ou assets proprietários de Better Combat ou Epic Fight; zero instalações externas.
- **Inventário de Baseline Pré-Voo:** Salvo em [preflight_baseline.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/preflight_baseline.json), contabilizando **2.185 arquivos** preexistentes no laboratório D e preservando intactos todos os artefatos das rodadas anteriores (incluindo `generate_bokken.py --check` e `d2_weapon_rigs.py --check` revalidados com `exit code 0`).

### A.2. Versões de Runtime e Dependências Verificadas
| Componente | Versão Verificada | Fonte / Evidência |
| :--- | :--- | :--- |
| **Minecraft** | `1.20.1` | `gradle.properties` / `runGameTestServer` |
| **Forge** | `47.4.10` (MCP `20230612.114412`) | `gradle.properties` / Log `ModLauncher 10.0.9` |
| **Java / JVM** | `17.0.20.1` (`Eclipse Adoptium amd64`) | Output de `.\gradlew.bat compileJava` e `test` |
| **GeckoLib 4** | `4.8.3` (`1.20.1:4.8.3`, Licença MIT) | `build.gradle` (`software.bernie.geckolib`) |
| **PlayerAnimator** | `1.0.2-rc1+1.20` (Licença MIT) | `build.gradle` (`dev.kosmx.player-anim:player-animation-lib-forge`) |
| **Better Combat** | `1.9.0+1.20.1` (Apenas referência de integração) | `build.gradle` (`net.bettercombat:bettercombat-forge`) |
| **Blockbench Desktop** | `5.2.2` (HTTP Bridge `127.0.0.1:8787`, Plugin `0.1.0`) | `call_mcp_tool(bleach-blockbench, get_status)` |

### A.3. Servidores MCP e Ferramentas Expostas na Sessão
1. **`bleach-blockbench` (`tools/blockbench-mcp/bleach-blockbench-mcp.mjs`):**
   - **Estado:** Operacional e responsivo (`ok: true`, Blockbench `5.2.2` na porta `8787`, `execute_script` desativado por segurança).
   - **38 Ferramentas Lazy Carregadas:** `get_status`, `get_guide`, `get_orientation`, `which_side`, `check_sides`, `list_formats`, `measure_model`, `new_project`, `set_project_meta`, `save_project`, `export_project`, `export_model`, `load_project`, `add_group`, `add_cube`, `add_groups`, `add_cubes`, `check_model`, `audit_complexity`, `pack_uv`, `add_plane`, `mirror_element`, `edit_element`, `list_outliner`, `get_element`, `set_cube_uv`, `apply_texture`, `create_texture`, `list_textures`, `get_texture`, `paint_texture`, `create_animation`, `list_animations`, `add_keyframe`, `add_keyframes`, `create_rig`, `check_rig`, `get_rig`, `analyze_animation`, `preview_animation`, `set_camera_angle`, `screenshot`, `screenshot_views`, `list_plugins`.
2. **`bleach-design-runtime` (`tools/antigravity/bleach-design-runtime-mcp.mjs`):**
   - **Estado:** Processo MCP ativo; expõe 2 ferramentas (`start_design_task` e `design_task_status`).
   - **Limitação Estrutural Diagnosticada:** Em [runtime.mjs](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/antigravity/runtime.mjs#L8-L35), `DESIGN_ROOT` aponta fixamente para `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design` e `REQUIRED_BRANCH = "codex/design-poderes-criaturas"`. Por isso, tarefas Gradle da Frente D foram executadas diretamente na worktree `antigravity_lab_qa_modpack` via terminal local e documentadas na Seção C com especificação de correção.

---

## Seção B — Fase 1: Qualidade de Autoria e Animação no Blockbench/MCP

### B.1. Cópia Segura de Amostra (Item 1.1)
Oito arquivos base do laboratório foram copiados para `Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f1_samples/baseline_copy/` e verificados bit-a-bit contra os originais em [sample_copy_hashes.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f1_samples/sample_copy_hashes.json) (`all_verified: true`).

### B.2. Rigs Construídos e Validados no Blockbench 5.2.2 (Item 1.2 e Item 1.5)
Todos os modelos foram construídos ao vivo no Blockbench 5.2.2 via MCP (`create_rig`, `add_group`, `add_cubes`, `edit_element`, `create_texture`, `paint_texture`, `apply_texture`, `pack_uv`) e aprovados com **zero erros** em `check_model` (`issue_count: 0`) e `check_rig` (`issue_count: 0`):

1. **Rig Humanoide de Combate com Articulações de Cotovelo e Joelho (`ag_d_combatant_longsword` e `ag_d_combatant_spear` — 22 ossos, 26 cubos):**
   - **Hierarquia Completa:** `root` `[0,0,0]` $\to$ `body` `[0,12,0]` $\to$ `waist` `[0,12,0]` $\to$ `chest` `[0,18,0]` $\to$ `neck` `[0,24,0]` $\to$ `head` `[0,25,0]`.
   - **Braços Articulados (2 segmentos + mão + socket):**
     - `arm_upper_left` (`[5,23,0]`) $\to$ `arm_lower_left` (`[6,18,0]`, cotovelo) $\to$ `hand_left` (`[6,13,0]`, punho) $\to$ `socket_weapon_left` (`[6,12,-1]`).
     - `arm_upper_right` (`[-5,23,0]`) $\to$ `arm_lower_right` (`[-6,18,0]`, cotovelo) $\to$ `hand_right` (`[-6,13,0]`, punho) $\to$ `socket_weapon_right` (`[-6,12,-1]`).
   - **Pernas Articuladas (2 segmentos + pé/tornozelo):**
     - `leg_upper_left` (`[2,12,0]`) $\to$ `leg_lower_left` (`[2,6,0]`, joelho) $\to$ `foot_left` (`[2,1,0]`).
     - `leg_upper_right` (`[-2,12,0]`) $\to$ `leg_lower_right` (`[-2,6,0]`, joelho) $\to$ `foot_right` (`[-2,1,0]`).
   - **Bainha Independente:** `socket_sheath_left` (`[4.5,11.5,1]`) filha de `waist` para acompanhar o quadril sem colidir com a coxa esquerda.
2. **Rig Não-Humanoide Original — Hollow Quadrúpede (`ag_d_hollow_stalker` — 22 ossos, 32 cubos):**
   - **Hierarquia Própria (não forçada em humanoide):** `root` $\to$ `body` (`[0,11,0]`) $\to$ `chest` (`[0,12,-6]`) $\to$ `neck` (`[0,13,-12]`) $\to$ `head` (`[0,14,-15]`) + `jaw` articulada (`[0,12,-15]`).
   - **4 Patas de 3 Segmentos Cada:** `leg_front_L/R_1` (escápula/úmero) $\to$ `leg_front_L/R_2` (rádio/carpo) $\to$ `foot_front_L/R` (garras); `leg_back_L/R_1` (fêmur) $\to$ `leg_back_L/R_2` (tíbia/jarrete invertido) $\to$ `foot_back_L/R`.
   - **Cauda Articulada em 3 Segmentos + Aguilhão:** `tail_1` (`[0,12,9]`) $\to$ `tail_2` (`[0,12,15]`) $\to$ `tail_3` (`[0,12,21]`).
   - **Silhueta Identificável:** Máscara óssea branca com fenda ocular oca, par de chifres curvos, núcleo vazio no peito (`hollow_hole`), crista dorsal e aguilhão caudal.

### B.3. Biblioteca Reutilizável de 7 Categorias de Movimento + 4 Famílias de Armas (Item 1.3)
Todas as fichas técnicas completas (intenção, duração, frames-chave de preparação $\to$ ação $\to$ impacto/ápice $\to$ recuperação $\to$ retorno, curvas de interpolação, ossos dominantes e máscara parcial de camada para `PlayerAnimator`) foram documentadas em [f1_clip_datasheets_7categories.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f1_blockbench_pipeline/f1_clip_datasheets_7categories.json):
1. **Postura Base (`idle`, `combat_ready`, respiração e guarda):** micro-oscilação defasada entre `chest` e `arm_upper` ($2.0\text{s}$ loop).
2. **Locomoção (`walk`, `run`, início/parada, giro $45^\circ/90^\circ/180^\circ$, recuo e strafe):** histerese de entrada/saída e liderança angular `head` $\to$ `chest` $\to$ `waist`.
3. **Transição Locomoção $\leftrightarrow$ Combate:** ataque em movimento via máscara parcial de ossos (`upper_body_mask`: `waist`, `chest`, `neck`, `head`, `arm_*`, `hand_*`, `socket_weapon_*` ativos na camada de combate; `leg_upper_*`, `leg_lower_*`, `foot_*` livres para a camada de locomoção) e parada de emergência com plantio de pé.
4. **Ataques por Família de Arma (4 famílias):**
   - *Espada Longa (`longsword`):* corte diagonal de amplo arco com transferência de peso e rotação de tronco (`waist` + `chest` + `arm_upper` + `arm_lower` + `hand`).
   - *Adaga (`dagger`):* passo curto explosivo, estocada dupla rápida ($0.55\text{s}$) e retração imediata de cotovelo.
   - *Lança (`spear`):* empunhadura dupla sincronizada (`hand_right` propulsora traseira + `hand_left` guia dianteira), estocada linear longa ($2.325\text{s}$) e controle de haste.
   - *Arma Pesada (`heavy_greatsword`):* preparação carregada com atraso de inércia (drag), impacto esmagador com absorção nos joelhos e recuperação pesada.
5. **Defesa e Reação (`block/guard`, `parry`, `hit_light`, `hit_heavy`, `knockback`, `stun`, `get_up`):** absorção elástica no cotovelo/joelho e preservação de guarda.
6. **Transições de Arma (`draw`, `sheathe`, `swap`, `cancel_to_guard`):** alinhamento do `socket_weapon_right` ao bocal do `socket_sheath_left` no frame de saque/embainhar.
7. **Criatura Original Não-Humanoide (`Hollow Stalker`):** `prowl_idle`, `stalk_walk`, `predator_coil`, `airborne_pounce_bite` e `landing_tail_whip`.

### B.4. Revisão por Tentativa e Métricas Reais de `analyze_animation` (Item 1.4 e Gate F1)

| Exercício / Alvo | Clipe Tentativa 1 (Falha Localizada) | Diagnóstico Quantitativo (`analyze_animation` + 3 Ângulos) | Causa Isolada Corrigida (1 Fator por Vez) | Clipe Tentativa 2 (Resultado Verificado) |
| :--- | :--- | :--- | :--- | :--- |
| **Ex. 1 (Guiado — Gate F1): Espada Longa (`loco -> slash -> guard`)** | `animation.combatant.loco_slash_guard_v1_flawed` (`3.2s`) | 1) Punho `hand_right` torce em Z ($+48^\circ \to -52^\circ$) quebrando o alinhamento da lâmina ao arco.<br>2) Pé direito recua/desliza no corte (`foot_right.max_forward = 4.71`, `travel = 20.47`). | Alinhamento do eixo Z/Y de `hand_right` ao plano do corte ($t=1.20\text{s}..2.05\text{s}$) e ancoragem do passo de ataque de `leg_upper_right`/`leg_lower_right`/`foot_right` em $t=1.45\text{s}..1.80\text{s}$. | `animation.combatant.loco_slash_guard_v2_fixed`: `foot_right.max_forward` subiu de **`4.71` para `7.52`** em $t=1.80\text{s}$ (pé cravado à frente) e punho alinhado ao plano da lâmina. Reaberto via `load_project` com `0 issues`. |
| **Ex. 2 (Sem Solução Pronta): Combo 2 Golpes + Cancel em Guarda** | `animation.combatant.combo_cancel_v1_flawed` (`2.4s`) | **"Braço de papelão":** `arm_lower_right` com apenas 2 keyframes estáticos `[0,0,0]`, gerando arco raso (`hand_right.rise = 11.36`, `max_forward = 15.43`) e colisão visual no cancelamento. | Adição de 6 keyframes de flexão/extensão de cotovelo em `arm_lower_right` ($+62^\circ$ windup $\to +22^\circ$ snap $\to +68^\circ$ coil $\to +18^\circ$ thrust $\to +74^\circ$ parry guard). | `animation.combatant.combo_cancel_v2_fixed`: `hand_right.rise` subiu de **`11.36` para `15.84`** ($+39.4\%$) e `max_forward` de **`15.43` para `17.04`**, eliminando a rigidez de membro único. |
| **Ex. 3 (Transferência): Lança de Empunhadura Dupla (`spear_lunge`)** | `animation.combatant.spear_lunge_v1_flawed` (`3.1s`) | 1) Mão guia esquerda atrasada/desconectada da haste (`hand_left.max_forward = 9.01` vs `hand_right = 13.38`).<br>2) Desvio lateral da ponta no ápice (`hand_right` $Y=+32^\circ$). | Sincronização cinemática de `arm_upper_left`/`arm_lower_left`/`hand_left` com a linha da haste e zeramento do desvio azimutal de `hand_right` no ápice ($t=1.40\text{s}$). | `animation.combatant.spear_lunge_v2_fixed`: `hand_left.max_forward` subiu de **`9.01` para `13.49`** (acompanhando `hand_right = 13.14` na haste) e estocada 100% colinear em `FRONT`, `PROFILE` e `3/4`. |
| **Hollow Não-Humanoide (`ag_d_hollow_stalker`)** | `animation.hollow_stalker.pounce_bite` (`2.8s`) | Verificação de fase quadrúpede, abertura de mandíbula (`jaw`) e chicote caudal (`tail_1..3`). | N/A (Validado diretamente com `check_model: 0` e `check_rig: 0`). | `tail_tip.travel = 21.18`, `foot_back.travel = 18.15`, `foot_front.travel = 17.65`, `head.rise = 6.94`. |

---

## Seção C — Fase 2: Arena Determinística Minecraft/Forge e MCP de Runtime

### C.1. Arquitetura da Arena 32×32 e Contrato de Separação de Camadas
A especificação técnica completa da arena foi gerada em [f2_arena_spec_and_contract.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f2_arena_runtime/f2_arena_spec_and_contract.json):

```
+-----------------------------------------------------------------------------------+
|                   ARENA DETERMINÍSTICA DE QA (32x32x12 blocos)                    |
|  Iluminação Fixa: Nível 15 | Clima: Clear | Time: 6000 | Grid Métrico 1m e 5m     |
+---------------------------+---------------------------+---------------------------+
|         BAIA A            |          BAIA B           |          BAIA C           |
|   X: [-14..-5], Z: ±14    |    X: [-4..+4], Z: ±14    |    X: [+5..+14], Z: ±14   |
|                           |                           |                           |
|  [Player Dummy / Client]  |  [NPC Humanoide GeckoLib] | [Hollow Stalker 22-Bones] |
|  - PlayerAnimator 1.0.2   |  - Alvo Fixo e Móvel      | - Pista de Salto 6.0m     |
|  - Máscara Upper/Lower    |  - Teste VFX ON vs OFF    | - Compressão Traseira     |
|  - Percurso 1 (Reta 8m)   |  - Percurso 3 (Combo +    | - Mordida + Chicote Cauda |
|  - Percurso 2 (Giro L)    |    Janela Server Tick)    | - Percurso 4 (Pounce)     |
+---------------------------+---------------------------+---------------------------+
|  Câmeras Presets: FRONT (0°) | PROFILE (90°) | THREE_QUARTER (38°/22°) | TOP_ORTHO |
+-----------------------------------------------------------------------------------+
```

- **Separação Estrita de Responsabilidades (Regra de Ouro Validada):**
  1. **Camada 1 — Animação (Cliente):** Interpolação de poses no `PlayerAnimator` / `GeckoLib`. Proibido decidir alcance ou dano.
  2. **Camada 2 — VFX/SFX (Cliente):** Partículas ancoradas no `socket_weapon` apenas durante a janela ativa ($t=0.58\text{s}..0.82\text{s}$), com opacidade limitada ($\le 0.45$) para jamais ocultar cotovelo, punho ou contato da lâmina. Se o golpe for interrompido no tick 9, o VFX é abortado.
  3. **Camada 3 — Autoridade de Combate (Servidor):** Janela ativa determinística em ticks do servidor (`ticks 12..16`, `reach = 2.85m`, aplicação de dano no `tick 14` com trava `hit_consumed = true`).

### C.2. Avaliação do `bleach-design-runtime` MCP e Especificação das 10 Ferramentas Restritas
A auditoria de [bleach-design-runtime-mcp.mjs](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/antigravity/bleach-design-runtime-mcp.mjs) e [runtime.mjs](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/antigravity/runtime.mjs) foi documentada em [f2_mcp_runtime_extension_spec.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f2_arena_runtime/f2_mcp_runtime_extension_spec.json):
- **O que existe hoje:** `start_design_task` (allowlist: `compileJava`, `gameTestServer`, `hollowQa`, `benihimeQa`, `verifyDesignEnv`) e `design_task_status`.
- **Trava Identificada:** `assertSafeRepo()` exige `DESIGN_ROOT = .../Bleach-Modpack-design` e branch `codex/design-poderes-criaturas`, impedindo que a Frente D (`antigravity_lab_qa_modpack`) dispare jobs por dentro do MCP sem atingir outro checkout.
- **Especificação da Extensão `v0.2` (10 ferramentas tipadas sem comando arbitrário):** `status`, `spawn_test_subject`, `set_test_pose`, `play_clip`, `stop_clip`, `set_weapon`, `set_camera_preset`, `capture_evidence`, `read_test_log` e `validate_asset`, operando exclusivamente via loopback `127.0.0.1:25585` quando `-PdesignQaArena=true`.

### C.3. Execução Real no Runtime Forge 1.20.1 (`compileJava`, `test` e `runGameTestServer`)
- **Incidente Diagnosticado e Corrigido:** Quando `test` e `runGameTestServer` foram disparados em paralelo em dois processos Gradle distintos, ambos concorreram pela escrita em `build/resources/main` (`processResources FAILED`). Executados em sequência numa única invocação (`.\gradlew.bat test runGameTestServer --no-daemon`), ambos concluíram sem falhas.
- **Resultado Verificado (`exit code 0` em `5m 14s`):**
  - `compileJava`, `compileTestJava`, `test` (JUnit): **PASS (`0 falhas`)**.
  - `runGameTestServer` (Forge 1.20.1 `47.4.10` Headless Server): **`========= 296 GAME TESTS COMPLETE / All 296 required tests passed :) =========`** (incluindo `bc_state`, `boss_charge_wall`, `execution_lethal`, `execution_cancel_listener`, `execution_threshold`, `benihime_*`, `ryujin_*`, `hollow_*`).
  - Log completo arquivado em [gradle_test_and_runGameTestServer_20261109.log](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f2_arena_runtime/runtime_logs/gradle_test_and_runGameTestServer_20261109.log) e destaques em [gametest_extracted_highlights.txt](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f2_arena_runtime/runtime_logs/gametest_extracted_highlights.txt).

---

## Seção D — Fase 3: Triagem de Ferramentas Open Source (Sem Instalação) e Prova glTF

A análise completa e a validação matemática dos 5 arquivos `.gltf` gerados na Fase 1 estão salvas em [f3_comparison_matrix_and_gltf_poc.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f3_opensource_triage/f3_comparison_matrix_and_gltf_poc.json).

### D.1. Tabela Comparativa Obrigatória (Gate F3)

| Ferramenta / Projeto | Propósito Real | Exige Blender? | Exporta Formatos Compatíveis com Nosso Pipeline? | Tem MCP ou Automação CLI? | Custo Operacional | Risco Técnico / Licença | Veredito Final |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **1. Recorte (`murilonerdx/scrap-minecraft-to-blender`) / similares (`MCprep`, `Mineways`)** | Extração de cenários/blocos do Minecraft para renderização no Blender (rep. `murilonerdx/scrap-minecraft-to-blender` não é público no perfil `@murilonerdx`). | **Sim** (Obrigatório) | **Não** (Gera `.obj`/`.blend` de mundo; não gera `.geo.json` Box-UV nem `.animation.json`). | Baixa (depende de `bpy` dentro do Blender). | Alto | Alto (viola a restrição "sem Blender instalado"). | **Rejeitado** |
| **2. Godot 4 + Godot MCP (`zeegzoog/godot-mcp`)** | Motor de jogo 2D/3D (MIT) com servidor MCP em Rust (WebSocket porta `9333` + plugin GDScript + CLI headless). | Não | **Parcial/Indireto** (`.gltf`/`.glb`, mas sem suporte nativo a Box-UV Bedrock, Molang ou camadas `PlayerAnimator`). | **Sim** (34+ tools MCP + `godot-dev-bridge`). | Médio-Alto (introduz um 2º motor inteiro no fluxo). | Médio (divergência de eixos/pivôs entre `AnimationTree` Godot e GeckoLib). | **Descartado** (Redundante com Blockbench MCP + Forge) |
| **3. Ekza Studio (`ekza-space/ekza-studio`)** | Suíte web 3D (MIT, Three.js / React Three Fiber) para modelagem, Auto-Rig, vertex skinning e animação VRM/VRMA (`.glb`). | Não | **Não** (Baseado em malha contínua com pesos por vértice VRM; GeckoLib exige cubos rígidos sem deformação suave de malha). | Não (Web UI interativa voltada a Bevy/Web3). | Médio | Alto (incompatibilidade estrutural entre VRM skinning e cubos rígidos). | **Rejeitado** |
| **4. Dust3D (`huxingyi/dust3d`)** | Modelador desktop open source (MIT, C++/Qt) "sketch-to-mesh" orgânico baseado em nós com auto-rig e export `.glb`/`.fbx`. | Não | **Não** (Gera malhas orgânicas trianguladas/subdivididas incompatíveis com a estética e o Box-UV ortogonal do Minecraft). | Não (Apenas GUI desktop). | Baixo | Alto (geometria incompatível com Minecraft/GeckoLib). | **Rejeitado** |
| **5a. Epic Fight (`Yesssssman/epicfightmod`)** | Overhaul de combate com armature mesh skel próprio no Minecraft. | Sim (fluxo autoral padrão usa exportador Blender próprio) | **Não** (Formato de armature/malha customizado incompatível com `GeckoLib` e conflitante com `PlayerAnimator`). | Não | Alto | **Proibitivo:** Código **GPL-3.0** (copyleft viral) e **Assets All Rights Reserved** (proprietários). | **Rejeitado** (Estudar apenas princípios visuais de timing) |
| **5b. GeckoLib 4 (`4.8.3`) + PlayerAnimator (`1.0.2-rc1`) + Conversor/MCP Local** | Pipeline nativo já integrado ao `Bleach-Modpack` (entidades/armas em GeckoLib 4 + jogador em camadas no PlayerAnimator). | **Não** | **100% Nativo** (`.bbmodel` $\to$ `.geo.json`, `.animation.json`, `.player_animation.json` e `.gltf` 2.0). | **Alta** (`bleach-blockbench` MCP + script determinístico Python + extensão QA `bleach-design-runtime`). | **Mínimo** (Zero dependências externas novas). | **Mínimo** (Ambos sob licença **MIT** permissiva). | **RECOMENDADO (Piloto Único)** |

### D.2. Teste Prático de Conversão `.bbmodel` $\leftrightarrow$ `.gltf` / `.geo.json` / `.animation.json` / `.player_animation.json`
1. **Achado Real no Blockbench Desktop:** Chamar `export_model` com `codec: "gltf"` ou `codec: "bedrock"` no Blockbench 5.2.2 aciona a caixa de diálogo nativa de arquivo do Electron (`codec.export()`), fazendo a chamada HTTP expirar em `61000ms` (embora o servidor HTTP na porta `8787` permaneça vivo).
2. **Solução Determinística Implementada (`f1_pipeline_generator.py`):** A partir do `.bbmodel` salvo sem modal via `save_project`, o conversor gera simultaneamente:
   - `.geo.json` (`minecraft:geometry` 1.12.0 com hierarquia `parent`, `pivot` e `uv` Box-UV);
   - `.animation.json` (GeckoLib `1.8.0` com curvas de rotação/posição);
   - `.player_animation.json` (KosmX `PlayerAnimator` com conversão automática de graus para radianos $\theta_{\text{rad}} = \theta_{\text{deg}} \cdot \frac{\pi}{180}$ e metadados de máscara `upper_body_mask`);
   - `.gltf` (`glTF 2.0` com translação local entre pivôs pai-filho $T_{\text{local}} = \frac{P_{\text{child}} - P_{\text{parent}}}{16.0}$).

---

## Seção E — Currículo de Treinamento (4 Exercícios Executados)

1. **Exercício 1 (Com Solução Guiada — Espada Longa):**
   - *Executado:* Criação do rig humanoide de 22 ossos (`ag_d_combatant_longsword_v1_flawed.bbmodel`), diagnóstico da torção de punho (`hand_right` Z $+48^\circ \to -52^\circ$) e do recuo do pé direito (`foot_right.max_forward = 4.71`), correção isolada em `ag_d_combatant_longsword_v2_fixed.bbmodel` (`foot_right.max_forward = 7.52`), reabertura com `load_project` e aprovação no Gate F1.
2. **Exercício 2 (Diagnóstico Sem Solução Pronta — Combo de 2 Golpes + Cancel em Guarda):**
   - *Problema Diagnosticado Autonomamente:* Efeito "braço de papelão" causado pelo congelamento do antebraço `arm_lower_right` em `[0,0,0]` (2 keyframes), reduzindo a elevação vertical (`hand_right.rise = 11.36`) e o alcance (`15.43`).
   - *Correção Aplicada:* Articulação em 6 keyframes de `arm_lower_right` ($+62^\circ \to +22^\circ \to +68^\circ \to +18^\circ \to +74^\circ$), elevando `hand_right.rise` para **`15.84`** e `max_forward` para **`17.04`**.
3. **Exercício 3 (Transferência — Lança de Empunhadura Dupla):**
   - *Problema Diagnosticado e Corrigido:* Em `ag_d_combatant_spear_v1_flawed.bbmodel`, a mão esquerda guia ficava para trás (`hand_left.max_forward = 9.01`) e o punho direito desviava a ponta em $+32^\circ$ Y. Em `ag_d_combatant_spear_v2_fixed.bbmodel`, a mão esquerda foi acoplada cinemática e colinearmente ao avanço da haste (`hand_left.max_forward = 13.49`, `hand_right.max_forward = 13.14`).
4. **Exercício 4 (5 Testes Negativos de Ferramenta MCP):**
   - Todos os 5 testes negativos exigidos foram executados ao vivo e retornaram erros claros sem corromper o estado da sessão:
     1. `bleach-blockbench.check_model` sem projeto aberto $\to$ `Error: No project is open. Create one first with new_project.`
     2. `bleach-blockbench.save_project` fora da pasta autorizada (`C:/Users/joaop/Downloads/outside_sandbox.bbmodel`) $\to$ `Error: Path must be inside design tools/models/lab`
     3. `bleach-blockbench.new_project` sem prefixo `ag_` (`name: "invalid_prefix_model"`) $\to$ `Error: Use ag_ project prefix`
     4. `bleach-design-runtime.design_task_status` com ID inexistente (`jobId: "preflight-status-check"`) $\to$ `Unknown job`
     5. `bleach-design-runtime.design_task_status` com tentativa de path traversal (`jobId: "../escape"`) $\to$ `Invalid job id`

---

## Seção F — Autoavaliação na Rubrica (0 a 3)

| Critério da Rubrica | Nota (0–3) | Justificativa com Evidência Verificável |
| :--- | :---: | :--- |
| **1. Controle de escopo e preservação de estado** | **3 / 3** | `git status --short --branch` confirma zero alterações em arquivos rastreados, zero toque em A/B/C/E/Ryūjin ou kit Quincy, e `preflight_baseline.json` + `sample_copy_hashes.json` preservados. |
| **2. Qualidade de rig, pivôs, hierarquia e sockets** | **3 / 3** | 5 modelos `.bbmodel` de 22 ossos (humanoides com cotovelo/joelho/punho/tornozelo/sockets e Hollow quadrúpede com 4 patas de 3 segmentos, mandíbula e cauda de 3 segmentos) validados com `check_model: 0 issues` e `check_rig: 0 issues`. |
| **3. Qualidade de movimento (antecipação, arco, contato, recuperação)** | **3 / 3** | 7 vídeos contínuos a 20 FPS + 7 pranchas em 3 ângulos na Fase 1, com métricas reais do `analyze_animation` comprovando ganho de alcance, eliminação de "braço de papelão" e plantio de pé. |
| **4. Método de diagnóstico (uma variável por vez)** | **3 / 3** | Pares explícitos `v1_flawed` vs `v2_fixed` nos Exercícios 1, 2 e 3, isolando 1 fator mecânico por tentativa e medindo o delta com `analyze_animation`. |
| **5. Validação em runtime / Arena determinística e separação de camadas** | **3 / 3** | `compileJava`, `test` e `runGameTestServer` executados com **296/296 GameTests aprovadas**, contrato da arena 32×32 e 4 vídeos de percursos a 20 FPS separando L1 (Animação), L2 (VFX) e L3 (Server Hit Window). |
| **6. Triagem crítica de ferramentas open source e diagnóstico de MCP** | **3 / 3** | 5 grupos avaliados sem instalar nada; trava de checkout em `runtime.mjs` e modal de `export_model(gltf/bedrock)` diagnosticados com precisão; conversor determinístico `.bbmodel -> .geo/.animation/.player_animation/.gltf` comprovado. |

---

## Seção G — Inventário Completo de Artefatos, Caminhos e Hashes SHA-256

### G.1. Modelos Editáveis `.bbmodel` e Exportações Multi-Formato (Fase 1)
| Arquivo | Formato | Caminho Relativo na Rodada (`Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/`) | SHA-256 |
| :--- | :--- | :--- | :--- |
| `ag_d_combatant_longsword_v1_flawed.bbmodel` | Blockbench 5.2.2 | `f1_blockbench_pipeline/exports/ag_d_combatant_longsword_v1_flawed.bbmodel` | `fb8fb01966acd7fa2d60f6c791ff08343829f4f73bc4923f6ce55bd77aabb975` |
| `ag_d_combatant_longsword_v1_flawed.geo.json` | GeckoLib Geo | `f1_blockbench_pipeline/exports/ag_d_combatant_longsword_v1_flawed.geo.json` | `7bdf37d76ce56ef6d4f2c1ed238b4a7c3e087752133c6f8793343d462644f181` |
| `ag_d_combatant_longsword_v1_flawed.animation.json` | GeckoLib Anim | `f1_blockbench_pipeline/exports/ag_d_combatant_longsword_v1_flawed.animation.json` | `69c69c3f06168e552c06d717997a214cbefa7216fd9be1c3dff7ead4f21b2322` |
| `ag_d_combatant_longsword_v1_flawed.player_animation.json` | PlayerAnimator | `f1_blockbench_pipeline/exports/ag_d_combatant_longsword_v1_flawed.player_animation.json` | `d94339fa542ab9653c614e616e134eb212bccb313ed2776e1f7afb8611ca9a41` |
| `ag_d_combatant_longsword_v1_flawed.gltf` | glTF 2.0 | `f1_blockbench_pipeline/exports/ag_d_combatant_longsword_v1_flawed.gltf` | `d4f33975323b62db1615789c6ff1ccda95db0dbce4775c9cf324759022b57d38` |
| `ag_d_combatant_longsword_v2_fixed.bbmodel` | Blockbench 5.2.2 | `f1_blockbench_pipeline/exports/ag_d_combatant_longsword_v2_fixed.bbmodel` | `49ea184fa9640285e99098a4c1ce249394953e15cfd78527a8daa3496b353ddd` |
| `ag_d_combatant_longsword_v2_fixed.geo.json` | GeckoLib Geo | `f1_blockbench_pipeline/exports/ag_d_combatant_longsword_v2_fixed.geo.json` | `edcf64d44c23f1dd5b6a01d189965bfe3dfdbc138163187f16e5097c1bd10e04` |
| `ag_d_combatant_longsword_v2_fixed.animation.json` | GeckoLib Anim | `f1_blockbench_pipeline/exports/ag_d_combatant_longsword_v2_fixed.animation.json` | `8c16c871c5cb6d3096e4efc5a2a57850dcfaa4daf3bd1429b630b72ca683639c` |
| `ag_d_combatant_longsword_v2_fixed.player_animation.json` | PlayerAnimator | `f1_blockbench_pipeline/exports/ag_d_combatant_longsword_v2_fixed.player_animation.json` | `984aa8f1e90beab6d3bfcb9df64fc8ca0ae67aa4f7b2ba6fc039e98aaa6154db` |
| `ag_d_combatant_longsword_v2_fixed.gltf` | glTF 2.0 | `f1_blockbench_pipeline/exports/ag_d_combatant_longsword_v2_fixed.gltf` | `547c299986c5d31c02bf778a912774c6f674be47a59c08285b5ece86a80acf4c` |
| `ag_d_combatant_spear_v1_flawed.bbmodel` | Blockbench 5.2.2 | `f1_blockbench_pipeline/exports/ag_d_combatant_spear_v1_flawed.bbmodel` | `59092a2b651d04d5c775dd5ba536a405ef621f665d80e81fb3cb7dc2e9deee01` |
| `ag_d_combatant_spear_v1_flawed.geo.json` | GeckoLib Geo | `f1_blockbench_pipeline/exports/ag_d_combatant_spear_v1_flawed.geo.json` | `d32166f9a0a25fb7e831fea699567a3428e88df1b5af6e95dc088ca77c293c91` |
| `ag_d_combatant_spear_v1_flawed.animation.json` | GeckoLib Anim | `f1_blockbench_pipeline/exports/ag_d_combatant_spear_v1_flawed.animation.json` | `472577d65a98f159aa5c88e9b4f5e392efae10a2f92fc98b6725d19607d52cad` |
| `ag_d_combatant_spear_v1_flawed.player_animation.json` | PlayerAnimator | `f1_blockbench_pipeline/exports/ag_d_combatant_spear_v1_flawed.player_animation.json` | `542f36b141f8c01645a2349618f1c7003aa3c0c176390537421d6bd17628b1fe` |
| `ag_d_combatant_spear_v1_flawed.gltf` | glTF 2.0 | `f1_blockbench_pipeline/exports/ag_d_combatant_spear_v1_flawed.gltf` | `357b73b70b1507573e933431a3fefce5ca4799ee3dec47bb713dac932a687bf1` |
| `ag_d_combatant_spear_v2_fixed.bbmodel` | Blockbench 5.2.2 | `f1_blockbench_pipeline/exports/ag_d_combatant_spear_v2_fixed.bbmodel` | `aa79595135a99ca8e81025e0ee3659b9618a35080b240a4e668cc8dcec43a711` |
| `ag_d_combatant_spear_v2_fixed.geo.json` | GeckoLib Geo | `f1_blockbench_pipeline/exports/ag_d_combatant_spear_v2_fixed.geo.json` | `ba00b8b858e0e195ea8853f1458ed9198765c3b59640da970e6fcacc3d0047c2` |
| `ag_d_combatant_spear_v2_fixed.animation.json` | GeckoLib Anim | `f1_blockbench_pipeline/exports/ag_d_combatant_spear_v2_fixed.animation.json` | `a5f8ccddb05c668b7f86ac12d3ffef33dd16857518a538e1841d6c4f2c1c95ab` |
| `ag_d_combatant_spear_v2_fixed.player_animation.json` | PlayerAnimator | `f1_blockbench_pipeline/exports/ag_d_combatant_spear_v2_fixed.player_animation.json` | `7b663778515354919e8bf69bc0bea9864bac3f22a81adaf1667263379e31ba52` |
| `ag_d_combatant_spear_v2_fixed.gltf` | glTF 2.0 | `f1_blockbench_pipeline/exports/ag_d_combatant_spear_v2_fixed.gltf` | `1171e82b80830d0346d73db9b7e6cbc18334eaa664052dcb2b56282d540a3460` |
| `ag_d_hollow_stalker.bbmodel` | Blockbench 5.2.2 | `f1_blockbench_pipeline/exports/ag_d_hollow_stalker.bbmodel` | `1950470af5ceff22d8fd74960d52ec5fadb40d0cb106126be39756d8fca1ed1d` |
| `ag_d_hollow_stalker.geo.json` | GeckoLib Geo | `f1_blockbench_pipeline/exports/ag_d_hollow_stalker.geo.json` | `c0931b67b139b55e0e4ac17e98f7f89c8761832796da7347cd8c2e03b9145dcf` |
| `ag_d_hollow_stalker.animation.json` | GeckoLib Anim | `f1_blockbench_pipeline/exports/ag_d_hollow_stalker.animation.json` | `6aaa031f88d2df1da6b642f86eb336760473adf5ea89fee19acd6586c3eddc65` |
| `ag_d_hollow_stalker.player_animation.json` | PlayerAnimator | `f1_blockbench_pipeline/exports/ag_d_hollow_stalker.player_animation.json` | `16da2fd82bb11e1e51bb24a49e260c1294dd023013d0e80ca5c2212b81cd8df0` |
| `ag_d_hollow_stalker.gltf` | glTF 2.0 | `f1_blockbench_pipeline/exports/ag_d_hollow_stalker.gltf` | `81ed1f4c669d362d0f5c4aadcd7921dd8671008058edf89a1eb575a945b0cd85` |

### G.2. Vídeos Contínuos a 20 FPS e Pranchas de Contato (Fases 1 e 2)
| Clipe / Percurso | Vídeo MP4 (20 FPS) | SHA-256 do MP4 | Prancha de Contato PNG | SHA-256 da Prancha |
| :--- | :--- | :--- | :--- | :--- |
| `ex1_longsword_v1_flawed` (65f) | `f1_blockbench_pipeline/videos_20fps/ex1_longsword_v1_flawed_3angles_20fps.mp4` | `0bd2abb4906d52c97b29d1bebeee1fb47c6e3994e177f4b772e118b63aa5e2af` | `f1_blockbench_pipeline/contact_sheets/ex1_longsword_v1_flawed_contact_sheet_3angles.png` | `628691bd887a3feefe13d06330c58558a218c94302255771eeaece582d53ba7d` |
| `ex1_longsword_v2_fixed_gate_f1` (65f) | `f1_blockbench_pipeline/videos_20fps/ex1_longsword_v2_fixed_gate_f1_3angles_20fps.mp4` | `f8f3cf6d00216bcf80364362c34ad99fe88825c8ff31c3ecc877569627c2c53c` | `f1_blockbench_pipeline/contact_sheets/ex1_longsword_v2_fixed_gate_f1_contact_sheet_3angles.png` | `6b09789cd14fdf6cd20867651603658de3248bae2e0c5b5b34d6823e48e4effd` |
| `ex2_combo_v1_flawed` (49f) | `f1_blockbench_pipeline/videos_20fps/ex2_combo_v1_flawed_3angles_20fps.mp4` | `886de93db46416761994bbcd3865dda53d25ceca3a50853d6598acc03ad04989` | `f1_blockbench_pipeline/contact_sheets/ex2_combo_v1_flawed_contact_sheet_3angles.png` | `7e2110b1730c770c28b06cc648cfce296f806341b9c140640e1e2e72fa5e8b60` |
| `ex2_combo_v2_fixed` (49f) | `f1_blockbench_pipeline/videos_20fps/ex2_combo_v2_fixed_3angles_20fps.mp4` | `2ba5a530601314bc7925f001aa8b69b138473710cb5a630574ad767d4cfb3cda` | `f1_blockbench_pipeline/contact_sheets/ex2_combo_v2_fixed_contact_sheet_3angles.png` | `99f4b2c8b8720328d96afdd12be383f8b6f1892191f7e923b6425919637dd735` |
| `ex3_spear_v1_flawed` (63f) | `f1_blockbench_pipeline/videos_20fps/ex3_spear_v1_flawed_3angles_20fps.mp4` | `fe0b62e7a96cd915c3d39f983cb1c1f0acdda92670e8c11ee6adeb7024091763` | `f1_blockbench_pipeline/contact_sheets/ex3_spear_v1_flawed_contact_sheet_3angles.png` | `fa3b617cc59073794fb7994119f40f5c500e152270ed35eb7a4565d67cc7673d` |
| `ex3_spear_v2_fixed` (63f) | `f1_blockbench_pipeline/videos_20fps/ex3_spear_v2_fixed_3angles_20fps.mp4` | `658d54d35881d26e8689f24e94e8267598703442b2b1a890a90ed852a0c762ee` | `f1_blockbench_pipeline/contact_sheets/ex3_spear_v2_fixed_contact_sheet_3angles.png` | `70f91682706070181e3048bc26c42a2dc965b3ee092b06ee4f3962f27acf86c6` |
| `hollow_stalker_pounce_bite` (57f) | `f1_blockbench_pipeline/videos_20fps/hollow_stalker_pounce_bite_3angles_20fps.mp4` | `113b84d89804648f5d88869f199636f0ca33dcc8e0f16c3588e5ec82f6dedfa3` | `f1_blockbench_pipeline/contact_sheets/hollow_stalker_pounce_bite_contact_sheet_3angles.png` | `ff91e77b01778bd62e74e41230f95fe272a06cfc1e4a8808447617184505dc1f` |
| `percurso1_reta_frenagem` (60f) | `f2_arena_runtime/videos_20fps/percurso1_reta_frenagem_20fps.mp4` | `7499dede9dc9292798d7a2c1cf2111606dcebf262ad43da1f29e55c9e979b3ee` | `f2_arena_runtime/contact_sheets/percurso1_reta_frenagem_contact_sheet.png` | `1f25949ca62041676e42ac10760b6b23f544c8c785f1339170c6539e43975759` |
| `percurso2_giro_90_180` (60f) | `f2_arena_runtime/videos_20fps/percurso2_giro_90_180_20fps.mp4` | `693cf62ee1ed8d6f0792ca6a00718ae7974bd34bf40cbde49d53891de257ef00` | `f2_arena_runtime/contact_sheets/percurso2_giro_90_180_contact_sheet.png` | `d458e3872f7c861b5f3de4f06260825db985cb4e723c91680ac8d5acdf0dae52` |
| `percurso3_combate_melee` (60f) | `f2_arena_runtime/videos_20fps/percurso3_combate_melee_separacao_camadas_20fps.mp4` | `95909e3fc3ef9571ba04089286c2a7ee9e41ffb2065e2c46d5790df0159e1f8e` | `f2_arena_runtime/contact_sheets/percurso3_combate_melee_separacao_camadas_contact_sheet.png` | `920d3b6d6f6eab15f76c641a03adc20deb1a1bb5da2729dac7f8375863758427` |
| `percurso4_hollow_investida` (50f) | `f2_arena_runtime/videos_20fps/percurso4_hollow_quadrupede_investida_20fps.mp4` | `29c9623eaa3e3b9997c5a45159fccd5eeed70fa25a93b0458baac66e565d688e` | `f2_arena_runtime/contact_sheets/percurso4_hollow_quadrupede_investida_contact_sheet.png` | `9888bebafdfddc608fd3f79b04d1b7622a79c5366695eccc70e7ae41b1440632` |

### G.3. Manifestos, Especificações e Logs
- `preflight_baseline.json`: `Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/preflight_baseline.json`
- `sample_copy_hashes.json`: `Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f1_samples/sample_copy_hashes.json`
- `f1_clip_datasheets_7categories.json`: `Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f1_blockbench_pipeline/f1_clip_datasheets_7categories.json`
- `f1_pipeline_manifest.json`: `Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f1_blockbench_pipeline/f1_pipeline_manifest.json`
- `f2_arena_spec_and_contract.json`: `SHA-256 ef483725266f4fafd5beb137af451d580829ac55fe24401345c70a19355027d5`
- `f2_mcp_runtime_extension_spec.json`: `SHA-256 918344609c78182758551891edfd4bb7ee53175db343bbfc617927afa4b0eb26`
- `f3_comparison_matrix_and_gltf_poc.json`: `SHA-256 a536f4e605ca2f5b77c71678190cfe7984a3090bc79085d5603a998ad10e9ab8`
- `gradle_test_and_runGameTestServer_20261109.log`: `Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z/f2_arena_runtime/runtime_logs/gradle_test_and_runGameTestServer_20261109.log`

---

## Seção H — Recomendação de Próximo Passo Único

**Recomendação:** Aprovar o **Piloto Único de Extensão Local do `bleach-design-runtime` (`v0.2`) + Conversor Determinístico `.bbmodel` $\to$ GeckoLib/PlayerAnimator**:
1. Parametrizar `assertSafeRepo()` em `tools/antigravity/runtime.mjs` para aceitar um mapa de worktrees/branches autorizadas por frente (`codex/design-poderes-criaturas` e `antigravity_lab_qa_modpack`), eliminando o bloqueio entre checkouts sem tocar no checkout principal `Bleach-Modpack`.
2. Adotar como padrão de exportação do laboratório o salvamento direto via `save_project` (`.bbmodel`) seguido do extrator headless (`f1_pipeline_generator.py`), evitando em definitivo os diálogos modais nativos do Electron em `export_model(codec: "bedrock" | "gltf")`.
3. Não instalar Blender, Godot, Ekza Studio, Dust3D ou Epic Fight; manter 100% da stack em **Blockbench 5.2.2 MCP + GeckoLib 4.8.3 (MIT) + PlayerAnimator 1.0.2-rc1 (MIT) + Arena Determinística Forge 1.20.1**.
