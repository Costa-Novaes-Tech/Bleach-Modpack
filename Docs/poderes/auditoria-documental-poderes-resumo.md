# Auditoria Documental de Docs/poderes — Relatório de Cobertura, Conflitos e Consolidação

> **Frente Antigravity C — Auditoria Documental e Inventário Canônico**  
> **Data da Auditoria:** 07/11/2026 | **Workspace:** `Bleach-Modpack-design` (checkout independente)  
> **Branch Ativa:** `feature/homologacao-loop-principal` | **Commit Base Auditado:** `662239f1e08cdc7f838b32941daaa7f9d2b6687e` (`Feature-Poderes-bankais`)  
> **Objetivo:** Auditar a totalidade do acervo em `Docs/poderes`, reconciliar contagens, indexar evidências, mapear sobreposições e conflitos normativos, demonstrar três trilhas reproduzíveis e propor a arquitetura de consolidação canônica.

---

## 1. Contexto de Execução e Reconciliação Matemática do Inventário

A auditoria foi realizada a partir do checkout isolado autorizado da Frente C, tomando como referência a linhagem de commits de `Feature-Poderes-bankais` (base `a90a8a51` e atualização recente `662239f1`), consolidada com as correções de persistência da Frente B (`9f75b679`).

### 1.1 Reconciliação Matemática das Contagens

A totalidade dos arquivos em `Docs/poderes` foi categorizada sem omissões nem falsas declarações de leitura:

| Categoria de Inventário | Quantidade | Percentual | Descrição e Critério de Classificação |
|---|---:|---:|---|
| **Total de Arquivos Rastreados no Git** | **6.480** | **100,00%** | Total retornado por `git ls-files -- Docs/poderes`. |
| **Total de Arquivos Locais Fora do Git (Untracked)** | **0** | **0,00%** | Nenhum arquivo solto ou pendente de commit dentro da pasta `Docs/poderes`. |
| **Documentos de Prosa e Especificação Lidos** | **243** | **3,75%** | Todos os 243 arquivos `.md` (e 1 spec `.yaml`) lidos, catalogados e classificados individualmente. |
| **Evidências Brutas Agrupadas e Indexadas** | **6.236** | **96,23%** | Capturas (`.png`/`.jpg`), logs brutos (`.log`/`.txt`), telemetria (`.jsonl`), manifestos (`.json`), vídeos (`.mp4`), shaders, scripts e áudios indexados por pasta funcional. |
| **Documentos Pendentes de Leitura** | **0** | **0,00%** | Nenhum documento de prosa de `Docs/poderes` foi deixado sem leitura ou classificado por inferência. |

---

## 2. Cobertura e Análise Crítica por Lote Temático

Os 243 documentos de prosa totalizam **21.360 linhas de documentação técnica**. A análise por lote temático revela forte fragmentação de relatórios incrementais de ciclo e sucessivas revisões de alinhamento:

