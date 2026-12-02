# Proposta de Construção — Shunsui Kyōraku (*Katen Kyōkotsu: Karamatsu Shinjū*)

- **Data:** 02/12/2026
- **Status:** **Documentada e estacionada** — execução liberada **somente após** a conclusão de todas as correções de polimento, animações (sob o novo Protocolo de QA em 2 Estágios), Horizon LOD e limpeza pendente.
- **Alvo no Plano Mestre:** Onda 5 — Item 20 (`Docs/poderes/plano-mestre-evolucao-bleach-2026-11-28.md`).
- **Base Técnica Alvo:** Forge `1.20.1`, GeckoLib `4.8.4` (`bleach_humanoid_v7` + `GeoObjectRenderer`), `BleachPrototype-G2.5` (Oculus `1.8.0`) e `Photon 1`.

---

## 1. Referências Visuais Oficiais (Bleach TYBW Cour 3 — Ep. 35 / 401)

Inspecionadas diretamente no Bleach Wiki (`https://bleach.fandom.com`):

| Elemento | Referência Oficial | Paleta & Detalhes Chave |
| :--- | :--- | :--- |
| **Shikai — Duas Lâminas *Dao* (*Daishō*)** | `https://bleach.fandom.com/wiki/Shunsui_Ky%C5%8Draku?file=Ep247ShunsuiShikaiKatenKyokotsu.png` | Par assimétrico (*tachi-dao* maior na direita + *wakizashi-dao* ~15% menor na esquerda); corpo preto-carvão fosco (`#1D1E22`), fio prateado biselado (`#DCE3EA`), 2 entalhes lunares no dorso próximo à ponta, espora triangular na base, tsuba octogonal ouro-envelhecido (`#C7A86B`), cabo índigo trançado e borlas longas carmesim (`#A61C28`). |
| **Espírito Ohana (*Katen*)** | `https://bleach.fandom.com/wiki/Katen_Ky%C5%8Dkotsu_(Zanpakut%C5%8D_spirit)?file=Ep401KatenProfile.png` · `?file=Ep401KatenAppearsShunsui.png` | **Escala íntima (`~1,35x` a altura do jogador)** — não é um colosso como a marionete da Benihime; surge abraçando Shunsui pelos ombros. Cabelo roxo-ameixa (`#4A2C4D`) em duas espirais + franja, adorno de caveira com pontas douradas curvas, tapa-olho preto no olho direito, olho esquerdo turquesa, gargantilha carmesim e capa índigo-preto com mangas curvadas para cima forradas em vermelho escuro. |
| **Ativação da Bankai (*Karamatsu Shinjū*)** | `https://bleach.fandom.com/wiki/Shunsui_Ky%C5%8Draku/Image_Gallery?file=Ep401ShunsuiBankaiKatenKyokotsuKaramatsuShinju.png` | Shunsui ajoelha no centro com as duas lâminas apontadas para baixo; sombras espessas em estilo nanquim *sumi-e* em forma de **galhos retorcidos de pinheiro antigo (*oimatsu* / *karamatsu*)** avançam radialmente pelo solo sob iluminação teatral *Kabuki* dourado-ocre (`#B99142` / `#2A2218`). |
| **Atos I & II (*Wakachiai* & *Zanki no Shitone*)** | `https://bleach.fandom.com/wiki/Shunsui_Ky%C5%8Draku?file=Ep401NidanmeZankiNoShitone.png` | Feridas de impacto espelhadas (Ato I) seguidas de manchas negras/marrom-escuras circulares que irrompem em sangramento carmesim (`#9B111E`) sob penumbra verde-esmeralda sombria e ouro velho. |
| **Ato III (*Dangyo no Fuchi*)** | `https://bleach.fandom.com/wiki/Shunsui_Ky%C5%8Draku?file=Ep401SandanmeDangyoNoFuchi.png` | Abismo aquático lúgubre em **verde-petróleo / oliva escuro e ardósia** (`#162A26` → `#0B1716`), feixes de luz verde-dourado pálido (`#8CA884`) vindos de cima e bolhas/partículas suspensas. |
| **Ato Final (*Itokiribasami Chizome no Nodobue*)** | `https://bleach.fandom.com/wiki/Shunsui_Ky%C5%8Draku?file=Ep401ShimeNoDanItokiribasamiChizomeNoNodobue.png` | Estética *sumi-e* de contraste extremo contra vazio branco puro (`#F5F3EE` + silhuetas `#111114`). Espadas embainhadas na cintura, haori rosa esvoaçando no avanço e fio cortante carmesim/branco horizontal atravessando a garganta do alvo. |

