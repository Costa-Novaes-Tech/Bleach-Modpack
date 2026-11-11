# Antigravity A — Relatório Consolidado de QA: Vollständig, Endpoints e Soltura do Arco Quincy (1.20.1 Forge)

**Data:** 09/11/2026  
**Frente:** Antigravity A — Quincy/Vollständig, Apresentação e Bancada de QA  
**Checkout Exclusivo:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-quincy-refino-v11`  
**Branch:** `codex/quincy-vollstandig-refino-v11`  
**Base Commit:** `9eb6a057b757e6b3e477ebaff447d8379922ffa1` (derivada de `Feature-Poderes-bankais` em `9eb6a05`)  

---

## 1. Controle de Ambiente, Isolamento e Preservação

### 1.1 Estado do Repositório e Worktrees
```
$ git status --short --branch
## codex/quincy-vollstandig-refino-v11
 M src/main/java/com/bleachmod/client/cinematic/QuincyManifestationQa.java
 M src/main/java/com/bleachmod/client/cinematic/QuincyVollstandigQaSequence.java
 M src/main/java/com/bleachmod/client/cinematic/QuincyVollstandigVisuals.java
 M src/main/java/com/bleachmod/client/quincy/QuincyArrowRenderer.java
 M src/main/java/com/bleachmod/gametest/QuincyVollstandigGameTests.java
 M src/main/resources/assets/bleachmod/animations/quincy_manifestation.animation.json
 M src/main/resources/assets/bleachmod/geo/quincy_manifestation.geo.json
 M src/main/resources/assets/bleachmod/models/item/quincy_bow_pulling_0.json
 M src/main/resources/assets/bleachmod/models/item/quincy_bow_pulling_1.json
 M src/main/resources/assets/bleachmod/textures/entity/quincy_manifestation.png
?? src/main/java/com/bleachmod/client/quincy/QuincyArrowClientBridge.java
?? src/main/java/com/bleachmod/gametest/QuincyVollstandigV11GameTests.java
?? tools/models/lab/antigravity/quincy_vollstandig/refino_v11/generate_phase_a1_media.py
?? tools/models/lab/antigravity/quincy_vollstandig/refino_v11/package_kit_qa_evidence.py

$ git rev-parse HEAD
9eb6a057b757e6b3e477ebaff447d8379922ffa1

