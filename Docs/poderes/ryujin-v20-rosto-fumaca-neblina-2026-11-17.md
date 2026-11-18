# Ryūjin v20 — fluxo do rosto e neblina curva

Data: 17/11/2026. Branch: `Feature-Poderes-bankais`. Base: `c4196ccb`.

## Escopo autorizado

Dar movimento de fumaça às maçãs, testa e mandíbula da caveira já aprovada, e envolver sua profundidade com neblina curva nas laterais, atrás e acima. Benihime fica adiada até a homologação da Ryūjin. Perfil alvo desta etapa: Shimmer, sem instalar dependências, shaderpacks ou alterar seus perfis.

O material animado local da caveira é parte das duas direções aprovadas pelo usuário; não representa retomada da ampliação de shaders do laboratório gráfico. Permanecem os 320 ticks, a câmera/zoom aprovados, a pose, a mordida, o sol circular mascarado e o corte imediato no tick 207. Sem transporte do sol à katana ou mudanças nos contratos de combate/ativação.

## Implementação candidata

- `RyujinSkullFlow`: campo determinístico por tick absoluto/ator, com máscaras por UV para testa, maçãs e queixo. Deformação pequena da malha apenas nas regiões permitidas. Órbitas, cavidade nasal e margens dos dentes ficam protegidas.
- `RyujinSkullMaterial` e `ryujin_skull_flow`: material próprio da caveira. A consulta animada move RGB; o alfa e o descarte/depth usam a textura canônica. Assim o movimento do material não arrasta o recorte da mordida. Sem alteração do programa solar compartilhado. Fallback estático explícito se o material não carregar.
- `RyujinSkullVeil`: quatro faixas curvas no espaço do ator, com quebras entre elas e aberturas para o céu. Compartilham os extremos de cada segmento e acompanham a subida da cabeça. Após a correção de ¾: HIGH: 16 quads; MEDIUM: 8; LOW: 2. Substituem quatro cartões antigos de fumaça, não são névoa global ou overlay da câmera.
- Faixas sem escrita de profundidade; rosto conserva a máscara de profundidade. Material configurado e enviado por ator, evitando reutilizar uniforms de outra instância na mesma chamada.
- Controles QA `--no-skull-flow` e `--no-skull-veil` permitem comparar o mesmo JAR com o rosto estático e a fumaça anterior.

A fonte Blockbench e o OBJ aprovado não foram remodelados. O movimento é aplicado em runtime à exportação existente. Nenhuma ponte/editor Blockbench foi operada nesta rodada: Antigravity usa a instância dele; Codex/8788 e Antigravity/8787 não são intercambiáveis.

## Rastreabilidade inicial

- Câmera SHA-256: `ead9d576f0f90e46de7d95d0d81cce0c645a2bc3d709de410f4756c4383d568e`, igual à base.
- OBJ SHA-256: `c0d1ce92b1cda45139fdcfc02ba2732811a445724db3e31a0ae909acea8728d1`, igual à base; 4.398 triângulos.
- Primeiro JAR candidato SHA-256: `f5f0e994cb75c52665e87a78cec2c12716847edf44ad7577cbd84a5205951e53`.
- `gradlew check build`: exit 0, 201 cenários de regressão, 1m56s. Três novos cenários cobrem máscaras, movimento contínuo/determinístico e joins/transformação dos véus. O orçamento de cartões inclui o véu e o fallback mutuamente exclusivo.

## Provas gráficas e limites

Em validação. Build verde não homologa a aparência. Registrar abaixo somente ensaios realmente concluídos, seus recursos e medições, incluindo falhas e correções. Uma câmera externa do mesmo cliente não substitui sincronização entre dois clientes TCP. A avaliação humana continua necessária.

### Primeiro candidato e correção necessária

