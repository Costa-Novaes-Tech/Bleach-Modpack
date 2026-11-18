# Auditoria dos retornos Antigravity A–E — 09/11/2026

## Escopo e critério

Auditoria independente dos retornos e artefatos A–E em 09/11/2026. Branches/worktrees conferidos; testes foram executados onde não havia risco de remover dados locais de QA. “Prosseguir” significa avançar na fase técnica indicada, não merge, promoção para produção ou aceite artístico/de produto. Nenhum código foi alterado nesta auditoria.

## Veredito executivo

| Frente | Veredito | Pode avançar para | Gate ainda aberto |
| --- | --- | --- | --- |
| A · Quincy | **QA de fonte/cliente e suítes reportados PASS; revisão do candidato liberada, homologação do JAR empacotado pendente** | revisão técnica do diff isolado | A7 usou `runClient` userdev; digest de conteúdo final difere do par A6 e precisa ser correlacionado |
| B · P0/Rukia | **Lifecycle Forge reproduzido em dois processos; logs brutos e 307 GameTests por processo presentes** | encaminhar contratos P0 a E e implementar proteção aprovada | cliente TCP pendente; duração específica de 30 min para proteção do drop não foi definida pelo usuário |
| C · Consolidação documental | **21 backlinks e hashes reconciliados; pacote documental pronto para revisão, checker precisa um hardening pequeno** | revisão humana do diff documental | checker aceita escopo vazio como PASS; 18 links históricos internos + 51 fora do diff permanecem |
| D · Laboratório 3D/animação | **Blockbench real e transferência de diagnóstico comprovados em laboratório** | avançar exercícios D4/D5 no laboratório | GeckoLib runtime/Forge pendente; não integrar/generalizar exports ainda |
| E · Shunpo/mentor | **GameTests 303/303, regressões 194 e build reportados PASS; serviço piloto demonstrado server-side** | revisão do código de Shunpo e fechar testes de borda | Mentor incompleto, cliente pendente, colisão/abismo e alguns estados não testados no serviço real |

## A — Quincy / Vollständig / flecha

**Prova recebida:** relatório A0–A5 informa baseline 176 regressões, suíte Forge 299/299, vídeos contínuos a 20 FPS, telemetria 0–8 ticks, quatro disparos sucessivos e empacotador com caso negativo. JAR candidato informado: 19.234.152 bytes, SHA-256 `3fed3c468b3d0a92bad15a070d7c772b084606450c46f0a2c10158b58938ca16`; manifesto de 134 entradas. O log de processo mostra que a primeira chamada de `runClient` ficou no menu por falta de flags e foi encerrada; depois a execução correta com `-PbenihimeQa=true -PquincyVollstandigQa=true -PqaAutoExit=true` foi iniciada, seguida de relato de conclusão e geração de mídia.

**Verificação independente:** `./gradlew.bat check build runGameTestServer --console=plain` concluiu com exit 0; regressões 176/176 e Forge GameTests 299/299. Manifesto: 134/134 hashes e tamanhos corretos. MP4 contínuo: H.264, 1280×720, 20 fps, 1,25 s. Os cinco `debug-*.log.gz` descomprimiram sem erro. Inspeção de `release-front-t0.png` mostra a ponte visual no tick 0; telemetria passa a registrar entidade depois (relTick 3), distinção compatível com a prova visual de quadro inicial.

**Ressalva de proveniência:** o relatório cita JAR de 19.234.152 bytes, SHA-256 `3fed3c468b3d0a92bad15a070d7c772b084606450c46f0a2c10158b58938ca16`. O build independente refez JAR do mesmo tamanho, mas com SHA `c82d6df6e475cf28dc4bbb33106ae0fc9e54d98eaf61aa0261e0e29ae1298de1`. A aprovação de código/testes não identifica automaticamente qual JAR foi coberto pelo client QA recebido. **Decisão:** A avança para revisão técnica; homologação visual aguarda correlação e repetição do cliente no artefato identificado. Sem mudanças no kit Quincy por D ou por esta auditoria.

## B — P0/Rukia/Asauchi

