# Auditoria Documental de Docs/poderes — Simulação, Execução e Separação das Entregas (a), (b) e (c)

> **Frente Antigravity C — Fase Corretiva de Arquivamento e Rastreabilidade Documental (09/11/2026)**
> **Checkout:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-documentacao`
> **Branch:** `feature/homologacao-loop-principal` | **HEAD:** `bf50060789f9360b9bd4cc2f00608a1a6842920b` | **merge-base com `Feature-Poderes-bankais`:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e`
> **Autoridade de Produto:** O GDD (`Docs/game-design/`) detém autoridade exclusiva de produto. Relatos de QA e propostas permanecem rotulados como tais.

---

## 1. Separação Formal das Três Entregas — Fase Corretiva 5

Para permitir aprovação independente ou reversão seletiva sem perda de rastreabilidade, o trabalho em `Docs/poderes/` está formalmente separado em três entregas com manifestos próprios:

### Entrega (a) — Índice e Guias Canônicos Revisados (Preservando 100% dos Originais)
Arquivos novos/atualizados na raiz de `Docs/poderes/` que consolidam regras vigentes apontando às fontes primárias e ao GDD (`M05–M08`, `M11`, `M13`):
- [`README.md`](README.md) — Portal de entrada curto atualizado
- [`00-INDICE-CANONICO.md`](00-INDICE-CANONICO.md) — Índice mestre e mapa de navegação por área
- [`00-CANON-GOVERNANCA-E-CONTINUIDADE.md`](00-CANON-GOVERNANCA-E-CONTINUIDADE.md) — Governança multi-frente, branches e pontes GDD
- [`01-CANON-RYUJIN-JAKKA.md`](01-CANON-RYUJIN-JAKKA.md) — Ryūjin Jakka / Zanka no Tachi (v14e/v16, matriz de fogo, separando fatos de propostas)
- [`02-CANON-SENBONZAKURA-HAKUTEIKEN.md`](02-CANON-SENBONZAKURA-HAKUTEIKEN.md) — Senbonzakura, Hakuteiken v3, Better Combat nativo (sucessor do ciclo 114) e Garden Prison (21 HP)
- [`03-CANON-QUINCY-ISHIDA.md`](03-CANON-QUINCY-ISHIDA.md) — Kit Quincy (Kojaku, Vollständig, pranchas 05/11 e isolamento NBT)
- [`04-CANON-HYORINMARU.md`](04-CANON-HYORINMARU.md) — Daiguren Hyōrinmaru, hidra articulada e clima
- [`05-CANON-BENIHIME.md`](05-CANON-BENIHIME.md) — Kannonbiraki Benihime Aratame e Hadō 91
- [`06-CANON-NOZARASHI-E-COMBATE.md`](06-CANON-NOZARASHI-E-COMBATE.md) — Nozarashi (100% intacta), Stamina e Better Combat
- [`07-CANON-CAMPANHAS-E-PERSISTENCIA.md`](07-CANON-CAMPANHAS-E-PERSISTENCIA.md) — Persistência P0 (distinguindo prova automatizada de homologação pendente em 2 servidores Forge) e propostas P1/P2 (`M05–M08`, `M11`, `M13`)
- [`08-CANON-METODO-QA-E-VISUAL.md`](08-CANON-METODO-QA-E-VISUAL.md) — Metodologia de bancada visual, shaders e verificação de mídia
- [`licencas/01-CANON-LICENCAS-E-TERCEIROS.md`](licencas/01-CANON-LICENCAS-E-TERCEIROS.md) — Regime GPL-3.0, voz Mei CC-BY 3.0 e dossiê Ivan/XERJ (preferência GPL-3.0, escopo/atribuição em aberto, sem MIT, envio de e-mail não confirmado; fonte original preservada na raiz em [`continuidade-quincy-senbon-xerj-2026-10-31.md`](continuidade-quincy-senbon-xerj-2026-10-31.md))

### Entrega (b) — Proposta e Manifesto de Movimentos Físicos para `Docs/poderes/historico/` (249 Arquivos)
- **Manifesto completo e tabela item a item:** [`auditoria-documental-manifesto-movimentos.md`](auditoria-documental-manifesto-movimentos.md) e [`qa/auditoria-c-20261109/manifesto-movimentos-249.json`](qa/auditoria-c-20261109/manifesto-movimentos-249.json).
- **Composição exata dos 249 arquivos movidos:**
  - **247** arquivos rastreados em `HEAD` (`bf500607`) + **2** arquivos não rastreados copiados de `Bleach-Modpack-teste-mods` (`ryujin-branch-teste-mods.md` e `ryujin-matriz-fogo-2026-11-08.md`).
  - **106 `RENAME_IDENTICO`:** Hash SHA-256 bruto 100% idêntico (`old_sha256 == new_sha256`).
  - **141 `AJUSTE_EDITORIAL_LINKS`:** Prosa, decisões, números e licenças 100% idênticos; apenas caminhos relativos `](...)` ajustados para a subpasta `historico/<tema>/`.
  - **2 `SINCRONIZADO_WORKTREE_PRINCIPAL_E_LINKS`:** `roadmap-revisao-progressao-lore-2026-11-05.md` e `guia-transformacoes-modelagem-vfx-qa-2026-11-06.md` sincronizados com as notas de 08–09/11 do checkout principal (`Bleach-Modpack`) + ajuste de links relativos.

