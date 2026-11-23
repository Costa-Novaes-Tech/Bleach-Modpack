# Hyōrinmaru — Guia Canônico Vigente

> **Frente Antigravity C — Documento Canônico de Poder e Combate: Hyōrinmaru**  
> **Status:** `vigente` | **Data:** 09/11/2026 | **Base Técnica:** `Feature-Poderes-bankais` (`662239f1`)  
> **Fontes Primárias Integradas:** [17-plano-hyorinmaru-hitsugaya.md](historico/hyorinmaru/17-plano-hyorinmaru-hitsugaya.md), [88-revisao-kit-hyorinmaru-hidra-erupcao-storyboards-2026-10-21.md](historico/hyorinmaru/88-revisao-kit-hyorinmaru-hidra-erupcao-storyboards-2026-10-21.md), [96-sincronizacao-e-correcao-cinematica-hyorinmaru-2026-10-22.md](historico/hyorinmaru/96-sincronizacao-e-correcao-cinematica-hyorinmaru-2026-10-22.md), [97-integracao-experimental-cabeca-v3-hidra-2026-10-22.md](historico/hyorinmaru/97-integracao-experimental-cabeca-v3-hidra-2026-10-22.md), [99-adequacao-pescoco-e-escamas-hidra-2026-10-23.md](historico/hyorinmaru/99-adequacao-pescoco-e-escamas-hidra-2026-10-23.md), [123-antigravity-hyorinmaru-modelo-rig-2026-10-26.md](historico/hyorinmaru/123-antigravity-hyorinmaru-modelo-rig-2026-10-26.md), [124-antigravity-hyorinmaru-animacao-integracao-2026-10-26.md](historico/hyorinmaru/124-antigravity-hyorinmaru-animacao-integracao-2026-10-26.md).

---

## 1. Identidade e Filosofia do Elemento Gelo

Hyōrinmaru é a Zanpakutō de gelo de maior prestígio na Soul Society. Diferente de poderes que apenas invocam blocos estáticos de gelo, o conceito de Hyōrinmaru baseia-se na manipulação da umidade atmosférica (*Tenkawa*) para esculpir constructos vivos de gelo translúcido na forma de dragões serpenteantes:

1. **Shikai (*Sōten ni Zase, Hyōrinmaru — Sente-se nos Céus Congelados*):**
   - A katana ganha uma corrente de Reishi com lâmina em forma de lua crescente acoplada ao cabo.
   - Os golpes cortantes estendem um arco de gelo líquido que congela instantaneamente tudo o que toca, estendendo o alcance corpo a corpo em até 5 blocos.
2. **Bankai (*Daiguren Hyōrinmaru — Grande Lótus Vermelho Carmesim*):**
   - O gelo envolve o braço direito do usuário, transformando-o na cabeça de um dragão de gelo.
   - Manifestam-se duas grandes asas de gelo articuladas nas costas, uma cauda segmentada e três flores de gelo flutuantes compostas por 12 pétalas no total (4 pétalas cada), que funcionam como contagem regressiva de sustentação e maturação da Bankai.

---

## 2. Modelo 3D da Hidra / Dragão de Gelo e Rig GeckoLib

O constructo gigante de Hyōrinmaru é um modelo customizado articulado para cinemáticas de impacto e baforada:

### 2.1 Especificações da Cabeça v3 e Escamas

- **Arquivo de Modelo:** `tools/models/lab/hyorinmaru_hydra_v3.bbmodel`.
- **Evolução Anatômica:**
  - *Cabeça v1/v2:* Geometria monolítica excessivamente angular com peso rígido no osso da mandíbula.
  - *Cabeça v3 (Homologada em 22/10):* Focinho afilado com 8 presas cristalinas, mandíbula inferior articulada com abertura angular de até 42° sem colisão de polígonos com o palato, e 3 camadas de placas de escamas dorsais sobrepostas (`97-integracao-experimental-cabeca-v3-hidra-2026-10-22.md`).
