# Bleach Mod — contexto para o Claude Code

Mod de Bleach para Minecraft **1.20.1 Forge 47.4.10**, Java 17 (o container da nuvem tem JDK 21). `mod_id` `bleachmod`, GPL-3.0.
Bibliotecas: GeckoLib, Better Combat, playerAnimator, Cloth Config. Projeto em equipe: preserve o trabalho dos outros.
Converse e documente em **PT-BR**. Código e comentários de código em inglês, como já está.

## Mapa do código (`src/main/java/com/bleachmod`)
- `common/data`: capability do jogador. `PlayerData` (NBT `schemaVersion` 16), `CharacterData` (formas, técnicas, compras por Zanpakutō), `SkillsData`, `ResourcesData` (SP = `trainingPoints`).
- `common/ProgressionService`: compras (atributos, Shunpo, Shikai/Bankai por Zanpakutō, técnica por slot) e ofertas da ficha.
- `common/progression/PriceTable`: preços em `<save>/bleachmod/progression/prices.json`.
- `common/technique`: `TechniqueDefinitions` (kits por identidade/forma/slot), `TechniqueProgression` (disponível × usável), serviços por Zanpakutō.
- `common/evolution`: formas (`FormRegistry`, `TransformationsHelper`).
- `common/quest`: catálogo `src/main/resources/data/bleachmod/quests/story_catalog.json`, copiado para `<save>/bleachmod/quests` por `StoryQuestDefaults`. Prêmios em `rewards/`.
- `common/RegistryReload`: carrega formas, missões e preços; o cliente recebe por `SyncQuestRegistryS2C`.
- `client/gui` (telas; layouts JSON em `assets/bleachmod/gui_layouts`), `client/hud`, `client/input/ModKeybinds`.
- `gametest/`: GameTests (`@GameTestHolder("bleachmod")`, template `"empty"`). Lang: `assets/bleachmod/lang/pt_br.json` e `en_us.json`.

## Comandos
- Compilar: `./gradlew compileJava --console=plain 2>&1 | grep -E 'error:|BUILD'`
- GameTests (≈2 min): `./gradlew runGameTestServer --console=plain > <scratchpad>/gt.log 2>&1; grep -E 'error:|required tests|failed!' <scratchpad>/gt.log`
  Resultado bom: `All N required tests passed`. Leia só essas linhas, nunca o log inteiro.
- O mundo de teste fica em `run-gametest/` (ignorado pelo git). Se um teste de catálogo falhar por cópia velha, apague `run-gametest/base/world/bleachmod`.
- Comandos no jogo: `/bleachreload quests` (recarrega formas, missões e preços), `/bleachdev ...` (ferramentas de dev).

- **Sessão no Mac** (decisão do usuário, 30/12/2026): leia primeiro `Docs/planejamento/passagem-mac-2026-12-30.md`. Scripts que servem no Mac e na nuvem em `tools/sessao` (`preparar-mac.sh`, `medir.sh`, `gradle.sh`, `gravar.sh`, `folha.sh`, e o gerador de rascunhos no Blender). Rascunho e gravação ficam em `~/bleach-rascunho`, nunca no repositório. Os mundos do usuário estão em `run/`: não apague.

## Ferramentas de economia de tokens (instaladas pelo script de preparação do ambiente)
- **CodeGraph** (mapa do código, só `src/`; o `codegraph.json` e o índice `.codegraph/` ficam fora do git): prefira as consultas estreitas.
  - `codegraph callers <símbolo>`, `codegraph node <Classe.metodo>` e `codegraph impact <símbolo>` devolvem 2–5 KB e separam métodos de mesmo nome.
  - `codegraph explore <pergunta>` devolve ~18 KB: mande para um arquivo e leia só o trecho útil.
  - Depois de editar código, rode `codegraph sync .` antes de consultar de novo.
- **RTK**: um hook global reescreve comandos como `git` e `cat` para saídas compactas. É automático. `rtk gain` mostra a economia. Para ver a saída sem filtro, use `rtk bypass <comando>`.
- Se alguma das duas não existir na sessão, siga sem ela. Não instale fora do script de preparação.

