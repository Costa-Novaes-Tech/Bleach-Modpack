# Antigravity C — revisão do checker e pacote documental

## Objetivo

Fechar revisão técnica do hardening de `audit_link_checker.py` e preparar evidências documentais legíveis para uma revisão humana. A etapa de arquivamento/movimentação já ocorreu na worktree C; **não iniciar limpeza, nova movimentação ou remoção**. A incorporação fica condicionada a revisão explícita.

## Estado relatado e risco

- **Atualização commitada:** branch `feature/homologacao-loop-principal`, commit `7e9f3325304dedc2a83642880981a57abe3e906c` (`docs(poderes): consolidacao documental, hardening do checker e auditoria C`). A referência Git local aponta para ele. As fixtures e escopos R3 estão reportados concluídos; não refaça o arquivamento.
- Worktree: `Bleach-Modpack-documentacao`, branch `feature/homologacao-loop-principal`, HEAD reportada `bf50060789f9360b9bd4cc2f00608a1a6842920b`.
- O commit incorpora a correção do falso PASS, relatório de auditoria e consolidação. O retorno final relata 14/14 fixtures e 5/5 escopos reais; contagens de status pré-commit são históricas e devem ser conferidas no commit, sem tentar reconstituir o working tree antigo.
- O defeito do checker é real: escopo sem Markdown pode gerar `records=[]` e `PASS` por vacuidade. Isso não invalida automaticamente as auditorias com escopo substantivo.
- A extensão documental é ampla. O gate é revisão de diff/linhagem; não basta checker passar.

## Próxima etapa — revisão read-only do commit

1. Antes de qualquer edição, reconfirme caminho, branch, HEAD, status e diff do commit. Preserve todos os arquivos. Sem reset/clean/stash, novos deletes ou moves.
2. O retorno posterior detalha 14/14 fixtures, 5/5 escopos substantivos, escopo vazio `exit 2` e `--allow-empty` explícito com warning; audite os JSON/logs e o checker commitado por leitura e reexecute somente caso artefato ausente ou incongruência concreta.
3. Faça review read-only do diff documental incluído no commit, reconciliando o inventário Git efetivo, as fontes preservadas em `historico/`, os itens QA e backlinks. O relatório mais novo cita 336 untracked antes do commit e 249 fontes históricas; não misture essas contagens com snapshots anteriores de 318/315. Não faça nova movimentação, exclusão ou arquivamento.
4. Se encontrar defeito verificável, limite correção ao escopo autorizado (checker/referência nova), preserve baseline e evidência. Registre testes focais e escopos que precisaram ser repetidos, sem refazer toda a auditoria por rotina.

## Saída

Forneça revisão do commit, matriz/evidências R3, reconciliação das contagens e tabela de proveniência, separando `PASS/FALHOU/PENDENTE`. O checker pode seguir para code review. O arquivo/arquivo documental consolidado está commitado, mas integração com outras branches e limpeza adicional continuam pendentes de revisão e autorização.

## Commit ao concluir a tarefa

Ao concluir esta rodada e antes do retorno final, faça commit local **somente** na branch C confirmada no preflight. Não faça commit se a branch estiver diferente, detached, ou se não conseguir separar com segurança os arquivos desta tarefa dos arquivos preexistentes/de outras frentes: nesse caso, pare e reporte os caminhos bloqueadores. Faça stage explícito apenas dos arquivos desta tarefa; revise `git diff --cached` arquivo a arquivo; nunca use `git add -A` ou `git add .`. Rode as validações pertinentes antes do commit, registre qualquer falha não resolvida, e não apresente tarefa incompleta como concluída. Após commitar, registre branch, hash completo do commit, mensagem, `git show --stat` e `git status --short --branch`. Commit é local; sem push, merge, rebase, cherry-pick ou limpeza de worktree.
