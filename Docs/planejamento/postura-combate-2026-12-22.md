# Postura de combate e Combat Hotbar: sistema, controles e visual (22/12/2026)

**`DECIDIDO` em 22/12/2026:** o usuário aprovou o pacote inteiro, PC-1 a PC-16, todos na opção A (seção 7). A implementação segue a seção 8; o andamento está na seção 5 da [revisão consolidada](revisao-consolidada-2026-12-18.md).

**Ponto de partida, já `DECIDIDO`:** M14-01A opção D e REV-CMB-01 (a postura liga pelo gesto; teclas 1–4 por postura e forma; hotbar trocada só visualmente; Kidō com tecla própria), M06-01D, G e H, M06-07HD a HF (empunhar e embainhar), M06-08F (a empunhadura orienta o golpe básico), M07-C06 (forma independente da interface), M14-02A a D e M14-03A.

**Em uma frase:** a espada na mão é a postura. A tecla **C** saca e guarda (segurar ergue os punhos), **1–4** são as técnicas da forma, **F** é o Kidō e **5–9** continuam pegando itens.

**Protótipos** (em [`postura-combate/`](postura-combate/)):

| Arquivo | O que mostra |
|---|---|
| `01-hotbar-fora-x-postura.png` | Hotbar comum e a barra em forma selada, Shikai e Bankai |
| `02-estados-dos-slots.png` | Os dez estados de um slot e quatro recusas |
| `03-transicao-de-forma.png` | A troca dos slots ao liberar, em seis quadros |
| `04-hakuda.png` | Postura de Hakuda em 1ª e 3ª pessoa |
| `05-kido-tecla-e-roda.png` | Tocar, segurar, escolher na roda e o slot F ao longo do tempo |
| `06-terceira-pessoa.png` | Embainhada, sacando, sacada, Hakuda, Kidō e lâmina nas costas |
| `07-mapa-de-teclas.png` | Teclado antes e depois |

Os fundos e as poses de terceira pessoa foram renderizados no cliente real do mod, numa cópia descartável fora do repositório. A barra, os ícones e os efeitos do Kidō foram desenhados por cima: mostram a intenção, não a arte final. O HUD das capturas está em inglês porque o cliente abriu nesse idioma.

---

## 1. O que a obra mostra

"Confiança": **fonte** = achado em resumo público nesta sessão; **memória** = lembrança, conferir no mangá antes de virar texto do jogo. A Bleach Wiki recusou a leitura direta, então nenhum capítulo foi conferido.

| Elemento | O que a obra mostra | Confiança | Como usamos |
|---|---|---|---|
| Zanpakutō selada | Katana comum, na bainha, presa à cintura | memória | Bainha e cabo na cintura; já existe no mod |
| Zangetsu do Ichigo | Fica sempre em Shikai e não volta a ser uma katana comum. Sem bainha: um pano enrola a lâmina, carregada nas costas, e se solta na luta | fonte (fãs; as fontes divergem em detalhes) | Lâmina liberada grande vai nas costas. Já existe para a Nozarashi e serve de base |
| Sacar | Mão no cabo, saque curto; o gesto é o sinal de que a luta começou | memória | O gesto liga a postura |
| Shikai | Chamada com o nome e o comando; a espada muda de forma | memória | Os 4 slots e a cor da barra trocam |
| Bankai | Muda a arma e, muitas vezes, a roupa e o cenário. Tensa Zangetsu fica menor, com uma corrente curta no cabo | fonte (Zangetsu); memória (geral) | A barra troca depois da cinemática, com o nome da Bankai |
| Hakuda | Luta corporal; a Onmitsukidō é a referência. **Ikkotsu** é um soco único devastador | fonte | Postura própria; Ikkotsu é candidato ao slot 1 |
| Shunkō | Junta Hakuda e Kidō; é o ponto mais alto do Hakuda | fonte | Técnica-ápice futura (frente A4), nunca parte do mínimo |
| Kidō: numeração | Feitiços de 1 a 99; número maior é mais forte e mais difícil. Hadō ataca; Bakudō prende, defende, rastreia e sela | fonte | Categoria e número aparecem na roda. O número não vira requisito matemático (M06-07KI-D) |
| Encantamento | Recitar libera a força completa. **Eishōhaki** (sem recitar) é mais rápido, mas dificulta tirar todo o poder | fonte (glossário da wiki) | Tocar = Eishōhaki; segurar = recitar |
| Quanto se perde | Aizen lança o Hadō 90 sem recitar e comenta que saiu com um terço da força | fonte secundária | Referência para calibrar, não valor decidido |
| Kidō e a espada | Lança-se com a mão livre, sem largar a espada | memória | A mão secundária faz o gesto; a postura não muda |

