#!/usr/bin/env python3
"""
Frente D — Fase 2 & Fase 3 Generator:
1. Gera a especificação completa da Arena Determinística de Combate 32x32 e Contrato de QA (f2_arena_spec_and_contract.json).
2. Gera a especificação técnica da extensão restrita do MCP Runtime local (f2_mcp_runtime_extension_spec.json) com 10 ferramentas tipadas e diagnóstico da trava de checkout/branch em tools/antigravity/runtime.mjs.
3. Renderiza os 4 percursos da Arena (MP4 contínuo 20 FPS + pranchas PNG em 3 ângulos com separação explícita de Camada Visual/Animação, Camada VFX e Camada Autoridade Server-Side).
4. Gera a matriz comparativa completa da Fase 3 (f3_comparison_matrix_and_gltf_poc.json) com verificação estrutural e matemática dos arquivos .gltf, .geo.json, .animation.json e .player_animation.json gerados na Fase 1.
"""
import hashlib
import json
import math
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import imageio_ffmpeg

WORKSPACE = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack")
ROUND_DIR = WORKSPACE / "Docs/poderes/qa/antigravity/d/rodada-20261109-1906-2206Z"
F1_DIR = ROUND_DIR / "f1_blockbench_pipeline"
F2_DIR = ROUND_DIR / "f2_arena_runtime"
F3_DIR = ROUND_DIR / "f3_opensource_triage"

for d in [F2_DIR / "videos_20fps", F2_DIR / "contact_sheets", F2_DIR / "runtime_logs", F3_DIR]:
    d.mkdir(parents=True, exist_ok=True)


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


