# Antigravity B — fechar a prova P0 da Rukia e da Asauchi

Retome a Frente B no checkout `Bleach-Modpack-design`, branch `codex/senbon-hakuteiken-blockbench`. Confira o estado real antes de escrever. Leia a [continuidade](00-CONTINUIDADE-CODEX.md), a [auditoria de 09/11](revisao-ryujin-antigravity-lore-2026-11-09.md) e o [contrato de entrega](skills/bleach-antigravity-entrega/SKILL.md). Este plano sucede a ordem de 08/11. Resultado final esperado: provar em Forge que progresso e recompensa sobrevivem ao reinício, o rediálogo não duplica a Asauchi, a perda tem recuperação jogável no JAR atual e o estado de um jogador não vaza para outro.

## Como avançar

Execute uma fase por vez. Defina entrada, resultado e asserções antes de rodar. Ao terminar, abra logs e evidências, compare com a referência e rode os controles afetados das fases anteriores. Marque **PASS**, **FALHOU** ou **PENDENTE**, com razão e próxima ação. Avance apenas se todos os critérios obrigatórios da fase passarem. Em falha, reproduza e corrija no menor escopo. Use saves descartáveis em pastas exclusivas, uma cópia por ensaio destrutivo e o mesmo JAR nos controles. Corrija nesta frente a prova, os testes e a documentação. Encaminhe mudanças de comportamento, economia ou migração como decisão separada. Mantenha um relatório de B em `Docs/poderes`, com uma seção por fase e material bruto vinculado. Preserve os arquivos de C que já existem nesse checkout.

Em cada seção registre a versão testada, o comando e o exit code, o estado esperado e observado, os controles repetidos, a evidência e o motivo para avançar ou repetir. Passe à etapa seguinte assim que os critérios estiverem satisfeitos. Bloqueio de infraestrutura ou mudança de contrato deve ser encaminhado com a menor reprodução disponível.

## B0 — Fixar o ponto de partida e corrigir a classificação

- **Tarefa.** Identifique HEAD, diff, JAR e hash. O último ponto auditado foi `25a40371`, com `3725904c` e 306 GameTests verificados. Classifique os dois processos Python como teste de fixture JSON, o GameTest com FakePlayer como prova parcial de NBT e o teste de crafting anterior como consulta à receita e uso do resultado. Registre o que ficou sem prova.
- **Teste.** Rode `gradlew check build`, as fixtures válidas e inválidas de schema e a suíte Forge em diretório de teste seguro. Valide as rejeições e os códigos de saída. Reproduza o controle de recompensa única existente.
- **Avanço.** JAR e suíte identificados, baseline reproduzível e classificação corrigida no relatório. Nenhum resultado simulado pode constar como reinício Forge ou fabricação pela bancada.

## B1 — Preparar e gravar um save real no primeiro servidor Forge

- **Tarefa.** Abra um servidor dedicado Java/Forge com o JAR candidato e um mundo descartável. Conecte um cliente real com identidade estável. Use a interação normal para concluir `MAIN-SUB-01`. No cenário principal, ocupe os slots para provocar o drop e use uma área em que a espada possa permanecer sem ser coletada. Mantenha um controle separado com vaga no inventário.
- **Teste.** Antes de encerrar, registre UUID, fase da missão, estado da tentativa, visibilidade de `MAIN-SUB-02`, SP, flag de concessão, contagem exata de Asauchi no inventário/chão e UUID, dimensão e posição da entidade. Capture os comandos ou a instrumentação de leitura usados. Garanta que a espada não expirou durante a preparação.
- **Avanço.** O cenário principal tem delta esperado de uma espada no chão e zero no inventário. O controle tem exatamente uma no inventário. Salve e encerre limpo. Guarde PID, logs de início/encerramento, caminho do mundo e os arquivos reais de jogador e região/entidades pertinentes.

## B2 — Abrir o mesmo save em um novo servidor Forge

