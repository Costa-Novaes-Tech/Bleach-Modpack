"""Gerador e validador de efeitos e projetos do Photon 1.1.17 (NBT GZIP nativo).
Cria os três efeitos originais de laboratório F1:
1. fx_f1_sword_trail_short (.fx e .fxproj)
2. fx_f1_projectile_impact (.fx e .fxproj)
3. fx_f1_transformation_aura (.fx e .fxproj)
Valida a reabertura determinística (deserialização NBT).
"""
import io, gzip, struct, hashlib, json
from pathlib import Path

TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_BYTE_ARRAY = 7
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10
TAG_INT_ARRAY = 11
TAG_LONG_ARRAY = 12

class NbtWriter:
    def __init__(self):
        self.buf = io.BytesIO()

    def write_tag(self, tag_type, name, val):
        self.buf.write(struct.pack('>b', tag_type))
        name_bytes = name.encode('utf-8')
        self.buf.write(struct.pack('>H', len(name_bytes)))
        self.buf.write(name_bytes)
        self._write_payload(tag_type, val)

    def _write_payload(self, tag_type, val):
        if tag_type == TAG_BYTE:
            self.buf.write(struct.pack('>b', int(val)))
        elif tag_type == TAG_SHORT:
            self.buf.write(struct.pack('>h', int(val)))
        elif tag_type == TAG_INT:
            self.buf.write(struct.pack('>i', int(val)))
        elif tag_type == TAG_LONG:
            self.buf.write(struct.pack('>q', int(val)))
        elif tag_type == TAG_FLOAT:
            self.buf.write(struct.pack('>f', float(val)))
        elif tag_type == TAG_DOUBLE:
            self.buf.write(struct.pack('>d', float(val)))
        elif tag_type == TAG_STRING:
            b = str(val).encode('utf-8')
            self.buf.write(struct.pack('>H', len(b)))
            self.buf.write(b)
        elif tag_type == TAG_COMPOUND:
            for k, (t, v) in val.items():
                self.write_tag(t, k, v)
            self.buf.write(struct.pack('>b', TAG_END))
        elif tag_type == TAG_LIST:
            elem_type, items = val
            self.buf.write(struct.pack('>b', elem_type))
            self.buf.write(struct.pack('>i', len(items)))
            for item in items:
                self._write_payload(elem_type, item)
        else:
            raise NotImplementedError(f"Tag type {tag_type} not implemented")

    def get_compressed(self):
        raw = self.buf.getvalue()
        out = io.BytesIO()
        with gzip.GzipFile(fileobj=out, mode='wb') as gz:
            gz.write(raw)
        return out.getvalue()

def serialize_compound_gzip(root_name, compound_dict):
    writer = NbtWriter()
    writer.write_tag(TAG_COMPOUND, root_name, compound_dict)
    return writer.get_compressed()

class NbtReader:
    def __init__(self, data_bytes):
        if data_bytes[:2] == b'\x1f\x8b':
            data_bytes = gzip.decompress(data_bytes)
        self.buf = io.BytesIO(data_bytes)

    def read_tag(self):
        t_raw = self.buf.read(1)
        if not t_raw:
            return TAG_END, "", None
        t = struct.unpack('>b', t_raw)[0]
        if t == TAG_END:
            return TAG_END, "", None
        name_len = struct.unpack('>H', self.buf.read(2))[0]
        name = self.buf.read(name_len).decode('utf-8')
        val = self._read_payload(t)
        return t, name, val

    def _read_payload(self, t):
        if t == TAG_BYTE: return struct.unpack('>b', self.buf.read(1))[0]
        if t == TAG_SHORT: return struct.unpack('>h', self.buf.read(2))[0]
        if t == TAG_INT: return struct.unpack('>i', self.buf.read(4))[0]
        if t == TAG_LONG: return struct.unpack('>q', self.buf.read(8))[0]
        if t == TAG_FLOAT: return struct.unpack('>f', self.buf.read(4))[0]
        if t == TAG_DOUBLE: return struct.unpack('>d', self.buf.read(8))[0]
        if t == TAG_STRING:
            l = struct.unpack('>H', self.buf.read(2))[0]
            return self.buf.read(l).decode('utf-8')
        if t == TAG_COMPOUND:
            comp = {}
            while True:
                sub_t, sub_name, sub_val = self.read_tag()
                if sub_t == TAG_END: break
                comp[sub_name] = (sub_t, sub_val)
            return comp
        if t == TAG_LIST:
            elem_t = struct.unpack('>b', self.buf.read(1))[0]
            count = struct.unpack('>i', self.buf.read(4))[0]
            items = []
            for _ in range(count):
                items.append(self._read_payload(elem_t))
            return (elem_t, items)
        raise NotImplementedError(f"Tag {t}")

