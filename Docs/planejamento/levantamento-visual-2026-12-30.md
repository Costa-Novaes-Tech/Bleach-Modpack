# Levantamento visual do Bleach Mod (30/12/2026)

Notas 0 a 3: **D** distância da obra (só com prova em documento ou imagem; "-" = sem prova), **V** quanto o jogador vê, **F** ganho com as ferramentas novas (KDM1, `kido_energy`, mãos e poses, gravador). **E** esforço P/M/G.
Fonte: **[img]** visto em imagem; **[cód]** só código; **[doc]** só documentos. Imagens podem ser anteriores a ajustes posteriores.

## Os 10 que mais rendem
1. **Hyōrinmaru selada (1, 2, 4)** - só o alvo pisca, nada aparece [img]; já está em estudo, nada é programado sem aprovação.
2. **Ryūjin selada (1, 2; 3 e 4 não existem)** - sem efeito nenhum [img]; 3 e 4 são regra nova, precisam de decisão.
3. **Chefes Grand Fisher, Menos/Gillian e Shrieker** - um só modelo divide dois chefes, Shrieker é Hollow ampliado [img/doc]; o Gillian ainda aparece em ordens.
4. **Ryūjin Shikai (Leque, Tornado, Jōkaku, Rajada)** - partículas soltas do Minecraft, nota 5 de fluidez [img].
5. **Nozarashi selada e liberada** - nuvem de poeira/sangue em blocos tapa o centro em primeira pessoa [img]; golpe comum e Shikai podem ser aprovados, confirmar antes.
6. **Hyōrinmaru Shikai** - corrente pontilhada, dragão fino, estacas lisas [img; doc 22/12, nota 5-6]; aprovada em 27/10, mas com melhoria prevista em 1f.
7. **Quincy (arco, Licht Regen, Sprenger, Seele Schneider)** - quase invisível a 10 blocos [img]; espera a conversa sobre a branch do João Pedro.
8. **Renji: espada selada e lâmina segmentada** - usa Asauchi nas duas fases; chicote é risco branco por código [img/doc]; esforço pequeno.
9. **NPCs sem rosto (Ururu, Tessai, Jinta, Kon; depois Kūkaku, Ganju, Hanatarō, Jidanbō)** - boneco padrão [doc/cód]; aparece na 1a hora. Não usa as ferramentas novas.
10. **Punhos (Hakuda)** - sem rastro nem marca [doc]; `SteelHands`/`SteelChoreography` servem de base; técnicas novas dependem do B5.