**Prova recebida:** relatório detalha `check build` (176 regressões), 307 GameTests, 6 fixtures válidas e duas rejeições negativas. Descreve GameTestServer Forge sequencial, PIDs 27296/25240, mesmo diretório Anvil, `.dat` reais, item de chão recarregado, deltas zero após rediálogo, `CraftingMenu` com ingredientes consumidos e coop FakePlayer sem vazamento de quest/SP. Hash do JAR indicado: 19.233.201 bytes, `DD3C408D16DBAE6CA460392B1417A7C2E5A04CCFC6018AA163364E5342C5A7B9`.

**Verificação independente:** `./gradlew.bat check build runGameTestServer --console=plain` no checkout design saiu 0; regressões 176/176 e GameTests 307/307. O validador positivo confirmou 6/6 fixtures. O summary JSON é legível e reporta `verified=true`, dois PIDs distintos, exit 0 e `PHASE_2_COMPLETED_SUCCESS`.

**Limite:** não repetimos o ciclo de dois processos porque `run_forge_server_restart_lifecycle.py` apaga dois arquivos `.dat` de jogador de QA antes da execução; isso seria destrutivo aos dados existentes. Inspeção do script confirma duas chamadas sequenciais ao GameTestServer, mas stdout bruto não é persistido como arquivos; o JSON é resumo, não log completo. Não há prova de dois clientes gráficos/TCP. **Decisão:** B avança tecnicamente para fechamento P0, sem aceite de produto de M11/M13. Para repetição segura, o Antigravity deve usar cópia isolada do world QA e reter logs brutos.

## C — documentação e arquivamento

**Prova recebida:** HEAD informado `bf500607`, merge-base `662239f1`; escopo declarado apenas `Docs/poderes`, zero staged, 5 modificados, 274 deletados e 283 não rastreados. Manifestos discriminam 249 movimentos, 27 itens de QA e hashes. Relata 3.072 links locais, 3.054 válidos, zero novos quebrados, zero erro de caixa/âncora e 18 falhas históricas. Também identifica explicitamente **21 referências externas em 10 arquivos para caminhos antigos**.

**Verificação independente:** os hashes/tamanhos dos 249 destinos do manifesto bateram 249/249. O JSON registra 21 backlinks para paths antigos em 10 arquivos. A tentativa de rodar `tools/audit_link_checker.py` falhou porque a fonte do checker não existe neste checkout, embora o resultado JSON exista. A auditoria anterior declarou escopo interno `Docs/poderes`; os 21 backlinks estão fora dele e portanto são regressão de navegação global, não contradição com aquele resultado interno.

**Decisão:** conteúdo movido preservado, mas C não está pronto para integração. Próximo passo de desenvolvimento: corrigir os 21 backlinks, incluir o verificador reproduzível no pacote ou documentar sua origem, então refazer auditoria global do diff. Nenhuma remoção ou reversão aprovada/executada.

## D — laboratório de autoria 3D/animação

**Prova recebida:** relatório D1–D5 declara pipeline local, fontes `.bbmodel`, GeckoLib JSON, renders/vídeos de 4 famílias de armas, locomoção, transferência lança/clava, armaduras, mob e transformação astral original. Declara métricas e pontuação 8/8 por ciclo, tempo ativo de 42 minutos e ausência de correções externas. Confirma MCP Blockbench indisponível sem abrir a UI e autorizar módulo `net`.

**Verificação independente:** `generate_bokken.py --check` e `d2_weapon_rigs.py --check` passaram. O render library concluiu exit 0. Oito MP4 D2/D4/D5 são H.264, 1280×720, 20 fps, durações entre 1,2 e 7,5 s. Contact sheets mostram protótipos procedurais (figura simples e geometria em blocos), adequados a teste de pipeline, não arte final.

**Limite/decisão:** tentativa de importar `.bbmodel` pelo MCP expirou; status inicial informava Blockbench 5.2.2 sem projeto ativo. Não há prova de abertura/playback real em Blockbench ou cliente Forge. D avança como laboratório de geração e QA, condicionado à validação real antes de transferir integração ou generalizar treinamento. Kit Quincy continua fora do escopo. Os outputs de render foram atualizados nesta auditoria; scripts e fontes não foram alterados.

