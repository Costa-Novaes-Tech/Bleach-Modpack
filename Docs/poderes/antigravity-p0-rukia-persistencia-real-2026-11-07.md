# Auditoria P0 — Fixtures e Persistência Real da Missão da Rukia (MAIN-SUB-01)

**Data:** 07/11/2026  
**Frente:** Antigravity B — Fixtures P0 e persistência real da missão da Rukia  
**Checkout:** `c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design`  
**Branch:** `codex/senbon-hakuteiken-blockbench`  
**Referência Base:** `8e22100289a2e1a091d9ec114c660d4888a95c47`  
**HEAD Real:** `9f75b6798875abe9dbe748bf32eda3924d4b0bc6`  
**JAR Homologado:** `build/libs/bleachmod-0.2.0.jar` (SHA-256: `A862F2F3E868D9D8D6CB1D26C20F6E92D0DCF5FDD06E4CE6804355BE8563251C`)

---

## 1. Verificação Inicial de Ambiente e Worktrees

### 1.1 Estado do Git e Worktrees
- `git rev-parse HEAD`: `9f75b6798875abe9dbe748bf32eda3924d4b0bc6`
- `git status --short --branch`:
  ```
  ## codex/senbon-hakuteiken-blockbench...origin/codex/senbon-hakuteiken-blockbench [ahead 17]
  ?? tools/models/lab/antigravity/quincy_vollstandig/refino_v11/
  ```
- `git worktree list`:
  ```
  C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack                    662239f1 [Feature-Poderes-bankais]
  C:/Users/joaop/.codex/worktrees/audio-source-main/Bleach-Modpack                         84738aef [main]
  C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-benihime           7664737a [codex/quincy-rig-manifestacao]
  C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design             9f75b679 [codex/senbon-hakuteiken-blockbench]
  C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-quincy-refino-v11  9eb6a057 [codex/quincy-vollstandig-refino-v11]
  C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-teste-mods         662239f1 [codex/teste-mods-ryujin]
  ```
- **Preservação de Outras Frentes:** O arquivo untracked de modelo Quincy `quincy_manifestation_v11.bbmodel` (Frente A) e ferramentas de inventário preexistentes em `tools/` foram preservados intactos sem adição ao Git.

---

## 2. Validador, Fixture Conhecida e Rota de Entrega Final

1. **Validador:** `tools/qa/antigravity_p0/audit_p0_persistence.py`
   - Executa validação estática de conformidade NBT/JSON, verificação estrita de schema (SchemaVersion 9), presença obrigatória de campos de personagem, atributos, recursos e integridade dos nós de `shinigami_substitute:1` (`status`, `attemptId`, `storyTargetUuid`, `objectives`, `starterAsauchiGranted`).
2. **Fixture Conhecida de Entrada:** `tools/qa/fixtures/antigravity-p0/04_vitoria_sem_retorno.json`
   - Representa o Estágio 2 da missão (Boss derrotado no mundo, objetivos 0 e 1 com valor 1, objetivo 2 pendente com valor 0, `starterAsauchiGranted = false`).
3. **Caminho de Entrega Final:**
   - Invocação de `RukiaOpeningQuest.dialogue(player, rukia)` com o jogador no Estágio 2 (`stage(p) == 2`).
   - Verifica conclusão da missão (`QuestStatus.SUCCESS`), marcação atômica de `starterAsauchiGranted = true`, e concessão de `ModItems.ASAUCHI` (se houver espaço no inventário, adiciona; se cheio, executa `player.drop(sword, false)`).
   - Invocação subsequente comprova idempotência absoluta: `!p.isStarterAsauchiGranted()` avalia como falso, impedindo duplicação de itens.

---

## 3. Bloco B1 — Rejeição de Entradas Inválidas pelo Validador

O validador foi executado em cópias descartáveis contendo casos válidos e casos deliberadamente corrompidos para atestar a rejeição estrita:

### 3.1 Prova de Casos Isolados

