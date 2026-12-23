# Impacto e fluidez: diagnóstico, corpo de fluxo e plano (22/12/2026)

**Status: aprovado pelo usuário em 22/12/2026**, com a opção A em `IF-2` a `IF-17` e um ajuste de imagem no corpo de fluxo (seção 3, "Ajuste aprovado"). A etapa 1 (desempenho e imagem) foi aceita: resultados na seção 14. **A etapa 2, a implementação, foi aceita em 23/12/2026**, em quatro partes: A, base comum e conforto; B, impacto; C, Shikai da Senbonzakura; D, aviso de área e a parte fácil da Hyōrinmaru. **A parte A foi aceita** (seção 15) e **a parte B também** (seção 16). **A parte C foi aceita**, com um ajuste de cor já feito (seção 17). **A parte D foi aceita**, com o fechamento de quatro ajustes (seção 18). O usuário aprovou, no mesmo dia, 10 ticks de preparo com aviso para três técnicas que eram rápidas demais (seção 18, "Preparo de meio segundo").

**Ponto de partida:** RV-1 (impacto), RV-2 (aviso de área) e RV-6 (conforto) já foram aprovadas nas [referências visuais](referencias-visuais-2026-12-22.md). Este documento as detalha e propõe RV-7 (corpo de fluxo) e RV-8 (régua). A implementação vem depois da [postura de combate](postura-combate-2026-12-22.md).

**Em uma frase:** a qualidade que falta não é quantidade de partícula, é **caminho e tempo**. O protótipo da Corrente concentrada, da Senbonzakura, mostra isso no nosso cliente, com o mesmo dano de hoje.

| Arquivo em [`impacto-e-fluidez/`](impacto-e-fluidez/) | O que mostra |
|---|---|
| **`senbonzakura-lado-a-lado.mp4`** | Comece por este: hoje e protótipo, no mesmo palco |
| `senbonzakura-antes.mp4` e `senbonzakura-prototipo.mp4` | Os dois, separados, a 60 quadros por segundo |
| `aviso-de-area.mp4` | Os três estados do aviso, em pétala, gelo e fogo |
| `diagnostico-hoje.mp4` | Uma amostra de cada poder como está hoje |
| `01-diagnostico.png` | Sequências de 13 técnicas, combos e transformações |
| `02-antes-e-prototipo.png` | Quadro a quadro, a cada 0,25 s |
| `03-aviso-de-area.png` | Aparece, enche, acerta e se desfaz |
| `04-fluxo-rastro-e-pausa.png` | Anatomia, linha do tempo, rastro por arma e pausa |
| `prototipo-fluxo.patch` | Código descartável do protótipo e da gravação em tempo exato. Referência: **não está aplicado** |

Os vídeos e as pranchas 01 a 03 vêm do cliente real do mod. A 04 é um desenho.

O patch tem como base o commit `e27e3f70` (`git apply`, sempre numa cópia). O protótipo só liga com `-Plab=1 -Plab.proto=true`; as cenas vêm de um arquivo passado em `-Plab.cases`, e os vídeos saem em `-Plab.out`.

---

## 1. Um defeito achado no caminho, já corrigido

**As pétalas da Senbonzakura não apareciam no jogo desde 21/12** (commit `16fbc766`). A sessão-mãe corrigiu em `e27e3f70`, com teste de regressão, enquanto este documento era escrito.

- `SenbonPetalParticle.java:25` e `OrderParticle.java:46` tinham, no mesmo pacote, uma classe interna `Registration` com o mesmo método `register`. Só o registro da segunda era chamado.
- Sem registro, o Minecraft descartava cada pétala sem erro no log.
- **Prova:** `createParticle` devolvia nulo e havia 0 partículas durante a técnica. Só renomear a classe trouxe as pétalas de volta.
- A causa é o nome que o EventBus 6.0.5 gera: pacote, nome curto da classe, método e evento (`IEventListenerFactory.getUniqueName`, lido pela sessão-mãe). Dois iguais viram um só.
- **Conferido no cliente real com `e27e3f70`:** as pétalas e as cinco partículas das ordens são criadas e aparecem na tela.
- Uma varredura simples nos 396 assinantes estáticos não achou outro caso.

O vídeo "antes" usa a versão **com** as pétalas consertadas, para a comparação ser justa.

## 2. Diagnóstico

### Como foi medido

- Cliente real em `xvfb`, numa cópia fora do repositório. O relógio do jogo avança exatamente 1/30 ou 1/60 s por quadro gravado, então o vídeo é fluido mesmo com placa simulada.
- Palco plano, três alvos parados e Maestria 100. Foram 54 cenas: 38 técnicas, 6 combos ou disparos e 10 transformações. Ficaram de fora as técnicas seladas e seis das liberadas.
- O **tick do primeiro dano** foi medido por evento, contado da ativação.
- As notas são **minhas**, dadas sobre sequências de quadros pela régua da seção 7. Servem para ordenar o trabalho.

### Notas (0 a 12)

| Poder | Técnicas | Combo | Shikai | Bankai | O que mais pesa |
|---|---|---|---|---|---|
| **Senbonzakura** | **3** | 6 | 6 | 10 | Dano sai no tick 1 e a nuvem surge inteira de uma vez |
| **Ryūjin** | 5 | 7 | 5 | 10 | Chamas soltas; o tornado fere no tick 1 |
| **Quincy** | 5 | 6 (arco) | — | 6 (Vollständig) | Efeito quase invisível a 10 blocos |
| **Hyōrinmaru** | 6 | 6 | 5 | 10 | Forma boa, fim ruim |
| **Benihime** | 6 | 6 | 5 | 10 | Fios finos e chapados, um ritmo só |
| **Nozarashi** | 7 | **4** | não gravada | 9 (Berserk) | O peso está nas técnicas; o golpe comum não tem preparo |
| *Protótipo Senbonzakura* | *11* | | | | *Perde um ponto por cobrir parte da primeira pessoa na saída, por ~0,2 s* |

**As cinemáticas de Bankai já estão no nível.** O contraste é com o que o jogador vê o resto do tempo: técnica, golpe comum e Shikai.

### Primeiro dano, em ticks (20 = 1 s)

| Poder | Medido |
|---|---|
| Senbonzakura | Corte horizontal 1 · Corrente concentrada 1 · Prisão de pétalas 11 · Cinco cortes 0 · Jardim 6 · Hakuteiken 33 |
| Hyōrinmaru | Dragão 10 · Corrente 8 · Zona 10 · Ryūsenka 11 · Hidra 25 · Erupção 20 |
| Ryūjin | Rajada 14 · Leque 11 · Tornado 1 · Jōkaku 20 · Minami 46 · Corte de Vapor 40 |
| Benihime | Nake 5 · Hiasobi 8 · Costura Final 12 |
| Nozarashi | Corte Nozarashi 0 · Salto Esmagador 26 · Investida 6 · Corte que Racha o Mundo 21 |
| Quincy | Arco 27 (depende de quanto segura) · Seele Schneider 3 · Licht Regen 6 |
| Combos | 3 a 4 com Better Combat; **1** na Nozarashi |

Dez técnicas não acertaram os alvos neste palco, não causam dano ou não tiveram o tick medido, e por isso ficam fora da tabela.

### Causa no código

| Sintoma | Causa |
|---|---|
| Nuvem sem corpo (Senbonzakura) | `SenbonPetalEffects.java:42` sorteia cada pétala numa reta. `SenbonPetalParticle.java:17` dá a cada uma vida própria de 24 a 34 ticks |
| Dano antes da imagem | `SenbonzakuraTechniqueService.java:257` conta o pulso zero no tick da ativação. O corte (`:242`) também começa sem preparo |
| Movimento em degraus | O servidor manda posições prontas a cada 2 a 5 ticks (`SenbonzakuraTechniqueService.java:255`, `RyujinTechniqueService.java:331`). O cliente não tem trajetória para interpolar |
| Tornado de pontos | `RyujinTechniqueService.java:234` já calcula duas hélices, mas envia faíscas separadas |
| Pescoços da hidra ficam em pé sem cabeça | `IceDragonRenderer.java:148` some com a cabeça no impacto. O pescoço só some 12 ticks depois, de uma vez (`:113`) |
| Estacas crescem retas e apagam por igual | `ElementalActionVisuals.java:164` e `:166`: crescimento linear, sem passar do ponto nem assentar |
| Nozarashi sem preparo no golpe comum | `BetterCombatCompat.java:33` a deixa fora do combo. Ela usa o balanço padrão do Minecraft |
| Quincy sem gesto nas técnicas | `QuincyTechniqueService.java:270` e `:324` criam o projétil na hora, sem pose |

**Já existe e será reaproveitado:** `RyujinFlowRenderer` desenha fitas ao longo de um caminho, e `BetterCombatCompat` já avisa cada golpe do combo.

## 3. RV-7: corpo de fluxo

### A ideia

A **cabeça** segue pontos com hora marcada, ligados por uma curva suave. O **corpo é o lugar por onde a cabeça já passou**. Por isso ele nunca quebra, e mudar de tarefa é só acrescentar pontos.

| Parte | Como é feita |
|---|---|
| Caminho | Pontos com tempo; velocidade contínua entre eles. O traço é gravado a cada 0,2 tick, igual em 30 ou 144 quadros por segundo |
| Corpo | Cabeça pontuda e clara (1/5), ombro grosso, cauda longa, fina e escura |
| Pétalas | Presas ao corpo em três tranças, mais um terço soltas. Apontam para a frente, giram, e esticam com a velocidade |
| Massa | Uma fita translúcida por baixo fecha os vãos e segura a leitura de longe |
| Soltas | Algumas pétalas se desprendem, caem e encolhem. É a acomodação |
| Fim | A cauda termina de entrar na espada. Nada esmaece por igual |

