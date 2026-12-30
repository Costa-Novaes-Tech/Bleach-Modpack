from PIL import Image
import math,os
B='/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/ic/';os.makedirs(B,exist_ok=True)
K=(18,14,14,255);W=(250,246,236,255);P=(214,203,184,255);S=(150,137,120,255);SK=(232,188,150,255);SD=(178,128,94,255);PU=(86,54,138,255);GO=(196,170,92,255);D=(46,42,56,255)
def out(d,n):
    im=Image.new('RGBA',(18,18));q=dict(d)
    for (x,y) in list(d):
        for a in(-1,0,1):
            for b in(-1,0,1):
                if (x+a,y+b) not in d and 0<=x+a<18 and 0<=y+b<18: q[(x+a,y+b)]=K
    for (x,y),c in q.items():
        if 0<=x<18 and 0<=y<18: im.putpixel((x,y),c)
    im.save(B+n+'.png')
def rows(t,m,ox=0,oy=0):
    d={}
    for y,r in enumerate(t):
        for x,c in enumerate(r):
            if c in m: d[(x+ox,y+oy)]=m[c]
    return d
# 1: one upright cut, the ground opens on both sides
d={}
for y in range(1,14): d[(8,y)]=W;d[(9,y)]=W if 3<y<11 else P
d[(8,0)]=W
for i,(x,h) in enumerate(((6,3),(4,4),(2,2))):
    for k in range(h): d[(x-(k>1),15-k)]=P if k<h-1 else W;d[(17-x+(k>1),15-k)]=P if k<h-1 else W
for x in range(2,16):
    if x not in(8,9): d[(x,16)]=S
out(d,'nadegiri')
# 2: open fan of pencil lines, rising to the right
d={}
for j,(y0,ln,c) in enumerate(((3,13,W),(6,9,P),(8,12,W),(11,8,P))):
    x1=int(round(15.6-(y0-1)*.52))-1
    for k in range(ln): d[(x1-k,int(round(y0+(k/12)**2*3)))]=c if k<ln-3 else S
for k in range(12): x=15.6-k*.52;d[(int(round(x)),1+k)]=W;d[(int(round(x))+1,1+k)]=P
for (x,y) in((8,13),(9,13),(10,13),(11,13)): d[(x,y)]=GO
for (x,y) in((8,14),(8,15),(7,16)): d[(x,y)]=PU
d[(9,14)]=PU;d[(8,16)]=PU
out(d,'rebuff')
# 3: one fist, straight lines go on
F=["..sssss..","sssddsss.","sssssddss","sssssssss","dssddsssd",".dssssdd.","..ddddd.."]
m={'s':SK,'d':SD}
d=rows(F,m,5,6)
for y in(7,8,9,10,11):
    for x in range(0,5): d[(x,y)]=D if x>0 else D
for x in(3,4): 
    for y in range(7,12): d[(x,y)]=W
for (x,y) in((15,3),(16,2),(16,15),(15,14),(16,9),(17,9),(16,6),(17,5),(16,12),(17,13)): d[(x,y)]=W
out(d,'ikkotsu')
# 4: two fists and the cracks
f=["ssss.","sdsds","sssss","dsssd",".ddd."];d=rows(f,m,4,2);d.update(rows(f,m,4,10))
for oy in(3,11):
    for x in range(0,4):
        for y in range(3): d[(x,oy+y)]=D if x<3 else W
for (x,y) in((10,4),(11,3),(12,3),(13,2),(14,1),(11,5),(12,6),(13,6),(14,7),(15,7),(10,12),(11,11),(12,10),(13,10),(14,9),(15,10),(16,10),(11,13),(12,14),(13,14),(14,15),(15,16),(13,7),(12,8),(12,9),(15,4),(14,4),(13,4),(12,5),(16,3)): d[(x,y)]=W
out(d,'sokotsu')
s=Image.new('RGBA',(4*190,190),(40,40,50,255))
for i,n in enumerate(('nadegiri','rebuff','ikkotsu','sokotsu')): q=Image.open(B+n+'.png').resize((180,180),0);s.alpha_composite(q,(i*190+5,5))
s.convert('RGB').save(B+'folha.png')
