> SUBSTITUÍDO: esta trilha foi consolidada na Frente F. Não encaminhar individualmente; use [prompt-antigravity-f-laboratorio-vfx-e-animacao-2026-11-10.md](prompt-antigravity-f-laboratorio-vfx-e-animacao-2026-11-10.md).`r`n`r`n# Frente D-P2 — avaliar Photon 2 no ambiente oficialmente suportado

Objetivo: aprender o pipeline moderno Photon 2 e verificar quais conceitos/FX reutilizáveis poderiam orientar o projeto Forge 1.20.1. Photon 2 oficial atualmente documenta Minecraft 1.21.1 + NeoForge 21.1+ e LDLib2 compatível. Não é Forge 1.20.1. Não use o port comunitário 1.20.1 como atalho: o fork declara autorização pendente, licença CC BY-NC-SA 4.0 e validação limitada a `compileJava`.

## Limites

Este é laboratório independente, sem mexer no modpack/instância Forge de produção. Só use perfil Photon 2 se já estiver disponível e isolado; se precisar instalação/download, solicite autorização com dependências, espaço, origem e reversão, sem executar. Não porte binário/código/asset ao Bleach-Modpack. Sem copiar demos oficiais em distribuição; verifique licenças para qualquer conteúdo derivado.

## Protocolo experimental

1. Documente versão exata do Minecraft/NeoForge/Java/Photon/LDLib2, JARs e hashes, renderer, GPU, lista de mods, logs e licença. Confirme a abertura do editor `/photon_editor` e salve um projeto mínimo original.
2. Crie efeitos originais equivalentes aos exercícios P1: trail, beam/projétil e transformação; experimente timeline, shader graph, mesh particles e FX packs somente se disponíveis nessa versão. Distinga malha VFX de rig/animação de personagem.
3. Teste reabrir projeto, serializar/exportar FX pack, reiniciar, carregar e disparar por comando/Java conforme API. Registre quais arquivos podem ser portados e quais dependem do runtime Photon 2/NeoForge.
4. Meça baseline vs efeito com a mesma cena, resolução, duração e hardware: FPS médio/p95 frametime, pico/uso de memória e custo sob 1, 10 e 50 emissores. Retenha logs e vídeo contínuo. Reporte limitações de medição.
5. Faça comparação semântica com P1: autoria, facilidade de ajuste, resultado visual, reutilização, import/export e dependências. Não compare desempenho entre máquinas/versões como se fosse benchmark controlado.

## Entrega

Matriz recurso → versão → prova → export → reuso Forge 1.20.1 (sim/não/não provado) → licença → custo. Feche com recomendação clara sobre Photon 2 como laboratório separado e quais aprendizados podem ser recriados com Photon Editor 1.x/GeckoLib sem portar seu runtime. Nada de port/fork/inclusão. Preserve arquivos e pare para revisão.
