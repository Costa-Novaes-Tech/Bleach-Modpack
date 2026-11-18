# Frentes do Antigravity e limpeza de worktrees

Inventário de 09/11/2026. A branch de integração é `Feature-Poderes-bankais`, com `662239f1` tanto no checkout principal quanto no GitHub consultado. O checkout principal contém alterações locais de documentação. As contagens das frentes são instantâneos de ambientes em execução. Divergência abaixo significa commits exclusivos da feature / commits exclusivos da branch.

## Mapa das cinco frentes

| Frente e checkout | Branch e HEAD local | Divergência | Conteúdo verificado e encaminhamento |
| --- | --- | ---: | --- |
| A · `Bleach-Modpack-quincy-refino-v11` | `codex/quincy-vollstandig-refino-v11` · `9eb6a057` | 3 / 0 | Trabalho local de Vollständig, renderer e ponte visual da flecha, geometria, animações, texturas, GameTests e evidências. Também há edições locais em skills, continuidade, roadmap e logs. Separar o candidato produtivo dos arquivos de coordenação e dos logs antes de integrar. A ref da branch não apareceu no GitHub |
| B · `Bleach-Modpack-design` | `codex/senbon-hakuteiken-blockbench` · `25a40371` | 3 / 7 | Os sete commits exclusivos da feature são de P0/Rukia: fixtures, testes de persistência, recuperação e relatórios. Há GameTest e orquestrador novos, ainda locais. O orquestrador chama `runGameTestServer` e o teste usa FakePlayer. Revisar a prova pelo lifecycle real executado antes de promover. Também há arquivos de C e um modelo Quincy local que não pertencem ao pacote B. GitHub em `a850001c`, 20 commits atrás do HEAD local |
| C · `Bleach-Modpack-documentacao` | `feature/homologacao-loop-principal` · `bf500607` | 0 / 7 | A feature atual é ancestral. Dos sete commits exclusivos, quatro são de P0 compartilhados com B e três são merges da homologação. Índice, guias canônicos e reorganização documental estão no diff local. GitHub em `891bee91`. Extrair um candidato exclusivamente documental em cima da feature atual. Um merge integral da homologação também traria trabalho de B |
| D · worktree do Antigravity | `antigravity_lab_qa_modpack` · `662239f1` | 0 / 0 | Diário de treinamento e laboratório local com modelos, animações, áudio, scripts e saídas de exercício em `tools/lab_d_qa`. O inventário encontrou mais de mil arquivos não rastreados. Preservar fontes e amostras que sustentam o aprendizado, separar saídas regeneráveis. O laboratório permanece em sua branch. A ref não apareceu no GitHub |
| E · worktree do Antigravity | `antigravity_maestria_mentor_shunpo` · `662239f1` | 0 / 0 | Especificação e protótipo locais de Shunpo, com alterações em progressão, status e rede, mais `ShunpoService` e `ShunpoC2S`. O documento descreve o estado de especificação, enquanto o diff já contém implementação experimental. Rever compra única, saldo, treino válido, pacote C2S, persistência e migração antes de promover. A ref não apareceu no GitHub |

### Bloqueio imediato de integração de C

O relatório de simulação de C afirma que os originais permanecem nos caminhos anteriores. O Git mostra remoções locais desses caminhos e arquivos novos em `historico/`. Na amostra de 251 Markdown marcados como removidos, 104 têm correspondência de conteúdo integral entre os 249 Markdown novos do histórico, mesmo aceitando normalização CRLF/LF. Os demais podem ter links ou texto reescritos, podem estar em outro destino ou podem estar faltando. A comparação de hash, por si só, não distingue esses casos.

Preservar o diff de C e revisar duas entregas separadas. Primeiro, o índice e os guias vigentes em um diff que mantenha os originais. Depois, uma lista explícita dos movimentos, com caminho antigo, destino, verificação de referências e explicação de cada alteração de conteúdo. Antes de aprovar a segunda, revisar os casos sem correspondência integral e confirmar ausência de perda de decisões, autoria, licenças ou evidências. A lista também deve separar os utilitários locais que aparecem fora de `Docs/poderes`.

## Atualizações e integração

1. Cada responsável fixa o HEAD e o diff da fase, separa código, documentação, evidência e arquivos gerados. Para frentes com trabalho não rastreado, primeiro preparar um ponto recuperável e verificá-lo. Um HEAD igual à feature não significa entrega vazia.
2. Antes de atualizar uma frente, comparar sua base com a ref atual de `Feature-Poderes-bankais` e registrar a origem dos conflitos. Atualizar uma frente por vez após seu checkpoint, dentro de sua própria branch, e repetir os testes afetados. Usar o nome exato da branch de integração. `Feature-Bankais-Poderes` é outra ref local e não é a base operacional.
3. A e B podem preparar candidatos independentes. A traz somente Quincy, com prova do disparo e preservação da autoridade de combate. B traz somente as provas e fixtures P0 aprovadas. C passa primeiro por revisão documental independente para evitar importar B em duplicidade. D entrega aprendizado, fonte e evidência, sem necessidade de merge do laboratório. E pode avançar em protótipo, com promoção condicionada a P0, aquisição e persistência.
4. No candidato de integração, revisar caminhos sobrepostos em saves, rede, assets e documentação, rodar as verificações pertinentes na combinação final e apresentar commits ou diff por frente, resultados e limitações. Integração em `Feature-Poderes-bankais` fica sujeita a autorização específica.

## Espaço e ordem de limpeza — adiada até encerrar frentes prioritárias

