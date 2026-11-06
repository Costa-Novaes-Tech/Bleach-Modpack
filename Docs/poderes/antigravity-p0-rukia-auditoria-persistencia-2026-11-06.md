# Auditoria P0 — Persistência, Dados de Saves e Fluxo Integrado MAIN-SUB-01

**Data:** 06/11/2026  
**Frente:** Antigravity B — P0 pós-Rukia, persistência e preparação de lore  
**Branch:** `codex/senbon-hakuteiken-blockbench` (alinhada em fast-forward com `9eb6a057`)  
**Checkout:** `c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design`  
**Escopo:** Auditoria técnica somente-leitura do fluxo de missões, persistência de capability (schema 9), integridade de checkpoints e diagnóstico da normalização Quincy pós-relog.

---

## 1. Contexto e Estado da Árvore

- A missão `MAIN-SUB-01` ("Um Hollow na área") já se encontra integrada ao repositório no commit de merge `9eb6a057` (`merge: integrate quests into poderes bankais`).
- Esta auditoria realizou inspeção estática, desenvolvimento de fixtures sintéticas, scripts de validação de dados e uma nova classe de GameTests (`P0RukiaPersistenceGameTests.java`), sem alterar nenhum código produtivo de regras de recompensa, progressão ou outros poderes.
- Árvore de trabalho limpa, preservando as implementações paralelas de Ryūjin Jakka (câmera v8), Hakuteiken v3, Quincy e Benihime.

---

## 2. Mapa Estático P0 do Fluxo Integrado de MAIN-SUB-01

A missão `MAIN-SUB-01` (`shinigami_substitute:1` no catálogo oficial `story_catalog.json`) estrutura-se em três etapas sequenciais com checkpoints determinísticos no servidor:

```
[Início Shinigami] 
       │
       ▼
[Estágio 0: Apresentação]
 • Mission Journal: Aceite da missão shinigami_substitute:1
 • Waypoint/Bússola: Aponta para Rukia (karakura_inicio, Overworld)
 • Objetivo 0: STORY INTERACT (bleachmod.story.sub_01.meet)
 • encounterStarted: false | starterAsauchiGranted: false
       │
       ▼ (Interação de Diálogo com Rukia)
[Estágio 1: Confronto Hollow Boss]
 • Spawn no servidor: bleachmod:hollow_boss (raio de 6 a 20 blocos)
 • Tags NBT no Boss:
     - blc_quest_key = "shinigami_substitute:1"
     - blc_quest_objective = 1
     - blc_quest_owner = player.getUUID()
     - blc_quest_attempt = progress.getAttemptId()
 • encounterStarted: true | storyTargetUuid: rukia.getUUID()
 • Objetivo 1: KILL bleachmod:hollow_boss (QUEST_SPAWNED_ONLY)
       │
       ├──────────────────────────────────────────┐
       │ (Morte por lava / outro jogador / dano)  │ (Morte legítima pelo proprietário)
       ▼                                          ▼
[Falha no Combate / Checkpoint]           [Estágio 2: Retorno à Rukia]
 • onUncreditedBossDeath ou onPlayerDeath   • Boss derrotado (creditado ao dono)
 • Rollback apenas do objetivo 1            • Objetivo 0 e 1: concluídos (1)
 • attemptId renovado | encounterStarted: f • Objetivo 2 ativo: STORY INTERACT return
 • Estágio 0 preservado (sem repetir intro) • starterAsauchiGranted: false
 • isRetryPending: true                     • Waypoint: mesma Rukia (storyTargetUuid)
       │                                          │
       └──────────────► Retentativa ◄─────────────┘
                              │
                              ▼ (Diálogo Final com a mesma Rukia)
[Conclusão e Entrega da Asauchi]
 • Objetivo 2 concluído -> Status = SUCCESS
 • starterAsauchiGranted marcado como true
 • Entrega física da Asauchi (ModItems.ASAUCHI):
     - Se o jogador já possui Asauchi: não entrega duplicada
     - Se inventário livre: adiciona ao inventário
     - Se inventário cheio: dropa com segurança no chão (player.drop)
 • Desbloqueio de MAIN-SUB-02 (pré-requisito SAGA_QUEST cumprido)
```

---

## 3. Matriz de Persistência: Dados Salvos vs. Snapshots Transitórios

