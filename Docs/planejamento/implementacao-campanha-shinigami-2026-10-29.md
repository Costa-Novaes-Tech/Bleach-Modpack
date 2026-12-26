# Campanha Shinigami — implementação inicial

Data: 29/10/2026. Base: M13/10.32, commit `99064862`. Esta entrega implementa o catálogo de 28 missões e a seleção por personagem/contexto/progresso. As fichas narrativas continuam em [M13](../game-design/13-campanhas-e-sidequests.md); este arquivo descreve a integração executável.

O estado atual dos dois arcos, incluindo as etapas restantes e a configuração de mapa, está no [guia de implantação M13](implantacao-missoes-shinigami-m13.md). Os registros datados abaixo preservam as entregas anteriores.

## Quarta missão por etapas — 10/11/2026

`MAIN-SUB-04` v2 começa após Chad. `bleachmod:npc_urahara` (`urahara` / `karakura_loja`) oferece e apresenta o caso. O aceite vincula o UUID de Urahara à oferta. A navegação usa outro UUID, de `bleachmod:npc_kon` (`kon` / `karakura_escola`), no Overworld. Os pontos autorados têm preferência. Sem pontos conhecidos, o servidor posiciona NPCs persistentes em terreno carregado, com o ponto de Kon a aproximadamente 60–72 blocos da loja. Esses pontos provisórios não incluem construções.

O primeiro objetivo é ir à escola e iniciar pelo Diário de Missões. O alcance existente de 48 blocos limita o início e o servidor exige a instância contextual de Kon carregada. Um início válido cria o `bleachmod:hollow` da tentativa, revela a segunda etapa e troca a bússola para o ator. Morte do jogador ou perda do alvo encerra a luta, preserva o aceite e devolve a bússola à escola. A retomada é manual pelo diário. Vitória pessoal válida registra o epílogo de Kon, limpa o destino e disponibiliza Grand Fisher. O incidente é um marco de campanha sem recompensa adicional.

A definição canônica antiga `04.json` recebe backup e migra para v2. Conclusões e definições customizadas são preservadas. Uma luta antiga em andamento precisa ser reiniciada na escola. O objetivo `PANEL_START` requer cliente e servidor com protocolo `2.38`. A campanha desde o início ainda depende do Shrieker em `MAIN-SUB-03`.

[Cenários e capturas de QA](../qa/quests/2026-11-10-kon/README.md).

## Terceira missão por etapas — 10/11/2026

`MAIN-SUB-03` v2 exige concluir Orihime. O NPC que oferece e inicia é `bleachmod:npc_sado_yasutora`, ID de diálogo `sado_yasutora`, no Overworld com `QuestContext:karakura_periquito`. A oferta usa a instância autorada quando presente. Sem âncora conhecida, o servidor cria uma instância persistente em terreno carregado e adequado depois da liberação. O aceite conserva o UUID do Chad na bússola. Outros NPCs e outras instâncias de Chad não confirmam o diálogo daquela tentativa.

Aceitar → confirmar a apresentação do periquito com Chad → vencer o Shrieker da própria tentativa → ler o desfecho e liberar o caso de Kon. A bússola passa de Chad ao ator de combate quando ele é criado. Se a tentativa perder o ator em área carregada, volta a apontar para Chad e a retomada exige confirmação dele. A morte do jogador segue a regra padrão de falha da missão. Vitória válida conclui imediatamente. O catálogo permanece com `bleachmod:story_shrieker` reservado e o confronto fica pendente até a entidade própria existir. `03.json` canônico v1 recebe backup e migração. Conclusões e definições customizadas são preservadas.

[Cenários e capturas de QA](../qa/quests/2026-11-10-chad/README.md).

## Acidwire — boss próprio integrado em 03/11/2026

O ID reservado `bleachmod:story_orihime_brother` agora registra `AcidwireEntity` e remove o impedimento de conteúdo da segunda quest. A definição e o progresso v2 permanecem compatíveis; o jogador que já concluiu a introdução pode usar **Tentar novamente**, sem migração ou repetição da conversa. Modelo/textura/animações vêm da cópia integral de `Acidwire.bbmodel` fornecida pelo usuário, em `tools/models/source/acidwire.bbmodel`. O exportador reproduzível é `python tools/models/acidwire.py --check`.

