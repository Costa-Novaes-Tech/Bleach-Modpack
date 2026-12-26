"""Minecraft's own font and boss bar, read from the client jar that ForgeGradle downloads. They are never copied to the repository."""
import glob,io,json,os,zipfile
import numpy as np
from PIL import Image
JAR=next(iter(glob.glob(os.path.expanduser('~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client.jar'))+glob.glob(os.path.expanduser('~/.gradle/caches/**/client.jar'),recursive=True)),None)
if JAR is None: raise SystemExit('Run ./gradlew compileJava once: the Minecraft client jar was not found.')
Z=zipfile.ZipFile(JAR)
def png(path): return Image.open(io.BytesIO(Z.read('assets/minecraft/textures/'+path))).convert('RGBA')
GL={}
for p in json.loads(Z.read('assets/minecraft/font/include/default.json'))['providers']:
    if p['type']!='bitmap': continue
    im=np.array(png(p['file'].split(':')[-1]))[...,3]>0; rows=p['chars']; ch=im.shape[0]//len(rows); cw=im.shape[1]//len(rows[0])
    for r,row in enumerate(rows):
        for c,k in enumerate(row):
            if k in GL or k in '\0 ': continue
            g=im[r*ch:(r+1)*ch,c*cw:(c+1)*cw]; xs=np.where(g.any(0))[0]; w=(xs[-1]+1) if len(xs) else 0; GL[k]=(g[:,:w],p['ascent'],w+1)
GL[' ']=(np.zeros((1,1),bool),7,4)
