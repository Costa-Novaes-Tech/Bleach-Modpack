# Antigravity D — laboratório de modelos 3D, animação e QA

Retome a Frente D em conversa própria e worktree exclusiva. Preserve A, B, C, E e Ryūjin. Leia `prompt-antigravity-d-laboratorio-treinamento-2026-11-09.md`, `plano-capacitacao-antigravity.md`, o guia de transformações/modelagem/VFX/QA e as skills pertinentes. O ciclo Bokken/talismã já relatado é baseline: primeiro confira seus fontes editáveis, parâmetros, vídeos contínuos, folhas de contato, falhas e saída de `compileJava`; depois avance. A porta Blockbench MCP foi relatada indisponível sem carregamento e autorização na UI: teste o estado atual com operação pequena. Não afirme acesso ao Blockbench se não o tiver comprovado.

## Limites de escopo

- Esta é capacitação e prototipagem em pasta de laboratório. Não altere poderes, armas, balanceamento, rede ou runtime de A/B/C/E/Ryūjin.
- Pode desenvolver modelos originais, rigs, animações, materiais, criaturas, armaduras e transformações de teste. Não altere nem refine o kit Quincy/Vollständig, Hirenkyaku, arco, flechas ou seus assets; use um personagem/arma fictícios ou outro tema autorizado para os exercícios.
- Não incorpore fontes, texturas, animações, nomes ou arquivos proprietários de Better Combat. Estude referências públicas/permitidas e descreva a inspiração como princípios de timing, leitura e transição. Não copie clipes ou assets do mod.
- Exporte protótipos para projeto descartável. Qualquer promoção futura exige candidato separado e revisão do responsável pela feature; nada deste prompt autoriza integração.

## Currículo prático em ciclos curtos

### D1 — auditoria e acesso

Fixe branch/HEAD/status, ferramentas e versões. Inspecione os artefatos do primeiro ciclo e reexecute verificações reproduzíveis. Teste Blockbench/MCP e export GeckoLib por uma tarefa mínima, registrando o que foi realmente feito em UI, script, preview ou cliente. Se MCP faltar, prossiga com ferramenta local comprovada e mantenha a limitação visível.

### D2 — biblioteca de movimento com armas variadas

Crie um rig de personagem de treino e uma biblioteca de clipes curtos de preparação, ataque e recuperação com pelo menos quatro famílias de armas (por exemplo espada longa, adaga, lança e arma pesada). Faça poses e trajetórias legíveis em frente, perfil e 3/4; registre frames-chave e contatos de pé/mão. Anime locomoção e transições start/loop/stop, viradas e mudança de direção. Avalie antecipação, arco, follow-through, equilíbrio, root motion, sockets/empunhadura, clipping e retorno ao idle. Busque movimento limpo sem congelamentos, trancos ou deslocamentos sem propósito. Compare vídeo contínuo a taxa de quadros declarada; folhas amostradas servem para pose, não fluidez.

### D3 — diagnóstico e transferência

Introduza falhas controladas separadas (pivô/socket errado, contato quebrado, transição com salto, clipping, timing ou root motion). Capture baseline, identifique a causa, mude um fator por vez, repita e explique por que funcionou. Depois receba um exercício novo sem solução fornecida e transfira o método para outra arma/ângulo. Registre ajuda humana e automação utilizada.

### D4 — peças, personagens e criaturas

Modele peças intercambiáveis de armadura com escala e pivôs coerentes, depois uma silhueta de personagem e um mob de teste com rig/idle/locomoção/ataque/recuperação. Para cada asset, entregue fonte editável, textura/UV, rig, convenção de nomes, sockets e exports; valide geometria, espelhamento, hierarquia, animação e vistas. Evite detalhes que desaparecem na escala real do jogo.

### D5 — transformação de teste

Construa uma transformação original inspirada na ideia geral de asas/energia de uma forma Vollständig, sem mexer no kit Quincy ou reutilizar seus elementos. Comece por peça visual independente, personagem fictício e cues de transformação/retorno. Teste silhueta, leitura do corpo, clipping, frames de entrada/saída e cancelamento. Não usar nome/asset/código Quincy do projeto no protótipo.

## Medição, evidências e treinamento

Para cada ciclo declare hipótese, entrada, baseline, uma falha reproduzível, controles, correção, regressão e transferência. Inclua arquivos editáveis e gerados, versão de ferramentas, comandos e exit codes, vídeos contínuos com origem/FPS, folhas de contato, medidas e limites. Distinga preview do editor, render de laboratório e cliente Forge; não alegue QA de runtime se não executou o jogo. Use pontuação 0–2 em reprodução, diagnóstico, qualidade observável e honestidade da prova; registre tempo/intervenção separadamente. Para malha/animação, revise ao menos frente, perfil e 3/4 e os frames críticos, não somente um still.

Mantenha diário curto em `Docs/poderes` da frente e arquivos do exercício em `tools/lab_d_qa` ou estrutura equivalente já usada. Ao fim, mostre o que aprendeu com o exercício de transferência, o que continua falhando e o próximo ciclo. Só proponha atualizar skill quando o procedimento for reproduzível e transferido; descreva a proposta antes de alterar documentação compartilhada. Nenhum arquivo de A–E ou do kit Quincy pode ser tocado. Sem commit, push, merge ou limpeza. A limpeza das worktrees fica para depois que as frentes e os desenvolvimentos principais terminarem.