---

## 2. Identidade 3D, Acessórios e Dual-Wield

Reutiliza hooks já presentes em `ArticulatedPlayerRenderer` (`socket_weapon_right`, `socket_weapon_left`, `dualWield`, `SkinLayers3DMeshBuilder.HeadAccessoryFlags`) e `BenihimeMarionetteRenderer`:

- **Armas (*Daishō* assimétrico):** `katen_kyokotsu_main.geo.json` e `katen_kyokotsu_off.geo.json` (~15% menor) com borla vermelha articulada (3 segmentos com pêndulo leve). **Auto-Dual-Wield:** ao liberar Shikai/Bankai segurando *Katen Kyōkotsu* na mão principal, a lâmina secundária aparece automaticamente em `socket_weapon_left` se a off-hand estiver vazia.
- **Acessórios 3D do Shunsui:** Chapéu *kasa* de palha trançada (toggle na aparência + queda/remoção teatral ao abrir Bankai), tapa-olho preto no olho direito, barba curta/rabo-de-cavalo e haori floral rosa sobreposto ao haori branco de Capitão com faixa verde-água.
- **Ohana (`KatenOhanaRenderer`):** Modelo GeckoLib `katen_ohana.geo.json` (~55–65 bones, escala `~1,35x`, cabelo de 5 segmentos e mangas curvadas fluidas) ancorado ~0,55 blocos atrás dos ombros do jogador com fade por proximidade de câmera.

---

## 3. Proposta de Kit Completo (`TechniqueDefinitions`: 4 Slots por Forma)

### 3.1 Selado (4 slots)
1. `twin_draw` — Saque duplo rápido (*Iai* em X).
2. `kasa_deflect` — Postura relaxada de contra-ataque/parry curto + giro evasivo.
3. `lazy_shunpo` — Passo flash lateral/traseiro com rastro de pétalas rosa.
4. `captain_pressure` — Onda curta de pressão espiritual melancólica (repulsão + lentidão leve).

### 3.2 Shikai — *Katen Kyōkotsu* (Jogos Infantis)
1. `bushogoma` (*Pião Preguiçoso*) — Giro 360° dual-wield disparando lâminas de vento em espiral com knockback circular.
2. `kageoni` (*Demônio das Sombras*) — Mergulha na própria sombra (i-frames breves + rastro negro no solo) e emerge atrás/sob o alvo travado no `RpgTargetLock` com estocada dupla crítica.
3. `kageokuri` (*Miragem / Daruma-san*) — Deixa clone ilusório de sombra (atrai aggro) enquanto Shunsui fica semitransparente; golpe pelas costas ou em alvo olhando para o clone garante crítico.
4. `irooni_takaoni` — **Decisão em aberto:**
   - *Opção A (Takaoni):* salto acrobático + aura de 8s com `+45%` de dano atacando de altitude superior.
   - *Opção B (Irooni):* ciclo de 3 cores legíveis (Preto / Branco / Carmesim) com dano ampliado recíproco (alto risco/recompensa).

