# Ryūjin v17 — execução da caveira de fumaça

11/11/2026. Checkout principal em `Feature-Poderes-bankais`, HEAD `662239f1e08cdc7f838b32941daaa7f9d2b6687e`. As alterações documentais preexistentes foram preservadas.

## Marco autorizado de versionamento — 12/11/2026

O usuário autorizou o commit das implementações existentes em `Feature-Poderes-bankais`. Código, recursos, fontes editáveis e evidências essenciais compõem o marco de versão; não há autorização de push/merge. Capturas intermediárias redundantes e material bruto continuam locais. Documentos/deltas preexistentes de outras frentes não integram esse commit. As próximas melhorias estão apenas propostas em [acabamento, volume e fumaça](ryujin-v18-acabamento-volume-fumaca-propostas-2026-11-12.md); não houve implementação adicional nesta rodada.

O vídeo final foi arquivado em `qa/codex/ryujin-v17-20261111/natural-formation-20261112/review-final.mp4`, com SHA/origem em `review-archive.json`, junto às capturas essenciais e metadados. Isso preserva a revisão mesmo sem a pasta de build.

## Atualização de 12/11 — v18: queixo e formação contínua

Esta atualização é a vigente e substitui a aparição por flashes da v17. Pedido do usuário, com vídeo `Gravação de Tela 2026-11-12 101641.mp4` e três capturas: fechar o vazamento inferior do sol; ocupar as extremidades do paredão com fumaça conectada; construir a caveira ao longo da cena, sem aumentar os 320 ticks nem alterar a câmera. A referência recebida tem 16,17 s e 30 FPS; as imagens extraídas para análise são amostras, não uma alegação de inspeção de todos os quadros ou de audição do arquivo.

### Implementação vigente

- **Modelo nativo:** nova fonte `tools/models/lab/codex/ryujin_skull_v17/codex_ryujin_skull_smoke_growth_v18.bbmodel`, preservando a fonte v17. São 8 bones e 16 painéis: crânio dividido em 12 faixas com UVs contínuos, mandíbula original e três painéis curvos de queixo. O queixo aproveita a região inferior do atlas original, acompanha a mandíbula e acrescenta cobertura sob a boca. A textura não foi redesenhada.
- **Animação:** take `animation.ryujin.skull_growth4`, 78 chaves com visibilidade editorial e os movimentos já aprovados da mandíbula. Os três takes anteriores foram preservados. O exportador seleciona a nova fonte/take e confere PNG, 8 bones, 16 painéis e chaves exatas do runtime. No cliente, opacidade/condensação são procedurais; o clipe nativo não pretende simular sozinho essa composição de fumaça.
- **Fumaça do paredão:** 12 plumas, mais largas e altas, distribuídas pela extensão de ±25 blocos. Começam na explosão em 70 e ganham densidade até aproximadamente 104, com movimentos/flipbook contínuos. Seis ramificações crescem a partir de ±24, ±15 e ±7, em vez de ficar concentradas perto do centro. São até 18 segmentos em HIGH, com pontas avançando pela curva entre 76 e 160. A fumaça periférica usa quatro massas, compensando o custo dos novos ramos; o céu continua visível ao redor.
- **Condensação:** rosto sem flashes, opacidade suave de 116 a 172. A densidade local tem defasagem por altura e ondulação lateral em coordenadas do mundo, conservando o contorno irregular do atlas. O teste do `RyujinSmokeGrowthBuffer` usa o consumidor real sob diferentes rotações de observador e confere alpha, UV e luz. A máscara não deve depender da posição da câmera.
- **Marcos mantidos:** sol completo em 112; caveira definida em 172; abertura em 188–193, mordida em 194–199, pausa em 199–206, corte imediato em 207, limpeza das grandes chamas/caveira em 210, nome em 220 e retorno até 320. Sol circular, sem achatamento nem fluxo puxando para a katana. A geometria/câmera do sol não foi modificada nesta rodada.
- **Câmera preservada byte a byte:** `ead9d576f0f90e46de7d95d0d81cce0c645a2bc3d709de410f4756c4383d568e`. O áudio, as poses de invocação, os contratos de combate e a janela autoritativa não foram alterados. Não houve novos mods, dependências ou shaderpacks.

