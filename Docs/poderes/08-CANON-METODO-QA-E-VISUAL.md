# Metodologia de QA, Stack Visual e Benchmarks — Guia Canônico Vigente

> **Frente Antigravity C — Documento Canônico: Método de QA e Stack Visual**  
> **Status:** `vigente` | **Data:** 09/11/2026 | **Base Técnica:** `Feature-Poderes-bankais` (`662239f1`) e `Bleach-Modpack-teste-mods`  
> **Fontes Primárias Integradas:** [guia-transformacoes-modelagem-vfx-qa-2026-11-06.md](historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md), [plano-stack-visual-animacao-camera-shaders-2026-11-05.md](historico/qa-stack/plano-stack-visual-animacao-camera-shaders-2026-11-05.md), [ensaio-qualidade-stack-animacao-2026-11-05.md](historico/qa-stack/ensaio-qualidade-stack-animacao-2026-11-05.md), [revisao-qualidade-videos-stack-2026-11-05.md](historico/qa-stack/revisao-qualidade-videos-stack-2026-11-05.md), [analise-concorrencia-bleachcraft-rebirth-2026-11-05.md](historico/qa-stack/analise-concorrencia-bleachcraft-rebirth-2026-11-05.md), [bleachcraft-videos-ecossistema-2026-11-05.md](historico/qa-stack/bleachcraft-videos-ecossistema-2026-11-05.md), [prompt-antigravity-d-laboratorio-treinamento-2026-11-09.md](prompt-antigravity-d-laboratorio-treinamento-2026-11-09.md).

---

## 1. Metodologia de Diagnóstico e Cadeia de Renderização

Para evitar retrabalho e correções na camada errada (por exemplo, tentar mascarar defeito de pose com partículas arbitrárias), todas as auditorias visuais devem percorrer a **cadeia causal obrigatória**:

```
[1. Input / Tecla] ──> [2. Clip Selecionado] ──> [3. Canais Ativos] ──> [4. Rig Torso/Braço]
        │
        └──> [5. Transform da Arma] ──> [6. Renderizador / Shaders] ──> [7. Frame Final no Display]
```

### 1.1 Princípios de Evidência e Rastreabilidade

- **Mão animada não comprova arma animada:** A arma possui pivots e binds independentes no modelo; avaliar sempre a coordenada da katana desvinculada do braço.
- **Preview Python / Blockbench não comprova resultado no Forge:** Apenas o cliente Java real em execução empacotada expõe problemas de interpolação, iluminação de bioma, oclusão de profundidade e incompatibilidade com shaders.
- **Análise dos Seis Marcos Temporais:** Qualquer ataque ou transformação deve documentar:
  1. *Guarda (Stance):* Posição neutra e leitura da silhueta.
  2. *Preparação (Windup):* Acúmulo de energia e flexão articular.
  3. *Contato (Strike/Impact):* Ponto exato da colisão de dano.
  4. *Passagem (Follow-through):* Continuidade do vetor de corte.
  5. *Recuperação (Recovery):* Retorno balanceado do centro de gravidade.
  6. *Devolução do Controle:* Desativação da trava de input e transição para movimento vanilla.

---

## 2. Arquitetura da Stack Gráfica e Compatibilidade

### 2.1 Shimmer 0.3.0 e Buffers SSBO

- O mod utiliza o Shimmer para iluminação dinâmica colorida via Shader Storage Buffer Objects (SSBO).
- **Vantagem:** Projeta luzes com atenuação e cor personalizada em tempo real sem modificar blocos físicos do mundo.
- **Limitação Conhecida:** Na versão vanilla do adaptador, o buffer de iluminação atinge primariamente a geometria do terreno opaco; a projeção em malhas de entidades requer canal de bind separado.

### 2.2 Oculus e Composição Tardia (`shader-pack-post`)