A entidade tem renderer GeckoLib próprio, barra de boss e colisão de torso de 1,7 × 2,7 blocos. A cauda faz parte do modelo visual, não de uma hitbox adicional. Parâmetros provisórios: 160 HP, 6 HP de dano base, velocidade 0,25, golpe de 20 ticks com contato no tick 11 e cooldown de 36 ticks; alcance de 2,5 blocos. O golpe usa o clipe fornecido e valida alcance, direção, linha de visão e alvo no servidor. Pode ser evitado saindo do alcance ou cobrindo-se. Não destrói blocos nem ataca a Orihime/NPCs. Em encontros pessoais, sua IA busca somente o proprietário; vitória também continua vinculada à tentativa pessoal. Dano externo pode matar o boss, mas sem crédito válido libera nova tentativa em vez de pular a luta.

O boss não concede XP na morte: os 100 XP de teste continuam na conversa final, uma única vez. Não foram adicionados itens/skills/formas como recompensas. Os valores não são uma ficha canônica completa do personagem e precisam de calibração com jogador de início de campanha. [Evidências e testes](../qa/boss/2026-11-03-acidwire/README.md).

## Segunda missão por etapas — 03/11/2026

MAIN-SUB-02 usa versão 2: aceitar no Journal → encontrar a segunda Rukia (`karakura_orihime`), junto da Orihime → confirmar diálogo → combate → retornar à mesma Rukia → concluir e receber 100 XP vanilla provisórios → liberar MAIN-SUB-03 (Chad). Não existe recompensa específica definida anteriormente. Antes da integração do Acidwire descrita acima, o boss `bleachmod:story_orihime_brother` ficou bloqueado por escolha explícita do usuário: a conversa permanecia concluída, mas combate/recompensa/Chad não eram pulados nem se usava inimigo substituto.

A segunda dupla é persistente, compartilhada e distinta da Rukia inicial. Locais autorados têm preferência; sem eles, procura chão carregado próximo, sem alterar terreno, e cria Rukia/Orihime juntas. Não cria casa/cenário. Progresso e UUID da Rukia são pessoais.

As duas primeiras missões preservam etapas na morte. Durante combate perdido, alvos anteriores são limpos e a tentativa recebe UUID novo. Vitória preserva retorno. Alvo morto sem crédito válido ou descartado permite nova tentativa; ator/posição são persistidos e reconciliados apenas em espaço carregado, sem carregar chunks. Objetivos/recompensa/Chad são conferidos no servidor.

A definição original reconhecida de `02.json` é migrada com backup `02.json.pre-stages.bak`; customizações permanecem intactas. Progresso da definição anterior reconhecida é religado com tentativa nova; sucesso anterior permanece, sem conceder XP automaticamente a conclusões históricas. Clientes e servidor requerem protocolo `2.37` por causa da recompensa XP e do novo fluxo.

## Regras implementadas

### Direção atual — primeira quest da Rukia por etapas (30/10/2026)

**Morte do Fishbone sem crédito — correção posterior de 30/10/2026:** após o processamento normal da vitória, a morte do alvo válido sem progresso no objetivo libera nova tentativa do combate, preservando a introdução e o vínculo com Rukia. Lava e golpes de outro jogador não concedem vitória ao proprietário. Mortes canceladas e eventos de uma tentativa antiga não reiniciam o confronto atual. Se um save já estiver travado com o boss ausente, interagir com a mesma Rukia verifica os alvos carregados da tentativa e libera a retomada quando não encontra um vivo; não força chunks. Uma tentativa anterior descarregada perde validade ao retomar e é rejeitada se voltar a carregar. As demais quests mantêm suas regras.

