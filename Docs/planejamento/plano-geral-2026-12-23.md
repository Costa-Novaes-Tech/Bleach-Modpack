# Plano geral: o que falta e em que ordem (23/12/2026)

**Para que serve:** ter numa página só tudo o que ficou para trás, para nada se perder. Aqui fica **o que** falta, a ordem e as dependências. O plano detalhado de cada bloco (telas, tempos, arquivos, testes) só é feito na hora de começar aquele bloco, e o usuário aprova antes do código.

**Como manter:** ao começar um bloco, ligar aqui o documento dele. Ao terminar, mudar o estado e mover o que sobrou para a lista certa. Ideia nova entra aqui antes de virar trabalho.

**Trocando de conversa?** Leia a [passagem de trabalho](passagem-2026-12-25.md).

**Em aberto desde 25/12:** os [ajustes do teste do usuário](ajustes-teste-2026-12-25.md), com as causas encontradas, e a [comparação de balanceamento com o Dragon Mine Z](pesquisa-balanceamento-2026-12-25.md). **Ordem aprovada em 25/12:** 1. HUD compacto, com fome em bolinhos de arroz e emblema por Zanpakutō no círculo (feito em 25/12); 2. defeitos simples (feito em 25/12); 3. telas dos personagens (Rukia, Yoruichi e demais NPCs feitos em 26/12, a testar pelo usuário; esfera do canhão feita, a testar; raça, aparência, conforto, cena e carrossel da primeira Zanpakutō no jogo desde 26/12, a testar); 4. agulha e fio da Benihime (no jogo desde 26/12, a testar); 5. balanceamento ([proposta no papel](balanceamento-proposta-2026-12-26.md) e [curva de poder](curva-de-poder-2026-12-26.md) e [sistema de SP](sistema-sp-2026-12-26.md); pacote no jogo desde 26/12, a testar pelo usuário; o que entrou e o que ficou para depois está na [curva de poder](curva-de-poder-2026-12-26.md#o-que-entrou-no-jogo-2612); ordens acompanham o arco desde 30/12 e a [escada de inimigos](escada-inimigos-2026-12-30.md) foi aprovada, com o Gillian já no jogo); 6. Zanpakutōs seladas, uma por vez (Benihime: [no jogo desde 30/12](ajustes-teste/selada-benihime/ficha.md), a testar; Senbonzakura: [no jogo desde 30/12](ajustes-teste/selada-senbonzakura/ficha.md), a testar; Hyōrinmaru: [desenho aprovado em 30/12](ajustes-teste/selada-hyorinmaru/ficha.md), falta programar; [Ryūjin](ajustes-teste/selada-ryujin/ficha.md) e [Nozarashi](ajustes-teste/selada-nozarashi/ficha.md): desenhos prontos, à espera da aprovação; [mais de 4 técnicas por forma, escolhendo 4 antes da luta, e itens rápidos de vida e energia](mais-tecnicas-por-forma-2026-12-30.md): decidido, entra com a tela da Zanpakutō; o usuário vai testar as seladas juntas; o que mais vale refazer com o 3D está no [levantamento visual](levantamento-visual-2026-12-30.md), ordem a escolher); 7. volta ao B4. Detalhes na seção 3 dos ajustes.

**Fontes:** documentos de `Docs/planejamento` e `Docs/game-design`, conferidos com o código em 23/12/2026. A ordem da seção 2 é **proposta**; o conteúdo marcado como `DECIDIDO` nos documentos de origem continua decidido.

## 1. Onde estamos

| Parte | Estado |
|---|---|
| Economia de SP, compra por Zanpakutō, era pessoal, tela de caminho | Feito |
| Arco do Substituto, 10 missões | Jogável do começo ao fim num mundo novo, com modelos e locais provisórios |
| Denreishinki (ordens, isca, Menos) | Feito; falta calibrar |
| Postura de combate e barra | Feito; punhos sem técnicas e Kidō sem feitiços |
| Impacto e fluidez, primeira rodada | Feito: golpe comum, Shikai da Senbonzakura, avisos de área |
| Arco da Soul Society, 18 missões | Roteiro decidido. No código, 13 chefes não existem e os percursos dependem do mapa |
| Raças | Shinigami e Quincy jogáveis. Hollow e Fullbringer aparecem na escolha, bloqueados |
| Co-op | Não há grupo. O crédito em missão é individual |

## 2. Ordem proposta

| # | Bloco | Por que nesta posição | Depende de |
|---|---|---|---|
| **B0** | Conciliar a branch de poderes da equipe | Mexe nos mesmos arquivos do B1. Deixar para depois é fazer trabalho duas vezes | Conversa com o João Pedro |
| **B1** | Impacto e fluidez, segunda rodada | Já aprovado pelo usuário para planejar | B0 para Quincy, Benihime e Ryūjin; o resto pode começar |
| **B2** | Sessão de jogo de verdade | Quase tudo o que "falta verificar" só sai jogando. Pode correr em paralelo | Computador do usuário e um amigo |
| **B3** | Acabamento do arco do Substituto | Deixa a primeira hora de jogo com cara de pronta | — |
| **B4** | Shikai e questlines das duas primeiras Zanpakutōs | Hoje a escolha leva a uma questline vazia | Decisão H6 (D-3) |
| **B5** | Punhos, Kidō e técnicas por feitos | As teclas e a barra já esperam por eles | Fichas de técnica |
| **B6** | Arco da Soul Society | Continuação da campanha; o maior bloco | B3 e B4; mapa da equipe |
| **B7** | Co-op | Precisa de missões prontas para testar em grupo | B2; abrir o M15 |
| **B8** | Novas Zanpakutōs | Completa a primeira janela, de 2 para 5 opções | B1 como padrão de qualidade |
| **B9** | Hollow jogável | Segunda raça, cumpre o pilar P7 | B6 |
| **B10** | Depois | Ver seção 4 | — |

B6 é grande demais para uma entrega só. Ele deve ser dividido em trechos de 3 a 5 missões, cada um jogável.

## 3. Os blocos

### B0. Branch de poderes da equipe

`origin/Feature-Poderes-bankais` tem **8 commits do João Pedro Neiva, de 28/11 a 04/12/2026, que não estão nesta branch**. Um teste de junção, sem gravar nada, deu conflito em **19 arquivos** em 24/12.

O que há nela, segundo os commits e o [plano mestre dele](https://github.com/Costa-Novaes-Tech/Bleach-Modpack/blob/Feature-Poderes-bankais/Docs/poderes/plano-mestre-evolucao-bleach-2026-11-28.md):
- corpo articulado v7, armas 3D e mira Quincy;
- câmera sobre o ombro, trava de alvo, guarda perfeita, pausa no golpe e fila de comando;
- Vollständig, arco e Hakuteiken refeitos;
- correções de áudio da Bankai da Ryūjin e da Benihime, que constam como pendentes no nosso lado;
- clima por bioma, shader e desempenho.

**Sobreposição:** pausa no golpe, fila de comando, rastros e avisos também foram feitos aqui, de outro jeito. É preciso escolher uma versão de cada.

**Comparação feita em 24/12:** [resultado, com imagens](comparacao-branch-joao-pedro-2026-12-24.md). Recomendação: trazer por partes, com o corpo articulado como bloco próprio. Hakuteiken, Ryūjin (menos o Exército e o manto) e Benihime podem deixar de esperar; Quincy espera.

**Já veio:** as correções de multiplayer e de áudio das Bankais, aprovadas pelo usuário em 24/12.

**Falta:** a conversa com ele. O resto espera por ela.

**Outras branches com commits fora daqui**, a conferir se ainda interessam: `codex/design-poderes-criaturas` (28), `codex/ryujin-bankai-sol-selamento` (25), `feat/Jigui/classes` (1) e `codex/dimensions` (1). Podem já ter sido superadas.

### B1. Impacto e fluidez, segunda rodada

Origem: [Impacto e fluidez](impacto-e-fluidez-2026-12-22.md), seções 8 a 12 e 18.

**Feito em 24/12/2026:** [1a e 1b, sem o Hakuteiken](impacto-fluidez-rodada-2a-2026-12-23.md). Conferido com 696 GameTests em duas rodadas e 260 cenários de regressão.
**Feito em 24/12/2026:** [Hakuteiken](hakuteiken-2026-12-24.md), que fecha a 1b. 702 GameTests em duas rodadas e 260 cenários de regressão.

**Acabamento do Hakuteiken feito e aprovado em 24/12/2026**, por um vídeo de referência do usuário (seção 8 do plano dele).

**Direção do usuário para o visual das técnicas (24/12/2026):** fidelidade à obra em primeiro lugar, em uma adaptação funcional, bonita e com o melhor desempenho possível. Cobrir a tela não é problema.
**Em produção:** [Benihime](benihime-2026-12-24.md) (1e). Shikai completa e **aprovada em 24/12/2026**; Bankai, Costura Final e Shikai corrigida pelos quadros do mangá **aprovadas em 24/12/2026: Benihime completa**.

| Fatia | O que falta | Risco com o B0 |
|---|---|---|
| **1a. Discos e arcos brancos** do Minecraft (**feito em 24/12/2026**) | Corte que Racha o Mundo, Costura Final, golpes do Renji e do Grand Fisher | Baixo; a Costura Final fica num arquivo que a outra branch mudou |
| **1b. Senbonzakura, Bankai** (**feito em 24/12/2026**) | Cinco cortes, Jardim floral, Senkei, Ikka e Hakuteiken | Só o Hakuteiken |
| **1c. Ryūjin** | Chamas soltas; o Tornado fere no tick 1. Tornado como fitas de fogo e Leque | Alto |
| **1d. Quincy** | Efeito quase invisível a 10 blocos. Pose e rastro nas quatro técnicas, Vollständig com carga visível | Alto |
| **1e. Benihime** ([plano](benihime-2026-12-24.md), **aprovado em 24/12/2026**) | Em produção. Fios finos e chapados; dois defeitos de regra achados (Dissecação e Abertura de caminho) | Baixo: efeitos em classes novas, sem tocar na boneca |
| **1f. Sobras** | Dragão e corrente da Hyōrinmaru; liberação da Shikai da Nozarashi, nunca gravada; punhos sem rastro nem marca; criaturas do GeckoLib não se inclinam ao apanhar | Médio |

**Regra mantida:** não muda dano, custo nem recarga. O tempo do dano só muda com aprovação.
**Não incluído:** sons e cinemáticas novas. Os sons merecem um pedido próprio, ver B3.

### B2. Sessão de jogo de verdade

As máquinas de teste não têm placa de vídeo nem áudio, e nunca houve dois jogadores reais. Vale um roteiro curto, para jogar com um amigo e anotar.

- [ ] Placa de vídeo real, com e sem shaders: halo das pétalas, avisos no chão e espadas do Senkei (desenhadas em bloco) são os pontos de risco.
- [ ] Sons: postura, ordens e golpes.
- [ ] Dois jogadores: poses, avisos vistos pelo rival, disputa da mesma ordem, internet lenta.
- [ ] Equilíbrio: 0,5 s de aviso basta num círculo de 35 blocos? Chefes, PREP-01, SP por hora das ordens.
- [ ] Teclas: tempo de tocar e segurar C; M, Y e C contra outros mods do modpack.
- [ ] Tela de missões com textos longos; tela de escolha da Zanpakutō.
- [ ] Desempenho em computador comum, inclusive os picos de 5 a 22 ms sem causa provada.

### B3. Acabamento do arco do Substituto

**Aprovado em 24/12/2026, começa depois do B4:** [a primeira hora com cara de Bleach](b3-visual-2026-12-24.md), com o levantamento de tudo o que o fim do congelamento visual destravou. Começa pelos chefes.

| Item | Detalhe |
|---|---|
| Chefes definitivos | Shrieker, Grand Fisher, Menos e Renji usam modelos emprestados. As animações seguem os tempos já aprovados |
| NPCs | Tessai, Ururu e Jinta com a skin padrão |
| Locais | Casa, loja, subsolo, cemitério e Dangai são provisórios. Basta manter os nomes dos marcadores |
| Diário | Abas **Caminho**, **Guia** e **Locais** (M14-01B e C, M14-03C). Hoje só há missões e ordens |
| Orientação | A bússola existe; falta o **símbolo sobre o NPC e o local** (M14-03C) |
| Organização das telas | Esquema aprovado com ajustes em 25/12; **o visual de hoje fica**. Telas aprovadas com ajustes. **Conversa e Personagem aprovadas; Missões feita, com ajustes do usuário a receber**; depois: Zanpakutō e HUD. Ver [`interface-esquema`](interface-esquema/esquema.md) |
| Acessibilidade | Escala do HUD não existe. Conferir fundo dos textos e legendas de perigo (M14-03A) |
| Mundo Interior | Carrossel das espadas e fundo próprio (M14-04C) |
| Personalização | Roupas detalhadas em 3D primeiro; armaduras com as mesmas peças depois, junto do balanceamento (decidido em 26/12; depende do corpo articulado do B0). Marcas, tatuagens, posturas de meditação e acessórios (M14-04B); animação do Jinzen no lugar da pose agachada |
| Sons | Ordens usam sons do Minecraft. Golpes e técnicas precisam de um pedido próprio |
| Conferir com a obra | Grito do Shrieker, isca do Grand Fisher, sucção do Menos |
| Prólogo da era 00 | Ainda não existe; 300 SP dele estão na primeira missão |

### B4. Shikai e questlines da Benihime e da Senbonzakura

**Aprovado em 24/12/2026, com as cinco recomendações:** [a voz, o vínculo e o nome](b4-questlines-shikai-2026-12-24.md). Espíritos no jogo **aprovados em 24/12/2026** com cinco ajustes de aparência; em seguida, o teste do chão de espelho (**aprovado em 24/12**). Base das dimensões **revisada e pronta em 24/12**, com a trava da Shikai ainda desligada; mundo da Senbonzakura em produção. É o próximo bloco, antes da Ryūjin (1c) e das sobras (1f).

**Mundo da Senbonzakura (25/12):** completo no jogo, com chegada e cena do nome, **aprovado pelo usuário** com os dois ajustes feitos: ondas ao andar e fundo C. Medidas, diferenças e pendências na [seção 14 do desenho](b4-questlines/design-espiritos-e-mundos.md).

**Mundo da Benihime (25/12):** completo no jogo, com chegada e cena do nome, **aprovado pelo usuário em 25/12**. Medidas, diferenças e pendências na [seção 15 do desenho](b4-questlines/design-espiritos-e-mundos.md).

- A Shikai é descoberta com Maestria 20 e não respeita arco nenhum. A regra H6 pede uma janela entre os arcos 02 e 03: **falta o arco exato**.
- Prova da Shikai pelo Jinzen; a meditação depois da escolha hoje só mostra uma mensagem.
- As questlines das duas são esboços sem conteúdo.
- Capítulo com o dono quando ele aparece na campanha (H5). O duelo com o Byakuya é a prova da Senbonzakura, então parte disso cai no B6.
- Compensação na Shikai para quem recebe a Bankai tarde (Z6).
- Perda e recuperação: o estado **comprometida** espera as regras do M07.

### B5. Punhos, Kidō e técnicas por feitos

- **Hakuda:** quatro técnicas; precisa de ficha, mestre e preço, da era 02 em diante.
- **Kidō:** tecla F, recitar segurando e roda de 6 já decididos (PC-7 e PC-8). Falta o primeiro feitiço.
- **A4:** técnicas reveladas por feitos e técnicas-ápice.
- **Percepção espiritual** (M06-11F a H): a faixa de Reiatsu das ordens é só a primeira versão.
- **Shunpo:** a R-2 o pôs na era 02, mas o código não tem essa trava.
- **Preparo em luta:** carga, preparo e canalização (M14-02A), confirmados ficha a ficha.

### B6. Arco da Soul Society

Roteiro e fichas prontos no [M13](../game-design/13-campanhas-e-sidequests.md), 10.13 a 10.33; ligação com o jogo em [implantação das missões](implantacao-missoes-shinigami-m13.md).

- **13 chefes a criar:** Jidanbō, Ganju, Ikkaku, Yumichika, Jirōbō, Renji (segundo encontro), Shunsui, Kenpachi, Mayuri, Tōsen, Komamura, Soi Fon e Byakuya. Cada um precisa de ficha aprovada, modelo e avisos de área.
- **Percursos:** esfera e canhão da Kūkaku, galerias, treino da Yoruichi. Dependem das posições no mapa definitivo.
- **Chegada:** o ponto de entrada fica colado numa parede; a volta no Modo História leva à cidade, não ao subsolo.
- **Também entra:** Distintivo de Substituto no fim da era 02 (hoje só um gancho), Ōetsu e reposição da Asauchi, cinemáticas RV-3 a RV-5 dos chefes.
- O Shunsui tem uma [proposta de Bankai na outra branch](https://github.com/Costa-Novaes-Tech/Bleach-Modpack/blob/Feature-Poderes-bankais/Docs/poderes/shunsui-kyoraku-bankai-proposta-2026-12-02.md), a ler antes da ficha.

### B7. Co-op

Abrir o **M15**, que ainda não existe. Já decidido: quem participa avança e cada um recebe o próprio prêmio (M12-01C); painel do grupo e chamada da técnica (M14-02D); dificuldade por jogador, com a regra de grupo em aberto (M14-05F). PvP vem depois da cooperação.

### B8. Novas Zanpakutōs

- **Primeira janela:** Zabimaru, Sode no Shirayuki e Zangetsu, que evolui por arco. Não têm kit.
- **Hyōrinmaru, Nozarashi e Ryūjin** têm kit, mas não aparecem na escolha. Pela Revisão de 19/12, entram assim que tiverem kit: cada uma pede uma entrada na lista, com a espada e a questline.
- As demais seguem o [mapa por era](mapa-zanpakutos-por-era-2026-12-18.md). Ali também faltam conferir as estreias marcadas "(conferir)".
- Troca de Zanpakutō por processo (Z-D2) e lições dos mestres tardios (H8), com a lista por personagem.

### B9. Hollow jogável

Devoração segurada, evolução por marcos, mínimo da era 05 para o Vasto Lorde, contato interior próprio (M14-04A) e postura de caça (PC-16). Depois dele, o Fullbringer. Falta também a formação e as missões próprias de cada raça, inclusive do Quincy, adiadas no M13.

## 4. Depois (B10)

- Dificuldade Infernal por arco e prêmios exclusivos por dificuldade (M14-05D).
- Mapa próprio dentro do diário (M14-03C).
- Campanha principal a partir do arco dos Arrancar; missões secundárias, fillers e originais.
- M11: itens, economia e recuperação, adiado em 28/10/2026.
- PvP.
- Otimização geral e presets gráficos, junto do que vier do B0.
- Port de versão: a decisão ficou para depois da fatia vertical.

## 5. Pendências pequenas

Não pedem bloco próprio. Encaixar quando alguém mexer no arquivo ao lado.

- [ ] O golpe do Urahara na PREP-01 é reduzido pela armadura, então pode tirar menos que os 12% previstos.
- [ ] O preparo e a vida da Ururu e do Urahara não mudam com a dificuldade.
- [ ] "Onde", no diário, não cobre os casos do Kon, do Shrieker e da campanha.
- [ ] A loja no Modo História inspeciona até 250 terrenos e pode travar uma vez.
- [ ] Em alguns mundos normais a loja do Urahara não acha terreno na primeira busca e só tenta de novo depois de 5 minutos de jogo. Acontece na semente 102926, a do `arcQa`, que por isso para no começo; com `-ParcQaWorld=flat` ele termina.
- [ ] Ikkaku, Yumichika e Jirōbō já abrem em qualquer ordem, mas as lutas esperam os três chefes e os NPCs de Ikkaku e Yumichika.
- [ ] A casa do Ichigo falhou em 1 de 21 sementes (a 17); o arco usa a posição do jogador.
- [ ] Missão do Chad: ao morrer, ela falha e precisa ser aceita de novo.
- [ ] "Ocupado", na barra, não mostra a esquiva antes do aperto.
- [ ] Registro de SP ganho e gasto por fonte, para calibrar a economia (orçamento, seção 7).
- [ ] Subir de era ao concluir uma saga não tem teste de ponta a ponta.
- [ ] Trocar "era" por "arco" nos textos.
- [ ] Dois testes de `HigashiExecutionGameTests` tiram o capacete do zumbi, que pode queimar de dia.
- [ ] Testes que falharam uma vez, sem causa provada: `convergenceWarnsThenDamagesOnlySixteenTargetsOnce`, `clearingTargetDuringWindupCancelsTheOriginalAttack` e `missionSixBStartsOnUnevenGroundWithoutAnAnchor` (24/12; agora mostra o estado se falhar). Em 25/12 o Codex analisou o do chefe: a suspeita de chunk sem tick não se confirma no código, e a causa segue aberta até uma nova falha mostrar os valores.

## 6. Com a equipe

- **Levar o trabalho para a `main`:** esta branch tem mais de 130 commits à frente dela e nenhum atrás. Quanto mais esperar, mais difícil fica para os outros.
- **B0:** a conversa com o João Pedro. Entram nela dois avisos: a boneca gigante da Bankai da Benihime **perdeu as mangas**, como na obra (autorizado pelo usuário e feito em 24/12 na nossa branch, pelo gerador do João Pedro; a versão dele do modelo ainda tem mangas e mechas novas, juntar as duas na conversa. [Antes e depois](b4-questlines/boneca-bankai-sem-mangas.jpg)), e as asas do Hakuteiken mudaram.
- **Cortina que piscava, corrigida em 25/12/2026** ([antes e depois](b4-questlines/boneca-bankai-cortina.jpg)). Eram duas causas. O modelo em repouso tem a cortina fechada, e a boneca nascia dessa pose. E, depois de um engasgo, o cliente dava a boneca por ausente e a fazia nascer de novo. Agora ela nasce na pose certa, a cortina só é desenhada na entrada e na despedida, e um engasgo não conta como partida. Com três engasgos de 0,8 s provocados, a boneca renascia três vezes; agora, nenhuma. A cena de entrada não foi gravada de novo.
- **Higiene do repositório:** adiada até o usuário falar com a equipe.
- **Mapas:** posições definitivas da Soul Society para o B6.
- **`Docs/README.md`:** descreve o projeto de setembro e outubro. Atualizar junto da higiene.

## 7. Decisões que esperam o usuário

| # | Decisão | Recomendação |
|---|---|---|
| **D-1** | A segunda rodada espera a conversa sobre a branch de poderes? | **Só em parte:** começar por 1a e 1b sem o Hakuteiken. Ryūjin, Quincy e Benihime esperam |
| ~~**D-2**~~ | ~~O congelamento visual acabou?~~ | **Decidido em 24/12/2026: acabou, para tudo.** Visual novo começa pelo agente `bleach-designer` |
| ~~**D-3**~~ | ~~Em qual arco a Shikai abre (H6)?~~ | **Decidido em 24/12/2026:** ao concluir o arco do Substituto |
| ~~**D-4**~~ | ~~A ordem da seção 2 está boa?~~ | **Decidido em 24/12/2026:** terminar o B4 inteiro, depois o B3 visual (chefes, rostos e telas, Ryūjin 1c, locais, sobras 1f) |
| **D-5** | Quando juntar com a `main`? | Depois do B0 e antes do B6 |
