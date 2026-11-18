# Antigravity C — endurecer o checker documental para escopo vazio

Trabalhe só no checkout `Bleach-Modpack-documentacao`, branch `feature/homologacao-loop-principal`. Leia o relatório C e a [auditoria independente A–E](auditoria-retornos-frentes-antigravity-2026-11-09.md). Os escopos C com contagens positivas reportados continuam válidos; a auditoria reproduziu um caso separado em que um diretório sem Markdown retornou zero links e PASS. Corrija essa condição sem invalidar os resultados históricos.

## Segurança e escopo

- Preserve movimentos, documentos, manifestos, logs e fixtures existentes. Não use limpeza Git, remoção/renomeação em lote, integração, commit ou push.
- Edite somente checker, testes, instrução de uso e relatório da frente C.
- Grave novos resultados em arquivos de rodada distintos; não sobrescreva relatórios históricos.

## C0 — baseline reproduzível

Registre caminho, branch, HEAD, status/diff, runtime, comando exato usado para reproduzir o PASS vazio, saída e exit code. Inspecione o código que define escopo, descoberta de Markdown e critério de PASS.

## C1 — semântica de escopo explícita

Por padrão, o checker deve encerrar com status diferente de zero quando o escopo pedido não existe, não é legível, tem caminho inválido ou contém zero arquivos Markdown. A mensagem deve mostrar o caminho e a contagem encontrada. Se houver necessidade legítima de escopo vazio, ofereça opt-in explícito como `--allow-empty`; esse modo precisa imprimir aviso e nunca ser usado nas verificações de aceite sem justificativa registrada.

Valide também: diretório com Markdown, arquivo Markdown único, extensão não Markdown, caminho ausente, argumento malformado, link externo e falhas reais de link. Evite que uma exclusão ampla converta erros em PASS. Preserve leitura-only sobre os documentos escaneados.

## C2 — testes e reexecução

Adicione testes automatizados mínimos para: escopo vazio falha; `--allow-empty` retorna apenas com aviso; caminho inexistente falha; escopo positivo com links válidos passa; path/anchor inválido falha; URL externa segue regra documentada. Use fixtures em diretório temporário exclusivo e apague somente a pasta criada por esta rodada após verificar caminho absoluto e conteúdo.

Rode os testes do checker, depois repita os escopos C declarados no relatório anterior. Para cada um guarde comando completo, contagem de Markdown, contagem de links, exit code e JSON bruto. Preserve a distinção entre 18 falhas históricas fora do diff e falhas novas.

## C3 — entrega

Atualize o relatório com causa, mudança, prova, limite e rollback por arquivo. Critério: o falso PASS vazio foi eliminado por padrão, opt-in vazio é explícito, os testes positivos/negativos se comportam como definido e os escopos reais continuam com contagens verificáveis. Se não puder reproduzir um escopo, marque PENDENTE. Não refaça a reorganização documental nesta rodada e não integre.