| Lote | Tema Central | Docs | Linhas | Estado Predominante | Diagnóstico de Fragmentação e Maturidade |
|---|---|---:|---:|---|---|
| **Lote 1** | Governança, Orquestração e Continuidade | 80 | 8.122 | Histórico Útil / Vigente | Alta fragmentação de relatórios de sincronização diária entre frentes; `00-CONTINUIDADE-CODEX.md` e `82-roadmap` são os eixos canônicos. |
| **Lote 2** | Ryūjin Jakka / Higashi | 38 | 3.083 | Histórico Útil / Vigente | 38 iterações sobre a mesma transformação. A evolução do sol (v7 a v16) e da câmera frontal está madura, mas diluída em relatórios microscópicos. |
| **Lote 3** | Senbonzakura & Shūkei: Hakuteiken | 37 | 3.307 | Histórico Útil / Vigente | Superação clara da diagonal customizada antiga pelo triple-slash nativo do Better Combat (ciclo 151) e estabilização da Garden Prison. |
| **Lote 4** | Quincy & Uryū | 2 | 698 | Vigente / Histórico | Poucos documentos dedicados em `Docs/poderes` (muitos planos ficaram em branches isoladas ou storyboards), mas com kit avançado e Vollständig definidos. |
| **Lote 5** | Hyōrinmaru & Hitsugaya | 23 | 2.112 | Histórico Útil | Conjunto estável cobrindo Shikai, Bankai e clima glacial (ciclos 17 a 30). Pouca divergência recente; maduro para consolidação direta. |
| **Lote 6** | Benihime & Kisuke Urahara | 30 | 1.916 | Histórico Útil | Cobertura rica dos ciclos 68 a 81 e Hadō 91. Transição de gigai para Kidō concluída com sucesso. |
| **Lote 7** | Nozarashi (Zaraki) & Combate | 6 | 414 | Histórico Útil | Contratos de Nozarashi (ciclos 31 a 40), Stamina e Better Combat (ciclo 52). Extremamente conciso e estável. |
| **Lote 8** | Campanhas, Quests, Persistência P0 | 5 | 476 | Vigente | Foco recente (06-07/11/2026). Define os contratos de serialização NBT, claim seguro de Asauchi e 302 GameTests aprovados. |
| **Lote 9** | Licenças, Áudios e Caso XERJ | 5 | 243 | Vigente / Histórico | Documentos críticos de conformidade legal: voz Mei CC-BY 3.0, áudios do usuário e impasse do contato Ivan / XERJ. |
| **Lote 10** | Skills, Automação e Prompts | 17 | 989 | Prompts Passados / Reutilizáveis | Dezenas de prompts de despacho antigos acumulados; prompts de 07/11 categorizados como reutilizáveis para próximas frentes. |
| **TOTAL** | | **243** | **21.360** | | |

---

## 3. Principais Conflitos e Lacunas Identificados no Acervo

Durante a leitura cruzada e a verificação de links, foram identificados os seguintes conflitos normativos e lacunas técnicas que exigem consolidação formal:

### 3.1 Conflito 1: Ryūjin Jakka — Duração da Bankai, Enquadramento e Perfis de Shaders
- **Fontes em Conflito:** `110-ryujin-roteiro-longo-minami-corte-supremo-2026-10-26.md` vs `119-entrega-ryujin-curta-audio-camera-2026-10-26.md` vs `ryujin-v16-acabamento-e-perfis-forge-2026-11-07.md`.
- **Descrição do Conflito:** O documento 110 propunha uma cena estendida de Yamamoto (com corte supremo Minami e invocação de exército de cinzas). O documento 119 registrou a rejeição humana dessa duração longa pelo usuário e fixou uma versão curta. Nos ciclos v14 a v16 (06-07/11), a duração foi reajustada para um sol contínuo de 15 segundos (tick de selo em 202). Além disso, há divergência técnica entre os perfis gráficos: o perfil de Shimmer (bloom próprio) está aprovado em runtime Forge, enquanto o perfil Embeddium/Oculus/Complementary acusou falha de incompatibilidade (`FabricBlockView`).
- **Resolução Canônica:** O documento canônico `01-CANON-RYUJIN-JAKKA.md` deve fixar a **versão curta de 15s com sol contínuo e Trilha B isolada**, arquivando a proposta longa de Minami no histórico.

### 3.2 Conflito 2: Senbonzakura — Diagonal Customizada vs Combo Nativo Better Combat
- **Fontes em Conflito:** `109-senbonzakura-better-combat-e-redesenho-hakuteiken-2026-10-26.md` vs `121-antigravity-senbon-reconstrucao-golpe-diagonal-2026-10-26.md` vs `151-correcao-hakuteiken-v3-orientacao-asas-better-combat-mar-petalas-2026-11-05.md`.
- **Descrição do Conflito:** Os ciclos 109 a 122 insistiam na criação de animações manuais personalizadas para um corte diagonal de Byakuya com cadência 8-20-30. No ciclo 151 (05/11/2026), a equipe homologou a substituição definitiva por 3 animações nativas do Better Combat (`Right Slash` -> `Left Slash` -> `Stab`), eliminando animações customizadas que travavam a locomoção.
- **Resolução Canônica:** O documento canônico `02-CANON-SENBONZAKURA-HAKUTEIKEN.md` deve registrar como **norma vigente o combo nativo Better Combat**, classificando a diagonal customizada como histórico superado.

