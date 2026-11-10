# Ryūjin, auditoria do Antigravity e avanço da lore

Revisão de 09/11/2026. Base principal conferida em `Feature-Poderes-bankais`, `662239f1`. O teste humano aprovou a melhora da coroa e apontou perda de leitura da espada durante a transformação. As hipóteses abaixo orientam a próxima bancada. Os resultados de A, B e C são auditorias de artefatos existentes.

## Ryūjin: devolver a lâmina ao primeiro plano

No quadro 84 do perfil integrado, as labaredas largas cruzam a área da arma. No quadro 208, a lâmina carbonizada volta a ser legível, embora alguns sprites escuros cruzem a ponta. A distorção de framebuffer do mod fica desativada quando Oculus está carregado, inclusive no atalho integrado. O fogo translúcido da lâmina e da base e as partículas soltas continuam ativos. A imagem sustenta uma hipótese de sobreposição ou composição das camadas. Ela não identifica sozinha o emissor responsável nem prova que o modelo deixou de ser desenhado.

1. **Diagnóstico e máscara da espada.** Fixar JAR, shader, pose, câmera e instante. Comparar o controle, uma captura com fogo da lâmina isolado, uma com base/frente isolada e outra com partículas pequenas isoladas. Se só a espada ficar errada com o shader, comparar o passe da arma no perfil integrado e no Shimmer. Se as camadas forem a causa, proteger o contorno do gume e a guarda com a profundidade/silhueta da arma. Deslocar a maior parte do calor para trás ou para fora das bordas, com pequenas línguas junto ao gume e proteção mais forte no close. Evitar baixar a opacidade global ou desenhar a arma por cima de obstáculos do mundo. Aceite em dia/noite, mão direita/esquerda, frente/¾, nos marcos de ignição e selamento. Guarda, gume e ponta precisam permanecer legíveis em movimento. Comparar também as partículas pretas no integrado.
2. **Profundidade atrás do sol.** Experimentar uma faixa de fumaça grafite com bordas suaves acima do paredão, atrás da coroa. Subir e dispersar em massas irregulares, com pequenas zonas quentes onde a luz atravessa. Dar brilho apenas às cristas de algumas labaredas e ao impacto do selo, sem encher o quadro de emissivos. Ensaiar sombra e brilho separadamente. Conferir que o contraste separa sol, fogo e céu, sem faixa chapada ou escurecimento da arma.
3. **Continuidade com o kit.** A transformação já termina concentrando o calor no fio. Em combate, reaproveitar a mesma linguagem de calor contido e liberar calor só na ação. O kit Bankai no código usa `flame_dash`, `higashi`, `minami` e `steam_cut`. Começar por **Higashi**, que melhor comunica o foco no gume. Ensaiar preparação, risco concentrado no contato e cinzas no retorno, depois avaliar dash, Minami e vapor por função. Preservar dano, hitboxes, custos e cooldown no primeiro ensaio visual. Só propor mudança mecânica se o playtest do kit expuser um problema concreto de papel, comando ou ritmo.

O ponto de controle é o [acabamento e matriz v16](historico/ryujin/ryujin-v16-acabamento-e-perfis-forge-2026-11-07.md), mais os quadros 84/112/144/208 do ensaio local `Bleach-Modpack-teste-mods/build/visual-lab/run-benihime-qa/corona-integrado-on-1794154680212946000`. O parecer humano melhora o status artístico da composição solar. Permanecem separados o suporte de iluminação a entidades, as partículas pretas e o custo do Complementary.

## A — Quincy e Vollständig

- O checkout está em `9eb6a057`, com trabalho local relatado sobre essa base. O JAR local confere com o SHA-256 `9c66de3bba2b3abe6f018ee0c77cd590b5bd081c6e9c1ded9a9dd85ffe91015a`. O log Forge confirma 298 testes obrigatórios aprovados. Os dois manifestos conferem em disco, com 56 e 43 arquivos verificados.
- A folha de contato mostra as cinco poses em duas vistas e dois níveis de VFX. Os arquivos de emergência e retorno têm respectivamente cinco e três quadros codificados. Os quatro GIFs de ação têm cinco quadros cada. Não há MP4 nos dois pacotes auditados. Os estágios do arco diminuem o salto de rotação, mas a troca por limiares do modelo e esses quadros não comprovam movimento fluido.
- No primeiro disparo, a captura de pose em 224 registra zero projéteis, a outra captura de release em 225 registra cinco, e o retorno em 231 registra o projétil ID 3. Isso prova aparecimento nas amostras seguintes, sem demonstrar a continuidade desde o nock ou a causa do intervalo. Para fechar A, gravar o cliente em tomada contínua com um perfil próximo e frente/¾, marcar input, primeira renderização da flecha e posição da corda. Registrar âncora, posição inicial renderizada e contato em 0–8 ticks após a soltura. Separar o arquivo visual do log autoritativo e entregar a origem reproduzível do diff/JAR.

## B — Rukia, persistência e recuperação

