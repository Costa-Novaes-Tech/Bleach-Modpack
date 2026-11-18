# Ryūjin v21 — fumaça orgânica e leitura por observadores

17/11/2026. **Análise e planejamento; não implementado.** Branch verificada: `Feature-Poderes-bankais`, HEAD `c4196ccb`. A candidata v20 continua em alterações locais, não num commit novo. Benihime adiada; Shimmer é o perfil alvo. Nenhuma ponte Blockbench, configuração do Antigravity, código produtivo ou dependência foi alterada nesta análise.

## Retorno humano e evidência

O usuário testou e não considera a caveira homologada: volume arredondado demais, aparência estática, especialmente de fora. Propõe manter a anatomia como base esmaecida e construir uma máscara de fumaça por cima e ao redor da cabeça inteira, com movimentos suaves e rajadas localizadas. A fumaça deve conservar a identificação do crânio e melhorar sua formação, não apenas esconder tudo numa nuvem.

Fonte: `C:/Users/joaop/Downloads/Gravação/Gravação de Tela 2026-11-17 140336.mp4`. SHA-256 `71817e1a80b51243a7d9933afdc93f72ef231e7a20aa82154daf421296859864`; duração 44,07 s, 1920×1020, H.264, 30 fps nominal, áudio AAC estéreo. [Amostragem e metadata](qa/codex/ryujin-v21-planejamento-20261117/video-usuario/). Foram inspecionados 12 marcos gerais e uma sequência de 16 amostras entre 18 e 22 s; não se declara vídeo integral assistido em tempo real nem nova avaliação auditiva.

- Perto de **20 s**: a vista oblíqua revela um volume contínuo arredondado, forte leitura de textura esticada e faixas laterais isoladas. O cenário atrás participa da transparência, dificultando a leitura da profundidade.
- Perto de **40 s**: o perfil acentua a casca lisa e recortes retos/segmentados de algumas camadas. O rosto frontal aprovado não basta como gate para esse ângulo.
- Na sequência 18–22 s, a densidade cresce, mas a borda principal conserva uma forma regular. A câmera também se move: não atribuir toda mudança de silhueta a uma animação da fumaça.
- É uma gravação de observação externa; não comprova dois clientes TCP simultâneos, nem contém manifesto que vincule cada frame a um JAR. O JAR local preparado para o teste e o de `build/libs` foram conferidos iguais: `6087326dfb239ef72701b452b88e08887c1c9261fe9463b40cef9f560060ad2c`. Isso confirma os arquivos locais, não o executável efetivamente filmado.

## Por que a v20 não resolve completamente

A v20 adiciona fluxo RGB e pequenas deformações regionais, preservando o alfa canônico da textura para não perder a mordida. Logo, **o contorno principal permanece quase fixo por projeto**. Os véus substituem quatro cartões antigos, mas continuam poucas faixas; não constituem um campo de fumaça que renova toda a superfície. A malha tem profundidade real, porém grande parte da leitura anatômica vem do atlas frontal. Não é correto dizer que não existe geometria 3D; é correto dizer que ela ainda é percebida como uma superfície texturizada.

Só aumentar velocidade, opacidade ou quantidade de partículas não elimina essa causa. Só reduzir a opacidade pode enfraquecer as cavidades e reabrir vazamentos do sol. É necessário separar apresentação da fumaça e cobertura da mordida.

## Construção proposta

### 1. Base anatômica discreta e cobertura independente

Preservar a malha/export v19 e suas poses. Criar uma máscara de densidade própria para reduzir principalmente a presença do casco, laterais lisas e testa ampla. Manter órbitas, nariz, bordas dos dentes e mandíbula reconhecíveis. Não reduzir a opacidade de todo o rosto de uma vez nem tornar o crânio branco/emissivo.

Testar **duas hipóteses**, não valores finais: multiplicador de densidade visual da base em 0,65 e 0,45 nas regiões permitidas, preservando as áreas de leitura. Conferir noite antes de escolher. A densidade da garganta continua desde o começo da aparição até o fim.

Antes de esmaecer a base na cena, separar a cobertura que mascara o sol da transparência visual. Uma passagem de profundidade baseada na silhueta canônica/mandíbula, ou recorte solar equivalente, deve preservar o disco circular sem desenhar uma placa opaca. Testar esse contrato isoladamente: sol inteiro fora da mordida, dentro da boca após o contato, sem vazamento inferior, sem achatar e com corte imediato no marco atual. Não congelar uma máscara que deveria acompanhar o maxilar.