### 3.3 Conflito 3: Garden Prison — Contenção de Alvos e Particionamento de HP
- **Fontes em Conflito:** `77508154` (ciclo Garden N) vs `8543d6d0` vs `e1015daf` (`codex/senbon-garden-prisao`).
- **Descrição do Conflito:** Documentos anteriores registravam 14 HP particionado em 3 pulsos. A entrega final de 02/11/2026 comprovou em teste Forge (`e1015daf`) a necessidade de conter alvos sob levitação externa com teto contínuo e fixou a fixture com 21 HP exato.
- **Resolução Canônica:** Consolidar no cânone a especificação final de **21 HP com teto contínuo anti-escape**.

### 3.4 Conflito 4: Caso Ivan / XERJ — Licenciamento GPL-3.0 e Ausência de Autorização MIT
- **Fontes:** `Docs/poderes/continuidade-quincy-senbon-xerj-2026-10-31.md` (linhas 15-22).
- **Descrição:** O desenvolvedor Ivan (`founders@xerj.org`) propôs indexar o commit `1791be5d` (Hyorinmaru) no Corpus Hub do XERJ com atribuição, solicitando relicenciamento MIT ou permissão de uso. O repositório Bleach Mod é regido por GPL-3.0 com origem histórica no Dragon Mine Z. A concessão de MIT permitiria apropriação comercial irrestrita sem reciprocidade. O usuário manifestou preferência por manter GPL-3.0 e esclarecer o escopo. Um rascunho em inglês foi elaborado, mas **nunca foi enviado e nenhum e-mail de resposta foi confirmado**.
- **Resolução Canônica:** Manter estritamente registrada a **preferência humana por GPL-3.0**, a recusa de permissão MIT por inferência, o escopo em aberto e a confirmação de que nenhuma mensagem foi despachada.

### 3.5 Conflito 5: Links Locais Quebrados (18 Ocorrências)
- **Fontes:** Documentos 68, 69, 70 e 73 da Benihime.
- **Descrição:** Links apontando para capturas locais e arquivos de vídeo de curta duração que não foram versionados no repositório Git.
- **Resolução Canônica:** Na consolidação canônica, esses links serão substituídos por referências textuais com a anotação explícita `[Evidência de vídeo bruto de 19/10/2026 não retida no Git]`.

---

## 4. Demonstração das Três Trilhas Reproduzíveis

Em atendimento aos requisitos de aceite, apresentam-se três trilhas completas e reproduzíveis:

### 4.1 Trilha 1 — Decisão Vigente: P0 Persistência e Idempotência (MAIN-SUB-01)
- **Fonte Primária:** `Docs/poderes/antigravity-p0-rukia-auditoria-persistencia-2026-11-06.md` e `src/main/java/com/bleachmod/gametest/P0RukiaPersistenceGameTests.java`.
- **Contexto e Justificativa:** A persistência da missão inicial de Shinigami (MAIN-SUB-01) sofria risco de duplicação de itens (Asauchi) e softlock em caso de morte do jogador ou despawn do boss. A auditoria P0 de 06-07/11/2026 formalizou a separação metodológica estrita entre os 187 testes de regressão offline (`MvpRegressionTest.java`) e os 302 GameTests headless no servidor Forge (`runGameTestServer`).
- **Decisões Únicas Comprovadas:**
  1. Idempotência estrita: a restauração de sessão simulada garante delta = 0 itens no inventário e no chão após a entrega da Asauchi.
  2. Matemática exata de clone/morte: 250 SP - 100 SP = 150 SP, Rank 1 Zanjutsu, Mastery 15.5, sem inequações fracas.
  3. Detecção física de drop: em caso de inventário cheio, busca via AABB por `ItemEntity` (ModItems.ASAUCHI) no mundo.
  4. Normalização forçada vs estado transitório: Quincy normalizado para forma `sealed` preserva capability mas limpa flags voláteis.
  5. Persistência real em disco testada via escrita/leitura NBT de arquivo `.dat` temporário com FakePlayer.
- **Destino Proposto:** Integrar na íntegra como Seção 2 de `Docs/poderes/07-CANON-CAMPANHAS-E-PERSISTENCIA.md`.