- `3725904c` e `25a40371` estão no checkout da Frente B. O JAR de 19.227.340 bytes confere com o SHA-256 `819354ef9aaaaaa2d01de832bcf51c4dabb3203fdab79f459a1930224a856c4a`. O log da execução Forge confirma 306 testes obrigatórios. A suíte e o JAR são verificáveis localmente.
- Em `tools/qa/antigravity_p0/test_server_restart_and_recovery.py`, o orquestrador invoca `sys.executable` duas vezes. Os processos escrevem e leem `playerdata/<uuid>.json` e `entities/ground_items.json`. Isso é uma fixture sintética de dois processos. Fica em aberto o reinício de servidor Forge com recarga real de `.dat` de jogador, capability e entidade de item pelo save de mundo. Dois PIDs e UUID idêntico não demonstram isso. O trabalho anterior com FakePlayer e NBT comprimido é um teste distinto.
- O GameTest `dropLossDespawnAndCraftingRecoveryRoute` exercita o drop com inventário cheio, remove a `ItemEntity` com `discard()` e verifica rediálogo sem duplicação. Depois consulta `RecipeManager.byKey`, lê `getResultItem` e injeta o resultado no slot zero. Isso confirma a receita registrada, o tipo de item, sua compatibilidade com Better Combat e visibilidade de MAIN-SUB-02. A prova de bancada jogável ainda precisa montar os ingredientes, retirar o resultado e confirmar que a quest pode avançar. Uma verificação de visibilidade também não comprova que a nova espada seja condição do desbloqueio.
- **Atenção ao design.** A receita é uma rota técnica do JAR atual. [M11-06A](../game-design/11-itens-e-economia.md) aprovou futuramente a missão repetível de Ōetsu após a formação, com retirada do crafting comum. [M13 de 30/10](../game-design/13-campanhas-e-sidequests.md) aprovou a Asauchi inicial da Rukia na campanha. As duas decisões cobrem momentos diferentes. Antes de retirar a receita, especificar como um jogador ainda em MAIN-SUB-01/02 recupera a espada perdida. Orientação contextual e proteção de drop podem reduzir a fricção. O fallback de longo prazo continua aberto.
- **Próxima prova de B.** Duas execuções Java/Forge sequenciais em save descartável. No primeiro servidor, completar a etapa até o drop com inventário cheio, salvar e encerrar limpo. No segundo, abrir o mesmo save, reconectar com o mesmo UUID, carregar o chunk do drop, consultar o estado pela API do jogo e repetir o diálogo. Entregar PID, comando, log de save/boot, evidências de quest, SP, flag, item no mundo e delta de itens. Separar ensaio de dois jogadores simultâneos e bancada real de recuperação. P0 continua aberto.

## C — o mapa serve como inventário histórico

Extraí as linhas da seção 2 do mapa e comparei os caminhos exatos com `git ls-tree -r --name-only <ref> -- Docs/poderes`. As 277 entradas Markdown da feature usam a extensão `.md`.

| Referência | Arquivos em poderes | Markdown | Cobertura das 243 linhas únicas de C |
| --- | ---: | ---: | --- |
| `9f75b679` | 6.480 | 243 | Conjunto exato |
| `25a40371`, checkout atual da B | 6.482 | 245 | Faltam dois relatórios posteriores de B |
| `662239f1`, branch de poderes | 7.611 | 277 | 241 correspondências, 36 ausentes e dois exclusivos da linhagem de B |

Entre as ausências estão a auditoria P0 da feature, guias de VFX e observabilidade, pranchas Quincy, comparações BleachCraft e a série recente da Ryūjin. As linhas de continuidade e de decisões precisam ser verificadas por seção. A taxa de links do relatório corresponde ao universo antigo alegado e não foi reproduzida para a feature. Os três exemplos de C também pedem ajustes: P0 deve separar os ensaios reais do reinício sintético; o prompt Senbon 114 é ordem passada e precisa de um sucessor comprovado para qualquer regra de combate citada; no caso Ivan/XERJ, envio e resposta seguem **sem confirmação**, escopo e atribuição seguem abertos, GPL-3.0 é a preferência e não houve autorização MIT. A [fonte do contato](continuidade-quincy-senbon-xerj-2026-10-31.md) permanece em poderes.

| Material | Destino editorial |
| --- | --- |
| Decisões atuais, riscos, responsáveis | Um índice curto de entrada e guias por área. Cada decisão aponta para a fonte e para a revisão que a substitui, se houver |
| Repetições de status, comandos e planos antigos | Tirar da leitura obrigatória, manter no histórico e resumir em uma linha por mudança real |
| Prompts encerrados | Indexar por frente/data, com o destino da entrega. Extrair procedimentos transferíveis para o guia ou skill. O prompt fica como registro do pedido |
| Provas brutas, falhas, licenças e autoria | Preservar caminhos e proveniência. Os guias linkam o menor conjunto de evidências que sustenta cada afirmação |
| Progressão, maestria e campanhas | O GDD mantém a autoridade de produto. O guia de poderes referencia as decisões e registra implementação, QA e desvios, sem criar um segundo GDD |
| Duplicata idêntica ou derivado regenerável | Candidato a remoção só após conferir hash, referências, origem e reprodução. Nenhum original foi classificado para exclusão nesta rodada |

