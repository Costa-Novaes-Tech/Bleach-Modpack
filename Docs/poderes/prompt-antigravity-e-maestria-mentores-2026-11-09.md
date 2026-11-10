# Antigravity E — aquisição, maestria e primeiro mentor

Abra uma conversa própria no projeto Antigravity do Bleach-Modpack. Título sugerido: **E — Maestria e mentores**. Confira Git e use ambiente exclusivo baseado em `Feature-Poderes-bankais`. Seu primeiro objetivo é devolver uma fatia implementável, com uma proposta de piloto e lacunas verificadas. Preserve A (Quincy), B (P0/Rukia), C (acervo), D (laboratório) e Ryūjin. Registre a entrega em `Docs/poderes`.

## Fontes e reconciliação obrigatórias

Comece pelo [roadmap P0–P4](historico/orquestracao/roadmap-revisao-progressao-lore-2026-11-05.md), pela [auditoria P0](historico/persistencia/p0-auditoria-dados-saves-2026-11-05.md), pelo [handoff](../game-design/00-handoff-atual.md) e pelo [mapa do GDD](../game-design/00-mapa-modular.md). Leia os recortes oficiais abaixo antes de propor comportamento.

| Fonte | Decisão que ela governa |
| --- | --- |
| [M02 — Progressão](../game-design/02-trilhas-de-progressao.md) | Formação, trilhas e fundamentos |
| [M05 — Atributos e recursos](../game-design/05-atributos-e-recursos.md), REV-SP-02/11.2 | Requisitos liberam a oferta, SP compra skills/formas, uso segue os custos próprios e Mastery cresce pela prática |
| [M06 — Habilidades](../game-design/06-habilidades-e-combate.md) e [M07 — Domínio](../game-design/07-transformacoes-e-dominio.md) | Proficiência da disciplina, repertório, Mastery individual e domínio de forma |
| [M08 — Mentores](../game-design/08-npcs-mentores-e-faccoes.md), [M08a — Catálogo](../game-design/08a-catalogo-funcional-de-npcs-e-faccoes.md) 9.31–9.37 e [M08b — Lacunas](../game-design/08b-revisao-do-catalogo-2026-10-22.md) | Quem ensina, contexto/era, acesso e papel dos NPCs. O catálogo já seleciona Shunpo para detalhar o primeiro ensino Shinigami |
| [M11 — Itens](../game-design/11-itens-e-economia.md) e [M13 — Campanhas](../game-design/13-campanhas-e-sidequests.md) | Fronteira entre campanha de Rukia, formação e obtenção de instrumentos. A receita de Asauchi existe no runtime, enquanto M11-06A aponta para reposição por Ōetsu após a formação |

Compare GDD e runtime, citando arquivo e seção ou classe e método. Rastreie `MasteryPracticeService`, `MasteryGameTests`, `PlayerData`, capacidades, persistência/clone, prática de Hohō e qualquer caminho existente de aquisição, SP e interação com NPC. Separe aprovado, implementado, divergente e proposta. A presença de um NPC ou painel não comprova a operação de ensino. Explique como os ranks legados, recompensas que creditam Mastery e migração se relacionam ao piloto. Deixe os conflitos abertos com suas fontes.

## Fatia P1/P2

Comece com o instrutor da Academia e a ficha candidata de Shunpo, com justificativa ancorada no catálogo. Se o contrato de Shunpo ainda depender de uma condição ausente, proponha a menor alternativa já coberta pelo GDD. Especifique um contexto, um requisito verificável, uma atividade de treino curta, uma compra explícita e feedback de prática válida posterior. O exercício orienta e comprova requisitos. A compra valida fonte, proximidade quando aplicável, estado e saldo no servidor; débito e desbloqueio são uma operação indivisível e repetição não cobra de novo. O mentor explica o que falta e oferece continuidade se a fonte mudar conforme a ficha. Identifique quando a campanha da Rukia pode encaminhar o jogador, sem duplicar MAIN-SUB-01 nem alterar sua recompensa.

Entregue o fluxo de diálogo, a ficha de dados, a origem de cada regra, a fronteira com P0, as decisões humanas ainda necessárias e uma matriz de aceite. Inclua dois jogadores, SP insuficiente, tentativa duplicada, requisição fora de contexto, prática inválida, relog, morte e save legado. Prove se o sistema existente já cobre cada caso ou marque a prova que falta. A primeira rodada admite protótipo descartável com valores declarados de fixture e testes isolados. Promoção produtiva, preço final, migração, política das recompensas de Mastery e alteração de fluxo da Rukia seguem o gate P0 e decisões do projeto. Retorne um plano implementável e seu menor recorte testável.
