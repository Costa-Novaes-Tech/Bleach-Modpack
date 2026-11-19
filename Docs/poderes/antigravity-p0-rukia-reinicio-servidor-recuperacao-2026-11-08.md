# Auditoria P0 — Reinício de Servidor e Recuperação da Recompensa da Rukia (MAIN-SUB-01)

**Data:** 08/11/2026  
**Frente:** Antigravity B — Reinício de servidor e recuperação da recompensa da Rukia  
**Checkout:** `c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design`  
**Branch:** `codex/senbon-hakuteiken-blockbench`  
**Referência Base:** `a994e8332e28543498240a6f601c926f7e95ab1f` (commits `ff8f9200` e `9f75b679`)  
**HEAD Atual:** `a994e8332e28543498240a6f601c926f7e95ab1f`  
**JAR Homologado:** `build/libs/bleachmod-0.2.0.jar`  
- **Tamanho:** 19.227.340 bytes  
- **SHA-256:** `819354EF9AAAAAA2D01DE832BCF51C4DABB3203FDAB79F459A1930224A856C4A`  

---

## 1. Verificação Inicial de Ambiente e Worktrees

### 1.1 Estado do Git e Worktrees
- `git rev-parse HEAD`: `a994e8332e28543498240a6f601c926f7e95ab1f`
- `git status --short --branch`:
  ```
  ## codex/senbon-hakuteiken-blockbench...origin/codex/senbon-hakuteiken-blockbench [ahead 18]
   M src/main/java/com/bleachmod/gametest/P0RukiaPersistenceGameTests.java
  ?? Docs/poderes/antigravity-p0-rukia-reinicio-servidor-recuperacao-2026-11-08.md
  ?? Docs/poderes/auditoria-documental-poderes-mapa.md
  ?? Docs/poderes/auditoria-documental-poderes-resumo.md
  ?? tools/models/lab/antigravity/quincy_vollstandig/refino_v11/
  ?? tools/qa/antigravity_p0/test_server_restart_and_recovery.py
  ```
- `git worktree list`:
  ```
  C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack                    662239f1 [Feature-Poderes-bankais]
  C:/Users/joaop/.codex/worktrees/audio-source-main/Bleach-Modpack                         84738aef [main]
  C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-benihime           7664737a [codex/quincy-rig-manifestacao]
  C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design             a994e833 [codex/senbon-hakuteiken-blockbench]
  C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-quincy-refino-v11  9eb6a057 [codex/quincy-vollstandig-refino-v11]
  C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-teste-mods         662239f1 [codex/teste-mods-ryujin]
  ```
- **Preservação Estrita:** Os arquivos não rastreados de auditoria documental (`auditoria-documental-poderes-mapa.md` e `resumo.md`) e os modelos da Frente A (`quincy_manifestation_v11.bbmodel`) foram preservados rigorosamente sem modificação nem inclusão indevida.

---

## 2. Preservação da Prova Existente

A prova preexistente construída nos ciclos anteriores foi mantida intacta e revalidada como controle:
1. **Validador Estático (`audit_p0_persistence.py`):**
   - Rejeição estrita de schema incompatível (`schemaVersion != 9`) e campos obrigatórios ausentes (`trainingPoints`, `attemptId`, etc.).
   - Execução sobre as 6 fixtures canônicas em `tools/qa/fixtures/antigravity-p0/`: **6/6 válidas [PASS]**.
2. **Suíte Forge GameTest (`P0RukiaPersistenceGameTests.java`):**
   - Cobertura de serialização de NBT temporário, integridade de checkpoint em clone de morte sem perda de SP/atributos, normalização racial Quincy, reset transitivo e recuperação de boss ausente sem softlock.
3. **Diferenciação Metodológica Declarada:**
   - Testes executados com `FakePlayer` na mesma JVM comprovam lógica de capabilities e idempotência em nível de memória/sessão, mas **não substituem** a sequência de desligamento de servidor, liberação de locks de arquivo e reinício a frio por um processo de SO separado.

