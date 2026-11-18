# Relatório Combinado G3 Multi-Sessão — `g3_full_20261117_205330` (R1) + `g3_resume_20261117_220924` (R2/R3)

> **Aviso metodológico obrigatório:** Esta análise combina duas sessões separadas por uma **suspensão do sistema operacional** em `2026-11-17T21:22:48` → `21:55:42-03:00`. `R1` pertence exclusivamente à **Sessão 1**; `R2` e `R3` pertencem à **Sessão 2** (após reaquecimento e novo pré-voo). **As três rodadas não são apresentadas como uma execução contínua.**

## 1. Origem por Sessão e Integridade

- **Sessão 1 (`S1` — `g3_full_20261117_205330`):** `16` capturas principais válidas (`R1`), `2` pré-voos (`10 s`), `1` captura parcial invalidada. Status original: `FAILED`.
- **Sessão 2 (`S2` — `g3_resume_20261117_220924`):** `32` capturas principais válidas (`R2/R3`), `2` pré-voos (`10 s`), `0` inválidas. Status: `SUCCESS`.
- **Cenário D (`D_combate_comum`):** `16` entidades `NoAI` + `6` fogueiras (`minecraft:campfire[lit=true]`) contínuas durante toda a janela de `60 s`.
- **Cenário E (Bankai Yamamoto):** `NÃO TESTADO` (requer modpack completo incompatível com o perfil isolado de shaders).
- **Semântica:** `MsBetweenPresents` = intervalo entre chamadas `Present` (`Composed: Copy with GPU GDI` / `Other`); `MsGPUTime` = tempo de GPU reportado pelo PresentMon; `present_rate_hz` (`1000/mean`) é taxa de `Present`s, **não** FPS exibido; sem afirmação de `CPU-bound`/`GPU-bound` sem telemetria adicional; `ticktime` nunca é tratado como frametime.

## 2. Capturas Inválidas / Parciais (Excluídas das Métricas)

| Sessão | Arquivo | Linhas | Duração (s) | Motivo | SHA-256 |
| --- | --- | --- | --- | --- | --- |
| `S1` | `r2_04_g2_light_A_vila_dia_rep2.csv` | `14631` | `37.656` | `ORPHAN_OR_PARTIAL_CSV_NOT_VALIDATED_AS_COMPLETE_CAPTURE` | `980d18a9e15b6cbb6991d43f71ed0fed445fdab3093b0c72a2b788f28953c292` |

## 3. Métricas por Perfil e Cenário (Separação S1 [R1] vs S2 [R2, R3])

