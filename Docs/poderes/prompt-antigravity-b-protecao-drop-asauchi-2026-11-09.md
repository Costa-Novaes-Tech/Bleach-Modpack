# Antigravity B — proteção limitada do drop inicial da Asauchi

Retome B exclusivamente em `Bleach-Modpack-design`, branch `codex/senbon-hakuteiken-blockbench`. Consulte a [auditoria independente A–E](auditoria-retornos-frentes-antigravity-2026-11-09.md), relatório B mais recente, decisão M13 e referências da missão. A decisão de produto já aprovada pelo usuário para esta frente é: **manter a receita de bancada como fallback temporário durante o arco de Karakura, com proteção contra perda do drop, até a implementação e validação de Ōetsu Nimaiya em Soul Society**. Não remova a receita antes desse gate.

## Limites

- Faça a menor alteração que protege somente a Asauchi inicial desta missão. Não aplique proteção a todos os itens do mundo e não mude progressão, preço, recompensa ou fluxo de missão.
- Não altere as outras frentes nem faça merge, commit, push ou limpeza. Preserve saves/mundos de origem e use cópia descartável para testes.
- Proteção não deve duplicar item, persistir indevidamente após resgate, nem afetar drops não relacionados.

## B0 — verificar APIs e baseline

Registre caminho, branch, HEAD, status/diff, JAR/hash, Forge/Minecraft exatos e testes atuais. Inspecione o código da versão realmente usada para confirmar semântica de `ItemEntity#setExtendedLifetime`, despawn, save/reload e qualquer alternativa. O relatório anterior menciona 30 minutos como hipótese técnica; isso não foi uma decisão do usuário. Não codifique esse prazo sem confirmar ticks/tempo e justificar a política.

Escreva uma tabela curta comparando: duração/ticks, comportamento após salvar/recarregar, risco de perda, risco de item órfão e escopo de aplicação. Escolha uma janela limitada que corresponda ao objetivo de recuperação e implemente-a para a entidade/item exatos. Se a API não oferecer proteção segura após reload, explique e proponha uma alternativa pequena com expiração persistente.

## B1 — implementação e bateria

Cubra pelo menos:

1. jogador recebe a Asauchi uma vez no fluxo normal;
2. inventário cheio cria o drop protegido esperado;
3. drop persiste por save/reload dentro da janela escolhida;
4. pickup encerra a proteção e não cria cópia;
5. tentativa repetida ou relog não duplica a arma;
6. comportamento após expiração definido e testado;
7. drops comuns e itens de outros jogadores não recebem a regra;
8. falha/cancelamento da missão não deixa estado de proteção inconsistente.

Use FakePlayer somente para contratos que ele realmente cobre; se um teste for de acesso/rede/GUI, não o rotule como multiplayer real. Registre comando, exit code, logs e resultado por caso. Rode `check`, `build`, GameTests e regressões relevantes; correlacione com SHA do JAR final.

## B2 — evidências e aceite

Preserve o ciclo sequencial de processos já aprovado como prova server-side, sem alegar TCP/cliente se não houve dois clientes conectados. Se código ou harness de lifecycle mudar, repita o ciclo contra uma cópia identificada do mundo e mantenha stdout/stderr completos de cada processo.

Entregue diff mínimo, política escolhida com referência da API da versão, testes PASS/FAIL/PENDENTE e limites. Atualize o roadmap com o gate “fallback permanece até Ōetsu validado”; não invente critério para considerar Ōetsu pronto. Não integre nem limpe worktrees.