## E — Shunpo/mentor

**Prova recebida:** relatório de processo discrimina três falhas de compilação/teste (acesso à stamina, método de guarda, import de `DodgePolicy`) e correções; depois informa `test` exit 0 e `check` exit 0 com 194 regressões. Descreve compra autoritativa de 100 SP, idempotência, contexto de mentor, validação C2S, varredura de colisão/abismo, custo/cooldown e maestria. A matriz lista coop, saldo insuficiente, repetição, contexto, pacote malformado, parede, abismo e outros testes. O próprio relatório registra quatro gates: NPC ausente do roster, tela de mentoria ausente, tracking de 3 esquivas não implementado e decisão P0/migração/balanceamento.

**Verificação independente:** `./gradlew.bat test check runGameTestServer --console=plain` terminou exit 1. A tarefa `regressionTest` passou 194 cenários, mas Forge iniciou 300 GameTests e falhou um: `shunporefusesnonshinigamiorunlearned`. A fixture usa helper que registra Shunpo nível 1 e depois tenta zerar por `setSkillLevel(...,0)`, que só aumenta nível; logo o teste está mal preparado e não demonstra falha do serviço. Ainda assim, a suíte obrigatória está vermelha até corrigir a fixture e repetir.

**Cobertura:** o teste offline de maestria copia as condições no teste em vez de chamar `ShunpoService`/prática. Os GameTests novos cobrem recusas, não caminho positivo de movimento, custo de PE/stamina, cooldown após mover, colisão/abismo no serviço ou maestria conectada ao deslocamento. Os gates declarados de roster/NPC, UI e tracking continuam abertos. **Decisão:** E fica em correção e expansão de cobertura; não aprovada para promoção/integração. Próximo: fixture de jogador realmente sem skill, testes positivos do serviço, então repetir `test check runGameTestServer` e provar fluxo de mentoria/client.

## Ordem recomendada de continuação

1. **E:** corrigir fixture, completar testes positivos de execução/custo/colisão/maestria e obter GameTests verdes.
2. **C:** corrigir os 21 backlinks e restaurar verificador reprodutível; revisar diff documental antes da integração.
3. **A:** correlacionar hash de JAR, manifesto e client capture; repetir cliente no JAR identificado.
4. **B:** preservar cópia isolada do save, reter stdout/stderr de ambos processos e repetir apenas se precisar confirmar o lifecycle; encaminhar contratos P0 comprovados a E.
5. **D:** abrir/importar no Blockbench real e validar playback no runtime Forge/GeckoLib antes de integrar assets ou procedimento.
6. **Limpeza:** adiada até encerramento das frentes e desenvolvimentos prioritários, conforme decisão do usuário. Esta auditoria não executou integração, remoção, commit ou testes.

## Atualização dos retornos seguintes — A6–A8, B6–B8, C0–C4, D6–D9, E0–E6

Esta seção atualiza os vereditos acima com os novos relatórios e anexos recebidos em 09/11. Resultado alegado pelo Antigravity é separado da conferência read-only feita agora; nada foi integrado.

### A — Quincy A6–A8

- O JAR atual no worktree corresponde ao relatório: 19.235.648 bytes, SHA-256 `f7ca21428dffde6046161fdef3810f473c9f3d07c800bc6834bace0fc8b678aa`. O manifesto A7 está no checkout e lista 136 itens (137 arquivos na pasta incluindo o próprio manifesto). O relatório declara `check build runGameTestServer` exit 0, 176 regressões e 299 GameTests, e `runClient` exit 0 com duas capturas contínuas H.264/20 FPS, cinco tiras e prancha.
- O relatório A6 resolve a diferença entre os dois JARs antigos: os hashes ZIP divergiram por timestamps, enquanto o digest normalizado declarado para aqueles dois artefatos coincide (`9356eba3…`). Porém o digest normalizado A8 é outro (`2f71802e…`) e o JAR final é maior. O relatório não explica a mudança de conteúdo em relação ao par A6.
- O próprio relatório informa que `runClient` roda em `userdev`, carregando `build/classes/java/main` e `build/resources/main` diretamente. Portanto A7 comprova sessão gráfica sobre o código-fonte compilado, mas não que o JAR empacotado de 19.235.648 bytes foi carregado. **Veredito:** A avança para revisão técnica, testes automatizados e QA de fonte estão documentados; falta correlacionar digest A8 com fontes/recursos e executar smoke no pack/JAR realmente empacotado antes de homologar o artefato. Não chamar o JAR de client-tested ainda.

