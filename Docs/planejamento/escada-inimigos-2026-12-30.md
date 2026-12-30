# Escada de inimigos das ordens: proposta (30/12/2026)

**Estado:** a força das ordens por arco foi decidida pelo usuário em 30/12 e está no jogo. A troca de inimigos por classe é ideia do usuário; a **escada da seção 2 e o Gillian da seção 5 foram aprovados em 30/12** ("Aprovo escada e Gillian"). O Gillian está no jogo, a testar jogando.

> "As ordens acompanham o arco, mas uma coisa legal que pensei é que os inimigos podem mudar quando fizer sentido, a gente ter os hollows inicialmente e o estágio da raça deles ir subindo e lá para frente dos arcos podemos até incluir quincys e da mesma forma, começando da classe mais baixa até as mais altas."

## 1. O que já entrou (30/12)
- Inimigo de ordem usa a força do **arco que o dono da ordem alcançou**, nunca os atributos dele. A base é a tabela de inimigo comum da [curva de poder](curva-de-poder-2026-12-26.md).
- O arco 1 fica como estava. Do arco 2 em diante, o Bruto recebe o valor cheio da tabela; o Ágil e o Voador mantêm a mesma proporção de hoje (30% e 70% da vida do Bruto).
- A dificuldade (Fácil, Normal, Difícil) continua por cima. A isca não mudou.

## 2. Escada aprovada
| Arco | Aparece sempre | Aparece às vezes | Raro |
|---|---|---|---|
| 1 Substituto | Hollow comum | Bando de Hollows | nenhum |
| 2 Soul Society | Hollow comum, mais forte | Bando maior | **Gillian** |
| 3 Máscara Rompida | Bando de Hollows | Gillian | **Adjuchas**; Arrancar batedor, sozinho ou em dupla |
| 4 Hueco Mundo | Adjuchas | Gillian guiado por um Adjuchas | **Números** |
| 5 Karakura | Números | Adjuchas com bando | **Vasto Lorde** |
| 6 Agente Perdido | Adjuchas | Arrancar sem dono | Vasto Lorde |
| 7 Guerra de Sangue | **Soldat**, em patrulha | Arrancar capturado, a serviço dos Quincys | Soldat de elite |
| 8 A Separação | Pelotão de Soldat | Soldat de elite | **Caçadores** (Jagdarmee) |
| 9 Queda dos Três Mundos | Soldat de elite | Caçadores | Vasto Lorde solto na confusão |
| 10 Pós-guerra | mistura de tudo | Caçadores que restaram | Vasto Lorde |

**Regras**
1. **O novo não apaga o antigo na hora.** Num arco novo, cerca de 60% das ordens trazem o inimigo da vez, 30% o do arco anterior e 10% o raro.
2. **Hollow comum sozinho sai das ordens no arco 4.** Depois disso só aparece em bando, puxado por algo maior. Um Hollow de rua com 1.000 de vida não faria sentido.
3. **Classe nova luta diferente**, não só bate mais (M09, seção 5: "elite" precisa aparecer no comportamento).
4. **Personagem com nome não vira ordem.** Espada e Sternritter são chefes da história.
5. **Vasto Lorde é acontecimento:** no máximo um por arco, com aviso, e dá para recusar. A obra diz que são pouquíssimos.
6. **Quincy jogador:** hoje só Shinigami recebe ordem. Quando outras raças tiverem as delas, cada uma terá a própria tabela.

## 3. Base na obra
Lido em fonte secundária, **sem quadro visto e sem capítulo conferido** (a Bleach Wiki recusou o acesso):
- Gillian é a fusão de muitos Hollows, gigante e sem mente; Adjuchas nasce do Gillian que desenvolve personalidade, menor e com forma de animal; Vasto Lorde é quase humano, e são muito poucos ([Wikipedia, List of Hollows in Bleach](https://en.wikipedia.org/wiki/List_of_Hollows_in_Bleach)).
- Os Arrancar aparecem primeiro como batedores em Karakura, de um em um ou em dupla; os Números começam no 11 (mesma página).
- Arrancar capturados viram soldados dos Quincys (mesma página e [resumo do capítulo 486](https://daddyjim.ai/bleach/manga-chapter/486-The-Crimson-Cremation)).
- Soldat é a tropa comum, mascarada e com espada; a Jagdarmee caça Arrancar e tem grupos numerados; os Sternritter são a elite com letra ([TV Tropes](https://tvtropes.org/pmwiki/pmwiki.php/Characters/BleachSternrittersBM), [Bleach Wiki, trecho de busca](https://bleach.fandom.com/wiki/Wandenreich)).
- **Não encontrei** posto com nome entre Soldat e Sternritter. "Soldat de elite" é adaptação nossa.

## 4. O que existe e o que falta criar
| Inimigo | Situação | Precisa antes de programar |
|---|---|---|
| Hollow (bruto, ágil, voador) | pronto | nada |
| Gillian | **no jogo como ordem desde 30/12** | nada |
| Adjuchas | não existe | estudo dos quadros, 2 ou 3 formas de animal, aprovação |
| Arrancar comum e Números | não existe | estudo, máscara quebrada e espada, aprovação |
| Vasto Lorde | não existe | estudo, aprovação |
| Soldat, elite e Caçadores | não existe | estudo, aprovação; pode reaproveitar as flechas do Quincy jogador |

**Ordem de produção:** o Gillian já entrou. O Adjuchas vem depois e os demais acompanham a produção do arco de cada um, porque hoje só o arco 1 dá para jogar e o 2 está em preparação.

**Técnica:** os modelos de ordem (`data/bleachmod/orders/*.json`) já aceitam arco mínimo, arco máximo, peso e qualquer criatura. Trocar o inimigo por arco é quase só dado; o trabalho está em criar cada criatura.

## 5. Gillian como ordem (aprovado e no jogo)
| | Valor |
|---|---|
| Vida | 600, cerca de 30 s de luta (o Hollow comum do arco tem 73, e o chefe, 2.200) |
| Dano | os golpes que ele já tem: pisão 10, cero 14 |
| Chance | 1 em cada 10 ordens, com aviso na oferta |
| SP | 40 de base, o mesmo teto das ordens de hoje |
| Limite | um por dia do jogo; não aparece em lugar fechado |

**Como ficou na programação**

![O aviso, o diário, a chegada e a luta](ajustes-teste/gillian-no-jogo.jpg)

- A oferta mostra o nome "Gillian" e o aviso "Perigo: é um Menos Grande"; no diário, a classe aparece como "Gillian · perigo". Dá para dispensar, como qualquer ordem.
- Aparece do arco 2 ao 4. A vida acompanha o arco na mesma proporção (600, 822 e 1.151). No arco 3 a escada pede que ele fique mais frequente; isso será ajustado quando houver Adjuchas para ocupar o lugar de raro.
- Só é sorteado onde há espaço aberto para os 9 blocos de altura. Sem espaço, vem uma ordem comum e a cota do dia não é gasta.
- Paga também 2 fragmentos de máscara, como a matilha.
- Um inimigo raro novo é um arquivo em `data/bleachmod/orders` com `foe` (nome no aviso) e `dailyLimit` (quantas por dia), mais o nome no arquivo de idioma.
- **Para testar em qualquer arco** (personagem Shinigami com a primeira missão feita, em campo aberto): `/bleachdev order here gillian`. Para ver só o aviso, `/bleachdev order offer gillian`.

## 6. Decisões do usuário (30/12: aprovadas)
1. A escada da seção 2 e as regras dela.
2. O Gillian como ordem rara do arco 2, com os números da seção 5.
