# Antigravity A — fechar proveniência e QA do pacote Quincy

Retome a frente A exclusivamente no checkout `Bleach-Modpack-quincy-refino-v11`, branch `codex/quincy-vollstandig-refino-v11`. Leia o relatório A6–A8 e a [auditoria independente A–E](auditoria-retornos-frentes-antigravity-2026-11-09.md). Este prompt corrige o limite encontrado na auditoria: o cliente `runClient` de userdev pode carregar classes/recursos de `build`, portanto não prova que o JAR empacotado foi testado.

## Escopo e proteção

- Preserve autoria, decisões humanas e o kit Quincy. Não altere balanceamento, flechas, habilidades, animações ou regras sem necessidade comprovada por falha reproduzível.
- Não toque nas frentes B–E, Ryūjin ou no checkout principal. Não faça merge, commit, push, limpeza de worktrees, instalação de mods ou alteração de perfis pessoais.
- Preserve logs, capturas, manifestos e saves anteriores. Novos resultados ficam em diretório novo, identificável por data/hora.
- Se não houver ambiente empacotado isolado e seguro, pare nesse gate, explique exatamente o requisito faltante e marque o teste do JAR como PENDENTE. Não transforme uma execução userdev em evidência de JAR.

## A0 — baseline e reconciliação do artefato

Registre caminho, branch, HEAD, `git status --short --branch`, diffs staged/unstaged, untracked relevantes, versão do Forge/JDK, comandos e estado dos dados. Identifique JAR pelo caminho, tamanho, SHA-256, manifesto interno e data. Preserve o relatório anterior.

Reconcilie a divergência reportada entre os hashes normalizados A6 (`9356eba3…`) e A8 (`2f71802e…`): calcule inventário de conteúdo dos dois artefatos se ainda existirem, compare por caminho, tamanho e hash, e vincule cada artefato à árvore/build que o produziu. Não conclua que é apenas timestamp ZIP sem comparação dos conteúdos. Se o artefato antigo não existir, declare a proveniência histórica como não reproduzível.

## A1 — cliente com o JAR real

Prepare perfil/instância Forge descartável em caminho isolado, sem abrir ou modificar o perfil normal do usuário. Coloque nele o JAR identificado e dependências que já pertencem ao pack. Antes de iniciar, valide diretório de execução, lista de mods e mundo descartável. Não baixe ou instale mods novos.

Execute a matriz de arco/mira/soltura/voo já descrita no relatório A, usando capturas contínuas e marcos em câmera próxima, frontal e perfil; Vollständig ligado/desligado; VFX reduzido/completo; disparos consecutivos, cancelamento, alvo/sem alvo. Registre versão do cliente, log de carregamento de mods, saída completa, exit code, JAR SHA, commit/estado da árvore, mundo usado e hashes das capturas.

Separe observações: carregamento do JAR, criação autoritativa da flecha, primeiro quadro visível, continuidade da animação, dano/custo/tempo de carga. Não inferir quadro renderizado a partir de telemetria de entidade; anote tick/quadro e método de medição. Se só houver prova userdev, classifique-a corretamente e mantenha o gate do pacote aberto.

## A2 — regressões e decisão

Rode `check`, `build`, `runGameTestServer` e as regressões pertinentes, sem desativar casos nem alterar snapshots para obter PASS. Vincule todos os resultados ao mesmo estado final e SHA do JAR. Revalide manifesto de assets e saídas relevantes.

Entregue tabela critério → comando/evidência → resultado PASS/FAIL/PENDENTE → limite. Se uma correção for necessária, implemente só a correção mínima dentro de A e repita o teste afetado mais regressões relacionadas. Termine com diff revisável e roteiro de reprodução; não integre.
