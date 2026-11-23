# Ryujin — fumaça orgânica, 19/11/2026

## Direção aprovada

Crânio preenchido, cavidades profundas; olhos revelados antes de nariz e boca. Grafite gira na borda das órbitas, centro quase preto, acelerando na mordida. Cabeça pulsa e deforma moderadamente, com volume fechado e rosto só frontal. Massas na base alimentam filetes até a cabeça. Chamas centrais baixam gradualmente, laterais continuam fortes. Sol mantém intensidade. Simplificar primeiro fumaça distante e filetes pequenos. Preservar câmera, duração de 320 ticks, recorte solar e áudio.

## Implementação em andamento

- Material v21: advecção contínua sem salto de `fract`, bordas suavizadas no fragmento, revelação do detalhe facial por etapas e vórtices escuros nas órbitas.
- Casca traseira mais densa e material traseiro sem duplicação do rosto.
- A redução central de fogo já existe em `RyujinFireLayout.clearMouth`; conferir visualmente antes de ajustar.
- `gradlew test --offline --console=plain`: PASS. Isso não valida GLSL ou aparência.
- Cliente Shimmer de QA iniciado para inspeção real; ainda sem aceite visual desta rodada.

## Restante obrigatório

Validar coordenadas dos vórtices contra atlas e vistas, preencher eventuais vazios do volume, sincronizar deformação moderada entre casca e filetes, conferir formação antes da revelação facial, custo por distância, vídeo contínuo e vistas frontal/¾/traseira/observador. Comparar limpeza de cancelamento e fim. Não considerar o conjunto concluído antes dessas provas.

## Pendências 1–3: implementação de volume, formação e movimento

`RyujinSmokeBody` fornece um campo determinístico em coordenadas do ator. Um volume interno fechado (400 triângulos) ocupa o fundo da cabeça, recuado das cavidades, sem textura facial nas costas. A formação inicia pela base no tick 78, alcança o topo até aproximadamente 124 e precede a revelação do rosto. O renderer usa o envelope de fumaça para volume/filetes e o envelope facial para a casca frontal, evitando depender da aparição tardia do rosto para alimentar a fumaça.

A mesma deformação espacial é aplicada ao interior, casca e filetes; o ruído secundário dos filetes foi reduzido. A região frontal da mordida fica protegida para não abrir vazamentos solares. A transparência das bordas dos patches foi ampliada suavemente para reduzir vazios entre regiões. Câmera, duração, sons e servidor não foram modificados.

`test regressionTest --offline`: PASS, 225 cenários. Inclui prova de fechamento da emenda longitudinal durante movimento, continuidade temporal e progressão da base antes da coroa. QA gráfico desta etapa em andamento; os testes não equivalem a homologação de volume ou fluidez.

### Resultado gráfico desta etapa

QA frontal concluído em `cycle118-1795103320634`, depois de corrigir a borda geométrica inicialmente visível do preenchimento com dissolução por ângulo. QA em ¾ a 48 blocos concluído em `cycle118-1795107544408`; o lançador agora repassa `ryujinQaAngle` e `ryujinQaObserverDistance`, antes ignorados. Evidências preservadas em `Docs/poderes/qa/codex/ryujin-smoke-body-20261119/`. O rosto mantém profundidade e o sol aparece dentro da boca na mordida. O observador aqui é câmera local de QA, não segundo cliente conectado.

Limpeza após selo e após fim: verdadeira. Cadência com captura no ensaio de observador: p50 18,16 ms, p95 39,66 ms; não constitui benchmark isolado. As bordas laterais ainda mostram descontinuidades de textura e precisam de acabamento. Visão traseira e fluidez contínua ainda não foram homologadas. Implementação dos pontos 1–3 disponível para avaliação, sem declarar o conjunto visual final aprovado.

## Acabamento 4–6 em validação

