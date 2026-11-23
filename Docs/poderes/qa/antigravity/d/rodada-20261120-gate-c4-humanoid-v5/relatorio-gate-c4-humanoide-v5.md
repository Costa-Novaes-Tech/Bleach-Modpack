# Relatório Técnico — Gate C.4: Item na Boca (Comer/Beber), Boxeador Esq-Dir, Pá/Enxada e Combo 2 Golpes de Espada (`ag_d_gate_c4_humanoid_v5`)

- **Data:** 20/11/2026
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack`
- **Baseline preservada:** `v3`–`v11`, `Gate A` (`89dc735a`), `Gate B v1` (`99966fea`), `Gate C.1 v2` (`4c378b0b`), `Gate C.2 v3` (`66672850`), `Gate C.3 v4` (`fdd426a4`) — todos intactos.
- **Ambiente real executado:** Minecraft `1.20.1`, Forge `47.4.10`, GeckoLib `4.8.4`, Java `17`, resolução `1280x720`, perfil descartável `run/gate-c4-humanoid-qa/`.

---

## 1. O que foi produzido no Gate C.4 (`ag_d_gate_c4_humanoid_v5`)

- **Gerador e assets:** `tools/lab_d_qa/d25_gate_c4_humanoid_v5.py` -> `tools/models/lab/antigravity/rodada_20261120_gate_c4_humanoid_v5/ag_d_gate_c4_humanoid_v5.{geo.json,bbmodel,animation.json,png}`.
- **Rig base preservado:** `20` bones, `23` cubos, silhueta A-Stance `-5%` aprovada no `v4`, `uv_oob = 0`, `uv_zone_overlaps = 0`, **`26` clipes totais** (`0` joelhos invertidos, `0` cotovelos para trás).
- **Melhorias implementadas e verificadas por FK 3D + Forge real:**
  1. **`humanoid_eat` (`1.40s`) & `humanoid_drink_potion` (`1.60s`) — Correção pela ponta/ícone real do item:**
     - Em `HumanoidDummyRenderer.java`, aplicada rotação `Axis.YP.rotationDegrees(35.0f)` para alimentos (`stack.isEdible()`, ex: `APPLE`) e `POTION` (`+18° XP` + `+35° YP`), mantendo o ícone cheio e legível tanto em 3/4 quanto em perfil (fim do efeito "fino de quina").
     - Na animação, a **mão** fica abaixo do queixo (`Y ≈ 21.5–22.4 px`) enquanto o **próprio ícone da maçã** (`[+0.52, 24.70, -9.15]`) e o **gargalo da poção** (inclinado a `43°` para trás, `[+0.3, 25.4, -4.1]`) vão diretamente aos lábios, retornando limpos à sustentação vertical.
  2. **`humanoid_punch_bare` (`0.72s`) — Boxeador Esquerda-Direita na altura dos ombros:**
     - Guarda alta junto ao queixo/mandíbula com ambos os punhos.
     - **Jab Esquerdo** (`hand_l_gl = [+1.41, 24.86, -15.31]`) seguido de **Direto Direito** (`hand_r_gl = [-1.33, 26.44, -15.21]`) na altura dos ombros/queixo, com forte rotação de ombros/tronco (`±40°` total), transferência de peso para frente e pivô no calcanhar traseiro.
  3. **`humanoid_dig_shovel` (`0.85s`) — Identidade única de Pá (`IRON_SHOVEL`):**
     - Fincada para frente/baixo no bloco de grama/terra (`GRASS_BLOCK`/`DIRT`) $\to$ escavação e erguida lateral ampla para a direita arremessando terra para o lado (sem encostar na cabeça/cabelo) $\to$ retorno limpo.
  4. **`humanoid_till_hoe` (`0.65s`) — Identidade única de Enxada (`IRON_HOE`):**
     - Elevação média olhando para o solo $\to$ batida na terra (`FARMLAND`/`DIRT`) $\to$ **puxada característica (`rake-pull`)** com flexão profunda do cotovelo (`-74°`) trazendo o solo em direção aos pés $\to$ retorno.
  5. **`humanoid_basic_sword_swing` (`0.48s`) + `humanoid_basic_sword_swing_2` (`0.54s`) — Combo de 2 movimentos da Espada Básica:**
     - **Golpe 1:** guarda aberta $\to$ preparação alta direita $\to$ corte diagonal até finalização baixa à esquerda.
     - **Contra-Golpe 2 (retorno):** parte exatamente do fim do Golpe 1 (sem costura), executa corte de revés ascendente (esquerda-baixa $\to$ centro $\to$ direita-alta) e assenta naturalmente de volta na **`basic_sword_idle`**!

---

## 2. Execução, Vídeos e Pranchas Multiframe (`28/28` painéis verificados)

- **Comando executado:** `python -u tools/lab_d_qa/d25_run_gate_c4_forge_qa.py` (`exit 0`, duração Forge: `90.54s`).
- **Harness:** `HumanoidGateC4QaHarness.java` (`-Dlabd.humanoidQa.gateC4=true`, velocidade nativa `0.25x`, warmup `35` ticks, gaps de `10` ticks, `4` threads PNG não-daemon).
- **Resultados medidos:**
  - Vídeo `0.25x`: [`gate_c4_humanoid_v5_in_game_slow_025x.mp4`](gate_c4_humanoid_v5_in_game_slow_025x.mp4) — `1.014` frames, `20 FPS`, `50.70s`, `4.530.415 B`.
  - Vídeo `1.0x`: [`gate_c4_humanoid_v5_in_game_realtime_1x.mp4`](gate_c4_humanoid_v5_in_game_realtime_1x.mp4) — `238` frames, `20 FPS`, `11.90s`, `2.171.719 B`.
  - Telemetria: `1.050` linhas em [`telemetria_gate_c4.jsonl`](telemetria_gate_c4.jsonl); todos os `10` clipes previstos e `6` itens (`empty`, `apple`, `potion`, `shovel`, `hoe`, `iron_sword`) confirmados.
  - Erros inesperados em [`forge_latest.log`](forge_latest.log): `0`.

| Capítulo | Escopo | Início (`0.25x`) | Duração (`0.25x`) | Clipe individual |
| :--- | :--- | :---: | :---: | :--- |
| `01_comer_beber_v5` | `eat` (`APPLE`) e `drink_potion` (`POTION` `43°` na boca) — 3/4 e Perfil | `00:00` | `24.80s` | `clipes_individuais/01_comer_beber_v5_025x.mp4` |
| `02_socar_boxeador_v5` | Boxeador Esq-Dir altura ombro (`punch_bare`) vs `OAK_LOG` e 3/4 | `00:24` | `8.00s` | `clipes_individuais/02_socar_boxeador_v5_025x.mp4` |
| `03_pa_e_enxada_v5` | `dig_shovel` (`IRON_SHOVEL` vs `GRASS_BLOCK`) e `till_hoe` (`IRON_HOE` vs `FARMLAND`) | `00:32` | `8.60s` | `clipes_individuais/03_pa_e_enxada_v5_025x.mp4` |
| `04_espada_combo_2_golpes_v5` | Encadeamento contínuo `basic_sword_swing` $\to$ `basic_sword_swing_2` $\to$ guarda (3/4 e Perfil) | `00:41` | `9.30s` | `clipes_individuais/04_espada_combo_2_golpes_v5_025x.mp4` |

### Pranchas Multiframe (`28/28` painéis verificados visualmente)
- [`prancha_01_comer_e_beber_item_na_boca.png`](prancha_01_comer_e_beber_item_na_boca.png) — Maçã inteira na boca (3/4 e Perfil) e Poção inclinada ~`43°` despejando direto na boca (3/4 e Perfil).
- [`prancha_02_boxe_pa_enxada.png`](prancha_02_boxe_pa_enxada.png) — Boxeador Jab Esquerdo + Direto Direito na altura do ombro + Pá (fincada $\to$ escavar/arremessar) + Enxada (elevação $\to$ batida $\to$ puxada).
- [`prancha_03_espada_combo_2_golpes.png`](prancha_03_espada_combo_2_golpes.png) — Espada Básica Combo 1-2 contínuo (Corte 1 Dir $\to$ Esq + Contra-Golpe 2 Esq $\to$ Dir $\to$ volta à guarda).

---

## 3. Limitações e Próximo Gate

- **Fora deste gate:** arco/besta/escudo (podem entrar depois), primeira pessoa e integração no código produtivo de `bleachmod`.
- **Gate aguardando revisão humana:** **Gate C.4 (`v5`, biblioteca completa de `26` clipes)** pronto para sua revisão final antes de avançarmos para o **Gate D (reintegração armada da lança sobre este rig humanoide `v5`)**.
