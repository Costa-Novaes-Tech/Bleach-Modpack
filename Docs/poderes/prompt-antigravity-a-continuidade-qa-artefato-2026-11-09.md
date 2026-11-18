# Antigravity A — continuidade de fase e QA do candidato Quincy

Retome A no checkout exclusivo `Bleach-Modpack-quincy-refino-v11`, branch `codex/quincy-vollstandig-refino-v11`. Esta é a continuidade após auditoria independente, não autorização para integrar. Leia o relatório A existente e a [auditoria independente A–E](auditoria-retornos-frentes-antigravity-2026-11-09.md). Preserve autoria, treinamento de modelos/animações/poderes e todo o estado das outras frentes. Não altere regras do kit Quincy sem necessidade demonstrada e decisão correspondente.

## A6 — Reconciliar candidato, origem da captura e hash

1. Registre branch, HEAD, status, diff completo, JAR de runtime, tamanho e SHA-256. Preserve os outputs existentes e use diretórios novos para resultados desta rodada.
2. Compare com os hashes registrados no relatório anterior. O QA reportou JAR de 19.234.152 bytes com SHA `3fed3c468b3d0a92bad15a070d7c772b084606450c46f0a2c10158b58938ca16`; a auditoria refez o build com mesmo tamanho, porém SHA `c82d6df6e475cf28dc4bbb33106ae0fc9e54d98eaf61aa0261e0e29ae1298de1`. Determine por manifesto, logs, datas e proveniência qual artefato foi efetivamente aberto no cliente e qual produziu os MP4s.
3. Se os hashes forem explicáveis por rebuild não determinístico, registre os fatores e valide conteúdo/manifesto. Se não for possível vincular a captura a um artefato, não a reutilize como prova do JAR atual: preserve-a como evidência histórica e gere nova captura do candidato atual.

## A7 — Repetir o client QA no artefato identificado

Use o cliente Forge empacotado e o mesmo conjunto de flags de QA já documentado. Antes, confira o perfil, diretório de execução e mundo; use área exclusiva e descartável, sem limpar `run`, saves pessoais ou resultados anteriores.

Matriz mínima:

- arco carregado → mira → soltura → primeira imagem da flecha e continuidade do voo, em câmera próxima e frontal/perfil;
- Vollständig desligado e ligado, VFX reduzido e completo;
- dois disparos sucessivos, cancelamento, sem alvo e com alvo;
- controle de dano, velocidade, custo e tempo de carga para demonstrar que o visual não alterou o combate;
- encerramento automático apenas depois da captura e flush dos logs.

Retenha o MP4 contínuo original, PNGs de marcos, telemetria por tiro, `latest.log`, saída completa do launcher, exit code e metadados reais de codec/FPS/duração. Ligue cada arquivo ao SHA do JAR e ao commit/estado da árvore. Confirme a ponte visual do tick zero e o tick/quadro da primeira entidade; explique quando a telemetria passa a ter `arrowId` sem confundir spawn autoritativo com renderização inicial.

## A8 — Regressões e decisão de avanço

Rode novamente `check`, `build`, `runGameTestServer` e as 176 regressões/controles relevantes no candidato final. Revalide os 134 itens do manifesto por tamanho e SHA-256 e confirme cada vídeo/log de saída. Não altere snapshots ou desative testes para obter PASS.

Entregue tabela de critério, evidência, artefato/hash, comando/exit code, resultado e limite. Marque PASS/FALHOU/PENDENTE. Se todos os critérios A6–A8 passarem, apresente o diff isolado e roteiro de reprodução para revisão. Não faça merge, commit, push ou limpeza. Se não passarem, corrija somente o problema reproduzido dentro do escopo A e repita os testes afetados.
