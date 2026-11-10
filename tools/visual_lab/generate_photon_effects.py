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

def create_effects():
    root = Path('.').resolve()
    target_dir_fx = root / "build/visual-lab/profiles/photon/ldlib/assets/photon/fx"
    target_dir_models = root / "tools/models/lab/photon"
    target_dir_fx.mkdir(parents=True, exist_ok=True)
    target_dir_models.mkdir(parents=True, exist_ok=True)

    # 1. Rastro curto de espada ficticia (trail)
    trail_obj = {
        "_type": (TAG_STRING, "trail"),
        "name": (TAG_STRING, "trail_emitter"),
        "visible": (TAG_BYTE, 1),
        "delay": (TAG_INT, 0),
        "transform": (TAG_COMPOUND, {
            "pos": (TAG_LIST, (TAG_FLOAT, [0.0, 0.0, 0.0])),
            "rot": (TAG_LIST, (TAG_FLOAT, [0.0, 0.0, 0.0, 1.0])),
            "scale": (TAG_LIST, (TAG_FLOAT, [1.0, 1.0, 1.0]))
        }),
        "config": (TAG_COMPOUND, {
            "lifetime": (TAG_FLOAT, 8.0),
            "width": (TAG_FLOAT, 0.8),
            "render_type": (TAG_STRING, "translucent"),
            "color_start": (TAG_LIST, (TAG_FLOAT, [0.2, 0.7, 1.0, 0.9])),
            "color_end": (TAG_LIST, (TAG_FLOAT, [0.0, 0.1, 0.4, 0.0]))
        })
    }
    
    fx_trail_compound = {
        "_version": (TAG_INT, 1),
        "name": (TAG_STRING, "fx_f1_sword_trail_short"),
        "objects": (TAG_LIST, (TAG_COMPOUND, [trail_obj]))
    }
    
    fxproj_trail_compound = {
        "_version": (TAG_INT, 1),
        "name": (TAG_STRING, "fx_f1_sword_trail_short"),
        "resources": (TAG_COMPOUND, {
            "material": (TAG_COMPOUND, {}),
            "mesh": (TAG_COMPOUND, {}),
            "color": (TAG_COMPOUND, {}),
            "curve": (TAG_COMPOUND, {}),
            "gradient": (TAG_COMPOUND, {})
        }),
        "fxObjects": (TAG_LIST, (TAG_COMPOUND, [trail_obj]))
    }

    # 2. Impacto de projetil (particle burst)
    impact_obj = {
        "_type": (TAG_STRING, "particle"),
        "name": (TAG_STRING, "impact_burst_emitter"),
        "visible": (TAG_BYTE, 1),
        "delay": (TAG_INT, 0),
        "transform": (TAG_COMPOUND, {
            "pos": (TAG_LIST, (TAG_FLOAT, [0.0, 0.0, 0.0])),
            "rot": (TAG_LIST, (TAG_FLOAT, [0.0, 0.0, 0.0, 1.0])),
            "scale": (TAG_LIST, (TAG_FLOAT, [1.0, 1.0, 1.0]))
        }),
        "config": (TAG_COMPOUND, {
            "lifetime": (TAG_FLOAT, 12.0),
            "count": (TAG_INT, 24),
            "speed": (TAG_FLOAT, 0.5),
            "drag": (TAG_FLOAT, 0.88),
            "shape": (TAG_STRING, "Sphere"),
            "radius": (TAG_FLOAT, 0.3),
            "color": (TAG_LIST, (TAG_FLOAT, [1.0, 0.9, 0.3, 1.0]))
        })
    }
    
    fx_impact_compound = {
        "_version": (TAG_INT, 1),
        "name": (TAG_STRING, "fx_f1_projectile_impact"),
        "objects": (TAG_LIST, (TAG_COMPOUND, [impact_obj]))
    }
    
    fxproj_impact_compound = {
        "_version": (TAG_INT, 1),
        "name": (TAG_STRING, "fx_f1_projectile_impact"),
        "resources": (TAG_COMPOUND, {
            "material": (TAG_COMPOUND, {}),
            "mesh": (TAG_COMPOUND, {}),
            "color": (TAG_COMPOUND, {}),
            "curve": (TAG_COMPOUND, {}),
            "gradient": (TAG_COMPOUND, {})
        }),
        "fxObjects": (TAG_LIST, (TAG_COMPOUND, [impact_obj]))
    }

    # 3. Aura breve de transformacao (ascending spiral particle)
    aura_obj = {
        "_type": (TAG_STRING, "particle"),
        "name": (TAG_STRING, "ascending_spiral_emitter"),
        "visible": (TAG_BYTE, 1),
        "delay": (TAG_INT, 0),
        "transform": (TAG_COMPOUND, {
            "pos": (TAG_LIST, (TAG_FLOAT, [0.0, 0.0, 0.0])),
            "rot": (TAG_LIST, (TAG_FLOAT, [0.0, 0.0, 0.0, 1.0])),
            "scale": (TAG_LIST, (TAG_FLOAT, [1.0, 1.0, 1.0]))
        }),
        "config": (TAG_COMPOUND, {
            "lifetime": (TAG_FLOAT, 40.0),
            "rate": (TAG_FLOAT, 40.0),
            "speed": (TAG_FLOAT, 0.4),
            "shape": (TAG_STRING, "Cylinder"),
            "radius": (TAG_FLOAT, 0.6),
            "height": (TAG_FLOAT, 2.0),
            "color": (TAG_LIST, (TAG_FLOAT, [1.0, 0.82, 0.2, 0.75]))
        })
    }
    
    fx_aura_compound = {
        "_version": (TAG_INT, 1),
        "name": (TAG_STRING, "fx_f1_transformation_aura"),
        "objects": (TAG_LIST, (TAG_COMPOUND, [aura_obj]))
    }
    
    fxproj_aura_compound = {
        "_version": (TAG_INT, 1),
        "name": (TAG_STRING, "fx_f1_transformation_aura"),
        "resources": (TAG_COMPOUND, {
            "material": (TAG_COMPOUND, {}),
            "mesh": (TAG_COMPOUND, {}),
            "color": (TAG_COMPOUND, {}),
            "curve": (TAG_COMPOUND, {}),
            "gradient": (TAG_COMPOUND, {})
        }),
        "fxObjects": (TAG_LIST, (TAG_COMPOUND, [aura_obj]))
    }

    effects = [
        ("fx_f1_sword_trail_short", fx_trail_compound, fxproj_trail_compound),
        ("fx_f1_projectile_impact", fx_impact_compound, fxproj_impact_compound),
        ("fx_f1_transformation_aura", fx_aura_compound, fxproj_aura_compound)
    ]

    manifest = []
    for name, fx_comp, fxproj_comp in effects:
        # Serializar .fx
        fx_bytes = serialize_compound_gzip("", fx_comp)
        fx_path_rt = target_dir_fx / f"{name}.fx"
        fx_path_md = target_dir_models / f"{name}.fx"
        fx_path_rt.write_bytes(fx_bytes)
        fx_path_md.write_bytes(fx_bytes)
        fx_sha256 = hashlib.sha256(fx_bytes).hexdigest()

        # Serializar .fxproj
        fxproj_bytes = serialize_compound_gzip("", fxproj_comp)
        fxproj_path_rt = target_dir_fx / f"{name}.fxproj"
        fxproj_path_md = target_dir_models / f"{name}.fxproj"
        fxproj_path_rt.write_bytes(fxproj_bytes)
        fxproj_path_md.write_bytes(fxproj_bytes)
        fxproj_sha256 = hashlib.sha256(fxproj_bytes).hexdigest()

        # Validacao de reabertura (Roundtrip)
        r_fx = NbtReader(fx_bytes)
        t, n, val = r_fx.read_tag()
        assert t == TAG_COMPOUND and "_version" in val, f"Roundtrip failed for {name}.fx"

        r_proj = NbtReader(fxproj_bytes)
        t_p, n_p, val_p = r_proj.read_tag()
        assert t_p == TAG_COMPOUND and "resources" in val_p, f"Roundtrip failed for {name}.fxproj"

        manifest.append({
            "name": name,
            "fx_size": len(fx_bytes),
            "fx_sha256": fx_sha256,
            "fxproj_size": len(fxproj_bytes),
            "fxproj_sha256": fxproj_sha256,
            "roundtrip_pass": True,
            "runtime_dependency": "Photon 1.x / LDLib1 runtime required for in-game playback"
        })
        print(f"Efeito {name}: .fx e .fxproj gravados e validados! SHA-256: {fx_sha256[:16]}...", flush=True)

    out_json = target_dir_models / "manifest_f1_effects.json"
    out_json.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"\nManifesto de efeitos gravado em: {out_json}")

if __name__ == "__main__":
    create_effects()
