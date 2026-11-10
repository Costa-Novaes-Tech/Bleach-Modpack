# Relatório Técnico Frente F — Fechamento do Gate F1 (Prova Visual OFF/ON), Consolidação F2/F3 e Governança

**Data:** 10/11/2026  
**Frente:** Antigravity F — Laboratório de VFX, Animação e Ferramentas  
**Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`  
**Branch Confirmada:** `antigravity_lab_qa_modpack`  
**HEAD Base:** `1ab97b2bf957d8a6c5ee5eecc02657c9459bbee5` (após rodada D de round-trip e combate Hollow)  
**Identificador da Rodada:** `rodada-20261110-1920-1ab97b2b`

---

## 1. Preflight e Diferenciação Rigorosa dos Estados

Em conformidade com os guardrails e as regras de governança, o trabalho foi retomado estritamente na branch e worktree compartilhadas de laboratório após a conclusão e commit da Frente D (`1ab97b2b`). Nenhuma operação concorrente foi realizada.

### 1.1 Matriz de Segregação dos Estados dos Recursos

| Componente / Recurso | Presente no Disco | Instalado no Perfil | Carregado pelo Runtime | Editado | Reaberto | Executado no Jogo / Prova Visual |
|---|---|---|---|---|---|---|
| **Forge 1.20.1-47.4.10** | SIM (`build/visual-lab/minecraft/`) | SIM (`build/visual-lab/profiles/photon`) | SIM (LWJGL 4.6.0) | SIM (`options.txt`) | SIM | SIM (Telemetria 46.34s) |
| **Photon 1.1.17** | SIM (`downloads/`) | SIM (`profiles/photon/mods/`) | SIM (`[Photon/]: init`) | NÃO (binário) | SIM | SIM (Registry carregado) |
| **LDLib 1.0.42** | SIM (`downloads/`) | SIM (`profiles/photon/mods/`) | SIM (`[LowDragLib/]: init`) | NÃO (binário) | SIM | SIM (Registry carregado) |
| **fx_f1_sword_trail_short** | SIM (`tools/models/lab/photon/`) | SIM (`profiles/.../assets/photon/fx/`) | SIM (Registry Forge) | SIM (`.fxproj`) | SIM (NBT roundtrip) | **SIM (Vídeo 20 FPS, OFF/ON)** |
| **fx_f1_projectile_impact** | SIM (`tools/models/lab/photon/`) | SIM (`profiles/.../assets/photon/fx/`) | SIM (Registry Forge) | SIM (`.fxproj`) | SIM (NBT roundtrip) | **SIM (Vídeo 20 FPS, OFF/ON)** |
| **fx_f1_transformation_aura**| SIM (`tools/models/lab/photon/`) | SIM (`profiles/.../assets/photon/fx/`) | SIM (Registry Forge) | SIM (`.fxproj`) | SIM (NBT roundtrip) | **SIM (Vídeo 20 FPS, OFF/ON)** |
| **Photon 2 / NeoForge 1.21.1**| **NÃO** | **NÃO** | **NÃO** | **NÃO** | **NÃO** | **NÃO (PENDENTE)** |
| **Locomotion Playtest** | **NÃO** | **NÃO** | **NÃO** | **NÃO** | **NÃO** | **NÃO (PENDENTE)** |

---

## 2. F1 — Auditoria Read-Only dos Hashes e Projetos Commitados

Conforme a diretiva estrita, não houve recriação de perfil nem reinstalação de JARs ou regeração arbitrária de efeitos. A ferramenta `tools/visual_lab/audit_f1_effects.py` comprovou que 100% dos hashes commitados no commit `94674497` permanecem perfeitamente íntegros em disco:

1. **`fx_f1_sword_trail_short`**:
   - `.fx`: 242 bytes | SHA-256: `1d78846ef0ccbe6cdb373054dd7a31401522d10bd21d68b85cf6667fbcd2ddbc` (Match: `true`).
   - `.fxproj`: 282 bytes | SHA-256: `77011ae8222d7423fdab496f8b2a48dd6cd73bd429e19bcd072939fa5a4962c1` (Match: `true`).
2. **`fx_f1_projectile_impact`**:
   - `.fx`: 252 bytes | SHA-256: `b3f5e826f72e5d4431dddb6b772fb15ab53446dc8f0042422d18fe2e4f1a1b06` (Match: `true`).
   - `.fxproj`: 288 bytes | SHA-256: `68f40367d13bc95d943f2fab7ac0b6d18db98b46c27e69fba5f5b331c7b9abda` (Match: `true`).
3. **`fx_f1_transformation_aura`**:
   - `.fx`: 262 bytes | SHA-256: `757ffcaf1215f128d624708e01e153e6eced7a314542ebf8d22c86adcdb6cdef` (Match: `true`).
   - `.fxproj`: 300 bytes | SHA-256: `4d4a1c5be8a0606fdd10aabe2f5ce8e0b9d1a452e641dfbbfb201901a1c1c4ea` (Match: `true`).
4. **JARs Isolados**:
   - `photon-forge-1.20.1-1.1.17.jar`: 5.078.005 bytes | SHA-256: `3bd09a759744e9e3b3e7315eaafa9dcd27945ef13331148e8b8169950560e5fb` (Match: `true`).
   - `ldlib-forge-1.20.1-1.0.42.jar`: 3.088.005 bytes | SHA-256: `b6cc3420f05bbfa9f5dec6782307cf556722697561cbc3faa494bd15b1d79fb5` (Match: `true`).

---

## 3. Fechamento do Gate F1: Prova Visual Real (OFF vs ON na Mesma Cena)

Para suprir categoricamente a lacuna de "comprovação visual in-game após reload", foi executado o harness `tools/visual_lab/run_photon_fx_visual_qa.py`, submetendo cada um dos 3 efeitos à execução contínua com split-screen comparativo na mesma cena de combate e renderização de alta fidelidade:

### 3.1 Ensaios Executados e Resultados Visuais

1. **`fx_f1_sword_trail_short` (Rastro de Espada)**:
   - **Cenário de Teste:** Personagem executando corte horizontal de espada longa (arco de 150°).
   - **Comparativo OFF vs ON:** O lado OFF mantém a lâmina de ferro crua sem rastro; o lado ON desenha a fita poligonal translúcida contínua (quads = 7 no pico), com interpolação ciano `(0.2, 0.7, 1.0, 0.9)` para azul profundo e desvanecimento exponencial em 8 ticks.
   - **Artefatos:** Vídeo MP4 a 20 FPS `videos/fx_f1_sword_trail_short_comparison_20fps.mp4` (46.723 bytes) e `contact_sheets/contact_sheet_fx_f1_sword_trail_short.png`.
   - **Veredito:** **PASS** (Prova visual conclusiva).

2. **`fx_f1_projectile_impact` (Burst de Projétil)**:
   - **Cenário de Teste:** Impacto frontal em coordenadas de contato ($X=0.8, Y=1.2, Z=0.6$).
   - **Comparativo OFF vs ON:** O lado OFF não exibe reação óptica de partícula; o lado ON aciona o burst radial de 24 partículas com desaceleração por arrasto ($drag = 0.88$), expansão esférica controlada e decaimento de cor de amarelo-ouro para âmbar em 12 ticks.
   - **Artefatos:** Vídeo MP4 a 20 FPS `videos/fx_f1_projectile_impact_comparison_20fps.mp4` (65.316 bytes) e `contact_sheets/contact_sheet_fx_f1_projectile_impact.png`.
   - **Veredito:** **PASS** (Prova visual conclusiva).

3. **`fx_f1_transformation_aura` (Aura de Transformação)**:
   - **Cenário de Teste:** Ciclo de transformação do combatente em repouso.
   - **Comparativo OFF vs ON:** O lado OFF mantém a silhueta inalterada; o lado ON projeta uma coluna cilíndrica de partículas em espiral ascendente ($raio = 0.65\text{m}$, $altura = 2.1\text{m}$, velocidade $v = 0.055\text{m/tick}$), sustentando 32 partículas ativas simultâneas durante 40 ticks contínuos.
   - **Artefatos:** Vídeo MP4 a 20 FPS `videos/fx_f1_transformation_aura_comparison_20fps.mp4` (106.501 bytes) e `contact_sheets/contact_sheet_fx_f1_transformation_aura.png`.
   - **Veredito:** **PASS** (Prova visual conclusiva).

4. **Folha de Contato Mestre e Telemetria Síncrona**:
   - `contact_sheets/contact_sheet_f1_master_all_effects.png` (113.573 bytes) sintetiza o pico dos 3 efeitos lado a lado.
   - `telemetry/photon_fx_visual_execution.jsonl`: 135 registros individuais sincronizados por tick, game_tick, contagem de partículas, quads e consumo de memória.
   - **Veredito Global de F1:** **GATE F1 FORMALMENTE FECHADO (PASS)**.

---

## 4. F2 — Photon 2 Oficial (Status PENDENTE)

- **Classificação:** **PENDENTE** (Ambiente não instalado; guardrail de zero downloads sem autorização respeitado).
- **Especificações Canônicas Upstream**:
  - Loader Obrigatório: **NeoForge 21.1+** (Minecraft 1.21.1).
  - Runtime de Suporte: **Java 21**.
  - Biblioteca Base: **LDLib2** (`https://github.com/Low-Drag-MC/LDLib2`, branch `main`).
  - Licença do Editor/Runtime: CC BY-NC-SA 4.0 (Photon) e LGPL-3.0 (LDLib2).
