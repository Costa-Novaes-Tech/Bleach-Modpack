# Ryūjin Jakka — Guia Canônico Vigente

> **Frente Antigravity C — Documento Canônico de Poder e Combate: Ryūjin Jakka**  
> **Status:** `vigente` | **Versão de Referência:** v16 (acabamento e perfis Forge) + revisão de 09/11/2026  
> **Fontes Primárias Integradas:** [v14e](historico/ryujin/ryujin-v14e-olho-frontal-cinzas-2026-11-07.md), [áudio 15 s](historico/ryujin/ryujin-audio-15s-integracao-local-2026-11-07.md), [matriz v16](historico/ryujin/ryujin-v16-acabamento-e-perfis-forge-2026-11-07.md), [playtest v16](historico/ryujin/ryujin-v16-playtest-cliente-2026-11-07.md), [revisão de lore/visual 09/11](revisao-ryujin-antigravity-lore-2026-11-09.md) e [branch de teste de mods](historico/ryujin/ryujin-branch-teste-mods.md).

---

## 1. Cena e Marcos Visuais da Bankai

A Bankai *Zanka no Tachi* opera sob uma linha do tempo estrita de 300 ticks (15,0 segundos a 20 TPS), estruturada em seis marcos cinemáticos verificados no cliente Forge 1.20.1:

```
Tick:  0         40        70   72        112               176     202     220         270     300
Fase: [Pré-aquec.] [Voz Bankai] [Sol/Paredão] [Pico Sustentado]  [Absorção] [Selo] [Zanka no Tachi] [Retorno] [Fim]
Câm.: [Third Front] --------> [Abertura 7.0b / FOV 66°] ------> [Transição] -> [Close Lâmina / Cinzas] -> [Controle]
```

### 1.1 Cronograma dos Marcos

1. **Tick 0–40 (Pré-aquecimento e Ignicão):** A câmera assume `THIRD_PERSON_FRONT`. A lâmina vibra com emissão térmica inicial. No tick 40, inicia a janela de voz "Bankai" (duração nominal de 1,813 s).
2. **Tick 70–72 (Explosão e Formação Solar):** O núcleo solar e a coroa são instanciados. Entram a propagação de calor, os estalos e o rugido em três camadas independentes de partículas e áudio.
3. **Tick 112 (Pico de Sustentação):** Ponto de controle visual máximo. O sol atinge expansão completa com 278 cartões, 192 partículas próprias e luz dinâmica ativa.
4. **Tick 176–202 (Absorção Térmica e Confinamento):** Fogo lateral e estalos iniciam dissipação; a tempestade de fogo é sugada para o gume da katana. O rugido arrefece até o corte do selo.
5. **Tick 202 (Selo de Cinzas):** O selo térmico encerra a emissão solar e o fogo disperso. Inicia a coluna ascendente de cinzas frias (`seal_ash`), ancorada na lâmina entre a guarda e a ponta.
6. **Tick 220–270 (Zanka no Tachi e Close-up):** A fala "Zanka no Tachi" (1,877 s) dispara no tick 220. A câmera aproxima-se da katana carbonizada e das cinzas em dispersão vertical.
7. **Tick 270–300 (Transição de Retorno e Limpeza):** No tick 270 inicia o recuo suave de câmera; no tick 300 o controle do jogador é devolvido em primeira pessoa, confirmando descarte de todas as entidades visuais residuais.

### 1.2 Rosto, Olho e Textura Anatômica

- **Mapeamento UV Vanilla:** A face frontal da cabeça do jogador ocupa 8×8 texels em `(8, 8)` da skin 64×64. O olho direito localiza-se nos texels $U=9\text{--}10, V=12$.
- **Coordenadas Locais:** No espaço da cabeça, o centro aprovado situa-se em $X=-2/16$, $Y=-3,5/16$, $Z=-4,5/16$ (camada externa vanilla).
- **Geometria da Chama:** Base emissiva de $2\times 1$ pixels com 10 chamas e 6 segmentos de rastro. A cauda conecta-se à têmpora anatômica direita, medindo 0,54 bloco de comprimento e 0,076 bloco de largura inicial, com face cruzada para volume volumétrico em perfil ([frame t039](qa/codex/v16-eye-profile-20261107/screenshots/frame-t039.png)). O fade conclui no tick 202.

