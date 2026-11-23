# Ryūjin — branch local de teste de mods

Checkout `Bleach-Modpack-teste-mods`, branch `codex/teste-mods-ryujin`, base `662239f1`. O laboratório usa Minecraft 1.20.1, Forge 47.4.10, Java 17 e o Gradle Wrapper 8.8 do projeto.

## Jogar

1. Abra `Jogar-Ryujin.cmd` e pressione **1** para o perfil Shimmer. O launcher instala no perfil o JAR de `build/libs/bleachmod-0.2.0.jar`, ativa o pack solar e os dois packs de áudio locais e fornece os argumentos Java da cena.
2. Crie um mundo criativo com comandos habilitados e conclua a criação do personagem. Digite `/bleachdev bankai @s ryujin_jakka` e equipe a katana. Use **R** para a transformação selecionada ou **Shift+R** quando disponível. Use **V** para descer uma forma e repetir.
3. Para comparar, feche o jogo, abra o mesmo menu e pressione **2** para Complementary. Cada perfil tem seu próprio diretório, opções e mundos em `build/visual-lab/profiles`.

## Perfis

- **1 Shimmer 0.3.0** usa luz dinâmica, bloom e refração próprios.
- **2 Complementary Reimagined r5.2.2** usa Embeddium 0.3.31 e Oculus 1.8.0, preset POTATO e composição tardia da Ryūjin.
- **3 Base**, **7 Embeddium** e **8 Oculus sem shader** permitem isolar a diferença de renderer.
- **4 Cosméticos** reúne Skin Layers 3D 1.11.4 e Not Enough Animations 1.12.7. Para testar separadamente, use `Jogar-Ryujin.cmd skin` ou `Jogar-Ryujin.cmd nea`.
- **5 Photon 1.1.17 + LDLib 1.0.42**, **6 AAA Particles 2.3.4** e **9 Lodestone 1.6.4.1** são perfis de laboratório. A cena Ryūjin continua no renderer próprio. A autoria e a comparação de novos efeitos nesses motores são tarefas separadas.

Shimmer e Oculus rodam em perfis separados por causa do conflito `FabricBlockView` já reproduzido. O catálogo local com origem, versão e hashes está em `build/visual-lab/artifacts.json`. Os packs de áudio, JARs, runtime e mundos são artefatos locais. Os arquivos da branch de desenvolvimento e os perfis pessoais são independentes desta bancada.

## Atualizar a build local

Com o cliente fechado, rode `.\gradlew.bat check build --offline --console=plain` no checkout de teste. O menu copia o JAR resultante para o perfil escolhido na próxima abertura. O log de cada perfil fica em `build/visual-lab/profiles/<perfil>/console.log`.

## Reteste do jogador em 07/11/2026

Shimmer foi o perfil preferido pela luz dinâmica e leitura das chamas. O jogador viu pouca diferença nos perfis 3 e 4. O perfil 9 chamou atenção pelas chamas na lâmina e rodou sem travar no ensaio do jogador. Esse perfil continua usando o renderer próprio da Ryūjin.

Nos perfis 2 e 8, o atalho de recarga do Oculus e o de transformação estavam ambos em R. Os logs da sessão registraram 71 criações de pipeline no perfil 2 e 191 no 8, incluindo a inicialização. O perfil 2 registrou desconexão por tempo esgotado. O menu desassocia a recarga do Oculus quando ela coincide com a tecla de carga do Bleach Mod e preserva um atalho separado. A opção 2 agora usa POTATO com o mesmo tonemap do ensaio anterior. Para reavaliar o desempenho, use o mesmo mundo do perfil 2 e segure R como antes. A opção 8 permite conferir a ausência da recarga sem o peso do shader pack.

O cenário automatizado noturno com POTATO completou em 1280×720, com composição tardia, uma seleção do shader e duas criações do pipeline na inicialização. O p95 na sustentação foi 11,04 ms nesse ensaio. A amostra é de um mundo plano e a cena automatizada não simula segurar R. O teste manual do atalho segue separado. Log e métricas em `build/visual-lab/run-benihime-qa/potato-no-reload-1794100501`.

