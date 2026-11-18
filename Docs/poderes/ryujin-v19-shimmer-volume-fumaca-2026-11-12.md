# Ryūjin v19 — volume e formação, alvo Shimmer

12/11/2026. Continuação da v18, autorizada pelo usuário. **Candidata implementada e testada; ainda não homologada visualmente pelo usuário.** Nesta rodada o alvo é Shimmer isolado; a revisão de tecnologia de shaderpacks fica para outra etapa.

## Escopo e contratos

Branch `Feature-Poderes-bankais`, base `000aca95`. Nenhum merge/push ou alteração em outras frentes. Mantidos 320 ticks/16 segundos, câmera/zoom aprovados, áudio B e falas, posição circular do sol, pausa com energia na boca e corte imediato no selo. Não há fluxo puxando energia até a katana. Ativação, proteção e combate do servidor permanecem intactos.

O arquivo `RyujinBankaiCamera.java` conserva SHA-256 `ead9d576f0f90e46de7d95d0d81cce0c645a2bc3d709de410f4756c4383d568e`.

## Implementação

### Fogo e fumaça

`RyujinFireLayout.clearMouth` começa uma transição suave em 144 e a completa em 184. Na região central do ator, baixa as línguas próximas a 1,15 m e o fundo a 2,8 m, preservando raízes, intensidade lateral, base e lâmina. A influência desaparece gradualmente até as laterais. Os cartões são desviados até 2,2 m para fora; a alteração não depende de coordenadas da tela. O fogo associado à caveira passa para 34 m atrás do ator, atrás da mandíbula.

`RyujinSkullSmoke.flow` substitui o percurso quase estático por uma ondulação que percorre cada ramo. Raízes e chegadas ficam estáveis, enquanto o trecho central transporta a fumaça. Segmentos vizinhos compartilham exatamente a mesma avaliação nas junções. O relógio da cena define posição e textura; não se acumulam simulações por FPS. Seis raízes e os níveis de detalhe anteriores são preservados. Não se multiplicou a quantidade de partículas para esconder defeitos.

### Casca e garganta

A nova fonte genérica fica em `tools/models/lab/codex/ryujin_skull_v19/codex_ryujin_skull_volume_v19.bbmodel`. São seis malhas: face, parte posterior do crânio, face da mandíbula, queixo, profundidade mandibular e garganta. Sobrancelhas e maçãs projetam-se; órbitas recuam; a mandíbula tem seção curva. O atlas aprovado foi reutilizado **sem editar seus pixels**.

A garganta usa anéis recuados e um fundo triangular fechado. A entrada é transparente e a densidade cresce em profundidade. Sua abertura acompanha as duas bordas da boca, em vez de desenhar uma mancha numa altura fixa. O sol continua à frente do fundo e atrás da face durante a mordida; sua geometria não é achatada.

O formato de malha livre não passa pelo construtor padrão de cubos GeckoLib desta instalação. Portanto, o Blockbench exporta **OBJ nativo**, e `RyujinSkullMesh` lê um subconjunto estrito desse arquivo, sem abrir MTL ou carregar bibliotecas externas. `RyujinSkullVolumeRenderer` aplica os pivôs/poses pelo mesmo relógio da cena. O rig GeckoLib v18 continua como fallback caso o recurso falhe; isso não é apresentado como export GeckoLib de malha livre.

Renderização: face com descarte alfa e profundidade para mascarar o sol; casca posterior tênue sem escrita de profundidade; garganta côncava escura com borda desfeita. Reutilizam-se materiais já existentes. O relevo recebe um contraste discreto calculado por normais, com leitura noturna; isso **não** equivale a sombras físicas ou a novas luzes Shimmer. A luz solar Shimmer anterior continua responsável pela iluminação do mundo.

A mandíbula desce para abrir e sobe para morder; o crânio se eleva menos que no rig anterior, mantendo a abertura junto ao sol. A pose fechada conserva o queixo aprovado. O fechamento/selo continuam nos marcos 199/207/210. Cache de geometria é invalidado na recarga de recursos e saída do mundo. O profiler conta triângulos separadamente dos cartões; reduzir cartões não prova redução de custo total.

