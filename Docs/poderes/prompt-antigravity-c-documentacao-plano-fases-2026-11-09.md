# Antigravity C — consolidar Docs/poderes com rastreabilidade

Retome C em checkout dedicado de documentação, separado do checkout de B. Leia a [continuidade](00-CONTINUIDADE-CODEX.md), a [auditoria de 09/11](revisao-ryujin-antigravity-lore-2026-11-09.md) e o [contrato de entrega](skills/bleach-antigravity-entrega/SKILL.md). Este plano dá continuidade ao [inventário de 07/11](historico/prompts-encerrados/prompt-antigravity-c-auditoria-documental-2026-11-07.md). Preserve o mapa e o resumo já produzidos como referência. Resultado final esperado: uma entrada curta, poucos guias completos por área e histórico navegável, com cada regra ou evidência recuperável desde a fonte.

## Como avançar

Trabalhe por fase e por lote. Antes de editar, defina cobertura, saídas e critérios de aprovação. A cada fase, execute as verificações documentais novas e repita as afetadas das fases anteriores. Registre **PASS**, **FALHOU** ou **PENDENTE**, evidência, exceções e correção. Avance só quando os requisitos obrigatórios passarem. Use um único relatório de revisão por fase dentro da mesma entrega e mantenha originais e caminhos de evidência durante o rascunho. Esta frente altera documentação em `Docs/poderes`. O GDD é fonte de decisões de produto e deve ser referenciado. A proposta pode ser preparada e verificada no checkout, mas mudanças de caminhos, remoções e integração precisam do aceite correspondente.

Por fase, anote SHA, lote e arquivos tocados, cobertura esperada e observada, comandos, links ou âncoras novos e quebrados, amostra revisada e decisão de avançar. Assim que os critérios de uma etapa passarem, continue no próximo lote ou fase. Apresente a lista concreta quando chegar a uma mudança física sujeita a aceite.

## C0 — Fixar a fonte e reproduzir o inventário

- **Tarefa.** Anote SHA da feature e da branch antiga, checkout, branch e arquivos locais. Gere a lista a partir do Git por caminho exato. Separe versionados, locais e gerados. O conjunto das 243 linhas do mapa coincide com `9f75b679`. A feature `662239f1` tem 7.611 arquivos e 277 Markdown, com 36 ausentes do mapa e dois exclusivos da linhagem de B. Recalcule para o SHA que efetivamente usar.
- **Teste.** Compare conjuntos, extensões e somas por categoria. Detecte linhas duplicadas, caminhos órfãos e casos de maiúsculas. Anexe diferença exata por caminho e conte separadamente prosa e evidências agrupadas. Declare a origem de cada snapshot.
- **Avanço.** Totais reconciliados com o Git e cobertura explícita. Arquivo inventariado, lido e auditado são estados distintos.

## C1 — Ler ausências, corrigir decisões e estabelecer a linha de base de links

- **Tarefa.** Leia as 36 ausências da base auditada e qualquer delta da nova base. Reavalie os dois exclusivos de B e registre a origem. Classifique por seção quando um arquivo mistura decisão, hipótese, resultado ou ordem passada. Corrija três trilhas prioritárias: limites da prova P0/Rukia, sucessor verificável do prompt Senbon 114 e estado real de Ivan/XERJ.
- **Teste.** Faça verificação de links e âncoras no snapshot com caminhos relativos, arquivos ausentes, caixa, links internos com fragmento e referências entre diretórios. Separe quebrados históricos, novas falhas e destinos ainda por verificar. Compare as três trilhas com fontes primárias e relatório de QA. Para Ivan/XERJ, preserve preferência por GPL-3.0, escopo e atribuição em aberto, nenhuma autorização MIT e envio sem confirmação.
- **Avanço.** Cada lacuna tem classificação e fonte. Cada link quebrado está identificado com destino pretendido ou motivo. Um relatório antigo de porcentagem não vale como linha de base para um SHA novo.

## C2 — Definir o índice e o destino de cada fonte