## Regras do projeto
- Nunca remova acesso de saves antigos: mudança de save ganha migração leniente e GameTest.
- Prêmio de missão de capacidade só **disponibiliza**; quem compra é o jogador com SP (decisões D3, D5, R-1).
- Todo GameTest existente tem de continuar passando; nunca desative nem afrouxe teste.
- **Visual ou mecânica nova: criar, comparar, programar** (decisão do usuário, 01/01/2027; como fazer em `Docs/planejamento/como-trabalhamos.md`, seção 1). Quem cria é o agente `bleach-designer`.
  1. **Criar** a partir do objetivo e das cenas da obra, **vistas de verdade**: três direções bem diferentes, no visual e no jeito de jogar. Pode propor mudar qualquer regra, dizendo qual e por quê. Sem régua, outros mods, salvos ou ficha antiga como molde.
  2. **Comparar** com eles só depois, para melhorar as três; renderizar, criticar e refazer. O usuário escolhe.
  3. **Programar** com ficha detalhada. Mudança de regra só entra no jogo com o OK dele. Nada é chamado de fiel sem a comparação lado a lado com a obra.
- **Higiene adiada:** não reorganize o repositório, não mova evidências e não mexa em `GEMINI.md` nem em `.agents/` sem o usuário falar com a equipe.
- Commit e push só na branch de trabalho da sessão. PR só se o usuário pedir.

## Onde estão as decisões
- **O que falta e em que ordem: `Docs/planejamento/plano-geral-2026-12-23.md`.** Leia antes de escolher o próximo bloco e atualize ao começar e ao terminar um. O plano detalhado de cada bloco só é feito na hora de executá-lo.
- O que já foi feito: `Docs/planejamento/revisao-consolidada-2026-12-18.md` (seção 5 = andamento, bloco a bloco).
- Economia de SP e preços: `Docs/planejamento/orcamento-sp-2026-12-18.md`. Zanpakutōs por era: `Docs/planejamento/mapa-zanpakutos-por-era-2026-12-18.md`.
- Módulos de game design: `Docs/game-design/00-mapa-modular.md` (M12 missões, M14 interface, M06 combate).
- Para trabalho de game design, use a skill `bleach-game-design`.

## Modelo de trabalho (economia de tokens)
- A sessão principal **planeja, orquestra e confere**. Para programar e buscar, o trabalho volumoso vai para subagente com instrução fechada (para criar, o pedido é aberto: diz o resultado, não o passo a passo): arquivos, critérios de aceite, comando de teste e relatório de até ~250 palavras, sem diff nem log.
- Modelos: Sonnet implementa; Haiku busca e faz tarefa repetitiva; a sessão principal fica com desenho e revisão.
- **Codex é agente de desenvolvimento** junto dos subagentes (pedido do usuário, 25/12/2026): implementa, corrige, configura e cria ou roda testes, na assinatura do usuário. A sessão principal define o escopo, distribui e revisa, como com qualquer subagente. Prefira o Codex para trabalho volumoso de código; desenho e fidelidade à obra ficam com o Claude.
  - Confira com `codex login status`. Se o comando não existir, siga com os subagentes e avise o usuário. Sem login, peça ao usuário para entrar (`codex login --device-auth`); nunca peça senha, chave ou o `auth.json` no chat. O login vale só para o container atual.
  - Rode numa cópia de trabalho fora do repositório, no perfil restrito `mod`: `codex exec -C <cópia> -o <relatório>.md "<tarefa fechada>"`. Ele não faz commit nem push. Informe o esforço (`--effort medium`). O limite usado aparece em `rate_limits`, no último `.jsonl` de `~/.codex/sessions`; confira antes de mandar tarefa grande. Traga o diff, revise e rode os GameTests aqui.
- Sempre revise o diff e rode os GameTests antes do commit. Tarefa pequena (uma linha, um JSON) faça direto.
- Trabalho demorado que dá para dividir vai para vários subagentes **em paralelo**: primeiro a base comum (registros, lang, helpers) por um só, depois uma fatia por subagente, cada um só nos seus arquivos; no fim, uma rodada de GameTests.
- Uma sessão por bloco de trabalho. Ao trocar, gere um resumo de passagem (skill `compactar`) e atualize a seção de andamento da revisão consolidada.
