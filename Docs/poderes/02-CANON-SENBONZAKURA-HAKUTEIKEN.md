# Senbonzakura e Shūkei: Hakuteiken — Guia Canônico Vigente

> **Frente Antigravity C — Documento Canônico de Poder e Combate: Senbonzakura**  
> **Status:** `vigente` | **Data:** 09/11/2026 | **Base Técnica:** `Feature-Poderes-bankais` (`662239f1`) e `codex/senbon-hakuteiken-blockbench` (`25a40371`)  
> **Fontes Primárias Integradas:** [101-senbonzakura-kageyoshi-cinematica-e-arte-conceitual-2026-10-23.md](historico/senbonzakura/101-senbonzakura-kageyoshi-cinematica-e-arte-conceitual-2026-10-23.md), [109-senbonzakura-better-combat-e-redesenho-hakuteiken-2026-10-26.md](historico/senbonzakura/109-senbonzakura-better-combat-e-redesenho-hakuteiken-2026-10-26.md), [135-antigravity-senbon-correcao-katana-combo-2026-10-27.md](historico/senbonzakura/135-antigravity-senbon-correcao-katana-combo-2026-10-27.md), [146-relatorio-auditoria-qa-senbon-s1-2026-10-27.md](historico/senbonzakura/146-relatorio-auditoria-qa-senbon-s1-2026-10-27.md), [revisao-corretiva-garden-senbon-2026-11-02.md](historico/senbonzakura/revisao-corretiva-garden-senbon-2026-11-02.md).

---

## 1. Arquitetura da Zanpakutō: Shikai e Bankai

Senbonzakura opera sob a filosofia de desmaterialização da lâmina em miríades de fragmentos cortantes microscópicos que refratam a luz como pétalas de cerejeira (*sakura*):

1. **Shikai (*Chire, Senbonzakura*):** A lâmina da katana dissolve-se a partir da ponta ao comando vocal. O punho permanece empunhado pelo Shinigami, enquanto a nuvem de lâminas telecontroladas varre a área à frente em trajetórias circulares e convergentes.
2. **Bankai (*Senbonzakura Kageyoshi*):** Byakuya solta a katana verticalmente no chão, que afunda criando ondas concêntricas de energia espiritual. Duas fileiras paralelas de lâminas colossais emergem da terra e desintegram-se simultaneamente em bilhões de lâminas-pétalas.
3. **Forma Definitiva (*Shūkei: Hakuteiken — Espada do Imperador Branco*):** A dispersão total das pétalas é condensada e comprimida em uma lâmina única de cor branca pura incandescente, manifestando asas plumadas de reiatsu nas costas do guerreiro e uma auréola superior de energia.

---

## 2. Coreografia de Combate e Sucessor do Prompt 114

### 2.1 Resolução da Ordem Passada (Prompt 114)

O histórico documento `114-prompt-antigravity-senbon-combate-2026-10-26.md` foi um pedido de execução pontual que esboçava uma rotina provisória de 3 golpes. **Ele não é a especificação vigente.** O seu sucessor canônico e comprovado em código Java e Better Combat reside na classe `SignatureChoreography.java` e nas animações homologadas nos ciclos 129 a 151:

```
[Golpe 1: Diagonal Descendente] ──> [Golpe 2: Retorno de Fio Invertido] ──> [Golpe 3: Estocada Perfurante]
(senbonzakura_diagonal.json)        (senbonzakura_return.json)               (senbonzakura_thrust.json)
```

### 2.2 Especificação dos Três Golpes Canônicos

1. **Golpe 1 — Corte Diagonal Descendente (`senbonzakura_diagonal.json`):**
   - *Execução:* O operador avança a perna guia e desfere um corte angular de 45° de cima para baixo.
   - *Comportamento:* A lâmina física gera um rastro contínuo de pétalas que amplia o arco de acerto horizontal em $+1,2$ bloco, aplicando dano cortante leve e desaceleração momentânea no alvo atingido.
2. **Golpe 2 — Retorno com Fio Invertido (`senbonzakura_return.json`):**
   - *Execução:* Movimento de recuperação em rotação de punho que inverte o gume da lâmina trazendo-a de volta para a linha média corporal.
   - *Comportamento:* Puxa a nuvem de pétalas dispersas na direção do operador, gerando uma zona de interceptação que bloqueia projéteis leves frontais e atinge inimigos no flanco traseiro.