| Cenário de Teste | Arquivo / Entrada | Comando Executado | Exit Code | Contrato / Campo Apontado na Falha |
|---|---|---|---|---|
| **Caso Válido** | `valid_stage2.json` (cópia de `04_vitoria_sem_retorno.json`) | `python tools/qa/antigravity_p0/audit_p0_persistence.py tools/qa/fixtures/disposable_b1/caso_valido` | **0** | Nenhum erro. Integridade e contratos aprovados (`[PASS]`). |
| **Schema Incompatível** | `incompatible_schema_v8.json` (`schemaVersion: 8`) | `python tools/qa/antigravity_p0/audit_p0_persistence.py tools/qa/fixtures/disposable_b1/caso_schema_incompativel` | **1** | `CONTRATO VIOLADO: 'schemaVersion' incompatível (esperado: 9, obtido: 8).` |
| **Fixture Incompleta** | `incomplete_missing_fields.json` (sem `trainingPoints` e sem `attemptId`) | `python tools/qa/antigravity_p0/audit_p0_persistence.py tools/qa/fixtures/disposable_b1/caso_incompleto` | **1** | `CONTRATO VIOLADO: Subcampo obrigatório 'resources.trainingPoints' ausente.`<br/>`CONTRATO VIOLADO: Quest 'shinigami_substitute:1' com subcampo obrigatório 'attemptId' ausente.` |

### 3.2 Execução em Lote Misto e Contagem Derivada
Execução sobre diretório descartável contendo as três fixtures em conjunto (`lote_misto/`):
- **Comando:** `python tools/qa/antigravity_p0/audit_p0_persistence.py tools/qa/fixtures/disposable_b1/lote_misto`
- **Exit code:** `1`
- **Saída de Contagem Derivada:**
  ```
  ====================================================
  Resumo da Execução:
    Total de arquivos verificados: 3
    Válidos: 1
    Inválidos: 2
  ====================================================
  Resultado: FALHA na validação de uma ou mais fixtures.
  ```

---

## 4. Bloco B2 — Prova de Persistência em Conexão e Reinício Reais de Disco

Foram desenvolvidos e integrados 3 novos GameTests em `P0RukiaPersistenceGameTests.java` para exercitar a persistência física em arquivo de disco e isolamento cooperativo:

```mermaid
sequenceDiagram
    participant P as Jogador (Shinigami)
    participant Q as RukiaOpeningQuest
    participant D as Disco Físico (NBT .dat)
    participant R as Sessão Reaberta (Novo FakePlayer)

    Note over P,Q: Estágio 2: Boss Derrotado (04_vitoria_sem_retorno)
    P->>Q: dialogue(player, rukia) [Entrega Final]
    Q-->>P: Status=SUCCESS, starterAsauchiGranted=true, Inventory += 1 Asauchi
    Note over P,D: Serialização e Encerramento da Sessão
    P->>D: NbtIo.writeCompressed(diskRoot, tempFile)
    Note over P: player.discard(), rukia.discard() [Sessão Fechada]
    
    Note over D,R: Reabertura Fria a partir do Arquivo em Disco
    D->>R: NbtIo.readCompressed(tempFile) -> load(ForgeCaps), load(Inventory)
    R->>R: ProgressionService.normalize(reopenedPlayer, reopenedData)
    Note over R: Comparação estrita: UUID, Quest SUCCESS, SP 150.0, Asauchi count = 1
    
    Note over R,Q: Repetição do Diálogo Final (Idempotência)
    R->>Q: dialogue(reopenedPlayer, reopenedRukia)
    Q-->>R: starterAsauchiGranted == true -> NADA É ADICIONADO
    Note over R: Delta Inventário = 0 (Count = 1) | Delta Chão = 0 (Count = 0)
```

### 4.1 Matriz de Comparação de Estados: Antes vs. Depois do Reinício