**Adaptação nossa:** barra, slots, teclas, roda, anel, cores por forma e os itens nas teclas 5–9. Os versos do encantamento serão originais.

## 2. Concorrência

| Mod | Como resolve | O que copiar | O que superar |
|---|---|---|---|
| **Epic Fight** (GPL-3.0-or-later) | Tecla R alterna modo de combate e de mineração; dá para configurar itens que puxam cada modo | O item na mão decide o modo | A tecla de modo. Existem addons só para automatizar essa troca |
| **Better Combat** (já usamos) | Combo por arma, sem modo nem barra | O combo do ataque básico | Não tem técnicas, recarga nem Hakuda |
| **Mine Mine no Mi** (One Piece) | Alt esquerdo alterna entre a hotbar comum e a de habilidades, usadas pelos números; várias barras | Números para habilidades, hotbar separada, tecla mostrada no slot | O jogador arrasta tudo à mão, e a barra não muda com a transformação |
| **JujutsuCraft** | A técnica é escolhida em ciclo, uma a uma. O addon JJCK existe para dar tecla e recarga próprias a cada uma | A lição: nada de ciclo no meio da luta | Aqui cada técnica tem tecla direta e recarga própria |
| **Kimetsu no Yaiba** (guia da 1.16.5) | R troca de respiração, botão direito usa | — | O mesmo ciclo |
| **BleachCraft: Thousand-Year Block War** (descontinuado) | R troca o Kidō, V usa, J troca de modo | Kidō com tecla própria | Três teclas e nenhuma diferença entre recitar e omitir |
| **Iron's Spells** | Feitiços instantâneos, longos e contínuos; barra, roda e teclas rápidas | Os três tipos (iguais aos do M14-02A) e a roda | A roda e o lançamento usam teclas diferentes |

Não foram achadas as teclas atuais de BleachCraft: Rebirth, dos mods de Naruto 1.20.1 nem de KimetsuCraft. Nenhum mod foi jogado nesta sessão: a comparação vem das páginas e dos guias.

**Onde passamos à frente:**
1. **O combate liga pelo gesto**, sem tecla de modo e sem arrumar barra.
2. **A liberação troca o kit diante do jogador**, com animação. Nenhum concorrente lido faz isso.
3. **Nenhuma recusa muda:** o slot mostra o estado antes, e a recusa diz o motivo e o que fazer.
4. **Recitar é uma escolha de luta**, com risco e força proporcionais, na mesma tecla.
5. **Comida e poção continuam a uma tecla**, nos números 5–9.
6. **O adversário lê a postura:** espada na cintura, sacada, punhos erguidos ou mãos recitando.

### Bibliotecas

**Nenhuma dependência nova.** GeckoLib, playerAnimator (MIT) e Better Combat já cobrem tudo.

| Candidata | Licença | Por que não |
|---|---|---|
| Epic Fight | GPL-3.0-or-later, compatível | Troca o sistema de combate inteiro e bate de frente com o Better Combat e com as animações prontas |
| Spell Engine | GPL-3.0-only, compatível | O que falta (tecla, anel e roda) é pequeno; traria um segundo sistema de feitiços |
| Iron's Spells, Mine Mine no Mi | Todos os direitos reservados | Só referência de ideia; não copiar código nem arte |

O Modrinth lista o Better Combat como "todos os direitos reservados". Conferido em 22/12/2026: ele é só dependência externa no `build.gradle`, sem jarJar, e não vai embutido no nosso jar.

## 3. O que o código tem hoje

