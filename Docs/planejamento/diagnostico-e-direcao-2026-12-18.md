# Diagnóstico e direção do projeto — 18/12/2026

Análise feita a pedido do usuário para amadurecer as ideias **antes** de abrir as fichas das frentes novas. Junta:
- o levantamento do repositório feito nesta conversa;
- a experiência do usuário com Block Clover e Tensura;
- a pesquisa sobre concorrentes, comunidades e jogos oficiais de Bleach.

**Não altera nenhuma decisão `DECIDIDO` do GDD.** As propostas da seção 7 esperam aprovação. Complementa [referências externas e lições](referencias-externas-e-licoes-2026-12-18.md).

## 1. Resumo

- **O design é forte.** Os pilares P2, P3, P5 e P6, os antipilares e a regra 8 de [M01](../game-design/01-visao-e-pilares.md) já preveem quase todos os erros que o usuário viveu em outros mods: grind, falta de clareza, sorteio sem volta e conteúdo genérico.
- **A execução está desequilibrada.** Desde 01/11 foram 117 commits, e só 8 tocaram quests, dados do jogador ou formas. A campanha tem 3 de 28 missões com encontro, e a progressão do código diverge do design.
- **Quatro módulos nunca foram iniciados:** M12 (sistema de quests), **M14 (interface, tutoriais e feedback)**, M15 (multiplayer) e M16 (integração e roadmap). O M14 é onde vivem as dores dos concorrentes: guia, HUD e explicar o jogo.
- **O mercado tem quantidade, mas ninguém entrega jornada guiada com clareza.** Esse é o espaço a ocupar.
- **Há riscos que devem vir antes de crescer:** conteúdo de terceiros num repositório público, versão do Minecraft e peso do repositório.

## 2. Bleach como obra: o que um jogo precisa entregar

A obra já está pesquisada a fundo na [base de conhecimento](../game-design/00-base-conhecimento-minecraft-bleach.md): poderes, raças, Bankai, evolução Hollow, Quincy e Fullbringer, com fontes. Aqui fica só a **destilação de design**, ou seja, o que faz um jogador *sentir* Bleach. É análise da equipe, não citação.

1. **A Zanpakutō é uma relação, não um item.** Descobrir o nome, dialogar, meditar (Jinzen), provar-se ao espírito na Bankai. O M07 já trata Shikai e Bankai como prova. No Type Soul, "falar com o espírito" é um marco de progressão.
2. **Reiatsu é presença.** Pressão que esmaga, sentir e esconder a própria energia. Já está no M04a.
3. **Hierarquia e pertencimento.** Academia, Gotei 13, divisões e patentes; Espada; Wandenreich. No Type Soul, graus e divisões são a progressão principal.
4. **Fome e evolução Hollow.** Devorar, perder a si mesmo, a máscara. Está no M07-04 e no M11-02E.
5. **Estilo.** Encantamentos de liberação ("Chire, Senbonzakura"), nomes de técnicas, poses e cinemáticas. Já é um ponto forte do projeto.
6. **Três mundos e as travessias.** Karakura, Soul Society e Hueco Mundo; Senkaimon, Garganta e Dangai. Está no M10.
7. **Duelos 1x1 com significado.** Está nos pilares P1 e P6 e no M13.

**Momento da obra:** a parte 4 de *Thousand-Year Blood War*, a última, terminou de ser exibida em 27/10/2026. Não foi encontrado anúncio de adaptação do arco do Inferno (Wikipedia, editada em 16/12/2026). O interesse pela obra está num pico recente. O BleachCraft sincronizou lançamentos com episódios.

## 3. O que o mercado mostra