### 4.2 Trilha 2 — Prompt Antigo: Prompt Antigravity Senbon Combate Ciclo 114
- **Fonte Primária:** `Docs/poderes/114-prompt-antigravity-senbon-combate-2026-10-26.md`.
- **Contexto e Justificativa:** Prompt de trabalho emitido em 26/10/2026 pelo Codex para o Antigravity solicitando vincular a katana aos canais da mão e desenhar um corte diagonal experimental.
- **Razão da Superação:**
  1. O corte diagonal solicitado no ciclo 114 gerou problemas de colisão e travamento de locomoção (documentos 127 e 132).
  2. O ciclo 137 reconstruiu a pose via storyboards, e o ciclo 151 (05/11/2026) descartou formalmente a animação proprietária em favor do combo nativo de 3 golpes do Better Combat.
  3. O prompt representa uma ordem de execução pontual há muito concluída e superada tecnicamente.
- **Destino Proposto:** Arquivar em `Docs/poderes/historico/prompts/2026-10/114-prompt-antigravity-senbon-combate.md` com cabeçalho de status `SUPERADO POR CICLO 151`.

### 4.3 Trilha 3 — Caso Ambíguo: Contato Ivan / XERJ e Licenciamento Hyōrinmaru
- **Fonte Primária:** `Docs/poderes/continuidade-quincy-senbon-xerj-2026-10-31.md` (linhas 15 a 22).
- **Contexto e Justificativa:** Em 31/10/2026, Ivan (`founders@xerj.org`) enviou e-mail manifestando interesse em indexar trechos do commit `1791be5d4fcb6d218b821f229953ad67cda0d7bb` (Hyorinmaru) no Corpus Hub do XERJ com atribuição, consultando sobre permissão MIT ou manutenção de GPL-3.0.
- **Fatos e Ambigüidades Documentadas:**
  1. Repositório é regido por GPL-3.0 (com herança de Dragon Mine Z); a licença MIT permitiria reutilização proprietária por terceiros sem obrigação de reciprocidade.
  2. A autoria de todas as contribuições e stems de áudio incluídos no commit de 74 arquivos não é comprovadamente exclusiva do projeto.
  3. Foi elaborado rascunho de resposta pelo Codex mantendo a preferência humana por GPL-3.0, mas **o e-mail nunca foi enviado e o histórico disponível não registra envio nem resposta posterior**.
  4. Nenhum agente tem permissão para conceder licenças, renunciar a direitos ou enviar comunicações externas.
- **Destino Proposto:** Mover para `Docs/licenciamento/01-CANON-LICENCAS-E-TERCEIROS.md` (Seção 4: Consultas de Terceiros e Caso XERJ), preservando os alertas de salvaguarda jurídica e o histórico integral do rascunho não enviado.

---

## 5. Proposta de Consolidação Canônica (C3)

Propõe-se estruturar a documentação de poderes do mod em **poucos documentos canônicos de referência durável**, agrupados por tema, com sumários estruturados e diretórios históricos limpos:

```
Docs/
├── poderes/
│   ├── 00-CANON-GOVERNANCA-E-CONTINUIDADE.md
│   ├── 01-CANON-RYUJIN-JAKKA.md
│   ├── 02-CANON-SENBONZAKURA-HAKUTEIKEN.md
│   ├── 03-CANON-QUINCY-ISHIDA.md
│   ├── 04-CANON-HYORINMARU.md
│   ├── 05-CANON-BENIHIME.md
│   ├── 06-CANON-NOZARASHI-E-COMBATE.md
│   ├── 07-CANON-CAMPANHAS-E-PERSISTENCIA.md
│   ├── 08-CANON-SKILLS-E-AUTOMACAO.md
│   ├── auditoria-documental-poderes-mapa.md       (entregável C)
│   ├── auditoria-documental-poderes-resumo.md     (entregável C)
│   ├── historico/                                (arquivamento de relatórios e prompts passados)
│   │   ├── ryujin/
│   │   ├── senbonzakura/
│   │   ├── quincy/
│   │   ├── hyorinmaru/
│   │   ├── benihime/
│   │   └── prompts/
│   ├── qa/                                       (preservação integral de evidências brutas)
│   └── media/                                    (preservação integral de storyboards e capturas)
└── licenciamento/
    └── 01-CANON-LICENCAS-E-TERCEIROS.md
```

