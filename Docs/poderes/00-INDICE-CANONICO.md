# Índice Canônico e Navegação Documental de Docs/poderes

> **Frente Antigravity C — Consolidação Documental com Rastreabilidade Estrita**  
> **Status:** `vigente` | **Data:** 09/11/2026 | **Base Git:** `feature/homologacao-loop-principal` (`bf500607`) e `Feature-Poderes-bankais` (`662239f1`)  
> **Universo Inspecionado:** 280 documentos de prosa/especificação (279 Markdown + 1 YAML) e 7.333 arquivos de evidências e dados em disco.

---

## 1. Guia Rápido de Navegação Canônica

Para consultar as especificações técnicas, decisões vigentes, contratos de animação e evidências homologadas do modpack, consulte os guias canônicos organizados por domínio de responsabilidade:

```
                                [00-INDICE-CANONICO.md]
                                           │
         ┌─────────────────────────────────┼─────────────────────────────────┐
         ▼                                 ▼                                 ▼
   [Governança e QA]               [Poderes e Combate]             [Campanhas e Licenças]
  • 00-CANON-GOVERNANCA           • 01-CANON-RYUJIN-JAKKA         • 07-CANON-CAMPANHAS-PERSISTENCIA
  • 08-CANON-METODO-QA            • 02-CANON-SENBONZAKURA         • licencas/01-CANON-LICENCAS
                                  • 03-CANON-QUINCY-ISHIDA
                                  • 04-CANON-HYORINMARU
                                  • 05-CANON-BENIHIME
                                  • 06-CANON-NOZARASHI-COMBATE
```

### 1.1 Matriz de Guias Canônicos