**Regras de leitura:** as pétalas abrem espaço na frente do alvo, e nenhuma é desenhada colada à câmera.

### Ajuste aprovado (22/12/2026)

Na comparação com a referência, o protótipo ainda tem cabeça apagada e meio magro. A versão final precisa de:

- **cabeça bem mais clara** que o resto, a parte mais luminosa do fluxo, sem virar clarão (vale o limite da RV-6);
- **meio mais cheio**, com massa contínua, sem vãos que deixem ver o fundo através do corpo;
- cauda como está: longa, fina e escura.

O alvo continua visível (critério "Leitura" da régua), e o ajuste cabe na mesma meta de desempenho.

### Tarefas

`REUNIR → ATACAR → CONTORNAR → ATACAR → VOLTAR`, e também `GUARDAR` e `PRENDER`. Ativar a guarda durante o retorno, por exemplo, leva as mesmas pétalas para a volta do corpo.

### Protótipo: o que foi provado

- Três corpos com ritmos diferentes: 14 e 36, 25, e um fino que só acompanha.
- **O mesmo dano:** 14,17 por alvo em três pulsos, nas duas versões.
- A primeira tentativa tinha acertos a 5 ticks um do outro. Abaixo de 10 ticks, o Minecraft ignora dano igual, e o teste não mostraria erro. Os pulsos foram para **11 ticks de distância**, e isso vira regra.
- Funciona em terceira pessoa, de perto e em primeira pessoa.

### Rede: um pacote por uso

`FlowCastS2C(dono, estilo, alvo ou nenhum, ponto mirado, semente)`, com cerca de 20 bytes. Hoje são 13 pacotes por uso, de cerca de 50 bytes.

- Os tempos ficam numa tabela comum (`FlowTimeline`), lida pelo servidor para o dano e pelo cliente para a chegada.
- `FlowTaskS2C` só existe quando o servidor muda a tarefa: guarda, cancelamento ou troca de alvo.
- O cliente nunca informa posição nem acerto.
- Quem chega no meio recebe a idade do uso e reconstrói o caminho.

### Desempenho

| Distância | Desenho | Meta por uso |
|---|---|---|
| até 16 blocos | Completo: até 1.300 pétalas, fita de 44 trechos | 1,0 ms |
| 16 a 32 | 45% das pétalas, maiores | 0,5 ms |
| 32 a 64 | Só a fita, 24 trechos | 0,1 ms |
| acima de 64 | Nada | 0 |

- Teto geral de 2.600 pétalas. O que passar cai um nível, começando pelo mais longe.
- Partículas em "Reduzidas": metade. Em "Mínimas": fita e 15%.
- **O protótipo ainda não cumpre a meta:** 2,2 a 4,6 ms de processador por quadro, em 4 núcleos virtuais e sem placa de vídeo. O caminho é trocar os objetos por números simples no laço das pétalas. O orçamento vigente é de 16,66 ms por quadro na Iris Xe.

### Shaders

As pétalas são recortadas (sem transparência) e usam o desenho de entidade. Isso dispensa ordenar e costuma ser respeitado pelos shaders. A fita e a marca no chão são translúcidas e são o ponto de risco: se sumirem no Oculus, usam a composição tardia do guia `08`, ou são desligadas. **Não foi testado com shader.**

### Bibliotecas: nenhuma nova

| Candidata | Licença | Por que não |
|---|---|---|
| Lodestone | LGPL-3.0, compatível; tem 1.20.1 Forge | Tem rastros, mas não o corpo que muda de tarefa, que é a parte difícil |
| AAA Particles | MIT, compatível; tem 1.20.1 Forge | Efeito pronto, gravado; não segue alvo com tempo do servidor |
| Veil | LGPL-3.0 | Sem versão 1.20.1 listada |
| Photon | Licença própria | Já é só piloto opcional; não pode virar requisito |

## 4. RV-1: pacote de impacto

| Peça | Regra |
|---|---|
| **Pausa no acerto** | 65 ms no golpe comum, 100 ms no pesado; depois alcança o tempo real em ~135 ms. Só na tela de quem bateu e de quem apanhou |
| O que congela | Pose dos dois e efeito do golpe. **Nunca** câmera, movimento, comando, som ou servidor |
| Vários alvos | Uma pausa por golpe, no máximo a cada 8 ticks |
| **Rastro por arma** | Seis formas, distintas até em preto e branco (prancha 04). Segue a ponta real da lâmina e some da base para a ponta em 5 ticks |
| **Marca no chão** | Corte, cratera, gelo ou queimado, em blocos de 1/8. Dura 15 ticks e se desfaz bloco a bloco. Não altera o mundo |
| **Reação do alvo** | Inclina na direção do golpe por 4 ticks. O vermelho do Minecraft cai para metade da força, para não achatar o modelo |
| **Teto de brilho** | Clarão sobre o alvo: até 35% da área dele e 3 ticks. Nada branco e opaco na frente dele |
| **Quadro de impacto** | 3 quadros (0,1 s): o cenário escurece e perde cor, os dois lutadores ficam nítidos. **Sem tela branca** |

**Quadro de impacto só em:** Hakuteiken e Ikka Senjinka (Senbonzakura), Hidra (Hyōrinmaru), Corte de Vapor (Ryūjin), Costura Final (Benihime), Corte que Racha o Mundo (Nozarashi) e Sprenger (Quincy). Uma vez por uso, e só se acertar.

O golpe usa um pacote curto, `ImpactS2C(quem bateu, alvo, peso, direção)`, enviado depois que o servidor confirma o dano.

## 5. RV-2: aviso de área

| Estado | O que se vê |
|---|---|
| **1. Aparece** (5 ticks) | O contorno corre em volta da área |
| **2. Enche** | O desenho cresce do centro. **A frente toca a borda no tick do dano** |
| **3. Acerta** (2 ticks) | O desenho acende uma vez e se desfaz em blocos por 12 ticks |

| Poder | Forma |
|---|---|
| Senbonzakura | Flor de cinco pétalas |
| Hyōrinmaru | Hexágono com ramos de geada |
| Ryūjin | Borda de línguas de fogo |
| Benihime | Círculo costurado, com pontos cruzados |
| Nozarashi | Placa rachada, bordas quebradas |
| Quincy | Pentagrama do próprio Sprenger |
| Hollow e Menos | Garras; linha reta para o Cero |

O contorno é sempre **igual à área real de dano**. Desenho por fora, gelo que passa da borda, por exemplo, é proibido.

### Quem vê

| Situação | Aviso |
|---|---|
| Ataque de inimigo que pode acertar você | Completo |
| Sua própria técnica | Só o contorno fino |
| Técnica de aliado | Contorno fino e apagado |
| Quem está a mais de 48 blocos | Nada |

### Onde aparece

| Origem | Ataques |
|---|---|
| **Chefes** (preparo já existe) | Menos: pisão (24 ticks, raio 4,5), Cero (trava a mira em 35, dispara em 50), sucção (20). Grand Fisher: varredura (14) e investida (18). Renji: chicote (16) e varredura (22, meio círculo de raio 6) |
| **Jogador** | Prisão de pétalas e Jardim; Sennen Hyōrō, Erupção e Zona Glacial; Jōkaku e Minami; Shibari e Costura Final; Salto Esmagador e Corte que Racha o Mundo; Sprenger |
| **Não recebem** | Golpe comum, corte frontal, projétil e investida curta: o corpo é o aviso |

Os chefes já têm `windupTicks` e a dificuldade já estica esse tempo (`StoryBossEntity.java:149`). O aviso lê o mesmo valor. O anel de partículas do pisão (`StoryMenosEntity.java:100`) dá lugar a ele.

### Esquiva

**A regra não muda:** 5 ticks, 15 de Stamina, 12 de intervalo. O que muda é a informação: "a frente encostou na borda" passa a ser o momento certo. Para isso valer, todo ataque com aviso precisa de **10 ticks ou mais** até o dano. Quem estiver abaixo ganha preparo ou não recebe aviso.

## 6. RV-6: conforto visual

| Opção | Valores | De fábrica |
|---|---|---|
| **Clarões** | Completos · Reduzidos · Desligados | **Reduzidos** (até 40% de força) |
| **Tremor** | 0 a 100% | **50%** |
| **Movimento** | Completo · Reduzido | Completo |
| **Pausa no acerto** | Ligada · Desligada | Ligada |
| **Aviso de área** | Normal · Alto contraste | Normal; não pode ser desligado |

- **O limite de 3 clarões por segundo vale sempre**, em qualquer opção. Todo clarão passa por um ponto único (`FlashBudget`), que recusa o quarto. A referência é o critério WCAG 2.3.1.
- "Movimento reduzido" tira tremor, quadro de impacto e câmera dirigida. O corpo de fluxo continua, com metade das pétalas soltas.
- Na primeira abertura, copia o que o jogador já escolheu no Minecraft: esconder raios, efeitos de distorção e inclinação de dano.
- **A corrigir junto:** a entrada do Berserk pisca em 24, 32 e 40 e clareia a tela a 92% em 46 (`CinematicDirector.java:235`). São quatro clarões em 1,1 s, no limite. `orderCameraShake` passa a obedecer à opção geral.

## 7. RV-8: régua de fluidez

Seis critérios, de 0 a 2. Conferidos em vídeo de 30 quadros por segundo ou mais, quadro a quadro.

