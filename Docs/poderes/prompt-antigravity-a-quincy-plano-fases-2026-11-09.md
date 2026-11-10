# Antigravity A — completar o Vollständig e provar a soltura do arco

Retome a Frente A no checkout exclusivo `Bleach-Modpack-quincy-refino-v11`, branch `codex/quincy-vollstandig-refino-v11`. Leia a [continuidade](00-CONTINUIDADE-CODEX.md), a [auditoria de 09/11](revisao-ryujin-antigravity-lore-2026-11-09.md) e o [contrato de entrega](skills/bleach-antigravity-entrega/SKILL.md). Este plano sucede a ordem de 08/11. Resultado final esperado: Vollständig e arco legíveis desde a entrada até a recuperação, disparo saindo visualmente do nock, isto é, do encaixe na corda, e passando sem salto perceptível à flecha real, com a mesma lógica de combate. Entregue um candidato reproduzível no Forge empacotado.

## Como avançar

Execute uma fase por vez. Antes de alterar, defina a falha observável, o teste que a distingue e o critério de aprovação. Ao terminar, rode o teste novo e os controles afetados das fases anteriores. Abra os artefatos e compare com a linha de base. Marque **PASS**, **FALHOU** ou **PENDENTE**, explique o que o teste deixaria passar e só avance quando os critérios obrigatórios da fase estiverem satisfeitos. Em falha, corrija e repita o menor conjunto pertinente. Registre limitações de infraestrutura como pendência. Mantenha um único relatório de A em `Docs/poderes`, com uma seção por fase e links para material bruto. Use as skills do projeto para build e QA visual, preserve o trabalho das demais frentes e apresente o candidato para revisão antes de integrar.

Em cada seção registre a versão testada, a alteração, os comandos com códigos de saída, o que os testes novos e de regressão mediram, a evidência e o motivo para avançar ou repetir. Assim que uma fase passar, comece a próxima dentro do escopo. Escale somente a decisão que mudar o contrato ou a infraestrutura que impeça a prova.

## A0 — Identificar a versão e fixar a linha de base

- **Tarefa.** Registre checkout, branch, HEAD, upstream, ancestralidade com a feature e diff exato. O último ponto conferido é `9eb6a057` com alterações locais. Preserve a versão de referência já auditada e identifique se o JAR local corresponde ao código de trabalho. Enumere os renderers, assets, empacotadores e testes sob sua responsabilidade.
- **Teste.** Rode `gradlew check build` com o JDK e wrapper do projeto. Registre regressões customizadas, JAR reobfuscado e hash. Valide os manifestos de 56 e 43 entradas e confira os endpoints e GIFs codificados. Abra no Forge empacotado um cenário curto com arco e Vollständig pelas entradas normais.
- **Avanço.** Um revisor deve conseguir reproduzir a referência e distinguir o JAR histórico do candidato. Se o estado da branch divergir do relatório, explique e documente antes de editar.

## A1 — Reproduzir o intervalo entre soltura e primeira imagem da flecha

- **Tarefa.** Grave a entrada, guarda, início do saque, mira, soltura, voo e retorno. Primeiro use VFX reduzido. Capture perfil próximo e frente ou ¾, com câmera fixa por tomada. Instrumente, na janela de 0–8 ticks após a soltura, a entrada do jogador, o estado do arco, a posição do nock e a primeira renderização da flecha real. Separe tick cliente, tick servidor quando observável, quadro e ID por tiro. Descarte flechas de disparos anteriores da contagem daquele tiro.
- **Teste.** Reproduza o caso observado de zero projéteis no tick da amostra e presença no seguinte. Compare o arco, a origem do efeito e o projétil no mesmo espaço e tempo. Determine se o problema é troca de pose, posição visual da flecha, lacuna temporal ou uma combinação. Separe dado medido de inferência sobre a rede.
- **Avanço.** Entregue captura contínua original, FPS efetivo, duração, quadro marcado e telemetria que explique qual hipótese sobreviveu. Captura amostrada só fecha a análise de poses.

## A2 — Refinar guarda, saque, mira e retorno

- **Tarefa.** Use os estágios já existentes como controle. Corrija os saltos que o vídeo confirmar. Garanta contato da mão com o arco, corda coerente e formação legível da flecha ao carregar. Use o menor ajuste adequado à camada que introduz o defeito. Se mexer no rig, valide projeto e export no editor e confirme o asset carregado no Forge.
- **Teste.** Compare o antes e depois em frente e perfil, com mão direita e esquerda, carga parcial, carga completa e cancelamento. Confirme retorno à guarda, ausência de flecha visual residual e preservação da pose/escala e do arco fora de Vollständig. Rode `check` após mudança de código ou assets consumidos.
- **Avanço.** O vídeo deve mostrar transições sem salto novo e o prop deve permanecer preso à mão. Marque os quadros onde o ajuste é visível.

## A3 — Resolver a passagem do arco para a flecha em voo

- **Tarefa.** Implemente a menor correção visual sustentada por A1. Se for necessário um efeito de passagem, limite-o ao tiro atual, alinhe-o à corda e encerre-o na primeira renderização da flecha correspondente ou por timeout. Mantenha posição física, direção, velocidade, dano, custos, tempo de carga e satélites sob a autoridade já existente. Se a solução exigir mudar uma regra de combate, devolva a decisão com a evidência.
- **Teste.** Compare quadros imediatamente antes e depois do disparo. Procure salto, feixe duplicado, origem nos olhos, efeito que sobrevive ao cancelamento ou associação ao tiro anterior. Reproduza tiros em sequência, sem alvo e com alvo. Confira a lógica de combate por GameTests existentes e acrescente uma prova específica se eles não detectarem a regressão introduzida.
- **Avanço.** A origem acompanha a corda até a passagem ao projétil e o disparo continua funcionando pelo controle normal. Relate separadamente o caso local e o que ainda precisa de observador.

## A4 — Validar Vollständig completo e convivência

- **Tarefa.** Reative asas, halos e efeitos completos. Revise entrada, sustentação, disparo e desativação. Teste também interrupção e retorno ao controle. Use cenários isolados e execute os clientes de forma compatível com o host.
- **Teste.** Forge empacotado em primeira pessoa e em terceira de frente e perfil, VFX reduzido e completo, arco normal e Vollständig, mão dominante trocada e sessão de servidor dedicado com dono e observador quando disponíveis. Compare tiros consecutivos, saída da forma, relog ou troca de dimensão durante efeitos. Procure VFX persistente, visão do observador fora de fase e perda de controle. Verifique desempenho no mesmo cenário e ajuste se houver regressão reproduzível.
- **Avanço.** A matriz registra cada caso, resultado e evidência. Falta de prova dedicada ou de observador permanece explícita e impede afirmar aceite multiplayer.

## A5 — Revisão final e candidato

- **Tarefa.** Revise o diff e confirme que assets de runtime, bancada e evidência correspondem ao mesmo candidato. Entregue instruções de playtest, vídeo contínuo, recortes das poses, telemetria e manifesto. Preserve GIFs como evidência auxiliar com contagem e duração reais.
- **Teste.** Rode `gradlew check build`, a suíte Forge pertinente e smoke no JAR final. Faça revisão negativa do empacotador com um frame obrigatório ausente e compare artefatos com hashes. Reavalie os controles de A0–A4 no candidato final.
- **Entrega.** Registre commit ou diff reproduzível, SHA-256, resultados, limitações, instruções para reproduzir e pontos de avaliação artística humana. O candidato fica na frente individual para revisão.
