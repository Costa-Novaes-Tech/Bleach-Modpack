# Relatório Técnico — Gate C.6: Slide Lateralizado, Shunpo Lateral nos 2 Pés, Armaduras Vanilla Articuladas e Elytra (`ag_d_gate_c6_humanoid_v7`)

- **Data:** 22/11/2026
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack` (`HEAD` anterior: `4fdc9c79`)
- **Baseline preservada:** `v1`–`v6` e `bleachmod` 100% intactos.
- **Ambiente real executado:** Minecraft `1.20.1`, Forge `47.4.10`, GeckoLib `4.8.4`, Java `17`, resolução `1280x720`, perfil descartável `run/gate-c6-humanoid-qa/`.

---

## 1. O que foi produzido no Gate C.6 (`ag_d_gate_c6_humanoid_v7`)

- **Gerador e assets:** `tools/lab_d_qa/d27_gate_c6_humanoid_v7.py` -> `tools/models/lab/antigravity/rodada_20261122_gate_c6_humanoid_v7/ag_d_gate_c6_humanoid_v7.{geo.json,bbmodel,animation.json,png}`.
- **Rig base preservado:** `20` bones, `23` cubos, silhueta A-Stance `-5%`, `uv_oob = 0`, `uv_zone_overlaps = 0`, **`40` clipes totais** (`0` joelhos invertidos, `0` cotovelos para trás).
- **Entregas desta etapa:**
  1. **Deslize Lateralizado no Quadril — Revisão Crítica 4 Pontos (`humanoid_slide_start/loop/exit_*`):**
     - **Defeitos encontrados na 1ª versão (reprovada):** quadril flutuando a `+5.33 px` ("cadeira invisível"), mão esquerda flutuando a `+5.10 px` na frente do corpo (`Z = -2.78`), tronco quase vertical/inclinado para frente (`-15°`), cabeça tombada olhando `-23°` para o chão, perna dianteira curta/torta (`+42°` pro lado) e perna de baixo cruzada na frente. Causa raiz: sinais de `hips.y/z` invertidos contra a convenção Euler ZYX do GeckoLib `4.8.4` + pé direito empurrando o corpo inteiro para cima no grounding.
     - **Correção analítica aplicada (solver de orientação no espaço do mundo + SLERP nas transições + Euler unwrapping):**
       - **4 pontos simultâneos no chão (`0.0–1.0 px`):** quadril esquerdo (`hips minY = +0.97 px`), lateral externa da perna esquerda dobrada em "4" plano (`leg_upper/lower/foot_left = 0.35 / 0.19 / 0.00 px`), mão esquerda (`offhand`) plantada atrás-esquerda como pilar de apoio (`hand_left minY = +0.39 px`), e perna direita estendida longa reto à frente (`foot_right Z = -11.13 px`, `minY = +0.07 px`).
       - **Tronco e cabeça:** peito em recline atlético lateralizado (`chest_recline = +29.73°`, `yaw = 25°` aberto 3/4), cabeça `100%` nivelada (`head_roll = 0.00°`, `head_pitch = -2.01°`, `head_pivot_y = 14.43 px`), braço direito (`mainhand`) livre em contrapeso (pronto para armas sem clipping no chão).
       - **Transições SLERP:** entrada `run -> slide` (`headY: 22.70 -> 14.43 px`) e saída `slide -> crouch` sem pulos ou torções de Euler.
  2. **Shunpo Lateral Corrigido nos 2 Pés (`humanoid_shunpo_arrive_left/right`):** base larga de contenção validada por asserção FK dura nos dois pés (`foot_left` vs `foot_right` com `diff = 0.151 px` — zero apoio estranho em uma perna só!).
  3. **Armaduras Vanilla Articuladas (`VanillaArmorAndElytraLayer` em `HumanoidDummyRenderer.java`):**
     - Camada segmentada por bone (`CubeDeformation 0.65F` outer / `0.40F` inner) adaptada ao novo rig articulado:
       - `head`: Elmo (`scale 1.04`, cobrindo coroa de cabelo sem vazamento);
       - `chest`: Peitoral (`scale 1.07 × 0.86 × 1.14`, acompanhando torção e inclinação da coluna);
       - `arm_upper_right/left`: Ombreiras/mangas deixando antebraços e cotovelos `100%` articulados;
       - `hips`: Cinturão da calça (`innerArmor.body`);
       - `leg_upper_right/left`: Coxas da calça (`scaleY 0.56` sem enrijecer o joelho);
       - `leg_lower_right/left`: Botas (`outerArmor.rightLeg/leftLeg`) dobrando naturalmente junto com cada flexão de joelho!
     - Validado em **Ferro** (Frente, 3/4, Costas, Corrida, Agachar, Slide Lateral), **Diamante** (+ Espada em corte), **Netherite**, **Ouro** e **Couro** (com cor `DyeableArmorItem` + overlay preservados).
  4. **Elytra Vanilla (`ElytraModel` em `chest` + novo clipe `humanoid_elytra_glide` `1.20s`):**
     - **Dobrada:** drapeada rente às costas de `chest` em repouso (`Costas`, `3/4 Traseiro`) e acompanhando a inclinação ao agachar (`Agachado Perfil`).
     - **Aberta em voo (`elytra_glide`):** asas abertas em V aerodinâmico (`3/4 Traseiro`, `3/4 Frontal`, `Perfil`) com corpo horizontal planando.
  5. **Correção crítica de buffer GeckoLib `4.8.4`:** durante a 1ª inspeção visual, os bones seguintes herdavam a textura da armadura/Elytra; adicionado `bufferSource.getBuffer(renderType)` ao final de `VanillaArmorAndElytraLayer.renderForBone` (padrão nativo do `ItemArmorGeoLayer`), restaurando `100%` da pele, olhos, cabelo e roupa por baixo de todas as armaduras e da Elytra.

---

## 2. Execução, Vídeos e Pranchas Multiframe (`32/32` painéis verificados)

- **Comando executado:** `python tools/lab_d_qa/d27_run_gate_c6_forge_qa.py` (`exit 0`).
- **Resultados medidos:**
  - Vídeo `0.25x`: [`gate_c6_humanoid_v7_in_game_slow_025x.mp4`](gate_c6_humanoid_v7_in_game_slow_025x.mp4) — `1.116` frames, `20 FPS`, `55.80s`, `14.554.266 B`.
  - Vídeo `1.0x`: [`gate_c6_humanoid_v7_in_game_realtime_1x.mp4`](gate_c6_humanoid_v7_in_game_realtime_1x.mp4) — `267` frames, `20 FPS`, `13.35s`, `5.699.424 B`.
  - Telemetria: `1.124` linhas em [`telemetria_gate_c6.jsonl`](telemetria_gate_c6.jsonl); todos os `7` kits (`none`, `iron`, `diamond_sword`, `netherite`, `gold`, `leather`, `elytra_iron`) e `11` clipes confirmados.
  - Erros inesperados em [`forge_latest.log`](forge_latest.log): `0`.

| Capítulo | Escopo | Clipe individual |
| :--- | :--- | :--- |
| `01_slide_lateral_e_shunpo_v7` | Slide Lateral 4-Pontos (3/4 Esq, 3/4 Dir, Perfil Esq/Dir, Frente) + Shunpo Esq/Dir nos 2 pés | `clipes_individuais/01_slide_lateral_e_shunpo_v7_025x.mp4` |
| `02_armaduras_vanilla_v7` | Ferro (Frente/3-4/Costas/Corrida/Agachar/Slide) + Diamante (+ Espada) + Netherite + Ouro + Couro | `clipes_individuais/02_armaduras_vanilla_v7_025x.mp4` |
| `03_elytra_vanilla_v7` | Elytra dobrada (Costas, 3/4 Traseiro, Agachado) + Elytra aberta em voo (`elytra_glide` 360°) | `clipes_individuais/03_elytra_vanilla_v7_025x.mp4` |

### Pranchas Multiframe (`32/32` painéis inspecionados visualmente)
- [`prancha_01_slide_lateral_e_shunpo_2_pes.png`](prancha_01_slide_lateral_e_shunpo_2_pes.png) — Slide lateral 4-pontos (3/4 Esq/Dir e Perfis Esq/Dir) + Shunpo lateral esquerda/direita com ambos os pés cravados.
- [`prancha_02_armaduras_vanilla_ferro_dim_netherite.png`](prancha_02_armaduras_vanilla_ferro_dim_netherite.png) — Ferro (Frente, 3/4, Costas, Corrida, Slide), Diamante + Espada, Netherite e Couro.
- [`prancha_03_elytra_dobrada_e_voo.png`](prancha_03_elytra_dobrada_e_voo.png) — Ouro, Ferro agachado, Elytra dobrada (Costas/3-4/Agachado) e Elytra aberta em voo (`3/4 Traseiro`, `3/4 Frontal`, `Perfil`).
- [`prancha_04_slide_lateral_auditoria_360.png`](prancha_04_slide_lateral_auditoria_360.png) — Auditoria 360° dedicada do Slide Lateral 4-Pontos (Entrada 50%/90%, Loop em 3/4 Esq, Frente, Perfil Esq/Dir, Saída -> Agachar e Slide com Armadura de Ferro).

---

## 3. Limitações e Próximo Gate

- **Laboratório isolado (`labdspearqa`):** valida rig, armaduras vanilla, Elytra e os `40` clipes sem alterar `bleachmod`, trims de armadura `1.20` (`ArmorTrim`) ou física real do jogador.
- **Gate aguardando revisão humana:** **Gate C.6 (`v7` — biblioteca base completa do jogador com `40` clipes + itens/blocos + armaduras vanilla + Elytra)** pronto para revisão antes do **Gate D (reintegração armada da lança sobre este rig `v7`)** e **Gate E (Skin Layers 3D em SRG)**.
