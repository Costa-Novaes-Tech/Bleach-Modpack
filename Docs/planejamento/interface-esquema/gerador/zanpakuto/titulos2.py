"""Screen titles, second round: the neon language of the in-game windows (navy plate, cyan neon line, angular red cuts, gold title
font). One FAMILY: `base()` draws the shared plate and `fim()` the lettering; each title only adds its ends. No orbs, no fire.
Everything is drawn here by code. 480x72, transparent. Usage: python3 titulos2.py -> titulos-2/<name>_{pt_br,en_us,vazio}.png"""
import os,sys,math
AQUI=os.path.dirname(os.path.abspath(__file__)); sys.dont_write_bytecode=True; REPO='/home/user/Bleach-Modpack'; os.environ.setdefault('SAIDA',AQUI); sys.path[:0]=[REPO+'/Docs/planejamento/interface-esquema/gerador']
import numpy as np
from PIL import Image
import kit
from kit import TF,TH
W,H=480,72; C=lambda h:np.array([int(h[i:i+2],16) for i in(1,3,5)],float)
OUT,NAVY,DEEP,CY,CY2,BLU,RED,RED2='#000009','#000A22','#00051A','#10ECFF','#00C4FA','#0070E0','#F80030','#A8001E'
class P:
    def __init__(s,w=W,h=H): s.a=np.zeros((h,w,4),np.uint8); s.Y,s.X=np.mgrid[0:h,0:w]+.5; s.n=np.random.default_rng(4).random((h,w))
    def put(s,m,c):
        c=np.asarray(C(c) if isinstance(c,str) else c); s.a[...,:3][m]=(c[m] if c.ndim==3 else c).clip(0,255); s.a[...,3][m]=255
    def img(s): return Image.fromarray(s.a,'RGBA')
def poli(s,p):
    "signed distance to a polygon, negative inside"
    d=np.full(s.X.shape,1e9); ins=np.zeros(s.X.shape,bool); n=len(p)
    for i in range(n):
        (x0,y0),(x1,y1)=p[i],p[(i+1)%n]; ex,ey=x1-x0,y1-y0; t=(((s.X-x0)*ex+(s.Y-y0)*ey)/(ex*ex+ey*ey+1e-9)).clip(0,1); d=np.minimum(d,np.hypot(s.X-x0-t*ex,s.Y-y0-t*ey))
        c=(y0>s.Y)!=(y1>s.Y); ins^=c&(s.X<(x1-x0)*(s.Y-y0)/((y1-y0) or 1e-9)+x0)
    return np.where(ins,-d,d)
def spline(p,fecha=False,n=14):
    p=[np.array(q,float) for q in p]; k=len(p); g=lambda i:p[i%k] if fecha else p[min(max(i,0),k-1)]; o=[]
    for i in range(k if fecha else k-1):
        a,b,c,d=g(i-1),g(i),g(i+1),g(i+2)
        for t in np.linspace(0,1,n,endpoint=False): o.append(tuple(.5*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3)))
    return o+([] if fecha else [tuple(p[-1])])
def neon(s,fase=0.):
    k=.55+.4*np.sin(s.X/41+fase)+.2*(s.n-.5); c=np.empty(s.X.shape+(3,)); c[...]=C('#0098F8'); c[k>.36]=C(CY2); c[k>.6]=C(CY); c[k>.98]=C('#90FCFF'); return c
def peca(s,p,l=2.,fill=NAVY,fase=0.,inner=True,cor=None):
    "one plate piece: dark outline, cyan line, dark gap, thin blue line, navy inside -- the profile of window_frame.png"
    d=poli(s,p); s.put(d<1.8,OUT); s.put(d<0,neon(s,fase) if cor is None else cor); s.put(d<-l,'#000414'); s.put(d<-l-1.4,fill)
    if inner: s.put((d<-l-2)&(d>-l-3),'#003C9C')
    else: s.put((d<-l-1.4)&(d>-l-4.5-3*s.n),'#00174E'); s.put((d<-l-1.4)&(d>-l-2.2-1.6*s.n),'#002A7C')
    return d
def linha(s,L,w=.7,c=CY,halo='#0050B8'):
    f=np.full(s.X.shape,1e9)
    for q in L:
        for (x0,y0),(x1,y1) in zip(q,q[1:]): ex,ey=x1-x0,y1-y0; t=(((s.X-x0)*ex+(s.Y-y0)*ey)/(ex*ex+ey*ey+1e-9)).clip(0,1); f=np.minimum(f,np.hypot(s.X-x0-t*ex,s.Y-y0-t*ey))
    if halo: s.put(f<w+.9,halo)
    s.put(f<w,c)
