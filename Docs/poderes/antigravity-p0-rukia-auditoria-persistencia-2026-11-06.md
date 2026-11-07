# Auditoria P0 — Persistência, Dados de Saves e Fluxo Integrado MAIN-SUB-01

**Data:** 06/11/2026  
**Frente:** Antigravity B — P0 pós-Rukia, persistência e preparação de lore  
**Branch:** `codex/senbon-hakuteiken-blockbench` (alinhada em fast-forward sobre `9eb6a057`, commit base auditado `1839a3bb`)  
**Checkout:** `c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design`  
**Escopo:** Auditoria técnica rigorosa de persistência (schema 9), validação de salvamento/carregamento, integridade de checkpoints em morte/clone, idempotência de recompensas, recuperação de estado e reprodução desacoplada dos lifecycles Quincy pós-relog.

---

## 1. Contexto, Histórico e Correção de Conclusões

- A missão `MAIN-SUB-01` ("Um Hollow na área", chave `shinigami_substitute:1`) já se encontra integrada e mesclada na base pelo commit `9eb6a057`.
- **Retificação e Rigor Metodológico (Auditoria v12):**
  1. *Distinção de Suítes de Teste:* A execução de `.\gradlew check` executa unicamente as regressões unitárias offline (`MvpRegressionTest.java`, totalizando **176 cenários PASS**). Ela **não** executa os testes do framework Forge GameTest (`P0RukiaPersistenceGameTests.java`), que são compilados por `compileJava` e requerem a task dedicada `runGameTestServer`. A menção anterior de que `check` aprovava a suíte de GameTests foi uma inferência incorreta, agora formalmente corrigida.
  2. *Execução Efetiva do Runner GameTest:* A suíte headless `runGameTestServer` foi executada concretamente no diretório descartável `run-gametest/base/`, registrando **302/302 GameTests PASS** em `run-gametest/base/logs/latest.log` (timestamp `06/11/2026 19:51:26`).
  3. *Limites de Observação:* Testes em nível de GameTest/FakePlayer comprovam integridade de serialização de capability e inventário no servidor, mas **não equivalem a uma conexão TCP com cliente dedicado real**. O encerramento/reabertura de cliente com observador humano e tráfego de rede continua sendo um nível superior de homologação.
- **Preservação de Propriedade e Código:**
  - Código produtivo de quests, progressão e persistência permanece estritamente **somente leitura**.
  - O arquivo não rastreado `tools/models/lab/antigravity/quincy_vollstandig/refino_v11/quincy_manifestation_v11.bbmodel` pertence à frente A e foi integralmente preservado sem ser incluído no commit ou alterado.

---

## 2. Mapa Estático P0 do Fluxo Integrado de MAIN-SUB-01

A missão `MAIN-SUB-01` (`shinigami_substitute:1`) estrutura-se em 3 estágios determinísticos controlados pelo servidor:

```mermaid
flowchart TD
    A["Início Shinigami (Schema 9)"] --> B["Estágio 0: Apresentação"]
    B -->|"Aceite da Quest (QuestService.startQuest)"| B1["Waypoint para Rukia (karakura_inicio)<br/>attemptId gerado | encounterStarted = false"]
    B1 -->|"Diálogo com Rukia (RukiaOpeningQuest.dialogue)"| C["Estágio 1: Confronto Hollow Boss"]
    C --> C1["Spawn hollow_boss (raio 6 a 20 blocos sobre solo rígido)<br/>blc_quest_key = shinigami_substitute:1<br/>TAG_QUEST_OWNER = player.UUID<br/>blc_quest_attempt = attemptId<br/>encounterStarted = true | storyTargetUuid = rukia.UUID"]
    
    C1 -->|"Morte do Jogador / Morte não-creditada do Boss"| D["Checkpoint de Falha / Retry Pendente"]
    D -->|"onPlayerDeath / onUncreditedBossDeath<br/>cleanup(player) | restartObjectiveAttempt(1)<br/>attemptId renovado | isRetryPending = true<br/>Estágio 0 PRESERVADO"| C1
    
    C1 -->|"Boss ausente / Despawn acidental"| D2["Recuperação sem Softlock (recoverMissingEncounter)<br/>Detecta ausência do boss vinculado<br/>Reseta tentativa sem avançar vitória indevida"]
    D2 --> D
    
    C1 -->|"Derrota Legítima do Boss pelo Invocador"| E["Estágio 2: Retorno à Rukia"]
    E --> E1["Objetivos 0 e 1: Concluídos (1/1)<br/>Objetivo 2 Ativo (Retorno)<br/>starterAsauchiGranted = false"]
    
    E1 -->|"Diálogo Final com Rukia (RukiaOpeningQuest.dialogue)"| F["Conclusão e Entrega da Asauchi"]
    F --> F1["Status = SUCCESS | starterAsauchiGranted = true<br/>Se inventário livre: adiciona 1 Asauchi<br/>Se inventário cheio: player.drop(sword, false)<br/>Segundo diálogo: IDEMPOTENTE (delta = 0)"]
    F1 --> G["MAIN-SUB-02 Disponível no Diário (Gameplay futuro)"]
```