| Perfil | Cenário | Reps (Sessões) | S1 R1 p50 (ms) | S2 R2 / R3 p50 (ms) | Média S2 p50 (ms) | Desvio S2−S1 (ms) | Deriva S2 R2→R3 (ms) | Combinado p95 / p99 (ms) | `MsGPUTime` p50 (ms) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `01_vanilla_oculus_off` | `A_vila_dia` | 3 (`S1+S2`) | `1.5671` | `1.4867, 1.5200` | `1.5033` | `-0.0638` | `0.0333` | `3.194 / 4.413` | `1.458` |
| `01_vanilla_oculus_off` | `B_floresta_noite` | 3 (`S1+S2`) | `1.479` | `1.4630, 1.4681` | `1.4655` | `-0.0135` | `0.0051` | `2.899 / 3.851` | `1.367` |
| `01_vanilla_oculus_off` | `C_agua_chuva` | 3 (`S1+S2`) | `2.3654` | `2.4263, 2.4068` | `2.4165` | `0.0511` | `-0.0195` | `5.168 / 6.388` | `2.381` |
| `01_vanilla_oculus_off` | `D_combate_comum` | 3 (`S1+S2`) | `1.9719` | `1.8185, 1.8193` | `1.8189` | `-0.153` | `0.0008` | `3.688 / 4.816` | `1.855` |
| `02_complementary_potato` | `A_vila_dia` | 3 (`S1+S2`) | `7.9254` | `10.5121, 7.7781` | `9.1451` | `1.2197` | `-2.734` | `16.282 / 20.219` | `9.074` |
| `02_complementary_potato` | `B_floresta_noite` | 3 (`S1+S2`) | `7.7188` | `9.6705, 7.8533` | `8.7619` | `1.0431` | `-1.8172` | `15.697 / 19.218` | `8.884` |
| `02_complementary_potato` | `C_agua_chuva` | 3 (`S1+S2`) | `7.9082` | `12.0788, 7.6922` | `9.8855` | `1.9773` | `-4.3866` | `22.202 / 27.099` | `9.493` |
| `02_complementary_potato` | `D_combate_comum` | 3 (`S1+S2`) | `8.0357` | `13.8534, 8.4576` | `11.1555` | `3.1198` | `-5.3958` | `19.969 / 27.464` | `9.944` |
| `03_g2_minimum` | `A_vila_dia` | 3 (`S1+S2`) | `2.3595` | `4.8428, 2.4323` | `3.6376` | `1.2781` | `-2.4105` | `5.837 / 7.446` | `3.112` |
| `03_g2_minimum` | `B_floresta_noite` | 3 (`S1+S2`) | `2.4099` | `5.0306, 2.3412` | `3.6859` | `1.276` | `-2.6894` | `5.996 / 7.912` | `3.135` |
| `03_g2_minimum` | `C_agua_chuva` | 3 (`S1+S2`) | `3.1925` | `12.4710, 3.1337` | `7.8024` | `4.6099` | `-9.3373` | `20.693 / 40.14` | `6.227` |
| `03_g2_minimum` | `D_combate_comum` | 3 (`S1+S2`) | `3.017` | `6.1020, 2.7793` | `4.4406` | `1.4236` | `-3.3227` | `8.43 / 15.857` | `3.881` |
| `04_g2_light` | `A_vila_dia` | 3 (`S1+S2`) | `2.4123` | `4.9408, 2.3670` | `3.6539` | `1.2416` | `-2.5738` | `6.237 / 8.537` | `3.113` |
| `04_g2_light` | `B_floresta_noite` | 3 (`S1+S2`) | `2.3426` | `4.8466, 2.4189` | `3.6327` | `1.2901` | `-2.4277` | `5.898 / 7.745` | `3.085` |
| `04_g2_light` | `C_agua_chuva` | 3 (`S1+S2`) | `3.1702` | `10.9741, 3.1594` | `7.0667` | `3.8965` | `-7.8147` | `13.525 / 23.732` | `5.651` |
| `04_g2_light` | `D_combate_comum` | 3 (`S1+S2`) | `2.7566` | `6.1616, 2.7795` | `4.4706` | `1.714` | `-3.3821` | `7.65 / 11.321` | `3.794` |

## 4. Comparações Pareadas Intra-Sessão (Custo Marginal em `MsBetweenPresents` p50)