def corte(s,p):
    "angular red accent, lit on the upper edge"
    d=poli(s,p); y=min(q[1] for q in p); s.put(d<1.1,OUT); s.put(d<0,RED2); s.put(d<-.4,RED); s.put((d<0)&(s.Y<y+1.6),'#FF7058')
par=lambda x,y,w,h,inc:[(x,y),(x+w,y),(x+w+inc,y+h),(x+inc,y+h)]
esp=lambda p:[(W-x,y) for x,y in p]
def base(s,x0=92,x1=388,y0=17,y1=57,ch=10,fase=0.):
    "SHARED PLATE: chamfered navy field with the worn texture of the windows and two red cuts on opposite corners"
    p=[(x0+ch,y0),(x1-ch,y0),(x1,y0+ch),(x1,y1-ch),(x1-ch,y1),(x0+ch,y1),(x0,y1-ch),(x0,y0+ch)]; d=peca(s,p,2.2,fase=fase); g=d<-5.6
    m=np.sin(s.X/23+s.Y/7+fase)+np.sin(s.X/11-s.Y/9+2*fase)*.7+.9*(s.n-.5); s.put(g&(m>.75),'#001338'); s.put(g&(m>1.25)&(s.n>.35),'#001A4C')
    e=np.abs(s.X-(x0+x1)/2)/((x1-x0)/2); s.put(g&(e>.80)&(((s.X+s.Y)%7)<2.2)&(e<.93),'#002A6C') # hatching towards the ends
    return d
def aba(s,x,y,w=52,cima=False,e=1):
    "the raised tab with two red cuts, signature of the window frame; it hangs under the plate or stands on it"
    h=11; k=-1 if cima else 1; p=[(x-w/2-6,y-3*k),(x+w/2+6,y-3*k),(x+w/2-3,y+h*k),(x-w/2+3,y+h*k)]; d=peca(s,p,1.8,inner=False)
    s.put((np.abs(s.X-x)<w/2+3)&(np.abs(s.Y-(y-2.2*k))<2.6),NAVY); y0=y-7.6 if cima else y+1.6
    for i in (-1,0,1): corte(s,par(x-4+i*11-1.5*e,y0,7,5.6,3*e))
def letras(i,t,cx,y,alt=23,maxw=None):
    k=alt/TH; ws=[(TF[q][1]*k-alt*.12 if q in TF else alt*.36) for q in t]; L=sum(ws); k2=min(1,(maxw or 1e9)/L); x=cx-L*k2/2; k*=k2; y+=alt*(1-k2)/2; big=Image.new('RGBA',(W*4,H*4))
    for q,w in zip(t,ws):
        if q in TF: g=TF[q][0]; g=g.resize((max(1,round(g.width*k*4)),max(1,round(g.height*k*4))),Image.LANCZOS); big.alpha_composite(g,(round(x*4),round(y*4)))
        x+=w*k2
    i.alpha_composite(big.resize((W,H),Image.LANCZOS)); return i
