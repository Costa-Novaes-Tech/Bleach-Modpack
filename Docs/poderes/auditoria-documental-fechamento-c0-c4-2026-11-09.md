# Fechamento Corretivo da Frente C (C0–C4): Backlinks, Verificador Reproduzível e Pacote Documental

> **Checkout:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-documentacao`  
> **Branch:** `feature/homologacao-loop-principal` | **HEAD:** `bf50060789f9360b9bd4cc2f00608a1a6842920b` | **merge-base com `Feature-Poderes-bankais`:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e`  
> **Autoridade de Produto:** O GDD (`Docs/game-design/`) detém autoridade exclusiva de produto. Nenhuma regra de produto, autoria ou conteúdo narrativo foi alterada para fazer links passarem.  
> **Snapshot Prévio Preservado:** Todos os 10 artefatos da rodada anterior foram copiados antes de qualquer ajuste para `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/` e permanecem intactos.

---

## 1. Fase C0 — Confirmação da Árvore Antes da Correção

- **Registro JSON completo de C0:** [`qa/auditoria-c-20261109/c0-confirmacao-arvore-r2.json`](qa/auditoria-c-20261109/c0-confirmacao-arvore-r2.json)
- **Tabela Git de Deletes/Adds/Renames com Similaridade (`276` linhas):** [`qa/auditoria-c-20261109/c0-tabela-git-deletes-adds-renames-r2.json`](qa/auditoria-c-20261109/c0-tabela-git-deletes-adds-renames-r2.json) e [`.csv`](qa/auditoria-c-20261109/c0-tabela-git-deletes-adds-renames-r2.csv).

### 1.1 Estado da Árvore no Checkpoint C0 (Pré-Correção dos 21 Backlinks)

| Métrica | Valor no Checkpoint C0 | Observação |
| :--- | :---: | :--- |
| **`git status --short --branch` (Cabeçalho)** | `## feature/homologacao-loop-principal` | `HEAD = bf50060789f9360b9bd4cc2f00608a1a6842920b`, `merge-base = 662239f1e08cdc7f838b32941daaa7f9d2b6687e`. |
| **Staged (`git diff --cached --name-status -M`)** | **0** | Nenhum arquivo em stage. |
| **Unstaged Modified (`' M'`)** | **5** | `00-CONTINUIDADE-CODEX.md`, `README.md`, `licencas/71-audios-fornecidos-benihime.md`, `qa/antigravity-benihime-combate/report.md`, `skills/bleach-antigravity-entrega/SKILL.md`. |
| **Unstaged Deleted (`' D'`)** | **274** | `247` arquivos `.md` movidos da raiz para `Docs/poderes/historico/` + `27` arquivos consolidados de `Docs/poderes/qa/antigravity-host/`. |
| **Untracked (`'??'`)** | **283** (pré-snapshot) | `249` em `historico/` (`247` de `HEAD` + `2` de `teste-mods`) + `6` únicos em `qa/antigravity/` + `23` guias/entregáveis na raiz/`licencas/` + `5` JSONs em `qa/auditoria-c-20261109/`. |
| **Similaridade calculada (`HEAD` vs destino)** | **97,01% a 100,00%** | Como os destinos em `historico/` estão untracked (`??`), `git diff --name-status -M` compara apenas o índice rastreado (`279` linhas: `5 M + 274 D`). O cálculo direto de similaridade entre blobs `HEAD` e destinos reconcilia 100% dos 274 deletes com seus destinos (`106` `R100` exatos + `141` `R097–R099` com ajuste de links + `2` sincronizados + `27` `R100` de `qa/antigravity-host/`). |

### 1.2 Artefatos e Manifestos Preexistentes Verificados no C0