### 5.1 Sumário Estruturado dos Documentos Canônicos

#### `00-CANON-GOVERNANCA-E-CONTINUIDADE.md`
1. **Visão e Metodologia Multi-Frente:** Papéis do Codex e Antigravity, governança de checkouts e branches.
2. **Histórico Consolidado de Decisões:** Compilação dos 16 ciclos fundamentais de `00-CONTINUIDADE-CODEX.md`.
3. **Protocolo de Integração e Evidências:** Critérios de aceite, validação proporcional e não-inferência.
4. **Roadmap Canônico Unificado:** Estado das transformações, raças ativas e itens adiados (Aizen, Gin).

#### `01-CANON-RYUJIN-JAKKA.md`
1. **Identidade e Contratos:** Shikai e Bankai Zanka no Tachi; contrato 60/40 de Reiatsu e liberação.
2. **Coreografia e Cinemática v16:** Câmera frontal 3/4, sol contínuo de 15s, anéis solares e olho de brasa.
3. **Efeitos Visuais e Shaders:** Shimmer bloom, materiais emissivos e compatibilidade com perfis gráficos.
4. **Áudio de Bankai:** Mixagem da Trilha B, stems de voz Vorbis 48 kHz mono e ducking dinâmico.
5. **Matriz de Validação e Testes:** Asserções de GameTests e suíte de regressão offline.

#### `02-CANON-SENBONZAKURA-HAKUTEIKEN.md`
1. **Identidade e Contratos:** Shikai e Bankai Senbonzakura Kageyoshi.
2. **Coreografia de Espada:** Combo nativo Better Combat (corte direito, corte esquerdo e estocada central).
3. **Shūkei: Hakuteiken v3:** Modelo Blockbench, rig GeckoLib articulado de asas e asas espelhadas.
4. **Mar de Pétalas e Prisão Garden:** Campo floral de solo a cada 10t e contenção sob teto com 21 HP.
5. **Validação Visual e GameTests:** Provas de bancada e matriz multicenários.

#### `03-CANON-QUINCY-ISHIDA.md`
1. **Identidade e Progressão Racial:** Restrições de raça Quincy e consumo de PE/Stamina.
2. **Arco Espiritual Kojaku:** Disparo de flechas Reishi de 64 blocos com colisão contínua.
3. **Habilidades Avançadas:** Seele Schneider (H), Licht Regen (N), Hirenkyaku (B) e Sprenger (C).
4. **Vollständig:** Manifestação de asas, rig de 11 bones, 6 animações GeckoLib e storyboards.
5. **Persistência de Dados:** Isolamento estrito de `QuincyData` em NBT.

#### `04-CANON-HYORINMARU.md`
1. **Identidade e Contratos:** Shikai e Bankai Daiguren Hyōrinmaru de Hitsugaya Tōshirō.
2. **Dragão Glacial e Hidra:** Modelo articulado, baforada de geada e scutes sobrepostos.
3. **Manipulação Climática:** Tempestade de neve, território congelado e pacotes sincronizados.
4. **Técnicas e Armadura de Gelo:** Ryūsenka e placas corporais.

#### `05-CANON-BENIHIME.md`
1. **Identidade e Contratos:** Shikai e Bankai Kannonbiraki Benihime Aratame de Kisuke Urahara.
2. **Rede Shibari e Hadō 91:** Rede de contenção e Senju Kōten Taihō (substituto aprovado do gigai).
3. **Manifestação e Câmera:** Modelo de marionete gigante e acompanhamento de corte frontal.
4. **Áudios Autorizados:** Falas e trilhas de invocação aprovadas.

#### `06-CANON-NOZARASHI-E-COMBATE.md`
1. **Nozarashi e Berserk Mode:** Kit de Zaraki Kenpachi, dreno de tapa-olho e alteração cosmética de pele/olhos.
2. **Mecânica de Stamina:** Dreno por esquiva, corrida e ataques básicos; bloqueio e exaustão.
3. **Integração Better Combat:** Piloto Asauchi, custos por golpe e cancelamento de preparação incompatível.