| Guia Canônico | Domínio / Escopo Principal | Fontes Chave Integradas | Estado |
|---|---|---|---|
| [`00-CANON-GOVERNANCA-E-CONTINUIDADE.md`](00-CANON-GOVERNANCA-E-CONTINUIDADE.md) | Topologia de branches/worktrees, regras de colaboração Codex/Antigravity, limites de A/B/C/D/E e ponte com GDD (M05–M08, M13). | [00-CONTINUIDADE-CODEX.md](00-CONTINUIDADE-CODEX.md), [revisao-ryujin-antigravity-lore-2026-11-09.md](revisao-ryujin-antigravity-lore-2026-11-09.md), [divisao-frentes-v11-2026-11-06.md](historico/orquestracao/divisao-frentes-v11-2026-11-06.md), [skills/bleach-antigravity-entrega/SKILL.md](skills/bleach-antigravity-entrega/SKILL.md) | `vigente` |
| [`01-CANON-RYUJIN-JAKKA.md`](01-CANON-RYUJIN-JAKKA.md) | Bankai Zanka no Tachi: cronograma de 300 ticks, olho anatômico, câmera frontal a 7.0b/FOV 66°, Trilha B e isolamento OpenAL, Shimmer SSBO vs Oculus r5.2.2 composição tardia, diagnóstico da lâmina no tick 84/208 e kit Higashi. | [ryujin-v14e-olho-frontal-cinzas-2026-11-07.md](historico/ryujin/ryujin-v14e-olho-frontal-cinzas-2026-11-07.md), [ryujin-audio-15s-integracao-local-2026-11-07.md](historico/ryujin/ryujin-audio-15s-integracao-local-2026-11-07.md), [ryujin-v16-acabamento-e-perfis-forge-2026-11-07.md](historico/ryujin/ryujin-v16-acabamento-e-perfis-forge-2026-11-07.md), [ryujin-branch-teste-mods.md](historico/ryujin/ryujin-branch-teste-mods.md) | `vigente` |
| [`02-CANON-SENBONZAKURA-HAKUTEIKEN.md`](02-CANON-SENBONZAKURA-HAKUTEIKEN.md) | Byakuya Kuchiki: Shikai e Bankai, modelo Shūkei Hakuteiken em Blockbench, rig de asas e auréola, combo tríplice Better Combat (sucessor do prompt 114: diagonal, return, thrust) e física de pétalas. | [101-senbonzakura-kageyoshi-cinematica-e-arte-conceitual-2026-10-23.md](historico/senbonzakura/101-senbonzakura-kageyoshi-cinematica-e-arte-conceitual-2026-10-23.md), [109-senbonzakura-better-combat-e-redesenho-hakuteiken-2026-10-26.md](historico/senbonzakura/109-senbonzakura-better-combat-e-redesenho-hakuteiken-2026-10-26.md), [135-antigravity-senbon-correcao-katana-combo-2026-10-27.md](historico/senbonzakura/135-antigravity-senbon-correcao-katana-combo-2026-10-27.md), [revisao-corretiva-garden-senbon-2026-11-02.md](historico/senbonzakura/revisao-corretiva-garden-senbon-2026-11-02.md) | `vigente` |
| [`03-CANON-QUINCY-ISHIDA.md`](03-CANON-QUINCY-ISHIDA.md) | Uryū Ishida: Arco Kojaku, cinco poses de disparo (idle, nock, draw, aim, release), Vollständig, auditoria de 298 GameTests e limitação material de vídeo contínuo da Frente A. | [quincy-pranchas-modelagem-2026-11-05.md](historico/quincy/quincy-pranchas-modelagem-2026-11-05.md), [storyboards-vollstandig-2026-11-02.md](historico/quincy/storyboards-vollstandig-2026-11-02.md), [prompt-antigravity-a-quincy-plano-fases-2026-11-09.md](prompt-antigravity-a-quincy-plano-fases-2026-11-09.md) | `vigente` |
| [`04-CANON-HYORINMARU.md`](04-CANON-HYORINMARU.md) | Tōshirō Hitsugaya: Daiguren Hyōrinmaru, cabeça v3 e escamas da hidra articulada, asas de gelo GeckoLib, clima local de neve e áudio de cristalização. | [17-plano-hyorinmaru-hitsugaya.md](historico/hyorinmaru/17-plano-hyorinmaru-hitsugaya.md), [96-sincronizacao-e-correcao-cinematica-hyorinmaru-2026-10-22.md](historico/hyorinmaru/96-sincronizacao-e-correcao-cinematica-hyorinmaru-2026-10-22.md), [97-integracao-experimental-cabeca-v3-hidra-2026-10-22.md](historico/hyorinmaru/97-integracao-experimental-cabeca-v3-hidra-2026-10-22.md), [123-antigravity-hyorinmaru-modelo-rig-2026-10-26.md](historico/hyorinmaru/123-antigravity-hyorinmaru-modelo-rig-2026-10-26.md) | `vigente` |
| [`05-CANON-BENIHIME.md`](05-CANON-BENIHIME.md) | Kisuke Urahara: Shikomizue, Shikai carmesim, Kannonbiraki Benihime Aratame, cortina teatral, fios de costura espacial e postura em pé. | [47-benihime-kit-suporte-reestruturacao-2026-10-15.md](historico/benihime/47-benihime-kit-suporte-reestruturacao-2026-10-15.md), [65-storyboard-entrada-benihime-cortina-2026-10-19.md](historico/benihime/65-storyboard-entrada-benihime-cortina-2026-10-19.md), [69-benihime-em-pe-empunhadura-audio-japones-2026-10-19.md](historico/benihime/69-benihime-em-pe-empunhadura-audio-japones-2026-10-19.md), [80-benihime-fios-costura-final-reformulacao-2026-10-21.md](historico/benihime/80-benihime-fios-costura-final-reformulacao-2026-10-21.md) | `vigente` |
| [`06-CANON-NOZARASHI-E-COMBATE.md`](06-CANON-NOZARASHI-E-COMBATE.md) | Kenpachi Zaraki / Nozarashi (100% preservada intacta; exceção IF-9, de 22/12/2026: rastro, pausa e marca só no golpe comum), modo Berserk oni, sistema universal de Stamina, esquiva direcional com i-frames e bainhas anatômicas. | [31-stamina-corrida-2026-10-13.md](historico/combate/31-stamina-corrida-2026-10-13.md), [33-progressao-stamina-bainhas-saque-2026-10-13.md](historico/combate/33-progressao-stamina-bainhas-saque-2026-10-13.md), [36-kit-nozarashi-berserk-mode-2026-10-15.md](historico/combate/36-kit-nozarashi-berserk-mode-2026-10-15.md), [37-esquiva-direcional-stamina-2026-10-15.md](historico/combate/37-esquiva-direcional-stamina-2026-10-15.md), [39-voz-bankai-zaraki-2026-10-18.md](historico/combate/39-voz-bankai-zaraki-2026-10-18.md) | `vigente` |
| [`07-CANON-CAMPANHAS-E-PERSISTENCIA.md`](07-CANON-CAMPANHAS-E-PERSISTENCIA.md) | Gate P0 de integridade: auditoria da persistência NBT, distinção entre fixture de dois processos vs cold restart Forge real, salvaguarda de drop da Asauchi de Rukia e convergência de design M11/M13. | [p0-auditoria-dados-saves-2026-11-05.md](historico/persistencia/p0-auditoria-dados-saves-2026-11-05.md), [antigravity-p0-rukia-auditoria-persistencia-2026-11-06.md](historico/persistencia/antigravity-p0-rukia-auditoria-persistencia-2026-11-06.md), [antigravity-p0-rukia-proposta-fatia-p1-p2-2026-11-06.md](historico/persistencia/antigravity-p0-rukia-proposta-fatia-p1-p2-2026-11-06.md), [prompt-antigravity-b-rukia-plano-fases-2026-11-09.md](prompt-antigravity-b-rukia-plano-fases-2026-11-09.md) | `vigente` |
| [`08-CANON-METODO-QA-E-VISUAL.md`](08-CANON-METODO-QA-E-VISUAL.md) | Metodologia causal de QA (Input $\rightarrow$ Display), regras de evidência, Shimmer SSBO, Oculus pós-composição, benchmarks na Iris Xe e análise comparativa com BleachCraft Rebirth. | [guia-transformacoes-modelagem-vfx-qa-2026-11-06.md](historico/qa-stack/guia-transformacoes-modelagem-vfx-qa-2026-11-06.md), [plano-stack-visual-animacao-camera-shaders-2026-11-05.md](historico/qa-stack/plano-stack-visual-animacao-camera-shaders-2026-11-05.md), [analise-concorrencia-bleachcraft-rebirth-2026-11-05.md](historico/qa-stack/analise-concorrencia-bleachcraft-rebirth-2026-11-05.md), [prompt-antigravity-d-laboratorio-treinamento-2026-11-09.md](prompt-antigravity-d-laboratorio-treinamento-2026-11-09.md) | `vigente` |
| [`licencas/01-CANON-LICENCAS-E-TERCEIROS.md`](licencas/01-CANON-LICENCAS-E-TERCEIROS.md) | Regime GPL-3.0, caso Ivan/XERJ (preferência GPL, nenhuma autorização MIT, escopo/atribuição abertos, e-mail não confirmado), WAVs de Benihime e stems de áudio. | [continuidade-quincy-senbon-xerj-2026-10-31.md](continuidade-quincy-senbon-xerj-2026-10-31.md), [licencas/69-voz-benihime-mei.md](licencas/69-voz-benihime-mei.md), [licencas/71-audios-fornecidos-benihime.md](licencas/71-audios-fornecidos-benihime.md), [audios-fontes-versionadas-2026-10-26.md](historico/orquestracao/audios-fontes-versionadas-2026-10-26.md) | `vigente` |