| Projeto | Escala e plataforma | O que acerta | O que falha |
|---|---|---|---|
| **Tensura: Reincarnated** | ~3,37 mi de downloads; 1.19.2 Forge, 1.21.1 NeoForge/Fabric | Sistemas profundos, fidelidade, muitas habilidades | Precisa de wiki ou vídeo para tudo; evolução por EP vira abate em massa (relato do usuário). A comunidade fez o complemento *Great Sage*, com ~536 mil downloads, para ter o assistente que faltava. |
| **Block Clover** | ~412 mil; 1.16.5; parado desde 12/2023 | Interações animadas (cozinha, fabricação), HUD, combate (relato do usuário) | Sorteio sem volta; recompensas irrisórias ("useless", segundo o próprio autor); grind até o nível 10; vazio depois da abertura |
| **BleachCraft: Rebirth** | ~156 mil no mod + ~60 mil no modpack; Minecraft 26.2 NeoForge; Discord com ~59 mil membros | 261 habilidades; 3 raças + Vizard/Arrancar; marketing com TikTok e lançamento junto de episódio | "Part 1", início de desenvolvimento; tutorial só "em breve"; servidor fechado via Patreon; licença fechada (ARR) |
| **Type Soul** (Roblox) | Centenas de milhões de visitas (fontes divergem) | Graus e divisões, Shikai como marco, falar com o espírito em dupla, PvP e raids competitivos | Não avaliado a fundo; foco em PvP |
| **JujutsuCraft** | Grande; tem modpacks e add-ons | Técnica escolhida no início, PvP | Um criador de modpack diz que os pacotes de JJK eram pesados demais para rodar |
| **Bleach: Rebirth of Souls** (Bandai, 2025) | Jogo oficial; crítica mista para positiva | Visual fiel; cada personagem joga diferente | Muita história e pouca luta (~2 min de luta para 15 de diálogo, segundo a Canaltech); cutscenes paradas; elenco pequeno |

**Limites da pesquisa:** Reddit, Discord e os comentários do CurseForge não puderam ser lidos (bloqueio ou login). O sentimento de jogador vem do relato do usuário, de fóruns da Steam e de artigos. Os números de downloads e visitas são instantâneos das páginas em 18/12/2026.

## 4. Padrões

**O que prende o jogador**
- Cada poder joga de um jeito próprio.
- Espetáculo visual fiel à obra.
- Marcos com ritual (liberar Shikai, falar com o espírito).
- Pertencer a algo (divisão, grau).
- Jogar com amigos (cooperação ou PvP).
- Um guia ou assistente dentro do jogo.

**O que frustra**
- Não saber o que fazer.
- Progredir só matando.
- Sorte que não tem volta.
- História longa com pouca ação.
- Conteúdo que acaba logo depois da abertura.
- Desempenho ruim.
- Projeto parado ou servidor pago e fechado.

## 5. Onde o projeto está

**Forças**
- GDD com pilares que já blindam contra os erros acima.
- Cinemáticas de Bankai com qualidade acima das cutscenes paradas criticadas no jogo oficial.
- 44 suítes de GameTest; código aberto (GPL-3.0).
- 5 Zanpakutōs com kit, Quincy com Vollständig, Shunpo, Better Combat.
- Mapas do Modo História para os três mundos.

**Lacunas**

| Lacuna | Evidência |
|---|---|
| Campanha | 3 de 28 missões com encontro jogável ([implementação da campanha](implementacao-campanha-shinigami-2026-10-29.md)). Última mudança no código de quests: 10/11. |
| Progressão | 7 atributos no código contra 5 no M05; compra por SP só aceita `zanpakuto`; `TransformationReward` dá Mastery direto ([roadmap 05/11](../poderes/roadmap-revisao-progressao-lore-2026-11-05.md)) |
| Módulos sem início | M12, M14, M15 e M16 ([mapa modular](../game-design/00-mapa-modular.md)) |
| Multiplayer | Sem teste com dois clientes nem servidor dedicado; sem M15. Os concorrentes vivem de jogar junto. |
| Raças (P7) | Só Shinigami completo; Quincy parcial; Hollow e Fullbringer não jogáveis |
| Desempenho | Shaderpack otimizado, mas o profiling geral do mod está pendente ([backlog 24/11](../poderes/backlog-melhorias-shaders-audio-2026-11-24.md)) |
| Proporção do esforço | Desde 01/11: 117 commits, 8 em quests, dados ou formas. O restante foi fumaça (v16→v21), lança (v6→v11), shaders, humanoide e cinemáticas. |

## 6. Riscos

1. **Conteúdo de terceiros — resolvido pelo usuário em 18/12/2026.** O usuário informou que os mapas e as estruturas estão sendo criados pela própria equipe e que não há pendência com áudios, vozes e temas. O risco fica encerrado. Pendência de documentação: `history-maps/README.md` e `maps.json` ainda citam como origem mapas de terceiros (Horizon City, SoulSociety, LasNoches REFLEXION). Atualizar quando os mapas próprios os substituírem.
2. **Versão.** O projeto está em 1.20.1 com Forge, e o ecossistema caminha para 26.x com NeoForge (o BleachCraft já migrou). Quanto mais conteúdo, mais caro o port. Decidir a janela.
3. **Peso do repositório.** `.git` com 4,2 GB; `Docs/poderes/qa` com 2,9 GB de evidências. Clonar e trabalhar fica lento.
4. **Coordenação.** Várias frentes e agentes em paralelo, com handoffs de mais de 1.600 linhas, consomem tempo de leitura e criam divergência.
5. **Natureza fã.** O projeto é derivado (GPL-3.0) de obra protegida. Manter fora de monetização.

