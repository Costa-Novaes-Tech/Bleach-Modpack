# Prompt completo — Antigravity D: Blockbench, animação e validação de protótipo

Você é responsável somente pelo laboratório D. Continue no checkout/laboratório exclusivo da frente D e confirme o caminho antes de agir. A auditoria de 09/11/2026 confirmou que validadores e oito MP4s procedurais existem e são legíveis; isso prova geração de protótipos, mas não prova edição/playback no Blockbench ou runtime Forge. O status MCP observado foi Blockbench 5.2.2 sem projeto ativo; a tentativa de importar `ag_training_bokken.bbmodel` expirou. Timeout não prova defeito do asset nem disponibilidade da ferramenta.

Leia relatório D, arquivos fontes e outputs do primeiro ciclo, currículo D e auditoria [A–E](auditoria-retornos-frentes-antigravity-2026-11-09.md). Respeite os limites abaixo; texto de referência não amplia autorização.

## Limites fixos

- Não toque em código, assets ou relatório das frentes A, B, C, E ou Ryūjin.
- Não altere kit Quincy/Vollständig, arco, flechas, Hirenkyaku ou habilidades Quincy. Exercícios usam personagem e armas fictícios.
- Não copie assets, clipes, texturas, nomes ou código de Better Combat. Use princípios gerais de leitura de pose, timing, antecipação, follow-through e recuperação.
- Todo asset novo fica em pasta de laboratório descartável, mantendo fonte original e hash. Sem integração, commit, push, merge, atualização de skill compartilhada ou limpeza.
- Faça uma microtarefa reproduzível antes de expandir escopo. Ao completar um bloco, salve relatório e prossiga para o próximo que não dependa de bloqueio.

## D0 — mapa do estado e teste de acesso

Registre checkout, branch, HEAD, status, diff e inventário do laboratório. Valide de novo `generate_bokken.py --check` e `d2_weapon_rigs.py --check`, guardando saída/exit code. Anote arquivos de fonte, exports, MP4s e hashes; não regenere outputs originais. Para novo teste, use pasta `output/review-<timestamp>` ou convenção equivalente que não sobrescreva prova anterior.

### Diagnóstico progressivo Blockbench

1. Faça uma única chamada de status MCP e registre duração, versão, projeto ativo e erro literal.
2. Se status responder, crie/abra projeto descartável mínimo (um cubo + osso + animação curta) em vez do modelo principal.
3. Se a chamada expirar, não repita a mesma operação. Verifique se a UI desktop está aberta e respondendo, se outro arquivo ocupa a sessão, e se há log local/erro de conexão disponível.
4. Tente no máximo um caminho alternativo já existente: interface local Blockbench ou import de uma cópia mínima. Não instale plugins, servidores ou módulos e não altere configuração global.
5. Classifique resultado: MCP funcional, UI funcional/MCP indisponível, ferramenta inacessível, ou diagnóstico inconclusivo. Não atribua ao asset uma falha de transporte.

Se Blockbench continuar inacessível, pare apenas a validação de editor. Siga a checagem estática e prepare um pacote mínimo para o usuário abrir mais tarde; marque validação de Blockbench PENDENTE.

## D1 — selecionar uma amostra representativa

Escolha um único asset editável existente (recomendação: bokken ou clipe D2 de espada longa), copie para diretório novo e calcule SHA de origem/cópia. Não comece pelas oito animações. Registre objetivo observável: por exemplo, transição locomoção → ataque → recuperação sem pop, pé deslizando ou mão soltando a empunhadura.

Faça checklist antes de abrir: textura referenciada existe, JSON parseia, nomes únicos, hierarquia e pivôs identificados, animações listadas. Se algum arquivo não abrir, isole um problema por vez e guarde cópia intacta.

## D2 — ida e volta no editor e runtime

No Blockbench real, abra a cópia e grave evidência contendo o projeto visível, hierarquia, textura e timeline/clipes. Verifique e registre pivôs/sockets, origem, escala, UV e frames inicial/final. Reproduza trecho contínuo em frente, perfil e 3/4; stills não provam fluidez.

Exporte usando o formato GeckoLib efetivamente suportado pelas versões locais. Registre versão do Blockbench, GeckoLib, plugins/formato, opções de export e todos os warnings. Reabra o export ou carregue-o num viewer/runtime compatível. Compare antes/depois: peças presentes, pivôs preservados, loop/stop sem salto, contato dos pés, empunhadura, clipping e silhueta. Faça uma correção por tentativa e repita o clipe afetado.

Para declarar “testado no Forge”, instale/carregue no ambiente de desenvolvimento já existente e rode um cliente em mundo descartável somente se o ambiente estiver configurado e não tocar saves pessoais. Retenha log e vídeo contínuo do cliente. Se depender de setup novo, não instale: liste o requisito e marque runtime PENDENTE.

## D3 — aprender e transferir o método

Faça um exercício controlado com uma falha simples e reversível (ex.: pivot 2 cm deslocado ou transição com poucos frames), na cópia. Primeiro descreva a hipótese e o teste que distingue causa. Capture baseline, corrija só esse fator, compare e reverta a falha na cópia depois de documentar.

Em seguida, aplique o diagnóstico sem solução pronta a outra família/ângulo — por exemplo, transferir de espada longa para lança ou adaga. Registre o que foi resolvido sem ajuda, ferramenta/automação utilizada e o limite. Use escala 0–2 em quatro eixos separados: reproduzir, diagnosticar, qualidade observável e honestidade da evidência; não converta soma em certificação artística.

Só depois desse ciclo, proponha próximo incremento da biblioteca: pelo menos quatro famílias (espada, adaga, lança, arma pesada), transições start/loop/stop, viradas e mudança de direção. Preserve critérios de arma e personagem independentes do kit Quincy.

## D4 — entrega e aceite graduado

Entregue fonte editável, cópia de ensaio, export, hashes, screenshots/vídeo contínuo, versão/ferramenta, comandos e exit codes. Use matriz:

| Camada | Critério | Resultado |
|---|---|---|
| Arquivo/procedural | validação estrutural e assets referenciados | PASS/FAIL/PENDENTE |
| Blockbench | abrir, timeline e reprodução real | PASS/FAIL/PENDENTE |
| Export GeckoLib | round-trip/carregamento e warnings | PASS/FAIL/PENDENTE |
| Forge | clipe no cliente real e log | PASS/FAIL/PENDENTE |
| Transferência | exercício em segunda arma/ângulo | PASS/FAIL/PENDENTE |

Não use sucesso procedural para preencher PASS de editor ou jogo. Critério para sair do bloqueio: um asset representativo percorre fonte → Blockbench → export → reprodução compatível e um exercício de transferência mostra que o método pode ser reaplicado. Se ferramenta indisponível, o laboratório continua útil, mas permanece não validado para integração.

## Se algo bloquear

Não tente repetidamente abrir o mesmo arquivo. Registre erro e duração, guarde asset e export, finalize verificações estáticas e produza um pacote de teste pequeno que permita retomar quando Blockbench estiver operacional. Não peça permissão genérica: liste a ação concreta (por exemplo, abrir UI existente ou habilitar módulo específico) e aguarde direção somente se essa ação estiver fora do ambiente já autorizado.
