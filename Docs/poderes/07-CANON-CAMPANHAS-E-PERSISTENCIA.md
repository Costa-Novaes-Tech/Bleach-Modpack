# Persistência P0, Saves e Campanha — Guia Canônico Vigente

> **Frente Antigravity C — Documento Canônico: Persistência P0 e Campanha**  
> **Status:** `vigente (com pendência de cold restart Forge em P0)` | **Data:** 09/11/2026 | **Base Técnica:** `codex/senbon-hakuteiken-blockbench` (`25a40371`) e `Feature-Poderes-bankais` (`662239f1`)  
> **Fontes Primárias Integradas:** [p0-auditoria-dados-saves-2026-11-05.md](historico/persistencia/p0-auditoria-dados-saves-2026-11-05.md), [antigravity-p0-rukia-auditoria-persistencia-2026-11-06.md](historico/persistencia/antigravity-p0-rukia-auditoria-persistencia-2026-11-06.md), [antigravity-p0-rukia-proposta-fatia-p1-p2-2026-11-06.md](historico/persistencia/antigravity-p0-rukia-proposta-fatia-p1-p2-2026-11-06.md), [revisao-ryujin-antigravity-lore-2026-11-09.md](revisao-ryujin-antigravity-lore-2026-11-09.md), [prompt-antigravity-b-rukia-plano-fases-2026-11-09.md](prompt-antigravity-b-rukia-plano-fases-2026-11-09.md).

---

## 1. O Gate P0 de Integridade de Dados

O Gate P0 é o marco obrigatório de integridade do Bleach Modpack: **nenhuma funcionalidade de combate avançado, mentores ou campanhas adicionais pode ser promovida sem a garantia matemática de que os dados do jogador, inventários, capacidades NBT e entidades dropadas sobrevivem a encerramentos abruptos e reinícios de servidor sem corrupção ou duplicação de itens.**

```
[Cliente / Servidor 1] ──> [Desconexão / Salvamento em Disco] ──> [Servidor 2 (Cold Restart)]
  • Drop em inventário cheio      • playerdata/<uuid>.dat NBT       • Recarga do chunk
  • Progressão da Quest MAIN      • world/level.dat                 • Verificação da ItemEntity no chão
  • Saldo de SP e Capability      • flush síncrono no disco         • Continuidade do diálogo sem duplicata
```

---

## 2. Auditoria Técnica da Frente B: Distinção Obrigatória de Escopo

### 2.1 Artefatos e Testes Verificados

- **Commits:** `3725904c` e `25a40371` no checkout da Frente B.
- **JAR de Testes:** 19.227.340 bytes, SHA-256 `819354ef9aaaaaa2d01de832bcf51c4dabb3203fdab79f459a1930224a856c4a`.
- **Suíte Automatizada:** 306 GameTests obrigatórios aprovados no servidor Forge.

### 2.2 Limitação Material Identificada (Auditoria de 09/11)

A auditoria documental identificou formalmente a diferença entre as evidências entregues e o requisito de homologação:

1. **A Prova de Dois Processos é Sintética:**
   - O orquestrador em `tools/qa/antigravity_p0/test_server_restart_and_recovery.py` invoca o interpretador Python duas vezes (`sys.executable`).
   - Os processos lêem e escrevem arquivos JSON simples (`playerdata/<uuid>.json` e `entities/ground_items.json`).
   - **Conclusão:** Isso valida o modelo conceitual da fixture, mas **não comprova um reinício real de servidor Forge Java com serialização/desserialização binária NBT comprimida em `.dat`, recarga de capabilities registradas e persistência de `ItemEntity` no chão de um chunk recarregado.**
2. **A Prova do GameTest de Crafting:**
   - O GameTest `dropLossDespawnAndCraftingRecoveryRoute` exercita o descarte de `ItemEntity` com inventário cheio via `discard()`, valida que o rediálogo com Rukia não duplica a espada, consulta `RecipeManager.byKey` e injeta a Asauchi recuperada no slot zero.
   - Isso confirma a receita registrada e sua compatibilidade com Better Combat, mas não comprova a bancada jogável real no cliente onde o jogador precisa montar ingredientes e retirar o resultado fisicamente.

### 2.3 Critério para Aprovação Final do Gate P0

