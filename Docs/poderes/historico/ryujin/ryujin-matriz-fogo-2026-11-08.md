# Ryūjin — matriz de fogo e perfis opcionais de 08/11

Execução na branch local `codex/teste-mods-ryujin`, com Forge 47.4.10, Java 17 e o cliente empacotado a 1280×720. A referência mantém o mesmo JAR, os mesmos três packs, render distance 6 e a cena noturna `night_front` em mundos descartáveis. A captura foi mantida ativa para inspeção visual. As medições isoladas de tempo entre quadros servem como diagnóstico e têm influência da captura e da carga local.

## Texturas

A variante local `RyujinComplementaryFire.zip` reforça o alfa de quatro atlas, com curvas específicas para coroa do olho, chamas pequenas do olho, fogo próximo e fogo distante. O RGB, as dimensões e todos os pixels totalmente transparentes foram preservados. O pack é produzido por `tools/visual_lab/fire_pack_ab.py`.

Em dois clientes Complementary POTATO com a mesma configuração, o canal vermelho médio em uma área fixa de fogo próximo no tick 39 subiu de 130,10 para 144,18. No recorte central da chama do olho, passou de 133,57 para 133,85. A área correspondente no controle Oculus sem shader atingiu 255. O atlas original já tem alfa máximo na parte central da chama. A mudança de textura reforça o fogo próximo e tem efeito marginal sobre o centro do olho no shader.

## Perfis

A opção 1 continua como referência de luz dinâmica. A opção 4 reúne Shimmer, Skin Layers 3D e Not Enough Animations e usa um diretório separado dos cosméticos sem Shimmer. Photon com LDLib, AAA Particles e Lodestone têm seus próprios diretórios. A execução da cena nesses clientes mede coexistência. A Ryūjin continua no renderer próprio durante esses ensaios.

## Reprodução

```powershell
python -B tools/visual_lab/fire_pack_ab.py
python -B tools/visual_lab/run_fire_matrix.py potato-control potato-fire oculus-off shimmer-cosmetics photon aaa lodestone
.\gradlew.bat check build '-Pmod_version=0.2.0-eye-lab' --offline --console=plain
python -B tools/visual_lab/run_fire_matrix.py potato-fire --jar build/libs/bleachmod-0.2.0-eye-lab.jar --eye-composite
python -B tools/visual_lab/run_fire_matrix.py potato-fire --jar build/libs/bleachmod-0.2.0-eye-lab.jar --eye-composite --case 13
```

Cada execução guarda log, quadro bruto, métricas e `fire-ab-result.json` em `build/visual-lab/run-benihime-qa/fire-ab-*`.

## Resultado de execução

Sete execuções com o JAR base `f41ae5c8…` completaram a cena noturna e registraram limpeza. A lista inclui Complementary original, Complementary com texturas reforçadas, Oculus sem shader, Shimmer com cosméticos, Photon/LDLib, AAA e Lodestone. Os perfis Oculus mantiveram os avisos de compatibilidade `FabricBlockView` sem encerrar as cenas. Shimmer e Oculus continuam em processos separados.

O JAR experimental `f1aeb0ec…` passou 187 regressões. No Complementary, a coroa do olho continua ancorada ao osso da cabeça e passa a desenhar depois do shader, com teste de profundidade. O rastro segue na camada de entidade. As provas frontal noturna e lateral diurna completaram com limpeza. No recorte frontal do olho, a média de vermelho passou de 133,85 com a textura isolada a 255 com a composição tardia. As bordas irregulares continuam visíveis na captura.

- Controle no tick 39 em `fire-ab-potato-control-1794150540`.
- Texturas no tick 39 em `fire-ab-potato-fire-1794150611`.
- Olho frontal corrigido no tick 39 em `fire-ab-potato-fire-eye-1794151015`.
- Olho de perfil corrigido no tick 39 em `fire-ab-potato-fire-eye-1794151090`.

O menu usa o JAR experimental em todos os perfis do laboratório e só ativa a passagem tardia do olho e o pack de fogo no perfil 2. O comando `python -B tools/visual_lab/playtest_mods.py shader --stock-fire` abre o controle com o mesmo JAR. Os perfis mantêm seus próprios mundos. O aceite humano da opacidade, a verificação com observador e a integração de um efeito autoral nos motores externos seguem em aberto.