| Peça | Situação | Efeito neste bloco |
|---|---|---|
| Espada visível | `ZanpakutoCarry` calcula ausente, embainhada, mão principal ou secundária; `SyncHelper.appearance` envia a quem está perto | A base do multiplayer existe |
| Saque e bainha | `ZanpakutoDraw` (8 ticks), `ZanpakutoMotion` e `ZanpakutoSheathLayer` (cintura; Nozarashi nas costas) | Falta som e pose parada |
| Técnicas | `ExecuteTechniqueSlotC2S(slot, frente, lado)` → `TechniqueService` ou `QuincyTechniqueService`. O kit vem da forma ativa no servidor | O pacote não muda; só a tecla |
| Requisito | `TechniqueProgression.authorize` já exige a Zanpakutō na mão principal | A postura não cria regra nova para a espada |
| **Recusas mudas** | `TechniqueProgression.java:37`, `:38`, `:44`, `:46` e `:47` recusam sem mensagem: animação ou técnica em curso, esquiva ou guarda, arma fora da mão, forma travada, slot sem técnica | Contraria a R1 do M14; corrigir aqui |
| **Tecla engolida** | `StatusData.allowAction` ignora sem aviso outra ação em menos de 4 ticks, e a esquiva usa a mesma janela | Fila curta (PC-14) |
| Recusas espalhadas | Umas vão para a barra de ação, outras para o chat (`sendFeedback`) | Um canal só |
| Recarga | O servidor envia as quatro a cada 4 ticks (`techniqueHud`) e a mantém ao trocar de forma | O cliente interpola entre envios |
| Continuações | `FLORAL_BLOOM` e `IKKA`; rede e escudo da Benihime em `benihimeHud` | Viram o estado "continuação" ou "em uso" |
| HUD | `ZanpakutoHud` e `QuincyHud`: painel à direita com 188 px e até três linhas por técnica | Sai da tela de luta (PC-11) |
| Better Combat | Cinco espadas com combo; a Nozarashi fica de fora (`BetterCombatCompat.pilot`). `WeaponRegistry.getAttributes` lê atributos do NBT do item, e o mod traz soco (`fist.json`) | É o que permite socar com a espada embainhada |
| Hakuda | Só o atributo: aumenta o dano com a **mão vazia** | Nenhuma técnica existe |
| Kidō | Só o atributo, sem uso | Nenhum feitiço existe. A Benihime selada já usa Byakurai, Rikujōkōrō e Senju Kōten Taihō como slots 2–4 |
| Quincy | Slots 1 e 2 exigem o arco; **Hirenkyaku (3) e Sprenger (4) funcionam sem ele** | Tirar H/N/B/C sem cuidado apagaria os dois (PC-15) |
| Nomes das teclas | "Técnica H: Ignição", "Técnica N: Rajada curta"… | Textos errados para as outras Zanpakutōs; trocar |

**Como interceptar as teclas sem mover itens** (conferido no jar do Forge 47.4.10):
- O Forge entrega o aperto a **todas** as teclas iguais cujo contexto (`IKeyConflictContext`) está ativo. Dois contextos resolvem: `EM_POSTURA` para as nossas e `FORA_DA_POSTURA` para as hotbar 1–4, trocar de mão e soltar do vanilla.
- As teclas da hotbar usam por padrão o contexto universal, que conflita com tudo. Trocar o contexto delas também evita o aviso vermelho em Controles.
- `FORA_DA_POSTURA` precisa valer com qualquer tela aberta: o inventário usa 1–9 para mover itens.
- `InputEvent.MouseScrollingEvent` é cancelável. `VanillaGuiOverlay.HOTBAR` se esconde pelo mesmo evento que já esconde os corações.

## 4. Mapa de teclas

| Tecla | Hoje | Em postura | Fora da postura |
|---|---|---|---|
| **1–4** | Itens | **Técnicas** da postura e da forma | Itens |
| **5–9** | Itens | Pegam o item e guardam a espada | Itens |
| **C** | Técnica 4 | Tocar: guardar. Segurar 0,25 s: punhos | Tocar: sacar. Segurar: punhos |
| **F** | Trocar de mão | **Kidō** | Trocar de mão |
| **Q** | Soltar item | Travada para a Zanpakutō sacada | Soltar item |
| **Roda do mouse** | Trocar item | Em luta: travada. Sem luta: troca o item e guarda. Com F: escolhe o Kidō | Trocar item |
| **H, N, B** | Técnicas 1–3 | Livres | Livres |
| Alt, X, R, G, V, Z, K, J, Y, M | Esquiva, guarda, carregar, trocar forma, descer, roda, ficha, diário, ordem, Jinzen | Sem mudança | Sem mudança |

O M14 prevê "segurar G" para liberar ou selar. Isso uniria G, R e V, mas mexe no preparo do M07 e **fica fora deste bloco**.

## 5. Proposta

### 5.1. As posturas

| Postura | Condição (servidor) | 1–4 | Ataque básico |
|---|---|---|---|
| **Nenhuma** | Qualquer outro caso | Hotbar comum | Vanilla |
| **Zanjutsu** | Zanpakutō vinculada na mão principal e não embainhada | Técnicas da forma ativa | Combo atual |
| **Hakuda** | Punhos erguidos por C | Técnicas de Hakuda | Socos em combo |
| **Quincy** | Arco na mão principal | Técnicas Quincy | Arco |

- O servidor calcula a postura; o cliente só mostra. Para a espada, é o próprio estado de `ZanpakutoCarry`.
- **Postura não é estado de combate** (M06-01B): sacar não inicia luta, e apanhar não saca a espada sozinho.
- **Guardar não sela.** Shikai e Bankai continuam ativas e gastando Energia (M07-C06); o medalhão da forma fica visível fora da postura enquanto durar.
- Asauchi: a barra aparece compacta, só com o medalhão e a frase "Treine para ouvir o nome dela".
- Zanpakutō na mão secundária não é postura. Com F travada em postura, ninguém cai nesse caso sem querer.

