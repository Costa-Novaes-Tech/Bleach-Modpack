# Como trabalhamos no Bleach Mod (31/12/2026)

O caminho de um pedido até o jogo, de onde vêm as referências e quais ferramentas usamos. Regras fixas: `CLAUDE.md`. Comandos e estado atual: [passagem do Mac](passagem-mac-2026-12-30.md). Quando este documento e outro discordarem, vale o mais novo, e a diferença deve ser corrigida.

## 1. O caminho de um trabalho

| Passo | O que acontece | Quem faz | Só avança quando |
|---|---|---|---|
| **1. Pedido** | Entender o que se quer, o que já foi decidido e o que o jogo já tem | Sessão principal | O pedido cabe em duas frases |
| **2. Ferramentas** | Olhar os salvos, o que já temos e, se faltar, a internet (seção 4) | Sessão principal | A escolha tem motivo escrito |
| **3. Ver a obra** | Assistir à cena e ver os quadros (seção 2) | `bleach-designer` | Existe a tabela "visto / só lido / não encontrado" |
| **4. Desenhar** | Prancha, prévia em vídeo e ficha com medidas, tempos e perguntas | `bleach-designer` | A comparação com a obra foi feita |
| **5. Aprovar** | O usuário vê vídeo, prancha, decisões **e o que ficou sem ver na obra** | Usuário | Ele aprova. Sem isso, nada é programado |
| **6. Programar** | Base comum primeiro; depois arte, corpo e textos em paralelo, cada um na sua cópia | Sessão filha e subagentes | O contrato diz quem mexe em quê |
| **7. Conferir** | Ler o diff, rodar testes do jogo e regressão, gravar em vídeo com som | Sessão principal | Tudo passa e o vídeo foi visto |
| **8. Comparar** | Antes × desenho × agora × obra | Sessão principal | As diferenças estão na ficha, com motivo |
| **9. Entregar** | Mostrar ao usuário; commit e push depois do OK dele | Usuário decide | |
| **10. Medir** | Tempo, tokens e retrabalho de cada parte | Sessão principal | A tabela foi mostrada |

**Quem faz o quê**
- **Sessão coordenadora:** lembra das decisões, conversa com o usuário, revisa. Faz direto só o que é pequeno.
- **Sessão filha:** um bloco grande, como uma selada inteira.
- **Subagente:** tarefa fechada. `explorador` busca e mede; `executor` implementa com especificação pronta.
- **Codex:** código volumoso. No Mac, em 31/12, falhou porque falta um programa auxiliar; o `executor` assume até isso ser resolvido.

Uma pasta tem um dono por vez. Quem não é o dono trabalha em `~/bleach-rascunho` e entrega um patch.

## 2. Como ver a obra

**Regra do usuário:** ver as cenas de verdade. Resumo em texto não conta, e um quadro solto só prova aquele instante.

**Ordem das fontes**
1. **Canais oficiais**, como o da VIZ no YouTube. Têm quase só a *Thousand-Year Blood War*.
2. **Trecho que o YouTube mantém no ar**, mesmo enviado por fã. Assistir na página, sem baixar. Se estiver bloqueado, não contornar: procurar outro.
3. **Galeria da Bleach Wiki**, para quadros do mangá. Os arquivos começam com o número do capítulo, e a página abre no navegador. O texto dela só serve para achar nome, forma e capítulo.
4. **Volumes do mangá ou serviço de vídeo**, se o usuário tiver.

**Não usamos** PDF ou site com o mangá ou o anime copiado sem licença.

**Passo a passo**
1. Listar capítulo e episódio de cada técnica.
2. Ver a cena inteira numa folha de quadros, um a cada poucos segundos.
3. Ampliar o golpe: um quadro a cada 0,2 s, do preparo ao fim.
4. Anotar corpo, caminho da arma, cor, material, tempo de pausa, reação do alvo e cenário.
5. Escrever três listas: **visto**, **só lido**, **não encontrado**. "A obra não mostra" só vale depois de ver a cena inteira.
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

## 3. O que toda entrega precisa ter
- **Régua de fluidez:** 9 de 12, sem zero ([seção 7](impacto-e-fluidez-2026-12-22.md)).
- **Conforto:** movimento reduzido, partículas no mínimo, noite, neve e primeira pessoa.
- **Regra do jogo:** dano, custo, recarga, alcance e tick só mudam com aprovação. Os ids das técnicas não mudam, porque guardam as compras.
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

**Referências salvas, ainda não estudadas para o mod:** efeito de corte de Candletales (nº 321: malha em arco, ruído e borda brilhante, parecido com o nosso `kido_energy`), God Wand (nº 319), Devil Mine Craft (nº 317) e Rokusei Works (nº 318).

### Da pesquisa na internet

| Ferramenta | Decisão | Motivo |
|---|---|---|
| Lodestone | Não entrou | Não resolve o corpo do efeito, que é a parte difícil |
| AAA Particles | Não entrou | Efeito gravado não acompanha o alvo |
| Veil | Não entrou | Sem versão 1.20.1 listada |
| Photon e LDLib | Só laboratório opcional | A licença pode impedir a distribuição. O jogo não pode depender deles |
| ModernUI | Recusada | Troca o visual do jogo inteiro |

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
| `bleach-designer` e `bleach-game-design` | Estudo da obra e desenho; regras do jogo |
| `tools/sessao/` | Preparar o Mac, testar em fila, gravar e medir |
| `tools/sessao/rascunho` e as pastas `gerador/` | Desenhar cada técnica no Blender |
| `KidoMesh`, formato `.kdm`, shader `kido_energy` | Efeitos no jogo sem biblioteca de fora |
| Gravador (`FluxoQaBootstrap`) | Vídeo quadro a quadro com som e shader, sem depender do volume do Mac |
| Folha de quadros no navegador | Ver uma cena inteira da obra sem baixar |

## 5. O que corrigir nos outros documentos
- **Commit:** `CLAUDE.md` permite commit na branch da sessão; a regra geral do usuário pede OK antes. Vale pedir o OK.
- **Codex:** há dois jeitos escritos de chamar. Escolher um depois de consertar no Mac.
- **`bleach-designer`:** trocar "galeria da wiki" pela ordem de fontes da seção 2.
- **Passagem de 25/12:** os comandos de teste são da nuvem; no Mac valem os de `tools/sessao/`.
- **Ficha da Benihime:** ainda diz que o Blender roda só na nuvem.