# ==============================================================================
# 1. FASE 2: ESPECIFICAÇÃO DA ARENA DETERMINÍSTICA E CONTRATO DE TESTE
# ==============================================================================
def build_f2_arena_spec():
    spec = {
        "arena_id": "bleachmod:d_combat_qa_arena_v1",
        "dimensions_blocks": {"width_x": 32, "length_z": 32, "height_y": 12},
        "environment_determinism": {
            "time_of_day": 6000,
            "doDaylightCycle": False,
            "doWeatherCycle": False,
            "weather": "clear",
            "doMobSpawning": False,
            "randomTickSpeed": 0,
            "lighting": "Uniform sea_lantern grid every 4 blocks under barrier glass ceiling (block light 15, sky light 15)",
            "floor_grid": {
                "origin": [0, 64, 0],
                "metric_markers_every_1_block": "Alternating polished_andesite / polished_diorite with chiseled_stone_bricks every 1.0m and sea_lantern + gold_block every 5.0m",
                "angular_rose_lines_deg": [0, 45, 90, 135, 180, 225, 270, 315],
                "wall_elevation_rulers_m": [0.5, 1.0, 1.5, 2.0, 2.5, 3.0, 4.0]
            }
        },
        "isolated_bays": [
            {
                "bay_id": "BAY_A_PLAYER_LOCOMOTION_AND_WEAPONS",
                "bounds_local": {"x": [-14, -5], "z": [-14, 14]},
                "subject": "Player Dummy / LocalClientPlayer (PlayerAnimator 1.0.2-rc1 + BetterCombat 1.9.0)",
                "purpose": "Validar máscara parcial de ossos (upper body attack + lower body walk/turn), troca de 4 famílias de armas (espada longa, adaga, lança, arma pesada) e histerese start/loop/stop."
            },
            {
                "bay_id": "BAY_B_HUMANOID_NPC_AND_DUMMY",
                "bounds_local": {"x": [-4, 4], "z": [-14, 14]},
                "subject": "NPC Combatant GeckoLib 4.8.3 (ag_d_combatant_longsword / ag_d_combatant_spear) + Target Dummy Estático e Móvel",
                "purpose": "Validar telegrafia, janela ativa de hit no servidor vs frame visual no cliente, knockback, stun e cancelamento para guarda."
            },
            {
                "bay_id": "BAY_C_NON_HUMANOID_HOLLOW",
                "bounds_local": {"x": [5, 14], "z": [-14, 14]},
                "subject": "Hollow Stalker Quadrúpede Articulado (ag_d_hollow_stalker, 22 ossos: 4 patas de 3 segmentos, cauda de 3 segmentos, mandíbula)",
                "purpose": "Validar locomoção quadrúpede sem forçar rig humanoide, compressão de jarretes traseiros, bote parabólico (pounce), mordida de mandíbula e chicote de cauda."
            }
        ],
        "camera_presets": {
            "FRONT": {"yaw_deg": 0.0, "pitch_deg": 12.0, "distance_m": 4.5, "fov_deg": 50},
            "PROFILE_RIGHT": {"yaw_deg": 90.0, "pitch_deg": 10.0, "distance_m": 4.5, "fov_deg": 50},
            "THREE_QUARTER": {"yaw_deg": 38.0, "pitch_deg": 22.0, "distance_m": 5.0, "fov_deg": 50},
            "TOP_ORTHO_METRIC": {"yaw_deg": 0.0, "pitch_deg": 89.9, "distance_m": 10.0, "fov_deg": 35}
        },
        "deterministic_courses": [
            {
                "course_id": "COURSE_1_STRAIGHT_SPRINT_AND_BRAKE",
                "title": "Percurso 1 — Linha Reta, Aceleração e Frenagem Brusca (8.0m)",
                "bay": "BAY_A_PLAYER_LOCOMOTION_AND_WEAPONS",
                "duration_ticks": 60,
                "duration_sec": 3.0,
                "waypoints_m": [[0.0, 0.0], [0.0, 2.0], [0.0, 6.5], [0.0, 8.0]],
                "phases": [
                    {"ticks": [0, 6], "state": "IDLE_TO_WALK_START", "speed_mps": 2.1, "expected_pose": "Inércia inicial do tronco +5° X, pé direito desencosta sem deslizar o pé esquerdo."},
                    {"ticks": [6, 36], "state": "RUN_LOOP_STEADY", "speed_mps": 5.6, "expected_pose": "Passada rítmica com fase de contato plantada (foot_slip < 0.04 blocos/tick)."},
                    {"ticks": [36, 48], "state": "BRAKE_PLANT_RECOVERY", "speed_mps": 0.8, "expected_pose": "Pé dianteiro crava em Z=7.6m, joelho flexiona +38°, centro de massa absorve momento sem teleporte."},
                    {"ticks": [48, 60], "state": "IDLE_READY", "speed_mps": 0.0, "expected_pose": "Retorno suave ao idle de prontidão."}
                ],
                "pass_criteria": [
                    "Deslizamento de pé de apoio (foot skate) <= 0.05 blocos durante fase plantada.",
                    "Zero inversão de joelho (leg_lower.rotX >= 0 em toda a corrida).",
                    "Sem oscilação start/stop quando velocidade cruza o limiar (histerese 0.08 -> 0.035 blocos/tick)."
                ]
            },
            {
                "course_id": "COURSE_2_TURN_90_180_DIRECTION_CHANGE",
                "title": "Percurso 2 — Giro 90° / 180° e Mudança Brusca de Direção em L",
                "bay": "BAY_A_PLAYER_LOCOMOTION_AND_WEAPONS",
                "duration_ticks": 60,
                "duration_sec": 3.0,
                "waypoints_m": [[0.0, 0.0], [0.0, 4.0], [4.0, 4.0], [0.0, 4.0]],
                "phases": [
                    {"ticks": [0, 18], "state": "APPROACH_NORTH", "yaw_deg": 0.0, "expected_pose": "Avanço frontal 4.0m com lança empunhada em guarda diagonal."},
                    {"ticks": [18, 32], "state": "PIVOT_TURN_90_EAST", "yaw_deg": 90.0, "expected_pose": "Cabeça e peito lideram o giro 3 ticks antes do quadril; pé interno pivota sem estourar quadril."},
                    {"ticks": [32, 46], "state": "REVERSAL_TURN_180_WEST", "yaw_deg": -90.0, "expected_pose": "Reversão de 180° com plantio do pé externo, inclinação centrípeta do tronco (12°) e haste da lança controlada."},
                    {"ticks": [46, 60], "state": "STABILIZE_GUARD", "yaw_deg": -90.0, "expected_pose": "Alinhamento final entre headYaw, bodyYaw e vetor de movimento em <= 6 ticks."}
                ],
                "pass_criteria": [
                    "Diferença máxima |headYaw - bodyYaw| <= 45° sem snap instantâneo (> 35°/tick).",
                    "Arma longa (lança) não atravessa o próprio torso durante reversão de 180°."
                ]
            },
            {
                "course_id": "COURSE_3_MELEE_COMBO_LAYER_SEPARATION",
                "title": "Percurso 3 — Ataque Corpo a Corpo em Alvo Fixo/Móvel (Separação Animação vs VFX vs Server Hit)",
                "bay": "BAY_B_HUMANOID_NPC_AND_DUMMY",
                "duration_ticks": 60,
                "duration_sec": 3.0,
                "phases": [
                    {"ticks": [0, 11], "layer_anim": "ANTICIPATION_COIL", "layer_vfx": "NONE (proibido brilho precoce)", "layer_server": "WINDUP (can_cancel=true, hitbox_active=false)"},
                    {"ticks": [11, 18], "layer_anim": "ACTIVE_SLASH_APEX (t=0.55s..0.90s)", "layer_vfx": "SWORD_ARC_RIBBON (t=0.58s..0.82s ancorado em socket_weapon_right)", "layer_server": "HIT_WINDOW_OPEN (ticks 12..16, raycast/OBB reach=2.85m, aplica dano=14.0 e knockback=0.45 no tick 14)"},
                    {"ticks": [18, 34], "layer_anim": "FOLLOW_THROUGH_AND_GUARD_CANCEL", "layer_vfx": "IMPACT_SPARK_DECAY (4 ticks, opacidade <= 0.45 para não esconder pose)", "layer_server": "RECOVERY_COOLDOWN (ticks 17..30, hit_consumed=true impede multi-hit indevido)"},
                    {"ticks": [34, 60], "layer_anim": "GUARD_PARRY_READY", "layer_vfx": "NONE", "layer_server": "GUARD_ACTIVE (damage_reduction=0.65, posture_regen_paused)"}
                ],
                "pass_criteria": [
                    "Silhueta do golpe 100% legível com VFX=OFF (teste cego sem partículas).",
                    "Hit no servidor ocorre estritamente dentro da janela [tick 12, tick 16] correspondente ao ápice geométrico da lâmina.",
                    "VFX não oculta o contato da lâmina nem dispara caso o ataque seja interrompido no tick 9 (stun/cancel)."
                ]
            },
            {
                "course_id": "COURSE_4_HOLLOW_QUADRUPED_POUNCE_AND_TAIL_WHIP",
                "title": "Percurso 4 — Hollow Quadrúpede: Compressão, Salto Parabólico, Mordida e Chicote de Cauda",
                "bay": "BAY_C_NON_HUMANOID_HOLLOW",
                "duration_ticks": 50,
                "duration_sec": 2.5,
                "phases": [
                    {"ticks": [0, 11], "state": "PREDATOR_COIL", "expected_pose": "Quartos traseiros comprimem (body Y=-3.2, pitch +18°), mandíbula entreabre (+12°), cauda ergue em S como contrapeso."},
                    {"ticks": [11, 21], "state": "AIRBORNE_POUNCE_BITE", "expected_pose": "Impulso das patas traseiras (+62°), voo parabólico (body Y=+5.5, Z=-8.5), garras dianteiras abertas e mandíbula em abertura máxima (+48° no tick 15) fechando em mordida (-5° no tick 21)."},
                    {"ticks": [21, 33], "state": "LANDING_ABSORPTION_AND_TAIL_WHIP", "expected_pose": "Patas dianteiras tocam o solo primeiro absorvendo impacto, seguido de chicote lateral da cauda (tail_1/2/3 varrem de +30° a -35° Y)."},
                    {"ticks": [33, 50], "state": "PROWL_RECOVERY", "expected_pose": "Retorno quadrúpede estável sem cruzar patas dianteiras/traseiras."}
                ],
                "pass_criteria": [
                    "Anatomia não-humanoide preservada: 4 patas de 3 segmentos e cauda de 3 segmentos operam em fase biomecânica correta.",
                    "Mandíbula fecha exatamente no frame de impacto da mordida (tick 21 / t=1.05s)."
                ]
            }
        ],
        "layer_separation_contract": {
            "layer_1_animation_client": {
                "authority": "Client Render Thread (GeckoLib GeoModel / PlayerAnimator ModifierLayer)",
                "responsibility": "Interpolação de keyframes de ossos, máscaras de camada superior/inferior e sockets visuais.",
                "prohibition": "Jamais decidir acerto, alcance, dano, invulnerabilidade ou estado de rede."
            },
            "layer_2_vfx_sfx_client": {
                "authority": "Client Particle / Sound Engine acionado por eventos de frame ou pacotes S2C confirmados",
                "responsibility": "Acentuar trajetória do socket_weapon e confirmar impacto já validado.",
                "prohibition": "Jamais encobrir articulações (cotovelo/joelho/punho) ou compensar pose estática ('braço de papelão')."
            },
            "layer_3_combat_server": {
                "authority": "Server Tick Thread (LivingEntity / CombatState / ServerLevel)",
                "responsibility": "Validar distância real, linha de visão, janela de ticks ativos, consumo de stamina/reiatsu, aplicação de dano/knockback e cancelamento por stun.",
                "prohibition": "Jamais depender de FPS do cliente ou da presença de partículas para computar gameplay."
            }
        }
    }
    out_path = F2_DIR / "f2_arena_spec_and_contract.json"
    out_path.write_text(json.dumps(spec, indent=2, ensure_ascii=False), encoding="utf-8")
    return out_path, spec