### B — lifecycle P0 e decisão M11/M13

- Conferidos o JAR informado (19.233.371 bytes, SHA-256 `09A32D023BD866D5459F6758C32EED8A1AD0AF1F78ADF0E5484036F7E5F179D1`), summary e quatro logs brutos. Summary declara mundo original preservado (86 arquivos), cópia isolada identificada, PIDs distintos 9540/4228, exit 0 em ambos e deltas zero. Cada stdout tem ~336 KB, stderr vazio; ambos contêm “All 307 required tests passed”. Isto fecha a lacuna anterior do lifecycle server-side com evidência adequada.
- O relatório reconcilia recuperação via `CraftingMenu` com consumo dos cinco ingredientes, uma Asauchi e início de MAIN-SUB-02; coop é provado com dois FakePlayers, não dois clientes TCP. `check build`, 176 regressões e 307 GameTests PASS são reportados. Não repeti o ciclo para evitar sobrescrever o world isolado e logs existentes.
- A decisão humana M11/M13 foi recebida nesta conversa: receita de bancada temporária durante Karakura com proteção para o drop, retirada quando Ōetsu estiver implementado/homologado em Soul Society. O relatório cita `setExtendedLifetime()`/30 minutos como próximo passo, mas o prazo de 30 minutos não foi escolhido pelo usuário. **Veredito:** B6–B8 pronto para revisão técnica; proteção aprovada em princípio, prazo concreto deve ser apresentado como parâmetro técnico para revisão ou escolhido com fundamento no contrato existente. Cliente gráfico/TCP continua pendente.

### C — consolidação documental e checker

- O relatório C0–C4 apresenta snapshot prévio, tabela de similaridade (276 itens), 21 backlinks corrigidos em 12 chamadores, fixtures 5/5, escopos de link-check e reconciliação de 249 documentos + 27 itens QA. 18 falhas históricas Benihime e 51 referências preexistentes fora do diff são listadas separadamente. A tabela global soma 3.975 locais válidos de 4.044; “0 novas” não significa “zero quebradas no repositório”. O diff final declara 17 modificados, 274 deletes (movimentos/QA) e 315 untracked, sem staged.
- Conferi o fonte do checker e o JSON self-test. As cinco fixtures alegadas incluem link válido, missing file, case mismatch, anchor ausente e URL externa. Porém executei o checker em diretório de auditoria sem Markdown: retornou 0 arquivos, 0 links, `overall_verdict: PASS`, exit 0. **Defeito reproduzido:** escopo vazio/erro de caminho pode ser reportado como sucesso. Os escopos reais C3 têm contagens substantivas no JSON, então isso não invalida os resultados reportados para eles; invalida a robustez do checker para uso geral.
- **Veredito:** backlinks e preservação documental podem ir para revisão humana; antes de integrar o próprio checker, exigir que seleções vazias falhem (ou opção explícita `--allow-empty`) e repetir self-test + escopos usados. As 69 ocorrências históricas (18 dentro do arquivo histórico Benihime e 51 fora do diff) permanecem conhecidas e discriminadas; não as tratar como novas.

### Atualização C — hardening R3 retornado em 10/11/2026