| Critério | 0 | 1 | 2 |
|---|---|---|---|
| **Antecipação** | Dano até o tick 2 | 3 a 7 ticks, ou só pose | 8 ticks ou mais, com corpo e efeito |
| **Caminho** | Surge no destino | Percorre, com falhas | Corpo contínuo, da origem ao alvo |
| **Contato** | Imagem e dano separados | Até 2 ticks de diferença | Até 1 tick, com reação do alvo |
| **Acomodação** | Some de repente | Esmaece por igual | Volta, assenta ou se desfaz com direção |
| **Ritmo** | Uma velocidade | Duas fases | Fases distintas e partes fora de sincronia |
| **Leitura** | Alvo some | Coberto por até 5 quadros | Alvo e área sempre visíveis |

**Tempos mínimos** (ticks):

| | Antecipação | Ação | Acomodação |
|---|---|---|---|
| Golpe leve | 3 | 2 a 4 | 5 |
| Golpe pesado | 7 | 3 a 5 | 9 |
| Técnica comum | 8 | conforme a ficha | 10 |
| Técnica-ápice | 14 | conforme a ficha | 16 |
| Shikai | 10 | 8 | 12 |

**Aceite:** 9 de 12 e nenhum zero. Técnica-ápice: 10. Cada entrega traz o vídeo e o tick medido do primeiro dano.

## 8. Ordem das Zanpakutōs

| # | Poder | Ganho | Esforço | Primeira entrega |
|---|---|---|---|---|
| 1 | **Senbonzakura** | Muito alto | Médio; o protótipo cobre a base | As quatro técnicas da Shikai; depois a Bankai |
| 2 | **Ryūjin** | Alto | Médio | Tornado como duas fitas de fogo; Leque |
| 3 | **Hyōrinmaru** | Alto | Baixo no começo | Hidra se parte da cabeça para a base; estacas passam do ponto e assentam. Depois, dragão e corrente |
| 4 | **Quincy** | Alto | Médio | Pose e rastro nas quatro técnicas; Vollständig com carga visível |
| 5 | **Benihime** | Médio | Médio | Fios com espessura e tempo próprio |
| 6 | **Nozarashi** | Médio | Baixo | RV-1 no golpe comum. As técnicas ficam como estão |

RV-1 vem antes de tudo, porque melhora os seis combos de uma vez.

## 9. Decisões (aprovadas em 22/12/2026, opção A em todas)

| # | Decisão | Opções | Recomendação |
|---|---|---|---|
| **IF-1** | Pétalas sumidas | — | **Resolvida** em `e27e3f70`; nada a decidir |
| **IF-2** | Congelamento visual | A. Exceção para RV-7 e RV-8 · B. Só RV-1, 2 e 6 agora · C. Tudo depois do arco do Substituto | **A**: sem ela, a Senbonzakura continua com 3 de 12. **Revisa a regra "Visual congelado"** |
| **IF-3** | Corpo de fluxo | A. Renderizador próprio, um para todos · B. Lodestone · C. Mais partículas | **A**: provado no protótipo, sem dependência |
| **IF-4** | Quando o dano cai | A. Quando a imagem chega; mesmo total · B. Como hoje, com a imagem atrasada · C. Meio-termo: primeiro acerto no tick 8 | **A**: é metade da sensação de fluidez. **Muda o jogo:** na Corrente concentrada, o primeiro acerto vai de 0 para 0,7 s e a técnica ocupa 1,85 s em vez de 1,2 s |
| **IF-5** | Dano por segundo | A. Aceitar a queda e medir em jogo · B. Compensar no dano · C. Encurtar a recarga | **A**: o alvo também ganha tempo de reação; ajustar com números |
| **IF-6** | Quem vê a pausa | A. Quem bateu e quem apanhou · B. Só quem bateu · C. Todos por perto | **A**: o golpe pesa nos dois lados sem travar a tela dos outros |
| **IF-7** | Duração da pausa | A. 65 e 100 ms · B. 35 e 65 ms · C. 100 e 150 ms | **A**, com opção de desligar |
| **IF-8** | Rastro | A. Seis formas · B. Uma forma, seis cores | **A**: também serve a quem não distingue cores |
| **IF-9** | Nozarashi | A. Só rastro, pausa e marca no golpe comum · B. Não tocar · C. Refazer o combo | **A**. **Revisa "100% preservada intacta"** do índice de poderes, só por cima |
| **IF-10** | Vermelho do dano | A. Metade da força · B. Como no Minecraft · C. Contorno | **A**: ainda avisa, sem achatar o modelo |
| **IF-11** | Quadro de impacto | A. Escurecer, 0,1 s, sete técnicas · B. Alto contraste como na referência · C. Não ter | **A**: dá o peso sem clarão |
| **IF-12** | Quem vê o aviso | A. Completo só para quem corre risco · B. Todos veem igual · C. Só ataques de chefe | **A**: menos ruído em grupo |
| **IF-13** | Aviso entre jogadores | A. O rival vê completo · B. O rival não vê | **A**: sem aviso, a esquiva vira sorte |
| **IF-14** | Preparo mínimo | A. 10 ticks para ter aviso · B. 8 · C. 14 | **A**: esquiva de 5 ticks e folga para a rede |
| **IF-15** | Conforto de fábrica | A. Clarões reduzidos, tremor 50% · B. Tudo completo, com aviso · C. Perguntar na primeira vez | **A**: seguro sem exigir nada de ninguém |
| **IF-16** | Aceite | A. 9 de 12, sem zero, com vídeo · B. Só recomendação | **A** |
| **IF-17** | Ordem | A. A da seção 8 · B. Todas ao mesmo tempo | **A**: a base amadurece na Senbonzakura |

### O que revisa algo já decidido

- **"Visual congelado"** (`CLAUDE.md`): IF-2.
- **"Nozarashi 100% preservada intacta"** (`00-INDICE-CANONICO`): IF-9.
- **Tempo do servidor:** RV-1 prometia que ele não mudaria. A pausa cumpre isso. **IF-4 é outra coisa** e muda quando o dano cai.
- **Nada mais.** M06-02S (dano não interrompe), M06-06I (cancelamento por técnica) e M14-03A (forma além da cor) são seguidos. O aviso cumpre a exigência de sinal do M09, seção 8.13.

## 10. Plano de implementação

Depois da postura de combate, porque as duas mexem em combo, pose e `NetworkHandler`.

**Base comum (um subagente, primeiro)**

| Arquivo | Conteúdo |
|---|---|
| `common/visual/FlowTimeline`, `FlowPathMath` | Tempos por estilo e curva, sem classe de cliente |
| `common/network/s2c/FlowCastS2C`, `FlowTaskS2C`, `ImpactS2C`, `AreaWarningS2C`; `NetworkHandler` | Pacotes |
| `client/comfort/VisualComfort`, `FlashBudget`; `ClientVisualConfig` | Opções e limite de clarões |
| `client/flow/FlowRenderer`, `FlowBody`, `FlowStyle` | Desenho e níveis de detalhe |
| `client/impact/ImpactClock`; `client/ground/GroundGlyph` | Pausa; aviso e marca com o mesmo desenho |
| `lang/pt_br.json`, `en_us.json` | Todos os textos |

**Fatias paralelas**

| Fatia | Arquivos |
|---|---|
| 1. Senbonzakura | `client/flow/style/PetalStyle`, `SenbonzakuraTechniqueService`, `SenbonPetalEffects`, `SignatureChoreography` |
| 2. Impacto | `client/impact/*`, `SenbonCombatVisuals`, `BetterCombatCompat`, reação do alvo |
| 3. Aviso | `client/ground/style/*`, `StoryBossEntity`, `StoryMenosEntity`, `StoryGrandFisherEntity`, `StoryRenjiEntity` |
| 4. Conforto | Tela de opções, `CinematicDirector`, `HollowBossEntranceEffects`, entradas de Bankai |
| 5. Hyōrinmaru, parte fácil | `IceDragonRenderer`, `ElementalActionVisuals` |

Ryūjin, Quincy e Benihime vêm numa segunda rodada, uma fatia cada. `SignatureChoreography` só pode ser tocada pela fatia 1 na primeira rodada.

**GameTests novos**
- cada estilo: o dano cai exatamente nos ticks da tabela, com o total de antes;
- nenhum estilo tem dois acertos no mesmo alvo a menos de 11 ticks;
- cancelar, morrer, trocar de forma ou de dimensão para o dano e encerra o fluxo;
- alvo que morre ou some não quebra a técnica;
- os pacotes vão e voltam; valor inválido é recusado;
- a curva passa pelo alvo no tick do acerto, não tem salto, e dá o mesmo resultado a 30, 60 e 144 quadros;
- a pausa alcança o tempo real antes do acerto seguinte;
- a área do aviso é igual à do dano, e o fim é igual ao preparo, com dificuldade;
- `FlashBudget` recusa o quarto clarão em um segundo;
- **toda partícula do mod tem quem a desenhe**, e não há duas classes de registro com o mesmo nome no pacote. A segunda parte já é coberta por `EventSubscriberNamesRegression`.

Mudam de tempo, por decisão, os testes atuais da Senbonzakura que contam dano no tick zero. Isso só pode acontecer com IF-4 aprovada, e a verificação continua tão rígida quanto antes.

**Captura:** `-PfluxoQa=true`, em `run/fluxo-qa`. Reaproveita a gravação em tempo exato deste estudo: um arquivo de cenas, um vídeo por cena e o tick de cada dano no log.

## 11. Riscos

| Risco | Cuidado |
|---|---|
| Custo por quadro ainda acima da meta | Primeiro item da base; sem cumprir a meta, não entra |
| Shader esconder a fita ou o aviso | Testar com Oculus antes da fatia 3; a forma cortada é a reserva |
| Técnica mais lenta parecer mais fraca | IF-5: medir em luta real antes de ajustar |
| Rede lenta separar imagem e dano | O cliente parte do tick do servidor; medir com 150 ms simulados |
| Conflito com a postura | Começar só depois dela |
| Terreno irregular | O protótipo é plano. O aviso precisa seguir o relevo e parar na borda |