3. **Golpe 3 — Estocada Perfurante Concentrada (`senbonzakura_thrust.json`):**
   - *Execução:* Estocada linear frontal direta de alta velocidade com o corpo em perfil fechado.
   - *Comportamento:* As pétalas convergem em espiral helicoidal ao redor da ponta da lâmina, perfurando 35% da blindagem natural do alvo e causando recuo severo (*knockback* calibrado).

---

## 3. Shūkei: Hakuteiken e Modelo Blockbench

### 3.1 Modelo 3D e Rig em Blockbench

- **Arquivo de Modelo:** `tools/models/lab/senbon_hakuteiken.bbmodel` (cópia de trabalho sob padrão `ag_` no checkout de design).
- **Estrutura de Rig e Bones:**
  - `root` $\rightarrow$ `torso_anchor` $\rightarrow$ `wing_left_root` e `wing_right_root`.
  - Cada asa é composta por 4 segmentos articulados (`feather_primary`, `feather_secondary`, `feather_tertiary`, `tip`) para permitir ondulação suave na flutuação e fechamento defensivo em casulo.
  - `halo_anchor`: auréola suspensa 0,4 bloco acima da cabeça, sem rotação direta com a câmera para evitar desorientação visual.
  - `blade_pure`: modelo da lâmina condensada com textura emissiva branca pura e acabamento de brilho no canal de reflexão.

### 3.2 Movimento e Cinemática de Dash

A investida Hakuteiken utiliza o perfil cinemático registrado na bancada de 03/11 (`media/senbon-hakuteiken-20261103/`):
- **Windup (Tick 0–15):** As asas fecham-se em torno do tronco (`bb_windup_f00_cocoon.png`), acumulando energia e elevando o jogador 1 bloco do solo.
- **Unfurl (Tick 16–25):** Expansão súbita das asas gerando onda de choque esférica.
- **Dash & Lunge (Tick 26–40):** Voo rasante frontal em velocidade tripla, fixando a lâmina à frente (`bb_dash_f15_lunge_front.png`).
- **Impact Flare (Tick 41–50):** Clarão expansivo de energia branca no ponto de contato e retorno gradual ao controle.

---

## 4. Auditoria de QA e Rastreabilidade

| Arquivo / Evidência Histórica | Data | Decisão Extraída / Papel | Status |
|---|---|---|---|
| [`101-senbonzakura-kageyoshi-cinematica-e-arte-conceitual-2026-10-23.md`](historico/senbonzakura/101-senbonzakura-kageyoshi-cinematica-e-arte-conceitual-2026-10-23.md) | 23/10/2026 | Storyboards e cinemática de afundamento da lâmina | `histórico útil` |
| [`109-senbonzakura-better-combat-e-redesenho-hakuteiken-2026-10-26.md`](historico/senbonzakura/109-senbonzakura-better-combat-e-redesenho-hakuteiken-2026-10-26.md) | 26/10/2026 | Arquitetura de arquivos attackanimations e BetterCombatCompat | `vigente` (incorporado) |
| [`114-prompt-antigravity-senbon-combate-2026-10-26.md`](historico/prompts-encerrados/114-prompt-antigravity-senbon-combate-2026-10-26.md) | 26/10/2026 | Ordem de execução original do combo de 3 golpes | `superado por SignatureChoreography` |
| [`118-antigravity-senbon-combate-vinculo-arma-2026-10-26.md`](historico/senbonzakura/118-antigravity-senbon-combate-vinculo-arma-2026-10-26.md) | 26/10/2026 | Correção de empunhadura da katana nas animações de ataque | `histórico útil` |
| [`135-antigravity-senbon-correcao-katana-combo-2026-10-27.md`](historico/senbonzakura/135-antigravity-senbon-correcao-katana-combo-2026-10-27.md) | 27/10/2026 | Alinhamento do pivot da lâmina para evitar descolamento da mão | `vigente` (incorporado) |
| [`146-relatorio-auditoria-qa-senbon-s1-2026-10-27.md`](historico/senbonzakura/146-relatorio-auditoria-qa-senbon-s1-2026-10-27.md) | 27/10/2026 | Prova de renderização S1 sem estiramento de malha | `histórico útil` |
| [`revisao-corretiva-garden-senbon-2026-11-02.md`](historico/senbonzakura/revisao-corretiva-garden-senbon-2026-11-02.md) | 02/11/2026 | Correção da colisão de pétalas no cenário Garden | `vigente` (incorporado) |