**Piloto de união para Ryūjin.** A leitura de trabalho pode ser reduzida a uma página vigente com quatro seções. Cena e marcos partem de [v14e](historico/ryujin/ryujin-v14e-olho-frontal-cinzas-2026-11-07.md). Mixagem e direitos apontam para [áudio 15 s](historico/ryujin/ryujin-audio-15s-integracao-local-2026-11-07.md). Render, kit e critérios de promoção partem da [matriz v16](historico/ryujin/ryujin-v16-acabamento-e-perfis-forge-2026-11-07.md), com a nova composição integrada e o retorno humano acima. Câmera e materiais anteriores ficam como comparação histórica, com links dos ensaios úteis. Esse arranjo substitui a leitura serial de versões para retomar o trabalho. Os relatórios por ciclo continuam como evidência.

Para liberar a consolidação ampla, C precisa reconciliar as 36 ausências e os dois exclusivos, verificar links relativos e âncoras a partir da nova estrutura, separar decisões de propostas e provar um piloto com fonte, seção, destino e estado. Só depois avaliar arquivamento físico. A extensão de cada guia decorre do conteúdo único e da facilidade de navegação.

### Destinos preliminares para as 36 ausências

Os grupos abaixo cobrem os 36 caminhos ausentes por função editorial. Para as séries de revisão, a classificação é por função do arquivo. Ainda cabe marcar seções e sucessores antes de qualquer movimentação.

| Grupo | Ausências | Destino preliminar |
| --- | ---: | --- |
| Ryūjin e comparações aplicadas | 14 | As treze fontes `ryujin-*` de áudio, v9–v16 e olho/parede, mais `comparacao-bleachcraft-ryujin-v13-e-plano-v14`. Extrair cena, áudio e limites atuais. Manter experimentos de câmera, sequência v14 e estudos de efeito como histórico |
| Referências, stack e método | 8 | `analise-concorrencia-bleachcraft-rebirth`, `bleachcraft-videos-ecossistema`, `ensaio-qualidade-stack-animacao`, `guia-transformacoes-modelagem-vfx-qa`, `plano-poses-storyboards-modelagem`, `plano-stack-visual-animacao-camera-shaders`, `quincy-pranchas-modelagem` e `revisao-qualidade-videos-stack`. Unir o método no guia de QA, indexar referências externas e ligar as pranchas ao capítulo Quincy |
| Governança e persistência | 4 | `auditoria-antigravity-retornos-v12`, `divisao-frentes-v11`, `p0-auditoria-dados-saves` e `revisao-ryujin-v13-e-entregas-antigravity`. Extrair decisão, evidência e responsável vigentes para a abertura ou seção de persistência. Guardar a revisão original |
| Ordens de execução | 10 | Oito `prompt-antigravity-*` de A, B, C, v11 e v12, incluindo o prompt A de VFX da v11 já superado, mais o pacote `prompts-antigravity-proximo-ciclo` e o prompt Manus de áudio. Reconciliar o status de cada ordem com sua entrega e indexar por data |

Os dois exclusivos da linhagem B são `antigravity-p0-rukia-auditoria-persistencia-2026-11-06.md` e `antigravity-p0-rukia-proposta-fatia-p1-p2-2026-11-06.md`. São fontes de auditoria e proposta de B, respectivamente. Referenciar a revisão cruzada enquanto estiverem na outra linhagem.

## D e E — início em paralelo

- [D — Laboratório de autoria e QA](prompt-antigravity-d-laboratorio-treinamento-2026-11-09.md). Uma conversa dedicada a produzir uma cena pequena em ambiente descartável, medir uma linha de base, corrigir falhas e transferir o método para uma tarefa nova. Cobertura por etapas de 3D, animação, som, vídeo, iluminação, mundo, NPCs e lore.
- [E — Maestria e mentores](prompt-antigravity-e-maestria-mentores-2026-11-09.md). Primeiro piloto candidato: instrutor da Academia e Shunpo, já escolhido para detalhamento em M08a 9.32. Definir contexto, treino, compra única em SP e maestria por prática posterior. A descoberta e o protótipo descartável podem avançar enquanto B fecha a prova de persistência. Preço final, migração e ativação produtiva ficam sujeitos ao gate P0.

Para a lore, o próximo recorte comum é encadear campanha e ensino sem fundi-los. Rukia orienta a atuação no Mundo Humano. O instrutor contextualiza um fundamento e oferece uma atividade curta. A técnica adquirida precisa produzir uma situação útil no mundo. Isso cria uma unidade jogável para validar diálogo, prática, recompensa e persistência antes de expandir o catálogo ou a campanha.