### Reteste manual após a correção do atalho

No perfil 8, o jogador percebeu melhora nos efeitos. No perfil 2, o Complementary POTATO ficou mais leve e perdeu parte do acabamento visual anterior. As chamas ficaram parcialmente translúcidas e a chama do olho direito ficou quase transparente. Os logs do reteste registraram duas criações de pipeline e zero desconexões por tempo esgotado em cada perfil. Houve uma seleção do shader no perfil 2 e nenhuma no perfil 8. R permaneceu atribuído à carga do Bleach Mod, com a recarga do Oculus desvinculada.

O perfil 1 segue como referência de luz dinâmica e leitura do fogo. O perfil 2 tem uma pendência visual de opacidade, principalmente no olho. A causa dessa diferença ainda não foi isolada entre material, composição e preset.

## Atualização de 08/11

Use o mesmo menu. A opção 2 carrega o candidato de textura e a composição tardia da coroa do olho. A opção 4 combina Shimmer e os dois mods cosméticos em um perfil próprio. Os cosméticos isolados seguem acessíveis via `Jogar-Ryujin.cmd cosmetics`. Para recompilar o JAR que o menu usa nesta rodada, rode `.\gradlew.bat check build '-Pmod_version=0.2.0-eye-lab' --offline --console=plain`. Veja a [matriz e os comandos de reprodução](ryujin-matriz-fogo-2026-11-08.md).

## Perfil integrado experimental de 08/11

`Jogar-Ryujin-Integrado.cmd` abre o perfil `build/visual-lab/profiles/integrado`. Ele contém Oculus 1.7.0 oficial (Modrinth vVuYfukI), Complementary r5.2.2 POTATO, Shimmer 0.3.0, os dois cosméticos, os quatro packs da cena e uma cópia local de Embeddium 0.3.31. O manifesto guarda os hashes do conjunto. Photon, AAA e Lodestone continuam como perfis separados.

O Embeddium original falhou ao carregar o mundo com `FabricBlockView`. Na cópia local, somente `WorldSlice.class` mudou. Foram retiradas da tabela de interfaces `FabricBlockView` e `RenderAttachedBlockView`, ambas opcionais e ausentes no Forge deste ensaio. O JAR original permanece em downloads. As duas cenas do piloto terminaram e limparam a Bankai. No tick 112, o Shimmer tinha um emissor ativo no controle ligado e nenhum no desligado. Nos quatro recortes fixos de concreto e grama, a diferença média por canal ficou em até 0,006 nível RGB. Há partículas pretas no quadro integrado. Esses resultados sustentam a inicialização conjunta e deixam em aberto a integração visual da iluminação e das partículas.

Os controles estão em `build/visual-lab/run-benihime-qa/integrado-potato-shimmer-worldslice-1794152497` e `integrado-potato-shimmer-worldslice-luz-off-1794152601`.

## Luz do Shimmer no Complementary POTATO

O atalho integrado já seleciona `ComplementaryReimagined_r5.2.2_RyujinShimmer.zip`. O shader lê os buffers de luz e ambiente do Shimmer e aplica luz colorida às superfícies opacas usando distância e orientação. A variante preserva o POTATO como preset. A cópia local do Shimmer corrige a ponte para Oculus 1.7.0, que confundia o identificador do buffer e seu índice de ligação. A configuração e o JAR anteriores foram guardados em `build/visual-lab/profile-backups/integrado-before-terrain-light-1794154041847069400`.

O A/B noturno em 1280×720 concluiu a Bankai com o shader ativo nos dois controles, sem `GL_INVALID_VALUE` e com limpeza confirmada. O recorte do pilar próximo ganhou +8,020 R, +3,490 G e +0,689 B, e a grama à direita +4,063 R, +2,346 G e +0,238 B. As partículas pretas continuam visíveis e ficam fora deste ajuste.

