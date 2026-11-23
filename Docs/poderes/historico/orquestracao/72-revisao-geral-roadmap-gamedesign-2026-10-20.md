# Ciclo 72 — revisão geral do projeto, game design e roadmap

**Atualização 03/11/2026 (branch `codex/conferencia-orquestracao`):** [inventário por frente e ordem de execução](inventario-pendencias-orquestracao-2026-11-03.md). Verificado no Git: Garden `e1015da` e rig Quincy `7664737` já estão integrados na Feature (merges `e051e6a`/`18909a7`) e `origin/main` `9906486` foi mesclada aqui; `check build` e 285 GameTests passaram após o merge, sem cliente gráfico. Este bloco **supera** a linha abaixo "Garden ainda independente/sem entrega confirmada" e a descrição do AG B como pendente de correção: a entrega corretiva existe e foi integrada, mas o relatório é autodeclarado e ainda exige auditoria e playtest humano. Rig Quincy: assets e bancada GeckoLib prontos, **sem uso em produção**; integração é do Codex. Roadmap 126 e `00-CONTINUIDADE-CODEX.md` ficam para o Codex consolidar (a main supera MAIN-SUB-01 pelo roteiro de 28 missões M13/10.32–10.33). Estado conforme o Git em 03/11; não altera decisões humanas anteriores.

**Roadmap Antigravity 03/11/2026 (proposto):** [plano Blockbench/GeckoLib/PlayerAnimator](plano-antigravity-blockbench-geckolib-playeranimator-2026-11-03.md). Frentes: F1 validação Quincy Ishida e F2 teste do Garden (humano/Codex); F3 Ryūjin no Blockbench fica com humano+Codex, sem AG; novas frentes AG-S (refazer visual do C/Hakuteiken da Senbon), AG-Q (design e animação das asas Quincy) e AG-P (movimento do jogador via PlayerAnimator), todas aguardando decisões humanas listadas no plano. Ponte Blockbench indisponível em 03/11 (porta 8787), então nada foi autorado.

**Prioridade humana posterior29/10:** Senbon e Ryūjin aceitas no teste; flechas atuais boas provisoriamente. Próxima frente é expansão Ishida com passiva de tiro rápido/longo, habilidades e transformação TYBW, explicitamente autorizada; supera o adiamento TYBW abaixo. [Plano atual](../quincy/plano-uryu-arqueiro-tradicional.md). Quest Rukia fica para depois. Garden ainda independente/sem entrega confirmada. Usuário autorizou implementação da Vollständig e definiu quatro satélites, cinco flechas por disparo e central perfurante de cinco alvos/dois blocos. Protótipo implementado e validado tecnicamente (158regressões/277GameTests e cliente real), conforme plano atual; aguarda teste/aceite humano.


## Estado vigente — revisão de29/10/2026

Este bloco e o checklist atualizado prevalecem sobre os registros históricos abaixo. Base técnica publicada2b3c582 na Feature-Poderes-bankais. A preparação dos prompts não comprova que as outras conversas iniciaram ou concluíram trabalho; nenhum retorno novo foi auditado nesta revisão.

### Concluído / preservar

- Fundamentos homologados: stamina, progressão por Resistência, bainhas, esquiva, defesa/postura/guard break e Asauchi.
- Hyōrinmaru encerrada pelo usuário; não reabrir. Zaraki preservada.
- Benihime: usuário declarou “ok e ótimo” no retorno29/10; entrada, combate e kit atual fora da fila de retrabalho. A substituição selada já teve entrega integrada; não mantê-la como proposta ainda indefinida.
- Ryūjin: apresentação visual, Investida e Rajada aceitas; a nova frente é proteção/cancelamento da ativação, sem refazer o roteiro aprovado.
- Comandos bleachdev, cheats, troca reversível de kits e HUD/maestria Quincy implementados. Não refazer essas bases ao melhorar o projétil. Aliases legados ainda transitórios.

**Integração posterior29/10:** as frentes proteção Bankai e projéteis Quincy já foram mescladas na poderes a pedido humano (f392f79/cc5ec61) para playtest, sem conflito manual.270GameTests do conjunto passaram após corrigir cenário obstruído de teste Benihime; mecânica aceita preservada. As descrições de frentes abaixo indicam responsabilidade e pendências, não ausência dessas implementações. Garden continua sem gameplay. Ver coordenação29/10 para limites de QA.

### Ativo agora

1. Proteção de ativação Bankai/Ryūjin: integrada e aceita pelo usuário; preservar, sem nova reformulação.
2. Ishida: base de projéteis aceita provisoriamente. Codex entregou protótipo Vollständig com quatro satélites/cinco flechas e kit avançado; prioridade agora é playtest, refinamento visual/equilíbrio e coberturas específicas, não recriar a base.
3. AG Garden N: entrega7750815 existe na branch individual;283GameTests confirmados no log. Auditoria30/10 pede correções de revalidação de aliados, lease/altura, prazo do piso e testes específicos, além de QA visual real. Não integrado/homologado. Centro fixo/raio35/janela2–6s preservados.
4. Codex Senbon: combo pronto Better Combat implementado/publicado2b3c582;158regressões e dois ciclos Forge de6cenários com/sem partículas. Usuário aceitou o combo no retorno posterior; preservar. Primeiro golpe horizontal agora substitui exigência diagonal antiga. Não restaurar clips personalizados em merge.

Coordenação, arquivos exclusivos e três prompts em [frentes29/10](antigravity-frentes-2026-10-29.md). Cada AG lê o contrato, compara refs e integra origin/Feature-Poderes-bankais na branch individual antes de implementar. Sem merge automático de retorno. QA de cliente serializado.

### Distribuição de desenvolvimento30/10

Codex: estados/controles/ações e integração Quincy. AG A: rig/modelo/animações da manifestação Quincy, assets exclusivos. AG B: correções e QA do Garden7750815. [Coordenação atualizada](antigravity-frentes-2026-10-29.md) e dois prompts executivos. Compartilhados de Java/rede/HUD permanecem com Codex para evitar sobreposição. Storyboards Quincy são proposta; Ginrei e destruição C não entram em produção automaticamente por esta organização. Checkouts existentes e liberados, sincronização poderes→branch individual e clientes QA serializados.

### Fechamento e trabalho transversal

- Higashi: a pedido do usuário em29/10, coreografia trocada por uppercut pronto Better Combat no golpe comum/replay.158regressões e5cenários Forge conferidos; [estado](../senbonzakura/estado-combate-senbon-higashi.md). Mecânica/vítima/pausa1s preservadas; aguarda playtest e aceite visual humano para encerrar.
- Auditar retornos, integrar um por vez e repetir testes de interação pertinentes; só então teste combinado. Primeira pessoa, dedicado/observador e diferenças de skin continuam coberturas específicas, não defeitos automaticamente confirmados nem motivo para reabrir toda feature aceita.
- Eficiência/limpeza continua prioritária e transversal: consolidar dossiês, reter evidência mínima útil, medir build/QA e pausas de destruição extensa antes de otimizar. Duplicatas já removidas; evidência única antiga não é lixo confirmado. Não eliminar arquivos nesta revisão.
- Capacitação Antigravity: contrato e prompts preparados, ainda sem resultado comparativo que comprove melhora de julgamento. Avaliar aderência/evidência nas entregas destas frentes.

### Próxima etapa após estabilização

