# Auditoria e Revisão Técnica do Commit 7e9f3325 — Frente Antigravity C

> **Data:** 10 de novembro de 2026  
> **Checkout Auditado:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-documentacao`  
> **Branch:** `feature/homologacao-loop-principal`  
> **Commit Auditado:** `7e9f3325304dedc2a83642880981a57abe3e906c`  
> **Commit Pai (Baseline):** `bf50060789f9360b9bd4cc2f00608a1a6842920b`  
> **Merge-base com `Feature-Poderes-bankais`:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e`  
> **Mensagem do Commit:** `docs(poderes): consolidacao documental, hardening do checker e auditoria C`  

---

## 1. Objetivo da Revisão Read-Only

Esta auditoria consolida a validação técnica pós-commit do endurecimento de `audit_link_checker.py` e da reestruturação documental da Frente C. O objetivo é fornecer uma análise transparente, verificável e matematicamente reconciliada para a revisão humana que precede qualquer deliberação sobre integração com o branch de desenvolvimento (`Feature-Poderes-bankais`).

---

## 2. Inspeção Técnica do Verificador Endurecido (`audit_link_checker.py`)

O código commitado em `Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py` opera exclusivamente via biblioteca padrão do Python em modo estritamente somente-leitura.

### 2.1 Causa Raiz do Defeito Histórico
Nas versões R1 e R2, o verificador filtrava caminhos sem validar a presença de arquivos Markdown antecipadamente. Ao receber um diretório sem arquivos `.md` (ou caminho inexistente), a lista interna de arquivos resultava em `md_files = []` e a lista de links em `records = []`. A condição de avaliação final `if len(new_failures) == 0: verdict = 'PASS'` avaliava como verdadeira por vacuidade, retornando código de saída `0` e falso `PASS`.

### 2.2 Arquitetura de Correção Implementada no Commit
1. **Descoberta Antecipada de Escopo (`discover_scope_files`):**
   - Inspeciona cada argumento fornecido em `--paths`.
   - Gera diagnósticos claros registrando `requested_path`, `resolved_path`, tipo (`FILE` ou `DIRECTORY`) e contagem exata `markdown_files_found`.
   - Identifica falhas específicas:
     - `SCOPE_PATH_NOT_FOUND`: caminho inexistente em disco.
     - `SCOPE_PATH_UNREADABLE`: falha de permissão de leitura.
     - `SCOPE_NON_MARKDOWN_FILE`: arquivo de extensão diferente de `.md`.
     - `SCOPE_EMPTY_DIRECTORY`: diretório sem arquivos `.md` (`markdown_files_found=0`).
     - `SCOPE_EMPTY_ARGS`: flag `--paths` informada sem argumentos.
     - `SCOPE_INVALID_PATH`: caminho vazio (`""`) ou malformado.
2. **Falha Mandatória por Padrão (`exit 2`):**
   - Qualquer ocorrência em `scope_errors` força `overall_verdict = FAIL_EMPTY_OR_INVALID_SCOPE` e encerra o processo com código de saída `2`.
3. **Opt-in Restrito `--allow-empty` (`exit 0` com aviso):**
   - Apenas diretórios existentes com `markdown_files_found=0` são tolerados sob esta flag.
   - Emite obrigatoriamente aviso em `stderr` (`WARNING [--allow-empty]: ...`) e atribui `overall_verdict = WARN_EMPTY_SCOPE`.
   - Caminhos inexistentes e extensões inválidas continuam falhando com `exit 2` mesmo com a flag presente.
   - A flag é proibida como critério de aceite em portões formais de homologação.
4. **Isolamento de Falhas Históricas sem Exclusão Ampla:**
   - A tolerância a referências externas ao diff documental foi restrita à lista exata e fechada `KNOWN_UNTOUCHED_OUTSIDE_PODERES_FILES` (6 arquivos antigos do GDD/planejamento). Qualquer outro arquivo que contenha links quebrados no repositório é classificado como falha real (`FAIL_*`).