def serialize_compound_uncompressed(root_name, compound_dict):
    writer = NbtWriter()
    writer.write_tag(TAG_COMPOUND, root_name, compound_dict)
    return writer.buf.getvalue()

def read_nbt_compound(raw_bytes):
    if raw_bytes[:2] == b"\x1f\x8b":
        raw_bytes = gzip.decompress(raw_bytes)
    r = NbtReader(gzip.compress(raw_bytes))
    return r.read_tag()

def nbt_const(val):
    tag_t = TAG_FLOAT if isinstance(val, float) else TAG_INT
    return {
        "_type": (TAG_STRING, "Constant"),
        "number": (tag_t, val),
    }

def nbt_color(argb_hex):
    signed_val = int.from_bytes(bytes.fromhex(argb_hex), "big", signed=True)
    return {
        "_type": (TAG_STRING, "Color"),
        "number": (TAG_INT, signed_val),
    }

def nbt_nf3(x, y, z):
    return {
        "x": (TAG_COMPOUND, nbt_const(x)),
        "y": (TAG_COMPOUND, nbt_const(y)),
        "z": (TAG_COMPOUND, nbt_const(z)),
    }

def nbt_gradient(stops):
    a_vals, r_vals, g_vals, b_vals = [], [], [], []
    for t, r, g, b, a in stops:
        t_f = float(t)
        a_vals.extend([t_f, float(a)])
        r_vals.extend([t_f, float(r)])
        g_vals.extend([t_f, float(g)])
        b_vals.extend([t_f, float(b)])
    return {
        "_type": (TAG_STRING, "Gradient"),
        "a": (TAG_LIST, (TAG_FLOAT, a_vals)),
        "r": (TAG_LIST, (TAG_FLOAT, r_vals)),
        "g": (TAG_LIST, (TAG_FLOAT, g_vals)),
        "b": (TAG_LIST, (TAG_FLOAT, b_vals)),
    }

def nbt_transform(pos=(0.0, 0.0, 0.0), scale=(1.0, 1.0, 1.0)):
    return {
        "localPosition": (TAG_COMPOUND, {"x": (TAG_FLOAT, pos[0]), "y": (TAG_FLOAT, pos[1]), "z": (TAG_FLOAT, pos[2])}),
        "localRotation": (TAG_COMPOUND, {"x": (TAG_FLOAT, 0.0), "y": (TAG_FLOAT, 0.0), "z": (TAG_FLOAT, 0.0), "w": (TAG_FLOAT, 1.0)}),
        "localScale": (TAG_COMPOUND, {"x": (TAG_FLOAT, scale[0]), "y": (TAG_FLOAT, scale[1]), "z": (TAG_FLOAT, scale[2])}),
    }

def nbt_material(texture_resloc, cull=0):
    return {
        "cull": (TAG_BYTE, cull),
        "depthTest": (TAG_BYTE, 1),
        "depthMask": (TAG_BYTE, 0),
        "material": (TAG_COMPOUND, {
            "_type": (TAG_STRING, "TextureMaterial"),
            "texture": (TAG_STRING, texture_resloc),
            "discardThreshold": (TAG_FLOAT, 0.01),
        }),
    }

def nbt_fullbright_lights():
    return {
        "enable": (TAG_BYTE, 1),
        "skyLight": (TAG_COMPOUND, nbt_const(15.0)),
        "blockLight": (TAG_COMPOUND, nbt_const(15.0)),
    }

def wrap_fx(fx_objects):
    return {
        "mainFX": (TAG_COMPOUND, {
            "fxObjects": (TAG_LIST, (TAG_COMPOUND, fx_objects)),
        }),
        "subFXs": (TAG_COMPOUND, {}),
    }