## 12. O que não entra

- Cinemáticas novas (RV-3 a RV-5 esperam os chefes do próximo arco).
- Mudança de dano, custo ou recarga. Só o tempo do dano, com IF-4.
- Combo novo para a Nozarashi, técnicas de Hakuda ou Kidō.
- Sons. Impacto precisa deles, e merecem pedido próprio.

## 13. O que não foi verificado

- **Os vídeos de referência não abriram nesta sessão.** Usei a decupagem já registrada. A comparação de nível com eles é pela descrição, não lado a lado.
- Placa de vídeo real, Oculus, Shimmer, dois jogadores e latência.
- Terreno irregular, alvo em movimento e o fluxo em lugar fechado.
- A pausa foi aplicada ao fluxo e à pose de quem bate. **Falta a pose do alvo.**
- Rastros por arma, reação do alvo, quadro de impacto e os avisos de Benihime, Nozarashi, Quincy e Hollow são projeto, sem protótipo.
- O aviso foi gravado só como desenho, sem técnica ligada a ele.
- A liberação da Shikai da Nozarashi não foi gravada.

## 14. Resultados da etapa 1: desempenho e ajuste de imagem (22/12/2026)

**A meta da seção 3 é cumprida na média, em todas as distâncias, com o ajuste de imagem aplicado.** Alguns quadros isolados ainda passam dela (p95, abaixo). Tudo foi feito numa cópia fora do repositório: nenhum código entrou.

| Arquivo em [`etapa-1/`](impacto-e-fluidez/etapa-1/) | O que mostra |
|---|---|
| **`lado-a-lado-2-terceira-pessoa-do-jogo.mp4`** | Comece por este: hoje, protótipo e nova, na câmera real do jogo |
| `lado-a-lado-1-lateral.mp4`, `lado-a-lado-3-primeira-pessoa.mp4` | O mesmo, na câmera do estudo e em primeira pessoa |
| `nova-*.mp4` | A versão nova sozinha, em 1280×720 |
| `01` a `03` (`.jpg`) | As três versões nos mesmos ticks |
| `04-alvo-visivel.jpg` | O alvo entre os ticks 11 e 18, protótipo e nova |
| `etapa-1-fluxo.patch` | O código desta etapa, **não aplicado**. Base: commit `ae0551c4` (`git apply`, sempre numa cópia). Conferido em cópias limpas de `ae0551c4` e de `71a3ba0c`. Já contém o protótipo: não some com `prototipo-fluxo.patch`. A versão nova liga com `-Plab=1 -Plab.proto=true -Plab.new=true`; `-Plab.bench=true` mede em vez de gravar |

### Desempenho

Milissegundos por quadro, um uso ativo, ticks 0 a 57. "Nosso" é o cálculo das pétalas mais o envio dos vértices: é o que a meta mede. "Desenho" é a placa simulada por software, que numa placa real sai do processador.

| Distância | Meta | Protótipo: nosso, média / p95 | **Nova: nosso, média / p95** | Nova: desenho, média / p95 | Pétalas, protótipo → nova |
|---|---|---|---|---|---|
| Perto (~7 blocos) | 1,0 | 1,43 / 2,08 | **0,61 / 0,89** | 0,59 / 0,84 | 1.466 → 1.328 |
| Primeira pessoa | 1,0 | 1,20 / 1,90 | **0,55 / 0,85** | 0,80 / 1,14 | 1.156 → 1.233 |
| 24 blocos | 0,5 | 1,39 / 1,97 | **0,37 / 0,53** | 0,34 / 0,47 | 1.461 → 601 |
| 48 blocos | 0,1 | 1,27 / 1,69 | **0,07 / 0,13** | 0,06 / 0,10 | 1.461 → só o corpo |
| Perto, **primeiro uso** da sessão | 1,0 | 2,95 / 5,36 | **0,72 / 1,46** | 0,60 / 0,89 | |

- **Máquina:** 4 núcleos virtuais Xeon a 2,1 GHz, Java 17, Mesa llvmpipe, 960×540, distância de visão 5. Mesmo palco, mesmas cenas e nenhum vídeo sendo gravado durante a medição.
- **Amostra:** 254 quadros perto, cerca de 85 em cada uma das outras linhas. A contagem de pétalas inclui as soltas.
- **Os 2,2 a 4,6 ms do estudo eram o total**, com o desenho por software junto. No mesmo critério, perto, em regime: 2,20 ms no protótipo e 1,20 na nova.
- **Onde o p95 passa da meta:** 24 blocos (0,53), 48 blocos (0,13) e o primeiro uso perto (1,46).
- A alocação caiu de 560 a 1.100 KB por quadro para cerca de 1 KB.
- **Primeiro uso:** sem cuidado, custava 1,57 ms de média, porque o Java ainda não tinha otimizado o laço. Agora a técnica é calculada sem aparecer nos 5 s após entrar no mundo. Isso custa ~216 ms no total, ~2 ms por tick.
- A marca no chão (`GroundGlyph`) não entra nesta conta.

**De onde veio o ganho:** arrays simples no lugar de objetos; conta feita no espaço da câmera, com a matriz aplicada só às amostras da curva; seno e cosseno de cada pétala calculados uma vez; e dois desenhos por quadro.

### Imagem

| Pedido | O que mudou |
|---|---|
| Cabeça bem mais clara | Pétalas próprias, quase brancas, e um halo suave. Brilho das partes claras (p95, de 0 a 255): 176 → 222 na lateral, 183 → 224 em primeira pessoa |
| Sem virar clarão | Branco estourado: no máximo 0,44% da tela. O halo enfraquece diante do alvo e perto da câmera |
| Meio mais cheio | Um corpo **opaco** de pétalas sob as soltas, no lugar da fita translúcida |
| Alvo visível | O fluxo abre espaço para o corpo inteiro do alvo, e não só para o peito |

**Dois defeitos do protótipo, achados quadro a quadro:**
1. O braço direito cobria a cabeça e o peito do alvo por ~14 quadros (0,23 s) antes do primeiro acerto. O estudo não tinha visto.
2. Na câmera real do jogo, a espiral subia até a cabeça e tampava a visão do próprio jogador. Agora reúne na altura da cintura. Em primeira pessoa, reúne à frente e embaixo, com um braço para cada lado.

O dano não mudou: ticks 14, 25 e 36, com 4,72 por acerto.

### Régua (seção 7)

Notas minhas, quadro a quadro, a 60 quadros por segundo.

| Critério | Hoje | Protótipo | **Nova** | Por quê, na nova |
|---|---|---|---|---|
| Antecipação | 0 | 2 | **2** | Primeiro dano no tick 14, com pose e reunião das pétalas |
| Caminho | 0 | 2 | **2** | Corpo contínuo, da espada ao alvo e de volta |
| Contato | 0 | 1 | **1** | O risco do corte só aparece ~2 ticks depois do dano, preso pela pausa. O alvo só tem a reação padrão do Minecraft |
| Acomodação | 1 | 2 | **2** | Volta para a espada; as soltas caem e encolhem |
| Ritmo | 0 | 2 | **2** | Três corpos fora de sincronia, com fases distintas |
| Leitura | 2 | 0 | **1** | Alvo principal visível. Em primeira pessoa, o fluxo cobre as pernas dele e os alvos ao lado por alguns quadros |
| **Total** | **3** | **9, com um zero** | **10** | Passa no aceite: 9 e nenhum zero |

O protótipo tinha recebido 11 no estudo. **Corrijo para 9 com um zero**, pelo alvo coberto e pelo contato atrasado: ele não passaria no aceite.

### O que ainda fica abaixo da referência

- **Contato fraco.** Falta o golpe pesar: reação do alvo, corte no tick exato e rastro. É o RV-1, na etapa 2.
- **O aviso no chão e a chegada do personagem junto ao alvo não existem aqui.** Na referência, os dois ajudam a contar o golpe.
- **O dono fica coberto da cintura para baixo por ~0,4 s** na saída, visto de trás.
- **De frente para a câmera, a cabeça vira um tufo redondo** e perde a ponta.
- **A luz não alcança o cenário:** o fluxo brilha, mas chão e personagens não respondem.

A comparação usa a decupagem escrita das referências: os vídeos não foram abertos nesta etapa.

### Não verificado

Placa de vídeo real, Oculus e outros shaders, dois jogadores, rede lenta, vários usos ao mesmo tempo, alvo em movimento, terreno irregular e lugar fechado. O halo usa mistura aditiva e é o novo ponto de risco com shaders; o corpo e as pétalas são recortados. As opções de conforto ainda não estão ligadas ao halo: entram com a base comum.

## 15. Etapa 2, parte A: base comum e conforto visual

**A base do fluxo e as opções de conforto estão no mod. Nenhuma técnica mudou ainda:** as da Senbonzakura entram na parte C.

### O que entrou

| Peça | O que faz |
|---|---|
| `FlowTimeline`, `FlowPath`, `FlowStage`, `PetalChoreography` | Tempos, curva e coreografia, sem classe de cliente. Os testes percorrem a mesma curva que o jogador vê |
| `HitPause`, `ImpactClock` | Conta da pausa no acerto e quem a vê. Só falta ligar nas poses (parte B) |
| `WarningArea`, `GroundGlyph` | A área do dano e o desenho usam a mesma conta. Círculo, meio círculo e linha; sete motivos (parte D liga aos ataques) |
| `FlowCastS2C`, `FlowTaskS2C`, `ImpactS2C`, `AreaWarningS2C` | Quatro pacotes, com valor inválido recusado. Protocolo 2.42 → 2.43 |
| `FlowRenderer`, `FlowStyle`, `PetalStyle` | O motor da etapa 1, separado da aparência de cada poder |
| `VisualComfort`, `FlashBudget` | As opções e o limite de três clarões por segundo |