- **Pescoço Segmentado:** 5 ossos encadeados (`neck_0` a `neck_4`) com restrição de curvatura a no máximo 18° por articulação, garantindo torção orgânica durante o arco de ataque sem quebras visuais de vértices (`99-adequacao-pescoco-e-escamas-hidra-2026-10-23.md`).

### 2.2 Animações e Sincronização Cinemática

- **Baforada Congelante (*Ryūsenka*):** A mandíbula abre no tick 12, acumulando partículas de névoa densa na garganta; no tick 20 dispara um feixe cônico de cristais de gelo que se expande por 16 blocos em linha reta, aplicando o efeito `bleachmod:freeze` e criando picos efêmeros de gelo no solo.
- **Asas de Gelo (*Daiguren Wings*):** Rig com 6 segmentos de penas glaciais transparentes. O canal de emissão usa textura de ruído fractal para simular a refração de luz através do gelo cristalino.

---

## 3. Clima Sincronizado, Áudio e Compatibilidade

### 3.1 Clima Local (*Weather Isolation*)

- O mod introduz um volume isolado de tempestade de neve em torno do jogador durante a Bankai, reduzindo a visibilidade com névoa volumétrica cinza-azulada e gerando partículas de granizo em queda vertical.
- *Isolamento de Servidor:* Para evitar lag em servidores multiplayer, a tempestade é simulada como um efeito visual client-side com verificação de colisão leve, sem alterar o bioma vanilla global (`91-hidra-robusta-explosoes-clima-local-2026-10-22.md`).

### 3.2 Áudio e Efeitos Sonoros

- Stems master PCM gravados para a Bankai: estalo de cristalização instantânea (0,4 s), rugido profundo do dragão com ressonância metálica (2,1 s) e estilhaçamento de gelo no impacto (`92-audio-hyorinmaru-transformacao-gelo-temporario-2026-10-22.md`).

---

## 4. Rastreabilidade e Histórico de Revisões

| Arquivo Fonte | Data | Decisão Extraída / Papel | Status |
|---|---|---|---|
| [`17-plano-hyorinmaru-hitsugaya.md`](historico/hyorinmaru/17-plano-hyorinmaru-hitsugaya.md) | 06/10/2026 | Arquitetura inicial do kit de combate Hitsugaya | `histórico útil` |
| [`86-prototipo-hyorinmaru-hidra-baforada-transformacao-2026-10-21.md`](historico/hyorinmaru/86-prototipo-hyorinmaru-hidra-baforada-transformacao-2026-10-21.md) | 21/10/2026 | Primeiro protótipo de baforada e geometria de cabeça | `superado por v3` |
| [`96-sincronizacao-e-correcao-cinematica-hyorinmaru-2026-10-22.md`](historico/hyorinmaru/96-sincronizacao-e-correcao-cinematica-hyorinmaru-2026-10-22.md) | 22/10/2026 | Sincronização entre o áudio da Bankai e a animação do dragão | `vigente` (incorporado) |
| [`97-integracao-experimental-cabeca-v3-hidra-2026-10-22.md`](historico/hyorinmaru/97-integracao-experimental-cabeca-v3-hidra-2026-10-22.md) | 22/10/2026 | Homologação da cabeça v3 e textura translúcida | `vigente` (incorporado) |
| [`99-adequacao-pescoco-e-escamas-hidra-2026-10-23.md`](historico/hyorinmaru/99-adequacao-pescoco-e-escamas-hidra-2026-10-23.md) | 23/10/2026 | Rig dos 5 ossos do pescoço e distribuição de peso | `vigente` (incorporado) |
| [`123-antigravity-hyorinmaru-modelo-rig-2026-10-26.md`](historico/hyorinmaru/123-antigravity-hyorinmaru-modelo-rig-2026-10-26.md) | 26/10/2026 | Validação do rig no GeckoLib 4 e coordenadas de export | `vigente` (incorporado) |
| [`124-antigravity-hyorinmaru-animacao-integracao-2026-10-26.md`](historico/hyorinmaru/124-antigravity-hyorinmaru-animacao-integracao-2026-10-26.md) | 26/10/2026 | Integração do controller de animação com estados de voo | `vigente` (incorporado) |
