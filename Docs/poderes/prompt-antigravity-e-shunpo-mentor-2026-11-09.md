# Antigravity E — Shunpo: corrigir cobertura de serviço e preparar fatia de mentor

Retome E no checkout já usado para Shunpo/mentoria (`antigravity_maestria_mentor_shunpo` se ainda for o mesmo worktree); confirme caminho, branch, HEAD e status antes de editar. Leia o relatório E atual, GDD pertinente e a [auditoria independente A–E](auditoria-retornos-frentes-antigravity-2026-11-09.md). A cobertura já prova parte da execução positiva/recusa, mas ainda há casos end-to-end e de cliente que não foram comprovados.

## Escopo e invariantes

- Não alterar outras frentes, economia global ou regras de Quincy. Mantenha custos/valores atuais do Shunpo salvo defeito demonstrado; não crie nível global.
- Avance primeiro correções/testes do serviço Shunpo. Planeje ou implemente uma pequena fatia de mentor somente se o GDD existente der suporte sem nova decisão de produto; não invente custo, recompensa ou lore.
- Preserve saves e mundos originais; use cópia descartável. Sem integração, commit, push ou limpeza.

## E0 — estado e revisão da chamada de teleporte

Registre baseline Git, comandos, versões e SHA do candidato. Inspecione o caminho real de `ShunpoService.execute`, persistência e chamada cliente-servidor. Revise em particular o par `teleportTo(...)` seguido por `setPos(...)`: confirme na API da versão Forge/Minecraft 1.20.1 se ambos são necessários para jogador real, se algum duplica efeitos/eventos ou se o segundo só atualiza FakePlayer. Corrija apenas com teste que reproduza a necessidade. Não generalize de FakePlayer para cliente conectado.

## E1 — bateria da fronteira de serviço

Adicione ou fortaleça GameTests que chamem o serviço real e verifiquem ao mesmo tempo retorno, posição, custos, cooldown e Mastery. Cubra:

- sucesso em superfície segura e distância válida;
- PE insuficiente e stamina insuficiente sem gasto parcial;
- parede/obstrução, teto, borda e destino perigoso/abismo;
- guarda, morto, espectador, passageiro e direção inválida;
- repetição durante cooldown e chamada duplicada;
- estados transformados pertinentes sem conceder privilégio indevido;
- deslocamento curto e arredondamento de coordenadas;
- persistência/relog de cooldown e Mastery conforme contrato atual;
- pacote C2S malformado/duplicado e autorização exclusivamente server-side.

Teste limites e invariantes do contrato atual; não copie apenas fórmulas de custo para um teste unitário e o chame de teste do serviço. Em caso negativo, exija posição inalterada, nenhum custo parcial e nenhuma Mastery, exceto se a regra atual documentada disser explicitamente o contrário.

Use ServerPlayer real em GameTest quando a infraestrutura permitir. Para client conectado, servidor dedicado ou coop, só declare validação se executar clientes reais; FakePlayer, GameTestServer ou consulta estática são camadas separadas. Registre essa distinção.

## E2 — mentor como próxima fatia controlada

Após E1 passar, compare a próxima fatia com M08 e o roadmap. Proponha um único mentor/instrutor existente ou aprovado conceitualmente, exercício observável, critérios de sucesso/recusa e persistência. Não transformar Rukia em mentora universal. Se o GDD não especificar preço, poder, recompensa ou texto, entregue proposta e marque decisão humana pendente; não invente dados.

Se a implementação estiver inteiramente coberta pelo GDD vigente, mantenha-a pequena: interação contextual, recusa explicada, exercício rastreável e conclusão única persistente. Não misture avanço de mentor com correção técnica do Shunpo.

## E3 — regressões e entrega

Rode `check`, `build`, GameTests e regressões relevantes. Se código do transporte/persistência mudar, acrescente casos de save/reload e duplicação. Anexe saída bruta/exit code, hash do JAR e estado Git final. Entregue tabela PASS/FAIL/PENDENTE com evidência e limite; apresente o diff para revisão, sem integrar.
