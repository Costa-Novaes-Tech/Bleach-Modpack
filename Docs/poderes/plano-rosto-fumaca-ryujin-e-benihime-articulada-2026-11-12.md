# Planejamento — rosto vivo de fumaça e Benihime articulada

**Correção da Benihime em 17/11/2026:** após revisão da gravação original pelo usuário, a entrada deve manter a manifestação agachada, atrás da cortina, com avanço mão a mão e vestido integralmente tocando/arrastando no chão. As fases antigas de ajoelhamento com pernas visíveis e levantamento em 376–449 estão invalidadas para a remodelagem. Consultar o [kit de poses corrigido](benihime-kit-poses-entrada-sutura-2026-11-17.md) antes de modelar. A sutura é a ação proposta após a parada baixa; o vídeo fornecido não contém prova de todo esse trecho.

**Atualização de escopo em 17/11/2026:** o usuário aprovou executar as duas direções da Ryūjin: fluxo por máscaras no rosto e neblina curva de profundidade. O material local animado integra essa autorização; novos shaderpacks/tecnologias gráficas permanecem fora. A Benihime fica explicitamente adiada até a homologação da Ryūjin. Implementação, provas e limites em [Ryūjin v20](ryujin-v20-rosto-fumaca-neblina-2026-11-17.md). As seções seguintes preservam o planejamento de 12/11, não o estado de execução atual.

12/11/2026. Pedido humano: o modelo da caveira está bom; preservar sua aparência e planejar movimento de fumaça no próprio rosto, neblina que envolva a profundidade e uma futura remodelagem articulada da manifestação da Benihime. **Somente planejamento: nenhuma alteração produtiva, novo modelo, textura, shader, dependência ou teste de execução nesta rodada.**

## Decisões e ordem

1. Registrar o aprendizado comprovado no [protocolo reutilizável](protocolo-modelagem-rigs-vfx-2026-11-12.md).
2. Preparar uma fatia de rosto vivo e envoltório da caveira, preservando a v19 como comparação. A escolha final do material depende de um piloto futuro, não desta documentação.
3. Com a leitura aprovada, concluir o acabamento e revisar custo/robustez da Ryūjin. A transformação permanece o foco imediato.
4. Iniciar laboratório separado da Benihime, primeiro uma articulação e contato completo, depois corpo, roupa e cabelos. Não substituir o renderer atual antes da prova da nova fonte exportada.

Shimmer permanece como perfil de referência. Incrementos de shader continuam pausados: a opção de shader de material abaixo é uma **proposta para revisão futura**, não autorização para implementá-lo agora. A orquestração das outras frentes/merges continua na conversa própria; este plano não atribui tarefas ao Antigravity nem altera suas branches.

## A. Caveira — fazer o rosto parecer fumaça em movimento

### A1. Baseline e resultado desejado

Base `c4196ccb`: seis malhas/4.398 triângulos, atlas frontal aprovado, mandíbula/abertura animadas e ramos de fumaça externos móveis. O rosto ainda tem leitura de uma textura fixa porque o renderer transforma as partes e varia densidade, mas não transporta a textura ao longo das maçãs/testa. O fundo usa uma casca curva tênue e garganta recuada.

Manter a identidade e o semblante: órbitas negras, nariz reconhecível, dentes/mandíbula legíveis e expressão ameaçadora. O movimento deve estar **dentro das formas de fumaça**, sem parecer que a pele escorre ou que o crânio inteiro balança. A silhueta, a mordida e a câmera continuam explicando a cena.

Contratos: 320 ticks, câmera/FOV/zoom aprovados, sol circular, mesma pausa com energia na boca, desaparecimento solar imediato no tick 207 e limpeza dos grandes efeitos até 210. Sem fluxo de energia puxado para a katana, novo áudio ou mudança de combate/servidor.

### A2. Escolha tecnológica a provar

| Abordagem | Uso proposto | Risco/gate |
|---|---|---|
| Shader próprio do **material da caveira** | Campo de fluxo de UVs e variação fina de densidade no rosto, calculados na GPU | Exige material separado do sol, prova Shimmer/reload/alpha/profundidade e aprovação para retomar shaders |
| Deformação local da malha no cliente | Pequena ondulação nas bordas/maçãs/testa; nunca reorganizar os ossos grandes | Não resolve sozinha fumaça interna; recalcular normais quando necessário e medir custo |
| Faixas/plumas ao redor do rosto | Vento, volume, transição entre fumaça do paredão e cabeça | Excesso cobre olhos/dentes, denuncia cartões e aumenta sobreposição |
| Flipbook ou UV dirigido no renderer | Controle experimental/fallback, se o shader não for viável | Não presumir animação automática de textura de entidade por `.mcmeta`; atlas grande/crossfade podem custar memória e amostras extras |

