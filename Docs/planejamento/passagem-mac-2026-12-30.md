# Passagem para o Mac (30/12/2026)

Para o Claude que assume numa sessão **local, no Mac do usuário**. Leia inteiro antes de responder. O `CLAUDE.md` da raiz tem as regras fixas; a [passagem de 25/12](passagem-2026-12-25.md) explica como o trabalho é feito (quem faz o quê, o ciclo de um bloco). Aqui está o que mudou depois dela.

> **Situação:** os três desenhos que faltavam estão guardados. **Hyōrinmaru selada programada em 31/12, à espera do teste do usuário.** **Ryūjin selada programada em 31/12 e Nozarashi selada em 01/01/2027, também à espera do teste.** A troca para o Mac pode ser feita.

## 1. Objetivo e decisão
O usuário tem Claude Max e um Mac com M5, 16 GB e 512 GB, que fica sempre ligado. Decidiu em 30/12 trazer **todo** o trabalho para o Mac, onde há placa de vídeo, som e Blender rápido. A nuvem fica de reserva, para quando ele precisar da máquina livre.

## 2. Primeiros passos no Mac
1. O projeto já está no Mac, em `~/Bleach-Modpack`, onde o usuário joga. **Não apague nem limpe `run/`: os mundos dele estão lá.** Se `git status` mostrar mudança local, pergunte antes de mexer.
   Conferir que está na branch `claude/trusting-mccarthy-ntn87h` e em dia. O projeto ocupa uns 9 GB. **Uma sessão por vez nesta branch**; se a nuvem voltar a trabalhar, usa outra.
2. `tools/sessao/preparar-mac.sh` mostra o que falta e o comando de cada item. Ele não instala nada: instale o que o usuário autorizar.
3. `tools/sessao/medir.sh` mede o mesmo trabalho que foi medido na nuvem:

| Trabalho | Nuvem (4 núcleos, sem placa) |
|---|---|
| Compilar | cerca de 30 s |
| Regressão (312) | 1 min 35 s |
| Testes do jogo (940) | 3 min 40 s a 4 min 45 s |
| 4 quadros no Blender | 25 s, com a máquina ocupada |

4. Gravar uma técnica já pronta: `tools/sessao/gravar.sh "$PWD/tools/sessao/casos/senbonzakura-selada.txt" ~/bleach-rascunho/senbon`. É a primeira vez que o mod é visto com placa de vídeo real: compare com os vídeos em `ajustes-teste/selada-senbonzakura/` e conte ao usuário o que mudar.
5. Dizer ao usuário os tempos e se o Mac ganhou com folga. Ele decide com esses números.

**Cuidados no Mac**
- 16 GB: um Minecraft **ou** um Blender por vez (`gradle.sh` já deixa um Gradle por vez). Subagentes de leitura e código podem ir em paralelo.
- O jogo abre na tela dele. Avise antes de gravar.
- Não mexa em nada fora do projeto e de `~/bleach-rascunho` sem ele autorizar. Pode haver outra sessão pesada aberta: pergunte antes de usar a placa por muito tempo.
- Não há `xvfb`, `flock` nem `timeout`, e o bash é o 3.2. Os scripts de `tools/sessao` já contam com isso, mas **só foram testados no Linux**.
- A tela Retina pode gravar com o dobro do tamanho. Se acontecer, reduza `LARGURA` e `ALTURA`.
- O login do Codex e as ferramentas RTK e CodeGraph valem por máquina. Sem elas, siga sem.