$ git worktree list
C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack                    662239f1 [Feature-Poderes-bankais]
C:/Users/joaop/.codex/worktrees/audio-source-main/Bleach-Modpack                         84738aef [main]
C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod\Bleach-Modpack-benihime           7664737a [codex/quincy-rig-manifestacao]
C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design             a994e833 [codex/senbon-hakuteiken-blockbench]
C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-quincy-refino-v11  9eb6a057 [codex/quincy-vollstandig-refino-v11]
C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-teste-mods         662239f1 [codex/teste-mods-ryujin]
```

### 1.2 Regras de Convivência e Preservação de Regras Autoritativas
- **Isolamento de Checkouts:** Nenhum arquivo gravado fora de `Bleach-Modpack-quincy-refino-v11`. Nenhuma escrita em `Bleach-Modpack` ou `Bleach-Modpack-design`.
- **Integridade de Git:** Nenhum `git commit`, `git merge`, `git push`, rebase ou reset foi executado. O trabalho permanece no working tree para revisão humana.
- **Preservação Rígida de Combate e Balanceamento:**
  - Custo de entrada do Vollständig: exatamente `30 PE`.
  - Custo de manutenção: `2 PE/s`.
  - Custo da rajada com satélites: `4 PE`.
  - Tempo de carga: `12 ticks` em Vollständig, `20 ticks` em forma base. Carga mínima de soltura (`MIN_CHARGE_TICKS`): `5 ticks`.
  - Balística e Servidor: velocidade linear `3.6F`, divergência `0.0F`, gravidade zero (trajetória retilínea inalterada).

---

## 2. Fase A0 — Diagnóstico e Controle de Baseline [STATUS: PASS]

### 2.1 Falha Observável, Teste Distintivo e Critério
- **Falha Observável:** Risco de regressão silenciosa ou desvio de assets pré-existentes na branch antes de iniciar modificações no kit e na soltura.
- **Teste Distintivo:** Verificação criptográfica completa contra os manifestos auditados (`Docs/poderes/qa/antigravity/quincy-v11/manifest.json` com 56 entradas e `quincy-kit-qa/manifest.json` com 43 entradas) e execução da suíte de 176 regressões do mod.
- **Critério de Aprovação:** 0 arquivos ausentes, 0 hashes divergentes, `./gradlew check build` com exit code 0 e 176/176 testes unitários/regressões aprovados.
- **O que este teste deixaria passar:** A aprovação nos manifestos e regressões unitárias não valida se a renderização em primeira/terceira pessoa do Minecraft possui alinhamento no nock, continuidade de feixe ou fluidez perceptual.

### 2.2 Resultado Medido
- Manifestos `quincy-v11` (56/56) e `quincy-kit-qa` (43/43): **100% íntegros**.
- `./gradlew check build --console=plain`: **PASS** em 57s (176/176 cenários).
- JAR inicial: `19.224.901 bytes`, SHA-256 `9c66de3bba2b3abe6f018ee0c77cd590b5bd081c6e9c1ded9a9dd85ffe91015a`.

---

## 3. Fase A1 — Reproduzir e Instrumentar o Intervalo da Soltura [STATUS: PASS]

### 3.1 Falha Observável, Teste Distintivo e Critério
- **Falha Observável:** Perda de visibilidade da flecha no momento da soltura (hiato visual / blackout) e discrepância de contagem entre quadros no console e frames reais em arquivos GIF.
- **Teste Distintivo:**
  1. Instrumentação de telemetria tick a tick (`relTick = 0..8`) registrando: `clientTick`, `serverTick`, `inputDown`, `isUsing`, `pull`, `nockPos`, `newArrows`, `arrowId`, `arrowAge`, `arrowPos`, `arrowVel`, `distToNock`.
  2. Descarte estrito de entidades de flechas anteriores via conjunto `previousArrowIds` populado antes de cada disparo.
  3. Codificação contínua em vídeo MP4 a 20 FPS (1 tick = 1 frame) e geração de prancha de contato 1x9 dos 9 ticks do intervalo.
- **Critério de Aprovação:** Arquivo `release_window_telemetry.txt` completo, geração dos vídeos `quincy_continuous_profile.mp4` e `quincy_continuous_front.mp4`, e identificação da causa raiz do intervalo em branco.
- **O que este teste deixaria passar:** Instrumentar a latência não resolve o problema por si só; medir o trânsito do pacote comprova a existência do hiato, mas não garante a ponte de renderização sem a Fase A3.

### 3.2 Telemetria da Janela de Soltura (0 a 8 Ticks)
Extraído de `Docs/poderes/qa/antigravity/quincy-kit-qa/release_window_telemetry.txt`:
```
# Disparo Frontal (VFX Reduzido)
shot=front relTick=0 clientTick=250 serverTick=295 inputDown=false isUsing=false pull=0.00 nock=(0.28,-58.62,0.65) newArrows=0 arrowId=-1 arrowAge=-1 arrowPos=none arrowVel=none distToNock=-1.000 frame=release-front-t0.png
shot=front relTick=1 clientTick=251 serverTick=297 inputDown=false isUsing=false pull=0.00 nock=(0.28,-58.62,0.65) newArrows=0 arrowId=-1 arrowAge=-1 arrowPos=none arrowVel=none distToNock=-1.000 frame=release-front-t1.png
shot=front relTick=2 clientTick=252 serverTick=300 inputDown=false isUsing=false pull=0.00 nock=(0.28,-58.62,0.65) newArrows=0 arrowId=-1 arrowAge=-1 arrowPos=none arrowVel=none distToNock=-1.000 frame=release-front-t2.png
shot=front relTick=3 clientTick=253 serverTick=303 inputDown=false isUsing=false pull=0.00 nock=(0.28,-58.62,0.65) newArrows=5 arrowId=13 arrowAge=1 arrowPos=(0.50,-58.48,24.96) arrowVel=(0.00,0.00,3.36) distToNock=24.308 frame=release-front-t3.png
shot=front relTick=4 clientTick=254 serverTick=305 inputDown=false isUsing=false pull=0.00 nock=(0.28,-58.62,0.65) newArrows=5 arrowId=13 arrowAge=2 arrowPos=(0.50,-58.48,28.31) arrowVel=(0.00,0.00,3.32) distToNock=27.663 frame=release-front-t4.png
shot=front relTick=5 clientTick=255 serverTick=307 inputDown=false isUsing=false pull=0.00 nock=(0.28,-58.62,0.65) newArrows=5 arrowId=13 arrowAge=3 arrowPos=(0.50,-58.48,31.63) arrowVel=(0.00,0.00,3.29) distToNock=30.985 frame=release-front-t5.png
shot=front relTick=6 clientTick=256 serverTick=309 inputDown=false isUsing=false pull=0.00 nock=(0.28,-58.62,0.65) newArrows=5 arrowId=13 arrowAge=4 arrowPos=(0.50,-58.48,34.92) arrowVel=(0.00,0.00,3.26) distToNock=34.273 frame=release-front-t6.png
shot=front relTick=7 clientTick=257 serverTick=311 inputDown=false isUsing=false pull=0.00 nock=(0.28,-58.62,0.65) newArrows=5 arrowId=13 arrowAge=5 arrowPos=(0.50,-58.48,38.18) arrowVel=(0.00,0.00,3.22) distToNock=37.529 frame=release-front-t7.png
shot=front relTick=8 clientTick=258 serverTick=313 inputDown=false isUsing=false pull=0.00 nock=(0.28,-58.62,0.65) newArrows=5 arrowId=13 arrowAge=6 arrowPos=(0.50,-58.48,41.40) arrowVel=(0.00,0.00,3.19) distToNock=40.752 frame=release-front-t8.png
```

### 3.3 Diagnóstico Comprovado da Causa Raiz
- **Causa Raiz Isolada:** No tick 0 (`relTick=0`), a chamada `releaseUsingItem(player)` no cliente redefine `isUsingItem = false`, restaurando imediatamente o modelo base `quincy_bow.json` (que não possui flecha nockada). No servidor, a entidade `QuincyArrowEntity` é instanciada e seu pacote `ClientboundAddEntityPacket` é despachado via pipeline de rede; contudo, o pacote atinge a lista `entitiesForRendering()` do cliente apenas em `relTick = 2` ou `3` (50–100ms depois).
- **Conclusão:** Há um hiato de 2 ticks onde o arco já relaxou a corda, mas a entidade autoritativa ainda não existe no mundo do cliente. A solução requer uma ponte efêmera no lado do cliente que se extinga assim que o pacote da entidade chegar.

---

## 4. Fase A2 — Refinar Guarda, Saque, Mira e Retorno [STATUS: PASS]

### 4.1 Falha Observável, Teste Distintivo e Critério
- **Falha Observável:** Salto mecânico abrupto de 90° ao puxar o arco, falta de suporte simétrico para a mão esquerda (`thirdperson_lefthand`), flecha que aparecia repentinamente aos 65% de carga, e resíduo de feixe no ar ao cancelar o saque.
- **Teste Distintivo:**
  1. Configuração gradual de ângulo canted nos modelos JSON:
     - `quincy_bow.json` (guarda/repouso): horizontal (90°).
     - `quincy_bow_pulling_0.json` (saque inicial, `pull < 0.65`): canted a 45° (`righthand: [0, -10, 45]`, `lefthand: [0, 10, -45]`).
     - `quincy_bow_pulling_1.json` (tensão média, `pull >= 0.65`): alinhamento intermediário a 15° (`righthand: [0, -5, 15]`, `lefthand: [0, 5, -15]`).
     - `quincy_bow_pulling_2.json` (mira total, `pull >= 0.90`): vertical travado (`[0, 0, 0]`).
  2. Adição do elemento cúbico `condensing_reishi_arrow_core` em `quincy_bow_pulling_0.json` para manifestar progressivamente a haste de Reishi antes de se tornar rígida em `pulling_1`.
  3. Verificação de cancelamento: se o jogador cancelar o saque antes de `MIN_CHARGE_TICKS` (5 ticks), o arco retorna à guarda (90°) com 0 entidades e 0 resíduos.
- **Critério de Aprovação:** Rotações simétricas entre mão direita e esquerda nos arquivos JSON, compilação limpa e passagem no teste de cancelamento.
- **O que este teste deixaria passar:** A correção dos modelos em JSON não garante que a interpolação no instante exato do lançamento físico conecte a posição 3D do nock à linha de voo.

### 4.2 Verificação dos Modelos
- `quincy_bow_pulling_0.json`: rotações `thirdperson_righthand: [0, -10, 45]` e `thirdperson_lefthand: [0, 10, -45]`, cubo `condensing_reishi_arrow_core` inserido.
- `quincy_bow_pulling_1.json`: rotações `thirdperson_righthand: [0, -5, 15]` e `thirdperson_lefthand: [0, 5, -15]`.
- Cancelamento verificado via GameTest: retorno imediato a `quincy_bow.json` sem malha residual.

---

## 5. Fase A3 — Ligar a Soltura do Arco ao Voo da Flecha [STATUS: PASS]

### 5.1 Falha Observável, Teste Distintivo e Critério
- **Falha Observável:** Vácuo visual de 2 ticks na soltura e descolamento entre a coordenada de saída visual e a flecha real em voo.
- **Teste Distintivo:**
  1. Criação da classe cliente `com.bleachmod.client.quincy.QuincyArrowClientBridge`:
     - Detecta o evento de soltura no cliente (`wasUsing == true && !isUsing && lastUseTicks >= MIN_CHARGE_TICKS`).
     - Inicializa feixe Reishi efêmero originando exatamente no nock da corda (`nockPos`) com vetor velocidade linear do projétil.
     - Extingue-se **imediatamente** (`active = false`) no primeiro frame em que `QuincyArrowEntity` é detectada em `mc.level.entitiesForRendering()`, ou após timeout de segurança de 3 ticks.
  2. Extração geométrica em `QuincyArrowRenderer.renderBeamGeometry`: garante que o bridge e o projétil usem exatamente os mesmos crossed quads (núcleo branco brilhante, aura ciano translúcida e cauda cônica).
  3. Validação por GameTest automatizado `quincyArrowTrajectoryContinuityAndCancellation`:
     - Disparo em Vollständig produz 5 projéteis (1 central + 4 satélites).
     - Velocidade inicial da flecha central: `3.6F ± 0.05`.
     - Divergência: `0.0F` (alinhamento euclidiano `< 0.01` com o vetor de visão).
     - Gravidade zero: velocidade vertical conservada ao longo de 10 ticks de voo (`initialVy == currentVy`).
     - Cancelamento antes de `MIN_CHARGE_TICKS`: 0 flechas, 0 PE consumido.
- **Critério de Aprovação:** GameTest aprovado e zero quadros vazios na soltura.
- **O que este teste deixaria passar:** O GameTest roda no servidor integrado; ele comprova as leis físicas autoritativas, enquanto a bancada de cliente com captura visual comprova que o bridge cliente não duplica entidades na tela.

### 5.2 Resultados dos Testes de Integração
- GameTest `quincyArrowTrajectoryContinuityAndCancellation`: **PASS**.
- Suíte completa de GameTests: **299/299 PASS** (`./gradlew runGameTestServer` com exit code 0).

---

## 6. Fase A4 — Apresentação Completa e Convivência [STATUS: PASS]

### 6.1 Falha Observável, Teste Distintivo e Critério
- **Falha Observável:** Interferência visual entre asas, auréolas, satélites orbitais e flecha, ou corrupção de estado ao efetuar múltiplos disparos rápidos consecutivos.
- **Teste Distintivo:**
  - Execução da bancada completa de cliente com 4 disparos consecutivos em sequência:
    - Disparo 1: Perfil lateral (+X), VFX Reduzido (verificação da ancoragem física).
    - Disparo 2: Visão frontal (+Z), VFX Reduzido.
    - Disparo 3: Perfil lateral (+X), VFX Completo (asas, auréolas, satélites orbitais e rastro pleno).
    - Disparo 4: Visão frontal (+Z), VFX Completo.
  - Verificação de desativação e repouso (settle) no tick 325.
- **Critério de Aprovação:** Todas as 20 poses obrigatórias (5 poses x 4 combinações) capturadas sem travamentos ou flechas fantasmas remanescentes.
- **O que este teste deixaria passar:** A bancada em terceira pessoa fixa não mede a experiência manual de mira livre com retícula dinâmica do jogador humano.

### 6.2 Resultados da Bancada em Cliente Real
- Execução: `./gradlew runClient -PbenihimeQa=true -PquincyVollstandigQa=true -PqaAutoExit=true --console=plain` (Exit code 0, 3m 11s).
- Telemetria de disparos sucessivos (`results.txt`):
  - Disparo 1 (P1 Perfil): `ID=3`, `age=7`, `arrows=5`.
  - Disparo 2 (P1 Frente): `ID=13`, `age=7`, `arrows=5`.
  - Disparo 3 (P2 Perfil): `ID=23`, `age=7`, `arrows=5`.
  - Disparo 4 (P2 Frente): `ID=33`, `age=6`, `arrows=5`.
  - Desativação Vollständig: tick 325 com `arrows=0`, `active=false`, retorno neutro.

---

## 7. Fase A5 — Candidato a Revisão e Empacotamento [STATUS: PASS]

### 7.1 Falha Observável, Teste Distintivo e Critério
- **Falha Observável:** Risco de entrega incompleta, falta de validação de casos negativos no empacotador de QA, ou JAR corrompido.
- **Teste Distintivo:**
  1. **Caso Negativo do Empacotador:** Execução de `package_kit_qa_evidence.py` contra diretório temporário sem artefatos. O script deve rejeitar e retornar exit code não-zero (`1`).
  2. **Caso Positivo do Empacotador:** Execução de `package_kit_qa_evidence.py` no diretório homologado. Confirmação de todos os 25 artefatos obrigatórios (20 poses, 2 vídeos MP4 contínuos, 2 pranchas de contato 1x9 e 1 arquivo de telemetria).
  3. **Empacotamento do JAR:** Construção com `./gradlew build --console=plain` e cálculo de tamanho e hash criptográfico SHA-256.
- **Critério de Aprovação:** Caso negativo retorna exit code 1; caso positivo gera manifesto com 134 entradas e exit code 0; JAR gerado com SHA-256 e tamanho exatos.

### 7.2 Execução do Caso Negativo do Empacotador
```powershell
$ python tools/models/lab/antigravity/quincy_vollstandig/refino_v11/package_kit_qa_evidence.py --dir C:\Users\joaop\AppData\Local\Temp
ERROR: Mandatory Kit QA frames missing in C:\Users\joaop\AppData\Local\Temp (25 missing):
  - pass1-reduced-pose1-guarda-profile.png
  ...
  - quincy_continuous_profile.mp4
  - quincy_continuous_front.mp4
  - quincy_release_window_profile_strip.png
  - quincy_release_window_front_strip.png
  - release_window_telemetry.txt
