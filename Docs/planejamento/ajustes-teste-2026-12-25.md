# Ajustes do teste do usuário (25/12/2026)

**Situação:** lista aberta. O usuário ainda não disse que terminou, então **nada foi corrigido**. Causas conferidas no código em `ca62907a`. Mudança de desenho volta em imagem antes do código.

## 1. Lista

| # | Pedido | Causa encontrada | Tipo |
|---|---|---|---|
| A1 (feito) | Tela de missão da Rukia fora do nosso visual | `NpcQuestScreen` usa botões e fundo do Minecraft, sem o sistema de layouts | Desenho |
| A2 | "Select Transformation" sai da faixa vermelha | `form_wheel.json`: título com `max_width` 330. O vermelho da placa tem cerca de 204, e as outras telas usam 186 | Defeito |
| A3 | Golpe da Nozarashi toma a tela | Rastro do **golpe comum** (`BladeTrail`, forma `PLATE`): acompanha a lâmina inteira, muito grande e perto da câmera em primeira pessoa | Defeito |
| A4 | Stamina, círculo da transformação e textos da esquerda | O HUD aprovado em `interface-esquema/design-atual` **nunca foi programado**. Não há versão pronta em outra branch: `HUD-Improvement`, `Life-UI` e `fix/jigui/player-hud` já estão contidas nesta | Pendente |
| A5 | Agulha e fio da Benihime sem nexo | `SewnWorldClient.threads`: o fio nasce no centro do buraco e sai para o lado (+X), atravessando a parede dele. A agulha sobe sem ninguém puxar, e as duas pontas ficam em pé sozinhas | Defeito e desenho |
| A6 (feito) | Tela da Yoruichi fora do nosso visual | `ShunpoMentorScreen`, mesmo caso da A1 | Desenho |
| A7 | Pouco espaço com a missão acompanhada | No print, o painel ocupa 57% da largura e o cartão 36% | Desenho |
| A8 | Seladas não aparecem nem funcionam | Seção 2 | Defeito e desenho |
| A9 | Melhorar as animações das Zanpakutōs com referências de outros mods | [Pesquisa](pesquisa-balanceamento-2026-12-25.md), parte C | Plano |
| A10 | Balancear SP, atributos e danos, com o Dragon Mine Z como base | [Pesquisa](pesquisa-balanceamento-2026-12-25.md), partes A e B; [o que entrou](curva-de-poder-2026-12-26.md#o-que-entrou-no-jogo-2612) | No jogo desde 26/12, a testar |

**Também fora do sistema visual:** `ConfirmRaceScreen`, `CharacterAppearanceScreen`, `FirstZanpakutoScreen` e `VisualComfortScreen`.

**Achados nos prints, não pedidos:**
- A roda de formas mostra sempre "Técnicas ativas ainda indisponíveis" (`FormWheelScreen`, `no_active_skills`). O aviso é antigo e está errado.
- "Vida", "Reiatsu" e "Transformação" estão desenhados na textura, em português, mesmo com o jogo em inglês.
- Com o objetivo "derrote o Hollow", a bússola aponta para a Rukia.

**Tamanho da tela do usuário:** pela barra de itens dos prints, a interface dele tem cerca de 420 × 264 pontos. As imagens aprovadas foram feitas em 640 × 360. Todo desenho e teste de HUD passa a incluir **420 × 264**.

**Leitura de "cobrir a tela não é problema":** vale para técnicas. Golpe comum e HUD ficam na tela o tempo todo e precisam deixar o jogo visível. A confirmar com o usuário.

## 2. Zanpakutōs seladas

Pelo código, a selada executa e cobra Reiatsu, menos Ryūjin 3 e 4, que não existem.

| Espada | O que há hoje | Causa |
|---|---|---|
| Ryūjin | 1 e 2 sem efeito visual; 3 e 4 não existem | `RyujinActionVisuals` exclui `sealed_*` |
| Hyōrinmaru | 1, 2 e 4 quase sem efeito; a 3 mostra a armadura | `ElementalTechniqueService` desvia a selada do serviço que tinha os efeitos de gelo |
| Senbonzakura | As quatro são as pétalas da Shikai, com a espada selada | `SenbonzakuraTechniqueService.FLOWS` é dividido pelas duas formas |
| Benihime | **Refeita em 30/12:** [como ficou](ajustes-teste/selada-benihime/ficha.md#11-como-ficou-no-jogo-3012). Antes: fitas finas da geometria antiga, e a 3 falhava sem alvo na mira | `client/kido`, `BenihimeTechniqueService` |
| Nozarashi | Partículas, tremor e crateras | Visível, sem identidade própria |

### Gravação no jogo (25/12)

As 18 técnicas seladas existentes, em primeira pessoa e de lado, com o alvo a 5 blocos: [Benihime](ajustes-teste/selada-benihime-antes.jpg), [Senbonzakura](ajustes-teste/selada-senbonzakura-antes.jpg), [Hyōrinmaru](ajustes-teste/selada-hyorinmaru-antes.jpg), [Ryūjin](ajustes-teste/selada-ryujin_jakka-antes.jpg) e [Nozarashi](ajustes-teste/selada-nozarashi-antes.jpg).

- **Ryūjin 1 e 2, Hyōrinmaru 1 e 2:** o alvo pisca em vermelho e nada mais aparece. Causam 3 de dano.
- **Hyōrinmaru 4:** nada visível. **3:** poucos cristais, e nada em primeira pessoa.
- **Benihime 1:** uma linha fina aparece no ar, atrás do alvo, e não causou dano. **2, 3 e 4:** faixas chapadas, sem textura.
- **Senbonzakura:** as pétalas da Shikai, com a espada ainda inteira na mão.
- **Nozarashi:** muita partícula. A 1 e a 4 não acertaram a 5 blocos, porque o alcance delas é 4,5.

**Limite do teste:** a gravação esconde a mão e a espada em primeira pessoa. Por isso ela não reproduz o A3, que está no print do usuário. Placa de vídeo e áudio reais também não foram testados.

## 3. Ordem (aprovada pelo usuário em 25/12)

| Etapa | O que entra | Primeiro passo |
|---|---|---|
| **1. HUD** | A4 e A7, no tamanho da tela do usuário. Passa na frente da tela da Zanpakutō | Imagem para aprovar |
| **2. Defeitos sem desenho** | A2, A3, aviso antigo da roda, bússola e idioma das barras | Código direto |
| **3. Telas dos personagens** | A1 e A6; depois raça, aparência, primeira Zanpakutō e conforto visual | Imagem para aprovar |
| **4. Agulha e fio** | A5: o fio passa por dentro do buraco, e todo movimento tem uma causa visível | Ficha do `bleach-designer` |
| **5. Regra de balanceamento** | A10, primeiro no papel: dano por forma e técnica, SP, vida dos inimigos, Kidō | Tabela para aprovar |
| **6. Zanpakutōs seladas** | A8 e A9, uma por vez: Benihime, Senbonzakura, Hyōrinmaru, Ryūjin e Nozarashi | Estudo da obra e ficha de cada uma |
| **7. Volta ao B4** | Tela da Zanpakutō, duelo do nome e trava da Shikai | Plano atual |

A etapa 5 vem antes da 6 porque as seladas novas já devem nascer com o dano certo.

**Decisões do usuário (aprovadas em 25/12, junto com o fechamento da lista):**
1. O HUD passa na frente da tela da Zanpakutō. **Sim.**
2. A Senbonzakura selada deixa de usar pétalas, que são da Shikai, e ganha técnicas de espada. Quem já comprou continua com os espaços. **Sim.**
3. Do Dragon Mine Z vem a lógica (preço, prêmio e inimigo crescendo juntos), não os números. **Sim.**
4. Técnica pode cobrir a tela; golpe comum e HUD, não. **Sim.**

## 4. HUD compacto (proposta, a aprovar)

Desenhado em 420×264 pontos, o tamanho da tela do usuário: [antes e depois](ajustes-teste/hud-0-antes-e-depois.jpg), [explorando](ajustes-teste/hud-1-explorando.jpg), [missão nova](ajustes-teste/hud-2-missao-nova.jpg) e [combate](ajustes-teste/hud-3-combate.jpg). Gerador: `interface-esquema/gerador/hud_compacto.py`.

- **Barras:** de 57% para 27% da largura. A arte aprovada é a mesma, com um gomo a menos em cada barra. A terceira barra é a stamina, e a transformação enche o círculo.
- **Saem os textos da esquerda:** stamina, reiatsu, forma, pontos e "em combate". Os pontos continuam na tela do personagem.
- **Missão:** cartão de três linhas por 6 segundos quando a missão ou o objetivo muda; depois, uma linha com objetivo, distância e bússola. Em combate, só o objetivo.
- **Barra de combate:** de 69% para 58% da largura, já com o espaço do Kidō. Nada encosta na barra de vida do chefe.
- **No código:** o HUD escolhe a própria escala em pixels inteiros da tela, sem depender da escala da interface. Os nomes das barras saem da textura e passam a seguir o idioma.

## 5. Defeitos simples (etapa 2, no código desde 25/12)

- **Título da roda de formas:** encolhe para caber na faixa vermelha, com a mesma largura das outras telas.
- **Rastro da Nozarashi:** em primeira pessoa, vira uma faixa fina na ponta da lâmina: [antes e depois](ajustes-teste/golpe-nozarashi-antes-e-depois.jpg). Terceira pessoa, dano e alcance não mudaram.
- **Aviso "técnicas ainda não disponíveis":** só aparece quando a forma não tem técnica.
- **Bússola:** aponta para o inimigo enquanto o objetivo é derrotá-lo e volta para o personagem depois. Vale também para as outras missões da história com inimigo próprio.
- **Falta:** o idioma dos nomes das barras, que entra junto com o HUD.

Conferido: 796 GameTests e a regressão passando, e o golpe gravado no cliente. O título e a bússola não foram vistos na tela do jogo.

## 6. HUD, segunda versão (aprovada em 25/12/2026, opção A)

O usuário achou brusca a queda de 57% para 27% e pediu um meio-termo. Pediu também que os inimigos do mod deixem de usar a barra de chefe do Minecraft. Esta seção vale sobre a seção 4 nos tamanhos.

- **Tamanho final das barras: 43% da largura.** O usuário sugeriu 46% e pediu o ideal entre 41% e 46%: 43% é o maior tamanho em que o painel ainda não encosta na vida do inimigo no meio da tela. O jogador muda o valor nas opções de conforto visual ("Tamanho do HUD").
- **Barras (imagens feitas em 41%):** arte aprovada inteira. Cartão de missão: cerca de 30%, com letra maior. Barra de combate: 66%, já com o Kidō. [Explorando](ajustes-teste/hud-medio-1-explorando.jpg).
- **Vida do inimigo, três opções:**
  - **A. Sobre a cabeça (escolhida):** [barra pequena com nome](ajustes-teste/vida-a-sobre-a-cabeca.jpg), só em quem o jogador mira ou acertou há pouco. O trecho claro é o que o último golpe tirou. Se a cabeça sai da tela, [a barra para no topo](ajustes-teste/vida-a-inimigo-gigante.jpg).
  - **B. [Painel no canto](ajustes-teste/vida-b-painel.jpg):** um inimigo por vez, no alto à direita.
  - **C. [Arco na mira](ajustes-teste/vida-c-mira.jpg):** um inimigo por vez, sem nome, perto do centro.
- **No código:** só `StoryBossEntity` e `AcidwireEntity` usam a barra de chefe. A vida já chega ao cliente, então a troca não muda regra, rede nem save. Chefes do Minecraft e de outros mods continuam com a barra deles.
- **Ideia para depois:** o próprio corpo do Hollow mostrar o dano. Depende de estudo da obra pelo `bleach-designer`.
- **Kidō:** o tamanho da barra de combate já reserva o espaço do slot do Kidō. O slot só aparece quando o Kidō tiver o que lançar por ele.

### Feito no jogo (25/12/2026)

Capturas do cliente a 420×264 pontos: [explorando](ajustes-teste/hud-no-jogo-1-explorando.jpg), [golpe](ajustes-teste/hud-no-jogo-2-golpe.jpg), [Menos de perto](ajustes-teste/hud-no-jogo-3-menos.jpg).

- **Painel:** vida, Reiatsu e stamina (laranja quando esgotada). A transformação sobe dentro do círculo; em Shikai ou Bankai, círculo e chamas ficam na cor da forma. Saíram os textos da esquerda, a linha da stamina e "Em combate".
- **Tamanho:** 43% da largura, ajustável em Conforto visual, de 30% a 58%. Avisos e cartões seguem o tamanho escolhido.
- **Missão:** três linhas por 6 segundos quando a missão ou o objetivo muda; depois, uma linha com objetivo, distância e bússola. Em combate, só o objetivo. Se faltar espaço, a distância sai antes do objetivo. Contador só aparece quando há mais de um a fazer (a captura "explorando" é anterior a este ajuste). As outras missões viraram "+N no diário".
- **Vida do inimigo:** Hollows, Hollow chefe, Acidwire, Shrieker, Grand Fisher, Menos e Renji, ao mirar ou por 4 segundos após o dano (6 nos chefes). Atores de treino e espíritos, só após o dano. Nunca em NPCs, almas, aliados, isca, dragão de gelo e criaturas de fora do mod. Até 6 barras.
- **Conferido forçando o estado no cliente de teste:** carga subindo no círculo e stamina esgotada.
- **Falta ver em jogo:** ordem do Denreishinki no novo cartão, caminho fixado e Quincy.

## 7. Fome e círculo da transformação

**Fome: feita (opção A, bolinhos de arroz).** Em combate fica em cima dos itens 5 a 9; fora dele, no lugar de sempre, com a mesma arte. Meio bolinho vale meia unidade; com o efeito Fome eles ficam esverdeados; sem saturação tremem, menos com movimento reduzido. A regra de fome não mudou. [Rascunho](ajustes-teste/fome-opcoes.jpg), arte em `hud_fome.py`.

**Círculo: aprovado e feito.** O usuário recusou ícones de ataque ("precisam significar mais, algo que identifique de verdade na obra") e pediu Hyōrinmaru com cristal na Shikai e dragão na Bankai. Desenho do `bleach-designer` com os quadros abertos: [prancha](ajustes-teste/emblemas/prancha.jpg), [ficha com fontes, cores e diferenças](ajustes-teste/emblemas/ficha.md), gerador `hud_emblemas.py`.

- Escolhas dele: chapéu do Urahara na Shikai da Benihime (pode citar o portador, porque a espada é só dele); Nozarashi redesenhada como cutelo, porque a primeira parecia foice.
- No código: `ReleaseMark` guarda cor, segunda cor e emblema de cada espada e forma; o emblema pousa no círculo ao liberar (parado com movimento reduzido). GameTest novo exige emblema e cor própria para todas.
- [As onze formas gravadas no jogo](ajustes-teste/circulo-no-jogo.jpg).
- A [primeira ideia](ajustes-teste/circulo-ideia.jpg) fica só como registro.

**Barra de técnicas: feita.** Pedido do usuário: o símbolo não precisa aparecer em dois lugares, e a cor segue a Zanpakutō. A medalha saiu da barra de combate e do lado da barra de itens; slots e itens ficaram centralizados juntos, com os slots do mesmo tamanho. As cores são as do círculo (na Bankai, a segunda cor vai no fundo e nas teclas). Selada fica em cinza-aço (pedido do usuário), para a liberação acender a cor; o Quincy fora do Vollständig continua azul. [Como ficou](ajustes-teste/barra-por-zanpakuto.jpg). As medalhas continuam na roda de formas e no diário.

**Círculo com a espada selada: aprovado e feito.** Mostra a peça que só aquela espada tem (guarda, bengala, cajado), em aço, com uma luz pequena na cor dela; chamas e aro também em aço. [No jogo](ajustes-teste/circulo-selado-no-jogo.jpg), [prancha](ajustes-teste/selada/prancha.jpg), [ficha com fontes](ajustes-teste/selada/ficha.md), gerador `hud_selada.py`.

- Sem Zanpakutō escolhida (jogador com a Asauchi): distintivo de Shinigami substituto, escolha do usuário no lugar da katana. Combina com a fala da Rukia na primeira missão. Na obra o Ichigo só o recebe no capítulo 182; no mod aparece desde o começo.
- O cajado da Ryūjin Jakka foi redesenhado depois da primeira prancha.
- O Quincy não tem selo: mantém as chamas azuis, com a cruz sem asas.

**Teste do chefe:** esqueletos salvos no mundo de teste atiravam no alvo e derrubavam `clearingTargetDuringWindup...`. A arena agora tira monstros que sobraram antes de começar; nenhuma exigência do teste mudou.

## 8. Telas da Rukia e da Yoruichi (A1 e A6)

**Aprovado em 26/12/2026, com o desenho da Rukia, as pegadas e as falas novas. Programado no mesmo dia e visto no jogo ([capturas](ajustes-teste/telas-npc/no-jogo.jpg)), com teclado, mouse e Esc; a roda foi acionada, mas nenhum pergaminho tinha texto para rolar. Falta o teste do usuário.** Regras em `NpcTalk`, tela em `NpcTalkScreen`; a `ShunpoMentorScreen` saiu e a `NpcQuestScreen` só regula a esfera até ela virar item. Uma tela só para todo NPC: a caixa de Conversa já aprovada, com o pergaminho da missão ou do treino à esquerda e as respostas à direita. [Prancha](ajustes-teste/telas-npc/prancha.jpg), [ficha com fontes, medidas e falas](ajustes-teste/telas-npc/ficha.md), gerador `telas_npc.py`.

**Canhão (feito em 26/12/2026, a testar pelo usuário):** quem opera é a Kūkaku, em "Entrada pelos céus". Ela entrega a esfera como **item**, e o jogador treina com ela na mão, no clique direito: segurar aumenta a força, soltar diminui. [Prancha](ajustes-teste/telas-npc/esfera/prancha-esfera.jpg), [ficha](ajustes-teste/telas-npc/esfera/ficha-esfera.md). A versão dentro da tela de conversa foi recusada pelo usuário ([histórico](ajustes-teste/telas-npc/canhao/prancha-canhao.jpg)).

Regras: força entre 50% e 70%, subindo 25% e caindo 15% por segundo; **10 segundos seguidos** na faixa (o usuário achou 4 fácil e pediu mais tempo; o 10 foi escolha nossa, ajustável no `campaign_sites.json`); sair da faixa zera a contagem; treinar perto da Kūkaku, e afastar-se só apaga a barreira; não gasta Reiryoku; exagerar por muito tempo (3 s no máximo da força) estoura a barreira, sem dano, e recomeça.

Visto no jogo: [capturas](ajustes-teste/telas-npc/esfera/no-jogo.jpg). Regras em `CannonSphere`, travas em `CannonSphereGuards`, visual em `client/sphere`. A `NpcQuestScreen` saiu. A missão continua "em preparação" até o mapa ter o local. Não testado: dois jogadores reais, som, movimento reduzido, clarões desligados, morte com e sem `keepInventory` e funil num jogo de verdade. Diferenças do desenho: em primeira pessoa, blocos não cortam a barreira; no disparo, o branco vem depois do transporte.

- Os valores da regulagem não são definitivos: com os de teste, três cliques e 1,5 s bastam. Decidir no balanceamento.
- A Kūkaku usa a skin padrão do Minecraft, como Jidanbō, Ganju, Hanatarō, Ururu, Kon, Tessai e Jinta.

Achados no código (leitura, a confirmar com GameTest ao programar):
- **Corrigido:** "Aceitar" com a Rukia ficava desligado em "Um Hollow na área"; ela só era aceita pelo Diário.
- **Corrigido:** clicar na Yoruichi sempre abria o Shunpo; agora ela mostra o treino e "Ensaio de resgate". A missão ainda está "em preparação" (`pending_circuit`) e a seguinte, contra o Tōsen, depende dela: a campanha para ali até o circuito existir.

## 9. Telas de criação do personagem (raça, aparência, primeira Zanpakutō e conforto)

**Aprovadas em 26/12/2026, com ajustes do usuário.** [Prancha](ajustes-teste/telas-criacao/prancha-criacao.jpg) e [ficha](ajustes-teste/telas-criacao/ficha-criacao.md) da primeira versão. Todas as funções de hoje continuam.

- **Títulos (decidido em 26/12):** uma família no estilo neon do mod, com base comum (placa azul-escura, contorno ciano, vermelho angular, mesma letra) e pontas próprias por tela, sem os círculos com fogo azul. Só nas telas especiais; Personagem, Missões, roda e Caminho ficam com a placa atual. A primeira tentativa (telhados e placas da obra) foi recusada por destoar do mod. Desenho aprovado em 26/12: [prancha](ajustes-teste/telas-criacao/prancha-titulos.jpg).
- **Raça, aparência e conforto: feitas em 26/12, a testar pelo usuário.** [Capturas](ajustes-teste/telas-criacao/no-jogo.jpg). Layouts `race_select`, `appearance` e `visual_comfort`; base comum `ArtScreen` (mouse, teclado e narrador). Não testado: narrador com som, outras escalas de interface e criar um Quincy em servidor dedicado.
- **Raça:** opção B, os retratos que o mod já tem.
- **Aparência e conforto:** aprovadas; só muda o título.
- **Primeira Zanpakutō:** vira uma cena. O jogador medita, chega ao Mundo Interior e encontra um carrossel com a espada no centro. **Só cinco cartas por enquanto (usuário, 26/12):** Benihime e Senbonzakura liberadas; Hyōrinmaru, Ryūjin Jakka e Nozarashi "Em breve". As outras 29 desenhadas ficam guardadas. Na água, o jogador afunda de costas para o fundo e rosto para a superfície. Reaproveita a meditação que já existe (H10) e a especificação M14-04C. Aprovado com esses dois ajustes: [prancha](ajustes-teste/telas-criacao/prancha-zanpakuto.jpg) e [ficha](ajustes-teste/telas-criacao/ficha-zanpakuto.md).
- **Regras da escolha:** escolher **não custa SP**, e o aviso não fala em SP. A troca **vai existir**, por meios que ainda serão criados (Z-D2); o texto "não dá para trocar depois" sai. Até lá, uma segunda escolha continua recusada.
- **Correções junto:** Quincy começa de uniforme branco; guarda da Senbonzakura e cabo da Benihime como no mangá; "Hollow" no lugar de "Hollow / Arrancar".
- **Para depois, decidido em 26/12:** roupas detalhadas em 3D na personalização primeiro (manga larga, hakama que abre na barra, haori solto); armaduras em seguida, com as mesmas peças, junto do balanceamento. As duas esperam a conversa sobre o corpo articulado (B0).

### Cena da primeira Zanpakutō no jogo (26/12)
- **Integrada:** meditação sentada (também vista pelos outros jogadores), silêncio, fenda, queda de costas para o fundo, chegada e as cinco cartas subindo da água. [Quadros do jogo](ajustes-teste/telas-criacao/cena-no-jogo.jpg).
- Dura 7,2 s. Da segunda vez em diante, Espaço ou Esc pulam. Com movimento reduzido, a tela só escurece por 1 s.
- Cabo e guarda da Benihime e da Senbonzakura seladas foram corrigidos pela obra; lâmina, tamanho e alcance são os mesmos.
- Protocolo de rede 2.58: cliente e servidor precisam da mesma versão.
- **Conferido no cliente (39 casos):** pular, dano, morte, troca de dimensão, sair e voltar ao mundo, ruídos com a câmera fora, paredes e movimento reduzido. O brilho da lâmina foi afinado e segue o desenho.
- **Consertado (26/12):** o personagem não fica mais sentado depois de trocar de dimensão ou renascer, e a cena aparece inteira mesmo com parede na frente, canto ou fossa. Sem espaço, só a meditação fica na visão dos olhos. O roteiro no cliente passou para 85 casos.
- **Observação:** uma vez, com a máquina sobrecarregada, a reentrada no mundo caiu na conexão. Pela leitura do código do Forge, é uma falha rara dele (`HandshakeHandler.sentMessages`, lista usada por duas tarefas sem trava), antes de o mod entrar. Não se repetiu.

### Carrossel e aviso "Selar o pacto" no jogo (26/12)
- **Integrado**, no lugar da tela de escolha antiga: cinco cartas, setas, A/D, roda do mouse, clique na carta ao lado, Enter e Esc. [Quadros do jogo](ajustes-teste/telas-criacao/carrossel-no-jogo.jpg).
- Só Benihime e Senbonzakura podem ser escolhidas; as outras três mostram "Em breve".
- Escolher não custa SP. O aviso diz que trocar será possível mais tarde. Dano fecha a tela e a escolha continua pendente.
- **Diferenças do desenho:** brilho da carta central um pouco mais forte e uma moldura branca no botão com foco do teclado.
- **Não testado:** narrador com som, outras escalas de interface e dois jogadores reais.

## 10. Agulha e fio da Benihime (etapa 4)
- **Desenhado em 26/12.** **Aprovado pelo usuário e programado no mesmo dia**; falta o usuário ver no jogo. [Desenho × jogo](ajustes-teste/agulha/desenho-x-jogo.jpg), [vídeo do jogo](ajustes-teste/agulha/jogo-agulha.mp4). [Prancha](ajustes-teste/agulha/prancha-agulha.jpg), [vídeo antes e depois](ajustes-teste/agulha/previa-agulha.mp4) e [ficha](ajustes-teste/agulha/ficha-agulha.md).
- **Ideia:** um fio só fecha o mundo. Uma ponta está no alto do céu; a outra passa por dentro do olho da agulha e fica na mão da boneca. Ela abre a mão e o céu puxa.
- **Decidido (usuário, 26/12):** o fio continua visível até o céu no fim; os pontos saem a partir do tick 20, em vez do 8 (a cena continua com 80 ticks).
- **No jogo (26/12):** `SewnThread` calcula fio, nó e agulha a cada quadro, sem guardar estado. GameTests 814/814 e regressão 308 (+3).
- **Mudou em relação ao desenho:** um furinho fica no pano onde a agulha estava; as cortinas da chegada são desenhadas depois do fio; a boneca é sempre animada no mundo dela, porque o fio sai dos dedos.
- **Custo** (uma rodada, sem placa de vídeo): cena de 1,59 para 1,48 ms durante o nome; de 1,22 para 1,28 ms em repouso.
- **Não testado:** placa de vídeo real, segundo jogador real, ver de longe (24 blocos).
