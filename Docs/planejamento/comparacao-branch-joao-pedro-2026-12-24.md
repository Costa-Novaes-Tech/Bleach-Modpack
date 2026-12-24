# Comparação com a branch do João Pedro (B0)

Data: 24/12/2026. A comparação foi somente de leitura. Depois dela, o usuário aprovou trazer duas correções (seção 8); **a branch não foi juntada**. Comparados `origin/Feature-Poderes-bankais` (`c3ce6778`, parada desde 04/12) e a nossa branch (`c176a3c6`). Ponto comum: `38b315cd`, de 24/11.

## 1. Em resumo

- **Tamanho:** 8 commits dele contra 142 nossos. Ele mexeu em 140 arquivos; 34 também mudaram aqui e **19 dão conflito** ao juntar.
- **O melhor dela:** o corpo articulado, com cotovelos, joelhos e 116 animações.
- **Não dá para juntar de uma vez:** o corpo novo troca o desenho do jogador e, com isso, apaga várias coisas nossas em terceira pessoa.
- **Recomendação:** trazer por partes, na ordem da seção 5. O corpo novo vira um bloco próprio.
- **O plano mestre dele** marca o projeto como pausado em 04/12 e o manto solar da Ryūjin como **não aprovado**.

## 2. Testes na versão dele

Rodados em uma cópia separada, do jeito que está publicada.

| Teste | Resultado |
|---|---|
| Compilação | Passa |
| GameTests | 347 de 349 passam |
| Regressão | 1 falha real |

- `ashArmyMovesAttacksAndCleansWithoutVanillaExperience`: a foto do exército enviada a quem chega depois não confere com o que o teste espera. O exército passou de 10 para 15 soldados.
- `shunpoRefusesWhenGuardActiveOrBroken`: ele mudou a regra, e o Shunpo agora sai com a guarda erguida.
- Regressão "Onda 3C": pede golpes com 20 quadros ou mais, e as animações novas têm 7 ou 8.

Na regressão, o teste do catálogo de missões também falhou, mas só porque a cópia não levou a pasta `Docs`.

## 3. Imagens

Gravadas aqui com a ferramenta de captura dele, **sem o shaderpack**. Os efeitos foram calibrados para o shaderpack dele.

![Corpo e combate](comparacao-joao-pedro/corpo-e-combate.jpg)

![Poderes](comparacao-joao-pedro/poderes.jpg)

Sem o shaderpack, o manto solar da Ryūjin e a coluna do Vollständig viram manchas brancas, e uma linha fina atravessa a tela no Vollständig. Quem joga sem shader verá isso.

## 4. Parte por parte

| Parte | Versão dele | Do nosso lado | Recomendação |
|---|---|---|---|
| Multiplayer | Envia aos outros jogadores a aparência, a esquiva, a carga e o Vollständig | **O mesmo erro existe aqui:** pelo código, os outros não recebem a sua aparência | **Trazer primeiro** |
| Áudio de Bankai | Corrige a fala da Benihime e a música da Ryūjin | Pendente | Trazer |
| Clima e shaderpack | Vento, chuva, nevasca e tempestade de areia | Não existe | Trazer, com o congelamento visual em conta |
| Arco e mira Quincy | Puxada em três estágios, arco 3D, mira em terceira pessoa | Não existe | Trazer; parte depende do corpo novo |
| Vollständig | Asas novas, coluna de luz, duas cores | Versão antiga | Trazer e corrigir o visual sem shader |
| **Corpo articulado** | 20 ossos, 116 animações, cabelo e acessórios em 3D | Corpo do Minecraft com playerAnimator | **Bloco próprio** (seção 5) |
| Hakuteiken | Só foi adaptado ao corpo novo; a técnica é a mesma | Igual à de antes | Refazer no nosso plano |
| Câmera no ombro e trava de alvo | Ligadas por padrão | Não existem | Trazer como opção, desligadas |
| Pausa e tremor do golpe | Pausa na câmera, tremor e avanço no golpe | Pausa no contato real, com opções de conforto | **Ficar com a nossa** |
| Fila de comando | 220 ms, no cliente | Já existe, ligada à postura | **Ficar com a nossa** |
| Rastro da arma | Arcos prontos por golpe | Segue a lâmina de verdade | **Ficar com o nosso** |
| Segundo kit Quincy (Carmesim) | 4 técnicas; só se obtém por comando de desenvolvedor | Não existe | Esperar ficha de design |
| Manto solar da Ryūjin | Ele mesmo não aprovou | Não existe | Não trazer |
| Terreno distante | Ligado por padrão; na última avaliação do plano dele, ainda ruim | Não existe | Não trazer agora |
| `testar_bleach.bat`, quiz de Java, mudanças em `.agents/` | Uso pessoal, ou da equipe | — | Não trazer; `.agents/` com a equipe |

