from PIL import Image
import math,sys
B='/tmp/claude-0/s/306187717434/scratchpad/selada-hyorinmaru/ic/';K=(12,12,24,255);W=(246,252,255,255);P=(188,216,232,255);S=(120,158,186,255);T=(75,143,132,255);T2=(38,84,79,255);G=(196,160,88,255);H=(44,44,62,255);H2=(72,74,100,255)
def out(d,n):
    im=Image.new('RGBA',(18,18));q=dict(d)
    for (x,y) in list(d):
        for a in(-1,0,1):
            for b in(-1,0,1):
                if (x+a,y+b) not in d and 0<=x+a<18 and 0<=y+b<18: q[(x+a,y+b)]=K
    for (x,y),c in q.items():
        if 0<=x<18 and 0<=y<18: im.putpixel((x,y),c)
    im.save(B+n+'.png')
# 1: the long blade comes down from the back; the scabbard flies apart in green slivers; frost where it lands
d={}
for i in range(9): d[(11-i,6+i)]=W;d[(12-i,6+i)]=P if i%3 else W;d[(10-i,6+i)]=S if 0<i<8 else W
for x,y in((12,5),(11,4),(10,3),(13,6),(14,7),(13,4),(11,6)): d[(x,y)]=G
for x,y,c in((14,3,T),(15,2,T2),(16,1,T),(15,3,T2),(16,2,T)): d[(x,y)]=c
for x,y,c in((15,9,T),(16,8,T),(14,12,T2),(15,11,T),(12,14,T),(13,13,T2),(16,14,T2)): d[(x,y)]=c
for x in range(1,11): d[(x,16)]=W if x%2 else P
for x,y in((1,14),(5,15),(8,15)): d[(x,y)]=P
out(d,'front_cut')
# 2: strokes swept over the floor, opening from left to right
d={}
for j,(r,x0,y0,w) in enumerate(((13.5,1,3,1),(12.5,1,8,2),(9.5,2,12,2),(6,4,15,1))):
    for i in range(40):
        s_=i/39;x=x0+r*s_*1.02;y=y0+1.5-3.2*math.sin(s_*2.1)+s_*s_*1.5+(1 if j==0 else 0)
        for k in range(w if .15<s_<.8 else 1): d[(int(round(x)),int(round(y))+k)]=W if k==0 else P
        if s_>.9: d[(int(round(x)),int(round(y)))]=S
out(d,'wide_cut')
# 3: shoulders and collar white with frost, breath to the side
d={}
for y in range(2,8):
    for x in range(6,12): d[(x,y)]=(224,184,150,255) if y>4 else W
for y in range(8,17):
    for x in range(3,15): d[(x,y)]=H if (x+y)%5 else H2
for x in range(3,15):
    for y in range(8,8+(3 if x in(3,4,5,12,13,14) else 1)+(1 if x%3==0 else 0)): d[(x,y)]=W if y<10 else P
for i in range(8): d[(5+i,9+i)]=T
for x,y in((3,14),(4,15),(13,14),(12,16),(14,13)): d[(x,y)]=P
for x,y,c in((13,5,W),(14,4,P),(15,5,W),(16,3,P),(15,3,W),(14,6,P)): d[(x,y)]=c
out(d,'frost_armor')
# 4: the blade laid across, the bow of cold air ahead of it
d={}
for i in range(13): d[(2+i,15-i//3)]=W;d[(2+i,16-i//3)]=S
for x,y in((3,14),(3,17),(4,13),(2,14),(4,17)): d[(x,y)]=G
d[(1,16)]=T;d[(0,16)]=T2;d[(1,17)]=T2
for i in range(26):
    u=-1+2*i/25;x=8.6+6.2*u;y=9.2-1.9*u-3.4*(1-u*u)
    for k in range(int(round(2.6*(1-u*u)))+1): d[(int(round(x)),int(round(y+k)))]=W if k<2 else P
for i in range(12):
    u=-1+2*i/11;d[(int(round(9.4+4*u)),int(round(4-1.2*u-2.2*(1-u*u))))]=P
out(d,'duel_control')
s=Image.new('RGBA',(4*190,390),(40,40,50,255))
for i,n in enumerate(('front_cut','wide_cut','frost_armor','duel_control')):
    q=Image.open(B+n+'.png').resize((180,180),0);s.alpha_composite(q,(i*190+5,5));q=Image.open('/home/user/Bleach-Modpack/src/main/resources/assets/bleachmod/textures/gui/technique/hyorinmaru/'+n+'.png').convert('RGBA').resize((180,180),0);s.alpha_composite(q,(i*190+5,200))
s.convert('RGB').save(B+'folha.png')
