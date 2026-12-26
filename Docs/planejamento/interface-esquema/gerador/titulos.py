"""Title art of the character-creation screens: drawn by code, 480x72 px, transparent, 1 texture px = 1 art px (density 2).
Places and things of the work seen in: Senkaimon ch.181, Urahara shop sign ch.13, jinzen ch.408, 4th Division barracks ch.93. Lettering: ch.176/677 cover types (tall, tight, heavy).
Usage: python3 titulos.py -> titulos/*.png"""
import os,math,random
import numpy as np
from PIL import Image,ImageDraw,ImageFilter
AQUI=os.path.dirname(os.path.abspath(__file__)); W,H=480,72
INK='#17120E'; PL=('#F1EBDA','#DCD3BB','#B9AD90','#8D8168'); WOOD=('#B98A54','#8E6236','#5A3A1E'); TILE=('#8FA9BD','#5D7990','#3C5266','#1F2C3A'); VERDE=('#6E9A8C','#4B7566','#335549','#1C332B')
# ---------------- lettering ----------------
def letra(q,h,w,t,b):
    "one glyph as a 1-bit mask; w width, t stem, b bar"
    ac=q in 'ÊÂÃÍ'; base={'Ê':'E','Â':'A'}.get(q,q); top=round(h*.27) if ac else 0; w={'I':t,'M':round(w*1.38),'W':round(w*1.38),'L':w-1,'E':w-1,'F':w-1,'T':w}.get(base,w); m=Image.new('L',(w,h)); d=ImageDraw.Draw(m); H0=h-top; c=max(2,round(t*.55)); f=lambda p,v=255:d.polygon([(x,y+top) for x,y in p],fill=v); r=lambda x0,y0,x1,y1,v=255:d.rectangle([x0,y0+top,x1-1,y1+top-1],fill=v); h=H0; W1,H1=w-1,h-1
    ring=lambda:(f([(c,0),(W1-c,0),(W1,c),(W1,H1-c),(W1-c,H1),(c,H1),(0,H1-c),(0,c)]),r(t,b,w-t,h-b,0)); mid=round(h*.47)
    if base in 'OCSGU': ring()
    if base=='C': r(w-t,round(h*.36),w,round(h*.64),0)
    if base=='U': r(t,0,w-t,b+1,0); r(0,0,t,c+1); r(w-t,0,w,c+1)
    if base=='S':
        r(t,b,w-t,h-b,0); r(t-1,mid-b//2,w-t+1,mid-b//2+b); r(w-t,round(h*.30),w,mid-b//2,0); r(0,mid-b//2+b,t,round(h*.70),0); r(0,mid-b//2,1,mid-b//2+1,0)
    if base=='D': f([(0,0),(W1-c,0),(W1,c),(W1,H1-c),(W1-c,H1),(0,H1)]); r(t,b,w-t,h-b,0)
    if base=='A': f([(c,0),(W1-c,0),(W1,c),(W1,H1),(0,H1),(0,c)]); r(t,b,w-t,h,0); r(t,round(h*.58),w-t,round(h*.58)+b)
    if base in 'EF': r(0,0,t,h); r(0,0,w,b); r(0,mid-b//2,w-2,mid-b//2+b); base=='E' and r(0,h-b,w,h)
    if base=='L': r(0,0,t,h); r(0,h-b,w,h)
    if base=='H': r(0,0,t,h); r(w-t,0,w,h); r(0,mid-b//2,w,mid-b//2+b)
    if base=='I': r(0,0,w,h)
    if base=='T': r(0,0,w,b); r((w-t)//2,0,(w-t)//2+t,h)
    if base in 'PR': f([(0,0),(W1-c,0),(W1,c),(W1,round(h*.58)-c),(W1-c,round(h*.58)),(0,round(h*.58))]); r(t,b,w-t,round(h*.58)-b+1,0); r(0,0,t,h)
    if base=='R': f([(t,round(h*.56)),(w-t-1,round(h*.56)),(W1,round(h*.68)),(W1,H1),(w-t,H1),(w-t,round(h*.68)),(t,round(h*.6))])
    if base in 'MW':
        f([(c,0),(W1-c,0),(W1,c),(W1,H1),(0,H1),(0,c)]); a=(w-3*t)//2; r(t,b,t+a,h,0); r(w-t-a,b,w-t,h,0)
        if base=='W': return m.transpose(Image.FLIP_TOP_BOTTOM)
    if base=='N': r(0,0,t,h); r(w-t,0,w,h); f([(0,0),(t,0),(W1,H1),(w-t-1,H1)])
    if base=='V': f([(0,0),(t-1,0),(w//2,round(h*.72)),(w-t,0),(W1,0),(w//2+t//2+1,H1),(w//2-t//2-1,H1)])
    if base=='Y': r((w-t)//2,round(h*.5),(w-t)//2+t,h); f([(0,0),(t-1,0),(w//2+1,round(h*.44)),(w-t,0),(W1,0),((w+t)//2,round(h*.62)),((w-t)//2,round(h*.62))])
    if ac: k=w/2-.5; e=max(3,round(top*.5)); d.polygon([(k-w*.36,top-3),(k-1,0),(k+1,0),(k+w*.36,top-3),(k+w*.36-3,top-2),(k,e-1),(k-w*.36+3,top-2)],fill=255)
    return m
def linha(t,h,w=None,st=None,b=None,gap=2,esp=None):
    w=w or round(h*.52); st=st or max(3,round(h*.2)); b=b or max(3,round(h*.145)); g=[None if q==' ' else letra(q,h,w,st,b) for q in t]; esp=esp or round(w*.6); L=sum((esp if q is None else q.width+gap) for q in g)-gap; m=Image.new('L',(L,h)); x=0
    for q in g:
        if q is None: x+=esp
        else: m.paste(q,(x,0)); x+=q.width+gap
    return m
def tinta(o,m,x,y,c,sombra=None,des=(0,1)):
    if sombra: o.paste(sombra,(x+des[0],y+des[1]),m)
    o.paste(c,(x,y),m)
# ---------------- materials ----------------
def novo(): o=Image.new('RGBA',(W,H)); return o,ImageDraw.Draw(o)
def reboco(o,poly,seed=1):
    "plaster: cream, a little dirt running from the top, as ch.93/188"
    m=Image.new('L',(W,H)); ImageDraw.Draw(m).polygon(poly,fill=255); a=np.zeros((H,W,4),np.uint8); a[...]=(0xF1,0xEB,0xDA,255); r=random.Random(seed); i=Image.fromarray(a,'RGBA'); d=ImageDraw.Draw(i)
    for _ in range(90): x=r.randrange(W); y=r.randrange(H); d.line([(x,y),(x,y+r.randrange(2,6))],fill=PL[1])
    for _ in range(26): x=r.randrange(W); y=r.randrange(H); d.line([(x,y),(x+r.randrange(2,7),y)],fill='#FBF8EE')
    o.paste(i,(0,0),m)
def telhado(o,x0,x1,y0,y1,recuo=0,sobe=0,cor=TILE,passo=7,beiral=4):
    "tiled roof: ridge y0, eave y1, side slope, upturned corners"
    p=o.load(); c=(x0+x1)/2; hw=(x1-x0)/2
    for x in range(x0,x1+1):
        k=abs(x-c)/hw; up=sobe*max(0,(k-.72)/.28)**2; e=round(y1-up); top=y0 if k<1-recuo/hw else round(y0+(e-y0)*(k-(1-recuo/hw))/(recuo/hw)) if recuo else y0; q=(x-x0)%passo
        for y in range(top,e+1):
            if not(0<=y<H): continue
            v=y-top; col=cor[3] if q==0 or v==0 else cor[0] if q==2 else cor[1] if q in(1,3,4) else cor[2]
            if v>0 and (y-y0)%8==7 and q: col=cor[2]
            p[x,y]=tuple(int(col[i:i+2],16) for i in(1,3,5))+(255,)
        for j,cc in enumerate((cor[3],cor[0] if q in(2,3,4) else cor[2],cor[3])):
            y=e+1+j
            if 0<=y<H: p[x,y]=tuple(int(cc[i:i+2],16) for i in(1,3,5))+(255,)
        for j in range(beiral):
            y=e+4+j
            if 0<=y<H and k<1-.02*(j+1): cc=(WOOD[1] if q in(1,2,3) else WOOD[2]) if j<beiral-1 or q in(1,2,3) else None; 
            else: cc=None
            if cc: p[x,y]=tuple(int(cc[i:i+2],16) for i in(1,3,5))+(255,)
def viga(d,x0,y0,x1,y1,w=4):
    if x0==x1: d.rectangle([x0-w//2,y0,x0+w-w//2-1,y1],fill=WOOD[1]); d.line([(x0-w//2,y0),(x0-w//2,y1)],fill=WOOD[0]); d.line([(x0+w-w//2,y0),(x0+w-w//2,y1)],fill=INK)
    else:
        for j in range(w): d.line([(x0,y0+j),(x1,y1+j)],fill=WOOD[0] if j==0 else WOOD[2] if j==w-1 else WOOD[1])
        d.line([(x0,y0+w),(x1,y1+w)],fill=INK)
def nuvem(o,L,seed=2):
    m=Image.new('L',(W,H)); d=ImageDraw.Draw(m); [d.ellipse([x-r,y-r*.62,x+r,y+r*.62],fill=255) for x,y,r in L]; s=Image.new('L',(W,H)); s.paste(m,(0,3)); o.paste('#A79CC4',(0,0),m); i=Image.new('L',(W,H)); d=ImageDraw.Draw(i); [d.ellipse([x-r+1,y-r*.62+1,x+r-1,y+r*.62-4],fill=255) for x,y,r in L]; o.paste('#DDD5EC',(0,0),i); i=Image.new('L',(W,H)); d=ImageDraw.Draw(i); [d.ellipse([x-r+2,y-r*.62+1,x+r*.7,y+r*.2],fill=255) for x,y,r in L]; o.paste('#FFFFFF',(0,0),i)
# ---------------- the four pieces ----------------
def portao(t):
    "race: the Senkaimon (ch.181), the gate one crosses to begin"
    o,d=novo(); g=np.zeros((H,W,4),np.uint8); k=np.linspace(0,1,H)[:,None]
    for i,(a,b) in enumerate(zip((255,255,255),(205,192,232))): g[...,i]=(a+(b-a)*np.clip((k-.4)/.6,0,1)).astype(np.uint8)
    g[...,3]=255; m=Image.new('L',(W,H)); ImageDraw.Draw(m).polygon([(60,18),(420,18),(434,67),(46,67)],fill=255); o.paste(Image.fromarray(g,'RGBA'),(0,0),m)
    for s in (0,1):
        X=lambda x:W-1-x if s else x
        p=[(X(38),6),(X(62),6),(X(56),71),(X(16),71)]; reboco(o,p,3+s); d.line(p+[p[0]],fill=INK); d.polygon([(X(52),7),(X(61),7),(X(55),70),(X(43),70)],fill=PL[1] if s==0 else PL[0]); d.line([(X(49),10),(X(39),70)],fill=PL[2]); c=[(X(32),0),(X(68),0),(X(63),7),(X(37),7)]; d.polygon(c,fill=PL[0],outline=INK); d.line([(X(36),2),(X(64),2)],fill=PL[2])
    telhado(o,24,455,9,17,recuo=16,sobe=5,beiral=5); d=ImageDraw.Draw(o); d.line([(38,9),(441,9)],fill=TILE[0]); d.line([(38,8),(441,8)],fill=INK)
    for X in (34,445): # gold plate of the pillars
        d.polygon([(X-8,40),(X-5,37),(X+5,37),(X+8,40),(X+8,50),(X+5,53),(X-5,53),(X-8,50)],fill='#D9AE55',outline=INK); d.rectangle([X-5,40,X+5,50],fill=INK); [d.rectangle([X-4,41+j*2,X+4,41+j*2],fill='#D9AE55') for j in (0,2,4)]; d.line([(X,41),(X,49)],fill='#D9AE55')
    if t: m=linha(t,28,14,5,4,2,9); tinta(o,m,(W-m.width)//2,32,INK)
    q=[(17,63,12),(8,67,8),(33,60,8),(34,66,13),(54,67,10),(70,68,7),(82,69,5)]; d=ImageDraw.Draw(o); d.rectangle([44,67,435,71],fill=PL[0]); d.line([(44,67),(435,67)],fill=INK); d.line([(44,71),(435,71)],fill=INK); d.line([(45,70),(434,70)],fill=PL[2]); nuvem(o,q+[(479-x,y,r) for x,y,r in q]); return o
def loja(t):
    "appearance: the sign of the Urahara shop (ch.13), who hands out bodies"
    o,d=novo(); reboco(o,[(92,18),(387,18),(387,71),(92,71)],5); d=ImageDraw.Draw(o); [d.line([(x,18),(x,22+(x*7)%5)],fill=PL[3]) for x in range(94,387,3)]; viga(d,94,18,94,71); viga(d,384,18,384,71)
    p=o.load()
    for y in range(0,14):
        a=100-y; 
        for x in range(a,W-a): c=VERDE[3] if y in(0,) or x in(a,W-a-1) else VERDE[(0,1,1,2)[y%4]] if (x*13+y*5)%23 else VERDE[2]; p[x,y]=tuple(int(c[i:i+2],16) for i in(1,3,5))+(255,)
    d.rectangle([82,14,397,17],fill='#23272E',outline=INK); d.line([(84,15),(395,15)],fill='#6B7480'); d.rectangle([390,18,393,58],fill='#23272E'); d.line([(391,18),(391,58)],fill='#6B7480')
    d.rounded_rectangle([106,24,373,69],5,fill='#10131F'); d.rounded_rectangle([106,23,373,67],5,fill='#2C3963',outline=INK); d.rounded_rectangle([109,26,370,64],3,outline='#E9E6DA'); d.line([(112,28),(367,28)],fill='#40508A')
    [d.ellipse([x-1,y-1,x+1,y+1],fill='#C9CEDA') for x in (113,366) for y in (30,60)]
    if t: m=linha(t,28,16,5,4,5); tinta(o,m,(W-m.width)//2,31,'#F6F3E8','#141A30',(1,2))
    return o
def faixa(t):
    "first Zanpakuto: the white sash of the shihakusho and the sword laid across the lap in jinzen (ch.408)"
    o,d=novo(); m=Image.new('L',(W,H)); dm=ImageDraw.Draw(m); top=lambda x:6+3*math.sin(x/46+.6)*(abs(x-240)/240)+1.5*math.sin(x/17)*(abs(x-240)/240); bot=lambda x:50+2.5*math.sin(x/39)
    dm.polygon([(x,top(x)) for x in range(44,437)]+[(x,bot(x)) for x in range(436,43,-1)],fill=255); reboco(o,[(0,0),(W,0),(W,H),(0,H)],8); f=o.copy(); o=Image.new('RGBA',(W,H)); o.paste(f,(0,0),m); d=ImageDraw.Draw(o)
    for k,(a,c) in enumerate(((.10,PL[1]),(.86,PL[1]),(.93,PL[2]))): d.line([(x,top(x)+(bot(x)-top(x))*(a+.012*math.sin(x/21+k))) for x in range(46,436)],fill=c)
    for x0,s in ((44,1),(436,-1)): # gathered cloth and the knots
        [d.line([(x0+s*2,28),(x0+s*(20+9*abs(j)),28+j*6)],fill=PL[2]) for j in range(-3,4)]
    d.line([(x,top(x)) for x in range(44,437)],fill=INK); d.line([(x,bot(x)) for x in range(44,437)],fill=INK)
    for s in (0,1):
        X=lambda x:W-1-x if s else x
        for p,c in (([(38,30),(47,33),(30,71),(14,66)],PL[1]),([(40,28),(48,34),(52,70),(38,71)],PL[0]),([(40,26),(20,12),(8,16),(10,30),(24,34),(40,32)],PL[0]),([(34,20),(48,17),(52,28),(48,40),(35,38)],PL[0])): q=[(X(a),b) for a,b in p]; d.polygon(q,fill=c); d.line(q+[q[0]],fill=INK)
        d.line([(X(36),27),(X(18),21)],fill=PL[2]); d.line([(X(39),24),(X(46),35)],fill=PL[2]); d.line([(X(44),45),(X(45),68)],fill=PL[2]); d.line([(X(37),42),(X(24),64)],fill=PL[2])
    if t: m=linha(t,29,16,6,4,3,12); tinta(o,m,(W-m.width)//2,14,INK)
    # the nameless sword: black grip, dark guard, plain blade
    y=57; d.rectangle([64,y-3,140,y+3],fill=INK); [d.polygon([(x,y-2),(x+3,y),(x,y+2),(x-3,y)],fill='#5B5F6B') for x in range(70,136,8)]; d.rectangle([62,y-4,67,y+4],fill='#3B404C',outline=INK); d.rectangle([139,y-7,144,y+7],fill='#4A505E',outline=INK); d.line([(141,y-5),(141,y+5)],fill='#8D95A6')
    b=[(145,y-3),(404,y-3),(420,y+3),(145,y+3)]; d.polygon(b,fill='#DCE4EE',outline=INK); d.line([(146,y-2),(404,y-2)],fill='#8D9AAE'); d.line([(146,y-1),(406,y-1)],fill='#B7C2D2'); d.line([(146,y+1),(412,y+1)],fill='#FFFFFF'); d.rectangle([145,y-3,151,y+3],fill='#B08A3E',outline=INK); return o
QUATRO=["1111111","1.1.1.1","1.1.1.1","1.1.1.1","11...11","1.....1","1111111"]
def quarto(t):
    "comfort: the barracks of the 4th Division, the one that heals (ch.93)"
    o,d=novo(); reboco(o,[(22,36),(457,36),(457,71),(22,71)],11); telhado(o,8,471,18,29,recuo=10,beiral=4); reboco(o,[(240,3),(352,34),(352,42),(128,42),(128,34)],12); d=ImageDraw.Draw(o)
    d.polygon([(142,38),(338,38),(338,71),(142,71)],fill=PL[0]); o2=o.copy(); reboco(o2,[(142,36),(338,36),(338,71),(142,71)],13); o.paste(o2.crop((142,36,339,72)),(142,36)); d=ImageDraw.Draw(o)
    d.line([(240,30),(240,30)],fill=INK); viga(d,240,0,118,34,5); viga(d,240,0,362,34,5); d.polygon([(233,0),(247,0),(244,7),(240,9),(236,7)],fill=WOOD[1],outline=INK)
    viga(d,24,36,24,71); viga(d,455,36,455,71); [viga(d,x,40,x,71) for x in (128,352)] if not t else None
    c=(240,22); d.polygon([(c[0]-22,c[1]),(c[0],c[1]-11),(c[0]+22,c[1]),(c[0],c[1]+11)],fill=INK); d.polygon([(c[0]-15,c[1]),(c[0]-8,c[1]-6),(c[0]+8,c[1]-6),(c[0]+15,c[1]),(c[0]+8,c[1]+6),(c[0]-8,c[1]+6)],fill=PL[0]); [o.putpixel((c[0]-3+i,c[1]-3+j),(23,18,14,255)) for j,l in enumerate(QUATRO) for i,q in enumerate(l) if q=='1']
    for x in (36,54,413,431): # lattice windows
        d.rectangle([x,46,x+12,64],fill=INK); [d.rectangle(r,fill='#CFC6AE') for r in ((x+2,48,x+4,54),(x+8,48,x+10,54),(x+2,57,x+4,62),(x+8,57,x+10,62),(x+6,50,x+6,60))]
    if t: m=linha(t,26,15,5,4,3,11); tinta(o,m,(W-m.width)//2,43,INK)
    d.line([(22,71),(457,71)],fill=INK); return o
# ---------------- concept B ----------------
def capa(a,b,cor='#C04A2E'):
    "B: chapter cover type (ch.176, 677): flat black, two inks, letters that touch and run off the block"
    o,d=novo(); d.rectangle([0,0,W,66],fill='#0B0908'); d.rectangle([0,0,W,3],fill=cor); m2=linha(b,70,42,14,10,2,12); m1=[linha(q,25,14,5,4,1) for q in a]; L=max(q.width for q in m1)+10+m2.width; x=(W-L)//2
    [tinta(o,q,x+max(z.width for z in m1)-q.width,9+i*28,'#F3EBDD') for i,q in enumerate(m1)]; m2=m2.crop((0,0,m2.width,64)); tinta(o,m2,x+L-m2.width,8,cor); return o
PT=dict(raca=(portao,'ESCOLHA SEU CAMINHO','CHOOSE YOUR PATH'),aparencia=(loja,'APARÊNCIA','APPEARANCE'),zanpakuto=(faixa,'MUNDO INTERIOR','INNER WORLD'),conforto=(quarto,'CONFORTO VISUAL','VISUAL COMFORT'))
if __name__=='__main__':
    os.makedirs(AQUI+'/titulos',exist_ok=True); v=[]
    for k,(f,p,e) in PT.items():
        for s,t in (('pt_br',p),('en_us',e),('vazio','')): i=f(t); i.save(f'{AQUI}/titulos/{k}_{s}.png'); v.append(i)
    capa(['ESCOLHA','SEU'],'CAMINHO').save(AQUI+'/titulos/conceito_b_raca.png'); v.append(capa(['ESCOLHA','SEU'],'CAMINHO'))
    o=Image.new('RGB',(3*W+40,5*(H+10)+10),'#2A3350'); [o.paste(i,(10+n%3*(W+10),10+n//3*(H+10)),i) for n,i in enumerate(v)]; o.save(AQUI+'/tmp/tit.png'); c=o.crop((0,0,500,o.height)); c.resize((1500,o.height*3),0).save(AQUI+'/tmp/tit3.png')
