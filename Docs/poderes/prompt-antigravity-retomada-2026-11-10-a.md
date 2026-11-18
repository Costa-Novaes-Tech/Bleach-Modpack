# Antigravity A — fechar QA do Quincy em pacote empacotado

## Objetivo desta rodada

Concluir o gate de QA da frente A para o candidato Quincy/Vollständig, fechar rastreabilidade de evidências e obter um playtest do JAR empacotado. Esta rodada não autoriza mudança no kit, dano, custo, velocidade, transformação ou identidade visual. Preserve a autoria e os assets Quincy existentes.

## Estado confirmado pelo orquestrador

- **Atualização posterior já commitada:** branch `codex/quincy-vollstandig-refino-v11`, commit `c6cafce428db0f7b1c25181086ec2d628c645190` (`feat(quincy): fechar rastreabilidade, reconciliacao de hashes e QA do pacote Vollstandig`). A referência Git aponta para esse commit. Não reexecute a rodada só para reproduzir o trabalho já commitado.
- Worktree reportada: `Bleach-Modpack-quincy-refino-v11`, branch `codex/quincy-vollstandig-refino-v11`, HEAD `9eb6a057b757e6b3e477ebaff447d8379922ffa1`.
- O JAR candidato da rodada commitada mede **19.235.649 bytes**, SHA-256 `f535fbf2240fe6a53fc655e2fc747125a2287e6c991ec5265024d3b2a5b4d60b`.
- O manifesto da rodada final `quincy-qa-20261110-1530` tem **138 entradas**; o retorno reporta mismatch zero. Regressões (176), Forge GameTests (299), smoke empacotado (91,8 s) e matriz gráfica userdev estão relatados PASS, com os respectivos logs/artefatos dentro do commit.
- Limite já reconhecido: o fluxo gráfico automatizado está em `userdev`; o smoke do JAR empacotado termina na TitleScreen. Isso não prova o combate/visual durante jogo no JAR final.
- As ocorrências `exit 1` foram explicadas no relatório final como erro de parsing PowerShell, import ausente corrigido, encerramento intencional do processo Windows e teste negativo do validador. Não reabrir esses pontos sem evidência nova.

## Procedimento

1. Antes de operar, apresente caminho real do worktree, branch, HEAD, base, status completo, diff staged/unstaged, untracked, comandos pendentes e processo Forge/Minecraft ativo. Não use `reset`, `clean`, `stash`, remoção, commit, push, merge ou rebase. Não sobrescreva a rodada anterior; crie pasta nova com data/hora e identificador curto.
2. Faça apenas conferência documental do SHA do JAR, manifesto de 138 itens e logs já commitados. Reexecute uma validação só se faltar arquivo citado ou se bytes/hash discordarem; não repetir `check`, regressões ou 299 GameTests sem alteração de código/falha reproduzida.
3. Confirme no smoke log o JAR carregado e o marco TitleScreen. Essa validação de inicialização já é PASS, não a confunda com gameplay gráfico empacotado.
4. **Único gate principal aberto:** faça o teste gráfico com o JAR empacotado identificado pelo SHA-256 acima, em perfil e mundo descartáveis. Primeiro prove pelo log qual JAR foi carregado. Cubra: forma desligada/ligada; arco de carga, mira, soltura, voo, recoil/recovery; cancelamento; alvo e ausência de alvo; dois disparos consecutivos; dano/custo/velocidade; câmera frontal e perfil. Colete vídeo contínuo, log e telemetria com timestamps sincronizados. Se só for viável userdev, não repita a matriz já aceita: mantenha o gate empacotado PENDENTE e explique a limitação.
5. Compare as capturas-chave contra o relatório recebido e inspecione o resultado visual; não use quantidade de screenshots como prova de animação contínua. Corrija somente defeito reproduzido no escopo A e regenere JAR, testes e hashes após qualquer alteração.

## Critério de saída

Entregue tabela `requisito | artefato/hash | comando/exit code | resultado | limite`, diff final, hash do JAR testado, manifesto validado e logs. Resultado final deve separar `PASS`, `FALHOU` e `PENDENTE`. A frente só fica homologada para o gate gráfico quando o JAR empacotado identificado tiver sido exercitado em jogo e todas as evidências corresponderem a ele. Sem integração; pare para revisão humana.

## Commit ao concluir a tarefa

Ao concluir esta rodada e antes do retorno final, faça commit local **somente** na branch A confirmada no preflight. Não faça commit se a branch estiver diferente, detached, ou se não conseguir separar com segurança os arquivos desta tarefa dos arquivos preexistentes/de outras frentes: nesse caso, pare e reporte os caminhos bloqueadores. Faça stage explícito apenas dos arquivos desta tarefa; revise `git diff --cached` arquivo a arquivo; nunca use `git add -A` ou `git add .`. Rode as validações pertinentes antes do commit, registre qualquer falha não resolvida, e não apresente tarefa incompleta como concluída. Após commitar, registre branch, hash completo do commit, mensagem, `git show --stat`, hash do JAR final e `git status --short --branch`. Commit é local; sem push, merge, rebase, cherry-pick ou limpeza de worktree.