**Retomada após morte — ajuste posterior de 30/10/2026:** somente `MAIN-SUB-01` mantém checkpoints das etapas concluídas. Morte antes da introdução mantém o aceite e o destino; morte durante o boss remove o alvo anterior, renova a tentativa e permite **Tentar novamente** pelo Journal ou pela mesma Rukia, sem repetir a introdução. Morte depois da vitória mantém o objetivo de retorno, sem refazer o boss. Estado e vínculo persistem no respawn e no save. A regra padrão de falha completa das demais quests não foi alterada; outras missões poderão definir políticas próprias.

Nesta conversa, "iniciar o jogo/mundo" passa a significar um personagem da classe Shinigami. Ao começar sem progresso, apenas `MAIN-SUB-01` aparece no Journal. Aceitar pelo Journal registra a missão e fixa a navegação na Rukia `karakura_inicio`, sem combate. Interagir abre o diálogo introdutório sobre Shinigamis e Hollows; confirmar "Enfrentar o Hollow" cria o Hollow Boss. A vitória libera a etapa de voltar à mesma instância de Rukia, sem concluir a missão. O diálogo final apresenta o papel de Shinigami temporário; "Receber Asauchi e concluir" entrega a espada uma única vez e libera `MAIN-SUB-02` no Journal. Objetivos futuros ficam ocultos até a etapa anterior terminar. Isso substitui a entrega da Asauchi no início descrita abaixo.

Uma Rukia inicial autorada tem preferência. Se o mundo não possui esse contexto conhecido, o servidor usa uma Rukia próxima sem contexto ou procura chão livre próximo ao jogador para criar uma persistente. Não altera terreno nem força carregamento de chunks; se não houver chão válido, tenta novamente. A instância é compartilhada no mundo, e o progresso é individual. FakePlayers não disparam essa provisão automática.

A versão 2 migra a definição antiga reconhecida de um único Hollow/Boss, guardando `01.json.pre-stages.bak`. Ao vincular o progresso no login, uma tentativa antiga incompleta reinicia na apresentação com nova identidade de tentativa; conclusões e marcas de entrega anteriores permanecem. Não remove espadas de personagens existentes. Outras definições customizadas não recebem migração genérica.

### Ajuste solicitado em 30/10/2026 — Catálogo somente da campanha

O catálogo ativo fica limitado às 28 missões de M13/10.32. `QuestDefaults` deixa de gerar as três missões antigas de demonstração e as oito quests de teste dos NPCs. O carregamento usa somente as duas sagas e os arquivos numerados previstos no catálogo oficial, sem reativar missões extras presentes em saves antigos. Arquivos antigos e registros pessoais permanecem em disco, mas essas quests não aparecem no diário, no HUD ou nas ofertas dos NPCs. Esta direção substitui a preservação ativa do boss legado da Rukia descrita no relatório histórico abaixo.

A história principal mantém a prioridade máxima do HUD, acima de outras categorias e de fixações antigas. O Mission Journal ordena explicitamente pelo catálogo: 10 missões Substituto, depois 18 Soul Society, independentemente da ordem de leitura ou sincronização. A visibilidade pessoal por pré-requisitos permanece; missões concluídas ficam no histórico em sua posição cronológica.

### Ajuste solicitado em 30/10/2026 — Asauchi da abertura

A seleção de Shinigami não entrega mais a Asauchi. No primeiro início válido de `MAIN-SUB-01` ("Um Hollow na área"), Rukia entrega uma Asauchi e o catálogo novo usa `bleachmod:hollow_boss`. A entrega ocorre somente após validar o local e criar o encontro. Inventário cheio deixa a espada no chão; uma Asauchi já carregada dispensa outra cópia. A marca de entrega persiste no progresso, inclusive após falha/reentrada, evitando obter espadas reiniciando a missão. Não é recompensa de conclusão nem libera forma/skill.

Os JSONs já existentes em saves continuam preservados por `writeIfMissing`: o novo alvo do catálogo vale para mundos que ainda não receberam essa definição. Não há migração automática do objetivo ou do progresso antigo; a mudança de entrega da espada se aplica também ao início válido da definição anterior. Personagens existentes não perdem espadas.