- **Tarefa.** Proponha uma página de entrada e guias por área. Separe governança, poderes e combate, campanha/persistência, QA e licenças conforme a densidade real. Aponte para M05–M08 e M13 ao tratar de maestria, mentores e lore. Preserve ordens antigas como histórico e faça os guias apontarem para as evidências brutas. Decisões de licenciamento desta frente permanecem em `Docs/poderes`.
- **Teste.** Monte uma tabela fonte/seção → destino/seção → estado → prova. Cada documento de prosa deve ter destino ou razão para permanecer. Compare duplicatas por hash e conteúdo, referências de entrada e possibilidade de regenerar. Diferencie duplicata idêntica de revisões parecidas com decisões diferentes.
- **Avanço.** Cada decisão tem um local de leitura principal e uma fonte recuperável. O plano mostra o que unir, resumir, retirar da leitura obrigatória, arquivar ou propor remover. O número de guias e o tamanho seguem a navegação e o conteúdo único.

## C3 — Fazer o piloto Ryūjin

- **Tarefa.** Redija um guia vigente de Ryūjin com quatro recortes: cena/marcos, áudio/direitos, render/kit e QA/pendências. Use v14e, áudio de 15 s, matriz v16 e a revisão recente como entradas. Retire do fluxo principal as versões repetidas, mantendo os links dos ensaios que sustentam decisões. Preserve diferenças entre o candidato local integrado e a branch de poderes.
- **Teste.** Peça a um revisor para localizar, usando o guia, a câmera aprovada, a trilha B, o limite da luz integrada, o problema da espada e a evidência de um ciclo anterior. Confira cada resposta contra o original. Rode o verificador de links, âncoras e referências cruzadas. Revise se status, versões, números e resultados negativos foram mantidos.
- **Avanço.** O piloto reduz a leitura necessária e permite rastrear todas as afirmações-chave. Corrija o modelo de consolidação aqui antes de replicá-lo.

## C4 — Consolidar os demais temas por lote

- **Tarefa.** Aplique o modelo aos outros poderes, campanha/persistência, governança, método de QA e licenças. Feche um lote antes de começar o próximo. A cada lote, atualize índice e mapa. Inclua mudanças posteriores da feature pelo delta de caminhos e conteúdo. Registre fatos que precisam de confirmação em vez de escolher uma versão por conveniência.
- **Teste.** Para cada lote, faça revisão factual, navegação a partir do índice, verificação de todos os links tocados e auditoria de decisões únicas. Verifique também links de outros lotes que apontem para a área. No tema P0, diferencie GameTests, fixture JSON, save real e teste cooperativo. No tema Quincy, diferencie GIF amostrado, vídeo contínuo e aceite humano.
- **Avanço.** Cada lote passa isoladamente e não quebra a navegação dos anteriores. Nenhum arquivo ou seção com valor único fica sem destino.

## C5 — Simular arquivamento e revisar candidatos à remoção

- **Tarefa.** Prepare a lista de mudanças de caminho, entradas de redirecionamento e itens candidatos à remoção. Para cada candidato, registre substituto, referências atuais, hash se idêntico e forma de regeneração se derivado. Faça a simulação sobre o candidato no checkout de revisão.
- **Teste.** Compare inventário e grafo de referências antes/depois. Rejeite links quebrados novos, assets alterados e arquivos sem destino. Verifique se as âncoras históricas continuam localizáveis. Prepare uma sequência reversível para executar depois do aceite.
- **Avanço.** A simulação passa e o usuário recebe uma lista específica para revisar. Só execute movimentos ou remoções após esse aceite. Se autorizados, repita as verificações da simulação sobre o diff real.

## C6 — Fechar e entregar a estrutura navegável

- **Tarefa.** Entregue índice, guias, mapa fonte/destino, manifesto das evidências e lista de exceções. Separe o candidato de redação das mudanças físicas aprovadas e executadas.
- **Teste.** Valide o diff e os links globais, confira o conjunto de arquivos e referências, revise amostras que atravessem poderes, lore e QA e prove que cada alteração ficou no escopo documental. Compare a facilidade de chegar a uma decisão vigente e de localizar a prova histórica.
- **Entrega.** Relate o que foi unido, resumido e arquivado, os limites que permaneceram e as instruções para revisar ou reverter. O candidato fica na frente C para revisão.
