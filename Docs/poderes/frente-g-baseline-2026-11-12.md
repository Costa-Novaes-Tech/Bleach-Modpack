# Frente G — baseline de shaders, texturas e renderização

Data: 2026-11-12  
Raiz: `C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack`

## Objetivo e limites

Construir práticas reproduzíveis para texturas, materiais, shaders do mod, shaderpacks opcionais, iluminação, sombras e eficiência gráfica. O mod deve continuar funcional no perfil-base Forge. Esta frente não assume modelagem/animação (D), laboratório de VFX (F) nem integração de produção. Ryūjin Bankai permanece sob responsabilidade da conversa original; nada nela foi alterado por esta rodada.

## Baseline verificado

- Branch `Feature-Poderes-bankais`, HEAD `662239f1e08cdc7f838b32941daaa7f9d2b6687e`; a branch está alinhada com `origin/Feature-Poderes-bankais` no status observado.
- Há múltiplas worktrees ativas para `main`, D, Benihime, documentação, Quincy, teste de mods e laboratórios Antigravity. Nenhuma foi modificada.
- O checkout já estava bastante sujo antes desta rodada: alterações em documentos, `build.gradle`, fontes Ryūjin e testes; novos relatórios/prompts e assets da Ryūjin v17. Esses arquivos não pertencem à Frente G e foram preservados.
- Minecraft 1.20.1, Forge 47.4.10, ForgeGradle 6.0.54, Gradle Wrapper 8.8 e Java 17 (host: Temurin 17.0.20.1); mod GPL-3.0. Versões vêm da configuração local, não de uma execução de build.
- A renderização observada usa a API cliente do Minecraft/Forge (Blaze3D, `RenderType`, `ShaderInstance`, `RegisterShadersEvent`). Há shaders próprios em `src/main/resources/assets/bleachmod/shaders/core/` e lógica em `RyujinSolarShader`.
- `RyujinSolarShader` descreve o material solar como não iluminado e usa shader de olhos como fallback; consulta opcional do estado do Oculus é reflexiva. O comentário do código afirma que esse material não altera iluminação do mundo. O overlay de chama usa mistura aditiva RGB e preserva alpha de destino. Isso não demonstra luz dinâmica nem sombras.
- Embeddium/Oculus, Shimmer e Photon/LDLib são opt-in via propriedades Gradle (`renderPilot`, `shaderPilot`, `shimmerPilot`, `photonPilot`); Photon/LDLib também aparecem como dependências opcionais do laboratório. Nenhuma dessas combinações foi executada nesta rodada.
- Ferramentas: MCPs Blockbench Codex e Blockbench aparecem disponíveis nesta sessão; não foram acionados, portanto conexão funcional/estado de projeto não foi testado. Não foi verificada ferramenta de benchmark GPU nem perfil Minecraft ativo. OmniRoute não foi comprovado como rota desta conversa; a execução seguiu pelo provedor disponível.

## Estado das seis categorias

| Categoria | Evidência local | Estado nesta frente |
|---|---|---|
| Texturas e materiais | Assets Minecraft e materiais associados aos renderizadores; shader solar/overlay Ryūjin em mudanças locais | Inventariado parcialmente; sem aprovação ou validação nova |
| Shader do mod | Registro de `ShaderInstance`, JSON e GLSL no código/assets | Implementação presente; compilação e aparência em cliente não testadas nesta rodada |
| Shaderpack | Dependência opcional Oculus e detecção reflexiva | Suporte configurável; compatibilidade visual pendente |
| Iluminação dinâmica | Nenhuma prova verificada nesta rodada | Pendente; brilho/`FULL_BRIGHT` não contam como prova |
| Sombras | Nenhuma prova verificada nesta rodada | Pendente |
| Eficiência gráfica | Código inclui profiler de cena Ryūjin, mas sem execução ou medição aqui | Pendente; nenhuma métrica alegada |

## Roadmap curto

1. **G0 — inventário isolado:** localizar shaders, texturas/materials e medições existentes sem assumir os protótipos Ryūjin como aprovados; consultar relatórios D/F apenas como contexto. Estado: parcial; checkout e arquitetura base identificados.
2. **G1 — matriz de compatibilidade:** documentar perfil-base Forge e perfis opcionais presentes, versões/licenças/origem e evidência real. Estado: pendente.
3. **G2 — exercícios isolados:** escolher um material mínimo e uma pergunta testável; manter fontes e cenas fora da produção. Estado: pendente.
4. **G3 — comparação e medição:** mesma cena/câmera/resolução/configuração, múltiplas medições e captura real separada do benchmark. Estado: pendente.
5. **Gate de integração:** somente após compatibilidade Forge comprovada, fallback, evidência visual no cliente, custos/limitações, limpeza e licença. Integração de produção requer pedido explícito.

## Limites e próxima ação

Não foram executados Gradle, cliente, GameTests, shaderpack, benchmark ou edição de assets. A árvore contém mudanças preexistentes sobre os arquivos gráficos de Ryūjin; por isso este baseline não atribui autoria nem valida seus resultados. Próximo passo: inventário read-only de assets/renderizadores e documentos de resultados D/F relevantes, depois selecionar um exercício que não toque em produção.