---

## 3. Matriz de Fixtures Automatizadas (`--self-test`)

Evidência bruta: [`qa/auditoria-c-20261109/c2-fixtures-self-test-r3.json`](qa/auditoria-c-20261109/c2-fixtures-self-test-r3.json).

| # | ID do Teste | Condição Avaliada | Exit Code Esperado / Obtido | Veredito Retornado | Diagnóstico Verificado | Status |
| :-: | :--- | :--- | :---: | :---: | :--- | :---: |
| 1 | `case_01_empty_dir_fails_by_default` | Diretório sem `.md` sem flag | `2` / `2` | `FAIL_EMPTY_OR_INVALID_SCOPE` | `ERROR: Escopo vazio ... (markdown_files_found=0)` | **PASS** |
| 2 | `case_02_allow_empty_warns_and_exits_0` | Diretório sem `.md` com `--allow-empty` | `0` / `0` | `WARN_EMPTY_SCOPE` | `WARNING [--allow-empty]: ... (markdown_files_found=0)` | **PASS** |
| 3 | `case_03_nonexistent_path_fails` | Caminho inexistente com `--allow-empty` | `2` / `2` | `FAIL_EMPTY_OR_INVALID_SCOPE` | `SCOPE_PATH_NOT_FOUND (markdown_files_found=0)` | **PASS** |
| 4 | `case_04_non_markdown_extension_fails` | Arquivo `.json` em `--paths` | `2` / `2` | `FAIL_EMPTY_OR_INVALID_SCOPE` | `SCOPE_NON_MARKDOWN_FILE (markdown_files_found=0)` | **PASS** |
| 5 | `case_05_malformed_cli_argument_fails` | Flag desconhecida `--opcaoinexistente` | `2` / `2` | Falha parsing CLI | Erro em stderr do argparse | **PASS** |
| 6 | `case_05b_empty_selection_args_fails` | `--paths` sem argumentos | `2` / `2` | `FAIL_EMPTY_OR_INVALID_SCOPE` | `SCOPE_EMPTY_ARGS (markdown_files_found=0)` | **PASS** |
| 7 | `case_05c_empty_string_path_fails` | `--paths ""` | `2` / `2` | `FAIL_EMPTY_OR_INVALID_SCOPE` | `SCOPE_INVALID_PATH (markdown_files_found=0)` | **PASS** |
| 8 | `case_06_positive_directory_passes` | Pasta com 2 `.md` e links válidos | `0` / `0` | `PASS` | `files_scanned_count=2, valid_local_links=1` | **PASS** |
| 9 | `case_07_single_markdown_file_passes` | Arquivo `.md` único válido | `0` / `0` | `PASS` | `files_scanned_count=1, exit 0` | **PASS** |
| 10 | `case_08_valid_link_PASS` | Link local com âncora `#seção-válida` | `0` / `0` | `PASS` | Validação de arquivo e âncora | **PASS** |
| 11 | `case_09_missing_target_file_FAIL` | Link para arquivo ausente | `1` / `1` | `FAIL` | `status: FAIL_NOT_FOUND` | **PASS** |
| 12 | `case_10_wrong_case_FAIL_on_windows` | Caixa trocada (`targetdoc.md`) | `1` / `1` | `FAIL` | `CASE_MISMATCH(targetdoc.md vs TargetDoc.md)` | **PASS** |
| 13 | `case_11_missing_anchor_FAIL` | Âncora ausente `#ancora-inexistente` | `1` / `1` | `FAIL` | `status: FAIL_ANCHOR_MISSING` | **PASS** |
| 14 | `case_12_external_url_PASS_EXTERNAL` | `https://example.com/TargetDoc.md` | `0` / `0` | `PASS` | `status: PASS_EXTERNAL` | **PASS** |

*Resultado do self-test:* **14/14 PASS**. Higiene do diretório temporário confirmada (`cleaned_up: true`).

---

## 4. Auditoria dos Escopos Substantivos e Casos de Controle