#### `07-CANON-CAMPANHAS-E-PERSISTENCIA.md`
1. **Campanha Shinigami Substituto:** Arco narrativo de 28 missões M13.
2. **Persistência P0 (MAIN-SUB-01):** Encontro de Rukia, claim idempotente de Asauchi e combate com Acidwire.
3. **Contratos de Serialização:** Schema 9 de NBT, integridade de morte/clone e testes de reinício em disco.
4. **Suíte de Testes Forge:** Matriz de 302 GameTests headless.

#### `Docs/licenciamento/01-CANON-LICENCAS-E-TERCEIROS.md`
1. **Regime Geral de Licenciamento:** Licença GPL-3.0 do Bleach Mod e herança Dragon Mine Z.
2. **Recursos de Terceiros e Atribuições:** Voz Mei (HTS Voice / CC-BY 3.0) e WAVs do usuário.
3. **Direitos Reservados de Bleach e Minecraft:** Separação entre código e propriedade intelectual da franquia.
4. **Dossiê Ivan / XERJ:** Registro completo do contato de 31/10/2026, preferência mantida por GPL-3.0, ausência de autorização MIT e comprovação de que nenhum e-mail foi enviado.

---

## 6. Guia para Retomada da Auditoria e Consolidação

Para que qualquer operador humano, agente Codex ou nova sessão Antigravity possa dar continuidade ao trabalho sem retrabalho, recomenda-se:

1. **Leitura Prévia:** Consultar este relatório (`auditoria-documental-poderes-resumo.md`) e o mapa exaustivo (`auditoria-documental-poderes-mapa.md`).
2. **Preservação de Evidências:** Nunca mover ou apagar arquivos das pastas `Docs/poderes/qa/` ou `Docs/poderes/media/` sem aprovação humana, pois guardam valor probatório.
3. **Execução da Consolidação:** Quando a consolidação for autorizada pelo usuário, redigir primeiro os 8 documentos canônicos a partir das seções mapeadas, testar links internos e só então mover os arquivos históricos para `Docs/poderes/historico/`.
4. **Validação Automática:** Executar `python tools/check_doc_links.py` após qualquer movimentação para assegurar zero links quebrados na documentação canônica.

> **Status de Entrega da Frente C:** Inventário 100% concluído, 243 documentos mapeados, evidências agrupadas e destinos definidos.

---

## 7. Adendo da Fase Corretiva (09/11/2026): Reconciliação de Snapshots, Rótulos Fato vs Hipótese e Entregas Separadas

### 7.1 Reconciliação Matemática Entre `9f75b679`, `662239f1` e `bf500607`

| Snapshot / Base | Total Rastreado (`Docs/poderes`) | Total `.md` Rastreado | Delta Explicado |
| :--- | :---: | :---: | :--- |
| **`9f75b679`** (Base do mapa inicial de 07/11) | 6.480 | 243 | Contém os 2 exclusivos da Frente B (`antigravity-p0-rukia-*`), sem os 36 arquivos de 05–07/11 da `Feature-Poderes-bankais`. |
| **`662239f1`** (`merge-base` com `Feature-Poderes-bankais`) | 7.611 | 277 | `243 - 2 (exclusivos B) + 36 (novos 05–07/11) = 277` `.md`. |
| **`bf500607`** (`HEAD` de `feature/homologacao-loop-principal`) | 7.613 | 279 | Merge de `662239f1` + `9f75b679`: `277 + 2 (exclusivos B) = 279` `.md`. |
| **Estado atual do worktree (`Docs/poderes`)** | — | **300** | `279 (HEAD) - 3 (duplicatas .md de qa/antigravity-host/) + 2 (teste-mods) + 8 (08–09/11) + 14 (guias canônicos, índice e manifestos) = 300` `.md`. |

### 7.2 Separação Estrita entre Regra Vigente, Relato de QA e Hipótese/Proposta nas 5 Trilhas Críticas

