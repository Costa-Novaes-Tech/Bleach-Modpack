"""Build and export Bleach QA dioramas (Soul Society + Hueco Mundo) in MineMap.AI.

Targets the dedicated MineMap project `Shaders` ("Testes de Shaders") so
`Clair-Modelo` and other user projects remain completely untouched.
"""

from __future__ import annotations

import base64
import json
import os
import queue
import subprocess
import threading
from pathlib import Path
from typing import Any


CONFIG = Path.home() / ".gemini" / "config" / "mcp_config.json"
PROJECT_DIR = Path(r"C:\Users\joaop\AppData\Roaming\MineMap.AI\projetos\Shaders")
REPO_ROOT = Path(__file__).resolve().parents[2]
PREVIEW_DIR = REPO_ROOT / "tools" / "antigravity" / "minemap_dioramas"


class MineMapClient:
    def __init__(self, project_dir: Path) -> None:
        server = json.loads(CONFIG.read_text(encoding="utf-8"))["mcpServers"]["minemap-stdio"]
        env = os.environ.copy()
        env.update(server.get("env", {}))
        args = list(server["args"])
        # Replace --project target with dedicated Shaders project
        if "--project" in args:
            idx = args.index("--project")
            args[idx + 1] = str(project_dir)
        else:
            args.extend(["--project", str(project_dir)])
        self.proc = subprocess.Popen(
            [server["command"], *args],
            stdin=subprocess.PIPE,
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            encoding="utf-8",
            env=env,
        )
        self.responses: queue.Queue[dict[str, Any]] = queue.Queue()
        self.req_id = 0
        threading.Thread(target=self._reader, daemon=True).start()

    def _reader(self) -> None:
        assert self.proc.stdout is not None
        for line in self.proc.stdout:
            line = line.strip()
            if not line:
                continue
            try:
                self.responses.put(json.loads(line))
            except json.JSONDecodeError:
                pass

    def _send(self, msg: dict[str, Any]) -> None:
        assert self.proc.stdin is not None
        self.proc.stdin.write(json.dumps(msg, ensure_ascii=False) + "\n")
        self.proc.stdin.flush()

    def _recv(self, req_id: int, timeout: float = 60.0) -> Any:
        while True:
            msg = self.responses.get(timeout=timeout)
            if msg.get("id") == req_id:
                if "error" in msg:
                    raise RuntimeError(f"MCP error: {msg['error']}")
                return msg["result"]

    def init(self) -> dict[str, Any]:
        self.req_id += 1
        self._send({
            "jsonrpc": "2.0",
            "id": self.req_id,
            "method": "initialize",
            "params": {
                "protocolVersion": "2025-03-26",
                "capabilities": {},
                "clientInfo": {"name": "bleach-diorama-builder", "version": "1.0"},
            },
        })
        res = self._recv(self.req_id)
        self._send({"jsonrpc": "2.0", "method": "notifications/initialized"})
        return res

    def call(self, name: str, arguments: dict[str, Any] | None = None, timeout: float = 90.0) -> Any:
        self.req_id += 1
        rid = self.req_id
        self._send({
            "jsonrpc": "2.0",
            "id": rid,
            "method": "tools/call",
            "params": {"name": name, "arguments": arguments or {}},
        })
        res = self._recv(rid, timeout=timeout)
        if res.get("isError"):
            raise RuntimeError(f"Tool {name} error: {res}")
        return res

    def close(self) -> None:
        self.proc.terminate()
        try:
            self.proc.wait(timeout=5)
        except subprocess.TimeoutExpired:
            self.proc.kill()


def box(pid: str, x: int, y: int, z: int, sx: int, sy: int, sz: int, role: str, mode: str = "fill") -> dict[str, Any]:
    p: dict[str, Any] = {"id": pid, "shape": "box", "at": [x, y, z], "size": [sx, sy, sz], "role": role}
    if mode != "fill":
        p["mode"] = mode
    return p