- **Tarefa.** Só depois do encerramento do primeiro, abra outro processo Java/Forge com o mesmo JAR, mundo, UUID e modo de autenticação. Reconecte o cliente e carregue o chunk do drop. Leia os estados pelas APIs do jogo antes de tocar na espada.
- **Teste.** Compare os valores de B1, incluindo identidade do jogador e da entidade recuperada. Fale novamente com a Rukia e verifique delta zero em inventário e chão. Refaça o controle com espada no inventário. Diferencie persistência da missão, restauração de inventário e recuperação da entidade do chunk.
- **Avanço.** Logs e medidas mostram dois processos Java reais, o mesmo save, recarga dos estados esperados e ausência de duplicação. Um reinício que só carregou a capability, ou que rodou sobre cópia divergente sem identificação, não fecha a fase.

## B3 — Perder a recompensa e provar a recuperação jogável

- **Tarefa.** Em uma cópia do save validado, faça a Asauchi sumir por despawn real ou por remoção controlada, registrando qual método foi usado. Repita o diálogo. Depois obtenha os ingredientes acessíveis no JAR atual, coloque-os na bancada, retire o resultado e equipe a arma.
- **Teste.** Verifique ausência de segunda concessão, consumo dos ingredientes, obtenção de uma única arma, compatibilidade com o personagem e avanço por uma interação ou etapa jogável de `MAIN-SUB-02`. Compare com controle sem a nova arma para separar visibilidade de requisito real. Registre a fricção observada no acesso à receita.
- **Avanço.** Vídeo ou log de interação comprova a sequência de bancada e de gameplay. Consultar `RecipeManager` ou adicionar o resultado via comando/slot não satisfaz esse aceite. Se a próxima etapa não puder ser executada, registre o limite com o primeiro ponto inacessível.

## B4 — Provar isolamento e revisar a recuperação futura

- **Tarefa.** Teste dois clientes com UUIDs distintos no mesmo servidor e na mesma área. Use estados diferentes para tornar o vazamento detectável. Em paralelo, reconcilie [M11](../game-design/11-itens-e-economia.md) e [M13](../game-design/13-campanhas-e-sidequests.md). A entrega inicial de Rukia e a reposição futura com Ōetsu têm momentos diferentes na campanha.
- **Teste.** Verifique que diálogo, tentativa, progresso e SP de um jogador não alteram o outro. Registre separadamente quem pode recolher a espada. Comportamento atual de coleta compartilhada só vira falha se contrariar o contrato vigente. Compare inventário cheio/vazio e relog. Repita os controles de morte durante o encontro, vitória de terceiro e recuperação de boss ausente quando afetados pelas mudanças. Se o host não comportar dois clientes, entregue a parte verificável e marque isolamento simultâneo como pendente.
- **Revisão.** Compare aviso de drop, orientação no rediálogo, proteção temporária e uma rota de reposição anterior à formação. Para cada opção, diga se resolve despawn, perda posterior e risco de duplicação. Entregue recomendação para aprovação humana antes de qualquer mudança de produto.
- **Avanço.** Isolamento comprovado para as alegações feitas, e desvio de lore registrado com fontes e decisão em aberto. Uma proposta de UX não é uma correção já implantada.

## B5 — Fechar a entrega e delimitar P0

- **Tarefa.** Revise o candidato final, a proveniência de logs, as duas instâncias de servidor, os checkpoints e os saves de teste. Entregue um roteiro curto de reprodução e a tabela de antes/depois por UUID e item.
- **Teste.** Rode `gradlew check build` e a suíte GameTest. Refaça a cadeia real afetada se a versão final mudou desde B1–B4. Verifique que o orquestrador identifica e rejeita evidência incompleta ou a mesma instância em ambas as fases.
- **Entrega.** Separe o que fechou para MAIN-SUB-01, o que depende de dois clientes ou decisão de produto e os gates gerais de P0 ainda abertos, incluindo política de ranks legados e recompensas de Mastery quando aplicável. Encaminhe para a Frente E apenas os contratos comprovados e os bloqueios identificados. O pacote fica na frente individual para revisão.