## 7. Direção proposta (para aprovação)

**Norte:** *a jornada de Bleach que se joga e se entende sem wiki.*

**Diferenciais a defender:**
1. Campanha canônica guiada, com **texto breve e luta longa**. O M13 já decidiu "contexto escrito/apresentação breve", e isso evita o erro do Rebirth of Souls.
2. Clareza: guia contextual, tela de caminho, objetivos sem ambiguidade (M14).
3. O ritual da Zanpakutō (nome, Jinzen, prova) como marco jogável.
4. Cinemáticas de liberação.
5. Integração com sobrevivência e construção.
6. Código aberto e gratuito.

**Fases sugeridas:**

| Fase | Conteúdo | Por quê |
|---|---|---|
| 0. Higiene (adiada: depende de contato com os outros integrantes) | Tirar o peso das evidências do repositório; um documento de estado curto e único | Proteger o projeto antes de crescer |
| 1. Fundações | Fechar P0/P1 de progressão (compra por SP; a migração de atributos caiu com a D1); abrir **M14** e um M12 mínimo; **A2 tela de caminho**; base do guia contextual | É a base de tudo o que vem depois |
| 2. Fatia vertical | **Arco Substituto inteiro jogável** (10 missões); A3 isca nas missões do Uryū; A1 Denreishinki com proteções contra grind; A4 técnicas por feitos e técnicas-ápice; ação segurada começando pelo Konsō; teste com dois clientes | Uma experiência completa e honesta (regra 9 do M01) |
| 3. Soul Society | As 18 missões; Ōetsu e reposição da Asauchi | Continuação da campanha |
| 4. Segunda raça | Hollow jogável: devoração segurada, evolução por marcos | Cumprir o P7 |

**Visual durante as fases 1–2:** só correções (áudio da Ryūjin e da Benihime) e o que a fatia vertical exigir, como integrar o humanoide v7 se for necessário. Novo polimento fica congelado.

## 8. Decisões do usuário

1. Norte e fases: **aprovados com ajuste** em 18/12/2026. A higiene (fase 0) fica para depois, porque depende de contato com os outros integrantes. As demais fases não dependem deles, e a próxima é a fase 1 (fundações).
2. ~~Mapas e áudios de terceiros~~: respondido em 18/12/2026; produção própria, sem pendência.
3. Visual: **congelado**, só correções (inclui o áudio da Ryūjin e da Benihime) até o arco Substituto estar jogável. Decidido em 18/12/2026.
4. Multiplayer: **cooperação PvE primeiro**; PvP depois do arco Substituto. Decidido em 18/12/2026.
5. Port de versão: **decidir depois da fatia vertical**; até lá, 1.20.1 Forge. Decidido em 18/12/2026.

**Andamento da fase 1 (18/12/2026):** auditoria P0 feita; economia de SP orçada; mapa de Zanpakutōs por era; M14 aberto com as regras gerais decididas; M12 mínimo aberto e decidido. Falta o código (fase 1.4). Ver a [revisão consolidada](revisao-consolidada-2026-12-18.md).

## Fontes

- BleachCraft: https://www.curseforge.com/minecraft/mc-mods/bleachcraft-rebirth · https://curseforge.com/minecraft/modpacks/bleachcraft-official-modpack · https://www.bleachcraft.net/rebirth/abilities · https://x.com/BleachCraftMod/status/2111567927967383861
- Tensura e Great Sage: https://www.curseforge.com/minecraft/mc-mods/tensura-reincarnated · https://www.curseforge.com/minecraft/mc-mods/great-sage
- Block Clover: https://www.curseforge.com/minecraft/mc-mods/block-clover
- Type Soul: https://www.sportskeeda.com/roblox-news/type-soul-guide-faqs · https://www.videogameschronicle.com/guide/type-soul-tier-list
- JujutsuCraft: https://www.curseforge.com/minecraft/mc-mods/sorceryfight · https://modrinth.com/project/orca-jujutsu-craft
- Bleach: Rebirth of Souls: https://canaltech.com.br/games/review-bleach-rebirth-of-souls/ · https://opencritic.com/game/18304/view · https://steamcommunity.com/app/1689620/discussions/0
- Anime: https://en.wikipedia.org/wiki/Bleach:_Thousand-Year_Blood_War
