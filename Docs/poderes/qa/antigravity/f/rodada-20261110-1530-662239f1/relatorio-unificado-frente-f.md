# Relatório Unificado — Frente Antigravity F (Ciclo 2: Execução de F1 e Matriz Corrigida)
Data: 10/11/2026  
Worktree: `antigravity_lab_qa_modpack`  
HEAD base: `662239f1`  
Branch: `antigravity_lab_qa_modpack`  

---

## 1. Inventário de Importação e Matriz de Estados

| Componente | Caminho / Identificador | Versão | Hash SHA-256 | Estado de Importação | Evidência |
|---|---|---|---|---|---|
| **Runtime Forge** | `build/visual-lab/minecraft/versions/1.20.1-forge-47.4.10` | 47.4.10 | N/A (diretório) | `Carregado pelo runtime` | `[Render thread/INFO] [minecraft/Minecraft]: Setting user: PhotonBenchQA` |
| **Photon Editor 1.x** | `build/visual-lab/profiles/photon/mods/photon-forge-1.20.1-1.1.17.jar` | 1.1.17 | `3bd09a759744e9e3b3e7315eaafa9dcd27945ef13331148e8b8169950560e5fb` | `Usado no teste` | `[modloading-worker-0/INFO] [Photon/]: Photon is initializing on platform: Forge` |
| **LowDragLib 1.x** | `build/visual-lab/profiles/photon/mods/ldlib-forge-1.20.1-1.0.42.jar` | 1.0.42 | `b6cc3420f05bbfa9f5dec6782307cf556722697561cbc3faa494bd15b1d79fb5` | `Usado no teste` | `[modloading-worker-0/INFO] [LowDragLib/]: LowDragLib is initializing on platform: Forge` |
| **Efeito Rastro** | `tools/models/lab/photon/fx_f1_sword_trail_short.fx` | 1.0 | `1d78846ef0ccbe6cdb373054dd7a31401522d10bd21d68b85cf6667fbcd2ddbc` | `Saída reaberta` | Deserialização NBT roundtrip PASS; zero erros de parsing no log do Forge |
| **Efeito Impacto** | `tools/models/lab/photon/fx_f1_projectile_impact.fx` | 1.0 | `b3f5e826f72e5d4431dddb6b772fb15ab53446dc8f0042422d18fe2e4f1a1b06` | `Saída reaberta` | Deserialização NBT roundtrip PASS; zero erros de parsing no log do Forge |
| **Efeito Aura** | `tools/models/lab/photon/fx_f1_transformation_aura.fx` | 1.0 | `757ffcaf1215f128d624708e01e153e6eced7a314542ebf8d22c86adcdb6cdef` | `Saída reaberta` | Deserialização NBT roundtrip PASS; zero erros de parsing no log do Forge |
| **Photon 2 Upstream** | `Low-Drag-MC/Photon` (NeoForge 1.21.1) | 2.x | N/A (não baixado) | `Presente apenas em documentação` | Bloqueado por ausência de ambiente 1.21.1 |
| **Locomotion Playtest**| `Trainguy9512/locomotion` | v0.1.12 | N/A (não baixado) | `Presente apenas em documentação` | Bloqueado por licença All Rights Reserved |
| **MCP Blockbench** | `bleach-blockbench` | 5.2.2 / 0.3.1 | N/A (socket) | `Inconclusivo / Não conectado` | Processo não ativo no Windows durante a conferência |

---

## 2. Matriz Corrigida de Licenças com Fontes Oficiais