**Direção recomendada:** solução híbrida. Material dirige o fluxo fino; poucas deformações dão vida ao volume; faixas envolvem a cabeça. Isso não exige escolher Complementary ou outro shaderpack. Shimmer fornece a iluminação existente; não transforma automaticamente o atlas estático em fumaça móvel. O caminho de material ainda precisa de prova, portanto não é uma promessa de compatibilidade ou desempenho.

Primeiro piloto futuro: comparar o rosto congelado, o fluxo de material isolado e o envoltório isolado na mesma câmera. Se o shader permanecer adiado, apresentar um estudo simples de malha/faixas e marcar explicitamente que ele não conclui o fluxo interno do rosto.

### A3. Máscaras e direção por região

Preparar máscaras originais suaves no domínio UV/local do modelo, com transições entre regiões. Não usar direita/esquerda da tela, nem duplicar toda a imagem em planos sobrepostos.

| Região | Movimento planejado | Parte protegida |
|---|---|---|
| Maçãs do rosto | Filetes sobem em curvas para as têmporas; velocidades ligeiramente diferentes dos dois lados | Crista das maçãs e contorno das órbitas mantêm posição |
| Testa | Correntes largas se cruzam suavemente e escapam pela coroa, como fumaça dobrada pelo vento | Sobrancelhas e cavidades não derretem nem se deslocam |
| Mandíbula/queixo | Fluxo acompanha a curva do osso e sobe pelas laterais; pequena dissipação nas pontas | Dentes e bordas da mordida continuam estáveis |
| Nariz e órbitas | Densidade lenta nas margens, movimento mínimo no centro | Cavidades escuras, sem olhos luminosos ou pulsação piscante |
| Garganta | Corrente lenta recuada e convergente, com núcleo denso | Fundo fechado e energia solar legível; não voltar ao disco preto plano |

O campo de fluxo usa vetores locais/UV, fase absoluta da cena e seed estável. Duas escalas bastam para o primeiro piloto: transporte lento e ondulação fina. Não gerar ruído aleatório por frame. Defasar ciclos sem reinício visível, evitando que todas as regiões respirem juntas.

Faixas iniciais de calibração, **ainda não validadas**: deslocamento interno de aproximadamente 2–8 texels no atlas de 1254 px, ciclos de 1,5–4 s; deformação geométrica da ordem de 0,1–0,3 m nas zonas largas. Testar primeiro um extremo baixo e um alto, na resolução real. Reduzir a amplitude a zero nas cavidades, dentes e margem da máscara solar. Não copiar esses números para outros rigs.

### A4. Cor móvel com máscara solar estável

Hoje a face usa descarte alfa e escrita de profundidade para ocultar o sol. Se o fluxo mover o alpha junto com a cor sem controle, poderá reabrir vazamentos na mordida.

Na proposta de shader, conservar UV/alpha canônicos para a cobertura e usar UVs perturbados principalmente para a aparência interna. Amortecer o fluxo nas bordas de recorte. Não alterar o shader compartilhado do sol para obter o efeito da caveira. Um passe de máscara separado só será considerado se a prova exigir; duplicar passes não é a primeira opção.

Na alternativa em CPU, mover UVs apenas em regiões internas seguras, com fatores por região pré-calculados por quadro. Não avaliar vários ruídos caros em cada vértice sem medir. Cache não pode manter fase antiga após reload nem ser compartilhado incorretamente entre conjuradores.

### A5. Envoltório de neblina para esconder a casca

Construir uma nuvem descontínua que abrace o crânio, em vez de um capacete opaco ou placa diante da câmera:

1. **Fundo:** massas largas e esmaecidas atrás e acima do crânio, com vãos mostrando o céu.
2. **Laterais:** faixas curvas seguem têmporas, maçãs e arco da mandíbula, avançando/recuando um pouco em profundidade; ocultam bordas e a leitura lisa do fundo.
3. **Frente seletiva:** poucos filetes atravessam periferia da testa e bochechas; evitam olhos, nariz, abertura da boca e jogador.
4. **Ligação ao paredão:** reutilizar os ramos existentes para alimentar essas correntes, evitando fumaça que nasce solta sem origem.

