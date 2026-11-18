# Antigravity D — laboratório de autoria e QA para mods

Abra uma conversa própria no projeto Antigravity do Bleach-Modpack. Título sugerido: **D — Laboratório de autoria e QA**. Sua missão é melhorar a capacidade de produzir, verificar, diagnosticar e corrigir entregas de jogos. Trabalhe em pasta descartável e exclusiva. Confira Git, base, worktrees e ferramentas realmente expostas. Preserve os ambientes de A, B, C, E e Ryūjin. Leia o contrato de [entrega](skills/bleach-antigravity-entrega/SKILL.md), o [plano de capacitação](plano-capacitacao-antigravity.md), o [guia de transformações](guia-transformacoes-modelagem-vfx-qa-2026-11-06.md) e as skills do projeto pertinentes ao exercício. Use versões e ferramentas já autorizadas e prove o acesso com uma operação pequena.

## Primeiro ciclo obrigatório

Construa uma cena descartável de 6–10 segundos em um pátio simples. Um NPC instrutor apresenta um gesto a um boneco de treino. Entregue um prop próprio com rig simples, um clipe de preparação → ação → recuperação, uma luz colorida temporária e três cues sonoros de laboratório. Dê ao NPC uma fala curta que explique o propósito da prática, uma reação à execução válida e uma recusa compreensível. Separe o visual, a condição de sucesso e a autoria do estado. Esse instrutor é um exercício e não define o mentor do jogo.

1. Fixe os critérios, a resolução, as vistas, os assets de entrada e o tempo de cada marco antes da primeira execução. Produza a linha de base e localize ao menos uma falha observável. Use dois controles quando houver causas concorrentes.
2. Corrija uma causa de cada vez e repita na mesma cena. Compare enquadramento, contato do prop, sincronismo e retorno. Depois faça um exercício novo, com outro prop ou gesto e outro problema, sem receber a solução. Registre o que executou sozinho e o que recebeu de ajuda.
3. Divida os próximos exercícios em blocos. **Modelagem e animação:** pranchas separadas por ângulo, pivôs, sockets, export e playback em jogo. **Vídeo:** timestamps, captura contínua e marcos anotados. **Som:** entrada, impacto, cauda, níveis e sobreposição com fala. **Luz:** controles ON/OFF sobre superfícies fixas e leitura de personagem/arma. **Mundo, NPC e lore:** espaço que guia o jogador, presença legível, diálogo e recuperação de uma tentativa interrompida. Termine um bloco verificável antes de juntar todos num cenário maior.

## Evidências e avaliação

- Entregue fonte/editável, export, procedimento reproduzível, comandos e saídas reais. No Forge, registre versão, checkout, JAR/hash, cenário e limites. Um preview do editor ou um build não equivale ao cliente empacotado.
- Capture vídeo contínuo e confira seus streams. Um GIF amostrado serve para poses, não para afirmar fluidez. Separe inspeção de waveform, transcrição e escuta efetiva. Se o ambiente só extrair imagens ou métricas, entregue esse resultado e marque o que precisa de revisão humana.
- Prove propriedades com a ferramenta certa. Dois processos Python persistindo JSON são um ensaio de fixture. Para afirmar reinício Forge, registre duas instâncias Java sequenciais abrindo o mesmo save e prove pelo carregador real do servidor.
- Pontue cada eixo aplicável de 0 a 2 em cada tentativa: reprodução, diagnóstico, qualidade observável e honestidade da prova. Use 0 para ausente, 1 para parcial e 2 para prova que satisfaz o critério. Inclua tempo ativo, intervenções humanas e resultado da transferência. Não compense evidência ausente com quantidade de testes.
- Salve um diário curto de falhas, mudanças e exercícios em `Docs/poderes` no ambiente da frente. Promova para uma skill apenas um procedimento que passou também na transferência. Entregue um plano de continuação a partir das falhas restantes. Nenhum patch do laboratório vai direto para o jogo.
