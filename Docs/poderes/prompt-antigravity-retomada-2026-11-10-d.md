# Antigravity D — fechar proveniência, cadência e transferência de animação

## Objetivo

Continuar o laboratório de animação/modelos com evidência reprodutível da ferramenta real, round-trip, cadência de captura e transferência entre armas. Esta frente é de desenvolvimento/QA de assets; não integrar ao mod nesta rodada, não alterar o kit Quincy e não confundir vídeo exportado com FPS real de captura.

## Evidência local conferida

- **Atualização D commitada:** branch `antigravity_lab_qa_modpack`, commits `94674497` (F1/licenças) e `db7ee037907cbcc7581493f05045d68689aef773` (D: proveniência/cadência/transferência); `db7ee037` é HEAD atual. O retorno posterior explicou que `.geo.json` sempre teve 102.943 bytes e o relato anterior digitou 102.990; `Y=-60` é nível de chão Superflat, não void. O log `combat.jsonl` veio do modo gait-only e não deve ser tratado como ataque.
- A nova rodada documenta a cadência (409 ticks/20,45 s em 188 frames; média 2,17 ticks por frame; FPS observado 4–13; vídeo codificado 20 FPS = 9,4 s e retime 2,17×) e transferência de kanabo/martelo com baseline, correções isoladas e passagem integrada no laboratório cinemático.
- Worktree `antigravity_lab_qa_modpack`, branch com o mesmo nome, HEAD `db7ee037907cbcc7581493f05045d68689aef773`.
- A rodada commitada reconciliou os bytes do export, explicou Y=-60 como superfície Superflat e marcou corretamente `combat.jsonl` como gait-only. A cadência/retime está calculada e a transferência cinemática foi demonstrada para kanabo e lança. Não reabra esses pontos sem falha concreta.
- O manifesto e as alterações em ferramentas devem ser auditados read-only no commit. Armas ainda não foram demonstradas em ataque real no cliente Forge; viewer/cinemática não substituem gameplay.

## Próxima etapa

1. Registre worktree, branch, HEAD, base, status/diff staged/unstaged/untracked, processos Blockbench/Minecraft, versões realmente instaladas e arquivos de evidência. Não tente novamente chamadas MCP que já ficaram penduradas sem verificar o host. Capture o nome exato da ferramenta MCP usada e o retorno bruto; não use scripts de geração como substitutos de uma chamada real no editor.
2. Valide `.bbmodel` original de laboratório, export `.geo.json`, hash/tamanho e round-trip. Reabra o arquivo exportado no Blockbench real e mostre: contagem de cubos/ossos/texturas/animações antes/depois, lint, warnings e vídeo da timeline em vistas frontal, perfil e 3/4. Distinga `load_project`, `export_project` e `export_model` pelo codec realmente acionado. Preserve originais; use cópias `ag_*` em nova pasta timestamped.
3. Não repita auditoria de proveniência/cadência nem a correção kanabo já concluída. Audite os novos artefatos e o manifesto do commit; confirme o número de arquivos e hashes e inspecione visualmente os vídeos comparativos antes de usá-los como prova estética.
4. Próximo avanço: construir uma sequência de ataque real de NPC/Hollow no cliente Forge (PREPARE→IMPACT→RECOVERY), com alvo e resultado observável; não confundir isso com o teste gait-only existente. Registre coordenadas na arena/jogador, ataques, acertos/tentativas e vídeo sincronizado. Mantenha o teste separado do código de produção até existir prova e revisão.
5. Depois, continue D6 como protótipo de armadura em rig de jogador e teste pose/clipping por ângulos; compatibilidade PlayerAnimator e cliente Forge precisam de integração de laboratório explícita, não de suposição a partir do viewer. Não use qualquer conteúdo de Better Combat/Epic Fight como asset copiado.
6. Se provar cliente Forge real, identifique JAR/mods e entidade exata carregada. HollowEntity em marcha não comprova arma de laboratório integrada. Não registre novos itens/entidades em código de produção; não alegue teste de arma no jogo sem render/animator acoplados e log que o confirme.
7. Rode apenas validações necessárias para alteração realizada; Gradle tasks em série. Não mexa em scripts compartilhados/Antigravity sem atribuir autoria e mostrar diff.

## Critério de saída

Relatório com matriz `alegação | artefato/hash | método/tool | comando/exit code | resultado | limite`; manifesto revalidado; versões e licenças; vídeos e logs; comparação baseline/correção; ciclo de aprendizagem (falha, causa, correção, teste de regressão e transferência). D6 armadura continua exercício de laboratório futuro; não declare armadura compatível com player/PlayerAnimator só pelo viewer. Sem integração, commit ou limpeza; pare para revisão humana.

## Commit ao concluir a tarefa

Ao concluir esta rodada e antes do retorno final, faça commit local **somente** na branch D confirmada no preflight. Não faça commit se a branch estiver diferente, detached, ou se não conseguir separar com segurança os arquivos desta tarefa dos arquivos preexistentes/de outras frentes: nesse caso, pare e reporte os caminhos bloqueadores. Faça stage explícito apenas dos arquivos desta tarefa; revise `git diff --cached` arquivo a arquivo; nunca use `git add -A` ou `git add .`. Rode as validações pertinentes antes do commit, registre qualquer falha não resolvida, e não apresente tarefa incompleta como concluída. Após commitar, registre branch, hash completo do commit, mensagem, `git show --stat` e `git status --short --branch`. Commit é local; sem push, merge, rebase, cherry-pick ou limpeza de worktree.