Seguir [roadmap126](126-roadmap-personagens-npcs-lore-proximas-entregas-2026-10-26.md): auditar infraestrutura de quests/NPCs e preparar MAIN-SUB-01 “Um Hollow na área”, com Rukia e um encontro vinculado à tentativa. Conclusão automática, sem aliado canônico vencendo pelo jogador e sem prêmio inventado. Fechar ficha de acesso racial, área, inimigo e participação antes de produção. Depois expandir gradualmente; roteiro aprovado10missões Substituto/18Soul Society não equivale a campanha implementada. A revisão da main usada para essa direção foi9906486.

Mentor/Proficiências aguardam equipe; aprofundamento M11/formação racial adiado no handoff. Vollständig TYBW autorizada e prototipada agora; Antithesis executável e aquisição narrativa continuam para ficha própria posterior. Aizen como kit adiado; Gin fora da fila de poderes. Photon/LDLib/Blockbench são recursos conforme necessidade demonstrada, não migração obrigatória de todos os efeitos nem motivo para instalar dependências novas agora.

## Histórico de decisões e entregas

**Entrega técnica28/10:** [bleachdev/kits/cheats](guia-bleachdev-kits-cheats.md) implementados, 158 regressões/250 GameTests/7cenários gráficos aprovados. Teste humano pendente; aliases ainda transitórios. Quincy (arco/autorização/técnicas) e empunhadura Senbon seguem nas frentes AG. Kit reversível agora permite retomar teste humano de Benihime/Higashi sem reinicializar personagem.

**Prioridade operacional aprovada em 28/10:** antes de expansão, executar [coordenação de comandos/kits, Quincy e empunhadura Senbon](coordenacao-correcoes-kits-comandos-2026-10-28.md). Não reabrir Hyorinmaru. O bloqueio de alternância racial impede testes Benihime/Higashi e tem prioridade; suites verdes anteriores não homologam arco/contato visual.

**27/10 — encaminhamento das provas141:** [142: SenbonS1](../prompts-encerrados/142-prompt-antigravity-senbon-s1-transformacao-real-2026-10-27.md) limita correção à transformação REAL mão/item e preparação alta, com comandos deQA. [143: Higashi](../prompts-encerrados/143-prompt-antigravity-higashi-transicao-pre-camera-2026-10-27.md) preserva supressão e corrige janela vermelha anterior à câmera; harness deve separar Hollowletal de threshold e registrar relógio real. AlteraçõesQA locais nos checkouts devem ser preservadas/adaptadas. Sem merge nas duas frentes.

**27/10 — [141: provas isoladas em cliente real](../senbonzakura/141-provas-isoladas-reais-senbon-higashi-2026-10-27.md):** SenbonS1 reprovado: canais ativos no marco de preparação, lâmina ainda baixa/para trás; não é só parser. Higashi testada com Husk e Hollow alado a50%HP mortos por dano normal, sem duplicação nos quadros durante câmera; flash vermelho antes da câmera ainda observado noHusk. Controles sobreviver/erro não abriram câmera. Três runClient exit0,1055capturas contabilizadas nos manifests, GIFs amostrados e limites no141. Só QA/telemetria nos worktrees das frentes; sem merge/commit/push, poses/gameplay intactos.

**27/10 — [137: storyboards de correção](../senbonzakura/137-storyboards-direcao-katanas-senbon-higashi-2026-10-27.md):** usuário confirmou execuções do092434 por dano normal letal, sem alvo<7%. Senbon ainda falha na katana/3golpes; Higashi duplica vítima. Criadas33poses-chave/162referências por tick, frente/perfil, navegador e dados; são esquemas de autoria, NÃO capturas Minecraft. Prompts138(Senbon) e139(Higashi), SEM MERGE, corrigir e demonstrar no cliente antes de integrar. Hyōrinmaru e transformações aprovadas preservadas.

**27/10 — [132: regressões no vídeo do usuário](../senbonzakura/132-analise-video-regressoes-senbon-higashi-2026-10-27.md):** Hyōrinmaru aprovada, preservar. Senbon reaberto principalmente pela KATANA não cumprir diagonal/retorno/estocada (rastro é secundário); [prompt133](../prompts-encerrados/133-prompt-correcao-senbon-katana-combo-2026-10-27.md). Higashi reprovada por movimento/apresentação de morte; pausa passa explicitamente a20ticks/1s após corte; [prompt134](../prompts-encerrados/134-prompt-correcao-higashi-katana-morte-pausa1s-2026-10-27.md). Corrigir regressões antes de expandir visuais/quest piloto. Só análise/prompts nesta rodada, sem runtime.

**26/10 — [126: futuro de personagens, NPCs e lore](126-roadmap-personagens-npcs-lore-proximas-entregas-2026-10-26.md):** acrescentada sequência proposta: reconciliar base existente → piloto narrativo completo → presença/diálogos NPC → adversários/provas → núcleo de mundo → capítulos/facções → continuidade multiplayer. Oito NPCs registrados não equivalem a campanha pronta. M08–M10 e M03 preservados; M11/M05 continuam dependências GDD. Implementação após a lista obrigatória, planejamento em paralelo; piloto e recompensas ainda não aprovados. Sem runtime nesta revisão.

**26/10 — ampliação autorizada das duas frentes:** [124: Senbon em fases](../prompts-encerrados/124-prompt-antigravity-senbon-golpes2-3-2026-10-26.md) agora autoriza combo2/3, rastro nesta entrega, Hakuteiken C e coerência visual do kit, sem novo bloqueio de aprovação entre fases técnicas. [125: Hyōrinmaru e Higashi](../prompts-encerrados/125-prompt-antigravity-hyorinmaru-higashi-refinamento-2026-10-26.md) prepara segunda conversa para fontes/modelo/rig, articulação/emissão das bocas e corte ascendente/execução lateral. Ryūjin transformação aprovada preservada. São prompts de implementação futura; nenhum runtime alterado nesta revisão. A ordem da lista obrigatória continua como referência, com estes refinamentos paralelos explicitamente autorizados.

**26/10 — [123: teste do usuário e roadmap vigente](../senbonzakura/123-analise-teste-senbon-ryujin-proximos-passos-2026-10-26.md):** Ryūjin atual aprovada; preservar transformação/VFX. Senbon diagonal autorizado como referência para avançar ao retorno horizontal e à estocada; [prompt124](../prompts-encerrados/124-prompt-antigravity-senbon-golpes2-3-2026-10-26.md), sem partículas primeiro. Rastro fica para etapa posterior ao aceite. Integrações122 já realizadas; não repetir merges. Benihime aprovada preservada; Higashi final, substituição da isca selada, contrato112/118, Hyōrinmaru e eficiência continuam pendentes. Somente documentação nesta rodada.

> **Atualização93:** [ensaio real Blockbench/MCP e correção do rugido](../hyorinmaru/93-blockbench-prova-controlada-rugido-hidras-2026-10-22.md). Ferramenta validada em cópia, sem substituir o modelo. Próxima prova de autoria: formato/export GeckoLib e integração do controlador. Mantida a ordem obrigatória e as pendências de aprovação artística/auditiva.

> **Atualização92 — 22/10/2026:** [92: áudio Hyōrinmaru, transformação20s e gelo temporário](../hyorinmaru/92-audio-hyorinmaru-transformacao-gelo-temporario-2026-10-22.md). Nova mixagem com fala separada, transformação20s, baforada36blocos e piso de gelo visual temporário; clima global independente. Rede2.35. Não muda a ordem obrigatória abaixo; aceites artísticos/auditivos e multiplayer continuam pendentes. Resultados no relatório92.