- Por direção explícita do usuário em 29/10/2026, todas as novas missões exigem personagem criado e raça `shinigami`, inclusive após falha e ao iniciar o encontro.
- Futuras missões ficam ocultas na conversa e no diário até seus pré-requisitos. Progresso e visibilidade pertencem ao jogador.
- `shinigami_substitute` tem 10 missões; `shinigami_soul_society`, 18. O marco final do primeiro arco libera o segundo. Sem quests de Aizen, Don Kanonji ou Yamamoto acrescentadas ao roteiro.
- História documentada tem prioridade máxima no HUD, acima das antigas sagas de demonstração e das sidequests, mesmo quando outra missão foi fixada manualmente.
- `quest_giver` é o personagem da oferta; `offer_context` restringe essa representação; `target_npc` + `target_context` + dimensão apontam para o local de execução. UUID identifica a instância concreta. Aceite no NPC fixa a instância real quando ela também é o destino.
- Oferta pelo NPC e início pelo painel são distintos. Na missão de Kon, Urahara oferece na loja, e o encontro é iniciado no diário perto do NPC contextual da escola. Eventos autônomos podem ser aceitos no diário; o servidor inicia somente dentro da área válida (48 blocos do ponto, NPC carregado).
- Interagir com o NPC não inicia combate involuntariamente. Ataques e spawns pertencem a uma tentativa pessoal com UUID próprio; alvos de tentativas anteriores não concedem progresso, e seu carregamento é recusado quando o proprietário online já reiniciou/concluiu a missão; outro jogador não obtém o crédito do alvo alheio.
- Não são concedidos SP, itens, skills, formas ou Mastery por estas definições: o roteiro ainda não define recompensas adicionais.
- O epílogo é texto após o objetivo válido, sem teleporte, mudança global de era ou remoção do NPC de outros jogadores.

## Cadastro e posicionamento

Os defaults são copiados uma vez para `<save>/bleachmod/sagas/` e `<save>/bleachmod/quests/<saga>/`; arquivos existentes não são sobrescritos. Os IDs antigos e o histórico do jogador são preservados. O boss de teste da Rukia permanece na Rukia sem contexto do Overworld. Ofertas legadas ficam restritas aos NPCs sem contexto, evitando que a Rukia da prisão ou da execução ofereça uma missão antiga de Karakura. Os defaults novos estão em `src/main/resources/data/bleachmod/quests/story_catalog.json`.

NPCs sem contexto continuam com seu catálogo legado; não recebem silenciosamente a identidade de uma casa, escola ou estrutura. A geração de estruturas pode gravar o NBT `QuestContext`. Para configurar um NPC de mapa já colocado, um operador usa:

```mcfunction
/bleachnpc context @e[type=bleachmod:npc_rukia,sort=nearest,limit=1] karakura_inicio
```

Para posicionar uma nova instância na estrutura/área preparada:

```mcfunction
/summon bleachmod:npc_rukia ~ ~ ~ {QuestContext:"karakura_inicio"}
```

O comando valida personagem, contexto e dimensão, e oferece sugestões. A dimensão de Karakura é `minecraft:overworld`; a da segunda campanha é `bleachmod:soul_society`. O modo História já declara essa dimensão; um mundo comum sem ela não recebe uma dimensão adicional por este cadastro. Os pontos sem geração própria precisam ser colocados nas áreas correspondentes antes de jogar o roteiro completo. A bússola usa posições reais registradas, sem inventar coordenadas nem carregar chunks à força.

### Casa do Ichigo e Rukia da abertura

Ao criar um Overworld com geração de estruturas ativa, o servidor procura um terreno seco entre 500 e 750 blocos horizontais do spawn do mundo, medidos até a Rukia. A seed define a ordem dos pontos candidatos. O servidor faz uma prévia do relevo e carrega temporariamente os chunks dos terrenos mais promissores para verificar a área. A casa usa o molde `bleachmod:ichigo_house` convertido de `casa-do-ichigo-2.litematic`, com a Rukia `karakura_inicio` junto ao poste na frente da clínica.

