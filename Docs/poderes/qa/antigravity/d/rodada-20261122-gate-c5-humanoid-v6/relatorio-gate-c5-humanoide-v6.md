# Relatório Técnico — Gate C.5: Agachar Tático, Deslize Atlético na Corrida e Shunpo 4 Direções (`ag_d_gate_c5_humanoid_v6`)

- **Data:** 22/11/2026
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack` (`HEAD` base com Shunpo mergeado: `e724dd9a`)
- **Baseline preservada:** `v1`–`v5` (`99966fea`, `4c378b0b`, `66672850`, `fdd426a4`, `9edbf288`) e `bleachmod` 100% intactos.
- **Ambiente real executado:** Minecraft `1.20.1`, Forge `47.4.10`, GeckoLib `4.8.4`, Java `17`, resolução `1280x720`, perfil descartável `run/gate-c5-humanoid-qa/`.

---

## 1. O que foi produzido no Gate C.5 (`ag_d_gate_c5_humanoid_v6`)

- **Gerador e assets:** `tools/lab_d_qa/d26_gate_c5_humanoid_v6.py` -> `tools/models/lab/antigravity/rodada_20261122_gate_c5_humanoid_v6/ag_d_gate_c5_humanoid_v6.{geo.json,bbmodel,animation.json,png}`.
- **Rig base enxuto preservado:** `20` bones, `23` cubos, silhueta A-Stance `-5%`, `uv_oob = 0`, `uv_zone_overlaps = 0`, **`39` clipes totais** (`+13` novos) com `0` joelhos invertidos e `0` cotovelos para trás.
- **Métricas FK 3D verificadas antes do Forge:**
  - Altura do pivô da cabeça (`head_pivot_y_px`): `idle = 24.02 px`, `crouch_idle = 21.61 px` (`-2.41 px`), `shunpo_launch = 20.05 px` (`-3.97 px`), `slide_loop = 14.93 px` (`-9.09 px`, perfil ultrabaixo de deslize!).
  - Folga de solo no corpo inteiro inferior (`hips`, pernas, pés, mãos): `min_body_y_px = 0.000 px` em `crouch_idle` e `slide_loop` (zero penetração no piso).
  - Velocidade de passo da caminhada agachada sincronizada por FK: `crouch_walk_fk_speed = 0.0309` blk/t.

### 1.1 Novos Clipes (13)

| Pacote | Clipes (`animation.humanoid.*`) | Duração | Função |
| :--- | :--- | :---: | :--- |
| **Agachar Tático** | `crouch_enter`, `crouch_idle`, `crouch_walk`, `crouch_exit` | `0.22s`, `2.00s`, `0.95s`, `0.22s` | Postura baixa alerta assimétrica estilo Shinigami + caminhada furtiva sincronizada por FK (`0.0309` blk/t) |
| **Deslize na Corrida** | `slide_start`, `slide_loop`, `slide_exit_crouch`, `slide_exit_run` | `0.20s`, `0.40s`, `0.28s`, `0.28s` | Entrada explosiva vinda de `run_loop`, deslize baixo (`head_y=14.9 px`, perna frontal estendida, traseira dobrada, mão de equilíbrio perto do solo) e duas saídas limpas (agachado ou corrida) |
| **Shunpo (4 Direções)** | `shunpo_launch`, `shunpo_arrive_fwd`, `shunpo_arrive_back`, `shunpo_arrive_left`, `shunpo_arrive_right` | `0.15s`, `0.35s` (×4) | Sincronizado às 3 fases reais de `8` ticks de `ShunpoVisuals.java`: impulso na origem (`0–1.5t`), sumiço + `10` tiras P&B (`1.5–4.5t`) e freio/chegada direcional (`4.5–8.0t+`) |

---

## 2. Execução, Vídeos e Pranchas Multiframe (`24/24` painéis verificados)

- **Comando executado:** `python -u tools/lab_d_qa/d26_run_gate_c5_forge_qa.py` (`exit 0`, duração Forge: `195.46s`).
- **Harness:** `HumanoidGateC5QaHarness.java` (`-Dlabd.humanoidQa.gateC5=true`, velocidade nativa `0.25x`, warmup `35` ticks, `4` threads PNG não-daemon, renderização real das `10` tiras verticais P&B de `ShunpoVisuals` em `RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS`).
- **Resultados medidos:**
  - Vídeo `0.25x`: [`gate_c5_humanoid_v6_in_game_slow_025x.mp4`](gate_c5_humanoid_v6_in_game_slow_025x.mp4) — `992` frames, `20 FPS`, `49.60s`, `10.875.035 B`.
  - Vídeo `1.0x`: [`gate_c5_humanoid_v6_in_game_realtime_1x.mp4`](gate_c5_humanoid_v6_in_game_realtime_1x.mp4) — `236` frames, `20 FPS`, `11.80s`, `4.645.097 B`.
  - Telemetria: `1.000` linhas em [`telemetria_gate_c5.jsonl`](telemetria_gate_c5.jsonl); todos os `15` clipes exercitados confirmados, `48` frames de vanish exatos (`12` por direção × `4` direções).
  - Erros inesperados em [`forge_latest.log`](forge_latest.log): `0`.

| Capítulo | Escopo | Início (`0.25x`) | Duração (`0.25x`) | Clipe individual |
| :--- | :--- | :---: | :---: | :--- |
| `01_agachar_tatico_v6` | `crouch_enter`, `crouch_idle` (Frente/3-4/Perfil), `crouch_walk` (FK `0.0309`), `crouch_exit` | `00:00` | `15.20s` | `clipes_individuais/01_agachar_tatico_v6_025x.mp4` |
| `02_deslizar_corrida_v6` | `run` $\to$ `slide_start` $\to$ `slide_loop` (desaceleração) $\to$ saída para `crouch_idle` e saída para `run_loop` | `00:15` | `20.80s` | `clipes_individuais/02_deslizar_corrida_v6_025x.mp4` |
| `03_shunpo_4_direcoes_v6` | Shunpo Frente, Trás, Esquerda e Direita com `10` tiras P&B reais e vanish sincronizado aos `8` ticks | `00:36` | `13.60s` | `clipes_individuais/03_shunpo_4_direcoes_v6_025x.mp4` |

### Pranchas Multiframe (`24/24` painéis inspecionados visualmente)
- [`prancha_01_agachar_tatico.png`](prancha_01_agachar_tatico.png) — Entrada, Agachar Parado (Frente/3-4/Perfil), Caminhada Agachada (3/4 e Perfil) e Levantar.
- [`prancha_02_deslizar_na_corrida.png`](prancha_02_deslizar_na_corrida.png) — Corrida $\to$ Entrada do Slide $\to$ Deslize Baixo (Perfil e 3/4 sem clipping no piso) $\to$ Saída para Agachar e Saída de volta à Corrida.
- [`prancha_03_shunpo_4_direcoes_tiras_pb.png`](prancha_03_shunpo_4_direcoes_tiras_pb.png) — Impulso na origem $\to$ Vanish com tiras P&B simultâneas origem/destino $\to$ Chegadas/Freios em Frente, Trás, Esquerda e Direita + Retorno Elástico.

---

## 3. Limitações e Próximos Passos

- **Laboratório isolado (`labdspearqa`):** conforme decidido nesta etapa, o código produtivo do `bleachmod` (física/hitbox do Slide, input correr+agachar e integração da pose articulada no jogador real) **não** foi alterado ainda.
- **Gate aguardando revisão humana:** **Gate C.5 (`v6`, `39` clipes completos)** pronto para revisão antes de avançarmos para o **Gate D (reintegração armada da lança sobre este rig `v6`)** ou para a integração da mecânica de Slide no `bleachmod`.