def make_fx_and_proj(fx_objects):
    fx_body = wrap_fx(fx_objects)
    fx_compound = {
        "_version": (TAG_INT, 1),
        "fx": (TAG_COMPOUND, fx_body),
    }
    fxproj_compound = {
        "_version": (TAG_INT, 1),
        "resources": (TAG_COMPOUND, {
            "ldlib.gui.editor.group.colors": (TAG_COMPOUND, {}),
            "curves": (TAG_COMPOUND, {}),
            "gradients": (TAG_COMPOUND, {}),
        }),
        "fx": (TAG_COMPOUND, fx_body),
    }
    return fx_compound, fxproj_compound

def create_effects():
    root = Path('.').resolve()
    target_dir_fx = root / "build/visual-lab/profiles/photon/ldlib/assets/photon/fx"
    target_dir_proj = root / "build/visual-lab/profiles/photon/ldlib/projects/fxproj"
    target_dir_models = root / "tools/models/lab/photon"
    target_dir_fx.mkdir(parents=True, exist_ok=True)
    target_dir_proj.mkdir(parents=True, exist_ok=True)
    target_dir_models.mkdir(parents=True, exist_ok=True)

    # Remove stale Cycle-2 gzip .fxproj from runtime fx dir (projects belong in ldlib/projects/fxproj/)
    for stale_proj in target_dir_fx.glob("fx_f1_*.fxproj"):
        stale_proj.unlink()

    # 1. Rastro curto de espada (TrailEmitter siguiendo entidade)
    trail_obj = {
        "_type": (TAG_STRING, "trail"),
        "_version": (TAG_INT, 1),
        "name": (TAG_STRING, "sword_trail_ribbon"),
        "visible": (TAG_BYTE, 1),
        "delay": (TAG_INT, 0),
        "transform": (TAG_COMPOUND, nbt_transform(pos=(0.0, 0.0, 0.0))),
        "config": (TAG_COMPOUND, {
            "duration": (TAG_INT, 40),
            "looping": (TAG_BYTE, 0),
            "startDelay": (TAG_INT, 0),
            "time": (TAG_INT, 16),
            "minVertexDistance": (TAG_FLOAT, 0.05),
            "smoothInterpolation": (TAG_BYTE, 1),
            "calculateSmoothByShader": (TAG_BYTE, 0),
            "parallelRendering": (TAG_BYTE, 0),
            "uvMode": (TAG_STRING, "Stretch"),
            "widthOverTrail": (TAG_COMPOUND, nbt_const(0.55)),
            "colorOverTrail": (TAG_COMPOUND, nbt_gradient([
                (0.0, 0.75, 0.98, 1.0, 1.0),
                (0.55, 0.20, 0.78, 1.0, 0.92),
                (1.0, 0.08, 0.35, 1.0, 0.0),
            ])),
            "material": (TAG_COMPOUND, nbt_material("photon:textures/particle/laser.png", cull=0)),
            "lights": (TAG_COMPOUND, nbt_fullbright_lights()),
            "renderer": (TAG_COMPOUND, {
                "layer": (TAG_STRING, "Translucent"),
                "bloomEffect": (TAG_BYTE, 0),
            }),
        }),
    }
    fx_trail_compound, fxproj_trail_compound = make_fx_and_proj([trail_obj])

    # 2. Impacto de projetil (ParticleEmitter one-shot burst)
    impact_obj = {
        "_type": (TAG_STRING, "particle"),
        "_version": (TAG_INT, 1),
        "name": (TAG_STRING, "impact_burst_emitter"),
        "visible": (TAG_BYTE, 1),
        "delay": (TAG_INT, 0),
        "transform": (TAG_COMPOUND, nbt_transform(pos=(0.0, 0.0, 0.0))),
        "config": (TAG_COMPOUND, {
            "duration": (TAG_INT, 24),
            "looping": (TAG_BYTE, 0),
            "startDelay": (TAG_COMPOUND, nbt_const(0.0)),
            "startLifetime": (TAG_COMPOUND, nbt_const(16.0)),
            "startSpeed": (TAG_COMPOUND, nbt_const(0.28)),
            "startSize": (TAG_COMPOUND, nbt_nf3(0.45, 0.45, 0.45)),
            "startRotation": (TAG_COMPOUND, nbt_nf3(0.0, 0.0, 0.0)),
            "startColor": (TAG_COMPOUND, nbt_color("FFFFCC33")),
            "simulationSpace": (TAG_STRING, "World"),
            "maxParticles": (TAG_INT, 300),
            "emission": (TAG_COMPOUND, {
                "emissionRate": (TAG_COMPOUND, nbt_const(0.0)),
                "emissionMode": (TAG_STRING, "Exacting"),
                "bursts": (TAG_LIST, (TAG_COMPOUND, [{
                    "time": (TAG_INT, 0),
                    "count": (TAG_COMPOUND, nbt_const(64)),
                    "cycles": (TAG_INT, 1),
                    "interval": (TAG_INT, 1),
                    "probability": (TAG_FLOAT, 1.0),
                }])),
            }),
            "shape": (TAG_COMPOUND, {
                "shape": (TAG_COMPOUND, {
                    "_type": (TAG_STRING, "sphere"),
                    "radius": (TAG_FLOAT, 0.22),
                    "radiusThickness": (TAG_FLOAT, 1.0),
                    "arc": (TAG_FLOAT, 360.0),
                }),
            }),
            "material": (TAG_COMPOUND, nbt_material("photon:textures/particle/ring.png", cull=0)),
            "lights": (TAG_COMPOUND, nbt_fullbright_lights()),
            "colorOverLifetime": (TAG_COMPOUND, {
                "enable": (TAG_BYTE, 1),
                "color": (TAG_COMPOUND, nbt_gradient([
                    (0.0, 1.0, 0.94, 0.45, 1.0),
                    (0.5, 1.0, 0.52, 0.12, 0.92),
                    (1.0, 0.85, 0.18, 0.04, 0.0),
                ])),
            }),
            "renderer": (TAG_COMPOUND, {
                "layer": (TAG_STRING, "Translucent"),
                "renderMode": (TAG_STRING, "Billboard"),
                "bloomEffect": (TAG_BYTE, 0),
            }),
        }),
    }
    fx_impact_compound, fxproj_impact_compound = make_fx_and_proj([impact_obj])

    # 3. Aura de transformacao (ParticleEmitter looping + velocidade ascendente em cilindro)
    aura_obj = {
        "_type": (TAG_STRING, "particle"),
        "_version": (TAG_INT, 1),
        "name": (TAG_STRING, "transformation_aura_emitter"),
        "visible": (TAG_BYTE, 1),
        "delay": (TAG_INT, 0),
        "transform": (TAG_COMPOUND, nbt_transform(pos=(0.0, 0.0, 0.0))),
        "config": (TAG_COMPOUND, {
            "duration": (TAG_INT, 60),
            "looping": (TAG_BYTE, 1),
            "startDelay": (TAG_COMPOUND, nbt_const(0.0)),
            "startLifetime": (TAG_COMPOUND, nbt_const(24.0)),
            "startSpeed": (TAG_COMPOUND, nbt_const(0.12)),
            "startSize": (TAG_COMPOUND, nbt_nf3(0.36, 0.36, 0.36)),
            "startRotation": (TAG_COMPOUND, nbt_nf3(0.0, 0.0, 0.0)),
            "startColor": (TAG_COMPOUND, nbt_color("FFFFE040")),
            "simulationSpace": (TAG_STRING, "World"),
            "maxParticles": (TAG_INT, 400),
            "emission": (TAG_COMPOUND, {
                "emissionRate": (TAG_COMPOUND, nbt_const(4.0)),
                "emissionMode": (TAG_STRING, "Exacting"),
                "bursts": (TAG_LIST, (TAG_COMPOUND, [])),
            }),
            "shape": (TAG_COMPOUND, {
                "shape": (TAG_COMPOUND, {
                    "_type": (TAG_STRING, "cylinder"),
                    "radius": (TAG_FLOAT, 0.72),
                    "radiusThickness": (TAG_FLOAT, 0.18),
                    "arc": (TAG_FLOAT, 360.0),
                }),
            }),
            "material": (TAG_COMPOUND, nbt_material("photon:textures/particle/smoke.png", cull=0)),
            "lights": (TAG_COMPOUND, nbt_fullbright_lights()),
            "velocityOverLifetime": (TAG_COMPOUND, {
                "enable": (TAG_BYTE, 1),
                "linear": (TAG_COMPOUND, nbt_nf3(0.0, 0.14, 0.0)),
            }),
            "colorOverLifetime": (TAG_COMPOUND, {
                "enable": (TAG_BYTE, 1),
                "color": (TAG_COMPOUND, nbt_gradient([
                    (0.0, 1.0, 0.96, 0.52, 0.0),
                    (0.25, 1.0, 0.85, 0.22, 0.95),
                    (1.0, 0.95, 0.52, 0.05, 0.0),
                ])),
            }),
            "renderer": (TAG_COMPOUND, {
                "layer": (TAG_STRING, "Translucent"),
                "renderMode": (TAG_STRING, "Billboard"),
                "bloomEffect": (TAG_BYTE, 0),
            }),
        }),
    }
    fx_aura_compound, fxproj_aura_compound = make_fx_and_proj([aura_obj])

    effects = [
        ("fx_f1_sword_trail_short", fx_trail_compound, fxproj_trail_compound),
        ("fx_f1_projectile_impact", fx_impact_compound, fxproj_impact_compound),
        ("fx_f1_transformation_aura", fx_aura_compound, fxproj_aura_compound),
    ]

    manifest = []
    for name, fx_comp, fxproj_comp in effects:
        # Serializar .fx (gzip comprimido, consumido por FXHelper.getFX via NbtIo.readCompressed)
        fx_bytes = serialize_compound_gzip("", fx_comp)
        fx_path_rt = target_dir_fx / f"{name}.fx"
        fx_path_md = target_dir_models / f"{name}.fx"
        fx_path_rt.write_bytes(fx_bytes)
        fx_path_md.write_bytes(fx_bytes)
        fx_sha256 = hashlib.sha256(fx_bytes).hexdigest()

        # Serializar .fxproj (NBT NAO comprimido, lido por IProject.loadProject via NbtIo.read)
        fxproj_bytes = serialize_compound_uncompressed("", fxproj_comp)
        fxproj_path_rt = target_dir_proj / f"{name}.fxproj"
        fxproj_path_md = target_dir_models / f"{name}.fxproj"
        fxproj_path_rt.write_bytes(fxproj_bytes)
        fxproj_path_md.write_bytes(fxproj_bytes)
        fxproj_sha256 = hashlib.sha256(fxproj_bytes).hexdigest()

        # Validacao de reabertura (Roundtrip)
        t, n, val = read_nbt_compound(fx_bytes)
        assert t == TAG_COMPOUND and "_version" in val and "fx" in val, f"Roundtrip failed for {name}.fx"
        fx_objs = val["fx"][1]["mainFX"][1]["fxObjects"][1][1]
        assert len(fx_objs) >= 1 and "config" in fx_objs[0] and "_type" in fx_objs[0], f"Missing fxObjects config in {name}.fx"

        t_p, n_p, val_p = read_nbt_compound(fxproj_bytes)
        assert t_p == TAG_COMPOUND and "resources" in val_p and "fx" in val_p, f"Roundtrip failed for {name}.fxproj"

        manifest.append({
            "name": name,
            "schema_version": 1,
            "photon_target": "1.20.1-1.1.17",
            "fx_encoding": "gzip-nbt",
            "fxproj_encoding": "uncompressed-nbt",
            "fx_path_runtime": str(fx_path_rt),
            "fxproj_path_editor": str(fxproj_path_rt),
            "fx_size": len(fx_bytes),
            "fx_sha256": fx_sha256,
            "fxproj_size": len(fxproj_bytes),
            "fxproj_sha256": fxproj_sha256,
            "roundtrip_pass": True,
        })
        print(f"Efeito {name}: .fx ({len(fx_bytes)}B gzip) e .fxproj ({len(fxproj_bytes)}B nbt) gravados! SHA-256: {fx_sha256[:16]}...", flush=True)

    out_json = target_dir_models / "manifest_f1_effects.json"
    out_json.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"\nManifesto de efeitos gravado em: {out_json}")

if __name__ == "__main__":
    create_effects()