Inspeção direta do atlas identificou órbitas próximas de UV (.36,.42) e (.62,.42); centros anteriores (.31,.42)/(.69,.42) estavam deslocados. Material atualizado com elipses menores, centro escuro, turbulência assimétrica e aceleração entre ticks 194–199. A casca possui dissolução lateral mascarada; os cartões recebem contorno oval irregular para reduzir cantos quadrados.

`RyujinFireLayout.clearMouth` já reduz o fogo central progressivamente entre 144–184, com teto de altura e raízes preservadas. Não foi necessário aumentar a redução antes da comparação visual.

QA recebe sequência opcional `ryujinQaViewSequence=0:0,45:48,180:48,0:72`, com `ryujinQaRepeats=4`, para variar vistas sem reiniciar o cliente. Isso é câmera local, não teste de rede. O gravador existente salva framebuffer sem áudio; FFmpeg/DirectShow não encontrou dispositivo de áudio gravável nesta sessão. Não declarar áudio capturado nem segundo cliente validado. Bateria de cancelamento e vídeo em execução.

Primeira bateria de acabamento: `cycle118-1795107939603`, casos dia, noite, retorno em primeira pessoa, mão esquerda, parede próxima, movimento e ambos os cancelamentos concluídos. Cancelamento antes do commit: Shikai; depois: Bankai; ambos com `releaseBusy=false`, `scene={}` e limpeza do profiler verdadeira. Música vanilla: iniciada, bloqueada, liberada e retomável, volume preservado. Vídeo noturno: 321 quadros aceitos, zero drops de fila, 26 repetidos, encoder 0; vídeo sem áudio. Artefatos pequenos em `qa/codex/ryujin-finish-20261119/`; vídeo completo permanece na pasta de execução. Última ampliação da suavização lateral será conferida na sequência de quatro vistas.

Sequência com acabamento lateral atualizado concluída em `cycle118-1795108341023`: quatro repetições com gravação silenciosa. Evidências `view-1` (frente), `view-2` (45 graus/48 blocos), `view-3` (180 graus/48 blocos), `view-4` (frente/72 blocos). A terceira tomada ficou dentro da extensão traseira da fumaça e NÃO homologa o exterior. Repetição traseira a 96 blocos iniciada após desbloqueio do limite de aprovação. As outras tomadas preservam o sol na boca; ainda não há prova de sincronização entre dois clientes. Não confundir teste de câmera local com teste multiplayer.

Vista traseira externa concluída em `cycle118-1795126068181`, 180 graus/96 blocos. Evidências `rear96-t199.png` e `rear96-performance.json`. O volume traseiro não repete a face, mas o disco solar continua exposto nessa perspectiva e não produz a mesma leitura da mordida frontal. Este é um defeito de composição/oclusão de observador ainda aberto; não homologar a mordida em 360 graus. Manter também pendentes o segundo cliente conectado e a captura/audição do som real. Nenhum novo commit realizado nesta rodada.

## Retomada de 23/11 — experimento reprovado

Os vértices compartilhados de cada patch agora reutilizam o cálculo de posição/normal em cada quadro, preservando geometria. A tentativa de desenhar toda a caveira depois do sol na visão traseira foi retirada: não resolveu a leitura e a captura apresentou p95 maior (59,22 contra 36,42 ms; condições não isoladas).

O material `ryujin_smoke_core` foi completado e ensaiado em `cycle118-1795443373198`, frente e costas/96 blocos. `test regressionTest` passou com 225 cenários. O núcleo com profundidade produz uma superfície preta rígida nas costas e ainda deixa vazamento inferior. Resultado REPROVADO visualmente; o passe está desligado por padrão e só executa com `bleachmod.ryujinOpaqueCoreExperiment=true`. Não homologar nem distribuir essa opção. O problema exige geometria de oclusão coerente com a mandíbula e cobertura de fumaça, não apenas opacidade maior. A solicitação de conclusão integral continua pendente.