## Técnicas
| Item | Arquivo principal (client/) | Desenho hoje | Aprovação | D | V | F | E | Fonte |
|---|---|---|---|---|---|---|---|---|
| Benihime selada (4) | kido/SealedShow, SealedArts, KidoHands | KDM1 + shader | no jogo 30/12, **a testar** | - | 3 | 0 | - | img |
| Benihime Shikai (4) | particle/BenihimeRenderer, BenihimeArts, BenihimeWard | malha por código | 24/12: só se ele pedir (Nake menor que na obra, diferença assumida) | 1 | 3 | 1 | M | doc |
| Benihime Bankai e Costura Final | particle/BenihimeSeams, model/BenihimeMarionetteRenderer | código + boneca GeckoLib | 24/12: só se ele pedir | 1 | 2 | 1 | M | doc |
| Senbonzakura selada (4) | kido/SteelShow, SteelArts, SteelHands | KDM1 + shader | no jogo 30/12, **a testar** | - | 3 | 0 | - | img |
| Senbonzakura Shikai (4) | flow/FlowRenderer, model/SenbonCombatVisuals | fluxo por código + partícula própria | 23/12: só se ele pedir | 1 | 3 | 1 | M | img (antiga)/doc |
| Senbonzakura Cinco cortes, Jardim | flow/GardenRenderer, flow/* | fluxo por código | 23-24/12: só se ele pedir | - | 2 | 1 | M | doc |
| Senkei e Ikka | particle/SenkeiSwords, SenbonConstructRenderer | quads por código | 24/12 ("katanas"): só se ele pedir | - | 2 | 1 | M | doc |
| Hakuteiken | particle/HakuteikenLight | quads por código | 24/12: só se ele pedir | - | 2 | 1 | M | img |
| Hyōrinmaru selada | model/ElementalActionVisuals (quase nada) | quase nenhum visual | não | 3 | 3 | 3 | M | img |
| Hyōrinmaru Shikai | model/ElementalActionVisuals, IceDragonRenderer, HyorinmaruFrozenGround | quads + GeckoLib (dragão) | 27/10 aprovada; acabamento previsto (1f) | 2 | 3 | 3 | M/G | img |
| Hyōrinmaru Bankai (hidra, armadura) | model/HydraImpactVisuals, IceArmorLayer | GeckoLib + malha por código | 27/10 (nota 10): só se ele pedir | 1 | 2 | 2 | G | img |
| Ryūjin selada | model/RyujinActionVisuals (exclui selada) | nada | não | 3 | 3 | 3 | M | img |
| Ryūjin Shikai | model/RyujinActionVisuals, RyujinFlowRenderer, HigashiExecutionVisuals | partículas do Minecraft + fitas | Higashi "boa" (20/10); resto sem aceite | 2 | 3 | 3 | G | img |
| Ryūjin Bankai técnicas (Minami, Exército, manto) | model/RyujinSmokeV21Renderer, shaders | shader + malha | transformação 26/10; Exército e manto ficam com João Pedro | - | 2 | 2 | G | cód/doc |
| Nozarashi selada | berserk/*, common/technique/NozarashiReleaseEffects | partículas do Minecraft | kit "aprovado" (19/10), sem identidade própria | 2 | 3 | 2 | M | img |
| Nozarashi Shikai/Bankai | berserk/BerserkAura, BerserkSkinLayer | partículas + camada de skin | 19/10 aprovado: só se ele pedir | - | 2 | 1 | M | img |
| Quincy técnicas | quincy/QuincyArrowRenderer, SprengerNodeRenderer, SeeleSchneiderRenderer | quad + item; Seele Schneider é sprite 2D | flechas só provisórias (29/10) | 2 | 2 | 3 | G | img |
| Golpe comum de espada | impact/BladeTrail, ImpactClock, ground/GroundBurst | malha por código | 23/12; ajuste Nozarashi 25/12: só se ele pedir | - | 3 | 1 | M | doc/img |
| Punhos | model/PosturePose | só pose | não há | - | 2 | 2 | M | doc/cód |

## Liberações, cenas, espíritos, mundos
| Item | Arquivo | Desenho hoje | Aprovação | D | V | F | E | Fonte |
|---|---|---|---|---|---|---|---|---|
| Liberação Shikai (todas) | model/ZanpakutoReleaseAnimation, SignatureActionVisuals | pose + partículas | Nozarashi nunca gravada | - | 3 | 2 | M | cód/doc |
| Entrada Bankai Ryūjin | cinematic/RyujinBankaiEntranceClient, model/RyujinSun* | shader + GeckoLib | 26/10 e 07/11: só se ele pedir | - | 1 | 0 | - | doc |
| Entrada Bankai Benihime | cinematic/BenihimeEntranceClient | GeckoLib + câmera | há reclamação de 19/10; aceite final não achei | - | 1 | 1 | M | doc |
| Cenas Senbonzakura e Hyōrinmaru | cinematic/*CinematicClient | código | nível bom (nota 10): só se ele pedir | - | 1 | 1 | M | doc |
| Vollständig | cinematic/QuincyVollstandigVisuals, model/QuincyManifestationRenderer | GeckoLib + quads | sem aceite humano achado | - | 1 | 3 | G | img/doc |
| Espíritos e conversa | spirit/*, gui/ConversationScreen | malha por código | 24/12: só se ele pedir | - | 1 | 1 | M | doc |
| Mundos Interiores | world/Mirror*, world/sewn/* | malha por código + shader inner_mirror | 25/12: só se ele pedir; agulha e fio (26/12) a testar | 1 | 1 | 1 | M | doc |
| Primeira Zanpakutō (cena e cartas) | cinematic/FirstZanpakutoSceneClient, gui/ZanpakutoCarousel | telas + pose | 26/12, a testar | - | 1 | 0 | - | doc |

## Inimigos, NPCs, itens, movimento, ordens, telas
| Item | Arquivo | Desenho hoje | Aprovação | D | V | F | E | Fonte |
|---|---|---|---|---|---|---|---|---|
| Grand Fisher e Menos/Gillian | model/HollowBossModel, Story*Renderer | GeckoLib, mesmo modelo | provisório; B3-1 aprovado, desenho não feito | 3 | 3 | 1 (Blender para modelar; KDM1 para pelo/Cero) | G | img |
| Shrieker | model/StoryShriekerRenderer | Hollow voador ampliado | idem | 3 | 2 | 1 | M | doc |
| Renji | model/StoryRenjiRenderer, SegmentedBlade | skin + lâmina por código | provisório | 2 | 2 | 1 | P | img/doc |
| Hollow comum, variantes, Acidwire | model/HollowRenderer, AcidwireRenderer | GeckoLib (não se inclinam ao apanhar) | - | - | 3 | 0 | M | cód/doc |
| Avisos de área e efeitos de chefe | ground/GroundGlyph | malha por código | 23/12: só se ele pedir; Cero e sucção ainda fracos | - | 3 | 2 | M | img |
| NPCs de história | events/ModEntityRenderers (QuestNpcRenderer) | PlayerModel + skin; vários Steve | telas 26/12; skins não | 3 | 3 | 0 | P cada | cód/doc |
| Katanas 3D | assets/models/item | JSON 17-27 cubos | seladas Benihime/Senbon corrigidas 26/12, a testar | - | 3 | 2 (KDM1 na mão) | M | cód |
| Nozarashi, arco Quincy (itens) | idem | JSON 41-133 cubos | - | - | 2 | 1 | M | cód |
| Seele Schneider, máscara, outros | idem | sprite 2D | - | - | 1 | 1 | P | cód |
| Shunpo | model/ShunpoVisuals | riscos e silhueta por código | não achei aceite | - | 3 | 2 | M | cód |
| Hirenkyaku | não achei visual próprio no cliente | - | - | - | 2 | 2 | M | cód (conferir) |
| Ordens, isca, Denreishinki, Konsō | order/*, particle/OrderParticle | GeckoLib + partícula própria + quads | jogável 22/12; Gillian 30/12 | - | 2 | 1 | M | img/cód |
| Esfera do canhão | sphere/* | malha por código | 26/12, a testar | - | 1 | 1 | P | doc |
| HUD, emblemas, telas | hud/*, gui/* | 2D | 25-26/12: só se ele pedir | - | 3 | 0 | - | doc/img |
| Sons de golpes e técnicas | cinematic/*Audio | muitos do Minecraft | pedido próprio (B3) | - | 3 | 0 | G | doc |

## Criar do zero (dependem de decisão e desenho aprovado)
- Feitiços de Kidō (tecla F já reservada): maior reaproveito, `KidoHands` + `kido_energy` já servem.
- Técnicas de Hakuda (B5); Exemplo de técnicas da Benihime não implementadas (Kamisori, Tsuppane, anotadas no plano).
- Locais de Karakura definitivos (B3-3; não usa as ferramentas novas) e 13 chefes da Soul Society (B6).

## Visto em imagem (11 aberturas)
Diagnóstico de 22/12 (antigo para Benihime e Senbonzakura), seladas antes (Hyōrinmaru, Ryūjin, Nozarashi), seladas no jogo (Benihime, Senbonzakura), chefes (duas), Hakuteiken final, Gillian no jogo.
O resto vem do código (contagem de chamadas, não leitura integral) e dos documentos. Nada foi rodado.

## Dúvidas
1. O "aprovado" antigo (Hyōrinmaru 27/10, Nozarashi 19/10) ainda vale depois de 24/12, ou pode reabrir?
2. Ryūjin, Quincy e Vollständig ainda esperam a conversa com o João Pedro?
3. Ryūjin selada 3 e 4: criar agora?
4. A ordem aprovada (seladas uma por vez, depois B4) continua? Os itens 3, 8 e 9 são do B3.
