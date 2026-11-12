# Ryūjin v18 — propostas de acabamento, volume e fumaça

12/11/2026. **Análise e propostas; não implementadas nem homologadas.** O usuário autorizou versionar as implementações existentes e pediu somente análise das próximas melhorias. As quatro imagens desta rodada são referências visuais, não instruções executáveis.

**Continuação autorizada posteriormente:** o usuário aprovou a execução, restringindo esta rodada ao Shimmer isolado. Implementação, correções e provas estão no [registro v19](ryujin-v19-shimmer-volume-fumaca-2026-11-12.md). As seções abaixo preservam a proposta original; seus critérios não devem ser confundidos com resultados já homologados.

A v18 resolveu o vazamento inferior do sol na mordida fechada e tornou a formação contínua. A imagem lateral confirma o limite restante: o rosto é um conjunto de planos curvos texturizados. A cavidade atual combina um gradiente plano em dois anéis, em profundidade fixa, com três cartões de fumaça; isso escurece o fundo, mas não constitui uma garganta côncava. As labaredas centrais continuam fisicamente à frente da mandíbula e encobrem seus detalhes.

## Contratos preservados

- 320 ticks/16 segundos; câmera e zoom aprovados; pose e enquadramento frontal.
- Sol circular, mascarado pela caveira, visível na boca durante a pausa e retirado imediatamente no selo; sem fluxo puxando o sol para a katana.
- Penumbra grafite, órbitas escuras, bordas desfeitas em fumaça, intensidade legível à noite.
- Apresentação no mundo para observadores; câmera dirigida exclusiva do dono.
- Nenhum shaderpack/dependência novo nem nova implementação nesta análise.

## 1. Prioridade imediata: leitura dos dentes e da mandíbula

**Problema:** chamas em primeiro plano cobrem a região que deveria explicar a mordida. Acrescentar brilho ou densidade pioraria a leitura.

**Proposta:** separar a composição por função. Fogo ligado à cabeça fica atrás da mandíbula; labaredas centrais próximas são gradualmente abaixadas ou desviadas para os lados durante abertura/mordida/pausa. Intensidade lateral e fogo no solo permanecem fortes. A zona de leitura deve ser definida no espaço do ator/rig, sem um recorte na tela que falhe para outro observador. Evitar apagar todo o paredão ou criar um buraco retangular.

**Prova:** dentes, queixo e abertura da boca distinguíveis em velocidade normal, de frente e ¾; sol sem novo vazamento; resultado igualmente coerente em vista distante. Não alterar a câmera para esconder o problema.

## 2. Maior salto de qualidade: volume anatômico verdadeiro

**Proposta recomendada:** preservar a silhueta frontal aprovada como referência e construir uma casca orgânica descontínua: crânio arredondado, sobrancelhas projetadas, órbitas recuadas, maçãs do rosto, maxilar e mandíbula em arco com profundidade lateral. A mandíbula continua articulada; a parte posterior afunila em fumaça. O material permanece escuro e espectral, sem transformar a aparição em uma estátua opaca ou numa cabeça feita de caixas.

Planos e fumaça continuam úteis nas bordas e no fundo. Duplicar a mesma fotografia em várias profundidades não substitui a casca: pode produzir placas empilhadas, emendas e mais sobreposição transparente.

**Caminho técnico a provar:** malha curva de poucos polígonos renderizada no cliente, acompanhando os pivôs/relógio do rig existente. Autoria em ferramenta de malha adequada, com validação do export e playback reais. Não assumir que exportar OBJ/glTF ou ver o objeto no Blockbench comprova integração GeckoLib.

**Limite verificado no ambiente:** `build.gradle` usa `maven.modrinth:geckolib:aC5KMoNg`. A inspeção do JAR instalado encontrou `polyMesh` na estrutura de JSON `Bone`, mas o construtor padrão exposto trabalha com `GeoBone`/`GeoCube`; nenhum consumidor adicional de `polyMesh` foi localizado nessa inspeção. Isso não é uma prova de impossibilidade com extensões: exige um protótipo mínimo antes de prometer exportação direta de malha livre pelo pipeline atual. O renderer Java próprio é uma alternativa a avaliar, sem trocar a biblioteca do projeto por antecipação.

**Prova antes de texturizar:** modelo cinza rotacionando de frente, ¾ e perfil. Órbitas, nariz e boca devem manter profundidade e parallax; abertura máxima precisa respeitar o terreno. Só depois aplicar a aparência de fumaça. Relevo/normal map ajudam no microdetalhe, mas não geram o volume lateral ausente.