- **Tetos:** 2.600 pétalas no total; o que passar perde um nível, começando pelo mais longe. As opções de partículas do Minecraft valem: metade em "Reduzidas", 15% em "Mínimas".
- **Cancelar não faz sumir:** o corpo termina de entrar na cabeça, onde ela estava.
- **Pausa:** só quem bateu e quem apanhou a veem (IF-6). O risco do corte já responde ao tempo real, e não ao tempo segurado.

### Conforto

Cinco opções, em **Mods → Bleach Mod → Config** ou no botão da tela de **Acessibilidade** do Minecraft. Na primeira abertura, copiam o que o jogador já escolheu no Minecraft.

| Onde | O que mudou |
|---|---|
| Halo do fluxo | Segue "Clarões": 100%, 40% (de fábrica) ou nada |
| Entrada do Berserk | Três clarões em vez de quatro (a pancada do tick 40 não pisca mais). A erupção vai a 60%, sem branco |
| Tremor | Nozarashi, chefes Hollow, uivo e Garganta obedecem à opção |
| Movimento reduzido | Sem tremor nem câmera dirigida nas entradas de Bankai, no golpe do Higashi e na Rukia. Metade das pétalas soltas. Tempos e regras não mudam |

`orderCameraShake` continua valendo para as ordens, por cima da opção geral.

### Imagens, em [`parte-a/`](impacto-e-fluidez/parte-a/)

| Arquivo | O que mostra |
|---|---|
| `01-halo-por-opcao.jpg` e `fluxo-completos-reduzidos-desligados.mp4` | O mesmo fluxo com as três opções de clarão, com movimento reduzido e cancelado no meio |
| `02-berserk-por-opcao.jpg` e `berserk-por-opcao.mp4` | A entrada do Berserk com tudo completo, de fábrica, e com clarões desligados e movimento reduzido |
| `03-telas.png` | A tela de opções e o botão na Acessibilidade, em 854×480 |
| `04-aviso-contraste.jpg` | O aviso de área em gelo, normal e em alto contraste |

Para gravar de novo: `./gradlew runClient -PfluxoQa=true -PfluxoQaCases=<arquivo> -PfluxoQaOut=<pasta>`. O formato das cenas está no topo de `FluxoQaBootstrap`.

### Testes e medição

- GameTests: **650 de 650, duas vezes, com o mundo apagado.** `regressionTest`: **242** cenários, 11 novos: a cabeça chega ao alvo no tick de cada acerto, a curva é igual a 30 e 144 quadros por segundo, a pausa alcança o tempo real, os pacotes vão e voltam, e o quarto clarão em um segundo é recusado.
- Custo do nosso cálculo por quadro, média / p95, na mesma máquina e no mesmo palco da etapa 1 (o envio dos vértices agora conta no desenho):

| Distância | Meta | Em regime | Primeiro uso |
|---|---|---|---|
| Perto | 1,0 ms | 0,74 / 0,96 | 0,80 / 1,00 |
| 24 blocos | 0,5 ms | 0,42 / 0,59 | 0,53 / 0,87 (só 17 quadros) |
| 48 blocos | 0,1 ms | 0,07 / 0,11 | 0,10 / 0,14 |

Perto ficou acima dos 0,61 ms da etapa 1. A máquina variou até 20% entre medições iguais, então não dá para dizer se foi o código. O p95 de 24 e 48 blocos ainda passa e é trabalho da parte C.

### Não verificado

Placa de vídeo real, shaders, dois jogadores e rede lenta. A importação das opções do Minecraft foi testada como conta, não numa instalação antiga de verdade. O tremor não foi medido em vídeo, nem a câmera das entradas de Ryūjin, Hyōrinmaru, Senbonzakura, Benihime, Quincy, Higashi e Rukia com movimento reduzido: só a do Berserk foi gravada. Narrador e teclado usam os componentes do Minecraft, mas não foram ouvidos nem percorridos.

## 16. Etapa 2, parte B: impacto do golpe básico

**Todo golpe básico de espada tem rastro, pausa, reação do alvo e marca no chão, e tudo isso acontece quando a lâmina toca o corpo.** Vale também para a Nozarashi. Dano, alcance e tempo de ataque são os mesmos, e as técnicas não mudaram. Esta é a segunda versão: a primeira reagia antes de a lâmina chegar e tinha rastros chapados.

### O que entrou

| Peça | O que faz |
|---|---|
| Contato medido (`BladeContact`) | O dano continua no tick de hoje. Pausa, inclinação, marca, vermelho e o chute das pernas esperam a lâmina desenhada entrar no corpo, por no máximo 3 ticks (4,4 na Nozarashi). Se ela passa ao lado sem tocar, vale o momento mais próximo. Sem lâmina na tela, vale uma espera fixa por golpe |
| Pausa no acerto | 1,3 tick no golpe leve e 2 no da Nozarashi. Segura o quadro do contato, e só quem bateu e quem apanhou a veem |
| Reação do alvo | O corpo inclina para longe do golpe e volta em 4 ticks: 11° no leve, 19° no pesado, menos em gigantes |
| Marca no chão | Corte, geada, queimadura ou cratera. A cratera abre quando a lâmina chega ao chão |
| Vermelho do dano | Metade da força de antes (IF-10). Se outro mod mexer no mesmo ponto, o jogo abre com o vermelho dele |

**Rastros:** curva sem quina, fina nas duas pontas, que se desfaz a partir da ponta mais velha. Por cima vai um brilho leve, que obedece à opção de clarões.

| Arma | Desenho |
|---|---|
| Katana | Fio branco com gradiente de aço |
| Senbonzakura | Fluxo de pétalas inteiras; algumas se soltam |
| Hyōrinmaru | Facetas de gelo que soltam estilhaços |
| Ryūjin | Núcleo claro, línguas de fogo na borda e brasas que sobem |
| Benihime | Dois fios num arco só |
| Nozarashi | Ar rasgado, borda quebrada, poeira e lascas |

Na estocada, a ponta quase não anda: o rastro vira uma lança ao longo da lâmina. O rastro só começa quando a lâmina avança; o preparo não deixa traço.

- **Quem anuncia é o servidor**, uma vez por golpe que causou dano. Golpe sem dano e dano de técnica não anunciam nada.
- **Em primeira pessoa** a lâmina chega antes do dano, até 1,3 tick nesta medição. Por isso a pose segura no contato sem esperar o servidor, e a reação aparece com a lâmina ainda no corpo. Se o golpe não causar dano, a pose segura do mesmo jeito, mas não há reação.
- **Nozarashi:** o sangue, o som de bigorna e a cratera da martelada saem 3 ticks depois do dano, com a lâmina no corpo. O dano continua no clique. A cratera usa o lugar do alvo e o tamanho do momento do golpe, então quebra os mesmos blocos; se o jogador sair do mundo ou trocar de dimensão nesses 3 ticks, ela não abre. O disco branco atrás do alvo era a explosão do Minecraft: no golpe comum, deu lugar a poeira clara e lascas ([`05-nozarashi-sem-disco.jpg`](impacto-e-fluidez/parte-b/05-nozarashi-sem-disco.jpg)). Nas técnicas ela continua. O arco branco do Minecraft também não aparece mais nessa arma.
- **Relógio próprio:** o servidor reacerta o tempo do mundo a cada segundo, e isso podia rasgar uma pausa de 1 tick. A pausa e o rastro contam os ticks do próprio cliente.
- **Punhos:** têm pausa e reação, sem rastro nem marca. **Criaturas do GeckoLib** não inclinam.
- **Quadro de impacto** não entrou: é só das técnicas de ápice.

### Diferença entre contato e reação, em ticks

Medida nas gravações com alvo parado, a 60 quadros por segundo. "Na tela" desconta o tempo que a pausa segurou a lâmina. Meta: até 0,5.

| Arma | Golpe | 3ª pessoa: contato após o dano | 3ª pessoa: diferença | 1ª pessoa: contato após o dano | 1ª pessoa: diferença real | 1ª pessoa: na tela |
|---|---|---|---|---|---|---|
| Katana | corte da direita | +1,44 | +0,15 | -0,87 | +0,87 | +0,15 |
| Katana | corte da esquerda | +1,01 | +0,15 | -0,53 | +0,53 | +0,15 |
| Katana | estocada | +0,81 | +0,15 | -0,87 | +0,87 | +0,15 |
| Senbonzakura | corte da direita | +1,58 | +0,08 | -0,69 | +0,69 | +0,01 |
| Senbonzakura | corte da esquerda | +1,40 | +0,15 | -0,36 | +0,36 | +0,02 |
| Senbonzakura | estocada | +1,38 | +0,15 | -0,70 | +0,70 | +0,02 |
| Hyōrinmaru | estocada | +1,70 | +0,15 | -0,35 | +0,35 | +0,01 |
| Hyōrinmaru | corte da esquerda | +2,10 | +0,15 | +1,22 | +0,10 | +0,10 |
| Hyōrinmaru | corte da direita | +1,43 | +0,15 | +1,36 | +0,15 | +0,15 |
| Ryūjin | corte de cima | +0,79 | +0,15 | +3,00 | 0,00 | 0,00 |
| Ryūjin | corte da direita | +1,74 | +0,15 | -1,21 | +1,21 | +0,15 |
| Ryūjin | estocada | +1,29 | +0,05 | -1,25 | +1,25 | +0,15 |
| Benihime | 1ª estocada | +1,09 | +0,15 | -1,01 | +1,01 | +0,01 |
| Benihime | 2ª estocada | +0,98 | +0,02 | -0,52 | +0,52 | +0,15 |
| Benihime | corte | +1,15 | +0,15 | -0,60 | +0,60 | +0,15 |
| Nozarashi | martelada | +2,88 | +0,12 | +2,50 (espera fixa) | não medida | não medida |