**Implementação22/10 — ciclo91:** [hidra mais robusta, N com explosões sem retorno e weather desacoplado](../hyorinmaru/91-hidra-robusta-explosoes-clima-local-2026-10-22.md). Câmera aproxima a revelação; modelo/geometria e resíduos locais atualizados; custo/recarga/passivas preservados. Base+Photon140 regressões/176 GameTests. A implementação do90 não encerra a homologação artística nem as pendências de mãos/combate, outras técnicas e multiplayer do89. Demais frentes desta lista continuam obrigatórias.

**Planejamento21/10 — ciclo90:** [refino da hidra e remoção do vínculo climático](../hyorinmaru/90-planejamento-refino-hidra-impactos-sem-weather-2026-10-21.md). Acrescentar pescoços mais robustos/proporcionais; Bankai sem acionar weather global; ataqueN com três saídas por trás e impactos explosivos que espalham gelo/dano em área, sem retorno. Substitui a coreografia de recolhimento88–89. Apenas documentos; não implementado. Mantidas as demais pendências do89 e a lista obrigatória deste roadmap.

**Atualização21/10 — ciclo89:** [primeira implementação do novo kit/hidra Hyōrinmaru](../hyorinmaru/89-implementacao-hyorinmaru-hidra-kit-2026-10-21.md). Novos slots88, transformação10s, baforada, asas/cauda, Sennen Shikai e Revestimento selado já implementados;139 regressões/173 GameTests nos perfis base/Photon. Ainda requer homologação visual e testes multiplayer em dois clientes. Não encerrar a fila obrigatória por esta entrega; clima/C, refinamento artístico, Benihime/Ryūjin e demais itens preservam suas pendências.

Revisão de 20/10/2026. Pedido do usuário: revisar a documentação e explicar o estágio do mod e o que falta, sem alterar agora os sons. Git inicial limpo em `Feature-Poderes-bankais`, HEAD `7621758` (`Feature: Adição de audio de Benihime`). Esta rodada altera somente documentação em `Docs/poderes`; não executa jogo, build, testes, instalação, commit, push ou merge.

## 1. Diagnóstico atual

O projeto está em **protótipo jogável avançado da frente Shinigami/combate**, com vários kits, ferramentas de autoria e QA, aparência e um protótipo de mundo História. Ainda não representa o RPG completo descrito no game design: campanhas, progressão racial completa, mentores, disciplinas, outras raças jogáveis e experiência multiplayer final continuam em estágios diferentes.

Não há base para dar uma porcentagem global de conclusão: o escopo completo ainda contém módulos sem especificação. Separar quatro estados: decisão conceitual, implementação, verificação técnica e homologação do usuário. Um documento aprovado, um NPC registrado ou um GameTest passando não comprovam os outros estados.

**Feedback de áudio vigente:** o usuário entende bem “Bankai”, mas a música ainda sobrepõe o nome completo “Kannonbiraki Benihime Aratame”, mesmo após o reforço do ciclo 71. A mixagem não está homologada. Correção adiada por pedido explícito; nenhum recurso sonoro foi modificado nesta revisão. Na retomada, avaliar primeiro a relação música/voz no trecho do nome, incluindo redução localizada da música, em vez de presumir que elevar novamente a fala resolverá sozinho.

## 2. Alcance e leitura das fontes

Inventário dos **124 arquivos Markdown em Docs**: 87 na frente poderes (incluindo evidências de QA), 13 em arquitetura, oito em game-design, oito em planejamento, cinco em arte, um em desenvolvimento, um em jogador e o README geral. O [inventário documental](../../revisoes/72-inventario-documental-2026-10-20.json) registra caminhos, títulos, seções, marcadores textuais de estado e hashes anteriores às alterações desta rodada. Esses marcadores são índices de leitura, não classificações automáticas de conclusão. O próprio relatório 72 e o inventário não pertencem à fotografia inicial.

A revisão cruza os documentos de design e suas revisões internas, planos técnicos, decisões de interface, relatórios recentes de entrega e aceites desta conversa. Verificações pontuais de código confirmam protocolo `2.28`, schema `9`, sete atributos atuais e as três telas que herdam de `LayoutScreen`. Não é uma auditoria integral de cada classe, uma revisão jurídica dos recursos ou uma nova sessão de testes.

Consultar também o [README dos mapas](../../../../history-maps/README.md). Os estudos de engenharia reversa de Dragon Mine Z em arquitetura documentam referências e sistemas de origem; não devem ser tratados integralmente como funcionalidades Bleach já implementadas.

## 3. O que já está entregue

### Combate e poderes

- **Homologados pelo usuário:** stamina, progressão de Resistência entregue, bainhas, esquiva Alt + direção, defesa X/Postura/Guard Break e kit Byakuya/Senbonzakura. Esquiva e guarda também funcionam no criativo nas condições previstas; esquiva nominal de 3,5 blocos.
- **Benihime — mecânicas homologadas:** kit, cura de aliados/regeneração da Bankai, Shibari de 20 blocos de diâmetro, captura/contração e ataque complementar sobre os inimigos da rede. O aceite de gameplay não fecha a revisão artística posterior da transformação e das técnicas.
- **Zaraki/Nozarashi/Berserker:** integrado e aprovado; preservar kit, modelos e animações. A etapa antiga “aguardar commit do Zaraki” já foi vencida.
- **Ryūjin e Hyōrinmaru:** repertórios refeitos e implementados; não estão aguardando uma primeira implementação. Hyōrinmaru foi considerada boa no retorno atual. Ryūjin ainda tem trabalho de apresentação e animações, sobretudo Higashi, Investida e Rajada.
- **Asauchi e combate básico:** animação aprovada, modelo 3D e poses de bloqueio entregues; a integração Better Combat física de Asauchi/Ryūjin/Hyōrinmaru existe. Senbon/Benihime não possuem automaticamente a mesma autoridade de hitboxes por terem gestos cosméticos.
- **Progressão atual:** vínculo de uma Zanpakutō, progresso separado por identidade, formas/técnicas, maestria por prática e migrações de dados. Isso ainda não implementa todo o modelo racial/disciplinar dos módulos de design.

### Transformação Benihime e execução Higashi

O [ciclo 71](../benihime/71-benihime-apoios-audio-higashi-execucao-2026-10-20.md) já entregou braços menores, apoios adaptados ao terreno, postura do jogador em pé com duas mãos na espada e áudio fornecido pelo usuário. Cortina/revelação, avanço, elevação, pose dos fios e acompanhamento já existem no cliente. A manifestação ainda usa animação **procedural**; fonte editável Blockbench não significa migração integral para runtime GeckoLib concluída.

Higashi já contempla execução por limiar de 7% e incineração quando o dano normal confirma morte acima desse limiar, respeitando as regras próprias de cada gatilho. Preparação junto ao quadril, corte diagonal ascendente, pausa de dois segundos após a passagem e câmera lateral até as cinzas foram implementados e observados no laboratório. Falta aceite do usuário da apresentação final; não tratar essa cena como trabalho ainda não iniciado.

### Fundação, interface, NPCs e mundo

