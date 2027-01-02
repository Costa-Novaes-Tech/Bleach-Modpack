"""HUD at the size the user plays: 420x264 GUI points. Drawn at 1680x1056, 4 px per point.
FUNDO = folder with the clean backdrops explora.png and combate.png (captures of the client, no HUD)."""
from hud import *
from mc import png
U=4; W_,H_=1680,1056; BG=os.environ.get('FUNDO','')
CUT=((0,49,30,240),(49,79,36,250),(79,118,26,255))   # rows y0..y1, one tick of each bar removed, where
WID=(267,254,232); X0=(143,166,186)
def panel(life,rei,sta,tr):
    """The approved panel with one tick less in each bar, art 1:1, no baked numbers."""
    h=C(size=(520,140)); h.im=Image.new('RGBA',(520,140)); v=[]
    for (a,b,p,cx),val,w in zip(CUT,(life,rei,sta),WID): v.append(min(1,((w-p)*val+(p if (w-p)*val>40 else 0))/w))
    keep=C.text; C.text=lambda *_,**__:0              # numbers come later, in whole pixels
    try: bars(h,*v,tr)
    finally: C.text=keep
    src=np.array(h.im)[12:130,16:496]; out=np.zeros((118,480,4),np.uint8)
    for a,b,p,cx in CUT: r=np.delete(src[a:b],np.s_[cx:cx+p],1); out[a:b,:480-p]=r
    return Image.fromarray(out,'RGBA')
class S(C):
    def __init__(s,n):
        f=BG+'/'+n+'.png'; s.im=(Image.open(f).convert('RGB').resize((W_,H_),0) if os.path.exists(f) else Image.new('RGB',(W_,H_),(96,128,96))).convert('RGBA')
    def fill(s,x,y,w,h,c,a=255): s.rect(x,y,w,h,c,a,k=1)               # in screen pixels
    def t(s,t,x,y,c='#FFFFFF',k=2,**o): return s.text(t,x,y,c,k,u=1,**o)  # in screen pixels
    def art(s,i,x,y,k=1): i=im(i); s.im.alpha_composite(i.resize((round(i.width*k),round(i.height*k)),0),(round(x),round(y)))
def status(s,life,rei,sta,tr,x=6,y=8):
    s.art(panel(life,rei,sta,tr),x,y)
    for v,cx,cy,p in ((life,432,31,30),(rei,439,60,36),(sta,435,89,26)): s.t(f'{round(v*100)}',x+cx-p+1,y+cy,k=2,al='c')
