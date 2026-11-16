# Auditoria e Reclassificação — Ciclo 4 (`rodada-20261110-1920-1ab97b2b`)

Data da auditoria: 2026-11-11  
Checkout / branch: `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack` (`antigravity_lab_qa_modpack`)

## Motivo da reclassificação

Os arquivos, projetos `.fx`/`.fxproj`, contact sheets e vídeos deste diretório (`rodada-20261110-1920-1ab97b2b`) foram **preservados integralmente**, mas sua classificação técnica foi corrigida após auditoria direta do código-fonte em `tools/visual_lab/`:

1. **`tools/visual_lab/run_photon_fx_visual_qa.py`**
   - Renderiza frames sintéticos em Python (`PIL.Image` / `ImageDraw`) e codifica vídeo com `imageio_ffmpeg` (`1280x720@20fps`), **não** capturas do framebuffer real do cliente Minecraft/Forge.
   - Grava valores fixos/sintéticos em `telemetry/f1_visual_execution_summary.json` (ex.: `"memory_rss_mb": 762.1`) e declara sinteticamente `"gate_status": "GATE F1 FECHADO..."`.
2. **`tools/visual_lab/run_photon_effect_benchmark.py`**
   - Lança o cliente Minecraft apenas até o menu principal por `duration_seconds=50` sem carregamento de mundo ou disparo de FX, com `cpu_samples = []`, gravando `photon_benchmark_telemetry.json`.

## Classificação corrigida

- **Classificação deste diretório (`rodada-20261110-1920-1ab97b2b`)**: **PASS apenas do harness demonstrativo (`PIL`/FFmpeg) e telemetria de menu isolada**, **NÃO** evidência de playback visual no Forge/Photon nem de fechamento do gate F1.
- **Evidência real que substitui/fecha o Gate F1**:
  - `Docs/poderes/qa/antigravity/f/rodada-20261110-2105-b19edbe8/f1_remediation_h2/` (captura direta do framebuffer `HWND` no Forge `1.20.1-47.4.10` + `Photon 1.1.17` + `LDLib 1.0.42`, `clear client cache fx: 1`, `process_metrics.csv` real com 75 amostras e `/debug` tick profiling `70.73 s / 1415 ticks / 20.01 TPS`).
- **Consolidação final da Frente F**:
  - `Docs/poderes/qa/antigravity/f/rodada-20261110-2105-b19edbe8/relatorio-final-frente-f.md`