Somando alvo parado e andando, nas duas câmeras: 66 golpes, 56 com toque medido, 5 com a lâmina passando ao lado, 3 da Nozarashi em primeira pessoa (espera fixa, sem medição) e 2 que chegaram ao limite. Maior diferença na tela: 0,15.

### Conforto e interface

- **Nomes com movimento reduzido:** Ryūjin, Benihime, Senbonzakura, Quincy e Hyōrinmaru voltam a mostrar o nome do ataque, acima da barra de técnicas. Só a legenda volta. Se a câmera foi desligada por outra opção, ou se o jogador andou, atacou ou apanhou, continua como era: sem nome.
- **Barra de combate:** os nomes das técnicas sobem quando há mensagem do jogo, como "Zanpakuto liberada". Nome comprido não é mais cortado: usa mais largura e, se ainda não couber, encolhe.
- **Fogo gigante na entrada da Ryūjin:** com a câmera dirigida, ele não aparece na gravação, porque a câmera fica fora das chamas. Com movimento reduzido a câmera fica no jogador, no meio delas. Agora, nesse modo, partícula a menos de 2,5 blocos da câmera não é desenhada durante a entrada.
- **Partículas do próprio poder em primeira pessoa:** as que nascem a menos de 1,6 bloco do olho do dono não são desenhadas para ele: aura da Ryūjin e da Hyōrinmaru, sangue e fumaça da Nozarashi, pétalas da Senbonzakura. Partículas do Minecraft, de outros mods e de outros jogadores não mudam, e os outros continuam vendo tudo. Isso usa um pacote novo, `OwnParticlesS2C` (protocolo 2.44).
- **"O limite de 3 clarões por segundo vale sempre" não era verdade para tudo.** Ele cobre só os clarões de tela cheia. O texto agora diz "clarões de tela".
- **Efeitos de mundo acima de 3 por segundo** (levantamento por leitura do código, nada foi mudado): só as riscas do Shunpo (`ShunpoVisuals`), que saltam cerca de 13 vezes por segundo durante 0,25 s, numa área pequena e sem mudar de brilho. A Hydra fica no limite, com três impactos em 1 s. A Ryūjin chega a 1,8 por segundo.

### Imagens, em [`parte-b/`](impacto-e-fluidez/parte-b/)

Nos vídeos por arma: antes à esquerda e depois à direita; terceira pessoa em cima e primeira embaixo; alvo parado, alvo andando e câmera lenta dos dois. O "antes" foi gravado a 30 quadros por segundo e o "depois" a 60.

| Arquivo | O que mostra |
|---|---|
| `1-katana.mp4` a `6-nozarashi.mp4` | Antes e depois de cada família de arma |
| `7-pausa-katana.mp4` e `8-pausa-nozarashi.mp4` | Pausa desligada e ligada |
| `contato-<arma>-terceira-pessoa.jpg` e `contato-<arma>-primeira-pessoa.jpg` | Cada golpe da sequência, de 2 ticks antes a 3 depois do contato |
| `01-terceira-pessoa-alvo-andando.jpg` e `02-primeira-pessoa-alvo-parado.jpg` | As seis armas, antes e depois, em volta do contato |
| `03-pausa-ligada-e-desligada.jpg` | A pausa, quadro a quadro |
| `04-legendas-com-movimento-reduzido.jpg` | Ryūjin e Senbonzakura em 1280×720 e 854×480 |

### Testes e medição

- GameTests: **655 de 655, duas vezes, com o mundo apagado**, em duas cópias do projeto lado a lado. Cinco são novos: o golpe é anunciado uma vez, com a direção certa; o da Nozarashi é pesado; golpe sem dano e dano de técnica não são anunciados; a explosão da martelada espera a lâmina, e o dano não; as partículas do dono chegam iguais.
- `regressionTest`: **245** cenários, três novos: a reação segura e depois assenta; o nome do ataque fica fora das barras; e a reação começa com a lâmina no corpo, nunca no preparo, de 20 a 240 quadros por segundo.
- Dano medido nos vídeos, antes e depois: o mesmo valor (5,9 selada, 7,1 liberada) e o mesmo intervalo entre golpes, 13 ticks nas espadas e 20 na Nozarashi. O começo da sequência varia 1 ou 2 ticks de uma gravação para outra, com e sem a mudança, porque cliente e servidor não andam sempre juntos.
- Custo do rastro por quadro, em ms, média / p95, no processador (sem placa de vídeo):

| Jogadores atacando | Arma | Cálculo | Envio | Quadriláteros |
|---|---|---|---|---|
| 1 | Katana | 0,42 / 0,83 | 0,28 / 0,26 | 78 |
| 1 | Ryūjin | 0,37 / 1,12 | 0,18 / 0,33 | 95 |
| 1 | Senbonzakura | 0,30 / 0,55 | 0,12 / 0,20 | 88 |
| 4 | Katana | 0,57 / 1,05 | 0,53 / 0,45 | 312 |
| 4 | Ryūjin | 0,68 / 2,61 | 0,43 / 0,72 | 380 |
| 4 | Senbonzakura | 0,29 / 0,72 | 0,34 / 0,33 | 349 |

### Não verificado

Placa de vídeo real, shaders, dois jogadores de verdade (na medição, os outros três são bonecos do cliente), rede lenta e terreno irregular. Em primeira pessoa, a Nozarashi usa o braço do Minecraft, separado do mundo: a espera de 2,5 ticks é fixa, ajustada pela imagem, e não medida. As legendas da Benihime, Hyōrinmaru e Quincy com movimento reduzido usam o mesmo código, mas não foram gravadas. O painel opcional de guia, se ligado, pode encostar no nome mais longo.

---

## 17. Etapa 2, parte C: as quatro técnicas da Shikai da Senbonzakura

**As quatro técnicas usam o corpo de fluxo, e cada acerto cai no mesmo tick em que a cabeça das pétalas chega ao alvo.** Dano por acerto, número de acertos, alcance, custo e recarga são os de antes. A forma selada usa as mesmas quatro técnicas, então mudou junto. A Bankai não mudou.

| Arquivo em [`parte-c/`](impacto-e-fluidez/parte-c/) | O que mostra |
|---|---|
| **`00-corrente-de-perto.jpg`** | Comece por esta: pernas à vista em terceira pessoa, centro livre em primeira |
| `1` a `4` (`-antes-e-depois.mp4`), `01` a `04` (`.jpg`) | Cada técnica, antes e depois, nas duas câmeras |
| `5-alvo-andando.mp4`, `05-alvo-andando.jpg` | O alvo anda de lado e o jogador o acompanha com a mira |
| `6-terreno-irregular.mp4`, `06-terreno-irregular.jpg` | Degraus e buracos entre os dois |
| `07-conforto-e-selada.jpg` | Clarões desligados com movimento reduzido, e a forma selada |
| `08-cor-das-petalas.jpg` | Etapa 1, primeira versão desta parte e versão final, nos mesmos ticks e nas duas câmeras |

**Cor:** a primeira versão desta parte saiu vinho, com contorno escuro. Voltou ao rosa da etapa 1: cabeça quase branca, meio rosa claro e cheio, só a cauda escura. Só mudaram a textura e a cor; forma, tempo e número de pétalas são os mesmos.

### Quando o dano cai

É a IF-4. **O que muda no jogo é esta tabela.** Tempos em ticks (20 = 1 s).

| Técnica | Dano antes | Dano agora | Técnica ocupa: antes → agora | Dano por acerto na medição |
|---|---|---|---|---|
| Corte | 0 a 5, conforme o lado | **8 a 13; bem à frente, 10** | 6 → 14 | 8,27, um por alvo, antes e agora |
| Corrente concentrada | 0, 12 e 24 | **14, 25 e 36** | 25 → 38 | 4,72, três vezes, antes e agora |
| Convergência | 12, 32 e 52 | **12, 32 e 52: igual** | 12 → 12 | 3,54, três vezes, antes e agora |
| Proteção | protege desde o tick 0 | **protege desde o tick 0: igual** | não ocupa | não causa dano |

- **Corte:** a varredura é a mesma, da direita para a esquerda. Ela sai de onde o jogador está e olha no tick 8, e não no momento do clique.
- **Corrente:** segue a mira, como antes. O dano continua valendo para quem está na linha no tick do acerto. Oito ticks antes de cada acerto, as pétalas escolhem o mais próximo da linha.
- **Consequência aceita na IF-4 e na IF-5:** o alvo ganha tempo para sair, e o jogador fica mais tempo preso ao Corte e à Corrente. O efeito em luta real não foi medido.

### Os cinco ajustes

| Ajuste | Como ficou |
|---|---|
| Contato no tick do dano | O pacote sai no tick do servidor, com a idade do uso, e os dois lados contam o mesmo tempo. O corte luminoso, a inclinação, as pétalas que saltam e a pausa começam com a cabeça no alvo. Só aparecem se o servidor confirmou dano |
| Cabeça, pétalas e ponta | Pétalas redesenhadas com o dobro da resolução, veio e entalhe. O contorno é um rosa pouco mais escuro que o miolo. A cabeça termina numa ponta de duas pétalas cruzadas, que continua afiada vista de frente |
| Saída em terceira pessoa | Um laço de cada lado do corpo, em vez de um anel na cintura. As pernas ficam à vista |
| Primeira pessoa | Os laços ficam embaixo, nos cantos. O meio da tela fica livre até a cabeça chegar ao alvo |
| Desempenho | p95 dentro da meta a 24 blocos e no limite dela a 48 (tabela abaixo) |

