"""Mock-ups with the game's own art. Units: 1 unit = 1 art pixel = 2 screen pixels, canvas 960x540 units."""
import sys,json,math,random,colorsys,os
import numpy as np
from PIL import Image,ImageDraw,ImageFilter
from mc import GL,png
H=os.path.dirname(os.path.abspath(__file__))+'/'; R=os.path.abspath(H+'../../../..')+'/'; ART=H+'pecas/'; G=R+'src/main/resources/assets/bleachmod/textures/gui/'; F=R+'src/main/resources/assets/bleachmod/'
OUT=os.environ.get('SAIDA',R+'Docs/planejamento/interface-esquema/design-atual').rstrip('/')+'/'; os.makedirs(OUT,exist_ok=True)
def rgba(c,a=255):
    if isinstance(c,tuple): return c if len(c)==4 else (*c,a)
    c=c.lstrip('#'); return tuple(int(c[i:i+2],16) for i in(0,2,4))+(a,)
def im(p): return (p if isinstance(p,Image.Image) else Image.open(p if p[0]=='/' else G+p)).convert('RGBA')
TF={}
def _tf():
    p=json.load(open(F+'font/title.json'))['providers'][0]; t=im(F+'textures/font/title.png'); rows=p['chars']; cw=t.width//16; ch=t.height//len(rows)
    k=p['height']/ch
    for r,row in enumerate(rows):
        for c,q in enumerate(row):
            if q=='\0' or q in TF: continue
            g=t.crop((c*cw,r*ch,(c+1)*cw,(r+1)*ch)); b=np.where(np.array(g)[...,3].any(0))[0]
            if len(b): TF[q]=(g.crop((0,0,b[-1]+1,ch)),b[-1]+1)
    return ch
TH=_tf()
def tint(i,hue=None,sat=1.,val=1.,keepwhite=True):
    a=np.array(im(i)).astype(float); rgb=a[...,:3]/255; mx=rgb.max(-1); mn=rgb.min(-1); s=np.where(mx>0,(mx-mn)/np.maximum(mx,1e-6),0)*sat
    if hue is None: g=mx[...,None]*0+mx[...,None]; out=g*(1-s[...,None])+rgb*s[...,None] if sat else np.repeat((rgb@[.3,.59,.11])[...,None],3,-1)
    else:
        h=np.array(colorsys.hsv_to_rgb(hue,1,1)); s=s.clip(0,1)[...,None]; out=mx[...,None]*(1-s+s*h)
    a[...,:3]=(out*val*255).clip(0,255); return Image.fromarray(a.astype(np.uint8),'RGBA')
def shift(i,hue):
    "Only the blue pixels change colour: red accents, black and white stay."
    i=im(i); a=np.array(i).astype(int); t=np.array(tint(i,hue)); m=(a[...,2]>a[...,0]+18); o=np.array(i); o[m]=t[m]; return Image.fromarray(o,'RGBA')
def state(p,n,k): i=im(p); w=i.width//n; return i.crop((k*w,0,(k+1)*w,i.height))
def nine(i,w,h,s):
    w,h=round(w),round(h); i=im(i); l,t,r,b=s; W,H=i.size; o=Image.new('RGBA',(w,h)); xs=[(0,l,0,l),(l,W-r,l,w-r),(W-r,W,w-r,w)]; ys=[(0,t,0,t),(t,H-b,t,h-b),(H-b,H,h-b,h)]
    for a,c,d,e in xs:
        for f,g,j,k in ys:
            if e>d and k>j and c>a and g>f:
                p=i.crop((a,f,c,g)); o.paste(p.resize((e-d,k-j),0),(d,j))
    return o