**Decisão de 09/11:** não iniciar limpeza enquanto as frentes A–E e os desenvolvimentos principais estiverem em andamento. Os tamanhos e candidatos abaixo são inventário de planejamento, não ordem para remover. Ao encerrar as frentes, revalidar processos, proprietário e uso dos caminhos, pois este retrato pode estar desatualizado. Só então produzir lote revisável e executar com autorização.

São nove checkouts registrados, com cerca de **52,5 GiB de tamanho lógico somado**. A medição soma o tamanho dos arquivos visíveis e não estima com exatidão os blocos que o Windows liberará. O repositório de objetos Git é compartilhado e aparece uma vez no checkout principal. `git worktree prune --dry-run --verbose` não mostrou registros órfãos.

| Checkout | Tamanho | Decisão proposta |
| --- | ---: | --- |
| Principal · `Feature-Poderes-bankais` | 19,93 GiB | Manter. Classificar primeiro os 12,87 GiB de `run-benihime-qa` ignorados pelo Git. O subdiretório `base` sozinho tem cerca de 9,72 GiB. Separar saves, logs e evidências únicas das execuções e caches que podem ser refeitos |
| B · design | 8,45 GiB | Ativo. Cerca de 5,88 GiB em QA de bancada. Preservar os saves e os logs do P0 e classificar execuções antigas só após a fase atual |
| Ryūjin · teste de mods | 6,47 GiB | Ativo. `build/visual-lab` contém JARs, perfis, runtime, shaders, saves, capturas e rollback. Classificar por perfil ou ensaio em vez de limpar `build` inteiro |
| D · laboratório | 3,70 GiB | Ativo. Separar fontes, áudio e saídas de treinamento antes de arquivar. Cerca de 0,92 GiB em `build` |
| Quincy · rig antigo | 3,17 GiB | Primeiro candidato a desmobilizar após verificar o dono e preservar a bancada local. Git limpo para arquivos rastreados e não rastreados comuns, com QA e outros dados ignorados. `7664737a` é ancestral da feature |
| A · Quincy v11 | 2,82 GiB | Ativo, com código e evidências locais ainda fora de commit |
| C · documentação | 2,74 GiB | Ativo, com reorganização local em revisão |
| E · mentor/Shunpo | 2,74 GiB | Ativo, com alterações em código e docs fora de commit |
| Codex · áudio em `main` | 2,52 GiB | Candidato a desmobilizar após conferir o vínculo com o chat e os artefatos ignorados. Git limpo para arquivos rastreados e não rastreados comuns |

Ordem de execução quando houver janela de manutenção:

1. Revalidar processos, dono do checkout, status, branch, SHA e uso do caminho por launchers, scripts e MCPs. Produzir uma lista de alvos absolutos, com tamanho, classe e motivo. Priorizar QA temporário do checkout principal e depois os dois checkouts antigos. Só se programa limpeza dentro de worktree ativa após o agente terminar a fase e liberar o uso da pasta.
2. Classificar os alvos. Fontes, saves, perfis personalizados, JARs únicos, capturas citadas, logs comprobatórios e dados necessários a rollback entram no pacote de preservação. Caches, cópias verificadas e saídas comprovadamente regeneráveis entram no lote de limpeza. Verificar arquivo de destino, manifesto, hashes, ref e possibilidade de restaurar. Para WIP fora do Git, incluir o diff de index/worktree e os arquivos locais úteis. Ref ou bundle Git guarda commits, enquanto o pacote de arquivos guarda o que ainda está fora deles.
3. Apresentar o lote exato a remover e os itens que serão guardados. Após liberar o checkout antigo, retirar o worktree por Git ou pelo gestor do aplicativo que o criou, mantendo a branch. Remover saídas regeneráveis em alvos pontuais. Conferir espaço livre antes/depois, registro de worktrees, refs e possibilidade de recriar a bancada necessária. Evitar limpeza global que também alcance saves e evidências.
4. Modelo depois da limpeza: trabalho sequencial usa troca de branch no mesmo checkout. Frentes simultâneas ainda precisam de ambientes independentes, locais ou remotos. Manter só os checkouts em uso, recriá-los sob demanda a partir de branches recuperáveis e considerar checkout parcial para tarefas que não precisam de toda a mídia. Reavaliar caminhos fixos de launchers/MCPs antes de mudar o layout.

## Nossa feature

O acabamento v16 está em `Feature-Poderes-bankais`. A máscara da coroa, a variante integrada e os ajustes locais estão no diff de `codex/teste-mods-ryujin`, com o mesmo HEAD da feature. Preservar o JAR que o usuário testou e o manifesto do perfil como referência da próxima bateria. A coroa passou no teste humano como melhora. A espada ainda perde leitura durante o efeito e as partículas pequenas ficam pretas no perfil integrado.

1. Isolar fogo da lâmina, base e partículas soltas com pose, câmera e instante fixos. Confirmar a origem da sobreposição antes de criar a máscara do gume e da guarda. Conferir dia/noite, frente/¾ e mão dominante, em movimento.
2. Resolver as partículas pretas e medir o custo em cenário reproduzível. Conferir o tratamento do material no perfil integrado e no Shimmer isolado. A ponte do Complementary atua sobre terreno opaco. Avaliar luz no personagem como ensaio separado, com controles ON/OFF e tempo de quadro.
3. Ensaiar fundo grafite e brilho seletivo em passos independentes. Depois testar o mesmo calor concentrado no golpe Higashi, preservando o combate no primeiro candidato. Validar interrupção, limpeza e visão do observador antes da promoção do perfil. [Proposta visual anterior e limites](revisao-ryujin-antigravity-lore-2026-11-09.md#ryūjin-devolver-a-lâmina-ao-primeiro-plano)

Nesta rodada foram conferidos Git, estado dos arquivos e ocupação. A remoção de worktrees, a publicação de branches e a integração de candidatos são etapas posteriores.