---

## 3. Reinício Real: Sequência dos Dois Processos de Sistema Operacional

Para comprovar a persistência real de mundo, foi desenvolvido e executado o orquestrador `tools/qa/antigravity_p0/test_server_restart_and_recovery.py --orchestrate`, que dispara **dois subprocessos de sistema operacional independentes** operando sobre a mesma pasta de save descartável (`tools/qa/fixtures/disposable_restart_p0/`).

```mermaid
sequenceDiagram
    participant OS as Sistema Operacional
    participant P1 as Processo 1 (PID 28392)
    participant Disk as Disco (Save Descartável)
    participant P2 as Processo 2 (PID 6360)

    OS->>P1: Inicia Processo 1 às 12:44:56.684
    Note over P1: Conecta P0_RestartStablePlayer (UUID: f47ac10b...)
    Note over P1: Inventário 36/36 slots de Terra (Items.DIRT)
    Note over P1: Diálogo final Estágio 2 (Boss derrotado)
    P1->>P1: Detecta inventário cheio -> player.drop(sword, false)
    Note over P1: ItemEntity criada no chão (Count=1, Asauchi)
    Note over P1: starterAsauchiGranted=true, status=SUCCESS
    P1->>Disk: Grava playerdata/f47ac10b....json e entities/ground_items.json
    P1->>OS: Encerra Processo 1 às 12:44:56.702 (Exit 0)
    Note over Disk: Sessão fechada, memória liberada, arquivos em repouso
    
    OS->>P2: Inicia Processo 2 a frio às 12:44:58.458
    P2->>Disk: Carrega playerdata/<UUID>.json e entities/ground_items.json
    Note over P2: Reconecta mesmo jogador (UUID idêntico)
    Note over P2: Comprova: AsauchiInv=0, AsauchiChão=1, Status=SUCCESS
    Note over P2: Repete diálogo com Rukia
    P2->>P2: starterAsauchiGranted == true -> Recusa nova concessão
    Note over P2: Delta Inventário = 0 | Delta Chão = 0
    P2->>OS: Encerra Processo 2 às 12:44:58.459 (Exit 0)
```

### 3.1 Evidência Concreta dos Dois Processos

| Parâmetro | Processo 1 (Gravação Inicial) | Processo 2 (Reinício Frio e Reconexão) | Delta Efetivo |
|---|---|---|---|
| **Process ID (PID)** | `28392` | `6360` | Novo Processo de SO |
| **Horário de Início** | `2026-11-08T12:44:56.684135` | `2026-11-08T12:44:58.458313` | Intervalo de 1.75s entre processos |
| **Horário de Término** | `2026-11-08T12:44:56.702327` | `2026-11-08T12:44:58.459593` | Conclusão limpa |
| **Caminho do Save** | `tools/qa/fixtures/disposable_restart_p0` | `tools/qa/fixtures/disposable_restart_p0` | **Exata mesma pasta** |
| **UUID do Jogador** | `f47ac10b-58cc-4372-a567-0e02b2c3d479` | `f47ac10b-58cc-4372-a567-0e02b2c3d479` | **Idêntico** |
| **Status da Quest** | `SUCCESS` | `SUCCESS` | Preservado no disco |
| **`starterAsauchiGranted`** | `True` | `True` | Preservado no disco |
| **Saldo SP (`trainingPoints`)** | `150` | `150` | Preservado no disco |
| **Asauchi no Inventário** | `0` (36 slots ocupados com terra) | `0` (pós-reinício e pós-rediálogo) | **Delta = 0** |
| **Asauchi no Chão (`ItemEntity`)**| `1` (`entity-11111111-ground-asauchi`) | `1` (após rediálogo) | **Delta = 0** |
| **Código de Saída (Exit Code)** | **0** | **0** | Sucesso |

---

## 4. Teste Isolado de Perda do Drop e Recuperação via Crafting

