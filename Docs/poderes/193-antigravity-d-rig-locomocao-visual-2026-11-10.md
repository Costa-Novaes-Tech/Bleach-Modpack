# 193 — Antigravity D: Rig 3D, Locomoção Biomecânica, Overlays por Arma e Renders Blockbench (10/11/2026)

- **Data:** 10 de Novembro de 2026
- **Frente:** Antigravity D (Laboratório de Modelos 3D, Rigging e QA Visual)
- **Branch / Base:** `antigravity_lab_qa_modpack` (partindo de `b19edbe897d5a88a665c9ce30870258eb51bbcf1`)
- **Relatório Completo:** `Docs/poderes/qa/antigravity/d/rodada-20261110-2115-rig-locomocao-visual/relatorio-frente-d-rig-locomocao-visual.md`
- **Manifesto SHA-256:** `Docs/poderes/qa/antigravity/d/rodada-20261110-2115-rig-locomocao-visual/manifesto-sha256.json`
- **Assets de Laboratório:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design/tools/models/lab/antigravity/rodada_20261110_2115/`

---

## Síntese da Entrega

1. **Superação integral do baseline `b19edbe8` reprovado:** substituição dos renders stick-figure por modelos 3D texturizados renderizados diretamente no **Blockbench Desktop 5.2.2** com 4 armas distintas (`longsword`, `spear`, `kanabo`, `offhand` com espada curta + talismã luminoso) e conjunto unificado de troca (`swap`).
2. **Validação Estrutural D0 (`f0_rig_modelos/d0_validation_summary.json`):** `socket_weapon_left` aninhado em `hand_left` em `groups` e `outliner`; `check_model=0`, `check_rig=0` e round-trip `.geo.json` (`28.484–30.661 B`) **APROVADO** nas 4 variantes principais. Na variante unificada `ag_d_v3_swap`, 10 alertas estáticos no repouso decorrem da superposição inicial das 5 armas alternáveis antes da animação ocultar as inativas via `scale=[0,0,0]` (`step`).
3. **Biblioteca D1–D4 & Telemetria FK (`telemetria/rig_exact_kinematics_telemetry.json`):**
   - **35 / 35 clipes APROVADOS**: `idle_*` (3,0s / 60 ticks fechados), `run_start` (0,30s), `run_loop` (0,60s @ `2.126–2.127 blocos/s`), `run_stop` (0,40s), `jump_start` (0,35s), `fall_loop` (0,60s aéreo), `land` (0,35s), `combo_*` (4,50s) e `weapon_swap_{idle,run,recovery}`.
   - **`foot_sliding_max_blocks`:** `0.0000`–`0.0137 blocos` (meta `< 0.05`).
   - **`hand_socket_drift_max_blocks`:** `0.0000`–`0.0187 blocos` (meta `< 0.02`).
   - **Raiz, tronco e braços isolados:** `root_drift_max_blocks = 0.0` em todos os clipes; `chest_rx = [-10.0°, +3.9°]`, `chest_ry = [-6.5°, +6.5°]` nos `run_loop`s; `clavicle_activity_span_deg = 4.78–8.29°` em `run_loop` (`28.42°` máximo em `weapon_swap_run`); em `offhand/run_loop`, cotovelo direito `68.0–96.0°` e esquerdo `54.2–61.8°` (nas 2H: direito `41.0–63.9°` e esquerdo IK `6.0–59.2°`).
   - **Fechamento de loop:** `0.00000 blocos` / `0.0000°` nos ciclos fechados; zero inversão articular; zero penetração no solo.
4. **Provas Visuais Reais do Blockbench:** 18 folhas de contato multi-ângulo (`contact_sheets/`), 20 vídeos MP4 contínuos a **20 FPS** (`videos_20fps/` + `videos_manifest.json` — quadros fonte `960x380` codificados em fluxo `960x384` `h264`/`yuv420p` por alinhamento de macrobloco `8`), comparação lado a lado (`comparacao_baseline_b19edbe8/side_by_side_vs_rejected_b19edbe8.png`) e **85 arquivos** conferidos em `manifesto-sha256.json`.
5. **Pendências fora do escopo desta rodada:** Runtime Minecraft 1.20.1 / Forge, integração em produção e suíte Frente F permanecem inalterados e não executados.
