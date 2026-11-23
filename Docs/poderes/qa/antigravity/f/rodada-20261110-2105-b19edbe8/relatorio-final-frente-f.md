# Relatório Final Consolidado — Frente Antigravity F (F1, F2, F3 e Auditoria Ciclo 4)

**Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`  
**Branch:** `antigravity_lab_qa_modpack`  
**Consolidação:** 2026-11-16

---

## 1. Reclassificação do Ciclo 4 (Não Destrutiva)

- **Artefatos preservados:** `Docs/poderes/qa/antigravity/f/rodada-20261110-1920-1ab97b2b/` (vídeos, contact sheets, JSONs e relatório anterior mantidos intactos).
- **Nota formal adicionada:** [`AUDITORIA_RECLASSIFICACAO_CICLO4.md`](../rodada-20261110-1920-1ab97b2b/AUDITORIA_RECLASSIFICACAO_CICLO4.md).
- **Correção:** `tools/visual_lab/run_photon_fx_visual_qa.py` renderiza frames sintéticos via `PIL.Image`/`ImageDraw` + `imageio_ffmpeg` com `memory_rss_mb: 762.1` fixo, e `tools/visual_lab/run_photon_effect_benchmark.py` executa apenas o menu do cliente por `50 s` (`cpu_samples = []`). Portanto, o Ciclo 4 é classificado como **PASS apenas do harness demonstrativo / menu isolado**, substituído para fechamento do Gate F1 por `f1_remediation_h2`.

---

## 2. Fase F1 — Forge 1.20.1 + Photon 1.1.17 + LDLib 1.0.42 (FECHADO)

- **Evidência real:** `Docs/poderes/qa/antigravity/f/rodada-20261110-2105-b19edbe8/f1_remediation_h2/`
- **Runtime:** Forge `1.20.1-47.4.10`, Photon `1.1.17`, LDLib `1.0.42`.
- **Comprovações observadas:**
  - Capturas diretas do framebuffer (`01`, `05`, `09`, `15`, `16`, `18`): baseline `41 fps / 9 ms ticks` (`15 sky, 0 block`), rastro `sword_trail` em projétil Snowball (`05`), anéis `projectile_impact` (`09`), `transformation_aura` F3 `71 fps / 4 ms ticks` (`15`), cleanup limpo (`16`), e abertura do editor `/photon_editor` (`18`).
  - Reload real em log: `clear client cache fx: 1`.
  - `/debug` tick profiling: `Stopped tick profiling after 70.73 seconds and 1415 ticks (20.01 ticks per second)`.
  - `process_metrics.csv`: `75` amostras em `75.44 s`, Working Set médio `1965.34 MB` (pico `2029.56 MB`), Private Bytes médio `2508.57 MB` (pico `2547.43 MB`), CPU média `17.19%` (máx `40.97%`).

---

## 3. Fase F2 — Photon 2 `2.2.11` no Runtime Oficial NeoForge 1.21.1 (CONCLUÍDO EM LABORATÓRIO ISOLADO)

- **Escopo estrito:** Válido **apenas** para **MC 1.21.1 + NeoForge 21.1.265 + LDLib2 2.2.46.a** (`build/visual-lab/profiles/photon2`, `build/m2`). **Não** comprova compatibilidade com Forge 1.20.1 nem autoriza promoção a produção.
- **Iterações preservadas:**
  1. **H1 (`f2_full` / [`h1_failure_summary.json`](f2_full/h1_failure_summary.json)):** Controles baseline (`00`, `167 039 B`) e `glowstone` vanilla (`02`, `521 758 B`, F3 `Client Light: 8 (0 sky, 8 block)`) funcionaram, mas os 8 `.fx` falharam ao carregar com `NoSuchElementException` em `ReadOnlyManagedRef.writePersisted:211` porque `EmissionSetting.bursts` (`@ReadOnlyManaged`) exigia `{uid: IntTag, payload: ListTag}` em vez de `TAG_LIST` puro.
  2. **H2 (`f2_remediation_h2`):** Corrigido o wrapper `@ReadOnlyManaged` em `tools/visual_lab/generate_photon2_effects.py`, regenerados os 8 `.fx`/`.fxproj` com round-trip, e validados `11/11` checks (`all_checks_passed: true`, `0` erros de carga, redução de vazamento `0.9989`, `3x30s OFF` `1.47%` CPU / `1453.74 MB` WS vs `3x~41s ON` `1.76%` CPU / `1484.24 MB` WS).
  3. **Reteste H2 em novo ID (`rodada-20261116-0945-f2h2reteste/f2_retest_h2`):** Reexecutado integralmente em [`relatorio-reteste-f2-h2.md`](../rodada-20261116-0945-f2h2reteste/relatorio-reteste-f2-h2.md) com `exit 0`, `11/11` checks aprovados, `0` erros de carga nos 8 `.fx`, `Client Light: 0 (0 sky, 0 block)` no F3 sob luz ativa, redução de vazamento atrás da parede de `99.89%` (`14.335 -> 6.165`, baseline `6.156`), `/debug` `20.01 TPS` OFF / `20.00 TPS` ON, `process_metrics.csv` (`1.40%` OFF -> `1.90%` ON CPU; `1996.69 -> 2010.35 MB` WS) e F3 `29–30 fps` (`vsync`) com `GPU: 4–17%` OFF -> `6–29%` ON.

---

## 4. Fase F3 — Locomotion (`v0.1.12-playtesting`, Benchmark Documental)

- **Licença e limite:** `All Rights Reserved` (`Trainguy9512/locomotion`), playtest para MC 1.21.11 Fabric/NeoForge sem backport planejado para 1.20.1/1.21.1. Nenhum binário foi baixado, extraído ou portado.
- **Critérios transferíveis para D:** Máquina de estados de 9 fases/categorias (`idle`, `walk`, `run/sprint`, `start/stop`, `jump`, `fall`, `land`, `mineração/uso de ferramenta`, `ataque/recuperação`), verificação de defeitos mensuráveis (`foot sliding`, `root drift`, `overshoot`, `pop`, `hand grip`, `clipping`) e protocolo de transição bidirecional e interrupções em câmera/cena fixas.
