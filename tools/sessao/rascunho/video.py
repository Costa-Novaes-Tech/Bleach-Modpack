from onde import *
import json,subprocess,os
from PIL import Image,ImageDraw,ImageFont
B=T+'film/';F=lambda n,b=1: ImageFont.truetype(D+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),n)
N={'1':('1. Corte Único',(201,214,232)),'2':('2. Senka',(160,178,224)),'3':('3. Corte do Tendão',(214,206,190)),'4':('4. Lâmina Imóvel',(178,220,226)),'2b':('2. Senka, opção B: vai só a imagem dele',(160,178,224))}
H={'1':[(9.7,'CORTE'),(11,''),(12.4,'')],'2':[(14,'DANO 1'),(25,'DANO 2'),(36,'DANO 3')],'3':[(12,'PRESO'),(32,'DANO 2'),(52,'DANO 3')],'4':[(24,'GOLPE SEGURADO')]};H['2b']=H['2'];H['1']=[(9.7,'DANO, um a um')]
O=REPO+'Docs/planejamento/ajustes-teste/selada-senbonzakura/';os.makedirs(O,exist_ok=True);O+='previa.mp4'
W,HH=1288,470
p=subprocess.Popen(['ffmpeg','-v','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s',f'{W}x{HH}','-r','30','-i','-','-c:v','libx264','-profile:v','high','-crf','25','-preset','slow','-pix_fmt','yuv420p','-movflags','+faststart',O],stdin=subprocess.PIPE)
f1,f2,f3=F(24),F(19,0),F(19);n=0
def fr(nm,k,sp):
    global n;t=k/3;im=Image.new('RGB',(W,HH),(20,19,26))
    for i,v in enumerate(('fp','lado')): im.paste(Image.open(f'{B}{nm}_{v}_{k+30:04d}.jpg'),(i*648,54))
    d=ImageDraw.Draw(im);name,c=N[nm];d.text((14,12),name,font=f1,fill=c);x=34+d.textlength(name,font=f1);d.text((x,16),'tempo real' if sp==1 else 'metade da velocidade',font=f2,fill=(240,236,228));s=f'tick {max(0,int(t+.01))}';d.text((W-14-d.textlength(s,font=f3),16),s,font=f3,fill=(240,236,228))
    for a,l in H[nm]:
        if 0<=t-a<5 and l: w=d.textlength(l,font=f3);d.rectangle((W-120-w-20,10,W-120,42),fill=c);d.text((W-130-w,15),l,font=f3,fill=(20,19,26))
    b=im.tobytes();return b
def play(nm,a,b,sp,hold0=8,hold1=12):
    global n;st=2 if sp==1 else 1;ks=[k for k in range(a,b,st)];x=None
    for j,k in enumerate(ks):
        x=fr(nm,k,sp)
        for _ in range(1+(hold0 if j==0 else 0)+(hold1 if j==len(ks)-1 else 0)): p.stdin.write(x);n+=1
for nm,a,b,hs in (('1',-3,87,(-3,87)),('2',15,150,(15,150)),('3',0,234,(0,108)),('4',0,198,(42,108))): play(nm,a,b,1);play(nm,*hs,2)
play('2b',21,149,1)
p.stdin.close();p.wait();print(os.path.getsize(O)/1e6,n/30)
