# Relatório G3 — Correção de Semântica (`ticktime`) e Bloqueio por Instrumentação

- **Data:** 16/11/2026
- **Frente / Fase:** Frente G — G3 (Benchmark e linha de base; **G4–G8 NÃO AUTORIZADAS**)
- **Status:** **`G3 BLOQUEADA POR INSTRUMENTAÇÃO`** (aguardando nova autorização para instrumento válido de frame-time renderizado)
- **Worktree isolada:** `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab`
- **Branch / HEAD:** `antigravity/graphics-lab` (`HEAD 662239f1e08cdc7f838b32941daaa7f9d2b6687e`, tracking `origin/Feature-Poderes-bankais`)
- **Git status:** apenas `?? render-lab/` (nenhum arquivo de produção do Bleach Mod, Frente F ou shader G2 alterado)
- **Preservação histórica:** `RELATORIO-G3.v1.bak.md` e `RELATORIO-G3.diff` em `render-lab/g3/backup_script/`; `METRICAS-G3.csv`, `run_g3_bench.py`, os `48` ZIPs de profiling, os `4` logs e as `16` capturas em `render-lab/g3/` foram integralmente preservados sem sobrescrita.

---

## 1. Preservação das Ressalvas P2 da G2 (Homologada em 16/11/2026)

1. No perfil `HIGH` do shaderpack G2, a ROI `snow_white` apresentou clipping de `37,04%` no canal R e `36,38%` no canal G em pixels `>= 253`.
2. O diff/backup anterior de `run_g2_refinement.py` não foi preservado (nenhum diff inexistente foi reconstruído). Backups e diffs desta fase estão em `render-lab/g3/backup_script/`.

---

## 2. Correção da Rodada Histórica (`client/metrics/ticking.csv`)

A auditoria independente do Codex (`Frente G — G3 — Auditoria Codex da linha de base`) identificou que `run_g3_bench.py` tratou a coluna `ticktime` de `client/metrics/ticking.csv` (gerado pelo `F3+L`) como duração de frame renderizado. Conforme a documentação da Mojang sobre o `F3+L`, o profiler coleta métricas que incluem duração de ticks (`@tick,ticktime`), **não** timestamps de `SwapBuffers` / apresentação de frame.

Isso também explica a inconsistência observada com `options.txt` (`maxFps:260`): mesmo com limite de `260 FPS`, a coluna `ticktime` registrou médias equivalentes a `> 1.000` amostras/s em `01_vanilla_oculus_off` (`0.73 ms` de mediana em `B_floresta_noite`), confirmando que `ticktime` não mede o pacing de frames apresentados ao jogador.

### Afirmações da v1 explicitamente marcadas como `NÃO VERIFICADAS`
Por dependerem da conversão inválida de `ticktime`, permanecem **`NÃO VERIFICADAS`** (não comprovadas por esta rodada):
- FPS médio real apresentado ao jogador;
- frametime de renderização (`p50 / p95 / p99`);
- quantidade de frames renderizados;
- stutter de renderização;
- custo gráfico marginal de `G2 LIGHT` (`< 0,25 ms` na v1);
- classificação `CPU-bound` vs `GPU-bound` (inclusive por uso de CPU agregado dividido pelos `12` núcleos lógicos);
- proposta de orçamento de `7,5–8,5 ms` para efeitos futuros (`G4+`).

### Dados históricos preservados como métricas secundárias de tick, heap e processo

| Perfil | Cenário | `client_tick_samples` (média/rep) | `ticktime_p50` (ms) | `ticktime_p95` (ms) | `ticktime_p99` (ms) | `ticktime_max` (ms) | `ticktime_deviation_count` (soma 3 reps) | `jvm_heap_mean_mib` | `proc_cpu_pct` (12 cores) | `proc_ws_mib` |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `01_vanilla_oculus_off` | `A_vila_dia` | `~7478` | `1.24` | `3.03` | `4.59` | `22.24` | `704` | `750.5` | `22.3%` | `2130.7` |
| `01_vanilla_oculus_off` | `B_floresta_noite` | `~10960` | `0.73` | `1.96` | `2.86` | `12.36` | `1526` | `777.7` | `18.6%` | `2119.7` |
| `01_vanilla_oculus_off` | `D_combate_comum` | `~8090` | `1.06` | `2.35` | `3.31` | `15.45` | `481` | `741.2` | `17.8%` | `2136.3` |
| `01_vanilla_oculus_off` | `C_agua_chuva` | `~6171` | `1.40` | `2.91` | `4.16` | `13.67` | `273` | `779.9` | `17.3%` | `2141.8` |
| `02_complementary_potato` | `A_vila_dia` | `~1591` | `5.42` | `13.44` | `15.85` | `29.10` | `880` | `1018.7` | `15.2%` | `2907.2` |
| `02_complementary_potato` | `B_floresta_noite` | `~1683` | `5.15` | `13.34` | `14.99` | `19.93` | `657` | `1037.3` | `8.0%` | `2937.6` |
| `02_complementary_potato` | `D_combate_comum` | `~1494` | `5.78` | `14.31` | `16.87` | `30.36` | `312` | `1014.9` | `10.4%` | `2946.7` |
| `02_complementary_potato` | `C_agua_chuva` | `~1449` | `5.83` | `15.30` | `18.04` | `32.83` | `514` | `1253.2` | `10.5%` | `2954.3` |
| `03_g2_minimum` | `A_vila_dia` | `~5034` | `1.85` | `3.17` | `4.26` | `24.23` | `68` | `1078.4` | `21.4%` | `2811.9` |
| `03_g2_minimum` | `B_floresta_noite` | `~5422` | `1.74` | `2.84` | `3.78` | `15.39` | `80` | `989.5` | `16.1%` | `2805.3` |
| `03_g2_minimum` | `D_combate_comum` | `~4584` | `2.10` | `3.05` | `3.80` | `20.07` | `9` | `1020.3` | `15.9%` | `2823.1` |
| `03_g2_minimum` | `C_agua_chuva` | `~4165` | `2.20` | `4.00` | `4.89` | `16.49` | `24` | `1045.5` | `16.1%` | `2839.1` |
| `04_g2_light` | `A_vila_dia` | `~5255` | `1.80` | `3.01` | `4.18` | `30.76` | `158` | `1308.3` | `20.9%` | `3227.3` |
| `04_g2_light` | `B_floresta_noite` | `~5522` | `1.71` | `2.87` | `3.61` | `31.93` | `136` | `1411.9` | `15.8%` | `3228.4` |
| `04_g2_light` | `D_combate_comum` | `~4514` | `2.11` | `3.19` | `3.96` | `19.38` | `6` | `1394.5` | `16.1%` | `3216.4` |
| `04_g2_light` | `C_agua_chuva` | `~3804` | `2.42` | `4.52` | `5.92` | `19.82` | `27` | `1451.2` | `16.3%` | `3245.1` |