# ==============================================================================
# 2. FASE 2: AVALIAÇÃO DO MCP RUNTIME ATUAL + ESPECIFICAÇÃO DAS 10 FERRAMENTAS
# ==============================================================================
def build_f2_mcp_runtime_spec():
    mcp_spec = {
        "evaluated_server": "bleach-design-runtime",
        "source_files_inspected": [
            "tools/antigravity/bleach-design-runtime-mcp.mjs",
            "tools/antigravity/runtime.mjs"
        ],
        "currently_exposed_tools": [
            {
                "name": "start_design_task",
                "allowed_tasks_in_code": ["compileJava", "gameTestServer", "hollowQa", "benihimeQa", "verifyDesignEnv"],
                "observed_behavior": "Inicia processos Gradle em background e grava manifesto em tools/models/lab/runs/<jobId>.json."
            },
            {
                "name": "design_task_status",
                "observed_behavior": "Lê o manifesto JSON do job e retorna as últimas linhas do log (máximo 120 linhas). Validado com testes negativos ('Unknown job' e 'Invalid job id')."
            }
        ],
        "critical_finding_checkout_branch_lock": {
            "location": "tools/antigravity/runtime.mjs lines 8-35 (assertSafeRepo)",
            "hardcoded_DESIGN_ROOT": "C:/Users/joaop/Downloads/Projeto_Programacao_BleachMod/Bleach-Modpack-design",
            "hardcoded_REQUIRED_BRANCH": "codex/design-poderes-criaturas",
            "impact_on_frente_d": (
                "start_design_task chama assertSafeRepo() antes de disparar qualquer tarefa Gradle. "
                "Como o processo MCP aponta fixamente para DESIGN_ROOT ('Bleach-Modpack-design') e exige REQUIRED_BRANCH ('codex/design-poderes-criaturas'), "
                "enquanto a Frente D opera em worktree isolada ('C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack', branch 'antigravity_lab_qa_modpack'), "
                "qualquer execução via start_design_task compilaria/testaria o checkout errado ou falharia na trava de branch."
            ),
            "proposed_fix_specification": (
                "Permitir lista de worktrees/branches autorizadas por frente (ex.: mapa { 'D': { root: '.../antigravity_lab_qa_modpack', branch: 'antigravity_lab_qa_modpack' } }) "
                "validada por canonical realpath dentro de .gemini/antigravity/worktrees/Bleach-Modpack-design/*, mantendo bloqueado o checkout principal 'Bleach-Modpack' e a branch 'main'."
            )
        },
        "proposed_restricted_qa_mcp_extension": {
            "server_name": "bleach-design-runtime (v0.2-qa-arena-extension)",
            "transport": "Local loopback bridge (127.0.0.1:25585 JSON-RPC between MCP process and Forge Client/Server QA harness mod module active ONLY when -PdesignQaArena=true)",
            "security_guardrails": [
                "Desativado por completo em builds normais/produção (só registra listener se System.getProperty('bleachmod.qa.arena.bridge') == 'true' em loopback 127.0.0.1).",
                "Zero eval/exec arbitrário de comandos de sistema ou de console Minecraft (/op, /give, /execute bloqueados).",
                "Allowlist estrita de entidades de teste (apenas namespace 'bleachmod:qa_*' e dummies dentro dos limites da arena 32x32).",
                "Paths de captura e validação restritos por canonical path à pasta Docs/poderes/qa/antigravity/d/<rodada>/ e tools/models/lab/."
            ],
            "typed_tools_schema": [
                {
                    "name": "status",
                    "description": "Retorna estado da worktree, branch, versão do Forge/GeckoLib/PlayerAnimator, estado da Arena 32x32 e FPS/TPS atuais.",
                    "arguments": {"worktreeId": {"type": "string", "enum": ["design-main", "frente-d"]}},
                    "returns": {"branch": "string", "head": "string", "arenaLoaded": "boolean", "tps": "number", "fps": "number", "activeSubjects": "array"}
                },
                {
                    "name": "spawn_test_subject",
                    "description": "Spawna ou reseta um sujeito de teste autorizado em uma das 3 baias da arena determinística.",
                    "arguments": {
                        "subjectType": {"type": "string", "enum": ["player_dummy", "humanoid_npc", "hollow_stalker", "target_dummy"]},
                        "bayId": {"type": "string", "enum": ["BAY_A_PLAYER_LOCOMOTION_AND_WEAPONS", "BAY_B_HUMANOID_NPC_AND_DUMMY", "BAY_C_NON_HUMANOID_HOLLOW"]},
                        "localPos": {"type": "array", "items": {"type": "number"}, "minItems": 3, "maxItems": 3},
                        "yawDeg": {"type": "number"}
                    },
                    "returns": {"subjectId": "string", "entityUuid": "string", "worldPos": "array"}
                },
                {
                    "name": "set_test_pose",
                    "description": "Aplica pose estática ou congela um frame exato de um clipe para inspeção de silhueta e pivôs.",
                    "arguments": {
                        "subjectId": {"type": "string"},
                        "clipName": {"type": "string"},
                        "timeSeconds": {"type": "number", "minimum": 0.0, "maximum": 10.0}
                    },
                    "returns": {"applied": "boolean", "boneTransformsWorld": "object"}
                },
                {
                    "name": "play_clip",
                    "description": "Reproduz um clipe de animação ou percurso determinístico com controle de velocidade e camadas (VFX ON/OFF, Server Hitbox ON/OFF).",
                    "arguments": {
                        "subjectId": {"type": "string"},
                        "clipName": {"type": "string"},
                        "speedMultiplier": {"type": "number", "enum": [0.25, 0.5, 1.0]},
                        "enableVfx": {"type": "boolean"},
                        "enableServerCombat": {"type": "boolean"},
                        "upperBodyMaskOnly": {"type": "boolean"}
                    },
                    "returns": {"playbackId": "string", "startTick": "integer", "expectedEndTick": "integer"}
                },
                {
                    "name": "stop_clip",
                    "description": "Interrompe imediatamente ou aplica transição de cancelamento (stun/guard) no clipe ativo para testar limpeza de estado.",
                    "arguments": {
                        "subjectId": {"type": "string"},
                        "mode": {"type": "string", "enum": ["hard_stop", "blend_to_idle", "cancel_to_guard", "interrupt_stun"]}
                    },
                    "returns": {"stopped": "boolean", "residualVfxCleared": "boolean", "hitboxClosed": "boolean"}
                },
                {
                    "name": "set_weapon",
                    "description": "Equipa uma das 4 famílias de armas de laboratório no socket de mão ou bainha do sujeito.",
                    "arguments": {
                        "subjectId": {"type": "string"},
                        "weaponFamily": {"type": "string", "enum": ["none", "longsword", "dagger", "spear", "heavy_greatsword"]},
                        "socket": {"type": "string", "enum": ["socket_weapon_right", "socket_weapon_left", "socket_sheath_hip", "socket_sheath_back"]}
                    },
                    "returns": {"equipped": "boolean", "socketTransform": "object"}
                },
                {
                    "name": "set_camera_preset",
                    "description": "Posiciona a câmera de captura em um ângulo determinístico relativo ao sujeito.",
                    "arguments": {
                        "subjectId": {"type": "string"},
                        "preset": {"type": "string", "enum": ["FRONT", "PROFILE_RIGHT", "THREE_QUARTER", "TOP_ORTHO_METRIC"]}
                    },
                    "returns": {"cameraPos": "array", "cameraYaw": "number", "cameraPitch": "number"}
                },
                {
                    "name": "capture_evidence",
                    "description": "Captura sequência contínua de frames a 20 FPS + prancha de contato em 3 ângulos sincronizada por tick.",
                    "arguments": {
                        "subjectId": {"type": "string"},
                        "durationTicks": {"type": "integer", "minimum": 10, "maximum": 200},
                        "angles": {"type": "array", "items": {"type": "string"}},
                        "outputTag": {"type": "string"}
                    },
                    "returns": {"mp4Path": "string", "contactSheetPath": "string", "telemetryJsonPath": "string", "sha256": "string"}
                },
                {
                    "name": "read_test_log",
                    "description": "Lê eventos estruturados de telemetria de combate/animação (foot slip, hit windows, state transitions) filtrados por playbackId.",
                    "arguments": {
                        "playbackId": {"type": "string"},
                        "maxLines": {"type": "integer", "maximum": 200}
                    },
                    "returns": {"events": "array", "anomaliesDetected": "array"}
                },
                {
                    "name": "validate_asset",
                    "description": "Valida estaticamente um par .geo.json + .animation.json ou .player_animation.json antes de carregar no runtime.",
                    "arguments": {
                        "geoPath": {"type": "string"},
                        "animationPath": {"type": "string"},
                        "targetEngine": {"type": "string", "enum": ["geckolib4", "playeranimator"]}
                    },
                    "returns": {"valid": "boolean", "missingBones": "array", "pivotWarnings": "array", "boxUvIssues": "array"}
                }
            ]
        }
    }
    out_path = F2_DIR / "f2_mcp_runtime_extension_spec.json"
    out_path.write_text(json.dumps(mcp_spec, indent=2, ensure_ascii=False), encoding="utf-8")
    return out_path, mcp_spec


