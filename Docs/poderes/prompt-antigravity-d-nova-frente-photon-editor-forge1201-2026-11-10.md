> SUBSTITUÍDO: esta trilha foi consolidada na Frente F. Não encaminhar individualmente; use [prompt-antigravity-f-laboratorio-vfx-e-animacao-2026-11-10.md](prompt-antigravity-f-laboratorio-vfx-e-animacao-2026-11-10.md).`r`n`r`n# Frente D-P1 — piloto de autoria com Photon Editor oficial (Forge 1.20.1)

Objetivo: treinar Antigravity em autoria, depuração, organização e reutilização de efeitos, reduzindo a necessidade de escrever sistemas de partículas do zero. O CurseForge lista o release oficial `Photon Editor 1.20.1-1.1.17-forge` como Release, 21/01/2026, sem dependências declaradas. É Photon 1.x; não assuma que projetos/formato sejam compatíveis com Photon 2. O conteúdo de marketplace Bedrock mostrado nas imagens não entra neste piloto.

## Isolamento e autorização

Use perfil/instância Forge 1.20.1 de laboratório separado do modpack e cópia descartável de mundo. Primeiro inventarie se a instância já existe. Se não existir ou exigir instalação/download/configuração externa, pare com plano exato e aguarde autorização; não altere `mods/` de produção, saves pessoais, launcher global ou credenciais. Não mexa em A/B/C/E nem em Quincy.

## Exercício e testes

1. Registre versão/hash do JAR, origem oficial, licença do mod e avisos de uso/exportação; Minecraft/Forge/Java, lista de mods, GPU/renderer, resolução, branch/estado do lab e backup. Leia a documentação do editor antes de criar conteúdo.
2. Crie no editor três efeitos originais descartáveis: rastro curto de espada fictícia, impacto de projétil e aura de transformação fictícia. Use parâmetros editáveis, cores/acabamento próprios e preview por timeline. Nomeie/pacoteie fontes e exports com IDs claros.
3. Teste salvar, fechar/reabrir editor, reiniciar jogo, carregar efeito por comando/API conforme documentação, repetir disparo, cancelar e visualizar a distância. Verifique logs de parsing, ausência de crash e se export é realmente asset reutilizável (arquivo, formato, dependência/runtime).
4. Faça captura contínua baseline/efeito e toggle ON/OFF. Registre FPS/frametime e memória em cena, duração e repetição constantes; não prometa economia sem comparar tempo/código realmente poupado. Se possível teste cliente e servidor local/co-op, separando execução de efeito e autoridade do dano.
5. Teste resolução/visibilidade, sobreposição de múltiplos efeitos, partículas em entidade/mundo e falha de arquivo ausente. Não integrar ao mod Bleach nesta fase.

## Aceite e entrega

Relatório com ambiente, hashes, passos reprodutíveis, arquivos editáveis/exportados, prova de reabertura/reload, logs, capturas, FPS/frametime, licenças e limites. Marque PASS apenas operações vistas no Forge 1.20.1 real. Termine com recomendação: manter como ferramenta local de treino, propor dependência opcional, ou descartar. Qualquer integração de assets/JAR exige revisão separada. Sem commit/merge/push/limpeza.