Ao confirmar o confronto na clínica, o portal se abre sobre a rua, no lado leste do poste. O Hollow sai e termina a entrada sobre o asfalto, a cerca de seis blocos do jogador. A câmera fixa enquadra Rukia e o poste à esquerda e a saída do Hollow à direita. A movimentação e o mouse ficam bloqueados até o portal fechar. Em casas já geradas, a Rukia reconhecida pela posição original, pela porta e pelo poste se muda para o novo ponto com o mesmo UUID.

O Diário aponta para a instância persistente da Rukia, e o confronto só começa ao confirmar o diálogo. Se não houver terreno adequado, a abertura usa o posicionamento alternativo já existente. Saves existentes e mapas do modo História preservam seus pontos de campanha.

## Catálogo e integrações pendentes

| Ordem | ID narrativo | Chave persistente | Oferta | Contexto da oferta | Destino | Situação do objetivo |
|---:|---|---|---|---|---|---|
| 1 | MAIN-SUB-01 | shinigami_substitute:1 | rukia | karakura_inicio | rukia / karakura_inicio | Casa do Ichigo em novo Overworld com terreno adequado; confronto Hollow implementado |
| 2 | MAIN-SUB-02 | shinigami_substitute:2 | Painel / diálogo Rukia | karakura_orihime | rukia / karakura_orihime | Acidwire registrado; etapas de introdução, combate e retorno |
| 3 | MAIN-SUB-03 | shinigami_substitute:3 | sado_yasutora | karakura_periquito | sado_yasutora / karakura_periquito | Introdução, bússola e desfecho implementados. Combate aguarda Shrieker |
| 4 | MAIN-SUB-04 | shinigami_substitute:4 | urahara | karakura_loja | kon / karakura_escola | Oferta, início no diário, confronto e epílogo implementados; mapa definitivo pendente |
| 5 | MAIN-SUB-05 | shinigami_substitute:5 | rukia | karakura_cemiterio | rukia / karakura_cemiterio | Boss ainda não registrado |
| 6 | MAIN-SUB-06A | shinigami_substitute:6 | uryuu | karakura_isca | uryuu / karakura_isca | Oferta, onda de três Hollows, navegação e epílogo |
| 7 | MAIN-SUB-06B | shinigami_substitute:7 | Painel | karakura_menos | uryuu / karakura_menos | Boss ainda não registrado |
| 8 | MAIN-SUB-07 | shinigami_substitute:8 | Painel | karakura_prisao | kon / karakura_prisao | Boss ainda não registrado |
| 9 | MAIN-SUB-PREP-01 | shinigami_substitute:9 | urahara | karakura_campo | urahara / karakura_campo | Perseguição e duelo. Requer campo configurado |
| 10 | MAIN-SUB-08 | shinigami_substitute:10 | urahara | karakura_passagem | urahara / karakura_passagem | Travessia e volta. Requer rota e destinos configurados |
| 11 | MAIN-SS-01 | shinigami_soul_society:1 | jidanbo | ss_portao | jidanbo / ss_portao | Boss ainda não registrado |
| 12 | MAIN-SS-GANJU-01 | shinigami_soul_society:2 | ganju | ss_rukongai | ganju / ss_rukongai | Boss ainda não registrado |
| 13 | MAIN-SS-02 | shinigami_soul_society:3 | kukaku | ss_canhao | kukaku / ss_canhao | Esfera e lançamento. Requer perfil e chegada configurados |
| 14 | MAIN-SS-03A | shinigami_soul_society:4 | Painel | ss_chegada_ikkaku | ikkaku / ss_chegada_ikkaku | Boss ainda não registrado |
| 15 | MAIN-SS-03B | shinigami_soul_society:5 | Painel | ss_chegada_yumichika | yumichika / ss_chegada_yumichika | Boss ainda não registrado |
| 16 | MAIN-SS-04 | shinigami_soul_society:6 | Painel | ss_jirobo | uryuu / ss_jirobo | Boss ainda não registrado |
| 17 | MAIN-SS-05 | shinigami_soul_society:7 | hanataro | ss_galerias | hanataro / ss_galerias | Percurso em ordem. Requer pontos configurados |
| 18 | MAIN-SS-06 | shinigami_soul_society:8 | Painel | ss_renji | renji / ss_renji | Boss ainda não registrado |
| 19 | MAIN-SS-07 | shinigami_soul_society:9 | Painel | ss_oitava | kyoraku / ss_oitava | Boss ainda não registrado |
| 20 | MAIN-SS-08 | shinigami_soul_society:10 | Painel | ss_kenpachi | kenpachi / ss_kenpachi | Boss ainda não registrado |
| 21 | MAIN-SS-09 | shinigami_soul_society:11 | Painel | ss_prisao | rukia / ss_prisao | Interação implementada; requer ponto no mapa |
| 22 | MAIN-SS-10 | shinigami_soul_society:12 | Painel | ss_mayuri | mayuri / ss_mayuri | Boss ainda não registrado |
| 23 | MAIN-SS-PREP-01 | shinigami_soul_society:13 | yoruichi | ss_treino | yoruichi / ss_treino | Circuito cronometrado e alvo final. Requer área configurada |
| 24 | MAIN-SS-11A | shinigami_soul_society:14 | Painel | ss_tosen | tosen / ss_tosen | Boss ainda não registrado |
| 25 | MAIN-SS-11B | shinigami_soul_society:15 | Painel | ss_komamura | komamura / ss_komamura | Boss ainda não registrado |
| 26 | MAIN-SS-FRONT-01 | shinigami_soul_society:16 | Painel | ss_soifon | soifon / ss_soifon | Boss ainda não registrado |
| 27 | MAIN-SS-12 | shinigami_soul_society:17 | Painel | ss_execucao_rukia | rukia / ss_execucao_rukia | Interação implementada; requer ponto no mapa |
| 28 | MAIN-SS-13 | shinigami_soul_society:18 | Painel | ss_execucao_byakuya | byakuya / ss_execucao_byakuya | Boss ainda não registrado |

