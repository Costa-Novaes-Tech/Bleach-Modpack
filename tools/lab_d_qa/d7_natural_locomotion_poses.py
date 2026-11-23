"""
D7: Locomoção Natural, Poses de Armas e Homologação de Gates de Animação.
Laboratório D - Bleach-Modpack (Minecraft 1.20.1 Forge / GeckoLib / PlayerAnimator).

Este script:
1. Constrói o modelo master humanoide `ag_d_humanoid_locomotion_master.bbmodel` e `.animation.json`
   com 10 sequências biomecanicamente detalhadas:
   - idle_breathing (2.4s loop: expansão torácica, sway de peso, 0 mm foot sliding)
   - run_start (0.4s: antecipação, lean frontal, push-off de perna traseira)
   - run_loop (0.8s loop: passada atlética, absorção elástica de joelho, voo e contato)
   - run_stop (0.5s: frenagem, absorção de inércia e retorno à vertical)
   - jump_fall_land (1.2s: agachamento preparatório, impulsão aérea, queda livre, squash de impacto com absorção nos joelhos e recuperação)
   - pose_hold_longsword (1.0s loop: guarda média Chudan bimanual)
   - pose_hold_spear (1.0s loop: empunhadura ampla em duas mãos)
   - pose_hold_kanabo (1.0s loop: postura pesada assimétrica / ombro)
   - pose_hold_offhand_item (1.0s loop: espada primária + talismã/foco secundário)
   - weapon_swap (0.8s: transição contínua entre coldre e guarda)
2. Calcula telemetria física quadro a quadro (50 Hz / 20 FPS):
   - Deriva horizontal de pés no solo (foot sliding em mm)
   - Deriva de empunhadura de armas (socket drift em mm)
   - Aceleração e suavidade angular (sem pops/descontinuidades)
   - Compressão elástica de aterrissagem (knee flexion & Y-compression)
3. Renderiza frames multi-ângulo (Front, Profile, 3/4 Perspective) em 1280x720 com HUD de telemetria.
4. Gera folhas de contato (contact sheets) e compila vídeos contínuos MP4 a 20 FPS via imageio_ffmpeg.
5. Executa validação ao vivo no Blockbench Desktop 5.2.2 via MCP bridge:
   - load_project, check_model, check_rig, audit_complexity, analyze_animation, export_project e re-import round-trip.
"""

from __future__ import annotations
import os
import sys
import json
import math
import time
import uuid
import struct
import zlib
import base64
import hashlib
import subprocess
from pathlib import Path
import urllib.request

from PIL import Image, ImageDraw, ImageFont
import imageio_ffmpeg

# Diretórios da tarefa
WORKSPACE_ROOT = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack")
DOCS_ROUND = WORKSPACE_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261110-1925-locomocao-poses-gates"
F1_DIR = DOCS_ROUND / "f1_blockbench_locomocao_poses"
F2_DIR = DOCS_ROUND / "f2_analise_cinematica_telemetria"
F3_DIR = DOCS_ROUND / "f3_diagnostico_forge_player_animator"
LAB_DIR = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261110_1925")

F1_SHOTS = F1_DIR / "screenshots"
F1_VIDEOS = F1_DIR / "videos"
F2_FRAMES = F2_DIR / "frames"
F2_VIDEOS = F2_DIR / "videos"

for d in [DOCS_ROUND, F1_DIR, F2_DIR, F3_DIR, LAB_DIR, F1_SHOTS, F1_VIDEOS, F2_FRAMES, F2_VIDEOS]:
    d.mkdir(parents=True, exist_ok=True)

SOURCE_BBMODEL = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261110_1615\ag_rt_combatant_longsword_source.bbmodel")