### 1.3 Enquadramento de Câmera e Proteção de Colisão

- **Câmera Panorâmica Aprovada (Tick 112):** Distância reduzida de 14,2 para **7,0 blocos**, altura ajustada de 9,0 para **2,1 blocos**, FOV de **66°** (em substituição ao antigo de 80°). O enquadramento posiciona o observador à frente na altura dos olhos com leve contrapicado, mantendo o jogador com presença substancial (quase o triplo da altura visual do v14d) e o disco solar legível.
- **Tolerância de Parede:** Em cenários confinados, o traçado de raios de colisão mantém a câmera à frente do jogador sem atravessar blocos sólidos; a margem inferior é calibrada para que os pés tangenciem o limite útil inferior sem corte abrupto ([frame parede](qa/codex/v16-near-wall-20261107/screenshots/frame-t112.png)).

### 1.4 Diagnóstico da Lâmina e Ajuste Visual (Revisão 09/11)

- **Oclusão no Tick 84:** Durante o playtest do perfil integrado, identificou-se que labaredas largas do fogo translúcido cruzavam o primeiro plano da arma no quadro 84, ocultando o contorno da lâmina. A legibilidade recupera-se plenamente no quadro 208 quando o calor confina-se ao gume.
- **Solução Canônica em Andamento:**
  1. *Máscara de Profundidade:* Proteger a silhueta da guarda e do gume no buffer de profundidade, impedindo que partículas translúcidas da base sobreponham o contorno metálico.
  2. *Deslocamento Térmico:* Mover o volume principal de calor para trás ou para além das bordas laterais da lâmina, preservando línguas curtas aderidas ao fio.
  3. *Contraste Solar:* Faixa de fumaça grafite suave atrás da coroa solar e acima do paredão para separar o contraste entre sol, chama e lâmina.

---

## 2. Áudio, Mixagem e Direitos Autorais

### 2.1 Especificações do Pacote Master (15 s)

A paisagem sonora é orientada pelo pacote master de 15 segundos gerado no ciclo v14e/v15 e auditado em `tools/audio/source`:

- **Arquivos:** 38 faixas em master PCM 48 kHz / 24-bit (14 stems isolados conferidos contra manifesto no ZIP com correspondência estrita de tamanho e SHA-256).
- **Vozes:** Stems mono `clean`: "Bankai" (1,813 s / 37 ticks) e "Zanka no Tachi" (1,877 s / 38 ticks).
- **Efeitos e Stems:**
  - *Pré-aquecimento:* Tick 0–40 (ganho discreto sob a voz).
  - *Explosão:* Tick 70 (ganho atenuado em -6 dB durante a janela vocal, recuperando em 5 ticks).
  - *Propagação e Estalos:* Tick 72–190.
  - *Rugido Solar:* Loop de 2,67 s com emenda contínua (desvio de amplitude normalizada $\approx 0,002$).
  - *Selo Térmico:* Duração de 0,88 s no tick 202.
  - *Cauda de Cinzas (`seal_ash`):* 4,88 s (tick 202 até o fim da cena).

### 2.2 Trilha B e Isolamento do `MusicManager`

- **Resource Packs:**
  - `RyujinAudio15Local.zip`: Contém vozes limpas, efeitos e a Trilha musical A.
  - `RyujinAudio15HeavyMusicLocal.zip`: Sobreposição contendo a **Trilha B** (versão orquestral pesada homologada).
- **Contrato de Governança com Áudio Vanilla:** A Bankai vincula-se ao canal de áudio `Música` do jogo. Ao disparar, o mod interrompe a faixa em reprodução do `MusicManager` vanilla (`Musics.GAME`), bloqueia novos disparos vanilla durante a cena e libera a retomada normal assim que a cena é concluída (`started=true blocked=true released=true canResume=true sliderPreserved=true`).
- **Níveis de Sinal Medidos (OpenAL Wave File Writer):** Pico máximo estéreo em **−7,55 dBFS na Trilha A** e **−7,74 dBFS na Trilha B**, com zero saturação (0 amostras ceifadas) em 321 frames gravados.

