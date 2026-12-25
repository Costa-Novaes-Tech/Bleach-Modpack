# Conceito C: O mundo

**Situação:** proposta em maquete, à espera da decisão do usuário. Nada foi programado.

## A ideia em três frases
1. Não há janela: tudo o que você precisa saber está preso a você, à sua espada ou a quem fala com você por uma **fita espiritual (reiraku)**.
2. A sua vida é a sua fita vermelha em volta da cintura, o seu Reiatsu aperta as bordas da visão e as quatro técnicas são quatro lâminas em volta da mira.
3. Um gesto só para agir, **puxar a fita** (aceitar, comprar, rastrear), e uma regra só para ler: **quem olha, lê**.

## Mapa: momento e peça
| Momento | Peça | Imagem |
|---|---|---|
| Explorando | Borboleta do inferno voa à frente; "Fale com Rukia — 42 m" só ao olhar para ela. A fita vermelha da Rukia sobe de onde ela está | `c-1` |
| Prêmio a receber | A borboleta pousa na sua mão, com contorno dourado | `c-1` |
| Ordem de Hollow | O Denreishinki vibra no cinto com o tempo. Fumaça escura e fita branca vêm do lado do Hollow | `c-1` |
| Vida | Largura da fita vermelha. Encolhe das pontas para o centro; o pedaço perdido fica branco e se solta | `c-2`, `c-2b` |
| Reiatsu | Altura da pressão nas duas bordas, com marcas em 25, 50 e 75%. A cor é a da sua espada; seco, fica cinza | `c-2`, `c-2b` |
| Fôlego | Linha branca fina sob a fita. Só aparece quando gasta | `c-2b` |
| Itens 5 a 9 e Kidō (F) | Cinco objetos amarrados em um cordão entre as mãos; esfera sobre o punho esquerdo | `c-2` |
| Liberação | As pétalas da lâmina viram as lâminas das técnicas; no Bankai, viram aço | `c-3`, vídeo |
| Depois da luta | "+PE" e Maestria escritos junto à mão, e a fita entra na espada | só descrito |
| Diário (J) | Denreishinki aberto na mão, com o texto. A história é uma fita com uma borboleta por missão | `c-4` |
| Ficha (K) | O mundo interior, com as três formas no chão e caixas brancas ao pé de cada uma. Virar o rosto mostra os atributos | `c-5`, `c-5b` |
| NPC e espírito | O rosto enche a tela, e a fala é escrita na parte larga de uma fita branca | `c-6` |

**Estados da técnica, sempre com forma além da cor:**
- pronta: lâmina inteira e clara;
- em recarga: cresce da base, com uma linha e os segundos;
- sem Reiatsu: escura e trincada;
- bloqueada: caixa branca fechada;
- dá para comprar: caixa aberta com a fita vermelha saindo.

## O número exato
A maquete não esconde número de quem precisa dele. São três caminhos:
- **agachar parado** por meio segundo escreve vida, Reiatsu, nome e custo das técnicas nos próprios objetos (`c-2b`);
- **opção "números sempre visíveis"**, na acessibilidade, que deixa os valores fixos;
- na ficha e no diário, os números já estão escritos ao lado de cada coisa.

## Como se navega
- **J** ergue o aparelho. A roda anda pela fita, E rastreia, R recebe, T abre as Ordens. O mundo segue andando.
- **K** leva ao mundo interior. O mouse aponta, segurar E puxa a fita e compra. A e D viram para Kidō e Atributos. O corpo fica onde estava: levar dano tira você de lá na hora.
- **Conversa:** E continua; segurar E pega a borboleta e aceita; Q recusa. A borboleta aceita é a mesma que depois guia e que volta com o prêmio.
- Esc sempre fecha.

## Fontes vistas (quadro aberto, não resumo)
| Peça | Mangá | Anime |
|---|---|---|
| Fita, e a vermelha como a do Shinigami | caps. 8 e 35 | eps. 4 e 11 |
| Caixa branca com a fita e a espada dentro | cap. 63 | ep. 19 |
| Borboleta do inferno | não encontrei quadro de perto | eps. 48 e 64 |
| Denreishinki | caps. 2 e 38 | eps. 2, 8, 128 e 132 |
| Pressão espiritual | caps. 102, 104, 113 e 162 | eps. 35, 36, 39 e 226 |
| Mundo interior e Jinzen | caps. 229 e 408 | eps. 138 e 302 |
| Anéis de luz e lâminas do Bankai | não abri para este conceito | ep. 240 |