## 3. Decisões que valem
- **Ordem aprovada:** seladas (Benihime, Senbonzakura, Hyōrinmaru, Ryūjin e Nozarashi prontas) → volta ao B4 (tela da Zanpakutō, duelo do nome, trava da Shikai, aprovação final de Missões) → B3 e B6.
- **Cada selada é aprovada em separado**, pela prancha, pelo vídeo e pelas perguntas. Sem aprovação, nada é programado. O usuário vai testar todas juntas no fim.
- **Pétalas são da Shikai:** a Senbonzakura selada só tem golpes de espada. A mesma lógica vale para as outras: o que é da liberação não aparece antes dela.
- **Dano, custo, recarga, alcance e tempo do dano** não mudam sem aprovação. Regra nova vai como pergunta, com risco e recomendação.
- **Ver a cena inteira, e não só quadros da wiki.** O que não foi visto vai na mensagem que pede a aprovação. O método está em [como trabalhamos](como-trabalhamos.md).
- **Mangá é a base.** Quadros abertos com capítulo ou episódio, visto separado de lido. Imagem da obra nunca entra no repositório.
- **O que ele já cobrou:** arco cheio parece Shikai; anel no chão parece magia; a mão em primeira pessoa fica acima da barra; dar opinião própria em vez de só concordar; rascunho caprichado, e o jogo melhor que ele.
- Nada pago nem Higgsfield sem pedido. Nada da branch do João Pedro antes da conversa entre eles.

## 4. Onde está cada coisa
| Item | Estado |
|---|---|
| Balanceamento, ordens por arco, Gillian | no jogo; o usuário vai testar |
| Benihime selada | no jogo, a testar: [ficha](ajustes-teste/selada-benihime/ficha.md) |
| Senbonzakura selada | no jogo, a testar: [ficha, seção 11](ajustes-teste/selada-senbonzakura/ficha.md) |
| Hyōrinmaru selada | no jogo, a testar: [ficha, seção 11](ajustes-teste/selada-hyorinmaru/ficha.md). A mensagem `BladeArtS2C` e a geada no corpo (`client/frost`) já servem para a Ryūjin e a Nozarashi. Os quatro ids não mudaram. O cabo fica verde, como no mangá (decisão do usuário, 31/12) |
| Ryūjin selada | no jogo, a testar: [ficha, seção 13](ajustes-teste/selada-ryujin/ficha.md). A 3 e a 4 são novas (Ikkotsu e Sōkotsu) e o Rechaço empurra. Cabo roxo e bainha marrom, também na Shikai. **Falta a bengala**, que mexe no saque. Para a Nozarashi já servem: a poeira (`PaperDust`), as cores de terra e pedra que pegam o tom do chão, o alvo que voa inclinado (`RyujinArts.tilt`) e a opção `free=true` do gravador (alvos com peso) |
| Nozarashi selada | no jogo, a testar: [ficha, seção 11](ajustes-teste/selada-nozarashi/ficha.md). Duas mudanças de regra: o dano da 1 e da 4 sai no tick 5 e no 12, e sem o tapa-olho o reiatsu não se recupera. Espada, bainha e tapa-olho novos; a bainha vazia aparece também na Shikai. Para as próximas já servem: o pincel (`Ink`), a luz desenhada depois do shader (`KidoStage`), a figura pintada com luz própria (`KidoMaterial.picture`) e a trava de preparo (`windUp`) |
| Dragão de gelo da Shikai da Hyōrinmaru | **programado em 31/12, à espera do teste do usuário**: [ficha, seção 12](ajustes-teste/dragao-hyorinmaru/ficha.md). O material de gelo e o brilho próprio (`client/light/OwnLight`) servem para as outras Zanpakutōs. Falta decidir o preparo de 3 ticks |
| Barra montável, itens rápidos e teclas novas | **fechado por enquanto em 31/12**: 5 espaços com Kidō incluído, Q esquiva, F bloqueia, X vida, V energia; [detalhes](mais-tecnicas-por-forma-2026-12-30.md). Entra junto com a tela da Zanpakutō (B4), depois das seladas. Os amigos ainda não responderam ao mapa |
| 19 técnicas novas e a árvore de técnicas | **registradas e aprovadas em 31/12**: [mapa da obra](mapa-da-obra-2026-12-31.md) e [árvore](arvore-de-tecnicas-2026-12-31.md). Nada do que existe sai. Entram com a tela da Zanpakutō (B4); cada técnica ainda passa por desenho e aprovação |
| Visuais antigos que valem refazer | [levantamento](levantamento-visual-2026-12-30.md). Recomendação feita: Grand Fisher e Gillian (hoje dividem o modelo), depois Kidō. **Sem resposta do usuário ainda** |
| Som em todo o combate | **mapeado e adiado em 31/12**: 22 das 58 técnicas acertam sem som; [levantamento e plano](sons-2026-12-31.md). Só o Corte do Tendão foi feito |
| Página dos amigos "Novidades do Bleach Mod" | privada; não fala do Gillian nem das seladas novas. Leia a versão atual antes de editar: ele acrescentou coisas |