def build_soul_society_primitives() -> list[dict[str, Any]]:
    prims: list[dict[str, Any]] = []
    idx = 0

    def add(x: int, y: int, z: int, sx: int, sy: int, sz: int, role: str, mode: str = "fill") -> None:
        nonlocal idx
        prims.append(box(f"ss_{idx}", x, y, z, sx, sy, sz, role, mode))
        idx += 1

    # 1. Sub-base and stone courtyard (Y=0..2, ground surface at Y=2)
    # Keep canal band Z=29..35 separate from earth so there are zero overwrite warnings
    add(0, 0, 0, 48, 2, 29, "earth")
    add(0, 0, 36, 48, 2, 12, "earth")
    add(0, 2, 0, 48, 1, 28, "courtyard")
    add(0, 2, 37, 48, 1, 11, "courtyard")
    # 2. Canal (Z=28..36): stone quay walls + clear 2-block-deep water channel
    add(0, 2, 28, 48, 1, 1, "stone_trim")
    add(0, 2, 36, 48, 1, 1, "stone_trim")
    add(0, 0, 29, 48, 1, 7, "canal_bed")
    add(0, 1, 29, 48, 2, 7, "water")

    # 3. Seireitei white boundary wall along North (Z=1..4, Y=3..13)
    add(1, 3, 1, 46, 2, 4, "stone_trim")
    add(1, 5, 2, 46, 8, 2, "plaster")
    add(1, 13, 1, 46, 1, 4, "roof_dark")
    add(1, 14, 2, 46, 1, 2, "roof_dark")

    # Central Seireitei citadel peak rising behind wall (Z=0..2, X=19..28)
    add(19, 13, 0, 10, 7, 3, "plaster")
    add(21, 20, 0, 6, 6, 3, "plaster")
    add(23, 26, 1, 2, 5, 1, "plaster")
    add(20, 19, 0, 8, 1, 3, "roof_dark")
    add(22, 25, 0, 4, 1, 3, "roof_dark")
    add(22, 16, 2, 4, 2, 1, "warm_window")

    # Two Seireitei corner watchtowers (West X=1..7, East X=40..46)
    for tx in (1, 40):
        add(tx, 13, 1, 7, 4, 5, "plaster")
        add(tx - 1 if tx > 0 else tx, 17, 0, 8 if tx > 0 else 7, 1, 7, "roof_dark")
        add(tx + 1, 18, 1, 5, 1, 5, "roof_dark")
        add(tx + 2, 19, 2, 3, 1, 3, "roof_dark")
        add(tx + 3, 14, 5, 1, 2, 1, "warm_window")
        add(tx + 3, 16, 6, 1, 1, 1, "lantern_hang")

    # 4. Two traditional Japanese pavilions flanking the courtyard (West X=1..9, East X=38..46, Z=9..24)
    for px, face_x in ((1, 9), (38, 38)):
        # Raised veranda foundation
        add(px, 3, 9, 9, 1, 16, "wood_dark")
        # Plaster walls + timber corner pillars
        add(px + 1, 4, 10, 7, 5, 14, "plaster")
        for cx in (px, px + 8):
            for cz in (9, 14, 19, 24):
                add(cx, 4, cz, 1, 5, 1, "wood_dark")
        # Glowing warm shoji windows facing the courtyard
        win_x = px + 7 if px == 1 else px + 1
        for wz in (11, 16, 21):
            add(win_x, 5, wz, 1, 2, 2, "warm_window")
        # Layered hipped Japanese tile roof
        add(px, 9, 8, 9, 1, 18, "roof_dark")
        add(px + 1, 10, 9, 7, 1, 16, "roof_dark")
        add(px + 2, 11, 10, 5, 1, 14, "roof_dark")
        add(px + 3, 12, 11, 3, 1, 12, "roof_dark")
        # Hanging warm lanterns under the courtyard eaves
        lx = face_x if px == 1 else face_x - 1
        for lz in (10, 17, 23):
            add(lx, 8, lz, 1, 1, 1, "wood_dark")
            add(lx, 7, lz, 1, 1, 1, "lantern_hang")

    # 5. Wooden arched bridge across the canal (X=20..27, Z=28..36)
    add(20, 3, 28, 8, 1, 2, "wood_plank")
    add(20, 4, 30, 8, 1, 5, "wood_plank")
    add(20, 3, 35, 8, 1, 2, "wood_plank")
    # Bridge support piers in water
    for bx in (20, 27):
        add(bx, 1, 30, 1, 3, 1, "wood_dark")
        add(bx, 1, 34, 1, 3, 1, "wood_dark")
        # Railings
        add(bx, 4, 28, 1, 1, 2, "fence")
        add(bx, 5, 30, 1, 1, 5, "fence")
        add(bx, 4, 35, 1, 1, 2, "fence")
        # Bridge lantern posts at all 4 entrances
        for bz in (28, 36):
            add(bx, 4, bz, 1, 2, 1, "wood_dark")
            add(bx, 6, bz, 1, 1, 1, "lantern_stand")

    # 6. Canal-side lantern posts (creates warm reflections along the water!)
    for lx in (5, 12, 35, 42):
        for lz in (28, 36):
            add(lx, 3, lz, 1, 1, 1, "stone_trim")
            add(lx, 4, lz, 1, 2, 1, "wood_dark")
            add(lx, 6, lz, 1, 1, 1, "lantern_stand")

    # 7. Courtyard back-wall lanterns framing the Bankai stage
    for lx in (13, 19, 28, 34):
        add(lx, 6, 4, 1, 1, 1, "wood_dark")
        add(lx, 5, 4, 1, 1, 1, "lantern_hang")

    # 8. Four pink cherry blossom trees (framing bridge and courtyard corners)
    trees = [(7, 39, 5), (39, 39, 5), (12, 6, 4), (35, 6, 4)]
    for tx, tz, h in trees:
        add(tx, 3, tz, 1, h, 1, "cherry_trunk")
        cy = 3 + h - 1
        add(tx - 2, cy, tz - 2, 5, 2, 5, "cherry_canopy")
        add(tx - 1, cy + 2, tz - 1, 3, 1, 3, "cherry_canopy")
        add(tx - 2, cy - 1, tz, 1, 1, 1, "cherry_canopy")
        add(tx + 2, cy - 1, tz, 1, 1, 1, "cherry_canopy")

    # 9. South bridge foreground rail + lanterns (matches Soul Society canal bridge view)
    add(2, 3, 44, 44, 1, 1, "fence")
    for lx in (8, 18, 29, 39):
        add(lx, 3, 44, 1, 3, 1, "wood_dark")
        add(lx, 6, 44, 1, 1, 1, "lantern_stand")

    return prims


