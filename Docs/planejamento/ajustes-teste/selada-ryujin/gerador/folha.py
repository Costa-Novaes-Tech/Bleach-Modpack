from PIL import Image
import sys,os
S='/tmp/claude-0/s/306187717434/scratchpad/selada-senbonzakura/'
nm,ts=sys.argv[1],[int(round(float(x)*3)) for x in sys.argv[2].split(',')]
s=Image.new('RGB',(7*320,4*208))
for i,k in enumerate(ts):
    for j,v in enumerate(('fp','lado')):
        f=f'{S}film/{nm}_{v}_{k+30:04d}.jpg'
        if os.path.exists(f): s.paste(Image.open(f).resize((320,208)),(i%7*320,(i//7*2+j)*208))
        else: print('falta',k)
s.save(S+f'f_{nm}.jpg',quality=88)
