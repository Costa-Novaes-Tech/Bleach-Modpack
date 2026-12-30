# Mais de quatro técnicas por forma (proposta, 30/12/2026)

**Pedido do usuário:** poder ter mais de 4 técnicas por transformação, para todas as Zanpakutōs, e não há problema em uma ter mais que outra: manda o que a obra mostrou.
**Estado:** ideia aceita como direção; o jeito de usar (seção 2) espera a resposta dele. Nada programado.

## 1. Regra proposta
- **A quantidade vem da obra.** Cada forma tem quantas técnicas os quadros mostrarem, de 4 até 8.
- **Nada é inventado para encher.** Uma técnica a mais só entra com quadro aberto, capítulo anotado e desenho aprovado.
- **Quem tem mais não fica mais forte por isso.** Reiatsu e recarga continuam sendo o limite; o ganho é variedade. As técnicas novas passam pelos mesmos testes de equilíbrio.
- **Ninguém perde nada.** As quatro de hoje ficam onde estão, com a mesma compra.

## 2. Como usar no combate
| | Como funciona | A favor | Contra |
|---|---|---|---|
| **A. Escolher 4** | O jogador monta a barra na tela da Zanpakutō | Tela de combate igual à de hoje | Dono de 8 usa só 4 na luta |
| **B. Segunda fileira (recomendada)** | Segurar uma tecla mostra as técnicas 5 a 8 nas mesmas teclas 1 a 4 | Todas à mão; quem tem só 4 não vê diferença | Uma tecla a mais para aprender |
| **C. Barra maior** | Teclas 5 a 8 também viram técnica | Direto | Tira o lugar dos itens, que ficam de 5 a 9 |

Com a B, a tela da Zanpakutō (B4) também deixa trocar a ordem, para cada um pôr as preferidas na primeira fileira.

## 3. O que muda no código
O número 4 está fixo em cerca de 20 arquivos do jogo, fora os testes: `TechniqueDefinitions`, `TechniqueProgression`, `CharacterData`, `StatusData` (uma recarga por espaço), `TechniqueInput`, `ExecuteTechniqueSlotC2S`, `ProgressionService`, `PriceTable`, `PathModel`, a barra de combate, a ficha e os serviços de cada Zanpakutō. Faz sentido como um bloco só, antes de criar a primeira técnica 5.
- **Save:** a recarga por espaço vira lista; campos antigos continuam lidos. Precisa de teste de save antigo.
- **Compra:** hoje a Mastery abre os espaços com 0, 20, 40 e 60. Para 5 a 8, sugestão: 70, 80, 90 e 100.
- **SP:** mais técnicas são mais gasto. Os preços e o total de SP do arco precisam ser refeitos (`sistema-sp-2026-12-26.md`).
- **Quincy e Hakuda** usam a mesma barra e ganham o mesmo recurso.

## 4. Candidatas para o estudo
**De memória, a confirmar nos quadros antes de qualquer desenho.**
- **Benihime, Shikai:** Kirisaki, Kamisori, Tsuppane.
- **Hyōrinmaru, Bankai:** Guncho Tsurara, Hyōryū Senbi, Zekkū, Zanhyō Ningyō.
- **Ryūjin, Shikai e Bankai:** Taimatsu, Ennetsu Jigoku; os lados que faltam do Zanka no Tachi.
- **Senbonzakura, Nozarashi:** o que os quadros mostrarem. Podem continuar com 4.

## 5. Ordem sugerida
1. Terminar as três seladas que faltam, com 4 cada.
2. Fazer a base da segunda fileira.
3. Levantar na obra as técnicas de todas as formas, uma Zanpakutō por vez, e o usuário escolhe quais entram.