**Por técnica:**
- **Corte:** recuo para trás do ombro e duas frentes no mesmo ângulo, uma na distância do alvo e outra no resto do alcance.
- **Convergência:** as pétalas abrem, fecham no alvo a cada acerto e giram em volta dele entre um e outro. Seguem o preso mais próximo do centro; os outros continuam com as partículas de antes. Sem ninguém preso, voltam para a espada.
- **Proteção:** um anel aberto no meio, na frente do jogador, que anda e vira com ele. Fecha em cerca de 4 ticks. Quando segura um golpe, engrossa por um instante, solta pétalas e um risco claro marca o ponto.
- **Terreno:** a cabeça sobe degraus de até 3 blocos em vez de atravessá-los.

### Contato medido, em ticks

Dano recebido pelo cliente contra a cabeça no centro do alvo principal, a 60 quadros por segundo. Um quadro vale 0,33 tick.

| Situação | Acertos | Maior diferença |
|---|---|---|
| Alvo parado, nas duas câmeras e de lado | 27 | 0,34 |
| Alvo andando | 21 | 0,34 |
| Terreno irregular, com alvo andando | 17 | 0,29 |

- A reação espera a cabeça quando o aviso chega antes dela.
- **Alvos secundários:** no Corte, a varredura cruza cada um no tick dele, com até 1 tick de diferença. Na Corrente e na Convergência, a cabeça vai ao alvo principal. Os outros recebem o corte e as pétalas no tick certo, mas a cabeça passa a até 1,5 bloco na Corrente, e mais longe na Convergência.

### Régua (seção 7)

Notas minhas, quadro a quadro, a 60 quadros por segundo. O número entre parênteses é o de antes.

| Critério | Corte | Corrente | Convergência | Proteção |
|---|---|---|---|---|
| Antecipação | 2 (0) | 2 (0) | 2 (1) | não se aplica: protege na hora |
| Caminho | 2 (1) | 2 (0) | 2 (0) | 2 (0) |
| Contato | 2 (1) | 2 (0) | 2 (1) | 2 (0) |
| Acomodação | 2 (1) | 2 (1) | 2 (1) | 2 (1) |
| Ritmo | 2 (0) | 2 (0) | 2 (0) | 2 (0) |
| Leitura | 1 (2) | 1 (2) | 1 (2) | 2 (1) |
| **Total** | **11 (5)** | **11 (3)** | **11 (5)** | **10 de 10 (2)** |

A Leitura fica em 1 nas três primeiras porque o alvo principal está sempre visível, mas os do lado ficam cobertos por alguns quadros. Com alvo andando e em terreno irregular as notas são as mesmas: o contato e o caminho se mantêm.

### Desempenho

Milissegundos por quadro, média / p95, de todos os usos juntos. "Cálculo" é o que a meta mede. Mesma máquina da seção 14, 960×540, sem gravar vídeo.

| Distância | Meta por uso | Corte | Corrente | Convergência | Proteção |
|---|---|---|---|---|---|
| Perto | 1,0 | 0,30 / 0,63 | 0,34 / 0,66 | 0,43 / 0,63 | 0,39 / 0,56 |
| 24 blocos | 0,5 | 0,16 / 0,39 | 0,20 / 0,35 | 0,22 / 0,34 | 0,19 / 0,28 |
| 48 blocos | 0,1 | 0,04 / 0,07 | 0,03 / 0,05 | 0,06 / 0,11 | 0,05 / 0,10 |

| Usos ao mesmo tempo | Cálculo, todos juntos | Envio | Pétalas |
|---|---|---|---|
| 3 Correntes, perto | 0,70 / 1,30 | 0,76 / 1,44 | 2.601 |
| 4 Correntes, perto | 0,54 / 1,16 | 0,66 / 1,32 | 2.599 |
| 4 Convergências, perto | 0,70 / 1,17 | 0,89 / 1,44 | 2.778 |
| 4 Correntes, 24 blocos | 0,46 / 0,94 | 0,48 / 0,93 | 1.543 |
| 4 Correntes, 48 blocos (medição anterior ao último corte de custo) | 0,08 / 0,17 | 0,09 / 0,19 | só o corpo |

- **Convergência a 48 blocos passa da meta por 0,01 no p95.** São diferenças do tamanho do ruído desta máquina.
- O teto de 2.600 vale para as pétalas presas ao corpo; as soltas entram na contagem e passam dele. O uso mais distante cai para o corpo sem pétalas, por isso quatro usos custam menos que três.
- Com vários usos, os outros jogadores são bonecos do cliente.
- **Rede:** um pacote por uso e mais um só quando o alvo muda, a técnica volta para casa, é cancelada ou a parede segura um golpe. O Corte mandava 6 pacotes de pétalas por uso, a Corrente 13 e a Proteção 12. Cada acerto confirmado manda o aviso curto da parte B.

### Testes

- GameTests: **662 de 662, duas vezes, com o mundo apagado**, em duas cópias do projeto. Sete são novos: o dano da Corrente e o da Convergência caem só nos ticks da tabela, com o mesmo valor; a Convergência segue o preso mais próximo e volta para casa se não prende ninguém; o Corte sai para onde o jogador olha no fim do preparo; sair da forma para a técnica e o dano; se o alvo some, as pétalas vão ao seguinte; e a Proteção vale desde o primeiro tick.
- Quatro testes que já existiam mudaram só de tempo, com a mesma exigência: `streamAndConvergenceDealDamage`, `shikaiCutCrossesRightTargetBeforeLeftTarget`, `sealedCutAndStreamUseExpandedRanges` e `streamKeepsFirstPulseWhenInitialTickIsDelayed`; o primeiro ainda ganhou a conferência de que não há dano antes da hora.
- `regressionTest`: **247** cenários. Dois são novos: voltar para a espada, virar e andar não rasgam o corpo; e a cabeça do Corte acompanha a varredura do dano, com até 1 tick, de -60° a 60°.
- **Teste da flecha Quincy** (`quincyArrowTrajectoryContinuityAndCancellation`): falhou às vezes, e a causa **foi encontrada na parte D**. A flecha voa 36 blocos por cima das cenas de outros testes e, às vezes, encontrava blocos deixados por eles. Não era a memória nem a flecha. O teste agora atira do alto, longe das outras cenas, e diz os valores se falhar. A exigência é a mesma.
- Protocolo de rede: **2.45**. Servidor e cliente precisam da mesma versão.

### Não verificado

Placa de vídeo real, shaders, dois jogadores de verdade, rede lenta, lugar fechado e o equilíbrio em luta. O anel da Proteção é preso ao jogador e pode atravessar uma parede colada a ele. A Corrente que erra o alvo segue a mira, mas só foi conferida por teste, não em vídeo.

---

## 18. Etapa 2, parte D: aviso de área e gelo da Hyōrinmaru

**Os sete ataques de área dos chefes avisam onde vão ferir e quando.** O contorno é a área real, e a frente encosta na borda no tick do dano, em qualquer dificuldade. Dano, alcance, custo, recarga e tempo do dano são os de antes.

| Arquivo em [`parte-d/`](impacto-e-fluidez/parte-d/) | O que mostra |
|---|---|
| **`01-chefes-de-cima.jpg`** | Comece por esta: as sete formas, do começo ao fim |
| `02-chefes-primeira-pessoa.jpg`, `03-chefes-antes-e-depois.jpg` | O que o jogador vê, e a comparação com antes |
| `1-menos.mp4`, `2-grand-fisher.mp4`, `3-renji.mp4` | Antes e depois, nas duas câmeras |
| `04-terreno-conforto-interrompido.jpg` | Terreno irregular, movimento reduzido sem clarões, alto contraste e ataque interrompido |
| `05-hidra.jpg`, `06-estacas.jpg`, `4-hyorinmaru.mp4` | Antes e depois do gelo |
| **`07-cero-linha.jpg`**, `6-cero.mp4` | A linha de mira do Cero, antes e depois, nas duas câmeras |
| `08-pisao.jpg` | O pisão do Menos sem o disco branco |
| **`09-tecnicas-como-rival.jpg`**, `5-tecnicas-como-rival.mp4` | As nove técnicas como o rival as vê, de cima e de dentro |

### Chefes

| Ataque | Forma e tamanho | Frente encosta na borda | No difícil |
|---|---|---|---|
| Menos, pisão | Círculo de 4,5 | tick 24 | 20 |
| Menos, Cero | Onde o feixe passa na altura do corpo: uma elipse em volta do ponto travado | aparece no 35, chega no 50 | 12 ticks de aviso |
| Menos, sucção | Círculo de 3, o que fere. O puxão alcança 10, mas não fere | tick 30; fica até o 60 | 27 |
| Grand Fisher, varredura | 120° de 4,5 | tick 14 | 12 |
| Grand Fisher, investida | A faixa inteira da corrida, até a primeira parede | tick 18; fica até o 30 | 15 |
| Renji, chicote | Faixa de 9 por 1,8 | tick 16 | 14 |
| Renji, varredura | Meio círculo de 6 | tick 22 | 19 |

- **O contorno conta o corpo do jogador.** Ele mostra onde os pés não podem estar. Por isso o chicote, de 1,2 de largura, tem 1,8 no chão.
- **O aviso lê o mesmo preparo do ataque**, com a dificuldade. Mudar um muda o outro.
- **Relevo:** cada pedaço fica na altura do chão. Onde há parede, buraco ou um canto que o ataque não alcança, o desenho para.
- **Interromper, matar ou tirar o chefe do mundo** desfaz o desenho na hora, sem clarão.
- Os anéis de partículas do pisão e da varredura do Renji saíram, porque o aviso os substitui.

### Linha de mira do Cero