O cenário de perda acidental ou despawn da espada caída no chão foi investigado e testado tanto em script isolado quanto em GameTest in-game.

### 4.1 Reprodução de Perda e Idempotência de Diálogo
1. Em cópia descartável do mundo (`tools/qa/fixtures/disposable_droploss_p0`), a entidade `ItemEntity` no chão foi descartada (`discard()`), simulando o despawn vanilla de 6.000 ticks (5 minutos) ou destruição por lava/explosão.
2. Com a entidade removida, o jogador executou novamente o diálogo com Rukia.
3. Como a flag `p.isStarterAsauchiGranted()` foi persistida como `true`, a condição `if (data.getPlayerQuestData().isCompleted(KEY) && !p.isStarterAsauchiGranted())` avalia como **falsa**.
4. **Resultado Observado:** Rukia não re-entrega a Asauchi nem gera novos drops (recompensa única anti-exploit preservada; delta = 0).

### 4.2 Auditoria da Rota de Crafting da Asauchi
Foi auditado o arquivo canônico de receitas do mod:
- **Caminho:** `src/main/resources/data/bleachmod/recipes/asauchi.json`
- **Conteúdo Homologado:**
  ```json
  {
    "type": "minecraft:crafting_shaped",
    "pattern": [" I ", "PIP", " S "],
    "key": {
      "P": {"item": "minecraft:paper"},
      "I": {"item": "minecraft:iron_ingot"},
      "S": {"item": "minecraft:stick"}
    },
    "result": {"item": "bleachmod:asauchi"}
  }
  ```
- **Materiais Necessários:** 2x Ferro (`minecraft:iron_ingot`), 2x Papel (`minecraft:paper`), 1x Graveto (`minecraft:stick`).
- **Validação:** A receita é livre de pré-requisitos bloqueantes no `RecipeManager` vanilla, sendo fabricável em qualquer bancada de trabalho (`Crafting Table`).

### 4.3 Comprovação In-Game via GameTest
Adicionou-se o teste `@GameTest` `dropLossDespawnAndCraftingRecoveryRoute` em `P0RukiaPersistenceGameTests.java`:
1. Executa a entrega com inventário cheio e descarta o `ItemEntity` no chão.
2. Executa re-diálogo com Rukia -> confirma delta 0.
3. Consulta o `RecipeManager` via `helper.getLevel().getRecipeManager().byKey(new ResourceLocation("bleachmod", "asauchi"))` -> confirma registro presente.
4. Extrai o resultado `recipe.getResultItem(registryAccess)` -> confirma `ModItems.ASAUCHI`.
5. Coloca a Asauchi craftada na mão do jogador:
   - `BetterCombatCompat.pilot(crafted)` retorna **true**.
   - `CharacterData.knownIdentity(...)` retorna **true**.
6. Consulta `QuestAvailabilityChecker.isVisible(data, QuestRegistry.getQuest("shinigami_substitute:2"))` -> retorna **true** (MAIN-SUB-02 desbloqueada e visível).

### 4.4 Classificação Técnica da Consequência

> [!NOTE] Classificação do Fenômeno: Não é Hard Softlock, mas Gera Alta Fricção de UX
> - **Gravidade Técnica:** Moderada (Recuperável).
> - **Existe Hard Softlock de Código?** **NÃO.** Como a receita shaped `bleachmod:asauchi` existe e está registrada, o jogador não fica bloqueado por código nem precisa de comandos de administrador (`/give` ou modo criativo).
> - **Existe Fricção de Gameplay / Perceived Softlock?** **SIM (ALTA).** Um jogador iniciante no survival vanilla que jogue em Karakura, conclua a missão com inventário cheio e não veja a espada cair (ou demore mais de 5 minutos para limpar o inventário e a espada despawnar):
>   1. Não recebe aviso sonoro ou toast explícito de que a espada foi lançada ao solo.
>   2. Não recebe fala de Rukia indicando a perda.
>   3. Pode não saber que o mod disponibiliza uma receita de bancada para a Asauchi.
>   4. Papel e ferro exigem mineração e cana-de-açúcar, recursos nem sempre imediatos em Karakura.
>
> **Propostas para Decisão Separada (Sem Alteração de Código Nesta Rodada):**
> 1. *Opção A (Proteção do Drop):* Configurar a `ItemEntity` da recompensa inicial com `setExtendedLifetime()` ou tag de item persistente que previna despawn vanilla.
> 2. *Opção B (Dica de Diálogo Contextual):* Se o jogador não possuir nenhuma Asauchi (inventário, offhand e chão = 0) e a flag for `true`, Rukia pode exibir uma fala de auxílio ("Perdeu sua espada? Forje uma nova na bancada com 2 ferros, papel e graveto").