- Persistência, sincronização, missões JSON, objetivos/recompensas, diário, formas, HUD e comandos de desenvolvimento já existem. Versões atuais verificadas: rede **2.28**, schema persistente **9**. Os sete atributos de runtime continuam Zanjutsu, Hakuda, Vitalidade, Resistência, Kidō, Reserva e Controle.
- **Interface:** Diário, Personagem e seletor de formas já usam layouts JSON e artes tratadas. Há pipeline de conversão, fontes e prévias; não são mais apenas mockups. Persistem limites de conteúdo no diário (quatro linhas de descrição, três objetivos e duas recompensas), rolagem não arrastável e necessidade de QA em resoluções/escalas. Ver [decisões de telas](../../../arte/telas-decisoes.md) e [pipeline GUI](../../../arte/pipeline-gui.md).
- **Aparência:** editor, validação no servidor e composição de camadas integrados; plano registra 149 peças derivadas de 41 skins. Categorias atuais: base, traje, cabelo, olhos e boca. Cabelo 3D, acessórios/marcas e fases posteriores do catálogo continuam futuros. Preservar compatibilidade do modelo vanilla do jogador com animações, bainhas e armaduras especiais.
- **NPCs:** oito personagens originais com integração de quests e 33 adicionais sem missões atribuídas no plano atual. Existência de Uryū, Aizen ou Gin como NPC/skin não significa kit de poderes implementado nem altera a fila de poderes desta frente. NPC de quest também não equivale ao futuro sistema de Mentor.
- **Modo História:** instalação de mapas de mundo humano, Soul Society e Hueco Mundo/Las Noches para mundos novos no preset próprio; viagem provisória por três itens de TP sem custo. Não equivale a campanha pronta. Senkaimon/Garganta, custo, retorno e pouso seguro continuam pendentes; Wahrwelt não integra esse conjunto. Não presumir instalação retroativa em mundos normais.

## 4. Estado do game design — módulos 01 a 16

Os estados abaixo descrevem **design**, não percentual de código entregue.

1. **M01 — Visão e pilares: DECIDIDO.** Jogador original no universo Bleach, poderes canônicos e progressão contextual. Falta concretizar isso no conjunto final do jogo.
2. **M02 — Trilhas de progressão: DECIDIDO, com revisões posteriores.** Jornada, capacidades, técnicas, vínculo, Mastery, relações e exploração. As revisões de M05/M06 sucedem trechos antigos sobre ranks comprados e moeda de técnicas.
3. **M03 — Storyline macro: DECIDIDO.** Campanhas, marcos e separação entre estado pessoal, grupo e mundo. Falta detalhar e implementar arcos, quests, encontros e sincronização narrativa; mapas presentes não encerram essa tarefa.
4. **M04 — Raças e origens: ESPECIFICADO.** Shinigami, Hollow/Arrancar, Quincy e Fullbringer têm estruturas conceituais. O cabeçalho antigo “idealizado” foi superado pela conclusão do próprio arquivo. Custos, técnicas e condições exatas foram delegados a módulos posteriores. Outras raças jogáveis completas não estão entregues por esse documento.
5. **M05 — Atributos e recursos: ESPECIFICADO CONCEITUALMENTE.** Cinco atributos futuros: Potência, Vitalidade, Resistência, Reserva e Controle. Sem nível global. Prática e Spiritual Points alimentam um progresso de atributo; técnicas seguem acesso/aprendizado/Mastery, sem compra de Mastery. Calibração numérica e migração do modelo atual ainda faltam.
6. **M06 — Habilidades e combate: EM ESPECIFICAÇÃO.** Contratos gerais e **M06-07 Shinigami aprovados estruturalmente** no corpo mais recente. Próximo bloco de design: **M06-08 Hollow/Arrancar**, seguido de Quincy, Fullbringer e auditoria. Isso é diferente de M08, o módulo futuro de NPCs. O cabeçalho que ainda deixa M06-07 pendente está desatualizado.
7. **M07 — Transformações e domínio:** módulo dedicado ainda não escrito no conjunto atual. Precisará fechar vínculo, provas, requisitos raciais, domínio e relação dos grandes poderes com a progressão. Contratos pontuais das Bankais existentes já existem em poderes.
8. **M08 — NPCs, mentores e facções:** sem especificação modular dedicada; há protótipos técnicos e planos de NPCs/quests. Falta fechar ensino, relações, acesso e integração racial.
9. **M09 — Mobs, bosses e encontros:** sem especificação modular dedicada; mobs de teste não encerram repertório, IA, encontros e balanceamento.
10. **M10 — Dimensões e estruturas:** sem especificação modular dedicada; mapas/preset/TP atuais são fundação técnica, com viagens finais ainda abertas.
11. **M11 — Itens e economia:** sem especificação modular dedicada; faltam regras completas de obtenção, equipamentos, circulação e economia.
12. **M12 — Sistema de quests:** sem especificação modular dedicada; motor JSON já presente, integração ao design final e fluxo completo de campanhas ainda necessários.
13. **M13 — Campanhas e sidequests:** sem especificação modular dedicada; a macro de M03 ainda precisa virar conteúdo jogável.
14. **M14 — Interface e feedback:** sem especificação modular dedicada; implementação e documentos de arte já existem, mas falta consolidar a experiência dos sistemas futuros e seus critérios de aceite.
15. **M15 — Multiplayer e balanceamento:** sem especificação modular dedicada; rede existente e testes de servidor não substituem validação com jogadores, PvP e progressão conjunta.
16. **M16 — Integração, testes e roadmap:** sem especificação modular dedicada; há laboratório, regressões e relatórios operacionais, mas falta consolidar os critérios globais do produto.

### Diferenças importantes entre design e jogo

- **Sete atributos atuais → cinco futuros:** exige migração de saves, equivalência dos investimentos, fórmulas, interface, rede e balanceamento. Não remover Zanjutsu/Hakuda/Kidō dos dados sem esse contrato.
- **Proficiência disciplinar ≠ atributo ≠ Mastery individual:** M06-07 prevê desenvolvimento orgânico, sem outro rank individual comprado. Zanjutsu, Hakuda, Hohō e Kidō são disciplinas; Zanpakutō não é sinônimo de Zanjutsu. Esquiva não é Shunpo.
- **Repertório/lista substitui árvore obrigatória:** técnicas podem vir de fontes diversas, mestres e aprendizado autônomo; não presumir NPC específico para cada técnica básica. Kidō não exige universalmente Tap/Hold para toda magia.
- **Combat State atual ≠ Combat Mode/hotbar de combate completa:** os quatro slots de técnicas existentes não encerram o sistema proposto no design.
- **Vínculo atual com troca de identidade ≠ contrato racial final completo:** conciliar o comportamento de teste/progressão já entregue com exclusividade, descoberta e provas de M07 antes de mudar regras.
- **Mentor/Proficiências continuam adiados para confirmação da equipe**, conforme pedido do usuário. A aprovação estrutural mais recente de Shinigami reduz dúvidas de conceito, mas não revoga esse adiamento de implementação.

## 5. Roadmap vigente desta frente

A sequência abaixo foi reafirmada pelo usuário como **lista obrigatória de trabalhos**, sem deixar itens para trás. Preservar a ordem e acompanhar cada item até sua validação e aceite; implementação existente não encerra automaticamente a etapa. Qualquer reordenação depende de nova orientação do usuário. Mentor/Proficiências mantém a dependência de confirmação da equipe: uma espera não elimina o item do roadmap. As frentes globais da seção seguinte continuam como coordenação, não como autorização automática para implementá-las agora.