## Ciclos de correção e provas

1. Ensaio inicial: 30 malhas/4.942 triângulos com dentes adicionais. Reprovado no cliente: dentes pareciam blocos, fundo era uma faixa dura e casca posterior era muito evidente. A versão não é candidata à homologação.
2. Correção: dentes adicionais removidos, relevo incorporado à face, casca posterior esmaecida e entrada da garganta com gradiente. Fonte final: **6 malhas/4.398 triângulos**, incluindo fechamento do fundo.
3. Vista distante reprovou uma cavidade ainda larga/densa demais e uma correção de terreno que invertia o movimento mandibular. O funil afunila mais rápido e fica denso apenas no fundo; a mandíbula volta a descer na abertura. Partes inferiores da aparição espectral podem atravessar o terreno, como na pose fechada anterior; não se promete adaptação física a qualquer relevo.
4. O adaptador `package_runtime.py --check` confere posições, topologia e UVs contra a fonte e igualdade byte a byte entre OBJ nativo e recurso empacotado. Essa checagem encontrou `uv_height=1280` herdado para o PNG de 1254 px; a nova fonte fixa ambas as dimensões em 1254. Não gera um OBJ fingindo ter sido exportado pelo editor.

Hashes da fonte final:

- `.bbmodel`: `35183ece0733db12102e79d0ff6389d981b19d42a69a813c12bdb7e6285d4233`.
- OBJ nativo/runtime: `c0d1ce92b1cda45139fdcfc02ba2732811a445724db3e31a0ae909acea8728d1`.
- JAR em validação: `54d839aa0aeb1059b0d41e2429f50ec4d9e3fb94a9c1668dfbf947f068308661`.

`check build` passou com **198 regressões**, incluindo leitura do OBJ, profundidade da garganta, abertura mandibular, posicionamento das chamas e continuidade dos ramos. `runGameTestServer -PryujinV17Qa=true` passou com **297/297 testes obrigatórios**. Logs arquivados na [pasta de QA](qa/codex/ryujin-v19-20261112/). O JAR manteve o hash acima depois dos GameTests.

## Bateria final e evidências

Sete execuções sequenciais em mundos descartáveis, sem dois clientes/Gradles simultâneos. Todas encerraram com código 0, `completed=1` e `post_end_clean=true`. Um único JAR: `54d839aa…`. Cada diretório contém manifesto de mods/flags, log, CSV de cadência e relatório de limpeza.

- [Noite frontal com áudio e vídeo](qa/codex/ryujin-v19-20261112/final/night_front/): close aprovado preservado; mordida/selo; arma e fumaça legíveis no close final. A sonda frontal antiga no tick 204, ROI `[560,420,720,485]`, encontrou **zero** pixels solares claros abaixo da mandíbula. Esse recorte não prova todos os ângulos.
- [Dia em ¾, observação a 36 blocos](qa/codex/ryujin-v19-20261112/final/day_three_quarter/): composição completa, volume, garganta e pausa com sol na boca. É uma câmera QA externa no próprio cliente.
- [Perfil noturno a 36 blocos e reload](qa/codex/ryujin-v19-20261112/final/night_profile_reload/): recarga solicitada em 144, concluída, e OBJ carregado novamente. Não houve fallback de malha; a cena terminou limpa.
- [Cancelamento durante a mordida](qa/codex/ryujin-v19-20261112/final/cancel_bite/): interrupção em 196; nas 680 amostras a partir de 201, cartões/triângulos/luzes ficaram em zero.
- [Morte no tick 86](qa/codex/ryujin-v19-20261112/final/death/): limpeza antes da formação do rosto. Não é prova de morte durante a mordida.
- [Medição da malha](qa/codex/ryujin-v19-20261112/final/perf_mesh/) e [controle com rig v18](qa/codex/ryujin-v19-20261112/final/perf_legacy/): mesmo perfil Shimmer, fogo/câmera/relógio, sem screenshots nem gravação.