- O retorno afirma causa raiz reproduzida na versão R2: escopo sem arquivos Markdown produzia `PASS`/exit 0 por coleção vazia. R3 introduz validação explícita de escopo; vazio/inválido falha por padrão (exit 2), e `--allow-empty` só permite diretório existente vazio com `WARN_EMPTY_SCOPE`; caminhos inexistentes e arquivos não-Markdown continuam falhando.
- Conferi read-only no checkout documentacao os artefatos citados. SHA-256 do checker R3: `3a02ca7dc14e1f1b3dcbad85d855a41308f6545fec53b1fdf8a125daeb99ab6a`, igual ao registrado no relatório. Snapshot R2 confere `1ae424fdfc35d9614c32fe9917227e8c8b4132f74b9453bd2fc804f307172a34`. JSON de self-test existe, tem 12 casos e marca `all_12_fixture_cases_passed=true`, `cleaned_up=true`. O resumo consolidado contém cinco escopos substantivos e dois controles vazios; contagens/vereditos conferem com o retorno: global 472 arquivos/4.721 links, 0 falhas novas, 18 Benihime e 51 históricas externas; vazio default exit 2/FAIL e opt-in exit 0/WARN.
- Limite da auditoria desta conversa: li e conferi hash/estrutura dos artefatos/JSONs, mas não reexecutei o script nem acessei independentemente o Git da worktree documentacao nesta rodada. Os contadores PASS nos JSONs permanecem prova reportada pelo Antigravity, com artefatos inspecionados, não uma nova execução independente minha.
- **Veredito atualizado:** defeito específico de falso PASS está documentalmente bem coberto e o hardening R3 está pronto para revisão de código/checker. **A frente C inteira não está aprovada para integração/arquivamento:** o checkout ainda declara 17 modificados, 274 deletados e 318 untracked; 247 docs foram movidos e 21 duplicatas removidas, além de 21 backlinks corrigidos em 12 chamadores. Isso é um pacote amplo de limpeza/movimentação e requer revisão humana posterior, mantendo a decisão do usuário de adiar limpeza até as demais frentes e desenvolvimentos principais terminarem. Nada deve ser promovido, copiado ou removido nesta etapa.

### D — Blockbench e pipeline

- O novo relatório afirma e documenta operação real do Blockbench 5.2.2 via MCP: cópia descartável aberta, oito problemas estruturais corrigidos (cubos órfãos/UV degenerada), `check_model` em zero, animação de 13 keyframes e 15 poses em três ângulos, arquivo salvo com SHA. D3 inclui controles A/B de causas distintas para kanabo e transferência do diagnóstico para lança.
- A tentativa de export `bedrock` pode abrir diálogo nativo e travar a ponte; após isso a sessão exige autorização manual na UI. A criação `.geo.json` Bedrock 1.12 foi feita pelo compilador/script local, não prova execução do export/runtime GeckoLib no editor. O próprio relatório classifica Forge runtime como PENDENTE e diz que exigiria registro de asset/classe no código de produção, corretamente fora do laboratório.
- **Veredito:** D pode avançar no currículo e exercícios isolados; a validação de modelagem no Blockbench e método de transferência agora têm evidência mais forte. O rótulo “Export GeckoLib PASS (Dual)” deve ser entendido com ressalva: projeto GeckoLib salvo + `.geo.json` compilado por script, sem load em runtime. Não promover assets nem afirmar playback Forge.

### E — correção do teste e Shunpo

- O log `latest.log` no worktree termina com “303 GAME TESTS COMPLETE — All 303 required tests passed”. O relatório registra `test`, `check` (194 regressões), `build` e `runGameTestServer` exit 0; o JAR atual bate com o SHA reportado (19.878.861 bytes, `26f5b1dd1905cd79e11208bea30aa598ecf952b5b91d0fae5bc94ed7aa1be8f6`). A fixture agora cria Shinigami nível Shunpo zero; o teste chama `ShunpoService.execute` e confere posição/PE/stamina/cooldown/Mastery inalterados. Também há caminho positivo de 6 blocos, custo 8 PE/10 stamina, cooldown 100 ticks, Mastery +0,5 e retry recusado.
- Há GameTests reais adicionais para stamina exaurida, guarda, cheat de custo e entrada direcional malformada. Entretanto a própria matriz classifica colisão/abismo, deslocamento curto, coop e save legado como `MvpRegressionTest`/lógica offline; eles não demonstram a colisão e a persistência atravessando `ShunpoService` no motor. PE insuficiente, morto/espectador/montado, transformação, parede/abismo com posição e custo, nem cliente conectado têm teste de integração descrito.
- O serviço passou a chamar `teleportTo(...)` e imediatamente `setPos(...)`; o relatório justifica a segunda chamada pelos FakePlayers/GameTests. Como não houve jogador conectado/cliente gráfico, o efeito real dessa dupla atualização continua sem validação. Não é regressão comprovada, mas requer teste de sincronização ou justificativa técnica antes de fechar comportamento client-server.
- Roster, tela de mentor e tracking de três evasões permanecem ausentes; custo de 100 SP e conversão dos ranks legados continuam piloto/decisão P0. **Veredito:** fixture corrigida e fatia server-side do Shunpo pode voltar à revisão de código; não aprovada como fluxo de mentor/produto nem como comportamento visual/rede. Próxima bateria deve cobrir serviço real em colisão/abismo/PE insuficiente e testar movimento com jogador conectado; manter os outros limites como pendências explícitas.