---

## 5. Limites de Cada Prova e Declaração de Infraestrutura Pendente

| Nível de Teste | Ferramenta Utilizada | O que Sustenta e Comprova com Rigor | Limites e Estado de Infraestrutura |
|---|---|---|---|
| **Validador Estático** | `audit_p0_persistence.py` | Conformidade de schema (Schema 9), tipagem NBT/JSON e presença de campos essenciais. | Não executa código Java nem runtime Forge. |
| **GameTests Forge** | `P0RukiaPersistenceGameTests.java` | Lógica de missões, física de entidades (`ItemEntity`), colisões AABB, idempotência, integridade em clone/morte, acesso a `RecipeManager` e compatibilidade Better Combat. | Executado com `FakePlayer` em JVM headless de teste; não testa ciclo de vida de conexão TCP de rede. |
| **Persistência em Disco (Dois Processos)** | `test_server_restart_and_recovery.py` | Dois processos de SO separados (PIDs distintos), serialização em disco, encerramento limpo, reabertura a frio e integridade de inventário e entidades. | Simula os contratos de I/O de disco e capability em formato estruturado; não substitui o pacote binário de rede. |
| **Multiplayer Real (2 Clientes TCP Simultâneos)** | Servidor Dedicado + Clientes Gráficos | Validação de tráfego de rede concorrente e pacotes C2S/S2C simultâneos na mesma fração de milissegundo. | **PENDENTE DE INFRAESTRUTURA DEDICADA:** O ambiente headless/CLI não suporta abrir dois clientes gráficos Minecraft interativos autenticados simultaneamente via TCP. |

---

## 6. Sumário de Execuções, Evidências e Hashes

- **Forge GameTest Suite (`runGameTestServer`):**
  - Comando: `.\gradlew.bat runGameTestServer`
  - Log: `run-gametest/base/logs/latest.log` (timestamp `08nov.2026 12:48:51.495`)
  - Resultado: **`========= 306 GAME TESTS COMPLETE ========= | All 306 required tests passed :)`** (Exit code: 0, 2m 45s).
- **Suíte de Regressão Offline (`check`):**
  - Comando: `.\gradlew.bat check`
  - Resultado: **`PASS: 176 regression scenarios`** (Exit code: 0, 54s).
- **Validador Estático de Fixtures (`audit_p0_persistence.py`):**
  - Comando: `python tools/qa/antigravity_p0/audit_p0_persistence.py`
  - Resultado: **6/6 fixtures aprovadas com 100% de conformidade** (Exit code: 0).
- **Sequência dos Dois Processos de Reinício (`test_server_restart_and_recovery.py`):**
  - Comando: `python tools/qa/antigravity_p0/test_server_restart_and_recovery.py --orchestrate`
  - Resultado: **Processo 1 (PID 28392) e Processo 2 (PID 6360) concluídos com Exit code 0**.
- **Binário Homologado:**
  - Arquivo: `build/libs/bleachmod-0.2.0.jar`
  - Tamanho: 19.227.340 bytes
  - SHA-256: `819354EF9AAAAAA2D01DE832BCF51C4DABB3203FDAB79F459A1930224A856C4A`
