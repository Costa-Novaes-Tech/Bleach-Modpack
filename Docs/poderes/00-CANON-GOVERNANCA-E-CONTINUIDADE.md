# Governança, Continuidade e Arquitetura de Frentes

> **Frente Antigravity C — Documento Canônico: Governança do Projeto Bleach Mod**  
> **Status:** `vigente` | **Data:** 09/11/2026 | **Base Técnica:** `Feature-Poderes-bankais` (`662239f1`) e `feature/homologacao-loop-principal` (`bf500607`)  
> **Fontes Primárias:** [00-CONTINUIDADE-CODEX.md](00-CONTINUIDADE-CODEX.md), [revisao-ryujin-antigravity-lore-2026-11-09.md](revisao-ryujin-antigravity-lore-2026-11-09.md), [divisao-frentes-v11-2026-11-06.md](historico/orquestracao/divisao-frentes-v11-2026-11-06.md), [skills/bleach-antigravity-entrega/SKILL.md](skills/bleach-antigravity-entrega/SKILL.md).

---

## 1. Topologia de Branches e Checkouts

O desenvolvimento do Bleach Modpack opera sob isolamento estrito entre o núcleo de implementação (Codex) e as frentes autônomas de apoio e design (Antigravity), prevenindo conflitos destrutivos e sobreposições de commits:

```
                            [origin/main] (84738aef)
                                  │
                    [Feature-Poderes-bankais] (662239f1)
                     (Codex - Checkout Principal)
                                  │
         ┌────────────────────────┼────────────────────────┐
         │                        │                        │
[codex/design-poderes]   [codex/senbon-hakuteiken]   [feature/homologacao-loop-principal]
(Bleach-Modpack-design)   (Frente B - Persistência)   (Bleach-Modpack-documentacao - bf500607)
                                                      (Frente C - Documentação Canônica)
```

### 1.1 Regras de Operação de Worktrees

1. **Checkout Principal (`Bleach-Modpack`):** Mantido exclusivamente na branch `Feature-Poderes-bankais`. Nenhuma frente paralela tem autorização para realizar commit, rebase, reset ou push direto nesta raiz.
2. **Worktrees Dedicados:**
   - `Bleach-Modpack-design`: Dedicado às bancadas de animação e Blockbench da Frente B (`codex/senbon-hakuteiken-blockbench`).
   - `Bleach-Modpack-documentacao`: Dedicado à auditoria, consolidação e link-checking da Frente C (`feature/homologacao-loop-principal`).
   - `Bleach-Modpack-teste-mods`: Dedicado a testes gráficos destrutivos, perfis Shimmer/Oculus e medições de frametime.
3. **Proibições Globais:**
   - **Sem merge de saída automático:** Nenhuma automação deve integrar sua branch na `main` ou `Feature-Poderes-bankais` sem solicitação humana explícita.
   - **Preservação de Conteúdo:** Nozarashi / Zaraki permanece 100% intacta; Aizen permanece adiado; Gin foi removido do roadmap; Mentor e Proficiências aguardam homologação da equipe e validação de P0.
   - **Blockbench Compartilhado:** O editor Blockbench opera sob abas com prefixo `ag_` na pasta `tools/models/lab`, não alterando modelos ativos de outra autoria. `execute_script` permanece desligado.

---

## 2. Mapa de Frentes Ativas e Limites Verificados (09/11/2026)

| Frente | Tema / Escopo | Base Git | Status de Teste | Limitação Material Identificada |
|---|---|---|---|---|
| **A** | **Quincy & Vollständig** | `9eb6a057` | 298 GameTests PASS | GIFs de 5 e 3 quadros não comprovam soltura contínua da flecha; gravação contínua de vídeo em 60 FPS pendente. |
| **B** | **Rukia & Persistência P0** | `25a40371` | 306 GameTests PASS | Validação em fixture sintética de dois processos Python com JSON (`test_server_restart_and_recovery.py`); falta teste de cold restart Forge com `.dat` e ItemEntity no chão. |
| **C** | **Consolidação Documental** | `bf500607` | 280 docs auditados | Consolidação em andamento; preservação integral dos originais históricos sem exclusão física não autorizada. |
| **D** | **Laboratório de Treinamento** | Em setup | Matriz visual | Ambiente descartável para treinamento de autoria 3D, áudio e integração. |
| **E** | **Maestria e Mentores** | Em setup | Design M08a | Especificação preliminar da Academia Shinigami e Shunpo; bloqueada para código até aprovação de P0. |

