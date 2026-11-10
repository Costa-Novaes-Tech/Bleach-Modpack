#!/usr/bin/env python3
"""
Fase 3 — Triagem Crítica de Ferramentas Open Source (Sem Instalação)
Contém fontes primárias consultadas, datas, licença de código vs licença de assets separadas,
formatos I/O, automação MCP/CLI, compatibilidade concreta e veredito técnico justificado.
"""
import json
import pathlib

WORKSPACE = pathlib.Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack")
ROUND_DIR = WORKSPACE / "Docs/poderes/qa/antigravity/d/rodada-20261109-2018-2318Z"
F3_DIR = ROUND_DIR / "f3_opensource_sources"
F3_DIR.mkdir(parents=True, exist_ok=True)

f3_tools = [
    {
        "id": "tool_01_recorte_and_exporters",
        "name": "Recorte / MCprep / Mineways / MiBlend",
        "purpose": "Extração de blocos e fatias de mundos Minecraft para renderização e composição de cenas 3D no Blender.",
        "concrete_pipeline_compatibility": "Incompatível com o pipeline de entidades GeckoLib e PlayerAnimator. Extrai malhas de mundo e modelos poligonais (.obj/.mtl/.blend) para renderizadores de iluminação global (Cycles/Eevee), sem gerar .geo.json Box-UV ou keyframes de ossos Molang.",
        "formats_input": "Regiões de mundo Minecraft (Anvil .mca / NBT de blocos)",
        "formats_output": ".obj, .mtl, .blend (malhas de cenário estáticas)",
        "mcp_or_cli_automation": "MCprep possui add-on Blender Python (bpy). O repositório 'murilonerdx/scrap-minecraft-to-blender' citado em prompts anteriores NÃO está publicado no perfil público de @murilonerdx no GitHub (consultado em 09/11/2026). Mineways (erich666/Mineways) possui CLI headless limitada para exportação de .obj.",
        "code_license": "GPL-3.0 (MCprep) / BSD 2-Clause (Mineways)",
        "assets_license": "Não se aplica (utilitários de conversão); assets de blocos pertencem aos resource packs carregados pelo usuário.",
        "primary_source_consulted": "https://github.com/murilonerdx (verificado ausente); https://github.com/TheDuckCow/MCprep; https://github.com/erich666/Mineways",
        "consultation_date": "2026-11-09",
        "test_conducted_or_blocker": "Não executado: exige Blender instalado na máquina (o host de trabalho não possui Blender, respeitando a restrição estrita 'sem Blender instalado').",
        "verdict_category": "Rejeitado após prova de escopo",
        "justification": "Requer Blender e seu resultado não atende ao runtime Minecraft Java (GeckoLib/PlayerAnimator)."
    },
    {
        "id": "tool_02_godot_and_godot_mcp",
        "name": "Godot 4 + Godot MCP (zeegzoog/godot-mcp / godot-dev-bridge)",
        "purpose": "Motor de jogo completo (2D/3D) com servidor MCP em Rust que conecta LLMs ao editor Godot via WebSocket para inspeção de cena, nós, animações e pré-visualização.",
        "concrete_pipeline_compatibility": "Redundante e divergente. O Godot opera sob semântica de nós genéricos (Node3D, AnimationPlayer, Skeleton3D) com interpolação de Quaternions e malhas trianguladas contínuas. Não possui suporte nativo à semântica Bedrock Box-UV nem à camada de rede e sincronização de ticks do Minecraft Forge 1.20.1.",
        "formats_input": ".gltf, .glb, .blend, .fbx, cenas .tscn",
        "formats_output": ".tscn, .res, .gltf/.glb export",
        "mcp_or_cli_automation": "Alta. Servidor MCP nativo em Rust (zeegzoog/godot-mcp) via WebSocket (porta padrão 9333) e CLI headless (--headless).",
        "code_license": "MIT (Godot Engine) / MIT (zeegzoog/godot-mcp)",
        "assets_license": "MIT (exemplos do repositório)",
        "primary_source_consulted": "https://github.com/zeegzoog/godot-mcp (consultado e verificado repositório ativo e documentação de 34+ ferramentas)",
        "consultation_date": "2026-11-09",
        "test_conducted_or_blocker": "Não testado em runtime local: introduziria um motor de jogo completo concorrente no fluxo quando já possuímos a ponte direta Blockbench 5.2.2 MCP + Forge 1.20.1 GameTestServer.",
        "verdict_category": "Descartado por redundância",
        "justification": "Excelente servidor MCP, mas resolve um problema que já temos resolvido com menor atrito no Blockbench MCP e na Arena Forge."
    },
    {
        "id": "tool_03_ekza_studio",
        "name": "Ekza Studio (ekza-space/ekza-studio)",
        "purpose": "Ambiente web 3D (Three.js / React Three Fiber) para modelagem, auto-rigging e animação de avatares VRM/VRMA voltado a ecossistemas Web3 e Bevy (ekza-bevy-sdk).",
        "concrete_pipeline_compatibility": "Não atende ao pipeline atual. Opera estritamente com avatares VRM baseados em malha orgânica contínua com interpolação de pesos por vértice (vertex skinning suave com 4 ossos por vértice). GeckoLib e PlayerAnimator exigem cubos rígidos onde 100% dos vértices de cada cubo pertencem rigidamente a um único osso.",
        "formats_input": ".vrm, .glb",
        "formats_output": ".vrm, .vrma, .glb",
        "mcp_or_cli_automation": "Nenhuma. Aplicação web gráfica interativa; não expõe protocolo MCP nem CLI para automação de agentes.",
        "code_license": "MIT (código da aplicação ekza-studio)",
        "assets_license": "MIT (modelos e shaders internos do Wotori Studio)",
        "primary_source_consulted": "https://github.com/ekza-space/ekza-studio (licença MIT e arquitetura Three.js confirmadas)",
        "consultation_date": "2026-11-09",
        "test_conducted_or_blocker": "Rejeitado estaticamente: incompatibilidade arquitetural incontornável entre vertex weights suaves (VRM) e hierarquia de cubos rígidos (Bedrock/GeckoLib).",
        "verdict_category": "Não atende ao pipeline atual",
        "justification": "Estrutura geométrica VRM é incompatível com o formato geométrico de cubos Box-UV do GeckoLib."
    },
    {
        "id": "tool_04_dust3d",
        "name": "Dust3D (huxingyi/dust3d)",
        "purpose": "Modelador 3D desktop rápido para prototipagem de personagens orgânicos baseado em nós/esqueleto com 'sketch-to-mesh' e auto-rigging automático.",
        "concrete_pipeline_compatibility": "Não atende ao pipeline atual. O gerador implícito gera malhas de subdivisão trianguladas/catmull-clark orgânicas. O Minecraft Java/GeckoLib opera exclusivamente com cubos ortogonais paralelepipédicos orientados em eixos com texturização Box-UV.",
        "formats_input": "Esqueleto e nós Dust3D (.ds3)",
        "formats_output": ".glb, .fbx, .obj",
        "mcp_or_cli_automation": "Nenhuma. GUI desktop em C++/Qt sem interface MCP.",
        "code_license": "MIT (código Dust3D)",
        "assets_license": "MIT (recursos e ícones do projeto)",
        "primary_source_consulted": "https://github.com/huxingyi/dust3d (código C++ e licença MIT verificados)",
        "consultation_date": "2026-11-09",
        "test_conducted_or_blocker": "Rejeitado estaticamente: malhas subdivididas orgânicas violam a especificação de caixas de colisão e cubos Box-UV do GeckoLib.",
        "verdict_category": "Não atende ao pipeline atual",
        "justification": "Produz malhas trianguladas orgânicas em vez de cubos ortogonais."
    },
    {
        "id": "tool_05_epic_fight",
        "name": "Epic Fight Mod (Yesssssman/epicfightmod)",
        "purpose": "Mod de combate em terceira pessoa para Minecraft que substitui o sistema de combate vanilla e o renderizador de jogador por animações baseadas em armatures customizadas.",
        "concrete_pipeline_compatibility": "Incompatível e conflitante. Substitui invasivamente o PlayerRenderer e o pipeline de combate vanilla/BetterCombat por um sistema proprietário incompatível com as camadas do PlayerAnimator. Formatos de modelos e animações usam exportadores Blender específicos do autor.",
        "formats_input": "Modelos proprietários .efm e animações em formato de armature customizada do mod",
        "formats_output": "Runtime interno Epic Fight",
        "mcp_or_cli_automation": "Nenhuma automação MCP.",
        "code_license": "GPL-3.0 (Código fonte em src/main/java)",
        "assets_license": "All Rights Reserved (Proprietário estrito — todos os arquivos em src/main/resources/assets: modelos, texturas, animações, shaders e sons são proprietários do autor)",
        "primary_source_consulted": "https://github.com/Yesssssman/epicfightmod (README, licença GPL-3.0 do repositório e cláusula All Rights Reserved dos assets confirmadas)",
        "consultation_date": "2026-11-09",
        "test_conducted_or_blocker": "Rejeitado para inclusão: licença de código GPL-3.0 copyleft viral impede fusão com código permissivo ou módulos fechados, e licença proprietária dos assets proíbe redistribuição. Aproveitados exclusivamente princípios conceituais de leitura de pose, telegraphing e janelas ativas.",
        "verdict_category": "Rejeitado após prova de licença",
        "justification": "Impedimento jurídico (GPL-3.0 + Assets All Rights Reserved) e conflito técnico direto com PlayerAnimator e BetterCombat."
    },
    {
        "id": "tool_06_geckolib_and_playeranimator",
        "name": "GeckoLib 4 + PlayerAnimator + Blockbench MCP (Stack Nativo)",
        "purpose": "Pipeline nativo do Bleach-Modpack: animação de entidades, chefes, armas e projéteis (GeckoLib 4.8.3) e animações parciais de jogador em camadas (PlayerAnimator 1.0.2-rc1).",
        "concrete_pipeline_compatibility": "100% Compatível e em produção no projeto. Ambos os frameworks já estão integrados nas dependências do build.gradle e homologados em 296 GameTests do Forge 47.4.10.",
        "formats_input": ".bbmodel (Blockbench 5.2.2 Desktop via MCP)",
        "formats_output": ".geo.json (GeckoLib Geometry 1.12.0), .animation.json (GeckoLib Animation 1.8.0), .player_animation.json (PlayerAnimator 1.0)",
        "mcp_or_cli_automation": "Alta. Blockbench 5.2.2 conectado via bleach-blockbench MCP (38 ferramentas disponíveis) + bleach-design-runtime MCP (v0.2 estendido com allowlist de worktree) + Gradle CLI headless.",
        "code_license": "MIT (GeckoLib: Bernie-G/geckolib) / MIT (PlayerAnimator: KosmX/minecraftPlayerAnimator)",
        "assets_license": "MIT / Autoria própria do Bleach Modpack",
        "primary_source_consulted": "https://github.com/bernie-g/geckolib (MIT); https://github.com/KosmX/minecraftPlayerAnimator (MIT)",
        "consultation_date": "2026-11-09",
        "test_conducted_or_blocker": "Testado e aprovado com sucesso: 5 modelos criados e inspecionados no Blockbench MCP com zero erros de rig/linter, 75 capturas reais arquivadas, e 296 GameTests aprovadas no Forge GameTestServer.",
        "verdict_category": "Candidato para piloto (Recomendação Única)",
        "justification": "Permissivo (MIT), 100% nativo no Forge 1.20.1, suporta camadas de animação de jogador e já possui automação MCP funcional."
    }
]

out_p = F3_DIR / "f3_opensource_evaluation_matrix.json"
out_p.write_text(json.dumps(f3_tools, indent=2, ensure_ascii=False), encoding="utf-8")
print(f"Fase 3 evaluation matrix generated at: {out_p}")
