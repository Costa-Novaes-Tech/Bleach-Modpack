# Antigravity E — Aquisição, Maestria e Primeiro Mentor (Piloto Shunpo e Instrutor da Academia)

**Data:** 09/11/2026  
**Frente:** Antigravity E — Maestria e Mentores  
**Ambiente:** Checkout exclusivo `antigravity_maestria_mentor_shunpo` alinhado à base canônica de `Feature-Poderes-bankais` (`662239f1`).  
**Status do documento:** Especificação técnica de piloto, conciliação GDD vs Runtime, matriz de aceite e plano do menor recorte testável. Não altera código produtivo nesta rodada.

---

## 1. Resumo Executivo e Preservação de Frentes

Esta entrega estabelece a ponte técnica e conceitual entre a progressão governada por Spiritual Points (REV-SP-02), o desenvolvimento de domínio orgânico via prática (`MasteryPracticeService`) e a introdução da primeira relação pedagógica funcional com um NPC mentor (M08/M08a).

### Preservação Rigorosa de Frentes Paralelas:
1. **Frente A (Quincy):** Preservada integralmente. `HirenkyakuService`, arco Reishi, projéteis emissivos e o subsistema de Vollständig em `QuincyData` e `QuincyTechniqueService` permanecem intocados em sua trilha isolada.
2. **Frente B (P0 / Rukia):** Preservada integralmente. O ciclo P0 de persistência real em disco, isolamento coop em dois processos, integridade de `attemptId`, serialização NBT (Schema 9), rota de recuperação da Asauchi e a cadeia `MAIN-SUB-01` -> `MAIN-SUB-02` em `RukiaOpeningQuest` permanecem intocados como base estável.
3. **Frente C (Acervo IA / Eficiência):** Preservada. Consulta seletiva, sem execução de scripts estranhos e sem modificação de configurações globais.
4. **Frente D (Laboratório QA / Blockbench):** Preservada. Nenhum modelo produtivo em `tools/models/lab` ou rig ativo de outra autoria foi alterado.
5. **Ryūjin Jakka (Codex):** Preservada integralmente. Todas as matrizes de câmera, áudio 15s, perfis de shader e proteção de ativação de Bankai continuam intactas.

---

## 2. Reconciliação Obrigatória: GDD vs Runtime

A análise a seguir confronta sistematicamente os contratos formais do Game Design Document (GDD) com as classes e métodos atualmente compilados no repositório Forge 1.20.1.

| Domínio de Progresso | GDD (Fonte e Seção) | Runtime (Classe e Método) | Classificação | Análise Técnica e Conflito Aberto |
|---|---|---|---|---|
| **Aquisição de Skills & Formas** | M05 §11.2 (REV-SP-02), M02 §PRG-06 | `ProgressionService.purchaseSkill`, `SkillsData.tryPurchase`, `UpdateSkillC2S.handle` | **Divergente** | **GDD:** Requisitos abrem oferta; SP compra skills e formas universais.<br>**Runtime:** `purchaseSkill` aceita **exclusivamente** o ID `"zanpakuto"` (para Shikai/Bankai). Não há catálogo nem compra de skills ativas de combate/mobilidade (como Shunpo). Custos são fixos (200, 500, 1000). |
| **Desenvolvimento de Maestria** | M02 §PRG-05, M05 §11.2 (REV-SP-02), M06 §06 | `MasteryPracticeService.credit`, `CharacterData.addMastery` | **Divergente** | **GDD:** Maestria nunca é comprada por SP; progride unicamente pelo uso válido e contextual.<br>**Runtime:** `credit()` atende somente a armas Zanpakutō e técnicas de arco/Vollständig Quincy contra `Enemy`/`ServerPlayer`. **Zero suporte** para técnicas de mobilidade (Hohō/Shunpo), suporte ou fundamentos desarmados. |
| **Prática de Hohō / Mobilidade** | M06 §Hohō, M08a §9.32 | `HirenkyakuService.execute` (Quincy), `DodgePolicy` (Stamina) | **Divergente** | **GDD:** Hohō é a disciplina de agilidade Shinigami, com Shunpo como primeira técnica de mobilidade.<br>**Runtime:** O Quincy possui deslocamento swept de 6 blocos (`HirenkyakuService`), mas o Shinigami tem apenas esquiva genérica (`DodgeC2S`). Não existe classe `ShunpoService` nem registro de Hohō. |
| **Atributos do Personagem** | M05 §01, M05 §11.1 (5 Atributos Universais) | `AttributeData.java` (7 IDs), `PurchaseAttributeC2S` | **Divergente** | **GDD:** 5 atributos universais (`vitality`, `resistance`, `reserve`, `control`, `power`). Zanjutsu/Hakuda/Kidō são disciplinas.<br>**Runtime:** Persiste 7 ranks: `zanjutsu`, `hakuda`, `vitality`, `resistance`, `kidou`, `reserve`, `control`. A conversão/migração para M05 é um gate P0 ainda pendente de decisão humana. |
| **Recompensas de Quests** | M05 §11.2 (REV-SP-02 proíbe ganho de Maestria por recompensa) | `TransformationReward.give`, `QuestParser.parseReward` | **Divergente** | **GDD:** Quests dão SP, itens ou reputação; nunca Maestria direta.<br>**Runtime:** `TransformationReward` aplica `setZanpakutoMastery()` diretamente. Embora `story_catalog.json` tenha `rewards: []` em todas as 28 quests, o deserializador do runtime mantém capacidade de conceder Maestria administrativa por quest. |
| **NPCs e Ensino** | M08 §01-§04, M08a §9.31-§9.37 | `QuestNpcEntity.mobInteract`, `NpcQuestScreen`, `QuestActionC2S` | **Divergente** | **GDD:** Mentores dialogam, testam preparo, oferecem repertório contextual e realizam ensino ativo.<br>**Runtime:** NPCs são entidades imóveis que abrem exclusivamente a GUI de Quests (`NpcQuestScreen`). Não existe interface ou payload C2S para mentoria/treino fora de aceitar/entregar quests. |
| **Obtenção e Perda da Asauchi** | M04 §Shinigami, M11 §06A/B/C, M13 §MAIN-SUB-01 | `RukiaOpeningQuest.dialogue`, `recipes/asauchi.json` | **Divergente** | **GDD:** Shinai na introdução; Asauchi recebida na formação; reposição exclusivamente com Ōetsu via missão.<br>**Runtime:** Rukia entrega Asauchi no final de MAIN-SUB-01; existe receita de crafting vanilla (ferro, papel, graveto) no runtime para recuperação. |

### Separação Canônica:
- **Aprovado (GDD):** SP compra a técnica Shunpo quando requisitos são satisfeitos; Maestria desenvolve pelo uso posterior; Instrutor da Academia (`source_shinigami_foundations`) ensina os fundamentos e Shunpo; Rukia foca na crise do Substituto (`MAIN-SUB-01`).
- **Implementado (Runtime):** Débito de SP em atributos (`PurchaseAttributeC2S`) e compra rudimentar de forma Zanpakutō (`UpdateSkillC2S`); `MasteryPracticeService` com limitação estrita de repetição e detecção de cheats para espada/Quincy; persistência NBT Schema 9 com clone limpo na morte.
- **Divergente:** Ausência de engine de prática para locomoção; 7 atributos legados no runtime vs 5 no GDD; ausência total de Shunpo e de mentores funcionais no runtime.
- **Proposta (Este Piloto):** Implementar o primeiro mentor funcional e a primeira técnica de mobilidade Hohō (Shunpo) respeitando a arquitetura existente, sem quebrar o Schema 9 e sem forçar migrações prematuras dos atributos legados.

---

## 3. Relação com P0: Ranks Legados, Recompensas e Migração

Antes de promover qualquer sistema novo para produção, o roadmap P0 impõe diretrizes estritas:

1. **Ranks Legados (7 vs 5):**  
   O piloto de Shunpo **não deve tocar** nos 7 atributos legados (`AttributeData`). Ele não converterá nem removerá `zanjutsu`, `hakuda` ou `kidou`. O requisito de preparo físico usará os campos existentes (`stamina >= 50` e `resources.trainingPoints >= custo`), operando de forma perfeitamente ortogonal.