O JAR `f5f0e…` concluiu frente externa noturna (18 m), câmera proprietária noturna e vista externa diurna em ¾ (36 m) com reload. Material próprio carregado; pós-selo/pós-fim limpos; pico de 266 cartões, 4.398 triângulos, 192 partículas e uma luz Shimmer. Evidências iniciais em [QA v20](qa/codex/ryujin-v20-20261117/).

A vista ¾ revelou faixas laterais soltas, semelhantes a aletas. A correção aproxima a faixa do volume, sobrepõe sua borda interna atrás da máscara do rosto e usa quatro segmentos por faixa HIGH em vez de dois. Não foi necessário alterar o OBJ, câmera ou sol. As provas anteriores continuam vinculadas ao primeiro JAR, não ao candidato corrigido.

No reload, o material foi recompilado e a cena/limpeza concluíram, mas houve `SoundEngine: Failed to read from audio stream / ZipFile closed` em streams ativos. Portanto, o gate gráfico de recarga passou, **o áudio durante reload permanece com ressalva**. Esta etapa não altera áudio nem declara esse erro resolvido. Os avisos de autenticação/keypair do perfil sintético de QA não impediram o mundo local.

As gravações iniciais têm quadros repetidos/drops explicitados em `video-capture.json`; são provas de composição, não benchmarks. Não se infere desempenho delas nem se declara fluidez homologada.

### Candidata corrigida

JAR SHA-256: `6087326dfb239ef72701b452b88e08887c1c9261fe9463b40cef9f560060ad2c`. `check build` final: exit 0, 201 cenários, 1m25s. As alterações finais foram somente no sampler da neblina e sua regressão; material, câmera e export permanecem iguais aos da primeira candidata.

- [¾ diurno, 36 m, reload e vídeo](qa/codex/ryujin-v20-20261117/final-day-35-reload/): exit 0, uma sequência concluída, material recarregado, limpeza pós-selo/fim PASS. As plumas laterais se sobrepõem mais ao contorno e a curvatura ficou menos quebrada. Ainda há massas laterais isoladas em ¾: densidade/integração continuam sujeitas ao aceite artístico, não se declara nuvem volumétrica contínua.
- [Custo com efeitos](qa/codex/ryujin-v20-20261117/final-perf-active/) e [controle estático](qa/codex/ryujin-v20-20261117/final-perf-control/): mesmo JAR, câmera proprietária noturna, 1280×720, Iris Xe, HIGH, limite 120 FPS/VSync desligado; sem screenshots/gravação. Apenas `ryujinSkullFlowOff`/`ryujinSkullVeilOff` diferem.

| Janela do cliente | Fluxo/neblina p50 / p95 | Controle p50 / p95 |
|---|---:|---:|
| Formação 116–171 | 11,45 / 19,01 ms | 16,41 / 27,80 ms |
| Sustentação 172–193 | 9,15 / 14,42 ms | 17,69 / 23,23 ms |

É um único par, não timer de GPU nem benchmark estatístico. O host estava compartilhado com outros aplicativos, incluindo o trabalho do Antigravity; nenhuma janela/processo dele foi alterado. Os números não indicam regressão neste par, mas **não provam otimização geral**. Pico ativo observado: 267 cartões, 4.398 triângulos, 192 partículas e uma luz. O controle marcou 270 cartões; máximos podem ocorrer em ticks diferentes e não equivalem a custo de transparência.

Perfil: Forge 47.4.10/Minecraft 1.20.1, Java 17.0.20.101, Shimmer 0.3.0, GeckoLib 4.8.4, PlayerAnimator 1.0.2-rc1, Better Combat 1.9.0 e Cloth Config 11.1.136. Sem Oculus, Complementary ou Photon neste ensaio. Os manifests registram hashes dos mods e flags.

Avaliação própria provisória (0–5, não aceite humano): preservação do enquadramento/corte 5; clareza do fluxo do rosto 3 (discreto); integração da neblina 3 (plumas laterais ainda perceptíveis). Fluidez da gravação e qualidade sonora não recebem nota: houve repetição de frames e não foi feita nova avaliação auditiva. O vídeo arquivado é do framebuffer, sem áudio muxado; o motor OpenAL foi capturado no sandbox quando `--record` estava ativo.

