# Prompt de execução — G2: refinamento de cor e perfis do Bleach Graphics Pack

## Papel e autoridade

Você executa a Frente G como implementador Antigravity. Faça uma iteração limitada de refinamento da G2 sobre o shaderpack independente **Bleach Graphics Pack**. A G1 está homologada conforme registro central; a G2 está autorizada para execução e revisão independente. **G3 continua não autorizada.**

Use o worktree isolado existente `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab`. Não edite o checkout de produção do Bleach Mod, não integre efeitos da Frente F, não toque nos FX Photon, e não instale ferramentas ou altere configuração global.

Antes de alterar arquivos, confirme worktree, branch/HEAD, `git status`, estado do perfil local e fontes canônicas G/G-F. Preserve alterações preexistentes de terceiros. Registre baseline dos arquivos que pretende mudar e mantenha backup/diff recuperável. Se o worktree ou os artefatos não corresponderem, pare e reporte a discrepância.

## Objetivo visual

Refine somente a transformação final de cor e os valores já existentes dos perfis gráficos. Queremos uma apresentação Bleach mais coesa e cinematográfica, com contraste e cor deliberados, mantendo blocos, texturas, materiais e entidades Minecraft imediatamente reconhecíveis.

A revisão é visual e de configuração do shaderpack. Não acrescente passes, recursos de bloom, iluminação dinâmica, SSR, neblina, nuvens, efeitos de câmera ou integrações novas nesta rodada. Não use resultados Photon/NeoForge como prova da G2.

## Escopo de edição permitido

1. Inspecione o `final.fsh`, `shaders.properties`, os perfis disponíveis e os relatórios/capturas atuais antes de editar.
2. Limite as alterações a `final.fsh` e à configuração de perfis já existente em `shaders.properties`, além de documentação/evidências de G2. Não refatore o pipeline nem mexa em outros passes.
3. Mantenha compatibilidade com o ambiente registrado: Minecraft 1.20.1 Forge 47.4.10, Oculus 1.8.0, Embeddium 0.3.31, Java Temurin 17 e Intel Iris Xe.
4. Preserve a possibilidade de desligar o shaderpack e retornar à imagem vanilla. Não introduza diretivas ou recursos GLSL que o pipeline Oculus usado não compile.
5. Perfis existentes: `MINIMUM`, `LIGHT`, `BALANCED` e `HIGH`. Dê a cada um uma diferença visual previsível e documentada, sem criar perfis extras:
   - `MINIMUM`: transformação praticamente neutra, usada como referência de custo/compatibilidade.
   - `LIGHT`: correção sutil, saturação contida e contraste baixo.
   - `BALANCED`: intenção cinematográfica visível, com detalhe de textura e cores locais preservados.
   - `HIGH`: tratamento mais expressivo, ainda sem esmagar sombras ou estourar superfícies claras.
6. Se precisar mudar a curva matemática, explique por que o comportamento atual falha, documente domínio/intervalo, evite divisão por zero, preserve monotonicidade dos canais e teste valores limite. Não aceite uma imagem bonita como prova de correção matemática.

## Bateria de validação obrigatória

Trabalhe em cena determinística e isolada do projeto de laboratório. Faça capturas comparáveis, com a mesma câmera, resolução, FOV, exposição, hora/clima e opções. Marque em cada arquivo o perfil e a condição.

Cubra ao menos:

1. Cena clara externa com céu, grama, folhas, madeira, pedra e uma superfície branca.
2. Cena interna escura, com texturas e separação entre sombras e meios-tons.
3. Cena com cores fortes e material emissivo existente, sem adicionar efeitos novos.
4. Shaderpack desligado/vanilla e os quatro perfis G2.

Para cada condição, confira:

- Shader compile/link sem erro; sem tela preta, roxa ou NaN/Inf.
- Texturas e cores de blocos continuam identificáveis; grama, madeira, pedra, folhas, branco/cinza e emissivo não colapsam em tons iguais.
- Realces claros mantêm detalhe; sombras não viram áreas uniformemente pretas; não há clipping amplo nem saturação que apague a paleta do jogo.
- A progressão `MINIMUM → LIGHT → BALANCED → HIGH` é consistente e documentada, sem perfis duplicados ou saltos acidentais.
- Diferenças de captura devem ser analisadas por ROIs fixas de materiais e destaques, além da imagem completa. Não use média RGB do quadro inteiro como único critério: HUD, céu e regiões fora do alvo contaminam a medida. Registre localização/tamanho das ROIs e pixels por canal próximos ao clipping. Faça inspeção visual lado a lado.
- Confirme que desligar o shaderpack restaura a referência vanilla e que alternar perfil não exige apagar dados do jogo.

Se o jogo não chegar ao mundo ou qualquer condição não puder ser coletada, marque-a `NÃO VERIFICADA`; não substitua por hipótese ou captura antiga.

## Critérios para concluir a tarefa

Não pare em “código alterado” nem em capturas incompletas. Só reporte a iteração G2 concluída depois de:

- aplicar e revisar os ajustes limitados ao escopo;
- compilar/carregar o shaderpack em todos os perfis no ambiente G2 registrado;
- produzir capturas comparáveis das quatro configurações mais a referência vanilla para as cenas definidas;
- verificar visualmente cores, textura, realces, sombras e progressão dos perfis;
- validar os limites matemáticos do shader alterado;
- registrar hashes das fontes alteradas, versão/perfil do jogo, configurações, logs e resultado por critério.

Se um critério falhar, faça a correção mínima dentro do escopo, repita a condição afetada e continue até passar. Se houver bloqueio externo real depois de diagnóstico reproduzível, encerre como **BLOQUEADO** com o artefato/log concreto, sem declarar G2 concluída e sem avançar para G3.

## Entregáveis

No worktree G2, preserve a versão anterior e produza:

- diff/backup dos arquivos alterados;
- capturas brutas e um índice/galeria que identifique cena, perfil, configuração e ordem de comparação;
- logs de carregamento/compilação e manifesto com SHA-256;
- relatório próprio datado com matriz PASS/FAIL/NÃO VERIFICADO para cada critério, limitações observadas e próxima ação;
- estado Git antes/depois e confirmação explícita de que produção, Frente F e G3 não foram alteradas.

Pelo protocolo compartilhado, pesquise o documento existente antes de criar qualquer registro no Notion. Registre somente relatório de sua autoria na base **Documentos dos agentes**, preserve histórico, use instruções `0.0.6` em cada chamada ao Notion e faça fetch de verificação após escrever. Não modifique o dossiê canônico, a skill da Frente G ou os relatórios do Codex.

## Formato da resposta final

Responda com:

1. **Mudança:** arquivos e parâmetros efetivamente alterados.
2. **Prova:** versões, hashes, logs, capturas e matriz de critérios.
3. **Limite:** o que continua hipótese ou não foi testado.
4. **Próxima ação:** apenas continuação dentro da G2; declare que G3 segue não autorizada.

Não declare “performance melhor” sem benchmark de frametime reproduzível. Não declare integração com o Bleach Mod: esta G2 valida apenas o shaderpack independente no ambiente informado.
