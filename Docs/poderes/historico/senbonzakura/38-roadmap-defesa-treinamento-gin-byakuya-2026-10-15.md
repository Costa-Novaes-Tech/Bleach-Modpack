# Ciclo 38 — Ordem escolhida: defesa, treinamento e novos kits

> **Ciclo 63 — 19/10:** [integração da main e engenharia reversa Zaraki](../combate/63-integracao-main-zaraki-aparencia-historia-2026-10-19.md). Código Zaraki, História e aparência já estão na main `611f8a6`; a feature incorpora esse estado e concilia conflitos com os kits/animações atuais. Próximos passos: validar o conjunto em cliente e iterar a apresentação Higashi/Photon. Ishida continua próximo kit, Mentor/Proficiências aguardam equipe.

> **Atualização ciclo 62:** [câmera Higashi e piloto Photon/LDLib](../ryujin/62-higashi-camera-dirigida-piloto-photon-2026-10-18.md). Bancada antecipada por pedido explícito enquanto se analisa o vídeo do ciclo 60; sete JARs apenas no pacote experimental, base com cinco. A biblioteca já foi compilada/carregada no perfil de teste; cliente/editor e erros recuperados de dist no dedicado permanecem por validar. Integração Zaraki ainda não realizada, demais prioridades preservadas.

## Roadmap vigente — 18/10/2026, ciclo 61

[Revisão consolidada, pendências e integração Zaraki](../combate/61-revisao-roadmap-pendencias-integracao-zaraki-2026-10-18.md). Ciclos 52–60 já implementaram Better Combat/PlayerAnimator/GeckoLib, revisão Ryūjin/Hyōrinmaru, liberações/gestos e os ajustes Higashi/Jardim agora em playtest. Não reiniciar essas entregas com base na fila histórica abaixo.

A referência local `origin/bankai-zaraki` já contém Nozarashi/Berserk e cinemática (`c17d274`); a pendência passa a ser compatibilizar e integrar, sem merge automático. Ordem técnica recomendada: retorno do playtest 60 → compatibilização Zaraki e validação conjunta → fluxo de assets/câmeras/áudio e medição → piloto Photon/LDLib. **Ishida permanece próximo kit de personagem; Mentor/Proficiências aguardam equipe; Aizen adiado; Gin removido.** Senbon/Benihime ainda não usam as hitboxes Better Combat; preservar alcance passivo ao avaliar essa migração.

As listas abaixo são histórico: a revisão de Hyōrinmaru deixou de ser uma tarefa futura ao final da fila, e Byakuya/Urahara já foram implementados e homologados em suas versões anteriores. A nova revisão visual mantém seu próprio playtest.

## Registro da atualização de 16/10/2026 — ciclo 51

Defesa/esquiva, Byakuya e Urahara estão homologados. Usuário autorizou **Better Combat**, inclusão das ferramentas/bibliotecas pesquisadas e revisão tanto de **Hyōrinmaru quanto de Ryūjin Jakka**. [Análise do vídeo/skill, arquitetura e critérios](../combate/51-roadmap-better-combat-ferramentas-refatoracao-2026-10-16.md). As decisões históricas abaixo não proíbem essa nova frente.

Ordem técnica **proposta para discussão**:

| Etapa | Frente |
|---|---|
| 0 | Localizar/reaproveitar a integração e os assets Nozarashi do colega, fixar versões e baseline. |
| 1 | Better Combat + PlayerAnimator/Cloth Config e dependências efetivas, com adaptação às regras Bleach. |
| 2 | Blockbench + GeckoLib 4; fluxo de texturas Aseprite/LibreSprite, animação e áudio Audacity; Blender complementar. |
| 3 | Photon 1.x/LDLib em bancada, diagnóstico spark e liberação/trilha piloto. |
| 4 | Revisar e refatorar Hyōrinmaru por forma/slot, conforme documentos da equipe. |
| 5 | Revisar e refatorar Ryūjin Jakka por forma/slot, conforme documentos da equipe. |
| 6 | Uryū Ishida, com Curios conforme contrato de acessórios. |
| 7 | Mentor e Proficiências, ainda dependentes da confirmação da equipe. |
| Coordenada com equipe | SmartBrainLib/IA e TerraBlender/worldgen nas etapas dos módulos existentes. |

Better Combat entrou no escopo autorizado; versões e contratos de novos movesets ainda serão fechados na integração. A revisão de Hyōrinmaru deixa de ser a única revisão de kit prevista, e a antiga posição ao final da fila fica sucedida por esta proposta de organização. Não instalar todas as bibliotecas num único passo nem tratar aprovação de ferramentas como aprovação de poderes novos sem tabela. Gin continua removido; Aizen adiado.

---

## Registro histórico do ciclo 38

Data: 15/10/2026. Branch: `Feature-Poderes-bankais`. Entrega de planejamento, sem alterações de código.

## Decisão do usuário

Sequência vigente, revisada pelo usuário após a entrega do ciclo 39:

