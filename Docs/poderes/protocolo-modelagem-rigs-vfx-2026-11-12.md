# Protocolo reutilizável — modelagem, articulação e VFX

12/11/2026. Registro de aprendizado da Ryūjin v19 (`c4196ccb`) e referência para a skill `bleach-model-pipeline`. Procedimento documentado; não cria ferramentas, não executa laboratório e não implica ajuste de pesos do modelo de IA.

## 1. Contrato antes da ferramenta

Registrar aparência aprovada, partes que podem mudar, escala, frente/eixos, pivôs, âncoras, relógio, materiais, áudio, câmera, observadores e interrupções. Separar preferência do usuário de hipótese técnica. Aprovação de um modelo não homologa automaticamente sua cinemática, desempenho, multiplayer ou shaders.

Preservar o baseline com commit, fonte, export, hashes, perfil e evidências. Verificar Git/worktrees e instância do editor antes de mutações. O perfil Codex/8788 é separado do Antigravity/8787; não generalizar autorizações temporárias de interface para sessões futuras.

## 2. Escolher o pipeline por uma prova pequena

| Necessidade | Primeiro caminho a provar | Limite |
|---|---|---|
| Personagem articulado compatível com o runtime existente | Blockbench, rig e export GeckoLib real | Cubos/ossos não garantem a silhueta orgânica desejada |
| Casca orgânica livre | Malha genérica no Blockbench e export nativo consumido pelo renderer | Não presumir suporte a malha livre no construtor padrão GeckoLib instalado |
| Fumaça aderente ao rosto | Material/UV dirigido por máscara e relógio; geometria apenas para volume | Rig ou shaderpack, isoladamente, não fazem uma textura de fumaça fluir |
| Fumaça ao redor do volume | Faixas curvas e plumas no espaço do ator | Não substituir profundidade por cópias integrais da fotografia |

A v19 provou export OBJ nativo + parser/renderer próprio para seis partes de uma caveira. Seu parser aceita nomes específicos e sua pose controla crânio/mandíbula/garganta: **não é um sistema genérico de skinning ou animação de personagens**. Para Benihime, provar separadamente hierarquia, pivôs, normals, playback e adaptação de contatos.

## 3. Fonte editável, export e prova de identidade

1. Produzir referência limpa por ângulo/frame, escala comum e sem enfeites que escondam a forma. Quando couber, parear versão lisa e versão em blocos. São arquivos individuais; não confundir contato de QA com prancha de modelagem.
2. Fazer bloco cinza e revisar frente, ¾ e perfil: cavidades, espessura, silhueta, articulações e alcance. Uma bela textura pode esconder uma superfície quase plana.
3. Preservar a fonte anterior. Trabalhar em variante nomeada; identificar se é estudo, fonte autoral ou recurso usado pelo jogo.
4. Exportar pelo codec real. Verificar o conteúdo, não apenas a extensão. Converter/empacotar deve ter função explícita; não chamar um export sintético de export nativo.
5. Conferir geometria, pivôs, topologia, UVs e textura. A v19 encontrou um metadado UV de 1280 px para PNG de 1254 px; dimensões do projeto, da textura e do domínio UV podem divergir.
6. Usar tolerância numérica explícita ao comparar floats entre ferramentas. Na v19, arredondamento binário em `.39375` criava falsos desencontros; não aumentar tolerância para esconder um erro real de mapeamento.
7. Reabrir e capturar a versão efetivamente exportada. Mudança de fonte invalida a associação das prévias anteriores ao asset novo.

Referências executáveis já existentes, a consultar antes de reutilizar: `tools/models/lab/codex/ryujin_skull_v19/build_source.py`, `package_runtime.py` e `preview_requests.json`. O empacotador confere posições, triângulos e UVs, e compara o OBJ runtime byte a byte. Ele não prova movimento ou qualidade artística.

## 4. Movimento com responsabilidade por canal

- Separar ação principal, correção de contato e movimento secundário. Definir quem escreve cada bone/canal, evitando controladores concorrentes que se sobrescrevem.
- Movimento deve ter preparação, execução, sustentação quando necessária e retorno. O começo/fim e as transições precisam ser observados em reprodução normal, além dos quadros decisivos.
- Mãos/apoios usam âncoras compartilhadas com o alvo. Não corrigir contato escondendo-o com fumaça, câmera ou alongamento dos membros.
- Ruído e vento usam tempo absoluto da apresentação e seed do dono/cena. Não integrar deslocamento por FPS nem depender de ordem de renderização. Testar partial ticks, entrada tardia e reload.
- Fumaça no rosto pede fluxo interno; transladar toda a cabeça, pulsar alpha ou mover só as bordas não cumpre esse requisito.
- Geometria de oclusão e cor animada têm funções distintas. A mordida deve manter a máscara solar coerente quando a fumaça se move; não achatar o disco para disfarçar falha de máscara.