### 5.2. Entrar, sair e trocar de item

| Situação | O que acontece |
|---|---|
| Tocar C com a espada na hotbar | Seleciona o slot dela e saca (0,4 s). O slot anterior fica guardado para a volta |
| Tocar C com a espada só na mochila | "Coloque a Zanpakutō na barra de itens." Nada se move sozinho |
| Selecionar a espada por número ou roda | Saca também. A barra só aparece após 4 ticks no slot, para não piscar ao passar por ele |
| Sacar pela tecla 1–4 | O número precisa ser solto antes de valer como técnica, para um toque não virar golpe |
| Tocar C sacada | Guarda e volta ao item anterior |
| Apertar 5–9 | Guarda e pega o item na hora. C volta à espada |
| Girar a roda | Em luta, travada, com aviso na primeira vez. Fora de luta, troca o item e guarda |
| Guardar no meio de uma técnica | Vale o M06-11Y: preparo cancelável cancela; fase comprometida termina; custo e recarga ficam |
| Abrir inventário ou baú | A postura continua; as teclas voltam ao normal dentro da tela |
| Perder a espada, trocar de Zanpakutō, espectador | Sai na hora |
| Morte, saída do jogo, mudança de dimensão | Hakuda se desfaz (M06-11U). Zanjutsu depende só do item na mão |
| Nadar, planar, montar | A postura continua; a pose do corpo pausa |

### 5.3. A barra

Quatro slots de 28 px no centro, medalhão da forma à esquerda, F à direita e os itens 5–9 menores no fim. A cor segue os medalhões que já existem: azul (selada), carmim (Shikai), roxo (Bankai), âmbar (Hakuda) e ciano (Kidō).

- **Nomes:** aparecem por 3 s ao sacar e ao trocar de forma, e depois só os ícones. Uma opção mantém os nomes sempre.
- **Fome, ar e armadura** continuam onde estão. Só a hotbar e a barra de experiência dão lugar à nossa. Os protótipos não mostram a fome.
- **Telas estreitas:** abaixo de 400 px de interface, os itens 5–9 encolhem para ícones sem moldura; abaixo de 340 px, somem, e as teclas continuam valendo.
- **Fundo próprio** atrás da barra, para ler com shaders. Escala do HUD conforme o M14-03A.

### 5.4. Estados do slot

| Estado | Sinal além da cor | Ao apertar |
|---|---|---|
| Pronta | Ícone cheio; brilho curto quando a recarga acaba | Executa |
| Em recarga | Cortina e segundos | "Em recarga: 3 s." |
| Sem Energia | Barra fina com quanto do custo já existe | "Reiatsu insuficiente: faltam 12." |
| Em uso | Halo e tempo restante | O que a técnica definir (desligar, detonar) |
| Continuação | Moldura dourada e tempo | Faz a segunda parte |
| Ocupado | Três pontos | "Solte a guarda (X) para usar.", "Termine a esquiva." |
| Comprar | Losango com + | "Compre na ficha (K): 160 PE." |
| Trancada | Cadeado | "Requer 60 de maestria nesta forma." |
| Sem técnica | Traço | "Esta forma não tem técnica no 3." |
| Recusada | Treme 2 px por 0,2 s, moldura vermelha, som seco | O motivo numa linha, 1,5 s, acima da barra |

- Prioridade quando há mais de um: sem técnica, trancada, comprar, continuação, em uso, recarga, sem Energia, ocupado, pronta.
- A mesma recusa não repete texto nem som em menos de 0,5 s. Nada vai para o chat.
- O servidor responde com um pacote novo, `TechniqueResultS2C(slot, motivo, valor)`. O cliente nunca nega sozinho: ele mostra o estado e manda o pedido.

### 5.5. A troca ao liberar a forma

0,6 s, um slot a cada 0,1 s, da esquerda para a direita, com um risco de luz e um estalo por slot. No fim, o nome da Shikai ou da Bankai e das técnicas.

- As cinemáticas já escondem o HUD. A animação **começa quando ele volta**, então nunca é perdida nem atrasa a cena.
- A animação é só visual: a técnica vale assim que o servidor confirma a forma.
- Selar faz o caminho inverso, sem brilho. Se a forma cair por falta de Energia, os slots apagam juntos e aparece o motivo.
- Slot em recarga já vira com a cortina, porque a recarga por número não zera.
- "Reduzir movimento" troca tudo com um esmaecer de 0,15 s.

### 5.6. Hakuda