1. **Concluir apresentação da entrada Benihime.** Revisar pega central, ambos os braços, apoio/transferência de peso, saída, levantamento, rosto/cabelo/roupa e acompanhamento. Ajustes de proporção/terreno do ciclo 71 já estão entregues. Áudio do nome segue pendente e adiado nesta rodada. Fechar com escuta e aprovação visual do usuário.
2. **Fechar revisão da Higashi.** Avaliar a nova cena entregue, contato da lâmina, pausa, incineração, enquadramento lateral e retorno ao controle. Corrigir a partir de feedback concreto; preservar os dois gatilhos e as condições de morte confirmada.
3. **Ryūjin — Investida e Rajada.** Refinar deslocamento, gestos e identidade dos efeitos com partículas de chamas, conforme estudos aprovados. Não reiniciar o kit inteiro nem adicionar proteção Nishi rejeitada.
4. **Benihime — combate da Zanpakutō e demais técnicas.** Revisão transversal112 obrigatória: arma deve acompanhar punho e efeitos presos à lâmina devem acompanhar seu movimento; comparar com Asauchi/Ryūjin/Hyōrinmaru e estender ao novo combate Senbonzakura, em primeira/terceira pessoa. Tarefa ainda pendente de correção e validação. Correção explicitamente solicitada: a animação de combate da espada está ruim. Revisar ataques básicos/combos, empunhadura, orientação da lâmina, transições e recuperação, em primeira e terceira pessoa, com contato visual coerente com o acerto e sem disputa entre controladores de animação. Não limitar esta etapa aos efeitos das habilidades. Melhorar também gestos e efeitos das técnicas preservando as mecânicas homologadas, inclusive alcance/captura da rede, detonação coletiva, cura e cargas de abertura de caminho. Mudanças na autoridade de hitboxes Better Combat exigem contrato próprio, não são consequência automática da correção visual.
5. **Uryū Ishida.** Próximo personagem novo da fila; fechar o contrato do kit/equipamento Quincy com a equipe antes de implementar. O bloco Quincy do design ainda não está fechado; a existência do NPC não entrega o kit.
6. **Mentor e Proficiências**, após confirmação da equipe; harmonizar com M05/M06/M07, sem duplicar níveis ou converter o NPC de quests em loja de habilidades por conveniência.
7. **Hyōrinmaru — revisão com Blockbench.** Incluir autoria de modelos, rig e animações dos dragões de gelo, além da transformação e animações do personagem. Planejar mandíbula/cabeça, corpo e movimento dos dragões com fontes editáveis; preservar os três dragões da Bankai e os alcances/regras aprovados salvo novo pedido. Blockbench serve à autoria; avaliar GeckoLib para animar os dragões no jogo e manter as animações do jogador na integração compatível com PlayerAnimator, sem substituir globalmente seu renderizador. Validar modelo, percurso, legibilidade, contato e desempenho no Minecraft real. O estado atual foi considerado bom: esta melhoria planejada permanece na etapa posterior, sem reabrir o kit imediatamente.

### Etapa 8 adicionada — eficiência e limpeza do projeto (25/10/2026)

Solicitação explícita do usuário após a integração das três branches: acrescentar **eficiência, velocidade de desenvolvimento e controle de espaço em disco** ao roadmap. Os sete itens anteriores permanecem; esta é uma frente técnica adicional, antes da expansão posterior para NPCs de combate e quests. Não autoriza apagar arquivos nesta rodada de integração.

Manter o trabalho paralelo das IAs em worktrees separados, conforme decisão posterior do usuário. Branches em um único checkout não isolam edições simultâneas. Não remover `Bleach-Modpack-design` nem migrar conversas por inferência.

- Inventariar tamanho lógico e, quando possível, espaço alocado de cada checkout, Git compartilhado, caches, mapas, saves QA, vídeos, screenshots, builds e fontes de autoria. Identificar duplicatas por hash e procedência; duplicação não prova inutilidade.
- Separar fontes/ativos necessários, evidências de homologação, arquivos pessoais, dependências reconstruíveis e resíduos realmente dispensáveis. Preservar fontes Blockbench, áudios originais, mapas autorizados e saves pessoais; não retirar documentação vigente para reduzir volume.
- Propor retenção/arquivamento dos testes e capturas antigos com índices, hashes e caminhos recuperáveis. Conferir se assets de produção ou documentação dependem deles antes de qualquer remoção.
- Medir tempo de build incremental, preparação de cliente, testes e autoria. Priorizar gargalos medidos, evitando `clean` indiscriminado e recompilações simultâneas competindo pelo mesmo cache/hardware. Manter coordenação de Minecraft/Blockbench entre agentes.
- Revisar arquivos rastreados/ignorados, logs e scripts com caminhos rígidos, sem alterar bibliotecas/modelos por conveniência ou quebrar reprodução em clone limpo.
- Entregar proposta concreta de limpeza, estimativa de economia e procedimento de recuperação; executar apenas o escopo aprovado e conferir build/QA pertinentes depois. Não usar remoção forçada de worktree para contornar arquivos não salvos.

Medição preliminar de25/10, antes da integração: checkout design com aproximadamente6,32GiB de tamanho lógico; run-benihime-qa3,72GiB, Docs1,84GiB. Não é medição de espaço físico recuperável nem autorização para apagar esses diretórios.

### Controle obrigatório de fechamento

**26/10 — [112: revisão obrigatória arma/mão/efeitos](../combate/112-tarefa-revisao-combate-armas-maos-efeitos-2026-10-26.md):** usuário relata armas/poderes sem acompanhar braços nas animações novas. Comparação inicial confirma ausência de canais de item nos seis JSONs Benihime/Senbonzakura versus rightItem na referência nativa; causa completa ainda exige reprodução de renderer/camadas, principalmente em primeira pessoa. Tarefa transversal pendente, vinculada ao item4 e ao aceite do combate Senbonzakura. Preservar identidades Asauchi/Ryūjin/Hyōrinmaru, áreas fixas, mecânicas e demais itens do roadmap.


**26/10 — [111: integração Senbonzakura e C vertical Ryūjin](../senbonzakura/111-integracao-senbonzakura-corte-vertical-ryujin-2026-10-26.md):** Antigravity08105c2 integrado no merge localdb0f764, sem conflito;110 preservado em6d3c9b3. Revisão remove sobreposição de melee legado/Better Combat, isola QA e limita bônus de alcance ao Senbon Bankai. C com duas mãos, elevação e contato vertical no solo; brasas reduzidas e apoio do conjurador preservado. Check147 regressões/233 GameTests e10cenários gráficos amostrados. Aceite artístico pendente; pausas da destruição extensa ficam no item8 de eficiência. Sem push/main.


**26/10 — [110: Ryūjin40s/18s, Minami10 e C](../ryujin/110-ryujin-roteiro-longo-minami-corte-supremo-2026-10-26.md):** implementados roteiro em relógio de apresentação independente, trilha original com ducking, dez soldados de6HP com carvão/magma e persistência temporária no Pacífico, e preparação do C56ticks/impacto40. Mecânica release60/commit40, dano/custos/passivas preservados. Check/build147 regressões,231 GameTests e nove cenários reais amostrados. Aceite artístico/auditivo pendente; fontes locais sem commit/push. Demais itens obrigatórios e Senbonzakura paralela preservados.


**26/10 — [109: transformação Ryūjin](../ryujin/109-ryujin-frontal-fogo-texturizado-calor-2026-10-26.md):** nova apresentação frontal e sol texturizado implementados pelo Codex na Feature, para playtest. Preservados Investida/Rajada aprovados, Higashi pendente e item8 de eficiência. Senbonzakura combate/Hakuteiken continua na frente paralela. Nenhum aceite artístico automático.