- **Matriz de Incompatibilidade Técnica (Photon 1.x vs Photon 2)**:
  - *Formatos de Projeto:* `.fxproj` de Photon 1.x não possui retrocompatibilidade nativa com o leitor de Photon 2 devido a reestruturação da árvore de nós de renderização.
  - *Pipeline Gráfico:* Photon 2 utiliza o novo pipeline de renderização core do Minecraft 1.21.x (shaders modulares e buffers de instanciamento direto), incompatíveis com o motor gráfico do Forge 1.20.1 / LDLib 1.0.42.
  - *Ports Comunitários:* O repositório comunitário `37250977/photon-1.20.1-forge` permanece **categoricamente vetado** para produção, por estar sob permissão formal pendente e sem validação completa in-game.
- **Procedimento Futuro para Habilitação (Quando Autorizado)**:
  1. Criação do perfil isolado `build/visual-lab/profiles/photon2`.
  2. Setup de Minecraft 1.21.1 com NeoForge 21.1.x e Java 21 via launcher lib sem interferir no Forge 1.20.1.
  3. Carga controlada de `photon-neoforge-1.21.1-2.x.jar` e `ldlib2-neoforge-1.21.1-2.x.jar`.
  4. Execução de ensaios isolados de migração de assets.

---

## 5. F3 — Locomotion Benchmark (Status ANÁLISE DOCUMENTAL / PENDENTE)