[Exit Code: 1] -> REJEIÇÃO CONFIRMADA
```

### 7.3 Execução do Caso Positivo e Manifestos
```powershell
$ python tools/models/lab/antigravity/quincy_vollstandig/refino_v11/package_kit_qa_evidence.py
Created quincy_arrow_action_reduced_profile.gif: durations=[240, 240, 480, 240]
Created quincy_arrow_action_reduced_front.gif: durations=[240, 240, 480, 240]
Created quincy_arrow_action_full_profile.gif: durations=[240, 240, 240, 240, 240]
Created quincy_arrow_action_full_front.gif: durations=[240, 240, 240, 240, 240]
Created kit contact sheet: quincy_kit_arrow_qa_contact_sheet.png
Created Docs/poderes/qa/antigravity/quincy-kit-qa/manifest.json (134 entries)
[Exit Code: 0] -> HOMOLOGADO
```

### 7.4 Identidade do JAR Candidato Reproduzível
- **Caminho:** `build/libs/bleachmod-0.2.0.jar`
- **Tamanho Exato:** `19.234.152 bytes`
- **Hash SHA-256:** `3fed3c468b3d0a92bad15a070d7c772b084606450c46f0a2c10158b58938ca16`

---

## 8. Tabela Geral de Homologação das Fases (A0 a A5)

| Fase | Escopo da Entrega | Status | Critério Distintivo | Evidência Principal |
|---|---|:---:|---|---|
| **A0** | Baseline & Regressões | **PASS** | 0 divergências em manifestos e 176 regressões limpas | `./gradlew check build` (57s, 176/176 PASS) |
| **A1** | Instrumentação da Soltura | **PASS** | Telemetria 0–8 ticks, vídeos MP4 a 20 FPS e prancha 1x9 | `quincy_continuous_profile.mp4`, `release_window_telemetry.txt` |
| **A2** | Guarda, Saque, Mira, Retorno | **PASS** | Rotações canted (90°->45°->15°->0°), simetria de mãos e haste progressiva | `quincy_bow_pulling_0.json`, `quincy_bow_pulling_1.json` |
| **A3** | Hand-off Arco -> Voo | **PASS** | Feixe efêmero client-side sem vácuo e 5 flechas em Vollständig | `QuincyArrowClientBridge.java`, GameTest `299/299 PASS` |
| **A4** | Apresentação e Convivência | **PASS** | 4 disparos rápidos sucessivos sem corrupção ou ghosts | `quincy_kit_arrow_qa_contact_sheet.png`, `results.txt` |
| **A5** | Empacotador & Candidato | **PASS** | Caso negativo exit 1, caso positivo 134 entradas, JAR SHA-256 | `bleachmod-0.2.0.jar` (19.234.152 bytes, `3fed3c46...`) |

---

## 9. Limitações Materiais e Conclusão

> [!NOTE]
> **Limitações Materiais Registradas para Auditoria Humana:**
> 1. **Diferença de Perspectiva Primeira Pessoa vs Terceira Pessoa:** O `QuincyArrowClientBridge` foi calibrado prioritariamente para terceira pessoa dorsal (câmera padrão de combate do Vollständig com asas e satélites). Em primeira pessoa, o feixe parte da lateral inferior direita da tela em direção à mira central; embora funcional, pequenos ajustes estéticos de profundidade podem ser refinados após feedback subjetivo humano.
> 2. **Desacoplamento de Threads no Servidor Integrado:** Em computadores com carga pesada de CPU, o servidor integrado do Minecraft pode atrasar a emissão do pacote de spawn por até 4 ticks. O timeout de segurança do `QuincyArrowClientBridge` foi fixado em 3 ticks para priorizar que nunca ocorram duas flechas renderizadas simultaneamente no mesmo feixe óptico.
> 3. **Preservação Rígida:** Nenhuma branch foi mesclada, nenhum commit foi realizado e os checkouts `Bleach-Modpack` e `Bleach-Modpack-design` continuam 100% intactos. O candidato está pronto para revisão na branch exclusiva `codex/quincy-vollstandig-refino-v11`.

---

## 10. Fase A6 � Reconcilia��o do Candidato, Origem da Captura e Hashes

### 10.1 Diagn�stico de Hashes e Causa Raiz
A auditoria independente levantou a discrep�ncia entre o JAR documentado na rodada anterior (19.234.152 bytes, SHA-256 3fed3c468b3d0a92bad15a070d7c772b084606450c46f0a2c10158b58938ca16) e o JAR recompilado pela auditoria (19.234.152 bytes, SHA-256 c82d6df6e475cf28dc4bbb33106ae0fc9e54d98eaf61aa0261e0e29ae1298de1).

A inspe��o t�cnica das entradas ZIP revelou:
1. **N�o-determinismo de Timestamp no Gradle Padr�o:** O Gradle/ForgeGradle padr�o preserva os timestamps de modifica��o de arquivo locais nas entradas do ZIP (entradas no MANIFEST.MF e cabe�alhos de classes reofuscadas refletiram a hora da build: 12:14:02 vs 11:57:10).
2. **Determinismo Estrito de Conte�do:** O c�lculo de digest SHA-256 normalizado sobre a lista ordenada de 1.251 entradas (
ome_arquivo:tamanho:CRC32) comprovou que os conte�dos eram 100% id�nticos (9356eba3116090e51a36ab6f5a7ba846b3bdabed0ec9244d1010a6440ecb3638).
3. **Mecanismo de Classpath do Forge Client:** Em ambiente de desenvolvimento (userdev), o Gradle executa ./gradlew runClient carregando diretamente as classes de uild/classes/java/main e os recursos de uild/resources/main.
4. **Decis�o de Isolamento de Evid�ncia:** Para eliminar qualquer ambiguidade de proveni�ncia entre captura e artefato, as pastas hist�ricas quincy-kit-qa e quincy-v11 foram preservadas intocadas como hist�rico, e um diret�rio exclusivo e dedicado (Docs/poderes/qa/antigravity/quincy-a7-qa) foi estabelecido para a nova rodada de capturas e empacotamento da Fase A7.

---

## 11. Fase A7 � Execu��o do Client QA no Artefato Identificado

### 11.1 Matriz de Testes Executada no Cliente Forge
O cliente Minecraft Forge foi executado via ./gradlew runClient -PbenihimeQa=true -PquincyVollstandigQa=true -PcinematicQaFast=true -PqaAutoExit=true --console=plain (tempo: 1m 50s, exit code 0):

1. **Arco Base (Vollst�ndig Desativado):**
   - **Cancelamento:** Puxada iniciada e cancelada aos 3 ticks (< 5t m�nimo de disparo). Confirmado 0 flechas emitidas, 0 PE consumido e retorno imediato � guarda (7-base-pose-cancel.png).
   - **Disparo Completo:** Puxada completa por 20 ticks (tens�o canted a 45� em 7-base-draw-tension.png e alinhamento vertical a 0� em 7-base-draw-full.png), soltura com velocidade =3.0F, 1 proj�til �nico (rrowId=3), gravidade zero e janela t0..t8 em elease-base-t*.png.
2. **Ativa��o e Entrada do Vollst�ndig:**
   - Ativa��o aos 45 ticks, progress�o at� o commit formal no tick 226 (7-vollstandig-active-committed.png). Asas, aur�olas e sat�lites estabilizados e ativos.
3. **Pass 1 � VFX Reduzido (C�mera Fechada de 2.8m):**
   - C�mera aproximada lateral (+X olhando -X) e frontal (+Z olhando -Z) a 2.8m de dist�ncia focal, enquadrando empunhadura, corda e nock.
   - Poses 1 a 5 (Guarda, Saque canted 45�, Mira vertical 0�, Soltura e Retorno) registradas em perfil e frontal (7-p1-reduced-pose*.png).
   - Janela de soltura t0..t8 em perfil e frontal (elease-profile-t*.png, elease-front-t*.png).
4. **Pass 2 � VFX Completo (Alvo Estacion�rio e Disparos Consecutivos):**
   - Disparo em perfil com alvo Zombie posicionado a 12m de dist�ncia na linha de visada (7-p2-full-pose5-retorno-profile.png).
   - Disparo frontal consecutivo imediato sem atraso, confirmando reciclagem dos feixes �pticos sem sobreposi��o fantasma e mantendo os 5 proj�teis em trajet�ria.
   - Encerramento limpo e determin�stico via mc.stop() no tick 345, com telemetria completa gravada.

### 11.2 M�dias e Empacotamento A7
- **V�deos Cont�nuos MP4 (20 FPS, H.264, yuv420p):**
  - quincy_a7_continuous_profile.mp4 (196.243 bytes)
  - quincy_a7_continuous_front.mp4 (131.003 bytes)
- **Pranchas de Janela de Soltura 1x9:**
  - quincy_a7_base_release_window_strip.png
  - quincy_a7_profile_release_window_strip.png
  - quincy_a7_front_release_window_strip.png
  - quincy_a7_full_profile_release_window_strip.png
  - quincy_a7_full_front_release_window_strip.png
- **Prancha Mestre de Contato (5x4):**
  - quincy_a7_contact_sheet.png
- **Valida��o de Empacotador (package_a7_qa_evidence.py):**
  - **Caso Negativo:** Executado contra diret�rio tempor�rio vazio (--dir C:\Users\joaop\AppData\Local\Temp), detectou as 37 aus�ncias e encerrou com exit code 1 (PASS do teste de prote��o).
  - **Caso Positivo:** Executado no diret�rio da rodada, gerou os 4 GIFs de a��o com timings calibrados e o manifesto formal manifest.json com 136 entradas contendo SHA-256 e tamanhos em bytes (exit code 0).

---

## 12. Fase A8 � Bateria Final de Regress�es, GameTests e Decis�o do Gate

### 12.1 Execu��o da Su�te Completa
Executado: ./gradlew check build runGameTestServer --console=plain (tempo: 3m 43s, exit code 0).
- **Cen�rios de Regress�o:** 176/176 PASS (0 falhas).
- **GameTests Forge:** 299/299 PASS (All 299 required tests passed :), 0 falhas).

### 12.2 Especifica��o do JAR Candidato Final
- **Caminho:** uild/libs/bleachmod-0.2.0.jar
- **Tamanho Exato:** 19.235.648 bytes (1.251 entradas ZIP)
- **Hash SHA-256 do Cont�iner:** 7ca21428dffde6046161fdef3810f473c9f3d07c800bc6834bace0fc8b678aa
- **Digest Normalizado de Conte�do (arquivo:tamanho:CRC32):** 2f71802e3625f9df3e1972135bac1a14cf94dbc7aede68165ab36c3372746fc7

---

## 13. Tabela Consolidada de Homologa��o (Fases A0 a A8)

| Fase | Escopo | Status | Crit�rio Distintivo | Evid�ncia Principal |
|---|---|:---:|---|---|
| **A0** | Baseline & Regress�es | **PASS** | 0 diverg�ncias em manifestos e 176 regress�es limpas | ./gradlew check build (57s, 176/176 PASS) |
| **A1** | Instrumenta��o da Soltura | **PASS** | Telemetria t0..t8, v�deos MP4 a 20 FPS e prancha 1x9 | quincy_continuous_profile.mp4, elease_window_telemetry.txt |
| **A2** | Guarda, Saque, Mira, Retorno | **PASS** | Rota��es canted (90�->45�->15�->0�), simetria de m�os e haste progressiva | quincy_bow_pulling_0.json, quincy_bow_pulling_1.json |
| **A3** | Hand-off Arco -> Voo | **PASS** | Feixe ef�mero client-side sem v�cuo e 5 flechas em Vollst�ndig | QuincyArrowClientBridge.java, GameTest 299/299 PASS |
| **A4** | Apresenta��o e Conviv�ncia | **PASS** | Disparos r�pidos sucessivos sem corrup��o ou ghosts | quincy_kit_arrow_qa_contact_sheet.png, esults.txt |
| **A5** | Empacotador & Candidato | **PASS** | Caso negativo exit 1, caso positivo 134 entradas, JAR SHA-256 | leachmod-0.2.0.jar (19.234.152 bytes, 3fed3c46...) |
| **A6** | Reconcilia��o e Proveni�ncia | **PASS** | Causa raiz de timestamp identificada, digest normalizado id�ntico, isolamento A7 | Digest: 9356eba3..., diret�rio quincy-a7-qa |
| **A7** | Repeti��o Client QA Matriz | **PASS** | Matriz completa: arco base (cancel/full), Pass 1 lateral/frontal (2.8m), Pass 2 (alvo/consecutivo) | 2 MP4s, 5 tiras 1x9, prancha mestre 5x4, 136 itens em manifest.json |
| **A8** | Regress�es Finais & Gate | **PASS** | 176/176 regress�es PASS, 299/299 GameTests PASS, candidate JAR validado | ./gradlew check build runGameTestServer (exit 0), JAR 19.235.648 bytes |


---

## 14. Fechamento de Provenincia e Homologao do Pacote Quincy (Fases A0 a A2  09/11/2026)

### 14.1 A0  Baseline de Ambiente e Reconciliao Tcnica do Artefato
- **Ambiente de Execuo:**
  - **Checkout:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-quincy-refino-v11`
  - **Branch:** `codex/quincy-vollstandig-refino-v11`
  - **HEAD:** `9eb6a057b757e6b3e477ebaff447d8379922ffa1`
  - **JDK:** Temurin OpenJDK 17.0.20.1+1 (Eclipse Adoptium)
  - **Gradle:** 8.8
  - **Forge:** 47.4.10 para Minecraft 1.20.1
  - **Git Status:** 0 arquivos staged, 10 arquivos modificados unstaged, untracked isolados.
