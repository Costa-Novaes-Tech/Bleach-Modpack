# Frente D — Gate B (v1): Calibração de Eixos GeckoLib `4.8.4` + Novo Rig Humanoide Voxel + Locomoção Desarmada

- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack`
- **Classificação do ensaio:** **Harness Isolado** (`labdspearqa`, `Forge 1.20.1-47.4.10`, `GeckoLib 4.8.4`, `OpenJDK 17.0.20.1`, `1280x720`, `FOV=50`, `warmup=35t`). *(Executado em `--gameDir` descartável `run/gate-b-humanoid-qa/` sem conflito com outro worktree; ensaio estritamente visual/cinemático, não benchmark de desempenho.)*
- **Status:** **ENTREGUE PARA REVISÃO HUMANA (Gate B)** — Gate C e reintegração da lança (Gate D) aguardam aprovação.

---

## 1. Correção de Causa-Raiz Comprovada em Jogo (`prancha_01`)

A matemática do solver foi corrigida em [d21_gecko_math_and_humanoid_rig.py](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/d21_gecko_math_and_humanoid_rig.py) para refletir o comportamento real do `GeckoLib 4.8.4` (`BakedAnimationsAdapter.buildKeyframeStack` + `RenderUtils.translateMatrixToBone` + `rotateMatrixAroundBone`):

- **Tronco (`hips/spine/chest`):** `+X` inclina para **FRENTE** (`-Z`) — provado visualmente em `02a` (`tk 147`).
- **Joelho (`leg_lower`):** `+X` (`>= 0°` sempre) dobra a canela para **TRÁS** (`+Z`) — provado visualmente em `02b` (`tk 195`), eliminando joelho invertido/flamingo.
- **Cotovelo (`arm_lower`):** `-X` (`<= 0°` sempre) dobra o antebraço para **FRENTE** (`-Z`) — provado visualmente em `02c` (`tk 243`), eliminando braços deslocados atrás das costas.
- **Abdução lateral (`arm_upper` `Z`):** `+Z` abre o braço direito para fora (`-X`) e `-Z` abre o braço esquerdo para fora (`+X`) — provado visualmente em `02d` (`tk 291`), eliminando invasão de braços no tronco.

---

## 2. Novo Modelo 3D Humanoide Voxel (`ag_d_gate_b_humanoid_v1`)

- **Assets editáveis:** [ag_d_gate_b_humanoid_v1.bbmodel](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/models/lab/antigravity/rodada_20261120_gate_b_humanoid_v1/ag_d_gate_b_humanoid_v1.bbmodel), [ag_d_gate_b_humanoid_v1.geo.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/models/lab/antigravity/rodada_20261120_gate_b_humanoid_v1/ag_d_gate_b_humanoid_v1.geo.json), [ag_d_gate_b_humanoid_v1.animation.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/models/lab/antigravity/rodada_20261120_gate_b_humanoid_v1/ag_d_gate_b_humanoid_v1.animation.json) e textura `64x64` [ag_d_gate_b_humanoid_v1.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/models/lab/antigravity/rodada_20261120_gate_b_humanoid_v1/ag_d_gate_b_humanoid_v1.png).
- **Orçamento geométrico (guiado pelo Gate A):** **`20` bones / `23` cubos** (redução de **`5.5x`** frente aos `126` cubos do modelo `v11`), altura **`32.3` px (~`2.0` blocos)** fiel ao jogador Minecraft.
- **Visual e higiene:** rosto humanoide voxel + cabelo em camadas, `shihakusho` preto com gola V branca (`juban`), `obi` branco com detalhe carmesim, punhos brancos, `tabi` e sandálias `waraji`, tronco contínuo sem vãos, sobreposições seladas em cotovelos e joelhos, `0` erros de UV.

---

## 3. Evidências Reais em Jogo (`0` erros de log, manifesto `100%` válido)

- **Prancha 01 — Modelo 360° + Prova de Calibração de Eixos:** [prancha_01_modelo_360_e_calibracao_eixos.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/prancha_01_modelo_360_e_calibracao_eixos.png)
- **Prancha 02 — Close-ups da Locomoção Desarmada (`idle`, `walk`, `run_start/loop/stop`):** [prancha_02_locomocao_desarmada_closeups.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/prancha_02_locomocao_desarmada_closeups.png)
- **Vídeo completo em câmera lenta (`0.25x` nativo, `58.0 s`, `1.160` frames):** [gate_b_humanoid_v1_in_game_slow_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/gate_b_humanoid_v1_in_game_slow_025x.mp4)
- **Vídeo em tempo real (`1.0x`, `9.9 s`, `idle` + `walk` + `run`):** [gate_b_humanoid_v1_in_game_realtime_1x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/gate_b_humanoid_v1_in_game_realtime_1x.mp4)
- **Clipes individuais (`0.25x`):** [01_modelo_360_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/clipes_individuais/01_modelo_360_025x.mp4), [02_calibracao_eixos_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/clipes_individuais/02_calibracao_eixos_025x.mp4), [03_idle_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/clipes_individuais/03_idle_025x.mp4), [04_caminhada_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/clipes_individuais/04_caminhada_025x.mp4), [05_corrida_025x.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/clipes_individuais/05_corrida_025x.mp4).

### Detalhes menores já observados (para polimento se desejar)

- Na vista `Costas` (`tk 104`), ainda aparece uma linha fina tom de pele de ~1 px logo abaixo da linha branca traseira da gola (`head_base`/`collar_trim`); trivial de escurecer no próximo ajuste.
- Na pose de teste `02a. Tronco FRENTE`, como `hips` também inclinou `+10°` sem contrarrotacionar as coxas, o corpo todo inclinou levemente dos tornozelos para frente (em `walk`/`run` as pernas já se movimentam com apoio independente).

---

## 4. Próximo passo (aguardando sua revisão)

Revise os vídeos (`0.25x` e `1.0x`) e as duas pranchas acima. Com sua aprovação (ou ajustes pontuais), avançaremos para:
- **Gate C:** salto, queda, aterrissagem, água e teste de colisão visual contra parede nesse mesmo humanoide;
- **Gate D:** reintegração limpa da lança e dos 5 golpes do combo com os eixos calibrados e empunhadura real de 2 mãos (`socket_weapon_right` animado).