As faixas usam orientação coerente com o volume e juntas compartilhadas; não depender só de billboards que se denunciam em perfil. Deslocamento segue curvas fechadas/advectadas com defasagem, sem saltos na emenda do ciclo. Cor grafite e densidade mais baixa no contorno; nada de neblina global sobre o mapa.

Primeira fatia: substituir parte dos cartões/ramos traseiros por quatro faixas de dois segmentos, contabilizando oito quads. Só ampliar após comparar a leitura. O teto conjunto de cartões continua 288 por cena; o pico medido de 270 na v19 **não garante** folga em todo cenário. Verificar o pior caso por fase e contabilizar triângulos separadamente. Preservar a única luz solar Shimmer como baseline.

### A6. Inserção no roteiro existente

| Ticks | Planejamento do movimento novo |
|---|---|
| 0–69 | Nenhuma face ou sombra de caveira; manter a preparação/fala |
| 70–115 | Fumaça comum sobe do paredão; ainda sem rosto antecipado |
| 116–171 | Fluxo começa junto com a condensação da face; correntes das maçãs alcançam testa e contorno |
| 172–187 | Face estabelecida, fluxo interno lento e envoltório mais ativo nas bordas |
| 188–198 | Mandíbula/abertura existentes dominam; diminuir turbulência nos dentes/lábios e manter garganta recuada |
| 199–206 | Pausa de leitura: sol dentro da boca, face reconhecível; fumaça continua sem vibrar a máscara |
| 207–210 | Corte/selo existentes; limpar também materiais/envoltório novos |
| 211–320 | Somente os efeitos já previstos da espada/retorno; sem nuvem residual da caveira |

### A7. Arquivos candidatos e gates futuros

- `RyujinSkullVolumeRenderer.java`: material específico, zonas de aparência e integração do envoltório.
- `RyujinSkullMesh.java`: deformação local pequena, apenas se necessária; preservar o mapeamento da pose/mordida.
- `RyujinSkullSmoke.java` e `RyujinFireLayout.java`: trajetórias, substituição de emissores e cotas.
- Fonte `.bbmodel`/atlas/máscaras em variante nova sob `tools/models/lab/codex/`; não sobrescrever v19.
- Shader/recurso de fluxo próprio, **somente depois da autorização da etapa gráfica**. `RyujinSolarShader` compartilhado não vira um depósito de efeitos de outros modelos.

Gates: (A0) referências/máscaras por região; (A1) uma bochecha em movimento contínuo; (A2) rosto completo com olhos/dentes estáveis; (A3) envoltório frente/¾/perfil; (A4) mordida/pausa sem vazamentos; (A5) cliente real Shimmer dia/noite, reload/interrupção e comparação sem captura. Cada gate gera esperado/observado, artefato e decisão antes do próximo. Build verde sozinho não promove o aspecto visual.

O aceite deve permitir perceber fluxo no rosto em velocidade normal, sem som, mantendo a expressão. Rejeitar efeito que seja só pulsação de brilho/alpha, deformação de borracha, cartões visíveis, garganta plana, céu encoberto, olho luminoso ou redução/achatamento solar. Medir custo por fase contra a v19, inclusive com mais de uma cena quando houver infraestrutura; não definir ganho de FPS por expectativa.

## B. Benihime — remodelagem articulada da manifestação

### B1. Estado verificado e limite da migração

Nesta base, a entrada e o acompanhamento são desenhados por superfícies procedurais em `BenihimeEntranceGeometry`, usadas por `BenihimeEntranceClient` e `client/particle/BenihimeRenderer`. Há IK de braços, pega articulada, apoios alternados, movimento de acompanhamento e animações de combate. Preservar esse trabalho.

`tools/models/source/benihime_entrance.bbmodel` é um scaffold genérico de **64 elementos e zero clipes**, gerado por `tools/models/benihime_entrance.py`. O próprio gerador o declara fonte autoral, não export GeckoLib/runtime. Portanto, melhorar apenas esse arquivo não atualizaria a Benihime no jogo.