**Revisão de21/10 — [ciclo88](../hyorinmaru/88-revisao-kit-hyorinmaru-hidra-erupcao-storyboards-2026-10-21.md):** usuário reorganiza o repertório do item7: Ryūsenka em Bankai H; nova hidra ofensiva em N; Erupção Glacial em B; Sennen ampliada transferida para Shikai B. C Bankai permanece Hyōten. Dois vídeos analisados e três storyboards criados, sem implementar mudanças. Atualizar migração/maestrias junto dos slots quando houver código; os demais itens obrigatórios permanecem.

**Plano de21/10 — [ciclo87](../hyorinmaru/87-plano-implementacao-hyorinmaru-transformacao-kit-2026-10-21.md):** detalhada a implementação futura do item7 e do repertório de quatro ações por forma, a partir da direção visual86 aceita. Ordem: contratos → pescoço/rig → transformação/aparência → baforada/estados → Bankai H/N/B/C → Shikai/selada → acabamento, perfis e observador. Documento distingue código atual e mudanças propostas; nada implementado nesta rodada e nenhum outro item eliminado.

**Discussão de21/10 — [ciclo86](../hyorinmaru/86-prototipo-hyorinmaru-hidra-baforada-transformacao-2026-10-21.md):** item7 recebe nova proposta visual: três pescoços orgânicos se formam, baforada cobre o jogador e atinge inimigos à frente, neve revela asas/cauda novas. Apenas storyboard e estudo de contrato; duração/dano/fragilidade não implementados nem homologados. Usuário testa84; demais itens da lista obrigatória continuam preservados.

**Retorno de21/10 — [ciclo84](../benihime/84-revisao-combate-benihime-hyorinmaru-2026-10-21.md):** usuário reabriu combate Benihime e pediu auditoria das tentativas Hyōrinmaru integradas na branch. Itens4 e7 em refinamento e validação; demais pendências e fila preservadas. Transformação140ticks, hidra cenográfica separada dos três projéteis e autoria Blockbench corrigidas; esgrima Benihime revisada no Better Combat. Não constitui aceite artístico automático.

**Retorno de21/10 — [ciclo81](../benihime/81-benihime-selada-bettercombat-entrada-dash-ryujin-2026-10-21.md):** vídeo reabriu item1 por cancelamento ao andar e item3 pela corrida no dash. Revelação agora continua ao sair da câmera; dash com giro/horizontalidade retomados e subida verificada. Item4 inclui integração Better Combat com três animações próprias, quatro técnicas seladas, Hiasobi ampliada e suprema raio12/base40 com destruição limitada/protegida de terreno. Implementado para testes; não marcar homologado pelo agente. Nake/escudo com carga/parry continuam propostas separadas, sem aplicação automática.

**Retorno de21/10 — [ciclo80](../benihime/80-benihime-fios-costura-final-reformulacao-2026-10-21.md):** item4 agora inclui reformulação autorizada: Hiasobi independente de fios sem armadilha + combo de rede; Dissecação em dois contatos; Caminho emB com três cargas; supremaC Costura Final e gestos próprios da manifestação. Base e Photon135 regressões/158 GameTests por perfil; cliente base13cenários/1144quadros. Homologação visual do usuário pendente. A proposta selada79 não foi aplicada automaticamente; demais itens permanecem obrigatórios.


**Retorno de21/10 — ciclos [78](../ryujin/78-higashi-preparacao-quadril-corte-ascendente-2026-10-21.md)/[79](../benihime/79-proposta-reformulacao-benihime-selada-shikai-bankai-2026-10-21.md):** manejo Higashi reaberto por posicionamento/corte ascendente; correção de quadril/curva/rastro entregue para revalidação, sem voltar à prévia indiscriminada. Item4 ampliado a pedido do usuário: inventariar/reformular o kit Benihime e propor quatro ações para a forma selada, além de Shikai/Bankai. Proposta ainda sem implementação de novos poderes; entrada/manifestação mantidas. Demais itens da lista continuam obrigatórios.

**Retorno posterior — [ciclo 77](../benihime/77-auditoria-video-higashi-combate-benihime-2026-10-20.md):** usuário considera Benihime boa; parecer visual favorável à entrada nas duas invocações noturnas. Preservar a cena/modelo/áudio; limites de escuta/multiplayer continuam registrados. Higashi reaberta por gatilho de prévia indiscriminada: correção exige confirmação de morte, sem cena longa no sobrevivente/sem alvo. Item 4 entregue para testes: três cortes básicos próprios Benihime e oito gestos sem alterar regras de dano/BC; doze cenários gráficos e suítes base/Photon aprovados tecnicamente. Aceite dos novos ataques ainda pendente.

**Atualização de execução — [ciclo 76](../ryujin/76-ryujin-investida-rajada-refinamento-2026-10-20.md):** o usuário declarou “a higashi está bom até o momento” e autorizou avançar antes da nova bateria. Higashi preservada; item 3 (Investida/Rajada) implementado e conferido no cliente base; 129 regressões/155 GameTests em base e Photon. Ainda sem aceite artístico do usuário. Item 1 continua com revisão final de áudio/visual pendente. A próxima etapa após o item 3 permanece combate da espada e técnicas Benihime.

**Histórico de testes — [ciclo 75](../benihime/75-testes-benihime-higashi-proxima-etapa-2026-10-20.md):** laboratório aberto para revisão manual dos itens 1/2; Higashi testada com duas mortes confirmadas e um sobrevivente. Isso não dá baixa no aceite artístico/escuta. Próxima implementação continua Investida/Rajada, sem omitir as etapas seguintes.

**Entrega posterior do item 1 — [ciclo 74: palco, penumbra, câmera e áudio](../benihime/74-benihime-palco-penumbra-camera-audio-2026-10-20.md):** usuário retomou e autorizou a correção de mixagem antes adiada. Piso visual temporário, área de luz preservada no jogador, orientação de palco menos obstruída e retorno orbital implementados; mix com trilha reduzida antes do nome e fala reforçada. Resultados/limites no relatório 74. Esta entrega não dá baixa automática no aceite artístico do item.

**Evidência posterior do item 1 — [vídeo do usuário, ciclo 73](../benihime/73-analise-video-usuario-entrada-benihime-2026-10-20.md):** quatro invocações analisadas por quadros. Revelação/elevação legíveis no espaço aberto; close excessivo da cabeça no retorno da câmera e oclusão por paredão/árvore observados. Acompanhamento considerado bom pelo usuário em teste fora da gravação. Interrupções não testadas; áudio sem nova avaliação auditiva. Item permanece aberto, sem código nesta análise.

- [x] 1. Entrada Benihime aceita pelo usuário; preservar.
- [ ] 2. Higashi: mecânicas preservadas; novo aceite específico da coreografia ainda não registrado.
- [x] 3. Investida e Rajada Ryūjin aceitas; proteção da ativação está na frente separada29/10.
- [x] 4. Benihime atual aceita em29/10; não reabrir kit/esgrima por notas antigas.
- [ ] 5. Uryū base aceita provisoriamente; Vollständig4185558 implementada e em playtest humano. Antithesis executável/aquisição narrativa posteriores.
- [ ] 6. Mentor e Proficiências: aguardando equipe, sem implementação ativa.
- [x] 7. Hyōrinmaru concluída e homologada; fora da fila ativa.
- [ ] 8. Eficiência/consolidação/QA: frente transversal em andamento; sem nova exclusão automática.
- [ ] 9. Senbon: combo aceito e preservado; Garden7750815 em correção/auditoria, não integrado. [Prompt executivo atualizado](../prompts-encerrados/prompt-antigravity-garden-prisao-2026-10-29.md), fases sincronização → estado/dano → VFX → QA → auditoria; sem retorno automático à poderes.
- [x] 10. Proteção temporária Bankai/cancelamento Ryūjin integrados e aceitos pelo usuário; preservar.

