# Referências externas, lições e direção — 18/12/2026

Registro da conversa de retomada do projeto. Junta a experiência do usuário com outros mods de anime, a pesquisa feita nas páginas públicas desses projetos e as ideias que saíram daí. **Não altera nenhuma decisão `DECIDIDO` do GDD.** O que está aprovado vem marcado; o resto é proposta para discussão.

## 1. O que foi aprovado nesta conversa

Quatro frentes, aprovadas pelo usuário em 18/12/2026 para entrar no planejamento:

| # | Ideia | Inspiração | Âncora no GDD |
|---|---|---|---|
| A1 | **Ordens pelo Denreishinki**: patrulhas e ocorrências curtas entre as missões da campanha | Quadro de missões (Block Clover) | PRG-04 (pontos de quests e mobs próprios). Reabre sidequests, que estavam adiadas. |
| A2 | **Tela de caminho/evolução** com requisitos visíveis e botão "acompanhar" no HUD | Menu de evolução (Tensura) | PRG-06 (contexto libera, pontos compram, Mastery desenvolve); fatia P1 do roadmap de 05/11 |
| A3 | **Isca de Hollow** para atrair Hollows fortes e Menos | Invocação de boss por núcleo carregado (Tensura) | MAIN-SUB-06A (`karakura_isca`); `HollowBossEntity` |
| A4 | **Técnicas reveladas por feitos** (Hakuda, Hohō, Kidō etc.), incluindo **técnicas-ápice** reveladas ao dominar um conjunto (ex.: Kidō sem encantamento, Shunkō) | Skills por ações repetidas e Sage (Tensura) | PRG-05/06; `MasteryPracticeService`. O feito só *disponibiliza*; SP continua comprando. Técnicas-ápice incluídas em 18/12/2026. |

Ainda falta para cada uma: ficha própria, valores e ordem de implementação.

## 2. Ideias novas em discussão (não aprovadas)

> **Atualização de 18/12/2026:** "segure para fazer" e o guia dentro do jogo foram decididos no [M14](../game-design/14-interface-e-feedback.md) (M14-02A e M14-01B). O texto abaixo fica como registro da ideia original.

- **Sistema genérico de "segure para fazer"** com animação: Konsō, Jinzen, forja/reposição com Ōetsu, Ginto/Seele Schneider, comida e **devoração Hollow** (pedido do usuário). Interrupção por dano dá risco à ação. Aproveitar as animações de comer/beber do humanoide v7.
- **Guia dentro do jogo**, para o jogador nunca precisar de wiki ou vídeo. Candidatos: a voz do espírito da Zanpakutō (Shinigami), o instinto ou a fome (Hollow), o Denreishinki como interface de informação, e análise do alvo pela percepção espiritual (M04a).
- **Ordem de prioridade proposta:** preencher o arco Substituto jogável antes de mais polimento visual.

## 3. Lições da experiência do usuário

### Block Clover (Beosti; 1.16.5)

| Aconteceu lá | Lição para o projeto |
|---|---|
| Raça e grimório sorteados, uma chance só, caiu numa combinação fraca | O RAC-02 já evita o sorteio. Critério novo: **nenhuma origem pode ser uma armadilha**; todas fortes e divertidas desde o início, cada uma ao seu modo. |
| Missões com recompensa irrisória; grind de bandido, javali e lobo até o nível 10 | **Guardrail do Denreishinki (A1):** a campanha nunca exige grind de ordens; situações variadas; recompensa acompanha o perigo e cai se a mesma ordem for repetida em sequência; nada de mob genérico como enchimento. |
| Abertura canônica forte (torre do grimório) e depois vazio | É o estado atual deste projeto: MAIN-SUB-01 polida e 25 missões sem encontro. Prioridade: preencher o arco. |
| Positivo: fabricação e cozinha interativas, "segure para fazer" com animação | Ver o sistema genérico de ação segurada (seção 2). |
| Positivo: combate com mod de combate; HUD de status, grimório e itens | Confirma o investimento em Better Combat e HUD. |

### Tensura: Reincarnated (1.19.2 Forge / 1.21.1 NeoForge e Fabric)

