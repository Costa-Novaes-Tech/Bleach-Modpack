# Bateria Completa G3 — PresentMon 2.6.0 (`g3_full_20261117_205330`)

- **Combinações agregadas:** `16` (`16` repetições principais de `60 s` em ordem balanceada `R1/R2/R3` + `2` pré-voo de `10 s`).
- **Cenário D (`D_combate_comum`):** `16` entidades `NoAI` + `6` fogueiras (`minecraft:campfire[lit=true]`) emitindo partículas contínuas durante toda a janela de `60 s`.
- **Cenário E (Bankai Yamamoto):** `NÃO TESTADO` (requer modpack completo incompatível com o perfil isolado de shaders).
- **Semântica:** `MsBetweenPresents` = intervalo entre chamadas `Present` (`Composed: Copy with GPU GDI` / `Other`); `MsGPUTime` = tempo de GPU reportado pelo PresentMon (não é frametime total); `present_rate_hz` (`1000/mean`) é taxa de `Present`s, **não** FPS exibido em tela. Não declaramos `CPU-bound`/`GPU-bound` sem telemetria adicional de clock/fila.

## Tabela por Perfil e Cenário

| Perfil | Cenário | Reps | `MsBetweenPresents` p50 ± DP (ms) | Deriva R1→R3 (ms) | p95 (ms) | p99 (ms) | `MsGPUTime` p50 (ms) | `MsGPUTime` p95 (ms) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `01_vanilla_oculus_off` | `A_vila_dia` | 1 | `1.567 ± 0.0` | `None` | `3.544` | `5.323` | `1.508` | `3.389` |
| `01_vanilla_oculus_off` | `B_floresta_noite` | 1 | `1.479 ± 0.0` | `None` | `3.015` | `4.104` | `1.371` | `2.751` |
| `01_vanilla_oculus_off` | `C_agua_chuva` | 1 | `2.365 ± 0.0` | `None` | `5.172` | `6.169` | `2.328` | `5.104` |
| `01_vanilla_oculus_off` | `D_combate_comum` | 1 | `1.972 ± 0.0` | `None` | `3.895` | `5.183` | `1.956` | `3.896` |
| `02_complementary_potato` | `A_vila_dia` | 1 | `7.925 ± 0.0` | `None` | `13.852` | `16.237` | `8.28` | `9.718` |
| `02_complementary_potato` | `B_floresta_noite` | 1 | `7.719 ± 0.0` | `None` | `13.822` | `16.863` | `7.995` | `9.589` |
| `02_complementary_potato` | `C_agua_chuva` | 1 | `7.908 ± 0.0` | `None` | `16.235` | `20.265` | `8.677` | `10.283` |
| `02_complementary_potato` | `D_combate_comum` | 1 | `8.036 ± 0.0` | `None` | `14.983` | `19.039` | `8.536` | `10.114` |
| `03_g2_minimum` | `A_vila_dia` | 1 | `2.36 ± 0.0` | `None` | `4.227` | `5.474` | `2.295` | `3.95` |
| `03_g2_minimum` | `B_floresta_noite` | 1 | `2.41 ± 0.0` | `None` | `4.423` | `5.92` | `2.316` | `4.158` |
| `03_g2_minimum` | `C_agua_chuva` | 1 | `3.192 ± 0.0` | `None` | `6.466` | `9.395` | `3.2` | `6.462` |
| `03_g2_minimum` | `D_combate_comum` | 1 | `3.017 ± 0.0` | `None` | `5.216` | `6.919` | `2.989` | `5.219` |
| `04_g2_light` | `A_vila_dia` | 1 | `2.412 ± 0.0` | `None` | `4.413` | `5.676` | `2.357` | `3.917` |
| `04_g2_light` | `B_floresta_noite` | 1 | `2.343 ± 0.0` | `None` | `4.316` | `5.639` | `2.277` | `3.74` |
| `04_g2_light` | `C_agua_chuva` | 1 | `3.17 ± 0.0` | `None` | `6.324` | `8.351` | `3.161` | `6.326` |
| `04_g2_light` | `D_combate_comum` | 1 | `2.757 ± 0.0` | `None` | `4.75` | `6.051` | `2.717` | `4.683` |

## Custo Marginal e Limitações de Dispersão

- `A_vila_dia`: pipeline Oculus (`03_g2_minimum - 01_vanilla_oculus_off`) = `0.793 ms`; G2 LIGHT (`04_g2_light - 03_g2_minimum`) = `0.052 ms` (*Comparar delta marginal contra desvio-padrao entre rodadas (pres_p50_std_ms) e deriva R1->R3.*).
- `B_floresta_noite`: pipeline Oculus (`03_g2_minimum - 01_vanilla_oculus_off`) = `0.931 ms`; G2 LIGHT (`04_g2_light - 03_g2_minimum`) = `-0.067 ms` (*Comparar delta marginal contra desvio-padrao entre rodadas (pres_p50_std_ms) e deriva R1->R3.*).
- `C_agua_chuva`: pipeline Oculus (`03_g2_minimum - 01_vanilla_oculus_off`) = `0.827 ms`; G2 LIGHT (`04_g2_light - 03_g2_minimum`) = `-0.022 ms` (*Comparar delta marginal contra desvio-padrao entre rodadas (pres_p50_std_ms) e deriva R1->R3.*).
- `D_combate_comum`: pipeline Oculus (`03_g2_minimum - 01_vanilla_oculus_off`) = `1.045 ms`; G2 LIGHT (`04_g2_light - 03_g2_minimum`) = `-0.26 ms` (*Comparar delta marginal contra desvio-padrao entre rodadas (pres_p50_std_ms) e deriva R1->R3.*).