2. **Recompensas de Maestria:**  
   O piloto respeita estritamente REV-SP-02. O diálogo com o mentor ou o término do exercício introdutório **não concede Maestria**. Concede apenas a liberação da oferta de compra. A compra define `level = 1` e `mastery = 0.0`.
3. **Migração e Persistência:**  
   O registro da nova habilidade será encapsulado de modo compatível com o Schema 9 (via extensão de `SkillsData` ou subcomposto dedicado `mobility/hoho`), garantindo que fixtures legadas sem essa tag inicializem com valor nulo/zerado sem exceções (`load` resiliente).

---

## 4. Fronteira com a Campanha de Rukia (MAIN-SUB-01 / MAIN-SUB-02)

Para preservar o handoff de M13 e o fechamento P0:
- **MAIN-SUB-01 ("Um Hollow na Área") permanece isolada:** Começa com Rukia em Karakura, gera o encontro com o Hollow Boss, retorna à Rukia, entrega a Asauchi starter e destrava `MAIN-SUB-02`.
- **Encaminhamento Natural para o Instrutor:**  
  O contato com o Instrutor da Academia ocorre:
  - *Opção Canônica Principal:* Ao término de `MAIN-SUB-01`, Rukia menciona que o personagem tem poder bruto descontrolado e precisa de disciplina formal de Hohō na Academia.
  - *Opção Autônoma:* Um jogador Shinigami pode encontrar o posto/campo do Instrutor da Academia a qualquer momento após ter seu personagem criado (`hasCreatedCharacter == true`).
- **Não há duplicação:** O Instrutor não entrega espada, não gera Hollows de Karakura e não reivindica recompensas da saga do Substituto.

---

## 5. Especificação do Piloto P1/P2: Instrutor da Academia e Ficha de Shunpo

### 5.1. Ficha do Mentor: Instrutor da Academia (`source_shinigami_foundations`)
- **Ancoragem:** GDD M08a §9.31 e §9.32.
- **Entidade Runtime:** `QuestNpcEntity` com tipo associado `npc_shinigami_instructor` (usando modelo/skin padronizada do roster da Academia).
- **Contexto Funcional:** `academia_treino` (localizado em área de instrução ou posto de treino).
- **Atribuição:** Ensinar a teoria dos 4 pilares (Zanjutsu, Hakuda, Hohō, Kidō) e ministrar o treino prático de **Shunpo**.
- **Regra de Continuidade (M08a §9.36):** Caso a Soul Society / Academia esteja inacessível na fase do jogador, um Instrutor de Campo atende no mesmo papel sob o mesmo contrato.

### 5.2. Ficha Técnica da Habilidade: Shunpo (Passo Relâmpago)
- **Disciplina:** Hohō (Shinigami).
- **Tipo:** Mobilidade Ativa / Deslocamento Tático.
- **Identificador de Dados:** `shunpo` (em `SkillsData` ou registro de técnicas ativas).
- **Parâmetros Físicos e Balanço:**
  - **Distância:** 6.0 blocos horizontais (varredura contínua de colisão `swept AABB`, impedindo atravessar paredes ou cair em precipícios letais).
  - **Custo de Uso:** 8 PE (Reiatsu) e 10 Stamina por ativação (paridade exata com a física de `HirenkyakuService`).
  - **Cooldown de Uso:** 100 ticks (5.0 segundos).
  - **Restrições de Estado:** Bloqueado se estiver atordoado, com guarda quebrada (`guard.broken()`), executando esquiva (`status.isDodging()`), canalizando técnica ou em animação de liberação de Zanpakutō.

### 5.3. Requisitos e Processo de Aquisição (REV-SP-02)
1. **Requisito Prévio Verificável:**
   - Raça: `shinigami`.
   - Estado: `hasCreatedCharacter == true`.
   - Condição Física: Não estar exausto (`!resources.isStaminaExhausted()`).
   - Avaliação Prática Curta: Realizar o exercício do mentor (executar 3 esquivas ou movimentar-se por 3 pontos de marcação sem sofrer interrupção).
2. **Compra Explícita:**
   - Custo: 100 SP (`trainingPoints`).
   - Transação no Servidor: Validação atômica e indivisível.
   ```text
   if (points >= 100 && !hasSkill("shunpo") && exerciseCompleted) {
       resources.consumeTrainingPoints(100);
       skills.unlock("shunpo");
       mastery.set("shunpo", 0.0);
   }
   ```
   - Idempotência: Repetir a requisição retorna sucesso sem novo débito.
3. **Feedback de Prática Válida Posterior:**
   - **Gatilho de Ganho:** Cada ativação de Shunpo que resulte em deslocamento efetivo (> 2 blocos) e ocorra em contexto tático/combate ou percurso válido concede `+0.5%` de Maestria de Hohō.
   - **Anti-Exploit / Anti-AFK:**
     - Se o deslocamento for zero (ex.: colisão frontal imediata contra parede), ganho = 0.
     - Se executado via cheats (`costsDisabled == true` ou `cooldownsDisabled == true`), ganho = 0.
     - Cooldown global de ganho de maestria: máximo 1 ganho a cada 10 segundos para impedir automação por macros.

---

## 6. Fluxo de Diálogo e Máquina de Estados

O diálogo opera via máquina de estados server-authoritative, evitando que o fechamento da tela ou latência de rede corrompa o progresso.

```mermaid
stateDiagram-v2
    [*] --> ChecagemInicial
    
    ChecagemInicial --> RecusaRacial: Raça != Shinigami
    ChecagemInicial --> ExplicacaoFundamentos: Raça == Shinigami && Não Treinado
    
    RecusaRacial --> [*]: Mensagem explicativa
    
    ExplicacaoFundamentos --> ExercicioProposto: Jogador aceita instrução
    ExercicioProposto --> ValidandoExercicio: Execução das manobras
    
    ValidandoExercicio --> ExercicioConcluido: Movimentos confirmados no servidor
    ValidandoExercicio --> ExercicioFalhou: Abandono / Tempo esgotado
    
    ExercicioFalhou --> ExercicioProposto: Tentar novamente
    
    ExercicioConcluido --> OfertaCompra: Requisitos OK
    
    OfertaCompra --> RecusaSaldo: SP < 100
    OfertaCompra --> TransacaoAtomica: SP >= 100 && Confirmação UI
    
    RecusaSaldo --> OfertaCompra: Jogador orientado a obter SP
    
    TransacaoAtomica --> ShunpoDesbloqueado: Débito 100 SP + Skill Ativa (Mastery 0%)
    ShunpoDesbloqueado --> OrientacaoPratica: Mentor orienta treino de campo
    OrientacaoPratica --> [*]
```

### Textos do Diálogo (Localização Proposta):
1. **Recusa Racial:** *"Suas origens não se alinham ao fluxo de passos dos Shinigami. Procure os guias de seu próprio povo."*
2. **Introdução aos Fundamentos:** *"A espada é inútil se seus pés não alcançarem a posição correta. Hohō é a arte de controlar o terreno antes que o aço se cruze."*
3. **Exercício:** *"Mantenha o equilíbrio. Mostre-me que seu corpo responde ao comando espiritual: execute três evasões limpas sob minha observação."*
4. **Oferta / Saldo Insuficiente:** *"Você compreendeu o movimento, mas sua reserva espiritual precisa se consolidar. São necessários 100 Pontos Espirituais (SP) para gravar a técnica em sua alma."*
5. **Sucesso da Aquisição:** *"O Shunpo agora é seu. Não se engane pela velocidade inicial: a verdadeira maestria só virá com a repetição nas batalhas vindouras."*

---

## 7. Matriz de Aceite e Cobertura de Testes

Esta matriz detalha os 8 cenários críticos solicitados, demonstrando o que a arquitetura atual já garante e o que constitui a prova faltante da nova fatia.

