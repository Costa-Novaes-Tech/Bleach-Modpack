# Endurecimento do Checker Documental para Escopo Vazio — Rodada R3 (C0–C3)

> **Checkout:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-documentacao`  
> **Branch:** `feature/homologacao-loop-principal` | **HEAD:** `bf50060789f9360b9bd4cc2f00608a1a6842920b` | **merge-base com `Feature-Poderes-bankais`:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e`  
> **Runtime:** Python `3.13.2 (tags/v3.13.2:4f8bb39, Feb 4 2025, 15:23:48) [MSC v.1942 64 bit (AMD64)]` (`python -X utf8`)  
> **Preservação:** Nenhum relatório, manifesto ou log das rodadas R1/R2 foi sobrescrito. A versão R2 de `audit_link_checker.py` foi preservada em `Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r3/audit_link_checker.py.snap` antes da edição.

---

## 1. Fase C0 — Baseline Reproduzível e Causa Raiz do Falso PASS Vazio

- **Arquivo de evidência bruta C0 (R3):** [`qa/auditoria-c-20261109/c0-baseline-falso-pass-vazio-r3.json`](qa/auditoria-c-20261109/c0-baseline-falso-pass-vazio-r3.json)
- **Estado Git na entrada de C0:** `0` staged, `17` modified (`' M'`), `274` deleted (`' D'`), `318` untracked (`'??'`).
- **Estado Git no fechamento de R3:** `0` staged, `17` modified (`' M'`), `274` deleted (`' D'`), `336` untracked (`'??'`, com `git status -uall`). Todos os 336 arquivos não rastreados estão estritamente contidos em `Docs/poderes/` (249 em `historico/`, 6 em `qa/antigravity/`, 56 artefatos/logs em `qa/auditoria-c-20261109/` e 25 guias canônicos/manifestos/prompts em `Docs/poderes/`).
- **Reconciliação das Contagens de Untracked (315 vs 318 vs 336):**
  - R1/R2 inicial: 249 (`historico/`) + 6 (`qa/antigravity/`) + 24 (canônicos/prompts/manifestos) + 36 (logs de R2 em `qa/auditoria/`) = 315.
  - Final de R2: + 3 snapshots em `snapshot-pre-c0-r2/` = 318.
  - Rodada R3: + 2 snapshots em `snapshot-pre-c0-r3/` + 1 baseline R3 + 1 fixture R3 + 1 resumo R3 + 1 relatório R3 + 12 logs `.json`/`.csv` de escopos R3 = 336 arquivos untracked.
  - Essa progressão decorre diretamente da regra de segurança que proíbe sobrescrever logs e snapshots históricos das rodadas anteriores.
- **Reconciliação das 247 Fontes vs 249 no Histórico vs 274 Deletes:**
  - `247` arquivos rastreados no Git foram removidos da raiz de `Docs/poderes/` e consolidados em `Docs/poderes/historico/`.
  - `2` arquivos de trabalho locais criados em 08/11/2026 (`ryujin-matriz-fogo-2026-11-08.md` e `ryujin-branch-teste-mods.md`) não estavam versionados no HEAD e foram transferidos para `historico/`. Total em `Docs/poderes/historico/`: `247 + 2 = 249`.
  - `27` itens foram removidos de `Docs/poderes/qa/antigravity-host/` (21 duplicatas exatas eliminadas, 5 evidências únicas transferidas para `qa/antigravity/` e 1 relatório único estendido preservado com sufixo `-host.md`).
  - Total de deletes no Git: `247 + 27 = 274` deletes.
- **SHA-256 anterior do checker (R2):** `1ae424fdfc35d9614c32fe9917227e8c8b4132f74b9453bd2fc804f307172a34`.

### 1.1 Reprodução Exata do Defeito Antes da Correção

| Caso Reproduzido (Checker R2) | Comando Executado | Contagem MD / Links | Veredito Retornado | Exit Code |
| :--- | :--- | :---: | :---: | :---: |
| **Diretório existente sem Markdown** | `python -X utf8 Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py --paths Docs/poderes/qa/auditoria-c-20261109` | `0` `.md` / `0` links | `overall_verdict: "PASS"` | `0` (**Falso PASS**) |
| **Caminho inexistente** | `python -X utf8 Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py --paths Docs/poderes/caminho-inexistente-teste` | `0` `.md` / `0` links | `overall_verdict: "PASS"` | `0` (**Falso PASS**) |

