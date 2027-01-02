from onde import *
from PIL import Image
import math
B=T+'ic/';K=(12,8,20,255);W=(240,244,250,255);P=(190,202,218,255);S=(132,146,168,255);G=(108,108,120,255);H=(60,72,108,255);H2=(96,112,156,255)
def new(): return {}
def out(d,n):
    im=Image.new('RGBA',(18,18));q=dict(d)
    for (x,y) in list(d):
        for a in(-1,0,1):
            for b in(-1,0,1):
                if (x+a,y+b) not in d and 0<=x+a<18 and 0<=y+b<18: q[(x+a,y+b)]=K
    for (x,y),c in q.items():
        if 0<=x<18 and 0<=y<18: im.putpixel((x,y),c)
    im.save(B+n+'.png')
# 1: one level cut, open to the front
d=new()
for x in range(1,17):
    t=(x-1)/15;y=8.6-5.4*(1-(2*t-1)**2)*.55-3.2*t+2.2;h=[1,1,1,2,2,3,3,4,4,4,4,3,3,2,1,1][x-1]
    for k in range(h): d[(x,int(round(y))+k)]=W if k<max(1,h//2) else P if k<h-1 or h<3 else S
for x,y in ((3,14),(4,14),(6,15),(12,12),(13,12)): d[(x,y)]=P
out(d,'single_cut')
# 2: two cuts that open on a body turned away
d=new()
for y in range(2,16): 
    for x in range(7,11): d[(x,y)]=H
for x in range(7,11): d[(x,2)]=H2;d[(x,3)]=H2
for i in range(11): d[(3+i,13-i//1 if i<11 else 0)]=W;d[(4+i,13-i)]=P
for i in range(9): d[(4+i,5+i)]=W;d[(5+i,5+i)]=P
out(d,'senka')
# 3: low ring, cut at the ankles
d=new()
for i in range(120):
    a=2*math.pi*i/120;x=8.5+7*math.cos(a);y=11+3.6*math.sin(a);d[(int(round(x)),int(round(y)))]=W if math.sin(a)>-.2 else P
for x,y0 in((6,2),(11,2)):
    for y in range(y0,12): d[(x,y)]=H2 if y<9 else H
for x in range(4,14): d[(x,10)]=W
out(d,'tendon_cut')
# 4: upright blade, the air opens
d=new()
for y in range(1,12): d[(8,y)]=W;d[(9,y)]=P if y>1 else W
for x in range(6,12): d[(x,12)]=G
for y in range(13,17): d[(8,y)]=H;d[(9,y)]=H2
for s in(1,-1):
    for y in range(3,14): x=8.5+s*(4.2+1.8*((y-3)/10)**1.5);d[(int(round(x)),y)]=P if y%4 else W
out(d,'still_blade')
s=Image.new('RGBA',(4*190,190),(40,40,50,255))
for i,n in enumerate(('single_cut','senka','tendon_cut','still_blade')): q=Image.open(B+n+'.png').resize((180,180),0);s.alpha_composite(q,(i*190+5,5))
s.convert('RGB').save(B+'folha.png')
