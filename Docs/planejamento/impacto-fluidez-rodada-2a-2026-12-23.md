# Impacto e fluidez, rodada 2: discos brancos e Bankai da Senbonzakura (23/12/2026)

**Estado:** plano, à espera de aprovação. Nenhum código do mod mudou.
Bloco B1, fatias 1a e 1b do [plano geral](plano-geral-2026-12-23.md). Regras e régua: [Impacto e fluidez](impacto-e-fluidez-2026-12-22.md).

**Fora daqui:** Hakuteiken, Ryūjin, Quincy e Benihime, que esperam a conversa sobre a branch de poderes. Os arquivos principais deste plano não foram mexidos naquela branch, menos um: a Costura Final, onde a troca é de uma linha.

## 1. O que as gravações de hoje mostram

![Hoje](impacto-e-fluidez/rodada-2-bankai-senbonzakura/03-o-que-esta-errado-hoje.jpg)

| Golpe | Problema |
|---|---|
| **Cinco cortes** | Fere no instante do clique, sem preparo. Pétalas soltas em pontos sorteados |
| **Jardim floral** | O aviso no chão está certo, mas o dano cai sem nada tocar os alvos. As pétalas parecem confete |
| **Senkei** | 32 espadas finas e chapadas, que crescem todas juntas e ficam paradas |
| **Ikka Senjinka** | **As espadas voam para o próprio jogador.** Os inimigos são feridos longe delas. Não há aviso no chão |
| **Discos brancos** | Corte que Racha o Mundo, Costura Final, chicote e varredura do Renji, garra do Grand Fisher |

## 2. A Bankai, técnica por técnica

**A diferença para a Shikai:** na Shikai as pétalas saem da espada e voltam para ela. Na Bankai elas **nascem do chão e assentam no chão**, em massa maior. É o mesmo sistema de fluxo já aprovado.

### Cinco cortes (tem prévia)

![Hoje e prévia](impacto-e-fluidez/rodada-2-bankai-senbonzakura/01-cinco-cortes-hoje-e-previa.jpg)

As pétalas sobem dos dois lados, juntam-se e fazem os cinco cortes sem parar: o fim de um já é o começo do próximo. Depois do último, sobem, caem em arco e assentam.

| | Hoje | Proposta |
|---|---|---|
| Começo do 1º corte | 0 s | **0,4 s** |
| Técnica inteira | 2,7 s | 3,1 s |
| Dano, alcance, custo e recarga | | iguais |

**Medido na prévia:** o dano total nos três alvos foi idêntico ao de hoje. No alvo principal, a cabeça chega com até 0,34 tick de diferença do dano. Nos laterais, chegou a 1,5 tick; a meta é 1.
**Falta para a versão final:** suavizar as curvas entre um corte e outro, que ainda fazem um bico, acertar os alvos laterais e refazer a pose do corpo. O desempenho não foi medido.

### Jardim floral (sem prévia)

1. **Durante o aviso (0,5 s):** pétalas correm rente ao chão, do jogador para fora, em braços curvos.
2. **No dano:** um jorro sobe do chão embaixo de cada inimigo atingido. É o contato que falta.
3. **O jardim aberto:** tapete mais cheio perto do jogador e ralo na borda, com ondulação lenta.
4. **Ao florescer:** as pétalas se levantam e fecham uma gaiola giratória em cada preso, que aperta em cada pulso de dano. Os 4 mais próximos ganham a gaiola completa; os outros, uma simples, por desempenho.

Nenhum tempo muda.

### Senkei e Ikka Senjinka (sem prévia)

1. **Senkei:** espadas com volume, lâmina e guarda, em três alturas. Sobem do chão uma após a outra, em onda, e giram devagar em volta do jogador.
2. **Ikka, preparo:** as espadas viram a ponta para os inimigos da área. O chão mostra o aviso.
3. **Ikka, golpe:** elas mergulham **nos inimigos**, em grupos, e se desfazem em pétalas no tick do dano.
4. **Sem inimigo na área:** caem no chão à frente e viram pétalas.