No controle de custo em Intel Iris Xe, 1280×720, detalhe HIGH, sem VSync e limite de 120 FPS, a janela 112–175 registrou mediana/p95 de **16,43/25,05 ms** com volume e **11,29/18,64 ms** com fallback v18. É um par de execuções, não benchmark estatístico nem timer de GPU: revela custo adicional, não comprova otimização. Gravações com screenshots tiveram cadência pior e não foram usadas para concluir esse custo. A janela 172–193 com volume marcou 13,65/19,71 ms. Novas medições/LOD ou buffers persistentes são opções futuras se o custo incomodar no cliente do usuário.

Pico observado nas execuções visuais: **270 cartões**, **4.398 triângulos da caveira**, **192 partículas próprias** e **1 luz solar Shimmer**. Os triângulos são custo adicional, contabilizado separadamente. A luz/material e a textura do sol não foram incrementados nesta rodada.

[Pranchas nativas finais](qa/codex/ryujin-v19-20261112/blockbench-release/) incluem cinza frontal, ¾, perfil e textura em ¾, com hashes da fonte/export. [Ensaios rejeitados](qa/codex/ryujin-v19-20261112/rejected/) preservam os dentes em blocos e a garganta em disco como exemplos do que não promover.

O [vídeo frontal com áudio](qa/codex/ryujin-v19-20261112/final/night_front/review-with-audio.mp4) vem do framebuffer e do WAV do motor OpenAL, sem microfone. Seu alinhamento usa tempo de parede/criação de arquivo e é aproximado; contém 17,4 s com margens/retorno e quadros repetidos para manter o tempo. A duração contratual da cena continua em 320 ticks. Não foi feita nova avaliação perceptiva nem remixagem de áudio.

## Limites e próxima revisão

**Retorno humano em 12/11:** o usuário considera o modelo da caveira bom e pede planejar fluxo de fumaça no próprio rosto e uma nuvem que envolva a profundidade. Essa aprovação é do modelo; não homologa automaticamente toda a transformação, performance ou multiplayer. A nova etapa e a remodelagem futura da Benihime estão no [plano de rosto vivo e articulação](plano-rosto-fumaca-ryujin-e-benihime-articulada-2026-11-12.md), somente documental. O método comprovado foi consolidado no [protocolo de modelagem](protocolo-modelagem-rigs-vfx-2026-11-12.md).

- O atlas frontal ainda participa fortemente da leitura; este é um volume de fumaça estilizado, não uma reconstrução anatômica completa.
- Apesar das vistas verificadas, acabamento de dentes, junções do fundo e intensidade da fumaça continuam sujeitos à avaliação visual do usuário. A casca posterior precisa permanecer tênue.
- A nova geometria custa mais que o rig v18. Não prometer ganho de FPS por haver menos cartões; repetir medições se outros mods/cenas forem adicionados.
- A adaptação a terreno irregular e oclusão em qualquer posição de observador não foram homologadas globalmente.
- Captura externa do próprio cliente é prova de composição, **não** prova de sincronização entre dois clientes TCP.
- O usuário precisa avaliar movimento e aparência da candidata antes de chamá-la de homologada.
- Não alterar shaderpacks, perfil integrado ou dependências nesta rodada.

Entrega técnica pronta para avaliação. **Pausar novos incrementos de shader/tecnologia gráfica**, conforme solicitado. A autorização de clicar em avisos do Blockbench foi concedida pelo usuário somente nesta sessão; foram usados acessos pontuais na instância Codex/8788, sem autorização permanente ou alteração da instância Antigravity.

## Aprendizado reutilizável

Malhas livres exigem prova do export/parser/renderer reais. Compare a forma cinza e a textura em vistas separadas antes de integrar. Detalhes pequenos no editor podem virar blocos gigantes na câmera de jogo; o teste de 30 malhas revelou isso e foi rejeitado. Materiais posteriores e de cavidade precisam de densidade por profundidade e bordas suaves, não apenas tintas pretas. Registre orçamento de malha e cartões separadamente e compare desempenho sem gravação antes de concluir que houve otimização.

Origem e proposta aprovada: [acabamento v18](ryujin-v18-acabamento-volume-fumaca-propostas-2026-11-12.md). Referência anterior: [execução da caveira](ryujin-v17-caveira-320t-execucao-2026-11-11.md).
