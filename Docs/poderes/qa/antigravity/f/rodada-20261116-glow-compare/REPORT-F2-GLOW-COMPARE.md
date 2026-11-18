# F2 — Comparação de glow dos props Photon 2

**Data:** 16/11/2026  
**Escopo:** laboratório isolado NeoForge 1.21.1 / NeoForge 21.1.265 / Photon 2.2.11 / LDLib2 2.2.46 / KilaGraph 21.1.0.16.  
**Status:** comparação visual executada; sem promoção para produção e sem prova de compatibilidade com Forge 1.20.1.

## Mudança

Foram adicionados dois geradores/capturadores próprios, mantendo intactos os efeitos originais:

- `tools/visual_lab/generate_photon2_glow_variants.py`
- `tools/visual_lab/f2_photon2_glow_compare_capture.py`
- `tools/visual_lab/f2_photon2_glow_rain_retest.py`

As seis variantes usam IDs novos `fx_f2_glow_{restrained|cinematic}_{torch|lantern|soul_lantern}`. As únicas propriedades alteradas em relação ao gerador-base são `startSize` e `emissionRate` do emissor `soft_circle`:

| Estilo | `startSize` | `emissionRate` |
|---|---:|---:|
| Restrained | 0.12 | 3 |
| Cinematic | 0.18 | 4 |

Intensidade, alcance, cor, sombras, volumetria, emissores de faísca e demais campos vieram dos props-base. Os seis `.fx` e `.fxproj` fizeram round-trip; o manifesto registra tamanho, contagem e SHA-256. Os hashes SHA-256 dos três `.fx` originais ainda correspondem ao `manifest_f2_props.json`.

## Prova observada

- A execução principal terminou com código 0, cliente Java com código 0, 16 PNGs 1280×720 e zero mensagens de falha de carregamento/parsing de FX encontradas pelo filtro do relatório.
- O reteste focado de chuva terminou com código 0, seis PNGs 1280×720 e zero mensagens de falha de FX pelo mesmo filtro.
- A galeria visual está em `rodada-20261116-glow-compare/f2_glow_compare/framebuffer/`; a chuva isolada, em `rodada-20261116-glow-rain-retest/capture/framebuffer/`. Os nomes são autoexplicativos (`rain_baseline_off`, `rain_vanilla_reference`, `rain_restrained_photon_pair`, `rain_cinematic_photon_pair` e pós-limpeza).
- Na revisão visual, a variante restrita gerou halos menores que a cinematográfica nas cenas escuras, diurnas e chuvosas. Na cena chuvosa, a ROI esquerda/direita teve luminância média aproximada 192/191 e 38%/39% de pixels acima de luma 220 com `restrained`, ante 230/226 e 70%/68% com `cinematic`. Baseline e pós-limpeza ficaram perto de luma 62, sem pixels acima do limiar. Esses valores descrevem apenas a ROI escolhida, não uma métrica universal de qualidade.
- A iluminação de superfície e as partículas aparecem no par combinado. Este teste não isola experimentalmente a contribuição do objeto `light` da contribuição emissiva do billboard/bloom.
- Nos dois conjuntos de limpeza, a captura final voltou visualmente para o estado sem FX.

## Limites e interpretação

- A diferença entre as variantes altera tamanho e taxa ao mesmo tempo; portanto, o A/B compara dois pacotes visuais e não atribui causalmente a melhora a apenas um parâmetro.
- Não foram medidos FPS/frametime comparativos, stutter, flicker em vídeo, nem sombras em uma matriz ON/OFF independente. `process_metrics.csv` é telemetria do processo, não benchmark de frame pacing.
- Logs incluem avisos/erros sem relação com carregamento de FX, entre eles falha ao obter propriedades de usuário e chave `DragonFight` ausente no mundo sintético. O critério `0 FX load errors` não significa log global sem erros.
- NeoForge 1.21.1 não prova integração ou compatibilidade no Forge 1.20.1.
- A variante `restrained` é a melhor base visual entre as duas testadas, mas ainda mostra um halo forte. A próxima iteração pode testar `startSize` 0.06–0.08 e `emissionRate` 1–2, mantendo o restante fixo e usando uma ROI/histograma idênticos. Isso é recomendação, não resultado já testado.

## Artefatos e execução

- Gerador: `tools/visual_lab/generate_photon2_glow_variants.py`
- Captura principal: `tools/visual_lab/f2_photon2_glow_compare_capture.py`
- Reteste de chuva: `tools/visual_lab/f2_photon2_glow_rain_retest.py`
- Manifesto/hash dos seis variantes: `tools/models/lab/photon2_props_glow_compare/manifest_f2_glow_compare.json`
- Sumário principal: `rodada-20261116-glow-compare/f2_glow_compare/f2_glow_compare_summary.json`
- Eventos/logs/telemetria: a mesma pasta `f2_glow_compare/`
- Sumário do reteste: `rodada-20261116-glow-rain-retest/capture/rain_retest_summary.json`
- Fonte primária: `rodada-20261116-glow-compare/f2_glow_compare/mc_latest.log`
- Mundo novo: `build/visual-lab/profiles/photon2/saves/F2-Photon2-GlowCompare-20261116`; mundo do reteste: `.../saves/F2-Photon2-GlowRainRetest-20261116`.

## Próximo passo recomendado

Use `restrained` como comparação-base, não como escolha homologada. Para fechar melhor a causa do halo, faça uma próxima rodada controlada com `micro` (0.06–0.08 / 1–2), ROI fixa e captures ON/OFF; registre separadamente halo de partícula, iluminação de parede/piso e sombra. Só depois compare custo com captura temporal apropriada. A Frente F continua restrita ao perfil NeoForge de laboratório e não transfere protótipo para o Bleach Mod.
