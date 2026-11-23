# Frente D — Estado Atual (Pós-Gate B v1), Revisão de Melhorias e Plano do Gate C

- **Data:** 20/11/2026
- **Worktree:** `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`
- **Branch autorizada:** `Desenvolvimento-de-ShadersPack`
- **Preservação:** artefatos `v3`–`v11`, `kit-codex-*` e `tools/lab_d_qa/forge_spear_qa/classes/` mantidos intactos; sem push, merge, rebase ou alteração de produção (`bleachmod`).

---

## 1. Estágio Atual Alcançado (Linha do Tempo Verificada)

| Etapa | Commit local | Status | Evidência principal |
|---|---|---|---|
| **Baseline Lança `v11` (histórico)** | `848790bb` | Preservado | `Docs/poderes/qa/antigravity/d/rodada-20261119-spear-v11/relatorio-gate-visual-1-spear-v11.md` |
| **Gate A — Baseline e Diagnóstico de Desempenho** | `89dc735a` | **CONCLUÍDO** | `Docs/poderes/qa/antigravity/d/rodada-20261119-gate-a-perf-baseline/relatorio-gate-a-baseline-desempenho.md` (`80/80` hashes OK) |
| **Captura Lenta `0.25x` da `v11` + Autópsia Crítica** | `bba8163b` | **CONCLUÍDO** | `Docs/poderes/qa/antigravity/d/rodada-20261120-spear-v11-slow-video/v11_in_game_slow_025x_completo.mp4` (`14/14` hashes OK; revelou inversão `X/Y/posX` no GeckoLib `4.8.4` e falhas do modelo robótico de `126` cubos) |
| **Gate B v1 — Calibração GeckoLib + Novo Humanoide + Locomoção Desarmada** | `99966fea` | **APROVADO / BASE ATUAL** | `Docs/poderes/qa/antigravity/d/rodada-20261120-gate-b-humanoid-v1/relatorio-gate-b-humanoide-v1.md` (`13/13` hashes OK, `0` erros de log, vídeos `0.25x` e `1.0x` + pranchas close-up) |
| **Gate C — Salto, Queda, Pouso, Água e Parede** | — | **PRÓXIMO GATE** | Planejado abaixo (aguardando alinhamento dos ajustes) |
| **Gate D — Reintegração da Lança (Eixos Corrigidos + 2 Mãos Reais)** | — | Pendente (pós-Gate C) | Reconstruir empunhadura com `socket_weapon_right` animado e mão esquerda acoplada em jogo |
| **Gate E — Protótipo Skin Layers 3D (Ambiente SRG + Opt-in por Peça)** | — | Pendente (pós-Gate D) | Validar `skinlayers3d` em ambiente compatível com SRG (`NativeImageMixin` falhou `3/3` em `userdev`) |

### Conquistas consolidadas até o Gate B v1

1. **Matemática GeckoLib `4.8.4` corrigida e provada em jogo:** `d21_gecko_math_and_humanoid_rig.py` alinha 1:1 com `BakedAnimationsAdapter` (`-rotX`, `-rotY`, `+rotZ`) e `RenderUtils` (`-posX`), provado visualmente em Forge real na `prancha_01` (`tronco +X`, `joelho +X`, `cotovelo -X`, `abdução Z dir +Z / esq -Z`).
2. **Novo modelo humanoide voxel (`ag_d_gate_b_humanoid_v1`):** proporção Minecraft fiel (`32.3 px` / `~2.0` blocos), visual Shinigami/Shihakusho (`64x64`), **`20` bones / `23` cubos** (`5.5x` mais leve que os `126` cubos da `v11`), sem vãos neutros e com cotovelos/joelhos selados.
3. **Locomoção desarmada natural em jogo (`0.25x` + `1.0x`):** `humanoid_idle`, `humanoid_walk_loop`, `humanoid_run_start`, `humanoid_run_loop`, `humanoid_run_stop` com balanço alternado dos braços, inclinação frontal e chute traseiro anatômico.
4. **Skills da Frente D atualizadas:** `.agents/skills/bleach-design-lab/SKILL.md` e `.agents/skills/bleach-model-pipeline/SKILL.md` incorporaram todas as regras de eixos, orçamento geométrico, asserções anatômicas e captura assíncrona em Forge.

---

## 2. Revisão: O Que Melhorar no Rig / Locomoção Antes ou Junto do Gate C

Itens concretos identificados na revisão crítica do Gate B v1 (nenhum é bloqueador, mas elevam o acabamento para padrão de produção):

