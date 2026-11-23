# MineMap.AI no Antigravity — 23/11/2026

## Configuração verificada

- Configuração global do Antigravity: `C:/Users/joaop/.gemini/config/mcp_config.json` (`minemap-stdio`). Backup anterior: `mcp_config.json.pre-minemap-2026-11-23.bak` na mesma pasta.
- Configuração do projeto: `.agents/mcp_config.json`.
- Executável: `C:/Users/joaop/AppData/Local/Programs/MineMap.AI/MineMap.AI.exe`, com `ELECTRON_RUN_AS_NODE=1` e `resources/mcp/bin/mcp-main.js --project C:/Users/joaop/AppData/Roaming/MineMap.AI/projetos/Clair-Modelo`.
- Smoke test: `python tools/antigravity/check_minemap_mcp.py` → servidor `minemap` 1.3.1, 30 ferramentas; `project_info`, `spec_get`, `render_view` e `render_compare` presentes. Reinicie/recarregue os MCPs do Antigravity para que a sessão aberta atualize o catálogo.

## Uso

1. No Antigravity, chame `project_info` para confirmar o projeto aberto e `spec_get` para inspecionar sua spec. Use `examples_list`, `component_catalog`, `palette_list` e `registry_search` para explorar opções; altere a spec somente por `spec_patch`.
2. Chame `compile`, `validate`, `world_stats`, `world_get_block` e `world_trace` para conferir a construção. `render_view` produz PNG da construção em vistas isométricas, planta e fachadas. `render_compare` compara essa renderização a uma imagem PNG de referência na pasta `references/` do projeto MineMap.
3. Para obter uma referência **do jogo real**, abra o cliente Forge no perfil isolado desejado, acione a cena de Ryūjin ou Benihime e capture com F2 ou com os scripts de captura QA existentes em `tools/visual_lab/`. Guarde capturas base e Photon/shader em pastas separadas, anotando JAR/commit, mundo, posição, câmera, tick, clima, horário, resolução e perfil gráfico. Copie uma PNG pertinente para `C:/Users/joaop/AppData/Roaming/MineMap.AI/projetos/Clair-Modelo/references/` antes de chamar `render_compare` pelo nome do arquivo.

## Limite da integração

As 30 ferramentas do MineMap.AI **não incluem captura do framebuffer do Minecraft** nem comparação A/B de shaders ou iluminação das transformações. `render_compare` confronta a referência com uma **construção renderizada pelo MineMap**, não compara duas capturas de jogo. Para Ryūjin e Benihime, a comparação base × Photon deve usar capturas reais equivalentes e os scripts/relatórios de QA visual do mod. O MCP está operacional como ferramenta de construção e referência arquitetônica; captura automática dentro do jogo e comparação de shader pela API MineMap permanecem pendentes de uma ponte específica.