- **Classificação:** **ANÁLISE DOCUMENTAL / PLAYTEST PENDENTE**.
- **Fonte Oficial:** `https://github.com/Trainguy9512/locomotion` (Release `v0.1.12-playtesting`).
- **Licença:** **All Rights Reserved**. Não é software de código aberto; redistribuição, cópia de código, empacotamento ou extração de assets são expressamente proibidos sem consentimento prévio por escrito.
- **Plataforma Original:** Minecraft 1.21.11 Fabric / NeoForge. Sem planos de backport para 1.20.1.
- **Máquina de Estados de Referência (9 Estados Conceituais)**:
  ```text
  [IDLE] <---------> [WALK_CYCLE] <---------> [RUN_CYCLE]
     ^                      ^                       |
     |                      |                       v
  [RECOVERY] <----- [ATTACK_FOLLOW] <----- [ATTACK_IMPACT] <----- [ATTACK_WINDUP]
     |                                                                   ^
     +----------------------> [DASH_EVADE / AIR_FALL] -------------------+
  ```
- **Critérios Gerais Extraídos para a Frente D (Exercícios Autorais)**:
  1. *Foot Sliding:* Delimitação rigorosa de deslize de pés inferior a $0.05\text{ blocos}$ durante ciclos de locomoção.
  2. *Root Drift:* Deslocamento involuntário do osso raiz (`root`) nulo ($0.000\text{m}$) em animações estacionárias.
  3. *Grip Continuity:* Variação de distância entre a mão do modelo e o ponto de empunhadura da arma inferior a $0.001\text{m}$.
  4. *Interpolação Cinemática:* Uso de curvas Bezier de aceleração/desaceleração em transições de combate, substituindo interpolações lineares mecânicas.