---

## 3. Matriz de Persistência: Capability vs. Inventário Vanilla vs. Estados Transitórios

Uma distinção crítica corrigida nesta auditoria é a separação arquitetural entre a **Capability do Jogador (`PlayerData`)** e o **Inventário Físico do Jogador (`player.getInventory()`)**:

| Subsistema | Campo / Elemento | Local de Armazenamento | Política em Relog / Dimensão / Clone |
|---|---|---|---|
| **Versão** | `schemaVersion` (int = 9) | Raiz do NBT da Capability | Obrigatório para migração; persistente. |
| **Recursos (SP)**| `trainingPoints` | `resources.trainingPoints` | **Persistente autoritativo**. Sobrevive clone e relog. |
| **Recursos (Reiatsu)**| `maxReiatsu`, `currentReiatsu` | `resources` | Persistente; normalizado com base em atributos. |
| **Recursos (Stamina)**| `stamina`, `maxStamina` | `resources` | Persistente; derivada de `resistance`. |
| **Recursos (Carga)**| `actionCharge` | `resources` | **Transitório**: zerado em relog, dimensão e clone. |
| **Atributos** | 7 Ranks (`zanjutsu`, `hakuda`, `vitality`, `resistance`, `kidou`, `reserve`, `control`) | `attributes` | **Persistente autoritativo**. Sobrevive clone e relog. Reverte a 0 se tag ausente. |
| **Personagem** | `race`, `zanpakutoIdentity` | `character` | Persistente; isolado por perfil racial. |
| **Personagem** | `unlockedForms`, `masteries` | `character` | Persistente; isolado por Zanpakuto. |
| **Combate** | `combatState`, `guardLease` | `status` | **Transitório**: limpo via `clearTransientState()`. |
| **Quests** | `status`, `stage`, `attemptId` | `playerQuestData.quests` | **Persistente autoritativo**. Mantém checkpoint de etapa. |
| **Quests** | `starterAsauchiGranted` | `QuestProgress` | **Persistente autoritativo**. Idempotência absoluta. |
| **Quests** | `storyTargetUuid` | `QuestProgress` | **Persistente**. Garante retorno ao mesmo NPC de Karakura. |
| **Quests** | `waypoints` | `playerQuestData.waypoints` | Persistente; recalculado pelo servidor. |
| **Quincy (Permanente)**| `vollstandigLearned`, `antithesisBound`| `quincy` | Persistente; sobrevive clone e relog. |
| **Quincy (Transitório)**| `vollstandigActive` | `quincy` | **Transitório**: desativado via `resetTransientState()`. |
| **Itens Físicos** | `Asauchi` (`ModItems.ASAUCHI`) | `player.getInventory()` (Vanilla `Player`) | **Vanilla Player Entity**. Não reside na capability `PlayerData`. |

---

## 4. Matriz Estruturada de Casos de Teste (GameTests & Regressões)