Evidência bruta consolidada: [`qa/auditoria-c-20261109/c2-summary-all-scopes-r3.json`](qa/auditoria-c-20261109/c2-summary-all-scopes-r3.json).

| Escopo Auditado | Arquivos `.md` | Total Links | Externos Excluídos | Links Locais | Locais Válidos | Links p/ Movidos | Falhas Novas | Falhas Históricas | Exit Code | Veredito |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`1-backlinks21`** | 12 | 296 | 139 | 157 | **157** | **21** | **0** | 0 | `0` | **PASS** |
| **`2-historico249`** | 249 | 1.947 | 194 | 1.753 | **1.735** | **964** | **0** | 18 (Benihime) | `0` | **PASS** |
| **`3-adjacentes`** | 29 | 788 | 139 | 649 | **649** | **414** | **0** | 0 | `0` | **PASS** |
| **`4-diff-documental`** | 315 | 3.631 | 334 | 3.297 | **3.279** | **1.965** | **0** | 18 (Benihime) | `0` | **PASS** |
| **`5-global-repo`** | 472 | 4.732 | 677 | 4.055 | **3.986** | **1.965** | **0** | 18 (Benihime) + 51 (Fora) | `0` | **PASS** |
| **`6-negativo-escopo-vazio-default`** | 0 | 0 | 0 | 0 | **0** | **0** | **0** | 0 | `2` | **FAIL_EMPTY_OR_INVALID_SCOPE** |
| **`7-optin-escopo-vazio-allow-empty`** | 0 | 0 | 0 | 0 | **0** | **0** | **0** | 0 | `0` | **WARN_EMPTY_SCOPE** |

---

## 5. Reconciliação Matemática do Diff do Commit `7e9f3325`

### 5.1 Deletes e Fontes Históricas
- **Fontes rastreadas no Git deletadas da raiz de `Docs/poderes/`:** `247` arquivos.
- **Fontes locais não versionadas movidas para o histórico:** `2` arquivos (`ryujin-matriz-fogo-2026-11-08.md` e `ryujin-branch-teste-mods.md`).
- **Total no diretório consolidado `Docs/poderes/historico/`:** $247 + 2 = 249$ arquivos.
- **Deletes em `Docs/poderes/qa/antigravity-host/`:** `27` itens.
- **Total de deletes registrados na linhagem do commit:** $247 + 27 = 274$ arquivos deletados.

### 5.2 Consolidação dos 27 Itens de QA Host
- **21 Duplicatas Exatas Excluídas:** Hashes SHA-256 e tamanhos 100% idênticos aos relatórios já versionados em `tools/qa/`.
- **5 Evidências Únicas Transferidas para `Docs/poderes/qa/antigravity/`:**
  - `hyorinmaru-runtime-sample.png`
  - `mcp-native-agent-calls.jpg`
  - `mcp-ready-44-tools.jpg`
  - `minecraft-runtime-mcp-first-launch.jpg`
  - `minecraft-runtime-mcp-world.jpg`
- **1 Relatório Único Estendido Preservado:** Versão com 127 linhas preservada sob o nome [`qa/antigravity/94-before-final-consolidation-host.md`](qa/antigravity/94-before-final-consolidation-host.md).
- **Total:** $21 + 5 + 1 = 27$ itens.

### 5.3 Reconciliação das Contagens de Arquivos Untracked Pré-Commit (315 → 318 → 336)
A variação das contagens antes do commit decorre estritamente da geração progressiva de logs e snapshots de segurança sem sobrescrita:
1. **Entrada R1/R2 (315 untracked):** 249 (`historico/`) + 6 (`qa/antigravity/`) + 24 (canônicos/prompts/manifestos) + 36 (logs da rodada R2 em `qa/auditoria-c-20261109/`).
2. **Fechamento R2 (318 untracked):** Inclusão de 3 snapshots em `snapshot-pre-c0-r2/` ($315 + 3 = 318$).
3. **Fechamento R3 Pré-Commit (336 untracked):** Inclusão de 2 snapshots pré-R3 + baseline bruto + fixture test + resumo R3 + relatório R3 + 12 logs JSON/CSV dos escopos de R3 ($318 + 18 = 336$). Todos os 336 arquivos encontravam-se exclusivamente sob `Docs/poderes/`.
4. **Pós-Commit:** Todos os 336 arquivos foram incorporados ao commit `7e9f3325`. O working tree encontra-se completamente limpo (`0` untracked, `0` unstaged).

