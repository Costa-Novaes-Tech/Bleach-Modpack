# Como trabalhamos no Bleach Mod (31/12/2026, atualizado em 01/01/2027)

O caminho de um pedido até o jogo, de onde vêm as referências e quais ferramentas usamos. Regras fixas: `CLAUDE.md`. Comandos e estado atual: [passagem do Mac](passagem-mac-2026-12-30.md). Quando este documento e outro discordarem, vale o mais novo, e a diferença deve ser corrigida.

## 1. O caminho de um trabalho

| Passo | O que acontece | Quem faz | Só avança quando |
|---|---|---|---|
| **1. Pedido** | Montar o pedido de criação (abaixo) a partir do que o usuário falou | Sessão principal | O pedido diz o que o jogador deve sentir e o que pode mudar |
| **2. Criar** | Ver as cenas da obra (seção 2) e criar três direções bem diferentes, no visual e no jeito de jogar. Qualquer regra pode mudar na proposta, dizendo qual e por quê. Régua, outros mods, salvos e fichas antigas ficam fechados | `bleach-designer` | As três não são versões da mesma ideia, e existe a lista "visto / só lido / não encontrado" |
| **3. Comparar** | Abrir a régua, os outros mods, os salvos e o que já temos, para melhorar as três. Renderizar, criticar ao lado da obra e refazer | `bleach-designer` | Cada uma foi refeita pelo menos uma vez depois da crítica |
| **4. Escolher** | O usuário vê as três, a recomendação, as mudanças de regra **e o que ficou sem ver na obra** | Usuário | Ele escolhe. Sem isso, nada é programado |
| **5. Ficha** | Medidas, tempos, paleta, arquivos e critérios da direção escolhida | `bleach-designer` | Cada mudança de regra tem o OK do usuário. O que surgiu de novo voltou a ele |
| **5b. Revisar sem contexto** | Um subagente lê só a ficha e o projeto e diz o que falta ou se contradiz. A sessão confere cada achado. [Pedido pronto](revisao-sem-contexto.md) | Subagente Sonnet, só leitura | As perguntas que mudam desenho ou regra foram respondidas e estão na ficha |
| **6. Programar** | Base comum primeiro; depois arte, corpo e textos em paralelo, cada um na sua cópia | Sessão filha e subagentes | O contrato diz quem mexe em quê |
| **7. Conferir** | Ler o diff, rodar testes do jogo e regressão, gravar em vídeo com som | Sessão principal | Tudo passa e o vídeo foi visto |
| **8. Comparar** | Antes × desenho × agora × obra | Sessão principal | As diferenças estão na ficha, com motivo |
| **9. Entregar** | Mostrar ao usuário; commit e push depois do OK dele | Usuário decide | |
| **10. Medir** | Tempo, tokens e retrabalho de cada parte | Sessão principal | A tabela foi mostrada |

Os passos 1 a 4 valem para visual ou mecânica **nova**. Correção, ajuste pequeno e o que já foi aprovado entram direto no passo que falta.

### O pedido de criação
O usuário pode pedir em uma frase. A sessão principal monta o resto e diz **o resultado, não o passo a passo**:
1. **O que o jogador deve sentir** e fazer.
2. **As cenas para ver**, com capítulo ou episódio.
3. **O que pode mudar** e o que não pode.
4. **Quanto capricho:** o máximo é o padrão, em composição, luz, material, movimento e clima. Diga só o formato: esboço, imagem ou vídeo.
5. **Como saber que ficou pronto.**

Não entram no pedido: nota da régua, técnica de outro mod, medida ou solução pronta. Se faltar algo que só o usuário sabe, uma pergunta.

**Quem faz o quê**
- **Sessão coordenadora:** lembra das decisões, conversa com o usuário, revisa. Faz direto só o que é pequeno.
- **Sessão filha:** um bloco grande, como uma selada inteira.
- **Subagente:** tarefa fechada. `explorador` busca e mede; `executor` implementa com especificação pronta.
- **Codex:** código volumoso. No Mac, em 31/12, falhou porque falta um programa auxiliar; o `executor` assume até isso ser resolvido.

Uma pasta tem um dono por vez. Quem não é o dono trabalha em `~/bleach-rascunho` e entrega um patch.

## 2. Como ver a obra

**Regra do usuário:** ver as cenas de verdade, e não por cima ("tem que ver mesmo", 01/01/2027). Resumo em texto não conta, um quadro solto só prova aquele instante, e folha geral com poucos quadros serve para achar a cena, não para dizer que ela foi vista. O tempo gasto vendo a obra não é problema.

**Ordem das fontes**
1. **Canais oficiais**, como o da VIZ no YouTube. Têm quase só a *Thousand-Year Blood War*.
2. **Trecho que o YouTube mantém no ar**, mesmo enviado por fã. Assistir na página, sem baixar. Se estiver bloqueado, não contornar: procurar outro.
3. **Galeria da Bleach Wiki**, para quadros do mangá. Os arquivos começam com o número do capítulo, e a página abre no navegador. O texto dela só serve para achar nome, forma e capítulo.
4. **Volumes do mangá ou serviço de vídeo**, se o usuário tiver.

