# Bateria Completa G3 — PresentMon 2.6.0 (`g3_resume_20261117_220924`)

- **Combinações agregadas:** `16` (`32` repetições principais de `60 s` em ordem balanceada `R1/R2/R3` + `2` pré-voo de `10 s`).
- **Cenário D (`D_combate_comum`):** `16` entidades `NoAI` + `6` fogueiras (`minecraft:campfire[lit=true]`) emitindo partículas contínuas durante toda a janela de `60 s`.
- **Cenário E (Bankai Yamamoto):** `NÃO TESTADO` (requer modpack completo incompatível com o perfil isolado de shaders).
- **Semântica:** `MsBetweenPresents` = intervalo entre chamadas `Present` (`Composed: Copy with GPU GDI` / `Other`); `MsGPUTime` = tempo de GPU reportado pelo PresentMon (não é frametime total); `present_rate_hz` (`1000/mean`) é taxa de `Present`s, **não** FPS exibido em tela. Não declaramos `CPU-bound`/`GPU-bound` sem telemetria adicional de clock/fila.

## Tabela por Perfil e Cenário

| Perfil | Cenário | Reps | `MsBetweenPresents` p50 ± DP (ms) | Deriva R1→R3 (ms) | p95 (ms) | p99 (ms) | `MsGPUTime` p50 (ms) | `MsGPUTime` p95 (ms) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `01_vanilla_oculus_off` | `A_vila_dia` | 2 | `1.503 ± 0.024` | `0.0333` | `3.019` | `3.958` | `1.434` | `2.805` |
| `01_vanilla_oculus_off` | `B_floresta_noite` | 2 | `1.466 ± 0.004` | `0.0051` | `2.84` | `3.724` | `1.365` | `2.566` |
| `01_vanilla_oculus_off` | `C_agua_chuva` | 2 | `2.417 ± 0.014` | `-0.0195` | `5.166` | `6.498` | `2.407` | `5.125` |
| `01_vanilla_oculus_off` | `D_combate_comum` | 2 | `1.819 ± 0.001` | `0.0008` | `3.585` | `4.632` | `1.804` | `3.567` |
| `02_complementary_potato` | `A_vila_dia` | 2 | `9.145 ± 1.933` | `-2.734` | `17.497` | `22.21` | `9.471` | `12.836` |
| `02_complementary_potato` | `B_floresta_noite` | 2 | `8.762 ± 1.285` | `-1.8172` | `16.635` | `20.396` | `9.329` | `10.951` |
| `02_complementary_potato` | `C_agua_chuva` | 2 | `9.886 ± 3.102` | `-4.3866` | `25.186` | `30.516` | `9.901` | `21.277` |
| `02_complementary_potato` | `D_combate_comum` | 2 | `11.155 ± 3.815` | `-5.3958` | `22.463` | `31.676` | `10.648` | `19.618` |
| `03_g2_minimum` | `A_vila_dia` | 2 | `3.638 ± 1.704` | `-2.4105` | `6.643` | `8.432` | `3.521` | `6.38` |
| `03_g2_minimum` | `B_floresta_noite` | 2 | `3.686 ± 1.902` | `-2.6894` | `6.783` | `8.908` | `3.545` | `6.464` |
| `03_g2_minimum` | `C_agua_chuva` | 2 | `7.802 ± 6.602` | `-9.3373` | `27.807` | `55.513` | `7.74` | `26.353` |
| `03_g2_minimum` | `D_combate_comum` | 2 | `4.441 ± 2.35` | `-3.3227` | `10.036` | `20.326` | `4.326` | `9.948` |
| `04_g2_light` | `A_vila_dia` | 2 | `3.654 ± 1.82` | `-2.5738` | `7.149` | `9.968` | `3.492` | `6.795` |
| `04_g2_light` | `B_floresta_noite` | 2 | `3.633 ± 1.717` | `-2.4277` | `6.69` | `8.797` | `3.488` | `6.242` |
| `04_g2_light` | `C_agua_chuva` | 2 | `7.067 ± 5.526` | `-7.8147` | `17.126` | `31.422` | `6.896` | `16.675` |
| `04_g2_light` | `D_combate_comum` | 2 | `4.471 ± 2.392` | `-3.3821` | `9.1` | `13.955` | `4.332` | `9.124` |

## Custo Marginal e Limitações de Dispersão

- `A_vila_dia`: pipeline Oculus (`03_g2_minimum - 01_vanilla_oculus_off`) = `2.135 ms`; G2 LIGHT (`04_g2_light - 03_g2_minimum`) = `0.016 ms` (*Comparar delta marginal contra desvio-padrao entre rodadas (pres_p50_std_ms) e deriva R1->R3.*).
- `B_floresta_noite`: pipeline Oculus (`03_g2_minimum - 01_vanilla_oculus_off`) = `2.22 ms`; G2 LIGHT (`04_g2_light - 03_g2_minimum`) = `-0.053 ms` (*Comparar delta marginal contra desvio-padrao entre rodadas (pres_p50_std_ms) e deriva R1->R3.*).
- `C_agua_chuva`: pipeline Oculus (`03_g2_minimum - 01_vanilla_oculus_off`) = `5.385 ms`; G2 LIGHT (`04_g2_light - 03_g2_minimum`) = `-0.735 ms` (*Comparar delta marginal contra desvio-padrao entre rodadas (pres_p50_std_ms) e deriva R1->R3.*).
- `D_combate_comum`: pipeline Oculus (`03_g2_minimum - 01_vanilla_oculus_off`) = `2.622 ms`; G2 LIGHT (`04_g2_light - 03_g2_minimum`) = `0.03 ms` (*Comparar delta marginal contra desvio-padrao entre rodadas (pres_p50_std_ms) e deriva R1->R3.*).
