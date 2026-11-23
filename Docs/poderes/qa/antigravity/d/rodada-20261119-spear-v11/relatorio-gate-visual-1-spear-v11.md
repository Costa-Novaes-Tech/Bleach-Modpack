# Frente D — Pacote Final da Lança (`v11`) e Submissão ao Gate Visual 1

**Data:** 2026-11-19  
**Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`  
**Branch autorizada (Opção 1):** `Desenvolvimento-de-ShadersPack` (`HEAD` base `5c35a462f0e6f4b6deb07c314064896d40b00438`)  
**Cópia isolada `v11`:** `tools/models/lab/antigravity/rodada_20261119_spear_v11/` (`v3..v10` preservados intactos)

---

## 1. Resumo das Correções em `v11`

Com autorização explícita do usuário para utilizar o Blockbench e corrigir os deslizamentos confirmados na auditoria da `v10`:
1. **`spear_combo_5_overhead_slam` (`1.40 s`, `29` quadros):** substituído o arraste do pé esquerdo no solo (`y=1.5 BB` em `ticks 16..18` e `22..24`) por elevação real da passada (`+1.45 BB` na investida frontal e `+1.35 BB` no recuo + `+0.95 BB` no ajuste do pé direito), mantendo o pé de apoio plantado, a trajetória da ponta ao solo e `0` penetrações OBB (`ankle: 0.0646 -> 0.0390 blk`, `ball_center: 0.0653 -> 0.0389 blk`, **PASS** `< 0.05 blk`).
2. **`spear_combo_1_to_5_preview` (`5.80 s`, `117` quadros, retorno `5.30..5.80 s`):** substituída a interpolação direta de ângulos das pernas (que causava deslizamento do pé direito até `0.1013 blk` nos `ticks 107..115`) por passada alternada ancorada/elevada com IK de solo até a `guard0` exata (`ankle: 0.0646 -> 0.0390 blk`, `ball_center: 0.1013 -> 0.0389 blk`, **PASS** `< 0.05 blk`).
3. **Demais `13/15` clipes preservados bit-exatos da `v10`** (`guard_idle`, `combo_1..4`, `combo_2_to_4_preview`, `run_start`, `run_loop`, `run_stop`, `spear_run_chain_preview`, `jump_start`, `fall_loop`, `land`). Nota estética transparente: nos rótulos automáticos de fase da prancha `combo_5` reutilizados do script de auditoria, aparece o sufixo textual `[SLIDE]` herdado do diagnóstico da `v10`, porém os valores reais medidos em `v11` (`v11_slide_audit.json`) são `0.0390 / 0.0389 blk` (**PASS** `< 0.05 blk`).

---

## 2. Verificação Completa (`15/15` PASS em Slide & OBB + Testes de Sanidade `4/4`)

- **Preservação dos `13` clipes `v10`:** `True` (`preserved_13_v10_clips = true`).
- **Testes de sanidade (`d17_slide_audit_v10.run_sanity_tests`):** `4/4 PASS` (`planted=0.0000`, `cruise_run=0.0000 @ 2.2375 blk/s`, `swing=0.0000`, `negative_0.12_slip=0.1200`).
- **Todos os `15/15` clipes `v11` (`telemetria/v11_slide_audit.json` e `v11_obb_telemetry.json`):**
  - `all 15/15 slide < 0.05 blk`: **PASS** (máximo `0.0390 blk` pivô / `0.0389 blk` `ball_center`, `run_loop = 0.0000` pivô / `0.0017` `ball_center`, `spear_run_chain_preview = 0.0002` pivô / `0.0017` `ball_center`).
  - `all 15/15 OBB severe hits = 0`: **PASS** (`obb_collision_pass = true`).

---

## 3. Blockbench `5.2.2` Ao Vivo + Capturas Padronizadas Sem Obstrução

- **`ag_d_v11_spear.bbmodel`:** `126` cubos, `23` grupos, `check_model = 0 issues`, `check_rig = 0 issues` (`ready_to_animate = true`), `audit_complexity = "acceptable"`.
- **Exportação Bedrock nativa (`ag_d_v11_spear.export.geo.json`):** `50269` bytes (`23` bones, `126` cubos, SHA-256 `ec6ad0f2f69e7616312feb3ba41a6651cfa8c5b7bed6ba858a466f3f22dc2f3d`).
- **Round-trip (`ag_d_v11_spear.roundtrip.bbmodel`):** reimportado com `0` issues em `check_model` / `check_rig` e `15` animações preservadas.
- **Capturas sem obstrução e comparativo:** `31` pranchas multiângulo (vistas `front` capturadas no modelo limpo sem poste, `left`/`front_right`/`top` com rótulos de fase e costuras `sheet_v11_sequencia_1_a_5_contatos_e_costuras.png`), `1` comparativo `comparacao_v10_vs_v11_combo_5_left.png` e `5` vídeos MP4 contínuos a `20 FPS` com câmeras sincronizadas constantes (`f3_videos_20fps/v11_*.mp4`).

---

## 4. Forge `1.20.1 (47.4.10)` + GeckoLib `4.8.4` (*Isolated Harness ONLY*)

- **Build e execução (`-Dlabd.spearQa.version=v11`, `run/spear-qa/`):** JAR `tools/lab_d_qa/forge_spear_qa/build/labdspearqa.jar` (`380801` bytes, SHA-256 `692df9d78ba51efc3fab90ded88e858a58195b68d82b5c57245de6c51586162c`), `returncode = 0`, `56.5 s`, `129` frames capturados e `129` linhas em `forge_qa_telemetry.jsonl`, cobrindo todas as `12` animações (`Completed all 281 ticks cleanly`). No log bruto (`forge_latest.log`), ocorrem apenas avisos padrão de ambiente offline (`RealmsClient` na linha 70 e `authlib AuthenticationUnavailableException` nas linhas 103/126/191/200), sem exceções de mod ou GeckoLib.
- **Saídas separadas e sem obstrução:**
  - `f4_forge_qa_runtime/forge_v11_vistas_padronizadas_sem_obstrucao.png` (`FOV=50`, `R=3.80 m`, `0%` obstrução frontal/corrida);
  - `f4_forge_qa_runtime/forge_v11_f5_terceira_pessoa_separada.png` (vista F5 isolada em prancha própria);
  - `f4_forge_qa_runtime/forge_spear_v11_qa_20fps.mp4` (`129` quadros a `20 FPS`).
- **Limite preservado:** este teste comprova carga e reprodução dos assets `v11` no **harness isolado (`labdspearqa`)** apenas; a validação no **mod completo (`bleachmod`)** permanece **PENDENTE**.

---

## 5. Validação do Manifesto e Parada no Gate Visual 1

Todos os artefatos listados em `SHA256_MANIFEST.json` foram conferidos contra os arquivos reais em disco (`telemetria/manifest_validation.json`, `0` erros). **Execução encerrada aqui no Gate Visual 1 aguardando aprovação humana para prosseguir à Fase 2 (impacto, reação e barra de vida).**
