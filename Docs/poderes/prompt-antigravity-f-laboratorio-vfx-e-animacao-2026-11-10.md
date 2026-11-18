# Antigravity F — laboratório unificado Photon, Photon 2 e Locomotion

## Missão

Transformar a pesquisa em laboratório reproduzível de VFX e animação. F1 testa Photon Editor 1.x no Forge 1.20.1; F2 avalia Photon 2 no runtime oficial suportado; F3 usa Locomotion como benchmark documental ou playtest privado legalmente permitido. Primeiro corrija as afirmações de licença e prove o que está importado/instalado; depois execute somente a trilha cujo ambiente esteja pronto. Não integrar nenhum mod, asset ou código ao modpack nesta fase.

## Estado posterior já commitado — não repetir F1

O ciclo 2 F1 foi commitado na branch `antigravity_lab_qa_modpack` pelo commit `94674497` (`frente f: laboratorio vfx f1 executado, matriz de licencas corrigida e telemetria forge`); essa branch avançou depois para o commit D `db7ee037`. O retorno reporta Photon 1.1.17 e LDLib 1.0.42 usados no perfil isolado, hashes conferidos, três FX originais salvos em `.fx`/`.fxproj`, round-trip GZIP/NBT, parsing com zero erros e 46,34 s de telemetria Forge. Não recrie o perfil/efeitos nem repita o benchmark sem evidência ausente ou defeito concreto. Faça auditoria read-only dos manifestos/logs. Se não houver registro claro de efeito visivelmente acionado após reload, peça somente essa prova focada. F2 permanece PENDENTE sem runtime; F3 permanece documental/playtest PENDENTE.

## Evidência e correções obrigatórias

- O primeiro retorno/ciclo 1 era só inventário; o ciclo 2 commitado avançou F1 e supersede esse estado: perfil isolado criado, três FX originais produzidos, hashes conferidos e parsing/runtime reportados. Não repetir criação nem instalação.
- F2 está corretamente parada: não há runtime MC 1.21.1 + NeoForge instalado. Não baixar/instalar nova instância sem autorização específica; produzir especificação e dependências, manter F1 independente.
- F3 é análise documental; o relatório declara Locomotion `All Rights Reserved`. Não baixar, redistribuir ou extrair código/assets; se não houver instalação privada legítima já acessível, manter execução PENDENTE.
- A matriz de licença foi corrigida no ciclo 2 com fontes upstream: Photon CC BY-NC-SA 4.0, LDLib LGPL-3.0 e Locomotion All Rights Reserved; port comunitário sem autorização não vai a produção. No próximo ciclo, apenas confira essa documentação por leitura se aparecer dúvida específica.
- A hipótese de modal do Blockbench foi refutada: processo não estava ativo. A telemetria nativa `tasklist` contornou ausência de `psutil`. Não reabra sem novo dado.
- Alterações em `Invoke-Design.ps1` e `runtime.mjs` foram atribuídas à inclusão de allowedRoots/allowedBranches para o checkout de laboratório; preserve os arquivos e não reescreva sem diff novo.

## Próxima etapa — revisão e gates restantes

1. Confirme worktree exclusiva, branch, HEAD, status/diffs/untracked, processos ativos e relação com D e demais worktrees. Não altere os outros checkouts nem saves pessoais. Salve nova rodada com pasta/data/hash, preservando relatório anterior.
2. Diferencie cada recurso: `presente no disco`, `instalado no perfil`, `carregado pelo runtime`, `conectado via MCP`, `usado no teste`, `saída reaberta`. Liste caminho, versão, hash, origem e evidência para cada estado. Um JAR em cache ou nome de ferramenta MCP não prova importação funcional.
3. Para qualquer falha nova, use formato `observação → hipótese → teste que distingue hipóteses → resultado → causa → correção → teste de regressão → transferência`. Os erros de licenciamento, processo Blockbench inativo e `psutil` já têm resolução documentada; não simule novo aprendizado repetindo-os.

### Auditoria de F1 já concluída