### Provas e recuperação

`check build`: **194 regressões aprovadas**. `runGameTestServer -PryujinV17Qa=true`: **297/297 GameTests aprovados**, após o último ajuste de condensação. `export_runtime.py --check`: fonte nativa e runtime consistentes.

JAR: `build/libs/bleachmod-0.2.0.jar`, SHA-256 **`1dcf96d938cce2e20b6b4dbbadc4130ebac0d3ed5dc271acc04746e8c3a13d97`**. Os três ensaios finais usam esse mesmo hash:

- `v17-integrado-1-1794491639266664700`: noite, câmera produtiva, vídeo e áudio real do motor; exit 0. Pico de 287/288 cards, 58 partículas próprias e uma luz. Limpeza após selo e após fim: true.
- `v17-integrado-0-1794491778397672200`: dia, vista QA externa em ¾ a 36 blocos; exit 0. Pico de 287 cards, 57 partículas; limpeza true. A formação mostra primeiro plumas, depois massa difusa e finalmente o rosto; o vazamento inferior não aparece nas capturas avaliadas.
- `v17-integrado-7-1794491935183959100`: cancelamento em 140, durante a condensação; exit 0. As 911 amostras de 145 em diante têm zero cards, partículas próprias, chamas e luzes.

Checkpoint adicional `v17-shimmer-1-1794491418494947200`: Shimmer isolado, recarga de recursos em 144, exit 0 e retorno/limpeza corretos. Esse ensaio antecedeu o último ajuste suave de densidade; seu manifesto foi preservado com o hash próprio, sem atribuí-lo ao JAR final.

A prova do vazamento usa a mesma câmera e tick 204: região `[560,420,720,485]`, em 1280×720, com filtro R>240/G>220/B>130. Antes: **1.324 pixels solares claros**; depois: **zero**. É uma verificação específica daquele vazamento frontal, não uma homologação de todos os ângulos ou uma avaliação artística universal.

Evidências: `qa/codex/ryujin-v17-20261111/natural-formation-20261112/`, incluindo `final-summary.json`, `chin-leak-probe.json`, logs finais, CSVs e imagens separadas por tick. `native/` e `native-close/` têm capturas reais do Blockbench. O vídeo final com áudio está em `build/visual-lab/run-benihime-qa/v17-integrado-1-1794491639266664700/ryujin-bankai-qa/cycle118-1794491692501/02_night_front/scene-audio-preview.mp4`. O alinhamento do áudio usa relógio de captura/criação do WAV e é aproximado; captura com vídeo e GameTests concorrentes não constitui benchmark de GPU.

### Aprendizados e limites

Ao subdividir os planos, UVs iguais em north/south produziram textura duplicada e bordas artificiais. A face traseira voltou ao UV transparente da fonte original, mantendo a face norte dupla pelo material sem culling. A primeira frente vertical de revelação também produziu uma borda reta na vista distante: foi substituída pela condensação suave que conserva o contorno do atlas, em vez de cortar a silhueta por altura. As provas intermediárias permanecem nos sandboxes com seus hashes e não são a candidata final.

A prova externa é uma câmera de QA, não um segundo cliente em rede. Permanece o limite do rig de planos curvos e da mandíbula junto ao terreno na abertura máxima. O queixo resolveu o vazamento **com a boca fechada**, sem alegar resolver toda a geometria externa. A avaliação do ritmo, da intensidade da fumaça e do acabamento da boca permanece com o usuário. Como o pico chegou a 287/288 cards, próximas adições devem redistribuir o orçamento e medir custo sem captura.

**Pausado para avaliação humana. Sem commit, merge ou push.** Branch `Feature-Poderes-bankais`, HEAD preservado em `662239f1e08cdc7f838b32941daaa7f9d2b6687e`. Documentos/frentes concorrentes e a instância Antigravity/8787 foram preservados.

## Estado anterior v17 — transparência, garganta e sol contido

Esta seção substitui os marcos de mordida/selo dos registros anteriores. Orientação final do usuário: **garganta desde a aparição até o fim; sol visível dentro da boca durante a pausa; desaparecimento imediato no selo; sem puxar o sol para a katana.** Melhorias posteriores de desaparecimento foram adiadas pelo próprio usuário.

