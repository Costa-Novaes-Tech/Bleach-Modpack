# Frente D — Gate C (v2): Polimentos do Humanoide + Salto, Queda, Pouso, Água e Colisão Contra Parede

- **Data:** 20/11/2026
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack`
- **Classificação do ensaio:** **Harness Isolado** (`labdspearqa`, `Forge 1.20.1-47.4.10`, `GeckoLib 4.8.4`, `OpenJDK 17.0.20.1`, `1280x720`, `FOV=50`, `warmup=35t`, `0` erros de log). *(Preserva integralmente `v3..v11`, `Gate A` e `Gate B v1`.)*
- **Status:** **ENTREGUE PARA REVISÃO HUMANA (Gate C)** — Gate D (reintegração da lança com eixos corrigidos e empunhadura real de 2 mãos) aguarda aprovação.

---

## 1. Polimentos Aplicados sobre o Gate B v1 (`ag_d_gate_c_humanoid_v2`)

1. **Gola traseira 100% limpa (`0` sobreposições UV):** a zona UV de `neck_core` foi movida para `(52, 42)` (eliminando o conflito anterior com a face traseira de `collar_trim`) e validada por auditoria pixel a pixel (`uv_oob=0`, `uv_zone_overlaps=0`). Provado visualmente em `prancha_01` (`Polimento: Costas | tk 14`).
2. **Lateralidade anatômica canônica Bedrock/Blockbench/Minecraft (`right=+X`, `left=-X`):** confirmada via `bleach-blockbench:get_status` (`facing: -z`, `model_right_is: +x`, `model_left_is: -x`), preparando o socket `socket_weapon_right` para a mão direita real no Gate D.
3. **Sincronia pé–solo derivada da FK real:** velocidades horizontais do harness calibradas pelo arco de passada da FK (`walk_loop = 0.0744` blk/tick, `run_loop = 0.1559` blk/tick) e transição de tornozelo refinada (`heel-strike -> pé plano -> toe-off`).
4. **Limitação honesta do round-trip Blockbench MCP:** o servidor MCP `bleach-blockbench` (`5.2.2`) está restrito ao diretório `tools/models/lab` do checkout pai (`Bleach-Modpack-design`) e rejeitou o caminho deste worktree com `Path must be inside design tools/models/lab`. Por isolamento estrito de worktree, nenhum arquivo foi copiado para fora do worktree; o arquivo editável `.bbmodel` foi gerado com a mesma estrutura validada e todos os exports `.geo.json`, `.animation.json` e `.png` foram validados diretamente no runtime real `Forge 1.20.1 + GeckoLib 4.8.4`.

---

## 2. Novos Ciclos e Cenários Reais Validados no Gate C (`12` clipes, `20` bones / `23` cubos)

| Cenário Gate C | Clipes | Validação em Jogo (`Forge 1.20.1`) | Resultado |
|---|---|---|---|
| **Salto / Queda / Pouso** | `humanoid_jump_start` (`0.35 s`), `humanoid_fall_loop` (`0.60 s`), `humanoid_land` (`0.40 s`) | Parábola sincronizada a `0.25x` (`Perfil Esquerdo` + `3/4 Frontal`), corpo inteiro visível no ápice, agachamento de impulso, queda equilibrada para frente (`0` inclinação traseira) e absorção real de joelhos no pouso. | **PASS** |
| **Água (Flutuação + Nado)** | `humanoid_water_tread` (`1.20 s`), `humanoid_swim_loop` (`0.80 s`) | Tanque real de `Blocks.WATER` com parede lateral de `GLASS` (`in_water = 100.0%` nos ticks do capítulo); cabeça acima da superfície em `water_tread` e nado horizontal prono com braçadas e batida de pernas em `swim_loop`. | **PASS** |
| **Colisão Visual contra Parede** | `walk_loop`, `run_loop`, `jump_start`, `humanoid_wall_push` (`0.80 s`) | Parede real de `Blocks.STONE_BRICKS` (`z=-12`, face em `-11.0`, hitbox travada em `z=-10.700`). O teste comprovou que **empurrar parede em `run_loop` (`tk 1054`) projeta mão/rosto ~2–3 px para dentro da pedra**, e que **trocar para `humanoid_wall_push` (`tk 1108`, `tk 1208`) mantém cabeça, peito e pés 100% fora do bloco com as mãos apoiadas rente à face**. | **PASS (com recomendação direta de transição `horizontalCollision -> wall_push`)** |

---

## 3. Evidências Entregues (`0` erros de log, manifesto `100%` válido)

- **Vídeo completo em câmera lenta (`0.25x` nativo, `61.0 s`, `1.220` frames):** [gate_c_humanoid_v2_in_game_slow_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/gate_c_humanoid_v2_in_game_slow_025x.mp4)
- **Vídeo em tempo real (`1.0x`, `14.45 s`, `289` frames):** [gate_c_humanoid_v2_in_game_realtime_1x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/gate_c_humanoid_v2_in_game_realtime_1x.mp4)
- **Prancha 01 — Polimentos (Gola Traseira + Passo) & Salto/Queda/Pouso:** [prancha_01_polimentos_e_salto_pouso.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/prancha_01_polimentos_e_salto_pouso.png)
- **Prancha 02 — Tanque Real de Água & Colisão Visual Contra Parede:** [prancha_02_agua_e_colisao_parede.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/prancha_02_agua_e_colisao_parede.png)
- **Clipes separados (`0.25x`):** [01_polimentos_v2_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/clipes_individuais/01_polimentos_v2_025x.mp4), [02_salto_queda_pouso_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/clipes_individuais/02_salto_queda_pouso_025x.mp4), [03_agua_nado_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/clipes_individuais/03_agua_nado_025x.mp4), [04_colisao_parede_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/clipes_individuais/04_colisao_parede_025x.mp4)
- **Assets editáveis e telemetria:** [ag_d_gate_c_humanoid_v2.bbmodel](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/models/lab/antigravity/rodada_20261120_gate_c_humanoid_v2/ag_d_gate_c_humanoid_v2.bbmodel), [gate_c_qa_summary.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/gate_c_qa_summary.json) e [SHA256_MANIFEST.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/SHA256_MANIFEST.json).

---

## 4. Próximo Gate (aguardando sua revisão)

Com a aprovação do **Gate C**, seguimos para o **Gate D**: reintegração da lança sobre este humanoide calibrado (`socket_weapon_right` animado + mão esquerda acoplada de verdade na haste + combos 1–5 corrigidos sem inversão de eixos, incluindo `combo_5_overhead_slam` elevando de fato acima da cabeça), validado em vídeo `0.25x` e `1.0x` em Forge real.