1. Bloqueio/Postura e Guard Break juntos, com escudo visível que perde integridade e quebra.
2. Byakuya Kuchiki — próximo kit; usuário pesquisará os poderes antes de fechar o contrato.
3. Kisuke Urahara — substitui Gin no planejamento; kit/Bankai ambicioso, exigindo contrato próprio antes do código.
4. Uryū Ishida — adicionado ao planejamento de poderes a pedido do usuário; posição após Urahara adotada para preservar Byakuya como próximo kit.
5. Mentor — etapa adiada, aguardando confirmação da equipe.
6. Proficiências — etapa adiada, aguardando confirmação da equipe.
7. Correção e atualização dos poderes de Hyōrinmaru/Tōshirō — revisão final da fila, após as implementações acima, orientada pela pesquisa do usuário.

**Gin foi retirado do planejamento**, não apenas adiado. A referência do usuário a "hyori" é tratada neste contexto como o kit já existente de Hyōrinmaru/Tōshirō; não é uma encomenda de outro personagem. Não iniciar alterações nesse kit enquanto a pesquisa/contrato da revisão não estiverem definidos.

Bloqueio/Postura e Guard Break foram implementados juntos no [ciclo 39](../combate/39-bloqueio-postura-guard-break-2026-10-15.md). O usuário realizou playtest e pediu ajustes de visual, uso no criativo e alcance da esquiva; alterações entregues para nova conferência no [ciclo 40](../quincy/40-refinamento-escudo-criativo-esquiva-ishida-2026-10-15.md). Isso não homologa automaticamente multiplayer/latência. Aizen permanece reservado e adiado, inclusive qualquer Bankai original. Os demais personagens pesquisados não entraram na fila escolhida. Mentor e Proficiências não devem começar enquanto a confirmação da equipe estiver pendente.

## Entregas e critérios

| Ordem | Entrega proposta | Critério para encerrar a etapa |
| --- | --- | --- |
| 1 | Bloqueio frontal universal, Postura, escudo visível e quebra funcional. | Playtest recebido; refinamento visual, suporte ao criativo e esquiva ampliada no ciclo 40 aguardam nova conferência. |
| 2 | Byakuya: Senbonzakura e Senbonzakura Kageyoshi. | Contrato por forma/slot após pesquisa do usuário; orçamento visual controlado e sem entidade para cada pétala. |
| 3 | Kisuke Urahara: poderes e Bankai. | Contrato próprio após pesquisa, com escopo e interações definidos antes do código; vínculo/maestria próprios e contrajogo legível. |
| 4 | Poderes de Uryū Ishida. | Pesquisa e contrato de aquisição/recursos/execução antes do código; não presumir que o contrato de quatro slots de zanpakutō resolva todo o kit. |
| 5 | Mentor com cadeia curta de treino. | Confirmação da equipe antes de implementar; objetivos persistidos e recompensa sem duplicação. |
| 6 | Proficiências de Zanjutsu/Hakuda/Hohō/Kidō. | Confirmação da equipe antes de implementar; anti-farm e migração sem apagar saves. |
| 7 | Revisar, corrigir e atualizar Hyōrinmaru/Tōshirō. | Comparar o kit atual com as referências pesquisadas, aprovar diferenças por forma/técnica e preservar progresso e visuais não envolvidos na revisão. |

Cada etapa terá contrato específico, check/build, testes pertinentes e playtest. A ordem foi escolhida; números, teclas, recompensas e tabelas de habilidades abaixo ainda são propostas de escopo, não decisões já homologadas.

## Frente imediata — Bloqueio/Postura e Guard Break

Base: [M06-06A/B/C e subdivisões](../../../game-design/06-habilidades-e-combate.md), especialmente seções 48–55.

- Ação de segurar um controle remapeável para manter guarda frontal. Controle efetivo do ciclo 39: **X**; F foi descartado porque já troca itens entre mãos no vanilla. Não substituir o uso vanilla de itens/escudos.
- Escudo acima do personagem durante a guarda, com preenchimento/rachaduras conforme Postura diminui. Ao zerar, escudo vermelho partido, som e partículas de quebra; indicador em primeira pessoa. Visual ainda precisa de homologação em jogo.
- Guarda universal, sem depender de qual zanpakutō foi vinculada. Mão vazia e arma podem ter eficiências distintas, sem transformar um novo kit em requisito para defesa básica.
- Servidor decide se a direção e a natureza do ataque permitem bloqueio. Definir tratamento de projéteis, explosões, fontes sem posição e ataques marcados como não bloqueáveis. Não aplicar uma redução genérica a todo dano recebido.
- Postura representa capacidade restante da guarda. Ataques bloqueados a reduzem; ausência de pressão permite recuperação. Não é atributo, XP, moeda, recurso de esquiva ou custo de técnicas.
- Não debitar stamina automaticamente a cada golpe bloqueado. Stamina segue corrida/esquiva/ataques físicos conforme seus contratos.
- Ao chegar a zero: interromper guarda, sinalizar a quebra e impedir nova guarda por uma abertura curta. Definir separadamente quais ações ficam disponíveis nessa janela; evitar stun total como efeito implícito.
- A integração deve decidir concorrência com esquiva, sprint, ataques, uso de itens, carga de transformação e técnicas ativas. Guard Break precisa ser considerado pela esquiva; não permitir que uma nova ação ignore uma restrição de controle sem decisão explícita.
- Parry não integra gratuitamente esta V1. Pode ser uma recompensa futura de treinamento, com contrato próprio.
- Valores implementados como protótipo estão no relatório 39, sem tratá-los como balanceamento homologado.