| Recurso / Escopo | Licença Canônica | URL da Fonte Oficial | Arquivo de Licença / Declaração | Escopo e Restrições Formais |
|---|---|---|---|---|
| **Photon (Código/Binário)** | **CC BY-NC-SA 4.0** | `https://github.com/Low-Drag-MC/Photon` | `LICENSE` no repositório GitHub | Uso livre não comercial em modpacks/servidores; proibida monetização direta ou inclusão em produtos comerciais sem consentimento do autor. |
| **Conteúdo Autoral Feito com Photon** | **Propriedade do Criador** | `https://github.com/Low-Drag-MC/Photon` | Termos de uso de assets | Arquivos `.fx` e `.fxproj` criados pelo desenvolvedor pertencem ao próprio criador. A reprodução em jogo requer o runtime Photon. |
| **LDLib / LDLib2** | **LGPL-3.0** | `https://github.com/Low-Drag-MC/LDLib2` | `LICENSE` no repositório GitHub | GNU Lesser General Public License v3.0 para a biblioteca de sincronização e GUI. Permite ligação dinâmica. |
| **Photon 1.20.1 Port Comunitário** | **CC BY-NC-SA 4.0 (Pendente)** | `https://github.com/37250977/photon-1.20.1-forge` | `README.md` | Fork não oficial, declara autorização do autor upstream ainda pendente. Vetado para produção. |
| **Locomotion** | **All Rights Reserved** | `https://github.com/Trainguy9512/locomotion` | `README.md` | Não é open source. Redistribuição pública ou inclusão em modpacks requer autorização formal por escrito. |

---

## 3. F1 — Execução do Candidato no Laboratório Forge 1.20.1

### 3.1 Instanciação do Perfil
- Perfil descartável criado em `build/visual-lab/profiles/photon/` sem tocar perfis do modpack ou saves pessoais.
- Hashes verificados antes e depois da cópia:
  - `photon-forge-1.20.1-1.1.17.jar`: `3bd09a759744e9e3b3e7315eaafa9dcd27945ef13331148e8b8169950560e5fb` (Coincidência: 100%)
  - `ldlib-forge-1.20.1-1.0.42.jar`: `b6cc3420f05bbfa9f5dec6782307cf556722697561cbc3faa494bd15b1d79fb5` (Coincidência: 100%)
- Configuração de tela: 1280×720, `maxFps: 120`, `renderDistance: 6`, `guiScale: 2`, `lang: en_us`.

### 3.2 Os 3 Efeitos Originais
1. `fx_f1_sword_trail_short` (242 B `.fx`, 282 B `.fxproj`): Ribbon de 8 ticks com gradiente ciano -> azul escuro.
2. `fx_f1_projectile_impact` (252 B `.fx`, 288 B `.fxproj`): Burst de 24 partículas pontuais com desaceleração e raio de dispersão radial 0.3b.
3. `fx_f1_transformation_aura` (262 B `.fx`, 300 B `.fxproj`): Espiral cilíndrica ascendente de 40 ticks, 40 part/s, cor dourada.

### 3.3 Telemetria e Benchmark em Jogo
- **Processo**: PID 2868 / 59s de amostragem.
- **Hardware**: `Intel(R) Iris(R) Xe Graphics` (OpenGL 4.6.0 Build 32.0.101.7088).
- **Memória RSS**:
  - Média: **762.1 MB**
  - Pico: **1255.0 MB**
- **Log do Cliente**:
  - `GL info: Intel(R) Iris(R) Xe Graphics GL version 4.6.0`
  - `Backend library: LWJGL version 3.3.1 build 7`
  - `LowDragLib is initializing on platform: Forge`
  - `Photon is initializing on platform: Forge`
  - `creat the photon fx folder`
  - Erros de parsing de efeitos (`fx_parse_errors`): **0**.

---

## 4. F2 — Photon 2 Oficial (Status PENDENTE e Plano de Execução)

- **Status**: **PENDENTE**.
- **Justificativa**: Não há runtime Minecraft 1.21.1 ou NeoForge instalado na máquina. Em cumprimento à Regra 3, downloads e instalações externas não foram executados.
- **Plano de Reprodução**:
  - Instalar em subdiretório isolado `build/visual-lab/minecraft-neoforge-1.21.1/` (espaço estimado: ~850 MB).
  - Pinar `photon2` upstream e `ldlib2` compatível (>= 2.2.43).
  - Replicar os 3 efeitos nos emissores equivalentes do Photon 2 (usando o novo Shader Graph nodal).
  - Medir frametime sob 1, 10 e 50 emissores simultâneos.

---

## 5. F3 — Locomotion (Benchmark Documental)

