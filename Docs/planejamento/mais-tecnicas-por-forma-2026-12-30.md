# Mais de quatro técnicas por forma (proposta, 30/12/2026)

**Pedido do usuário:** poder ter mais de 4 técnicas por transformação, para todas as Zanpakutōs, e não há problema em uma ter mais que outra: manda o que a obra mostrou.
**Estado:** decidido em 30/12, depois de o usuário consultar os amigos: **o jogador escolhe 4 antes da luta** (opção A) e os itens viram **acesso rápido em duas categorias**, vida e energia. Nada programado. Faltam as respostas da seção 6.

## 1. Regra proposta
- **A quantidade vem da obra.** Cada forma tem quantas técnicas os quadros mostrarem, de 4 em diante, sem teto fixo: a barra mostra só as 4 escolhidas.
- **Nada é inventado para encher.** Uma técnica a mais só entra com quadro aberto, capítulo anotado e desenho aprovado.
- **Quem tem mais não fica mais forte por isso.** Reiatsu e recarga continuam sendo o limite; o ganho é variedade. As técnicas novas passam pelos mesmos testes de equilíbrio.
- **Ninguém perde nada.** As quatro de hoje ficam onde estão, com a mesma compra.

## 2. Como usar no combate
**Decidido: A.** Escolher 4 antes da luta. É o que cria montagens diferentes para a mesma Zanpakutō.
Recusadas: segunda fileira (segurar uma tecla) e barra única de 1 a 9 (tira o lugar dos itens).

### Técnicas
- Cada forma (selada, Shikai, Bankai) tem as suas 4 escolhidas, montadas na **tela da Zanpakutō**, que já é parte do B4.
- Trocar é de graça e só fora de luta. Cada técnica guarda a própria recarga: trocar não zera nada.
- Quem não mexer fica com as 4 de hoje, nas mesmas teclas.

### Itens de acesso rápido
- **Hoje:** na postura de combate, 5 a 9 pegam o item da barra e **guardam a espada** (decisão PC-4 de 22/12).
- **Proposta:** dois espaços, em teclas junto do WASD. **X, vida** e **V, energia** (Reiatsu e stamina). Cada um guarda até 3 itens escolhidos pelo jogador. Tocar usa; segurar e girar a roda do mouse troca, o mesmo gesto já decidido para o Kidō.
- 5 a 9 saem da barra de combate, mas continuam pegando o item e guardando a espada, como hoje.
- **A espada não é guardada.** Beber leva o tempo normal do jogo, com o jogador exposto. Não é cura instantânea.
- Bloco, pérola e o resto: sair da postura (C), como já é.
- **O mod não tem nenhum item de cura nem de energia próprio.** A categoria vida pode começar com comida e poções do Minecraft. A de energia precisa de itens novos, que passam pelo estudo da obra.

### Mapa de teclas (31/12, a aprovar)
![Teclas no modo de combate](ajustes-teste/teclas-combate-proposta.jpg)

A ideia do usuário é usar teclas mais acessíveis, contando que quem tem Zanpakutō também usa Kidō e outras técnicas. **Cada arte tem a sua tecla, em vez de todas disputarem a barra:**
- **1 a 4:** o que está na mão. Espada, as 4 escolhidas; punhos (segurar C), as de Hakuda.
- **F:** Kidō, já decidido em 22/12: tocar lança, segurar recita, F + roda escolhe entre 6 preparados. Não gasta espaço da Zanpakutō.
- **Q:** esquiva e Shunpo (pedido do usuário, 31/12). **Alt:** guarda, segurada com o polegar sem tirar os dedos do WASD. **X e V:** vida e energia, uma de cada lado do C.
- **Soltar item:** Q já é travado com a espada sacada, mas fora do modo de combate ainda joga o item no chão, e a esquiva e o Shunpo também funcionam ali. Para a tecla fazer sempre a mesma coisa, soltar passa a **Shift + Q**; pelo inventário continua Q.
- **V** hoje é "retornar um estágio". Passa para **segurar G**, que já troca o estágio. Quem personalizou as teclas mantém a escolha; como o jogo grava as teclas antigas mesmo sem personalizar, a troca precisa da mesma migração usada em 22/12 (PC-10).
- Todas continuam mudáveis nas opções.

## 3. O que muda no código
O número 4 está fixo em cerca de 20 arquivos do jogo, fora os testes: `TechniqueDefinitions`, `TechniqueProgression`, `CharacterData`, `StatusData` (uma recarga por espaço), `TechniqueInput`, `ExecuteTechniqueSlotC2S`, `ProgressionService`, `PriceTable`, `PathModel`, a barra de combate, a ficha e os serviços de cada Zanpakutō. Faz sentido como um bloco só, antes de criar a primeira técnica 5.
- **Save:** a recarga por espaço vira lista; campos antigos continuam lidos. Precisa de teste de save antigo. A escolha das 4 entra no save por Zanpakutō e forma; save sem ela usa as de hoje.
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
2. Junto com a tela da Zanpakutō (B4): a escolha das 4 e o acesso rápido de itens.
3. Itens de energia: estudo da obra, desenho e equilíbrio.
4. Levantar na obra as técnicas de todas as formas, uma Zanpakutō por vez, e o usuário escolhe quais entram.

## 6. O que falta decidir
| | Pergunta | Recomendação |
|---|---|---|
| **MT-1** | Quantas técnicas na barra? | **4**, para a escolha pesar. Mais espaços podem virar prêmio de fim de jogo depois |
| **MT-2** | A espada continua na mão ao usar item? Muda a decisão PC-4 | **Sim**, mantendo o tempo de beber |
| **MT-3** | Beber pode ser interrompido por golpe? | **Sim**, por golpe forte ou atordoamento. Segura a cura infinita entre jogadores |
| **MT-5** | O mapa de teclas acima serve? | **Sim** |
| **MT-4** | Limite de uso por luta? | **Recarga por categoria**, para começar. O número sai do teste de equilíbrio |