**Não usamos** PDF ou site com o mangá ou o anime copiado sem licença.

**Qual versão manda** (regra do usuário, 01/01/2027: "levar a melhor animação em prioridade")
- **Cor, material, luz e acabamento:** o anime atual (*Thousand-Year Blood War*), mesmo quando a cena só existe antes dele.
- **Forma, gesto e composição:** a cena do anime atual, se existir. Se não, o mangá; depois, o anime antigo.
- **Anime antigo:** serve para entender o movimento. Não serve de modelo de cor nem de acabamento.
- A folha de comparação diz de que versão é cada quadro.

**Passo a passo**
1. Listar capítulo e episódio de cada técnica.
2. Ver o vídeo do começo ao fim, com um quadro a cada 1 ou 2 segundos.
3. Ampliar **todo** trecho que será usado: um quadro a cada 0,2 s, do preparo ao fim, grande o bastante para ler traço, sombra e material.
4. Anotar corpo, caminho da arma, cor, material, tempo de pausa, reação do alvo e cenário.
5. Escrever quatro listas: **visto inteiro**, **visto em parte**, **só lido**, **não encontrado**. "A obra não mostra" só vale para o que foi visto inteiro, dizendo quais vídeos foram.
   - Vídeo marcado "só folha geral" no [mapa da obra](mapa-obra/) conta como não visto. Quem for usar aquela espada vê o vídeo inteiro antes e atualiza a tabela.
6. Escolher de 3 a 5 traços que não podem faltar e dizer o que é adaptação nossa.
7. Comparar lado a lado antes de chamar de fiel.

**Cuidados**
- Conferir se o vídeo é o anime. Muitos são de jogo, reação ou animação de fã.
- Vídeo de fã pode ter corte, zoom ou transição que não existe no episódio.
- Imagem, vídeo e som da obra nunca entram no repositório.
- O que não foi visto aparece **na mensagem que pede aprovação**, e não só na ficha.

**Por que esta seção existe:** até 31/12 as cinco seladas foram estudadas só pelos quadros da wiki. O limite estava nas fichas, mas não foi dito ao pedir a aprovação da Nozarashi e da Ryūjin.

### O que a primeira conferência mostrou (31/12)

| Cena | O que se vê | O que muda |
|---|---|---|
| **Nadegiri**, ep. 226 | A descida da lâmina **não aparece**. Tela branca, traços de pincel preto e branco, a silhueta dele, e o alvo se abre em pé. A fenda abre mais em cima e tem muitos fios | Confirma o desenho. A propor: mais fios e abertura em V |
| **Ikkotsu**, ep. 294 | O punho encostando **não aparece**. Ele avança, corta para o olho, e o alvo já está quebrado. O punho fica parado | Confirma o desenho |
| **Sōkotsu**, ep. 294 | Os punhos encostam um acima do outro, com um anel de ar transparente e linhas brancas. Tudo para por quase 3 s; depois racha a partir dos punhos e quebra | A propor: o anel de ar, que ficou fora do nosso desenho |
| **Hitsugaya selado**, ep. 48 | A luz branca-azulada nasce no corpo e na espada ainda nas costas. Há golpe caindo do alto que levanta poeira, e corte baixo com as duas mãos. **Nenhum gelo** na troca de golpes | Confirma "frio, não gelo". A propor: a luz antes da geada |

O levantamento completo, com as cinco espadas nas três formas e a conferência no mangá, está no [mapa da obra](mapa-da-obra-2026-12-31.md).

## 3. O que toda entrega programada precisa ter
Serve para conferir do passo 3 em diante, não para ter a ideia.
- **Régua de fluidez:** 9 de 12, sem zero ([seção 7](impacto-e-fluidez-2026-12-22.md)).
- **Acabamento:** os dez pontos das [referências visuais](referencias-visuais-2026-12-31.md).
- **Conforto:** movimento reduzido, partículas no mínimo, noite, neve e primeira pessoa.
- **Regra do jogo:** mudança de dano, custo, recarga, alcance ou tick pode ser proposta na criação, mas só entra no jogo com aprovação. Os ids das técnicas não mudam, porque guardam as compras.
- **Corpo:** as linhas ✅ da [lista de poses](poses.md). A descida fecha com a abertura das pernas: `0,72 x (1 - cosseno)`.
- **Animação do jogador:** o que o corpo faz ao ativar (mão, espada, pés, olhar) segue a obra e faz parte do desenho da técnica, não só o efeito.
- **Terreno:** blocos reais abrem por distância, com teto por tick, e nunca centenas de uma vez. Medir o tick do servidor. Vale para o que for novo. O Corte de Vapor foi aprovado em 01/01/2027 para abrir em fatias; isso entra com a programação do fogo.
- **Testes:** nunca desligar nem afrouxar. Os mundos em `run/` não são tocados.

## 4. Ferramentas