**Hoje não existe técnica de Hakuda.** O mínimo deste bloco:
1. Segurar C guarda a espada e ergue os punhos, com pose em 1ª e 3ª pessoa.
2. Ataque básico com combo de socos do Better Combat, escalando com o atributo Hakuda.
3. Barra âmbar com quatro slots "sem técnica" e a dica "Técnicas de Hakuda são ensinadas por mestres".

**Onde fica a espada:** no próprio slot, marcada como embainhada (NBT no item, escrito pelo servidor). A mão aparece vazia, a bainha aparece na cintura, e o item não dá dano de espada. Assim, erguer os punhos funciona mesmo com a hotbar cheia, sem mover nada. Sem Zanpakutō, usa um slot vazio ou avisa "Deixe um espaço vazio na barra de itens". A marca é limpa ao entrar no mundo, ao soltar o item e ao guardá-lo em baú.

O dano de Hakuda passa a olhar a postura, além da mão vazia. A mão vazia comum continua como está.

**Candidatos para a ficha, sem aprovação:** Ikkotsu, chute giratório, projeção e Shunkō como técnica-ápice. O orçamento de SP coloca as técnicas de Hakuda da era 02 em diante.

### 5.7. Kidō

| Gesto em F | Resultado |
|---|---|
| Tocar (menos de 0,2 s) | Lança o feitiço selecionado sem encantamento: rápido e mais fraco |
| Segurar | Recita. O anel enche, o verso aparece e os outros veem. **Soltar antes lança com a força que juntou** (carga, M14-02A) |
| Segurar e girar a roda do mouse | Abre a roda de seis. A recitação para, sem custo; soltar só seleciona |
| Guardar (X) ou esquivar (Alt) | Cancela a carga e cumpre a recuperação (M06-08K) |

- Dano não interrompe a recitação; controle interrompe (M06-02S).
- **Nem todo Kidō recita** (M06-07KI-N). Cada ficha declara: imediato, com recitação ou contínuo (Kaidō). Num feitiço imediato, tocar e segurar fazem o mesmo.
- O gesto é da mão secundária; com a espada sacada, ela continua na mão. O `05` mostra as mãos livres.
- Com um só feitiço não há roda.

**O que entra já:** a tecla registrada, o espaço do slot F na barra e a resposta "Você ainda não conhece nenhum Kidō". Sem feitiço, o slot **não aparece**. **O que espera:** feitiços, roda, recitação, tela de preparo, preços e aprendizado.

### 5.8. Remapeamento, compatibilidade e acessibilidade

- As teclas 1–4, C e F são remapeáveis, uma a uma. "Erguer os punhos" existe também como tecla separada, sem valor padrão. O HUD sempre mostra a tecla real.
- **Migração:** IDs novos (`key.bleachmod.combat_slot_1` a `_4`). Quem nunca mudou H/N/B/C passa para 1–4. Quem personalizou mantém a escolha: o mod lê o `options.txt` uma vez, antes de o jogo o regravar sem as linhas antigas. Na primeira entrada, uma dica diz "Suas técnicas agora ficam em 1–4 com a espada na mão".
- Nenhum save muda: técnicas, compras e recargas são as mesmas.
- "Apertar uma vez em vez de segurar" (M14-03A) vale para C e F. Em F, o primeiro toque começa a recitar e o segundo lança.
- Legenda para os sons de sacar, guardar e recusa.

### 5.9. Multiplayer

| O que os outros veem | Como |
|---|---|
| Embainhada, sacando, sacada | Já existe |
| Punhos erguidos | Campo próprio `posture` no pacote de aparência; `carryState` continua de 0 a 3 |
| Guarda baixa com a espada | Pose do playerAnimator abaixo do combo (2000) e da guarda (3000); some ao atacar ou correr |
| Recitação | Mãos juntas, anel e luz. Vem com os feitiços |
| Som de sacar e guardar | Posicional, 16 blocos |

Slots, recarga e preparo de Kidō são só do dono. A chamada do nome ao liberar (M14-02D) continua no M15.

### 5.10. Outras raças

A mesma tecla C faz o gesto de cada uma, então o jogador aprende uma vez só.

| Raça | Gesto | 1–4 | Quando |
|---|---|---|---|
| Quincy | Arco na mão | As quatro atuais; na Vollständig, as avançadas | **Já**, porque as teclas antigas saem |
| Hollow | C entra na postura de caça: corpo baixo, garras à frente | Técnicas da forma | Com a raça jogável |
| Arrancar | C saca a espada; segurar ergue os punhos | Kit da Resurrección | Com a raça |
| Fullbringer | C ativa o objeto | Técnicas do objeto | Com a raça |