**Jogos vistos em captura da Steam:** Dead Space (vida nas costas, sem barra), Journey (o recurso é o cachecol), Firewatch (mapa e rádio na mão), Hollow Knight (vaso de alma), Hellblade, Metro Exodus e Signalis.

**Diferenças para a obra, lado a lado:**
- **Forma:** na obra a caixa não tem tampa com dobradiça; aqui tem, para "aberta" se ler de longe. As lâminas das técnicas são invenção, inspirada na curva das fitas do cap. 35.
- **Cor:** o Reiatsu rosa segue a Senbonzakura do mod, não um quadro de pressão espiritual. O contorno claro da borboleta existe só para ela aparecer no escuro.
- **Material:** a seda tem três tons chapados, no grão do Minecraft.
- **Tamanho:** a borboleta está maior do que na obra, para guiar a distância. O aparelho segue o visual já aprovado, mais largo que o do ep. 128.
- **Uso:** fita como barra de vida e fala escrita em fita são leituras nossas, não regra da obra.

## Custo e risco no Forge 1.20.1
| Parte | Técnica | Custo | Risco |
|---|---|---|---|
| Fita, lâminas, pressão | camada de HUD (`IGuiOverlay`), malha 2D por código e textura pequena | médio | baixo: não depende de shader |
| Fita e chama em 3ª pessoa | camada no jogador, com a mesma malha em 3D | médio | médio: ordem de desenho com shaderpack |
| Borboleta que guia | entidade só do cliente, presa ao alvo rastreado | baixo | médio: não pode entrar em parede |
| Diário | tela transparente com fita e botões | médio | baixo |
| Conversa | câmera e modelo grande no primeiro plano | médio | médio: modelos de NPC variados |
| **Ficha** | cena desenhada no cliente, sem mudar de dimensão | **alto** | **alto**: cada Zanpakutō precisa de um mundo |

- **Teto sugerido para o HUD de luta:** até 0,4 ms por quadro, cerca de 3 mil vértices, nenhuma leitura de tela. É meta, ainda não medida.
- **Zanpakutō sem mundo pronto:** água escura, céu vazio e as três formas. Senbonzakura e Benihime já têm o seu.
- **Tela pequena (427x240):** as lâminas ficam em 70% do tamanho e os itens somem até serem usados. No ultrawide, tudo fica dentro do 16:9 central e só a pressão vai até a borda.
- **Movimento reduzido:** fita parada, pressão sem subir, sem tremor, troca de forma em corte simples.
- **Clarão:** o golpe escurece as bordas em vermelho, sem branco na tela inteira.
- **Critérios de aceite em imagem:** as cinco formas de estado distintas em cinza, a 480x270; vida e Reiatsu lidos com erro de até 10%; nada a menos de 60 pontos da mira.

## O que perde para as outras duas ideias
Comparação com as ideias do briefing, sem ter aberto o trabalho das outras duas.
- **Para A (a espada):** informação mais espalhada. Lá, um objeto só responde tudo; aqui o olho aprende três lugares.
- **Para B (a página):** menos impacto gráfico e menos personalidade nos menus parados.
- **Para as duas:** a ficha é a mais cara, porque cresce com cada Zanpakutō. Comparar muitos valores de uma vez também é mais lento.

## Nota sincera nos quatro testes
| Teste | Nota | Por quê |
|---|---|---|
| Esqueleto | 9 | Nenhuma forma repete a tela atual nem a recusada (`c-7`). O aparelho do diário ainda é um retângulo com texto |
| Um segundo | 8 | Vida, Reiatsu e técnica pronta se leem a 1/4 do tamanho, na neve e no escuro. Falta provar em movimento, com vários inimigos e shader |
| A obra | 8 | Quase toda peça aponta para um quadro. O cordão dos itens e as lâminas das técnicas são invenção |
| A troca | 9 | Fita vermelha, caixa branca, borboleta e Denreishinki só fazem sentido em Bleach. A pressão na borda, sozinha, serviria a outro anime |

## Perguntas para o usuário
1. Agachar parado por meio segundo para ver os números serve, ou prefere outra tecla?
2. A vida do inimigo pode aparecer na fita branca dele? Isso muda a informação que o jogo dá, por isso ficou fora.