| Subpasta Destino em `Docs/poderes/historico/` | Arquivos Movidos | Guia Canônico Correspondente |
| :--- | :---: | :--- |
| `Docs/poderes/historico/ryujin/` | **49** | [`01-CANON-RYUJIN-JAKKA.md`](01-CANON-RYUJIN-JAKKA.md) |
| `Docs/poderes/historico/senbonzakura/` | **41** | [`02-CANON-SENBONZAKURA-HAKUTEIKEN.md`](02-CANON-SENBONZAKURA-HAKUTEIKEN.md) |
| `Docs/poderes/historico/orquestracao/` | **39** | [`00-CANON-GOVERNANCA-E-CONTINUIDADE.md`](00-CANON-GOVERNANCA-E-CONTINUIDADE.md) |
| `Docs/poderes/historico/prompts-encerrados/` | **35** | [`00-CANON-GOVERNANCA-E-CONTINUIDADE.md`](00-CANON-GOVERNANCA-E-CONTINUIDADE.md) |
| `Docs/poderes/historico/hyorinmaru/` | **27** | [`04-CANON-HYORINMARU.md`](04-CANON-HYORINMARU.md) |
| `Docs/poderes/historico/benihime/` | **21** | [`05-CANON-BENIHIME.md`](05-CANON-BENIHIME.md) |
| `Docs/poderes/historico/combate/` | **20** | [`06-CANON-NOZARASHI-E-COMBATE.md`](06-CANON-NOZARASHI-E-COMBATE.md) |
| `Docs/poderes/historico/qa-stack/` | **10** | [`08-CANON-METODO-QA-E-VISUAL.md`](08-CANON-METODO-QA-E-VISUAL.md) |
| `Docs/poderes/historico/quincy/` | **4** | [`03-CANON-QUINCY-ISHIDA.md`](03-CANON-QUINCY-ISHIDA.md) |
| `Docs/poderes/historico/persistencia/` | **3** | [`07-CANON-CAMPANHAS-E-PERSISTENCIA.md`](07-CANON-CAMPANHAS-E-PERSISTENCIA.md) |
| **TOTAL MOVIDO PARA `historico/`** | **249** | — |

### Entrega (c) — Proposta e Manifesto de Duplicatas e Evidências de `qa/antigravity-host/` (27 Arquivos)
- **Manifesto completo e tabela item a item:** Seção 3 de [`auditoria-documental-manifesto-movimentos.md`](auditoria-documental-manifesto-movimentos.md) e [`qa/auditoria-c-20261109/manifesto-duplicatas-qa-host-27.json`](qa/auditoria-c-20261109/manifesto-duplicatas-qa-host-27.json).
- **Composição exata dos 27 arquivos de `Docs/poderes/qa/antigravity-host/` (`27/27` com SHA-256 bruto idêntico no destino):**
  - **21 `DUPLICATA_EXATA_REMOVIDA`:** Cópias byte a byte idênticas já existentes e preservadas em `Docs/poderes/qa/antigravity/` (incluindo `runtime-mcp/2026-10-22T17-57-02-533Z-ClientQa.json` e `.log`).
  - **5 `EVIDENCIA_UNICA_TRANSFERIDA`:** Imagens únicas transferidas intactas para `Docs/poderes/qa/antigravity/` (`hyorinmaru-runtime-sample.png`, `mcp-native-agent-calls.jpg`, `mcp-ready-44-tools.jpg`, `minecraft-runtime-mcp-first-launch.jpg`, `minecraft-runtime-mcp-world.jpg`).
  - **1 `EVIDENCIA_UNICA_TRANSFERIDA_RENOMEADA`:** `94-before-final-consolidation.md` transferido intacto (`6.157` bytes, `127` linhas, `SHA-256 = 4eebb88305f9e333...`) para [`qa/antigravity/94-before-final-consolidation-host.md`](qa/antigravity/94-before-final-consolidation-host.md), preservando a seção única `## Resultados da preparação` ao lado da versão de 101 linhas já presente em `qa/antigravity/94-before-final-consolidation.md`.