| Caso | Entrada / Cenário | Asserção / Invariante | Falha Detectável | Resultado Concreto | Evidência | Limite de Validade |
|---|---|---|---|---|---|---|
| **1. Estágios de Rukia & AttemptId** | Shinigami aceita quest, inicia encontro, derrota boss e conclui diálogo final com saves intermediários em cada estágio. | `stage` preserva 0, 1 e 2; `attemptId` e `storyTargetUuid` sobrevivem serialização NBT; Asauchi concedida apenas no estágio final. | Desserialização perder `attemptId`, corromper etapa ou avançar sem cumprir objetivo. | **PASS** | `P0RukiaPersistenceGameTests#saveAndLoadPreservesAllRukiaStagesAndAttemptId` | Valida ciclo de vida do servidor; não valida conexão TCP de cliente. |
| **2. Restauração de Sessão & Claim Único** | Jogador conclui quest, recebe Asauchi. Cria-se nova sessão de jogador restaurando tanto capability NBT quanto `ListTag` do inventário vanilla; executa novo diálogo. | Inventário mantém exatamente 1 Asauchi (delta = 0); nenhuma nova `ItemEntity` é gerada no chão (delta = 0). | FakePlayer vazio mascarar contagem; repetição de diálogo duplicar item no inventário ou no chão. | **PASS** | `P0RukiaPersistenceGameTests#simulatedSessionRestorationMaintainsSingleAsauchiClaim` | Simulação em nível de servidor. Relog com desconexão de rede requer cliente dedicado. |
| **3. Clone/Morte & Saldo Estrito** | Jogador compra Rank 1 de Zanjutsu (de 250 SP para exatamente 150 SP, $100 \times 1$), define Mastery 15.5, morre no combate. Executa `onPlayerDeath`, serializa e carrega em novo corpo via clone/resetTransientState. | SP é exatamente 150 (`== 150`); Rank Zanjutsu é exatamente 1 (`== 1`); Mastery é 15.5; `attemptId` e checkpoint estágio 1 preservados; tag attributes ausente zera com segurança. | Inequação fraca (`saldo >= 0`) aceitar perda de pontos; clone zerar Mastery ou redefinir quest. | **PASS** | `P0RukiaPersistenceGameTests#cloneOnDeathPreservesCheckpointsAndPointsWithoutDataLoss` | Exercita lifecycle `onPlayerDeath` + `resetTransientState` + NBT; não dispara evento Forge `PlayerEvent.Clone` real de rede. |
| **4. Drop Físico em Inventário Cheio** | Jogador com todos os 36 slots do inventário ocupados com Terra conclui o diálogo final de entrega da Asauchi. | `ItemEntity` no chão com raio 6 blocos: contagem = 1, item = `ModItems.ASAUCHI`, stack count = 1. Segundo diálogo não dropa novo item. | Falso positivo por flag booleana sem checagem de entidade física; espada ser perdida no vácuo ou duplicada. | **PASS** | `P0RukiaPersistenceGameTests#fullInventoryDropsAsauchiSafely` | Valida detecção física via AABB no mundo do teste; não valida limpeza por despawn vanilla de 5 minutos. |
| **5. Quincy: Normalização de Forma** | Jogador Quincy com `selectedForm` e `activeForm` configurados para `"vollstandig"`. Executa `ProgressionService.normalize(data)`. | Formas são forçadas para `"sealed"` devido à restrição estrita de raça em `FormRegistry.java` (falta suporte a Quincy). | Falso negativo acreditando que `normalize` reseta a flag transitiva `vollstandigActive`. | **PASS (Reprodução)** | `P0RukiaPersistenceGameTests#reproduceQuincyFormNormalizationToSealed` | Prova a anomalia estática no serviço de normalização sem alterar código produtivo. |
| **6. Quincy: Ciclo Transitório** | Jogador Quincy com `vollstandigLearned=true` e `vollstandigActive=true`. Executa `data.resetTransientState()`. | `vollstandigActive` é desativado (`false`); `hasVollstandig()` permanece concedido (`true`). | Misturar limpeza de estado temporário com normalização de formas de Zanpakuto. | **PASS** | `P0RukiaPersistenceGameTests#testQuincyTransientResetLifecycle` | Valida método de capability chamado no logout/dimensão/respawn. |
| **7. Segundo Caso: Boss Ausente sem Softlock** | Jogador aceita quest, inicia encontro (Estágio 1). O Boss é removido do mundo (despawn acidental). Jogador fala com Rukia via `recoverMissingEncounter`. | `isRetryPending=true`; `attemptId` é renovado; `encounterStarted=false`; checkpoint Estágio 1 é mantido; novo diálogo reinicia o combate sem softlock. | Save ficar travado infinitamente esperando um boss inexistente; retry herdar attemptId antigo e permitir exploit. | **PASS** | `P0RukiaPersistenceGameTests#missingBossEncounterRecoversViaRukiaWithoutSoftlock` | Prova recuperação em servidor; não substitui logs de IA natural em mundos abertos. |

---

## 5. Fixtures Sintéticas e Auditoria Estática Python

As 6 fixtures em `tools/qa/fixtures/antigravity-p0/` foram atualizadas com os 7 ranks de atributos (`zanjutsu`, `hakuda`, `vitality`, `resistance`, `kidou`, `reserve`, `control`) e validadas pelo script portátil `tools/qa/antigravity_p0/audit_p0_persistence.py`:

| Fixture | SHA-256 | Estado Representado | Invariante Validada |
|---|---|---|---|
| `01_primeiro_acesso.json` | `cfa86557d80787a7a2642502bddaadb83ea8d72d619d2f465e224902ad791bdc` | Shinigami recém-criado, schema 9 | SP=0, 0 ranks, sem quest iniciada, Asauchi não entregue. |
| `02_quest_aceita.json` | `644b802b3e82b6e8ef02458460f957b90dea550761aff69dbe409f1242a9a191` | Stage 0 (apresentação), waypoint ativo | Waypoint para Rukia Overworld, attemptId gerado. |
| `03_alvo_ativo.json` | `5374c3fca7af3bbe97a6b100e96880656b07866b5a5739b4c8473bb93c730a92` | Stage 1 (boss spawnado) | `encounterStarted=true`, boss vinculado ao attemptId. |
| `04_vitoria_sem_retorno.json`| `c7c34beb7e6e68b500ce8a0ea2857fd3c972f41f22363c22c050c5a800abd46f` | Stage 2 (boss derrotado, pendente volta)| Obj 0 e 1 = 1, Obj 2 = 0, Asauchi ainda não entregue. |
| `05_dialogo_final_asauchi_entregue.json` | `5ebbbd1931e1dd23f2a22deb1f4cc81d42e242f153759f623c2b5d31a2dcb65a` | Concluído (SUCCESS) | `starterAsauchiGranted=true`, Asauchi claim consumido. |
| `06_tentativa_falhada_retry.json` | `98c79b94c08722c38b3c32e2fc7aa1ea65aa27f52598c03f50f44f7ec6417170` | Stage 1 falhado (morte/alvo perdido)| Obj 0 = 1, Obj 1 = 0, `isRetryPending=true`, novo attemptId. |

*Escopo do script Python:* Realiza auditoria estática de conformidade de schema JSON, estrutura de NBT e integridade de hashes. Não simula execução de bytecode Java.

---

## 6. Provas Automatizadas Concretamente Executadas

1. **Compilação e Tipagem (`compileJava`):**
   - Exit code: 0 (`BUILD SUCCESSFUL in 51s`).
   - `P0RukiaPersistenceGameTests.java` compilado com rigor estrito de tipos e imports.
2. **Forge GameTest Runner Headless (`runGameTestServer`):**
   - Diretório de trabalho: `run-gametest/base/`.
   - Log bruto registrado: `run-gametest/base/logs/latest.log` (timestamp `06nov.2026 19:51:26.889`).
   - Resultado: **`All 302 required tests passed :)`** (incluindo todos os 7 GameTests de P0).
   - Exit code: 0 (`BUILD SUCCESSFUL in 2m 49s`).
3. **Regressões Unitárias Globais (`check`):**
   - Exit code: 0 (`BUILD SUCCESSFUL in 19s`).
   - Resultado: **`PASS: 176 regression scenarios`**.
   - Zero regressões em Ryūjin Jakka, Hyōrinmaru, Nozarashi, Benihime, Quincy ou Senbonzakura.
4. **Validação Estática de Fixtures (`audit_p0_persistence.py`):**
   - Exit code: 0 (`Conclusão: Todas as 6 fixtures sintéticas validadas com integridade estrutural`).

---

## 7. Diagnóstico e Proposta de Patch Isolada para Normalização Quincy

Conforme comprovado no teste funcional `reproduceQuincyFormNormalizationToSealed`:
- **Causa Raiz:** Em `ProgressionService.normalize(PlayerData data)`, o método consulta `TransformationsHelper.isUnlocked` e `isSelectable`, que delegam para `FormRegistry.getGroup(race, "zanpakuto")`. Como `FormRegistry` lança exceção ou retorna `null` para qualquer raça que não seja `"shinigami"`, a condição `!isUnlocked(...)` avalia como verdadeira, forçando `activeForm` e `selectedForm` para `"sealed"`.
- **Proposta de Patch (Somente Documental, para revisão futura):**
  ```java
  // Em ProgressionService.java (normalize):
  if (Reference.RACE_SHINIGAMI.equals(data.getCharacter().getRace())) {
      if (!TransformationsHelper.isUnlocked(data, "zanpakuto", data.getCharacter().getActiveForm()))
          data.getCharacter().setActiveForm("zanpakuto", "sealed");
      if (!TransformationsHelper.isSelectable(data, "zanpakuto", data.getCharacter().getSelectedForm()))
          data.getCharacter().setSelectedForm("zanpakuto", "sealed");
  } else if (Reference.RACE_QUINCY.equals(data.getCharacter().getRace())) {
      // Quincy não possui grupos de Zanpakuto registrados no FormRegistry
      // Manter formas raciais próprias sem forçar 'sealed' de Shinigami
      if ("sealed".equals(data.getCharacter().getActiveForm())) {
          data.getCharacter().setActiveForm("quincy", "base");
      }
  }
  ```
  *Nota:* Esta proposta não foi aplicada ao código produtivo neste ciclo, respeitando o contrato de somente-leitura.