`bleachmod:story_*` são contratos de identidade das representações de combate. `story_orihime_brother` agora registra o Acidwire próprio; os demais continuam pendentes, sem mobs de substituição. Ausência do boss gera aviso e impede iniciar/concluir o confronto; não spawna porco, mob genérico ou NPC de serviço. O catálogo permanece válido no reload. A futura integração pode registrar o ID reservado ou migrar explicitamente a definição. Um Kenpachi moderno ou uma versão posterior do personagem não substitui sua representação deste arco. Byakuya permanece uma única missão; fases Shikai/Bankai/Senkei pertencem ao futuro boss, sem três recompensas.

Ururu/Urahara mantêm os objetivos `PURSUIT` e `HIT`, com 60 segundos / 30% como referência aprovada. Os atores e o checkpoint do duelo estão integrados. Expedição, esfera/lançamento, galerias e circuito têm validadores próprios e exigem pontos configurados no save. Consulte o [guia de implantação](implantacao-missoes-shinigami-m13.md).

A composição de três Hollows em MAIN-SUB-06A é um default provisório de implementação; a quantidade é editável no JSON e precisa de calibração. Distância de início (48 blocos) e busca local de spawn (6–20 blocos, piso firme/espaço livre, somente chunks carregados) são parâmetros de integração, não valores canônicos. O sistema não altera terreno e pode recusar início sem espaço. Posicionar NPCs de combate exige área adequada ao encontro; a validação de colisão não certifica arenas/mapas de terceiros.

## Compatibilidade e verificação

O protocolo vigente é `2.40`. Servidor e clientes precisam usar o mesmo build. Contexto de entidade, destino, início e progresso são persistidos ou sincronizados conforme seu ciclo de vida. Jidanbō, Ganju, Kūkaku, Hanatarō, Ururu e Kon usam o visual provisório já existente. NPC e boss permanecem entidades distintas.

[Relatório e evidências](../qa/quests/2026-10-29-story/README.md).