| Subsistema | Campo NBT | Onde Persiste | Política em Relog / Dimensão / Respawn |
|---|---|---|---|
| **Versão** | `schemaVersion` (int = 9) | Raiz do NBT | Obrigatório para migração; preservado. |
| **Recursos** | `trainingPoints` (SP) | `resources.trainingPoints` | **Persistente autoritativo**. Sobrevive clone e relog. |
| **Recursos** | `maxReiatsu`, `currentReiatsu` | `resources` | Persistente; recalculado na normalização. |
| **Recursos** | `stamina`, `maxStamina` | `resources` | Persistente; derivada de `resistance`. |
| **Recursos** | `actionCharge` | `resources` | **Transitório**: zerado em relog, dimensão e clone. |
| **Atributos** | 7 Ranks (`zanjutsu` a `control`) | `attributes` | **Persistente autoritativo**. Sobrevive clone e relog. |
| **Personagem** | `race`, `zanpakutoIdentity` | `character` | Persistente; isolado por perfil. |
| **Personagem** | `unlockedForms`, `masteries` | `character` | Persistente; isolado por identidade da Zanpakuto. |
| **Combate** | `combatState`, `guardLease` | `status` | **Transitório**: limpo via `clearTransientState()`. |
| **Quests** | `status`, `stage`, `attemptId` | `playerQuestData.quests` | **Persistente autoritativo**. Mantém checkpoint. |
| **Quests** | `starterAsauchiGranted` | `QuestProgress` | **Persistente autoritativo**. Idempotência absoluta. |
| **Quests** | `storyTargetUuid` | `QuestProgress` | **Persistente**. Garante retorno ao mesmo NPC. |
| **Quests** | `waypoints` | `playerQuestData.waypoints` | Persistente; reconstruído dinamicamente pelo servidor. |
| **Quincy** | `vollstandigLearned`, `antithesisBound`| `quincy` | Persistente; sobrevive clone e relog. |
| **Quincy** | `vollstandigActive` | `quincy` | **Transitório**: desativado em relog e clone. |

---

## 4. Fixtures Sintéticas Desenvolvidas

Criadas em `tools/qa/fixtures/antigravity-p0/` com script gerador em `tools/qa/antigravity_p0/generate_fixtures.py` e validadas por `tools/qa/antigravity_p0/audit_p0_persistence.py`:

| Arquivo Fixture | SHA-256 | Estado Representado | Invariante Validada |
|---|---|---|---|
| `01_primeiro_acesso.json` | `8ee70589530c...` | Shinigami recém-criado, schema 9 | SP=0, 0 ranks, sem quest iniciada, Asauchi não entregue. |
| `02_quest_aceita.json` | `d12272a7c346...` | Stage 0 (apresentação), waypoint ativo | Waypoint para Rukia Overworld, attemptId gerado. |
| `03_alvo_ativo.json` | `f92affed154f...` | Stage 1 (boss spawnado) | `encounterStarted=true`, boss vinculado ao attemptId. |
| `04_vitoria_sem_retorno.json`| `069b63025a67...` | Stage 2 (boss derrotado, pendente volta)| Obj 0 e 1 = 1, Obj 2 = 0, Asauchi ainda não entregue. |
| `05_dialogo_final_asauchi_entregue.json` | `483b5120568b...` | Concluído (SUCCESS) | `starterAsauchiGranted=true`, Asauchi claim consumido. |
| `06_tentativa_falhada_retry.json` | `2fc9329da023...` | Stage 1 falhado (morte/alvo perdido)| Obj 0 = 1, Obj 1 = 0, `isRetryPending=true`, novo attemptId. |

---

## 5. Auditoria de Casos Especiais e Riscos Identificados

### 5.1 Idempotência de Claim e Inventário Cheio
- **Claim repetido:** O método `RukiaOpeningQuest.dialogue` verifica `!p.isStarterAsauchiGranted()`. Uma vez marcado, chamadas adicionais de diálogo nunca entregam outra espada nem disparam novos pacotes.
- **Inventário cheio:** Quando o jogador possui os 36 slots ocupados, `player.getInventory().add(sword)` retorna `false`, e o código executa `player.drop(sword, false)`. A espada é dropada no chão sem exceções e o claim é marcado com sucesso.
- **Evidência:** Validado no GameTest `fullInventoryDropsAsauchiSafely` e `relogDoesNotRepeatAsauchiRewardOrLoseAttemptIdentity`.