| Aconteceu lá | Lição para o projeto |
|---|---|
| Missões visíveis no livro, mas vagas sobre o que fazer | Todo objetivo diz claramente o quê, onde e como, com navegação. O Journal e a bússola de quests já seguem essa linha; manter como regra. |
| Evolução era só matar e subir EP, ~2 h de abate | Evolução por marcos com significado (missão, mentor, prova, prática). Vale também para a devoração Hollow: presa escolhida (M09-10A) e marcos, não uma contagem crua de abates. |
| Wiki ou vídeo necessários para tudo (fabricar, entender a raça, evoluir) | **Regra: o jogo se explica sozinho.** Ver o guia dentro do jogo (seção 2) e a tela de caminho (A2). |
| Positivo: Grande Sábio (assistente in-game) é revolucionário | Inspiração para o guia contextual, traduzido para Bleach. |
| Positivo: retrata bem a obra; habilidades com visual interessante | Fidelidade à obra continua como pilar. |
| Negativo: HUD fraca | HUD é diferencial que vale cuidar. |
| Jogadores escolheram raça aleatória "para ser justo" entre amigos | Balanceamento entre origens importa também no multiplayer cooperativo. |

### Relação de mecânicas: Tensura → Bleach

Mecânicas do Tensura (segundo as páginas e a wiki lidas) traduzidas para este projeto. "Situação" diz como cada uma se relaciona com o GDD; nada aqui está aprovado além de A2–A4 (com as técnicas-ápice dentro da A4).

**Encaixa bem**

| No Tensura | Versão Bleach | Situação no projeto |
|---|---|---|
| Menu de evolução com requisitos e "acompanhar" | Tela de caminho da Zanpakutō e das formas, com acompanhamento no HUD | **A2 aprovado** |
| Evoluções com requisitos variados (EP, item, contrato com espírito, encontro) | Shikai pelo nome (Jinzen/missão), Bankai por materialização e submissão do espírito (prova), Hollow por devoração, Quincy por Vollständig | Traduz o PRG-06; cada forma ganha ficha própria |
| Skill obtida por ação repetida (comer 100 carnes podres → Corrosão) | Técnicas reveladas por feitos | **A4 aprovado** |
| Sage liberado ao dominar 20 magias/battlewills | **Técnicas-ápice** reveladas ao dominar um conjunto, como Kidō sem encantamento após dominar vários Kidō, ou Shunkō após Hakuda + Hohō | **Incluído na A4** (18/12/2026) |
| Mastery da skill pelo uso | Mastery por prática válida | Já existe (`MasteryPracticeService`) |
| Battlewill (artes marciais sem magia) | Disciplinas Zanjutsu, Hakuda, Hohō, Kidō | Já previsto no M05/M06 |
| Invocar a Charybdis com núcleo carregado por abates | Isca de Hollow | **A3 aprovado** |
| Grande Sábio (assistente) | Voz do espírito da Zanpakutō, instinto Hollow, Denreishinki, análise pela percepção espiritual | Proposta (seção 2) |
| Civilização dos anões com reputação (comércio, duelos) | Distritos do Rukongai e Seireitei com reputação própria | PRG-08 já prevê registro distinto; M08/M10 |
| Revanche ilimitada contra Gazel com reputação alta | Duelos de treino repetíveis com mentores (Urahara, Yoruichi, Kenpachi) | Proposta; PRG-04 já cita espaços de treino |
| Esquiva (dodge) | Esquiva | Já existe (`DodgeGameTests`) |
| Evolução racial em cadeia (Slime → … → God Slime) | Hollow → Gillian → Adjuchas → Vasto Lorde → Arrancar | Compatível; depende da raça Hollow jogável |
| Nomear mobs e ter subordinados | Fracción dos Arrancar | Rota Hollow/Arrancar, para depois |
| Despertar True Hero / True Demon Lord | Transições narrativas como Hollowficação/Vizard e Arrancar | RAC-04 (só por evento narrativo); híbridos só depois (RAC-05) |

**Adaptar com cuidado**