- Shaders como Complementary Reimagined utilizam Deferred Rendering e Raymarching, o que tende a descartar ou supersaturar passes translúcidos renderizados nas fases tradicionais do Forge.
- A técnica canônica adotada no modpack é a **composição tardia**: renderizar os efeitos espirituais após o fechamento do passe de iluminação global do shader, reduzindo estouramento de branco de 99,9% para 0% e preservando texturas de alta energia.

### 2.3 Orçamentos de Desempenho (Target: 60 FPS na Intel Iris Xe)

- O orçamento de tempo por frame em resolução 1280×720 é de **16,66 ms**:
  - *Shimmer solo HIGH:* Mediana de 12,76 ms (60 FPS fluidos com margem de 3,90 ms).
  - *Complementary POTATO:* Mediana de 22,68 ms (requer otimização de passes ou desativação de reflexões secundárias para alcançar 60 FPS estáveis).

---

## 3. Análise de Concorrência: BleachCraft Rebirth vs Bleach Modpack

A auditoria documental comparativa com o ecossistema externo (`analise-concorrencia-bleachcraft-rebirth-2026-11-05.md`) estabelece os diferenciais competitivos do projeto:

| Dimensão Técnica | BleachCraft Rebirth | Bleach Modpack (Nosso Projeto) |
|---|---|---|
| **Arquitetura de Combate** | Ataques estáticos pré-gravados, lock-on rígido | Integração dinâmica com **Better Combat**, combos direcionais, esquivas com i-frames e colisão anatômica |
| **Modelos 3D** | Geometrias monolíticas de altíssima contagem de polígonos (impacto severo em FPS) | Modelagem otimizada em cubos articulados GeckoLib/Blockbench com foco em silhueta e legibilidade |
| **Persistência de Dados** | Resets frequentes de dados; salvamento básico NBT | **Gate P0 rigoroso**: integridade de saves de mundo, proteção contra perda de Asauchi e persistência de drop |
| **Integração de Shaders** | Incompatibilidade frequente com packs modernos | Pipeline dedicado com Shimmer SSBO e composição tardia para Oculus/Complementary |

---

## 4. Rastreabilidade e Histórico de Revisões

| Arquivo Fonte | Data | Decisão Extraída / Papel | Status |
|---|---|---|---|
| [`guia-transformacoes-modelagem-vfx-qa-2026-11-06.md`](historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md) | 06/11/2026 | Guia unificado de responsabilidades, testes e limites visuais | `vigente` (incorporado) |
| [`plano-stack-visual-animacao-camera-shaders-2026-11-05.md`](historico/qa-stack/plano-stack-visual-animacao-camera-shaders-2026-11-05.md) | 05/11/2026 | Arquitetura técnica da stack gráfica (GeckoLib, Shimmer, Oculus) | `vigente` (incorporado) |
| [`ensaio-qualidade-stack-animacao-2026-11-05.md`](historico/qa-stack/ensaio-qualidade-stack-animacao-2026-11-05.md) | 05/11/2026 | Ensaios de interpolação e métricas de suavidade de quadros | `histórico útil` |
| [`revisao-qualidade-videos-stack-2026-11-05.md`](historico/qa-stack/revisao-qualidade-videos-stack-2026-11-05.md) | 05/11/2026 | Avaliação de compressão e taxa de amostragem de evidências visuais | `vigente` (incorporado) |
| [`analise-concorrencia-bleachcraft-rebirth-2026-11-05.md`](historico/qa-stack/analise-concorrencia-bleachcraft-rebirth-2026-11-05.md) | 05/11/2026 | Análise comparativa profunda de mecânicas e performance | `vigente` (incorporado) |
| [`bleachcraft-videos-ecossistema-2026-11-05.md`](historico/qa-stack/bleachcraft-videos-ecossistema-2026-11-05.md) | 05/11/2026 | Catalogação de vídeos de gameplay e benchmarks externos | `vigente` (incorporado) |
| [`prompt-antigravity-d-laboratorio-treinamento-2026-11-09.md`](prompt-antigravity-d-laboratorio-treinamento-2026-11-09.md) | 09/11/2026 | Especificação do laboratório isolado de QA da Frente D | `vigente (ativo)` |
