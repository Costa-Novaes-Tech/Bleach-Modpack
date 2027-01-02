import subprocess,os,glob
from PIL import Image,ImageDraw,ImageFont
import sys; sys.path.insert(0,sys.path[0])
B='/tmp/claude-0/s/306187717434/scratchpad/selada-hyorinmaru/film/';D='/usr/share/fonts/truetype/dejavu/';F=lambda n,b=1: ImageFont.truetype(D+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),n)
N={'1':('1. Saque das Costas',(126,200,186)),'2':('2. Corte Amplo',(196,216,236)),'3':('3. Revestimento de Geada',(236,244,250)),'4':('4. Choque Frio',(222,190,122))}
H={'1':[(6,'DANO')],'2':[(6,'DANO, todos')],'3':[(0,'JÁ PROTEGE'),(44,'GOLPE SEGURADO'),(116,'ACABA EM 120')],'4':[(6,'ESFRIA E EMPURRA')]}
O='/home/user/Bleach-Modpack/Docs/planejamento/ajustes-teste/selada-hyorinmaru/';os.makedirs(O,exist_ok=True);O+='previa.mp4'
SW,SH=576,374;W,HH=SW*2+8,SH+54
p=subprocess.Popen(['ffmpeg','-v','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s',f'{W}x{HH}','-r','30','-i','-','-c:v','libx264','-profile:v','high','-crf','25','-preset','slow','-pix_fmt','yuv420p','-movflags','+faststart',O],stdin=subprocess.PIPE)
f1,f2,f3=F(23),F(18,0),F(18);n=0
K={(nm,v):sorted(int(f[-8:-4]) for f in glob.glob(f'{B}{nm}_{v}_*.jpg')) for nm in N for v in ('fp','lado')}
def bar(i):
    w,h=i.size;q=ImageDraw.Draw(i,'RGBA');x0,x1,y0,y1=.24*w,.775*w,.862*h,.985*h;s=(y1-y0)*.78;q.polygon([(x0+s*.12,y0),(x1-s*.1,y0),(x1,y1),(x0-s*.1,y1)],fill=(16,18,26,150))
    for k in range(4): a=x0+s*.15+k*s*1.17;q.rectangle((a,y0+s*.02,a+s,y0+s*1.02),fill=(20,34,52,235),outline=(150,190,215,255),width=2)
    for k in range(5): a=x0+s*5.1+k*s*.62;q.rectangle((a,y0+s*.3,a+s*.55,y0+s*.9),fill=(22,26,36,220),outline=(70,80,96,255))
    q.line((w/2-6,h/2,w/2+6,h/2),fill=(255,255,255,230),width=2);q.line((w/2,h/2-6,w/2,h/2+6),fill=(255,255,255,230),width=2);return i
def fr(nm,k,sp):
    t=k/3;im=Image.new('RGB',(W,HH),(18,20,27))
    for i,v in enumerate(('fp','lado')): j=max(q for q in K[nm,v] if q<=k+30);s=Image.open(f'{B}{nm}_{v}_{j:04d}.jpg').convert('RGB');im.paste(bar(s) if v=='fp' else s,(i*(SW+8),54))
    d=ImageDraw.Draw(im);name,c=N[nm];d.text((14,13),name,font=f1,fill=c);x=34+d.textlength(name,font=f1);d.text((x,17),'tempo real' if sp==1 else 'metade da velocidade',font=f2,fill=(238,240,240));s=f'tick {max(0,int(t+.01))}';d.text((W-14-d.textlength(s,font=f3),17),s,font=f3,fill=(238,240,240))
    for a,l in H[nm]:
        if 0<=t-a<6: w=d.textlength(l,font=f3);d.rectangle((W-112-w-20,10,W-112,42),fill=c);d.text((W-122-w,15),l,font=f3,fill=(18,20,27))
    return im.tobytes()
def play(nm,a,b,sp,hold0=8,hold1=12):
    global n;ks=list(range(a,b,2 if sp==1 else 1))
    for j,k in enumerate(ks):
        x=fr(nm,k,sp)
        for _ in range(1+(hold0 if j==0 else 0)+(hold1 if j==len(ks)-1 else 0)): p.stdin.write(x);n+=1
for nm,b,h in (('1',137,75),('2',128,75),('3',376,45),('4',198,90)): play(nm,-3,b,1);play(nm,-3,h,2); (play(nm,120,165,2,2,6) if nm=='3' else None)
p.stdin.close();p.wait();print(os.path.getsize(O)/1e6,n/30)