### Fila revisada após estes retornos

1. **A:** confirmar o conteúdo do JAR A8 versus digest normalizado anterior e rodar cliente empacotado, ou reclassificar a alegação como QA userdev.
2. **C:** checker R3 corrigiu o falso PASS por evidência declarada e inspecionada; revisão técnica do checker pode prosseguir. O diff amplo de arquivamento/movimentação continua aguardando revisão e permanece fora de integração/limpeza até encerramento das demais frentes e desenvolvimentos prioritários.
3. **E:** revisão de código do `setPos`/teleport; cobrir colisão, abismo e PE insuficiente no serviço real; testar sessão de cliente antes de reivindicar sincronização/input.
4. **D:** seguir D4/D5 no laboratório, mas demonstrar import/export e runtime GeckoLib em ferramenta compatível antes de promoção.
5. **B:** lifecycle P0 e proposta de recuperação estão provados server-side; implementar proteção do drop conforme decisão M11/M13, mas tratar “30 min” como parâmetro a fundamentar. Cliente TCP continua pendente.
6. **Limpeza:** permanece adiada até o encerramento das frentes e desenvolvimentos prioritários.

## Atualização — retornos A, B, D, E e F em 10/11/2026

Esta seção registra os novos relatórios/anexos enviados pelo usuário em 10/11. Números são resultado relatado pelo Antigravity, exceto quando explicitamente indicado como conferência documental. Os checkouts permanecem separados; contagens de GameTests entre branches não devem ser somadas nem comparadas sem a mesma base.

### A — Quincy: hash reconciliado; cliente empacotado ainda pendente

- Relatório atualizado na branch `codex/quincy-vollstandig-refino-v11`, HEAD `9eb6a057b757e6b3e477ebaff447d8379922ffa1`. Alega 176 regressões e 299 GameTests PASS, smoke do JAR empacotado até TitleScreen (63,3 s, exit 0) e digest normalizado de 1.250 entradas `9aeef65f7c8f88947f7895da5b84857f2c2e5352d97ebb29ab3bd971329a3771`.
- Explica +1.496 bytes no JAR como inclusão de 611 linhas de testbench A7; timestamp do manifesto explica variação do hash bruto entre builds. QA visual A7 produziu 37 PNGs, 2 MP4s, tiras e manifesto reportado 136/136, mas o `runClient` foi `userdev`, não o JAR empacotado. O relatório corretamente mantém playtest visual empacotado PENDENTE.
- Conferência independente dos artefatos de mídia/hash não foi feita nesta rodada. O relatório não fornece o SHA-256 bruto do JAR final associado ao smoke/capturas; deve ser acrescentado. O histórico também contém uma validação inicial de manifesto com exit 1 seguida de uma final com exit 0, sem causa do primeiro exit, e um “negative case” do empacotador com exit 1 sem critério esperado explícito.
- **Veredito:** pronto para revisão técnica do diff e evidências; não homologado visualmente como pacote final. Próximo gate: SHA bruto e cadeia de artefatos; playtest manual/interativo no JAR empacotado identificado e inspeção visual humana das capturas.

### B — Asauchi/P0: drop protegido implementado e lifecycle renovado

