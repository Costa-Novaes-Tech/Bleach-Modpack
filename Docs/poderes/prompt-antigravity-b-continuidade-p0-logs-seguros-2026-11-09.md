# Antigravity B — continuidade P0 com lifecycle seguro e evidência bruta

Retome B no checkout `Bleach-Modpack-design`, branch `codex/senbon-hakuteiken-blockbench`. Esta continuidade parte da auditoria independente A–E e do relatório B0–B5 atual. O build e a suíte Forge já passaram localmente (176 regressões, 307 GameTests, 6/6 fixtures positivas), mas o ciclo de dois processos não foi repetido nesta auditoria. O summary anterior declara sucesso; o script atual remove arquivos `.dat` de jogador de QA e não grava stdout/stderr bruto dos processos. Feche essa lacuna sem tocar em saves existentes.

## B6 — Tornar o ensaio isolado e não destrutivo

1. Registre branch, HEAD, status/diff, JAR/tamanho/SHA, caminho e estado do world QA e arquivos `.dat` envolvidos. Preserve os arquivos existentes.
2. Inspecione `run_forge_server_restart_lifecycle.py` e seus helpers antes de executar. Ajuste o ensaio apenas para usar cópia identificada do mundo em diretório novo exclusivo para esta rodada; nunca apague ou sobrescreva o save original. Se não conseguir garantir a cópia, não execute a etapa destrutiva: registre o bloqueio e proponha um destino isolado verificável.
3. Atualize o lifecycle harness para persistir stdout e stderr completos de cada processo em arquivos separados, além do summary JSON. Retenha PID, hora UTC/local, comando, JAR/hash, diretório do mundo e exit code para cada etapa. Não mude lógica de gameplay para facilitar o teste.

## B7 — Repetir os dois processos Forge

Execute os processos sequencialmente contra a mesma cópia do mundo e o mesmo JAR. Confirme que o processo 1 encerrou antes da inicialização do processo 2 e que os PIDs são distintos.

No processo 1, registre UUID do jogador, fase/estado da quest, identidade e posição da Asauchi, inventário/chão e estado da tentativa; finalize com shutdown limpo. No processo 2, confirme que abriu a mesma cópia, carregue o chunk, recupere estados pelas APIs do jogo antes da interação, redialogue e verifique delta zero na concessão. Preserve logs completos de boot, teste e shutdown, summary e medidas antes/depois.

Se o lifecycle é executado por GameTestServer em vez de servidor dedicado com cliente, classifique-o como prova de dois processos Forge server-side; não declare prova de GUI, cliente gráfico ou TCP multiplayer.

## B8 — Fixtures, regressões e prova de recuperação

- Rode os 6 fixtures positivos e os casos negativos de schema; registre comando e exit code individual e confirme que nenhuma fixture original foi alterada.
- Rode `check`, `build` e `runGameTestServer`; vincule resultados e JAR final por SHA.
- Revalide recuperação de bancada e isolamento somente nos níveis já suportados pelos testes. Se os artefatos existentes não provam fabricação/interação no cliente ou dois clientes simultâneos, mantenha isso como PENDENTE; não converta consulta a `RecipeManager` em prova jogável.
- Repita a cadeia de lifecycle se código, JAR ou harness mudou de forma que afete B7.

## Entrega e limite

Atualize o relatório B com alegação → evidência bruta → comando/exit code → SHA → resultado → limite. Separe PASS/FALHOU/PENDENTE e diferencie resumo de log bruto. Mantenha em aberto a decisão M11/M13 sobre proteção/receita e qualquer mudança de produto. Encaminhe a E somente contratos P0 efetivamente provados. Não faça merge, commit, push, limpeza ou remoção de mundos/dados; apresente o diff e o pacote para revisão.
