# Marco Consolidado da Frente D — Base Humanoide Articulada v3 (`ag_d_gate_c2_humanoid_v3`)

- **Data de registro:** 20/11/2026
- **Worktree / Branch:** `Desenvolvimento-de-ShadersPack`
- **Propósito:** Servir de contrato técnico oficial e ponto de partida para todos os desenvolvimentos futuros da Frente D (Gate D — integração armada com a lança; Gate E — Skin Layers 3D opcional em ambiente SRG; expansão futura para variações de skin/gênero, NPCs e Hollows somente após aprovação humana do piloto).

---

## 1. Linha do Tempo Validada na Branch

| Etapa | Commit | Entrega principal verificada | Evidências |
| :--- | :---: | :--- | :--- |
| **Gate A** | `89dc735a` | Baseline repetível (`3` repetições) em Forge `1.20.1` + diagnóstico estrutural (`126` cubos × `16` entidades -> `41.1 ms`) + prova do bloqueio `userdev` do Skin Layers 3D | `Docs/poderes/qa/antigravity/d/rodada-20261119-gate-a-perf-baseline/` |
| **v11 Slow-Mo** | `bba8163b` | Captura `0.25x` que expôs inversão de sinais `X/Y/posX` no solver `d9`–`d18` e defeitos do rig robótico de `126` cubos | `Docs/poderes/qa/antigravity/d/rodada-20261120-spear-v11-slow-video/` |
| **Gate B v1** | `99966fea` | Calibração matemática de eixos GeckoLib `4.8.4` comprovada por bytecode + prova visual em Forge; novo humanoide voxel enxuto (`20` bones / `23` cubos) + `idle`, `walk`, `run_start/loop/stop` | `Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/` |
| **Skills & Plano** | `5f26c922` | Atualização das skills `bleach-design-lab` e `bleach-model-pipeline` + plano de continuidade do Gate C | `Docs/poderes/frente-d-estado-atual-gate-b-e-plano-gate-c-2026-11-20.md` |
| **Gate C.1 v2** | `4c378b0b` | Polimentos (`0` sobreposições UV / gola traseira limpa + velocidades sincronizadas por FK `walk=0.0744`, `run=0.1559` blk/t) + `jump_start`, `fall_loop`, `land`, tanque real de água (`water_tread`, `swim_loop`, `100% in_water`) e colisão visual contra parede (`wall_push`) | `Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/` |
| **Gate C.2 v3** | `66672850` | Silhueta robusta em A-stance + lateralidade real `-X = direita` comprovada em jogo + itens/blocos vanilla reais via `BlockAndItemGeoLayer` + primeira versão das ações básicas | `Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c2-humanoid-v3/` |
| **Gate C.3 v4** | `fdd426a4` | Ajuste `-5%` nos braços (`±6.15`, `±12.5° Z`) + reconstrução de `eat`, `drink_potion`, `punch_bare`, `mine_pickaxe`, `chop_axe`, `basic_sword` e `basic_trident` | `Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c3-humanoid-v4/` |
| **Gate C.4 v5** | `9edbf288` | `eat` e `drink_potion` resolvidos por FK da ponta/ícone (`+35° Y`, poção `43°` direto na boca), boxeador Esq-Dir na altura dos ombros, Pá (`dig_shovel`), Enxada (`till_hoe`) e combo 2 golpes na espada (`basic_sword_swing` + `basic_sword_swing_2`) | `Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c4-humanoid-v5/` |
| **Gate C.5 v6** | `4fdc9c79` | Agachar Tático Shinigami (`4` clipes, walk FK `0.0309`), Deslize Atlético na Corrida (`4` clipes) e Shunpo 4 Direções (`5` clipes + `10` tiras P&B de `ShunpoVisuals`) | `Docs/poderes/qa/antigravity/d/rodada-20261122-gate-c5-humanoid-v6/` |
| **Gate C.6 v7** | `7a828aa3` | **Base humanoide promovida (`40` clipes + Equipamentos Vanilla completos):** Slide lateral 4-pontos no quadril (`hips 0.97 px`, `hand_left 0.39 px`, `foot_right Z=-11.13 px`, SLERP nas transições, auditado 360°), Shunpo lateral nos 2 pés (`diff=0.15 px`), **Armaduras Vanilla articuladas** (Ferro/Diamante/Netherite/Ouro/Couro via `VanillaArmorAndElytraLayer`) e **Elytra** (dobrada + voo aberto `elytra_glide`) | `Docs/poderes/qa/antigravity/d/rodada-20261122-gate-c6-humanoid-v7/` |
| **Gate D v1** | *(arquivado + auditado)* | **Integração Armada da Lança Yari sobre `v7` (`21` bones / `33` cubos, `3.8×` mais leve que `v11`):** 1ª bateria completa + `auditoria-forense-gate-d-v1.md` que identificou 5 defeitos reais (gimbal flip `93.3°` em C5, arcos estreitos em C2/C3, pé traseiro flutuando, folga `0 px` contra Armadura de Ferro) | `Docs/poderes/qa/antigravity/d/rodada-20261122-gate-d-spear-humanoid-v1/` |
| **Gate D v2** | `62c484a0` | **Endurecimento Forense da Lança Yari (`21` bones / `33` cubos, `13` clipes):** `0` gimbal flip (`C5`: `93.3° -> 24.08°` via Parallel Transport), **2 pés cravados** (`<= 0.11 px` em C1–C5), arcos diagonais em "X" (`49.5 px` em C2/C3 cruzando `-32 ↔ +17.6 px`), folga contra **Armadura de Ferro** `>= 0.605 px` em todos os `13` clipes e lock 2H `<= 0.0011 px` + arma craftável `bleachmod:shinigami_yari` (`676e9678`) | `Docs/poderes/qa/antigravity/d/rodada-20261122-gate-d2-spear-humanoid-v2/` |
| **Gate E v1** | *(aguardando revisão humana)* | **Skin Layers 3D Opt-In Articulado + Silhuetas Classic (`4 px`) / Slim (`3 px`):** `ArticulatedSkinLayers3DLayer` sem dependência obrigatória, voxels 3D (`0.45 px`) dobrando em cotovelos/joelhos/coluna, toggles por peça, auto-ocultação sob armaduras (`0` z-fighting) e modelo Slim `3 px` compartilhando os `40` clipes `v7` | `Docs/poderes/qa/antigravity/d/rodada-20261122-gate-e-skinlayers3d-v1/` |