### Como escolher uma nova
1. Procurar nos salvos (`/salvos`) e no que já temos.
2. Se faltar, pesquisar na internet e marcar `[externo]`.
3. Conferir: funciona em 1.20.1 Forge? O projeto está ativo? A licença permite distribuir? É grátis?
4. Biblioteca nova dentro do mod é o último recurso: vira peso para todos os jogadores.
5. Anotar aqui: para quê, de onde veio e por que entrou ou não. Serviço pago só com pedido do usuário.

### Dos salvos do Instagram
Estas ferramentas estão nos salvos e em uso no Mac. O registro não diz se foi o salvo que levou à instalação.

| Ferramenta | Para quê | Situação |
|---|---|---|
| CodeGraph (nº 13) | Achar código e quem o chama, com menos leitura | Em uso |
| RTK (nº 50) | Encurtar a saída dos comandos | Em uso |
| Codex (nº 69) | Segundo agente de código | Falhou no Mac em 31/12 |
| Superpowers (nº 295), Caveman (nº 275) | Método de trabalho e respostas curtas | Em uso, no Claude do usuário |
| Blender MCP (nº 261) | Mexer no Blender aberto | Desligado. Usamos o Blender por script |

**Referências estudadas em 01/01/2027:** God Wand (nº 319; só o Java é MIT, e escrevemos o nosso), dragão da Rokusei (nº 318), Hakicraft, corte do Candletales (nº 321) e os 12 termos de animação (nº 369). O que tiramos dos três vídeos está nas [referências visuais, seção 7](referencias-visuais-2026-12-31.md); dos termos, na [lista de poses](poses.md). **Falta estudar:** Devil Mine Craft (nº 317).

### Da pesquisa na internet

| Ferramenta | Decisão | Motivo |
|---|---|---|
| Lodestone | Não entrou | Não resolve o corpo do efeito, que é a parte difícil |
| AAA Particles | Não entrou | Efeito gravado não acompanha o alvo |
| Veil | Não entrou | Sem versão 1.20.1 listada |
| Photon e LDLib | Só laboratório opcional | A licença pode impedir a distribuição. O jogo não pode depender deles |
| ModernUI | Recusada | Troca o visual do jogo inteiro |
| `EL4CTEO/blender-skills` (MIT) | Não entrou | É para quem abre um `.blend`. Ficaram regras para os geradores |

### Já no projeto ou instaladas para ele

| Ferramenta | Para quê |
|---|---|
| Forge 1.20.1, Java 17, Gradle | Base do mod |
| GeckoLib, playerAnimator, Better Combat, Cloth Config | Modelos, poses, combate e configurações |
| Embeddium e Oculus | Teste opcional com shader |
| Blender por script, Python, Pillow, numpy | Pranchas, prévias e malhas |
| ffmpeg, ImageMagick, fonte DejaVu | Vídeos, folhas de quadros e textos |
| `gh` | GitHub |

### Feitas por nós

| Ferramenta | Para quê |
|---|---|
| `bleach-designer` e `bleach-game-design` | Criar, comparar e escrever a ficha; regras do jogo |
| `tools/sessao/` | Preparar o Mac, testar em fila, gravar e medir |
| `tools/sessao/rascunho` e as pastas `gerador/` | Desenhar cada técnica no Blender |
| `KidoMesh`, formato `.kdm`, shader `kido_energy` | Efeitos no jogo sem biblioteca de fora |
| Gravador (`FluxoQaBootstrap`) | Vídeo quadro a quadro com som e shader, sem depender do volume do Mac |
| Folha de quadros no navegador | Ver uma cena inteira da obra sem baixar |

### Regras dos geradores do Blender
1. No começo do lote, escrever onde o render roda (`cycles.device` e placas ligadas).
2. `use_persistent_data` desligado enquanto a causa dos 12 GB de memória não for medida. **É suspeita, não prova:** no gerador do gelo, a placa de vídeo saiu de uso junto com essa mudança. Medir de novo, uma coisa por vez.
3. Dez quadros seguidos na qualidade final antes do filme, com a conta do tempo total.
4. Detalhe se confere em recorte no tamanho final.
5. Toda peça em fundo claro e escuro, em miniatura.
6. Enquadramento conferido por conta em todos os quadros.
7. Contorno conferido a 3, 10 e 24 blocos, com o pixel cru.
8. Contar vértices depois de exportar; o teto por peça é 65.535.
9. Limite de **4 GB por render**, com o vigia ligado: `import vigia` no alto do gerador. Ele encerra o próprio processo se passar de `LIMITE_GB` (4) ou se o Mac ficar com menos de `LIVRE_MIN` (20) por cento de memória livre. Hoje mora em `~/bleach-rascunho/gelo-shikai/gerador/vigia.py`. Um render por vez, com a trava `~/bleach-rascunho/maquina.lock`.

## 5. O que corrigir nos outros documentos
- **Commit:** `CLAUDE.md` permite commit na branch da sessão; a regra geral do usuário pede OK antes. Vale pedir o OK.
- **Codex:** há dois jeitos escritos de chamar. Escolher um depois de consertar no Mac.
- **Passagem de 25/12:** os comandos de teste são da nuvem; no Mac valem os de `tools/sessao/`.
- **Ficha da Benihime:** ainda diz que o Blender roda só na nuvem.