| Cenário | Comparação | S1 R1 (ms) | S2 R2 (ms) | S2 R3 (ms) | Média S2 (ms) | Conflito > 0.05 ms? |
| --- | --- | --- | --- | --- | --- | --- |
| `A_vila_dia` | `03_g2_minimum - 01_vanilla_oculus_off` | `0.7924` | `3.3561` | `0.9123` | `2.1342` | `NAO` |
| `A_vila_dia` | `04_g2_light - 03_g2_minimum` | `0.0528` | `0.098` | `-0.0653` | `0.0164` | `SIM` |
| `A_vila_dia` | `02_complementary_potato - 04_g2_light` | `5.5131` | `5.5713` | `5.4111` | `5.4912` | `NAO` |
| `B_floresta_noite` | `03_g2_minimum - 01_vanilla_oculus_off` | `0.9309` | `3.5676` | `0.8731` | `2.2203` | `NAO` |
| `B_floresta_noite` | `04_g2_light - 03_g2_minimum` | `-0.0673` | `-0.184` | `0.0777` | `-0.0531` | `SIM` |
| `B_floresta_noite` | `02_complementary_potato - 04_g2_light` | `5.3762` | `4.8239` | `5.4344` | `5.1292` | `NAO` |
| `C_agua_chuva` | `03_g2_minimum - 01_vanilla_oculus_off` | `0.8271` | `10.0447` | `0.7269` | `5.3858` | `NAO` |
| `C_agua_chuva` | `04_g2_light - 03_g2_minimum` | `-0.0223` | `-1.4969` | `0.0257` | `-0.7356` | `NAO` |
| `C_agua_chuva` | `02_complementary_potato - 04_g2_light` | `4.738` | `1.1047` | `4.5328` | `2.8188` | `NAO` |
| `D_combate_comum` | `03_g2_minimum - 01_vanilla_oculus_off` | `1.0451` | `4.2835` | `0.96` | `2.6218` | `NAO` |
| `D_combate_comum` | `04_g2_light - 03_g2_minimum` | `-0.2604` | `0.0596` | `0.0002` | `0.0299` | `SIM` |
| `D_combate_comum` | `02_complementary_potato - 04_g2_light` | `5.2791` | `7.6918` | `5.6781` | `6.6849` | `NAO` |

## 5. Avaliação de Confiabilidade entre Sessões e Necessidade de Repetição

- **Veredito automático:** `REPETICAO_PAREADA_RECOMENDADA: detectar mudanca de baseline entre S1 e S2 ou inversao de sinal >0.05 ms nas comparacoes sinalizadas; executar bateria continua unica para o par/perfil afetado.`
- **Deslocamentos S1→S2 sinalizados (`|Δ| >= 0.25 ms` e `>= 5%`):** `12` combinações.
- **Conflitos de sinal entre rodadas (`> 0.05 ms`):** `3` comparações.
  - `02_complementary_potato / A_vila_dia`: S1=`7.9254 ms` vs S2=`9.1451 ms` (`1.2197 ms`, `15.39%`).
  - `02_complementary_potato / B_floresta_noite`: S1=`7.7188 ms` vs S2=`8.7619 ms` (`1.0431 ms`, `13.51%`).
  - `02_complementary_potato / C_agua_chuva`: S1=`7.9082 ms` vs S2=`9.8855 ms` (`1.9773 ms`, `25.0%`).
  - `02_complementary_potato / D_combate_comum`: S1=`8.0357 ms` vs S2=`11.1555 ms` (`3.1198 ms`, `38.82%`).
  - `03_g2_minimum / A_vila_dia`: S1=`2.3595 ms` vs S2=`3.6376 ms` (`1.2781 ms`, `54.17%`).
  - `03_g2_minimum / B_floresta_noite`: S1=`2.4099 ms` vs S2=`3.6859 ms` (`1.276 ms`, `52.95%`).
  - `03_g2_minimum / C_agua_chuva`: S1=`3.1925 ms` vs S2=`7.8024 ms` (`4.6099 ms`, `144.4%`).
  - `03_g2_minimum / D_combate_comum`: S1=`3.017 ms` vs S2=`4.4406 ms` (`1.4236 ms`, `47.19%`).
  - `04_g2_light / A_vila_dia`: S1=`2.4123 ms` vs S2=`3.6539 ms` (`1.2416 ms`, `51.47%`).
  - `04_g2_light / B_floresta_noite`: S1=`2.3426 ms` vs S2=`3.6327 ms` (`1.2901 ms`, `55.07%`).
  - `04_g2_light / C_agua_chuva`: S1=`3.1702 ms` vs S2=`7.0667 ms` (`3.8965 ms`, `122.91%`).
  - `04_g2_light / D_combate_comum`: S1=`2.7566 ms` vs S2=`4.4706 ms` (`1.714 ms`, `62.18%`).