A remodelagem se refere à manifestação, não a mudanças de kit, custos, dano, lore ou progressão. A cena atual tem **560 ticks/28 s** em `BenihimeEntranceTimeline`; não copiar os 320 ticks da Ryūjin. Câmera, áudio, cortina, palco, âncoras e transição ao acompanhamento são contratos de referência a preservar na primeira migração.

### B2. Modelo e rig no Blockbench

Produzir pranchas individuais frontal, costas, perfis, ¾ e mãos em detalhe, com par liso/blocos quando ajudar. Preservar expressão serena, silhueta, vestimenta e proporções aprovadas; detalhes novos precisam de revisão, sem adornos imaginados que mudem a personagem.

| Conjunto | Articulações propostas | Prova de movimento |
|---|---|---|
| Corpo | raiz, quadril, coluna inferior/superior, peito, pescoço e cabeça | Transferência de peso e elevação sem corpo rígido |
| Braços | clavícula, braço, antebraço e mão independentes | Cotovelo dobra na direção certa; comprimentos constantes |
| Mãos | dedos em cadeias, polegar com oposição própria | Abrir, alcançar, envolver borda, sustentar e soltar sem fechar como pinça única |
| Pernas | coxa, perna, tornozelo/pé e apoio | Sustentar avanço/levantamento sem deslizar, mesmo sob o vestido |
| Vestido/mangas | painéis e cadeias por zona, costuras visuais preservadas | Arrasto, atraso e assentamento sem atravessar mãos/solo |
| Cabelo | massa principal e mechas em cadeias curtas | Atraso de movimento, amortecimento e retorno sem ficar oscilando indefinidamente |
| Rosto | base, pálpebras/pequenas correções conforme necessidade | Serenidade e direção do olhar; sem microexpressões excessivas |

Distribuir bones por necessidade real; uma faixa inicial de 60–90 é apenas hipótese de planejamento, não critério de qualidade. Um membro não ganha fluidez só por ter mais subdivisões. Definir pivôs na articulação e limites de rotação antes de texturizar.

Primeiro provar Blockbench/GeckoLib com articulação suficiente e a silhueta cinza. Se o formato cúbico produzir um downgrade visível frente às superfícies atuais, interromper a promoção e comparar uma malha livre articulada por partes. Essa alternativa exige um piloto próprio de hierarquia/renderer; o parser de caveira v19 não resolve skinning da Benihime por renomeação.

### B3. Coreografia detalhada e contatos

Retomar as fases existentes como referência, ainda sem retimar:

- **0–137:** preparação do jogador e cortina que sobe fechada; manifestação corretamente oculta.
- **138–165:** ombro/clavícula iniciam alcance; cotovelo conduz antebraço; punho orienta palma; dedos aproximam-se abertos.
- **166–175:** dedos fecham em sequência, polegar acomoda; punho estabiliza na borda compartilhada, sem esticar o braço.
- **176–235:** puxada parte do ombro/tronco, mantém dedos presos e transfere a carga ao corpo; tecido acompanha a mesma âncora.
- **236–259:** revelação do rosto/corpo; segundo braço prepara o primeiro contato no chão.
- **260–339:** apoios alternam; mão que sustenta fica plantada, braço livre avança; quadril e coluna acompanham o peso.
- **340–375:** pausa apoiada, acomodação dos dedos e roupa; nada de mão patinando.
- **376–449:** elevar quadril/peito/cabeça com atrasos pequenos e apoios coerentes; vestido e cabelo ficam para trás e alcançam o corpo.
- **450–519:** fios e assentamento; braços/punhos chegam à pose final sem atravessar roupa.
- **520–559:** reduzir o movimento principal; preservar respiração e movimento secundário discretos.
- **560 em diante:** entrar no acompanhamento/idle e ações existentes, com blend contínuo e sem nascer uma segunda manifestação.

Separar clipe principal, correções IK/contato e cadeias secundárias. Nomear propriedade dos bones por controlador; no GeckoLib 4, controladores posteriores podem sobrescrever os anteriores. Não deixar idle, alcance e IK disputarem o mesmo canal sem regra.

Usar as âncoras atuais (`hemAnchor`, ombro/cotovelo/punho do `sample`, amostragem do terreno) para retargeting. Os comprimentos procedurais atuais são 3,15/3,30 m para braço/antebraço; comparar a nova fonte antes de alterar essa relação. Não mudar esses comprimentos ou o alvo de câmera incidentalmente.