- **Da trava (35) ao disparo (50)**, uma linha no ar vai da boca do Menos ao ponto travado e segue além dele, no eixo do feixe, até a primeira parede.
- **Começa como um fio e engrossa** até a largura do feixe, sem passar dela. Um trecho claro corre por ela e chega com o dano.
- **Para quem é mirado**, o que se vê são as duas bordas, que abrem para os lados e se juntam na boca do Menos. O meio da tela fica quase transparente.
- **Olhando reto**, a boca do Menos fica fora da tela, e as bordas são finas. Olhando para o Menos, lê-se melhor.
- Interromper ou matar o Menos apaga a linha em 5 ticks. Valem as mesmas opções de conforto. A elipse no chão ficou.

### Pisão e outras explosões

O disco branco era a partícula de explosão do jogo. No lugar dela saem poeira e lascas do próprio chão. A troca também foi feita na bomba do Shrieker e na pancada do `HollowBossEntity`, mas **essas duas não foram vistas em vídeo**.

### Quem vê

| Situação | O que aparece |
|---|---|
| O ataque pode ferir você | Contorno, enchimento e golpe |
| É a sua técnica | Contorno fino |
| Não pode ferir você: aliado, ou o chefe da missão de outro | Contorno fino e apagado |
| A mais de 48 blocos do centro | Nada. Quem chega perto depois também não vê |

**Conforto:** com movimento reduzido, o contorno aparece inteiro e some por igual. Sem clarões, o golpe não acende. O alto contraste usa branco e amarelo. O aviso não pode ser desligado.

### Técnicas de jogador

| Técnica | Área | Aviso até |
|---|---|---|
| Convergência (Senbonzakura) | Círculo de 5 | tick 12 |
| Abertura do Jardim | Círculo de 35 | tick 10 |
| Florescer do Jardim | Círculo de 35 | tick 16; no fim do prazo, entre 10 e 16 |
| Zona Glacial | Círculo de 10 na Shikai, 30 na Bankai | tick 10; fica até o 80 ou 120 |
| Sennen Hyōrō | Círculo de 10 | tick 40, quando o frio prende; o dano vem no 50 |
| Erupção de gelo | Cone de 32 | 42; a frente é a própria onda, que sai no 12 |
| Jōkaku | Círculo de 6 | tick 20; fica até o 120 |
| Shibari | Círculo de 10 | tick 20 |
| Costura Final | Círculo de 12 | tick 12; fica até o 60 |
| Corte que Racha o Mundo | Faixa de 30 por 5 | tick 21 |
| Sprenger | Círculo de 6 | tick 30; fica até explodir ou dissolver |

O alvo dessas técnicas é outro jogador. As nove primeiras foram gravadas com o aviso marcado como risco (a abertura do Jardim e a Zona Glacial vieram depois). A gravação achou três erros de desenho, já corrigidos:

- **Florescer do Jardim:** o círculo de 35 aparecia só em listras. Agora a área toda é preenchida.
- **Corte que Racha o Mundo:** a rachadura abria como uma cunha e pintava metade da faixa. Agora corre em ziguezague pelo meio.
- **Erupção e Sennen Hyōrō:** quem estava dentro da Erupção só via azul por mais de 3 segundos. Nas duas, as estacas a menos de uns 5 blocos da câmera ficam mais transparentes.

### Preparo de meio segundo (aprovado pelo usuário em 23/12/2026)

| Técnica | Primeiro dano antes | Agora | O que não mudou |
|---|---|---|---|
| Abertura do Jardim | tick 6 | tick 10 | Raio 35, dano 6. O Florescer continua liberado no 40 |
| Florescer no fim do prazo | 1 a 9 ticks depois de reativar | nunca menos de 10 | Prazo de 120 ticks para reativar. O último pode terminar até 10 ticks depois dele |
| Zona Glacial | 0 a 9 ticks, pelo relógio do mundo | tick 10, contado do uso | Dano a cada 10 ticks: 8 vezes na Shikai e 12 na Bankai, como antes |

- **Testes (23/12/2026):** 677 de 677 GameTests em duas cópias com o mundo apagado, e `regressionTest` com 248 cenários. Cinco são novos: a abertura fere no tick 10; a zona fere em 10, 20, 30 e assim por diante, usada em ticks diferentes do relógio do mundo, só dentro do contorno e com o mesmo número de golpes; cancelar apaga o aviso. Dois testes do Florescer tardio mudaram de tempo, e um deles agora exige que ninguém seja ferido antes de meio segundo.
- **A Zona Glacial conta do uso:** o último dano cai no tick 80 ou 120, e a zona dura esse tick a mais.
- **Vídeos e quadros:** em [`preparo-meio-segundo/`](impacto-e-fluidez/preparo-meio-segundo/). O jogador da gravação aparece como rival, para o aviso sair marcado como risco. O aviso termina de encher junto com o dano; na Zona da Bankai, um quadro (1/30 s) depois.
- **Neve sobre o aviso:** na Zona Glacial da Shikai, a neve cobre o meio do desenho aos poucos. A borda continua visível até o fim da gravação.
- **Parede e Zona Glacial:** o que protege é uma parede entre o alvo e o dono, que pode andar. Por isso o contorno mostra o círculo inteiro, sem recortar atrás de paredes.

### Ficaram sem aviso

| Ataque | Tempo | Por quê |
|---|---|---|
| Renji, combo | 8; o segundo golpe cai no 16 | Golpe comum: o corpo é o aviso. Fica como está |
| Salto Esmagador | a partir de 4 | O lugar só se sabe ao cair |
| Minami | — | Quem fere são os soldados, que andam |

### Hyōrinmaru

- **Hidra:** antes o pescoço encolhia depois do impacto. Agora se parte elo por elo, da cabeça para a base, em 12 ticks. Cada elo se solta, gira, cai e derrete. Com movimento reduzido, cai sem girar.
- **Estacas da Erupção:** passam 22% do tamanho, voltam um pouco abaixo dele e assentam em 13 ticks. Antes subiam devagar, por 8 ticks, depois do dano; agora estão inteiras em menos de 5.
- **Dano igual, nos mesmos ticks:** 24, 34 e 44 na Hidra; de 24 a 26 e 56 na Erupção, nas gravações de antes e de depois.

### Custo

Milissegundos por quadro, com o desenho por software junto. Mesma máquina das outras seções, 960×540.

| Cena | Média / p95 | Pedaços desenhados |
|---|---|---|
| 1 pisão | 0,27 / 0,54 | 1.079 |
| 4 pisões | 0,74 / 1,68 | 3.237 |
| 1 varredura do Renji | 0,31 / 0,57 | 992 |
| 4 varreduras do Renji | 0,96 / 1,89 | 3.062 |
| 4 investidas | 0,65 / 1,26 | 2.925 |
| 4 pisões, em primeira pessoa | 0,87 / 1,87 | 3.237 |
| Florescer, 35 blocos | 1,06 / 1,93 | 3.625 |

- **O relevo do círculo de 35 blocos, que custava 18 ms de uma vez, agora é dividido em uns 11 quadros**, do centro para a borda. O primeiro quadro, com a montagem, ficou entre 2,8 e 4,0 ms em 12 rodadas; os seguintes, perto de 2.
- **A frente nunca passa por um pedaço sem relevo:** o que já deveria aparecer é calculado na hora, mesmo acima do limite.
- **Sobram picos soltos** de 5 a 10 ms, e um de 22. Caem em quadros quaisquer, até em avisos pequenos e com o relevo já pronto. Nos picos medidos depois, a limpeza de memória do Java não estava rodando. Parecem da máquina, que desenha por software, mas não provei a causa.
- A primeira versão custava 6,4 ms no p95 com 4 pisões. Células vizinhas iguais viraram um desenho só.

### Testes

- GameTests: **672 de 672, duas vezes, com o mundo apagado**, uma cópia por vez. Dez são novos. Um confere a linha do Cero: mesmo eixo do feixe, e some ao interromper ou matar o Menos. Nos outros nove: em seis ataques, o chão em volta é coberto de alvos, e só quem está dentro do contorno é ferido, no tick em que a frente chega; interromper, matar ou remover o chefe apaga o aviso; ataque rápido demais não avisa; e a Convergência avisa até ser cancelada. A sucção não tem esse teste de área. Nas três dificuldades, o aviso do pisão termina junto com o preparo.
- **Dois testes antigos da Quincy** falharam uma vez cada nas rodadas desta parte. O da flecha está corrigido (seção 17). O outro, `convergenceWarnsThenDamagesOnlySixteenTargetsOnce`, falhou com o servidor 445 ticks atrasado; não achei a causa, e a mensagem agora diz quantos foram feridos. Nenhuma exigência mudou.
- **Um teste antigo da Ryūjin Jakka**, `spiritFlameExpiresInWorld`, falhou uma vez no fechamento, e as duas suítes foram refeitas. Causa provável, não provada: a chama vencida só é limpa com o pedaço do mundo carregado, e o teste não o mantinha carregado. Agora mantém; a exigência é a mesma.
- **Um erro achado por eles:** na investida, os cantos de cada passo do dano eram maiores que o contorno. O desenho foi corrigido; o dano não mudou.
- `regressionTest`: **248** cenários, um novo: a Hidra se parte da cabeça para a base e a estaca passa do ponto uma vez. O teste das áreas ganhou as quatro formas novas, a altura e os limites; o dos pacotes, oito valores inválidos.
- Protocolo de rede: **2.46**.

### Não verificado

- Placa de vídeo real, shaders, dois jogadores de verdade e rede lenta. O desenho no chão é translúcido e é o ponto de risco com shaders.
- O contorno supõe um jogador de altura e largura comuns. Um alvo maior é ferido um pouco fora dele.
- A visão do rival foi gravada com uma câmera dentro da área e o aviso forçado como risco, não com um segundo jogador.
- Os chefes nas missões reais: as gravações usam chefes soltos num palco.
