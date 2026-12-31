# Mais de quatro técnicas por forma (proposta, 30/12/2026)

**Pedido do usuário:** poder ter mais de 4 técnicas por transformação, para todas as Zanpakutōs, e não há problema em uma ter mais que outra: manda o que a obra mostrou.
**Estado:** **fechado por enquanto pelo usuário em 31/12**: 5 espaços na barra, montados pelo jogador antes da luta, com Kidō incluído; itens de vida e energia em X e V; mapa de teclas da seção 2. Os outros membros da equipe ainda não responderam ao mapa: se alguém discordar, reabrir. Nada programado.
**Completado em 31/12:** o levantamento da obra foi feito e deu [19 técnicas novas](mapa-da-obra-2026-12-31.md). Elas se liberam pela [árvore de técnicas](arvore-de-tecnicas-2026-12-31.md), aprovada no mesmo dia. **Nada do que existe sai:** o que é novo soma, o que é antigo melhora.

## 1. Regra proposta
- **A quantidade vem da obra.** Cada forma tem quantas técnicas os quadros mostrarem, de 4 em diante, sem teto fixo: a barra mostra só as escolhidas.
- **Nada é inventado para encher.** Uma técnica a mais só entra com quadro aberto, capítulo anotado e desenho aprovado.
- **Quem tem mais não fica mais forte por isso.** Reiatsu e recarga continuam sendo o limite; o ganho é variedade. As técnicas novas passam pelos mesmos testes de equilíbrio.
- **Ninguém perde nada.** As quatro de hoje ficam onde estão, com a mesma compra.

## 2. Como usar no combate
**Decidido: A.** Escolher antes da luta o que vai na barra. É o que cria montagens diferentes para a mesma Zanpakutō.
Recusadas: segunda fileira (segurar uma tecla) e barra única de 1 a 9 (tira o lugar dos itens).

### Técnicas
- Cada forma (selada, Shikai, Bankai) tem a sua montagem, feita na **tela da Zanpakutō**, que já é parte do B4.
- Trocar é de graça e só fora de luta. Cada técnica guarda a própria recarga: trocar não zera nada.
- Quem não mexer fica com as 4 de hoje, nas mesmas teclas.

### Itens de acesso rápido
- **Hoje:** na postura de combate, 5 a 9 pegam o item da barra e **guardam a espada** (decisão PC-4 de 22/12).
- **Proposta:** dois espaços, em teclas junto do WASD. **X, vida** e **V, energia** (Reiatsu e stamina). Cada um guarda até 3 itens escolhidos pelo jogador. Tocar usa; segurar e girar a roda do mouse troca, com a tecla apertada.
- 6 a 9 saem da barra de combate, mas continuam pegando o item e guardando a espada, como hoje.
- **A espada não é guardada.** Beber leva o tempo normal do jogo, com o jogador exposto. Não é cura instantânea.
- Bloco, pérola e o resto: sair da postura (C), como já é.
- **O mod não tem nenhum item de cura nem de energia próprio.** A categoria vida pode começar com comida e poções do Minecraft. A de energia precisa de itens novos, que passam pelo estudo da obra.

### Mapa de teclas (fechado por enquanto em 31/12)
![Teclas no modo de combate](ajustes-teste/teclas-combate-proposta.jpg)

Pedidos do usuário em 31/12: teclas mais acessíveis, **Q para esquiva e Shunpo**, **F para bloquear** e **os números para Kidō ou qualquer outra técnica**.
- **1 a 5:** uma montagem só. Em cada número o jogador põe técnica da forma ativa, Kidō ou outra arte que tenha aprendido. São 5 em vez de 4 porque o Kidō passa a disputar o mesmo espaço (MT-1); o 5 ainda se alcança do WASD, o 6 não.
- **Uma montagem por forma.** Quem quiser o mesmo Kidō em todas repete na montagem.
- **Kidō no número:** tocar lança sem encantamento, segurar recita. **Substitui** a tecla própria e a roda de 6 feitiços (REV-CMB-01, PC-7 e PC-8). Registrado no M06 como REV-CMB-03.
- **Punhos** (segurar C): a montagem de Hakuda, que também aceita Kidō.
- **Q:** esquiva e Shunpo. **F:** bloquear, segurando. **X e V:** vida e energia, uma de cada lado do C. **Alt:** livre, de reserva.
- **F fora do modo de combate** continua trocando de mão, como no jogo. Hoje a guarda também funciona sem espada nem punhos; ela passaria a valer só no modo de combate (MT-6).
- **Soltar item:** Q já é travado com a espada sacada, mas fora do modo de combate ainda joga o item no chão, e a esquiva e o Shunpo também funcionam ali. Para a tecla fazer sempre a mesma coisa, soltar passa a **Shift + Q**; pelo inventário continua Q.
- **V** hoje é "retornar um estágio". Passa para **segurar G**, que já troca o estágio. Quem personalizou as teclas mantém a escolha; como o jogo grava as teclas antigas mesmo sem personalizar, a troca precisa da mesma migração usada em 22/12 (PC-10).
- Todas continuam mudáveis nas opções.

