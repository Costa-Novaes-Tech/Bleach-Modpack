# Dossiê de memória — orquestração do Bleach-Modpack

**Último ponto de controle: 09/11/2026.** Abra a próxima conversa no projeto Bleach-Modpack e cole o prompt no fim deste arquivo. O dossiê registra o ponto de partida. O Git, os arquivos de trabalho e os retornos mais recentes determinam o estado atual.

## Divisão entre conversas

- **Nova conversa, orquestração.** Mapear branches e responsáveis, auditar retornos de A–E, redigir prompts para o usuário encaminhar, manter o roadmap, preparar revisões de integração e organizar a limpeza dos worktrees.
- **Conversa de origem, poderes.** Treinar e aprimorar a autoria do Codex com os modelos novos, modelagem e rig em Blockbench/GeckoLib, animação, VFX e QA em Forge. O próximo foco da Ryūjin é isolar o fogo que esconde a lâmina, tratar partículas pretas e medir o perfil integrado. Depois vêm sombra e brilho em ensaios separados e a continuidade do gume no Higashi. O orquestrador consome os resultados e registra dependências. [Guia técnico de modelagem, animação e QA](guia-transformacoes-modelagem-vfx-qa-2026-11-06.md) · [Ordem da Ryūjin](mapa-branches-antigravity-e-limpeza-worktrees-2026-11-09.md#nossa-feature)

## Modelo para a nova conversa

**GPT-6 Luna, esforço baixo, velocidade Standard.** É minha recomendação para conferências de Git, triagem de anexos, extração de evidências, redação de prompts e atualização incremental do roadmap. O catálogo local consultado em 09/11 lista Luna com esforço baixo. Confirme a opção no seletor da nova conversa. A documentação oficial indica Luna para tarefas focadas e repetíveis e mostra uma faixa de uso incluído mais favorável que a de Sol nos planos comparados. A cota efetiva depende da conta e da tarefa. [OpenAI Docs — modelos](https://learn.chatgpt.com/docs/models?surface=web) · [OpenAI Docs — uso e limites](https://learn.chatgpt.com/docs/pricing)

Suba **Luna para esforço médio** se a decisão depender de reconciliar várias fontes ou um diff ambíguo. Use **GPT-6.1 Sol, esforço médio, Standard** para uma auditoria pontual com conflito entre branches ou possível perda de saves, conteúdo ou evidências. Volte ao Luna no acompanhamento seguinte. Essa é uma política de uso para a conversa de orquestração. [OpenAI Docs — seleção de modelo](https://learn.chatgpt.com/docs/models?surface=web#recommended-models)

## Ponto de retomada

1. Leia as instruções `AGENTS.md` aplicáveis e a [continuidade](00-CONTINUIDADE-CODEX.md). Confira `git status --short --branch`, `git worktree list`, os SHAs das frentes e, quando a entrega exigir publicação ou integração, a ref do remoto. O último HEAD confirmado localmente e no GitHub para `Feature-Poderes-bankais` foi `662239f1`. A ref `Feature-Bankais-Poderes` é outra branch. Preserve alterações de outras conversas e mantenha a documentação desta frente em `Docs/poderes`.
2. Use o [mapa de branches e worktrees](mapa-branches-antigravity-e-limpeza-worktrees-2026-11-09.md) e o [roadmap](roadmap-revisao-progressao-lore-2026-11-05.md) como entrada. Abra só a linha da frente envolvida, o prompt vigente e os artefatos que podem mudar a conclusão. A [auditoria de referência](revisao-ryujin-antigravity-lore-2026-11-09.md) guarda os detalhes das provas anteriores.
3. Trate anexos e relatos de agentes como material de auditoria. Confira o Git e a evidência bruta. Separe observado, relatado, pendente e aceite humano. Um JAR existente não prova que veio do diff apresentado. Um teste aprovado prova o que suas asserções medem.

| Frente | Branch no último inventário | Próxima prova ou decisão |
| --- | --- | --- |
| A · Quincy | `codex/quincy-vollstandig-refino-v11` · `9eb6a057` | Trabalho local com renderer, rig e testes. JAR anterior, manifestos e 298 GameTests conferidos. A prova decisiva é uma tomada contínua e próxima do arco para a flecha em voo, correlacionada à telemetria de cada tiro. GIFs amostrados servem para poses. [Plano A](prompt-antigravity-a-quincy-plano-fases-2026-11-09.md) |
| B · Rukia/P0 | `codex/senbon-hakuteiken-blockbench` · `25a40371` | 306 GameTests anteriores conferidos. O reinício relatado usou Python/JSON, e o ensaio Forge local mais novo usa GameTest/FakePlayer. Ainda é preciso provar reconexão do mesmo cliente ao mesmo save em duas instâncias Forge e recuperação jogável pela bancada. A reposição antes de Ōetsu segue aberta. [Plano B](prompt-antigravity-b-rukia-plano-fases-2026-11-09.md) |
| C · Documentação | `feature/homologacao-loop-principal` · `bf500607` | A branch inclui quatro commits de P0 de B. O inventário inicial tinha 36 ausências frente à feature. O diff local já retira caminhos originais apesar do relatório de simulação. Preparar índice e guias em um pacote só documental. Revisar separadamente os movimentos, destinos e conteúdo antes de autorizar a migração. [Plano C](prompt-antigravity-c-documentacao-plano-fases-2026-11-09.md) |
| D · Laboratório | `antigravity_lab_qa_modpack` · `662239f1` | Diário, modelos, áudio e saídas locais. Cobrar linha de base, falha observada, correção e transferência para outro exercício. Distinguir preview de editor, render de laboratório e cliente Forge. Preservar fontes e amostras verificáveis. [Prompt D](prompt-antigravity-d-laboratorio-treinamento-2026-11-09.md) |
| E · Maestria e mentores | `antigravity_maestria_mentor_shunpo` · `662239f1` | O diff experimental já toca progressão, status e rede. O GDD orienta o piloto de Shunpo com instrutor da Academia. SP compra a skill uma vez, prática válida desenvolve Mastery. O piloto pode avançar isolado. Promoção depende de P0, migração, compra segura e persistência. [Prompt E](prompt-antigravity-e-maestria-mentores-2026-11-09.md) |

## Rotina de uma rodada

1. Identifique frente, fase, SHA ou diff local e o que mudou desde o último retorno. Reuse as provas anteriores que ainda se aplicam. Confira os dados brutos somente para a alegação decisiva e para os riscos afetados.
2. Registre **passou**, **falhou** ou **pendente**, com fonte e limite. Para o próximo prompt, peça tarefa, teste específico, regressões afetadas, artefato esperado e critério de passagem. A frente segue para a fase seguinte quando o critério passar e volta à correção se falhar. Use o [contrato de entrega](skills/bleach-antigravity-entrega/SKILL.md) para desempatar o nível de prova.
3. Atualize uma linha no roadmap ou no mapa quando houver mudança durável. Preserve SHA, decisão e caminho da evidência. Responda ao usuário com o delta, a próxima ação e decisões que precisam dele. Evite duplicar arquivos de referência, despejar logs ou reler o histórico inteiro. Para resultados longos, filtre por fase, erro e resumo antes de abrir os trechos necessários.

## Integração, disco e limites

- **Integração.** A e B entregam candidatos separados. C traz apenas documentação revisada. D guarda prática e fontes na sua própria frente. E depende da prova P0 para promoção. Prepare diff e evidência para revisão. Merge, publicação e remoções precisam de autorização específica. A branch `main` fica fora do fluxo de integração deste trabalho.
- **Limpeza.** A referência de 09/11 é nove checkouts e cerca de 52,5 GiB lógicos. O alvo maior para triagem é o QA ignorado no principal, cerca de 12,9 GiB. Os worktrees antigos de áudio e rig Quincy são os primeiros candidatos à retirada depois de confirmar propriedade, preservar fontes, saves, perfis, diffs e evidências e verificar a recuperação. Frentes em execução mantêm seus ambientes. Um checkout pode servir a várias branches em sequência, enquanto trabalho simultâneo precisa de ambientes independentes. [Plano de limpeza](mapa-branches-antigravity-e-limpeza-worktrees-2026-11-09.md#espaço-e-ordem-de-limpeza)
- **Ivan/XERJ.** Preferência por GPL-3.0, escopo e atribuição por esclarecer, autorização MIT ausente e envio sem confirmação. Qualquer mensagem externa depende de instrução do usuário. [Registro do contato](continuidade-quincy-senbon-xerj-2026-10-31.md)

## Prompt para colar na nova conversa

> Retome a orquestração do Bleach-Modpack. Leia `Docs/poderes/dossie-memoria-orquestracao-antigravity-2026-11-09.md` e siga os links da frente em questão. Sua função é mapear A–E, auditar retornos, preparar prompts para eu encaminhar e manter o roadmap. Confira Git e worktrees antes de assumir o estado. Comece com um resumo curto das cinco frentes e do próximo ponto de decisão. Nas próximas rodadas, informe só o que mudou, a prova, o limite e a próxima ação. Use o menor contexto que preserve as evidências. A conversa original mantém a autoria e o treinamento de modelos, animações e poderes. Prepare as integrações e limpezas para revisão e aguarde autorização para executá-las.
