# Curva de poder: proposta no papel (26/12/2026)

**Estado:** proposta, aguardando o usuário. **Nada foi programado.** Responde ao pedido de 26/12: "podemos fazer tudo evoluir mais [...] os personagens de Bleach são absurdos, mexem com conceito das coisas [...] no início para o meio não é assim, mas depois, com as Bankais". A [primeira proposta](balanceamento-proposta-2026-12-26.md) continua valendo como base (dano relativo entre técnicas, energia, Kidō e inimigos do primeiro arco). Este documento troca o crescimento e a vida dos chefes da Soul Society em diante.

![Prancha](ajustes-teste/balanceamento/prancha-curva-de-poder.jpg)

## Por que hoje não cresce
Tudo é somado: atributo +10% do valor inicial, Shikai +20%, Bankai +50%. No nível 17, com Bankai, o golpe vai de 6 para 19. Um Menos ainda levaria 22 golpes.

## Três camadas
**1. O número cresce.** A força do atributo no nível n vira `1 + 0,1n + 0,008n²` (hoje é `1 + 0,1n`), e a forma multiplica o total. Do nível 0 ao 2 o resultado é quase igual ao de hoje, e nenhum nível fica pior. A Bankai começa num valor e sobe com a Mastery.

| Opção | Shikai | Bankai, início até Mastery 100 | Golpe no fim | Chefe final |
|---|---|---|---|---|
| A. Contida | ×1,5 | ×3 a ×5 | 150 | 26.000 |
| **B. Forte (recomendada)** | ×2 | ×6 a ×10 | 301 | 52.000 |
| C. Literal da obra | ×2 | ×10 a ×20 | 601 | 100.000 |

**Correção de 26/12:** a primeira versão multiplicava por 1,10 a cada nível, sem limite. Quem pusesse todo o SP num só atributo terminaria com ×316 de dano. A fórmula nova chega aos mesmos números no caminho esperado, e o teto por arco ([sistema de SP](sistema-sp-2026-12-26.md)) segura o especialista em ×13,6.

Por que B: na C, quem ainda não tem Bankai não participa das lutas do fim, e perder a forma no meio da luta é derrota certa. Vida do chefe calculada para lutas de cerca de 1 min 50 s na Soul Society e 2 min 30 s da Bankai em diante, jogando sozinho.

**2. A diferença de Reiatsu pesa.** Compara o poder espiritual dos dois lados. Muito mais forte: derruba o fraco num golpe. Muito mais fraco: a lâmina não corta. Forças parecidas: nada muda. Segue o M05, seção 35 ("diferenças muito grandes de poder espiritual podem produzir efeitos reais") e não vira dano em área grátis. Chefe de história nunca fica impossível: a missão ajusta o limite. O ponto exato em que a diferença conta fica para a ficha.

**3. Cada Bankai quebra uma regra do jogo.** É aqui que entra o "mexer com conceito". Ideias iniciais, **sem estudo de quadros ainda**: Ryūjin, o que a lâmina toca vira cinza e não se recupera; Hyōrinmaru, congela também técnicas e recargas; Senbonzakura, fecha o duelo; Benihime, refaz o que foi desfeito, até um golpe fatal; Nozarashi, corta técnica, projétil e escudo. Cada uma passa pelo `bleach-designer` e pela aprovação do usuário. Contra chefe, a regra tem limite próprio, para não acabar a luta num botão.

## O que muda na parte técnica
- O Minecraft limita a vida a 1.024. Isso corrige o que a primeira proposta dizia: dá para passar disso, aumentando o limite dentro do próprio mod. Precisa de teste com save, rede e barra de vida.
- Vida do jogador cresce pela mesma regra (nível 17: 54 → 100). A Bankai também precisa proteger, não só bater; o valor sai na ficha.
- Criaturas comuns do Minecraft passam a cair num golpe no meio do jogo. É esperado.
- Luta entre jogadores precisa de regra própria antes de valer com esses números.

## Obra: o que foi lido e o que falta ver
- **Lido em fontes secundárias, quadro não visto:** a Yoruichi diz que a Bankai aumenta o poder de 5 a 10 vezes ([SKDESU](https://skdesu.com/en/meaning-bankai-shikai-bleach/), [Fiction Horizon](https://fictionhorizon.com/strongest-bankai-in-bleach/)). **Capítulo não encontrado.**
- **Lido em resumo do capítulo 105, quadro não visto:** quando duas forças espirituais se chocam, a mais fraca se fere; por isso a lâmina do Ichigo não corta o Zaraki ([resumo](https://daddyjim.ai/bleach/manga-chapter/105-Spring-Spring-Meets-the-Tiger), [Bleach Wiki](https://bleach.fandom.com/wiki/reiatsu)).
- Antes de programar as camadas 2 e 3, ver os quadros.

## Decisões do usuário
1. O salto da Bankai: A, B ou C. **Revisto em 26/12:** o usuário perguntou quem jogaria sem Bankai no fim, e a objeção à C estava errada: no fim, todos têm. O problema real fica nos arcos 5 a 8, porque a Bankai da Ryūjin abre no arco 7 e as da Benihime e da Nozarashi no 9. **Recomendação nova: C, com a compensação já decidida na Z-D8** (valores de partida):
   - Shikai dessas espadas: ×2 na Soul Society, ×5 no arco 5 e até ×8 no arco 8. Rende cerca de metade da Bankai do amigo (×10 a ×17). Na B sem compensação, renderia um terço ou menos.
   - Quando a Bankai delas abre, já entra forte (perto de ×16 no arco 9), para continuar sendo um salto, e vai até ×20 como as outras.
2. A diferença de Reiatsu valer nos dois sentidos.
3. Cada Bankai ter uma regra que só ela quebra.