**Pendências para testar com ele:** placa de vídeo real, Oculus com shader, dois jogadores, som, terreno irregular, a câmera da Senka, a esfera do canhão, a tela de criação.

## 5. Como uma selada é feita
1. **Estudo** pelo `bleach-designer` (modelo Opus): prancha, prévia, ficha e comparação com a obra. Use a ficha da Senbonzakura como molde e o gerador de `tools/sessao/rascunho` (copie para `~/bleach-rascunho/<tema>` e mude `artes.py`; `TEMA=<tema>` escolhe a pasta de saída; `onde.py` usa a placa do Mac sozinho).
2. **Conferir** com os próprios olhos, mostrar ao usuário e esperar.
3. **Base comum pela sessão principal:** regras no servidor, mensagem de rede e classes vazias. Rodar os testes do jogo.
4. **Três fatias em paralelo, cada uma na sua cópia:** arte (Opus), corpo e mãos (Sonnet), testes, textos e ícones (Sonnet). Um arquivo de contrato diz quem mexe em quê.
5. **Juntar, revisar o diff, rodar tudo**, gravar na versão final, comparar antes × desenho × agora, documentar na ficha (seção 11) e só então commit.

O sistema pronto: `client/kido` (`KidoMesh` lê `.kdm`, `KidoMaterial` com o shader `kido_energy`, `SteelArts`/`SteelShow`, `SteelHands`, `SenkaView`), `SteelChoreography`, `SenbonArtService`/`SenbonArtS2C` como modelo de avisos. Geradores das malhas nas pastas `gerador/` de cada ficha.

## 6. Comandos
| Para | Comando |
|---|---|
| Testes do jogo | `tools/sessao/gradle.sh ~/bleach-rascunho/gt.log runGameTestServer` |
| Regressão | `tools/sessao/gradle.sh ~/bleach-rascunho/reg.log regressionTest` |
| Gravar no jogo | `tools/sessao/gravar.sh <casos com caminho inteiro> <saída> [quadros por segundo]` |
| Gravar com o shader do projeto | `SHADER=balanced MEMORIA=4G tools/sessao/gravar.sh ...` (perfis: `ultra`, `light`, `balanced`, `high`) |
| Olhar um vídeo | `tools/sessao/folha.sh <vídeo> <folha.jpg>` |

Desde 31/12 a gravação sai **com o som do jogo**, misturado direto para o arquivo: nada toca na caixa de som, e o volume ou o mudo do Mac não importam. Mouse e teclado não têm efeito na janela enquanto grava. As classes ficam em `mixin/qa` e só essa execução as carrega.

Cada caso é uma linha: `nome zanpakutō forma técnica duração câmera distância opções`. As opções estão comentadas em `client/flow/FluxoQaBootstrap`.

## 7. Instrução
Converse em PT-BR, com frases curtas e sem termos internos. Confirme em poucas linhas que leu, rode os passos da seção 2 e mostre os tempos. Depois, nesta ordem: 1. gravar o vídeo que falta da Nozarashi; 2. a Hyōrinmaru e a Ryūjin seladas, programadas em 31/12: ouvir o teste do usuário; 3. programar a Nozarashi selada, aprovada em 31/12.