- Luz ligada em `build/visual-lab/run-benihime-qa/integrado-luz-terreno-on-1794154041847069400`.
- Luz desligada em `build/visual-lab/run-benihime-qa/integrado-luz-terreno-off-1794154099289989000`.
- `terrain-light-comparison.json` no primeiro ensaio guarda as amostras por superfície.
- Repetir no checkout de teste com `python -B tools/visual_lab/run_complementary_light_qa.py on off`. O gerador `patch_complementary_shimmer.py` exige o ZIP original r5.2.2 pelo hash. Os fontes da correção da ponte estão em `tools/visual_lab/compat`.

## Coroa solar e comparação com o Shimmer isolado — 08/11

O perfil integrado agora seleciona **ComplementaryReimagined_r5.2.2_RyujinShimmerCorona.zip** e o JAR de teste da coroa. A câmera permanece a mesma. O fogo distante, a cortina e os picos irregulares são desenhados atrás do disco; o material solar escreve profundidade e mascara a parte interna. O fogo baixo e a lâmina continuam na frente. Nos quadros 112 e 144 do Forge, as faixas solares ficam visíveis e os picos aparecem nas bordas. A versão anterior está no backup local `build/visual-lab/profile-backups/integrado-before-corona-1794154680212946000`.

A ponte anterior usava queda quadrática e multiplicava a luz de acordo com a direção da face. O shader nativo no JAR do Shimmer 0.3.0 usa `smoothstep` na atenuação, sem esse fator de orientação. A nova variante usa uma curva suave, preserva mais luz nas faces voltadas para longe e aplica ganho de 1,55 no terreno opaco. Nenhum emissor extra foi adicionado. O Complementary mantém sua própria resposta de cor e tonemap. [Interface documentada pelo Shimmer](https://github.com/Low-Drag-MC/Shimmer/wiki/Shader-Compatibility.-(For-Shader-Dev)).

Quatro execuções empacotadas em 1280×720, mesmo JAR da cena e mesmo mundo plano noturno: integrado ON/OFF e Shimmer isolado ON/OFF. O Shimmer isolado usou o caminho nativo de luz sem ativar o bloom e a refração extras da cena. A variante integrada manteve seu pack de chamas específico. Cada delta compara emissor ligado e desligado **dentro do próprio perfil**.

| Região do quadro 112 | Integrado anterior: delta R | Integrado atual: delta R | Shimmer isolado: delta R |
| --- | ---: | ---: | ---: |
| Pilar próximo | +8,02 | +73,76 | +63,14 |
| Pilar distante | +2,60 | +19,75 | +20,55 |
| Grama à direita | +4,06 | +21,21 | +35,34 |
| Grama próxima | +5,54 | +27,15 | +39,81 |
| Peito do personagem | +0,42 | +1,77 | +23,28 |

O novo integrado se aproxima da referência nos pilares e fica atrás na grama e no jogador. A ponte só atua no passe de terreno opaco; o pequeno delta no peito não prova luz direta nele. As chamas pequenas ainda ficam pretas no integrado, enquanto no controle Shimmer são alaranjadas. As quatro cenas completaram, com máximo de 1/0 luz e limpeza após o término. Não houve falha de pipeline nem GL_INVALID_VALUE. No quadro 220, o delta RGB nas quatro áreas do terreno já era zero nos dois perfis atuais. O p95 com captura ficou em 33.56/30.27 ms no integrado e 19.11/21.12 ms no Shimmer. É uma execução por condição, não um benchmark nem uma atribuição de custo à máscara.

Amostras, retângulos e caminhos dos quadros: `build/visual-lab/run-benihime-qa/corona-integrado-on-1794154680212946000/corona-light-comparison.json`. Reprodução no checkout de teste: `python -B tools/visual_lab/run_complementary_light_qa.py on off --candidate build/libs/bleachmod-0.2.0-corona-lab.jar --compare-shimmer`. Reteste manual pelo `Jogar-Ryujin-Integrado.cmd`, sem trocar arquivos.