| Arquivo | Bytes | SHA-256 | Cópia de Snapshot |
| :--- | :---: | :--- | :--- |
| `Docs/poderes/auditoria-documental-manifesto-movimentos.md` | 176884 | `d62d84c801ea0d89...` | `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/auditoria-documental-manifesto-movimentos.md` |
| `Docs/poderes/auditoria-documental-poderes-mapa.md` | 213451 | `acf0494a6fc15c09...` | `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/auditoria-documental-poderes-mapa.md` |
| `Docs/poderes/auditoria-documental-poderes-resumo.md` | 24564 | `1809569abdee0849...` | `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/auditoria-documental-poderes-resumo.md` |
| `Docs/poderes/auditoria-documental-simulacao-arquivamento.md` | 6992 | `15d1c61851d81852...` | `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/auditoria-documental-simulacao-arquivamento.md` |
| `Docs/poderes/00-INDICE-CANONICO.md` | 13005 | `12d5f69e226c85da...` | `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/00-INDICE-CANONICO.md` |
| `Docs/poderes/qa/auditoria-c-20261109/git-status-audit-20261109.json` | 2524 | `9a15cd29399c2de3...` | `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/git-status-audit-20261109.json` |
| `Docs/poderes/qa/auditoria-c-20261109/link-check-report.json` | 5989 | `ecffe2c7213bedb6...` | `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/link-check-report.json` |
| `Docs/poderes/qa/auditoria-c-20261109/manifesto-duplicatas-qa-host-27.json` | 21795 | `fb4ca622971a2052...` | `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/manifesto-duplicatas-qa-host-27.json` |
| `Docs/poderes/qa/auditoria-c-20261109/manifesto-movimentos-249.json` | 278205 | `581f8a9b6430104f...` | `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/manifesto-movimentos-249.json` |
| `Docs/poderes/qa/auditoria-c-20261109/reconciliacao-36-ausencias-2-exclusivos.json` | 22868 | `a235bd69950c8246...` | `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/reconciliacao-36-ausencias-2-exclusivos.json` |

---

## 2. Fase C1 — Reparo Inequívoco dos 21 Backlinks em 12 Arquivos Chamadores

- **Nota sobre a contagem de arquivos (10 destinos vs 12 chamadores):** Os **21 backlinks** apontavam para **10 documentos distintos** que foram movidos para `Docs/poderes/historico/` e partiam de **12 arquivos chamadores** fora de `Docs/poderes/`.
- **Execução em 5 lotes pequenos (3–5 links por lote) com verificação parcial após cada lote:** Log completo em [`qa/auditoria-c-20261109/c1-batches-execution-log-r2.json`](qa/auditoria-c-20261109/c1-batches-execution-log-r2.json). Todos os 5 lotes retornaram `exit_code = 0` (`PASS`).

### 2.1 Tabela Completa das 21 Referências Reparadas