## 3. O que muda no código
O número 4 está fixo em cerca de 20 arquivos do jogo, fora os testes: `TechniqueDefinitions`, `TechniqueProgression`, `CharacterData`, `StatusData` (uma recarga por espaço), `TechniqueInput`, `ExecuteTechniqueSlotC2S`, `ProgressionService`, `PriceTable`, `PathModel`, a barra de combate, a ficha e os serviços de cada Zanpakutō. Faz sentido como um bloco só, antes de criar a primeira técnica 5.
- **Save:** a recarga por espaço vira lista; campos antigos continuam lidos. Precisa de teste de save antigo. A montagem entra no save por Zanpakutō e forma; save sem ela usa as de hoje.
- **Compra:** hoje a Mastery abre os espaços com 0, 20, 40 e 60, e as quatro de hoje continuam assim. As novas seguem os caminhos da [árvore](arvore-de-tecnicas-2026-12-31.md).
- **SP:** mais técnicas são mais gasto. Os preços e o total de SP do arco precisam ser refeitos (`sistema-sp-2026-12-26.md`).
- **Quincy e Hakuda** usam a mesma barra e ganham o mesmo recurso.

## 4. Candidatas para o estudo
**Superado em 31/12 pelo [mapa da obra](mapa-da-obra-2026-12-31.md).** A lista abaixo era de memória e fica só como registro.
- **Benihime, Shikai:** Kirisaki, Kamisori, Tsuppane.
- **Hyōrinmaru, Bankai:** Guncho Tsurara, Hyōryū Senbi, Zekkū, Zanhyō Ningyō.
- **Ryūjin, Shikai e Bankai:** Taimatsu, Ennetsu Jigoku; os lados que faltam do Zanka no Tachi.
- **Senbonzakura, Nozarashi:** o que os quadros mostrarem. Podem continuar com 4.

## 5. Ordem sugerida
1. Terminar as três seladas que faltam, com 4 cada.
2. Junto com a tela da Zanpakutō (B4): a montagem da barra e o acesso rápido de itens.
3. Itens de energia: estudo da obra, desenho e equilíbrio.
4. ~~Levantar na obra as técnicas de todas as formas.~~ Feito em 31/12. Falta desenhar cada uma, com aprovação.

## 6. Decidido em 31/12
Todas pela recomendação. Os números (recarga dos itens, tempo de beber) saem dos testes de equilíbrio.

| | Pergunta | Decisão |
|---|---|---|
| **MT-1** | Quantos espaços, agora que o Kidō entra na mesma barra? | **5** (teclas 1 a 5). Com 4, usar Kidō custaria demais da espada |
| **MT-6** | Bloquear só no modo de combate? Muda regra | **Sim.** Libera o F para trocar de mão fora da luta, e bloqueia-se com a espada ou os punhos |
| **MT-2** | A espada continua na mão ao usar item? Muda a decisão PC-4 | **Sim**, mantendo o tempo de beber |
| **MT-3** | Beber pode ser interrompido por golpe? | **Sim**, por golpe forte ou atordoamento. Segura a cura infinita entre jogadores |
| **MT-5** | O mapa de teclas acima serve? | **Sim** |
| **MT-4** | Limite de uso por luta? | **Recarga por categoria**, para começar. O número sai do teste de equilíbrio |