### 1.2 Diagnóstico do Código (Causa Raiz)
1. **Descoberta silenciosa de escopo (`main()`, linhas 350–362 da versão R2):** O loop sobre `target_paths` verificava apenas `if os.path.isfile(abs_p) and abs_p.lower().endswith('.md')` e `elif os.path.isdir(abs_p)`. Quando o caminho não existia, era um arquivo de outra extensão (ex.: `.json`) ou um diretório sem arquivos `.md` (como `Docs/poderes/qa/auditoria-c-20261109`, onde os snapshots `.md` foram renomeados para `.md.snap`), a lista `md_files` permanecia vazia (`[]`) sem registrar erro de escopo.
2. **Critério de aprovação baseado apenas em `len(new_failures) == 0` (`summarize()`, linhas 288 e 378 da versão R2):** Como `overall_verdict` era calculado por `'PASS' if len(new_failures) == 0 else 'FAIL'`, qualquer execução com `0` arquivos escaneados produzia `0` falhas e encerrava com `PASS` (`exit 0`).
3. **Exclusão de arquivos fora de `Docs/poderes/`:** Na versão R2, a condição `not md_rel.startswith('Docs/poderes/')` em `scan_files()` era ampla demais caso o checker fosse invocado em fixtures fora de `Docs/poderes/`. Na versão R3, essa condição foi substituída pela lista explícita e fechada `KNOWN_UNTOUCHED_OUTSIDE_PODERES_FILES` (contendo unicamente os 6 arquivos históricos intocados fora de `Docs/poderes/`) e pela verificação exata de caixa do diretório pai mesmo fora de `REPO_ROOT`.

---

## 2. Fase C1 — Semântica de Escopo Explícita Implementada (`audit_link_checker.py` R3)

- **Arquivo atualizado:** [`Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py`](qa/auditoria-c-20261109/audit_link_checker.py) (`SHA-256 = 3a02ca7dc14e1f1b3dcbad85d855a41308f6545fec53b1fdf8a125daeb99ab6a`).
- **Mudanças implementadas (preservando operação 100% somente-leitura sobre os documentos escaneados):**
  1. **Função `discover_scope_files(root_dir, target_paths, allow_empty=False)`:**
     - Inspeciona individualmente cada caminho passado em `--paths` e registra em `scope_details` o caminho solicitado (`requested_path`), o caminho resolvido (`resolved_path`), o tipo (`FILE` ou `DIRECTORY`) e a contagem exata `markdown_files_found`.
     - Rejeita com erro explícito em `scope_errors` (e mensagem em `stderr` contendo o caminho e `markdown_files_found=0`): caminho vazio/malformado (`SCOPE_INVALID_PATH`), caminho inexistente (`SCOPE_PATH_NOT_FOUND`), sem permissão de leitura (`SCOPE_PATH_UNREADABLE`), arquivo de extensão diferente de `.md` (`SCOPE_NON_MARKDOWN_FILE`) e diretório existente com `0` arquivos `.md` (`SCOPE_EMPTY_DIRECTORY`).
  2. **Modo padrão vs Opt-in explícito `--allow-empty`:**
     - **Por padrão (sem `--allow-empty`):** Qualquer erro em `scope_errors` ou `files_scanned_count == 0` resulta em `overall_verdict = "FAIL_EMPTY_OR_INVALID_SCOPE"` e **`exit_code = 2`** (diferente de zero).
     - **Com `--allow-empty`:** Permite *apenas* diretórios existentes e legíveis que contenham `0` arquivos `.md`, emitindo aviso explícito em `stderr` e `scope_warnings` (`WARNING [--allow-empty]: ... Modo opt-in vazio ativado; não usar como aprovação de aceite sem justificativa`) e retornando `overall_verdict = "WARN_EMPTY_SCOPE"` (`exit_code = 0`). Caminhos inexistentes ou arquivos não-Markdown continuam falhando (`exit_code = 2`) mesmo com `--allow-empty`.
  3. **Eliminação de exclusão ampla:** Apenas os 6 arquivos pré-existentes intocados listados nominalmente em `KNOWN_UNTOUCHED_OUTSIDE_PODERES_FILES` recebem classificação `HISTORICAL_OUTSIDE_DIFF`, e apenas `qa/benihime/cycle(68|69|73)/` recebe `HISTORICAL_FAIL`. Qualquer outro erro de arquivo, caixa ou âncora em qualquer diretório retorna `FAIL_*` (`exit_code = 1`).

---

## 3. Fase C2 — Suite de 12 Testes Automatizados (`--self-test`) e Reexecução dos Escopos C

### 3.1 Resultado dos 12 Testes Automatizados em Diretório Temporário Exclusivo (`--self-test`)

