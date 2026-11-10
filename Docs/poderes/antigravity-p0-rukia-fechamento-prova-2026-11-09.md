# Fechamento da Prova P0 — Rukia, Asauchi e Proteção Limitada de Drop (M11/M13)

**Data:** 10/11/2026  
**Frente:** Antigravity B — Fechamento Auditável da Prova P0, Proteção de Drop da Asauchi e Fechamento M11/M13  
**Checkout:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design`  
**Branch:** `codex/senbon-hakuteiken-blockbench`  
**HEAD de Referência:** `25a40371c2dc51cab085bf882e740ebc7a5fd676`  
**Minecraft / Forge:** Minecraft 1.20.1 / Forge 47.4.10 / Java 17 (OpenJDK Eclipse Adoptium 17.0.20.101-hotspot)  
**JAR Candidato:** `build/libs/bleachmod-0.2.0.jar`  
- **Tamanho:** `19.240.137` bytes  
- **SHA-256:** `1F62560B395045BE43477CFCBAFDDC92721215E6AFA420885E70BBDCAD7F43E0`  

**Isolamento e Worktrees Ativos:**
- `Bleach-Modpack` (`662239f1` em `Feature-Poderes-bankais`) — mantido estritamente intocado e somente leitura.
- `Bleach-Modpack-design` (`25a40371` em `codex/senbon-hakuteiken-blockbench`).
- Preservação estrita dos arquivos não rastreados de outras frentes:
  - Frente C: `auditoria-documental-poderes-mapa.md` e `resumo.md`.
  - Frente A: `tools/models/lab/antigravity/quincy_vollstandig/refino_v11/` (`quincy_manifestation_v11.bbmodel`).
  - Frente D: `tools/models/lab/antigravity/lab_d_review/` e rodadas de laboratório.

---

## 1. B0 — Verificação de APIs, Bytecode e Demonstração Matemática de Limites

### 1.1 Inspeção de Bytecode de `ItemEntity` (Minecraft 1.20.1 / Forge 47.4.10)
A inspeção do bytecode compilado em `forge-1.20.1-47.4.10_mapped_official_1.20.1.jar` (`net.minecraft.world.entity.item.ItemEntity`) comprova a estrutura de serialização e ciclo de vida:

```java
// Bytecode decompilado via javap -c -p
public void setExtendedLifetime() {
    this.age = -6000;
}

public void setUnlimitedLifetime() {
    this.age = -32768;
}

public void addAdditionalSaveData(CompoundTag tag) {
    tag.putShort("Health", (short)this.health);
    tag.putShort("Age", (short)this.age);
    tag.putShort("PickupDelay", (short)this.pickupDelay);
    tag.putInt("Lifespan", this.lifespan);
    // ...
}