---

## 2. Contrato Técnico da Base Humanoide v3 (Para Reuso Futuro)

### 2.1 Geometria, Orçamento e UV
- **Gerador canônico:** `tools/lab_d_qa/d23_gate_c2_humanoid_v3.py`
- **Assets de referência:** `tools/models/lab/antigravity/rodada_20261120_gate_c2_humanoid_v3/ag_d_gate_c2_humanoid_v3.{geo.json,bbmodel,animation.json,png}`
- **Hierarquia (`20` bones, `23` cubos — redução de `5.5x` vs `v11`):**
  - Eixo central: `root` -> `hips` -> `spine` -> `chest` -> `neck` -> `head`
  - Braço direito (`-X` no `.geo.json`): `arm_upper_right` (`[-6.4, 22.4, 0]`) -> `arm_lower_right` (`[-6.4, 17.8, 0]`) -> `hand_right` (`[-6.4, 13.4, 0]`) -> `socket_weapon_right` (`[-6.4, 12.0, -0.8]`)
  - Braço esquerdo (`+X` no `.geo.json`): `arm_upper_left` (`[+6.4, 22.4, 0]`) -> `arm_lower_left` (`[+6.4, 17.8, 0]`) -> `hand_left` (`[+6.4, 13.4, 0]`) -> `socket_weapon_left` (`[+6.4, 12.0, -0.8]`)
  - Pernas (`±2.25`): `leg_upper_{right,left}` -> `leg_lower_{right,left}` -> `foot_{right,left}`
- **Proporções A-stance:** peito `8.8 x 6.0 x 4.6`, braços `4.0 px` com abdução de repouso `±16.5° Z` (espaço negativo limpo entre braço e cintura), pernas `4.0 px`.
- **Auditoria UV obrigatória:** `_verify_uv_non_overlap` exige `uv_oob == 0` e `uv_zone_overlaps == 0` antes de exportar qualquer variante.

### 2.2 Regras Exatas de Sinais e Lateralidade no GeckoLib `4.8.4`
Validado por inspeção de bytecode (`BakedAnimationsAdapter`, `RenderUtils`) **e** prova visual em Forge `1.20.1`:
- **Matriz local Python/FK:** `R = Rz(+rz) @ Ry(-ry) @ Rx(-rx)` e translação `dp = (-px, +py, +pz)`.
- **Lateralidade real no mundo (ator olhando Norte `-Z`):**
  - `-X` no `.geo.json` = **Direita anatômica** (`+X` Leste no mundo, lado esquerdo da tela na vista frontal).
  - `+X` no `.geo.json` = **Esquerda anatômica** (`-X` Oeste no mundo, lado direito da tela na vista frontal).