### 3.3 Bankai — *Katen Kyōkotsu: Karamatsu Shinjū* (4 Atos)
- **Abertura (`B`):** Domínio teatral de raio `32` blocos (sincronizado em multiplayer via `statusView`), Shunsui ajoelha apontando as lâminas para o chão, pinheiros *sumi-e* se alastram pelo solo e Ohana surge atrás de seus ombros.
- **Slot 1 — *Ichidanme: Tameraikizu no Wakachiai*:** Liga Shunsui aos inimigos no domínio por `8s`; dano recebido por Shunsui (trava em `1 coração`, não-letal) é espelhado nos alvos marcados com linhas de tinta preta+carmesim.
- **Slot 2 — *Nidanme: Zanki no Shitone*:** Cobre os alvos com manchas negras de praga e sangramento carmesim contínuo (DoT que ignora parte da armadura + reduz velocidade/regeneração).
- **Slot 3 — *Sandanme: Dangyo no Fuchi*:** Submerge o domínio num abismo aquático verde-petróleo (flutuação suave, projéteis lentos e dreno contínuo de Reiatsu/energia); exaustão aplica marca *Garganta Exposta*.
- **Slot 4 — *Shime no Dan: Itokiribasami Chizome no Nodobue*:** Embainha as lâminas, avança em dash teatral e puxa fio brilhante branco-carmesim horizontal no pescoço do alvo; dano de execução escalado pelos Atos concluídos (`1 → 2 → 3`), encerrando a Bankai.

---

## 4. Integração Técnica com `BleachPrototype-G2.5` (Oculus) & Fallback

- **Sinalização nativa sem hacks:** Estender `run/shaderpacks/BleachPrototype-G2.5/shaders/lib/bleach_time.glsl` (mesmo padrão já usado em `bleachHeatFactor(fogColor, worldTime)`) com detector `bleachKaramatsuAct(fogColor, worldTime)` alimentado por `ViewportEvent.ComputeFogColor`.
- **`gbuffers_terrain.fsh`:** Projeção procedural em world-space (`cameraPosition + worldPos`) das sombras *sumi-e* de galhos de pinheiro (`Karamatsu`) se espalhando pelo terreno sem custo extra de geometria.
- **`gbuffers_skybasic.fsh`, `composite.fsh` e `final.fsh`:** Transição de iluminação entre palco *Kabuki* dourado-ocre + godrays (Atos I–II), abismo verde-petróleo + cáusticas (Ato III) e alto contraste *sumi-e* branco + selective color carmesim no fio (Ato IV).
- **Fallback sem shader (`MINIMUM` / Vanilla):** Decals leves no chão (`RenderLevelStageEvent`), cúpula translúcida verde-petróleo no Ato III, fio emissivo em quad-mesh no Ato IV e partículas `Photon 1`.

---

## 5. Animações Planejadas & Protocolo de QA Obrigatório

- **14 novos clipes `v7`:** `katen_dual_idle`, `katen_dual_slash_1..3_cross`, `skill_katen_bushogoma_spin`, `skill_katen_kageoni_dive/emerge`, `skill_katen_kageokuri_step`, `bankai_karamatsu_kneel_open`, `skill_karamatsu_act1_share`, `skill_karamatsu_act2_plague`, `skill_karamatsu_act3_abyss_float`, `skill_karamatsu_act4_thread_draw/snap`.
- **4 clipes Ohana (`katen_ohana.animation.json`):** `ohana_emerge_smoke`, `ohana_idle_embrace`, `ohana_abyss_sway`, `ohana_act4_whisper`.
- **Critério obrigatório de aprovação:** Toda animação nova do Shunsui e da Ohana deverá passar pelo **Protocolo de QA de Animações em 2 Estágios** (1º: corpo completo em múltiplos ângulos; 2º: auditoria individual de braço direito, braço esquerdo, pernas, cabeça e tronco verificando conexão orgânica com o conjunto).

---

## 6. Decisões em Aberto (Resolver Quando Liberar o Item 20)

1. Slot 4 do Shikai: **Takaoni** vs. **Irooni**.
2. Progressão da Bankai: ordem estrita `1 → 2 → 3 → 4` vs. slots livres com multiplicador por sequência completa.
3. Estética do Ato Final no shaderpack: **vazio branco *sumi-e* + vermelho seletivo** (fiel ao TYBW Ep. 401) vs. **palco negro + fio branco**.