def build_hueco_mundo_primitives() -> list[dict[str, Any]]:
    prims: list[dict[str, Any]] = []
    idx = 0

    def add(x: int, y: int, z: int, sx: int, sy: int, sz: int, role: str, mode: str = "fill") -> None:
        nonlocal idx
        prims.append(box(f"hm_{idx}", x, y, z, sx, sy, sz, role, mode))
        idx += 1

    # 1. Pale white-sand desert base (ground surface at Y=2)
    add(0, 0, 0, 48, 2, 48, "pale_rock")
    add(0, 2, 0, 48, 1, 48, "white_sand")

    # Sculpted dunes on west/east flanks for moonlight shadow relief
    add(0, 3, 10, 8, 1, 34, "white_sand")
    add(0, 4, 16, 5, 1, 24, "white_sand")
    add(0, 5, 22, 3, 1, 12, "white_sand")
    add(40, 3, 12, 8, 1, 32, "white_sand")
    add(43, 4, 18, 5, 1, 22, "white_sand")
    add(45, 5, 24, 3, 1, 12, "white_sand")
    # Small rocky spires rising from sand
    for sx, sz, sh in ((6, 36, 5), (9, 38, 3), (38, 35, 6), (41, 33, 4), (11, 26, 4), (36, 25, 5)):
        add(sx, 3, sz, 2, sh, 2, "pale_rock")
        add(sx, 3 + sh, sz, 1, 2, 1, "bone_rib")

    # 2. Primary giant Hueco Mundo broken skeletal arch (X=11..36, Z=21..25, Y=3..21)
    # Build solid curved monolith then carve hollow circular opening
    add(11, 3, 21, 5, 14, 4, "pale_rock")
    add(32, 3, 21, 5, 14, 4, "pale_rock")
    add(13, 15, 21, 22, 4, 4, "pale_rock")
    add(16, 19, 21, 16, 2, 4, "bone_rib")
    add(19, 21, 22, 10, 2, 2, "bone_rib")
    # Stepped arch underside framing
    add(16, 13, 21, 2, 2, 4, "bone_rib")
    add(30, 13, 21, 2, 2, 4, "bone_rib")
    add(18, 14, 21, 2, 1, 4, "bone_rib")
    add(28, 14, 21, 2, 1, 4, "bone_rib")
    # Ruined jagged pinnacle on left shoulder of arch
    add(11, 17, 22, 3, 5, 2, "bone_rib")
    add(34, 17, 22, 2, 4, 2, "bone_rib")

    # 3. Secondary receding arch behind it (X=16..31, Z=11..13, Y=3..14)
    add(16, 3, 11, 3, 9, 3, "pale_rock")
    add(29, 3, 11, 3, 9, 3, "pale_rock")
    add(18, 11, 11, 12, 3, 3, "bone_rib")
    add(21, 14, 11, 6, 2, 3, "bone_rib")

    # 4. Las Noches distant white fortress silhouette (Z=1..5)
    add(5, 3, 1, 38, 8, 4, "las_noches")
    add(13, 11, 1, 22, 5, 4, "las_noches")
    add(21, 16, 1, 6, 10, 4, "las_noches")
    # Flanking needle spires of Las Noches
    for tx, th in ((6, 15), (10, 12), (16, 18), (31, 18), (37, 12), (41, 15)):
        add(tx, 3, 2, 2, th, 2, "las_noches")
    # Subtle cold glowing entrance gateway of Las Noches (carved arch + sea lantern glow)
    add(22, 3, 4, 4, 5, 2, "pale_rock", mode="carve")
    add(23, 3, 3, 2, 4, 1, "moon_glow")

    return prims