---

## 2. Rastreabilidade dos 10 Lotes Temáticos

A totalidade dos 280 documentos de prosa auditados na base foi reconciliada e mapeada para seus respectivos destinos:

1. **Lote 1: Governança, Orquestração e Continuidade (80 documentos):**  
   - Destino Canônico: [`00-CANON-GOVERNANCA-E-CONTINUIDADE.md`](00-CANON-GOVERNANCA-E-CONTINUIDADE.md)  
   - Fontes históricas arquivadas para leitura cronológica opcional: `00-CONTINUIDADE-CODEX.md`, `117-sincronizacao-branches-tres-frentes-2026-10-26.md`, `121-revisao-main-planejamento-futuro-2026-10-26.md`, `antigravity-frentes-2026-10-29.md`, etc.
2. **Lote 2: Ryūjin Jakka e Ensaios de Chamas (29 documentos):**  
   - Destino Canônico: [`01-CANON-RYUJIN-JAKKA.md`](01-CANON-RYUJIN-JAKKA.md)  
   - Fontes históricas arquivadas: ciclos 06 a 14, 57, 58, 76, 103, 104, 106, 107, 109, 110, 119, 121, v9 a v16.
3. **Lote 3: Hyōrinmaru, Gelo e Hidra (24 documentos):**  
   - Destino Canônico: [`04-CANON-HYORINMARU.md`](04-CANON-HYORINMARU.md)  
   - Fontes históricas arquivadas: ciclos 17 a 22, 26, 27, 83 a 99, 123, 124.
