"""Editable organic mesh study. Runtime geometry MUST be exported by Blockbench (OBJ).

Reuses the approved embedded atlas without editing its pixels. The grey variant
tests real silhouette/depth, not a normal-map or a stack of repeated photographs.
"""
import base64
import io
import json
import math
from pathlib import Path
import uuid
from PIL import Image

HERE = Path(__file__).resolve().parent
SOURCE = HERE.parent / 'ryujin_skull_v17/codex_ryujin_skull_smoke_growth_v18.bbmodel'
old = json.loads(SOURCE.read_text(encoding='utf-8'))
atlas = Image.open(io.BytesIO(base64.b64decode(old['textures'][0]['source'].split(',', 1)[1]))).convert('RGBA')
N = atlas.width


def uid(name):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, 'bleach/codex/skull/v19/' + name))


def gauss(x, y, cx, cy, sx, sy):
    return math.exp(-((x-cx)/sx)**2-((y-cy)/sy)**2)


def front_z(x, y):
    z = -8 + 8*(x/30)**2 + 3*((y-26)/17)**2
    for sign in (-1, 1):
        z -= 4.2*gauss(x, y, sign*10, 30, 9, 3)  # projecting brow
        z += 6.0*gauss(x, y, sign*10, 25, 6, 4)  # recessed sockets
        z -= 4.0*gauss(x, y, sign*16, 17, 7, 5)  # zygomatic arches
    teeth = .65*(.5+.5*math.cos(x*2.1))*gauss(x,y,0,11.8,18,1.7)
    return z - 5*gauss(x, y, 0, 23, 3, 6) - teeth


def mesh(name, rows, uv_rows, keep=None):
    vertices, faces = {}, {}
    for j, row in enumerate(rows):
        for i, p in enumerate(row):
            vertices[f'v{j}_{i}'] = [round(v, 5) for v in p]
    for j in range(len(rows)-1):
        for i in range(len(rows[0])-1):
            ids = [f'v{j}_{i}', f'v{j+1}_{i}', f'v{j+1}_{i+1}', f'v{j}_{i+1}']
            uvs = [uv_rows[j][i], uv_rows[j+1][i], uv_rows[j+1][i+1], uv_rows[j][i+1]]
            if keep and not keep(uvs):
                continue
            # Nonplanar surface uses explicit triangles: editor/runtime share topology.
            for k, indices in enumerate(((0, 1, 2), (0, 2, 3))):
                faces[f'f{j}_{i}_{k}'] = {'vertices': [ids[q] for q in indices],
                    'uv': {ids[q]: uvs[q] for q in indices}, 'texture': 0}
    used = {v for f in faces.values() for v in f['vertices']}
    return {'name': name, 'type': 'mesh', 'uuid': uid(name), 'origin': [0, 0, 0],
            'rotation': [0, 0, 0], 'shading': 'smooth', 'export': True,
            'visibility': True, 'vertices': {k:v for k,v in vertices.items() if k in used}, 'faces': faces}


def visible(uvs):
    # Geometry follows the existing alpha silhouette; grey preview cannot rely on it.
    samples = uvs + [[sum(u[0] for u in uvs)/4, sum(u[1] for u in uvs)/4]]
    return max(atlas.getpixel((min(N-1, max(0, int(u))), min(N-1, max(0, int(v)))))[3]
               for u, v in samples) > 45