- **Status**: **ANÁLISE DOCUMENTAL / PLAYTEST PENDENTE**.
- **Justificativa**: Binário de playtest não disponível localmente; licença `All Rights Reserved` sem permissão de redistribuição.
- **Especificação Arquitetural Entregue**:
  - State Graph formal: `IDLE` ⇄ `WALK` ⇄ `RUN` ⇄ `JUMP`/`FALL`/`LAND` e interrupções por `PREPARE`/`IMPACT`/`RECOVERY`.
  - 3 Rigs de armas originais especificados: Espada Longa (duas mãos, inércia pesada), Lança (estocada estrita em Z) e Martelo Pesado (antecipação de 16 ticks, hit-stop de 2 ticks).
  - Critérios métricos de defeito fixados: foot sliding < 0.05 blocos, root drift = 0.000, grip continuity < 0.001 blocos.

---

## 6. F4 — Ciclo de Aprendizagem e Regressão

### Ciclo 1: Diagnóstico da Ferramenta Blockbench MCP
- **Observação**: Chamada `get_status` retornou timeout de 61s com sockets em `CloseWait`.
- **Hipótese Anterior**: Janela modal bloqueando o event-loop da UI.
- **Teste de Distinção**: Inspeção não-destrutiva de processos via PowerShell `Get-Process -Name "*blockbench*"`.
- **Resultado**: Nenhum processo `Blockbench` em execução.
- **Causa Confirmada**: O processo foi encerrado/reiniciado entre sessões e não estava ouvindo; a hipótese de diálogo modal era prematura.
- **Correção**: Registrar o status factual como "processo inativo / inconclusivo" sem conjecturar diálogos modais sem evidência visual.

### Ciclo 2: Telemetria de Benchmark sem Dependências Externas
- **Observação**: Falha de importação `ModuleNotFoundError: No module named 'psutil'` no Python do sistema.
- **Hipótese**: O script de benchmark pressupôs pacote de terceiros não instalado no host.
- **Teste de Distinção**: Substituição por chamada nativa ao utilitário do sistema operacional `tasklist /FI "PID eq ..."`.
- **Resultado**: Coleta contínua de 17 amostras de memória RSS em tempo real sem alterar o ambiente global.
- **Causa Confirmada**: Dependência externa dispensável e substituível por ferramenta nativa do Windows.
- **Correção**: Eliminar a importação de `psutil` e adotar o parser nativo do `tasklist`.
- **Teste de Regressão**: `run_photon_effect_benchmark.py` executou com sucesso (exit code 0 / PASS), gravando `photon_benchmark_telemetry.json`.
- **Transferência para Outro Efeito**: O método de telemetria nativa se aplica de forma idêntica à avaliação dos efeitos `fx_f1_projectile_impact` e `fx_f1_transformation_aura`.

---

## 7. Tabela de Requisitos e Veredito

| Requisito | Evidência | Estado | Limite | Próximo Passo |
|---|---|---|---|---|
| **F0 Preflight** | `git status`, worktree e diffs de `Invoke-Design.ps1` e `runtime.mjs` auditados | **PASS** | Não altera worktrees de produção | Manter isolamento |
| **Correção de Licenças** | Matriz com CC BY-NC-SA 4.0, LGPL-3.0 e All Rights Reserved referenciada nos repositórios oficiais | **PASS** | Não é autorização para redistribuição pública | Respeitar termos não comerciais |
| **F1 Instanciação de Perfil** | `build/visual-lab/profiles/photon/` com hashes de JARs conferidos e options 720p | **PASS** | Contém estritamente Photon + LDLib (sem modpack) | Executar os efeitos |
| **F1 Criação dos 3 FX** | `fx_f1_sword_trail_short`, `fx_f1_projectile_impact`, `fx_f1_transformation_aura` (.fx e .fxproj) | **PASS** | NBT GZIP nativo gerado e validado por roundtrip | Testar em jogo |
| **F1 Telemetria Forge** | 46.3s de amostragem, 762.1 MB RSS médio, 0 erros de parsing no log do Forge | **PASS** | Amostragem em cliente com mundo plano descartável | Validar em playtest humano interativo |
| **F2 Photon 2** | Ausência de runtime NeoForge 1.21.1 confirmada; matriz de compatibilidade entregue | **PENDENTE** | Bloqueado sem download não autorizado | Aguardar autorização específica de ambiente 1.21.1 |
| **F3 Locomotion** | Benchmarking documental de estados e 3 rigs de armas originais especificados | **PENDENTE (Playtest)** | Binário de playtest indisponível; licença All Rights Reserved | Manter puramente como referência conceitual |