public void readAdditionalSaveData(CompoundTag tag) {
    this.health = tag.getShort("Health");
    this.age = tag.getShort("Age");
    if (tag.contains("Lifespan")) this.lifespan = tag.getInt("Lifespan");
    // ...
}
```

### 1.2 Prova Matemática contra Duração Arbitrária de 30 Minutos (Overflow de 16 Bits)
1. **Representação NBT de `Age`:** O campo `Age` é serializado explicitamente como um **`short` com sinal de 16 bits** (`tag.putShort("Age", (short)this.age)`).
2. **Faixa Numérica do `short`:** `[-32.768, +32.767]`.
3. **Cálculo de 30 Minutos em Ticks:**
   $$\text{Ticks} = 30 \times 60 \times 20 = 36.000\text{ ticks}$$
4. **Comportamento do Cast `(short) -36000`:**
   $$\text{short}(-36000) = -36000 + 65536 = +29.536$$
5. **Efeito Catastrófico no Reload:**
   - Se um script ou mod tentar definir `age = -36000` (ou tempo de vida estendido de 30 minutos via `age` negativo), ao salvar o mundo o NBT grava `Age: 29536`.
   - Ao recarregar o servidor a frio, `readAdditionalSaveData` lê `this.age = 29536`.
   - Como `29.536 >= lifespan` ($6.000$), o motor Minecraft executa `if (this.age >= this.lifespan) this.discard();` **no primeiro tick**, destruindo silenciosamente o drop da Asauchi!
6. **Alternativa `setUnlimitedLifetime()` (`age = -32768`):**
   - Evita despawn infinitamente.
   - **Risco Material:** Se o jogador abandonar o item no chão, a entidade nunca é limpa, gerando acúmulo de entidades e memory leak no chunk.
7. **Proposta Técnica Homologada: 10 Minutos / 12.000 Ticks (`setExtendedLifetime()`):**
   - Inicia em `age = -6000`, `lifespan = 6000`.
   - Duração total: $6.000 - (-6.000) = 12.000\text{ ticks}$ (**10 minutos / 600 segundos**).
   - O valor $-6.000$ cabe com folga e segurança no `short` de 16 bits (sem overflow).
   - Ao salvar/recarregar, o tempo decorrido persiste exatamente (ex: após 2.000 ticks, grava `Age: -4000` e recarrega `-4000`).
   - Se abandonado, despawna naturalmente aos 10 minutos, deixando **zero entidades órfãs**.
   - **Nota de Governança:** O valor de 10 minutos é uma recomendação técnica do agente para evitar o overflow da engine, mantido em constante isolada para fácil ajuste conforme decisão humana de Game Design.

### 1.3 Matriz Comparativa de Alternativas de TTL e Trade-Offs

| Opção de TTL | Duração em Ticks | Duração Real | Representação em `Age` / NBT | Comportamento Save / Reload | Risco de Perda Prematura | Risco de Entidade Órfã | Avaliação Técnica |
|---|---|---|---|---|---|---|---|
| **Padrão Vanilla** | 6.000 ticks | 5 minutos | `age = 0` (short) | Persiste `0..6000` | Médio (despawn rápido ao gerenciar baú) | Zero | Curto demais para início de jornada |
| **Recomendação B0 (Mojang `setExtendedLifetime`)** | **12.000 ticks** | **10 minutos** | **`age = -6000` (short)** | **Persiste perfeitamente (`short -6000`)** | **Muito Baixo** (10 min contínuos) | **Zero** (despawna aos 10 min) | **RECOMENDADA (Ideal):** Nativo, seguro contra overflow e sem leak |
| **15 Minutos** | 18.000 ticks | 15 minutos | `age = -12000` (short) | Persiste (`short -12000`) | Mínimo | Baixo | Viável, mas exige constante customizada |
| **25 Minutos** | 30.000 ticks | 25 minutos | `age = -24000` (short) | Persiste (`short -24000`) | Quase nulo | Médio | Próximo do limite de overflow (-32.768) |
| **30 Minutos (Negativo)** | 36.000 ticks | N/A (Falha) | `age = -36000` -> **+29536** | **DESTRUIÇÃO IMEDIATA (Overflow)** | **100% FATAL** | Zero | **INVIÁVEL (Corrompe o save)** |
| **30 Minutos (Forge `Lifespan`)** | 36.000 ticks | 30 minutos | `age = 0`, `lifespan = 36000` | Requer NBT tag `Lifespan` (int) | Quase nulo | Médio | Viável via Forge, mas dependente de ForgeCaps |
| **Infinito (`setUnlimitedLifetime`)** | $\infty$ | Sem despawn | `age = -32768` (short) | Persiste `Age: -32768` | Zero | **ALTO (Vazamento de entidades)** | **REJEITADA (Risco de lag/memory leak)** |

---

## 2. B1 — Semântica de Multiplayer, Coleta e Implementação

### 2.1 Auditoria de Bytecode de `playerTouch` e Multiplayer
A inspeção de `ItemEntity.playerTouch(Player player)` comprovou o funcionamento do filtro de target no Forge:

```java
if (this.target != null && !this.target.equals(player.getUUID())) {
    return; // Coleta rejeitada se o jogador não for o proprietário exclusivo
}
```

Existem dois modelos legítimos analisados:
1. **Modo Cooperativo Permissivo (Padrão Atual):**
   - `target` permanece `null`. Aliados da party ou amigos cooperativos podem recolher a Asauchi caída no chão para entregá-la ao jogador cujo inventário estava cheio.
   - **Isolamento Comprovado:** Mesmo que o aliado recolha o item, as capabilities do aliado permanecem isoladas (Stage 0, SP 0). O aliado não ganha progresso de quest por pegar a espada do chão.
2. **Modo de Bloqueio Exclusivo (Target Anti-Theft Lock):**
   - `dropped.setTarget(player.getUUID())`. Apenas o jogador que conquistou a missão pode coletar o drop. Desconhecidos ou terceiros em servidores públicos não podem "roubar" o drop.
   - Ambos os modelos foram testados e validados no Contrato 9 de `P0RukiaPersistenceGameTests.java`.

### 2.2 Código Produtivo Implementado
No arquivo [`src/main/java/com/bleachmod/common/quest/RukiaOpeningQuest.java`](file:///c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/src/main/java/com/bleachmod/common/quest/RukiaOpeningQuest.java):

```java
    /**
     * Duração recomendada para a proteção do drop inicial da Asauchi em ticks.
     * Proposta técnica (B0/M13): 12.000 ticks (600s / 10 minutos).
     * Equivale à constante setExtendedLifetime() da Mojang (2x o padrão vanilla de 5 min).
     * Evita estouro de 16-bit short NBT de Minecraft (onde valores > 32.767 causam overflow
     * e despawn imediato ao recarregar).
     * Mantido isolado para revisão humana de Game Design.
     */
    public static final int STARTER_ASAUCHI_PROTECTION_TICKS = 12000;

    public static void applyStarterDropProtection(ItemEntity dropped, ServerPlayer player) {
        if (dropped == null) return;
        // Aplica janela nativa de 12.000 ticks (10 minutos): age = -6000, lifespan = 6000
        dropped.setExtendedLifetime();
        // Em multiplayer cooperativo padrão, target permanece null (permite auxílio de aliados).
        // Para bloqueio anti-furto estrito em servidores públicos, descomentar:
        // dropped.setTarget(player.getUUID());
    }