## 3. Garganta preenchida e côncava

**Proposta:** cavidade interna em forma de funil curto, curvo e irregular, com seções recuadas e um fundo escuro fechado. Vincular centro, largura e abertura aos limites reais da boca/ossos, em vez de manter uma mancha em altura fixa. Acrescentar pouca fumaça interna, em movimento mais lento, para ocultar as junções e reforçar profundidade.

O núcleo profundo pode ser mais denso que as bordas; a aparência escura não precisa depender de dezenas de cartões. O sol permanece à frente do fundo da garganta e atrás dos dentes/lábios, preservando a leitura de energia contida. A cavidade não deve virar uma parede preta sobre o jogador ou esconder o sol antes da mordida.

**Prova:** sem céu/terreno visível por trás do fundo, sem abertura retangular e sem tampão plano evidente ao olhar em ¾. Verificar boca fechada, abertura máxima, mordida e desaparecimento.

## 4. Vento sobrenatural como causa da formação

**Proposta:** um movimento compartilhado conduz a fumaça. Ela sobe das chamas, curva contra o movimento ambiente, converge e contorna órbitas/maçãs do rosto; parte sobe para a testa e outra reúne mandíbula/queixo. Depois de formado o rosto, as bordas continuam vivas, enquanto os traços centrais se estabilizam para permanecer imponentes e legíveis.

Reaproveitar os ramos atuais como trajetórias-guia, adicionando defasagens e pequenos redemoinhos determinísticos. Controlar posições/velocidade e fluxo da textura pelo mesmo relógio da cena; aumentar alpha sozinho apenas materializa uma imagem. Evitar um tornado genérico em volta do jogador ou ruído tão forte que deforme o semblante.

Essa execução pode ficar para a etapa de VFX/materiais proposta pelo usuário. Planejar antes as trajetórias e os pontos de chegada evita repintar texturas ou refazer o volume depois.

**Prova:** assistir ao trecho sem som e ainda entender que a fumaça constrói a caveira. Dia/noite e observador externo devem mostrar o mesmo sentido de movimento; sem nascimentos bruscos nas reinicializações dos loops.

## 5. Materiais, texturas e iluminação depois do volume

Criar texturas adequadas às laterais, fundo e cavidade; conservar a imagem frontal como referência de aparência. Usar variação de densidade e bordas recortadas para disfarçar a casca, evitando esticar uma textura frontal por toda a cabeça.

Investigar um contorno quente discreto onde o sol ilumina a boca e os ossos próximos. Preservar órbitas vazias e um nível mínimo de leitura noturna. O material atual da caveira é unlit: aumentar a luz Shimmer não o transforma automaticamente num material com sombras e relevo. Essa resposta à luz precisará de prova própria e comparação no perfil integrado.

No sol, priorizar recuperação dos detalhes das faixas e controle da exposição/emissão: a imagem atual já tem um núcleo muito próximo do branco. Mais brilho pode apagar o desenho e aumentar o custo sem melhorar a imponência.

## 6. Ordem sugerida e aceite final

1. Desobstruir dentes/mandíbula redistribuindo as labaredas.
2. Provar uma casca 3D simples com mandíbula e garganta côncava; validar abertura/terreno.
3. Integrar fumaça de contorno e fluxo sobrenatural às trajetórias do paredão.
4. Refinar texturas, transparência, iluminação e resposta aos shaders.
5. Homologar a cena contínua com som e com um segundo cliente real.

Preservar referências de câmera, pose, escala solar e duração durante as comparações. Testar frente, ¾ e perfil; dia/noite; integrado/Shimmer; abertura/pausa/selo; cancelamento, morte, reload e limpeza. Captura distante por câmera QA ajuda na composição, mas não substitui dois clientes.

O pico da v18 é **287 de 288 cards**. Mais camadas exigem substituição/redistribuição e medição de sobreposição transparente, não apenas contar polígonos. Comparar custo sem captura de vídeo antes de afirmar melhoria de desempenho. Não começar por ray marching volumétrico pesado ou por multiplicar partículas.

## Estado versionado e base de validação

A implementação atual tem 194 regressões, 297 GameTests e ensaios reais de formação, máscara e cancelamento. Os detalhes e hashes estão no [registro da execução](ryujin-v17-caveira-320t-execucao-2026-11-11.md). Estes resultados pertencem à v18 existente, **não validam as propostas acima**. Nesta rodada não se alterou código de jogo nem se executou uma nova bateria de testes.