def build():
    elements = []
    rows, uv = [], []
    for j in range(33):
        y = 9 + 34*j/32
        rows.append([(x := -30+60*i/48, y, front_z(x, y)) for i in range(49)])
        uv.append([[(30-(-30+60*i/48))/60*N, (43-y)/34*.7*N] for i in range(49)])
    elements.append(mesh('cranium_face', rows, uv, visible))
    # Rear shell is a real ellipsoid, with its own small crown-smoke UV patch.
    # It does not duplicate the eyes/nose/teeth on the back of the head.
    rows, uv = [], []
    for j in range(17):
        lat = -.5*math.pi + math.pi*(.015+.97*j/16)
        row, tex = [], []
        for i in range(33):
            a = math.pi*i/32
            row.append((29*math.cos(lat)*math.cos(a), 26+16*math.sin(lat),
                        1.5+19*math.cos(lat)*math.sin(a)))
            tex.append([(0.39+.22*i/32)*N, (.10+.12*j/16)*N])
        rows.append(row); uv.append(tex)
    elements.append(mesh('cranium_rear', rows, uv))
    # Curved mandible in depth; original lower atlas stays mapped only to its face.
    rows, uv = [], []
    for j in range(13):
        y = -3+12*j/12
        rows.append([(x := -30+60*i/40, y, -8+10*(x/30)**2+2*((y-5)/8)**2) for i in range(41)])
        uv.append([[(30-(-30+60*i/40))/60*N, (.7+(9-y)/12*.3)*N] for i in range(41)])
    elements.append(mesh('lower_jaw_face', rows, uv, visible))
    rows, uv = [], []
    for j in range(13):
        y = -9+11*j/12
        row, tex = [], []
        for i in range(33):
            x = -16+32*i/32
            row.append((x,y,-8.35+1.9*(x/16)**2+1.1*((y+2)/8)**2))
            tex.append([954-(x+16)/32*654, 1254-(y+9)/11*204])
        rows.append(row); uv.append(tex)
    elements.append(mesh('lower_jaw_chin', rows, uv, visible))
    rows, uv = [], []
    for j in range(9):
        a = 2*math.pi*j/8
        row, tex = [], []
        for i in range(33):
            t = -math.pi/2 + math.pi*i/32
            row.append(((21+2*math.cos(a))*math.sin(t),
                        1.8+4*abs(math.sin(t))+2.8*math.sin(a),
                        -6+17*(1-math.cos(t))+2*math.cos(a)))
            tex.append([(.36+.28*i/32)*N, (.08+.18*j/8)*N])
        rows.append(row); uv.append(tex)
    elements.append(mesh('lower_jaw_depth', rows, uv))
    # The rejected isolated teeth read as blocks at cinematic scale. Their relief
    # now lives in the curved face itself; the approved atlas owns their outline.
    # Concave throat, not a planar black disk: four recessed rings plus closed cap.
    rows, uv = [], []
    for j, (rx, ry, z) in enumerate(((27, 7, 0), (17, 6, 6), (8, 4.7, 14), (3, 2.8, 21), (.03, .03, 24))):
        row, tex = [], []
        for i in range(33):
            a = 2*math.pi*i/32
            row.append((rx*math.cos(a), 9+ry*math.sin(a), z))
            tex.append([(.47+.025*math.cos(a))*N, (.43+.025*math.sin(a))*N])
        rows.append(row); uv.append(tex)
    throat=mesh('throat', rows, uv)
    throat['vertices']['cap_center']=[0,9,24]
    for i in range(32):
        ids=[f'v4_{i}',f'v4_{i+1}','cap_center']
        throat['faces'][f'cap_{i}']={'vertices':ids,'texture':0,
            'uv':{ids[0]:uv[4][i],ids[1]:uv[4][i+1],ids[2]:[.47*N,.43*N]}}
    elements.append(throat)
    tex = dict(old['textures'][0]); tex['name'] = 'approved_smoke_atlas'; tex['uuid'] = uid('atlas')
    tex['uv_width']=N;tex['uv_height']=N  # Do not inherit v18's 1280px UV-height metadata.
    for field in ('path', 'relative_path'):
        tex.pop(field, None)
    model = {'meta': {'format_version': '5.0', 'model_format': 'free', 'box_uv': False},
             'name': 'codex_ryujin_skull_volume_v19', 'resolution': {'width':N, 'height':N},
             'elements':elements, 'groups':[], 'outliner':[e['uuid'] for e in elements], 'textures':[tex]}
    path = HERE/'codex_ryujin_skull_volume_v19.bbmodel'
    path.write_text(json.dumps(model, separators=(',', ':')), encoding='utf-8')
    # Reuse solid grey actually generated by Blockbench's create_texture.
    grey_path = HERE/'codex_ryujin_skull_volume_grey_v19.bbmodel'
    if grey_path.exists():
        grey = json.loads(grey_path.read_text(encoding='utf-8'))
        grey_tex = next((t for t in grey.get('textures', []) if t['name']=='volume_grey_probe'), None)
        if grey_tex:
            model['textures'].append(grey_tex)
            model['name'] += '_grey'
            for e in elements:
                for f in e['faces'].values():
                    f['texture'] = 1
            grey_path.write_text(json.dumps(model, separators=(',', ':')), encoding='utf-8')
    print(json.dumps({'source':str(path), 'meshes':len(elements),
                     'triangles':sum(len(e['faces']) for e in elements),
                     'vertices':sum(len(e['vertices']) for e in elements)}, indent=2))


if __name__ == '__main__':
    build()