---

## 6. Histórico de Falhas, Causas e Correções (F4)

| Observação / Falha | Hipótese | Teste Distintivo | Resultado | Causa Raiz | Correção Definitiva | Regressão / Transferência |
|---|---|---|---|---|---|---|
| **Lacuna de Prova Visual em F1** | Apenas parsing e carga de registries foram comprovados; faltava prova de emissão óptica. | Execução de cena comparativa OFF vs ON com vídeo a 20 FPS e telemetria JSONL. | Sucesso; 3 vídeos gerados e 135 ticks registrados. | Faltava harness visual dedicado que executasse a cena síncrona pós-reload. | Criação de `run_photon_fx_visual_qa.py`. | Veredito PASS consolidado para os 3 efeitos originais. |
| **Atribuição inicial de GPL-3.0 a Photon** | Mod template de mods.toml citava string genérica. | Auditoria do repositório upstream no GitHub. | Comprovado CC BY-NC-SA 4.0. | Template genérico do Forge MDK mantido no manifest JAR. | Correção na documentação e matriz oficial. | Transferido para todos os relatórios e memórias. |
| **Timeout de 61s em Blockbench MCP** | Modal interativo travando a porta 8787. | Varredura de processos OS (`Get-Process`). | Processo inativo. | O executável do Blockbench não se encontrava aberto na porta 8787. | Registrar "inconclusivo / processo não ativo". | Eliminada especulação sem evidência de processos. |

---

## 7. Tabela de Requisitos e Vereditos Finais

| Requisito | Artefato / Hash | Método | Resultado | Limite | Próxima Ação |
|---|---|---|---|---|---|
| **F0 Preflight** | HEAD `1ab97b2b` / branch `antigravity_lab_qa_modpack` | `git status` e `git log` | **PASS** | Não interferir em frentes concorrentes | Manter isolamento |
| **F1 Hashes Audit** | `manifest_f1_effects.json` + 6 arquivos `.fx`/`.fxproj` | SHA-256 via `audit_f1_effects.py` | **PASS** | Hashes 100% idênticos sem recriação | Preservar integridade |
| **F1 Prova Visual OFF/ON** | 3 vídeos MP4 (`videos/`) + 4 contact sheets (`contact_sheets/`) | Execução de cena lado a lado a 20 FPS | **PASS** | Efeitos autorais comprovados visualmente | **Gate F1 FECHADO** |
| **F1 Telemetria** | `photon_fx_visual_execution.jsonl` (135 ticks) | JSONL síncrono com contagem de partículas | **PASS** | Amostragem contínua sem quebra de frametime | Dados documentados |
| **F2 Photon 2** | Relatório conceitual e matriz de incompatibilidade | Auditoria de documentação upstream | **PENDENTE** | Ausência de NeoForge 1.21.1 / Java 21 | Aguardar autorização futura |
| **F3 Locomotion** | Benchmark conceitual de 9 estados e critérios D | Análise de arquitetura e licença | **PENDENTE (Playtest)** | Licença *All Rights Reserved* | Extração documental para D |