| # | Arquivo Chamador | Linha / Trecho | Path Antigo | Destino Atual (`new_path`) | Link Relativo Calculado | Anchor | Existência / Hash Destino | Ação Executada & Resultado |
| :-: | :--- | :--- | :--- | :--- | :--- | :---: | :---: | :--- |
| 1 | [`.agents/skills/bleach-mod-dev/SKILL.md`](../../.agents/skills/bleach-mod-dev/SKILL.md) | L13 `[Evidência Ryūjin v9 e limites do ensa...` | `../../../Docs/poderes/ryujin-v9-pranchas-chamas-laboratorio-2026-11-05.md` | [`Docs/poderes/historico/ryujin/ryujin-v9-pranchas-chamas-laboratorio-2026-11-05.md`](historico/ryujin/ryujin-v9-pranchas-chamas-laboratorio-2026-11-05.md) | `../../../Docs/poderes/historico/ryujin/ryujin-v9-pranchas-chamas-laboratorio-2026-11-05.md` | — (nenhum) | `True` (`5ed6c6808eb9...`) | Atualizado para `../../../Docs/poderes/historico/ryujin/ryujin-v9-pranchas-chamas-laboratorio-2026-11-05.md` → **PASS** |
| 2 | [`.agents/skills/bleach-mod-dev/SKILL.md`](../../.agents/skills/bleach-mod-dev/SKILL.md) | L15 `[Correção Ryūjin v10](../../../Docs/po...` | `../../../Docs/poderes/ryujin-v10-duracao-sustentacao-sol-2026-11-05.md` | [`Docs/poderes/historico/ryujin/ryujin-v10-duracao-sustentacao-sol-2026-11-05.md`](historico/ryujin/ryujin-v10-duracao-sustentacao-sol-2026-11-05.md) | `../../../Docs/poderes/historico/ryujin/ryujin-v10-duracao-sustentacao-sol-2026-11-05.md` | — (nenhum) | `True` (`bb43708b41fa...`) | Atualizado para `../../../Docs/poderes/historico/ryujin/ryujin-v10-duracao-sustentacao-sol-2026-11-05.md` → **PASS** |
| 3 | [`.agents/skills/bleach-mod-dev/SKILL.md`](../../.agents/skills/bleach-mod-dev/SKILL.md) | L16 `[Diagnóstico e bateria v11](../../../D...` | `../../../Docs/poderes/ryujin-v11-bateria-testes-roadmap-divisao-2026-11-06.md` | [`Docs/poderes/historico/ryujin/ryujin-v11-bateria-testes-roadmap-divisao-2026-11-06.md`](historico/ryujin/ryujin-v11-bateria-testes-roadmap-divisao-2026-11-06.md) | `../../../Docs/poderes/historico/ryujin/ryujin-v11-bateria-testes-roadmap-divisao-2026-11-06.md` | — (nenhum) | `True` (`ce439f61790a...`) | Atualizado para `../../../Docs/poderes/historico/ryujin/ryujin-v11-bateria-testes-roadmap-divisao-2026-11-06.md` → **PASS** |
| 4 | [`.agents/skills/bleach-mod-dev/SKILL.md`](../../.agents/skills/bleach-mod-dev/SKILL.md) | L74 `[Controles v14](../../../Docs/poderes/...` | `../../../Docs/poderes/ryujin-v14-implementacao-fluxo-olho-testes-2026-11-06.md` | [`Docs/poderes/historico/ryujin/ryujin-v14-implementacao-fluxo-olho-testes-2026-11-06.md`](historico/ryujin/ryujin-v14-implementacao-fluxo-olho-testes-2026-11-06.md) | `../../../Docs/poderes/historico/ryujin/ryujin-v14-implementacao-fluxo-olho-testes-2026-11-06.md` | — (nenhum) | `True` (`6d45232ee7d7...`) | Atualizado para `../../../Docs/poderes/historico/ryujin/ryujin-v14-implementacao-fluxo-olho-testes-2026-11-06.md` → **PASS** |
| 5 | [`.agents/skills/bleach-mod-dev/SKILL.md`](../../.agents/skills/bleach-mod-dev/SKILL.md) | L75 `[guia consolidado Ryūjin](../../../Doc...` | `../../../Docs/poderes/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md` | [`Docs/poderes/historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md`](historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md) | `../../../Docs/poderes/historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md` | — (nenhum) | `True` (`3ea949bc1632...`) | Atualizado para `../../../Docs/poderes/historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md` → **PASS** |
| 6 | [`.agents/skills/bleach-model-pipeline/SKILL.md`](../../.agents/skills/bleach-model-pipeline/SKILL.md) | L47 `[Implementação e limites v14](../../.....` | `../../../Docs/poderes/ryujin-v14-implementacao-fluxo-olho-testes-2026-11-06.md` | [`Docs/poderes/historico/ryujin/ryujin-v14-implementacao-fluxo-olho-testes-2026-11-06.md`](historico/ryujin/ryujin-v14-implementacao-fluxo-olho-testes-2026-11-06.md) | `../../../Docs/poderes/historico/ryujin/ryujin-v14-implementacao-fluxo-olho-testes-2026-11-06.md` | — (nenhum) | `True` (`6d45232ee7d7...`) | Atualizado para `../../../Docs/poderes/historico/ryujin/ryujin-v14-implementacao-fluxo-olho-testes-2026-11-06.md` → **PASS** |
| 7 | [`.agents/skills/bleach-model-pipeline/SKILL.md`](../../.agents/skills/bleach-model-pipeline/SKILL.md) | L54 `[Ryūjin v13](../../../Docs/poderes/ryu...` | `../../../Docs/poderes/ryujin-v13-sol-continuo-acabamento-2026-11-06.md` | [`Docs/poderes/historico/ryujin/ryujin-v13-sol-continuo-acabamento-2026-11-06.md`](historico/ryujin/ryujin-v13-sol-continuo-acabamento-2026-11-06.md) | `../../../Docs/poderes/historico/ryujin/ryujin-v13-sol-continuo-acabamento-2026-11-06.md` | — (nenhum) | `True` (`592bc6791671...`) | Atualizado para `../../../Docs/poderes/historico/ryujin/ryujin-v13-sol-continuo-acabamento-2026-11-06.md` → **PASS** |
| 8 | [`.agents/skills/bleach-model-pipeline/SKILL.md`](../../.agents/skills/bleach-model-pipeline/SKILL.md) | L55 `[guia de transformações](../../../Docs...` | `../../../Docs/poderes/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md` | [`Docs/poderes/historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md`](historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md) | `../../../Docs/poderes/historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md` | — (nenhum) | `True` (`3ea949bc1632...`) | Atualizado para `../../../Docs/poderes/historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md` → **PASS** |
| 9 | [`.agents/skills/bleach-model-pipeline/SKILL.md`](../../.agents/skills/bleach-model-pipeline/SKILL.md) | L61 `[Ryūjin v9](../../../Docs/poderes/ryuj...` | `../../../Docs/poderes/ryujin-v9-pranchas-chamas-laboratorio-2026-11-05.md` | [`Docs/poderes/historico/ryujin/ryujin-v9-pranchas-chamas-laboratorio-2026-11-05.md`](historico/ryujin/ryujin-v9-pranchas-chamas-laboratorio-2026-11-05.md) | `../../../Docs/poderes/historico/ryujin/ryujin-v9-pranchas-chamas-laboratorio-2026-11-05.md` | — (nenhum) | `True` (`5ed6c6808eb9...`) | Atualizado para `../../../Docs/poderes/historico/ryujin/ryujin-v9-pranchas-chamas-laboratorio-2026-11-05.md` → **PASS** |
| 10 | [`.agents/skills/bleach-model-pipeline/SKILL.md`](../../.agents/skills/bleach-model-pipeline/SKILL.md) | L66 `[o plano P0–P7 e os gates de validação...` | `../../../Docs/poderes/plano-poses-storyboards-modelagem-2026-11-05.md` | [`Docs/poderes/historico/qa-stack/plano-poses-storyboards-modelagem-2026-11-05.md`](historico/qa-stack/plano-poses-storyboards-modelagem-2026-11-05.md) | `../../../Docs/poderes/historico/qa-stack/plano-poses-storyboards-modelagem-2026-11-05.md` | — (nenhum) | `True` (`2a9f060b9785...`) | Atualizado para `../../../Docs/poderes/historico/qa-stack/plano-poses-storyboards-modelagem-2026-11-05.md` → **PASS** |
| 11 | [`Docs/README.md`](../../Docs/README.md) | L176 `[Ryūjin atual](poderes/08-contrato-ryu...` | `poderes/08-contrato-ryujin-circulo-tornado-morcegos.md` | [`Docs/poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md`](historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md) | `poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` | — (nenhum) | `True` (`8081a2f3ea78...`) | Atualizado para `poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` → **PASS** |
| 12 | [`Docs/arquitetura/01-arquitetura-geral.md`](../../Docs/arquitetura/01-arquitetura-geral.md) | L3 `[Ryūjin atual](../poderes/08-contrato-...` | `../poderes/08-contrato-ryujin-circulo-tornado-morcegos.md` | [`Docs/poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md`](historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md) | `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` | — (nenhum) | `True` (`8081a2f3ea78...`) | Atualizado para `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` → **PASS** |
| 13 | [`Docs/arquitetura/02-capability-system.md`](../../Docs/arquitetura/02-capability-system.md) | L7 `[Ryūjin atual](../poderes/08-contrato-...` | `../poderes/08-contrato-ryujin-circulo-tornado-morcegos.md` | [`Docs/poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md`](historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md) | `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` | — (nenhum) | `True` (`8081a2f3ea78...`) | Atualizado para `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` → **PASS** |
| 14 | [`Docs/arquitetura/05-sistema-habilidades.md`](../../Docs/arquitetura/05-sistema-habilidades.md) | L3 `[Ryūjin atual](../poderes/08-contrato-...` | `../poderes/08-contrato-ryujin-circulo-tornado-morcegos.md` | [`Docs/poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md`](historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md) | `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` | — (nenhum) | `True` (`8081a2f3ea78...`) | Atualizado para `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` → **PASS** |
| 15 | [`Docs/arquitetura/06-rede-sincronizacao.md`](../../Docs/arquitetura/06-rede-sincronizacao.md) | L7 `[Ryūjin atual](../poderes/08-contrato-...` | `../poderes/08-contrato-ryujin-circulo-tornado-morcegos.md` | [`Docs/poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md`](historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md) | `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` | — (nenhum) | `True` (`8081a2f3ea78...`) | Atualizado para `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` → **PASS** |
| 16 | [`Docs/arquitetura/07-persistencia-nbt.md`](../../Docs/arquitetura/07-persistencia-nbt.md) | L7 `[Ryūjin atual](../poderes/08-contrato-...` | `../poderes/08-contrato-ryujin-circulo-tornado-morcegos.md` | [`Docs/poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md`](historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md) | `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` | — (nenhum) | `True` (`8081a2f3ea78...`) | Atualizado para `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` → **PASS** |
| 17 | [`Docs/arquitetura/09-eventos-forge.md`](../../Docs/arquitetura/09-eventos-forge.md) | L3 `[Ryūjin atual](../poderes/08-contrato-...` | `../poderes/08-contrato-ryujin-circulo-tornado-morcegos.md` | [`Docs/poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md`](historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md) | `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` | — (nenhum) | `True` (`8081a2f3ea78...`) | Atualizado para `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` → **PASS** |
| 18 | [`Docs/game-design/00-base-conhecimento-minecraft-bleach.md`](../../Docs/game-design/00-base-conhecimento-minecraft-bleach.md) | L125 `[ciclo 51](../poderes/51-roadmap-bette...` | `../poderes/51-roadmap-better-combat-ferramentas-refatoracao-2026-10-16.md` | [`Docs/poderes/historico/combate/51-roadmap-better-combat-ferramentas-refatoracao-2026-10-16.md`](historico/combate/51-roadmap-better-combat-ferramentas-refatoracao-2026-10-16.md) | `../poderes/historico/combate/51-roadmap-better-combat-ferramentas-refatoracao-2026-10-16.md` | — (nenhum) | `True` (`33934666edd6...`) | Atualizado para `../poderes/historico/combate/51-roadmap-better-combat-ferramentas-refatoracao-2026-10-16.md` → **PASS** |
| 19 | [`Docs/jogador/manual-do-jogador.md`](../../Docs/jogador/manual-do-jogador.md) | L82 `[contrato atual](../poderes/08-contrat...` | `../poderes/08-contrato-ryujin-circulo-tornado-morcegos.md` | [`Docs/poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md`](historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md) | `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` | — (nenhum) | `True` (`8081a2f3ea78...`) | Atualizado para `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` → **PASS** |
| 20 | [`Docs/jogador/manual-do-jogador.md`](../../Docs/jogador/manual-do-jogador.md) | L267 `[relatório consolidado](../poderes/11-...` | `../poderes/11-fechamento-ryujin-comandos-modelos-2026-10-03.md` | [`Docs/poderes/historico/ryujin/11-fechamento-ryujin-comandos-modelos-2026-10-03.md`](historico/ryujin/11-fechamento-ryujin-comandos-modelos-2026-10-03.md) | `../poderes/historico/ryujin/11-fechamento-ryujin-comandos-modelos-2026-10-03.md` | — (nenhum) | `True` (`845b61b18368...`) | Atualizado para `../poderes/historico/ryujin/11-fechamento-ryujin-comandos-modelos-2026-10-03.md` → **PASS** |
| 21 | [`Docs/planejamento/plano-implementacao-mvp.md`](../../Docs/planejamento/plano-implementacao-mvp.md) | L3 `[contrato Ryūjin](../poderes/08-contra...` | `../poderes/08-contrato-ryujin-circulo-tornado-morcegos.md` | [`Docs/poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md`](historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md) | `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` | — (nenhum) | `True` (`8081a2f3ea78...`) | Atualizado para `../poderes/historico/ryujin/08-contrato-ryujin-circulo-tornado-morcegos.md` → **PASS** |