*Nota:* Esses valores são mantidos estritamente como linha de base secundária de `ticktime`, heap JVM, memória de processo (`WorkingSet`) e CPU agregada do processo (sem comprovar pacing de renderização). As `16` capturas pareadas permanecem apenas como referência visual das cenas.

---

## 3. Inventário de Instrumentação (Etapa 2 — Sem Instalar Ferramentas)

| Ferramenta / Fonte | Estado no Host | Dado / Semântica | Motivo de Bloqueio / Limite |
| --- | --- | --- | --- |
| `PresentMon` | Ausente (`where.exe`: não encontrado) | Frame-time `SwapBuffers` / `Present` (ETW) | Não instalado no sistema |
| `wpr` / `logman` (`Microsoft-Windows-DxgKrnl`) | Instalado (`System32`), **bloqueado** | Eventos ETW de apresentação DXGI/DxgKrnl | `Acesso negado. Tente executar este comando como administrador.` |
| `typeperf` (`GPU Engine` / `GPU Process Memory`) | Instalado (`System32`), **bloqueado** | Utilização 3D e VRAM por PID | Exige grupo `Usuários de Log de Desempenho` ou janela privilegiada |
| `Intel Graphics Software & Drivers` (`Program Files`) | Apenas painel/uninstaller | Sem CLI de logging de frametime | Não exporta séries temporais de frame-time |
| `Minecraft F3+L` (`client/metrics/ticking.csv`, `gpu.csv`) | Nativo (já executado) | `ticktime` (ns) + GL timer `%` | Não mede frame renderizado/apresentado nem substitui frametime |
| `Minecraft F3 HUD` | Nativo | Leitura visual pontual de `fps` | Proibido pelo protocolo como substituto de série temporal de frametime |
| `Win32 GetProcessTimes` / `GetProcessMemoryInfo` | Nativo (sem elevação) | CPU% total (12 cores) e RAM Working Set / Private (MiB) a `1 Hz` | Mede apenas processo OS, não frametime nem GPU/VRAM |

**Conclusão da Etapa 2:** Não há fonte válida, já instalada e acessível sem elevação neste host que meça duração real de frame renderizado (`SwapBuffers` / `Present`) ou FPS apresentado ao jogador. Portanto, **nenhuma nova rodada foi executada** e a fase encerra como **`G3 BLOQUEADA POR INSTRUMENTAÇÃO`**.

---

## 4. Opções Concretas para Nova Autorização

Para desbloquear a medição válida de frame-time renderizado e FPS real na G3, solicita-se autorização humana para **uma** das opções abaixo:
1. **Autorizar instalação do `PresentMon` (Intel, CLI oficial)** no laboratório Windows (ou adicionar o usuário atual ao grupo `Usuários de Log de Desempenho` para `logman`/`wpr`/`typeperf` com `Microsoft-Windows-DxgKrnl`), permitindo capturar `msBetweenPresents` / `msBetweenDisplayChange` por `60 s` reais sem alterar o Minecraft.
2. **Ou autorizar um mod/agente leve de telemetria de frame no perfil isolado `build/g3-profile/`** (ex.: `Spark` com profiler de frame/tick ou um pequeno agente/mixin de laboratório que registre apenas `System.nanoTime()` no `RenderSystem.flipFrame` em CSV por janela de `60 s`, sem alterar shaders ou gameplay).

---

## 5. Hashes SHA-256 Relevantes

- `render-lab/g3/METRICAS-G3.csv` (preservado intacto): `3044a517ee89f7e16272aea7c68087bcb337a297fe8b780d75abb857c5ee46e6`
- `render-lab/g3/run_g3_bench.py`: `12bfb5a042f6f036e305a6773780042795186a44291d05cb70c96e9d07896b53`
- `render-lab/g3/backup_script/RELATORIO-G3.v1.bak.md`: preservado antes desta atualização.
- **Cenário E (Bankai Yamamoto):** `NÃO TESTADO` (requer modpack completo incompatível com o perfil isolado de shaders).
- **Próximo passo:** aguardar revisão central do Codex sobre esta correção e decisão humana sobre qual instrumento autorizar para reexecutar a G3. **G4–G8 seguem não autorizadas.**