### B4. Integração planejada

1. Fazer primeiro o ensaio de mão + borda da cortina numa fonte de laboratório independente.
2. Produzir export de runtime e testar playback do arquivo real; não validar só uma reconstrução manual em viewer.
3. Extrair responsabilidades do desenho atual: corpo, cortina/palco e fios. Não selecionar partes por cor de quad ou desenhar o corpo novo por cima do antigo.
4. Trocar apenas a apresentação do corpo por um adaptador de bones/poses que consome o relógio e as âncoras existentes. Manter o serviço do servidor e o protocolo de sincronização.
5. Migrar entrada e acompanhamento/combate de forma coordenada. No marco 560, não pode haver salto entre um corpo novo na entrada e a geometria antiga no idle.
6. Integrar roupa/cabelo depois que a pega e um avanço completo forem aprovados. Preservar fallback anterior até a candidata passar pelos gates.

Arquivos candidatos: `tools/models/benihime_entrance.py`/fonte nova; `BenihimeEntranceGeometry`, `BenihimeChoreography`, `BenihimeEntranceClient` e `BenihimeRenderer`; futuro model/renderer/exports próprios. `BenihimeEntranceService`, custos, dano e regras de combate ficam fora da remodelagem visual. Qualquer alteração de câmera/áudio/duração será uma decisão separada.

### B5. Gates e testes futuros

| Fase | Entrega | Gate antes de prosseguir |
|---|---|---|
| B0 | Inventário do rig, medidas, canais e referências atuais | Mapa de âncoras e escopo, sem descartar implementação existente |
| B1 | Bloco cinza e rig da mão/braço | Frente/¾/perfil; alcance e limites; sem textura escondendo defeitos |
| B2 | Pega/puxada/soltura exportadas | Mão e cortina mantêm contato no cliente; dedos e articulações legíveis |
| B3 | Corpo e um avanço completo | Apoios fixos, transferência de peso, membros sem alongamento |
| B4 | Levantamento e pose final | Transições contínuas, terreno e ausência de clipping |
| B5 | Roupa/cabelo/textura | Movimento secundário amortecido; rosto sereno e silhueta preservada |
| B6 | Entrada → idle → ação → retorno | Sem salto, duplicação, bones presos ou impacto fora do tempo |
| B7 | Robustez e custo | Matriz de QA, recursos exatos e aceite humano |

Reutilizar a [matriz B01–B17](../../.agents/skills/bleach-mod-dev/references/matriz-benihime.md): cortina sem fresta, dedos/pega, chão, avanço, roupa/cabelo, rosto, áudio/câmera, retorno, terreno, espaço estreito, dia/noite, observadores, interrupções, servidor/2 clientes e desempenho. Começar pelo perfil base, depois Shimmer; Photon é opcional e não bloqueia o núcleo.

Na implementação futura: regressões dos samplers/alcance/continuidade, JSON/bones/UV/export, `check build`, GameTests pertinentes e cliente real. Testar cancelamento, morte, dimensão, logout e reload; limitar instâncias/caches e restaurar câmera/controle. Comparar custo sem captura e com cenário equivalente. Nesta rodada não se executa essa bateria nem se declara a Benihime remodelada.

## Pendências de decisão/experimento

- Escolher a aparência do fluxo e da nuvem por comparação visual; parâmetros acima ainda são hipóteses.
- Aprovar quando retomar um shader de material da caveira, distinto de instalar shaderpacks.
- Escolher o pipeline definitivo da Benihime após a prova cinza/articulada, evitando downgrade geométrico.
- Provar sincronização com dois clientes quando a infraestrutura estiver disponível; captura distante não substitui essa prova.
- Após os pilotos, revisar orçamento e cronograma. Não iniciar todas as frentes, nem refazer a matriz inteira por rotina.

Fontes: [v19 e QA](ryujin-v19-shimmer-volume-fumaca-2026-11-12.md), [câmera/contratos Benihime](102-benihime-camera-pega-cortina-revelacao-2026-10-23.md), arquivos de implementação citados em `c4196ccb`, [controladores GeckoLib 4](https://github.com/bernie-g/geckolib/wiki/The-Animation-Controller-%28Geckolib4%29) consultados em 12/11/2026. A documentação web sustenta o contrato dos controladores; não comprova a integração ainda proposta.