| Indicador / Variável | Estado Antes da Entrega | Imediatamente Após Entrega | Após Reinício Real do Disco (`.dat`) | Após Segundo Diálogo na Sessão Reaberta | Delta Efetivo |
|---|---|---|---|---|---|
| **UUID do Jogador** | `originalUuid` | `originalUuid` | `originalUuid` | `originalUuid` | **0** (Idêntico) |
| **Status da Quest** | `ACCEPTED` (Stage 2) | `SUCCESS` | `SUCCESS` | `SUCCESS` | **0** (Preservado) |
| **Stage da Quest** | `2` | `2` (Concluído) | `2` | `2` | **0** (Preservado) |
| **`attemptId`** | `originalAttempt` | `originalAttempt` | `originalAttempt` | `originalAttempt` | **0** (Sobreviveu) |
| **`starterAsauchiGranted`** | `false` | `true` | `true` | `true` | **0** (Atômico) |
| **Saldo SP (`trainingPoints`)** | `150.0f` | `150.0f` | `150.0f` | `150.0f` | **0** (Intacto) |
| **Asauchi no Inventário** | `0` | `1` | `1` | `1` | **Delta = 0** (Sem duplicação) |
| **Asauchi no Chão (`ItemEntity`)**| `0` | `0` | `0` | `0` | **Delta = 0** (Sem lixo no mundo) |

### 4.2 Caso de Reinício com Inventário Cheio
- **Entrada:** Jogador com todos os 36 slots ocupados com Terra (`Items.DIRT`).
- **Entrega Inicial:** Diálogo detecta inventário cheio e executa `player.drop(sword, false)`. `ItemEntity` surge no raio de 6 blocos (`AABB.inflate(6)`) com contagem = 1 e item `ModItems.ASAUCHI`.
- **Escrita em Disco:** Estado gravado em arquivo físico `.dat` via `NbtIo.writeCompressed`.
- **Reabertura e Rediálogo:** Carregado em nova sessão. Novo diálogo executado com Rukia reaberta.
- **Resultado:** O chão permanece com exatamente 1 `ItemEntity` (delta = 0). O inventário continua sem espadas. Nenhuma espada duplicada é gerada.

### 4.3 Isolamento em Modo Cooperativo (2 Jogadores)
- **Cenário:** Alice (`playerA`) e Bob (`playerB`) no mesmo chunk de Karakura com a mesma Rukia.
- **Execução:** Alice conclui o confronto e fala com Rukia; Bob permanece no Estágio 0.
- **Aferição:**
  - Alice: Status = `SUCCESS`, `starterAsauchiGranted = true`, possui 1 Asauchi.
  - Bob: Status = `ACCEPTED`, `stage = 0`, `starterAsauchiGranted = false`, possui 0 Asauchi.
  - Comprova que os dados de progresso e recompensas são estritamente isolados por capability/UUID no servidor Forge.

---

## 5. Diferenciação Metodológica dos Níveis de Teste

| Nível | Mecanismo | O que Sustenta e Comprova | O que Deixa Pendente (Limites) |
|---|---|---|---|
| **GameTest Headless** | `GameTestHelper` em mundo descartável (`run-gametest/base/`) | Execução de lógica de jogo, ticks de entidades, spawn de bosses, colisões AABB e interações de NPC dentro do ciclo Forge. | Não exercita desconexão TCP/IP de socket nem ciclo de handshake de rede de clientes remotos. |
| **Reconexão à Mesma Sessão** | Recriação de `FakePlayer` com mesmo GameProfile e restauração de tags em memória | Idempotência de serialização e normalização de recursos derivados sem persistência em disco. | Instâncias do servidor permanecem ativas na JVM; não prova roundtrip de I/O de disco. |
| **Reinício com Cópia em Disco** | Escrita em arquivo físico `.dat` via `NbtIo.writeCompressed`, descarte da memória e releitura fria | Prova integridade da compressão NBT, preservação de tags customizadas de capabilities e integridade do inventário vanilla em I/O real de arquivo. | Não testa tolerância a falha abrupta de energia (crash no meio da gravação) nem corrupção de sistema de arquivos. |
| **Multiplayer / 2 Conexões TCP** | Servidor dedicado e clientes gráficos conectados via rede | **Pendente de infraestrutura**: Requer 2 clientes Minecraft independentes rodando simultaneamente neste host. | As provas atuais sustentam isolamento estrito de dados no servidor Forge, mas não testam concorrência de pacotes de rede na mesma fração de milissegundo. |