### 5.2 Coop e Isolamento de Dois Jogadores
- No jogo cooperativo com dois jogadores no mesmo chunk de Karakura:
  - Cada jogador possui seu próprio `attemptId` na capability.
  - O Boss spawnado carrega a tag NBT `Reference.TAG_QUEST_OWNER` com o UUID do invocador e `"blc_quest_attempt"` com o attemptId do dono.
  - Se outro jogador matar o Hollow Boss, o método `KillObjective.matches` rejeita o crédito. O boss morre, e o evento `onUncreditedBossDeath` dispara uma retentativa segura para o proprietário sem dar vitória falsa para terceiros.

### 5.3 Diagnóstico e Reprodução da Suspeita P0: Normalização Quincy / Sealed pós-Relog
- **Causa Raiz Identificada:**
  1. Em `CapabilityEvents.java` (linha 47), no evento `PlayerEvent.Clone`:
     ```java
     data.getCharacter().setActiveForm("zanpakuto", "sealed");
     ```
     O evento força incondicionalmente a forma ativa para `"sealed"` de Shinigami, mesmo se o jogador for da raça Quincy!
  2. Em `ProgressionService.java` (linhas 23–26), no método `normalize(PlayerData data)`:
     ```java
     if (!TransformationsHelper.isUnlocked(data, "zanpakuto", data.getCharacter().getActiveForm()))
         data.getCharacter().setActiveForm("zanpakuto","sealed");
     if (!TransformationsHelper.isSelectable(data,"zanpakuto",data.getCharacter().getSelectedForm()))
         data.getCharacter().setSelectedForm("zanpakuto","sealed");
     ```
  3. `FormRegistry.java` valida estritamente apenas a raça `"shinigami"`:
     ```java
     if(!race.equals("shinigami")) throw new IllegalArgumentException("Unsupported race "+race);
     ```
     Para a raça `"quincy"`, `FormRegistry.getGroup("quincy", "zanpakuto")` retorna `null`. Como consequência, `isUnlocked()` e `isSelectable()` retornam `false`.
  4. **Impacto:** A cada login, relog ou morte/clone, um Quincy que estivesse configurado com sua respectiva forma tem seus campos `activeForm` e `selectedForm` forçados para `"sealed"` (Zanpakuto selada Shinigami).
- **Reprodução Comprovada:** O GameTest `reproduceQuincySealedNormalizationOnRelog` executou e confirmou exatamente essa mutação indevida.
- **Proposta de Patch (Isolada para revisão, sem aplicar no código produtivo):**
  Condicionar a normalização da forma ao tipo racial:
  ```java
  // Proposta para ProgressionService.normalize:
  if (Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())) {
      if (!TransformationsHelper.isUnlocked(data, "zanpakuto", data.getCharacter().getActiveForm()))
          data.getCharacter().setActiveForm("zanpakuto", "sealed");
      if (!TransformationsHelper.isSelectable(data, "zanpakuto", data.getCharacter().getSelectedForm()))
          data.getCharacter().setSelectedForm("zanpakuto", "sealed");
  } else if (Reference.RACE_QUINCY.equals(data.getCharacter().getRace())) {
      data.getCharacter().setActiveForm("quincy", "base");
      data.getCharacter().setSelectedForm("quincy", "base");
  }
  ```

### 5.4 Auditoria do `TransformationReward`
- O `TransformationReward` hardcodeia a identidade da Zanpakuto como `CharacterData.RYUJIN` (`String identity = CharacterData.RYUJIN;`), ignorando se o jogador empunha Asauchi, Hyōrinmaru ou Senbonzakura.
- **Resultado da Auditoria no Catálogo:** O arquivo oficial `story_catalog.json` (todas as 28 missões de M13) **não utiliza** `TransformationReward`.
- Essa classe é um legado das primeiras provas conceituais de Ryūjin e deve permanecer inativa na progressão oficial, respeitando o contrato REV-SP-02 (desbloqueio por compra de SP e domínio por treino prático, nunca concessão cega por quest).

---

## 6. Provas Automatizadas Executadas

1. **Compilação e Sintaxe:**
   - `P0RukiaPersistenceGameTests.java` adicionada a `src/main/java/com/bleachmod/gametest/`.
   - `compileJava` executado com exit code 0 (`BUILD SUCCESSFUL in 34s`).
2. **Suíte Completa de Testes (`gradlew check`):**
   - **176 cenários de regressão PASS** (158 legados + 18 cenários de quests/campanha).
   - Zero regressões em Nozarashi (Zaraki), Ryūjin Jakka, Hyōrinmaru, Benihime, Quincy ou Senbonzakura.
3. **Auditoria de Fixtures Python:**
   - Script `audit_p0_persistence.py` executou com exit code 0, atestando conformidade estrutural das 6 fixtures.
