# Antigravity B — reconciliar falha inicial e fechar proteção de drop

## Objetivo

Validar o fluxo Asauchi da MAIN-SUB-01, a proteção do drop em inventário cheio e o fallback temporário de bancada aprovado para Karakura até Ōetsu Nimaiya ser implementado e homologado em Soul Society. Não remover o fallback, não alterar a rota narrativa e não tratar duração escolhida pelo Antigravity como decisão humana.

## Estado e evidência disponível

- **Atualização commitada:** branch `codex/senbon-hakuteiken-blockbench`, commit `931f9e85efe646e2ec14cab96ba89ace9933bdc8` (`feat(p0): protecao limitada de drop da asauchi e fechamento m11/m13`). HEAD atual da worktree confere com o commit. Os contratos de drop e lifecycle foram commitados; não os implemente/reexecute novamente sem falha reproduzida.
- Worktree `Bleach-Modpack-design`, branch `codex/senbon-hakuteiken-blockbench`, HEAD/commit final `931f9e85efe646e2ec14cab96ba89ace9933bdc8`.
- JAR local verificado: `build/libs/bleachmod-0.2.0.jar`, 19.240.137 bytes, SHA-256 `1f62560b395045be43477cfcbafddc92721215e6afa420885e70bbdcad7f43e0` — corresponde ao hash do retorno.
- Retorno reporta 316 GameTests, 176 regressões, build e lifecycle de servidor em dois processos PASS. O relatório traz 10 contratos de teste para entrega, persistência, pickup, relog, expiração, fallback, isolamento e coop FakePlayer.
- A proteção aplicada usa `setExtendedLifetime`, `age=-6000` e `lifespan=6000`, resultando em aproximadamente 12.000 ticks/10 minutos. A matemática e persistência precisam ser demonstradas no código e no teste; **10 minutos são recomendação técnica do agente, não decisão do usuário**.
- O `exit 1` inicial de `HollowBossEntrance` foi atribuído a interferência concorrente de outro lote, não à suíte P0 de B; execução isolada posterior passou 316/316. Preserve a causa no histórico, mas não refaça HollowBoss nem reabra esse gate sem reprodução.
- Os logs de GameTest não aparecem em `build/reports/gametest-results.xml` no local inspecionado. A contagem depende de logs próprios da execução; forneça os arquivos e asserções que a sustentam.

## Próxima etapa (sem repetir o ciclo já commitado)

1. Registre worktree, branch, HEAD, status/diff, JAR/hash, arquivos de relatório, logs brutos e diretório da cópia de mundo. Confirme read-only a explicação e o log da execução isolada que passou; não altere o teste HollowBoss.
2. Faça auditoria read-only do commit e do diff incluído: confirme os 10 contratos `contract1`–`contract9` (o caso 6 também cobre fallback) e lifecycle de dois processos, todos os caminhos/logs citados e o SHA do JAR. Não reexecute GameTests verdes sem discrepância ou mudança de código.
3. Revise o TTL implementado: `setExtendedLifetime()`, age `-6000`, lifespan `6000`/aprox. 12.000 ticks. Compare com o tempo real de Karakura e mantenha os 10 min como parâmetro técnico sujeito a decisão, não como decisão humana. Não aumente/remova proteção nem fallback sem mudança de design aprovada.
4. Prepare apenas o próximo teste TCP/cliente real, se ambiente local já existir e for seguro. FakePlayer não prova rede física. Caso não esteja disponível, documente procedimento reproduzível e mantenha gate PENDENTE.
5. Se auditoria revelar defeito real ou for necessária correção, faça o teste focal, depois regressões/check/build/GameTests em série, e correlacione ao JAR novo. Se não houver código alterado, não reconstrua só para criar novo hash.

## Formato de retorno e gate

Entregue `contrato | código | teste/método | log/exit code | hash | resultado | limite`, preserve a explicação da falha concorrente e inclua diff apenas se houver correção. Marque `PASS`, `FALHOU`, `PENDENTE` separadamente. B está pronta para revisão técnica server-side; multiplayer real e decisão final de TTL continuam pendentes. Não remova o fallback nem faça integração/limpeza.

## Commit ao concluir a tarefa

Ao concluir esta rodada e antes do retorno final, faça commit local **somente** na branch B confirmada no preflight. Não faça commit se a branch estiver diferente, detached, ou se não conseguir separar com segurança os arquivos desta tarefa dos arquivos preexistentes/de outras frentes: nesse caso, pare e reporte os caminhos bloqueadores. Faça stage explícito apenas dos arquivos desta tarefa; revise `git diff --cached` arquivo a arquivo; nunca use `git add -A` ou `git add .`. Rode as validações pertinentes antes do commit, registre qualquer falha não resolvida, e não apresente tarefa incompleta como concluída. Após commitar, registre branch, hash completo do commit, mensagem, `git show --stat`, hash do JAR final e `git status --short --branch`. Commit é local; sem push, merge, rebase, cherry-pick ou limpeza de worktree.
