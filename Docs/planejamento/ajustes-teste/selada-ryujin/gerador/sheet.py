from PIL import Image,ImageDraw,ImageSequence
import glob,os,sys
Q='/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/obra/q/';fs=sorted(f for f in glob.glob(Q+'*') if not f.endswith('gif'))
pages=[];W,H=470,340;C,R=4,4
for p in range(0,len(fs),C*R):
    s=Image.new('RGB',(W*C,(H+20)*R),(20,20,26));d=ImageDraw.Draw(s)
    for i,f in enumerate(fs[p:p+C*R]):
        im=Image.open(f).convert('RGB');im.thumbnail((W-6,H));x,y=i%C*W,i//C*(H+20);s.paste(im,(x,y));d.text((x+2,y+H+3),os.path.basename(f)[:60]+f' {Image.open(f).size}',fill='yellow')
    s.save(f'{Q}../s{p//(C*R)+1}.jpg',quality=85)
print(len(fs))
for g in glob.glob(Q+'*.gif'):
    im=Image.open(g);n=im.n_frames;k=[int(i*(n-1)/27) for i in range(28)];s=Image.new('RGB',(280*7,170*4));d=ImageDraw.Draw(s);print(g,n,im.info.get('duration'))
    for j,i in enumerate(k): im.seek(i);a=im.convert('RGB');a.thumbnail((278,168));s.paste(a,(j%7*280,j//7*170));d.text((j%7*280+3,j//7*170+3),str(i),fill='yellow')
    s.save(Q+'../gif_'+os.path.basename(g)[:-4]+'.jpg',quality=85)