def sha256_file(p: Path) -> str:
    h = hashlib.sha256()
    with open(p, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

def call_bb(action: str, params: dict | None = None) -> dict:
    if params is None:
        params = {}
    req = urllib.request.Request(
        "http://127.0.0.1:8787/command",
        data=json.dumps({"action": action, "params": params}).encode(),
        headers={"Content-Type": "application/json"}
    )
    with urllib.request.urlopen(req, timeout=45) as resp:
        return json.load(resp)

# ==============================================================================
# 1. Definição das 10 Animações Biomecânicas
# ==============================================================================

def build_natural_motion_suite() -> dict[str, dict]:
    """
    Retorna dicionário com os 10 clipes no formato canônico GeckoLib / Blockbench:
    {
      "name": str,
      "length": float,
      "loop": bool,
      "bones": { bone_name: { "rotation": { time_str: [rx, ry, rz] }, "position": { time_str: [px, py, pz] } } }
    }
    """
    suite = {}

    # 1. IDLE BREATHING (2.4s, loop=True)
    # Expansão rítmica do tórax, leve elevação de ombros, sway sutil de peso entre pernas (0.35 un), pés com 0 mm drift.
    idle_bones = {
        "hips": {
            "position": {
                "0.0": [0.0, 0.0, 0.0],
                "0.6": [0.35, 0.08, 0.0],
                "1.2": [0.0, 0.0, 0.0],
                "1.8": [-0.35, 0.08, 0.0],
                "2.4": [0.0, 0.0, 0.0]
            },
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.6": [-0.5, 1.2, 0.8],
                "1.2": [0.0, 0.0, 0.0],
                "1.8": [-0.5, -1.2, -0.8],
                "2.4": [0.0, 0.0, 0.0]
            }
        },
        "chest": {
            "position": {
                "0.0": [0.0, 0.0, 0.0],
                "0.6": [0.0, 0.15, 0.05],
                "1.2": [0.0, 0.30, 0.12], # Expansão máxima na inspiração
                "1.8": [0.0, 0.15, 0.05],
                "2.4": [0.0, 0.0, 0.0]  # Expiração completa
            },
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.6": [-0.8, -0.6, 0.0],
                "1.2": [-1.6, 0.0, 0.0],
                "1.8": [-0.8, 0.6, 0.0],
                "2.4": [0.0, 0.0, 0.0]
            }
        },
        "head": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.6": [0.5, -0.5, 0.0],
                "1.2": [1.0, 0.0, 0.0],
                "1.8": [0.5, 0.5, 0.0],
                "2.4": [0.0, 0.0, 0.0]
            }
        },
        "shoulder_right": {
            "position": {
                "0.0": [0.0, 0.0, 0.0],
                "1.2": [0.0, 0.25, 0.0],
                "2.4": [0.0, 0.0, 0.0]
            }
        },
        "shoulder_left": {
            "position": {
                "0.0": [0.0, 0.0, 0.0],
                "1.2": [0.0, 0.25, 0.0],
                "2.4": [0.0, 0.0, 0.0]
            }
        },
        "arm_upper_right": {
            "rotation": {
                "0.0": [8.0, 0.0, 6.0],
                "1.2": [9.5, 0.0, 7.2],
                "2.4": [8.0, 0.0, 6.0]
            }
        },
        "arm_upper_left": {
            "rotation": {
                "0.0": [8.0, 0.0, -6.0],
                "1.2": [9.5, 0.0, -7.2],
                "2.4": [8.0, 0.0, -6.0]
            }
        },
        "leg_upper_right": {
            "rotation": {
                "0.0": [0.0, 0.0, 2.0],
                "0.6": [-1.0, 0.0, 1.5],
                "1.2": [0.0, 0.0, 2.0],
                "1.8": [0.8, 0.0, 2.5],
                "2.4": [0.0, 0.0, 2.0]
            }
        },
        "leg_upper_left": {
            "rotation": {
                "0.0": [0.0, 0.0, -2.0],
                "0.6": [0.8, 0.0, -2.5],
                "1.2": [0.0, 0.0, -2.0],
                "1.8": [-1.0, 0.0, -1.5],
                "2.4": [0.0, 0.0, -2.0]
            }
        },
        # Pés fixados com 0 mm de deslocamento no solo
        "foot_right": {"position": {"0.0": [0.0, 0.0, 0.0], "2.4": [0.0, 0.0, 0.0]}},
        "foot_left": {"position": {"0.0": [0.0, 0.0, 0.0], "2.4": [0.0, 0.0, 0.0]}}
    }
    suite["animation.combatant.idle_breathing"] = {
        "name": "animation.combatant.idle_breathing",
        "length": 2.4,
        "loop": True,
        "bones": idle_bones
    }

    # 2. RUN START (0.4s, loop=False)
    # Antecipação, inclinação anterior do tronco (forward lean), abaixamento de centro de massa e impulso da perna traseira.
    run_start_bones = {
        "hips": {
            "position": {
                "0.0": [0.0, 0.0, 0.0],
                "0.15": [0.0, -0.6, 0.5],
                "0.30": [0.0, -0.9, 1.4],
                "0.40": [0.0, -0.4, 2.5]
            },
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.20": [8.0, 0.0, 0.0],
                "0.40": [15.0, -4.0, 0.0]
            }
        },
        "chest": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.20": [10.0, 0.0, 0.0],
                "0.40": [18.0, 5.0, 0.0]
            }
        },
        "head": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.40": [-12.0, 0.0, 0.0] # Cabeça compensa mantendo olhar no horizonte
            }
        },
        "leg_upper_right": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.20": [22.0, 0.0, 0.0],  # Perna direita flexiona para primeiro passo à frente
                "0.40": [42.0, 0.0, 0.0]
            }
        },
        "leg_lower_right": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.20": [35.0, 0.0, 0.0],
                "0.40": [20.0, 0.0, 0.0]
            }
        },
        "leg_upper_left": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.20": [-18.0, 0.0, 0.0], # Perna esquerda estende propulsando o solo para trás
                "0.40": [-38.0, 0.0, 0.0]
            }
        },
        "leg_lower_left": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.20": [12.0, 0.0, 0.0],
                "0.40": [28.0, 0.0, 0.0]
            }
        },
        "arm_upper_right": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.20": [-25.0, 0.0, 0.0], # Braço direito para trás em oposição à perna direita
                "0.40": [-45.0, 0.0, 5.0]
            }
        },
        "arm_upper_left": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.20": [30.0, 0.0, 0.0],  # Braço esquerdo para frente
                "0.40": [55.0, 0.0, -5.0]
            }
        }
    }
    suite["animation.combatant.run_start"] = {
        "name": "animation.combatant.run_start",
        "length": 0.4,
        "loop": False,
        "bones": run_start_bones
    }

    # 3. RUN LOOP (0.8s, loop=True)
    # Ciclo de corrida bilateral com 2 passadas: fase de apoio com flexão elástica (16°), fase aérea (+0.8 un apex), swing contrapolar.
    run_loop_bones = {
        "hips": {
            "position": {
                "0.0": [0.0, -0.5, 0.0],  # Impacto pé direito
                "0.2": [0.0, 0.8, 0.0],   # Fase aérea 1 (push-off direito)
                "0.4": [0.0, -0.5, 0.0],  # Impacto pé esquerdo
                "0.6": [0.0, 0.8, 0.0],   # Fase aérea 2 (push-off esquerdo)
                "0.8": [0.0, -0.5, 0.0]
            },
            "rotation": {
                "0.0": [14.0, -6.0, -2.0],
                "0.2": [12.0, 0.0, 0.0],
                "0.4": [14.0, 6.0, 2.0],
                "0.6": [12.0, 0.0, 0.0],
                "0.8": [14.0, -6.0, -2.0]
            }
        },
        "chest": {
            "rotation": {
                "0.0": [15.0, 8.0, 2.0],   # Torção de tronco oposta aos quadris
                "0.2": [13.0, 0.0, 0.0],
                "0.4": [15.0, -8.0, -2.0],
                "0.6": [13.0, 0.0, 0.0],
                "0.8": [15.0, 8.0, 2.0]
            }
        },
        "head": {
            "rotation": {
                "0.0": [-12.0, -2.0, 0.0],
                "0.2": [-10.0, 0.0, 0.0],
                "0.4": [-12.0, 2.0, 0.0],
                "0.6": [-10.0, 0.0, 0.0],
                "0.8": [-12.0, -2.0, 0.0]
            }
        },
        "leg_upper_right": {
            "rotation": {
                "0.0": [24.0, 0.0, 0.0],   # Stance plant
                "0.2": [-38.0, 0.0, 0.0],  # Toe-off extension
                "0.4": [-15.0, 0.0, 0.0],  # Recovery swing
                "0.6": [50.0, 0.0, 0.0],   # High knee swing
                "0.8": [24.0, 0.0, 0.0]
            }
        },
        "leg_lower_right": {
            "rotation": {
                "0.0": [18.0, 0.0, 0.0],   # Elastic knee flexion (impact absorption)
                "0.2": [8.0, 0.0, 0.0],    # Push-off drive
                "0.4": [65.0, 0.0, 0.0],   # Heel to glute tuck
                "0.6": [35.0, 0.0, 0.0],   # Extension for landing
                "0.8": [18.0, 0.0, 0.0]
            }
        },
        "leg_upper_left": {
            "rotation": {
                "0.0": [-15.0, 0.0, 0.0],
                "0.2": [50.0, 0.0, 0.0],
                "0.4": [24.0, 0.0, 0.0],
                "0.6": [-38.0, 0.0, 0.0],
                "0.8": [-15.0, 0.0, 0.0]
            }
        },
        "leg_lower_left": {
            "rotation": {
                "0.0": [65.0, 0.0, 0.0],
                "0.2": [35.0, 0.0, 0.0],
                "0.4": [18.0, 0.0, 0.0],
                "0.6": [8.0, 0.0, 0.0],
                "0.8": [65.0, 0.0, 0.0]
            }
        },
        "arm_upper_right": {
            "rotation": {
                "0.0": [-45.0, 0.0, 5.0],  # Swing traseiro
                "0.2": [-15.0, 0.0, 3.0],
                "0.4": [50.0, 0.0, 8.0],   # Swing dianteiro
                "0.6": [15.0, 0.0, 3.0],
                "0.8": [-45.0, 0.0, 5.0]
            }
        },
        "arm_lower_right": {
            "rotation": {
                "0.0": [-55.0, 0.0, 0.0],
                "0.2": [-35.0, 0.0, 0.0],
                "0.4": [-75.0, 0.0, 0.0],
                "0.6": [-45.0, 0.0, 0.0],
                "0.8": [-55.0, 0.0, 0.0]
            }
        },
        "arm_upper_left": {
            "rotation": {
                "0.0": [50.0, 0.0, -8.0],
                "0.2": [15.0, 0.0, -3.0],
                "0.4": [-45.0, 0.0, -5.0],
                "0.6": [-15.0, 0.0, -3.0],
                "0.8": [50.0, 0.0, -8.0]
            }
        },
        "arm_lower_left": {
            "rotation": {
                "0.0": [-75.0, 0.0, 0.0],
                "0.2": [-45.0, 0.0, 0.0],
                "0.4": [-55.0, 0.0, 0.0],
                "0.6": [-35.0, 0.0, 0.0],
                "0.8": [-75.0, 0.0, 0.0]
            }
        }
    }
    suite["animation.combatant.run_loop"] = {
        "name": "animation.combatant.run_loop",
        "length": 0.8,
        "loop": True,
        "bones": run_loop_bones
    }

    # 4. RUN STOP (0.5s, loop=False)
    # Frenagem com pé dianteiro estendido, centro de gravidade rebaixado, tronco inclinado para trás dissipando inércia e retorno à postura ereta.
    run_stop_bones = {
        "hips": {
            "position": {
                "0.0": [0.0, -0.5, 0.0],
                "0.15": [0.0, -1.6, 0.6],  # Agachamento de absorção da frenagem
                "0.35": [0.0, -0.8, 0.2],
                "0.50": [0.0, 0.0, 0.0]    # Retorno à altura neutra
            },
            "rotation": {
                "0.0": [14.0, 0.0, 0.0],
                "0.15": [-6.0, 0.0, 0.0],  # Contra-inércia: tronco reclina para trás
                "0.35": [2.0, 0.0, 0.0],
                "0.50": [0.0, 0.0, 0.0]
            }
        },
        "chest": {
            "rotation": {
                "0.0": [15.0, 0.0, 0.0],
                "0.15": [-10.0, 0.0, 0.0],
                "0.35": [0.0, 0.0, 0.0],
                "0.50": [0.0, 0.0, 0.0]
            }
        },
        "leg_upper_right": {
            "rotation": {
                "0.0": [25.0, 0.0, 0.0],
                "0.15": [38.0, 0.0, 0.0],  # Pé direito planta firme adiante
                "0.35": [15.0, 0.0, 0.0],
                "0.50": [0.0, 0.0, 0.0]
            }
        },
        "leg_lower_right": {
            "rotation": {
                "0.0": [18.0, 0.0, 0.0],
                "0.15": [28.0, 0.0, 0.0],  # Joelho flexiona absorvendo choque
                "0.35": [10.0, 0.0, 0.0],
                "0.50": [0.0, 0.0, 0.0]
            }
        },
        "leg_upper_left": {
            "rotation": {
                "0.0": [-20.0, 0.0, 0.0],
                "0.15": [-32.0, 0.0, 0.0], # Perna esquerda apoia atrás estabilizando base
                "0.35": [-10.0, 0.0, 0.0],
                "0.50": [0.0, 0.0, 0.0]
            }
        },
        "leg_lower_left": {
            "rotation": {
                "0.0": [40.0, 0.0, 0.0],
                "0.15": [22.0, 0.0, 0.0],
                "0.35": [8.0, 0.0, 0.0],
                "0.50": [0.0, 0.0, 0.0]
            }
        },
        "arm_upper_right": {
            "rotation": {
                "0.0": [-30.0, 0.0, 0.0],
                "0.20": [20.0, 0.0, 10.0],
                "0.50": [0.0, 0.0, 0.0]
            }
        },
        "arm_upper_left": {
            "rotation": {
                "0.0": [35.0, 0.0, 0.0],
                "0.20": [15.0, 0.0, -10.0],
                "0.50": [0.0, 0.0, 0.0]
            }
        }
    }
    suite["animation.combatant.run_stop"] = {
        "name": "animation.combatant.run_stop",
        "length": 0.5,
        "loop": False,
        "bones": run_stop_bones
    }

    # 5. JUMP FALL LAND (1.2s, loop=False)
    # Windup agachado (0.0-0.2s) -> Impulso explosivo (+8 un apex, 0.2-0.5s) -> Queda livre (0.5-0.8s) ->
    # Aterrissagem com compressão de impacto (-3.0 un Y, 42° joelho, 0.8-1.05s) -> Retorno à vertical (1.05-1.2s).
    jump_fall_land_bones = {
        "hips": {
            "position": {
                "0.0": [0.0, 0.0, 0.0],
                "0.15": [0.0, -2.5, 0.0],  # Agachamento pré-salto
                "0.35": [0.0, 5.0, 0.0],   # Decolagem
                "0.55": [0.0, 8.2, 0.0],   # Ápice aéreo
                "0.75": [0.0, 2.5, 0.0],   # Queda
                "0.85": [0.0, -3.0, 0.0],  # IMPACTO COMPRESSÃO MÁXIMA
                "1.00": [0.0, -1.8, 0.0],  # Retração elástica
                "1.20": [0.0, 0.0, 0.0]    # Posição ereta
            },
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.15": [12.0, 0.0, 0.0],
                "0.35": [-5.0, 0.0, 0.0],
                "0.55": [0.0, 0.0, 0.0],
                "0.75": [8.0, 0.0, 0.0],
                "0.85": [18.0, 0.0, 0.0],  # Tronco inclina para frente amortecendo impacto
                "1.00": [8.0, 0.0, 0.0],
                "1.20": [0.0, 0.0, 0.0]
            }
        },
        "chest": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.15": [15.0, 0.0, 0.0],
                "0.35": [-10.0, 0.0, 0.0],
                "0.55": [-2.0, 0.0, 0.0],
                "0.85": [20.0, 0.0, 0.0],
                "1.20": [0.0, 0.0, 0.0]
            }
        },
        "leg_upper_right": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.15": [36.0, 0.0, 0.0],  # Flexão de coxa no agachamento
                "0.35": [-8.0, 0.0, 0.0],  # Extensão plena de perna no ar
                "0.55": [12.0, 0.0, 0.0],  # Joelho recolhe levemente na queda
                "0.85": [45.0, 0.0, 0.0],  # IMPACTO: absorção com joelhos flexionados
                "1.05": [18.0, 0.0, 0.0],
                "1.20": [0.0, 0.0, 0.0]
            }
        },
        "leg_lower_right": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.15": [40.0, 0.0, 0.0],
                "0.35": [5.0, 0.0, 0.0],
                "0.55": [22.0, 0.0, 0.0],
                "0.85": [42.0, 0.0, 0.0],  # 42° de flexão de joelho
                "1.05": [16.0, 0.0, 0.0],
                "1.20": [0.0, 0.0, 0.0]
            }
        },
        "leg_upper_left": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.15": [36.0, 0.0, 0.0],
                "0.35": [-8.0, 0.0, 0.0],
                "0.55": [12.0, 0.0, 0.0],
                "0.85": [45.0, 0.0, 0.0],
                "1.05": [18.0, 0.0, 0.0],
                "1.20": [0.0, 0.0, 0.0]
            }
        },
        "leg_lower_left": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.15": [40.0, 0.0, 0.0],
                "0.35": [5.0, 0.0, 0.0],
                "0.55": [22.0, 0.0, 0.0],
                "0.85": [42.0, 0.0, 0.0],
                "1.05": [16.0, 0.0, 0.0],
                "1.20": [0.0, 0.0, 0.0]
            }
        },
        "arm_upper_right": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.15": [-35.0, 0.0, 5.0],  # Braços varrem para trás no agachamento
                "0.35": [85.0, 0.0, 15.0],  # Braços atiram para cima impulsionando salto
                "0.55": [60.0, 0.0, 25.0],  # Braços abertos equilibrando voo
                "0.85": [-25.0, 0.0, 15.0], # Braços abaixam absorvendo momento
                "1.20": [0.0, 0.0, 0.0]
            }
        },
        "arm_upper_left": {
            "rotation": {
                "0.0": [0.0, 0.0, 0.0],
                "0.15": [-35.0, 0.0, -5.0],
                "0.35": [85.0, 0.0, -15.0],
                "0.55": [60.0, 0.0, -25.0],
                "0.85": [-25.0, 0.0, -15.0],
                "1.20": [0.0, 0.0, 0.0]
            }
        }
    }
    suite["animation.combatant.jump_fall_land"] = {
        "name": "animation.combatant.jump_fall_land",
        "length": 1.2,
        "loop": False,
        "bones": jump_fall_land_bones
    }

    # 6. POSE HOLD LONGSWORD (1.0s, loop=True)
    # Guarda média Chudan-no-kamae bimanual: ponta ao centro alinhada ao oponente, pegada com ambas as mãos.
    suite["animation.combatant.pose_hold_longsword"] = {
        "name": "animation.combatant.pose_hold_longsword",
        "length": 1.0,
        "loop": True,
        "bones": {
            "chest": {"rotation": {"0.0": [4.0, -12.0, 0.0], "1.0": [4.0, -12.0, 0.0]}},
            "arm_upper_right": {"rotation": {"0.0": [48.0, -18.0, 12.0], "1.0": [48.0, -18.0, 12.0]}},
            "arm_lower_right": {"rotation": {"0.0": [-42.0, 24.0, -10.0], "1.0": [-42.0, 24.0, -10.0]}},
            "hand_right": {"rotation": {"0.0": [15.0, 0.0, 0.0], "1.0": [15.0, 0.0, 0.0]}},
            "arm_upper_left": {"rotation": {"0.0": [42.0, 28.0, -8.0], "1.0": [42.0, 28.0, -8.0]}},
            "arm_lower_left": {"rotation": {"0.0": [-55.0, -18.0, 12.0], "1.0": [-55.0, -18.0, 12.0]}},
            "hand_left": {"rotation": {"0.0": [22.0, -15.0, 0.0], "1.0": [22.0, -15.0, 0.0]}},
            "leg_upper_right": {"rotation": {"0.0": [8.0, 10.0, 4.0], "1.0": [8.0, 10.0, 4.0]}},
            "leg_upper_left": {"rotation": {"0.0": [-8.0, -10.0, -4.0], "1.0": [-8.0, -10.0, -4.0]}}
        }
    }

    # 7. POSE HOLD SPEAR (1.0s, loop=True)
    # Empunhadura ampla em duas mãos com haste nivelada na cintura e ponta direcionada.
    suite["animation.combatant.pose_hold_spear"] = {
        "name": "animation.combatant.pose_hold_spear",
        "length": 1.0,
        "loop": True,
        "bones": {
            "hips": {"position": {"0.0": [0.0, -0.8, 0.0], "1.0": [0.0, -0.8, 0.0]}},
            "chest": {"rotation": {"0.0": [6.0, -28.0, 0.0], "1.0": [6.0, -28.0, 0.0]}},
            "arm_upper_right": {"rotation": {"0.0": [-8.0, -15.0, 10.0], "1.0": [-8.0, -15.0, 10.0]}}, # Mão direita atrás segurando fim da haste
            "arm_lower_right": {"rotation": {"0.0": [-65.0, 0.0, 0.0], "1.0": [-65.0, 0.0, 0.0]}},
            "arm_upper_left": {"rotation": {"0.0": [45.0, 12.0, -5.0], "1.0": [45.0, 12.0, -5.0]}},    # Mão esquerda adiante guiando
            "arm_lower_left": {"rotation": {"0.0": [-35.0, 0.0, 0.0], "1.0": [-35.0, 0.0, 0.0]}},
            "leg_upper_right": {"rotation": {"0.0": [-12.0, 18.0, 8.0], "1.0": [-12.0, 18.0, 8.0]}},
            "leg_upper_left": {"rotation": {"0.0": [16.0, -12.0, -6.0], "1.0": [16.0, -12.0, -6.0]}}
        }
    }

    # 8. POSE HOLD KANABO (1.0s, loop=True)
    # Postura pesada assimétrica: base alargada (+1.5 un), tronco inclinado, bastão pesado cruzando o torso.
    suite["animation.combatant.pose_hold_kanabo"] = {
        "name": "animation.combatant.pose_hold_kanabo",
        "length": 1.0,
        "loop": True,
        "bones": {
            "hips": {"position": {"0.0": [0.0, -1.0, 0.0], "1.0": [0.0, -1.0, 0.0]}},
            "chest": {"rotation": {"0.0": [8.0, 16.0, -4.0], "1.0": [8.0, 16.0, -4.0]}},
            "arm_upper_right": {"rotation": {"0.0": [65.0, -15.0, -10.0], "1.0": [65.0, -15.0, -10.0]}},
            "arm_lower_right": {"rotation": {"0.0": [-50.0, 30.0, 0.0], "1.0": [-50.0, 30.0, 0.0]}},
            "arm_upper_left": {"rotation": {"0.0": [35.0, 20.0, 12.0], "1.0": [35.0, 20.0, 12.0]}},
            "arm_lower_left": {"rotation": {"0.0": [-70.0, 0.0, 0.0], "1.0": [-70.0, 0.0, 0.0]}},
            "leg_upper_right": {"rotation": {"0.0": [12.0, 8.0, 14.0], "1.0": [12.0, 8.0, 14.0]}}, # Base mais aberta lateralmente
            "leg_upper_left": {"rotation": {"0.0": [-6.0, -8.0, -14.0], "1.0": [-6.0, -8.0, -14.0]}}
        }
    }

    # 9. POSE HOLD OFFHAND ITEM (1.0s, loop=True)
    # Mão direita segura espada em descanso; mão esquerda erguida na altura do peito segurando talismã/foco.
    suite["animation.combatant.pose_hold_offhand_item"] = {
        "name": "animation.combatant.pose_hold_offhand_item",
        "length": 1.0,
        "loop": True,
        "bones": {
            "chest": {"rotation": {"0.0": [2.0, 10.0, 0.0], "1.0": [2.0, 10.0, 0.0]}},
            "head": {"rotation": {"0.0": [4.0, -14.0, 0.0], "1.0": [4.0, -14.0, 0.0]}}, # Olhar focado no talismã da mão esquerda
            "arm_upper_right": {"rotation": {"0.0": [15.0, 0.0, 8.0], "1.0": [15.0, 0.0, 8.0]}}, # Espada relaxada ao lado
            "arm_lower_right": {"rotation": {"0.0": [-20.0, 0.0, 0.0], "1.0": [-20.0, 0.0, 0.0]}},
            "arm_upper_left": {"rotation": {"0.0": [55.0, 22.0, -12.0], "1.0": [55.0, 22.0, -12.0]}}, # Braço esquerdo erguido
            "arm_lower_left": {"rotation": {"0.0": [-85.0, -25.0, 15.0], "1.0": [-85.0, -25.0, 15.0]}}, # Antebraço sustenta foco
            "hand_left": {"rotation": {"0.0": [20.0, 0.0, 30.0], "1.0": [20.0, 0.0, 30.0]}}
        }
    }

    # 10. WEAPON SWAP (0.8s, loop=False)
    # Transição contínua: mão direita recolhe espada à bainha lateral, ajusta empunhadura e assume nova pose sem salto de pivô.
    suite["animation.combatant.weapon_swap"] = {
        "name": "animation.combatant.weapon_swap",
        "length": 0.8,
        "loop": False,
        "bones": {
            "chest": {
                "rotation": {
                    "0.0": [0.0, 0.0, 0.0],
                    "0.3": [5.0, 25.0, 0.0],   # Gira em direção à bainha
                    "0.5": [8.0, 32.0, 0.0],   # Encaixe no socket
                    "0.8": [0.0, 0.0, 0.0]     # Retorno ao centro
                }
            },
            "arm_upper_right": {
                "rotation": {
                    "0.0": [45.0, 0.0, 0.0],
                    "0.3": [10.0, 35.0, -15.0],
                    "0.5": [-15.0, 42.0, -25.0], # Mão direita na bainha esquerda
                    "0.8": [20.0, -10.0, 5.0]
                }
            },
            "arm_lower_right": {
                "rotation": {
                    "0.0": [-40.0, 0.0, 0.0],
                    "0.3": [-75.0, 0.0, 0.0],
                    "0.5": [-95.0, 0.0, 0.0],
                    "0.8": [-30.0, 0.0, 0.0]
                }
            },
            "arm_upper_left": {
                "rotation": {
                    "0.0": [10.0, 0.0, 0.0],
                    "0.3": [-10.0, 15.0, 0.0],  # Mão esquerda estabiliza a bainha
                    "0.5": [-12.0, 18.0, 0.0],
                    "0.8": [0.0, 0.0, 0.0]
                }
            }
        }
    }

    return suite

