# Registro de Melhorias Futuras — Shaders, Desempenho e Áudio das Bankais (2026-11-24)

**Branch:** `Feature-Poderes-bankais`  
**Contexto:** Pausa após homologação manual bem-sucedida do Passo 3 (Shaderpack `BleachPrototype-G2.5` G3-Proto v7 otimizado + Photon 1 + lançador CMD sem BOM + limpeza de disco Nível 1 `+35,87 GB`) para apresentação do projeto ao professor.

---

## 1. Correções e Melhorias Futuras Registradas (Pós-Apresentação)

### A. Áudio da Ryūjin Jakka — Música da Bankai
- **Sintoma observado em playtest manual (24/11/2026):** visual da Ryūjin voltou ao esperado (labaredas v16, caveira/fumaça v21, Photon 1), porém a **música da Bankai ainda apresenta um pequeno bug/falha de áudio** durante a invocação.
- **Pontos de investigação futura:**
  - `src/main/java/com/bleachmod/client/cinematic/RyujinBankaiAudio.java` (envelope de ganho/ducking, transição entre `ryujin_entrance_score` e efeitos `ryujin_v15_*`, supressão da música vanilla e comportamento de `AbstractTickableSoundInstance`).
  - Conferir integridade, duração e sobreposição entre `RyujinAudio15Local.zip` e `RyujinAudio15HeavyMusicLocal.zip`.

### B. Benihime — Dessincronização da Fala do Nome da Bankai com o Áudio
- **Sintoma observado em playtest manual (24/11/2026):** o áudio e a música da Benihime voltaram a tocar corretamente, porém há **dessincronização entre a fala do nome da Bankai (*Kannonbiraki Benihime Aratame*) e o áudio/timing da invocação**.
- **Pontos de investigação futura:**
  - `src/main/java/com/bleachmod/client/cinematic/BenihimeEntranceAudio.java` (`state.combined`, escolha entre `benihime_invocation_mix.ogg` vs `benihime_entrance.ogg` + stems `benihime_voice_bankai.ogg` / `benihime_voice_name.ogg`).
  - `src/main/java/com/bleachmod/common/visual/BenihimeAudioTimeline.java` e legendas/cues em `BenihimeEntranceClient.java` para alinhar exatamente o timestamp da fala gravada com o texto e o climax visual da cena.

### C. Desempenho Geral (Mod + Minecraft)
- **Objetivo futuro:** além das otimizações já aplicadas no shaderpack G3-Proto v7 (`ULTRA-LEVE` sem shadow pass, `LIGHT` 512px, `BALANCED`, `HIGH`), investigar otimizações mais profundas de desempenho tanto no **Bleach Mod** quanto no **próprio cliente Minecraft**:
  - Profiling de frame time (CPU/GPU) nas entidades, partículas, renderizadores customizados das Bankais e HUD.
  - Menu próprio / integração de presets gráficos adaptativos para diferentes níveis de hardware (iGPU vs GPU dedicada).
  - Revisão de mods/configurações de desempenho compatíveis com Forge 1.20.1 + Embeddium + Oculus + Photon 1 (ex.: culling de entidades/partículas, alocação de memória, chunk meshing).

---

## 2. Sequência de Retomada Planejada
1. **Passo 4:** Integrar humanoide articulado `v7` + animações no `PlayerRenderer` e atualizar o kit/protótipo da Ryūjin sobre ele.
2. **Passo 5 / Refinamento:** Tratar os itens de áudio da Ryūjin e Benihime e iniciar a frente de otimização geral de desempenho (mod + Minecraft).
3. **Limpeza de disco Nível 2 (após passos 4 e 5):** Revisar/fazer backup dos `.bbmodel`/docs leves de `Bleach-Modpack-design` e avaliar remoção das worktrees restantes (`Bleach-Modpack-design` e `Bleach-Modpack-teste-mods`).