def fim(s,t,cx=240,y=25,alt=26,maxw=250): i=s.img(); return letras(i,t.upper(),cx,y,alt,maxw) if t else i
# ------------------------------------------------------------------------------------------------ ends
def raca(t):
    "Hell Butterfly: the plate is the body, the four wings open at the ends; the red is the crescents of the hind wing (ep. 48)"
    s=P()
    for f in (0,1):
        Q=esp if f else (lambda p:p)
        tras=Q(spline([(112,40),(84,37),(56,38),(36,43),(29,50),(37,54),(37,60),(47,61),(50,67),(60,65),(67,69.5),(77,65),(94,63),(112,56)],True)); cauda=Q(spline([(48,58),(36,62),(22,63),(8,68.5),(6,65.5),(18,60),(34,57),(46,54)],True)); peca(s,cauda,1.4,inner=False)
        frente=Q(spline([(112,38),(94,21),(70,8),(44,2),(20,2),(8,8),(12,15),(6,20),(14,25),(12,31),(23,33),(27,38),(44,38),(70,40),(96,44)],True)); peca(s,tras,1.7,fase=1,inner=False)
        peca(s,frente,2.,fase=2+f,inner=False)
        for a,b in (((100,36),(24,8)),((99,37),(20,18)),((99,37),(20,26)),((99,39),(33,34))): linha(s,[Q([a,((a[0]+b[0])/2,(a[1]+b[1])/2+1.5),b])],.45,'#0088E8','#00205C')
        for a,b in (((102,45),(46,46)),((102,48),(50,57)),((104,52),(66,62))): linha(s,[Q([a,b])],.4,'#0070D0','#00205C')
        for cx,cy,r in ((39,49.5,4.4),(46,56.5,4.4),(57,61,4.2),(69,63.5,3.8)): # crescents
            cx=W-cx if f else cx; D=np.hypot(s.X-cx,s.Y-cy); D2=np.hypot(s.X-cx-(-2 if f else 2),s.Y-cy+1.4); m=(D<r)&(D2>r-.5); s.put((D<r+.8)&(D2>r-1.1),OUT); s.put(m,RED)
    for f in (0,1): Q=esp if f else (lambda p:p); q=Q(spline([(236,18),(230,9),(219,5),(208,7)])); linha(s,[q],1.,CY,OUT); x,y=q[-1]; D=np.hypot(s.X-x,s.Y-y); s.put(D<3.4,OUT); s.put(D<2.4,CY); s.put(D<1.2,'#D8FCFF')
    aba(s,240,57); base(s,94,386,17,57,12); s.put((np.abs(s.X-240)<26)&(s.Y>54.5)&(s.Y<57.4),NAVY)
    return fim(s,t)
def aparencia(t):
    "The uniform on its rack: crossed collar at the centre, square sleeves hanging at the ends with the light lining at the cuff"
    s=P()
    for f in (0,1):
        Q=esp if f else (lambda p:p)
        peca(s,Q([(120,12),(120,56),(74,56),(66,69),(14,69),(8,62),(22,12)]),2.2,fase=1+f,inner=False)
        for a,b,c in (((40,18),(33,40),(30,61)),((58,18),(55,40),(56,61)),((76,18),(72,36),(66,52))): linha(s,[Q([a,b,c])],.45,'#0068C8','#001C54')
        d=poli(s,Q([(12.4,60.4),(14.4,53),(68,53),(65,66.4),(15.6,66.4)])); s.put(d<.9,OUT); s.put(d<0,'#0098E0'); s.put(d<-1,'#B8F8FF'); s.put((d<-1)&(s.n>.86),'#58D8F8')
    aba(s,240,58,60); base(s,86,394,17,58,6); s.put((np.abs(s.X-240)<30)&(s.Y>55.5)&(s.Y<58.4),NAVY)
    for Q,z in ((esp,0),(lambda p:p,1)): # collar: right side below, left side over it (hidari-mae)
        g=Q([(208,2),(222,2),(251,30 if z else 30),(236,30)]); g=[(x,min(y,24)) if 0 else (x,y) for x,y in g]; d=poli(s,Q([(204,2),(222,2),(246,24),(228,24)])); s.put(d<1.6,OUT); s.put(d<0,neon(s,z)); s.put(d<-1.8,'#000C2C')
        d=poli(s,Q([(220,2),(225.5,2),(247.5,22),(244,24)])); s.put(d<.8,OUT); s.put(d<0,'#D0FBFF')
    d=poli(s,[(229,2),(251,2),(240,12)]); s.put(d<-.4,RED2); s.put(d<-1.4,RED); s.put((d<0)&(s.Y<3.4),'#FF7058')
    return fim(s,t,240,28,25)