- A mordida termina em 199. A caveira sustenta o rosto fechado nos ticks 199–206 (0,4 s), com o sol ainda presente na boca. **Orientação final adicional:** não achatar, comprimir nem cortar o sol por duas retas. A malha circular e sua escala uniforme são preservadas; ela entra em profundidade (8 → 24 blocos atrás do jogador nos beats 36–40), e os fragmentos da textura/mandíbula da caveira fazem a oclusão por profundidade. A luz e a corona compartilham esse centro. Em 207 o sol some de imediato e ocorre o corte aprovado para a katana. Caveira e grandes chamas terminam sua limpeza em 210; voz do nome em 220 e término geral em 320. Os fluxos solares de puxar para a lâmina deixaram de ser desenhados. O protótipo com uma fatia plana/achatamento foi rejeitado pelo usuário e removido.
- A garganta combina três planos de fumaça em profundidades 22/25/28 e uma cavidade com gradiente suave, 16 quads, atrás do rosto. Sua opacidade acompanha a caveira, incluindo a boca fechada; a abertura apenas amplia a profundidade. A garganta não depende mais de `jawOpen > 0`. Preserva as breves piscadas de percepção já aprovadas.
- Quatro ramificações curvas, 16 segmentos em HIGH, conectam o alto do paredão às maçãs do rosto. Quatro labaredas nas raízes ligam fogo e fumaça. Fumaça periférica passa de 20 para 8 planos, e corona de 48 para 36 depois de 132, compensando o custo das conexões. O corpo e os aros solares não foram remodelados.
- Correção de legibilidade: chamas próximas usam RGB aditivo com energia limitada, sem escrever profundidade nem substituir o alpha do destino; partículas da lâmina nascem deslocadas do fio. O material reutiliza shaders vanilla já existentes, sem instalar ou incrementar shaderpacks. A comparação real revelou pequenas chamas vanilla negras no perfil integrado, ausentes no Shimmer isolado: só essas chamas da cena passam ao compositor próprio, no máximo 16 por dono. Fumaça/cinzas mantêm seus comportamentos normais.
- **Câmera de produção preservada byte a byte nesta revisão:** SHA-256 de `RyujinBankaiCamera.java` = `ead9d576f0f90e46de7d95d0d81cce0c645a2bc3d709de410f4756c4383d568e`. A única diferença temporal é a pausa solicitada antes do corte. Vistas externas usam `--observer-distance 36`, `--angle 0/35`, altura/foco 17 e FOV 80 **exclusivamente no QA**. Não são dois clientes em rede.
- Blockbench Codex/8788 reconectado e conferido. Take `animation.ryujin.skull_bite3`, 82 chaves, preserva os dois estudos anteriores e sustenta a visibilidade editorial até 10,5 s. Exportador seleciona take3; teste comprova PNG, geometria e movimento da mandíbula idênticos ao runtime. O aviso `all_linear` do analisador é esperado aqui: a curva suave é amostrada por tick e exportada linearmente para manter a mesma máscara, evitando uma segunda interpolação com overshoot. Não foi apagada nenhuma animação.

### Evidências e limites desta revisão

As evidências ficam em `qa/codex/ryujin-v17-20261111/revision-20261112/`, com origem de cada sandbox e SHA do JAR. `readable-hold-native/` contém seis vistas reais do Blockbench em 9,95/10,20/10,45 s.

**Fechamento desta revisão:** `check build` passou com 193 cenários de regressão. A execução final de `runGameTestServer -PryujinV17Qa=true` passou novamente com **297/297 GameTests**. A fonte nativa passou em `export_runtime.py --check`.

JAR gerado: `build/libs/bleachmod-0.2.0.jar`, SHA-256 `10891cb385454de6adcdfe2fc1a31b67a52f586571dc6b098f44526915226e3a`. Os três sandboxes finais usam exatamente esse hash; não foram alterados JARs/perfis pessoais.

