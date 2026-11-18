# Frente F — próximo ciclo: luz dinâmica, partículas, sombras e comparação Shimmer

**Data:** 16/11/2026  
**Responsável:** Antigravity — execução no laboratório F; Codex audita depois  
**Status:** plano de execução de laboratório; sem homologação de tecnologia ou promoção à produção  
**Raiz de produção:** `C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack`  
**Laboratório F já usado:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack`

## Comparação técnica e ponto de partida

### Shimmer

- O Shimmer 0.3.0 tem prova anterior no nosso perfil-alvo Forge 1.20.1: testes ON/OFF registraram alteração de cor em superfície e uso em Ryūjin. Não repetir essa prova sem uma pergunta nova.
- O suporte a shaderpack não é automático. A documentação para shader authors exige que o próprio shaderpack consuma a marca de bloom e/ou os dados de luz colorida fornecidos pelo Shimmer. O documento é antigo e declara seu caráter alpha; antes de codificar, verificar a interface efetiva do JAR 0.3.0 e do Oculus 1.8.0 usados no perfil.
- O teste anterior com Shimmer + Embeddium + Oculus + Complementary falhou antes de entrar no mundo com `FabricBlockView`. Preserve essa evidência; ela não prova que Shimmer seja a causa. Não tente resolver adicionando Fabric API por tentativa.

### Photon 2

- Photon 2.2.11 foi executado no laboratório NeoForge 1.21.1. Seus efeitos dinâmicos iluminam a imagem final por uma passagem de tela e profundidade. Luzes de FX, partículas Photon e API Java são fontes diferentes; partículas Photon precisam ser marcadas como iluminadas por dynamic lights.
- Photon informa suporte a sombras de tela ou voxel, com custo dependente principalmente da área coberta pelas luzes; luzes coloridas/flares não significam que o lightmap do jogo foi alterado.
- Sob shaderpack, a luz Photon é sobreposta à imagem final: a iluminação, as sombras e os reflexos internos do shaderpack não recebem essa luz. Partículas vanilla desenhadas após a passagem permanecem sem luz sem integração de shaderpack. Água e outros blocos translúcidos também têm limitações documentadas.
- Na rodada F2 recente, os valores de glow restrito reduziram o halo comparado à variante cinematográfica, mas o ensaio combinou emissão visual e luz Photon. Não isolou cada efeito, nem mediu frametime, flicker ou custo de GPU. O próximo teste deve resolver essas lacunas.

### Limite da comparação

Shimmer 0.3.0 no alvo Forge 1.20.1 e Photon 2.2.11 em NeoForge 1.21.1 não formam um A/B de runtime justo. Não declarar Photon “melhor que Shimmer” comparando esses dois perfis. O relatório deve comparar funcionalidades e evidências por ambiente. Para sustentar “melhor no nosso alvo”, compare primeiro o Shimmer existente com o shaderpack integrado no mesmo perfil Forge 1.20.1, mesma cena, câmera, resolução e hardware. Photon 2 fica como laboratório separado de capacidades e autoria.

O sol é a luz direcional/ambiental do shaderpack e do ciclo dia-noite. Não criar uma luz pontual dinâmica para substituir o sol. Use dia, entardecer e noite como condições para medir contraste das luzes locais e interação com o céu/tonemapping.

## Objetivo do ciclo

Entregar um ensaio reproduzível que determine, separadamente, se e como cada caminho ilumina: (a) a própria partícula/fonte, (b) as superfícies próximas, (c) entidades/blocos de entidade, (d) a área bloqueada por sombras, (e) materiais translúcidos; e qual custo cada recurso adiciona em Intel Iris Xe. A estética desejada é legível, colorida e integrada ao shaderpack, com núcleo emissivo controlado, halo sem clipping e transições temporais estáveis.

O resultado esperado não é uma opinião visual isolada. Deve haver controles ON/OFF, capturas rastreáveis, séries temporais, métricas por ROI e benchmark repetido. Se um recurso não estiver disponível no perfil, registre bloqueio técnico com log e proponha um próximo passo; não o marque como aprovado.

## Limites obrigatórios

1. Trabalhe apenas nas worktrees/perfis isolados da Frente F. Não altere código-fonte de produção, config global, G2 canônica, saves pessoais, nem recursos do projeto Bleach.
2. Mantenha originais H1/H2/F2 e variantes já geradas; faça cópias versionadas com identificadores novos. Não sobrescreva FX, imagens, logs ou manifests anteriores.
3. Confirme antes da execução raiz, branch, HEAD, `git status`, perfil, loader, versões e hashes dos JARs relevantes. Registre também GPU, driver, Java, resolução e shaderpack.
4. Não instale ferramentas, mods, APIs ou dependências adicionais. Use o que já está configurado. Se faltar recurso necessário, pare nesse ponto e reporte a lacuna com evidência.
5. Não copie soluções de um perfil para outro como se fossem compatíveis. Photon 2/NeoForge 1.21.1 não comprova compatibilidade Forge 1.20.1. Não promover protótipo a Ryūjin, Senbonzakura ou produção.
6. Uma cópia isolada do shaderpack G2 pode ser usada para um protótipo F de compatibilidade. Preserve o arquivo original e seus hashes; não publique nem substitua o pacote G2. A integração deve ser opcional e manter fallback quando Shimmer estiver ausente.
7. Não faça commit, push, merge, rebase, reset, stash, sincronização de branches ou edição do Notion canônico. Atualize apenas seus próprios relatórios na base Documentos dos agentes, seguindo o protocolo e `instructions_version=0.0.6`.
8. Não invente FPS, frametime, timers de GPU, estabilidade, licença ou compatibilidade. Separe fatos, logs, observações visuais, hipóteses e não testado.

## Fase 0 — retomar e proteger as evidências

- Confira os artefatos F2/H1/H2, scripts, relatórios e processos residuais. Se algum processo estiver vivo, identifique executável, perfil e PID antes de tomar qualquer ação; não encerre processo não pertencente ao ensaio.
- Confira os três FX originais de props e a cópia comparativa glow. Verifique manifestos, hashes e diretórios de captura; não gere substitutos se os arquivos já estiverem válidos.
- Registre a situação atual e a lista exata do que não será repetido. A execução anterior ON/OFF de Shimmer solo permanece evidência histórica útil, não deve ser descartada nem contada como teste deste ciclo.

**Gate F0:** prosseguir apenas quando isolamento, artefatos preservados e estado dos processos estiverem documentados.

## Fase 1 — inventário de capacidades e desenho do ensaio

Para cada perfil, inspecione documentação e arquivos locais antes de alterar qualquer coisa:

- **Alvo Shimmer:** Forge 1.20.1, Shimmer 0.3.0, Embeddium 0.3.31, Oculus 1.8.0 e cópia do shaderpack G2. Confirmar versões e estado real em runtime. Verificar no JAR/fonte da versão pinada como shaderpacks devem ler luzes, como funcionam configurações de bloco, entidades, itens e compatibilidade com o Oculus.
- **Laboratório Photon:** NeoForge 1.21.1 + Photon 2.2.11 conforme instalação existente. Confirmar extensões de luz, emissor de partículas, material lit, sombras, config efetiva e limitações com shaders.
- Fazer uma tabela de recursos por perfil: existe / não existe / existe com integração / não verificado; evidência e caminho de recuperação.
- Reproduzir primeiro o erro `FabricBlockView` com log/crash preservado e registrar se o estado atual do perfil mudou. Não alterar dependências para contorná-lo. Caso o perfil não entre no mundo, separar o caminho Shimmer solo do caminho Shimmer+shader e continuar apenas o que estiver isolado e autorizado.

**Gate F1:** nenhuma API/layout de buffer será implementada com base somente em documentação antiga. Identificar o contrato exato do Shimmer 0.3.0 e do runtime de shaders; se não for verificável, marcar bloqueado e entregar evidência.

## Fase 2 — matriz visual controlada

### Fontes de luz locais

Criar cenas estáticas e repetíveis com câmera e exposição idênticas. Testar uma fonte por vez antes de combinações:

- Tocha vanilla; lanterna normal; lanterna das almas.
- Lâmpada de redstone desligada e ligada.
- Glowstone e sea lantern/bloco luminoso.
- Fogueira como fonte emissiva/particulada, separando sua chama das partículas de fumaça.
- Fonte de luz sustentada por item/entidade ou FX, apenas quando o perfil tiver suporte comprovado.
- Dia claro, entardecer/chuva e noite interior/exterior. O Sol permanece o componente direcional do shaderpack, não uma luz local dinâmica.

Use cores com intenção material: âmbar quente (tocha), dourado suave (lanterna), ciano (lanterna das almas), branco neutro (sea lantern), vermelho/laranja (brasa), azul/violeta (protótipo espiritual). Para cada cor, salvar valores RGB e a forma em que foram configurados. Controlar luminância e exposição para evitar que bloom transforme todas as cores em branco.

### Partículas: controles independentes

Montar as condições abaixo sem combinar variáveis no mesmo passo:

1. Fonte visual emissiva ligada, luz dinâmica desligada.
2. Fonte emissiva desligada, luz dinâmica ligada.
3. Partícula que recebe iluminação dinâmica, com luz/sombra do emissor desligada ou em valor mínimo.
4. Luz dinâmica da partícula ligada com partícula visual mínima/invisível, quando suportado, para medir iluminação na parede sem halo do sprite.
5. Tudo ligado.
6. Controle sem partícula e sem luz.

Cobrir, em cada perfil quando suportado: partícula própria do Photon; partícula vanilla (tocha/fogo, fumaça, chuva ou partículas de bloco). Não inferir que Photon ilumina partículas vanilla. Se não houver API/integração para luz nas partículas vanilla, documentar como limite distinto.

### Amostragem visual e critérios

Cada cena terá captura em: sprite/fonte; superfície adjacente voltada à luz; superfície atrás de um obstáculo; material distante de controle; água/vidro se o perfil alegar suporte. Fixar ROIs por coordenadas na captura, registrar mean/median RGB, luminância, pixels saturados/clipped e diferença ON/OFF. Usar imagens sem HUD quando possível, sem remover a captura original do manifest.

Critérios observáveis por cenário:

- Fonte identificável, cor preservada, brilho sem núcleo branco excessivo.
- Superfícies próximas mudam de luminância/crominância no ON em relação ao OFF.
- A superfície fora do alcance/ocluída não recebe a mesma contribuição que a superfície exposta.
- Mudança de cor da fonte aparece como mudança correlata nas superfícies.
- Desligar, apagar, remover ou descarregar a fonte remove a contribuição; sem luz fantasma após mudança de cena/dimensão/reload aplicável.
- Repetir pelo menos 10 segundos em sequência de quadros ou vídeo para detectar flicker, atraso, popping e vazamento temporal. Um conjunto de PNGs estáticos não comprova ausência de flicker.
- Não tratar o valor RGB da própria partícula como prova de iluminação de parede. Não tratar emissividade, bloom, iluminação dinâmica e sombra como o mesmo efeito.

## Fase 3 — sombras independentes

Para cada mecanismo disponível, manter a fonte/posição/cor e a cena constantes; alternar somente sombra:

- Shimmer: verificar se a versão testada oferece sombras reais para aquela classe de fonte. Se não oferecer, marcar “não suportado/não demonstrado”; não inferir sombra de gradiente ou bloqueio de luz do shader.
- Photon: comparar sombra OFF, screen-space e voxel; anotar configurações efetivas, quantidade de luzes com sombra, resolução, número de passos e orçamento de voxel. Não habilitar todas as opções de alto custo ao mesmo tempo no primeiro passe.
- Obstáculos: parede sólida, cerca, folhas e vidro/água; verificar limitação de screen-space para geometria fora da tela e de voxels/translucência.
- Entregar pares visuais e ROIs em face iluminada, penumbra, sombra e fundo; medir diferença e registrar artefatos (halo fora do obstáculo, sombra desconectada, serrilhado, atraso de voxel).

Uma “sombra visual” só passa quando o teste OFF/ON demonstra área oculta pela geometria, com a fonte e a imagem ambiente controladas. Ausência de sombra deve ser aceita como resultado negativo do recurso, não encoberta por bloom.

## Fase 4 — integração exploratória com shaderpack

No perfil-alvo, executar uma matriz separada: shaderpack G2 sem Shimmer; Shimmer sem shader; shader + Shimmer sem integração específica; shader + Shimmer com integração opcional em cópia F, somente se a interface do JAR e do Oculus tiver sido verificada.

- Registrar o comportamento em cada estado de carregamento. Não chamar sobreposição de luz em imagem final de integração física com sombras/reflexos internos.
- Validar os buffers/IDs e macros com teste diagnóstico visual temporário e removível na cópia F; depois testar material final sem os marcadores de diagnóstico.
- Verificar a diferença por classe de material (opaque/cutout/translucent), block light versus luz ambiental, tonemapping/exposição, TAA/ghosting, mudança de dimensão e fallback sem Shimmer.
- Não editar a pasta canônica da G2 nem alegar que a Frente G aprovou integração. Se a G2 atual não tiver os passes/formatos necessários, preparar proposta de interface e diff isolado para revisão, sem avançar o gate G2.

**Gate F4:** só classificar integração como comprovada quando código/pacote isolado carrega, shader compila, marcadores e dados corretos chegam ao pass esperado e a luz muda superfícies de modo reproduzível. Se não atingir, fornecer diagnóstico mínimo e bloqueio preciso.

## Fase 5 — desempenho reproduzível

Reutilizar o harness de performance já existente quando conseguir medir o processo certo. Antes do benchmark, validar que o modo de captura não injeta custo dominante. Separar uma coleta visual com screenshots de uma coleta de desempenho sem screenshots/gravação.

- Intel Iris Xe; resolução constante 1280×720; mesma cena, câmera, chunks carregados, luz, shaderpack, driver e perfil; VSync e limitador de FPS documentados e mantidos iguais em A/B.
- Estados A/B: baseline sem o recurso; fontes sem sombra; fontes com sombra; partícula iluminada sem sombra; combinação representativa; perfis de qualidade/resolução de iluminação quando disponíveis.
- Fazer warm-up e no mínimo três execuções de 30 s por estado. Informar mediana, p95 e p99 dos frametimes, FPS médio apenas como complemento, dispersão e condições. Preservar dados brutos por execução.
- Registrar CPU/processo, memória e, se o harness atual realmente fornecer, GPU time. Não converter uso percentual de GPU ou amostra pontual de FPS em frametime de GPU.
- Calcular delta ON–OFF na mesma stack e mostrar intervalo/variação entre execuções. Se a ferramenta disponível não oferecer frametime confiável, reportar “desempenho não verificado” e solicitar autorização antes de instalar instrumentação.
- Comparar Shimmer vs Photon somente dentro de pares de mesmo loader/version stack, ou comparar separadamente suas capacidades sem ranking de custo entre stacks.

## Gate e critério de conclusão do ciclo

Não concluir pelo número de cenas executadas. O ciclo fecha somente quando todos os itens abaixo forem PASS, ou houver um bloqueio externo descrito com caminho, log e consequência:

1. Inventário de ambiente/versões/hash e preservação dos artefatos anteriores.
2. Matriz que separa sprite emissivo, superfície iluminada, bloco emissor e fonte de luz.
3. Pelo menos duas cores testadas para cada categoria de fonte que o mecanismo realmente suportar; suporte ausente documentado.
4. Partícula Photon e partícula vanilla com teste individual, ou bloqueio de capacidade comprovado para uma delas.
5. Teste separado de sombras com obstáculo e perfil sem sombra como controle.
6. Compatibilidade do shaderpack definida como integrado, sobreposição, incompatível ou não verificado, com prova para a classificação.
7. Série temporal para flicker/ghosting e limpeza de luzes.
8. Benchmark repetido por estado com dados brutos, ou limitação explícita do harness sem métricas inventadas.
9. Tabela final Shimmer vs Photon com loader/versão, efeitos, partículas, superfícies, translúcidos, sombras, shader integration, desempenho e limitações.
10. Relatório local completo, galeria referenciada por manifest, scripts reexecutáveis, hashes e conclusão curta sobre qual caminho merece o próximo protótipo.

Se um item não puder ser feito com as dependências existentes, não improvisar uma substituição. Registrar PASS/FAIL/BLOCKED/NÃO TESTADO, preservar o trabalho e entregar plano específico de desbloqueio. A instrução “não parar até atingir e verificar” significa continuar até cumprir os critérios possíveis dentro destes limites; não autoriza mudar escopo, instalar dependências, tocar produção ou ultrapassar os gates humanos.

## Entregáveis do Antigravity

1. `Docs/poderes/qa/antigravity/f/rodada-<ID>/RELATORIO-F-LUZ-DINAMICA-SHIMMER-PHOTON.md` com objetivo, ambiente, método, matriz, resultados, limites e próxima decisão.
2. `manifest.json` incluindo caminho, hash SHA-256, resolução e ROI para cada imagem; ligar cada execução aos logs e à configuração usada.
3. Dados brutos de benchmark por execução e resumo agregado com script/comando reprodutível.
4. Cópia do shaderpack/perfis de laboratório e diff da integração opcional; nenhum arquivo canônico da G2 alterado.
5. FX/variantes com IDs únicos e manifestos de origem; originais preservados.
6. Uma comparação final que diga claramente: **o que Shimmer já comprovou no alvo**, **o que Photon comprovou apenas em NeoForge**, **o que melhorou visualmente**, **custo efetivamente medido**, **limites restantes** e **qual hipótese deve ser testada em seguida**.
7. Atualização somente da página Notion de autoria Antigravity existente ou nova página própria, na base privada já autorizada. Não editar o parecer F do Codex nem documentos canônicos; verificar a gravação e registrar caminhos locais e hashes.

## Referências primárias para consulta

- Shimmer repo e licença: https://github.com/Low-Drag-MC/Shimmer
- Shimmer 1.20.1 releases: https://github.com/Low-Drag-MC/Shimmer/releases
- Guia Shimmer para autores de shader (antigo/alpha; verificar contra o JAR 0.3.0): https://github.com/Low-Drag-MC/Shimmer/wiki/Shader-Compatibility.-(For-Shader-Dev)
- Luzes coloridas Shimmer: https://github.com/Low-Drag-MC/Shimmer/wiki/Coloured-Lights
- Photon 2 dynamic lights: https://low-drag-mc.github.io/LowDragMC-Doc/en/photon2/dynamic-lights/
- Photon 2 lit particles/shader: https://low-drag-mc.github.io/LowDragMC-Doc/en/photon2/particle-system/lifetime-and-speed-modules.html
- Photon 2 Java dynamic-light API: https://low-drag-mc.github.io/LowDragMC-Doc/en/photon2/java-api/dynamic-lights-api.html
- Relatório F2 Photon já auditado: Notion `Frente F — Photon 2 — revisão Codex de cenários e props dinâmicos (16-11-2026)` e relatório local `Docs/poderes/qa/antigravity/f/rodada-20261116-glow-compare/REPORT-F2-GLOW-COMPARE.md`.
- Comparativo histórico Shimmer/Ryūjin: `Docs/poderes/ryujin-v12-luz-distribuicao-desempenho-2026-11-06.md`, `Docs/poderes/ryujin-v16-acabamento-e-perfis-forge-2026-11-07.md` e `Docs/poderes/ryujin-v19-shimmer-volume-fumaca-2026-11-12.md`.