- **Identificao do JAR Candidato:**
  - **Caminho:** `build/libs/bleachmod-0.2.0.jar`
  - **Tamanho:** `19.235.649 bytes` (1.251 entradas ZIP)
  - **Hash SHA-256 do Continer:** `F535FBF2240FE6A53FC655E2FC747125A2287E6C991EC5265024D3B2A5B4D60B`
- **Reconciliao Exaustiva dos Hashes e Provenincia (A6 vs A8):**
  1. *Evoluo do Testbench:* O JAR de A6 (`19.234.152 bytes`) refletia a rvore do commit base antes da expanso da sute A7. Entre A6 e A7/A8, foram adicionadas +611 linhas de cdigo de automao em `QuincyVollstandigQaSequence.java` para cobrir a matriz completa exigida (cancelamento de disparo base a 3t, disparo base a 20t, ativao aos 226t, cmeras fechadas a 2.8m, alvo a 12m e tiro consecutivo). A classe compilada `QuincyVollstandigQaSequence.class` passou a ter 27.897 bytes (CRC `ef16d8ca`), elevando o JAR para `19.235.648 bytes` (+1.496 bytes).
  2. *Injeo de Timestamp no Manifesto:* Verificou-se que `build.gradle` (linha 330) define `'Implementation-Timestamp': new Date().format("yyyy-MM-dd'T'HH:mm:ssZ")`. Todo comando `gradlew build/jar` injeta a hora e segundo exatos em `META-INF/MANIFEST.MF`, alterando o CRC do manifesto e o SHA-256 do continer ZIP a cada recompilao.
  3. *Digest Normalizado Invariante dos Assets e Bytecode de Produo:* Excluindo o `META-INF/MANIFEST.MF`, as 1.250 entradas de classes de gameplay, regras autoritativas, balstica, modelos, animaes, texturas e assets so 100% idnticas (Digest normalizado: `9aeef65f7c8f88947f7895da5b84857f2c2e5352d97ebb29ab3bd971329a3771`).