Quando Blut existir, sair da postura Quincy o desliga e dissipa o arco (M06-09L/Q).

## 6. O que revisa algo `DECIDIDO`

| Regra | O que muda | Onde |
|---|---|---|
| M14-01A: "segurar um pouco mais abre uma roda" | Segurar já recita, então o mesmo gesto teria dois sentidos. A roda passa a abrir com F + roda do mouse | PC-8 |
| M06-01E: hotbar substituída "visual e funcionalmente" | 5–9 continuam pegando itens em postura. O inventário segue intacto | PC-4 |
| M06-01E/F originais: nove slots de técnica | Já revisado pelo REV-CMB-01; nada novo | — |
| M06-08F e M06-07HE: espada guardada = golpe corporal | Mantido. Só fica explícito que mão vazia comum não é postura de Hakuda | PC-2 |

O resto detalha pontos que o M14-01A deixou abertos: gesto e tecla dos punhos (PC-2), tecla do Kidō (PC-7), quantos Kidō cabem na roda (PC-8) e postura do Hollow (PC-16).

## 7. Decisões

**`DECIDIDO` em 22/12/2026:** PC-1 a PC-16, opção **A** em todas ("Aprovar o pacote"). A PC-4 e a PC-8 revisam regras anteriores (seção 6), registradas no M06 como REV-CMB-02 e no M14-01A.

| # | Decisão | Opções | `DECIDIDO` |
|---|---|---|---|
| **PC-1** | Como se saca | A. Espada na mão = sacada; C é o atalho de sacar e guardar · B. Só com C: a espada selecionada fica embainhada até o gesto · C. Só selecionando o item | **A**: aproveita o que já existe e os outros já veem |
| **PC-2** | Gesto dos punhos | A. Segurar C · B. Tecla própria · C. Socar com a mão vazia | **A**: a opção C entraria em postura ao quebrar bloco com a mão |
| **PC-3** | Onde fica a espada em Hakuda | A. No próprio slot, embainhada · B. Pula para um slot vazio; sem vazio, recusa · C. Mão virtual fora da hotbar | **A**: funciona com a hotbar cheia. A opção C arrisca gravar item no lugar errado |
| **PC-4** | Teclas 5–9 em postura | A. Pegam o item e guardam a espada, com ícones pequenos na barra · B. Mortas · C. Usam o item sem guardar | **A**: comida e poção a uma tecla. Revisa parte do M06-01E |
| **PC-5** | Roda do mouse e Q | A. Roda travada só em luta; Q nunca solta a espada sacada · B. Roda sempre travada · C. Tudo como no vanilla | **A**: evita perder a espada na luta sem atrapalhar a exploração |
| **PC-6** | Hakuda agora | A. Postura, pose e combo de socos, com slots vazios · B. O mesmo e mais Ikkotsu · C. Adiar a postura | **A**: a técnica precisa de ficha, mestre e preço, previstos da era 02 em diante |
| **PC-7** | Tecla do Kidō | A. F, só em postura · B. V, mudando "descer" de lugar · C. Botão lateral do mouse | **A**: alcance fácil, e trocar de mão com a espada sacada só atrapalha |
| **PC-8** | Recitar, escolher e tamanho da roda | A. Segurar recita; F + roda do mouse escolhe; 6 feitiços · B. Segurar abre a roda, e recitar vira outra tecla · C. Roda de 4 ou de 8 | **A**: um gesto, um sentido. Seis ainda se lê de relance. Revisa um detalhe do M14-01A |
| **PC-9** | O que do Kidō entra já | A. Tecla, lugar na barra e resposta; slot escondido · B. Nada · C. Um primeiro feitiço (Byakurai) | **A**: fixa a tecla sem mostrar um botão morto |
| **PC-10** | H, N, B e C | A. IDs novos com migração de quem personalizou · B. Manter as duas formas por uma versão · C. Trocar sem migrar | **A**: na opção B, a tecla C teria duas funções |
| **PC-11** | Painel de técnicas à direita | A. Sai da tela; custos e Maestria ficam na ficha (K) e os nomes aparecem por 3 s · B. Vira opção · C. Fica junto com a barra | **A**, com opção para religar |
| **PC-12** | Ícones das técnicas | A. Desenhar um por técnica (16×16), com número como reserva quando faltar · B. Só o nome | **A**: o jogador lê a barra sem tirar o olho da luta. São cerca de 60 ícones |
| **PC-13** | Pose e som | A. Guarda baixa parada, pose de Hakuda e sons de sacar, guardar e recusa · B. Só Hakuda · C. Nada agora | **A**: hoje a espada sacada parece uma tocha (`06`) |
| **PC-14** | Fila curta de comando | A. Guarda o último aperto por 6 ticks e executa quando liberar · B. Sem fila | **A**: técnica apertada no fim da recarga ou da esquiva sai, em vez de sumir |
| **PC-15** | Quincy neste bloco | A. Mesma barra com o arco na mão; Hirenkyaku e Sprenger passam a exigir a postura · B. Os dois seguem sem arco, por teclas próprias · C. Quincy fica em H/N/B/C | **A**: uma regra só. O Hirenkyaku volta a ser livre quando a mobilidade racial for para Alt (M06-01G) |
| **PC-16** | Postura de caça do Hollow | A. A mesma tecla C · B. Sempre em postura · C. Tecla própria | **A**: na opção B, o Hollow nunca teria a hotbar comum |

