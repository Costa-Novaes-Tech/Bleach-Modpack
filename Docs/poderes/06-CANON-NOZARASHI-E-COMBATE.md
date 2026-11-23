# Nozarashi e Mecânicas Universais de Combate — Guia Canônico Vigente

> **Frente Antigravity C — Documento Canônico de Poder e Combate: Nozarashi e Sistema Base**  
> **Status:** `vigente (Zaraki 100% preservada intacta)` | **Data:** 09/11/2026 | **Base Técnica:** `Feature-Poderes-bankais` (`662239f1`)  
> **Fontes Primárias Integradas:** [31-stamina-corrida-2026-10-13.md](historico/combate/31-stamina-corrida-2026-10-13.md), [33-progressao-stamina-bainhas-saque-2026-10-13.md](historico/combate/33-progressao-stamina-bainhas-saque-2026-10-13.md), [36-kit-nozarashi-berserk-mode-2026-10-15.md](historico/combate/36-kit-nozarashi-berserk-mode-2026-10-15.md), [37-esquiva-direcional-stamina-2026-10-15.md](historico/combate/37-esquiva-direcional-stamina-2026-10-15.md), [39-voz-bankai-zaraki-2026-10-18.md](historico/combate/39-voz-bankai-zaraki-2026-10-18.md), [63-integracao-main-zaraki-aparencia-historia-2026-10-19.md](historico/combate/63-integracao-main-zaraki-aparencia-historia-2026-10-19.md).

---

## 1. Cláusula de Preservação: Nozarashi e Kenpachi Zaraki

Por determinação estrita da equipe de liderança do projeto:
> **A especificação e o kit de Kenpachi Zaraki / Nozarashi permanecem 100% intactos.** Nenhuma rotina automatizada tem permissão para refatorar, rebalancear ou alterar as animações e assets homologados de Zaraki.

### 1.1 Filosofia do Kit Nozarashi

- **Conceito Central:** Poder destrutivo bruto absoluto, sem manipulação de kido, projéteis ou ilusões. Cada golpe possui peso massivo, ignorando armaduras convencionais e gerando ondas de choque cinéticas.
- **Shikai (*Nomeie / Nonoshire, Nozarashi*):** A lâmina gasta e lascada transforma-se em um machado/cutelo colossal com borda serrilhada e faixa branca amarrada no cabo. Ataques verticais partem blocos e criam fendas no terreno.
- **Modo Berserk (Bankai Primitiva):** A pele do guerreiro torna-se vermelha como brasa, chifres pontiagudos de Reiatsu emergem da testa e a espada quebra os limites do corpo humano, multiplicando a velocidade de ataque ao custo de sangramento contínuo por sobrecarga muscular (`36-kit-nozarashi-berserk-mode-2026-10-15.md`).
- **Áudio de Bankai:** Vozes guturais gravadas e homologadas para a ativação do modo Berserk (`39-voz-bankai-zaraki-2026-10-18.md`).

---

## 2. Mecânicas Universais de Combate e Movimento

O modpack implementa camadas compartilhadas de movimentação e combate que servem de alicerce para todas as Zanpakutō e classes:

### 2.1 Sistema de Stamina e Recuperação

- **Barra de Stamina:** Recurso universal renderizado sobre a barra de vida (`31-stamina-corrida-2026-10-13.md`).
- **Custos de Ação:**
  - *Corrida Contínua:* Drena 2 pontos por segundo.
  - *Esquiva Direcional:* Drena 15 pontos por ativação.
  - *Ataques Pesados Better Combat:* Drenam de 10 a 25 pontos conforme o peso da arma.
  - *Bloqueio Perfeito:* Drena stamina proporcional ao dano interceptado sem consumir vida.
- **Penalidade de Exaustão:** Ao atingir zero stamina, o jogador entra em estado de estafa por 3,0 segundos (velocidade de movimento reduzida em 40% e impossibilidade de esquivar).

### 2.2 Esquiva Direcional (*Directional Step / Shunpo Básico*)

- **Acionamento:** Tecla dedicada de esquiva (`Alt` ou `Tecla customizada`). A direção é determinada pelas teclas direcionais ativas (`W`, `A`, `S`, `D`), permitindo recuo lateral ou diagonal (`37-esquiva-direcional-stamina-2026-10-15.md`).
- **Janela de Invulnerabilidade (*i-frames*):** 4 ticks (0,20 s) de proteção total contra danos físicos no ápice do salto.

### 2.3 Armas Indestrutíveis e Bainhas Homologadas

- **Durabilidade Infinita:** Todas as Zanpakutō canônicas e a Asauchi possuem a flag `Unbreakable: 1b`, eliminando o desgaste do sistema de ferramentas vanilla. A eficácia da arma escala exclusivamente com o Reiryoku e a maestria espiritual do jogador.
- **Saque e Bainha Curva (Ciclo 36):** A inclinação e a proporção da bainha na cintura foram calibradas para um ângulo de 35° afunilado, garantindo alinhamento anatômico com o quadril vanilla tanto em repouso quanto na corrida (`33-progressao-stamina-bainhas-saque-2026-10-13.md`).

---

## 3. Rastreabilidade e Histórico de Revisões

| Arquivo Fonte | Data | Decisão Extraída / Papel | Status |
|---|---|---|---|
| [`31-stamina-corrida-2026-10-13.md`](historico/combate/31-stamina-corrida-2026-10-13.md) | 13/10/2026 | Arquitetura inicial do sistema de stamina e hud | `vigente` (incorporado) |
| [`33-progressao-stamina-bainhas-saque-2026-10-13.md`](historico/combate/33-progressao-stamina-bainhas-saque-2026-10-13.md) | 13/10/2026 | Homologação da bainha curva e proporção do saque | `vigente` (incorporado) |
| [`36-kit-nozarashi-berserk-mode-2026-10-15.md`](historico/combate/36-kit-nozarashi-berserk-mode-2026-10-15.md) | 15/10/2026 | Especificação técnica do modo Berserk de Nozarashi | `vigente` (preservada intacta) |
| [`37-esquiva-direcional-stamina-2026-10-15.md`](historico/combate/37-esquiva-direcional-stamina-2026-10-15.md) | 15/10/2026 | Calibração dos i-frames da esquiva direcional | `vigente` (incorporado) |
| [`39-voz-bankai-zaraki-2026-10-18.md`](historico/combate/39-voz-bankai-zaraki-2026-10-18.md) | 18/10/2026 | Master de voz e gatilho de áudio de Bankai | `vigente` (incorporado) |
| [`63-integracao-main-zaraki-aparencia-historia-2026-10-19.md`](historico/combate/63-integracao-main-zaraki-aparencia-historia-2026-10-19.md) | 19/10/2026 | Integração de modelo e lore de Zaraki no modpack | `vigente` (preservada intacta) |
