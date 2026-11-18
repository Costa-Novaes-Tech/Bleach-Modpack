# Antigravity E — corrigir e validar o piloto de Shunpo e mentor

Retome E no worktree `antigravity_maestria_mentor_shunpo`, branch de mesmo nome. O retorno relata implementação e `check` com 190 cenários, mas também mostra uma execução inicial de `test` com exit 1. Leia o relatório E, o contrato original de E, o GDD M02/M05/M06/M07/M08/M08a, P0 e o handoff vigente. Preserve código e evidências atuais; confirme primeiro branch, HEAD, status, base, diffs, logs completos e artefatos.

## Ciclo de correção

1. Reproduza `test`, `check` e build conforme aplicável, sem ocultar a primeira falha. Correlacione todo resultado ao SHA, ambiente e comando; diferencie falha corrigida de falha intermitente.
2. Revise o fluxo autoritativo de compra: elegibilidade Shinigami/quest e contexto do mentor, saldo de 100 SP conforme piloto, débito e unlock atômicos, retry idempotente e mensagens/localizações. O valor é de piloto até decisão de balanceamento; não redefina preço ou requisito por conta própria.
3. Revise C2S: servidor deriva direção admissível do estado do jogador, valida dimensão/vida/transformação/exaustão/cooldown/recursos e limites; pacote forjado/repetido não duplica custo nem deslocamento. Inspecione bordas do swept AABB, colisão, abismos, paredes, movimento mínimo que gera Mastery, e custos exatamente uma vez.
4. Revise cooldown transiente: clone/transformação/relog/morte e NBT não podem produzir estado inconsistente nem permitir duplicação de uso. Explique qual comportamento persiste e qual é intencionalmente transitório, com teste correspondente.
5. Complete testes negativos e positivos para compra insuficiente, jogador inválido, mentor fora de contexto, repetição, pacote malformado, colisão, abismo, movimento curto, prática válida/inválida, dois jogadores, relog e save legado. Use GameTests/fixtures adequados; teste de unidade não prova experiência visual. Faça pelo menos um teste manual em cliente se a entrega alegar input de duplo toque ou qualidade de movimento.
6. Revise a fatia de mentor contra GDD e relatório de reconciliação. Se os relatórios disponíveis não incluírem o fluxo jogável NPC/contexto/treino/oferta, não declare a feature de mentor concluída: separe protótipo de diálogo/treino e liste o gate que falta. Não altere MAIN-SUB-01 nem a decisão de produto sobre Asauchi.

## Aceite e entrega

Corrija apenas causas reproduzidas dentro do escopo E. Atualize o relatório com matriz requisito → classe/método → teste → resultado → limite, comandos e logs. Inclua diff final, SHA e instrução de reprodução. Marque cliente real, rede multiplayer e migração conforme o que foi efetivamente executado. Promoção produtiva continua condicionada à auditoria de B/P0 e decisões humanas de preço/migração. Não faça commit, push, merge, não integre no principal e não limpe worktrees.