| No Tensura | Versão Bleach | Situação no projeto |
|---|---|---|
| Matar mobs aumenta Magicule/Aura máximos (EP) | Mobs próprios dão pontos (SP), nunca atributo direto | PRG-04/05: a capacidade cresce por rank comprado e prática. Foi a fonte do grind de 2 h. |
| Predador: rouba skills de outros | Devoração Hollow conta para a evolução, sem roubar poderes canônicos | Roubar poder conflitaria com o RAC-20 |
| Magia aprendida em tomos de torres; magic circles | Pergaminho ou biblioteca da Academia como *contexto* que libera a compra do Kidō; círculos e encantamento como visual | Poder como item pronto foi rejeitado no GDD |
| Progressão de equipamento (Magic Ore, Kiln, Magisteel, schematics) | Sekkiseki, Reishi, produtos do Urahara, Ginto Quincy | M11, adiado |
| Reset Scrolls | Respec | Sem regra ainda; o M05 manda não presumir respec |

**Não adotar**

| No Tensura | Motivo |
|---|---|
| Unique Skill aleatória ao nascer | RAC-20: poderes canônicos vêm de questlines, sem sorteio |
| Reencarnação ou troca de raça ao morrer | RAC-04/RAC-06: origem permanente; morte comum é derrota de gameplay |
| Rezar na árvore para ganhar espíritos | Sem equivalente na obra |
| Harvest Festival por limite de almas | Sem equivalente; a devoração Hollow já cobre a fome de almas |

## 4. Concorrente: BleachCraft (crayoladev / IceeNetwork)

> **22/12/2026:** seis vídeos novos (BleachCraft e Rise of the Fallen) analisados em [referencias-visuais-2026-12-22.md](referencias-visuais-2026-12-22.md).

Fontes lidas em 18/12/2026: páginas do CurseForge, bleachcraft.net (home, abilities, download). Instagram e mapas não verificados.

- **BleachCraft: Thousand-Year Block War** (1.20.1 Forge, MCreator): descontinuado.
- **BleachCraft: Rebirth**: mod com ~156 mil downloads mais um modpack oficial com ~60 mil. Minecraft 26.2, **NeoForge**, dependência listada: GeckoLib. Licença ARR. "Part 1", em desenvolvimento inicial, tutorial in-game "em breve". Discord com ~59 mil membros. O servidor é comunidade fechada via Patreon.
- **Conteúdo divulgado:** Shinigami (+Vizard), Quincy, Hollow (+Arrancar); Bankai, Resurrección, Schrift e Vollständig; **261 habilidades** (Shinigami 101, Quincy 65, Hollow 95). Zanpakutōs: Senbonzakura, Hyōrinmaru, Zangetsu, Sakanade, Hōzukimaru e Shinsō. Reinos: Mundo dos Vivos, Soul Society, Hueco Mundo, Silbern, Dangai e Mundo Interior. Fala em "quests, progression trials, stats" sem detalhar.
- **Sobreposição com este projeto:** Senbonzakura (inclusive Senkei) e Hyōrinmaru.

### Posicionamento proposto

Não competir em quantidade de habilidades: eles têm equipe, comunidade e catálogo maiores. Diferenciar em:

1. **Campanha guiada pelos arcos canônicos**, jogável do começo ao fim. Eles não mostram história nem tutorial.
2. **Clareza e onboarding sem wiki**, a dor comum de Tensura e Block Clover e ainda pendente lá.
3. **Qualidade cinematográfica por Bankai**, já um ponto forte aqui.
4. **Integração com sobrevivência e construção** (ações seguradas, bases, alimentação).
5. **Código aberto (GPL-3.0)** e acesso livre, contra ARR e servidor pago.

Ponto de atenção para decisão futura: o ecossistema está migrando (eles estão em 26.2 NeoForge; este projeto em 1.20.1 Forge). Não é urgente, mas convém decidir a janela de port antes de crescer muito.

## Fontes

- Tensura: Reincarnated — https://modrinth.com/mod/tensura-reincarnated · https://www.curseforge.com/minecraft/mc-mods/tensura-reincarnated · https://tensura.wiki.gg/wiki/Getting_Started
- Block Clover — https://www.curseforge.com/minecraft/mc-mods/block-clover
- BleachCraft — https://www.curseforge.com/minecraft/mc-mods/bleachcraft-rebirth · https://curseforge.com/minecraft/modpacks/bleachcraft-official-modpack · https://www.curseforge.com/minecraft/mc-mods/bleachcraft-thousand-year-block-war · https://www.bleachcraft.net/rebirth/abilities