---

## 3. Fase C2 — Verificador Reproduzível (`audit_link_checker.py`) e Fixtures Negativas/Positivas

- **Origem do JSON anterior e criação do verificador versionável:** Na rodada anterior, o script auxiliar havia sido movido para a pasta `scratch/` da sessão para não deixar arquivos untracked em `tools/`. Nesta rodada C2, foi criado o verificador autônomo, somente-leitura e reproduzível dentro da própria pasta de QA documental da Frente C:
  - **Caminho no checkout:** [`Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py`](qa/auditoria-c-20261109/audit_link_checker.py)
  - **Runtime verificado:** Python `3.13.7` (`python -X utf8`), biblioteca padrão pura (zero dependências externas).
  - **Comandos de invocação:**
    - Self-test em fixtures temporárias: `python -X utf8 Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py --self-test --out-json Docs/poderes/qa/auditoria-c-20261109/c2-fixtures-self-test-r2.json`
    - Auditoria por escopo: `python -X utf8 Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py --paths <arquivos_ou_pastas> --out-json <saida.json> --out-csv <saida.csv>`

### 3.1 Resultado das 5 Fixtures Temporárias (`--self-test`)

> Log completo salvo em: [`qa/auditoria-c-20261109/c2-fixtures-self-test-r2.json`](qa/auditoria-c-20261109/c2-fixtures-self-test-r2.json) (`exit_code = 0`, diretório temporário removido após confirmação do caminho absoluto).

