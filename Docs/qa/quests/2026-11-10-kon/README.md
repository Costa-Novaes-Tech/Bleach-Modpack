# Uma alma fora do lugar — QA das etapas e da bússola

10/11/2026. Branch `feat/jigui/quests`, base `5eb5d4b9`. Checkout inicialmente limpo. Minecraft Java 1.20.1, Forge 47.4.10, JDK Adoptium 17.0.20.1 e Gradle 8.8.

O recorte cobre a oferta de Urahara, a instância distinta de Kon, a trava de início local, a bússola durante o confronto, a retomada e o desbloqueio de Grand Fisher. O cenário gráfico inicializa a conclusão de Chad somente no save descartável, pois Shrieker ainda aguarda integração. A missão de Kon usa seu Hollow real, com aceite pelo pacote do NPC, início pelo botão do diário e dano de teste atribuído ao jogador.

## Reprodução

```powershell
.\gradlew.bat check build runGameTestServer --offline -PstoryQuestQa=true --console=plain
.\gradlew.bat runClient --offline -PacidwireQa=true --console=plain
```

Execute os comandos em sequência. O servidor usa `run-gametest/story-quest-start`, e o cliente cria um novo save plano em `run/acidwire-qa`. O mapa definitivo de Karakura, o combate manual em sobrevivência e o crédito cooperativo com dois clientes ficam fora deste recorte.

## Servidor observado

O `check` de base e o final passaram com 165 regressões Java. A execução final de `check build runGameTestServer` terminou com exit code 0 e **245 GameTests obrigatórios aprovados**, incluindo o percurso de Kon e a migração de `04.json`. O teste de percurso usa a entidade `bleachmod:hollow` criada pelo início da missão e verifica o bloqueio na loja, o vínculo dos dois NPCs, a navegação durante a luta, a recusa de crédito de um Hollow aleatório e o desbloqueio de Grand Fisher. O log fica em `run-gametest/kon-validation.log`.

## Cliente observado

O primeiro percurso completou a missão e revelou que o diário cortava o final da fala de Urahara. Depois de encurtar a fala, `check build runClient` passou com exit code 0 e 165 regressões Java. O save descartável `Acidwire-QA-1794341615381` registrou `Chad and Kon quest flows verified` às 17:14:47 em `run/acidwire-qa/kon-client-final.log`.

As capturas reais do framebuffer em 1280 × 720 e escala de interface 2 mostram o texto completo, o botão inativo a 60 m e ativo a 5 m, a troca para o Hollow a 9 m e o epílogo. Kon usa o visual provisório existente. As asserções confirmaram a recusa do pacote de início com ID de NPC mesmo perto da escola, o fim do rastreamento e a disponibilidade de Grand Fisher.

- [Oferta de Urahara](screenshots/19-urahara-offer.png)
- [Bússola para Kon](screenshots/20-kon-school-compass.png)
- [Diário fora da escola](screenshots/21-journal-away-from-school.png)
- [Diário na escola](screenshots/22-journal-at-school.png)
- [Bússola para o Hollow](screenshots/23-school-hollow-compass.png)
- [Epílogo](screenshots/24-school-epilogue.png)
- [Manifesto de ticks](frames.jsonl)