### 2. Máscara viva de fumaça sobre o volume

Construir regiões de superfície: testa/coroa, têmporas, maçãs, laterais da mandíbula e fundo. Usar manchas de densidade, filetes e pequenas massas curvadas ancoradas na superfície do volume. Elas não devem formar um aro regular, uma nova cabeça opaca nem uma imagem gigante que vire para cada câmera.

A máscara adicional precisa animar **densidade e bordas**, além de RGB: abrir fendas, alongar filetes, engrossar uma massa e desfazer outra. A anatomia permanece como referência contínua sob essa variação. Cavidades e dentes recebem proteção própria; fumaça não deve preencher todas as órbitas ou atravessar a boca como uma cortina.

Uma opção de autoria é usar três famílias de sprites originais: massa turbulenta suave, filete de cisalhamento e redemoinho irregular. Piloto: atlas de 16 frames por família, com quadros vizinhos interpolados e inícios defasados. Dimensões iniciais de 128 px por tile/512 px por atlas são hipótese de laboratório, não requisito universal. A textura deve mudar de forma ao longo dos frames, não apenas girar o mesmo borrão. Não pressupor que o renderer atual já reproduz esse atlas.

Para regiões grandes, preferir patches curvos conformados ao volume; partículas pequenas podem complementar a borda. Não usar só billboards largos: sua planura volta a aparecer de perfil. Na traseira, formar massas amorfas esmaecidas, sem repetir o rosto frontal.

### 3. Um vento com duas escalas de movimento

- **Fluxo principal:** deriva lenta e contínua, subindo do paredão pelas laterais e curvando sobre a testa. Tempo inicial de renovação de massas: 1,5–3 s durante a janela existente da caveira.
- **Rajadas locais:** ruptura curta em uma têmpora, extremidade da maçã ou quina da mandíbula; acelerar e relaxar em cerca de 5–10 ticks. Não sacudir a cabeça inteira nem teletransportar partículas.
- **Defasagem:** lados e regiões não pulsam juntos. Evitar simetria de senoides e alternância perfeitamente periódica.
- **Determinismo:** campo amostrado por idade absoluta da cena e semente do ator/efeito, interpolado no render. Não chamar random novo a cada frame, não depender do FPS e não enviar posições de cada partícula pelo servidor. A reconstrução para observador que chega atrasado precisa ser provada no runtime escolhido.

O movimento altera a distribuição de fumaça, não a posição da entidade ou o relógio da Bankai. Os filetes do maxilar acompanham seu pivô; não ficam presos na posição da boca fechada quando ela abre. A garganta pode ter deriva interna suave sem transportar o sol para a katana.

### 4. Continuidade paredão → caveira → dissolução

Usar fontes visíveis de fumaça acima das chamas, ramificações laterais e massas da cabeça no mesmo sentido de vento. Aumentar a coerência espacial, não a cobertura uniforme do céu. Fumaça comum começa com o cenário; a leitura anatômica continua nos marcos atuais. Não antecipar olhos/crânio para a fala Bankai.

Na formação, os volumes se adensam em lugares diferentes e conectam os traços. No clímax, a boca continua a ação atual. A nova cobertura não pode esconder o sol antes da mordida, bloquear a espada/terreno com profundidade indevida ou deixar uma cabeça/neblina residual após o corte.

## Ferramentas e arquivos candidatos

**Blockbench:** referência de volume e âncoras, se necessário na instância do próprio autor. Não é, sozinho, um simulador de fumaça. Não remodelar o rosto aprovado para disfarçar falhas do material. Codex não acessou nenhuma das pontes nesta rodada.

