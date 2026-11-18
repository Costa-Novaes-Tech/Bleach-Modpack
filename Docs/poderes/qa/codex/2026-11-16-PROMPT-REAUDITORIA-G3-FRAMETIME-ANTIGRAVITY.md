# PROMPT — Correção e reauditoria da medição G3

## Decisão e escopo

A G3 está autorizada e continua aberta. A revisão independente do Codex encontrou um problema no significado da métrica: o runner leu `client/metrics/ticking.csv` (`@tick,ticktime`) como tempo de frame e calculou FPS por `1000 / mean(ticktime)`. A documentação da Mojang descreve F3+L como uma coleta que inclui duração de ticks. Portanto, a rodada atual não comprovou FPS real, frametime de renderização ou stutter visual.

Consulte em modo somente leitura:

- Dossiê: https://app.notion.com/p/41973e568a1c8132b7fcdbeb29da3587
- Skill: https://app.notion.com/p/41973e568a1c810fadcdd228e64a6ae9
- Protocolo G/F: https://app.notion.com/p/41a73e568a1c8177bc22e160640d0415
- Auditoria Codex G3: https://app.notion.com/p/41a73e568a1c81339b99cea7beb70669

Use `instructions_version="0.0.6"` em todas as chamadas ao Notion. Atualize apenas seus próprios registros de G3; não edite o parecer do Codex, o dossiê ou a skill. G4 não está autorizada.

## Objetivos obrigatórios

1. Preservar sem sobrescrever o relatório, CSV, script, ZIPs, screenshots, logs e hashes da rodada atual. A rodada atual continua valiosa como dados de ticktime, memória e CPU do processo, mas não como medição de render FPS.
2. Corrigir a terminologia do relatório histórico: `ticktime`, `client_tick_samples`, `ticktime_p50/p95/p99`, `ticktime_deviation_count`. Não chamar essas colunas de `FPS`, `frame-time`, `rendered frames` ou `render stutter`.
3. Remover ou marcar como **NÃO VERIFICADAS** as conclusões que dependem de FPS/frame-time renderizado: comparação de FPS entre perfis, custo marginal visual de G2 LIGHT, p95/p99 de frame, stutter de render, classificação CPU-bound/GPU-bound e orçamento futuro de 7,5–8,5 ms.
4. Fazer uma nova rodada identificada que capture uma fonte cujo significado tenha sido verificado como duração de frame renderizado/FPS apresentado ao jogador. Registrar instrumento, versão, fórmula/semântica, dados brutos, unidades e limitações. Não usar `client/metrics/ticking.csv` como substituto.
5. Antes da execução, inventariar instrumentos já instalados e autorizados. Não instalar ferramentas, dependências, mods ou drivers nem alterar configurações globais. Se não houver instrumento válido, documentar o bloqueio e pedir autorização separada para a necessidade concreta; não fabricar estimativas.

## Matriz a manter

Usar os mesmos perfis e cenas, somente se ainda disponíveis no laboratório isolado:

- Perfis: sem shader, Complementary Potato na versão exata, G2 MINIMUM e G2 LIGHT.
- Cenários A (vila/dia), B (floresta/noite), C (água/chuva), D (combate comum). E (Bankai) continua opcional e só em perfil QA separado sem alterar a habilidade.
- Manter máquina/driver, resolução, distância de render, mundo/seed, câmera/coordenadas, horário, clima, entidades, mods e configurações comparáveis. Separar resultados se uma condição divergir.
- Confirmar a configuração efetiva de FPS/VSync e a coerência entre o limite configurado e os dados observados. Não assumir que `maxFps` ou VSync está ativo apenas pelo texto de `options.txt`.

## Qualidade e repetição

- Separar aquecimento de janela medida e registrar cache frio/quente.
- Tentar no mínimo 3 repetições de 60 s por combinação quando a ferramenta disponível permitir. Se houver limite real do instrumento, documentar a janela e o número efetivamente capturados; a limitação não converte ticktime em frametime.
- Calcular FPS e mediana/p95/p99 somente a partir de amostras de frame renderizado com semântica confirmada. Guardar séries brutas, máximos e picos; não filtrar stutter silenciosamente.
- Capturar CPU, GPU, RAM e VRAM apenas com fonte identificada e sem chamar timer query ou percentuais proprietários de “GPU utilization” sem conferir sua definição.
- Considerar que o CPU do processo dividido pelo total de processadores lógicos é um percentual agregado; não usar isso sozinho para provar gargalo de thread ou classificar CPU-bound.

## Entregáveis

1. Nova rodada em diretório próprio, sem substituir `render-lab/g3` atual.
2. CSV novo com uma linha por amostra ou repetição, distinguindo claramente frame-time de ticktime e incluindo unidades/fontes.
3. `RELATORIO-G3.md` atualizado ou relatório de reexecução vinculado ao anterior, com método, configurações, métricas, evidências, limites, resultados não testados e hashes.
4. Diffs/backups dos scripts/configurações alterados nesta correção e links internos para logs, ZIPs e imagens.
5. Atualização da sua própria página G3 no Notion, preservando o histórico. A atualização não equivale a homologação.

## Critério de parada

Se não houver fonte válida de frame-time no ambiente atual, encerre como **G3 BLOQUEADA POR INSTRUMENTAÇÃO**, preserve os dados de ticktime e apresente opções concretas sem instalar nada. Se houver e a matriz for executada, finalize com evidências reproduzíveis e solicite reauditoria do Codex. Em ambos os casos, pare em G3. Não comece G4 nem altere produção.