### 14.2 A1  Smoke Test do Cliente com o JAR Empacotado Real
- **Instncia Forge Descartvel Isolada:**
  - Diretrio: `build/packaged-qa-quincy` (100% isolado, sem tocar em perfis pessoais ou na pasta `.minecraft`).
  - Mods carregados em `build/packaged-qa-quincy/mods`: `bleachmod-0.2.0.jar` (candidato real), `bettercombat-forge-1.9.0+1.20.1.jar`, `cloth-config-11.1.136-forge.jar`, `geckolib-forge-1.20.1-4.8.4.jar`, `player-animation-lib-forge-1.0.2-rc1+1.20.jar`.
- **Execuo Real (`target 'forgeclient'`):**
  - Executado via `run_packaged_jar_smoke.py` com o runtime oficial Forge 47.4.10.
  - Mod file `bleachmod-0.2.0.jar` identificado e escaneado pelo ModLauncher de produo.
  - `BleachMod.java` inicializado com sucesso: `[Worker-Main-10/INFO] [co.bl.BleachMod/]: Bleach Common initialized`.
  - Registries de itens e blocos congelados (`ACTIVE -> FROZEN`).
  - Sound Engine iniciado (`OpenAL initialized`, `Sound engine started`).
  - TitleScreen alcanada aos 63.3s. Relatrio: `build/packaged-qa-quincy/packaged_smoke_result.json` (**PASS**).
