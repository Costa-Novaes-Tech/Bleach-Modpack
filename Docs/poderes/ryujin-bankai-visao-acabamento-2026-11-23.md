# Ryūjin Bankai — visão da transformação e oportunidades de acabamento

**Data:** 23/11/2026. **Estado:** direção criativa para revisão; propostas abaixo não são efeitos homologados. **Base:** cena de 320 ticks e [auditoria da caveira](ryujin-auditoria-falhas-2026-11-23.md).

## O que a transformação precisa transmitir

A Bankai começa como calor contido na espada e no olho direito. A fala “Bankai” libera uma força grande demais para caber no jogador: chamas varrem o chão, um paredão se ergue e o sol nasce atrás dele. O jogador continua o centro da imagem, enquadrado de frente e com a katana legível. O sol sustenta o ápice luminoso. A fumaça do paredão ganha vontade própria, toma a forma de uma caveira escura atrás do sol e o devora. A mordida é o instante em que toda aquela energia cessa; o corte leva à espada carbonizada, com cinzas e calor subindo enquanto se ouve “Zanka no Tachi”.

O contraste é a assinatura: **calor em expansão → sol dominante → ameaça formada pela própria fumaça → silêncio e fio selado**. A caveira não deve antecipar a fala, nem substituir o sol como foco antes do clímax.

## Roteiro visual vigente

| Ticks | Leitura principal | Tratamento desejado |
|---|---|---|
| 0–39 | Preparação e pose vertical da katana | Close frontal; olho direito em chama irregular; fogo começa baixo, sem roubar rosto ou lâmina. |
| 40–69 | “Bankai” | Voz em primeiro plano; pressão de calor e luz crescem. Nenhum rosto de caveira. |
| 70–111 | Explosão e formação | Chamas atrás e junto à base; parede com duas camadas de movimento; câmera revela o sol mantendo o jogador grande. |
| 112–175 | Sol sustentado | Núcleo brilhante e corona legíveis; aros discretos, fogo intermediário e fumaça que sobe do paredão. A fumaça começa a ocupar o espaço do futuro crânio, sem rosto instantâneo. |
| 176–193 | Reconhecimento da caveira | Primeiro massa da cabeça, depois órbitas profundas, nariz e boca; filetes da parede alimentam laterais e testa. Vórtices escuros vivem nas bordas das órbitas. |
| 194–206 | Mordida e retenção | Boca envolve o sol circular sem achatá-lo. O sol permanece visível dentro da boca por alguns quadros; dentes e mandíbula não devem ser ocultados pelas chamas centrais. |
| 207–320 | Selo e retorno | Corte direto para a katana carbonizada; cinzas, fumaça e distorção de calor sobem; voz, música e ambiente assentam até a devolução do controle. |

Os marcos exatos de código devem ser conferidos antes de alterar áudio ou animação. Esta tabela descreve a leitura visual aprovada, não substitui o relógio canônico da cena.

## O que já funciona como base

- A composição frontal aproximou jogador e sol, preservando a corona nas bordas e a espada no quadro.
- A formação da caveira passou a ter fumaça ascendente, cavidades escuras e movimento no rosto. A aparência frontal é a referência a preservar.
- A mordida mantém o disco solar inteiro no quadro por um intervalo curto; o selo conduz o olhar à katana.
- A cena separa câmera do ativador e apresentação no mundo; o QA consegue simular vistas distantes. Isso ainda não comprova a visão de outro cliente conectado.
- Há testes de regressão e verificações de limpeza, mas a aceitação final depende de vídeo com som e de perspectiva externa real.

## Detalhes que podem elevar a cena

### 1. Dar corpo à fumaça sem transformar a caveira em objeto rígido

Usar camadas com funções distintas: massa grafite interna para volume; placas curvas semitransparentes para maçãs, testa e mandíbula; filetes animados para ligar o paredão à cabeça; névoa mais difusa atrás e acima para esconder o fim da geometria. As cavidades permanecem quase pretas. Deslocar as bordas em velocidades diferentes, com pulsação moderada da cabeça inteira. O movimento deve ser lento na formação e acelerar pontualmente na mordida. Testar silhueta frontal, ¾, lateral e traseira antes de aumentar densidade.

### 2. Resolver a mordida para observadores

Hoje a composição traseira é a maior falha: o sol aparece solto ou é encoberto por uma massa preta. Criar oclusão vinculada ao maxilar, limitada ao espaço da boca, com borda de fumaça e profundidade coerente. A máscara deve acompanhar a mandíbula, preservar o círculo solar antes do contato e não desenhar um rosto na nuca. A prova deve incluir ticks antes, durante e depois do fechamento em quatro ângulos.

### 3. Dar legibilidade ao fogo e à espada

Manter as labaredas laterais altas; baixar gradualmente a região central durante a mordida para revelar dentes e mandíbula. A película de calor e as chamas translúcidas devem contornar a arma, não apagar seus pixels. Separar profundidade/camada de primeiro plano da atmosfera distante e comparar com a cena sem pós efeito. A silhueta do jogador e a ponta da katana precisam permanecer reconhecíveis à noite.

### 4. Fazer a luz contar a história

O brilho mais intenso pertence ao sol, com resposta perceptível no chão, paredão e contorno do jogador. Durante a formação da caveira, escurecer a fumaça local sem reduzir o sol; quando a boca fecha, retirar a contribuição solar de forma abrupta e deixar apenas brasas na espada. Priorizar o perfil Shimmer já funcional. Qualquer shader novo deve demonstrar ganho visual e custo aceitável antes de integrar o perfil padrão.

### 5. Pontuar a transição sonora

Conferir a mistura da música B, voz, estalos, rugido solar, mordida e selo numa gravação real do cliente. A caveira pode entrar com perda dos agudos e um grave crescente; no fechamento, uma queda curta do rugido deixa a fala “Zanka no Tachi” e o calor residual dominarem. Evitar sobreposição da música vanilla durante os 16 segundos. Ajustar áudio apenas após ouvir a cena contínua, não por logs de disparo.

### 6. Dar acabamento ao selo

No close final, focar fio, guarda e cinzas em vez de cobrir a espada com fumaça. Fazer algumas partículas subirem em velocidades distintas e desaparecerem antes de sujar o rosto. A pausa no fio carbonizado deve comunicar que a energia foi concentrada, não que o efeito simplesmente acabou.

## Ordem de implementação e aceite

1. Corrigir o isolamento do shader experimental e a leitura traseira da mordida. Preservar câmera, relógio de 320 ticks e contrato do servidor.
2. Trabalhar densidade e movimento da fumaça em prévias curtas com os mesmos marcos da cena. Aceitar apenas se olhos, nariz, boca e mandíbula continuarem legíveis em movimento e à noite.
3. Ajustar camadas de fogo, calor e luz. Comparar frente/¾/traseira/distante com o perfil Shimmer e sem pós efeito; a katana nunca deve desaparecer.
4. Gravar os 16 segundos com áudio real e avaliar ritmo de aparecimento, mordida, silêncio e selo. Repetir em dia/noite.
5. Rodar teste com dois clientes no mesmo servidor, além de cancelamento, recarga gráfica e limpeza. Medir cadência sem gravação em ensaios pareados. Só então declarar a transformação homologada.

## Limites de escopo

Esta direção não muda o enquadramento frontal aprovado nem aumenta a duração. Benehime e expansão do kit de habilidades ficam fora deste acabamento. O shader de núcleo opaco atual é uma experiência reprovada e não representa a aparência alvo.