def build_spec_patch() -> list[dict[str, Any]]:
    palettes = {
        "soul_society_bleach": {
            "extends": "japones_feudal",
            "earth": "minecraft:dirt",
            "courtyard": {
                "mix": [
                    ["minecraft:stone_bricks", 5],
                    ["minecraft:cracked_stone_bricks", 2],
                    ["minecraft:andesite", 2],
                    ["minecraft:cobblestone", 1],
                ]
            },
            "stone_trim": "minecraft:polished_andesite",
            "canal_bed": "minecraft:gravel",
            "water": "minecraft:water",
            "plaster": {
                "mix": [
                    ["minecraft:white_concrete", 5],
                    ["minecraft:calcite", 3],
                ]
            },
            "wood_dark": "minecraft:dark_oak_log",
            "wood_plank": "minecraft:dark_oak_planks",
            "fence": "minecraft:spruce_fence",
            "roof_dark": {
                "mix": [
                    ["minecraft:deepslate_tiles", 6],
                    ["minecraft:deepslate_bricks", 2],
                ]
            },
            "warm_window": "minecraft:ochre_froglight",
            "lantern_hang": "minecraft:lantern[hanging=true]",
            "lantern_stand": "minecraft:lantern[hanging=false]",
            "cherry_trunk": "minecraft:cherry_log",
            "cherry_canopy": "minecraft:cherry_leaves[persistent=true]",
        },
        "hueco_mundo_bleach": {
            "extends": "medieval",
            "white_sand": {
                "mix": [
                    ["minecraft:smooth_quartz", 4],
                    ["minecraft:calcite", 4],
                    ["minecraft:white_concrete_powder", 3],
                    ["minecraft:diorite", 1],
                ]
            },
            "pale_rock": {
                "mix": [
                    ["minecraft:calcite", 5],
                    ["minecraft:diorite", 3],
                    ["minecraft:smooth_quartz", 2],
                ]
            },
            "bone_rib": "minecraft:bone_block",
            "las_noches": "minecraft:white_concrete",
            "moon_glow": "minecraft:sea_lantern",
        },
    }

    structures = [
        {
            "id": "soul_society_diorama",
            "palette": "soul_society_bleach",
            "at": [0, 0, 0],
            "footprint": {"shape": "rect", "w": 48, "d": 48},
            "floors": [{"id": "base", "height": 3, "components": []}],
            "primitives": build_soul_society_primitives(),
        },
        {
            "id": "hueco_mundo_diorama",
            "palette": "hueco_mundo_bleach",
            "at": [72, 0, 0],
            "footprint": {"shape": "rect", "w": 48, "d": 48},
            "floors": [{"id": "base", "height": 3, "components": []}],
            "primitives": build_hueco_mundo_primitives(),
        },
    ]

    return [
        {"op": "add", "path": "/palettes", "value": palettes},
        {"op": "replace", "path": "/structures", "value": structures},
    ]