O tempo até o dano continua 0,6 s. A régua pede 0,7 s para técnica-ápice, mas as espadas já ficam à vista por pelo menos 1 s antes.

## 3. No lugar dos discos brancos

| Golpe | Entra |
|---|---|
| **Corte que Racha o Mundo** e os outros golpes pesados da Nozarashi em Bankai | Lascas do chão, poeira e um risco vermelho que corre pela fenda, como já foi feito no golpe comum |
| **Costura Final** | Fios que estouram em faíscas vermelhas. O redesenho completo fica para a fatia da Benihime |
| **Chicote do Renji** | A lâmina segmentada estica até o fim da faixa e recolhe |
| **Varredura do Renji** | A mesma lâmina corre o meio círculo |
| **Garra do Grand Fisher** | Quatro riscos paralelos que seguem a mão |

Só muda o desenho. Tempo, área e dano dos chefes ficam como estão. Os modelos definitivos continuam no B3.

## 4. Execução

| Passo | Conteúdo | Quem |
|---|---|---|
| **1** | Discos brancos | Uma sessão |
| **2** | Cinco cortes, a partir da prévia | Outra sessão, em paralelo |
| **3** | Jardim floral | Depois do passo 2 |
| **4** | Senkei e Ikka | Depois do passo 2 |

Eu reviso cada entrega, rodo os testes e mando os vídeos de antes e depois.

**Aceite:**
- régua com 9 de 12 ou mais e nenhum zero; Senkei com Ikka, 10;
- alvo sempre visível, inclusive em primeira pessoa;
- contato com até 1 tick de diferença, também nos alvos laterais;
- metas de desempenho da etapa 2, a 24 e a 48 blocos;
- opções de conforto respeitadas: movimento reduzido, clarões e partículas no mínimo;
- os 677 GameTests e os 248 cenários de regressão passando.

**Testes:** o dos Cinco cortes confere o fim da técnica em 60 ticks e passa para 68, porque ela fica 8 ticks mais longa. Ele continua exigindo os cinco acertos e nenhum dano atrás. Entram testes novos para o preparo, o aviso da Ikka e o cancelamento.

**Rede:** os Cinco cortes acrescentam um tipo de fluxo, então cliente e servidor precisam da mesma versão do mod.

## 5. O que preciso que você decida

| # | Pergunta | Recomendação |
|---|---|---|
| **R2-1** | Os Cinco cortes ganham 0,4 s de preparo? | **Sim.** É a mesma regra já aprovada para a Shikai. Custa um pouco de pressa a quem usa e dá chance de reação ao outro |
| **R2-2** | A Ikka passa a mirar os inimigos e avisar no chão? | **Sim.** O dano já é em área; o desenho é que mente |
| **R2-3** | Na Bankai, as pétalas nascem e assentam no chão, em vez de sair da espada? | **Sim.** Separa a Bankai da Shikai à primeira vista |

## 6. O que não foi verificado

- Jardim, Senkei, Ikka e a troca dos discos são projeto, sem prévia.
- Placa de vídeo real, shaders, dois jogadores e terreno irregular.
- De onde vem o arco claro em volta do jogador no Corte que Racha o Mundo. Investigar no passo 1.

**Arquivos:** [vídeo lado a lado](impacto-e-fluidez/rodada-2-bankai-senbonzakura/cinco-cortes-lado-a-lado.mp4), [primeira pessoa](impacto-e-fluidez/rodada-2-bankai-senbonzakura/cinco-cortes-primeira-pessoa.mp4), [câmera lenta](impacto-e-fluidez/rodada-2-bankai-senbonzakura/cinco-cortes-previa-camera-lenta.mp4), [imagem em primeira pessoa](impacto-e-fluidez/rodada-2-bankai-senbonzakura/02-cinco-cortes-primeira-pessoa.jpg). O código da prévia está em `previa-cinco-cortes.patch`, na mesma pasta; não é a versão final.
