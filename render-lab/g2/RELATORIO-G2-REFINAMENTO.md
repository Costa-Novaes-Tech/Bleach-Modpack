# Relatório G2 — Refinamento de Cor e Perfis (16/11/2026)

- **Frente / Fase:** Frente G — G2 (iteração limitada de refinamento + correção pós-auditoria Codex; **G3 segue não autorizada**)
- **Worktree isolada:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab`
- **Branch / HEAD:** `antigravity/graphics-lab` (`HEAD 662239f1e08cdc7f838b32941daaa7f9d2b6687e`)
- **Escopo de alteração:** apenas `render-lab/g2/shaderpack/shaders/final.fsh`, `render-lab/g2/shaderpack/shaders/shaders.properties` e documentação/evidências de G2. Produção do Bleach Mod, Frente F e G3 intactas.

---

## 1. Mudanças Aplicadas e Hashes

Backups e diffs preservados em `render-lab/g2/backup_v1/` (`v1 -> v2`) e `render-lab/g2/backup_v2/` (`v2 -> v2.1`, `v2_to_v2_1.diff`).

| Arquivo | SHA-256 v1 | SHA-256 v2 | SHA-256 atual (v2.1) |
| --- | --- | --- | --- |
| `shaders/final.fsh` | `1E8EA1E5E7DAEBA7A12ED6875C55E23CA21514FBCCD0B7E8E591733DC7038230` | `5ce2e8921653a7d12ad8af69edb938be3b1a3f636264519fec7a9611a1cbf4f4` | `9e3a69ac95db86cc210fed8334bac294058197f1f34ec16d4475ae34630a53c9` |
| `shaders/shaders.properties` | `23DA7B69DA8981F2D8851AA40C97F3AF1721CB4984CCDA365749B24D82149B06` | `fc8ea249a3bc7fb06dafbcc4c912e5dfe0731b7dd4939074e4f079c619644ea8` | `fc8ea249a3bc7fb06dafbcc4c912e5dfe0731b7dd4939074e4f079c619644ea8` |

### Resumo Técnico das Correções
1. **Curva `toneMapWhitePreserving(lin, E)` (`final.fsh`):** Reinhard estendido normalizado pelo ponto branco `E` (`(u * (1 + 0.25u)) / (1 + u)` dividido por `whiteNorm`), domínio `u >= 0`, denominador `1 + u >= 1`, estritamente monotônico crescente por canal e `f(1.0) = 1.0`.
2. **Saturação adaptativa (*vibrance*) e *split-toning* Bleach:** `effSat = 1.0 + (S - 1.0) * (1.0 - 0.75 * chroma)` + sombras frias (`vec3(0.95, 0.98, 1.06)`) e realces marfim (`vec3(1.03, 1.01, 0.96)`).
3. **Correção pós-auditoria sobre `NaN` (`v2.1`):** removido o comentário incorreto de proteção contra `NaN` e o bloco `step + mix`; `clamp(texture2D(colortex0, texcoord).rgb, vec3(0.0), vec3(1.0))` limita a entrada normalizada ao intervalo `[0, 1]` e **não** constitui filtro de `NaN` em GLSL 1.20.
4. **Correção pós-auditoria das capturas `02_profile_MINIMUM` (`v2.1`):** adicionado `tutorialStep:none` em `options.txt` e atraso pós-comandos antes de `VK_F1`, recapturando as 3 cenas de `02_profile_MINIMUM` e `05_profile_HIGH` e confirmando visualmente ausência de HUD, mão, crosshair e toast de tutorial.

---

## 2. Validação Matemática dos Limites (`final.fsh`)

Verificado numericamente para `E ∈ {1.00, 1.04, 1.10, 1.16, 1.20}` em `sRGB_in ∈ [0.0, 0.001, 0.02, 0.18, 0.5, 0.9, 1.0]`:
- `strictly_monotonic = true` para todos os `E` testados;
- `0.0 -> 0.0` e `1.0 -> 1.0` exatos;
- `clamp` inicial restringe valores numéricos a `[0, 1]` (sem alegação de filtragem de `NaN`).

---

## 3. Matriz de Critérios (PASS / FAIL / NÃO VERIFICADO)

| Critério | Status | Evidência |
| --- | --- | --- |
| Compilação/linkagem GLSL sem erro; sem tela preta/roxa | **PASS** | 5/5 execuções `exit=0`; `0 erros GLSL` nos logs (`evidencias_v2/logs/*.latest.log`); erros de ambiente (`Embeddium-MixinTaintDetector`, `AccountProfileKeyPairManager`) mantidos separados |
| 4 perfis reconhecidos pelo Oculus (`MINIMUM`, `LIGHT`, `BALANCED`, `HIGH`) | **PASS** | Logs exibem `Profile: <NOME> (+0 options changed by user)` |
| Controle `02_profile_MINIMUM` limpo (sem HUD/toast/crosshair) | **PASS** | Recapturado e verificado visualmente nas 3 cenas (`eef4c2e8...`, `c1f445f8...`, `ee147d22...`); ROI `emerald` `0.0%` clipping |
| Cena 1 externa clara (céu, grama, folhas, madeira, pedra, branco) | **PASS com limite artístico em HIGH** | `white_concrete` com `0.0%` high clip em todos os perfis; `snow_white` em `HIGH` apresenta `37.04%` R e `36.38%` G `>= 253` (vs `0.0%` R/G em `MINIMUM` e `0.5%` B em `vanilla`/`MINIMUM`), registrado como limite artístico de `HIGH` |
| Cena 2 interna escura (sombras e meios-tons) | **PASS** | `lit_wall_left`, `midtone_center` e `shadow_right` com `0.0%` low/high clipping em todos os perfis |
| Cena 3 cores fortes + emissivos (`glowstone`, `sea_lantern`, `magma`) | **PASS** | `red_concrete` (`0.0%` low/high clip em `HIGH`), `blue_concrete`, `sea_lantern` e `glowstone` sem colapso |
| Desligar shaderpack restaura vanilla; troca de perfil sem apagar dados | **PASS** | `01_vanilla_oculus_off` (`enableShaders=false`) e troca via `BleachGraphicsLab-G2.txt` no mesmo mundo |
| Troca de perfil clicando diretamente na GUI do Oculus | **NÃO VERIFICADO** | Perfis alternados via `BleachGraphicsLab-G2.txt` (validado pelo parser do Oculus nos logs) |
| Benchmark formal de FPS/frametime | **NÃO VERIFICADO (fora de G2)** | Pertence exclusivamente à G3 (não autorizada) |

---

## 4. Limitações e Próxima Ação

- **Limitações:** testado apenas no Overworld plano em 3 cenas determinísticas; warnings padrão `Embeddium-MixinTaintDetector`, `AccountProfileKeyPairManager` (conta offline) e `Shader clouds` uniform warning continuam presentes nos logs; `yellow_concrete` mantém canal azul `<=2` por característica da textura vanilla (`16.8` em vanilla, `20.99` em `MINIMUM`), sem clipping high (`0.0%`); `snow_white` em `HIGH` atinge `>=253` em `~37%` dos pixels R/G (decisão artística em aberto para revisão).
- **Próxima ação:** aguardar nova revisão de leitura pelo Codex e decisão humana de homologação do **Gate G2**. **G3 continua não autorizada.**