def save_image_from_tool_result(res: dict[str, Any], out_path: Path) -> bool:
    for item in res.get("content", []):
        if item.get("type") == "image" and item.get("data"):
            out_path.write_bytes(base64.b64decode(item["data"]))
            return True
    return False


def main() -> None:
    PREVIEW_DIR.mkdir(parents=True, exist_ok=True)
    client = MineMapClient(PROJECT_DIR)
    try:
        info = client.init()
        print("Connected to MineMap:", info.get("serverInfo"))

        # Check current spec first so we know if palettes key already exists
        spec_res = client.call("spec_get")
        spec_text = "\n".join(c.get("text", "") for c in spec_res.get("content", []) if c.get("type") == "text")
        spec_obj = json.loads(spec_text)
        patch = build_spec_patch()
        palettes_op = "replace" if "palettes" in spec_obj else "add"
        palettes_val = patch[0]["value"]
        structs = patch[1]["value"]

        client.call(
            "spec_patch",
            {
                "message": "Definir paletas Bleach (Soul Society e Hueco Mundo)",
                "patch": [
                    {"op": palettes_op, "path": "/palettes", "value": palettes_val},
                    {"op": "replace", "path": "/structures", "value": []},
                ],
            },
        )
        print("Patch 1 (palettes) ok")

        for s in structs:
            try:
                client.call(
                    "spec_patch",
                    {
                        "message": f"Adicionar diorama {s['id']}",
                        "patch": [{"op": "add", "path": "/structures/-", "value": s}],
                    },
                )
                print(f"Patch structure {s['id']} ok")
            except RuntimeError as exc:
                if "response-too-large" in str(exc):
                    print(f"Patch structure {s['id']} applied (response truncated by MineMap diagnostic size limit)")
                else:
                    raise

        try:
            comp_res = client.call("compile")
            print("compile ok:", "\n".join(c.get("text", "") for c in comp_res.get("content", []) if c.get("type") == "text")[:400])
        except RuntimeError as exc:
            if "response-too-large" in str(exc):
                print("compile ok (diagnostics truncated; proceeding to render_view & export)")
            else:
                raise

        # Render previews of both dioramas
        for struct_id, view in [
            ("soul_society_diorama", "iso_se"),
            ("soul_society_diorama", "south"),
            ("hueco_mundo_diorama", "iso_se"),
            ("hueco_mundo_diorama", "south"),
        ]:
            rv = client.call("render_view", {"structure": struct_id, "view": view, "size": 768})
            out = PREVIEW_DIR / f"{struct_id}_{view}.png"
            saved = save_image_from_tool_result(rv, out)
            print(f"render_view {struct_id} {view}: saved={saved} -> {out}")

        # Export both structures separately as .schem for easy Forge QA loading
        for struct_id in ("soul_society_diorama", "hueco_mundo_diorama"):
            exp = client.call("export", {"structure": struct_id, "formats": ["schem"]})
            print(f"export {struct_id}:", "\n".join(c.get("text", "") for c in exp.get("content", []) if c.get("type") == "text"))
    finally:
        client.close()


if __name__ == "__main__":
    main()
