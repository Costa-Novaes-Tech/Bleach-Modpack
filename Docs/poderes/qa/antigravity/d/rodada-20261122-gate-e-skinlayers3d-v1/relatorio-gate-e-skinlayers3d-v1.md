# Relatório Técnico — Gate E: Protótipo Skin Layers 3D Opt-In + Silhuetas Classic (4px) e Slim (3px) (`ag_d_gate_e_skinlayers3d_v1`)

- **Data:** 22/11/2026
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack` (`HEAD` anterior: `676e9678`)
- **Preservação:** `v1`–`v7`, `Gate D v1/v2` e `bleachmod` (incluindo `bleachmod:shinigami_yari`) intactos.
- **Ambiente real executado:** Minecraft `1.20.1`, Forge `47.4.10`, GeckoLib `4.8.4`, Java `17`, resolução `1280x720`, perfis descartáveis `run/gate-e-classic-qa/` e `run/gate-e-slim-qa/`.

---

## 1. Arquitetura Opt-In (`ArticulatedSkinLayers3DLayer.java`)

- **Por que camada nativa articulada + opt-in:** o mod externo `skinlayers3d-forge-1.11.4-mc1.20.1.jar` gera malhas 3D apenas para o `PlayerModel` vanilla rígido (6 ossos, sem cotovelo/joelho/coluna) e aborta em `forgeclientuserdev` por `NativeImageMixin` (`f_84964_` ausente na refmap).
- **Solução implementada no Gate E:**
  - `ArticulatedSkinLayers3DLayer` (`tools/lab_d_qa/forge_spear_qa/src/com/labd/spearqa/ArticulatedSkinLayers3DLayer.java`):
    - **Zero dependência de compile-time** em `skinlayers3d` (100% seguro quando o mod está ausente).
    - Lê qualquer textura padrão `64×64` de skin Minecraft (Classic `4 px` ou Slim `3 px`), faz cache único em memória e extruda pixels opacos da camada overlay em **voxels 3D reais (`0.45 px` de espessura)** segmentados por bone articulado:
      - `head` → `Hat (32,0)`;
      - `chest` + `spine` → `Jacket (16,32)` dividido na linha média da coluna;
      - `arm_upper/lower_{right,left}` → `Sleeves (40,32 / 48,48)` divididos no cotovelo (`4 px` Classic ou `3 px` Slim);
      - `leg_upper/lower_{right,left}` → `Pants (0,32 / 0,48)` divididos no joelho.
    - **Toggles granulares por peça** (`ENABLE_HEAD`, `ENABLE_TORSO`, `ENABLE_ARMS`, `ENABLE_LEGS`) e **auto-ocultação automática** de qualquer peça coberta por armadura vanilla equipada (`0` z-fighting).
    - Re-bind obrigatório de `bufferSource.getBuffer(renderType)` ao fim de `renderForBone` (padrão GeckoLib `4.8.4`).
  - **Silhueta Slim (`3 px`):** `ag_d_gate_e_humanoid_slim_v1.geo.json` (`20` bones / `23` cubos, braços `3.0 px`, pivôs `±5.65`) compartilhando `100%` dos **`40` clipes `v7`** sem retrabalho de animação.

---

## 2. Matriz Validada em Forge (`12/12` painéis revisados, `0` erros de log)

- **Comando executado:** `python tools/lab_d_qa/d30_run_gate_e_forge_qa.py` (`exit 0`).
- **Vídeos capturados:**
  - Slow-mo `0.25x`: [`gate_e_skinlayers3d_v1_in_game_slow_025x.mp4`](gate_e_skinlayers3d_v1_in_game_slow_025x.mp4) — `420` frames, `20 FPS`, `21.00s`, `4.314.974 B`.
  - Tempo real `1.0x`: [`gate_e_skinlayers3d_v1_in_game_realtime_1x.mp4`](gate_e_skinlayers3d_v1_in_game_realtime_1x.mp4) — `106` frames, `20 FPS`, `5.30s`, `1.923.857 B`.
- **Logs:** `0` erros inesperados em [`forge_classic_latest.log`](forge_classic_latest.log) e [`forge_slim_latest.log`](forge_slim_latest.log).

### Pranchas Multiframe (`12/12` painéis verificados visualmente)
- [`prancha_01_skin3d_classic_matriz.png`](prancha_01_skin3d_classic_matriz.png) — Matriz completa **Classic `4 px`**: `OFF` (base `v7`), `ON Completo` (Frente, 3/4, Costas com Haori 3D), `Corrida` (dobras em cotovelos/joelhos/coluna), `Espada em Combate`, `Parcial` (só Cabeça+Torso) e `ON + Armadura de Ferro` (`0` z-fighting).
- [`prancha_02_skin3d_slim_3px.png`](prancha_02_skin3d_slim_3px.png) — Silhueta **Slim `3 px`** com Skin Layers 3D ON (Frente, 3/4, Costas e Corrida) compartilhando os `40` clipes `v7`.

---

## 3. Limitações Honestas e Próximo Passo

- **Ambiente `userdev` vs produção SRG:** a camada `ArticulatedSkinLayers3DLayer` funciona nativamente em qualquer cliente Forge `1.20.1` (com ou sem o mod externo `skinlayers3d`); a detecção automática via `ModList.get().isLoaded("skinlayers3d")` em cliente SRG de produção com o JAR `skinlayers3d-forge-1.11.4-mc1.20.1.jar` instalado deverá ser conferida no primeiro smoke test fora do `userdev`.
- **Marco completo do Piloto do Jogador (Gates A → E concluídos):** após sua aprovação e commit do Gate E, estamos prontos para a fase de integração no render do jogador do `bleachmod` e expansão da biblioteca para NPCs e Hollows.
