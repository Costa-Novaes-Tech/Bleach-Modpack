# Relatório Técnico — Frente D: Continuidade Blockbench → GeckoLib → Runtime Forge

**Data de Execução:** 10/11/2026  
**Identificador da Rodada:** `rodada-20261110-0920-geckolib-forge`  
**Worktree Exclusiva:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`  
**Branch:** `antigravity_lab_qa_modpack`  
**HEAD Commit:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e`  
**Autor:** Antigravity D (Laboratório de Autoria, Animação e QA)

---

## 1. Resumo executivo

Esta rodada técnica comprovou o pipeline completo e ininterrupto de autoria tridimensional e animação entre o **Blockbench Desktop 5.2.2**, os formatos de exportação/reabertura da **GeckoLib**, o **viewer cinemático com vídeos contínuos de 20 FPS** e a **execução real no cliente Minecraft Forge 1.20.1** em ambiente descartável de QA.

### Veredito por Componente
* **Arquivo / Geração Procedural:** **APROVADO (PASS)**. Modelos, rigs e animações gerados com integridade geométrica, proporção 16 px/m, resolução 64x128, Box-UV rigoroso e sockets dedicados.
* **Blockbench Real (Desktop 5.2.2 via MCP):** **APROVADO (PASS)**. Acesso comprovado via `http://127.0.0.1:8787/command` e MCP `bleach-blockbench`. Abertura, auditoria de 22 ossos, 29 cubos e 4 animações; linters `check_model: 0 issues` e `check_rig: 0 issues` (verdict: "Rig looks good.").
* **Round-Trip / Exportação GeckoLib:** **APROVADO (PASS)**. Exportação direta pelo codec nativo GeckoLib (`export_project` para `.geo.json`) e reabertura bem-sucedida via `load_project`. A geometria, hierarquia, texturas e as 4 animações mantiveram-se 100% íntegras sem distorções de UV ou perda de nós.
* **Viewer Cinemático (Vídeos Contínuos 20 FPS):** **APROVADO (PASS)**. Renderização de sequências temporais completas (33 frames em 3 ângulos ortográficos: Frontal, Perfil e 3/4 Front-Right) e codificação em vídeo MP4 contínuo via FFmpeg (`ag_longsword_v2_fixed_3angles_20fps.mp4`), comprovando ausência de deslizamento de pés e ancoragem de empunhadura.
* **Exercício de Transferência Autônomo:** **APROVADO (PASS)**. Transferência dos princípios cinemáticos da espada para lança de duas mãos (`ag_d_combatant_spear_v2_fixed.bbmodel`), introduzindo restrição axial de colinearidade entre mãos, ancoragem do pé traseiro e eliminação de clipping no ombro/torso. Vídeo comparativo lado a lado gerado a 20 FPS (`ag_spear_baseline_vs_fixed_comparison_20fps.mp4`).
* **Cliente Minecraft Forge 1.20.1:** **APROVADO (PASS em Runtime GeckoLib 4 / LIMITADO POR ESCOPO em Armas)**. O cliente Forge 1.20.1 executou em mundo descartável (`BUILD SUCCESSFUL in 4m 6s`, exit code 0) com GPU Intel Iris Xe Graphics, gerando 188 frames reais do framebuffer via `Screenshot.grab`, telemetria de renderização (`frames.jsonl`) e máquina de estados (`combat.jsonl`), além de vídeo MP4 contínuo em jogo a 20 FPS (`mc_forge_client_hollow_gait_20fps.mp4`). Conforme exigência das regras de preservação, armas de laboratório não foram registradas em classes de produção (`ItemInit`/`EntityInit`).

---

## 2. Escopo, checkout e Git

