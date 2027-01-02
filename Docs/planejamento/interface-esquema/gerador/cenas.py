"""Original card art of the four origins: pixel scene (196x286, doubled) with a dressed Minecraft avatar. Atlas: 4 x (392x572)."""
import math,random
import numpy as np
from PIL import Image,ImageDraw,ImageFilter
from kit import im,rgba,tint
from boneco import *
W,H=196,286
def grad(*st):
    y=np.linspace(0,1,H); p=[a for a,_ in st]; c=np.array([rgba(b)[:3] for _,b in st],float); g=np.stack([np.interp(y,p,c[:,i]) for i in range(3)],-1)
    n=26; g=np.round(g/255*n+(np.indices((H,W)).sum(0)%2)[...,None]*.0+np.repeat(g[:,None],W,1)*0 if False else np.repeat(g[:,None],W,1)/255*n+((np.indices((H,W)).sum(0)%2)*.5)[...,None])/n*255
    return Image.fromarray(np.dstack([g.clip(0,255),np.full((H,W),255)]).astype(np.uint8),'RGBA')
def seireitei():
    i=im('character/confirm_bg.png').crop((690,0,1290,876)).resize((W,H),Image.BOX); d=ImageDraw.Draw(i)
    s=Image.new('RGBA',(W,H)); q=np.zeros((H,W,4),np.uint8); q[...,3]=(np.linspace(0,1,H)[:,None]**3*150); return Image.alpha_composite(i,Image.fromarray(q,'RGBA'))