def needle(s,cx,cy,deg,k=2):
    for y in range(-9,10):
        for x in range(-9,10):
            d=math.hypot(x,y)
            if d<=9.3: s.fill(cx+x*k,cy+y*k,k,k,'#E8C547' if d>8.2 else '#0A0E20')
    a=math.radians(deg); tx,ty=round(math.sin(a)*6),-round(math.cos(a)*6)
    def ln(x1,y1,x2,y2):
        n=max(abs(x2-x1),abs(y2-y1),1)
        for i in range(n+1): s.fill(cx+round(x1+(x2-x1)*i/n)*k,cy+round(y1+(y2-y1)*i/n)*k,k,k,'#FFD75A')
    ln(-tx//2,-ty//2,tx,ty)
    for w in(-.7,.7): ln(tx,ty,tx-round(math.sin(a+w)*4),ty+round(math.cos(a+w)*4))
def fade(s,x,y,w,h,a=190):
    """no box: a shade that is born at the right edge and dies to the left"""
    g=np.zeros((h,w,4),np.uint8); g[...,:3]=(10,12,26); g[...,3]=(np.clip(np.linspace(0,1.7,w),0,1)*a).astype(np.uint8)[None]; s.im.alpha_composite(Image.fromarray(g,'RGBA'),(x,y))
def mission(s,title,obj,dist,deg,new=False,y=210):
    k=3 if new else 2; o=obj+('   '+dist if dist and not new else ''); w=max(C.tw(o,2)*2, C.tw(title,3)*2 if new else 0); w=int(w)+(64 if dist else 28); w+=70+(24 if new and dist else 0); h=88 if new else 44; x=W_-w
    fade(s,x,y,w,h); s.fill(W_-6,y,6,h,'#E8C547')
    r=W_-((86 if new else 62) if dist else 22)
    if new: s.t(title,r,y+12,'#FFE48A',3,al='r'); s.t(obj,r,y+42,'#FFFFFF',2,al='r'); s.t(dist,r,y+64,'#E8C547',2,al='r')
    else: s.t(o,r,y+15,'#FFFFFF',2,al='r')
    if dist: needle(s,W_-(46 if new else 34),y+h//2-1,deg,3 if new else 2)
def hotbar(s,sel=1,food=True):
    w=png('gui/widgets.png'); i=png('gui/icons.png'); x=(W_-182*U)//2; y=H_-22*U; s.art(w.crop((0,0,182,22)),x,y,U); s.art(w.crop((0,22,24,46)),x-U+sel*20*U,y-U,U); s.art(i.crop((0,64,182,69)),x,y-7*U,U)
    if food:
        for n in range(10): fx=x+(182-9-n*8)*U; s.art(i.crop((16,27,25,36)),fx,y-17*U,U); s.art(i.crop((52,27,61,36)),fx,y-17*U,U)
def cross(s): i=png('gui/icons.png').crop((0,0,15,15)); i=np.array(i); i[...,3]=np.where(i[...,:3].sum(-1)>0,255,0); s.art(Image.fromarray(i,'RGBA'),(W_-15*U)//2,(H_-15*U)//2,U)
def combatbar(s,k=3):
    """the approved posture bar; k = screen px per art px"""
    t=C(size=(700,90)); t.im=Image.new('RGBA',(700,90)); t.fill=lambda x,y,w,h,c,a=255:t.rect(x,y,w,h,c,a,k=2)
    q=lambda t_,x,y,c='#FFFFFF',k=2,**o: C.text(t,t_,x,y,c,k,u=2,**o); t.t=q; T=G+'technique/'
    m=im('forms/medal_shikai.png').crop((352,0,528,127)); t.put(m,0,2,47,34,smooth=True)
    for i,(ic,st,lb) in enumerate((('petal_cut','ready',''),('petal_stream','ready',''),('petal_convergence','cd','5'),('petal_guard','ready',''))): slot(t,51+i*34,4,T+'senbonzakura/'+ic+'.png',str(i+1),'#E0407E','#C03068',st,lb)
    slot(t,51+4*34+4,4,T+'benihime/byakurai.png','F','#3C8CE8','#2458B0')
    belt=capture('03-shikai').crop((790,650,975,708)).convert('RGBA'); b=t.im.crop((0,0,2*(51+5*34+8),82)); W=b.width+belt.width+8; o=Image.new('RGBA',(W,82)); o.alpha_composite(b); o.alpha_composite(belt,(b.width+8,20))
    o=o.resize((W*k//2,82*k//2),0 if k%2==0 else Image.LANCZOS); s.im.alpha_composite(o,((W_-o.width)//2,H_-o.height-4)); return o.height
def boss(s,name,v):
    b=png('gui/bars.png'); x=(W_-182*U)//2; s.art(b.crop((0,20,182,25)),x,12*U,U); s.art(b.crop((0,25,int(182*v),30)),x,12*U,U); s.t(name,W_/2,3*U,k=U,al='c')
def explora(new):
    s=S('explora'); cross(s); hotbar(s); status(s,1,1,.82,0); mission(s,'Um Hollow por perto','Derrote o primeiro Hollow',('Hollow, ' if new else '')+'23 m',38,new); return s
def combate():
    s=S('combate'); cross(s); combatbar(s); status(s,.86,.91,.64,1); boss(s,'Menos Grande',.65); mission(s,'','Hollows atraídos 1/3','',0); return s
def board(before,after):
    """before = real capture of the client at the same size"""
    o=C(size=(2560,880)); o.im=Image.new('RGBA',(2560,880),(16,19,30,255))
    for n,(i,t) in enumerate(((Image.open(before).convert('RGB'),'Antes'),(after.im.convert('RGB'),'Depois'))): o.im.paste(i.resize((1260,792),Image.LANCZOS),(10+n*1280,78)); o.text(t,10+n*1280,22,'#FFE066',4,u=1)
    save(o,'hud-0-antes-e-depois',94)
if __name__=='__main__':
    for n,s in (('hud-1-explorando',explora(False)),('hud-2-missao-nova',explora(True)),('hud-3-combate',combate())): save(s,n,94)
    if os.environ.get('ANTES'): board(os.environ['ANTES'],combate())