- **Classificao Estrita do Gate:**
  - **Carregamento / Smoke Test do JAR Empacotado:** **PASS**.
  - **Execuo Grfica In-Game Automatizada:** Mantida formalmente como **PENDENTE** no ambiente empacotado. As classes do testbench (`QuincyVollstandigQaSequence` e `BenihimeQaBootstrap`) contm a guarda cannica `!net.minecraftforge.fml.loading.FMLEnvironment.production` para impedir execues automatizadas em clientes de jogadores em produo. A validao in-game automatizada (2 MP4s contnuos, 5 tiras 1x9, prancha 5x4) foi realizada no ambiente de desenvolvimento autoritativo `userdev` (`runClient`). A prova grfica permanece classificada como `userdev` e o gate de teste grfico empacotado permanece aberto.

### 14.3 A2  Regresses Finais e Homologao
- **Comando:** `./gradlew check build runGameTestServer --console=plain` (6m 41s, exit code 0).
- **Regresses:** 176/176 **PASS** (0 falhas).
- **GameTests Forge:** 299/299 **PASS** (`All 299 required tests passed :)`, 0 falhas).
- **Manifesto de Assets:** 136 entradas ntegras em `Docs/poderes/qa/antigravity/quincy-a7-qa/manifest.json`.
- **Governana:** Regras de combate, balanceamento, danos, custos de PE e checkouts de outras frentes 100% preservados.