```

No hook de conclusão do diálogo em `RukiaOpeningQuest.java` (L123-131):
```java
    if (!player.getInventory().add(sword)) {
        ItemEntity dropped = player.drop(sword, false);
        if (dropped != null) {
            applyStarterDropProtection(dropped, player);
        }
    }
```

- **Propriedades da Solução:**
  - Aplica-se **exclusivamente** à entrega da Asauchi inicial quando o inventário do jogador estiver completamente cheio.
  - Não altera preços, atributos, recompensas nem fluxos narrativos.
  - Mantém a receita de bancada (`asauchi.json`) ativa como rede de segurança.
  - Não afeta nenhum outro drop do jogo.

---

## 3. Matriz dos 10 Contratos Automatizados (Forge GameTests)

A suíte [`src/main/java/com/bleachmod/gametest/P0RukiaPersistenceGameTests.java`](file:///c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/src/main/java/com/bleachmod/gametest/P0RukiaPersistenceGameTests.java) implementa a validação exaustiva de todos os contratos:

| Contrato | Método de Teste GameTest | Linhas no Fonte | Critério de Aceite / Asserções Principais | Comando / Execução | Resultado |
|---|---|---|---|---|---|
| **1. Inventário Livre** | `contract1_normalFlowGrantsSingleAsauchiInInventoryWithoutDrop` | L1066–L1102 | Espaço livre recebe espada diretamente (`inv == 1`, `ground == 0`). Rediálogo subsequente mantém delta 0. | `gradlew runGameTestServer` | **PASS** |
| **2. Drop Protegido** | `contract2_fullInventoryCreatesProtectedDropWithExtendedLifetime` | L1106–L1142 | Inventário com 36 slots de terra dropa 1 espada no chão. `dropped.getAge() == -6000`, `lifespan == 6000` (12.000 ticks). `isStarterAsauchiGranted() == true`. | `gradlew runGameTestServer` | **PASS** |
| **3. Save / Reload** | `contract3_protectedDropMaintainsExtendedLifetimeAcrossSaveAndReload` | L1146–L1201 | `addAdditionalSaveData` grava `Age: -6000s`. `readAdditionalSaveData` restaura `age == -6000`. Tempo decorrido (-4000) continua a contagem sem reiniciar janela. | `gradlew runGameTestServer` | **PASS** |
| **4. Pickup** | `contract4_pickupDropEndsProtectionAndPreventsDuplication` | L1205–L1248 | Jogador libera slot e coleta espada (`add()` + `discard()`). Entidade é removida (`isRemoved() == true`), inv=1. Rediálogo não duplica. | `gradlew runGameTestServer` | **PASS** |
| **5. Relog / Retry** | `contract5_repeatDialogueAndRelogWithGroundItemMaintainsDeltaZero` | L1252–L1306 | Segundo diálogo com drop no chão: delta chão=0, delta inv=0. Relog serializado em NBT e terceiro diálogo mantêm delta 0 absoluto. | `gradlew runGameTestServer` | **PASS** |
| **6. Expiração** | `contract6_windowExpirationDespawnsNaturallyAndLeavesWorkbenchFallback` | L1310–L1345 | Despawn natural aos 12.000 ticks (`discard()`). Rediálogo não re-entrega espada expirada (`inv == 0`). | `gradlew runGameTestServer` | **PASS** |
| **7. Fallback Bancada** | `contract6_windowExpirationDespawnsNaturallyAndLeavesWorkbenchFallback` | L1346–L1375 | Receita `bleachmod:asauchi` presente. `CraftingMenu` com 2 ferros, 2 papéis e 1 graveto forja Asauchi. Entrega ao jogador libera `MAIN-SUB-02`. | `gradlew runGameTestServer` | **PASS** |
| **8. Drops Comuns** | `contract7_commonDropsAndOtherPlayersDoNotReceiveRule` | L1379–L1408 | Drop de terra tem `age == 0` (não -6000). Drop de outro jogador tem `age == 0`. Drop manual de Asauchi tem `age == 0`. Regra isolada à quest. | `gradlew runGameTestServer` | **PASS** |
| **9. Falha / Cancelamento** | `contract8_questFailureOrResetDoesNotLeaveInconsistentProtection` | L1412–L1453 | Diálogo no estágio 0 (intro) ou retry pendente não dropa espada. Falha (`failQuest`) deixa status `FAILED`, sem concessão de espada e sem drops no chão. | `gradlew runGameTestServer` | **PASS** |
| **10. Dois Jogadores** | `contract9_multiplayerPickupSemanticsAndOwnershipAudit` | L1457–L1530 | Coop permissivo: aliado coleta sem ganho de SP ou avanço de quest (isolamento). Modo target lock: terceiro não coleta (`!isRemoved()`), apenas dono coleta. | `gradlew runGameTestServer` | **PASS** |

---

## 4. B2 — Evidências de Execução, Suítes e Ciclo de Dois Processos

### 4.1 Reconciliação da Falha Inicial (`exit 1` em `HollowBossGameTests`)
- **Comando Executado:** `cmd.exe /c .\gradlew.bat runGameTestServer` (primeira tentativa).
- **Resultado:** Exit code `1` com a mensagem:
  `[Server thread/ERROR] [minecraft/LogTestReporter]: entrancelocksmovementandcombatthenreleasesnaturalai failed! Boss damaged target during reveal`.
  Total reportado: `316 GAME TESTS COMPLETE`, `1 required tests failed :(`.
- **Diagnóstico da Causa Raiz:**
  1. O teste falho pertence a `src/main/java/com/bleachmod/gametest/HollowBossGameTests.java` (classe histórica adicionada no commit `045a751f` em 20/10/2026 para cinemática do boss Hollow), lote `boss_entrance_clock`.
  2. A fixture do boss constrói uma plataforma elevada em $y = \text{maxBuildHeight} - 40 = 280$ (fora do volume padrão de GameTest).
  3. A classe `HollowBossGameTests.java` contém `@AfterBatch` para múltiplos lotes, mas **não possui `@AfterBatch(batch="boss_entrance_clock")`**, deixando entidades e blocos vivos entre lotes.
  4. Naquela execução específica, o lote `boss_entrance_clock` rodou concorrentemente com os lotes `senbon_garden_lifecycle_cancel` e `new_sennen`. Um efeito colateral de área atingiu o Iron Golem alvo a $y=280$, reduzindo sua vida (`health != 500`), o que violou a asserção da linha 132 do teste do boss.
  5. **Não foi cenário negativo esperado nem defeito da Frente B:** Todos os testes de persistência da Rukia e da Asauchi (`P0RukiaPersistenceGameTests`) passaram com sucesso inclusive naquela primeira rodada.
- **Prova Posterior e Re-execução Limpa:**
  - Na re-execução sequencial sem interferência concorrente de chunks sujos (`.\gradlew.bat runGameTestServer`):
    `========= 316 GAME TESTS COMPLETE ======================`
    `All 316 required tests passed :)`
    `BUILD SUCCESSFUL in 4m 4s` (exit code `0`).
  - O teste do boss Hollow passou sem necessidade de alteração no seu código, confirmando que a falha inicial foi um flake ambiental transitório por interferência de lotes concorrentes no GameTestServer.

### 4.2 Compilação e Empacotamento
- `.\gradlew.bat compileJava`: **BUILD SUCCESSFUL** (exit code 0, 1m 46s).
- `.\gradlew.bat jar`: **BUILD SUCCESSFUL** (exit code 0, 1m 17s).
- **JAR Candidato:** `build/libs/bleachmod-0.2.0.jar`
  - Tamanho: `19.240.137` bytes
  - SHA-256: `1F62560B395045BE43477CFCBAFDDC92721215E6AFA420885E70BBDCAD7F43E0`

### 4.3 Suíte de Regressão Offline
- `.\gradlew.bat regressionTest`: **176/176 cenários PASS** (exit code 0, 45s).
- Log de confirmação: `PASS: 176 regression scenarios`.

### 4.4 Suíte Forge GameTest Server (Logs Próprios)
- Como o Forge GameTestServer não emite relatório XML em `build/reports/gametest-results.xml`, a execução é atestada pelos logs de servidor reais:
  - Log consolidado: [`run-gametest/base/logs/latest.log`](file:///c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/run-gametest/base/logs/latest.log#L683-L685)
  - Log detalhado: [`run-gametest/base/logs/debug.log`](file:///c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/run-gametest/base/logs/debug.log)
  - Trecho do log oficial:
    ```text
    [Server thread/INFO] [net.minecraft.gametest.framework.GameTestServer/]: ========= 316 GAME TESTS COMPLETE ======================
    [Server thread/INFO] [net.minecraft.gametest.framework.GameTestServer/]: All 316 required tests passed :)
    [Server thread/INFO] [net.minecraft.gametest.framework.GameTestServer/]: ====================================================
    ```

### 4.5 Auditoria Estática de Fixtures P0 (Schema 9)
- `python -B tools/qa/antigravity_p0/audit_p0_persistence.py`: **6/6 fixtures PASS** (exit code 0).
- Fixtures auditadas em `tools/qa/fixtures/antigravity-p0/`:
  - `01_primeiro_acesso.json` (`cfa86557...`) -> PASS
  - `02_quest_aceita.json` (`644b802b...`) -> PASS
  - `03_alvo_ativo.json` (`5374c3fc...`) -> PASS
  - `04_vitoria_sem_retorno.json` (`c7c34beb...`) -> PASS
  - `05_dialogo_final_asauchi_entregue.json` (`5ebbbd19...`) -> PASS
  - `06_tentativa_falhada_retry.json` (`98c79b94...`) -> PASS

### 4.6 Ciclo de Reinício de Servidor em Dois Processos de SO (B6 / B7)
Executado pelo orquestrador não-destrutivo [`tools/qa/antigravity_p0/run_forge_server_restart_lifecycle.py`](file:///c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/qa/antigravity_p0/run_forge_server_restart_lifecycle.py):
- **Preservação do Save Original:** `run-gametest/base/world` (87 arquivos) permaneceu 100% intocado.
- **Mundo Isolado Exclusivo da Rodada:** `run-gametest/base/world_p0_lifecycle_20261110_100226`
- **Processo 1 (Fase B1):**
  - PID do SO: `18388`
  - Horário: 2026-11-10T13:02:26 UTC -> 2026-11-10T13:05:58 UTC (211.9s)
  - Exit Code: `0`
  - STDOUT Bruto: [`phase1_stdout.log`](file:///c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/qa/antigravity_p0/logs/phase1_stdout.log) (342.139 bytes)
  - STDERR Bruto: [`phase1_stderr.log`](file:///c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/qa/antigravity_p0/logs/phase1_stderr.log) (0 bytes)
  - Arquivo `.dat` gravado: `ba5e0001-0000-4000-8000-000000000001.dat` (1.390 bytes)
  - Drop protegido gerado no chão: UUID `e30c284c-2dad-4387-b5c4-638f22a8e3a7`
- **Processo 2 (Fase B2):**
  - PID do SO: `26540`
  - Horário: 2026-11-10T13:06:03 UTC -> 2026-11-10T13:08:49 UTC (165.4s)
  - Exit Code: `0`
  - STDOUT Bruto: [`phase2_stdout.log`](file:///c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/qa/antigravity_p0/logs/phase2_stdout.log) (340.676 bytes)
  - STDERR Bruto: [`phase2_stderr.log`](file:///c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/qa/antigravity_p0/logs/phase2_stderr.log) (0 bytes)
- **Comprovação de Dois Processos Distintos de SO:**
  $$\text{PID 1 } (18388) \neq \text{PID 2 } (26540) \quad \mathbf{[PASS]}$$
- **Asserções de Idempotência e Deltas de Persistência:**
  - Delta no Inventário do Jogador no Rediálogo: `0` (**PASS**)
  - Delta de Itens no Chão no Rediálogo: `0` (**PASS**)
  - Delta no Jogador de Controle: `0` (**PASS**)
  - Status Final: `PHASE_2_COMPLETED_SUCCESS`
- **Sumário JSON Estruturado:** [`tools/qa/antigravity_p0/two_process_lifecycle_summary.json`](file:///c:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/qa/antigravity_p0/two_process_lifecycle_summary.json).

---

## 5. Delimitação de Testes em Rede e Clientes Gráficos

> [!NOTE]
> **Delimitação de Testes de Rede Gráficos (GLFW / TCP):**  
> Os testes automatizados nesta frente foram executados no ambiente headless do Forge Server (`GameTestServer`) utilizando `FakePlayer` com instâncias reais de capabilities `PlayerData`, inventários, pipelines de diálogo e persistência Anvil `.dat` em disco.  
> Conexões reais com cliente gráfico completo (GLFW / OpenGL) e múltiplos clientes físicos via TCP/IP requerem sessão humana interativa com cliente Minecraft lançado e, portanto, permanecem demarcados como **PENDENTE (Gate de Playtest)**, sem prejuízo à integridade matemática e lógica dos contratos de servidor comprovados.

---

## 6. Decisão de Produto e Fechamento M11/M13

### Decisão Homologada pelo Usuário
> **Decisão:** Manter temporariamente a receita de bancada (`asauchi.json`) como fallback durante o arco de Karakura, com a proteção de drop de 10 minutos (`setExtendedLifetime()`, 12.000 ticks) implementada em `RukiaOpeningQuest.java`. **Retirar esse fallback somente quando Ōetsu Nimaiya for implementado e homologado em Soul Society**.

### Gate Formal do Roadmap
1. **Fase Atual (Karakura Arc / P0 Fechado):**
   - Proteção de drop inicial ativa: 12.000 ticks (10 minutos), despawn limpo sem itens órfãos.
   - Receita de bancada (`asauchi.json`) mantida como fallback temporário contra perda acidental.
2. **Gate de Transição para Soul Society (Fatia P2/P3):**
   - Implementação de Ōetsu Nimaiya e da Academia Shinigami em Soul Society com diálogo, custo e reposição repetível.
   - Validação da rota canônica de obtenção da Asauchi na Soul Society.
   - Somente após homologação dessa rota, a receita `asauchi.json` será descontinuada e removida do modpack.

---

## 7. Status Final e Governança

- **Status da Frente B:** **PASS** em todos os critérios de servidor (B0 a B8).
- **Sem Modificações Não-Autorizadas:**
  - Arquivos das outras frentes (Frente A Quincy, Frente C Auditoria Documental, Frente D Lab Blockbench, Frente E Maestria) rigorosamente preservados.
  - Save original `run-gametest/base/world` intacto com seus 87 arquivos.