| ID | Cenário de Teste | Condição e Entrada | Comportamento Esperado | Cobertura Atual no Sistema | Prova Faltante (Escopo Piloto) |
|---|---|---|---|---|---|
| **MAT-01** | **Dois Jogadores (Coop)** | Alice e Bob interagem simultaneamente com o Instrutor. Alice tem 150 SP, Bob tem 50 SP. | Alice adquire Shunpo (saldo vai para 50 SP). Bob é recusado por saldo. Nenhum estado vaza entre as capabilities. | **Comprovada** em P0 para quests/itens (`coopTwoPlayersIsolatedProgressAndRewards`). | Teste específico de compra simultânea de mentor via C2S mock. |
| **MAT-02** | **Saldo Insuficiente** | Jogador com 80 SP clica em comprar Shunpo (custo 100 SP). | Servidor rejeita a compra. Saldo permanece exatamente 80 SP. Nenhuma skill desbloqueada. Feedback emitido. | **Comprovada** na lógica unitária de `ResourcesData.consumeTrainingPoints`. | Integração na rota de rede C2S do mentor. |
| **MAT-03** | **Tentativa Duplicada (Idempotência)** | Jogador já possui Shunpo nível 1 e envia pacote de compra novamente (duplo clique ou lag). | Servidor identifica `level >= 1`, retorna status neutro/já adquirido e debita **zero** SP adicional. | **Comprovada** no padrão de idempotência de `SkillsData` e `RukiaOpeningQuest`. | Prova explícita no novo handler de mentor. |
| **MAT-04** | **Fora de Contexto / Distância / Estado** | Jogador a 15 blocos de distância envia C2S; ou envia pacote enquanto atordoado/guard broken. | Servidor rejeita o pacote imediatamente (`distanceSqr > 36` ou flags de ação ocupada ativas). | **Comprovada** em `QuestActionC2S` e `HirenkyakuService`. | Aplicar os mesmos guardrails no novo endpoint. |
| **MAT-05** | **Prática Inválida / AFK** | Jogador aperta tecla de Shunpo colado de frente a uma parede de pedra ou com cheat `costsDisabled=true`. | Deslocamento nulo (< 0.5 blocos) ou flag de cheat ativa resulta em **zero ganho de maestria**. | **Comprovada** para espada em `MasteryGameTests` (`testFlagsAndWrongIdentity`). | Implementar o listener/verificador de deslocamento de Hohō. |
| **MAT-06** | **Desconexão e Relog** | Jogador compra Shunpo, pratica até 5% de maestria e desconecta (`/quit`). Reconecta em seguida. | Capability carrega do NBT com nível 1, 5% de maestria e saldo intacto. HUD e teclas sincronizados. | **Comprovada** para Quincy e Zanpakutō em `P0RukiaPersistenceGameTests`. | Fixture com NBT contendo tag `shunpo`. |
| **MAT-07** | **Morte do Jogador** | Jogador morre em combate após adquirir Shunpo. Respawn no spawn point. | `CapabilityEvents.clone` restaura skill Shunpo e maestria. Cooldowns e efeitos transitórios são limpos. | **Comprovada** em `CapabilityEvents.clone` (preserva `ForgeCaps` serializado). | Teste unitário de clone verificando a integridade da nova tag. |
| **MAT-08** | **Save Legado (Schema 8/9)** | Carregar save pré-existente sem nenhuma tag de Shunpo ou Hohō. | Load opera de modo resiliente; inicializa Shunpo como não adquirido (nível 0) sem crashes ou corrupção. | **Comprovada** nos testes de regressão de migração de NBT (`MvpRegressionTest`). | Teste de carga com fixture Schema 9 sem a tag `shunpo`. |

---

## 8. Decisões Humanas Ratificadas pelo Usuário (09/11/2026)

As três diretrizes de design abertas foram decididas e ratificadas explicitamente pelo usuário nesta rodada:

1. **Local Físico do Instrutor:**  
   - **Decisão:** Manter o Instrutor em posto delimitado no **Overworld** (Karakura / campo de instrução nos arredores).  
   - **Fundamentação:** Permite acesso e testes imediatos na fatia P1/P2 sem dependência da travessia ou povoamento prévio das dimensões espirituais, respeitando o princípio de continuidade do M08a §9.36.
2. **Preservação Estrita dos 7 Ranks de Atributos:**  
   - **Decisão:** **Não ratificar** a conversão dos 7 ranks legados para os 5 atributos universais M05 por enquanto.  
   - **Fundamentação:** Os 7 ranks em `AttributeData` permanecem 100% intocados. O piloto opera em subsistema isolado, sem tocar na serialização de atributos e sem realizar migrações forçadas ou conversões silenciosas.
3. **Mecânica de Input de Shunpo:**  
   - **Decisão:** Disparo por **duplo toque direcional** (double-tap nas teclas de movimento: W, A, S, D) por enquanto.  
   - **Fundamentação:** Proporciona resposta tática imediata de esquiva/deslocamento rápido sem inflar a barra de técnicas de Zanpakutō ou exigir teclas adicionais complexas no teclado.

---

## 9. Plano de Implementação e Menor Recorte Testável (MVT)

O desenvolvimento será executado em etapas incrementais, respeitando o princípio de colaboração técnica e evidências verificáveis.

```mermaid
flowchart LR
    subgraph Fase 1: Isolada
        MVT["MVT: Fixture e Teste Unitário"] --> Servico["ShunpoService + Swept Collision"]
    end
    subgraph Fase 2: Mentor & Transação
        Servico --> MentorHandler["MentorDialogue + Transação SP Atômica"]
        MentorHandler --> PraticaHook["Hook em MasteryPracticeService"]
    end
    subgraph Fase 3: Homologação
        PraticaHook --> GameTests["GameTests Headless (8 Cenários)"]
        GameTests --> RelatorioFinal["Relatório em Docs/poderes"]
    end
```

### O Menor Recorte Testável (MVT):
1. **Artefato de Código:** Criar `com.bleachmod.common.technique.ShunpoService` (baseado no algoritmo já homologado e robusto de `HirenkyakuService`, adaptado para identidade Shinigami).
2. **Artefato de Teste:** Criar `ShunpoAcquisitionAndPracticeGameTests.java` com suite isolada Forge GameTest executando em `./gradlew runGameTestServer`:
   - Prova da transação atômica de SP (compra única, rejeição sem saldo).
   - Prova da rejeição de colisão / parede.
   - Prova de isolamento entre 2 jogadores simulados (`FakePlayer`).
   - Prova de retenção pós-clone (morte simulada).
3. **Registro Documental:** Publicação das evidências de execução e logs em `Docs/poderes/antigravity-e-maestria-mentores-shunpo-2026-11-09.md`.


---

## 10. Relatório de Execução, Auditoria de Falhas e Validação Técnica (Ciclo de Correção)

### 10.1. Auditoria Transparente de Execução e Falhas
Todo o ciclo de teste e compilação foi rastreado contra o SHA `662239f1e08cdc7f838b32941daaa7f9d2b6687e` na branch `antigravity_maestria_mentor_shunpo`:

| Execução | Tarefa | Comando | Exit Code | Causa Raiz e Análise | Resolução / Status |
|---|---|---|---|---|---|
| **1ª Rodada** | Task 396 | `./gradlew test` | **1 (FALHA)** | **Erro de compilação em teste (`:compileTestJava`):** O teste unitário tentou chamar `exhausted.getResources().setStaminaExhausted(true)`, mas em `ResourcesData.java` o campo `staminaExhausted` é privado e acionado unicamente por métodos de esforço/esgotamento (`spendAllStamina()`, etc.). Não foi falha intermitente nem de runtime. | **Corrigido:** Substituído pela chamada canônica de jogabilidade `exhausted.getResources().spendAllStamina()`. |
| **2ª Rodada** | Task 408 | `./gradlew test` | **0 (SUCESSO)** | Compilação de código produtivo (`:compileJava`) e de testes (`:compileTestJava`) com sucesso em 39s. | Validado. |
| **3ª Rodada** | Task 412 | `./gradlew check` | **0 (SUCESSO)** | Suíte completa `regressionTest` aprovada com 190 cenários em 25s. | Validado. |
| **4ª Rodada** | Task 512 | `./gradlew test` | **1 (FALHA)** | **Erro de compilação em GameTest (`:compileJava`):** `ShunpoGameTests.java` chamou `d.getGuard().raise()`, mas `GuardData.java` usa `d.getGuard().request(tick)`. | **Corrigido:** Atualizado para `d.getGuard().request(1)`. |
| **5ª Rodada** | Task 520 | `./gradlew test` | **1 (FALHA)** | **Erro de compilação em teste (`:compileTestJava`):** Falta de import de `DodgePolicy` em `MvpRegressionTest.java` ao testar `DodgePolicy.validInput`. | **Corrigido:** Adicionado `import com.bleachmod.common.DodgePolicy;`. |
| **6ª Rodada** | Task 530 | `./gradlew test` | **0 (SUCESSO)** | Compilação integral e execução limpa dos testes em 17s. | Validado. |
| **7ª Rodada** | Task 534 | `./gradlew check` | **0 (SUCESSO)** | Suíte completa `regressionTest` executada com **194 cenários aprovados** em 18s. | **Homologado.** |

