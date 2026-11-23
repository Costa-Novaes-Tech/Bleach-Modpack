# Ryūjin Bankai — auditoria da caveira e fumaça (23/11/2026)

## Escopo e estado

Auditoria do estado local da branch `Feature-Poderes-bankais` em `bc540cdb`, com alterações ainda não commitadas. A cena frontal avançou em formação gradual, movimento facial, cavidades e preenchimento de fumaça. A duração, a câmera dirigida e o corte para a espada permanecem no contrato de 320 ticks. Esta auditoria **não homologa** a caveira em 360°, multiplayer, áudio ou desempenho.

Arquivos principais: `RyujinSmokeV21Renderer`, `RyujinSmokeV21Material`, `RyujinSmokeBody`, `RyujinSunVisual`, shaders `ryujin_smoke_v21` e `ryujin_skull_base_v21`. O shader `ryujin_smoke_core` é experimento reprovado; seu passe de renderização está desativado por padrão pela propriedade `bleachmod.ryujinOpaqueCoreExperiment`.

## Provas executadas nesta auditoria

- `git diff --check`: sem erro; apenas avisos de conversão CRLF.
- `./gradlew.bat test regressionTest --offline --console=plain`: **BUILD SUCCESSFUL** em 59 s, 9 tarefas (4 executadas, 5 atualizadas). Os testes cobrem contratos e regressões, não equivalem a prova de GLSL, composição, iluminação ou som.
- Inspeção das capturas de QA noturno `cycle118-1795126068181` e `cycle118-1795443373198` no tick 199, com câmera local traseira a 96 blocos. São substitutas de ponto de vista, não um segundo cliente conectado.
- Inspeção de `performance.json` do primeiro ciclo: p50 17,34 ms e p95 36,42 ms no recorte declarado como sol sustentado/formação; há 167 amostras e captura ativa. O outro ensaio registrou p50 30,41 ms e p95 59,22 ms. As condições não foram isoladas; não atribuir a diferença ao shader ou à alteração de ordem de desenho.

## Diagnóstico crítico

| Prioridade | Achado observado | Causa provável / limite da prova | Correção e aceite necessários |
|---|---|---|---|
| P0 | Na vista traseira externa sem núcleo opaco, o disco solar fica totalmente exposto após a mordida. | A composição da boca/oclusão foi resolvida na vista frontal; o volume traseiro não fecha visualmente a área solar vista do lado oposto. | Criar cobertura traseira ligada ao maxilar e à abertura da boca, respeitando profundidade, sem reproduzir rosto na nuca. Comparar ticks 193, 196, 199 e 206 em frente, ¾, lateral e traseira, inclusive de longe. |
| P0 | O ensaio de núcleo opaco forma um oval preto rígido na traseira e ainda deixa uma fresta luminosa inferior. | Opacidade integral substitui a leitura de fumaça por uma superfície sólida; não acompanha o contorno inferior da mandíbula. | Manter o núcleo desligado. Prototipar máscara/volume de oclusão localizado na mordida, com borda orgânica e sem silhueta geométrica sólida. Reprovar se houver qualquer fresta solar fora da boca ou “disco preto” nas costas. |
| P1 | `RyujinSmokeV21Material.ready()` exige `core != null` mesmo quando `ryujinOpaqueCoreExperiment` está desligado. `register()` também carrega o core no mesmo `try` dos materiais de produção. | Falha ou ausência do shader experimental pode derrubar toda a apresentação v21, embora o passe não seja usado. Trata-se de defeito de isolamento confirmado no código, não de falha reproduzida no cliente. | Desacoplar registro e disponibilidade do shader experimental. Testar carregamento do v21 sem o arquivo de experimento em cópia descartável do resource pack; fallback v20 apenas quando material produtivo falhar. |
| P1 | A medição de cadência varia bastante entre execuções; ganho da última otimização de vértices não está comprovado. | O patch reutiliza amostras por vértice, mas ainda cria `SmokeVertex[]`, `SmokeVertex`, `Vec3` e vetores temporários a cada quadro. Screenshots e cenas diferentes contaminam os números. | Repetir benchmark pareado com mesmos ajustes, posição, gravação desligada e múltiplas passagens. Registrar p50/p95/p99, pausas de GC e triângulos por fase e distância; só então aceitar ganho. |
| P1 | A avaliação de movimento facial foi feita por quadros soltos e QA local, sem prova audiovisual contínua desta versão. | Imagens isoladas não mostram se testa, maçãs, mandíbula e vórtices movem-se organicamente ou “saltam”. | Captura contínua 0–320 com som e Shimmer; rever em velocidade normal e quadro a quadro entre 116–207, incluindo reação da luz e legibilidade do rosto à noite. |
| P1 | Não houve segundo cliente simultâneo vendo o mesmo relógio da cena. | O orbitador de QA altera a câmera de um único processo; não prova sincronismo nem limpeza de efeitos remotos. | Teste de dois clientes conectados ao servidor, com ativação por um e gravação pelo outro; validar formação, mordida, cancelamento, distância e retorno ao mundo. |
| P2 | A prova de áudio permanece incompleta. | O gravador automatizado salvou framebuffer sem áudio; logs de disparo e supressão de música vanilla não atestam mistura e impacto auditivo reais. | Gravar saída de áudio do cliente junto da cena; ouvir transições da voz, música, mordida e selo, sem mascaramento ou silêncio inesperado. |

## Ordem de trabalho recomendada

1. Corrigir o isolamento do shader experimental e manter a variante opaca fora do perfil de teste padrão.
2. Resolver a mordida vista de fora por geometria/máscara de oclusão vinculada à mandíbula. Fazer primeiro prévia em quatro ângulos; só integrar se preservar a leitura frontal.
3. Gravar vídeo contínuo com áudio para avaliar formação e movimento da fumaça; ajustar vórtices, bordas e densidade com base no movimento, não apenas em screenshots.
4. Medir custo com ensaio pareado e corrigir alocações ou LOD apenas se o perfil localizar um gargalo real.
5. Validar dois clientes, cancelamento, recarga gráfica, limpeza e perfis Shimmer. Homologar somente após essa matriz completa.

## Limites e preservação

Nenhum resultado desta auditoria prova que a cena esteja “perfeita” ou pronta para encerramento. Não alterar jogo de câmera, duração ou áudio para mascarar defeitos de geometria. Preservar o estado de outras frentes presente no checkout; esta auditoria não fez merge nem commit.

Evidências: `run-benihime-qa/base/ryujin-bankai-qa/cycle118-1795126068181/02_night_front/screenshots/frame-t199.png`, `run-benihime-qa/base/ryujin-bankai-qa/cycle118-1795443373198/02_night_front_r02/screenshots/frame-t199.png` e respectivos `performance.json`. Histórico técnico anterior: `Docs/poderes/ryujin-fumaca-organica-2026-11-19.md`.