class C:
    def __init__(s,bg=None,size=(1920,1080)): s.im=(bg.resize(size,Image.LANCZOS) if bg else Image.new('RGB',size,(20,24,34))).convert('RGBA')
    def put(s,i,x,y,w=None,h=None,a=1.,smooth=False,k=2):
        i=im(i); w=i.width if w is None else w; h=i.height if h is None else h; i=i.resize((max(1,round(w*k)),max(1,round(h*k))),Image.LANCZOS if smooth else 0)
        if a<1: q=np.array(i); q[...,3]=(q[...,3]*a).astype(np.uint8); i=Image.fromarray(q,'RGBA')
        o=Image.new('RGBA',s.im.size); o.paste(i,(round(x*k),round(y*k))); s.im.alpha_composite(o)
    def rect(s,x,y,w,h,c,a=255,k=2): o=Image.new('RGBA',s.im.size); o.paste(rgba(c,a),(round(x*k),round(y*k),round((x+w)*k),round((y+h)*k))); s.im.alpha_composite(o)
    def dim(s,a): s.im.alpha_composite(Image.new('RGBA',s.im.size,(6,8,16,a)))
    @staticmethod
    def tw(t,k=3): return sum(GL.get(c,GL['?'])[2] for c in t)*k/2-k/2
    def text(s,t,x,y,c='#FFFFFF',k=3,al='l',sh=True,u=2):
        """y = top of the capitals, in units; k = screen px per font px."""
        X=x*u; W=(sum(GL.get(q,GL['?'])[2] for q in t)-1)*k
        if al=='c': X-=W/2
        if al=='r': X-=W
        for off,col in (((k,k),tuple(v//4 for v in rgba(c)[:3])+(255,)),((0,0),rgba(c))) if sh else (((0,0),rgba(c)),):
            m=np.zeros((s.im.height,s.im.width),bool); px=round(X)+off[0]; py=round(y*u)+off[1]
            for q in t:
                g,asc,adv=GL.get(q,GL['?'])
                for yy,xx in zip(*np.where(g)):
                    b=py+(yy+7-asc)*k; a=px+xx*k
                    if a>=0 and b>=0: m[b:b+k,a:a+k]=True
                px+=adv*k
            L=np.zeros((*m.shape,4),np.uint8); L[m]=col; s.im.alpha_composite(Image.fromarray(L,'RGBA'))
        return (X+W)/u
    def wrap(s,t,w,k=3):
        out=[];cur=''
        for q in t.split(' '):
            n=(cur+' '+q).strip()
            if s.tw(n,k)>w and cur: out.append(cur);cur=q
            else: cur=n
        return out+[cur]
    def para(s,t,x,y,w,c='#FFFFFF',k=3,lh=None,**o):
        lh=lh or k*5/1.5/2+ (7*k/2-k*1.67)+0
        for l in s.wrap(t,w,k): s.text(l,x,y,c,k,**o); y+=lh
        return y
    def title(s,t,x,y,al='c',sp=-3,scale=1.,maxw=None,hue=None):
        """Bitmap title font of the game; y = top of the 20-unit line."""
        k=20/TH*scale; ws=[(TF[q][1]*k+scale+sp*scale if q in TF else 6*scale) for q in t]; W=sum(ws)
        if maxw and W>maxw: return s.title(t,x,y+(1-maxw/W)*10*scale,al,sp,scale*maxw/W,None,hue)
        if al=='c': x-=W/2
        for q,w in zip(t,ws):
            if q in TF:
                g=TF[q][0]; g=tint(g,hue) if hue is not None else g; s.put(g,x,y,g.width*k,g.height*k,smooth=True)
            x+=w
        return x
def save(c,n,q=90):
    i=c.im.convert('RGB'); p=OUT+n+'.jpg'
    while True:
        i.save(p,quality=q,optimize=True,subsampling=0)
        if os.path.getsize(p)<900_000 or q<74: break
        q-=4
    print(n,i.size,os.path.getsize(p)//1000,'KB'); return p
# ---------- shared pieces ----------
def orb():
    p=im('ui/header_plaque.png'); cx,cy,r=92.5,33.5,21.3; a=np.array(p.crop((70,11,116,57))); yy,xx=np.mgrid[0:46,0:46]; a[((xx+70.5-cx-.5)**2+(yy+11.5-cy)**2)>r*r]=0; return Image.fromarray(a,'RGBA')
def orbflame():
    p=im('ui/header_plaque.png'); m=Image.new('L',p.size); ImageDraw.Draw(m).polygon([(42,14),(56,0),(82,0),(82,58),(74,55),(70,41),(56,41),(46,37)],fill=255)
    f=Image.new('RGBA',p.size); f.paste(p,(0,0),m); f=f.crop((40,0,116,57)); o=orb(); f.alpha_composite(o,(30,11)); return f
ORB=orb(); ORBF=orbflame()
def window(c,x=20,y=42,w=920,h=460,fill=True,hue=None):
    if fill: c.put(nine('ui/window_fill.png',w-10,h-10,(120,90,120,90)),x+5,y+5)
    f=nine('ui/window_frame.png',w,h,(200,40,190,40)); c.put(shift(f,hue) if hue is not None else f,x,y)
def btn(c,t,x,y,w,h=26,st=0,k=3,col=None):
    """st: 0 normal, 1 hover, 2 pressed, 3 disabled."""
    i=state('ui/button_wide.png',4,st); c.put(nine(i,w,47,(24,10,40,10)),x,y,w,h); c.text(t,x+w/2,y+h/2-7*k/4,col or ('#8C93A0' if st==3 else '#FFFFFF'),k,'c')
def row(c,x,y,w,h,st=0): c.put(nine(state('journal/quest_row.png',5,st),w,42,(14,10,30,10)),x,y,w,h)
TABS=['Missões','Personagem','Zanpakutō','Guia']
def header(c,t,sel,sp='3.000 SP',hue=None):
    c.put('ui/header_plaque.png',260,0); c.title(t.upper(),480,26,maxw=300)
    w=215
    for i,n in enumerate(TABS): x=38+i*223; row(c,x,70,w,29,2 if i==sel else 0); c.text(n,x+w/2,79.5,'#FFFFFF' if i==sel else '#C9D6E6',3,'c')
    for i,q in ((0,2),(1,870)): fl=im('ui/corner_flame_%s.png'%('left','right')[i]); c.put(shift(fl,hue) if hue is not None else fl,q+(0 if not i else 34),438)
SUB=['História','Zanpakutō','Formação','Ordens']
def subtabs(c,sel,lock=()):
    w=215
    for i,n in enumerate(SUB): btn(c,n,38+i*223,101,w,24,(1 if i==sel else 0),3,'#FFE066' if i==sel else ('#8C93A0' if i in lock else '#D8E6F5'))
def section(c,t,x,y,hue=None):
    i=nine('ui/section_header_small.png',round(max(180,c.tw(t.upper())+110)),24,(40,2,100,2)); c.put(shift(i,hue) if hue is not None else i,x,y); c.text(t.upper(),x+30,y+9,'#5FD4FF' if hue is None else '#FFD0E2',3,sh=True)
INK='#3A2A1C'
def lockicon(c,x,y,h=14): c.put('forms/lock.png',x,y,h*30/36,h)
def panel(c,x,y,w,h,a=150,edge='#1E6FB8',fill='#030A1C'):
    c.rect(x,y,w,h,fill,a)
    for r in ((x+2,y,w-4,1),(x+2,y+h-1,w-4,1),(x,y+2,1,h-4),(x+w-1,y+2,1,h-4)): c.rect(*r,edge,255)
def parchment(c,x,y,w,h,title,meta,secs,buttons,hue=None,done=False):
    c.put(nine('ui/parchment_journal.png',w,h,(60,60,60,60)),x,y)
    m=im('ui/parchment_mask_small.png'); c.put(m,x+w-m.width-10,y+8,a=.55); m=im('ui/parchment_castle_small.png'); c.put(m,x+w-m.width-8,y+h-m.height-8)
    b=im('ui/title_brush.png'); b=nine(b,min(w-26,236),48,(60,4,80,4)); c.put(b,x+8,y+8)
    c.title(title,x+34,y+19,'l',-4,1,min(w-90,178)); c.text(meta,x+24,y+58,'#6B5540',3,sh=False); Y=y+72
    for s in secs:
        section(c,s[0],x+16,Y,hue); Y+=28
        for l in s[1]:
            if isinstance(l,tuple): # objective marker
                c.put(state('journal/objective_marker.png',3,l[0]),x+22,Y-4); L=c.wrap(l[1],w-70); 
                for q in L: c.text(q,x+42,Y,INK,3,sh=False); Y+=13
                Y+=3
            elif callable(l): Y=l(c,x+22,Y)
            else: 
                for q in c.wrap(l,w-46): c.text(q,x+22,Y,INK,3,sh=False); Y+=13
        Y+=3
    bw=(w-36-6*(len(buttons)-1))/len(buttons)
    for i,(t,st) in enumerate(buttons): btn(c,t,x+18+i*(bw+6),y+h-40,bw,26,st,3)
    return Y
def capture(n='01-explore',blur=0):
    i=Image.open(R+f'Docs/planejamento/postura-combate/captura-2026-12-22/1280x720/{n}.jpg').convert('RGB'); return i.filter(ImageFilter.GaussianBlur(blur)) if blur else i
def menu(): c=C(capture('01-explore',1)); c.dim(165); return c
def pixel(i,w,h,cols=64,box=None):
    """Scene turned into art pixels (1 unit each)."""
    i=im(i).convert('RGB'); 
    if box: i=i.crop(box)
    r=max(w/i.width,h/i.height); i=i.resize((round(i.width*r),round(i.height*r)),Image.LANCZOS); a=(i.width-w)//2; b=(i.height-h)//2; i=i.crop((a,b,a+w,b+h))
    return i.quantize(cols,dither=0).convert('RGBA')