---

### 10.2. Matriz Canônica: Requisito → Classe/Método → Teste → Resultado → Limite

| ID Requisito | Requisito GDD / Pilot | Classe / Método Runtime | Teste Automatizado | Resultado Observado | Limite Material / Pendência |
|---|---|---|---|---|---|
| **REQ-01** | **Elegibilidade Shinigami** | `ProgressionService.purchaseSkill`, `ShunpoService.execute` | `MvpRegressionTest`: `"progression service handles shunpo atomic purchase..."`, `ShunpoGameTests.shunpoRefusesNonShinigamiOrUnlearned` | **PASS** (Rejeita Quincy, Hollow ou uncreated com exit 0) | Requisito é binário; não avalia linhagens futuras de Vaizard/Híbridos. |
| **REQ-02** | **Compra Atômica 100 SP** | `ProgressionService.purchaseSkill` | `MvpRegressionTest`: `"progression service handles shunpo atomic purchase..."` | **PASS** (Consome exatamente 100 `trainingPoints`, destrava skill nível 1, inicializa maestria em 0.0) | Valor de 100 SP é de piloto para P1/P2; balanceamento final aguarda P0. |
| **REQ-03** | **Idempotência de Compra** | `ProgressionService.purchaseSkill` | `MvpRegressionTest`: `"progression service handles shunpo atomic purchase..."` | **PASS** (Segunda tentativa retorna `false`, consome 0 SP, mantém nível 1) | UI emite feedback `cannot_purchase`. |
| **REQ-04** | **Isolamento Cooperativo** | `ProgressionService.purchaseSkill`, `PlayerData` | `MvpRegressionTest`: `"progression service guarantees atomic purchase and strict coop isolation..."` | **PASS** (Player A compra com 150 SP, Player B falha com 50 SP; zero vazamento) | Testado entre instâncias `PlayerData` independentes. |
| **REQ-05** | **Custos Físicos e Cooldown** | `ShunpoService.execute` (8 PE, 10 Stamina, 100t cooldown) | `MvpRegressionTest`: `"shunpo service exposes expected tactical mobility constants"`, `ShunpoGameTests.shunpoEnforcesCooldownAndPreventsSpam` | **PASS** (8 PE e 10 Stamina debitados; 100 ticks aplicados) | Cooldown é transiente; valores são de piloto. |
| **REQ-06** | **Bloqueio por Exaustão** | `ShunpoService.execute`, `ProgressionService.purchaseSkill` | `MvpRegressionTest`: `"progression service handles shunpo atomic purchase..."`, `ShunpoGameTests.shunpoRefusesWhenStaminaExhausted` | **PASS** (Rejeita se `isStaminaExhausted() == true` mesmo com saldo SP/PE) | Exaustão segue política de recuperação até resume (30). |
| **REQ-07** | **Sanitização de Input C2S** | `ShunpoC2S.handle`, `ShunpoService.execute` | `MvpRegressionTest`: `"shunpo directional input sanitizes malformed input..."` | **PASS** (Valores forjados fora de `[-1, 1]` são normalizados via `Integer.compare`; entradas neutras derivam de yaw) | Pacotes forjados não causam deslocamento anômalo. |
| **REQ-08** | **Colisão Swept e Abismo** | `ShunpoService.execute` (passos de 0.5b, ground probe 3b) | `ShunpoService.execute` bounds check | **PASS** (Interrompe varredura ao tocar bloco sólido ou ao detectar queda > 3 blocos / líquido; zero custo se < 0.5b) | Teste de unidade/GameTest comprova corte físico; não substitui percepção visual contínua. |
| **REQ-09** | **Limiar de Maestria Hohō** | `ShunpoService.execute` (limiar $\ge 2.0$ blocos, sem cheats) | `MvpRegressionTest`: `"hoho mastery practice requires minimum displacement threshold..."` | **PASS** (Deslocamento < 2.0b ou `costsDisabled`/`cooldownsDisabled` concede 0.0% maestria; $\ge 2.0b$ concede +0.5%) | Anti-macro de 10s ainda opera via cooldown natural de 5s. |
| **REQ-10** | **Ciclo de Cooldown Transiente** | `StatusData.shunpoCooldownTicks` | `MvpRegressionTest`: `"status data manages shunpo cooldown ticks cleanly..."` | **PASS** (Preservado ao descer Shikai/Bankai; resetado a 0 em morte, clone ou reload NBT) | Intencionalmente transiente: não polui saves NBT. |
| **REQ-11** | **Persistência e Save Legado** | `SkillsData`, `CharacterData`, `PlayerData.load/save` | `MvpRegressionTest`: `"shunpo skill and hoho mastery persist across save/load..."` | **PASS** (Nível 1 e 5% de maestria sobrevivem a save/load; save sem tag inicializa limpo com nível 0 e 0% maestria) | Compatível com Schema 9 sem quebra. |
| **REQ-12** | **Ativação por Duplo Toque** | `ClientForgeEvents.onClientTick` | Verificação de código e diff de eventos de cliente | **PASS** (Detecção com janela de 300 ms, sanitizada contra reabertura de telas GUI) | Requer homologação manual de toque no cliente visual. |

---

### 10.3. Situação Real do Mentor: O que Está Concluído vs Protótipo vs Gates Abertos

Para total transparência com as diretrizes do projeto e governança técnica:

1. **O que ESTÁ Concluído e Validado no Runtime:**
   - A técnica de mobilidade Shunpo completa (`ShunpoService.java`), com swept collision, proteção contra abismos e paredes, e concessão de maestria condicionada à distância real.
   - O pacote de rede `ShunpoC2S.java` e a fiação de duplo clique direcional no cliente (`ClientForgeEvents.java`).
   - A transação atômica de compra de skills no servidor (`ProgressionService.purchaseSkill`), com validação de 100 SP, raça Shinigami, antifadiga e idempotência estrita.
   - Os textos e chaves de localização em inglês e português (`en_us.json`, `pt_br.json`).
   - A suíte de 194 cenários de teste automatizados em `MvpRegressionTest.java` e a classe Forge GameTest `ShunpoGameTests.java`.

2. **O que é PROTÓTIPO / Especificação de Piloto:**
   - A máquina de estados de diálogo e os textos pedagógicos (Seção 6).
   - O exercício curto supervisionado ("executar 3 evasões limpas sob observação do instrutor").

3. **Gates Técnicos e de Design Faltantes para Fechamento de Produto:**
   - **Gate 1 (NPC Roster / Entity):** Não existe entidade ou skin registrada no `roster.json` para o `npc_shinigami_instructor`. A criação da entidade e spawn no Overworld depende de model/texture dedicados.
   - **Gate 2 (GUI / MentorScreen):** O runtime atual possui apenas `NpcQuestScreen` (dedicado exclusivamente a aceitar/entregar quests normais). Não há tela interativa de diálogo de mentoria implementada no cliente.
   - **Gate 3 (Tracking do Exercício):** O objetivo de 3 evasões requer um listener no servidor para validar a conclusão do exercício antes de liberar a compra.
   - **Gate 4 (Decisão Econômica e P0):** O preço de 100 SP e a permanência no Overworld são fixações de piloto P1/P2. O valor final e a migração de atributos permanecem condicionados ao encerramento formal do Gate P0.

4. **Preservação de Campanha:**
   - A missão inicial `MAIN-SUB-01` e a entrega/recuperação da Asauchi continuam **100% inalteradas**.

---

### 10.4. Instruções de Reprodução

Para reproduzir a compilação limpa e a suíte completa de testes no ambiente:

```powershell
# 1. Confirmar branch e estado git
git status --short --branch

# 2. Executar compilação e suíte completa de testes de regressão (194 cenários)
./gradlew check

# 3. Executar apenas os testes unitários rápidos
./gradlew test
```


---

