from PIL import Image,ImageDraw
import sys,glob
S='/tmp/claude-0/s/306187717434/scratchpad/selada-hyorinmaru/';nm,ts=sys.argv[1],[float(x) for x in sys.argv[2].split(',')]
s=Image.new('RGB',(7*300,-(-len(ts)//7)*2*195))
for i,t in enumerate(ts):
    for j,v in enumerate(('fp','lado')):
        K=sorted(int(f[-8:-4]) for f in glob.glob(f'{S}film/{nm}_{v}_*.jpg'));k=max(q for q in K if q<=round(t*3)+30);im=Image.open(f'{S}film/{nm}_{v}_{k:04d}.jpg').resize((300,195));ImageDraw.Draw(im).text((4,4),str(t),fill='red');s.paste(im,(i%7*300,(i//7*2+j)*195))
s.save(S+f'f_{nm}.jpg',quality=88)