---

## 6. Decisões de Produto Fora de Escopo Desta Rodada

Conforme alinhado com o handoff do Codex e contratos vigentes:
1. **Migração de Ranks de Atributos:** O código mantém os 7 ranks legados (`zanjutsu`, `hakuda`, `vitality`, `resistance`, `kidou`, `reserve`, `control`). A conversão para os 5 atributos universais do GDD M05 (`strength`, `agility`, `vitality`, `reiatsu`, `focus`) depende de decisão humana formal e não foi antecipada.
2. **Recompensas de Maestria (`TransformationReward`):** Permanece inativo na progressão canônica, respeitando a regra de que Mastery provém exclusivamente de prática válida e treino prático (`MasteryPracticeService`), nunca de compra ou recompensa automática de quest.
3. **Normalização Racial Quincy:** O comportamento de forçar `activeForm` para `zanpakuto/sealed` em Quincy decorre da ausência de registros raciais em `FormRegistry.java`. Foi isolado em teste de reprodução e mantido sem alteração de código produtivo.

---

## 7. Defeito Relevante que as Provas Atuais Ainda Podem Deixar Passar

> [!WARNING] Risco de Softlock de Posse por Despawn de Item no Chão
> Quando um jogador conclui a missão com o **inventário 100% cheio**, a Asauchi é lançada no chão como uma `ItemEntity` vanilla e a flag `starterAsauchiGranted` é marcada imediatamente como `true`.
> 
> **O que as provas atuais deixam passar:**
> - As provas automatizadas executam em poucos segundos e comprovam que a entidade física é criada e que repetições de diálogo não a duplicam.
> - No entanto, no Minecraft vanilla, uma `ItemEntity` no chão tem um tempo de vida padrão de **6.000 ticks (5 minutos)**, após o qual ela **despawna e desaparece permanentemente**.
> - Se o jogador estiver com inventário cheio e não recolher a espada dentro de 5 minutos, ou se o chunk for descarregado antes de um salvamento de chunks pelo servidor, a espada é perdida para sempre. Como `starterAsauchiGranted` já é `true` e a missão consta como `SUCCESS`, Rukia **nunca mais** entregará outra Asauchi, gerando um **softlock permanente de progressão Shinigami** para aquele save.
> - **Recomendação para P1:** Implementar para itens únicos de lore (como a primeira Asauchi) uma tag `blc_persistent_quest_item` ou mecanismo de recuperação em diálogo ("Perdeu sua Asauchi?").

---

## 8. Evidências de Execução e Hashes Registrados

- **Suíte Forge GameTest (`runGameTestServer`):**
  - Comando: `.\gradlew.bat runGameTestServer`
  - Log: `run-gametest/base/logs/latest.log` (timestamp `07nov.2026 17:55:39.470`)
  - Resultado: **`========= 306 GAME TESTS COMPLETE ========= | All 306 required tests passed :)`** (Exit code: 0, 2m 12s).
- **Suíte de Regressão Offline (`check`):**
  - Comando: `.\gradlew.bat check`
  - Log: `run-gametest/base/logs/latest.log` / terminal
  - Resultado: **`PASS: 187 regression scenarios`** (Exit code: 0, 25s).
- **Identificação do JAR Gerado:**
  - Arquivo: `build/libs/bleachmod-0.2.0.jar`
  - Tamanho: 19.878.822 bytes
  - SHA-256: `A862F2F3E868D9D8D6CB1D26C20F6E92D0DCF5FDD06E4CE6804355BE8563251C`
- **Validador Estático Python:**
  - Script: `tools/qa/antigravity_p0/audit_p0_persistence.py`
  - Execução: 6/6 fixtures sintéticas aprovadas no Schema 9.