- Relatório informa checkout `Bleach-Modpack-design`, branch `codex/senbon-hakuteiken-blockbench`, HEAD `25a40371c2dc51cab085bf882e740ebc7a5fd676`; JAR 19.240.137 bytes, SHA-256 `1F62560B395045BE43477CFCBAFDDC92721215E6AFA420885E70BBDCAD7F43E0`.
- Regra de drop protegido é limitada à Asauchi inicial quando inventário cheio; relatório declara `setExtendedLifetime()`, `age=-6000`, lifespan 6000, equivalente a 12.000 ticks/10 min e persistente em NBT. Os testes alegados cobrem 9 contratos, fallback de bancada, pickup/expiração/relog/duplicação/escopo e 2 processos de servidor em cópia, PIDs 18388/26540, deltas zero. Reporta 316 GameTests e 176 regressões PASS.
- A escolha de **10 minutos** é recomendação técnica do Antigravity, fundamentada em overflow de `short` para 30 min; não foi um prazo escolhido pelo usuário. M11/M13 aprova fallback temporário e proteção de drop; manter 10 min como parâmetro para revisão, não como decisão humana ratificada. Coop foi testado com FakePlayers; TCP/cliente gráfico continua PENDENTE.
- O anexo começa com `check HollowBossEntrance for damage` exit 1, seguido por nova execução completa reportada PASS, mas o relatório não explica se esse check é cenário coberto, falha esperada ou teste alheio à B. Solicitar mapeamento comando→log→asserção. Conferência independente dos novos arquivos/hash não realizada nesta rodada.
- **Veredito:** implementação/testes server-side prontos para revisão técnica; não homologado como fluxo interativo/multiplayer real nem política final de duração. Fallback não deve ser removido até a rota canônica de Ōetsu estar implementada e homologada.

### C — checker R3

- Atualização R3 já registrada acima: 12 fixtures e sete escopos declarados; falso PASS de vazio corrigido. Hashes e JSONs foram inspecionados read-only, sem reexecução independente. **Veredito:** checker pode ir para revisão técnica; reorganização documental física, 274 deletes e 318 untracked continuam congelados para revisão/limpeza futura.

### D — Blockbench/GeckoLib: ida-e-volta real e gait no cliente; combate ainda não

- Retorno da rodada `rodada-20261110-0920-geckolib-forge`, worktree `antigravity_lab_qa_modpack`, branch correspondente, HEAD `662239f1e08cdc7f838b32941daaa7f9d2b6687e`. Declara Blockbench 5.2.2, GeckoLib plugin 4.2.5 e runtime 4.8.4/Forge 47.4.10.
- Prova relatada: cópia de espada longa com 29 cubos/22 ossos/4 clipes, export pelo codec GeckoLib, reabertura e lint 0 issues; vídeo viewer de 3 ângulos. Exercício de lança de duas mãos corrigiu colinearidade, ancoragem e clipping e inclui baseline vs correção. Cliente Forge usou `HollowEntity` autorizada, com três passagens de marcha e framebuffer; isso prova gait da Hollow no runtime, não armas/ataques dos rigs no cliente. O relatório reconhece explicitamente que armas de laboratório não foram registradas no mod.
- Limites: nenhuma homologação de combate em runtime; confirmar abertura/execução contínua e coerência de export. Ticks descritos (80–454, cerca de 18,7 s de simulação a 20 TPS) e vídeo de 188 frames/9,4 s a 20 FPS não se reconciliam sem explicar frequência de captura/retiming. `combat.jsonl` citado não demonstra dano/ataques; série anterior conhecida continha somente `CIRCLE` e zero hit/pass/attempt, devendo ser vinculada ou substituída. O retorno declara status Git como zero alterações em áreas de produção, porém o inventário F no mesmo worktree lista `Invoke-Design.ps1` e `runtime.mjs` modificados; inspecionar esses diffs antes de declarar worktree limpo.
- **Veredito:** D pode avançar para o próximo exercício isolado do currículo (armaduras) e correções de evidência; assets de armas não estão homologados para integração. Para fechar o gate de combate, provar ataque/animação de arma em runtime real e métricas de interação/dano em cenário autorizado, sem registrar conteúdo de produção só para laboratório.