Para aprovação incondicional de P0 pela liderança técnica, a Frente B deve entregar:
- Duas execuções Java/Forge sequenciais em save de mundo descartável:
  1. *Servidor 1:* Completar a quest MAIN-SUB-01 até o drop da Asauchi com inventário cheio, salvar o mundo via comando autoritativo e encerrar limpo com log de flush.
  2. *Servidor 2:* Abrir o mesmo save de mundo, reconectar com o mesmo UUID, carregar o chunk do drop, consultar o estado pela API Forge e verificar que o item dropado permanece no chão e o diálogo de Rukia prossegue sem duplicata.

---

## 3. Tensão de Game Design: Recuperação da Asauchi Perdida

Identificou-se uma divergência aparente entre a solução técnica atual e as diretrizes do GDD:

- **Decisão GDD M11-06A:** Em [11-itens-e-economia.md](../game-design/11-itens-e-economia.md), aprovou-se que a recuperação de Zanpakutō perdidas ou quebradas ocorrerá futuramente através de uma missão repetível com **Ōetsu Nimaiya** no Palácio Real após a graduação do Shinigami, com supressão definitiva de bancadas de crafting comuns para armas espirituais.
- **Decisão GDD M13:** Em [13-campanhas-e-sidequests.md](../game-design/13-campanhas-e-sidequests.md), aprovou-se que a Asauchi inicial é entregue por Rukia durante a campanha introdutória no Mundo Humano (MAIN-SUB-01/02).

### 3.1 Resolução Canônica

- A receita de crafting presente no JAR atual é uma **rota técnica de fallback provisória** para impedir bloqueios de teste durante a fase P0 de desenvolvimento.
- Ela não substitui a rota narrativa definitiva de Ōetsu Nimaiya.
- Antes da retirada da receita de crafting no lançamento público, o mod implementará salvaguardas de interface e proteção de despawn para a Asauchi inicial de Rukia, eliminando a fricção de jogadores novatos.

---

## 4. Rastreabilidade e Histórico de Revisões

| Arquivo Fonte | Data | Decisão Extraída / Papel | Status |
|---|---|---|---|
| [`p0-auditoria-dados-saves-2026-11-05.md`](historico/persistencia/p0-auditoria-dados-saves-2026-11-05.md) | 05/11/2026 | Levantamento inicial de arquivos de save e capabilities NBT | `histórico útil` |
| [`antigravity-p0-rukia-auditoria-persistencia-2026-11-06.md`](historico/persistencia/antigravity-p0-rukia-auditoria-persistencia-2026-11-06.md) | 06/11/2026 | Auditoria de serialização NBT e detecção de risco de drop | `vigente` (incorporado) |
| [`antigravity-p0-rukia-proposta-fatia-p1-p2-2026-11-06.md`](historico/persistencia/antigravity-p0-rukia-proposta-fatia-p1-p2-2026-11-06.md) | 06/11/2026 | Divisão de persistência em Fatias P1 (básica) e P2 (recuperação) | `vigente` (incorporado) |
| [`revisao-ryujin-antigravity-lore-2026-11-09.md`](revisao-ryujin-antigravity-lore-2026-11-09.md) | 09/11/2026 | Auditoria de 306 GameTests, limites da fixture Python e alinhamento M11/M13 | `vigente` (incorporado) |
| [`prompt-antigravity-b-rukia-plano-fases-2026-11-09.md`](prompt-antigravity-b-rukia-plano-fases-2026-11-09.md) | 09/11/2026 | Plano de fases da Frente B para execução dos testes Forge reais | `vigente (ativo)` |
| [`prompt-antigravity-v11-p0-rukia-fixtures-2026-11-06.md`](historico/prompts-encerrados/prompt-antigravity-v11-p0-rukia-fixtures-2026-11-06.md) | 06/11/2026 | Ordem de criação das fixtures sintéticas de teste | `prompt passado` |
| [`prompt-antigravity-v12-p0-provas-reais-2026-11-06.md`](historico/prompts-encerrados/prompt-antigravity-v12-p0-provas-reais-2026-11-06.md) | 06/11/2026 | Transição para validação no Forge runtime | `prompt passado` |
| [`prompt-antigravity-b-p0-rukia-2026-11-07.md`](historico/prompts-encerrados/prompt-antigravity-b-p0-rukia-2026-11-07.md) | 07/11/2026 | Preparação da suíte de 306 testes e validação NBT | `prompt passado` |
