# 191 — Antigravity D: Round-Trip Blockbench Real, Sequência de Ataque Hollow no Forge e Protótipo D6 de Armadura

**Data:** 10/11/2026  
**Frente:** Antigravity D — Laboratório de Modelagem 3D, Animação e QA  
**Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`  
**Branch:** `antigravity_lab_qa_modpack`  
**HEAD Base:** `db7ee037907cbcc7581493f05045d68689aef773`  
**Pasta da Rodada:** `Docs/poderes/qa/antigravity/d/rodada-20261110-1615-roundtrip-hollow-combat/`

---

## 1. Contexto e Motivação

Este documento consolida os avanços da Frente D nas seguintes áreas:
1. **Validação de Round-Trip no Blockbench 5.2.2 Real:** Exportação de `.bbmodel` para `.geo.json` via codec nativo do formato `geckolib_model` (`export_project`) e reabertura direta (`load_project`), comprovando 100% de paridade em cubos (29), grupos de ossos (22), texturas (1) e animações (4), com linters limpos (`check_model: 0 issues`, `check_rig: 0 issues`);
2. **Sequência de Ataque Real de Hollow no Forge:** Superação do teste gait-only por meio da execução e telemetria tick-a-tick do ciclo de combate melee (`APPROACH → PREPARE → IMPACT → RECOVERY`) contra um alvo observável (`Iron Golem` em $Y = -60.0$), com redução comprovada de vida (500 $\to$ 464 HP), incremento de hits e exportação de log síncrono `combat_attack_sequence.jsonl`;
3. **Protótipo D6 — Armadura em Rig de Jogador:** Montagem das peças modulares (Kabuto Helm, Dojo Chest, Sode Pauldrons) no esqueleto biped, teste de ausência de clipping em 4 poses de combate, compatibilidade de mapeamento PlayerAnimator e delimitação arquitetural sobre `GeoArmorRenderer` para futuro runtime Forge.

O relatório técnico completo e a matriz de resultados encontram-se em:
[relatorio-roundtrip-hollow-combat-frente-d.md](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261110-1615-roundtrip-hollow-combat/relatorio-roundtrip-hollow-combat-frente-d.md).

---

## 2. Decisões Duráveis e Governança

1. **Host Blockbench MCP Operacional:** Blockbench 5.2.2 Desktop conectado e validado na porta 8787 via `bleach-blockbench` MCP bridge.
2. **Paridade Geométrica do Export:** Codec GeckoLib 4.0 comprovado bidirecional no editor real.
3. **Comprovação de Ataque Real:** O ciclo de dano com alvo observável no chão Superflat ($Y = -60.0$) supera a evidência anterior de marcha pura.
4. **Preservação de Escopo:** Kit Quincy/Vollständig, armas de produção e classes centrais (`ItemInit`, `EntityInit`) permanecem 100% intactas.