- **Comando:** `python -X utf8 Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py --self-test --out-json Docs/poderes/qa/auditoria-c-20261109/c2-fixtures-self-test-r3.json`
- **Saída bruta salva em:** [`qa/auditoria-c-20261109/c2-fixtures-self-test-r3.json`](qa/auditoria-c-20261109/c2-fixtures-self-test-r3.json) (`exit_code = 0`, `all_12_fixture_cases_passed = true`).
- **Higiene de diretório temporário:** Criado em `C:\Users\joaop\AppData\Local\Temp\bleach_link_checker_r3_fixture_k9rk9814`, conteúdo verificado antes da remoção (`9` entradas criadas pela rodada) e removido integralmente (`cleaned_up = true`).

| # | Caso de Teste (`--self-test` R3) | Comportamento Verificado | Exit Code Subteste | Resultado |
| :-: | :--- | :--- | :---: | :---: |
| 1 | `case_01_empty_dir_fails_by_default` | Diretório existente com `0` `.md` falha por padrão com `FAIL_EMPTY_OR_INVALID_SCOPE` e imprime caminho + `markdown_files_found=0` | `2` | **PASS** |
| 2 | `case_02_allow_empty_warns_and_exits_0` | Mesmo diretório vazio com `--allow-empty` emite `WARNING [--allow-empty]` e retorna `WARN_EMPTY_SCOPE` | `0` | **PASS** |
| 3 | `case_03_nonexistent_path_fails` | Caminho inexistente falha com `SCOPE_PATH_NOT_FOUND` mesmo quando `--allow-empty` está presente | `2` | **PASS** |
| 4 | `case_04_non_markdown_extension_fails` | Arquivo `.json` passado em `--paths` falha com `SCOPE_NON_MARKDOWN_FILE` | `2` | **PASS** |
| 5 | `case_05_malformed_cli_argument_fails` | Argumento CLI malformado (`--opcaoinexistente`) encerra com erro de parsing | `2` | **PASS** |
| 6 | `case_05b_empty_selection_args_fails` | Seleção vazia com flag `--paths` sem argumentos falha com `SCOPE_EMPTY_ARGS` | `2` | **PASS** |
| 7 | `case_05c_empty_string_path_fails` | Caminho vazio (`--paths ""`) falha com `SCOPE_INVALID_PATH` | `2` | **PASS** |
| 8 | `case_06_positive_directory_passes` | Diretório com `2` arquivos `.md` e links válidos retorna `PASS` | `0` | **PASS** |
| 9 | `case_07_single_markdown_file_passes` | Arquivo `.md` único válido retorna `PASS` (`files_scanned_count = 1`) | `0` | **PASS** |
| 10 | `case_08_valid_link_PASS` | Link relativo válido com âncora `#seção-válida` retorna `PASS` | `0` | **PASS** |
| 11 | `case_09_missing_target_file_FAIL` | Link para arquivo inexistente `NaoExiste.md` falha com `FAIL_NOT_FOUND` | `1` | **PASS** |
| 12 | `case_10_wrong_case_FAIL_on_windows` | Link `targetdoc.md` contra `TargetDoc.md` falha no Windows com `FAIL_CASE_MISMATCH` | `1` | **PASS** |
| 13 | `case_11_missing_anchor_FAIL` | Link `TargetDoc.md#ancora-inexistente` falha com `FAIL_ANCHOR_MISSING` | `1` | **PASS** |
| 14 | `case_12_external_url_PASS_EXTERNAL` | URL `https://example.com/TargetDoc.md` é classificada como `PASS_EXTERNAL` | `0` | **PASS** |

### 3.2 Reexecução dos Escopos Reais da Frente C + Casos de Escopo Vazio no Checkout (R3)

> Resumo consolidado salvo em: [`qa/auditoria-c-20261109/c2-summary-all-scopes-r3.json`](qa/auditoria-c-20261109/c2-summary-all-scopes-r3.json). Cada escopo gerou par `c2-link-check-<escopo>-r3.json` e `.csv` sem sobrescrever os arquivos `*-r2.*`.