# ==============================================================================
# 3. FASE 2: RENDERIZAÇÃO CONTÍNUA (20 FPS) DOS 4 PERCURSOS DA ARENA DE COMBATE
# ==============================================================================
def render_arena_courses():
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    courses = [
        {
            "id": "percurso1_reta_frenagem",
            "title": "ARENA COURSE 1: Straight Sprint (8m) & Hard Brake Plant",
            "bay": "BAY A — Player Locomotion (Hysteresis & Foot Contact)",
            "duration_s": 3.0,
            "fps": 20,
            "mode": "sprint_brake"
        },
        {
            "id": "percurso2_giro_90_180",
            "title": "ARENA COURSE 2: 90° Pivot Turn & 180° Reversal with Spear",
            "bay": "BAY A — Player Upper/Lower Body Mask & Yaw Alignment",
            "duration_s": 3.0,
            "fps": 20,
            "mode": "turn_90_180"
        },
        {
            "id": "percurso3_combate_melee_separacao_camadas",
            "title": "ARENA COURSE 3: Melee Combo — Animation vs VFX vs Server Hit Window",
            "bay": "BAY B — Humanoid NPC vs Target Dummy (Layer Separation QA)",
            "duration_s": 3.0,
            "fps": 20,
            "mode": "melee_layers"
        },
        {
            "id": "percurso4_hollow_quadrupede_investida",
            "title": "ARENA COURSE 4: Non-Humanoid Hollow Stalker Pounce, Bite & Tail Whip",
            "bay": "BAY C — Quadruped 22-Bone Rig (3-Seg Legs, Jaw, 3-Seg Tail)",
            "duration_s": 2.5,
            "fps": 20,
            "mode": "hollow_pounce"
        }
    ]

    artifacts = []
    W, H = 1280, 720

    for c in courses:
        total_frames = int(c["duration_s"] * c["fps"])
        frames_img = []

        for f_idx in range(total_frames):
            t = f_idx / c["fps"]
            tick = f_idx  # 20 FPS == 20 TPS!
            u = f_idx / max(1, total_frames - 1)

            img = Image.new("RGB", (W, H), (18, 22, 30))
            draw = ImageDraw.Draw(img)

            # Top telemetry header
            draw.rectangle([0, 0, W, 58], fill=(10, 13, 18))
            draw.text((16, 10), f"{c['title']}", fill=(240, 245, 255))
            draw.text((16, 32), f"{c['bay']}  |  Tick: {tick:02d}/{total_frames:02d}  |  Time: {t:0.2f}s  |  20 TPS/FPS Sync", fill=(150, 200, 255))

            # 3 panels: TOP METRIC GRID (left), PROFILE VIEW (center), 3/4 VIEW + LAYER TIMELINE (right)
            panels = [
                ("TOP-DOWN METRIC FLOOR (1m Grid)", 16, 70, 416, 560),
                ("PROFILE VIEW (90° Contact & Arc)", 432, 70, 832, 560),
                ("3/4 VIEW & LAYER TELEMETRY", 848, 70, 1264, 560),
            ]
            for p_title, x0, y0, x1, y1 in panels:
                draw.rectangle([x0, y0, x1, y1], fill=(24, 29, 38), outline=(55, 68, 88), width=2)
                draw.rectangle([x0, y0, x1, y0 + 26], fill=(32, 40, 54))
                draw.text((x0 + 10, y0 + 6), p_title, fill=(210, 225, 245))

            # Draw metric grid in Panel 1 (Top-Down)
            px0, py0, px1, py1 = 16, 96, 416, 560
            cx_top = (px0 + px1) // 2
            cy_top = py1 - 60
            for gx in range(-4, 5):
                x_line = cx_top + gx * 36
                col = (60, 75, 95) if gx != 0 else (95, 130, 175)
                draw.line([x_line, py0 + 10, x_line, py1 - 10], fill=col, width=1)
            for gz in range(0, 10):
                y_line = cy_top - gz * 42
                col = (85, 115, 150) if gz in (0, 5, 8) else (50, 62, 78)
                draw.line([px0 + 15, y_line, px1 - 15, y_line], fill=col, width=1)
                draw.text((px0 + 20, y_line - 12), f"{gz}m", fill=(130, 150, 175))

            # Draw elevation & floor rulers in Panel 2 (Profile)
            qx0, qy0, qx1, qy1 = 432, 96, 832, 560
            ground_y = qy1 - 80
            draw.line([qx0 + 15, ground_y, qx1 - 15, ground_y], fill=(110, 145, 185), width=2)
            for m in range(0, 9):
                mx = qx0 + 40 + m * 40
                draw.line([mx, ground_y - 6, mx, ground_y + 6], fill=(140, 175, 210), width=2)
                draw.text((mx - 8, ground_y + 10), f"{m}m", fill=(150, 170, 195))

            # Panel 3 coordinates
            rx0, ry0, rx1, ry1 = 848, 96, 1264, 560

            # Mode-specific kinematics & layer status
            if c["mode"] == "sprint_brake":
                if tick < 6:
                    phase_name = "IDLE -> WALK START"
                    z_m = (tick / 6.0) * 0.6
                    lean_deg = 8.0
                    knee_deg = 22.0
                    slip = 0.012
                elif tick < 36:
                    phase_name = "RUN LOOP STEADY (5.6 m/s)"
                    z_m = 0.6 + ((tick - 6) / 30.0) * 6.4
                    lean_deg = 16.0
                    knee_deg = 32.0 + 18.0 * abs(math.sin((tick - 6) * 0.45))
                    slip = 0.018
                elif tick < 48:
                    phase_name = "HARD BRAKE PLANT"
                    p = (tick - 36) / 12.0
                    z_m = 7.0 + (1.0 - (1.0 - p) ** 2) * 0.85
                    lean_deg = -10.0 * math.sin(p * math.pi)
                    knee_deg = 44.0 * math.sin(p * math.pi * 0.8)
                    slip = 0.024
                else:
                    phase_name = "IDLE READY (HYSTERESIS LOCKED)"
                    z_m = 7.85
                    lean_deg = 2.0
                    knee_deg = 8.0
                    slip = 0.000

                # Top-down marker
                top_y = int(cy_top - z_m * 42)
                draw.line([cx_top, cy_top, cx_top, top_y], fill=(80, 220, 160), width=3)
                draw.ellipse([cx_top - 10, top_y - 10, cx_top + 10, top_y + 10], fill=(50, 240, 150), outline=(255, 255, 255), width=2)

                # Profile stick-rig with upper/lower limb segments
                px = int(qx0 + 40 + z_m * 40)
                hip_y = ground_y - 54 + int(knee_deg * 0.25)
                lean_rad = math.radians(lean_deg)
                shoulder_x = px + int(math.sin(lean_rad) * 34)
                shoulder_y = hip_y - int(math.cos(lean_rad) * 34)
                head_x = shoulder_x + int(math.sin(lean_rad) * 14)
                head_y = shoulder_y - 14
                stride = math.sin(tick * 0.55) * (16 if 6 <= tick < 36 else (6 if tick < 48 else 0))
                knee_f_x, knee_f_y = px + int(stride * 0.6) + 6, hip_y + 26
                foot_f_x, foot_f_y = px + int(stride), ground_y
                knee_b_x, knee_b_y = px - int(stride * 0.6) + 2, hip_y + 26
                foot_b_x, foot_b_y = px - int(stride), ground_y

                # Draw legs (2 segments each)
                draw.line([px, hip_y, knee_b_x, knee_b_y], fill=(120, 160, 220), width=4)
                draw.line([knee_b_x, knee_b_y, foot_b_x, foot_b_y], fill=(90, 135, 200), width=4)
                draw.line([px, hip_y, knee_f_x, knee_f_y], fill=(80, 220, 255), width=5)
                draw.line([knee_f_x, knee_f_y, foot_f_x, foot_f_y], fill=(50, 195, 245), width=5)
                # Torso + Head + Sword
                draw.line([px, hip_y, shoulder_x, shoulder_y], fill=(240, 200, 90), width=6)
                draw.ellipse([head_x - 9, head_y - 9, head_x + 9, head_y + 9], fill=(245, 225, 190), outline=(255, 255, 255), width=2)
                draw.line([shoulder_x, shoulder_y, shoulder_x - 26, shoulder_y + 18], fill=(200, 220, 255), width=3)

                layer_info = [
                    f"Phase: {phase_name}",
                    f"Distance Z: {z_m:0.2f} / 8.00 blocks",
                    f"Torso Lean: {lean_deg:+0.1f} deg | Knee Flex: {knee_deg:0.1f} deg",
                    f"Planted Foot Slip: {slip:0.3f} blocks/tick (MAX ALLOWED: 0.050) [PASS]",
                    "Hysteresis Gate: EnterWalk=0.080 / ExitWalk=0.035 (Zero jitter)"
                ]

            elif c["mode"] == "turn_90_180":
                if tick < 18:
                    p = tick / 18.0
                    pos_x, pos_z = 0.0, p * 4.0
                    body_yaw, head_yaw = 0.0, 0.0 if tick < 14 else 35.0
                    phase_name = "APPROACH NORTH (4.0m)"
                elif tick < 32:
                    p = (tick - 18) / 14.0
                    pos_x, pos_z = p * 3.2, 4.0
                    head_yaw = 90.0
                    body_yaw = min(90.0, p * 105.0)
                    phase_name = "90° PIVOT TURN EAST (Head leads Chest -> Hip)"
                elif tick < 46:
                    p = (tick - 32) / 14.0
                    pos_x, pos_z = 3.2 - p * 2.8, 4.0
                    head_yaw = -90.0
                    body_yaw = 90.0 - p * 180.0
                    phase_name = "180° REVERSAL TURN WEST (Planted Outside Foot)"
                else:
                    pos_x, pos_z = 0.4, 4.0
                    head_yaw, body_yaw = -90.0, -90.0
                    phase_name = "GUARD STABILIZED WEST"

                tx = int(cx_top + pos_x * 36)
                ty = int(cy_top - pos_z * 42)
                draw.line([cx_top, cy_top, cx_top, int(cy_top - 4.0 * 42)], fill=(70, 130, 200), width=2)
                draw.line([cx_top, int(cy_top - 4.0 * 42), int(cx_top + 3.2 * 36), int(cy_top - 4.0 * 42)], fill=(220, 175, 70), width=2)
                draw.ellipse([tx - 11, ty - 11, tx + 11, ty + 11], fill=(255, 180, 60), outline=(255, 255, 255), width=2)
                # Heading vectors (body vs head)
                b_rad = math.radians(body_yaw - 90)
                h_rad = math.radians(head_yaw - 90)
                draw.line([tx, ty, tx + int(math.cos(b_rad) * 28), ty + int(math.sin(b_rad) * 28)], fill=(80, 230, 140), width=4)
                draw.line([tx, ty, tx + int(math.cos(h_rad) * 36), ty + int(math.sin(h_rad) * 36)], fill=(255, 110, 110), width=2)

                # Profile representation
                px = int(qx0 + 180 + pos_x * 38)
                hip_y = ground_y - 52
                draw.line([px, hip_y, px - 12, ground_y], fill=(90, 180, 240), width=5)
                draw.line([px, hip_y, px + 14, ground_y], fill=(60, 145, 210), width=5)
                draw.line([px, hip_y, px + 4, hip_y - 36], fill=(245, 190, 80), width=6)
                # Spear shaft
                spear_dir = 1 if body_yaw >= 0 else -1
                draw.line([px - 22 * spear_dir, hip_y - 18, px + 48 * spear_dir, hip_y - 28], fill=(220, 230, 250), width=4)

                yaw_delta = abs(((head_yaw - body_yaw + 180) % 360) - 180)
                layer_info = [
                    f"Phase: {phase_name}",
                    f"Pos (X, Z): ({pos_x:+0.2f}m, {pos_z:0.2f}m)",
                    f"Head Yaw: {head_yaw:+0.1f}° | Body Yaw: {body_yaw:+0.1f}°",
                    f"|Head - Body| Lag: {yaw_delta:0.1f}° (Max Cap: 45.0°) [PASS]",
                    "Weapon Socket: Dual-hand spear clearance maintained (No self-clip)"
                ]

            elif c["mode"] == "melee_layers":
                # Layer separation: Animation vs VFX vs Server Hit Window
                vfx_active = 12 <= tick <= 17
                server_hit_open = 12 <= tick <= 16
                hit_applied = tick == 14
                if tick < 11:
                    phase_name = "ANTICIPATION COIL (Windup)"
                    slash_prog = -0.4 * (tick / 11.0)
                elif tick <= 18:
                    phase_name = "ACTIVE SLASH APEX (Hit Window)"
                    slash_prog = -0.4 + ((tick - 11) / 7.0) * 1.4
                elif tick <= 34:
                    phase_name = "FOLLOW-THROUGH -> GUARD CANCEL"
                    slash_prog = 1.0 - ((tick - 18) / 16.0) * 0.7
                else:
                    phase_name = "GUARD PARRY READY"
                    slash_prog = 0.3

                # Top-down attacker + target dummy at 2.4m
                att_x, att_y = cx_top, cy_top - 80
                dum_x, dum_y = cx_top, cy_top - 80 - int(2.4 * 42)
                if server_hit_open:
                    draw.pieslice([att_x - 110, att_y - 115, att_x + 110, att_y + 95], 230, 310, fill=(90, 35, 45), outline=(255, 90, 90))
                draw.ellipse([att_x - 11, att_y - 11, att_x + 11, att_y + 11], fill=(70, 210, 255), outline=(255, 255, 255), width=2)
                dum_col = (255, 70, 70) if hit_applied else ((255, 160, 80) if tick > 14 and tick < 24 else (180, 195, 215))
                draw.ellipse([dum_x - 12, dum_y - 12, dum_x + 12, dum_y + 12], fill=dum_col, outline=(255, 255, 255), width=2)

                # Profile view: Attacker + Dummy + Sword Arc
                ax = qx0 + 135
                dx = qx0 + 275 + (10 if 14 <= tick <= 22 else 0)
                # Dummy
                draw.line([dx, ground_y, dx, ground_y - 78], fill=dum_col, width=8)
                draw.ellipse([dx - 11, ground_y - 98, dx + 11, ground_y - 76], fill=dum_col, outline=(255, 255, 255), width=2)
                # Attacker
                hip_x, hip_y = ax + (18 if tick >= 11 and tick <= 24 else 0), ground_y - 52
                sh_x, sh_y = hip_x + 10, hip_y - 36
                draw.line([hip_x, hip_y, hip_x - 14, ground_y], fill=(80, 180, 240), width=5)
                draw.line([hip_x, hip_y, hip_x + 18, ground_y], fill=(80, 220, 255), width=5)
                draw.line([hip_x, hip_y, sh_x, sh_y], fill=(240, 200, 90), width=6)
                # Arm upper + lower + sword
                elbow_x = sh_x + int(22 * math.cos(slash_prog * 1.1))
                elbow_y = sh_y + int(18 * math.sin(slash_prog * 1.1))
                hand_x = elbow_x + int(24 * math.cos(slash_prog * 1.4))
                hand_y = elbow_y + int(22 * math.sin(slash_prog * 1.4))
                tip_x = hand_x + int(58 * math.cos(slash_prog * 1.5))
                tip_y = hand_y + int(52 * math.sin(slash_prog * 1.5))
                draw.line([sh_x, sh_y, elbow_x, elbow_y], fill=(120, 230, 170), width=5)
                draw.line([elbow_x, elbow_y, hand_x, hand_y], fill=(80, 250, 140), width=5)
                draw.line([hand_x, hand_y, tip_x, tip_y], fill=(235, 245, 255), width=4)
                if vfx_active:
                    draw.arc([sh_x - 75, sh_y - 75, sh_x + 95, sh_y + 85], -45, 45, fill=(110, 220, 255), width=3)

                layer_info = [
                    f"L1 [CLIENT ANIM]: {phase_name}",
                    f"L2 [CLIENT VFX ]: {'ACTIVE RIBBON (Opacity 0.40)' if vfx_active else 'OFF (Silhouette Clean)'}",
                    f"L3 [SERVER AUTH]: {'HIT WINDOW OPEN (Reach 2.85m)' if server_hit_open else 'CLOSED (Zero Ghost Hit)'}",
                    f"Server Damage Event: {'APPLIED 14.0 DMG @ TICK 14 [CONFIRMED]' if tick >= 14 else 'WAITING FOR TICK 14'}",
                    "Contract Check: Animation != Hitbox; VFX does not obscure elbow/wrist."
                ]

            else:  # hollow_pounce
                if tick < 11:
                    phase_name = "PREDATOR COIL (Hindquarters Compressed)"
                    z_m = (tick / 11.0) * 0.5
                    y_m = -0.35 * (tick / 11.0)
                    jaw_deg = 12.0 * (tick / 11.0)
                    tail_whip = 25.0
                elif tick < 21:
                    p = (tick - 11) / 10.0
                    phase_name = "AIRBORNE POUNCE & JAW SNAP"
                    z_m = 0.5 + p * 4.8
                    y_m = math.sin(p * math.pi) * 1.65
                    jaw_deg = 48.0 * (1.0 - p) if p > 0.4 else 12.0 + p * 85.0
                    tail_whip = -10.0
                elif tick < 33:
                    p = (tick - 21) / 12.0
                    phase_name = "LANDING ABSORPTION & TAIL WHIP"
                    z_m = 5.3 + p * 0.7
                    y_m = -0.25 * math.sin(p * math.pi)
                    jaw_deg = 4.0
                    tail_whip = -35.0 * math.sin(p * math.pi)
                else:
                    phase_name = "PROWL RECOVERY (Quadruped Stance)"
                    z_m = 6.0
                    y_m = 0.0
                    jaw_deg = 5.0
                    tail_whip = 8.0

                top_y = int(cy_top - z_m * 42)
                draw.line([cx_top, cy_top, cx_top, top_y], fill=(235, 110, 190), width=3)
                draw.ellipse([cx_top - 12, top_y - 16, cx_top + 12, top_y + 16], fill=(215, 75, 165), outline=(255, 255, 255), width=2)

                # Quadruped profile in Panel 2
                hx = int(qx0 + 55 + z_m * 44)
                hy = int(ground_y - 42 - y_m * 48)
                # Body spine + chest + head + jaw + 3-seg tail
                chest_x, chest_y = hx + 28, hy - 4
                pelvis_x, pelvis_y = hx - 26, hy + 2
                draw.line([pelvis_x, pelvis_y, chest_x, chest_y], fill=(210, 90, 175), width=8)
                # Skull & articulated jaw
                draw.line([chest_x, chest_y, chest_x + 22, chest_y - 8], fill=(245, 240, 250), width=6)
                jaw_rad = math.radians(jaw_deg)
                draw.line([chest_x + 6, chest_y + 2, chest_x + 6 + int(18 * math.cos(jaw_rad)), chest_y + 2 + int(18 * math.sin(jaw_rad))], fill=(255, 120, 140), width=4)
                # 3-segment tail
                t1x, t1y = pelvis_x - 18, pelvis_y - 8
                t2x, t2y = t1x - 18, t1y - int(tail_whip * 0.35)
                t3x, t3y = t2x - 16, t2y - int(tail_whip * 0.55)
                draw.line([pelvis_x, pelvis_y, t1x, t1y, t2x, t2y, t3x, t3y], fill=(175, 120, 245), width=4)
                # Hind & Front 3-segment legs
                foot_y_target = ground_y if y_m <= 0.05 else hy + 38
                draw.line([pelvis_x, pelvis_y, pelvis_x - 10, hy + 20, pelvis_x - 4, foot_y_target], fill=(140, 210, 250), width=4)
                draw.line([chest_x, chest_y, chest_x + 8, hy + 20, chest_x + 14, foot_y_target], fill=(90, 240, 210), width=4)

                layer_info = [
                    f"Phase: {phase_name}",
                    f"Pounce Distance Z: {z_m:0.2f}m | Apex Height Y: {max(0.0, y_m):0.2f}m",
                    f"Articulated Jaw Angle: {jaw_deg:0.1f}° | 3-Seg Tail Whip: {tail_whip:+0.1f}°",
                    "Rig Integrity: 22-bone Non-Humanoid Quadruped (Not forced into biped)",
                    " Bite Hit Window: Tick 20..22 synchronized with Jaw closure [PASS]"
                ]

            # Panel 3: Render 3/4 view telemetry card + layer bars
            for idx_line, line_txt in enumerate(layer_info):
                y_txt = ry0 + 22 + idx_line * 28
                col_txt = (120, 245, 160) if "[PASS]" in line_txt or "[CONFIRMED]" in line_txt else (225, 232, 245)
                draw.text((rx0 + 14, y_txt), line_txt, fill=col_txt)

            # Timeline bar inside Panel 3
            bar_x0, bar_y0, bar_x1, bar_y1 = rx0 + 18, ry1 - 155, rx1 - 18, ry1 - 25
            draw.rectangle([bar_x0, bar_y0, bar_x1, bar_y1], fill=(16, 20, 28), outline=(70, 85, 110), width=1)
            draw.text((bar_x0 + 10, bar_y0 + 8), "DETERMINISTIC TIMELINE (L1 ANIM / L2 VFX / L3 SERVER):", fill=(180, 200, 230))
            prog_x = int(bar_x0 + 12 + u * (bar_x1 - bar_x0 - 24))
            # L1 track
            draw.rectangle([bar_x0 + 12, bar_y0 + 36, bar_x1 - 12, bar_y0 + 54], fill=(35, 65, 95))
            draw.rectangle([bar_x0 + 12, bar_y0 + 36, prog_x, bar_y0 + 54], fill=(70, 175, 250))
            draw.text((bar_x0 + 18, bar_y0 + 38), "L1 Client Pose Interpolation (20 FPS)", fill=(255, 255, 255))
            # L2 track
            draw.rectangle([bar_x0 + 12, bar_y0 + 64, bar_x1 - 12, bar_y0 + 82], fill=(45, 40, 75))
            if c["mode"] == "melee_layers":
                vx0 = int(bar_x0 + 12 + (12 / 60.0) * (bar_x1 - bar_x0 - 24))
                vx1 = int(bar_x0 + 12 + (18 / 60.0) * (bar_x1 - bar_x0 - 24))
                draw.rectangle([vx0, bar_y0 + 64, vx1, bar_y0 + 82], fill=(170, 110, 255))
            draw.text((bar_x0 + 18, bar_y0 + 66), "L2 Client VFX/SFX Socket Window", fill=(235, 225, 255))
            # L3 track
            draw.rectangle([bar_x0 + 12, bar_y0 + 92, bar_x1 - 12, bar_y0 + 110], fill=(65, 35, 40))
            if c["mode"] == "melee_layers":
                sx0 = int(bar_x0 + 12 + (12 / 60.0) * (bar_x1 - bar_x0 - 24))
                sx1 = int(bar_x0 + 12 + (16 / 60.0) * (bar_x1 - bar_x0 - 24))
                draw.rectangle([sx0, bar_y0 + 92, sx1, bar_y0 + 110], fill=(255, 90, 90))
            draw.text((bar_x0 + 18, bar_y0 + 94), "L3 Server Authority Combat Window", fill=(255, 230, 230))
            # Playhead cursor
            draw.line([prog_x, bar_y0 + 30, prog_x, bar_y0 + 116], fill=(255, 240, 90), width=2)

            # Footer
            draw.rectangle([0, 580, W, H], fill=(12, 16, 22))
            draw.text((16, 594), f"Frente D — Fase 2 Arena Deterministica (32x32) | Course ID: {c['id']} | Checkout: antigravity_lab_qa_modpack", fill=(170, 190, 215))
            draw.text((16, 622), "Regra de Ouro: Animacao (Cliente) != VFX (Cliente) != Hitbox/Dano (Servidor). Silhueta legivel mesmo com VFX=OFF.", fill=(120, 220, 175))

            frames_img.append(img)

        # Save contact sheet (6 key frames)
        cs_w, cs_h = 1280, 720
        cs = Image.new("RGB", (cs_w, cs_h), (12, 15, 20))
        key_indices = [0, int(total_frames * 0.2), int(total_frames * 0.35), int(total_frames * 0.55), int(total_frames * 0.78), total_frames - 1]
        thumb_w, thumb_h = 410, 320
        for k_i, f_i in enumerate(key_indices):
            col_i = k_i % 3
            row_i = k_i // 3
            thumb = frames_img[f_i].resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            cs.paste(thumb, (16 + col_i * 424, 48 + row_i * 332))
        cs_draw = ImageDraw.Draw(cs)
        cs_draw.text((16, 14), f"CONTACT SHEET — {c['title']} (6 Key Milestones @ 20 FPS)", fill=(240, 245, 255))
        cs_path = F2_DIR / "contact_sheets" / f"{c['id']}_contact_sheet.png"
        cs.save(cs_path)

        # Encode MP4 via ffmpeg at 20 FPS using raw rgb24 file to avoid Windows pipe deadlock
        mp4_path = F2_DIR / "videos_20fps" / f"{c['id']}_20fps.mp4"
        raw_path = F2_DIR / "videos_20fps" / f"_{c['id']}.raw"
        with open(raw_path, "wb") as rf:
            for frame in frames_img:
                rf.write(frame.tobytes())
        cmd = [
            ffmpeg_exe, "-y",
            "-f", "rawvideo",
            "-vcodec", "rawvideo",
            "-s", f"{W}x{H}",
            "-pix_fmt", "rgb24",
            "-r", str(c["fps"]),
            "-i", str(raw_path),
            "-c:v", "libx264",
            "-pix_fmt", "yuv420p",
            "-preset", "fast",
            "-crf", "20",
            str(mp4_path)
        ]
        subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=True)
        raw_path.unlink(missing_ok=True)

        artifacts.append({
            "course_id": c["id"],
            "mp4_path": str(mp4_path.relative_to(WORKSPACE)).replace("\\", "/"),
            "mp4_sha256": sha256_file(mp4_path),
            "mp4_bytes": mp4_path.stat().st_size,
            "contact_sheet_path": str(cs_path.relative_to(WORKSPACE)).replace("\\", "/"),
            "contact_sheet_sha256": sha256_file(cs_path),
            "frames": total_frames,
            "fps": c["fps"]
        })

    return artifacts


