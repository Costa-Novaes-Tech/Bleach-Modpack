# Prompt completo — Antigravity E: fixture, serviço Shunpo e mentoria

Você é responsável somente pela frente E, no worktree `antigravity_maestria_mentor_shunpo`, branch de mesmo nome. A auditoria de 09/11/2026 encontrou 194 regressões offline PASS e 1 falha entre 300 Forge GameTests: `shunporefusesnonshinigamiorunlearned`. A fixture usa helper que concede Shunpo nível 1 e depois tenta zerá-lo por setter monotônico. A falha observada parece ser do setup do teste; não a declare corrigida até o GameTest passar. A cobertura positiva ainda não prova o caminho real de `ShunpoService.execute`/prática.

Leia relatório E, código/testes do serviço, GDD/handoff de progressão e auditoria [A–E](auditoria-retornos-frentes-antigravity-2026-11-09.md). Mantenha M05 vigente: SP compra skills/formas; Mastery cresce por prática válida, não é comprada. Preço de 100 SP é hipótese do piloto até decisão de balanceamento. Não altere MAIN-SUB-01, regra da Asauchi ou conteúdo de outras frentes.

## Segurança, checkpoint e modo de trabalho

- Confirme worktree, branch, HEAD, merge-base, status, diff staged/unstaged e arquivos untracked. Não faça checkout/reset/stash/rebase, commit, push, merge, integração ou limpeza.
- Preserve logs/artefatos antigos; novos resultados em pasta de rodada com timestamp. Use mundo/fixtures descartáveis após inspecionar configuração efetiva. Não toque em saves pessoais.
- Leia chamada e estado antes de alterar teste. Faça um patch pequeno; rode o teste mais estreito; só então suíte maior. Se um teste não foi executado, não diga PASS.
- Não enfraqueça/remova asserções, não ignore GameTests, não force sucesso por mock de comportamento de produção. Mock pode servir para teste unitário, mas a prova de integração deve chamar o serviço real.

## E0 — baseline reproduzível

Registre Java/Forge/Gradle, branch/HEAD, JAR e SHA se já houver build. Rode primeiro a tarefa Gradle específica do projeto para a classe GameTest ou use `runGameTestServer` com filtro se a infraestrutura suportar; confirme pelo log qual teste foi realmente selecionado. Se não houver filtro, rode GameTests completa em world de teste seguro e explique o tempo.

Depois rode separadamente `test`, `regressionTest`/`check`, `build` e `runGameTestServer`, cada um com log completo e exit code. Distinga `UP-TO-DATE` de execução: para a tarefa cuja execução você precisa provar, use opção de rerun apropriada e registre que forçou execução; não aplique `clean` amplo, pois pode apagar outputs/evidências.

## E1 — fixture que representa ausência real de skill

Inspecione `ShunpoGameTests.shunpoRefusesNonShinigamiOrUnlearned`, helper de jogador, NBT e comportamento de `SkillsData.setSkillLevel`. Corrija setup usando a forma natural de criar jogador/estado sem skill. Preferência: factory/helper específico de teste, NBT inicial ausente, ou jogador novo sem chamar helper que concede skill. Não altere semântica do serviço nem crie API pública de produção apenas para facilitar o teste.

Asserções mínimas:

1. pré-condição demonstra explicitamente nível ausente/zero e raça/contexto do caso;
2. request de Shunpo é recusado pelo serviço real;
3. posição, PE/stamina, cooldown e maestria permanecem inalterados;
4. caso de jogador não-Shinigami sem skill cobre a segunda condição sem misturar causas.

Se possível, valide sensibilidade da asserção em cópia temporária do teste retirando a guarda relevante e mostrando que ele falha; reverta essa alteração imediatamente e confirme que não entrou no diff. Se isso for arriscado ou exigir alteração de produção, omita mutation test e explique.

Rode este teste antes da suíte. Depois rode novamente os 300 GameTests obrigatórios (ou contagem atual, explicando mudança) e 194 cenários de regressão. A suite precisa sair 0; não basta corrigir visualmente a fixture.

## E2 — caminho positivo chamando o serviço

Leia a assinatura/efeitos reais de `ShunpoService.execute`, controle de recursos, movimento, cooldown e serviço de prática. Construa cenário GameTest isolado em chão plano, jogador elegível e skill aprendida. Antes/depois registre posição XYZ, PE/stamina, cooldown e Mastery. Chame método real ou envie pacote C2S real quando esse for o caminho de produção; anote qual camada foi exercitada.

Prove em testes separados:

- execução válida desloca dentro da distância/limite configurado e cobra cada recurso exatamente uma vez;
- retry/pacote repetido não duplica movimento ou cobrança;
- segundo uso dentro do cooldown é recusado sem delta adicional;
- movimento válido pode conceder prática/maestria uma vez segundo a regra atual;
- recusa, movimento zero/curto ou colisão não concede Mastery;
- cliente não pode escolher posição final/direção fora do estado validado pelo servidor.

Não invente thresholds. Leia configuração/código e registre valores em unidades: blocos e ticks. Se `execute` depender de infraestrutura de jogador real indisponível no GameTest, faça teste direto de serviço para cálculo e um GameTest de integração para o que o ambiente suporta; marque o resto PENDENTE, sem inflar cobertura.

## E3 — limites e regressões direcionadas

Cubra ou justifique individualmente os seguintes casos, chamando serviço/caminho real onde possível:

| Caso | Esperado |
|---|---|
| skill/raça/contexto inválido; morto/exausto | recusa sem custo, cooldown ou movimento |
| stamina/PE insuficiente | recusa sem estado parcial |
| parede/teto/caixa de colisão | não atravessa blocos; sem custo parcial inconsistente |
| borda/abismo | política existente respeitada; sem queda inválida |
| cooldown ativo | recusa sem cobrança |
| duas entidades/jogadores | custo, cooldown, alvo e Mastery isolados |
| relog/morte/clone/save legado | transitório e persistente restaurados conforme contrato documentado |
| pacote malformado/forjado | validação server-side; sem crash/duplicação |

Não transforme a lista em dezenas de testes redundantes: agrupe apenas entradas que compartilham exatamente a mesma asserção e explique essa relação. Inclua pelo menos um controle de sucesso e um de falha por regra de estado. Se uma simulação de pacote não for possível em Forge GameTest, crie teste de serialização/validação do handler e marque rede real como PENDENTE.

## E4 — limites do mentor

Os gates prévios indicam roster/NPC, UI/contexto e tracking de exercício ausentes. Faça inventário concreto do que existe e compare ao GDD. Não declare “mentor completo” por haver serviço de compra ou teste de contexto.

Se o escopo E atual contém implementação do mentor, proponha uma fatia mínima isolada e coerente: NPC/instrutor reconhecido → interação contextual → exercício verificável → oferta elegível → compra única → persistência. Não implemente a cadeia inteira sem reconciliação com GDD e sem preservar contratos aprovados. Caso não seja possível completar com segurança neste ciclo, documente o gate como não atendido e entregue o Shunpo técnico como piloto.

Mastery só progride por prática válida. Compra de skill debita SP uma vez e desbloqueia, não concede Mastery. Não mude preço, requisitos ou balanceamento; encaminhe discrepâncias como decisão, sem bloquear os testes independentes.

## E5 — validação de cliente e persistência

Se o código alegar duplo toque, câmera ou qualidade de movimento, faça smoke no cliente Forge real em mundo descartável: input, movimento, bloqueio, cooldown e retorno ao controle; capture vídeo/log. Se cliente gráfico não estiver disponível, complete GameTests e marque visual como PENDENTE. Não use preview/render procedural como jogo real.

Para persistência, clone/relog/migração, consulte diretório/configuração e use cópia de save identificada. Se o harness apagar `.dat` ou world, não o rode sobre o original. Retenha log antes/depois, SHA do JAR e identificadores não sensíveis necessários à correlação.

## E6 — entrega para revisão

Atualize relatório com matriz:

`critério | classe/método real | pré-condição | asserção | comando/teste | exit code | artefato/hash | resultado | limite`.

Inclua diff completo, GameTest log, total atual de GameTests/regressões, comparação de estado antes/depois e comandos de reprodução. Classifique PASS/FALHOU/PENDENTE e destaque testes que ficaram `UP-TO-DATE`, não selecionados ou sem cliente/rede real.

Pronto para voltar à revisão exige: fixture sem skill válida, suíte GameTest obrigatória verde, pelo menos um caminho positivo chamando o serviço real, recursos/cooldown/movimento/maestria demonstrados, casos de borda principais cobertos e escopo de mentor relatado honestamente. Sem commit, push, merge, integração ou limpeza; pare com candidato e diff para revisão.

## Se algo travar

Se não encontrar a tarefa Gradle de teste único, rode o servidor de GameTests seguro completo e use logs filtrados para localizar o caso. Se um caso de colisão não puder ser construído na API de GameTest, cubra a função de varredura em unidade e deixe integração marcada como PENDENTE. Se cliente/rede não estiver disponível, conclua testes server-side sem declarar QA visual/multiplayer. Ao bloquear uma parte, continue com os critérios independentes e liste a menor informação/infra necessária para retomar.