1. **P0 / Rukia (`MAIN-SUB-01`):**
   - *Regra vigente de produto (GDD):* A aquisição definitiva e reposição de Asauchi pós-perda pertencem a Ōetsu Nimaiya em [`Docs/game-design/11-itens-e-economia.md`](../game-design/11-itens-e-economia.md) (`M11`).
   - *Contrato técnico testado em suíte automatizada:* `187` regressões unitárias (`MvpRegressionTest`) e `302` GameTests headless (`P0RukiaPersistenceGameTests`) em [`historico/persistencia/antigravity-p0-rukia-auditoria-persistencia-2026-11-06.md`](historico/persistencia/antigravity-p0-rukia-auditoria-persistencia-2026-11-06.md) e [`historico/persistencia/p0-auditoria-dados-saves-2026-11-05.md`](historico/persistencia/p0-auditoria-dados-saves-2026-11-05.md).
   - *Relato de QA vs Homologação Pendente:* Testes com `FakePlayer` ou restauração em memória não substituem a homologação em **dois processos servidores Forge consecutivos** sobre o mesmo diretório `world/` nem resolvem a decisão de produto sobre receita comum vs rota Ōetsu ([`revisao-ryujin-antigravity-lore-2026-11-09.md`](revisao-ryujin-antigravity-lore-2026-11-09.md)).
   - *Hipótese / Proposta técnica:* As fatias P1/P2 em [`historico/persistencia/antigravity-p0-rukia-proposta-fatia-p1-p2-2026-11-06.md`](historico/persistencia/antigravity-p0-rukia-proposta-fatia-p1-p2-2026-11-06.md) são propostas técnicas subordinadas aos módulos `M05–M08` e `M13` do GDD.
2. **Quincy / Uryū Ishida:**
   - *Regra vigente de produto (GDD):* Árvore e progressão Quincy regidas por `M06–M08` ([`03-CANON-QUINCY-ISHIDA.md`](03-CANON-QUINCY-ISHIDA.md)).
   - *Especificação visual e isolamento:* Pranchas de modelagem de 05/11 ([`historico/quincy/quincy-pranchas-modelagem-2026-11-05.md`](historico/quincy/quincy-pranchas-modelagem-2026-11-05.md)) e prompts de isolamento ([`prompt-antigravity-a-quincy-plano-fases-2026-11-09.md`](prompt-antigravity-a-quincy-plano-fases-2026-11-09.md)); candidato da Frente A permanece pendente de retorno e homologação visual.
3. **Ryūjin Jakka / Zanka no Tachi:**
   - *Implementado em código/QA local:* Sol contínuo v14e/v16, matriz de fogo em [`historico/ryujin/ryujin-matriz-fogo-2026-11-08.md`](historico/ryujin/ryujin-matriz-fogo-2026-11-08.md), áudio de 15s em QA local ([`historico/ryujin/ryujin-audio-15s-integracao-local-2026-11-07.md`](historico/ryujin/ryujin-audio-15s-integracao-local-2026-11-07.md)).
   - *Em proposta / pendente de gate:* Prioridade de leitura da lâmina antes da coroa de chamas, profundidade e coesão com Higashi, comparativo de backends VFX e observação com segundo cliente ([`revisao-ryujin-antigravity-lore-2026-11-09.md`](revisao-ryujin-antigravity-lore-2026-11-09.md)).
4. **Ivan / XERJ (Licenciamento):**
   - *Estado factual estrito:* Preferência humana por **GPL-3.0**, **escopo e atribuição em aberto**, **ausência de autorização MIT** e **ausência de confirmação de envio de e-mail** ([`continuidade-quincy-senbon-xerj-2026-10-31.md`](continuidade-quincy-senbon-xerj-2026-10-31.md) preservado na raiz e consolidado em [`licencas/01-CANON-LICENCAS-E-TERCEIROS.md`](licencas/01-CANON-LICENCAS-E-TERCEIROS.md)).
5. **Prompts Encerrados vs Prompts Ativos:**
   - Os 35 prompts de ciclos encerrados (outubro a 07/11, como o ciclo 114 de Senbonzakura superado pelo ciclo 151) estão arquivados em `Docs/poderes/historico/prompts-encerrados/` com indicação de sucessor, enquanto os 7 prompts ativos de 08–09/11 permanecem na raiz de `Docs/poderes/`.