- Integrado, noite/frontal, gravação contínua: `v17-integrado-1-1794488036382839100`, exit 0, engine de áudio ativo. Máximos: 285/288 planos, 56 partículas próprias e uma luz solar. Limpeza após selo e após fim: true.
- Shimmer isolado, noite, observador QA em ¾ a 36 blocos: `v17-shimmer-1-1794488113524884700`, exit 0. Máximos: 269 planos e 192 partículas próprias. Limpeza após selo e fim: true. As capturas externas de frente/noite e ¾/dia dos passos anteriores foram mantidas com seus próprios hashes, como histórico, sem atribuí-las ao artefato final.
- Cancelamento no novo hold em 203: `v17-integrado-7-1794488211313351800`, exit 0. Nas 590 amostras de 208 em diante: zero planos, partículas próprias, chamas e luzes. Limpeza após selo/fim: true.
- A recarga gráfica foi comprovada no passo `v17-integrado-1-1794486488926966900` (material reaberto, limpeza true); ocorreu antes da máscara final. Não alegar que esse ensaio de reload corresponde ao JAR final.

O resumo recuperável é `revision-20261112/final-summary.json`; logs finais de Gradle, servidor, CSVs e marcos estão na mesma pasta. O vídeo final com áudio real do motor está em `build/visual-lab/run-benihime-qa/v17-integrado-1-1794488036382839100/ryujin-bankai-qa/cycle118-1794488077390/02_night_front/scene-audio-preview.mp4`. O áudio foi alinhado aproximadamente por relógio de captura/criação do WAV; não é prova de sincronização em nível de amostra. Vídeo com captura não é benchmark de GPU.

**Pausado para revisão do usuário, sem commit/merge/push nem novos shaderpacks.** A máscara já preserva o disco circular, mas ainda evidencia bordas e regiões separadas da energia através do rig de planos: acabamento artístico pendente, sem chamar esta composição de homologada. A câmera permanece byte a byte igual ao preflight.

**Limite encontrado pela vista externa:** a abertura máxima leva parte da mandíbula ao terreno. O crânio também evidencia o alongamento do rig de planos curvos, cuja composição foi calibrada para a câmera frontal. O rosto fechado é visível de frente e ¾; não considerar a geometria externa integralmente homologada, nem alegar uma caveira volumétrica completa. A próxima correção geométrica deve tratar mandíbula/proporções sem alterar a câmera aprovada. Mantém-se pendente uma prova real com segundo cliente em rede e a avaliação artística do usuário.

### Aprendizado recuperável

Comparar perfis com o mesmo marco separa defeitos do material da cena de defeitos do passe vanilla de partículas. Não atribuir um recorte a depth-write sem conferir o RenderType, nem confundir sobreposição de alpha com refração. Ao ampliar um hold, atualizar timeline, áudio, captura e medição pela constante de selo: o medidor antigo marcava falha em 203 mesmo com pausa autorizada até 207; os CSVs confirmaram limpeza real após 210 e o profiler passou a usar `SEALED_TICK + 1`. Incluir cavidades, fitas e pequenas chamas no orçamento total, e preservar a fonte nativa e os estudos anteriores.

## Estado anterior — primeira candidata de 12/11/2026

**Candidata funcional implementada e testada; pausada para avaliação artística humana.** A apresentação mantém 320 ticks e o perfil gráfico atual. O usuário pediu encerrar a caveira e pausar, sem incrementar shaders. Nenhum merge, commit ou push foi realizado.