Confirme por leitura o commit, os hashes do perfil/FX, manifestos, log do cliente, telemetria e evidência de reabertura. Os dados relatados corrigem os erros da primeira rodada: licenças separadas por projeto, hipótese modal do Blockbench refutada por processo inativo e ausência de `psutil` resolvida com `tasklist`. Não marque visibilidade/qualidade de cada efeito como PASS sem prova visual de disparo/reload.

### F1 — somente prova visual focal se faltar

Perfil e efeitos já foram reportados como criados. Não os sobrescreva. Se faltar prova de uma propriedade, use uma rodada adicional identificada e o perfil existente, após confirmar branch/estado; não reinstale nem copie novamente os JARs.

Os três efeitos originais já existem. Não recrie. Se a auditoria do commit concluir que falta prova visual de disparo após reload, teste somente o efeito/fluxo sem evidência e preserve os demais como PASS:

- documente cena, câmera, resolução, seed, duração, renderer e protocolo baseline OFF/efeito ON;
- crie no editor real, salve projeto, feche/reabra, exporte artefato e registre se ele depende de Photon/runtime;
- acione no jogo pelo método oficial/documentado, valide spawn, tempo, orientação, cancelamento/repetição, reload de recurso e ausência de erro/crash;
- capture vídeo contínuo com horário/ticks e log do cliente, mais FPS/frametime médio e p95, memória se disponível; não confunda FPS do vídeo codificado com FPS real;
- compare no mesmo runtime a cena sem efeito e com efeito, anote custo visual e performance.

Não execute scripts baixados ou comandos opacos. Não alegue economia de tokens: pode comparar tempo de autoria medido com implementação de referência apenas se essa comparação for feita e descrita.

## F2 — Photon 2 oficial

Neste ciclo, primeiro corrija a matriz técnica com fontes oficiais e descreva dependências, versão de Minecraft/NeoForge/LDLib2, espaço, origem e reversão. Runtime ausente => **F2 PENDENTE**, sem download/instalação nesta rodada. Não use port comunitário para Forge 1.20.1 e não declare compatibilidade entre projetos v1 e v2 sem abrir/rodar artefato nos dois.

Prepare plano para repetir os mesmos três efeitos no Photon 2, com campos equivalentes e tabela `projeto | formato/export | dependências | abre em Photon 1.x? | executa em Forge 1.20.1? | prova | licença`. Execute somente quando o ambiente oficial estiver explicitamente autorizado e isolado.

## F3 — Locomotion

Continue apenas benchmarking documental de estados, transições, timing, famílias de armas, versão e licença, usando fontes oficiais. Não copie nomes proprietários, código, assets, animações ou binário. Sem build compatível já presente e autorização de uso privado verificável, marcar playtest como PENDENTE e não tentar backport para Forge 1.20.1.

## Saída e critérios

Entregue delta curto sobre o ciclo 2: auditoria de manifestos/logs, prova visual focal somente se ausente, decisões F2/F3 e recomendação. Cada linha deve ter `requisito | evidência | estado (PASS/FALHOU/PENDENTE) | limite | próximo passo`. F1 não volta a inventário/criação; F2 permanece PENDENTE sem runtime oficial; F3 permanece documental enquanto não houver playtest permitido. Sem integração, publicação ou limpeza. Entregue para revisão humana.

## Commit ao concluir a tarefa

Ao concluir esta rodada e antes do retorno final, faça commit local **somente** na branch F confirmada no preflight. Não faça commit se a branch estiver diferente, detached, ou se não conseguir separar com segurança os arquivos desta tarefa dos arquivos preexistentes/de outras frentes: nesse caso, pare e reporte os caminhos bloqueadores. Faça stage explícito apenas dos arquivos desta tarefa; revise `git diff --cached` arquivo a arquivo; nunca use `git add -A` ou `git add .`. Rode as validações pertinentes antes do commit, registre qualquer falha não resolvida, e não apresente tarefa incompleta como concluída. Após commitar, registre branch, hash completo do commit, mensagem, `git show --stat` e `git status --short --branch`. Commit é local; sem push, merge, rebase, cherry-pick ou limpeza de worktree.