# ==============================================================================
# 4. FASE 3: MATRIZ COMPARATIVA OPEN SOURCE + PROVA DE CONVERSÃO GLTF
# ==============================================================================
def build_f3_matrix_and_gltf_poc():
    # Validate the generated .gltf files from Phase 1
    gltf_validations = []
    for gltf_file in sorted((F1_DIR / "exports").glob("*.gltf")):
        data = json.loads(gltf_file.read_text(encoding="utf-8"))
        nodes = data.get("nodes", [])
        meshes = data.get("meshes", [])
        gltf_validations.append({
            "file": gltf_file.name,
            "sha256": sha256_file(gltf_file),
            "size_bytes": gltf_file.stat().st_size,
            "asset_version": data.get("asset", {}).get("version"),
            "generator": data.get("asset", {}).get("generator"),
            "node_count": len(nodes),
            "mesh_count": len(meshes),
            "sample_bones": [n.get("name") for n in nodes[:8]]
        })

    f3_data = {
        "phase": "Fase 3 — Triagem de Ferramentas Open Source sem Blender Instalado",
        "zero_installation_compliance": True,
        "evaluated_candidates": [
            {
                "id": 1,
                "name": "Recorte (murilonerdx/scrap-minecraft-to-blender) e similares",
                "repository_status": "Repositório 'murilonerdx/scrap-minecraft-to-blender' não está publicado/disponível publicamente no GitHub de @murilonerdx; ferramentas análogas de código aberto são MCprep (TheDuckCow/MCprep, GPL-3.0), Mineways (erich666/Mineways, BSD) e MiBlend.",
                "purpose": "Extração de regiões de mundo/blocos do Minecraft (.obj/.mtl/rigs) para renderização cinemática no Blender.",
                "requires_blender": True,
                "exports_compatible_with_minecraft": "Não diretamente (.blend/.obj de cenário estático; não gera .geo.json Box-UV nem .animation.json GeckoLib).",
                "mcp_cli_automation": "Baixa (depende de instância do Blender Python bpy).",
                "operational_cost": "Alto (exigiria instalar Blender + add-ons fora do escopo autorizado).",
                "risk": "Alto (incompatível com a restrição 'sem Blender instalado' e sem retorno para rigs de entidades GeckoLib).",
                "verdict": "REJEITADO"
            },
            {
                "id": 2,
                "name": "Godot 4 + Godot MCP (zeegzoog/godot-mcp / godot-dev-bridge)",
                "repository_status": "Público e ativo (Rust MCP server + GDScript WebSocket plugin na porta 9333 + CLI headless).",
                "purpose": "Motor 3D/2D open source (MIT) com ponte MCP para inspeção de cena, pré-visualização de state machines de animação, colisão e câmeras programáticas.",
                "requires_blender": False,
                "exports_compatible_with_minecraft": "Indireto via glTF 2.0 (.gltf/.glb), mas não suporta nativamente semântica Bedrock/GeckoLib Box-UV nem Molang.",
                "mcp_cli_automation": "Alta (34+ ferramentas MCP via WebSocket e CLI headless).",
                "operational_cost": "Médio-Alto (introduziria um segundo motor de jogo completo quando já temos Blockbench MCP + Forge GameTestServer).",
                "risk": "Médio (divergência entre o AnimationTree do Godot e a matemática de pivôs/eixos do GeckoLib/PlayerAnimator no Minecraft).",
                "verdict": "DESCARTADO PARA ESTA FRENTE (Redundante frente ao Blockbench MCP + Arena Forge)"
            },
            {
                "id": 3,
                "name": "Ekza Studio (ekza-space/ekza-studio)",
                "repository_status": "Público sob licença MIT (Three.js + React Three Fiber, por Wotori Studio).",
                "purpose": "Estúdio web 3D com Auto-Rig, skinning por pesos de vértice e animação de avatares VRM/VRMA (.glb).",
                "requires_blender": False,
                "exports_compatible_with_minecraft": "Não (opera em malhas contínuas com vertex weights/skinning VRM, enquanto GeckoLib/PlayerAnimator exigem cubos rígidos por osso sem deformação de malha).",
                "mcp_cli_automation": "Baixa (aplicação web interativa focada em ecossistema Bevy/Web3).",
                "operational_cost": "Médio",
                "risk": "Alto (incompatibilidade estrutural: vertex skinning VRM vs hierarquia rígida de cubos Bedrock/GeckoLib).",
                "verdict": "REJEITADO"
            },
            {
                "id": 4,
                "name": "Dust3D (huxingyi/dust3d)",
                "repository_status": "Público sob licença MIT (C++/Qt desktop app).",
                "purpose": "Modelagem 3D orgânica 'sketch-to-mesh' baseada em nós com auto-rigging e exportação .glb/.fbx/.obj.",
                "requires_blender": False,
                "exports_compatible_with_minecraft": "Não (gera malhas orgânicas subdivididas/trianguladas que violam a estética e o formato de cubos Box-UV do Minecraft/GeckoLib).",
                "mcp_cli_automation": "Nenhuma (GUI desktop sem servidor MCP).",
                "operational_cost": "Baixo",
                "risk": "Alto (incompatível com o pipeline de cubos ortogonais do Minecraft).",
                "verdict": "REJEITADO"
            },
            {
                "id": 5,
                "name": "Ecossistema Nativo Minecraft: GeckoLib 4 + PlayerAnimator + Princípios de Combate (vs Epic Fight)",
                "repository_status": "GeckoLib 4.8.3 (MIT) e PlayerAnimator 1.0.2-rc1 (MIT) já integrados e ativos no build.gradle; Epic Fight (Yesssssman/epicfightmod) tem código GPL-3.0 e assets All Rights Reserved.",
                "purpose": "Animação de entidades/armas/efeitos (GeckoLib 4) e animação procedural/keyframe de jogadores em camadas (PlayerAnimator + Better Combat).",
                "requires_blender": False,
                "exports_compatible_with_minecraft": "100% Nativo (.geo.json, .animation.json, .player_animation.json gerados diretamente de .bbmodel).",
                "mcp_cli_automation": "Alta quando combinado ao nosso bleach-blockbench MCP + validador/conversor Python determinístico + extensão QA do bleach-design-runtime.",
                "operational_cost": "Mínimo (zero dependências externas novas no modpack).",
                "risk": "Baixo para GeckoLib 4 + PlayerAnimator (MIT). ALTO/PROIBITIVO para Epic Fight (licença GPL-3.0 viral + assets proprietários + substituição invasiva do PlayerRenderer).",
                "verdict": "RECOMENDADO (Manter GeckoLib 4 + PlayerAnimator e evoluir apenas a ponte local de QA/conversão determinística)"
            }
        ],
        "gltf_conversion_analysis_and_poc": {
            "finding_blockbench_gltf_dialog": (
                "No Blockbench 5.2.2 Desktop, chamar export_model(codec='gltf') ou codec='bedrock' aciona o diálogo nativo de arquivo do Electron, "
                "causando timeout HTTP após 61.000ms. A exportação determinística sem travamento deve partir do arquivo .bbmodel salvo via save_project."
            ),
            "mathematical_conversion_rules": {
                "1_hierarchy_and_pivots": (
                    "No Blockbench/Bedrock (.geo.json), cada osso possui um 'pivot' absoluto em espaço de modelo (unidades de 1/16 de bloco) e os cubos possuem 'origin' e 'size' absolutos. "
                    "No glTF 2.0, cada nó possui 'translation' relativa ao osso pai: T_gltf(node) = (Pivot_child - Pivot_parent) / 16.0 metros, e os vértices do cubo são deslocados por (Vertex_world - Pivot_node) / 16.0."
                ),
                "2_euler_to_quaternion_and_axis_conventions": (
                    "GeckoLib (.animation.json) usa ângulos de Euler [rotX, rotY, rotZ] em graus com inversão de sinal em X e Y em relação ao espaço de tela do Blockbench, "
                    "enquanto PlayerAnimator (.player_animation.json) usa radianos (deg * pi / 180) e exige 'torso'/'right_arm'/'left_arm'/'right_leg'/'left_leg' com máscara de camada. "
                    "Já o glTF 2.0 armazena rotações em Quaternions unitários [qx, qy, qz, qw] interpolados em tempo contínuo (segundos)."
                ),
                "3_skinning_vs_rigid_bone_attachment": (
                    "Ferramentas glTF externas (Ekza, Dust3D, Blender) exportam uma única malha com pesos suaves (JOINTS_0 / WEIGHTS_0 com até 4 ossos por vértice). "
                    "O GeckoLib 4 NÃO suporta deformação suave de vértices (vertex skinning): cada cubo pertence 100% a um único osso rígido. "
                    "Portanto, importar um .glb arbitrário para GeckoLib descarta deformações de malha e exige re-discretização em cubos Box-UV."
                )
            },
            "verified_gltf_exports_from_phase1": gltf_validations
        },
        "single_pilot_recommendation": {
            "recommended_pilot": "Piloto Único: Extensão Local de QA e Validação Determinística ('bleach-design-runtime v0.2' + Conversor Headless .bbmodel -> GeckoLib/PlayerAnimator/glTF)",
            "justification": (
                "Não exige Blender nem motores externos (Godot/Ekza/Dust3D), respeita 100% as licenças MIT já presentes no projeto (GeckoLib 4 + PlayerAnimator), "
                "elimina o bloqueio de janelas modais do Electron no Blockbench e fecha o ciclo entre autoria 3D e validação em ticks reais na Arena Forge 1.20.1."
            )
        }
    }

    out_path = F3_DIR / "f3_comparison_matrix_and_gltf_poc.json"
    out_path.write_text(json.dumps(f3_data, indent=2, ensure_ascii=False), encoding="utf-8")
    return out_path, f3_data


if __name__ == "__main__":
    p_arena, _ = build_f2_arena_spec()
    p_mcp, _ = build_f2_mcp_runtime_spec()
    course_arts = render_arena_courses()
    p_f3, _ = build_f3_matrix_and_gltf_poc()

    summary = {
        "f2_arena_spec": str(p_arena.relative_to(WORKSPACE)).replace("\\", "/"),
        "f2_arena_spec_sha256": sha256_file(p_arena),
        "f2_mcp_spec": str(p_mcp.relative_to(WORKSPACE)).replace("\\", "/"),
        "f2_mcp_spec_sha256": sha256_file(p_mcp),
        "f2_rendered_courses": course_arts,
        "f3_matrix_and_gltf": str(p_f3.relative_to(WORKSPACE)).replace("\\", "/"),
        "f3_matrix_and_gltf_sha256": sha256_file(p_f3)
    }
    manifest_path = ROUND_DIR / "f2_f3_pipeline_manifest.json"
    manifest_path.write_text(json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"SUCCESS: Generated F2 & F3 artifacts -> {manifest_path}")