### Regras de jogo que ele mudou

| Mudança | Por que precisa de decisão |
|---|---|
| **Guarda perfeita para todos:** 6 ticks, dano zero e +35% no contra-ataque | Contraria o M06-06D: parry se adquire por técnica, treino ou estilo |
| **Shunpo cancela a guarda** | Contraria um teste existente; o M06 não trata do caso |
| **Exército da Ryūjin:** de 10 para 15 soldados, dano de 3 para 4,5, de 20 para 18 ticks entre golpes | O dano máximo em um mesmo alvo sobe de 3 para 5 por segundo (67%) |

## 5. O corpo articulado

É a decisão principal. Ele cancela o desenho normal do jogador em terceira pessoa. Pelo código, isto deixaria de aparecer enquanto não for refeito para ele:

- rastro da lâmina e a reação no momento exato do contato;
- espada embainhada da postura de combate;
- Denreishinki no cinto e a pose de atender;
- animações do Better Combat, do Hakuda e da chegada pelo Senkaimon;
- poses das técnicas da Senbonzakura feitas na primeira e na segunda rodada.

Não foi testado com as duas versões juntas; é leitura do código.

**Ordem proposta para trazer**
1. Correções sem disputa: multiplayer e áudio.
2. Clima e shaderpack.
3. Quincy: arco e Vollständig.
4. Corpo articulado: entra desligado, recebe a lista acima e só então vira o padrão.
5. Câmera e trava de alvo, como opções.

## 6. O que muda no trabalho atual

- **Jardim, Senkei e Ikka seguem sem risco:** ele não mexeu no serviço da Senbonzakura.
- **Hakuteiken, Ryūjin e Benihime não precisam mais esperar.** Ele não refez essas técnicas. Exceções: o Exército e o manto da Ryūjin, e uma linha da Costura Final.
- **Quincy continua esperando.**

## 7. Para a conversa

1. O projeto continua parado do lado dele? Há trabalho que não subiu?
2. Ele concorda em trazer por partes, com o corpo articulado como bloco próprio?
3. Guarda perfeita como capacidade treinada, no lugar de universal?
4. O shaderpack dele é obrigatório ou opcional para quem joga?
5. O Exército mais forte foi pensado para equilíbrio ou para aparência?

**Não verificado:** as duas versões juntas, a versão dele com o shaderpack e dois jogadores conectados.

## 8. O que já veio (24/12, aprovado pelo usuário)

As duas correções foram reescritas no nosso código a partir das dele (`f5422d9c` e `acc63b0b`).

**Multiplayer.** Os outros jogadores passam a receber: personagem criado (sem isso, viam a skin comum do Minecraft), esquiva, carga e Vollständig.
- As duas cópias do pacote de aparência viraram uma só, `SyncHelper.appearanceTag`.
- A carga também é publicada ao trocar de forma. Na versão dele, ela ficaria presa na tela dos outros.
- Ficaram fora o kit Carmesim, que não existe aqui, e o estado do Licht Regen, que ninguém lê e não é publicado quando começa.

**Áudio.**
- Benihime: as legendas "Bankai" e "Kannonbiraki Benihime Aratame" seguem o tempo da gravação, e não o do servidor. Vale também para a legenda do movimento reduzido.
- Ryūjin: a música começa mesmo com até 2 s de atraso, não para ao abrir um menu ou ao se mexer, e abaixa aos poucos na hora da voz.

**Testes:** 692 GameTests em duas rodadas (2 novos) e 259 cenários de regressão, todos passando.

**Falta conferir jogando:** dois jogadores conectados e o som em si. O ambiente de testes não toca áudio.