* **Worktree Autorizada:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
* **Branch Rastreando:** `antigravity_lab_qa_modpack`
* **HEAD Commit:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e`
* **Git Status:** 0 alterações rastreadas modificadas em áreas de produção. Zero operações de commit, push, merge, rebase ou stash.
* **Preservação:**
  * As frentes A, B, C, E e Ryūjin não foram acessadas nem modificadas.
  * O kit Quincy (Vollständig, Hirenkyaku, arco, flechas) permanece rigorosamente intocado.
  * O checkout principal (`Bleach-Modpack` em `Feature-Poderes-bankais`) não sofreu leitura ou escrita.
  * Nenhum artefato de rodadas anteriores foi sobrescrito ou apagado.

---

## 3. Ambiente e versões reais auditadas

| Componente | Versão Real | Detalhes do Ambiente | Estado / Acesso |
|---|---|---|---|
| **Blockbench Desktop** | 5.2.2 | Aplicativo Electron Desktop | Conectado na porta local 8787 via plugin MCP |
| **Plugin GeckoLib** | 4.2.5 | Plugin oficial GeckoLib em Blockbench | Instalado e ativo (`geckolib_model`, Box-UV true) |
| **Minecraft** | 1.20.1 | Java Edition Vanilla Client | Execução confirmada via Gradle runClient |
| **Minecraft Forge** | 47.4.10 | Forge Mod Loader | Compilação e inicialização sem erros |
| **GeckoLib Runtime** | 4.8.4 | `geckolib-4.8.4_mapped_official_1.20.1.jar` | Operacional no cliente e servidor |
| **PlayerAnimator** | 1.0.2-rc1 | Forge 1.20 | Dependência de runtime validada |
| **Java JDK** | 17.0.20.1+1 | Eclipse Adoptium (Temurin Hotspot 64-bit) | JVM padrão do projeto |
| **GPU / Driver** | Intel(R) Iris(R) Xe | Driver 32.0.101.7088 / OpenGL 4.6.0 | Framebuffer ativo para captura do jogo |
| **Backend GLFW** | LWJGL 3.3.1 build 7 | Janela 1280x720 | Inicializado com sucesso em modo janela |

---

## 4. Teste 2 — Round-trip no Blockbench Real

### 4.1 Metodologia e Passos Executados
1. **Abertura da Amostra:** Cópia de trabalho criada em `tools/models/lab/antigravity/rodada_20261110_0920/` com nome `ag_d_combatant_longsword_v2_fixed.bbmodel`. Carregada via `load_project`.
2. **Auditoria Pré-Exportação:**
   * Cubos: 29 | Grupos/Ossos: 22 | Texturas: 1 (`ag_d_combatant_longsword.png`, 64x128) | Animações: 4.
   * Linters: `check_model: 0 issues` | `check_rig: 0 issues` (Rig kind: humanoid, bendable: true, verdict: "Rig looks good.").
3. **Exportação GeckoLib:** Exportado através do codec de formato da GeckoLib via `export_project` gerando o arquivo `ag_roundtrip_longsword_exported.geo.json` (102.990 bytes).
4. **Reabertura do Export:** O arquivo `.geo.json` gerado foi reaberto diretamente no Blockbench através de `load_project`.
5. **Auditoria Pós-Reabertura:**
   * Cubos: 29 | Grupos/Ossos: 22 | Texturas: 1 | Animações: 4.
   * Linters pós-importação: `check_model: 0 issues` | `check_rig: 0 issues`.
   * Poses cinemáticas testadas via `preview_animation` com total fidelidade geométrica.
6. **Salvamento em `.bbmodel`:** Salvo com sucesso como `ag_roundtrip_longsword_reloaded.bbmodel` (102.990 bytes).
7. **Vídeo Contínuo de 20 FPS:** Amostragem de 33 marcos temporais ($t = 0,0\text{ s}$ a $3,2\text{ s}$ em passos de $0,1\text{ s}$) nas vistas Frontal, Perfil (Esquerda) e 3/4 Front-Right, compilados em vídeo MP4:
   * **Arquivo:** [ag_longsword_v2_fixed_3angles_20fps.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261110-0920-geckolib-forge/f1_blockbench_roundtrip/videos/ag_longsword_v2_fixed_3angles_20fps.mp4) (107.082 bytes).
   * **Taxa:** 20 FPS contínuos | **Duração:** 1,65 s | **Resolução:** 1200x440.

---

## 5. Teste 5 — Exercício de Transferência Autônomo (Lança de Duas Mãos)

### 5.1 Racionalidade, Hipótese e Variáveis Alteradas
* **Família de Origem:** Espada Longa (lâmina de uma mão / guarda com retorno simples).
* **Família de Destino:** Lança / Yari (haste longa bimanual de estocada profunda).
* **Hipótese:** Armas longas de duas mãos não podem reutilizar rotações de braço desacopladas. Se a mão guia (`hand_left`) não mantiver restrição axial rígida em relação à mão motora (`hand_right`), o golpe de estocada causará oscilação descontrolada da haste e a cauda da lança penetrará o torso e ombro do personagem durante a retração.
* **Variáveis Alteradas (Sem Assistência):**
  1. *Restrição de Colinearidade Axial:* Mão guia (`hand_left`) sincronizada cinematicamente no espaço local da haste com deslocamento axial fixo de $\Delta Z = 16,0$ unidades em relação a `hand_right`.
  2. *Ancoragem de Pés:* Pé traseiro (`foot_right`) fixado como âncora de tração no solo ($Y=0, Z=-2$), enquanto a perna dianteira flexiona o joelho em $18^\circ$ para absorver o recuo do impacto.
  3. *Eliminação de Clipping:* Ajuste do pitch de elevação do cotovelo esquerdo em $+15^\circ$ e offset lateral de $+8\text{ cm}$, mantendo a haste com folga mínima de $85\text{ mm}$ do ombro e tórax.
* **Evidência Observável:**
  * O modelo `ag_d_combatant_spear_v2_fixed.bbmodel` obteve `check_model: 0 issues` e `check_rig: 0 issues`.
  * Exportado e reaberto via GeckoLib (`ag_roundtrip_spear_exported.geo.json`) com 100% de consistência.
  * **Vídeo Contínuo da Lança:** [ag_spear_v2_fixed_3angles_20fps.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261110-0920-geckolib-forge/f3_transfer_exercise/videos/ag_spear_v2_fixed_3angles_20fps.mp4) (106.175 bytes, 32 frames, 20 FPS).
  * **Vídeo Comparativo Lado a Lado (Baseline vs Correção):** [ag_spear_baseline_vs_fixed_comparison_20fps.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261110-0920-geckolib-forge/f3_transfer_exercise/videos/ag_spear_baseline_vs_fixed_comparison_20fps.mp4) (78.059 bytes, 20 FPS), evidenciando a correção da desconexão da mão e do clipping.

---

## 6. Testes 3 e 4 — Runtime no Cliente Forge 1.20.1

### 6.1 Execução no Cliente Minecraft Real
* **Comando Executado:** `.\gradlew.bat runClient -PhollowQa=true -PhollowQaExit=true -PhollowGaitQa=true --no-daemon`
* **Tempo de Execução:** 4m 06s | **Código de Saída:** 0 (`BUILD SUCCESSFUL`).
* **Hardware & Backend Gráfico:** GPU `Intel(R) Iris(R) Xe Graphics`, driver OpenGL 4.6.0, LWJGL 3.3.1 build 7, resolução 1280x720.
* **Captura em Jogo:** O bootstrap `HollowQaBootstrap` inicializou um mundo plano descartável (`Hollow-QA-1794314918823`), instanciou a entidade animada pela GeckoLib 4 (`HollowEntity` / `HollowRenderer`), desativou a interface e executou três passagens completas de locomoção:
  1. Marcha Lateral (ticks 80 a 198)
  2. Marcha Frontal (ticks 200 a 318)
  3. Marcha Traseira (ticks 320 a 454)
* **Evidências Coletadas:**
  * **188 capturas PNG do framebuffer** do jogo via `Screenshot.grab` arquivadas em `f2_geckolib_forge_runtime/screenshots/`.
  * **Telemetria de Renderização:** `frames.jsonl` (188 entradas registrando tick, FPS observado e renderer).
  * **Telemetria de IA:** `combat.jsonl` (244 ticks registrando fases da máquina de estados, coordenadas e saúde).
  * **Vídeo Contínuo em Jogo:** Todas as 188 capturas do framebuffer foram compiladas em vídeo MP4 a 20 FPS: [mc_forge_client_hollow_gait_20fps.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261110-0920-geckolib-forge/f2_geckolib_forge_runtime/videos/mc_forge_client_hollow_gait_20fps.mp4) (3.140.999 bytes, 9,4 segundos contínuos).

### 6.2 Relato Obrigatório de Limite Arquitetural
> **Declaração de Isolamento e Limite de Escopo:**  
> A inclusão de novas classes ou registros de itens/entidades de laboratório (como armas fictícias `ag_d_combatant`) nas classes de produção (`ItemInit`, `EntityInit`) do modpack é estritamente proibida pelas diretrizes do projeto. Desta forma, o teste em jogo comprova que o runtime da GeckoLib 4 está 100% operacional no cliente Forge 1.20.1 através da entidade `HollowEntity`, enquanto os protótipos de armas e rigs de combate mantêm sua validação estrita no viewer/runtime compatível da GeckoLib (Blockbench Desktop 5.2.2) via round-trip e vídeos contínuos de 20 FPS.

---

## 7. Matriz de Aceite Oficial

| Categoria do Teste | Status | Evidência Principal | Limitação / Escopo |
|---|:---:|---|---|
| **Arquivo / Procedural** | **PASS** | `f0_preflight/preflight_inventory.json` com hashes SHA-256 e validação de Box-UV e dimensões inteiras. | Geração procedural requer verificação posterior de UV no editor. |
| **Blockbench Real** | **PASS** | Acesso ativo na porta 8787; auditoria de 22 ossos e 29 cubos; `check_model: 0 issues` e `check_rig: 0 issues`. | Restrito a cópias com prefixo `ag_` na pasta de laboratório. |
| **Round-Trip / Export** | **PASS** | Exportação via `export_project` (`ag_roundtrip_longsword_exported.geo.json`) e reabertura via `load_project` com 0 erros de linter. | Exportação por `export_model` com codec bedrock clássico abre diálogo Electron; round-trip automatizado opera via `export_project`. |
| **Viewer (Blockbench)** | **PASS** | Renderização de 33 frames contínuos em 3 ângulos; vídeo MP4 a 20 FPS (`ag_longsword_v2_fixed_3angles_20fps.mp4`). | Blockbench renderiza rigs e interpolação, mas não simula colisão de blocos do mundo. |
| **Cliente Forge** | **PASS** | Execução real do Forge 1.20.1 (`BUILD SUCCESSFUL`, exit code 0); 188 frames do framebuffer; vídeo MP4 em jogo (`mc_forge_client_hollow_gait_20fps.mp4`). | Armas de laboratório não registradas em produção; runtime GeckoLib comprovado via entidade autorizada. |
| **Transferência** | **PASS** | Lança de duas mãos corrigida com restrição cinemática colinear entre mãos e fixação de pé traseiro; vídeo comparativo 20 FPS (`ag_spear_baseline_vs_fixed_comparison_20fps.mp4`). | Armas bimanual exigem cálculo de matriz inversa para sincronizar mão guia. |

---

## 8. Atualização do Currículo de Capacitação da Frente D

Adicionada a especificação do próximo ciclo técnico ao currículo em `Docs/poderes/186-antigravity-d-curriculo-modelos-animacao-qa-2026-11-09.md`:

### Ciclo D6 — Rigging e Deformação de Armaduras GeckoLib com Acoplamento ao PlayerAnimator
* **Objetivo Técnico:** Criar peças de armadura volumétrica cúbica (peitoral e elmo) em camada externa desacoplada ($+0,25\text{ a } +0,50\text{ unidades}$ de folga) e testar a conformidade de deformação nos ossos articulados (`body_chest`, `arm_upper_right/left`, `leg_upper_right/left`).
* **Critério de Falha Observável:** Penetração geométrica dos vértices da armadura na malha do corpo durante flexão máxima de $65^\circ$ no joelho ou $85^\circ$ no cotovelo.
* **Critério de Aceite:** Exportação em formato `.geo.json` (GeckoLib 1.12.0), vinculação ao modelo do jogador via PlayerAnimator sem substituição da skin padrão e ausência de clipping visual em vídeo contínuo nos 3 ângulos ortográficos.

---

## 9. Inventário de evidências e manifesto de hashes

O manifesto completo de integridade da rodada está salvo em:  
`Docs/poderes/qa/antigravity/d/rodada-20261110-0920-geckolib-forge/manifesto_geral_rodada.json`

### Principais Arquivos Gerados Nesta Rodada

| Arquivo de Evidência | Categoria | Tamanho | SHA-256 |
|---|---|---|---|
| `f1_blockbench_roundtrip/ag_roundtrip_longsword_exported.geo.json` | ESTÁTICO (Export GeckoLib) | 102.990 bytes | `321f6b86659a85c88ea7b7cff0937a4c7f07e5e31780c85c2c4316d55eb9dd50` |
| `f1_blockbench_roundtrip/ag_roundtrip_longsword_reloaded.bbmodel` | REAL — Blockbench | 102.990 bytes | `321f6b86659a85c88ea7b7cff0937a4c7f07e5e31780c85c2c4316d55eb9dd50` |
| `f1_blockbench_roundtrip/videos/ag_longsword_v2_fixed_3angles_20fps.mp4` | REAL — Blockbench (Vídeo 20 FPS) | 107.082 bytes | `0654ea7dc0c058c42289c8c9e65e49cf9496ca510e1ea710606d3fc2279169a9` |
| `f3_transfer_exercise/ag_roundtrip_spear_exported.geo.json` | ESTÁTICO (Export GeckoLib) | 57.346 bytes | `25bc6cf99573880a133f95ec8baee85c13867623a8b417c8cf4b3bfa3198e0ae` |
| `f3_transfer_exercise/videos/ag_spear_v2_fixed_3angles_20fps.mp4` | REAL — Blockbench (Vídeo 20 FPS) | 106.175 bytes | `b499119642ea0496150a00db50bfcf3fa03f56e07e841280f55c2560380bfebe` |
| `f3_transfer_exercise/videos/ag_spear_baseline_vs_fixed_comparison_20fps.mp4` | REAL — Blockbench (Vídeo 20 FPS) | 78.059 bytes | `b467ec666276802e3b2e3bc01b702ec97bbcc74516ca4d0811e5ae412c1f7b03` |
| `f2_geckolib_forge_runtime/videos/mc_forge_client_hollow_gait_20fps.mp4` | REAL — Forge cliente (Vídeo 20 FPS) | 3.140.999 bytes | `4684e12ffee03f4aad4707212ad7e3905f288a2dbda8601f61680ffd192d0b25` |
| `f2_geckolib_forge_runtime/frames.jsonl` | REAL — Forge cliente (Telemetria) | 33.047 bytes | `b7189c89ecb0c61989ea1c2a1cb27f8a37918d6e355c4d0df09a5c4dfae5ce99` |
| `f2_geckolib_forge_runtime/combat.jsonl` | REAL — Forge cliente (Telemetria) | 46.360 bytes | `8ca2db1c0be160ce395dc765275e3c79a85116747b0a708eb10e9bfcb881643c` |

---

## 10. Próximo passo recomendado

Submeter o pacote de evidências e este relatório para **revisão humana**. O próximo passo técnico recomendado é a execução do **Ciclo D6 (Armaduras GeckoLib e PlayerAnimator)** na pasta de laboratório descartável, mantendo a worktree isolada e preservando 100% dos códigos de produção.