## 8. Plano de implementação

**Base comum (um subagente, primeiro).** Compila e passa nos testes sozinha.

| Arquivo | Conteúdo |
|---|---|
| `common/posture/CombatPosture`, `PostureService` | Enum, cálculo no servidor, punhos, limpeza por morte, saída e dimensão |
| `common/posture/SheathedWeapon` | Marca de embainhada no item e retirada dos atributos de dano |
| `common/technique/TechniqueRefusal` | Motivos; `authorize` passa a devolver o motivo |
| `common/network/c2s/PostureC2S`, `s2c/TechniqueResultS2C`, `NetworkHandler` | Pedido de gesto e resposta |
| `CharacterData`, `ZanpakutoCarry`, `StatusData` | Postura sincronizada em campo próprio e fila de 6 ticks |
| `client/posture/ClientPosture` | Postura atual, lida pelas três fatias |
| `lang/pt_br.json`, `en_us.json` | Todos os textos, para as fatias não disputarem o arquivo |

**Fatias paralelas** (cada uma só nos seus arquivos):

| Fatia | Arquivos | Entrega |
|---|---|---|
| 1. Entrada | `client/input/ModKeybinds`, `PostureKeyContext`, `PostureInput`, `KeyMigration`; `ClientForgeEvents`; registro em `BleachClient` | 1–4, C, F, 5–9, roda, Q, migração |
| 2. Barra | `client/hud/posture/*` (`CombatBarHud`, `SlotState`, `FormTransition`); `ZanpakutoHud`, `QuincyHud`, `ReiatsuHud`; `gui_layouts/combat_bar.json` | Barra, estados, transição, recusa |
| 3. Corpo e som | `client/model/PosturePose`, `ZanpakutoSheathLayer`, `ZanpakutoMotion`; `player_animation/*`; sons | Poses, mão vazia, sons |
| 4. Hakuda e servidor | `BetterCombatCompat`, `mixin/BetterCombatRegistryMixin`, `CombatEvents`, serviços de técnica (motivo da recusa) | Combo de socos, dano, recusas unificadas |
| 5. Ícones | `textures/gui/technique/<identidade>/<id>.png` e o script que os gera | Cerca de 60 ícones |

Duas fatias não podem tocar em `BleachClient`: a 1 registra também o overlay da 2, com a classe criada vazia na base.

**GameTests novos** (`PostureGameTests`, `TechniqueRefusalGameTests`, `KeyMigrationGameTests`):
- a postura segue o item na mão e sai com troca, morte, dimensão e espectador;
- sacar, guardar e erguer os punhos deixam os 41 espaços do inventário idênticos, salvo a marca;
- a marca é limpa ao entrar, ao soltar e em baú; save antigo sem a marca abre igual;
- punhos com espada no slot não dão dano de espada e escalam com Hakuda;
- guardar não sela a forma nem para o gasto de Energia;
- trocar de forma mantém a recarga por slot;
- cada recusa devolve um motivo, e nenhum caminho de `authorize` fica mudo;
- a fila executa uma vez só, expira em 6 ticks e não fura custo nem recarga;
- a postura vai e volta no pacote; valor desconhecido vira nenhuma;
- a migração cobre padrão, personalizado, arquivo sem as linhas e arquivo ilegível (lógica pura, sem cliente);
- a regra de estado do slot (prioridade da 5.4) é função pura e testada caso a caso.

Os testes atuais `CarryGameTests`, `BetterCombatGameTests`, `TechniqueDefinitionGameTests` e `CombatStateGameTests` passam sem mudança.

**Captura:** `xvfb-run -a ./gradlew runClient -PpostureQa=true`, em `run/posture-qa`, repetindo os sete protótipos: exploração, três formas, cada estado, transição quadro a quadro, Hakuda, F sem feitiço, terceira pessoa, tela a 1280×720 e a 854×480. No primeiro uso da pasta é preciso `onboardAccessibility:false` no `options.txt`; sem isso o cliente para na tela de acessibilidade.

