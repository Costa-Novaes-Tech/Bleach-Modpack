import json,subprocess,os
from PIL import Image,ImageDraw,ImageFont
B='/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/film/';D='/usr/share/fonts/truetype/dejavu/';F=lambda n,b=1: ImageFont.truetype(D+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),n)
N={'1':('1. Nadegiri',(226,214,190)),'2':('2. Rechaço',(170,196,206)),'3':('3. Ikkotsu',(232,186,150)),'4':('4. Sōkotsu',(214,150,130))}
H={'1':[(6,'DANO')],'2':[(6,'DANO')],'3':[(8,'DANO')],'4':[(10,'ENCOSTA'),(14,'DANO')]}
O='/home/user/Bleach-Modpack/Docs/planejamento/ajustes-teste/selada-ryujin/';os.makedirs(O,exist_ok=True);O+='previa.mp4'
W,HH=1288,470
p=subprocess.Popen(['ffmpeg','-v','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s',f'{W}x{HH}','-r','30','-i','-','-c:v','libx264','-profile:v','high','-crf','25','-preset','slow','-pix_fmt','yuv420p','-movflags','+faststart',O],stdin=subprocess.PIPE)
f1,f2,f3=F(24),F(19,0),F(19);n=0
import glob
KS={q:sorted(int(f[-8:-4]) for f in glob.glob(f'{B}{q}_fp_*.jpg')) for q in '1234'}
def near(nm,k): return max([x for x in KS[nm] if x<=k] or [KS[nm][0]])
def fr(nm,k,sp):
    global n;t=k/3;im=Image.new('RGB',(W,HH),(20,19,26))
    for i,v in enumerate(('fp','lado')): im.paste(Image.open(f'{B}{nm}_{v}_{near(nm,k):04d}.jpg'),(i*648,54))
    d=ImageDraw.Draw(im);name,c=N[nm];d.text((14,12),name,font=f1,fill=c);x=34+d.textlength(name,font=f1);d.text((x,16),'tempo real' if sp==1 else 'metade da velocidade',font=f2,fill=(240,236,228));s=f'tick {max(0,int(t+.01))}';d.text((W-14-d.textlength(s,font=f3),16),s,font=f3,fill=(240,236,228))
    for a,l in H[nm]:
        if 0<=t-a<3.9 and l: w=d.textlength(l,font=f3);d.rectangle((W-120-w-20,10,W-120,42),fill=c);d.text((W-130-w,15),l,font=f3,fill=(20,19,26))
    b=im.tobytes();return b
def play(nm,a,b,sp,hold0=8,hold1=12):
    global n;st=2 if sp==1 else 1;ks=[k for k in range(a,b,st)];x=None
    for j,k in enumerate(ks):
        x=fr(nm,k,sp)
        for _ in range(1+(hold0 if j==0 else 0)+(hold1 if j==len(ks)-1 else 0)): p.stdin.write(x);n+=1
for nm,b in (('1',71),('2',71),('3',95),('4',113)): play(nm,0,b,1);play(nm,0,b,2)
p.stdin.close();p.wait();print(os.path.getsize(O)/1e6,n/30)