- Atualização pedida pelo usuário: convergência da fumaça a partir de 132, primeiro flash em **136**, intervalo em 137, reaparição em **138**, silhueta completa em **156** e sustentada até 187. Abertura 188–193, mordida 194–199, corte no contato e limpeza até 202. São aproximadamente **3,3 s** de presença, em vez de cerca de 1,2 s. A caveira continua ausente durante a fala Bankai, explosão e formação inicial do sol.
- Escurecimento por tint grafite **0,72** e opacidade máxima **0,94**, com material sem sombreado ambiental. As órbitas permanecem negras. Isso mantém a leitura noturna sem olhos luminosos e sem adicionar uma fonte de luz à caveira.
- Fonte vigente: `tools/models/lab/codex/ryujin_skull_v17/codex_ryujin_skull_smoke_shell_v17.bbmodel`: **cinco painéis curvos, oito bones**, atlas RGBA 1254×1254 e mandíbula independente. Substitui o bloco volumétrico de 45 cubos, rejeitado artisticamente após expor faces retangulares no teste diurno. Trata-se de um VFX de fumaça com profundidade de superfície, **não de um crânio volumétrico para observar por todos os lados**.
- Atlas original criado com `image_gen`, preservado em `original_smoke_atlas.png`. Prompt e origem: [smoke-atlas-generation.json](qa/codex/ryujin-v17-20261111/smoke-atlas-generation.json). Não contém um recorte de quadro do anime.
- Take atual do editor: **`animation.ryujin.skull_bite2`**, 82 chaves. A versão de estudo anterior foi preservada após a revisão automática rejeitar sua exclusão. `export_runtime.py` seleciona explicitamente o take 2 e o publica sob o identificador estável `animation.ryujin.skull_bite`. O adaptador converte as chaves; a geometria foi exportada pelo codec Bedrock nativo. `export_runtime.py --check` valida a consistência com a fonte. A escala usada como visibilidade no editor não é exportada para o runtime.
- Blockbench Codex/8788 reaberto e conectado em 12/11; instância Antigravity/8787 preservada. Prévias novas em `qa/codex/ryujin-v17-20261111/readable-native/results.json`. O único aviso do analisador é `all_linear`: as chaves amostram uma curva determinística, cuja versão contínua roda em Java. Não é uma evidência de fluidez no Minecraft.

### Evidências e limites do fechamento

