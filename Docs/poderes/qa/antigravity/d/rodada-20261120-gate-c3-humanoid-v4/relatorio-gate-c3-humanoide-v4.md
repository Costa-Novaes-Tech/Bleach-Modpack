# Relatório Técnico — Gate C.3: Revisão Crítica de Defeitos do Gate C.2 e Reconstrução Completa (`ag_d_gate_c3_humanoid_v4`)

- **Data:** 20/11/2026
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack`
- **Baseline preservada:** `v3`–`v11`, `Gate A` (`89dc735a`), `v11 Slow-Mo` (`bba8163b`), `Gate B v1` (`99966fea`), `Gate C.1 v2` (`4c378b0b`), `Gate C.2 v3` (`66672850`) — todos intactos.
- **Ambiente real executado:** Minecraft `1.20.1`, Forge `47.4.10`, GeckoLib `4.8.4`, Java `17`, resolução `1280x720`, perfil descartável `run/gate-c3-humanoid-qa/`.

---

## 1. Auditoria Crítica do Gate C.2 (`v3`) — O que estava defeituoso/reprovado

A inspeção de faixas de `6` quadros consecutivos por clipe nos vídeos reais do Gate C.2 (`v3`) revelou **6 defeitos críticos** que não apareciam em frames isolados:

| Item / Clipe no `v3` | Diagnóstico crítico observado no vídeo real | Status no `v3` |
| :--- | :--- | :---: |
| **`humanoid_eat`** | Maçã parada ao lado da bochecha direita em vez de ir ao centro da boca (`X=0`), sem ciclo claro de subida $\to$ mordida $\to$ descida. | **Reprovado** |
| **`humanoid_drink_potion`** | Gargalo do frasco entrava alto próximo ao olho/bochecha direita, sem inclinação real até os lábios nem retorno à mão. | **Reprovado** |
| **`humanoid_punch_mine` (mão nua)** | Entidade a apenas `0.5` bloco do tronco fazia peito/rosto atravessarem o `OAK_LOG`, com deslocamento mínimo de braço e sem cadência de soco. | **Reprovado** |
| **`humanoid_punch_mine` (picareta)** | Reutilizava o clipe de soco em vez de ter identidade própria; a picareta desaparecia dentro da madeira sem movimento de mineração vertical. | **Reprovado** |
| **`humanoid_basic_sword_swing`** | Preparação cruzava a testa/rosto pela esquerda e finalização caía sobre o abdômen. | **Reprovado** |
| **`humanoid_basic_trident`** | Cabo atravessava pescoço/ombro na carga; guarda reutilizava pose da espada e cortava a perna. | **Reprovado** |
| **`humanoid_interact`** | Alcance limpo sobre baú, bancada e porta. | **Aprovado (preservado)** |
| **Silhueta A-Stance** | Aprovada no geral, com pedido humano de reduzir o espaçamento dos braços em ~`5%`. | **Ajuste fino (-5%)** |

---

## 2. O que foi reconstruído no Gate C.3 (`ag_d_gate_c3_humanoid_v4`)

- **Gerador e assets:** `tools/lab_d_qa/d24_gate_c3_humanoid_v4.py` -> `tools/models/lab/antigravity/rodada_20261120_gate_c3_humanoid_v4/ag_d_gate_c3_humanoid_v4.{geo.json,bbmodel,animation.json,png}`.
- **Orçamento e auditoria geométrica:** `20` bones, `23` cubos, `uv_oob = 0`, `uv_zone_overlaps = 0` (`2.142` texels), **`23` clipes totais** com `0` joelhos invertidos e `0` cotovelos para trás.
- **Refinamentos e reconstruções verificadas por FK 3D + Forge real:**
  1. **Silhueta A-Stance v4 (`-5%` espaçamento nos braços):** pivôs de ombro de `±6.40` -> `±6.15` e abdução em `idle` de `±16.5°` -> `±12.5° Z`.
  2. **`humanoid_eat` (`1.40s`):** ciclo completo (`hold_item` $\to$ subida ao centro da boca $\to$ `2` mordidas articuladas com FK validado em `socket_gl = [+0.77, 23.77, -8.03]` levando a maçã exatamente aos lábios $\to$ retorno limpo).
  3. **`humanoid_drink_potion` (`1.60s`):** ciclo completo (`hold_item` $\to$ elevação do frasco ao centro da boca `socket_gl = [+1.09, 25.44, -5.88]` $\to$ cabeça inclinada para trás `-24°` + `2` goles inclinando o gargalo diretamente nos lábios $\to$ retorno limpo com frasco na vertical).
  4. **`humanoid_punch_bare` (`0.70s`):** identidade própria de soco/coleta alternado **1-2 (direito + esquerdo)** com guarda de boxe, torção de tronco e transferência de peso, testado em alcance real de `1.05` bloco do `OAK_LOG` (`0%` clipping de peito/rosto).
  5. **`humanoid_mine_pickaxe` (`0.75s`):** identidade própria de mineração **overhead** (`socket_gl` sobe a `Y = 32.14 px` acima da cabeça e desce em arco vertical pesado golpeando o centro do bloco `IRON_ORE` em `1.15` bloco de alcance, com rebote nítido).
  6. **`humanoid_chop_axe` (`0.70s`):** identidade própria de **corte pesado lateral-diagonal com machado (`IRON_AXE`)** contra `OAK_LOG` (preparação lateral ampla fora do ombro $\to$ golpe diagonal cruzado $\to$ follow-through).
  7. **`humanoid_interact` (`0.45s`):** preservada exatamente como aprovada (Baú / Bancada / Porta).
  8. **`humanoid_basic_sword_idle` (`1.80s`) + `humanoid_basic_sword_swing` (`0.55s`):** guarda básica aberta pela direita (sem cruzar o abdômen) e corte diagonal amplo partindo do ombro direito externo (sem cruzar o rosto) até o acabamento baixo à esquerda.
  9. **`humanoid_basic_trident_idle` (`1.80s`) + `humanoid_basic_trident_throw` (`1.00s`):** guarda dedicada de arma de haste (haste `100%` fora do quadril/perna) + carga de arremesso com ombro aberto (`socket_gl.x = +6.08 px`, `0` clipping com cabeça/pescoço, pontas para frente `fwd_z = -0.93`) $\to$ lançamento horizontal de dardo.

---

## 3. Execução, Vídeos e Pranchas Multiframe (32 painéis verificados)

- **Comando executado:** `python -u tools/lab_d_qa/d24_run_gate_c3_forge_qa.py` (`exit 0`, duração Forge: `104.65s`).
- **Harness:** `HumanoidGateC3QaHarness.java` (`-Dlabd.humanoidQa.gateC3=true`, `0.25x`, warmup `35` ticks, gaps de `10` ticks entre capítulos para zero vazamento de pose/item, `4` threads PNG não-daemon).
- **Resultados medidos:**
  - Vídeo `0.25x`: [`gate_c3_humanoid_v4_in_game_slow_025x.mp4`](gate_c3_humanoid_v4_in_game_slow_025x.mp4) — `1.304` frames, `20 FPS`, `65.20s`, `5.645.184 B`.
  - Vídeo `1.0x`: [`gate_c3_humanoid_v4_in_game_realtime_1x.mp4`](gate_c3_humanoid_v4_in_game_realtime_1x.mp4) — `310` frames, `20 FPS`, `15.50s`, `2.858.571 B`.
  - Telemetria: `1.360` linhas em [`telemetria_gate_c3.jsonl`](telemetria_gate_c3.jsonl); todos os `12` clipes previstos e `7` estados de item (`empty`, `apple`, `potion`, `pickaxe`, `axe`, `iron_sword`, `trident`) confirmados.
  - Erros inesperados em [`forge_latest.log`](forge_latest.log): `0`.

| Capítulo | Escopo | Início (`0.25x`) | Duração (`0.25x`) | Clipe individual |
| :--- | :--- | :---: | :---: | :--- |
| `01_silhueta_v4` | Silhueta A-Stance `-5%` (Frente, 3/4, Costas) | `00:00` | `6.00s` | `clipes_individuais/01_silhueta_v4_025x.mp4` |
| `02_comer_e_beber_v4` | `eat` (`APPLE`) e `drink_potion` (`POTION`) — 3/4 e Perfil | `00:06` | `24.80s` | `clipes_individuais/02_comer_e_beber_v4_025x.mp4` |
| `03_socar_ferramentas_interagir` | `punch_bare` (1-2), `mine_pickaxe` (`IRON_ORE`), `chop_axe` (`OAK_LOG`), `interact` | `00:30` | `16.80s` | `clipes_individuais/03_socar_ferramentas_interagir_025x.mp4` |
| `04_combate_basico_v4` | `basic_sword_idle/swing` (`IRON_SWORD`), `basic_trident_idle/throw` (`TRIDENT`) | `00:47` | `17.60s` | `clipes_individuais/04_combate_basico_v4_025x.mp4` |

### Pranchas Multiframe (`32/32` painéis inspecionados visualmente)
- [`prancha_01_silhueta_comer_beber.png`](prancha_01_silhueta_comer_beber.png) — Silhueta `-5%` + sequência de subida, mordida/gole na boca e retorno para `Comer Maçã` e `Beber Poção`.
- [`prancha_02_socar_picareta_machado_interagir.png`](prancha_02_socar_picareta_machado_interagir.png) — Sequência de `Socar 1-2` (D/E), `Picareta Overhead` (`IRON_ORE`), `Machado` (`OAK_LOG`) e `Interagir` (aprovada).
- [`prancha_03_combate_basico_espada_tridente.png`](prancha_03_combate_basico_espada_tridente.png) — Sequência de `Espada Básica` (Guarda $\to$ Preparação Direita $\to$ Corte) e `Tridente` (Guarda Dedicada $\to$ Carga Externa $\to$ Arremesso).

---

## 4. Limitações e Pontos Honestos em Aberto

- **Sprites 2D vanilla em ângulo de perfil/3-4:** itens planos do Minecraft (`item/generated`, como `APPLE` e `POTION`) têm espessura de `1 px`; em certos ângulos 3/4 o sprite aparece mais fino de quina (comportamento nativo do modelo vanilla, totalmente legível em perfil e 3/4 aberto).
- **Ferramentas ainda não cobertas individualmente:** Pá (`shovel`) e Enxada (`hoe`) podem reutilizar/derivar de `mine_pickaxe` ou ganhar variação própria se desejado posteriormente; Arco/Besta e Escudo ficam fora do escopo atual.
- **Harness isolado (`labdspearqa`):** não altera `bleachmod`, primeira pessoa, partículas de comida/quebra ou física real de gameplay.
- **Gate aguardando revisão humana:** **Gate C.3 (`v4`) pronto para aprovação humana** antes de avançarmos para o **Gate D (reintegração armada da lança sobre o rig `v4`)**.
