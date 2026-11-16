# Relatório Frente D — Ciclo de Correção das Animações 2–5 da Lança (`v6-fix25`)

- **Data:** 2026-11-16
- **Worktree:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack`
- **Branch exclusiva:** `antigravity_lab_qa_modpack`
- **Commit base (preflight):** `c1945fdc0b1beb252b5c7ff2d48a3d2cc81ada27`
- **Ambiente verificado:**
  - Blockbench Desktop `5.2.2` via ponte TCP local (`127.0.0.1:8787`), formato `geckolib_model`
  - Minecraft `1.20.1` + Forge `47.4.10` + GeckoLib `4.8.4` (`geckolib-aC5KMoNg_mapped_official_1.20.1.jar`) no harness isolado `labdspearqa`

---

## 1. Resumo dos Arquivos Alterados e Criados (Exclusivo Frente D)

### Editados
- [d12_motion_spear_v6.py](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/d12_motion_spear_v6.py): refinamento incremental exclusivo dos clipes `spear_combo_2_spin_downcut`, `spear_combo_3_rising_cut`, `spear_combo_4_tornado`, `spear_combo_5_overhead_slam` e da transição final de `spear_combo_1_thrust(end_to_attack2_gather=True)` dentro de `spear_combo_1_to_5_preview`. Clipes preservados (`spear_guard_idle`, `spear_combo_1_thrust`, `run_start`, `run_loop`, `run_stop`, `jump_start`, `fall_loop`, `land`) permaneceram byte-a-byte idênticos ao `HEAD` no arquivo `.animation.json` exportado.
- [ag_d_v6_spear.animation.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/forge_spear_qa/resources/assets/labdspearqa/animations/ag_d_v6_spear.animation.json): sincronizado no módulo QA após o export final (`498,785 B`, SHA-256 `8496a4c523208fe04a281ca848c68c61f53d85b0b0be7ddbf0eb3a32fdd15de5`).

### Criados
- [d12_qa_spear_v6_fix25.py](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/tools/lab_d_qa/d12_qa_spear_v6_fix25.py): pipeline reproduzível desta rodada para export Blockbench `5.2.2` + round-trip `.geo.json`, telemetria FK/OBB, folhas multiângulo, vídeos MP4 a 20 FPS e comparações lado a lado contra o baseline `v6`.
- Pasta de evidências desta rodada: [rodada-20261116-spear-v6-combo25-fix](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/SHA256_MANIFEST.json) (44 artefatos + manifesto + relatório, preservando integralmente os diretórios de `v3`, `v4`, `v5` e `rodada-20261116-spear-v6-audit-forge`).

### Arquivos preservados sem alteração (outras frentes e baseline)
- Todos os arquivos da Frente F (`Docs/poderes/00-CONTINUIDADE-CODEX.md`, `Docs/poderes/189-*`, `tools/visual_lab/*`, `Docs/poderes/qa/antigravity/f/*`, `tools/models/lab/photon2_*`) permaneceram intactos e fora do commit da D.
- `ClientModEvents`, `build.gradle`, `src/main/`, hitboxes/dano/balanceamento de produção, Quincy e Ryūjin não foram tocados.
- `tools/lab_d_qa/forge_spear_qa/classes/` (saída transiente de compilação Java) não será incluído no commit.

---

## 2. Critérios de Aceitação e Evidência Verificada

| Critério | Status | Evidência objetiva e caminho |
| :--- | :--- | :--- |
| Rig `v6` intacto (23 ossos, 126 cubos, sem renomeações) | **PASS** | `check_model issue_count=0`, `check_rig issue_count=0`, `static_hygiene_pass=true` ([v6_fix25_blockbench_live_results.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/telemetria/v6_fix25_blockbench_live_results.json), [v6_fix25_geometry_hygiene.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/telemetria/v6_fix25_geometry_hygiene.json)) |
| Round-trip nativo `.geo.json` no Blockbench `5.2.2` | **PASS** | Export `50,268 B` (`23` bones / `126` cubes) reimportado no Blockbench com `issue_count=0` e `rig issue_count=0` ([v6_fix25_blockbench_live_results.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/telemetria/v6_fix25_blockbench_live_results.json)) |
| Pegada travada (`<= 0.020 blk`) nas fases com duas mãos (Combos 2–5) | **PASS** | `spear_combo_2_spin_downcut = 0.0057 blk` (pós-retomada t>=0.60s), `spear_combo_3_rising_cut = 0.0010 blk`, `spear_combo_4_tornado = 0.0007 blk`, `spear_combo_5_overhead_slam = 0.0005 blk` ([v6_fix25_fk_telemetry.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/telemetria/v6_fix25_fk_telemetry.json)) |
| Ataque 2: giro controlado no flanco direito + retomada visível + corte diagonal | **PASS** | Folhas multiângulo mostram giro limpo à direita sem atravessar cabeça/tórax (`weapon_distal_vs_wearer = +0.9478 BB`), aproximação gradual da mão esquerda nos ticks 9–12 (`regrip=0.000 blk`) e corte diagonal atravessando alvo (`tipZ=-40.0 BB`, `tipY=51.2->5.4 BB`) ([sheet_spear_combo_2_left.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f1_animacoes_combate/sheet_spear_combo_2_left.png), [comparacao_v6_c2_left.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/comparacao_v6_anterior_vs_corrigido/comparacao_v6_c2_left.png)) |
| Ataque 3: corte ascendente oposto continuando saída do Ataque 2 | **PASS** | Varredura diagonal inferior-esquerda para superior-direita atravessando o poste (`tipX=-16.7->+15.3 BB`, `tipY=5.2->33.0 BB`, `minZ=-42.5 BB`) alimentando a preparação do Ataque 4 ([comparacao_v6_c3_rising.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/comparacao_v6_anterior_vs_corrigido/comparacao_v6_c3_rising.png)) |
| Ataque 4: 1 giro único 360° em cadeia cinemática + parada em `-Z` | **PASS** | Rotação contínua `yaw=[-30.0, +360.0]`, varredura circular `tipX=[-37.1, +37.1]`, `tipY=[15.4, 19.6]`, parada centrada no eixo `-Z` (`slide=0.1493 blk` com passos de pivô em dois tempos) ([sheet_spear_combo_4_front.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f1_animacoes_combate/sheet_spear_combo_4_front.png), [sheet_spear_combo_4_back.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f1_animacoes_combate/sheet_spear_combo_4_back.png), [comparacao_v6_c4_tornado.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/comparacao_v6_anterior_vs_corrigido/comparacao_v6_c4_tornado.png)) |
| Ataque 5: golpe forte de cima para baixo atingindo o chão (`Y >= 0.45 BB`), sem pulo | **PASS** | `min_sole_bb = -0.001 BB` (plantado em terra), elevação acima da cabeça (`tipY=44.5 BB`), toque no piso próximo à base do alvo (`tipY=0.51 BB`, `minZ=-40.2 BB`) e retorno suave à guarda ([sheet_spear_combo_5_left.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f1_animacoes_combate/sheet_spear_combo_5_left.png), [comparacao_v6_c5_slam.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/comparacao_v6_anterior_vs_corrigido/comparacao_v6_c5_slam.png)) |
| Auditoria OBB SAT completa (`weapon_distal_vs_wearer` vs `forearm_vs_head_torso`) | **PARCIAL / COM RESSALVA DOCUMENTADA** | `weapon_distal_vs_wearer` positivo em todos os clipes (`+0.1571` a `+0.9478 BB`; zero colisão do cabo/ponteira traseira no tronco). Contudo `hand_right` vs `sp_lamella_front`/`body_chest` mantém sobreposição OBB geométrica (`-1.23` a `-2.88 BB`, presente também nos clipes preservados `spear_guard_idle=-1.40`, `run_loop=-2.12`) pela largura do box de `hand_right` (4 BB) junto à placa peitoral no rig `v6` ([v6_fix25_obb_telemetry.json](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/telemetria/v6_fix25_obb_telemetry.json)) |
| Cliente Minecraft `1.20.1` / Forge `47.4.10` + GeckoLib `4.8.4` (`labdspearqa`) | **PASS** | Exit code `0` em `68.93s`, `99` frames capturados a 20 FPS, `12/12` clipes + `17/17` fases executados, `had_exception_in_log=false`, marcador `Completed all 281 ticks cleanly` ([forge_spear_v6_contact_sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f4_forge_qa_runtime/forge_spear_v6_contact_sheet.png), [forge_latest.log](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f4_forge_qa_runtime/forge_latest.log)) |
| Regressão zero nos clipes preservados (`guard`, `combo_1`, locomoção) | **PASS** | Diferença JSON `modified=False` nos 8 clipes preservados vs `HEAD` + sheets de regcheck geradas ([sheet_spear_combo_1_thrust_regcheck.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f2_locomocao_e_regressao/sheet_spear_combo_1_thrust_regcheck.png), [sheet_spear_guard_idle_regcheck.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f2_locomocao_e_regressao/sheet_spear_guard_idle_regcheck.png)) |
| Vídeos MP4 exclusivos a 20 FPS (sem GIFs) | **PASS** | 10 MP4s do combo/regcheck + 1 MP4 do cliente Forge a 20 FPS (`h264`/`yuv420p`) em `f3_videos_20fps/` e `f4_forge_qa_runtime/` |
| Efeitos de combate de produção (dano, knockback no jogador, hitboxes reais) | **PENDENTE (fora do escopo)** | Este harness testa apenas apresentação visual isolada do dummy GeckoLib em Superflat |

---

## 3. Tabela de Durações, Métricas FK/OBB e Fases por Clipe

| Clipe (`animation.combatant.*`) | Duração (ticks / s) | Pegada travada (blk) | Slide máx. pé (blk) | Sola mín. (BB) | Ponta Y [mín, máx] (BB) | Ponta Z mín. (BB) | Distal arma vs corpo OBB (BB) | Hits OBB severos | Observação de fase |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `spear_guard_idle` *(preservado)* | 40t / 2.00s | 0.0011 | 0.0009 | -0.007 | [22.1, 24.1] | -32.2 | 999.0 | 328 | Respiração contínua, `0%` oclusão facial |
| `spear_combo_1_thrust` *(preservado)* | 16t / 0.80s | 0.0000 | 0.0063 | 0.000 | [16.1, 23.1] | -46.3 | +0.1571 | 39 | Estocada 1M com recuo 2M no fim |
| `spear_combo_2_spin_downcut` *(corrigido)* | 24t / 1.20s | 0.0057 | 0.0029 | -0.003 | [5.4, 51.2] | -40.0 | +0.9478 | 95 | 0–3 gather; 4–8 giro ~200° dir.; 9–12 retomada 2M; 13–18 downcut; 19–24 saída baixa-esq. |
| `spear_combo_3_rising_cut` *(corrigido)* | 16t / 0.80s | 0.0010 | 0.0516 | 0.000 | [5.2, 33.0] | -42.5 | +0.5800 | 284 | 0–2 carga de joelhos; 3–9 ascendente baixa-esq.->alta-dir.; 10–16 preparação p/ Ataque 4 |
| `spear_combo_4_tornado` *(corrigido)* | 26t / 1.30s | 0.0007 | 0.1493 | -0.002 | [15.4, 19.6] | -37.7 | 999.0 | 259 | 0–4 coil -30°; 5–19 cadeia quadrís->tórax->cabeça 360° + 2 passos pivô; 20–26 freio exato em 360° |
| `spear_combo_5_overhead_slam` *(corrigido)* | 28t / 1.40s | 0.0005 | 0.0387 | -0.001 | [0.5, 44.5] | -40.2 | +0.3318 | 182 | 0–5 base firme sem pulo; 6–12 elevação frontal limpa; 13–16 ápice; 17–21 golpe no chão; 22–28 guarda |
| `spear_combo_1_to_5_preview` *(corrigido)* | 120t / 6.00s | 0.0057 | 0.1493 | -0.003 | [0.5, 51.2] | -46.3 | +0.1571 | 904 | Sequência encadeada contínua 1 -> 2 -> 3 -> 4 -> 5 |
| `run_loop` *(preservado)* | 12t / 0.60s | 0.0005 | 0.3427 | 0.000 | [21.3, 25.4] | -36.5 | +2.3167 | 218 | Ciclo de corrida armado intacto |

---

## 4. Logs e Diagnóstico dos Executores Reais

- **Blockbench Desktop `5.2.2` (socket `127.0.0.1:8787`):**
  - Nota de ambiente: o proxy HTTP `call_mcp_tool` apresentou `fetch failed` nesta sessão, portanto todas as operações reais de projeto no Blockbench `5.2.2` foram executadas via socket TCP direto (`d9_rig_and_weapons.call_bb`), obtendo resposta direta do processo do Blockbench: `cubes=126`, `groups=23`, `textures=1 (64x128)`, `check_model issue_count=0`, `check_rig issue_count=0`, export `.geo.json` de `50,268 B` e reimport round-trip com `issue_count=0`.
- **Minecraft `1.20.1` / Forge `47.4.10` / GeckoLib `4.8.4` (`labdspearqa`):**
  - Compilação isolada em `labdspearqa.jar` (`67,145 B`, SHA-256 `232b71101e8d8eb596487b24011d7bb0a0ace131329a76b4e931469eec98a6d7`).
  - Execução completa sem erros em `run/spear-qa/` (`68.93s`, exit `0`), com [forge_latest.log](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f4_forge_qa_runtime/forge_latest.log) registrando apenas erro esperado de rede offline para `RealmsClient` (`Could not authorize you against Realms server`) e concluindo com `LabD Spear QA: Completed all 281 ticks cleanly. Stopping client.`.
  - [forge_spear_v6_contact_sheet.png](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f4_forge_qa_runtime/forge_spear_v6_contact_sheet.png) e [forge_spear_v6_qa_20fps.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f4_forge_qa_runtime/forge_spear_v6_qa_20fps.mp4) comprovam execução in-game de todos os 12 clipes, câmeras `front`/`profile_left`/`back`/`front_right_3_4` + `F5`, e interrupção `interrupt_mid_combo2 -> interrupt_recovery_guard`.

---

## 5. Comparação Visual Antes vs Depois e Limitações Honestas

1. **Combo 2 (`v6 anterior` -> `v6 corrigido`):** antes o cabo e a ponteira traseira cruzavam o tronco (`sp_butt_ferrule vs body_chest = -2.363 BB`, ticks 5–9) sem transferência de peso; agora a lança faz um giro curto e controlado (~200°) no flanco direito à frente da linha do peito, a mão esquerda entra progressivamente nos ticks 9–12 e o corte diagonal atravessa o alvo com flexão de joelho. **Limitação:** durante ticks 7–9 em ângulo frontal oblíquo há oclusão parcial momentânea do visor pela haste/ponta (`face_occlusion_pct = 12.0%`), porém sem penetração física na cabeça/elmo.
2. **Combo 3 (`v6 anterior` -> `v6 corrigido`):** antes o golpe ficava quase raso à esquerda; agora parte da saída baixa do Ataque 2, comprime joelhos nos ticks 0–2 e cruza diagonalmente da esquerda para a direita atravessando o poste (`tipX: -16.7 -> +15.3 BB`).
3. **Combo 4 (`v6 anterior` -> `v6 corrigido`):** mantém giro único 360° horizontal com diferenciação visível de `hips -> chest -> head` e dois passos curtos de pivô para manter centro de massa no eixo. **Limitação:** o pivô de 360° gera `slide=0.1493 blk` por rotação do pé de apoio sobre o solo em blocos discretos.
4. **Combo 5 (`v6 anterior` -> `v6 corrigido`):** antes `hand_right` afundava no tórax no ápice (`-4.72 BB`) e a ponta parava longe do chão (`tipY ~ 16 BB`); agora a elevação ocorre na frente do elmo/tórax (`minZ=-40.2 BB`), o golpe leva a ponta ao nível do chão junto à base do alvo (`tipY=0.51 BB`, `min_sole=-0.001 BB`, `grip=0.0005 blk`). **Limitação:** permanece sobreposição numérica `forearm_vs_head_torso` no avaliador OBB em razão da geometria fixa do cubo `hand_right` próxima à placa peitoral (o mesmo padrão observado em `spear_guard_idle` preservado).

---

## 6. Pendências Reais e Próximo Passo Mínimo

1. **Avaliação humana visual dos MP4s** desta rodada em [f3_videos_20fps](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f3_videos_20fps/spear_combo_1_to_5_preview.mp4) e [forge_spear_v6_qa_20fps.mp4](file:///C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack/Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix/f4_forge_qa_runtime/forge_spear_v6_qa_20fps.mp4) para homologação estética final.
2. **Integração em gameplay (fora deste ciclo):** ligar janelas reais de ataque, knockback curto do Ataque 5 e sincronização autoritativa em etapa dedicada após aprovação das animações.
