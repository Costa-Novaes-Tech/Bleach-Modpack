import json,subprocess,os
from PIL import Image,ImageDraw,ImageFont
B='/tmp/claude-0/s/306187717434/scratchpad/selada-nozarashi/film/';D='/usr/share/fonts/truetype/dejavu/';F=lambda n,b=1: ImageFont.truetype(D+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),n)
N={'1':('1. Corte Brutal',(214,220,230)),'2':('2. Pressão Espiritual',(240,222,90)),'3':('3. Remover o Tapa-olho',(232,178,74)),'3v':('3. Recolocar o tapa-olho',(232,178,74)),'4':('4. Kendō a Duas Mãos',(196,206,226)),'1g':('1. Corte Brutal, sem o tapa-olho',(240,222,90)),'4g':('4. Kendō, sem o tapa-olho',(240,222,90))}
H={'1':[(5,'DANO')],'2':[(0,'PRESOS SOB O PESO')],'3':[(0,'BÔNUS LIGADO')],'3v':[(0,'BÔNUS DESLIGADO')],'4':[(12,'DANO')],'1g':[(5,'DANO +30%')],'4g':[(12,'DANO +30%')]}
O='/home/user/Bleach-Modpack/Docs/planejamento/ajustes-teste/selada-nozarashi/';os.makedirs(O,exist_ok=True);O+='previa.mp4'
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
for nm,a,b,hs in (('1',-6,66,(0,36)),('2',-6,120,(-6,36)),('3',-6,126,(-6,36))): play(nm,a,b,1);play(nm,*hs,2)
play('3v',0,30,1);play('4',0,108,1);play('4',24,54,2);play('1g',0,42,1);play('4g',24,72,1)
p.stdin.close();p.wait();print(os.path.getsize(O)/1e6,n/30)