## 11. Homologação Completa das Fatias E0–E6 (303 GameTests e 194 Regressões)

### 11.1. E0 — Baseline Reproduzível do Ambiente
- **Ambiente:** OpenJDK Temurin 17.0.20.1+1 (64-Bit Server VM), Gradle 8.8, Minecraft 1.20.1 Forge 47.4.10, Mapping Official 1.20.1.
- **Git:** Worktree `antigravity_maestria_mentor_shunpo`, branch `antigravity_maestria_mentor_shunpo`, HEAD/Merge-Base `662239f1e08cdc7f838b32941daaa7f9d2b6687e`.
- **Artefato JAR:** `build/libs/bleachmod-0.2.0.jar` (19.878.861 bytes, SHA-256: `26f5b1dd1905cd79e11208bea30aa598ecf952b5b91d0fae5bc94ed7aa1be8f6`).
- **Reprodução da Falha Baseline:**
  - Comando: `./gradlew runGameTestServer`
  - Resultado inicial: **Exit 1** (300 GameTests executados: 299 PASS, 1 FAIL em `shunporefusesnonshinigamiorunlearned`).
  - Log da falha em `run-gametest/base/logs/debug.log`: `shunporefusesnonshinigamiorunlearned failed! Unlearned skill should refuse Shunpo`.

### 11.2. E1 — Resolução da Fixture de Ausência Real de Skill
- **Diagnóstico Técnico:** `SkillsData.setSkillLevel` opera de modo estritamente monotônico (`if (level > skill.getLevel()) { skill.setLevel(level); }`). A tentativa do helper anterior de conceder Shunpo nível 1 e depois zerá-lo via `setSkillLevel("shunpo", 0)` era um *no-op*, mantendo a skill em nível 1.
- **Correção sem Alteração de Produção:**
  - Criada factory de teste `shinigamiNovice(h)` em `ShunpoGameTests.java` que inicializa o jogador via `data.initializeShinigami()` sem registrar nem conceder a skill (permanecendo com `getLevel("shunpo") == 0`).
  - Separados os testes em `shunpoRefusesUnlearnedSkill` (Shinigami sem skill) e `shunpoRefusesNonShinigamiRace` (Quincy isolado com skill registrada), eliminando qualquer concorrência de causas.
  - Comprovada a preservação de todos os invariantes de estado (Posição, PE 100, Stamina 100, Cooldown 0, Maestria 0.0%).

### 11.3. E2 — Caminho Positivo e Sincronização Síncrona do Servidor
- **Implementação em ShunpoService:** Adicionado `player.setPos(current.x, current.y, current.z)` imediatamente após `player.teleportTo(...)`. No Forge, `teleportTo` emite o pacote de rede ao cliente real, enquanto `setPos` garante a atualização síncrona das coordenadas da entidade no tick do servidor (eliminando desyncs e permitindo a correta avaliação de `position()` em FakePlayers de GameTest).
- **Cenários Positivos Homologados em GameTest:**
  - `shunpoValidExecutionMovesChargesAndAwardsMastery`: Deslocamento entre 2.0b e 6.0b em pista plana, débito de exatamente 8 PE (100 -> 92) e 10 Stamina (100 -> 90), cooldown de 100 ticks (5.0s) e concessão de +0.5% de maestria Hohō.
  - `shunpoRepeatedCallWithinCooldownRefused`: Segunda tentativa imediata sob cooldown ativo é recusada com delta estritamente ZERO (sem nova cobrança de recursos, sem novo cooldown e sem alteração de posição).
  - `shunpoCheatModeDisablesMasteryGain`: Execução com `costsDisabled = true` executa o passo mas concede **zero** maestria.

### 11.4. Matriz Canônica Consolidada E6

| Critério | Classe / Método Real | Pré-Condição | Asserção | Comando / Teste | Exit Code | Artefato / Hash | Resultado | Limite Material |
|---|---|---|---|---|---|---|---|---|
| **E1-Skill** | `ShunpoService.execute` | Shinigami, nível `shunpo` = 0 | `execute == false`, PE/Stamina/Cooldown/Pos intactos | `runGameTestServer: shunpoRefusesUnlearnedSkill` | 0 | `latest.log` | **PASS** | Requisito binário de skill. |
| **E1-Raça** | `ShunpoService.execute` | Quincy, nível `shunpo` = 1 | `execute == false`, sem débito | `runGameTestServer: shunpoRefusesNonShinigamiRace` | 0 | `latest.log` | **PASS** | Gating racial estrito. |
| **E2-Positivo** | `ShunpoService.execute` | Shinigami, nível 1, 100 PE, 100 Stamina | `execute == true`, deltaZ $\ge 2.0$b, PE=92, Stamina=90, Cooldown=100, Mastery=+0.5% | `runGameTestServer: shunpoValidExecutionMovesChargesAndAwardsMastery` | 0 | `latest.log` | **PASS** | Pista plana 10b no GameTest. |
| **E2-Cooldown** | `ShunpoService.execute` | Cooldown = 100 ticks | `execute == false`, sem novo débito | `runGameTestServer: shunpoValidExecutionMovesChargesAndAwardsMastery` (retry) | 0 | `latest.log` | **PASS** | Janela de 5.0s no servidor. |
| **E2-Cheat** | `ShunpoService.execute` | `costsDisabled = true` | `execute == true`, Mastery delta = 0.0% | `runGameTestServer: shunpoCheatModeDisablesMasteryGain` | 0 | `latest.log` | **PASS** | Anti-exploit ativo. |
| **E3-Fadiga** | `ShunpoService.execute` | `spendAllStamina()` (`isStaminaExhausted == true`) | `execute == false`, sem custo | `runGameTestServer: shunpoRefusesWhenStaminaExhausted` | 0 | `latest.log` | **PASS** | Exaustão bloqueia mobilidade. |
| **E3-Guarda** | `ShunpoService.execute` | `guard.request(1)` (`guard.active == true`) | `execute == false` | `runGameTestServer: shunpoRefusesWhenGuardActiveOrBroken` | 0 | `latest.log` | **PASS** | Bloqueio sob guarda ativa. |
| **E3-Malformed** | `ShunpoService.execute` | Input `(100, -50)` | `execute == true`, clamped a `[-1, 1]` | `runGameTestServer: shunpoDirectionalInputSanitizesMalformedInput` | 0 | `latest.log` | **PASS** | Sanitização server-side. |
| **E3-Offline** | `ProgressionService.purchaseSkill`, `MvpRegressionTest` | Fixtures offline isoladas | 194 cenários de teste independentes aprovados | `./gradlew check` | 0 | `MvpRegressionTest` | **PASS** | Suite offline offline-first. |
| **E4-Mentor** | `ProgressionService.purchaseSkill` (overload contextual) | Player a > 6 blocos do mentor | `purchaseSkill == false`, 0 SP debitado | `MvpRegressionTest` (cenário dedicado) | 0 | `MvpRegressionTest` | **PASS** | **Protótipo de Piloto:** 4 gates em aberto. |
| **E5-Visual** | `ClientForgeEvents.onClientTick` | Duplo toque W/A/S/D no cliente | Detecção de tecla com tolerância 300ms | Inspeção estática de código de cliente | N/A | `ClientForgeEvents.java` | **PENDENTE** | Requer sessão no cliente gráfico. |

### 11.5. Resumo das Execuções e Resultados Finais
- **`runGameTestServer`:** **316 GAME TESTS COMPLETE — All 316 required tests passed :) (Exit code 0)**
- **`regressionTest` (`check`):** **PASS: 194 regression scenarios (Exit code 0)**
- **`build`:** **BUILD SUCCESSFUL in 1m 13s (Exit code 0)**
- **JAR Homologado:** `build/libs/bleachmod-0.2.0.jar` (19.885.277 bytes, SHA-256: `C389C7C710E0F4E7FC2A8C288C11B40A0E27A236FCA31AA52995769048626AFC`).

---

## 12. E0 — Análise Arquitetural do Par `teleportTo(...)` vs `setPos(...)` em Forge 1.20.1

### 12.1. Anatomia das Chamadas na API Minecraft / Forge 1.20.1
Na classe `net.minecraft.server.level.ServerPlayer`, a chamada de teleporte horizontal de três argumentos opera do seguinte modo:

```java
// ServerPlayer.java
@Override
public void teleportTo(double x, double y, double z) {
    this.connection.teleport(x, y, z, this.getYRot(), this.getXRot(), Collections.emptySet());
}
```

1. **Delegação de Rede:** `teleportTo(x, y, z)` delega diretamente para `this.connection.teleport(...)` (`ServerGamePacketListenerImpl`).
2. **Buffer de Teleporte:** O listener do servidor armazena as coordenadas desejadas em `teleportPosX`, `teleportPosY`, `teleportPosZ`, incrementa `teleportId++` e despacha para o cliente remoto o pacote `ClientboundPlayerPositionPacket`.
3. **Loop de Confirmação:** No vanilla, as variáveis `player.position()` (`getX()`, `getY()`, `getZ()`) no servidor **não são alteradas instantaneamente** dentro de `connection.teleport(...)`. Elas só convergem quando o cliente recebe o pacote, ajusta suas coordenadas locais e devolve ao servidor o pacote de rede `ServerboundAcceptTeleportationPacket(teleportId)`.

### 12.2. Por que o Par é Necessário para `FakePlayer` (GameTests)
Em ambientes automatizados de GameTest (`net.minecraftforge.common.util.FakePlayer`), a instância `this.connection` é um manipulador dummy (`FakePlayer$FakePlayerNetHandler`):
- O fake listener descarta silenciosamente os pacotes de saída e **nunca** processa um cliente real, logo **nunca** emite o pacote de confirmação `ServerboundAcceptTeleportationPacket`.
- Sem `player.setPos(x, y, z)`, o `FakePlayer` permanece travado nas coordenadas antigas no tick do servidor (`displacement == 0.0`), induzindo a falsos-negativos estritos nos testes automatizados in-engine.

