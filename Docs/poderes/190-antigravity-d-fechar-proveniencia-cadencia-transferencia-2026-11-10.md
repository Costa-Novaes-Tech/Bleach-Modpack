# 190 — Antigravity D: Fechar Proveniência, Cadência e Transferência de Animação

**Data:** 10/11/2026  
**Frente:** Antigravity D — Laboratório de Modelagem 3D, Animação e QA  
**Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`  
**Branch:** `antigravity_lab_qa_modpack`  
**HEAD:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e`  
**Pasta da Rodada:** `Docs/poderes/qa/antigravity/d/rodada-20261110-1530-cadencia-transferencia/`

---

## 1. Contexto e Motivação

Este documento consolida o fechamento dos apontamentos levantados na auditoria técnica da Frente D:
- Reconciliação do tamanho e hash do `.geo.json` (102.943 bytes vs 102.990 bytes);
- Esclarecimento da topografia do Minecraft 1.20.1 Superflat ($Y = -60.0$) e delimitação do log `combat.jsonl` (comprova locomoção/gait, mas não ataque/dano funcional);
- Reconciliação formal entre taxa de amostragem no Forge, tempo de simulação e taxa de reprodução de vídeo (20 FPS no MP4);
- Transferência de cinemática para a terceira classe de arma (Kanabo/Martelo pesado), demonstrando zero ground clipping e zero socket slip;
- Atribuição do diff de allowlist em `tools/antigravity/Invoke-Design.ps1` e `tools/antigravity/runtime.mjs`.

O relatório técnico detalhado e a matriz completa de evidências encontram-se em:
[relatorio-cadencia-transferencia-frente-d.md](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261110-1530-cadencia-transferencia/relatorio-cadencia-transferencia-frente-d.md).

---

## 2. Destaques das Conclusões e Decisões Duráveis

1. **Proveniência de Arquivo:** O arquivo `ag_roundtrip_longsword_exported.geo.json` mede exatamente 102.943 bytes (SHA-256 `dc5b98e51e21...`). O manifesto anterior gerado por script já continha esse valor e hash. A alegação de 102.990 bytes no relatório anterior foi um erro de digitação manual na tabela Markdown.
2. **Topografia e Telemetria:** No Superflat da 1.20.1, $Y = -60.0$ é a face superior da camada de grama. Os 244 registros em `phase: CIRCLE` comprovam locomoção contínua da GeckoLib 4 no cliente Forge real, mas não comprovam ataques de combate ou cálculo de dano.
3. **Cadência de Vídeo:** O cliente Forge foi amostrado a cada ~2,17 ticks de jogo (média de 8,2 FPS instantâneos). O vídeo MP4 codificado a 20 FPS condensa 20,45 segundos de jogo simulado em 9,4 segundos de reprodução suave (retiming de ~2,17x).
4. **Generalização de Cinemática:** O ensaio da terceira arma (Kanabo pesado) demonstrou que a restrição de colisão no solo e a fixação rígida no osso de socket generalizam para armas de alta inércia, reduzindo a penetração de 450 mm para 0,0 mm e o desvio de socket de 35 mm para 0,0 mm.
5. **Preservação:** Kit Quincy/Vollständig, armas de produção e classes de modpack permanecem 100% preservadas e intocadas.