**Só dá para conferir jogando:** o tempo de segurar C e tocar F, a troca com latência real, e o que dois jogadores veem um do outro.

### 8.1. O que ficou diferente na implementação

| Ponto | Como ficou |
|---|---|
| PC-15 no servidor | Um GameTest antigo exige que Hirenkyaku e Sprenger funcionem sem o arco. A regra do servidor não mudou; quem exige o arco são as teclas 1–4, que só valem em postura |
| Combo de socos | Só com a Zanpakutō na hotbar, embainhada no slot. Sem ela, os punhos sobem e o soco é o do Minecraft |
| Efeitos ligados à espada | Erguer os punhos encerra Ignição e campos ativos, como já acontecia ao trocar de item. A forma continua |
| Segurar C em Hakuda | Abaixa os punhos com a espada sacada; tocar C volta ao item anterior |
| Barra desligada (`COMBAT_BAR`) | Tudo volta ao Minecraft: 1–4, F e Q são os originais, e as técnicas só saem por teclas remapeadas |
| Asauchi | Medalhão, a frase e os itens 5–9 |
| Mensagens de sucesso | Saíram do chat e da barra de ação; o estado "em uso" cobre o tapa-olho e a Sede de Batalha |

## 9. Riscos

| Risco | Cuidado |
|---|---|
| A espada na mão captura 1–4 durante a exploração | 5–9, C e a roda saem na hora; dica na primeira vez. É o ponto a testar primeiro com jogadores |
| A marca de embainhada ficar presa no item | Limpeza em três pontos, com GameTest |
| Mods do pack que leem 1–9 ou F direto, sem passar pelas teclas do Minecraft | Testar com o modpack completo; opção para desligar a troca da hotbar |
| O Better Combat mudar a leitura do NBT | A versão está fixada em 1.9.0 |
| A pose brigar com combo, guarda ou cinemática | Prioridade abaixo de todas e saída ao atacar |
| Quincy perder Hirenkyaku sem arco | PC-15, com aviso na primeira vez |

## 10. O que não entra

- Feitiços de Kidō, roda, recitação, aprendizado e preços.
- Técnicas de Hakuda, Shunkō e Proficiências.
- Unir G, R e V em "segurar G".
- Mudança de dano, custo ou recarga das técnicas atuais. Também fica para a ficha do Kidō decidir se Byakurai e os outros continuam nos slots da Benihime.
- Posturas de Hollow, Arrancar e Fullbringer; Blut.
- Cinemáticas novas, chamada de nome e painel de grupo (M15).
- Animação nova de ataque da Nozarashi no Better Combat.

## Fontes

- Obra: [Glossário](https://bleach.fandom.com/wiki/Glossary), [Kidō](https://bleach.fandom.com/wiki/Kid%C5%8D), [Ikkotsu](https://bleach.fandom.com/wiki/Ikkotsu) e [Shunkō](https://bleach.fandom.com/wiki/Shunko) na Bleach Wiki (só trechos de busca); [TV Tropes](https://www.tvtropes.org/pmwiki/pmwiki.php/Bleach/TropesCToD) e [Sportskeeda](https://sportskeeda.com/anime/10-strongest-kido-spells-bleach-ranked) sobre o Hadō 90; [Zangetsu em daddyjim.ai](https://daddyjim.ai/bleach/character/Zangetsu) e na [Moegirl](https://zh.moegirl.org.cn/%E6%96%A9%E6%9C%88(BLEACH))
- Mods: [Epic Fight, controles](https://epicfight-docs.readthedocs.io/Misc/Gameplay/) e [página](https://modrinth.com/mod/epic-fight); [Mine Mine no Mi, guia](https://www.minecraft-guides.com/mod/mine-mine-no-mi/) e [0.9.2](https://modrinth.com/mod/mine-mine-no-mi/version/0.9.2); [JJCK](https://www.curseforge.com/minecraft/mc-mods/jjck-jujutsu-cursed-keys); [Iron's Spells, guia](https://www.minecraft-guides.com/mod/irons-spells-and-spellbooks/wiki/spell-casting/); [BleachCraft TYBW](https://www.curseforge.com/minecraft/mc-mods/bleachcraft-thousand-year-block-war) (teclas por trecho de busca; a página lida não as mostra mais); [Demon Slayer 1.16.5](https://www.sportskeeda.com/minecraft/demon-slayer-mod-minecraft-everything-need-know)
- Licenças: campo `license` da API do Modrinth, lido em 22/12/2026
- Código: classes citadas na seção 3; Forge 47.4.10 e Better Combat 1.9.0 conferidos nos jars usados pelo projeto