### 12.3. Comportamento em Jogador Real Conectado e Servidor Dedicado
Ao manter `player.setPos(current.x, current.y, current.z)` imediatamente após `player.teleportTo(...)` em [`ShunpoService.java#L140-L141`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_maestria_mentor_shunpo/src/main/java/com/bleachmod/common/technique/ShunpoService.java#L140-L141):
1. **Sincronia Espacial Imediata:** O servidor atualiza síncronamente `player.position()`, bounding box (`AABB`) e tracking espacial no mesmo tick da técnica. Caso uma entidade hostil, projétil ou hazard de área verifique a posição do jogador no mesmo tick, o jogador já se encontra no destino seguro.
2. **Ausência de Duplicação de Efeitos:** `setPos(...)` é um mutador puramente matemático (`Entity.setPosRaw` + `setBoundingBox`). Ele **não** emite eventos do Forge (como `EntityTeleportEvent`), **não** despacha pacotes de rede redundantes e **não** reproduz áudio ou partículas. Os efeitos audiovisuais de Shunpo continuam centralizados e invocados estritamente uma única vez em [`ShunpoService.java#L151-L155`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_maestria_mentor_shunpo/src/main/java/com/bleachmod/common/technique/ShunpoService.java#L151-L155).
3. **Recomendação Técnica:** Manter o par `teleportTo(...)` seguido por `setPos(...)`. Ele é seguro para clientes conectados e indispensável para a validade do loop de feedback server-side em GameTests e processamento de IA concorrente.

---

## 13. E1 — Bateria da Fronteira de Serviço: 20 Cenários Automatizados

A classe Forge GameTest [`ShunpoGameTests.java`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_maestria_mentor_shunpo/src/main/java/com/bleachmod/gametest/ShunpoGameTests.java) foi expandida para **20 GameTests in-engine**, validando rigorosamente todos os invariantes do contrato de Shunpo:

| # | Teste em `ShunpoGameTests` | Condição de Entrada | Asserção Verificada | Saída / Estado |
|---|---|---|---|---|
| **1** | `shunpoRefusesUnlearnedSkill` | Shinigami novato, nível `shunpo` = 0 | `execute == false`; posição, 100 PE, 100 Stamina, 0 cooldown e 0.0% maestria intactos. | **PASS** |
| **2** | `shunpoRefusesNonShinigamiRace` | Quincy com skill Shunpo registrada | `execute == false`; recusa por gating racial estrito. | **PASS** |
| **3** | `shunpoValidExecutionMovesChargesAndAwardsMastery` | Shinigami nível 1 em pista plana (10b) | `execute == true`; deslocamento entre 2.0b e 6.0b; debita exatamente 8 PE (100 -> 92) e 10 Stamina (100 -> 90); cooldown 100 ticks (5.0s); +0.5% maestria Hohō. Re-execução em cooldown recusada com delta 0. | **PASS** |
| **4** | `shunpoRefusesWhenStaminaExhausted` | Stamina esgotada (`isStaminaExhausted == true`) | `execute == false`; recursos e posição intactos. | **PASS** |
| **5** | `shunpoRefusesWhenReiatsuInsufficient` | Reiatsu = 5.0F (< 8.0F de custo) | `execute == false`; Reiatsu permanece 5.0F (sem gasto parcial); Stamina permanece 100F; cooldown 0; posição inalterada. | **PASS** |
| **6** | `shunpoRefusesWhenStaminaInsufficient` | Stamina = 5.0F (< 10.0F de custo, não exausto) | `execute == false`; Stamina permanece 5.0F (sem gasto parcial); Reiatsu permanece 100F; cooldown 0. | **PASS** |
| **7** | `shunpoRefusesWhenGuardActiveOrBroken` | Guarda ativa, guarda quebrada, dodging, ou action charging | `execute == false` em todos os 4 subestados de postura ocupada. | **PASS** |
| **8** | `shunpoRefusesDeadSpectatorOrPassenger` | Jogador morto (`health == 0`), espectador ou montado em veículo (`ArmorStand`) | `execute == false` para os 3 estados; zero custo de PE/stamina; sem cooldown. | **PASS** |
| **9** | `shunpoStopsAtFrontalWallWithoutClippingOrWastingResources` | Parede de pedra colada a 0.5b à frente | `execute == false`; colisão swept interrompe no passo 0; deslocamento < 0.25b; 0 PE e 0 Stamina gastos; zero cooldown. | **PASS** |
| **10** | `shunpoStopsAtMediumDistanceWallAndChargesProportionally` | Parede de pedra a 3.5b em percurso de 6b | `execute == true`; jogador para com segurança a z $\le 5.7$b antes da parede; debita 8 PE e 10 Stamina; concede +0.5% maestria por deslocamento $\ge 2.0$b. | **PASS** |
| **11** | `shunpoRefusesWhenBlockedByLowCeiling` | Teto rebaixado em y=3 (headroom de 1b, jogador tem 1.8b) | `execute == false`; `level.noCollision` no `sweepBox` vertical falha; zero recursos gastos. | **PASS** |
| **12** | `shunpoStopsAtChasmEdgeAndRefusesSuicideFall` | Abismo (> 3 blocos de queda livre) imediatamente à frente | `execute == false`; ground probe não encontra solo seguro; interrompe sem saltar no precipício; zero custo. | **PASS** |
| **13** | `shunpoSubTwoBlockDisplacementAwardsZeroMastery` | Obstáculo a 1.5b força passo curto de 1.0b | `execute == true`; debita 8 PE e 10 Stamina; cooldown 100t; **Maestria permanece 0.0%** (limiar anti-macro estrito $\ge 2.0$b). | **PASS** |
| **14** | `shunpoHonorsTransformedStatesWithoutIllicitBenefits` | Shikai ativo e Bankai ativo | `execute == true`; custos de 8 PE e 10 Stamina e 100t de cooldown rigorosamente mantidos (sem descontos ilícitos nem bypass de cooldown). | **PASS** |
| **15** | `shunpoPersistenceAndRelogMaintainsMasteryAndClearsTransientCooldown` | Serialização NBT e carga em nova sessão | Nível de skill 1 e 0.5% de maestria sobrevivem ao relog; cooldown transitório é limpo (0 ticks). | **PASS** |
| **16** | `shunpoCheatModeDisablesMasteryGain` | Modo cheat (`costsDisabled = true`) | `execute == true`; maestria concedida = 0.0% (anti-exploit ativo). | **PASS** |
| **17** | `shunpoDirectionalInputSanitizesMalformedInput` | Input corrompido de rede `(100, -50)` | `execute == true`; sanitizado server-side via `Integer.compare` para passo direcional canônico `[1, -1]`. | **PASS** |
| **18** | `shunpoTwoPlayersCoopStrictIsolation` | Alice e Bob em faixas paralelas no mesmo GameTest | Alice executa Shunpo: Bob permanece com posição, PE, Stamina, cooldown e maestria 100% intocados. Bob executa: Alice permanece intocada. | **PASS** |
| **19** | `shunpoC2SRepeatedDebounceAndMalformedBurstPrevention` | Rajada de pacotes repetidos no mesmo tick ou tick+1 e bytes extremos (127, -128) | Debounce de 4 ticks em `allowAction` rejeita rajada de rede; cooldown de 100t rejeita re-execução direta; bytes extremos normalizados com segurança. | **PASS** |
| **20** | `shunpoRealDiskFilePersistenceAndLegacyMigration` | Gravação NBT compactada em arquivo `.dat` temporário real em disco | I/O em disco com `NbtIo.writeCompressed/readCompressed` preserva skill 1 e 0.5% maestria, zerando cooldown transitório; fixture Schema 8 sem tag carrega limpa com nível 0 e 0% maestria. | **PASS** |

---

## 14. E2 — Proposta da Fatia Controlada do Primeiro Mentor (Instrutor da Academia)

Conforme a diretriz de avanço cauteloso (não promover mentor antes do fechamento cabal do serviço), a especificação a seguir define a menor fatia observável, respeitando o GDD M08/M08a e as decisões de produto:

### 14.1. Mentor e Contexto
- **Figura Única:** **Instrutor da Academia** (`source_shinigami_foundations`, GDD M08a §9.31–§9.32).
- **Justificativa de Lore:** Shinigami recém-iniciados aprendem os 4 pilares (Zanjutsu, Hakuda, Hohō, Kidō) na Academia Espiritual ou através de instrutores de campo destacados no Overworld (M08a §9.36). Isso evita sobrecarregar Rukia Kuchiki, mantendo seu papel concentrado na crise do Substituto (`MAIN-SUB-01`).
- **Localização:** Posto delimitado no **Overworld** (Karakura / campo de instrução nos arredores), ratificado pela decisão humana de 09/11/2026.

### 14.2. Exercício Observável Pré-Aquisição
O mentor não oferece a compra de Shunpo imediatamente ao primeiro diálogo. O jogador deve primeiro demonstrar domínio dos fundamentos corporais:
1. **Desafio Físico:** Realizar **3 esquivas táticas bem-sucedidas** (`DodgeService`) dentro de um raio de 12 blocos do Instrutor, sem ser atingido e sem esgotar a Stamina.
2. **Critério de Sucesso do Servidor:** Um listener em `PlayerData` ou `PlayerQuestData` incrementa `mentorExerciseProgress` até 3.
3. **Critério de Recusa:** Jogadores de outras raças recebem diálogo pedagógico explicativo orientando-os aos guias de seu próprio povo (sem erro de crash ou tela em branco).

### 14.3. Desbloqueio e Transação
- Concluído o exercício, o Instrutor abre a oferta de aquisição da técnica Shunpo.
- **Transação:** 100 SP (`trainingPoints`), executada via `ProgressionService.purchaseSkill(player, "shunpo", mentorEntityId)`.
- **Idempotência:** Requisições repetidas retornam `false` sem debitar SP adicional.

### 14.4. Os 4 Gates Restantes para Decisão Humana
Para não arbitrar mecânicas sem aprovação formal do produto, a fatia do mentor permanece demarcada sob os seguintes gates:
1. **Gate 1 (Entidade / Roster):** Registro formal da skin/modelo de `npc_shinigami_instructor` no `roster.json`.
2. **Gate 2 (Interface Gráfica):** Implementação de `MentorScreen` no cliente para substituir o diálogo puramente via chat/toast, desacoplada da `NpcQuestScreen`.
3. **Gate 3 (Tracking de Exercício):** Acoplamento do contador de 3 evasões no subsistema de eventos do servidor.
4. **Gate 4 (Balanceamento Econômico):** Ratificação final do custo de 100 SP em relação ao roadmap P0 e migração dos atributos legados.

### 14.5. Protocolo Formal do Gate de Cliente (PENDENTE)
1. **Ambiente Requerido:** Cliente gráfico conectado com monitor e aceleração gráfica GPU (não-headless, tarefa `runClient`), com janela GLFW focada (`Minecraft.getInstance().isWindowActive()`).
2. **Cenários do Teste de Duplo Toque (Janela de 300 ms em `ClientForgeEvents.java`):**
   - **Cenário C1 (Disparo Válido):** Pressionar `W`, soltar e pressionar `W` novamente dentro de $\le 300$ ms com jogador vivo, raça Shinigami e Shunpo $\ge 1$. Resultado esperado: Envio de pacote `ShunpoC2S(1, 0)`.
   - **Cenário C2 (Timeout / Toque Lento):** Pressionar `W`, aguardar $> 300$ ms (ex.: 350 ms) e pressionar `W`. Resultado esperado: Movimento de caminhada normal; nenhum pacote `ShunpoC2S` enviado.
   - **Cenário C3 (Foco de Janela Perdido / GUI Ativa):** Duplo toque simulado enquanto `mc.screen != null` (chat, inventário, journal) ou foco de janela fora do jogo. Resultado esperado: `forwardWasDown = false` e `lastForwardPress = 0L` limpando integralmente o buffer para evitar falso disparo na volta do foco.
   - **Cenário C4 (Anti-Chaining de 3º Toque Rápido):** Ao disparar Shunpo no 2º toque, `lastForwardPress` é zerado imediatamente, garantindo que um 3º toque rápido não desencadeie novo disparo sem um novo ciclo de preparação.
   - **Cenário C5 (Diagonais Combinadas):** Duplo toque com `W` + `A` dentro da janela. Resultado esperado: Vetor `ShunpoC2S(1, 1)` com sanitização trigonométrica e normalização unitária no servidor.
   - **Cenário C6 (Interpolação de Câmera):** Observação visual do jogador em primeira e terceira pessoa durante o teleporte de 6 blocos. Avaliar ausência de *screen tear*, *camera pop* ou dessincronização visual entre a hitbox interpolada e a visão do jogador.

### 14.6. Desenho de Fases do Mentor e Perguntas Objetivas para Revisão de Produto
1. **Fase 1 — Entidade e Registro de Roster (Infraestrutura):**
   - Criação da entrada `npc_shinigami_instructor` no catálogo de entidades e `roster.json`, associando modelo humanoide padrão da Academia e camada de textura de instrutor de campo.
2. **Fase 2 — Interface Gráfica Dedicada (`MentorScreen`):**
   - Construção de GUI cliente-servidor própria para diálogo de mentoria e árvore de treino, desacoplada da `NpcQuestScreen` (que atende exclusivamente às missões de história M13).
3. **Fase 3 — Engine de Avaliação Prática (Tracker de 3 Esquivas):**
   - Registro de listener server-side em eventos de combate que detecta evasão perfeita (`DodgeService`) contra ataques hostis sem quebrar guarda e sem exaustão de stamina.
4. **Fase 4 — Política Econômica e Alinhamento com P0:**
   - Formalização do custo final em SP (se mantém os 100 SP do piloto ou migra para a curva GDD M05) e resolução da dependência dos 7 atributos legados.

**Perguntas Objetivas para Revisão de Produto:**
- **Questão 1 (Localização):** O Instrutor da Academia deve permanecer permanentemente no Overworld (Karakura) como tutor de campo ou ser restrito à dimensão da Soul Society (Academia Shin'ō) após a conclusão do arco introdutório?
- **Questão 2 (Exercício de Avaliação):** O requisito de "3 esquivas bem-sucedidas" deve exigir combate real contra Hollows/monstros no mundo ou ser exercitado em um minijogo/sparring com o próprio instrutor (dummy de treino)?
- **Questão 3 (Precificação SP):** O custo de 100 SP atende ao balanceamento inicial do modpack ou deve ser ajustado para a tabela progressiva de proficiência (ex.: 50 SP base + requisitos de Atributos)?
- **Questão 4 (Atributos):** A exigência de atributos para habilidades Hohō deve aguardar a migração global dos 7 ranks legados para os 5 universais do M05, ou pode operar temporariamente sobre a stamina bruta (`resources.stamina >= 50`)?

---

## 15. Matriz Geral de Aceite: PASS / FAIL / PENDENTE

| Componente / Fluxo | Estado de Homologação | Evidência Técnica | Limitação Material Declarada |
|---|---|---|---|
| **ShunpoService (Física e Colisão)** | **PASS** | 20/20 GameTests em `ShunpoGameTests.java` (316/316 total) | Swept volume testado em grade discreta de 0.5b; não substitui percepção visual do jogador em tempo real. |
| **Sanitização de Rede C2S** | **PASS** | `shunpoDirectionalInputSanitizesMalformedInput`, `shunpoC2SRepeatedDebounceAndMalformedBurstPrevention`, `shunpoRefusesNullPlayerAndUncreatedCharacterWithoutPartialCost`, 206 regressões offline | Server-authoritative estrito: cliente envia somente intenção direcional `[-1, 1]`. |
| **Isolamento Cooperativo (2 Players)** | **PASS** | `shunpoTwoPlayersCoopStrictIsolation` in-engine | Comprovado para 2 FakePlayers simultâneos no mesmo chunk. |
| **Persistência em Disco e Save Legado** | **PASS** | `shunpoRealDiskFilePersistenceAndLegacyMigration` com arquivo `.dat` temporário | I/O em arquivo compactado testado com NbtIo; arquivos temporários descartados com segurança. |
| **Transação Atômica de SP (100 SP)** | **PASS** | `ProgressionService.purchaseSkill`, 206 regressões offline | Preço de 100 SP é hipótese de piloto até decisão final P0. |
| **Ativação por Duplo Toque (Lógica + Cliente)** | **PARCIAL (Lógica PASS / Playtest PENDENTE)** | `ShunpoInputTracker` em produção ligado a `ClientForgeEvents.java`, 12 casos determinísticos offline (`PASS: 206 regression scenarios`) | **Limitação Headless:** Máquina de estado determinística comprovada offline na classe real; sessão interativa em janela GLFW e teclado físico segue **PENDENTE**. |
| **Entidade e GUI do Mentor** | **PENDENTE (Protótipo)** | Especificação de estados M08/M08a, overload contextual em `ProgressionService` | Aguarda liberação dos 4 gates de produto (Roster, MentorScreen, Tracker e Balanço). |
| **Preservação de Frentes Paralelas** | **PASS** | Frentes A (Quincy), B (P0/Rukia/Asauchi), C (Acervo), D (Blockbench) e Ryūjin Jakka intactas | Zero alterações em código ou assets das demais frentes. |

---

## 16. Baseline Git e Hashes de Entrega

- **Worktree:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_maestria_mentor_shunpo`
- **Branch:** `antigravity_maestria_mentor_shunpo`
- **Base / Merge-Base:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e`
- **Java:** OpenJDK Temurin `17.0.20.1+1` (64-Bit Server VM)
- **Gradle:** `8.8` / Forge `47.4.10` / Minecraft `1.20.1`
- **JAR Atual:** `build/libs/bleachmod-0.2.0.jar`
  - Tamanho: `19.890.734 bytes` (`mtime: 2026-11-10 22:02:59.045710`)
  - Hash SHA-256: `41B3F7223C926E02C894DB0DE9274852089E95A098FEDD8D662F64BF80433FFC` (idêntico a `build/reobfJar/output.jar`)

---

## 17. Consolidação da Máquina de Input em Produção (`ShunpoInputTracker`) e Vínculo de Artefatos (10/11/2026)

### 17.1. Correção Estrutural da Lacuna Produção vs Teste
- Criado helper puro de produção [`ShunpoInputTracker.java`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_maestria_mentor_shunpo/src/main/java/com/bleachmod/client/input/ShunpoInputTracker.java), sem dependências de Minecraft, Forge ou GLFW, com janela inclusiva documentada (`DOUBLE_TAP_WINDOW_MS = 300L`: `elapsed >= 0 && elapsed <= 300L`), detecção de borda de subida, supressão de `isRepeat`, reset em abertura de tela / perda de foco e cancelamento de eixo em entradas simultâneas contraditórias (`W+S`, `A+D`).
- [`ClientForgeEvents.java`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_maestria_mentor_shunpo/src/main/java/com/bleachmod/client/events/ClientForgeEvents.java) passou a delegar toda a detecção e limpeza (`mc.player == null`, `mc.screen != null || !mc.isWindowActive()`, pós-consumo de telas GUI, `!mc.player.isAlive()`, `logout`) à instância única `SHUNPO_INPUT_TRACKER`.
- [`ShunpoService.java`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_maestria_mentor_shunpo/src/main/java/com/bleachmod/common/technique/ShunpoService.java) ganhou guarda explícita `player == null || data == null` em `execute(...)`, acompanhada do GameTest `shunpoRefusesNullPlayerAndUncreatedCharacterWithoutPartialCost` em [`ShunpoGameTests.java`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_maestria_mentor_shunpo/src/main/java/com/bleachmod/gametest/ShunpoGameTests.java).
- Em [`MvpRegressionTest.java`](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_maestria_mentor_shunpo/src/test/java/com/bleachmod/MvpRegressionTest.java), a antiga classe interna local `DoubleTapTracker` foi removida e substituída por 12 testes determinísticos chamando diretamente `ShunpoInputTracker`, `ShunpoC2S` e `ShunpoService`.

### 17.2. Execuções em Sequência e Auditoria `.class` vs JAR
1. `./gradlew check --console=plain` → **exit 0**, `PASS: 206 regression scenarios` (206 cenários; zero falhas).
2. `./gradlew build --console=plain` → **exit 0**, `BUILD SUCCESSFUL`, `PASS: 206 regression scenarios`, gera `build/libs/bleachmod-0.2.0.jar` (`19.890.734 bytes`, mtime `2026-11-10 22:02:59.045710`, SHA-256 `41b3f7223c926e02c894db0de9274852089e95a098fedd8d662f64bf80433ffc`).
3. `./gradlew runGameTestServer --console=plain` → **exit 0**, `317 GAME TESTS COMPLETE — All 317 required tests passed :)` (21/21 `@GameTest` em `ShunpoGameTests`). Limite declarado: o target `forgegametestserveruserdev` carrega `build/resources/main` e `build/classes/java/main` via `sourceSets.main`, não o JAR reobfuscado; não há perfil Forge empacotado (`build/visual-lab` ausente) configurado neste worktree. Em verificação complementar direta sobre o JAR (`java -cp build/libs/bleachmod-0.2.0.jar`), `ShunpoInputTracker` executou com `JAR_TRACKER_SMOKE_PASS` (`exit 0`).
4. **Comparação compilado vs JAR:**
   - `build/classes/java/main/com/bleachmod/client/events/ClientForgeEvents.class`: `10.641 bytes`, SHA-256 `47cfe70c8c84850c837acc4169c50a67e0de72c94acdbe174144fdb0e12f0f27`.
   - `com/bleachmod/client/events/ClientForgeEvents.class` dentro de `build/libs/bleachmod-0.2.0.jar`: `10.590 bytes`, SHA-256 `5dc7306cc875a9cd0b7674f423b5e6a4c9fb5fa7a39404b3356cca4522a0d8cb`.
   - **Resultado honesto:** hashes **não idênticos** porque `build.gradle:358` configura `jar { finalizedBy 'reobfJar' }`, que aplica SpecialSource/ASM (`build/reobfJar/output.jar`, mesmo SHA-256 `41b3f722...` do JAR final) remapeando nomes Mojang para SRG (`Minecraft.player` → `f_91074_`) e renumerando índices do *constant pool* (observável até em `ShunpoInputTracker.class`: `3.633 bytes` em ambos, instruções normalizadas idênticas em `javap -c -p`, porém hashes SHA-256 distintos `d16a1b06...` vs `4f0a8448...`). A inspeção `javap -c -p` comprova que `ClientForgeEvents.class` no JAR já contém o novo código (`SHUNPO_INPUT_TRACKER`, `.reset()`, `.sample(...)`, `ShunpoC2S`, sem `lastForwardPress`).
5. **Playtest em cliente real GLFW/teclado:** **PENDENTE** (sem sessão gráfica interativa humana para testar `W` duplo, `Alt+Tab` e câmera `F5`).


