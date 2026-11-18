# Antigravity B — correções e fechamento auditável de P0

Retome B no checkout `Bleach-Modpack-design`, branch `codex/senbon-hakuteiken-blockbench`. O retorno anterior relata B0–B5, dois processos Forge, bancada real e isolamento, mas isso ainda precisa ser reconciliado com o estado atual do checkout e suas evidências. Leia o plano B, a revisão Ryūjin/Antigravity de 09/11, o GDD M11/M13 e o contrato `skills/bleach-antigravity-entrega/SKILL.md`.

## Fase corretiva

1. Fixe branch, HEAD, base, status, diff staged/unstaged, arquivos não rastreados, JAR e SHA-256. Não descarte nem reescreva evidências. Confirme que relatório, orquestrador, resumo JSON, logs, mundo e fontes mencionados existem e pertencem ao mesmo candidato/JAR.
2. Reproduza `check build`, GameTests e o validador de persistência, registrando comando integral, exit code e logs finais. Não chame uma execução iniciada ou aguardada de PASS.
3. Audite a cadeia B1/B2: duas instâncias Java/Forge sequenciais, PIDs distintos, mesmo JAR e mesmo save Anvil. Confira boot/stop limpos, UUID, `.dat`, chunk/entidade, valores antes/depois e delta zero no rediálogo. Se saves ou logs não bastarem para provar a cadeia, repita em cópia descartável e gere novos artefatos vinculados ao JAR atual.
4. Audite B3 no motor: bancada/`CraftingMenu`, ingredientes acessíveis, retirada do resultado, consumo, item obtido e etapa seguinte. Separe teste automatizado/GameTest de interação em cliente. Não alegue observação de cliente se não houver captura real.
5. Audite isolamento multiplayer no nível que foi realmente executado. Identifique campos por jogador e asserções; mantenha cliente gráfico concorrente como pendente se não foi executado.
6. Corrija somente defeitos reproduzidos em código/testes/docs da frente B. Não altere a política de Asauchi sem aprovação. Entregue uma recomendação separada sobre proteção temporária/receita até Ōetsu, cobrindo softlock e duplicação à luz de M11/M13.

## Aceite e entrega

Atualize o relatório canônico B0–B5 com tabela alegação → artefato → comando/linha/asserção → resultado → limite. Separe **PASS**, **FALHOU**, **PENDENTE** e relato anterior. Correlacione cada resultado ao SHA e ao JAR finais. Repita toda prova afetada se o código/JAR mudar. Não faça commit, push, merge nem integração no checkout principal. Pare após apresentar candidato, diff e decisão de produto necessária; nenhuma limpeza nesta fase.