**Aceites posteriores de25/10:** entrada Benihime validada pelo usuário, incluindo o refinamento102; Investida/Rajada aprovadas. Higashi será validada depois. A substituição da boneca do kit selado Benihime foi solicitada, mas a alternativa ainda não foi fechada. Esses aceites atualizam os registros históricos acima; não significam homologação de todas as técnicas, áudio em observadores ou multiplayer. Integração e validações combinadas serão registradas no105.

Itens abertos representam o trabalho restante desta rodada de melhorias, não ausência de toda a implementação anterior. Dar baixa apenas com evidência da entrega pertinente e aceite correspondente, registrando dependências ainda abertas.

### Frente proposta após concluir a lista

O usuário informou que **a equipe já está desenvolvendo mais os Hollows**. Registrar como trabalho em andamento informado, sem presumir integração, estado da branch ou homologação: conferir commits, documentação e contratos quando chegar a hora, evitando duplicação de IA, entidades e conteúdo.

Após fechar os sete itens, a próxima direção proposta é **NPCs de combate e quests da lore**. Primeiro alinhar os módulos de NPCs/encontros/quests/campanhas e o conteúdo Hollow disponível; depois definir uma primeira sequência jogável com NPC combatente, comportamento/ataques e missão contextual com objetivo, recompensa e persistência. Preservar a decisão de M03 sobre ausência de ajudantes canônicos nos combates de bosses do jogador; NPC de combate não implica automaticamente companheiro de campanha. Planejamento posterior ainda deverá fechar quem luta, em quais condições e como as missões usam esses encontros. Esta direção não antecipa implementação agora nem substitui a lista obrigatória acima.

**Preservados:** Zaraki, Senbon/Byakuya e fundamentos homologados. **Aizen:** poderes adiados, não excluído do universo/campanha/NPCs. **Gin:** retirado da fila de poderes desta frente; isso não ordena remover skins ou referências narrativas existentes.

## 6. Trabalho global ainda necessário — coordenar com a equipe

- **Design:** continuar M06-08 e os blocos raciais seguintes; depois M07. Antes de migrar atributos/ensino, transformar as decisões em contratos de dados, custos, compatibilidade e uma primeira fatia jogável.
- **Progressão e campanha:** ligar criação de personagem, descoberta do poder, treinamento, provas, quests, mentores, recompensas e formas numa jornada coerente. Rever compra de forma atual frente ao modelo narrativo final; não trocar por uma regra ainda não fechada.
- **Conteúdo do mundo:** NPCs com papéis efetivos, encontros/mobs/bosses, objetivos nas localidades, viagens finais e coerência entre saves e instalação de mapas. Distribuição dos mapas depende das autorizações registradas no README; documentação de proveniência de skins, áudio e demais recursos precisa acompanhar a entrega.
- **Interface:** consolidar o que já foi feito no pipeline GUI; revisar espaço para quests maiores, escalas e navegação. Hotbar de combate, novos indicadores, feedback de treino/pressão e recursos de disciplinas devem seguir os contratos finais, sem assumir que todas as propostas de arte são obrigatórias agora.
- **Integração e multiplayer:** dois clientes reais/observador remoto, servidor dedicado, reconexão/morte/dimensão, cancelamento das cenas, sincronização e recuperação de câmera/sons. Testar progressão e missões compartilhadas; não limitar validação ao singleplayer de poderes.
- **Desempenho:** medir frametimes e custo de partículas/modelos/cenas com hardware e cenário registrados. Contadores ocasionais de FPS não constituem benchmark. Definir perfis/limites visuais a partir dos resultados.
- **Estabilização e distribuição:** fluxo completo em mundo novo/existente, compatibilidade dos pacotes, reprodução em clone limpo, migrações de dados e critérios explícitos de aceite. Reavaliar pendências antigas pela evidência atual, em vez de reexecutar cegamente todo checklist de setembro.

## 7. Ferramentas e dependências — situação real

- **Better Combat 1.9.0 + PlayerAnimator 1.0.2-rc1 + Cloth Config 11.1.136; GeckoLib 4.8.4:** integração existente no perfil base. Expandir conforme necessidade e contrato, preservando Zaraki e evitando dois controladores disputando a mesma pose/ataque.
- **Blockbench/plugin GeckoLib e FFmpeg:** já usados/preparados nos ciclos anteriores para fontes editáveis, análise e evidências. Caminhos em `build/` são cache/artefatos locais, não garantia de instalação permanente em qualquer clone. Fonte de modelo e runtime procedural continuam distintos.
- **Photon 1.1.17/LDLib 1.0.42:** piloto opcional; testes de servidor passaram no perfil experimental, mas faltam homologação gráfica/editor e comparação de desempenho. Não tornar obrigatório para encerrar a Bankai. Há avisos recuperados documentados no scanner/editor.
- **Pipeline GUI e aparência:** ferramentas próprias já existentes em `tools/gui` e `tools/appearance`; reutilizar em vez de tratar autoria de telas/skins como infraestrutura ainda ausente.
- **spark:** candidato à medição controlada; benchmark ainda pendente. **Audacity, Blender, Aseprite/LibreSprite:** opcionais conforme tarefa, sem instalação nova nesta rodada.
- **Curios, SmartBrainLib e TerraBlender:** possibilidades para equipamentos, IA e mundo, respectivamente; dependem do contrato e da equipe responsável. Não são um pacote de instalações já aprovado como requisito universal do mod.
- **WorldEdit:** apoio opt-in de validação, com JAR local documentado; não presumir presente em clone limpo nem transformá-lo em dependência obrigatória de produção.

## 8. Documentos que exigem reconciliação

Correções aqui registradas para a equipe: documentos externos a `Docs/poderes` foram consultados, mas permanecem intactos por restrição desta frente.

1. [Mapa modular](../../../game-design/00-mapa-modular.md) e [handoff de game design](../../../game-design/00-handoff-para-outro-chat.md): atualizar o ponto de retomada. O convite antigo para iniciar M04/bloco 3 não é a próxima tarefa atual; ler conclusões de M04, M05 e M06-07.
2. [M04](../../../game-design/04-racas-e-origens.md) e [M06](../../../game-design/06-habilidades-e-combate.md): alinhar cabeçalhos com as decisões posteriores no corpo. Preservar histórico, distinguindo claramente revisões superadas.
3. [M02](../../../game-design/02-trilhas-de-progressao.md): sinalizar as revisões REV-M02-01 a 05 de [M05](../../../game-design/05-atributos-e-recursos.md), além da Proficiência orgânica do M06-07. Compra de ranks técnicos/compra de Mastery não deve reaparecer por leitura isolada do texto antigo.
4. [README geral](../../../README.md), [arquitetura](../../../arquitetura/01-arquitetura-geral.md), [rede](../../../arquitetura/06-rede-sincronizacao.md), [persistência](../../../arquitetura/07-persistencia-nbt.md) e [habilidades](../../../arquitetura/05-sistema-habilidades.md): separar snapshot DMZ, MVP histórico e runtime atual. Valores 2.1/2.3/2.19 e schema 3 não descrevem o protocolo 2.28/schema 9 vigente.
5. [Checklist MVP](../../../planejamento/todo-mvp.md) e [plano MVP](../../../planejamento/plano-implementacao-mvp.md): reclassificar itens já superados por técnicas, mobs próprios, modelos 3D e novas telas. “Não existem técnicas ativas” não vale mais. Pendências de multiplayer/escala/fluxo continuam exigindo evidências atuais, não uma baixa automática.
6. [Roadmap visual](../../../arte/roadmap-visual.md) e [arquitetura UI](../../../arquitetura/08-ui-hud.md): reconciliar com `telas-decisoes.md`, layouts JSON e pipeline já implementados. Não considerar Diário/Personagem/seletor de formas apenas propostas de arte.
7. [Viagens](../../../planejamento/plano-viagens-soul-society.md): distinguir atualização de outubro do plano original “não implementado”; dimensões/preset/mapas/TP provisório já existem, portais definitivos ainda faltam.
8. [NPCs e quests](../../../planejamento/plano-npcs-quests.md): a abertura informa implementação de `quest_giver`, mas o plano original abaixo ainda diz que ele não existe. Marcar explicitamente esse trecho como histórico; ampliar referência aos NPCs adicionais sem quests.
9. [Manual geral do jogador](../../../jogador/manual-do-jogador.md): criação/aparência/NPCs recebeu atualizações, mas permanece afirmação de durabilidade da Asauchi incompatível com o contrato atual de indestrutibilidade. Consolidar também controles e kits com o [manual da frente poderes](manual-do-jogador.md).
10. [Inicialização](../../../desenvolvimento/manual-inicializacao.md) e [build/dependências](../../../arquitetura/10-build-dependencias.md): conferir instruções para clone limpo, perfis base/Photon e dependências locais; conservar separação entre ferramentas de autoria e mods exigidos do jogador.

