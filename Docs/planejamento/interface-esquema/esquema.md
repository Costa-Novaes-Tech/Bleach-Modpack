# Interface em esquema

**Situação (25/12/2026):** à espera da aprovação do usuário. Nada foi programado. São caixas cinza de propósito: aqui se decide **onde fica cada coisa**. A aparência de cada raça vem depois, com o `bleach-designer`.

Substitui as duas propostas recusadas em 25/12: a [troca de pele](../interface-2026-12-25.md) e os [três conceitos](../interface-conceitos/comparacao.md) em estilo de HQ.

## 1. O que muda e para quem

| Camada | O que é | Quantas versões |
|---|---|---|
| **Estrutura** | Posição de cada quadro, funções, teclas | **Uma só** |
| **Raça** | Moldura, cores, ícones, nome das abas e termos | Uma por raça |
| **Poder** | Só a tela do poder: fundo, cor, emblema e modelo | Uma camada leve por Zanpakutō (e equivalente) |

O HUD **não** muda por Zanpakutō. Só trocam os ícones das quatro técnicas e o nome da forma.

## 2. As raças

| | Shinigami | Quincy | Hollow e Arrancar | Fullbringer |
|---|---|---|---|---|
| Aba do poder | Zanpakutō | Arco espiritual (depois, Schrift) | Máscara e evolução (depois, Resurrección) | Fullbring |
| O menu é | Denreishinki | Registro Quincy | Instinto | O objeto pessoal |
| Estilos na figura | Zanjutsu, Hakuda, Kidō | A definir | A definir | A definir |
| Hoje no código | Completo | Tem poderes; não tem missões | Não existe | Não existe |

Vitalidade, Resistência, Reserva e Controle são iguais para todos. Os três vértices de estilo são de cada raça e serão definidos quando ela for trabalhada (M05). Os nomes desta tabela são propostas. Toda missão do catálogo hoje exige a raça Shinigami: a tela aceita as outras, mas o conteúdo delas ainda precisa ser escrito.

## 3. Telas

| Tela | Imagem | Resumo |
|---|---|---|
| Explorando | `02a` | Missão, distância e aviso de prêmio. Barras só quando mudam |
| Combate | `02b` | Uma faixa embaixo: três barras, quatro técnicas (1–4), Kidō (F), itens (5–9). Nada em volta da mira |
| Missões › História | `03a`, `03b` | Arcos e fillers à direita, linha do tempo no centro, missão escolhida embaixo |
| Missões › Zanpakutō | `03c` | Bloqueada até ter a espada, dizendo o que falta. Depois, a mesma linha do tempo |
| Personagem | `04` | Personagem à esquerda, figura de sete vértices no centro, atributos e SP à direita |
| Zanpakutō | `05` | Formas, técnicas, Maestria e vínculo. A única tela personalizada |
| Conversa | `06` | Caixa de fala com o nome na etiqueta. Serve a espíritos e NPCs |
| Raças | `07` | A mesma estrutura com quatro molduras |

**Abas de Missões:** História · Zanpakutō (ou o poder da raça) · Formação (campanha da raça, STR-08; some enquanto não houver missão) · Ordens (visual do Denreishinki já aprovado).

**Guia:** dicas já vistas e lugares conhecidos (M14-01B e M14-03C). Sem imagem própria nesta rodada.

## 4. Ordem dos arcos na barra

Fillers ficam onde o anime os exibiu, com a etiqueta "anime", e nunca bloqueiam a história.

| Ordem | Arco | Tipo | Temporada do anime |
|---|---|---|---|
| 1 | Shinigami Substituto | Principal | 1 |
| 2 | Resgate na Soul Society | Principal | 2 e 3 |
| ◇ | Bount | Filler | 4 e 5 |
| 3 | Chegada dos Arrancar | Principal | 6 |
| 4 | Hueco Mundo | Principal | 7, 8 e 10 |
| ◇ | Capitão Amagai | Filler | 9, no meio do Hueco Mundo |
| 5 | Batalha por Karakura (e o passado dos Visored) | Principal | 11, 12 e 14 |
| ◇ | Zanpakutōs rebeldes | Filler | 13, no meio de Karakura |
| ◇ | Exército Invasor do Gotei 13 | Filler | 15 |
| 6 | Agente Perdido | Principal | 16 |
| 7 | Guerra Sangrenta dos Mil Anos | Principal, com três partes (eras M07 a M09) | Série de 2022 a 2026 |

Fonte: [lista de episódios de Bleach](https://en.wikipedia.org/wiki/List_of_Bleach_episodes). Só os arcos 1 e 2 têm missões hoje. Arco ainda não liberado continua como "???" no jogo (M14-05A); nas imagens os nomes aparecem para dar para conferir a ordem.

## 5. Ramos da linha do tempo

- **Ramo da principal** (linha cheia, abre e fecha): missões que acontecem ao mesmo tempo. O jogador escolhe a ordem e precisa fazer todas. Exemplo: Ikkaku, Yumichika e Jirōbō, hoje em fila no catálogo.
- **Ramo secundário** (tracejado, losango): opcional. Exemplo: Don Kanonji, que o M13 já põe entre Grand Fisher e a isca Quincy. A missão ainda não existe.

## 6. Decisões anteriores que este esquema muda

| Antes | Agora |
|---|---|
| M14-05A: arcos à esquerda e missão à direita | Arcos à direita e missão embaixo da linha |
| M14-01C: ficha e caminho juntos | Personagem (atributos) e Zanpakutō (formas e técnicas) em abas separadas |
| Compra de atributo na hora do clique | O jogador distribui, vê a figura prevista e confirma |
| Ikkaku, Yumichika e Jirōbō em fila | Ramo aberto, em qualquer ordem |

Continuam valendo: HUD adaptativo, teclas da postura, recompensa recebida no diário, dificuldade de missão, acessibilidade e o "???" do nome da espada.

## 7. Depois da aprovação

1. Desenho do Shinigami em cima deste esquema, para aprovação.
2. Base comum: componentes, abas, linha do tempo e figura.
3. Conversa primeiro, porque o B4 precisa dela. Depois Personagem, Missões, Zanpakutō e HUD.
4. Ramo da principal: dados do catálogo e migração leniente com GameTest, para quem já está no meio da fila.
5. Quincy, quando o trabalho do João Pedro estiver conciliado. As outras raças, quando existirem.