def zanpakuto(t):
    "The plate is a sword: wrapped grip and guard on the left, the blade leaves on the right"
    s=P(); y=37
    p=[(376,26),(436,26),(458,30),(474,40),(452,48),(376,48)]; d=peca(s,p,1.8,fase=1,inner=False); g=d<-1.8; s.put(g&(s.Y>40.5+1.3*np.sin(s.X/5.2)+.5*np.sin(s.X/2.3)),'#CFFBFF'); s.put(g&(s.Y>41.5+1.3*np.sin(s.X/5.2)+.5*np.sin(s.X/2.3)),'#F6FFFF'); s.put(g&(s.Y<33),'#002C78'); linha(s,[[(440,30),(446,40),(442,46)]],.4,'#0088E8',None)
    p=[(6,28),(12,25),(82,27),(82,47),(12,49),(6,46)]; d=peca(s,p,1.8,fase=2,inner=False); g=d<-2.4
    for i in range(6): x=20.5+i*11; k=np.abs(s.X-x)/5.6+np.abs(s.Y-y)/8.4; s.put(g&(np.abs(k-1)<.16),'#0070E0'); q=np.abs(s.X-x)/2.6+np.abs(s.Y-y)/4.2; s.put(g&(q<1.35),OUT); s.put(g&(q<1),'#D8FCFF' if i%2 else CY)
    s.put(g&(s.X<14),'#0060C0')
    aba(s,340,57,52,e=-1); base(s,92,392,17,57,8); s.put((np.abs(s.X-340)<26)&(s.Y>54.5)&(s.Y<57.4),NAVY)
    p=[(82,8),(94,8),(99,14),(99,60),(94,66),(82,66),(77,60),(77,14)]; peca(s,p,2.,fase=1,inner=False); corte(s,[(83,14),(93,14),(93,23),(83,29)]); corte(s,[(83,51),(93,45),(93,60),(83,60)]); linha(s,[[(88,33),(88,42)]],1.1,'#D8FCFF')
    return fim(s,t,246,24.5,26,240)
def conforto(t):
    "Gentian, the 4th Division flower, resting at both ends; every line is a curve, nothing points or cuts"
    s=P()
    for f in (0,1):
        Q=esp if f else (lambda p:p)
        for q in ([(98,40),(80,54),(56,63),(34,63),(52,53),(74,42)],[(98,34),(80,20),(56,11),(34,11),(52,21),(74,32)]): peca(s,Q(spline(q,True)),1.5,fase=1,inner=False)
        linha(s,[Q(spline([(92,43),(68,53),(44,61)])),Q(spline([(92,31),(68,21),(44,13)]))],.4,'#0070D0','#00205C')
        for q,l in (([(92,37),(72,24),(48,22),(28,25),(14,20),(20,31),(34,35),(60,37)],1.7),([(92,37),(72,50),(48,52),(28,49),(14,54),(20,43),(34,39),(60,37)],1.7),([(94,37),(70,29),(42,30),(8,37),(42,44),(70,45)],1.9)): peca(s,Q(spline(q,True)),l,fase=2+f,inner=False)
        linha(s,[Q([(84,37),(52,37),(22,37)]),Q(spline([(80,35),(56,33),(36,34)])),Q(spline([(80,39),(56,41),(36,40)]))],.4,'#0088E8','#00205C')
        D=np.hypot((s.X-(W-85 if f else 85))/6,(s.Y-37)/8.5); s.put(D<1.25,OUT); s.put(D<1,RED2); s.put(D<.8,RED); s.put((D<.8)&(s.Y<31),'#FF7058')
    x0,x1,y0,y1=88,392,17,57; p=[]
    for cx,cy,a in ((x1-17,y0+17,-90),(x1-17,y1-17,0),(x0+17,y1-17,90),(x0+17,y0+17,180)): p+=[(cx+17*math.cos(math.radians(a+i*10)),cy+17*math.sin(math.radians(a+i*10))) for i in range(10)]
    d=peca(s,p,2.2); g=d<-5.6; m=np.sin(s.X/23+s.Y/7)+np.sin(s.X/11-s.Y/9)*.7+.9*(s.n-.5); s.put(g&(m>.75),'#001338'); s.put(g&(m>1.25)&(s.n>.35),'#001A4C')
    return fim(s,t)
PT=dict(raca=(raca,'Escolha seu caminho','Choose your path'),aparencia=(aparencia,'Aparência','Appearance'),zanpakuto=(zanpakuto,'Mundo Interior','Inner World'),conforto=(conforto,'Conforto visual','Visual comfort'))
if __name__=='__main__':
    os.makedirs(AQUI+'/titulos-2',exist_ok=True); v=[kit.im('ui/header_plaque.png')]
    for k,(f,p,e) in PT.items():
        for q,t in (('pt_br',p),('en_us',e),('vazio','')): i=f(t); i.save(f'{AQUI}/titulos-2/{k}_{q}.png'); q=='pt_br' and v.append(i)
    o=Image.new('RGBA',(1440,5*220),(18,24,44,255)); [o.alpha_composite(i.resize((i.width*3,i.height*3),0),((1440-i.width*3)//2,n*220+2)) for n,i in enumerate(v)]; o.save(AQUI+'/tmp/t2.png')