1. **Acabamento da gola traseira (textura/UV — esforço mínimo):**
   - Na vista `Costas` (`tk 104`), ainda aparece uma fileira fina (~`1 px`) tom de pele logo abaixo da faixa branca traseira da gola (`head_base`/`collar_trim`). Escurecer a face inferior/traseira correspondente fecha 100% a nuca na vista F5 traseira.
2. **Sincronia fina pé–solo e ritmo da caminhada/corrida (polimento de peso):**
   - Medir e ajustar a velocidade horizontal exata de deslocamento no harness (`walk` `0.105` -> testar passo-por-bloco exato contra a geometria das pernas) para minimizar qualquer micro-deslizamento na fase de apoio de `walk_loop` e `run_loop`.
   - Dar leve acentuação de **heel-strike -> pé plano -> toe-off** nos tornozelos (`foot_right`/`foot_left`) e micro-balanço vertical de ombros/cabeça na caminhada.
3. **Round-trip Blockbench do novo modelo humanoide:**
   - Abrir `ag_d_gate_b_humanoid_v1.bbmodel` no Blockbench (instância Antigravity) para validar `check_model` / `check_rig` / export nativo no editor, preservando compatibilidade direta com artistas humanos.
4. **Detalhes opcionais de silhueta (sem inflar cubos base):**
   - Manter o corpo base enxuto (`23` cubos) e preparar pontos limpos de acoplamento para futuras peças opt-in do criador de aparência (cabelos, barbas, acessórios, haori/capa) já pensando no Gate E.

---

## 3. Escopo e Critérios Verificáveis do Próximo Gate — Gate C

**Objetivo do Gate C:** expandir a biblioteca desarmada do humanoide `ag_d_gate_b_humanoid_v1` para estados aéreos, aquáticos e de contato físico com ambiente no cliente Forge `1.20.1` real.

### 3.1 Clipes e cenários planejados para o Gate C

1. **Salto, Queda e Aterrissagem (`jump_start`, `fall_loop`, `land`):**
   - `humanoid_jump_start` (`~0.35 s`): agachamento curto de impulso (antecipação com joelhos para trás `+X` e braços recuando) seguido de extensão explosiva para cima com um joelho puxado à frente e braços erguidos.
   - `humanoid_fall_loop` (`~0.60 s` loop): postura aérea equilibrada — leve inclinação frontal (nunca deitado para trás!), pernas levemente flexionadas em prontidão para pouso e braços abertos em equilíbrio (`dir +Z / esq -Z`, cotovelos `-X`).
   - `humanoid_land` (`~0.35–0.40 s`): absorção real de impacto no contato (quadril desce `2–3 px`, joelhos flexionam `+45°..+55°`, tronco absorve para frente e recupera limpo para `humanoid_idle` ou `walk`/`run`).
2. **Água (`swim_idle` / flutuação + `swim_loop`):**
   - `humanoid_water_tread` (`~1.20 s` loop): flutuação vertical na água (movimento suave de pernas e braços mantendo cabeça acima da superfície).
   - `humanoid_swim_loop` (`~0.80 s` loop): nado horizontal (pitch frontal limpo do corpo na água, braçadas alternadas com cotovelos dobrando corretamente e batida contínua de pernas, sem clipping severo na superfície).
   - Validado em **tanque real de blocos de `WATER`** no mundo descartável Forge `1.20.1`.
3. **Colisão Visual contra Parede (`wall_contact` / corrida contra obstáculo):**
   - Cenário real com **parede sólida de blocos (`STONE_BRICKS`)** na frente do personagem em Forge `1.20.1`.
   - Verificar em `Perfil Esquerdo` e `3/4 Frontal` se cabeça, tronco, mãos, pés ou cabelos atravessam a parede durante `idle`, `walk`, `run` empurrando parede e `jump` próximo à parede, adicionando estado/ajuste de freada ou contenção se houver invasão visual.

### 3.2 Critérios de aceitação do Gate C (PASS/FAIL obrigatórios)

- **Asserções anatômicas:** `0` joelhos invertidos (`leg_lower.x >= 0°`), `0` cotovelos para trás (`arm_lower.x <= 0°`), `0` quedas inclinadas para trás.
- **Transições:** continuidade limpa `idle -> jump_start -> fall_loop -> land -> idle` e entrada/saída de água sem snap abrupto.
- **Evidência real em Forge `1.20.1`:** vídeo `0.25x` completo + vídeo `1.0x` em tempo real + pranchas close-up de corpo inteiro (aéreo, tanque d'água e parede) + `0` erros de log + manifesto SHA-256 `100%` válido.
- **Parada obrigatória no Gate C:** revisão humana dos vídeos e pranchas antes de avançar ao **Gate D** (lança reconstruída sobre o novo rig).
