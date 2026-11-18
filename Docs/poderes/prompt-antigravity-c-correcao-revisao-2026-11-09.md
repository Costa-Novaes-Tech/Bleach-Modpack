# Antigravity C — revisar arquivamento e corrigir rastreabilidade documental

Retome C no checkout `Bleach-Modpack-documentacao`, branch `feature/homologacao-loop-principal`. O retorno anterior relata movimentos físicos, remoção de duplicatas e link check aprovado, mas não substitui auditoria do Git e da lista de alterações. Leia o plano C C0–C6 e a revisão cruzada de 09/11. Preserve a autoridade do GDD para decisões de produto.

## Fase corretiva

1. Registre branch, HEAD, merge-base com `Feature-Poderes-bankais`, status, diffs staged/unstaged, arquivos não rastreados e todos os renames/deletes/adds. Não use comandos de limpeza ou restauração em massa.
2. Reproduza os números do relatório: os 249 arquivos movidos, 21 duplicatas por SHA-256, seis evidências únicas e os 2.499 links locais. Gere manifestos old-path → new-path, hashes, tamanho e categoria; se um total não bater, corrija relatório e script.
3. Faça auditoria de conteúdo dos itens sem correspondência integral e dos arquivos únicos transferidos. Diferencie rename idêntico, edição editorial, derivado regenerável e remoção. Confira autoria, licença, decisões, negativos e evidências brutas.
4. Rode o verificador de links no checkout/diff real, não só no arquivo atual. Inclua destinos relativos, caixa, anchors, referências externas ao lote e links dos arquivos movidos. Corrija links novos quebrados e reporte separadamente falhas históricas.
5. Separe entregas: (a) índice e guias revisados preservando todos os originais; (b) proposta de movimentos; (c) proposta de duplicatas/remoções. Para cada item físico, apresente origem, destino, hash, referências, motivo e reversão. Nenhuma remoção adicional está autorizada por este prompt.
6. Reconcilie as 36 ausências e dois exclusivos do inventário, inclusive P0, Quincy, Ryūjin, Ivan/XERJ e prompts encerrados. Cada regra vigente deve apontar à fonte, enquanto relatos e hipóteses permanecem rotulados.

## Aceite e entrega

Entregue diff restrito a Docs/poderes, manifestos reproduzíveis, logs de link-check e uma tabela de decisão. Registre correções, itens ainda ambíguos e procedimento de reversão. Não faça commit, push, merge, nem copie a reorganização para a branch principal. Aguarde revisão humana antes de executar mais movimentos ou remoções. Limpeza de worktrees ocorrerá somente depois do encerramento das frentes e desenvolvimentos prioritários.