- [Cancelamento no tick 180](qa/codex/ryujin-v20-20261117/final-cancel-180/): exit 0; limpeza e retorno da câmera após o cancelamento PASS. Não é prova de morte/troca de dimensão durante a mordida.
- `package_runtime.py --check`: exit 0; seis malhas, 4.398 triângulos, fonte `35183ece0733db12102e79d0ff6389d981b19d42a69a813c12bdb7e6285d4233` e OBJ preservados.
- `gradlew runGameTestServer -PryujinV17Qa=true`: exit 0, **297/297** testes obrigatórios aprovados, 1m43s, no diretório dedicado `build/qa-ryujin-v17-server`. [Logs de validação](qa/codex/ryujin-v20-20261117/validation/). Prova contratos de servidor, não rendering ou multiplayer gráfico.
- Skill `bleach-model-pipeline`: lições locais acrescentadas sem substituir conteúdo anterior. `python -X utf8 .../quick_validate.py`: exit 0 (`Skill is valid`). A primeira tentativa sem modo UTF-8 falhou ao ler o arquivo no default CP1252 do Windows; corrigido o modo de leitura, sem recodificar o arquivo.

## Gate e próxima ação

**Retorno humano após o teste livre (17/11):** o usuário não considera a candidata perfeita/homologada, principalmente na vista de observadores. A casca redonda e estática continua dominante. A hipótese seguinte é diminuir a presença da base e acrescentar fumaça com bordas/densidade realmente animadas sobre e ao redor dela, com deriva e rajadas. [Análise da gravação, plano v21 e divisão sugerida com Antigravity](ryujin-v21-plano-fumaca-organica-observadores-2026-11-17.md). Os PASS técnicos abaixo não substituem esse aceite nem provam que a v20 resolveu organicidade.

### Abrir para teste humano livre

No CMD: `cd /d "C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack" && python tools\visual_lab\ryujin_v17.py --profile shimmer --manual`.

O modo manual copia o JAR atual de `build/libs`, verifica os mods do perfil Shimmer e abre o menu normal. Não ativa bootstrap de QA, transformação automática, captura, auto-exit ou timeout. Mundos/opções/configurações ficam em `run/manual-shimmer`, separados do cliente pessoal e fora de `build` para sobreviver ao `gradlew clean`; opções/configs existentes são preservadas. Não recompila fontes Java: usa o último JAR compilado. Preparação e hashes/flags foram verificados com `--prepare-only`; não foi aberto um novo cliente nesta alteração do lançador. Isso não exige novo teste da cena/Gradle porque o binário do mod não mudou.

Revisar o fluxo do rosto e a integração das plumas no cliente. Permanecem pendentes o aceite humano e a prova real com dois clientes TCP; as vistas externas desta rodada usam um só cliente. O áudio em reload mantém a ressalva acima. Não expandir para Benihime, shaderpacks ou novo refinamento artístico sem essa revisão. As evidências do primeiro candidato e do corrigido têm hashes distintos explicitados; não tratá-las como se fossem todas do mesmo binário.

**Estado de saída:** candidata pronta para revisão visual, não homologada. JAR local em `build/libs/bleachmod-0.2.0.jar`; não foi instalado sobre o cliente pessoal. Sem commit, merge, push ou limpeza de worktrees nesta rodada. Edições documentais/modelos de outras conversas foram preservadas; somente as cinco rotações de debug que os nossos testes alteraram foram repostas ao estado pré-teste. Plano, roadmap, continuidade, protocolo e skill receberam referências pontuais ao aprendizado desta rodada.

Origem: [plano do rosto e profundidade](plano-rosto-fumaca-ryujin-e-benihime-articulada-2026-11-12.md) e [modelo v19 aprovado](ryujin-v19-shimmer-volume-fumaca-2026-11-12.md).