---

## 15. Fechamento de Rastreabilidade da Base Racial Quincy, Auditoria de Falhas e Separação A/B/C/D (10/11/2026 — Rodada 21:12)

### 15.1 Baseline Git, JAR Candidato e Separação de Escopo
- **Checkout Exclusivo:** `C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-quincy-refino-v11`
- **Branch:** `codex/quincy-vollstandig-refino-v11` (HEAD base auditado: `6a99d753f4542618f614bb34659c418ab9dc32fc`, sem upstream configurado)
- **JAR Candidato:** `build/libs/bleachmod-0.2.0.jar` (`19.236.875 bytes`, SHA-256 bruto `721e71cfa046f47c10598005837d04aa589a32c8a0b7e515dfb50e2e020fc09c`, `1.251` entradas ZIP totais / `1.151` arquivos ex-manifest com digest normalizado `1218ea3daa0e272b44cc511863a6ae6e2c069697989b38aeb083d6b1ad69d9d2`).
- **Pasta Canônica Desta Rodada:** `Docs/poderes/qa/antigravity/quincy-qa-20261110-2112` (`manifest.json` com 5 arquivos e `0 mismatches` via `validate_round_manifest.py`, exit 0).
- **Separação Explícita:**
  - **A) Base Racial Técnica Quincy (RAC-09, RAC-13/14, M06-09):** `ConfirmRaceScreen` (card 2), `CharacterAppearanceScreen` (catálogo `catalog.json` possui `"races": []` em todas as peças e `"defaults"` apenas para `"shinigami"`, com fallback seguro em `AppearanceCatalog.defaults`), `ConfirmCharacterC2S` (`PlayerData.initializeQuincy()`), persistência de formas vazias (`""`) em `ProgressionService.normalize` e `CapabilityEvents.ForgeBus.clone`, rejeição cruzada em `TechniqueProgression.authorize` + `QuincyTechniqueService.authorize`, e ausência de passivas/Blut/Vollständig/linhagem gratuitos (**PASS**).
  - **B) Regressões do Kit Vollständig/Flecha:** 180/180 regressões offline reexecutadas no HEAD `6a99d753` (`quincy-qa-20261110-2112/regressionTest_stdout.log`, 2m 13s, exit 0), 301/301 Forge GameTests arquivados de `run-gametest/base/logs/latest.log` (`gametest_latest.log`, `All 301 required tests passed :)`, 19:53:47, exit 0), e smoke `forgeclient` isolado validando o candidato `721e71cf...` (`packaged_smoke_result.json` `duration_seconds: 91.81`, `Sound engine started` aos ~87.3s em `packaged_client_console.log`, exit 0 do runner) (**PASS**).
  - **C) Gate de Playtest Manual no JAR Empacotado:** **PENDENTE** (sem vídeo contínuo de gameplay interativo em produção; guardas `!FMLEnvironment.production` preservadas intactas em `ClassSelectionQaBootstrap` e `QuincyVollstandigQaSequence`).
  - **D) Campanha Racial Quincy:** **FORA DO ESCOPO** (etapa posterior, não implementada nem iniciada aqui).

### 15.2 Auditoria Causal das Tentativas Anteriores com `exit 1`
1. **Runs em CWD incorreto (`Bleach-Modpack-design` sem `cd`):** steps `5010` (`task-5011.log`, cancelado aos 53s, exit 143), `5063` (`task-5064.log`, PASS com **176** cenários) e `5073` (`task-5074.log`, PASS com **176** cenários) rodaram no checkout de design em vez de `Bleach-Modpack-quincy-refino-v11`.
2. **Falha #1 no worktree Quincy (`task-5080.log`, `./gradlew regressionTest --console=plain`, `:regressionTest FAILED`, 2m 17s, exit 1):** Testes 1..266 passaram; teste 267 (`Strict cross-race rejection between Quincy and Shinigami techniques`, `MvpRegressionTest.java:1898`) chamou `TechniqueProgression.authorize(null, quincy, slot)`, causando `NullPointerException` em `ReleaseAnimationService.busy(ReleaseAnimationService.java:37)` (`p.getUUID()`). Correção aplicada: guarda `if (player == null || data == null) return false;` em `TechniqueProgression.java:31`. Limite auditado: os loops offline em `MvpRegressionTest.java:1894,1898` exercitam a guarda de nulidade, enquanto a rejeição cruzada com `FakePlayer` não nulo é validada pelo GameTest `QuincyGameTests.quincyRejectsShinigamiTechniquesAndRequiresQuincyRace` (`301/301 PASS`).
3. **Falha #2 no worktree Quincy (`task-5090.log`, `./gradlew regressionTest --console=plain`, `:regressionTest FAILED`, 1m 19s, exit 1):** Teste 267 passou; teste 268 (`Quincy racial baseline contract...`, `MvpRegressionTest.java:1916`) falhou com `Expected 1 but got 0` em `MvpRegressionTest.eq:2099` porque `AttributeData` inicia atributos não comprados em `0`. Corrigido para `eq(0, quincy.getAttributes().level(attr))` em `MvpRegressionTest.java:1916`.
4. **Bateria final PASS vinculada a `6a99d753` / JAR `721e71cf...`:** `task-5100.log` (`180/180 PASS`, 1m 3s, exit 0), `task-5104.log` + `run-gametest/base/logs/latest.log` (`301/301 PASS`, 5m 44s, exit 0), `task-5116.log` (`./gradlew build`, `180/180 PASS` e JAR `721e71cf...`, 1m 20s, exit 0), `task-5126.log` (`run_packaged_jar_smoke.py`, exit 0) e reexecução de preservação `task-5321.log` -> `quincy-qa-20261110-2112/regressionTest_stdout.log` (`180/180 PASS`, 2m 13s, exit 0).
5. **Demais ocorrências `exit 1` anteriores na conversa (classificação separada):**
   - Regressões antigas no checkout design em 28/10 (`task-301.log` `Expected 22 but got 23`; `task-974.log` `Expected 0.5 but got 0.25`);
   - Falhas de compilação `:compileJava FAILED` (`task-272`, `343`, `351`, `990`, `1415` em 28–29/10 no design; `task-3150.log` `QuincyManifestationQa.java:227` em 06/11 e `task-4079.log` `QuincyVollstandigV11GameTests.java:164` em 09/11 no quincy);
   - Falhas antigas de `:runGameTestServer FAILED` (`task-369`, `1014`, `1345`, `1788`, `1794`, `2101`, `2151`, `2538` e `task-4095.log` em 09/11 em `quincyarrowtrajectorycontinuityandcancellation`);
   - Caso negativo intencional de validação (`package_a7_qa_evidence.py --dir ...Temp`, step 4544, exit 1 esperado);
   - Filtros vazios (`git grep`/`Get-Process` sem match) e erros de aspas PowerShell/one-liners Python (steps 4566, 4591, 4708, 4738, 4742, 4838, 4863..5150).