def karakura():
    "clear cold morning over the town: blue sky, white cloud, roofs, and reishi motes (34, 91, 46)"
    r=random.Random(4); i=grad((0,'#1F5FB4'),(.45,'#5FB2E6'),(.7,'#CDEFFA'),(1,'#E8F8FF')); d=ImageDraw.Draw(i)
    for x,y,n in ((26,70,17),(60,84,13),(150,50,20),(176,66,15),(110,120,22),(20,130,16),(170,128,18)):
        for _ in range(16): a=x+r.randint(-n,n); b=y+r.randint(-5,5)-abs(n-abs(a-x))//4; w=r.randint(5,11); d.ellipse([a-w,b-w//2,a+w,b+w//2],fill='#EAF7FF')
    x=-4
    while x<W: w=r.randint(16,30); h=r.randint(34,82); c=r.choice(('#7FA6C8','#8FB4D2','#7198BC')); d.rectangle([x,214-h,x+w,H],fill=c); [d.rectangle([a,b,a+2,b+3],fill='#B9DAEC') for a in range(x+3,x+w-3,6) for b in range(214-h+5,212,8)]; x+=w+1
    x=-8
    while x<W: w=r.randint(28,44); y=222+r.randint(-7,5); d.polygon([(x,y),(x+w//2,y-12),(x+w,y)],fill='#3F6388'); d.rectangle([x+3,y,x+w-3,H],fill='#5C84A8'); d.rectangle([x+8,y+8,x+15,y+15],fill='#CFE9F6'); d.line([(x,y),(x+w,y)],fill='#2C4A6B'); x+=w+3
    d.rectangle([0,252,W,H],fill='#A9BCCB'); d.rectangle([0,252,W,254],fill='#DCE9F2'); [d.line([(a,254),(a+(a-98)*.5,H)],fill='#8FA5B8') for a in range(8,W,30)]
    return i
def hueco():
    "white dunes, dry quartz trees, broken pillars and the thin moon (227, 244)"
    r=random.Random(2); i=grad((0,'#23232E'),(.5,'#55535F'),(.72,'#8B8792'),(1,'#A9A6AE')); d=ImageDraw.Draw(i)
    d.ellipse([140,30,162,52],fill='#F4F2EA'); d.ellipse([135,28,156,48],fill=i.getpixel((130,38)))
    for x,h,w in ((16,60,9),(40,34,7),(176,72,10)): 
        for y in range(h): a=max(1,int(w*(y/h)**.7)); d.line([(x-a+r.randint(-1,1),200-h+y),(x+a//2+r.randint(-1,1),200-h+y)],fill='#C9C6CC' if y%7 else '#A6A2AC'); 
    for k,(b,am,c,e) in enumerate(((188,10,'#C6C3C8','#E9E7E4'),(212,12,'#DAD7D6','#F7F5F0'),(240,8,'#EDEBE6','#FFFFFF'))):
        ys=[int(b+am*math.sin(x/ (37+9*k)+k*2.1)+4*math.sin(x/13+k)) for x in range(W)]
        for x,y in enumerate(ys): d.line([(x,y),(x,H)],fill=c); d.line([(x,y),(x,y+2)],fill=e); (x*7+k)%5<2 and d.point((x,y+9+(x*13)%17),fill='#B4B0B4')
    def tree(x,y,h,s):
        d.line([(x,y),(x+s,y-h)],fill='#3A3842',width=2)
        for t,q in ((.45,1),(.65,-1),(.85,1)): a,b=x+s*t,y-h*t; d.line([(a,b),(a+q*h*.28,b-h*.26)],fill='#3A3842'); d.line([(a+q*h*.16,b-h*.15),(a+q*h*.18,b-h*.32)],fill='#3A3842')
    tree(62,214,44,4); tree(150,226,52,-5)
    return i
def rua():
    "a Karakura back street at dusk: power poles, wires, low walls"
    r=random.Random(9); i=grad((0,'#2A1C3E'),(.35,'#6B2F52'),(.62,'#D2694A'),(.8,'#F0A85C'),(1,'#F0A85C')); d=ImageDraw.Draw(i)
    x=-6
    while x<W: w=r.randint(20,36); h=r.randint(26,70); d.rectangle([x,216-h,x+w,H],fill='#3B2440'); [d.rectangle([a,b,a+3,b+3],fill='#F6C56A') for a in range(x+4,x+w-4,8) for b in range(216-h+6,208,10) if r.random()<.35]; x+=w
    for x,s in ((24,1),(168,.8)):
        t=int(60+20*(1-s)); d.rectangle([x-2,t,x+1,250],fill='#1B1224')
        for y,w in ((t+8,16),(t+20,13)): d.rectangle([x-w,y,x+w,y+2],fill='#1B1224'); [d.rectangle([x+q-1,y-3,x+q,y],fill='#1B1224') for q in (-w+2,0,w-2)]
        d.rectangle([x+3,t+30,x+9,t+42],fill='#1B1224')
    for y in (66,70,80):
        for x in range(W): d.point((x,int(y+14*math.sin(math.pi*(x+20)/210))),fill='#1B1224')
    d.rectangle([0,226,W,250],fill='#5A3848'); d.rectangle([0,226,W,228],fill='#8A5A5E'); [d.line([(a,229),(a,249)],fill='#4A2C3E') for a in range(0,W,16)]; d.line([(0,239),(W,239)],fill='#4A2C3E')
    d.rectangle([0,250,W,H],fill='#33222F'); d.rectangle([0,250,W,251],fill='#6E4650'); d.polygon([(70,H),(88,252),(96,252),(92,H)],fill='#C99A78'); return i
# ---------- figures ----------
def tampa(sk,u,v,w,h,c): k=np.array(sk); k[v:v+h,u:u+w]=rgba(c) if c else 0; return Image.fromarray(k,'RGBA')
def shinigami(yaw=-22): return avatar(compose('rukia','ichigo','ichigo'),ra=(-24,0,-9),la=(6,0,6),held=mv(item('asauchi'),rot(68,0,0)@rot(0,90,0),(0,4,0),(0,-3.5,1)))
def quincy(): return avatar(compose('uryuu','uryuu','uryuu'),ra=(0,0,-6),la=(-34,0,56),head=(0,14,0))
def hollow():
    """Our own Hollow: heavy grey body with black bars, white grinning mask, and a real hole through the chest (1, 19; anime 1)."""
    G,D,K,B='#8D93A3','#6B7182','#16161F','#F4F1E8'; r=random.Random(6)
    def t(w,h,f):
        a=np.zeros((h,w,4),np.uint8)
        for y in range(h):
            for x in range(w): q=f(x,y); a[y,x]=rgba(q) if q else 0
        return a
    noise=lambda x,y,s: D if (y//2*7+x//4*5+s*3)%9<2 else G
    def chest(back=False):
        def f(x,y):
            q=math.hypot(x-9.5,y-9.5)
            if q<4.3: return '#06060A' if (x+y)%9 else '#14141E'
            if q<5.7: return K
            if y<14 and x in (2,3,6,7,12,13,16,17) and (y<5+(x%4)*2): return K
            if y>15 and x%4<2 and y<25: return K
            return noise(x,y,1)
        return t(20,28,f)
    plain=lambda w,h,s=0: t(w,h,lambda x,y: K if (y>h-3 or (s and x in (3,4) and 6<=y<20) or (s and x in (7,8) and 9<=y<17)) else noise(x,y,s))
    f=box((-5,11,-2.6),(5,25,2.6),dict(n=chest(),s=chest(),e=plain(10,28),w=plain(10,28),u=plain(20,10),d=plain(20,10)))
    def mask(x,y): # 20x22
        e=lambda cx: abs(x-cx)<=2 and 7<=y<=10
        if e(4.5) or e(14.5): return '#F2C530' if abs(x-(5 if x<10 else 14))<1.2 and y in (8,9) else K
        if y==6 and (2<=x<=7 or 12<=x<=17): return K
        if x in (9,10) and y in (11,12): return K
        if 14<=y<=18 and 1<=x<=18: return K if y in (14,18) or (y==16) or x%3==0 else B
        if y>19 and (x<4 or x>15): return None
        if (x in (3,16)) and y<5: return '#B9283A'
        return B if (x+y)%13 else '#D9D4C6'
    wh=lambda w,h: t(w,h,lambda x,y: B if (x+y*2)%9 else '#D9D4C6')
    side=lambda: t(16,20,lambda x,y: B if x>9 else noise(x,y,3)); sidew=lambda: t(16,20,lambda x,y: B if x>9 else noise(x,y,3))
    hd=box((-4.6,24.5,-3.4),(4.6,34,4.4),dict(n=t(20,22,mask),s=plain(18,20,2),e=t(16,20,lambda x,y: B if x<6 else noise(x,y,3)),w=side(),u=t(18,16,lambda x,y: B if y>8 else noise(x,y,2)),d=wh(8,8)))
    f+=mv(hd,rot(8,0,0),(0,25,0))
    for s in (-1,1):
        a=box((-2.4,-13,-2.6),(2.4,3,2.6),{k:plain(10,32,4) for k in 'nsewud'})+box((-2.9,-17,-3),(2.9,-12.6,3),{k:plain(12,9,0) for k in 'nsewud'})
        a+=box((-3.1,.6,-3),(3.1,4,3),{k:t(12,7,lambda x,y: B if (x+y)%7 else '#D9D4C6') for k in 'nsewud'})
        for q in (-2,0,2): a+=box((q-.5,-19,1.6),(q+.5,-16.6,2.8),{k:wh(3,5) for k in 'nsewud'})
        f+=mv(a,rot(-14,0,s*13),(0,0,0),(s*7.4,22.5,0))
        f+=mv(box((-2.4,0,-2.4),(2.4,12,2.4),{k:plain(10,24,5) for k in 'nsewud'}),rot(0,0,s*4),(0,12,0),(s*2.7,0,0))
    return f
def fullbringer():
    "Sado's arm as in 39, 102 and 191: black, a dark wine band edged in white from shoulder to hand, and the split fin on the shoulder"
    sk=compose('sado_yasutora','sado_yasutora','sado_yasutora','sado_yasutora','#A8683E'); k=np.array(sk); K,V,Wt='#121118','#7A1E3C','#F2EFEA'
    k[16*2:32*2,40*2:56*2]=0; k[32*2:48*2,40*2:56*2]=0
    def arm(w,h,band,x0=0):
        a=np.zeros((h,w,4),np.uint8); a[:]=rgba(K); a[:,-1]=rgba('#24222E')
        if band:
            for y in range(h): c=w//2+x0+((y//7)%2); a[y,max(0,c-3):c+3]=rgba(Wt); a[y,max(0,c-2):c+2]=rgba(V)
            a[:, 0]=rgba('#24222E')
        return a
    f=avatar(Image.fromarray(k,'RGBA'),ra=(0,0,0),la=(0,0,5),head=(0,-10,0))
    b=lambda lo,hi,s=1: box(lo,hi,dict(n=arm(12,int((hi[1]-lo[1])*2),1),w=arm(12,int((hi[1]-lo[1])*2),0),s=arm(12,int((hi[1]-lo[1])*2),0),e=arm(12,int((hi[1]-lo[1])*2),0),u=arm(12,12,0),d=arm(12,12,0)))
    fin=box((-5.4,2,-1.6),(-3.2,8.4,1.6),{k:arm(5,12,0) for k in 'nsewud'})+box((-3.2,3,-1.2),(-2.4,7,1.7),{k:np.array([[rgba(V)]],np.uint8) for k in 'nsewud'})+box((-2.4,3,-1.6),(-.6,6,1.6),{k:arm(4,7,0) for k in 'nsewud'})
    f+=mv(b((-4.6,-6,-2.9),(1.2,3.2,2.9))+b((-4.2,-12,-2.6),(.9,-6,2.6))+box((-4.5,-15.6,-2.9),(1.1,-12,2.9),{k:arm(12,8,k in 'n') for k in 'nsewud'})+box((-4.3,-17.2,1),(.9,-15.6,2.9),{k:np.array([[rgba(Wt),rgba(K)]*3],np.uint8) for k in 'nsewud'})+fin,rot(-10,0,-10),(0,0,0),(-4.4,22.4,0)); return f
def cruz(o,x,y):
    "Uryu's cross hanging from its chain (34): thin arms, round ends, a ring"
    d=ImageDraw.Draw(o); q=lambda a,b,c,e,f: d.rectangle([x+a*3,y+b*3,x+c*3+2,y+e*3+2],fill=f)
    for col,g in (('#10141E',1),('#E8EEF6',0)):
        q(0-g,-9-g,0+g,-1,col); q(0-g,2-g,0+g,15+g,col); q(-5-g,6-g,5+g,6+g,col)
        for a,b in ((0,2),(0,15),(-5,6),(5,6)): q(a-1-g,b-1-g,a+1+g,b+1+g,col)
    d.ellipse([x-8,y+10,x+10,y+28],outline='#10141E',width=6); d.ellipse([x-7,y+11,x+9,y+27],outline='#E8EEF6',width=3); [q(0,b,0,b,'#7C889A') for b in range(-9,0,2)]; q(0,2,0,15,'#FFFFFF')
def arco(o,cx,cy,k):
    "bow of light (34, 46): cyan edge, white heart, spiked grip, straight string"
    g=Image.new('RGBA',o.size); d=ImageDraw.Draw(g)
    for col,w in (('#1FA8E0',9),('#7FF0FF',6),('#F2FFFF',2)):
        p=[(cx+(26*math.cos(t)-20)*k,cy-92*math.sin(t)*k) for t in np.linspace(-1.42,1.42,60)]; d.line(p,fill=col,width=int(w*k),joint='curve')
        for sx,sy,l in ((1,0,20),(.5,-.8,13),(.5,.8,13)): d.line([(cx+6*k,cy),(cx+(6+sx*l)*k,cy+sy*l*k)],fill=col,width=int(max(1,w*.6*k)))
    a,b=p[0],p[-1]; d.line([a,b],fill='#BDF6FF',width=max(1,int(k))); h=g.filter(ImageFilter.GaussianBlur(5*k)); q=np.array(h); q[...,3]=(q[...,3]*.7).astype(np.uint8); o.alpha_composite(Image.fromarray(q,'RGBA')); o.alpha_composite(g)
CEN=dict(shinigami=(seireitei,shinigami,-22,6.3),hollow=(hueco,hollow,-9,6.),quincy=(karakura,quincy,-14,6.),fullbringer=(rua,fullbringer,20,6.2))
DX=dict(quincy=-26,shinigami=10,fullbringer=16)
def carta(n):
    sc,fg,yaw,k=CEN[n]; o=sc().resize((2*W,2*H),0); m,(ox,oy)=raster(fg(),2*k,yaw,5); x,y=round(W-ox+DX.get(n,0)),round(2*H-44-oy)
    s=Image.new('RGBA',o.size); q=DX.get(n,0); ImageDraw.Draw(s).ellipse([W-96+q,2*H-62,W+96+q,2*H-26],fill=(0,0,0,120)); o.alpha_composite(s.filter(ImageFilter.GaussianBlur(6)))
    c=Image.new('RGBA',o.size); c.paste(m,(x,y)); e=c.split()[3].point(lambda v:255 if v>90 else 0).filter(ImageFilter.MaxFilter(5)); o.paste((6,8,16),(0,0),e); o.alpha_composite(c)
    if n=='quincy':
        arco(o,x+ox+118,y+oy-236,1.32); cruz(o,x+ox-62,y+oy-138); r=random.Random(8); d=ImageDraw.Draw(o)
        for _ in range(26): a,b=r.randint(8,2*W-8),r.randint(60,2*H-60); q=r.choice((2,4)); d.rectangle([a//2*2,b//2*2,a//2*2+q,b//2*2+q],fill=r.choice(('#7FF0FF','#F2FFFF','#4CC8FF')))
    return o
if __name__=='__main__':
    a=Image.new('RGB',(4*400,572)); [a.paste(carta(n).convert('RGB'),(i*400,0)) for i,n in enumerate(CEN)]; a.save('tmp/cartas.png')
