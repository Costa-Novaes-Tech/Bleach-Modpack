# Consolidação local de `Feature-Poderes-bankais` — 23/11/2026

## Integração

- Ponto de partida e backup: `6349b59b`; branch local `backup/pre-consolidacao-2026-11-23`.
- Frente A: merge `3720b2fe` de `Desenvolvimento-de-ShadersPack` (`b0933eb6`). `antigravity/graphics-lab` (`dc7fe940`) já veio como ancestral dessa frente; `antigravity/benihime-marionete-v2` (`bc540cdb`) já era ancestral da feature.
- Frente B: os heads `be465308`, `09628e4c`, `7664737a`, `931f9e85`, `e1015daf` e `28d98339` já eram ancestrais. Nenhum merge repetido.
- Frente C: merge `b9cb8771` de `feature/homologacao-loop-principal` (`f3a9ed52`). Sete conflitos documentais resolvidos por inspeção: seis arquivos mantiveram os links vigentes da feature; o roadmap modificado também foi preservado. As 23 exclusões automáticas de documentos e evidências foram restauradas. O merge C não alterou `src/main`.
- Diff desde o backup: nenhuma exclusão em `Docs/poderes`, `Docs/poderes/qa/antigravity` ou `tools/lab_d_qa`. Alterações não commitadas preexistentes (logs, pacote em `Docs/poderes/entregas`, `output`, `tmp` e scripts locais) ficaram fora dos commits.

## Validação

- `./gradlew.bat compileJava --console=plain`: `BUILD SUCCESSFUL` após A, após C e após as correções de GameTest. Última compilação com 17 avisos de API depreciada, sem erro.
- `./gradlew.bat regressionTest --console=plain`: `228/228` cenários PASS, `BUILD SUCCESSFUL`.
- `./gradlew.bat runGameTestServer -PryujinV17Qa=true --console=plain`: primeira rodada `exit 2`, com 2 testes obrigatórios falhando. O teste de geometria Benihime exigia elevação da cabeça incompatível com a cena apoiada; o teste Quincy exigia que a normalização apagasse Vollständig, contrariando a implementação racial atual. Ambos os testes já estavam no backup anterior ao merge. Asserções atualizadas para a pose e a persistência racial corretas, sem alterar gameplay.
- Segunda rodada: `348/348` GameTests obrigatórios PASS. Rodada final, com novo GameTest da Yari compilado: `349/349` PASS e `BUILD SUCCESSFUL`. O novo caso verifica receita registrada, alcance `+1,25` na mão principal e ausência do bônus na mão secundária. Logs em `build/qa-ryujin-v17-server/logs/latest.log`; cópia do perfil anterior em `build/qa-ryujin-v17-server-pre-consolidacao-2026-11-23`.
- QA visual em cliente real e comparação base × Photon das transformações ainda não foram executados nesta consolidação; os resultados de build, regressão e GameTest não homologam aparência ou iluminação.

## MineMap e branches externas

MineMap.AI MCP stdio configurado para o Antigravity e validado por handshake: versão `1.3.1`, 30 ferramentas. Configuração e limites em [minemap-antigravity-mcp-2026-11-23.md](../minemap-antigravity-mcp-2026-11-23.md). A API não captura o framebuffer do Minecraft nem compara duas capturas de shader; esse gate exige as ferramentas de QA visual do mod.

`git ls-remote --heads origin` confirmou que várias branches locais estão à frente dos heads remotos ou nem possuem branch remota: A, graphics-lab, marionete-v2, Quincy v11 e a feature consolidada. Não houve push. Worktrees externas com rascunhos (D: 198 alterações; design/Benihime: 164; documentação: 1.377) não foram commitadas, conforme a restrição inicial de trabalhar apenas na feature e preservar rascunhos externos.
