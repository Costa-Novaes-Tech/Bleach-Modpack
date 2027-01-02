---
name: bleach-game-design
description: "Continuar, especificar e revisar o game design do Bleach Mod para Minecraft Java/Forge, respeitando os módulos e decisões do repositório. Use em documentação de raças, combate, progressão, transformações, mundos, quests e campanhas deste projeto; a execução e o QA do mod têm fluxo próprio."
---

# Bleach Game Design (ponte para o Claude Code)

A skill de verdade é mantida pela equipe em `.agents/skills/bleach-game-design/`, compartilhada com outros agentes. Esta pasta só a expõe ao Claude Code, sem duplicar o conteúdo.

1. Leia `.agents/skills/bleach-game-design/SKILL.md` e siga o fluxo dela, com duas trocas do usuário (01/01/2027):
   - **Leia só a parte do assunto.** Ela manda ler inteiros o handoff, o mapa, a base de conhecimento e o bloco trabalhado; alguns passam de 300 KB. Ache o módulo na tabela do mapa (`Docs/game-design/00-mapa-modular.md`), procure o assunto com `grep -n` e leia essas seções e os contratos que elas citam. Procure também `REV-`, `REVISADO` e `SUPERADO` junto do assunto, para não usar regra antiga.
   - **Mecânica nova começa pela criação,** não pela especificação: `Docs/planejamento/como-trabalhamos.md`, seção 1. Os contratos dos módulos podem receber proposta de mudança, dizendo qual e por quê.
2. Os links dela são relativos à pasta dela. Por exemplo, `references/revisao-de-contratos.md` fica em `.agents/skills/bleach-game-design/references/`, e `../../../Docs/...` fica em `Docs/...` na raiz do repositório.
3. Decisões mais recentes que o handoff citado por ela estão em `Docs/planejamento/revisao-consolidada-2026-12-18.md`. Em conflito, vale a data mais nova.

Não edite os arquivos de `.agents/` sem o usuário pedir: eles são da equipe (higiene adiada).
