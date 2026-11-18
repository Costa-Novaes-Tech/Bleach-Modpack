# PROMPT — G3: Benchmark e linha de base do Bleach Graphics Pack

## Decisão e autoridade

O usuário homologou a G2 em 16/11/2026, aceitando duas ressalvas P2 para retorno posterior, e autorizou a G3.

Consulte em modo somente leitura os documentos canônicos no Notion antes de agir:

- Dossiê técnico: https://app.notion.com/p/41973e568a1c8132b7fcdbeb29da3587
- Skill Bleach Graphics Engineer: https://app.notion.com/p/41973e568a1c810fadcdd228e64a6ae9
- Protocolo G/F: https://app.notion.com/p/41a73e568a1c8177bc22e160640d0415

Use `instructions_version="0.0.6"` em chamadas ao Notion. O Notion é somente leitura para você. Leia a autorização mais recente anexada ao final do dossiê/skill; ela substitui os status históricos anteriores.

## Objetivo

Produzir uma linha de base reproduzível de desempenho e qualidade visual para orientar o orçamento dos efeitos futuros. Aprender e demonstrar CPU bound vs. GPU bound, frametime e percentis, stutter, aquecimento/cache, comparações A/B e falsos ganhos.

Esta fase mede perfis existentes. Não implemente efeitos da G4, não altere o shader G2, não integre Photon/Shimmer/Distant Horizons, não mude gameplay e não promova protótipos à produção.

## Preservação das ressalvas da G2

Mantenha as duas pendências P2 visíveis no relatório G3 e no handoff:

1. No perfil HIGH, a ROI `snow_white` teve clipping de 37,04% no canal R e 36,38% no canal G em pixels `>=253`. G2 foi homologada com essa limitação visual conhecida.
2. O diff/backup antigo de `run_g2_refinement.py` não foi preservado. Não invente nem reconstrua um diff inexistente. Preserve diffs/backups de toda alteração nova feita para G3.

Os itens P1 de captura MINIMUM e a alegação incorreta sobre NaN foram resolvidos na reauditoria G2 v2.1; não os reporte como pendências abertas.

## Limites operacionais

- Confirme checkout/worktree, branch, HEAD, `git status`, hardware, driver, versão do Minecraft/Forge, Oculus/Embeddium, shaderpack e perfis realmente presentes. Preserve alterações alheias.
- Trabalhe em perfil de QA/laboratório isolado. Não execute testes no perfil pessoal nem altere saves de uso normal.
- Não instale mods, shaders, ferramentas, dependências ou drivers; não altere configurações globais. Se um perfil/ferramenta necessário estiver ausente, marque `NÃO TESTADO` e explique o bloqueio.
- Não faça commit, push, merge, rebase, reset ou stash. Não altere produção ou arquivos de outras frentes.
- Não invente FPS, frametime, uso de CPU/GPU/RAM/VRAM ou resultados. Screenshot não é medição de desempenho.
- Preserve logs, capturas, métricas brutas, configuração exata e hashes dos artefatos utilizados. Não apague nem sobrescreva rodadas anteriores.

## Matriz de comparação

Compare, se cada perfil estiver disponível no ambiente autorizado:

1. Sem shader (baseline do renderizador).
2. Complementary Potato (identifique versão exata e origem local; não baixe/instale se ausente).
3. Shaderpack G2 no perfil mínimo.
4. Shaderpack G2 no perfil LIGHT.

Não presuma que os perfis 3 e 4 existem só porque aparecem no plano. Confirme a configuração efetiva. Caso o shaderpack G2 ainda não exponha um dos perfis, registre a lacuna e não o crie como parte da G3.

Manter constantes: máquina/driver, resolução, escala de renderização, distância de renderização, mundo e seed, coordenadas e orientação da câmera, hora, clima, entidades, mods, configurações e estado de cache. Se algum fator precisar mudar, separe os resultados em grupos e explique por quê; não misture medições incomparáveis.

## Cenários

- **A — Vila/Soul Society, dia:** cena externa estável com arquitetura, vegetação e distância visível.
- **B — Floresta, noite:** vegetação, baixa iluminação e sombras disponíveis no perfil.
- **C — Água e chuva:** água/reflexos, clima e transparências.
- **D — Combate comum:** cena de QA repetível, com o mesmo conjunto e quantidade de entidades/partículas em cada perfil.
- **E — Bankai Yamamoto, opcional:** só executar se a habilidade já estiver disponível em perfil de QA separado e sem modificar seu código, animação ou comportamento. Caso contrário, declarar `NÃO TESTADO`.

Registre parâmetros suficientes para outra rodada recriar cada cena. Se a cena não puder ser reproduzida de modo controlado, marque a limitação em vez de alegar comparação A/B válida.

## Protocolo de medição

- Use um instrumento de captura já instalado e autorizado; identifique ferramenta, versão, fonte de dados e limitações. Não instale ferramenta para preencher uma lacuna nesta fase.
- Faça aquecimento separado das amostras medidas. Registre condição de cache (frio/quente) e não compare uma execução fria com outra quente sem separar os resultados.
- Faça ao menos 3 repetições por combinação cenário/perfil, com janela medida de 60 segundos após aquecimento quando o equipamento e o runner permitirem. Se a automação disponível não permitir isso, documente duração e número reais; não simule repetibilidade.
- Registre séries temporais brutas quando possível. Calcule FPS médio e frametime mediano, p95 e p99 a partir dos dados coletados. Identifique pausas de carregamento, shader reload e stutter, sem removê-los silenciosamente.
- Registre CPU/GPU/RAM/VRAM somente quando a fonte os medir de fato. Mantenha unidade, intervalo de amostragem e campos ausentes explicitamente como indisponíveis.
- Não use somente FPS médio para declarar suavidade. A conclusão deve considerar percentis, picos, travamentos e incerteza entre repetições.

## Entregáveis obrigatórios

1. `METRICAS-G3.csv` com uma linha por amostra ou por repetição claramente identificada; inclua perfil, cenário, repetição, timestamp, configuração, métricas, unidades e fonte.
2. `RELATORIO-G3.md` com:
   - status e escopo executado;
   - checkout, branch, HEAD e status Git;
   - hardware/driver, Minecraft/Forge, loader, mods e versões;
   - configuração integral da matriz e cenas reproduzíveis;
   - método, ferramenta, aquecimento, estado de cache, duração e repetições;
   - FPS médio, frametime mediano/p95/p99 e métricas de recursos disponíveis;
   - comparações por cenário, variação entre repetições, stutter e regressões;
   - perfis ausentes, testes não executados e limites da evidência;
   - proposta de orçamento de custo por efeito para as próximas fases, identificada como proposta baseada nos dados obtidos;
   - hashes dos arquivos, logs e capturas principais.
3. Capturas visuais pareadas nas mesmas câmeras para contextualizar as medições, sem apresentá-las como prova de FPS.
4. Backups/diffs de scripts ou configurações do laboratório alterados nesta fase.

## Gate e encerramento

Considere a G3 concluída somente quando os dados brutos sustentarem as tabelas/conclusões, os cenários e perfis estiverem corretamente identificados e resultados incompletos forem marcados como `NÃO TESTADO` ou inconclusivos. Se houver bloqueio de instrumento ou perfil, documente o que foi possível medir e a lacuna; não substitua dados ausentes por estimativas.

Entregue os artefatos e um resumo das evidências. Solicite revisão central e decisão humana. Depois, pare. A autorização atual não inclui começar G4, adicionar efeitos gráficos ou integrar luzes dinâmicas.