### 5.4 Integridade SHA-256 dos 249 Arquivos Movidos
Validação física dos 249 destinos contra [`manifesto-movimentos-249.json`](qa/auditoria-c-20261109/manifesto-movimentos-249.json):
- Correspondência de hash em disco: **249/249 (100%)**.
- `RENAME_IDENTICO`: **106** arquivos (conteúdo e hash idênticos à raiz anterior).
- `AJUSTE_EDITORIAL_LINKS`: **141** arquivos (prosa 100% idêntica; apenas ajuste técnico na profundidade de caminhos relativos `../` para manter links válidos após a alteração de diretório).
- `SINCRONIZADO_WORKTREE_PRINCIPAL_E_LINKS`: **2** arquivos.

---

## 6. Discriminação de Falhas Históricas Pré-Existentes

1. **18 Referências Benihime (`Docs/poderes/historico/benihime/`):**
   - Links relativos criados nos ciclos 68, 69 e 73 de outubro/2026 apontando para mídias locais não versionadas no Git (`qa/benihime/cycle{68,69,73}/`).
   - Mantidas intocadas para respeitar a integridade histórica dos relatórios originais.
2. **51 Referências Fora do Diff (`Docs/game-design/` e `Docs/planejamento/`):**
   - Links pré-existentes identificados no conjunto estrito de 6 arquivos históricos externos (`KNOWN_UNTOUCHED_OUTSIDE_PODERES_FILES`).
3. **0 Falhas Novas:**
   - Nenhum link quebrado foi introduzido em nenhum dos 315 arquivos do diff documental.

---

## 7. Quadro de Classificação Final da Rodada

| Componente Auditado | Critério de Aprovação | Evidência Bruta | Veredito |
| :--- | :--- | :--- | :---: |
| **Hardening do Checker** | Falha padrão exit 2 em escopo vazio; opt-in explícito; 14 fixtures aprovadas | [`c2-fixtures-self-test-r3.json`](qa/auditoria-c-20261109/c2-fixtures-self-test-r3.json) | **PASS** |
| **Backlinks Reparados** | 21 referências legadas sanadas em 12 arquivos chamadores externos | [`c2-link-check-1-backlinks21-r3.json`](qa/auditoria-c-20261109/c2-link-check-1-backlinks21-r3.json) | **PASS** |
| **Integridade dos 249 Destinos** | 100% dos hashes conferidos contra o manifesto; sem perda de prosa | [`manifesto-movimentos-249.json`](qa/auditoria-c-20261109/manifesto-movimentos-249.json) | **PASS** |
| **Consolidação de QA Host** | 21 duplicatas eliminadas; 5 dados únicos e 1 relatório estendido preservados | [`manifesto-duplicatas-qa-host-27.json`](qa/auditoria-c-20261109/manifesto-duplicatas-qa-host-27.json) | **PASS** |
| **Verificação Global de Links** | 4.732 links varridos no repositório; 0 falhas novas | [`c2-link-check-5-global-repo-r3.json`](qa/auditoria-c-20261109/c2-link-check-5-global-repo-r3.json) | **PASS** |
| **Incorporação a Outras Branches** | Merge ou cherry-pick para `Feature-Poderes-bankais` ou `main` | Não realizado; pendente de autorização humana | **PENDENTE** |
| **Limpeza Física Adicional** | Remoção de backups ou branches legadas | Não realizado; pendente de autorização humana | **PENDENTE** |