- **Sinais anatômicos obrigatórios em `.animation.json`:**
  - Inclinar tronco para frente: `+X`
  - Balançar coxa/braço para frente: `-X` (para trás: `+X`)
  - **Joelho (`leg_lower_*`):** dobrar para trás = **`+X`** (asserção dura `>= 0°` sempre)
  - **Cotovelo (`arm_lower_*`):** dobrar para frente = **`-X`** (asserção dura `<= 0°` sempre)
  - **Abdução externa (abrir braços/pernas em A-stance):** lado direito (`-X`) = **`+Z`**, lado esquerdo (`+X`) = **`-Z`**
  - **Tornozelo (`foot_*`):** ponta do pé para cima = `-X`, para baixo = `+X`

### 2.3 Receita Verificada de Itens e Blocos na Mão (`BlockAndItemGeoLayer`)
Referência funcional: `tools/lab_d_qa/forge_spear_qa/src/com/labd/spearqa/HumanoidDummyRenderer.java`.
- Anexar `BlockAndItemGeoLayer` aos bones vazios `socket_weapon_right` (`THIRD_PERSON_RIGHT_HAND`) e `socket_weapon_left` (`THIRD_PERSON_LEFT_HAND`).
- Rotação base em `renderStackForBone`: `poseStack.mulPose(Axis.XP.rotationDegrees(-90.0f))`.
  - Blocos (`BlockItem`): `translate(0.0, 0.08, -0.05)`
  - Itens planos, ferramentas e espadas (`DIAMOND`, `APPLE`, `IRON_PICKAXE`, `IRON_SWORD`): `translate(0.0, 0.06, -0.04)`
  - `TRIDENT`: **sem** inversão de `180°`; usar apenas `translate(0.0, 0.14, -0.04)` após `-90° XP` (pontas apontam `-Z` à frente igual à espada)
  - `POTION`: `translate(0.0, 0.15, -0.08)` + `Axis.XP.rotationDegrees(24.0f)` após `-90° XP` (frasco e líquido vermelho visíveis fora do punho)

### 2.4 Catálogo Completo de 20 Clipes da Base v3

| Grupo | Clipes (`animation.humanoid.*`) | Duração | Loop |
| :--- | :--- | :---: | :---: |
| Calibração & Base | `calib_neutral`, `humanoid_idle` | `1.00s`, `2.40s` | Sim |
| Locomoção terrestre | `humanoid_walk_loop` (`0.0744` blk/t), `humanoid_run_start`, `humanoid_run_loop` (`0.1559` blk/t), `humanoid_run_stop` | `0.90s`, `0.35s`, `0.60s`, `0.40s` | Loop / Hold |
| Salto & Queda | `humanoid_jump_start`, `humanoid_fall_loop`, `humanoid_land` | `0.35s`, `0.60s`, `0.40s` | Hold / Loop |
| Água & Parede | `humanoid_water_tread`, `humanoid_swim_loop`, `humanoid_wall_push` | `1.20s`, `0.80s`, `0.80s` | Sim |
| Itens & Ações Vanilla | `humanoid_hold_item`, `humanoid_eat`, `humanoid_drink_potion`, `humanoid_punch_mine`, `humanoid_interact` | `1.60s`, `1.20s`, `1.40s`, `0.50s`, `0.45s` | Loop / Hold |
| Combate Básico Vanilla | `humanoid_basic_sword_idle`, `humanoid_basic_sword_swing`, `humanoid_basic_trident` | `1.80s`, `0.45s`, `0.95s` | Loop / Hold |

---

## 3. Próximos Passos Planejados (Gate C.6 v7 Aprovado -> Avançando para Gate D)

1. **Gate D — Integração Armada da Lança sobre a Base Humanoide v7:**
   - Trazer a lança (modelo voxel enxuto e proporcional, estilo Shinigami/Yari) para `socket_weapon_right` do rig `v7` (`20` bones / `23` cubos + armaduras/Elytra já compatíveis), construindo locomoção armada (`idle`, `walk`, `run`), guarda/defesa, estocadas e combo de 3 golpes com encaixe real das duas mãos (`2H IK/FK`) sem herdar o antigo rig robótico `v11` (`126` cubos) nem seus sinais invertidos.
   - Validar em Forge `1.20.1` + GeckoLib `4.8.4` com vídeos `0.25x` + `1.0x`, pranchas multiframe, zero atravessamento da haste no tronco/ombro e teste com Armadura de Ferro vestida.
2. **Gate E — Protótipo Skin Layers 3D Opcional (Ambiente SRG):**
   - Executar matriz completa (mod ausente, presente ativo, camada 3D desligada por peça, slim/classic e futuras variações de gênero/silhueta) em ambiente SRG compatível com `skinlayers3d-forge-1.11.4-mc1.20.1.jar`, mantendo integração estritamente opt-in.
3. **Somente após revisão humana completa do piloto do jogador:** integrar ao `bleachmod` e expandir a biblioteca para NPCs e Hollows.