## 5. Teste discriminante e promoção

| Sintoma observado na v19 | Correção/limite aprendido | Prova necessária na transferência |
|---|---|---|
| Dentes extras pareciam blocos em escala de jogo | Reprovados; relevo passou para a face | Modelo cinza e close no cliente, sem promover só pelo editor |
| Garganta parecia um disco escuro | Funil mais afunilado, fundo fechado e densidade crescendo no fundo | Frente, ¾ e perfil; não aceitar só vista frontal |
| Correção de terreno fazia a mandíbula subir ao abrir | Retomado movimento para baixo; interseção espectral com terreno explicitada | Sentido do movimento e terreno verificados; não impor clamp universal |
| Chamas encobriam a mandíbula | Redistribuição em espaço do ator, preservando laterais | Mesmo enquadramento e observador externo |
| Contagem de cartões caiu, mas apareceu malha nova | Medir triângulos e cadência separadamente | Comparação equivalente sem captura; não inferir otimização pela contagem |

Usar um ensaio pequeno para separar causas; só ampliar a bateria após esse gate. Alterações de contato, parser, sincronização ou cleanup precisam de regressões significativas. Não criar testes que apenas repetem nomes/números do código. Sem mudanças produtivas, validar documentos/links; não rodar cliente ou Gradle por rotina.

Após uma correção focal e seu reteste, registrar o resultado. Se ainda depender de decisão artística ou ambiente externo, marcar a pendência específica e não reiniciar toda a matriz sem nova evidência.

## 6. Custo e conclusão honesta

Registrar GPU, resolução, detalhe, mods/packs, captura, número de atores, triângulos, cartões, partículas/luzes e fases medidas. A comparação v19 sem captura, em Intel Iris Xe/1280×720, registrou mediana/p95 de 16,43/25,05 ms contra 11,29/18,64 ms no fallback. É um par de execuções; não prova vantagem geral nem regressão universal.

O contador de polígonos não mede sobreposição transparente. Um cartão enorme com alpha pode custar mais que vários volumes pequenos; a conclusão exige medição. Adicionar geometria, fumaça e amostras de textura exige um orçamento conjunto, com fallback e teste de múltiplos atores quando disponível.

Build/GameTests não homologam pixels. Preview não comprova iluminação Shimmer. Vídeo com quadros repetidos não comprova fluidez. Áudio extraído do motor não comprova escuta; montagem por timestamps tem alinhamento aproximado. Câmera externa no mesmo cliente não comprova dois clientes TCP.

## 7. Transferência futura da skill

**Ordem confirmada em 17/11:** executar essa transferência somente depois de homologar a Ryūjin. A aprovação da ideia de Benihime articulada não inicia sua produção.

Aplicar o protocolo primeiro a uma fatia nova da Benihime: uma mão alcança a cortina, fecha os dedos, sustenta contato e solta. Conferir âncoras, export/playback, UVs, custo e retorno no cliente. Só depois reutilizar o método no corpo completo. O sucesso da Ryūjin não conta como sucesso dessa transferência; não foi feito esse exercício nesta rodada.

## Fontes

- [Retorno humano e diagnóstico v21](ryujin-v21-plano-fumaca-organica-observadores-2026-11-17.md): a v20 animou RGB com cobertura estável e passou pelos gates técnicos, mas o usuário continuou percebendo a casca como estática. Preservação anatômica/mordida e renovação orgânica do contorno são objetivos diferentes; não tratar uma única prova frontal ou uma máscara que apenas move cor como solução de ambos.
- [Fluxo de material e neblina v20](ryujin-v20-rosto-fumaca-neblina-2026-11-17.md): separar consulta animada RGB de cobertura/depth canônica quando o VFX também mascara outro objeto. Fazer prova em ¾: faixas externas estreitas podem parecer aletas soltas, mesmo que a frente esteja correta. Continuidade de vértices e orçamento não provam integração visual.
- [Execução e QA da Ryūjin v19](ryujin-v19-shimmer-volume-fumaca-2026-11-12.md), incluindo erros rejeitados, hashes e limites.
- [Matriz existente da Benihime](../../.agents/skills/bleach-mod-dev/references/matriz-benihime.md).
- [GeckoLib 4: controladores](https://github.com/bernie-g/geckolib/wiki/The-Animation-Controller-%28Geckolib4%29), consultado em 12/11/2026: cada controlador executa uma animação por vez; a ordem de controladores afeta a precedência. Não importar uma API de outra versão sem verificar o build.