| Caso de Teste na Fixture Temporária | Entrada no `Caller.md` Temporário | Status Retornado pelo Checker | Resultado Esperado | Veredito da Fixture |
| :--- | :--- | :---: | :---: | :---: |
| **(1) Link válido com âncora** | `[Link válido](TargetDoc.md#seção-válida)` | `PASS` | `PASS` | **PASS** |
| **(2) Arquivo inexistente** | `[Arquivo inexistente](NaoExiste.md)` | `FAIL_NOT_FOUND` | `FAIL` | **PASS (Erro detectado)** |
| **(3) Caixa/case incorreta no Windows** | `[Caixa incorreta](targetdoc.md)` vs `TargetDoc.md` | `FAIL_CASE_MISMATCH` | `FAIL` | **PASS (Erro detectado via `os.listdir`)** |
| **(4) Anchor ausente no destino** | `[Anchor ausente](TargetDoc.md#ancora-inexistente)` | `FAIL_ANCHOR_MISSING` | `FAIL` | **PASS (Erro detectado)** |
| **(5) URL externa não tratada como path local** | `[URL externa](https://example.com/TargetDoc.md)` | `PASS_EXTERNAL` | Excluída de path local | **PASS** |

---

## 4. Fase C3 — Auditoria de Links por Escopo