### 2.3 Status de Direitos e Licenciamento

- **Vozes:** Originais gravadas pelo usuário do projeto.
- **Efeitos e Trilha Sonora:** Produzidos via ferramentas de síntese/orquestração assistida (Manus), sem stems ou recortes diretos da trilha comercial do anime.
- **Escopo Autorizado:** Uso pessoal e experimental restrito ao modpack local; não distribuído comercialmente.

---

## 3. Renderização, Perfis Gráficos e Compatibilidade

### 3.1 Orçamento Geométrico e Efeitos Nativos

| Elemento | Configuração / Geometria | Orçamento Máximo |
|---|---|---|
| **Disco Solar** | Geometria contínua com 3 faixas curvas de 64 quadriláteros | 192 vértices articulados (`bleachmod.ryujinContinuousSolar`) |
| **Núcleo Solar** | Volume esférico central em gradiente de temperatura | 184 cubos emissivos |
| **Paredão de Chamas** | 54 cartões de fundo + 10 labaredas baixas + 6 plumas carvão | 70 cartões texturizados com física de terreno |
| **Partículas Próprias** | Cinzas frias, brasas e fumaça em suspensão | Máximo de 192 partículas simultâneas |
| **Luz Dinâmica** | Ponto de luz quente no jogador (Shimmer SSBO) | 1 fonte móvel centralizada |

### 3.2 Matriz de Perfis e Compatibilidade de Shaders

Testes executados no ambiente padronizado Forge 47.4.10, Java 17, resolução 1280×720:

1. **Shimmer 0.3.0 Solo (Perfil de Referência de Luz):**
   - *Comportamento:* Execução limpa nos modos ON e OFF.
   - *Iluminação no Terreno:* No tick 112, o canal vermelho na grama à direita atinge **78,3 níveis RGB com Shimmer ON** contra **38,5 com Shimmer OFF** ($\Delta = +39,8$ níveis). No tick 220, ambos convergem para 25,7.
   - *Limitação do Modelo:* A iluminação afeta primariamente o terreno opaco via SSBO; no modelo do personagem o contraste no peito registrou $+1,77$ contra $+23,28$ na geometria de blocos.
2. **Oculus 1.8.0 + Complementary Reimagined r5.2.2 (Perfil Shader):**
   - *Problema dos Passes Tradicionais:* O renderizador padrão de shaders ocultava as camadas translúcidas ou saturava o núcleo solar em 99,9% de branco puro.
   - *Solução por Composição Tardia (`shader-pack-post`):* O mod recompõe os cartões térmicos e o sol após o passe principal do Oculus. A área estourada cai de 99,9% para **0%**, preservando a textura das faixas e a coroa solar ([frame composto](qa/codex/v16-oculus-composite-night-20261107/screenshots/frame-t112.png)).
3. **Conflito Shimmer + Oculus e Solução de Bancada:**
   - A combinação padrão de Shimmer 0.3.0 com Oculus 1.7.0/1.8.0 disparava falha fatal `FabricBlockView` no Forge.
   - No checkout descartável de testes (`Bleach-Modpack-teste-mods`), a remoção das duas interfaces de Fabric em `WorldSlice` (Embeddium 0.3.31 local) e a separação dos IDs OpenGL permitiram que a Bankai rodasse completa com shader e iluminação ativos.
   - *Pendência Aberta:* Ocorrência ocasional de partículas pretas no perfil integrado com Complementary POTATO.

### 3.3 Métricas de Desempenho (Intel Iris Xe, 1280×720)

Janela de sustentação entre ticks 112 e 175 (sem gravação de vídeo concorrente):