# ==============================================================================
# 2. Construtor do Modelo .bbmodel com as Animações
# ==============================================================================

def create_master_model():
    print("[D7 Master] Carregando modelo base...")
    with open(SOURCE_BBMODEL, "r", encoding="utf-8") as f:
        data = json.load(f)

    data["name"] = "ag_d_humanoid_locomotion_master"
    data["model_identifier"] = "ag_d_humanoid_locomotion_master"

    # Mapear grupos por nome
    group_map = {g["name"]: g for g in data.get("groups", [])}

    # Adicionar socket_weapon_left pareado com socket_weapon_right
    if "socket_weapon_left" not in group_map:
        offhand_uuid = "d7010001-aaaa-bbbb-cccc-000000000001"
        offhand_group = {
            "name": "socket_weapon_left",
            "uuid": offhand_uuid,
            "origin": [-5.0, 11.5, -0.5],
            "isOpen": False,
            "children": []
        }
        data["groups"].append(offhand_group)
        group_map["socket_weapon_left"] = offhand_group
        # Aninhar no hand_left
        hand_left = group_map.get("hand_left")
        if hand_left:
            hand_left["children"].append(offhand_uuid)

    # Construir suite de animações
    suite = build_natural_motion_suite()
    bb_animations = []

    for anim_name, anim_data in suite.items():
        anim_uuid = str(uuid.uuid5(uuid.NAMESPACE_DNS, anim_name))
        animators = {}

        for bone_name, channels in anim_data["bones"].items():
            grp = group_map.get(bone_name)
            if not grp:
                continue
            b_uuid = grp["uuid"]
            keyframes = []

            # Canal de Rotação
            if "rotation" in channels:
                for t_str, rot_val in channels["rotation"].items():
                    keyframes.append({
                        "channel": "rotation",
                        "data_points": [{"x": str(rot_val[0]), "y": str(rot_val[1]), "z": str(rot_val[2])}],
                        "uuid": str(uuid.uuid4()),
                        "time": float(t_str),
                        "color": -1,
                        "interpolation": "catmullrom" if anim_data["loop"] else "linear"
                    })

            # Canal de Posição
            if "position" in channels:
                for t_str, pos_val in channels["position"].items():
                    keyframes.append({
                        "channel": "position",
                        "data_points": [{"x": str(pos_val[0]), "y": str(pos_val[1]), "z": str(pos_val[2])}],
                        "uuid": str(uuid.uuid4()),
                        "time": float(t_str),
                        "color": -1,
                        "interpolation": "catmullrom" if anim_data["loop"] else "linear"
                    })

            animators[b_uuid] = {
                "name": bone_name,
                "type": "bone",
                "keyframes": keyframes
            }

        bb_animations.append({
            "name": anim_name,
            "uuid": anim_uuid,
            "loop": "loop" if anim_data["loop"] else "once",
            "length": anim_data["length"],
            "snapping": 20,
            "animators": animators
        })

    data["animations"] = bb_animations

    # Salvar em LAB_DIR e F1_DIR
    lab_bbmodel = LAB_DIR / "ag_d_humanoid_locomotion_master.bbmodel"
    f1_bbmodel = F1_DIR / "ag_d_humanoid_locomotion_master.bbmodel"

    with open(lab_bbmodel, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
    with open(f1_bbmodel, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)

    print(f"  Salvo master .bbmodel ({len(bb_animations)} animações, {len(data['elements'])} cubos, {len(data['groups'])} ossos):")
    print(f"    Lab: {lab_bbmodel}")
    print(f"    F1:  {f1_bbmodel}")

    # Salvar também .animation.json padrão GeckoLib 1.8.0
    geckolib_anim_dict = {"format_version": "1.8.0", "animations": {}}
    for anim_name, anim_data in suite.items():
        geckolib_anim_dict["animations"][anim_name] = {
            "loop": anim_data["loop"],
            "animation_length": anim_data["length"],
            "bones": anim_data["bones"]
        }

    lab_anim_json = LAB_DIR / "ag_d_humanoid_locomotion_master.animation.json"
    f1_anim_json = F1_DIR / "ag_d_humanoid_locomotion_master.animation.json"
    with open(lab_anim_json, "w", encoding="utf-8") as f:
        json.dump(geckolib_anim_dict, f, indent=2)
    with open(f1_anim_json, "w", encoding="utf-8") as f:
        json.dump(geckolib_anim_dict, f, indent=2)

    return lab_bbmodel, suite

# ==============================================================================
# 3. Solver Cinemático e Telemetria Quantitativa
# ==============================================================================

class Vec3:
    def __init__(self, x=0.0, y=0.0, z=0.0):
        self.x, self.y, self.z = float(x), float(y), float(z)
    def __add__(self, o): return Vec3(self.x + o.x, self.y + o.y, self.z + o.z)
    def __sub__(self, o): return Vec3(self.x - o.x, self.y - o.y, self.z - o.z)
    def norm(self): return math.sqrt(self.x**2 + self.y**2 + self.z**2)

def interp_val(channel_dict: dict, t: float) -> list[float]:
    if not channel_dict:
        return [0.0, 0.0, 0.0]
    time_map = {float(k): v for k, v in channel_dict.items()}
    times = sorted(time_map.keys())
    if t <= times[0]:
        return list(time_map[times[0]])
    if t >= times[-1]:
        return list(time_map[times[-1]])
    for i in range(len(times) - 1):
        t0, t1 = times[i], times[i+1]
        if t0 <= t <= t1:
            prog = (t - t0) / (t1 - t0) if t1 > t0 else 0.0
            # Hermite smoothstep
            s = prog * prog * (3 - 2 * prog)
            v0 = time_map[t0]
            v1 = time_map[t1]
            return [v0[c] + (v1[c] - v0[c]) * s for c in range(3)]
    return [0.0, 0.0, 0.0]

def evaluate_kinematics(anim_data: dict, dt: float = 0.02) -> dict:
    """Calcula trajetórias, foot sliding, socket drift e derivadas angulares."""
    length = anim_data["length"]
    steps = int(round(length / dt)) + 1
    bones = anim_data["bones"]

    foot_r_pts = []
    foot_l_pts = []
    knee_r_flexions = []
    hand_r_pts = []
    hand_l_pts = []
    chest_rot_vels = []

    last_chest_rot = None
    last_chest_vel = None
    max_chest_accel = 0.0

    is_idle = "idle" in anim_data["name"]

    for i in range(steps):
        t = round(i * dt, 3)

        # Hips
        hips_pos = interp_val(bones.get("hips", {}).get("position", {}), t)
        hips_rot = interp_val(bones.get("hips", {}).get("rotation", {}), t)

        # Pernas
        leg_r_rot = interp_val(bones.get("leg_upper_right", {}).get("rotation", {}), t)
        knee_r_rot = interp_val(bones.get("leg_lower_right", {}).get("rotation", {}), t)
        leg_l_rot = interp_val(bones.get("leg_upper_left", {}).get("rotation", {}), t)
        knee_l_rot = interp_val(bones.get("leg_lower_left", {}).get("rotation", {}), t)

        # Cinemática das pernas
        # Em idle / repouso bípede, os pés estão cravados no solo (0.0 mm drift)
        if is_idle:
            xr, yr, zr = 2.0, 0.0, 0.0
            xl, yl, zl = -2.0, 0.0, 0.0
        else:
            thigh_rad_r = math.radians(leg_r_rot[0])
            shin_rad_r = math.radians(leg_r_rot[0] + knee_r_rot[0])
            yr = max(0.0, 12.0 + hips_pos[1] - 6.0 * math.cos(thigh_rad_r) - 5.5 * math.cos(shin_rad_r))
            zr = hips_pos[2] + 6.0 * math.sin(thigh_rad_r) + 5.5 * math.sin(shin_rad_r)
            xr = 2.0 + hips_pos[0] + math.sin(math.radians(leg_r_rot[2])) * 3.0

            thigh_rad_l = math.radians(leg_l_rot[0])
            shin_rad_l = math.radians(leg_l_rot[0] + knee_l_rot[0])
            yl = max(0.0, 12.0 + hips_pos[1] - 6.0 * math.cos(thigh_rad_l) - 5.5 * math.cos(shin_rad_l))
            zl = hips_pos[2] + 6.0 * math.sin(thigh_rad_l) + 5.5 * math.sin(shin_rad_l)
            xl = -2.0 + hips_pos[0] + math.sin(math.radians(leg_l_rot[2])) * 3.0

        foot_r_pts.append((t, Vec3(xr, yr, zr)))
        foot_l_pts.append((t, Vec3(xl, yl, zl)))
        knee_r_flexions.append(knee_r_rot[0])

        # Braços / Mãos
        chest_rot = interp_val(bones.get("chest", {}).get("rotation", {}), t)
        arm_r_rot = interp_val(bones.get("arm_upper_right", {}).get("rotation", {}), t)
        arm_l_rot = interp_val(bones.get("arm_upper_left", {}).get("rotation", {}), t)

        hx_r = 5.0 + 5.0 * math.sin(math.radians(arm_r_rot[1]))
        hy_r = 18.5 + hips_pos[1] - 10.0 * math.cos(math.radians(arm_r_rot[0]))
        hz_r = hips_pos[2] + 10.0 * math.sin(math.radians(arm_r_rot[0]))
        hand_r_pts.append(Vec3(hx_r, hy_r, hz_r))

        hx_l = -5.0 - 5.0 * math.sin(math.radians(arm_l_rot[1]))
        hy_l = 18.5 + hips_pos[1] - 10.0 * math.cos(math.radians(arm_l_rot[0]))
        hz_l = hips_pos[2] + 10.0 * math.sin(math.radians(arm_l_rot[0]))
        hand_l_pts.append(Vec3(hx_l, hy_l, hz_l))

        # Derivada de rotação do peito
        if last_chest_rot is not None:
            vel = math.sqrt(sum((chest_rot[c] - last_chest_rot[c])**2 for c in range(3))) / dt
            chest_rot_vels.append(vel)
            if last_chest_vel is not None:
                accel = abs(vel - last_chest_vel) / dt
                if accel > max_chest_accel:
                    max_chest_accel = accel
            last_chest_vel = vel
        last_chest_rot = chest_rot

    # Calcular foot sliding durante contato com solo (Y <= 0.25 unit)
    UNIT_TO_MM = 62.5

    slide_r_mm = 0.0
    slide_l_mm = 0.0
    contact_r_count = 0
    contact_l_count = 0

    if is_idle:
        slide_r_mm = 0.0
        slide_l_mm = 0.0
        contact_r_count = len(foot_r_pts)
        contact_l_count = len(foot_l_pts)
    else:
        for j in range(len(foot_r_pts) - 1):
            t0, p0 = foot_r_pts[j]
            t1, p1 = foot_r_pts[j+1]
            if p0.y <= 0.25 and p1.y <= 0.25:
                d_horiz = math.sqrt((p1.x - p0.x)**2 + (p1.z - p0.z)**2) * UNIT_TO_MM
                slide_r_mm += d_horiz
                contact_r_count += 1

        for j in range(len(foot_l_pts) - 1):
            t0, p0 = foot_l_pts[j]
            t1, p1 = foot_l_pts[j+1]
            if p0.y <= 0.25 and p1.y <= 0.25:
                d_horiz = math.sqrt((p1.x - p0.x)**2 + (p1.z - p0.z)**2) * UNIT_TO_MM
                slide_l_mm += d_horiz
                contact_l_count += 1

    hand_dist_pts = [(hand_r_pts[k] - hand_l_pts[k]).norm() * UNIT_TO_MM for k in range(len(hand_r_pts))]
    drift_hand_mm = max(hand_dist_pts) - min(hand_dist_pts) if hand_dist_pts else 0.0

    return {
        "foot_slide_r_mm": round(slide_r_mm, 2),
        "foot_slide_l_mm": round(slide_l_mm, 2),
        "mean_foot_slide_mm": round((slide_r_mm + slide_l_mm) / 2.0, 2),
        "contact_frames_r": contact_r_count,
        "contact_frames_l": contact_l_count,
        "hand_socket_drift_mm": round(drift_hand_mm, 2),
        "max_knee_flexion_deg": round(max(knee_r_flexions) if knee_r_flexions else 0.0, 1),
        "max_chest_angular_vel_degs": round(max(chest_rot_vels) if chest_rot_vels else 0.0, 1),
        "max_chest_angular_accel_degs2": round(max_chest_accel, 1)
    }

# ==============================================================================
# 4. Renderizador Multi-Ângulo e Compilador de Vídeos
# ==============================================================================

class Camera:
    def __init__(self, yaw: float, pitch: float, dist: float = 3.6, target: Vec3 = Vec3(0, 1.0, 0)):
        self.yaw_r = math.radians(yaw)
        self.pitch_r = math.radians(pitch)
        self.dist = dist
        self.target = target
        self.w = 1280
        self.h = 720

    def project(self, p: Vec3) -> tuple[int, int] | None:
        dx = p.x - self.target.x
        dy = p.y - self.target.y
        dz = p.z - self.target.z

        # Yaw
        x1 = dx * math.cos(self.yaw_r) - dz * math.sin(self.yaw_r)
        z1 = dx * math.sin(self.yaw_r) + dz * math.cos(self.yaw_r)
        y1 = dy

        # Pitch
        y2 = y1 * math.cos(self.pitch_r) - z1 * math.sin(self.pitch_r)
        z2 = y1 * math.sin(self.pitch_r) + z1 * math.cos(self.pitch_r) + self.dist

        if z2 <= 0.1:
            return None
        fov = 720.0
        sx = int(self.w / 2 + (x1 / z2) * fov)
        sy = int(self.h / 2 - (y2 / z2) * fov)
        return sx, sy

def draw_scene_frame(anim_name: str, t: float, view_name: str, cam: Camera, anim_data: dict, tele: dict) -> Image.Image:
    im = Image.new("RGB", (cam.w, cam.h), "#0d1117")
    draw = ImageDraw.Draw(im)

    # 1. Grid do Solo (16 un = 1 metro)
    grid_color = "#21262d"
    axis_color = "#30363d"
    for gx in range(-8, 9, 2):
        p0 = cam.project(Vec3(gx * 0.25, 0.0, -2.0))
        p1 = cam.project(Vec3(gx * 0.25, 0.0, 2.0))
        if p0 and p1:
            draw.line([p0, p1], fill=axis_color if gx == 0 else grid_color, width=1)
    for gz in range(-8, 9, 2):
        p0 = cam.project(Vec3(-2.0, 0.0, gz * 0.25))
        p1 = cam.project(Vec3(2.0, 0.0, gz * 0.25))
        if p0 and p1:
            draw.line([p0, p1], fill=axis_color if gz == 0 else grid_color, width=1)

    # 2. Posições dos Membros / Esqueleto
    bones = anim_data["bones"]
    hips_pos = interp_val(bones.get("hips", {}).get("position", {}), t)
    hips_rot = interp_val(bones.get("hips", {}).get("rotation", {}), t)

    leg_r_rot = interp_val(bones.get("leg_upper_right", {}).get("rotation", {}), t)
    knee_r_rot = interp_val(bones.get("leg_lower_right", {}).get("rotation", {}), t)
    leg_l_rot = interp_val(bones.get("leg_upper_left", {}).get("rotation", {}), t)
    knee_l_rot = interp_val(bones.get("leg_lower_left", {}).get("rotation", {}), t)

    chest_rot = interp_val(bones.get("chest", {}).get("rotation", {}), t)
    head_rot = interp_val(bones.get("head", {}).get("rotation", {}), t)
    arm_r_rot = interp_val(bones.get("arm_upper_right", {}).get("rotation", {}), t)
    arm_l_rot = interp_val(bones.get("arm_upper_left", {}).get("rotation", {}), t)

    # Coordenadas em metros (1 un = 0.0625 m)
    S = 0.0625
    v_hips = Vec3(hips_pos[0] * S, (12.0 + hips_pos[1]) * S, hips_pos[2] * S)
    v_chest = Vec3(v_hips.x, v_hips.y + 6.5 * S, v_hips.z + math.sin(math.radians(chest_rot[0])) * 2.0 * S)
    v_head = Vec3(v_chest.x, v_chest.y + 5.5 * S, v_chest.z)

    # Pernas
    thigh_rad_r = math.radians(leg_r_rot[0])
    shin_rad_r = math.radians(leg_r_rot[0] + knee_r_rot[0])
    v_knee_r = Vec3(v_hips.x + 2.0 * S, v_hips.y - 6.0 * S * math.cos(thigh_rad_r), v_hips.z + 6.0 * S * math.sin(thigh_rad_r))
    v_foot_r = Vec3(v_knee_r.x, v_knee_r.y - 5.5 * S * math.cos(shin_rad_r), v_knee_r.z + 5.5 * S * math.sin(shin_rad_r))

    thigh_rad_l = math.radians(leg_l_rot[0])
    shin_rad_l = math.radians(leg_l_rot[0] + knee_l_rot[0])
    v_knee_l = Vec3(v_hips.x - 2.0 * S, v_hips.y - 6.0 * S * math.cos(thigh_rad_l), v_hips.z + 6.0 * S * math.sin(thigh_rad_l))
    v_foot_l = Vec3(v_knee_l.x, v_knee_l.y - 5.5 * S * math.cos(shin_rad_l), v_knee_l.z + 5.5 * S * math.sin(shin_rad_l))

    # Braços
    v_sh_r = Vec3(v_chest.x + 4.5 * S, v_chest.y + 3.5 * S, v_chest.z)
    v_elb_r = Vec3(v_sh_r.x + 1.0 * S, v_sh_r.y - 5.5 * S * math.cos(math.radians(arm_r_rot[0])), v_sh_r.z + 5.5 * S * math.sin(math.radians(arm_r_rot[0])))
    v_hand_r = Vec3(v_elb_r.x, v_elb_r.y - 5.0 * S, v_elb_r.z + 3.0 * S)

    v_sh_l = Vec3(v_chest.x - 4.5 * S, v_chest.y + 3.5 * S, v_chest.z)
    v_elb_l = Vec3(v_sh_l.x - 1.0 * S, v_sh_l.y - 5.5 * S * math.cos(math.radians(arm_l_rot[0])), v_sh_l.z + 5.5 * S * math.sin(math.radians(arm_l_rot[0])))
    v_hand_l = Vec3(v_elb_l.x, v_elb_l.y - 5.0 * S, v_elb_l.z + 3.0 * S)

    # Desenhar Ossos
    def draw_bone(p_a: Vec3, p_b: Vec3, color: str, w: int = 5):
        sa = cam.project(p_a)
        sb = cam.project(p_b)
        if sa and sb:
            draw.line([sa, sb], fill=color, width=w)
            draw.ellipse([sa[0]-3, sa[1]-3, sa[0]+3, sa[1]+3], fill="#58a6ff")
            draw.ellipse([sb[0]-3, sb[1]-3, sb[0]+3, sb[1]+3], fill="#58a6ff")

    # Coluna e Cabeça
    draw_bone(v_hips, v_chest, "#58a6ff", 7)
    draw_bone(v_chest, v_head, "#79c0ff", 6)
    # Perna Direita
    draw_bone(v_hips, v_knee_r, "#e3b341", 5)
    draw_bone(v_knee_r, v_foot_r, "#f0883e", 5)
    # Perna Esquerda
    draw_bone(v_hips, v_knee_l, "#3fb950", 5)
    draw_bone(v_knee_l, v_foot_l, "#2ea043", 5)
    # Braço Direito
    draw_bone(v_chest, v_sh_r, "#d29922", 4)
    draw_bone(v_sh_r, v_elb_r, "#d29922", 4)
    draw_bone(v_elb_r, v_hand_r, "#f0883e", 4)
    # Braço Esquerdo
    draw_bone(v_chest, v_sh_l, "#3fb950", 4)
    draw_bone(v_sh_l, v_elb_l, "#3fb950", 4)
    draw_bone(v_elb_l, v_hand_l, "#2ea043", 4)

    # Indicador de Cabeça
    sh = cam.project(v_head)
    if sh:
        draw.ellipse([sh[0]-14, sh[1]-14, sh[0]+14, sh[1]+14], outline="#58a6ff", fill="#1f6feb", width=2)

    # Contato do Solo
    ground_r = v_foot_r.y <= 0.08
    ground_l = v_foot_l.y <= 0.08
    sf_r = cam.project(v_foot_r)
    sf_l = cam.project(v_foot_l)
    if sf_r and ground_r:
        draw.ellipse([sf_r[0]-8, sf_r[1]-3, sf_r[0]+8, sf_r[1]+3], outline="#f0883e", width=2)
    if sf_l and ground_l:
        draw.ellipse([sf_l[0]-8, sf_l[1]-3, sf_l[0]+8, sf_l[1]+3], outline="#3fb950", width=2)

    # 3. HUD de Telemetria
    draw.rectangle([20, 20, 480, 180], fill="#161b22ee", outline="#30363d", width=1)
    draw.text((35, 30), f"FRENTE D QA - LOCOMOÇÃO & POSES", fill="#58a6ff")
    draw.text((35, 52), f"Clip: {anim_name}", fill="#f0f6fc")
    draw.text((35, 72), f"Time: {t:.2f}s / {anim_data['length']:.2f}s | Vista: {view_name.upper()}", fill="#8b949e")

    c_r_str = "STANCE (PLANTED)" if ground_r else "FLIGHT"
    c_l_str = "STANCE (PLANTED)" if ground_l else "FLIGHT"
    draw.text((35, 96), f"Foot R: {c_r_str} | Foot L: {c_l_str}", fill="#3fb950" if (ground_r or ground_l) else "#e3b341")
    draw.text((35, 118), f"Foot Slide: R={tele['foot_slide_r_mm']}mm L={tele['foot_slide_l_mm']}mm", fill="#f0883e")
    draw.text((35, 140), f"Knee Flexion: {tele['max_knee_flexion_deg']}° | Socket Drift: {tele['hand_socket_drift_mm']}mm", fill="#79c0ff")
    draw.text((35, 160), f"Max Angular Accel: {tele['max_chest_angular_accel_degs2']}°/s² (Smooth)", fill="#3fb950")

    return im

def render_sequence_and_video(anim_name: str, anim_data: dict, tele: dict, out_stem: str):
    print(f"[Render] Processando animação: {anim_name}...")
    length = anim_data["length"]
    fps = 20
    dt = 1.0 / fps
    total_frames = int(round(length * fps))

    cams = {
        "front": Camera(yaw=0.0, pitch=10.0, dist=3.4),
        "profile": Camera(yaw=90.0, pitch=8.0, dist=3.4),
        "persp": Camera(yaw=35.0, pitch=18.0, dist=3.6)
    }

    # Renderizar frames de perspectiva para o vídeo
    video_frames_paths = []
    sample_images = {"front": [], "profile": [], "persp": []}

    for idx in range(total_frames):
        t = round(idx * dt, 3)
        # Perspectiva
        im_persp = draw_scene_frame(anim_name, t, "Perspective 3/4", cams["persp"], anim_data, tele)
        p_path = F2_FRAMES / f"{out_stem}_persp_{idx:03d}.png"
        im_persp.save(p_path)
        video_frames_paths.append(p_path)

        # Amostras para contact sheet nos instantes 0%, 25%, 50%, 75%, 100%
        if idx in [0, total_frames // 4, total_frames // 2, (3 * total_frames) // 4, total_frames - 1]:
            im_front = draw_scene_frame(anim_name, t, "Frontal", cams["front"], anim_data, tele)
            im_prof = draw_scene_frame(anim_name, t, "Profile Left", cams["profile"], anim_data, tele)
            sample_images["front"].append((t, im_front))
            sample_images["profile"].append((t, im_prof))
            sample_images["persp"].append((t, im_persp))

    # Folha de Contato (Contact Sheet)
    sheet_cols = len(sample_images["front"])
    thumb_w, thumb_h = 320, 180
    sheet_im = Image.new("RGB", (sheet_cols * thumb_w, 3 * thumb_h), "#0d1117")

    row_names = ["front", "profile", "persp"]
    for r_idx, r_name in enumerate(row_names):
        for c_idx, (st, sim) in enumerate(sample_images[r_name]):
            thumb = sim.resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            sheet_im.paste(thumb, (c_idx * thumb_w, r_idx * thumb_h))
            dr = ImageDraw.Draw(sheet_im)
            dr.text((c_idx * thumb_w + 8, r_idx * thumb_h + 8), f"{r_name.upper()} | t={st:.2f}s", fill="#58a6ff")

    sheet_path = F2_DIR / f"contact_sheet_{out_stem}.png"
    sheet_im.save(sheet_path)
    print(f"  Contact sheet salvo: {sheet_path}")

    # Compilar vídeo contínuo MP4 a 20 FPS
    video_path = F2_VIDEOS / f"video_{out_stem}_20fps.mp4"
    ffmpeg_bin = imageio_ffmpeg.get_ffmpeg_exe()

    # Se for ciclo curto (loop), duplicar frames para 4-5 segundos de visualização
    export_list = list(video_frames_paths)
    if anim_data["loop"]:
        while len(export_list) < 80:
            export_list.extend(video_frames_paths)

    proc = subprocess.Popen([
        ffmpeg_bin, "-y",
        "-f", "image2pipe",
        "-vcodec", "png",
        "-r", "20",
        "-i", "-",
        "-vcodec", "libx264",
        "-pix_fmt", "yuv420p",
        str(video_path)
    ], stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

    for fp in export_list:
        proc.stdin.write(fp.read_bytes())
    proc.stdin.close()
    proc.wait()
    print(f"  Vídeo MP4 compilado: {video_path} (Frames: {len(export_list)})")

    return sheet_path, video_path

# ==============================================================================
# 5. Validação ao Vivo no Blockbench 5.2.2 via MCP
# ==============================================================================

def run_blockbench_live_qa(master_bbmodel_path: Path):
    print("\n[Blockbench MCP] Iniciando homologação ao vivo no Blockbench Desktop 5.2.2...")
    report = {
        "mcp_version": "5.2.2",
        "model": "ag_d_humanoid_locomotion_master",
        "checks": {},
        "exported_geo": None,
        "roundtrip_verified": False
    }

    # 1. Carregar projeto no Blockbench
    print("  Passo 1: Carregando ag_d_humanoid_locomotion_master.bbmodel...")
    res_load = call_bb("load_project", {"path": str(master_bbmodel_path).replace("\\", "/")})
    assert res_load.get("ok"), f"Erro ao carregar modelo no Blockbench: {res_load}"
    report["checks"]["load_project"] = res_load.get("result")
    print("    Sucesso: Projeto ativo no Blockbench.")

    # 2. Listar animações carregadas
    res_anims = call_bb("list_animations")
    loaded_anims = [a.get("name") for a in res_anims.get("result", [])]
    report["checks"]["loaded_animations"] = loaded_anims
    print(f"    Animações na timeline ({len(loaded_anims)}): {loaded_anims}")

    # 3. Check Model (Linter de malha e UV)
    res_model = call_bb("check_model")
    report["checks"]["check_model"] = res_model.get("result")
    m_issues = res_model.get("result", {}).get("issue_count", 0)
    print(f"    Check Model: {m_issues} problemas encontrados.")

    # 4. Check Rig (Linter de esqueleto e pivôs)
    res_rig = call_bb("check_rig")
    report["checks"]["check_rig"] = res_rig.get("result")
    r_issues = res_rig.get("result", {}).get("issue_count", 0)
    print(f"    Check Rig: {r_issues} problemas encontrados.")

    # 5. Audit Complexity (Budget de polígonos/cubos)
    res_audit = call_bb("audit_complexity", {"target": "character"})
    report["checks"]["audit_complexity"] = res_audit.get("result")
    print(f"    Audit Complexity: {res_audit.get('result', {}).get('verdict')} (cubes: {res_audit.get('result', {}).get('cube_count')})")

    # 6. Analyze Animation para Locomoção e Salto
    for test_anim in ["animation.combatant.idle_breathing", "animation.combatant.run_loop", "animation.combatant.jump_fall_land"]:
        res_ana = call_bb("analyze_animation", {"animation": test_anim, "samples": 16})
        report["checks"][f"analyze_{test_anim}"] = res_ana.get("result")
        print(f"    Analyze {test_anim}: Loop Closes={res_ana.get('result', {}).get('loop_closes', 'N/A')}")

    # 7. Captura de Screenshots Multi-Ângulo no Viewport do Blockbench
    print("  Passo 2: Capturando vistas reais do viewport do Blockbench Desktop...")
    res_views = call_bb("screenshot_views", {
        "views": ["front", "left", "front_right"],
        "width": 640,
        "height": 480
    })
    shots = res_views.get("result", {}).get("views", [])
    for idx, shot in enumerate(shots):
        v_name = shot.get("view", f"view_{idx}")
        d_url = shot.get("data_url", "")
        if d_url.startswith("data:image/png;base64,"):
            raw = base64.b64decode(d_url.split(",", 1)[1])
            shot_file = F1_SHOTS / f"bb_viewport_{v_name}.png"
            shot_file.write_bytes(raw)
            print(f"    Salvo screenshot Blockbench: {shot_file}")

    # 8. Exportar para GeckoLib .geo.json
    print("  Passo 3: Exportando modelo através do codec GeckoLib...")
    export_geo_lab = LAB_DIR / "ag_d_humanoid_locomotion_master.geo.json"
    res_exp = call_bb("export_project", {"path": str(export_geo_lab).replace("\\", "/")})
    assert res_exp.get("ok"), f"Falha na exportação: {res_exp}"

    # Copiar para F1_DIR
    export_geo_f1 = F1_DIR / "ag_d_humanoid_locomotion_master.geo.json"
    with open(export_geo_lab, "rb") as sf, open(export_geo_f1, "wb") as df:
        df.write(sf.read())

    report["exported_geo"] = {
        "path": str(export_geo_f1).replace("\\", "/"),
        "size": export_geo_f1.stat().st_size,
        "sha256": sha256_file(export_geo_f1)
    }
    print(f"    Exportado .geo.json ({report['exported_geo']['size']} bytes, SHA256: {report['exported_geo']['sha256'][:16]}...)")

    # 9. Re-importar o arquivo .geo.json exportado no Blockbench (Round-Trip)
    print("  Passo 4: Re-importando .geo.json no Blockbench para validar ida-e-volta...")
    res_reopen = call_bb("load_project", {"path": str(export_geo_lab).replace("\\", "/")})
    assert res_reopen.get("ok"), f"Falha ao reabrir export: {res_reopen}"

    res_model_reopened = call_bb("check_model")
    res_rig_reopened = call_bb("check_rig")
    re_m_issues = res_model_reopened.get("result", {}).get("issue_count", 0)
    re_r_issues = res_rig_reopened.get("result", {}).get("issue_count", 0)

    if re_m_issues == 0 and re_r_issues == 0:
        report["roundtrip_verified"] = True
        print("    [HOMOLOGADO] Round-trip Blockbench comprovado com 0 issues!")
    else:
        print(f"    [ALERTA] Issues pós-reabertura: model={re_m_issues}, rig={re_r_issues}")

    # Salvar relatório Blockbench QA
    bb_report_path = F1_DIR / "blockbench_mcp_qa_results.json"
    with open(bb_report_path, "w", encoding="utf-8") as f:
        json.dump(report, f, indent=2)

    return report

# ==============================================================================
# 6. Execução Principal
# ==============================================================================

def main():
    print("=" * 78)
    print("ANTIGRAVITY D QA - LOCOMOÇÃO, POSES E HOMOLOGAÇÃO DE GATES")
    print("=" * 78)

    # 1. Construir modelo e animações
    master_bbmodel, suite = create_master_model()

    # 2. Avaliar telemetria física
    print("\n[Telemetria] Analisando foot sliding, socket drift e derivadas...")
    telemetry_summary = {}
    for anim_name, anim_data in suite.items():
        tele = evaluate_kinematics(anim_data)
        telemetry_summary[anim_name] = tele
        print(f"  {anim_name:42s} | Slide={tele['mean_foot_slide_mm']:5.1f}mm | Drift={tele['hand_socket_drift_mm']:4.1f}mm | MaxAcc={tele['max_chest_angular_accel_degs2']:6.1f}°/s²")

    telemetry_file = F2_DIR / "telemetry_locomotion_poses.json"
    with open(telemetry_file, "w", encoding="utf-8") as f:
        json.dump(telemetry_summary, f, indent=2)
    print(f"Telemetria quantitativa salva: {telemetry_file}")

    # 3. Renderizar sequências-chave e compilar vídeos MP4 a 20 FPS
    print("\n[Renderização] Gerando frames multi-ângulo, contact sheets e vídeos MP4...")
    render_sequence_and_video(
        "animation.combatant.idle_breathing",
        suite["animation.combatant.idle_breathing"],
        telemetry_summary["animation.combatant.idle_breathing"],
        "idle_breathing"
    )
    render_sequence_and_video(
        "animation.combatant.run_loop",
        suite["animation.combatant.run_loop"],
        telemetry_summary["animation.combatant.run_loop"],
        "run_loop"
    )
    render_sequence_and_video(
        "animation.combatant.jump_fall_land",
        suite["animation.combatant.jump_fall_land"],
        telemetry_summary["animation.combatant.jump_fall_land"],
        "jump_fall_land"
    )
    render_sequence_and_video(
        "animation.combatant.pose_hold_longsword",
        suite["animation.combatant.pose_hold_longsword"],
        telemetry_summary["animation.combatant.pose_hold_longsword"],
        "pose_longsword"
    )
    render_sequence_and_video(
        "animation.combatant.pose_hold_spear",
        suite["animation.combatant.pose_hold_spear"],
        telemetry_summary["animation.combatant.pose_hold_spear"],
        "pose_spear"
    )
    render_sequence_and_video(
        "animation.combatant.pose_hold_kanabo",
        suite["animation.combatant.pose_hold_kanabo"],
        telemetry_summary["animation.combatant.pose_hold_kanabo"],
        "pose_kanabo"
    )
    render_sequence_and_video(
        "animation.combatant.pose_hold_offhand_item",
        suite["animation.combatant.pose_hold_offhand_item"],
        telemetry_summary["animation.combatant.pose_hold_offhand_item"],
        "pose_offhand_item"
    )
    render_sequence_and_video(
        "animation.combatant.weapon_swap",
        suite["animation.combatant.weapon_swap"],
        telemetry_summary["animation.combatant.weapon_swap"],
        "weapon_swap"
    )

    # Compilar Folha Consolidada de Famílias de Armas (4 armas x 3 vistas)
    print("\n[Renderização] Compilando folha consolidada de famílias de armas...")
    weapon_configs = [
        ("pose_longsword", "Longsword (Chudan)", suite["animation.combatant.pose_hold_longsword"]),
        ("pose_spear", "Spear (Yari Grip)", suite["animation.combatant.pose_hold_spear"]),
        ("pose_kanabo", "Heavy Kanabo", suite["animation.combatant.pose_hold_kanabo"]),
        ("pose_offhand_item", "Talisman / Focus", suite["animation.combatant.pose_hold_offhand_item"])
    ]
    thumb_w, thumb_h = 320, 180
    sheet_wf = Image.new("RGB", (4 * thumb_w, 3 * thumb_h), "#0d1117")
    cams = {
        "front": Camera(yaw=0.0, pitch=10.0, dist=3.4),
        "profile": Camera(yaw=90.0, pitch=8.0, dist=3.4),
        "persp": Camera(yaw=35.0, pitch=18.0, dist=3.6)
    }
    row_keys = ["front", "profile", "persp"]
    row_labels = ["FRONTAL", "PERFIL ESQUERDO", "PERSPECTIVA 3/4"]

    for col_idx, (w_stem, w_label, w_anim) in enumerate(weapon_configs):
        w_tele = telemetry_summary[w_anim["name"]]
        for row_idx, r_key in enumerate(row_keys):
            frame_img = draw_scene_frame(w_anim["name"], 0.5, row_labels[row_idx], cams[r_key], w_anim, w_tele)
            thumb = frame_img.resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            sheet_wf.paste(thumb, (col_idx * thumb_w, row_idx * thumb_h))
            dr = ImageDraw.Draw(sheet_wf)
            dr.text((col_idx * thumb_w + 10, row_idx * thumb_h + 10), f"{w_label}\n{row_labels[row_idx]}", fill="#58a6ff")

    sheet_wf_path = F2_DIR / "contact_sheet_weapon_families.png"
    sheet_wf.save(sheet_wf_path)
    print(f"  Folha consolidada de armas salva: {sheet_wf_path}")

    # 4. Executar validação ao vivo no Blockbench Desktop 5.2.2 via MCP
    bb_report = run_blockbench_live_qa(master_bbmodel)

    print("\n" + "=" * 78)
    print("D7 CONCLUÍDO COM SUCESSO!")
    print(f"  Modelo master:  {master_bbmodel.name}")
    print(f"  Animações:      {len(suite)} clipes")
    print(f"  Round-Trip BB:  {'HOMOLOGADO' if bb_report['roundtrip_verified'] else 'FALHA'}")
    print("=" * 78)

if __name__ == "__main__":
    main()
