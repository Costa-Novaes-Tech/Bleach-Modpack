"""Package the native Blockbench export and editable clip; no synthetic screenshots.

Geometry is exported by Blockbench's Bedrock codec. This adapter extracts its
embedded PNG and converts the authored jaw keys to GeckoLib animation JSON.
Runtime opacity replaces the editor-only visibility scale track.
"""
import base64
import argparse
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]
ASSETS = ROOT / 'src/main/resources/assets/bleachmod'


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check',action='store_true')
    args=parser.parse_args()
    model = json.loads((HERE / 'codex_ryujin_skull_smoke_growth_v18.bbmodel').read_text(encoding='utf-8'))
    png = base64.b64decode(model['textures'][0]['source'].split(',', 1)[1])
    texture=ASSETS / 'textures/entity/ryujin_bankai_skull.png'
    bones = {}
    # Preserve the earlier editor study; package the clean, extended-readability take.
    take=next(a for a in model['animations'] if a['name']=='animation.ryujin.skull_growth4')
    for track in take['animators'].values():
        if track['name'] not in ('lower_jaw','cranium'):
            continue
        channels = {}
        for key in track['keyframes']:
            value = [float(key['data_points'][0][axis]) for axis in ('x', 'y', 'z')]
            channel = channels.setdefault(key['channel'], {})
            channel[str(key['time'])] = {'post': value, 'lerp_mode': key['interpolation']}
        bones[track['name']] = channels
    output = {'format_version': '1.8.0', 'animations': {'animation.ryujin.skull_bite': {
        'loop': False, 'animation_length': 16, 'bones': bones}}}
    animation=ASSETS / 'animations/ryujin_bankai_skull.animation.json'
    content=(json.dumps(output, indent=2)+'\n').encode('utf-8')
    geometry=json.loads((ASSETS/'geo/ryujin_bankai_skull.geo.json').read_text(encoding='utf-8'))['minecraft:geometry'][0]['bones']
    assert len(geometry)==len(model['groups'])==8
    assert sum(len(b.get('cubes',[])) for b in geometry)==len(model['elements'])==16
    if args.check:
        assert texture.read_bytes()==png,'Texture differs from the native source'
        assert animation.read_bytes()==content,'Animation differs from the native source'
        print('PASS native source/runtime consistency: 8 bones, 16 smoke panels, PNG, jaw keys')
    else:
        texture.write_bytes(png)
        animation.write_bytes(content)
        print(f'Packaged native texture ({len(png)} bytes) and converted jaw clip; geometry unchanged.')


if __name__ == '__main__':
    main()