**Autoria VFX/Photon:** é apropriada para o exercício isolado do Antigravity, reaproveitando a Frente F. Há [branch oficial Photon 1.20.1](https://github.com/Low-Drag-MC/Photon/tree/1.20.1); verificar versões e recursos realmente existentes no laboratório. A [documentação de Noise/UV do Photon 2](https://low-drag-mc.github.io/LowDragMC-Doc/en/photon2/particle-system/physics-noise-lighting-uv.html) sustenta conceitos de deriva/ruído/frames, mas **não comprova essas APIs na versão 1.x**. Não copiar Kila/Shader Graph/APIs 2.x para Forge 1.20.1. Photon 2 pode inspirar autoria no laboratório separado, sem tornar a cena dependente dele.

**Integração produtiva futura, pelo Codex:** `RyujinSkullFlow`, `RyujinSkullVeil`, `RyujinSkullMaterial`, `RyujinSkullVolumeRenderer`, `RyujinFlowRenderer` e recursos `ryujin_skull_flow`. Considerar atlas/máscaras próprios e um sampler de densidade/vento com contrato de cobertura separado. `RyujinSkullSmoke` só deve mudar para conectar as ramificações após aprovar a fatia. Câmera, timeline, voz/áudio, combate e Shimmer não são reabertos incidentalmente.

## Fases e gates

| Fase | Trabalho | Prova para prosseguir |
|---|---|---|
| P0 | Congelar referência v20, metadados, fonte/OBJ, falhas do vídeo e âncoras | Hashes e diagnóstico; registrar que HEAD não contém a candidata completa |
| P1 | Criar fumaça original numa superfície curva simples; deriva e rajada separadas | Vídeo 6–10 s, câmera fixa, frente/¾/perfil; contorno renova sem saltos ou retângulos |
| P2 | Aplicar a uma têmpora/maçã, preservando olho e margem dentária | A/B com máscara desligada/ligada, mesma pose e enquadramento; não parece textura esticada ou oscilação rígida |
| P3 | Envolver cabeça, traseira e transição com o paredão em composição de laboratório | Frente, ambos os ¾, perfil e traseira; céu aberto, rosto legível, sem casco liso exposto ou faixas soltas dominantes |
| P4 | Codex testa separação de cobertura e densidade, depois integra a candidata escolhida | Sol circular e mordida intactos, câmera/320 ticks preservados; sampler e regressões pertinentes |
| P5 | QA cliente real e observadores, seguido de revisão humana | Matriz abaixo, hashes e vídeo contínuo; nenhuma homologação por build/preview isolado |

Para cada piloto: declarar hipótese e variável; obter baseline; testar; fazer uma correção focal e retestar. Se o resultado continuar ruim, devolver defeito reproduzível e decisão pendente, sem repetir toda a bateria ou empilhar fumaça às cegas. Gates técnicos podem liberar a fase seguinte no laboratório; promoção à produção permanece com o Codex/revisão humana.

## Matriz de aceite da composição final

- Shimmer e perfil-base: frente, ¾ esquerdo/direito, perfil e traseira; distâncias 18 e 36 blocos como referência reproduzível, dia/noite. Terreno claro/escuro, gelo e parede atrás para revelar erros de alfa. Não mudar a câmera produtiva para esconder defeitos. O lançador atual só oferece ângulos QA 0/35/90; vistas adicionais precisam de observação livre ou extensão do fixture de laboratório.
- Capturar formação, cabeça formada, boca aberta, contato/hold e corte. A borda deve ter movimento real enquanto olhos/nariz/dentes continuam reconhecíveis. O sol não é achatado, não vaza sob o queixo e só some no corte. Espada e objetos atrás da fumaça não desaparecem por escrita indevida de profundidade.
- Recarregar recursos, cancelar na formação e na mordida, repetir a ativação e verificar limpeza de todos os emissores. Erros de áudio no reload continuam um gate separado já registrado na v20.
- **Dois clientes reais:** ativador e observador TCP, com gravações e idade/seed do mesmo efeito. Incluir observador que começa a rastrear a cena no meio. Se indisponível, marcar pendente; a câmera livre do mesmo cliente não substitui essa prova.
- Orçamento: substituir/reaproveitar o véu existente antes de adicionar camadas. Conferir o teto atual de 288 cartões em todos os ticks/detalhes; registrar triângulos adicionais separadamente dos 4.398 da base e manter a luz solar Shimmer existente. Custo por área transparente é relevante mesmo com poucos cartões.
- Medir sem captura: mesmo JAR, cena/câmera, resolução e perfil, comparações pareadas com variação do host registrada. Não reutilizar os números da v20 como garantia. A matriz visual não deve ser gravada simultaneamente ao benchmark.

## Divisão sugerida e estado de saída

**Antigravity/F:** autoria de fumaça, máscaras, curvas e composição de laboratório P0–P3, com arquivos-fonte e prova no Minecraft; sem alteração da Bankai produtiva, integração ou merge. [Prompt proposto](prompt-antigravity-f-fumaca-organica-ryujin-v21-2026-11-17.md). Preparado para o usuário encaminhar; não enviado nem executado automaticamente e não substitui a prioridade atual de F.

**Codex:** preservar o contrato da cena, auditar o protótipo e integrar P4–P5 após escolher a variante. O usuário revisa a aparência. A documentação e amostragem deste vídeo são a entrega atual; nenhuma v21 foi aplicada ao jogo e nenhum build/cliente foi executado nesta rodada.