> Resumo consolidado salvo em: [`qa/auditoria-c-20261109/c3-summary-all-scopes-r2.json`](qa/auditoria-c-20261109/c3-summary-all-scopes-r2.json). Cada escopo possui par `.json` e `.csv` detalhado na mesma pasta.

| Escopo Auditado | Arquivos `.md` | Total de Links | Externos Excluídos | Links Locais | Locais Válidos (`PASS`) | Links p/ Destinos Movidos (`PASS`) | Falhas Novas (`FAIL_*`) | Falhas Históricas Benihime | Falhas Históricas Fora do Diff | Exit Code / Veredito | Arquivo de Evidência |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **`1-backlinks21`** | 12 | 296 | 139 | 157 | **157** | **21** | **0** | 0 | 0 | `0` (**PASS**) | [`c3-link-check-1-backlinks21-r2.json`](qa/auditoria-c-20261109/c3-link-check-1-backlinks21-r2.json) |
| **`2-historico249`** | 249 | 1947 | 194 | 1753 | **1735** | **964** | **0** | 18 | 0 | `0` (**PASS**) | [`c3-link-check-2-historico249-r2.json`](qa/auditoria-c-20261109/c3-link-check-2-historico249-r2.json) |
| **`3-adjacentes`** | 66 | 1838 | 140 | 1698 | **1698** | **1001** | **0** | 0 | 0 | `0` (**PASS**) | [`c3-link-check-3-adjacentes-r2.json`](qa/auditoria-c-20261109/c3-link-check-3-adjacentes-r2.json) |
| **`4-diff-documental`** | 314 | 3620 | 334 | 3286 | **3268** | **1965** | **0** | 18 | 0 | `0` (**PASS**) | [`c3-link-check-4-diff-documental-r2.json`](qa/auditoria-c-20261109/c3-link-check-4-diff-documental-r2.json) |
| **`5-global-repo`** | 472 | 4721 | 677 | 4044 | **3975** | **1965** | **0** | 18 | 51 | `0` (**PASS**) | [`c3-link-check-5-global-repo-r2.json`](qa/auditoria-c-20261109/c3-link-check-5-global-repo-r2.json) |

### 4.1 Relatório Separado dos 18 Links Quebrados Históricos (`Docs/poderes/historico/benihime/`)

Todas as 18 ocorrências em `Docs/poderes/` pertencem a 4 relatórios históricos de 19–20/10/2026 da Benihime e apontam para vídeos/frames locais (`qa/benihime/cycle68/`, `cycle69/`, `cycle73/`) que **nunca foram versionados no Git** (ausentes em `9f75b679`, `662239f1` e `bf500607`). Nenhuma delas foi introduzida por esta frente:

| # | Arquivo Fonte (`historico/benihime/`) | Linha | Alvo Relativo no Documento | Classificação Histórica |
| :-: | :--- | :---: | :--- | :--- |
| 1 | `Docs/poderes/historico/benihime/68-infraestrutura-qa-entrada-benihime-2026-10-19.md` | L124 | `../../qa/benihime/cycle68/validation/minecraft-continuous-final.mp4` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 2 | `Docs/poderes/historico/benihime/69-benihime-em-pe-empunhadura-audio-japones-2026-10-19.md` | L45 | `../../qa/benihime/cycle69/validation/diagnostic-bend-unavailable.png` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 3 | `Docs/poderes/historico/benihime/69-benihime-em-pe-empunhadura-audio-japones-2026-10-19.md` | L49 | `../../qa/benihime/cycle69/validation/minecraft-native-final.mp4` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 4 | `Docs/poderes/historico/benihime/70-roadmap-revisao-benihime-audio-2026-10-20.md` | L25 | `../../qa/benihime/cycle69/validation/minecraft-native-final.mp4` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 5 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L16 | `../../qa/benihime/cycle73/0344-abertura.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 6 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L17 | `../../qa/benihime/cycle73/0350-apoio.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 7 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L18 | `../../qa/benihime/cycle73/A-sheet-0.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 8 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L18 | `../../qa/benihime/cycle73/A-sheet-1.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 9 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L18 | `../../qa/benihime/cycle73/A-sheet-2.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 10 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L25 | `../../qa/benihime/cycle73/0634-camera.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 11 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L31 | `../../qa/benihime/cycle73/B-sheet-1.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 12 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L31 | `../../qa/benihime/cycle73/B-sheet-2.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 13 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L33 | `../../qa/benihime/cycle73/0624-oclusao.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 14 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L33 | `../../qa/benihime/cycle73/C-sheet-0.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 15 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L33 | `../../qa/benihime/cycle73/C-sheet-1.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 16 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L33 | `../../qa/benihime/cycle73/C-sheet-2.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 17 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L35 | `../../qa/benihime/cycle73/D-sheet-1.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |
| 18 | `Docs/poderes/historico/benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md` | L35 | `../../qa/benihime/cycle73/D-sheet-2.jpg` | Histórico conhecido (mídia Benihime out/2026 nunca comitada no Git; fora do diff de conteúdo) |

*(Nota sobre o escopo extra `5-global-repo`: Ao varrer todos os 471 arquivos `.md` do repositório inteiro, o verificador também isolou 51 links pré-existentes em 6 arquivos antigos intocados fora de `Docs/poderes/` — como caminhos absolutos `/Users/tarsopassos/...` em `Docs/game-design/00-handoff-para-outro-chat.md` e `C:/Users/Gabriel/...` em `Docs/planejamento/revisao-tecnica-mvp-2026-09-10.md` — que não pertencem a `Docs/poderes/` nem ao diff da Frente C.)*

---

## 5. Fase C4 — Reconciliação Final de Hashes (249 e 27), Diff da Frente C e Plano de Reversão

- **Evidência JSON recalculada em C4:** [`qa/auditoria-c-20261109/c4-reconciliacao-249-e-27-r2.json`](qa/auditoria-c-20261109/c4-reconciliacao-249-e-27-r2.json) e [`qa/auditoria-c-20261109/c4-git-status-final-r2.json`](qa/auditoria-c-20261109/c4-git-status-final-r2.json).

### 5.1 Reconciliação dos 249 Destinos em `Docs/poderes/historico/` e 27 Itens de `qa/antigravity-host/`

| Conjunto Auditado | Total | Coincidência com o Manifesto (`manifesto-movimentos-249.json`) | Detalhamento por Categoria |
| :--- | :---: | :---: | :--- |
| **Arquivos movidos para `Docs/poderes/historico/`** | **249** | **249 / 249 (`100%`)** em tamanho e SHA-256 | **`106` `RENAME_IDENTICO`** (`old_sha256 == new_sha256`); **`141` `AJUSTE_EDITORIAL_LINKS`** (prosa, autoria, números e licenças 100% idênticos; apenas caminhos relativos `](...)` atualizados); **`2` `SINCRONIZADO_WORKTREE_PRINCIPAL_E_LINKS`** (`roadmap-revisao-progressao-lore-2026-11-05.md` e `guia-transformacoes-modelagem-vfx-qa-2026-11-06.md`). |
| **Itens consolidados de `qa/antigravity-host/`** | **27** | **27 / 27 (`100%`)** contra o blob Git (`LF`) | **`21` `DUPLICATA_EXATA_REMOVIDA`** (mantidas em `qa/antigravity/` com `CRLF` nativo do worktree para `0` falsos positivos em `git status`); **`5` `EVIDENCIA_UNICA_TRANSFERIDA`** (imagens `.png`/`.jpg` com bytes idênticos); **`1` `EVIDENCIA_UNICA_TRANSFERIDA_RENOMEADA`** (`94-before-final-consolidation-host.md`, `6.157` bytes, `SHA-256 = 4eebb88305f9e333...`). |

### 5.2 Estado Final do Diff da Frente C (`git status --short --branch -uall`)

- **Staged:** `0`
- **Unstaged Modified (`' M'`, 17 arquivos):**
  - **5 em `Docs/poderes/`:** `00-CONTINUIDADE-CODEX.md`, `README.md`, `licencas/71-audios-fornecidos-benihime.md`, `qa/antigravity-benihime-combate/report.md`, `skills/bleach-antigravity-entrega/SKILL.md`.
  - **12 chamadores dos 21 backlinks reparados em C1:** `.agents/skills/bleach-mod-dev/SKILL.md`, `.agents/skills/bleach-model-pipeline/SKILL.md`, `Docs/README.md`, `Docs/arquitetura/01-arquitetura-geral.md`, `Docs/arquitetura/02-capability-system.md`, `Docs/arquitetura/05-sistema-habilidades.md`, `Docs/arquitetura/06-rede-sincronizacao.md`, `Docs/arquitetura/07-persistencia-nbt.md`, `Docs/arquitetura/09-eventos-forge.md`, `Docs/game-design/00-base-conhecimento-minecraft-bleach.md`, `Docs/jogador/manual-do-jogador.md`, `Docs/planejamento/plano-implementacao-mvp.md`.
- **Unstaged Deleted (`' D'`, 274 arquivos):** `247` movidos da raiz `Docs/poderes/` para `Docs/poderes/historico/` + `27` de `Docs/poderes/qa/antigravity-host/`.
- **Untracked (`'??'`, 315 arquivos, 100% dentro de `Docs/poderes/`):**
  - `249` arquivos movidos em `Docs/poderes/historico/<tema>/`;
  - `6` arquivos únicos transferidos para `Docs/poderes/qa/antigravity/`;
  - `24` documentos na raiz/`licencas/` (`11` guias canônicos/índice + `5` relatórios/manifestos da Frente C incluindo este `auditoria-documental-fechamento-c0-c4-2026-11-09.md` + `8` arquivos de 08–09/11 sincronizados de `Bleach-Modpack`);
  - `36` arquivos de auditoria/logs/snapshots e o verificador `audit_link_checker.py` em `Docs/poderes/qa/auditoria-c-20261109/`.

### 5.3 Plano de Reversão por Arquivo e por Escopo

1. **Reverter apenas os 12 arquivos chamadores externos (restaurando os 21 links ao estado `HEAD`):**
   ```powershell
   git checkout HEAD -- .agents/skills/bleach-mod-dev/SKILL.md .agents/skills/bleach-model-pipeline/SKILL.md Docs/README.md Docs/arquitetura/ Docs/game-design/00-base-conhecimento-minecraft-bleach.md Docs/jogador/manual-do-jogador.md Docs/planejamento/plano-implementacao-mvp.md
   ```
2. **Reverter um único arquivo movido de `Docs/poderes/historico/<tema>/<arquivo>.md`:**
   - Consultar o comando individual na coluna `reversal_command` de [`manifesto-movimentos-249.json`](qa/auditoria-c-20261109/manifesto-movimentos-249.json) (`Move-Item` para `RENAME_IDENTICO` ou `git checkout HEAD -- "Docs/poderes/<arquivo>.md"` + remoção da cópia em `historico/` para `AJUSTE_EDITORIAL_LINKS`).
3. **Restaurar os relatórios da rodada anterior a partir do snapshot C0:**
   - Copiar os arquivos de `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r2/` de volta para seus caminhos originais (removendo o sufixo `.snap` nos 5 `.md`).

---

## 6. Veredito dos Critérios de Aceite (C0–C4)

- **249/249 destinos preservados e reconciliados por tamanho e SHA-256:** **PASS** (`249/249` idênticos ao manifesto).
- **21 backlinks resolvidos sem ambiguidade:** **PASS** (`21/21` reparados nos 12 arquivos chamadores; `0` ambiguidades pendentes).
- **Zero novo link quebrado no escopo global declarado:** **PASS** (`0` falhas novas nos escopos `1-backlinks21`, `2-historico249`, `3-adjacentes`, `4-diff-documental` e `5-global-repo`; os 18 históricos da Benihime permanecem isolados e listados).
- **Verificador fonte reproduzível no checkout + 5 fixtures testadas:** **PASS** (`Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py`, `5/5` fixtures aprovadas em `--self-test`).
- **Nenhuma alteração fora do escopo documental declarado:** **PASS**.