4. **Lote 4: Benihime e Kannonbiraki (26 documentos):**  
   - Destino Canônico: [`05-CANON-BENIHIME.md`](05-CANON-BENIHIME.md)  
   - Fontes históricas arquivadas: ciclos 47, 48, 59, 64 a 81, 84, 102, 115, 120.
5. **Lote 5: Senbonzakura e Hakuteiken (25 documentos):**  
   - Destino Canônico: [`02-CANON-SENBONZAKURA-HAKUTEIKEN.md`](02-CANON-SENBONZAKURA-HAKUTEIKEN.md)  
   - Fontes históricas arquivadas: ciclos 43 a 46, 101, 108, 109, 114, 118, 121, 122, 127 a 146.
6. **Lote 6: Quincy, Ishida e Vollständig (14 documentos):**  
   - Destino Canônico: [`03-CANON-QUINCY-ISHIDA.md`](03-CANON-QUINCY-ISHIDA.md)  
   - Fontes históricas arquivadas: storyboards e pranchas de modelagem, prompts A v11/v12/07/08/09.
7. **Lote 7: Nozarashi, Stamina e Combate Base (8 documentos):**  
   - Destino Canônico: [`06-CANON-NOZARASHI-E-COMBATE.md`](06-CANON-NOZARASHI-E-COMBATE.md)  
   - Fontes históricas arquivadas: ciclos 31, 33, 36, 37, 39, 40, 61, 63 (Zaraki preservada intacta).
8. **Lote 8: Persistência P0, Saves e Quests (8 documentos):**  
   - Destino Canônico: [`07-CANON-CAMPANHAS-E-PERSISTENCIA.md`](07-CANON-CAMPANHAS-E-PERSISTENCIA.md)  
   - Fontes históricas arquivadas: auditorias NBT, propostas P1/P2, prompts B v11/v12/07/08/09.
9. **Lote 9: Stack Visual, Cinemáticas e Concorrência (7 documentos):**  
   - Destino Canônico: [`08-CANON-METODO-QA-E-VISUAL.md`](08-CANON-METODO-QA-E-VISUAL.md)  
   - Fontes históricas arquivadas: comparações BleachCraft Rebirth, planos de stack gráfica, guias de VFX.
10. **Lote 10: Licenciamento, Áudio e Contratos Externos (5 documentos):**  
    - Destino Canônico: [`licencas/01-CANON-LICENCAS-E-TERCEIROS.md`](licencas/01-CANON-LICENCAS-E-TERCEIROS.md)  
    - Fontes históricas arquivadas: continuidade Ivan/XERJ, registros de áudios Mei e Benihime ciclo 71.

---

## 3. Diretriz de Preservação, Manifesto de Movimentos e Reversão (Fase Corretiva)

- **Separação de Entregas (a, b, c):** Veja [`auditoria-documental-simulacao-arquivamento.md`](auditoria-documental-simulacao-arquivamento.md) para a separação formal entre **(a)** Índice e Guias Canônicos, **(b)** Proposta/Manifesto dos 249 movimentos para `Docs/poderes/historico/` e **(c)** Proposta/Manifesto dos 27 itens de `qa/antigravity-host/` (`21` duplicatas exatas por SHA-256 e `6` evidências únicas consolidadas em `qa/antigravity/`).
- **Manifesto Reproduzível (`old-path -> new-path`, SHA-256, tamanhos e reversão):** [`auditoria-documental-manifesto-movimentos.md`](auditoria-documental-manifesto-movimentos.md) e JSONs em `Docs/poderes/qa/auditoria-c-20261109/`.
- **Reconciliação de Snapshots (`9f75b679`, `662239f1`, `bf500607`):** Veja a Seção 6 de [`auditoria-documental-poderes-mapa.md`](auditoria-documental-poderes-mapa.md) e a Seção 7 de [`auditoria-documental-poderes-resumo.md`](auditoria-documental-poderes-resumo.md).