- `build/ryujin-v17-readable-check.log`: **191 regressões PASS**, compilação/JAR, exit 0, com os novos tempos. Fechamento atual em `build/ryujin-v17-closure-check.log`: **191 regressões + 297 GameTests obrigatórios PASS**, exit 0. O diretório efetivo do servidor descartável é `build/qa-ryujin-v17-server`.
- Captura noturna atual: `build/visual-lab/run-benihime-qa/v17-integrado-1-1794482646384983700`. Exit 0, cena completa, áudio ativo e WAV gravado. Carga máxima observada: **254 cards / uma luz solar**, abaixo do limite de 288 cards. Limpeza pós-selo e pós-fim confirmada. Captura altera o custo; esses números não são um benchmark de FPS.
- Vista diurna em ¾ e recarga: `build/visual-lab/run-benihime-qa/v17-integrado-0-1794482850070355400`. Exit 0, áudio ativo, limpeza confirmada. A vista QA em ¾ corta parte da cabeça/sol: prova orientação espacial e execução, mas ainda não homologa a composição de um observador. Não substitui uma conexão simultânea de dois clientes.
- Cancelamento durante a caveira: `build/visual-lab/run-benihime-qa/v17-integrado-7-1794483309836126100`, `--cancel-tick 160`. Exit 0 e áudio ativo. `cancel-cleanup-check.json` registra 11 amostras com efeitos antes do cancelamento e 12 amostras limpas no intervalo 168–180. Pós-selo e pós-fim também limpos. A propriedade de teste preserva o cancelamento original em 76 por padrão.
- JAR atual: `build/libs/bleachmod-0.2.0.jar`, SHA-256 **`2c4d88fe18f2b25df3c0db29e0b79a05abb076a697541519f2c38614f1a9252f`**. Não substitui o perfil pessoal do usuário nem o JAR de outra frente.
- Prévia noturna com som: dentro da captura noturna acima, `ryujin-bankai-qa/cycle118-1794482719740/02_night_front/scene-audio-preview.mp4`. Sincronização aproximada por relógio de parede/criação do WAV, documentada em `audio-video-alignment.json`; não é alinhamento por amostra. O vídeo inclui margem de verificação depois da transformação. Captura: 279 quadros aceitos, 86 repetidos e 23 descartados da fila, encoder exit 0; não usar esse vídeo como prova de fluidez/FPS sem captura. WAV estéreo float 44,1 kHz, pico por canal próximo de −7,7 dBFS, sem medição de true peak nem escuta do agente.
- A bateria anterior de **15 cenários** terminou e confirmou limpeza em todos os casos de transformação, incluindo cancelamentos e morte. Ela precede o último acabamento/timing e não é prova artística desta versão. Os quatro casos curtos do kit terminam antes de 322: seu campo `post_end_clean=false` tem zero amostras e é **não aplicável**, não falha de cleanup da transformação.
- As primeiras gravações desta rodada não têm áudio válido: o runner pediu o backend `wave` sem informar seu arquivo, e o motor desligou o som. Foram preservadas como prova visual apenas. O runner foi corrigido para usar `ALSOFT_CONF` com `[wave] file=...` e agora rejeita execução sem motor/WAV. A captura válida confirmou `Wave File Writer`, bloqueio/retomada da música vanilla e preservação do slider. [Configuração oficial](https://github.com/kcat/openal-soft/blob/master/alsoftrc.sample), [variáveis oficiais](https://github.com/kcat/openal-soft/blob/master/docs/env-vars.txt).

### Aprendizados recuperáveis

1. Julgar fumaça translúcida em dia/noite e em perspectiva antes de aumentar polígonos: volumes sobrepostos podem expor placas, mesmo com gradação e transparência.
2. Para painéis contínuos orientados ao norte, conferir a ordem UV por X no editor. A primeira divisão do atlas invertia a sequência e produziu frestas; a correção foi verificada nativamente antes de empacotar.
3. Operar animações pelo UUID quando houver versões. `add_keyframes` acrescenta chaves e não substitui automaticamente as de mesmo canal/tempo; validar duplicatas e selecionar explicitamente o take exportado. Preservar estudos em vez de excluí-los como etapa de atualização.
4. Separar duração de câmera, proteção de ativação, source clip, cues e fim da coleta. A cena agora dura 320; a proteção anterior continua em 300 e o release em 60/commit 40. O profiler precisa coletar depois de 322 para provar limpeza final.
5. Um cue de áudio no log indica solicitação, não reprodução. Exigir inicialização do motor, arquivo com dados e prova da música vanilla. Métricas do WAV não substituem escuta; captura do motor não prova saída dos alto-falantes.
6. Registrar `client_tick` junto ao tick do fixture. Nomes `frame-tNNN.png` usam o relógio do fixture; não tratar o nome como instante exato da apresentação. Quadros rápidos podem faltar sob captura/carga.

**Próximo gate:** avaliação humana da presença, escuridão e leitura da mordida no vídeo. A etapa de incremento de shaders está adiada por pedido explícito. Sincronização em dois clientes permanece pendente; não foi presumida a partir do singleplayer.

As diferenças da fonte solar antiga `ryujin_bankai_continuous_sun_v13_lab.bbmodel` já estavam presentes na retomada de 12/11 e foram preservadas. As alterações documentais das outras conversas também foram mantidas. Os aprendizados acima ficam neste documento recuperável; não foi alegada atualização das skills compartilhadas nem treinamento dos pesos do modelo.

## Histórico — contrato inicial de 11/11, parcialmente substituído acima

As seções seguintes preservam o registro histórico de 11/11. Para decisões, take vigente, resultados finais e o pedido de pausa antes dos shaders, usar o estado de 12/11 no início deste documento.

Apresentação de 320 ticks. Preparação vertical e fala Bankai até 69, explosão em 70, formação solar até 111, sustentação até 175. A fumaça começa a formar a caveira em 176, com primeira aparição em 178, dissolução em 179 e reaparição em 180–181. Órbitas negras e bordas de penumbra. Boca abre em 188–193, fecha em 194–198 e dispara o corte para a lâmina entre 199–202. Nome em 220. Close e cinzas até 289, retorno em 290–320. Manifestação visível aos observadores. Referência de aparência é a primeira imagem conceitual aprovada na conversa.

## Fase 0 — baseline em andamento

- `gradlew.bat check --offline --console=plain` passou, exit 0, com 187 cenários de regressão. Java reportado 17.0.20.1, Eclipse Adoptium. Minecraft 1.20.1, Forge 47.4.10 e PlayerAnimator 1.0.2-rc1+1.20-forge conferidos no checkout.
- `gradlew.bat runGameTestServer --offline --console=plain --init-script build/ryujin-v17-baseline.init.gradle` passou, exit 0, com 296 testes obrigatórios aprovados. Log real em `run-gametest/base/logs/latest.log`, resumo às 18:04:35. O primeiro init script falhou porque tentou acessar a tarefa antes da criação pelo Forge. A revisão usou configuração tardia, mas o Forge sobrepôs o diretório: a execução ocorreu no sandbox habitual `run-gametest/base`, e não na pasta nova pretendida. Esse limite deve ser corrigido no run configurado antes da próxima bateria. Cliente ainda pendente nesta rodada.
- A timeline atual permanece em 300 ticks e usa beats autorados 0–140. Cues reais atuais incluem 40, 70, 112, 176, 202, 220 e 270. A alteração futura precisa separar os marcos da caveira da antiga contração radial.
- `RyujinBankaiEntranceService.DURATION` referencia a timeline. `BankaiActivationProtectionService.isProtected` usa `RyujinBankaiEntranceService.active`. Portanto, estender a constante diretamente prolongaria a proteção. A implementação deverá separar o término visual de 320 ticks da janela autoritativa existente de 300, preservando o contrato solicitado. Nenhuma alteração de código foi feita nesta fase.
- O checkout `Bleach-Modpack-teste-mods` está no mesmo HEAD, com alterações locais em cinco arquivos Java Ryūjin e no preparador do laboratório. O diff contém ajustes aprovados de olho e profundidade/coroa. Deve ser lido e reconciliado antes da integração, preservando a origem.
- Consulta ao MCP Codex/8788 retornou `Cannot reach Blockbench`. A instância padrão está ativa. O histórico local revelou o perfil antigo em `AppData/Local/Temp/codex-blockbench-20261104`, hoje ausente.
- Foi criado e aberto um perfil persistente em `C:/Users/joaop/AppData/Local/BleachCodex/Blockbench`. GeckoLib 4.2.5 foi instalado pela interface após autorização. O usuário carregou o MCP na instância padrão, identificada pelo listener 8787 no PID 10300. A janela isolada foi identificada abrindo o modelo próprio `ryujin_bankai_continuous_sun_v13_lab`; nela o arquivo local `plugin/blockbench_mcp.js` foi carregado e a instalação confirmada. A permissão de rede está aguardando ação pessoal do usuário. Ponte 8788 ainda pendente.

## Próxima etapa

Concluir as referências por ângulo/marco e a revisão da composição. Gates de composição, animação final e cliente permanecem pendentes.

## Restauração e bloco de composição

- MCP Codex 8788 confirmado por `get_status`, Blockbench 5.2.2 e formato `geckolib_model`. Porta e toggle `Allow execute_script` desativado conferidos visualmente nas preferências do perfil isolado. A instância padrão permanece em 8787.
- Criado no editor um bloco original com 45 cubos e oito bones, incluindo órbitas abertas, sobrancelhas, maçãs do rosto, maxilar e mandíbula com pivô próprio. `pack_uv` usa 246×65 do atlas 256×256. `check_model` reportou zero problemas.
- Fonte nativa em `tools/models/lab/codex/ryujin_skull_v17/codex_ryujin_skull_blockout_v17.bbmodel`. Exportação por `export_model(codec=bedrock)` em arquivo `.geo.json` do mesmo diretório, validado com `format_version`, `minecraft:geometry` e oito bones. O movimento preliminar contém 39 keyframes e 16 s. O analisador apontou canais lineares e movimento restrito à raiz/mandíbula; são limites do bloco de estudo, cuja animação final ainda depende da composição.
- `compose_reference.py` combina cópias do sol preservado e do bloco da caveira em um atlas comum e produz `codex_ryujin_skull_staging_v17.bbmodel`. A fonte composta é referência editável de staging, ainda sem material de fumaça final ou prova no Forge.
- `load_project` da composição acionou a permissão de acesso a arquivos do aplicativo e excedeu 61 s aguardando resposta. Foi solicitado ao usuário clicar `Allow once`. Não repetir a abertura antes de conferir se a operação pendente já terminou após a autorização.
- A execução de baseline rotacionou cinco arquivos rastreados `logs/debug-1.log.gz` a `debug-5.log.gz`, que estavam limpos no preflight. Somente esses artefatos gerados foram repostos aos bytes de HEAD. Alterações preexistentes foram preservadas.

## Continuação após as permissões do editor

O usuário concedeu as permissões de rede e arquivo na instância Codex. `get_status` confirmou a composição `codex_ryujin_skull_staging_v17_v2`, 332 cubos, 42 grupos e uma animação. A instância Antigravity/8787 foi preservada. Não há roteamento OmniRoute comprovado nesta sessão; execução pelo provedor atual.

- Foram capturadas 18 referências nativas, frente e ¾, nos nove marcos solicitados. Evidências em `qa/codex/ryujin-v17-20261111/blockbench-v2-native/results.json`. São referências de volume/composição, com material provisório: não homologam penumbra nem gameplay. A comparação mostra que o rig ainda apresenta degraus de cubos; material e fumaça precisam suavizar esse aspecto no cliente.
- O rig independente recebeu gradação grafite, órbitas mais escuras e ajustes de abertura. Fonte editável `tools/models/lab/codex/ryujin_skull_v17/codex_ryujin_skull_penumbra_v17.bbmodel`; 45 cubos e oito bones. Geometria exportada pelo codec Bedrock nativo para `src/main/resources/assets/bleachmod/geo/ryujin_bankai_skull.geo.json`. `export_runtime.py` extrai a textura nativa e **converte** as chaves da mandíbula para JSON GeckoLib; não se trata de exportação nativa de animação. A escala usada no editor para esconder o rig não é usada como aparecimento no runtime.
- A análise nativa deixou apenas o aviso genérico de que dois de oito bones se movem. Neste prop, apenas a mandíbula deve articular; o aparecimento é material/fumaça, não movimento de todos os ossos de um humanoide. Chaves acrescentadas pelo MCP não substituem automaticamente chaves existentes; a conversão resolve duplicatas por canal/tempo, mas a fonte editável ainda precisa da limpeza e reabertura final.
- Timeline implementada em 320 ticks. Nova apresentação determinística da caveira com flashes 178/180, abertura 188–193, mordida 194–199 e desaparecimento até 202. O recorte do modelo solar reutiliza dois planos de `PortalClippedBuffer`, preservando UV/luz/normais e o raio solar; a corona recebe o mesmo recorte vertical. Ainda precisa de observação em frente/¾.
- Câmera mantém o plano frontal e corta no tick 199 para a katana. Retorno de contexto 270–290 e devolução 290–320. Pose vertical antes da explosão; descida até o sol completo. Aura inferior laranja/vermelha termina com o selo.
- Camada intermediária de 12 labaredas adicionada com turbulência em tempo real. O paredão caiu de 54 para 40 cards e as plumas de seis para oito, mantendo orçamento. As plumas convergem apenas a partir de 176, sem desenho facial antes do clímax.
- Separada a apresentação (320) da proteção autoritativa preexistente (300), evitando estender invulnerabilidade incidentalmente. Release 60/commit 40 preservados. Adicionado GameTest específico do limite 299/300/320.
- Os cinco diffs visuais aprovados do laboratório de mods foram lidos e reconciliados no checkout principal. Nenhum merge, commit ou push executado.
- `gradlew.bat check jar --offline --console=plain`: **PASS**, 189 regressões e JAR gerado, exit 0. Log `build/ryujin-v17-check.log`. A primeira tentativa encontrou uma expectativa antiga de panorama completo; a revisão verifica o novo enquadramento aprovado e preserva validações de câmera/colisão. Não houve erro de compilação nessa tentativa.
- O diretório novo de GameTests é definido no próprio DSL `minecraft.runs.gameTestServer`, via `-PryujinV17Qa=true`, em `build/qa-ryujin-v17-server`; não se depende mais do init script que o Forge sobrepôs. Bateria em andamento no momento deste registro.

Pendente: acabamento em fumaça e alinhamento da mordida em perspectiva, limpeza/reabertura final do rig, teste contínuo no cliente com áudio, comparação integrado/Shimmer, vistas ¾/observador, interrupções/reload e avaliação humana. A implementação é candidata, **não homologada visualmente**.