| Escopo Executado (R3) | Arquivos `.md` | Total de Links | Externos Excluídos | Links Locais | Locais Válidos (`PASS`) | Links p/ Destinos Movidos (`PASS`) | Falhas Novas (`FAIL_*`) | Erros de Escopo | Históricos Benihime (18) | Históricos Fora do Diff (51) | Exit Code | Veredito | JSON Bruto |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **`1-backlinks21`** | 12 | 296 | 139 | 157 | **157** | **21** | **0** | **0** | 0 | 0 | `0` | **`PASS`** | [`c2-link-check-1-backlinks21-r3.json`](qa/auditoria-c-20261109/c2-link-check-1-backlinks21-r3.json) |
| **`2-historico249`** | 249 | 1947 | 194 | 1753 | **1735** | **964** | **0** | **0** | 18 | 0 | `0` | **`PASS`** | [`c2-link-check-2-historico249-r3.json`](qa/auditoria-c-20261109/c2-link-check-2-historico249-r3.json) |
| **`3-adjacentes`** | 66 | 1838 | 140 | 1698 | **1698** | **1001** | **0** | **0** | 0 | 0 | `0` | **`PASS`** | [`c2-link-check-3-adjacentes-r3.json`](qa/auditoria-c-20261109/c2-link-check-3-adjacentes-r3.json) |
| **`4-diff-documental`** | 314 | 3620 | 334 | 3286 | **3268** | **1965** | **0** | **0** | 18 | 0 | `0` | **`PASS`** | [`c2-link-check-4-diff-documental-r3.json`](qa/auditoria-c-20261109/c2-link-check-4-diff-documental-r3.json) |
| **`5-global-repo`** | 472 | 4721 | 677 | 4044 | **3975** | **1965** | **0** | **0** | 18 | 51 | `0` | **`PASS`** | [`c2-link-check-5-global-repo-r3.json`](qa/auditoria-c-20261109/c2-link-check-5-global-repo-r3.json) |
| **`6-negativo-escopo-vazio-default`** | 0 | 0 | 0 | 0 | **0** | **0** | **0** | **1** | 0 | 0 | `2` | **`FAIL_EMPTY_OR_INVALID_SCOPE`** | [`c2-link-check-6-negativo-escopo-vazio-default-r3.json`](qa/auditoria-c-20261109/c2-link-check-6-negativo-escopo-vazio-default-r3.json) |
| **`7-optin-escopo-vazio-allow-empty`** | 0 | 0 | 0 | 0 | **0** | **0** | **0** | **0** | 0 | 0 | `0` | **`WARN_EMPTY_SCOPE`** | [`c2-link-check-7-optin-escopo-vazio-allow-empty-r3.json`](qa/auditoria-c-20261109/c2-link-check-7-optin-escopo-vazio-allow-empty-r3.json) |

*(Observação: Em `3-adjacentes`, `4-diff-documental` e `5-global-repo`, a contagem de arquivos `.md` subiu em +1 em relação à primeira execução de R2 porque o relatório `auditoria-documental-fechamento-c0-c4-2026-11-09.md` criado no fechamento de R2 passou a integrar a raiz de `Docs/poderes/` e teve seus 57 links internos validados com `0` falhas.)*

---

## 4. Fase C3 — Limites, Preservação e Procedimento de Rollback por Arquivo

1. **Limites Declarados:**
   - O verificador valida existência física, case sensitivity em sistemas de arquivos case-insensitive (via `os.listdir`), âncoras de cabeçalhos Markdown (`#slug`) e fragmentos de linhas de código (`#L10-L20`). Ele não realiza requisições de rede para URLs externas (`http/https`), que são contabilizadas separadamente em `external_links_excluded_count` (`PASS_EXTERNAL`).
   - As **18 referências históricas** em `Docs/poderes/historico/benihime/` (ciclos 68, 69 e 73 de out/2026) e as **51 referências pré-existentes** nos 6 arquivos antigos não editados fora de `Docs/poderes/` permanecem explicitamente discriminadas nos JSONs/CSVs e não são mascaradas como links válidos.
2. **Plano de Rollback por Arquivo desta Rodada (R3):**
   - **Reverter `audit_link_checker.py` para a versão R2:**
     ```powershell
     Copy-Item -LiteralPath "Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r3/audit_link_checker.py.snap" -Destination "Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py" -Force
     ```
   - **Remover apenas os artefatos e logs gerados nesta rodada R3:**
     ```powershell
     Remove-Item -LiteralPath "Docs/poderes/auditoria-documental-checker-escopo-vazio-r3-2026-11-09.md", "Docs/poderes/qa/auditoria-c-20261109/c0-baseline-falso-pass-vazio-r3.json", "Docs/poderes/qa/auditoria-c-20261109/c2-fixtures-self-test-r3.json", "Docs/poderes/qa/auditoria-c-20261109/c2-summary-all-scopes-r3.json" -Force
     Remove-Item -Path "Docs/poderes/qa/auditoria-c-20261109/c2-link-check-*-r3.*" -Force
     Remove-Item -LiteralPath "Docs/poderes/qa/auditoria-c-20261109/snapshot-pre-c0-r3" -Recurse -Force
     ```