---

## 3. Autoridade de Produto e Referências GDD

A documentação técnica contida em `Docs/poderes` documenta **implementação, animações, shaders e infraestrutura de QA**. As decisões de regras de jogo, balanceamento, lore e narrativa emanam estritamente dos Cadernos de Game Design (GDD) em `Docs/game-design/`:

- **M02 — Trilhas de Progressão:** [02-trilhas-de-progressao.md](../game-design/02-trilhas-de-progressao.md) — Filosofia de evolução orgânica e graus espirituais.
- **M05 — Atributos e Recursos:** [05-atributos-e-recursos.md](../game-design/05-atributos-e-recursos.md) — Energia espiritual (Reiryoku), Pressão Espiritual (Reiatsu) e atributos básicos.
- **M06 — Habilidades e Combate:** [06-habilidades-e-combate.md](../game-design/06-habilidades-e-combate.md) — Integração com Better Combat, combos leves/pesados, bloqueio e postura.
- **M07 — Transformações e Domínio:** [07-transformacoes-e-dominio.md](../game-design/07-transformacoes-e-dominio.md) — Contratos ontológicos de Shinigami, Quincy e Hollow.
- **M08 / M08a — Mentores e Facções:** [08-npcs-mentores-e-faccoes.md](../game-design/08-npcs-mentores-e-faccoes.md) e [08a-catalogo-funcional-de-npcs-e-faccoes.md](../game-design/08a-catalogo-funcional-de-npcs-e-faccoes.md) — Maestria de Shunpo e instrutores da Academia.
- **M11 / M11-06A — Economia e Asauchi:** [11-itens-e-economia.md](../game-design/11-itens-e-economia.md) — Missão repetível de Ōetsu Nimaiya após a formação e supressão de crafting genérico no longo prazo.
- **M13 — Campanhas e Quests:** [13-campanhas-e-sidequests.md](../game-design/13-campanhas-e-sidequests.md) — Rota de Rukia no Mundo Humano e recebimento da Asauchi inicial (MAIN-SUB-01/02).

*Regra de Resolução de Conflitos:* Nenhuma especificação técnica em `Docs/poderes` pode sobrescrever decisões do GDD. Em caso de divergência entre uma solução técnica emergencial e o GDD, a rota técnica é tratada como paliativo de curto prazo, registrando-se a necessidade de convergência futura.

---

## 4. Contrato de Entrega e Verificação do Antigravity

Qualquer contribuição gerada pelo Antigravity neste modpack deve seguir o protocolo contido em [skills/bleach-antigravity-entrega/SKILL.md](skills/bleach-antigravity-entrega/SKILL.md):

1. **Separação Obrigatória:** Diferenciar *implementado*, *compilado*, *comportamento testado*, *aparência observada* e *aceitação humana pendente*.
2. **Definição de Evidência:**
   - Imagens isoladas ou GIFs amostrados não comprovam fluidez contínua.
   - Logs de reprodução do motor de áudio não comprovam audibilidade ou mixagem balanceada.
   - Fixture JSON sintética não comprova ciclo de vida NBT do servidor Forge.
   - `.bbmodel` gerado por scripts não substitui auditoria visual na viewport do Blockbench.
3. **Protocolo de Falhas:** Após duas tentativas consecutivas com o mesmo erro em uma determinada abordagem técnica, interromper a repetição de comandos e investigar a causa estrutural na camada subjacente.