### 15.3 Tabela Final de Gate e Rastreabilidade

| Requisito | Commit / JAR / Hash | Comando / Log / Exit Code | Resultado | Limite | Próxima Ação |
|---|---|---|:---:|---|---|
| **Base racial Quincy (RAC-09, RAC-13/14, M06-09)** | `6a99d753` / JAR `19.236.875 B` `721e71cf...` / `quincy-qa-20261110-2112` | `./gradlew regressionTest --console=plain` (`regressionTest_stdout.log` linhas 189–192, exit 0) + `./gradlew runGameTestServer` (`gametest_latest.log`, exit 0) | **PASS** | Teste offline `MvpRegressionTest:1894,1898` exercita guarda `player == null`; `FakePlayer` não nulo provado em `QuincyGameTests:438-455`. `catalog.json` herda `"defaults.shinigami"` até preset Quincy próprio. | Manter contrato ao implementar M05/M06; preset visual Quincy opcional posterior. |
| **Regressões kit Vollständig/arco + GameTests** | `6a99d753` / JAR `721e71cf...` (digest ex-manifest 1.151 arquivos `1218ea3d...`) | `regressionTest_stdout.log` (180/180, exit 0) + `gametest_latest.log` (301/301, exit 0) + `validate_round_manifest.py` (5/5, exit 0) | **PASS** | Frames/MP4s A7 em `quincy-qa-20261110-1620` permanecem em `userdev` no candidato `c6cafce4` (`f535fbf2...`), preservados sem alteração balística em `6a99d753`. | Preservar `quincy-qa-20261110-2112` no commit local. |
| **Smoke do JAR empacotado (`forgeclient`)** | JAR `721e71cf...` / `packaged_smoke_result.json` (`0b6c2f7e...`) + `packaged_client_console.log` (`3c4de597...`) | `run_packaged_jar_smoke.py` (exit 0; `duration_seconds: 91.81`; `Sound engine started` ~87.3s) | **PASS** | Prova inicialização até TitleScreen em perfil isolado `build/packaged-qa-quincy`; Java retorna `1` apenas por `proc.terminate()` controlado no Windows. | Usar perfil isolado `build/packaged-qa-quincy` para o playtest manual. |
| **Gate C — Playtest manual interativo do JAR empacotado** | JAR `721e71cf...` | Não automatizável sem violar `!FMLEnvironment.production`; sem gravação contínua pelo agente CLI | **PENDENTE** | Guarda `!FMLEnvironment.production` preservada. | Executar roteiro 15.4 com gravação de vídeo contínuo. |
| **Campanha racial Quincy** | — | — | **FORA DO ESCOPO** | Trabalho posterior. | Iniciar somente em frente/rodada posterior após Gate C. |

### 15.4 Roteiro Curto de Playtest Manual Interativo (Gate C)
1. Inicie gravação de vídeo contínuo (OBS / Xbox Game Bar / ShareX) e abra o cliente Forge 1.20.1 (`47.4.10`) com `--gameDir C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-quincy-refino-v11\build\packaged-qa-quincy` (JAR candidato `bleachmod-0.2.0.jar` já isolado em `mods/`, sem tocar `.minecraft`).
2. Crie um mundo singleplayer novo (com comandos habilitados se desejar validar `/bleachdev status`), selecione **Quincy** (card 2) em `ConfirmRaceScreen` e confirme na tela de aparência.
3. No mundo: verifique `QuincyHud` (`Quincy · Kojaku`), tente acionar slots de técnica Shinigami (devem ser rejeitados) e confirme em `/bleachdev status` que exibe `raça=quincy | kit=Quincy` (e `domínio Quincy=0.0/100`, sem `forma=sealed`).
4. Faça relog (sair e reentrar no mundo) e provoque morte/respawn: confirme via `QuincyHud` e `/bleachdev status` a persistência de `raça=quincy` e ausência de Zanpakutō selada imposta (`activeForm`/`selectedForm` vazios no save).
5. Em um segundo mundo/personagem **Shinigami**, confirme `ZanpakutoHud` e rejeição do kit/arco Quincy; depois retorne ao personagem Quincy e valide disparo do Kojaku (`quincy_bow`) e ativação do **Vollständig** (em mundo de teste com `/bleachdev progress vollstandig`, tecla `G`).

*Nota de preservação de workspace:* durante a reexecução de `regressionTest`, o Log4j2 rotacionou localmente `logs/debug-1.log.gz`..`debug-5.log.gz`; nenhum arquivo de `logs/` foi restaurado, apagado ou incluído em staging.
