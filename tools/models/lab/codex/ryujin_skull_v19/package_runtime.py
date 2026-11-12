"""Validate native OBJ positions/topology against the editable source, then copy unchanged.

This is not an OBJ exporter. Run Blockbench export_model(codec='obj') first.
"""
import argparse
import hashlib
import json
from pathlib import Path
import shutil
from collections import Counter

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--check',action='store_true')
args=parser.parse_args()
source=HERE/'codex_ryujin_skull_volume_v19.bbmodel'
native=HERE/'codex_ryujin_skull_volume_v19.obj'
runtime=ROOT/'src/main/resources/assets/bleachmod/models/effect/ryujin_skull_volume.obj'
model=json.loads(source.read_text(encoding='utf-8'))
expected={m['name']:m for m in model['elements']}
seen={};part=None
vertices=[];texcoords=[]
def signature(points):
    # Canonicalize binary roundoff before binning (e.g. .393749999 vs .39375).
    return tuple(sorted(tuple(round(round(x,8),4) for x in p) for p in points))
for line in native.read_text(encoding='utf-8').splitlines():
    t=line.split()
    if not t:continue
    if t[0]=='o':
        part=t[1];assert part not in seen;seen[part]={'v':[],'f':0,'triangles':Counter()}
    if t[0]=='v':
        p=[float(x)*16 for x in t[1:]];seen[part]['v'].append(p);vertices.append(p)
    if t[0]=='vt':texcoords.append([float(t[1]),1-float(t[2])])
    if t[0]=='f':
        assert len(t)==4;seen[part]['f']+=1
        points=[]
        for token in t[1:]:
            vi,ti,_=map(int,token.split('/'))
            points.append(vertices[vi-1]+texcoords[ti-1])
        seen[part]['triangles'][signature(points)]+=1
assert set(seen)==set(expected), 'Native export has different named meshes'
for name,native_part in seen.items():
    mesh=expected[name]
    positions=list(mesh['vertices'].values())
    assert len(native_part['v'])==len(positions),(name,'vertex count')
    for a,b in zip(native_part['v'],positions):
        assert max(abs(x-y) for x,y in zip(a,b))<.0001,(name,'changed position')
    assert native_part['f']==len(mesh['faces']),(name,'triangle count')
    fingerprints=Counter()
    for face in mesh['faces'].values():
        points=[mesh['vertices'][v]+[p/model['resolution'][axis] for p,axis in zip(face['uv'][v],('width','height'))]
                for v in face['vertices']]
        fingerprints[signature(points)]+=1
    assert fingerprints==native_part['triangles'],(name,'native topology or UV mismatch')
if args.check:
    assert runtime.read_bytes()==native.read_bytes(),'Runtime differs from native OBJ'
else:
    runtime.parent.mkdir(parents=True,exist_ok=True)
    shutil.copyfile(native,runtime)
report={'source_sha256':hashlib.sha256(source.read_bytes()).hexdigest(),
        'native_obj_sha256':hashlib.sha256(native.read_bytes()).hexdigest(),
        'meshes':len(seen),'triangles':sum(m['f'] for m in seen.values()),
        'exporter':'Blockbench 5.2.2 native OBJ; geometry unchanged by adapter'}
print(json.dumps(report,indent=2))
