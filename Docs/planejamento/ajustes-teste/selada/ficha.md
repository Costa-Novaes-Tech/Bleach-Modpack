# Emblema do círculo com a espada selada

Arte própria, 38x38 px, fundo transparente, contorno de 1 px, luz do alto à esquerda. Gerador: `hud_selada.py`, que usa as funções de `hud_emblemas.py`.
**[M]** mangá (versão colorida), **[A]** anime. Todas as fontes da tabela foram abertas; o que só foi lido está marcado como **lido**.

## A ideia (opção A, recomendada)
Cada espada mostra **a peça que só ela tem**. Tudo em aço, com uma luz pequena na cor da espada: o espírito dormindo no corte da lâmina. A Asauchi não tem nome, então não tem luz. A luz é nossa, não vem da obra.
Só duas das cinco têm guarda que identifica sozinha. Nas outras três vale o objeto selado de verdade.

| Emblema | O que é | Fonte vista | Luz | O que mudou da obra |
|---|---|---|---|---|
| **Senbonzakura** | Guarda retangular vazada, como janela de quatro vidros, com a espada atrás | [M] 116, 301 e 379 | `#DE669C` | Guarda de frente com a espada na diagonal: a vista é nossa, o quadro mostra em perspectiva. Aço como no mangá; "bronze" é **lido** na wiki |
| **Benihime** | Bengala de cabo curvo, com um palmo de lâmina saindo. Não tem guarda | [M] 16 e 64; [A] 19 | `#C81E3C` | Aço no lugar do marrom ([M]) e do bege ([A]). A faixa vermelha é nossa. No 64 o gancho abre para o outro lado |
| **Ryūjin Jakka** | O cajado comprido se abrindo no topo, com o cabo roxo da espada saindo. É assim que a obra mostra que o cajado esconde a espada | [M] 154 e 337 (cajado inteiro), 155 (a madeira se abre); [A] 55 | `#E0702A` | Madeira acinzentada; haste mais curta. A brasa na boca é nossa: nos quadros não há fogo, só madeira se soltando |
| **Hyōrinmaru** | Guarda em estrela de quatro pontas, com a espada atrás | [M] 101, 131 e 316; [A] filme 2 | `#46A0DC` | Aço no lugar do bronze. Os vazados são do filme; no mangá são sulcos |
| **Nozarashi** | A espada de fio lascado, guarda esfiapada e cabo enfaixado, antes do nome | [M] 104; [A] 39 | `#D4AE2A` | Mais curta e com lascas maiores, para aparecerem em 38 px |
| **Asauchi: ainda sem Zanpakutō escolhida** | Katana simples, inteira, com guarda fina de lado. É o primeiro emblema que o jogador vê | [A] 376 | nenhuma | Mais curta e larga. Lâmina inteira, para não virar a Nozarashi |
| **Quincy, fora do Vollständig** | A cruz de cinco pontas com o anel, sem asas, em prata clara, **com as chamas azuis do painel** | [M] 242; [A] 164 e 269 | `#4CC8FF` | Uma ponta para cima, como em [A] 164 e no emblema já aprovado; no 242 ela pende com uma para baixo |

A Hyōrinmaru ganhou uma progressão boa: a estrela da guarda selada é a mesma que fica no centro do cristal na Shikai.

## Variações pedidas (`variacoes.jpg`)
- **Ryūjin Jakka:** 1, cajado inteiro; 2, na mão dele, do 337; **3, a madeira se abre (recomendada)**. A 1 é fiel, mas no tamanho do jogo vira um palito. Na 2, a mão chama mais atenção que o cajado; na obra ela não é enfaixada.
- **Asauchi:** **1, katana inteira (recomendada)**; 2, na bainha; 3, de perto. A 2 perde a lâmina e fica confusa pequena; a 3 parece facão. A bainha vem de espadas de outros personagens ([A] 128 e 315): não encontrei a da Asauchi.

## Opção B, para comparar
- **B1, a Shikai apagada.** A favor: nenhuma arte nova. Contra: entrega a Shikai antes da hora e quase some no fundo escuro. Não recomendo.
- **B2, a flor da divisão do portador** (prancha das divisões, vista). A favor: é da obra e bonita. Contra: a flor da 6ª tem cinco pétalas e parece a Shikai da Senbonzakura; o jogador pode ser de outra divisão; não fala da espada. Fica melhor em uma tela de divisão.
- **Benihime, 2ª opção: o pé da bengala** (`opcao_benihime_pe_da_bengala.png`, [M] 53), com a caveira na chama. É o único objeto que a obra mostra redondo e de frente. Ficou de reserva porque caveira em HUD parece aviso de morte, e a marca lembra o distintivo do Ichigo.
- Guarda sozinha, sem a espada (`opcao_*_so_guarda.png`): a da Senbonzakura vira uma janela comum.

## Chamas e aro: aço apagado
- **Azul de hoje:** forte demais para "selada". Fica só com o Quincy fora do Vollständig: desenha-se o painel e a cruz, sem as camadas 2 e 3.
- **Só tingir `status_release.png` com `#A9B7C8`:** o miolo branco das chamas é do painel e continua branco. Fica prateado e mais claro que a Shikai.
- **Recomendado:** textura nova `status_sealed.png` (112x118, entregue), que cobre também o miolo e o aro. Miolo `#A9B7C8`, borda `#6A7A90`. Não precisa de tinta.

## Montagem
1. Painel. 2. `status_sealed` em (0,0). 3. `status_orb_mark` tingido com `#74818F`, em (42,32). 4. Emblema em (49,39), sem tingir. 5. Carga da transformação, se houver, **por cima** do emblema: a energia sobe e cobre a espada.
- Sem vidro: os reflexos azuis dele destoam do aço. Se houver carga, o vidro entra como hoje.
- Arquivos: `textures/gui/hud/status_sealed.png`, `textures/gui/hud/emblem/<id>_sealed.png` e `emblem/quincy_base.png`; código em `ReleaseMark` e `ReiatsuHud.orb`.
- Ao liberar, o emblema da Shikai entra com a animação que já existe. Ao selar, troca direta, sem animação.
- **Custo:** 3 imagens por quadro com a espada selada, o mesmo da Shikai menos o vidro. Sem partículas nem clarão.
- **Aceite:** captura dos sete casos, de dia e de noite; nenhum branco puro no círculo nem nas chamas; emblema inteiro dentro do aro; selada, Shikai e Bankai lado a lado, com a selada sempre a mais apagada.

## Pontos fracos
- Em 1260x792 a janela da Senbonzakura e as lascas da Nozarashi ficam miúdas; sobram silhueta e luz.
- O cajado aberto pode lembrar um cetro de magia para quem não conhece o Yamamoto; o cabo roxo só se nota de perto.
- No Quincy, o azul do painel fica perto do azul do Vollständig. O que separa os dois são as asas, o anel e as chamas extras.

## Não encontrei
- A guarda da Nozarashi vista de frente. No 104 ela aparece de lado, como um feixe esfiapado. Por isso o emblema é a espada.
- A guarda da Asauchi de frente, e um quadro do mangá com ela em forma de espada.
- O capítulo 130 mostra uma espada comum, com guarda, na cintura do Urahara (a galeria a chama de Zanpakutō dele). Só há vista de lado; não usei.

## Dúvida
Shinigami sem Zanpakutō escolhida mostra a Asauchi (decidido). Falta decidir as outras raças que não têm espada nem cruz. Sugestão: círculo de aço vazio.
