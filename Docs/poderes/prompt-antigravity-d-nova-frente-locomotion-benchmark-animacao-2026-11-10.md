> SUBSTITUÍDO: esta trilha foi consolidada na Frente F. Não encaminhar individualmente; use [prompt-antigravity-f-laboratorio-vfx-e-animacao-2026-11-10.md](prompt-antigravity-f-laboratorio-vfx-e-animacao-2026-11-10.md).`r`n`r`n# Frente D-L — Locomotion como referência de movimento e protocolo de benchmark

Objetivo: estudar arquitetura e critérios de fluidez que ajudem o treinamento D em animação de personagem. O release `v0.1.12-playtesting` descreve estados/animações first-person para mão vazia, ferramentas, espada/machado, corrida, salto/queda e transições suavizadas. É um playtest de MC 1.21.11 Fabric/NeoForge, com bugs conhecidos. O README diz que não planeja backport 1.20/1.21.1, a API não está pronta, e o projeto é All Rights Reserved; redistribuição/empacotamento requer autorização escrita.

## Limites

Não instalar/redistribuir JAR, não integrar no Bleach-Modpack, não portar código, não copiar clipes/rigs/poses específicas. A autorização cobre pesquisa e criação de exercícios originais, não sublicenciamento. Use página do projeto/release e, se o binário de playtest não estiver licitamente disponível para uso privado, apenas documente sem baixá-lo. Não alterar kit Quincy.

## Exercício original inspirado em princípios gerais

1. Extraia da documentação/release uma lista de estados e transições, sem copiar conteúdo criativo: idle, walk, run/sprint, start/stop, jump, fall, land, mineração/uso de ferramenta, ataque e recuperação. Registre que primeira pessoa está mais madura que terceira pessoa/entidades e que existem limitações de compatibilidade.
2. Construa no Blockbench/GeckoLib do laboratório D um personagem original humanoide e três armas próprias (espada, lança, arma pesada). Faça clipes start/loop/stop e transições em primeira/terceira pessoa quando o pipeline permitir. Locomotion não é runtime alvo nem API para Bleach.
3. Meça defeitos: foot sliding, root drift, overshoot, pop entre estados, mão fora do grip, clipping, repetição robótica e latência visual. Capture frente/perfil/3⁄4 com câmera, velocidade, tempo e mundo fixos.
4. Use tabela de transições; teste ida e volta e interrupções: idle→run→stop; run→jump→fall→land; ataque→impact→recovery; troca arma/direção durante transição. Corrija uma variável por vez e repita baseline.
5. Se uma release puder ser executada legalmente em ambiente já disponível e isolado, faça apenas comparação visual das categorias publicadas; registre versão/loader, incompatibilidades e não exporte assets. Se não, não simule benchmark: baseie-se em release notes e chame comparação de análise documental.

## Aceite e retorno

Entregue mapa de estados/transições, critérios mensuráveis, assets originais editáveis, capturas contínuas/logs, quadro baseline→correção, limitações por câmera/arma e método de reaplicação. Separe análise documental de execução real. Informe habilidades novas de diagnóstico do Antigravity com evidência e tarefa de transferência. Nenhuma integração, cópia de assets, commit ou limpeza.