Os READMEs e a continuidade desta frente passam a apontar para este ciclo. Os relatórios antigos continuam como registro datado, não como novas tarefas autorizadas.

## 9. Evidências e fechamento desta revisão

Referência técnica mais recente: **127 regressões e 151 GameTests**, base e Photon, registrados no ciclo 71; capturas reais Benihime dia/noite/apoios +1/+2 e os dois gatilhos da Higashi. São resultados históricos, não testes reexecutados agora. Vídeos amostrados/silenciosos não homologam escuta ou fluidez contínua. Áudio tem feedback negativo atual sobre inteligibilidade do nome; dois clientes reais e benchmark controlado continuam pendentes.

Nesta rodada: inventário documental, conferência de fontes e código pontual, revisão de links dos documentos novos e `git diff --check`. Sem mudança de gameplay, áudio, modelos ou bibliotecas. O próximo trabalho da frente continua **fechar a apresentação Benihime e revisar a Higashi entregue**, respeitando o adiamento atual da mixagem; em paralelo de planejamento, a equipe pode continuar **M06-08**. Nenhuma das pendências deste relatório dispara implementação automaticamente.
# Adendo de26/10/2026 — auditoria113

A transformação longa da Ryūjin foi rejeitada por duração após teste do usuário. [Ciclo113](../ryujin/113-auditoria-video-ryujin-combate-tres-frentes-2026-10-26.md) propõe12s e separa três frentes de trabalho: Codex cuida do vínculo comum arma/mão, Ryūjin/câmera/áudio e diagnóstico do impacto; Antigravity1 cuida do combate Senbon; Antigravity2 cuida do combate Benihime. Prompts114/115 preparados, execução ainda não iniciada. Amostra sonora original fora do runtime, pendente de escuta/aceite. Nenhuma etapa obrigatória removida; revisão transversal112 e eficiência/limpeza permanecem. Este adendo não reabre Zaraki nem transforma builds históricos em aprovação visual atual.
# Adendo26/10 — entrega119

[Ryūjin curta implementada e testada](../ryujin/119-entrega-ryujin-curta-audio-camera-2026-10-26.md):12s, falas2s/8s, música/fogo separados e retorno por trás à primeira pessoa;148 regressões,233 GameTests e12cenários reais amostrados. Aguardando avaliação artística/auditiva do usuário. [Contrato118](../combate/118-contrato-comum-arma-maos-efeitos-2026-10-26.md) não homologa automaticamente combos Benihime/Senbon. C: varredura por colunas sem mudar área/dano, mas439ms no terreno e lacuna amostrada1,03s confirmam pendência de eficiência no item8. Nenhum item obrigatório removido; main/Zaraki e entradas aprovadas preservadas.
# Adendo26/10 — integração120

[Entregas Antigravity integradas](../senbonzakura/120-integracao-antigravity-combates-benihime-senbon-2026-10-26.md) em9713af1, após preservar a Ryūjin curta emfdca0de. Benihime: duas estocadas+corte horizontal; Senbon: canais do item e combo refinado.148 regressões,233 GameTests e10cenários reais amostrados. A revisão112 continua aberta para aceite de movimento/empunhadura, emissor Senbon ligado à lâmina e demais perspectivas. Pausa do C segue no item8 de eficiência. Nenhuma etapa obrigatória removida; main/Zaraki preservadas. Commits/merges locais, sem push nesta rodada.

# Adendo26/10 — revisão documental121

[Revisão do horizonte na main](121-revisao-main-planejamento-futuro-2026-10-26.md): próximo módulo documentalM11 com retornoM05, sem antecipar a produção NPC/quests à nossa lista obrigatória. M08–M10 têm conteúdo em especificação; NPCs-fontes, adversários e rotas precisam compor percursos jogáveis. Usuário aprovou o movimento Benihime e a base Ryūjin12s; Antigravity continua Senbon e VFX Ryūjin em paralelo. Mantidas revisão112, kit selado pendente, Uryū/contrato Quincy, Mentor/Proficiências adiados, Hyorin/Blockbench e eficiência/limpeza. Aizen poder adiado, Gin fora e Zaraki preservada. Somente documentação nesta rodada.

# Prioridade atualizada em27/10 — eficiência e retenção150

O item8 passa a prioridade transversal, em paralelo à homologação e antes de expandir NPCs/quests, preservando a lista obrigatória. O [plano150](150-prioridade-eficiencia-limpeza-retencao-qa-2026-10-27.md) determina inventário, consolidação documental, retenção mínima por feature e remoção revisada de duplicatas/derivados após aceite. QA atual soma aproximadamente2,05GiB em8.616arquivos. Provas das regressões Senbon/Higashi permanecem até fechamento; não manter todos os brutos indefinidamente. Limpeza do checkout e redução do histórico Git são operações distintas. Nenhum arquivo removido nesta rodada.

# Estado do combate em27/10

[Documento por assunto](../senbonzakura/estado-combate-senbon-higashi.md): correções de coreografia Senbon/Higashi feitas e testadas pelo Codex; matriz do renderer fundamenta nova regressão.151regressões/237GameTests e11cenários gráficos finais. Itens2/4 aguardam aceite artístico do usuário; nenhuma baixa automática de feature. Demais itens obrigatórios, eficiência e NPCs/quests posteriores preservados.

# Priorização aprovada em27/10 — duas novas frentes em planejamento

Hyōrinmaru concluída, fora do trabalho pendente. Uryū começará pelo arqueiro tradicional; TYBW posteriormente, conforme escolha explícita. [Plano Uryū](../quincy/plano-uryu-arqueiro-tradicional.md) e [substituição selada Benihime](../benihime/plano-benihime-substituicao-selada.md) preparam duas conversas Antigravity. Slots e Hadō91 ainda são propostas; nenhuma branch/código/prompt executivo despachado nesta rodada. Higashi/Senbon continuam aguardando teste do usuário, eficiência permanece transversal, Mentor/Proficiências aguardam equipe e NPCs/quests seguem na etapa posterior.