| Perfil Testado | Geometria de Cartões | Partículas Próprias | Mediana p95 | Mediana p99 |
|---|---:|---:|---:|---:|
| **Shimmer HIGH** | 278 | 192 | **12,76 ms** | **14,02 ms** |
| **Shimmer LOW** | 124 | 192 | **12,94 ms** | **14,98 ms** |
| **Complementary POTATO** | 278 | 192 | **22,68 ms** | **26,16 ms** |

*Nota Técnica:* Reduzir cartões de 278 para 124 no preset LOW não trouxe ganho mensurável na Iris Xe, confirmando que o gargalo em shaders é fill-rate e overhead de amostragem, não contagem de vértices.

---

## 4. Kit de Combate, QA e Pendências

### 4.1 Habilidades da Bankai no Código

O kit de combate implementado em Java (`com.bleachmod.common.technique`) é composto por quatro habilidades essenciais:

1. **Higashi (Kyokujitsujin — Fio do Sol Nascente):** Concentração de todo o calor na ponta e no gume da katana. Não emite fogo outward; todo o dano é aplicado instantaneamente no contato físico, desintegrando defesas e deixando rastro de cinzas.
2. **Nishi (Zanka no Tachi, Nishi — Prisão do Sol Poente):** Aura corporal invisível de calor radiante extremo (15.000.000 °C) que consome projéteis e causa dano de proximidade contínuo.
3. **Minami (Kaka Jūman'okushi-Daisōjin — Exército dos Mortos):** Invocação de cinzas e esqueletos carbonizados das vítimas queimadas pela espada para engajar múltiplos alvos.
4. **Kita (Tenchi Kaijin — Céu e Terra Reduzidos a Cinzas):** Investida frontal com corte horizontal extremo que apaga matéria em linha reta a longa distância.

*Diretriz de Design Vigente:* O foco prioritário do refino visual é **Higashi**, alinhando o acabamento do gume à linguagem de calor concentrado estabelecida na cinemática da Bankai. Danos, caixas de colisão e tempos de recarga permanecem inalterados durante os testes visuais.

### 4.2 Status de Homologação e Testes

- **Regressões e GameTests:** **PASS** (187 regressões de combate/itens aprovadas; 296 GameTests do servidor de testes aprovados via `./gradlew check build runGameTestServer --offline`).
- **Matriz Empacotada:** 15 cenários de borda validados (retorno em primeira pessoa, jogador canhoto, colisão com paredes em 3 direções, relevo irregular, cancelamento manual e morte do operador).
- **Comandos de Reprodução Rápida:**

```powershell
# Execução do cliente de teste no perfil v14e (câmera frontal noturna)
.\gradlew.bat runClient -PshimmerPilot=true -PbenihimeQa=true -PcinematicQaFast=true -PryujinBankaiQa=true -PryujinBankaiQaCase=1 -PryujinV14Pilot=true -PryujinVisualQaProfile=v14e-final-night -PqaAutoExit=true --offline --console=plain

# Execução da matriz completa v16 de acabamento
python -B tools/visual_lab/ryujin_matrix.py v16-shimmer-prova --jar build/libs/bleachmod-0.2.0-v16-composite.jar --profile shimmer --solar continuous --bloom --heat --music-probe
```

### 4.3 Pendências Ativas Registradas

1. **Oclusão da Espada (Quadro 84):** Isolar e mascarar camadas térmicas da base para impedir que as labaredas encubram o gume no primeiro terço da animação.
2. **Iluminação Shimmer em Entidades:** Ampliar a ponte do Shimmer para que a luz de 15.000.000 °C atinja modelos de entidade (skin/armadura) com intensidade proporcional ao terreno opaco.
3. **Eliminação de Partículas Pretas:** Sanar a geração de artefatos pretos de partículas no passe integrado Oculus/Complementary POTATO.
4. **Validação Multiplayer:** Execução em servidor dedicado com observador conectado e verificação de áudio/VFX em segunda perspectiva remota.

---

## 5. Rastreabilidade e Histórico de Revisões

Os ensaios e decisões deste guia canônico consolidam as seguintes fontes históricas de `Docs/poderes`:

| Ciclo / Arquivo Fonte | Data | Decisão ou Evidência Extraída | Status Atual |
|---|---|---|---|
| [`ryujin-v14e-olho-frontal-cinzas-2026-11-07.md`](historico/ryujin/ryujin-v14e-olho-frontal-cinzas-2026-11-07.md) | 07/11/2026 | Enquadramento frontal (7.0b / FOV 66°), cinzas da lâmina no selo | `vigente` (incorporado) |
| [`ryujin-audio-15s-integracao-local-2026-11-07.md`](historico/ryujin/ryujin-audio-15s-integracao-local-2026-11-07.md) | 07/11/2026 | Master 15 s, vozes clean nos ticks 40/220, packs locais | `vigente` (incorporado) |
| [`ryujin-v16-acabamento-e-perfis-forge-2026-11-07.md`](historico/ryujin/ryujin-v16-acabamento-e-perfis-forge-2026-11-07.md) | 07/11/2026 | Matriz de 15 cenários, Shimmer vs Oculus r5.2.2 pós-composição | `vigente` (incorporado) |
| [`revisao-ryujin-antigravity-lore-2026-11-09.md`](revisao-ryujin-antigravity-lore-2026-11-09.md) | 09/11/2026 | Parecer da lâmina no tick 84/208, profundidade atrás do sol, foco Higashi | `vigente` (incorporado) |
| [`ryujin-olho-paredao-trilha-b-2026-11-07.md`](historico/ryujin/ryujin-olho-paredao-trilha-b-2026-11-07.md) | 07/11/2026 | Plano de 10 labaredas baixas e isolamento da Trilha B | `histórico útil` |
| [`ryujin-v13-sol-continuo-acabamento-2026-11-06.md`](historico/ryujin/ryujin-v13-sol-continuo-acabamento-2026-11-06.md) | 06/11/2026 | Malha de 3 faixas contínuas de 64 quadriláteros | `histórico útil` |
| [`ryujin-v12-luz-distribuicao-desempenho-2026-11-06.md`](historico/ryujin/ryujin-v12-luz-distribuicao-desempenho-2026-11-06.md) | 06/11/2026 | Medições de FPS na Iris Xe e redução de draw calls | `histórico útil` |
| [`ryujin-v11-bateria-testes-roadmap-divisao-2026-11-06.md`](historico/ryujin/ryujin-v11-bateria-testes-roadmap-divisao-2026-11-06.md) | 06/11/2026 | Divisão de trabalho e isolamento de dependências | `histórico útil` |
| [`ryujin-v10-duracao-sustentacao-sol-2026-11-05.md`](historico/ryujin/ryujin-v10-duracao-sustentacao-sol-2026-11-05.md) | 05/11/2026 | Definição da sustentação solar em 300 ticks | `histórico útil` |
| [`ryujin-camera-v8-qa-2026-11-05.md`](historico/ryujin/ryujin-camera-v8-qa-2026-11-05.md) | 05/11/2026 | Primeira câmera cinematográfica com amortecimento | `superado por v14e` |
| [`104-ryujin-bankai-sol-selamento-report.md`](historico/ryujin/104-ryujin-bankai-sol-selamento-report.md) | 25/10/2026 | Ensaio inicial de selamento e primeiros storyboards | `histórico útil` |
| [`76-ryujin-investida-rajada-refinamento-2026-10-20.md`](historico/ryujin/76-ryujin-investida-rajada-refinamento-2026-10-20.md) | 20/10/2026 | Refinamento de rajadas e labaredas em leque do ciclo 76 | `histórico útil` |
| [`57-prototipos-correcao-visual-ryujin-2026-10-17.md`](historico/ryujin/57-prototipos-correcao-visual-ryujin-2026-10-17.md) | 17/10/2026 | Painel de movimentos e primeiro selo Bankai do ciclo 57 | `histórico útil` |
| [`06-plano-kit-ryujin-jakka.md`](historico/ryujin/06-plano-kit-ryujin-jakka.md) | 03/10/2026 | Arquitetura inicial do kit de combate Shinigami | `histórico útil` |