## Mentor antes de Proficiências

**Adiado para depois dos novos kits; depende de confirmação do usuário com a equipe.** As ideias abaixo são propostas preservadas, não instrução para implementar agora.

A ordem é viável se o primeiro mentor ensinar fundamentos já existentes. Proposta: uma sequência curta de combate com espada, bloqueio e esquiva, usando objetivos que comprovem ações válidas, sem exigir número de proficiência ainda inexistente.

Reaproveitar NPCs/quests/recompensas existentes após inspecionar integrações da equipe; não criar NPC ou história duplicada. Nome do mentor, local, narrativa e recompensa precisam de definição própria. Não inventar aquisição narrativa das Bankais nesta etapa.

Na etapa seguinte, conectar o mentor às Proficiências: desafios e técnicas aprendidas podem exigir marcos apropriados. Não guardar créditos ocultos para conceder retroativamente XP sem contrato explícito.

## Proficiências sem reiniciar o personagem

**Adiado para depois dos novos kits; depende de confirmação do usuário com a equipe.**

Base: M06-07B/B.1/G/H/N/O/P e demais regras de disciplina no [M06](../../../game-design/06-habilidades-e-combate.md).

- Atributos indicam capacidade fundamental; proficiência indica experiência em uma disciplina; maestria indica domínio da técnica/forma. Não fundir as três progressões.
- Começar com infraestrutura das quatro disciplinas e fontes reais disponíveis. Zanjutsu/Hakuda podem usar combate válido; Hohō e Kidō dependem de práticas e conteúdo apropriados.
- Não conceder Hohō por segurar caminhada, nem Kidō por lançar poder elemental de zanpakutō. Esquiva universal não equivale automaticamente a Shunpo aprendido.
- Prática com técnica específica de uma zanpakutō não vira técnica geral de Zanjutsu só por utilizar espada. Categorizar créditos com critério explícito.
- Sem nível global, moeda de compra ou skill tree obrigatória. Sem XP ocioso, por apertar tecla ou por atacar indefinidamente um alvo irrelevante.
- Preservar atributos, vínculos, formas descobertas, maestria e quests existentes. Escala, fontes, limites, marcos e eventual migração de schema precisam de contrato e testes próprios.

## Byakuya e depois Urahara

Base operacional: [contrato de novos poderes](../orquestracao/contrato-criacao-novos-poderes.md). A escolha da fila não aprova antecipadamente toda técnica nem libera criação de Bankai original.

**Urahara — escopo a definir:** o usuário o considera o kit/Bankai mais ambicioso desta etapa. Sua inclusão escolhe o personagem; não fecha automaticamente habilidades, quatro slots, efeitos, custos ou adaptações da Bankai. Preparar pesquisa e contrato dedicado antes da implementação, com limites claros de alvos, duração, reversão e interação multiplayer conforme os efeitos escolhidos.

**Byakuya — proposta de adaptação:** ondas de pequenas lâminas, cerco e padrões de defesa/ataque. Representar o conjunto por volumes de efeito e visuais com orçamento; não simular cada lâmina individualmente. Definir limites de alvos, frequência de dano e sobreposição. A defesa específica da Senbonzakura terá contrato próprio e não substituirá implicitamente o bloqueio universal.

Referência de Byakuya consultada na pesquisa precedente: [Byakuya](https://bleach.fandom.com/wiki/Byakuya_Kuchiki). As escolhas de adaptação e arquitetura acima são propostas para o projeto. Urahara ainda precisa de pesquisa específica; a pesquisa anterior de Gin não constitui tarefa ativa.

## Revisão final de Hyōrinmaru/Tōshirō

Após os novos kits e as etapas de Mentor/Proficiências, comparar os poderes implementados com as habilidades originais pesquisadas pelo usuário. Registrar o que será corrigido, ampliado ou substituído e fechar uma tabela por forma/slot antes do código. A avaliação de que o original tem habilidades melhores motiva essa futura revisão; não comprova defeito técnico específico no kit atual.

O aceite histórico do kit atual permanece registrado. A revisão futura foi solicitada, mas ainda não altera comportamento, maestria, desbloqueios, modelos ou texturas. Proteger os saves e repetir testes pertinentes quando mudanças concretas forem implementadas.

## Validação desta entrega

A entrega inicial do ciclo 38 foi somente documental. Defesa-base no [relatório 39](../combate/39-bloqueio-postura-guard-break-2026-10-15.md); playtest recebido e ajustes atuais no [relatório 40](../quincy/40-refinamento-escudo-criativo-esquiva-ishida-2026-10-15.md). A versão refinada aguarda nova conferência do usuário.