### E — Shunpo: cobertura server-side ampliada; mentor e cliente continuam piloto

- Relatório declara branch `antigravity_maestria_mentor_shunpo`, base/HEAD `662239f1`, Forge 47.4.10, Java 17, JAR 19.885.277 bytes SHA `C389C7C710E0F4E7FC2A8C288C11B40A0E27A236FCA31AA52995769048626AFC`. Histórico mantém visíveis 6 tarefas iniciais que falharam e foram corrigidas; fechamento reporta 316/316 GameTests, 194 regressões e build PASS.
- 20 GameTests do serviço real cobrem execução/custos/maestria/cooldown, input repetido/malformado, recursos insuficientes, paredes/teto/abismo, dois FakePlayers, disco NBT temporário e migração. A revisão justifica `teleportTo + setPos` para posição síncrona em FakePlayer; não substitui teste visual em cliente conectado. O duplo toque 300 ms permanece PENDENTE de playtest gráfico.
- Mentor continua incompleto: não há NPC no roster, GUI `MentorScreen` nem tracking servidor das 3 esquivas; compra contextual/100 SP é piloto e custo/legacy progression requer decisão humana P0. Relatório chama o JAR de “homologado”, mas a classificação correta é candidato tecnicamente validado server-side, não produto completo.
- **Veredito:** pronto para revisão de código e próxima bateria client/input. Não homologado como Shunpo visual/jogável completo ou sistema de mentor. Não alterar custo, gates econômicos ou campanha sem decisão.

### F — laboratório de ferramentas: inventário concluído, nenhum efeito ainda testado

- Relatório ciclo 1 no worktree D, HEAD `662239f1`. F1 localizou runtime Forge 1.20.1 e Photon Editor 1.1.17 + LDLib 1.0.42 em cache, mas o perfil `profiles/photon` não existe e os três FX descritos ainda são especificações; nenhum foi criado/testado. F2 não tem NeoForge 1.21.1 e ficou PENDENTE sem download. F3 é análise documental de Locomotion; binário não foi baixado. Blockbench MCP falhou com timeout de 61 s/porta 8787 em `CLOSE_WAIT`.
- **Erro de licença a corrigir no relatório:** a matriz atribui GPL-3.0 a Photon. Fontes oficiais atuais identificam Photon como CC BY-NC-SA 4.0 (licença exibida como “Custom” no CurseForge); LDLib aparece como LGPLv3. Conteúdo autoral produzido usando Photon não é abrangido pela licença do mod. Corrigir a matriz antes de se apoiar nela. A licença Locomotion All Rights Reserved e exigência de permissão para redistribuição permanecem relevantes.
- **Veredito:** F0/inventário e documentação comparativa podem ser aceitos como ciclo inicial; F como laboratório não está operacional nem homologado. Pode avançar para F1 criando perfil local separado somente com runtime/JARs já cacheados e mundo descartável; nenhum JAR em modpack de produção. F2 continua bloqueada por ausência de runtime externo; F3 deve permanecer documental até licença/ambiente permitirem execução.

### Fila atualizada e critérios de avanço

1. A: revisão de hash/raw JAR e depois playtest humano do JAR empacotado.
2. B: revisão de diff, esclarecer exit 1 de `HollowBossEntrance`, rever duração de 10 min; depois cliente real/TCP se necessário.
3. C: revisar checker R3; manter movimentos/remoções à espera da fase de limpeza futura.
4. D: corrigir amostragem temporal e status Git; avançar D6 como laboratório, manter integração de combate pendente.
5. E: revisão técnica do serviço e teste gráfico do duplo toque; mentor segue roadmap separado com gates de NPC/UI/tracking e decisão econômica.
6. F: corrigir licença no relatório; prosseguir F1 no perfil isolado existente/cacheado; Photon 2 requer novo runtime e decisão separada; Locomotion permanece referência documental.
7. Nenhuma frente está globalmente completa/homologada para integração/merge. Limpeza segue adiada até encerrar frentes e desenvolvimentos principais.
