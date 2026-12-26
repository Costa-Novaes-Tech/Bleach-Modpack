# Roteiro de teste no jogo

Atualizado em 25/12/2026. Os comandos abaixo foram executados num servidor de teste e aceitos. O resultado visual se confere jogando.

Crie um mundo **Criativo**, ou com trapaças ligadas, e confirme o personagem Shinigami antes de usar os comandos. A tecla T abre o chat.

## Teclas

| Tecla | O que faz | Tecla | O que faz |
|---|---|---|---|
| J | Missões | C | Saca e guarda a espada |
| K | Personagem | 1 a 4 | Técnicas, com a espada sacada |
| R | Segurar: carregar a transformação | X | Guarda |
| G | Troca a forma escolhida | Alt esquerdo (Option) | Esquiva, ou Shunpo |
| V | Volta uma forma | M | Meditar (Jinzen) |
| Z | Roda de transformações | Y | Acompanhar ordem |

## Preparo

- `/bleachdev kit shinigami senbonzakura` (ou `benihime`, `ryujin_jakka`, `hyorinmaru`, `nozarashi`, `asauchi`)
- `/bleachdev kit quincy` e `/bleachdev progress vollstandig`
- `/bleachdev cheats all` tira custo e recarga; `/bleachdev cheats off` volta ao normal
- `/bleachdev reset combat` destrava o combate; `/bleachdev status` mostra o personagem
- `/bleachdev progress shunpo`; `/bleachdev progress points 5000`
- `/bleachdev appearance edit @s` abre o editor de aparência

## Tela de Missões (J)

1. Complete da 1 à 10: `/bleachdev quest complete "shinigami_substitute:1"`, trocando o número.
2. Complete da 1 à 3: `/bleachdev quest complete "shinigami_soul_society:1"`, trocando o número. O ramo de Ikkaku, Yumichika e Jirōbō abre.

## Denreishinki, ordens e isca

Exigem a missão `shinigami_substitute:1` concluída.

- `/give @s bleachmod:denreishinki` e `/give @s bleachmod:hollow_lure`
- `/bleachdev order here purification` (ou `plus_rescue`, `pack`, `fleeing`); `/bleachdev order clear`
- `/bleachdev lure start`, depois `/bleachdev lure menos`

## Chefes

- `/summon bleachmod:story_shrieker ~ ~ ~8`
- `/summon bleachmod:story_grand_fisher ~ ~ ~8`
- `/summon bleachmod:story_menos ~ ~ ~20`
- `/summon bleachmod:story_renji_karakura ~ ~ ~8`
- `/summon bleachmod:story_orihime_brother ~ ~ ~8`

## Espíritos e Mundos Interiores

Entre com a espada selada.

- `/bleachdev innerworld scene arrival`, depois `scene name` e `scene trees` (Senbonzakura)
- `/bleachdev innerworld leave` antes de trocar de mundo
- `/bleachdev innerworld scene benihime arrival`, depois `scene benihime name` e `scene benihime close`
- `/bleachdev spirit summon senbonzakura` (ou `benihime`); `/bleachdev spirit pose attack` (ou `name`, `reach`); `/bleachdev spirit clear`

## Conversa e missões das Zanpakutōs

1. `/bleachdev kit shinigami senbonzakura`
2. `/bleachdev innerworld questline on` (vale até fechar o mundo)
3. `/bleachdev innerworld enter senbonzakura`
4. Clique com o botão direito no espírito.
5. `/bleachdev innerworld leave`. A missão 2 aparece em J, aba Zanpakutō. As lutas dela só contam na Sobrevivência, com a espada selada.
