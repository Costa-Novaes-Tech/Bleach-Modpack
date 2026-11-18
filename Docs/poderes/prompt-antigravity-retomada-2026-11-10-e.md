# Antigravity E — consolidar evidências de Shunpo e manter mentor como piloto

## Objetivo

Revisar a implementação server-authoritative de Shunpo e fechar a cadeia dos testes recém-adicionados. Separar o gate técnico de movimento da entrega de mentor, cuja entidade, GUI e prática rastreada ainda não existem. Não alterar preço/decisões P0 nem expandir automaticamente escopo de produto.

## Evidência local conferida

- **Atualização commitada:** branch `antigravity_maestria_mentor_shunpo`, commit `4a1eaa16db4141aa223f94f71e4dcf31bef8c2c4` (`feat(shunpo): consolidar servico server-authoritative de Shunpo e isolar piloto de mentor`). A contagem 21/20 está reconciliada: uma busca textual também conta `@GameTestHolder`, ficando 20 métodos efetivos, todos reportados executados.
- O retorno esclarece que `build/reports/tests/test/index.html` tem zero testes porque as suítes ativas são tarefas customizadas; `regressionTest` reporta 194 cenários e `runGameTestServer` 316 total/20 Shunpo, com logs em `run-gametest/base/logs/debug.log`. A implementação e a revisão de teleporte foram commitadas. Não repetir essas suítes sem mudança/falha específica.
- Worktree `antigravity_maestria_mentor_shunpo`, branch com o mesmo nome, HEAD `4a1eaa16db4141aa223f94f71e4dcf31bef8c2c4`.
- JAR local bate exatamente com o relatório: 19.885.277 bytes, SHA-256 `c389c7c710e0f4e7fc2a8c288c11b40a0e27a236fca31aa52995769048626afc`.
- A contagem está resolvida: 21 correspondências textuais incluem `@GameTestHolder`; são 20 métodos efetivos, reportados 20/20 executados. O HTML JUnit com zero testes é esperado, pois as suítes do projeto rodam em `regressionTest` e `runGameTestServer`.
- O relatório registra erros de API/fixture corrigidos e testes de cobertura. Trate isso como diagnóstico iterativo concluído, sem repetir o ciclo salvo nova regressão.
- Limites registrados: duplo toque cliente não exercitado com teclado físico; mentor/NPC/UI/tracking de 3 evasões ausentes; preço de 100 SP continua piloto aguardando P0.

## Próxima etapa — gates de cliente e mentor

1. Faça auditoria read-only do commit e dos logs customizados em `debug.log`; confirme 316 totais, 20 Shunpo e 194 regressões associados ao JAR reportado. Reexecute apenas um gate cuja evidência esteja ausente ou contraditória.
2. Não reimplemente o serviço, os 20 GameTests, regressões ou persistência já commitados. Faça review read-only do commit/logs e preserve a matriz de cobertura. Só rode teste focal se a auditoria encontrar incongruência concreta.
3. Próximo gate do Shunpo: testa entrada de duplo toque com teclado/window real, foco de janela, temporização 300 ms e estados em que input não deve disparar; observe também interpolação da câmera em cliente conectado. Se o ambiente gráfico não estiver pronto, documente procedimento e mantenha PENDENTE.
4. Próximo gate de produto mentor é independente: ainda faltam entidade/roster, `MentorScreen`, tracking de três esquivas e decisão humana sobre 100 SP/ranks. Não implementar esses itens sem escopo/decisão explícitos; entregue desenho de fases e perguntas objetivas para revisão.
5. Preserve a conclusão técnica server-side sem elevá-la a homologação completa do fluxo de jogador. O relatório distingue FakePlayer de rede real corretamente.

## Saída e gate

Entregue `requisito | método real | resultado | log/exit code | JAR/hash | limite`, 21 métodos/anotações reconciliados, cobertura focal, diff, cadeia de erro→causa→correção→teste e decisões pendentes. Shunpo server-side pode ir a revisão técnica se a cadeia estiver íntegra; homologação de input/câmera de cliente fica PENDENTE até teste conectado. Mentor permanece incompleto. Sem commit, merge, integração ou limpeza.

## Commit ao concluir a tarefa

Ao concluir esta rodada e antes do retorno final, faça commit local **somente** na branch E confirmada no preflight. Não faça commit se a branch estiver diferente, detached, ou se não conseguir separar com segurança os arquivos desta tarefa dos arquivos preexistentes/de outras frentes: nesse caso, pare e reporte os caminhos bloqueadores. Faça stage explícito apenas dos arquivos desta tarefa; revise `git diff --cached` arquivo a arquivo; nunca use `git add -A` ou `git add .`. Rode as validações pertinentes antes do commit, registre qualquer falha não resolvida, e não apresente tarefa incompleta como concluída. Após commitar, registre branch, hash completo do commit, mensagem, `git show --stat`, hash do JAR final e `git status --short --branch`. Commit é local; sem push, merge, rebase, cherry-pick ou limpeza de worktree.
