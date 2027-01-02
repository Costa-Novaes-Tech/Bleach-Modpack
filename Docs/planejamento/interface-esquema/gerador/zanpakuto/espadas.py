"""Sealed swords for the carousel: the two corrected models plus parametric concepts (grip, guard, blade) for the others. Blade down, grip up."""
import os,sys; AQUI=os.path.dirname(os.path.abspath(__file__)); os.environ.setdefault('SAIDA',AQUI); sys.dont_write_bytecode=True; sys.path[:0]=[AQUI,AQUI+'/../criacao']
import numpy as np, math
from PIL import Image
import criacao; from boneco import *
import modelos as M
hx=lambda c:np.array([int(c[i:i+2],16) for i in (1,3,5)]+[255],np.uint8); mix=lambda a,b,t:(hx(a)*(1-t)+hx(b)*t).astype(np.uint8)
BZ,ST,GO='#A3925A','#8F96A2','#D8A83C'
# key: grip colour, diamond colour, guard shape, half width x, half depth z, guard colour, blade length, extra
D=dict(
 hyorinmaru=('#2F6E68','#E0C050','estrela',2.9,2.9,BZ,20,''), nozarashi=('#B9B4A6',None,'oval',1.7,1.6,'#4A4A50',24,'gasta'), ryujin_jakka=('#5A3F7E','#E0C050','oval',2.5,2.1,BZ,20,''),
 zabimaru=('#3A4030','#D8B848','ret',2.7,1.9,BZ,20,''), sode_no_shirayuki=('#7A2430','#C8A060','retr',2.6,1.9,BZ,20,''), zangetsu=('#DCD8CE',None,'',0,0,ST,23,'cutelo'),
 hozukimaru=('#A02A2A','#D0A050','retr',2.8,1.7,BZ,20,''), fuji_kujaku=('#5C4A9A','#C8A8E0','lobos',2.7,2.4,BZ,20,''), tenken=('#4A4C2C','#B8A860','ampulheta',2.9,2.1,BZ,21,''),
 ashisogi_jizo=('#96283A','#D0A050','espinhos',2.7,2.7,BZ,19,''), suzumebachi=('#C8AA6C','#8A6A30','asas',2.7,1.5,BZ,10,'curta'), sogyo_no_kotowari=('#A03030','#E0C050','quadr',2.2,2.2,BZ,20,''),
 haineko=('#5A2A26','#A87848','olho',3.0,1.7,BZ,20,''), tobiume=('#8A6090','#E0B8D0','flores',2.5,2.2,BZ,19,''), wabisuke=('#2C4A34','#A8B080','quad',2.1,2.1,BZ,20,''),
 katen_kyokotsu=('#6A2C28','#B88850','dentes',2.7,2.0,BZ,20,'par'), minazuki=('#7A2028','#C89858','oval',2.4,2.0,BZ,21,'curva'), nejibana=('#34549A','#A8C0E8','quad',2.2,2.2,BZ,20,''),
 sakanade=('#A83434','#D8A858','vaz',2.7,1.9,BZ,20,''), tachikaze=('#C8C8CC','#3A3C44','ret',2.5,1.8,BZ,17,''), kinshara=('#8A6630','#E8C860','estrela4',3.0,3.0,BZ,20,''),
 tengumaru=('#B8BAC0','#6A6E78','coracao',2.5,2.4,BZ,20,''), kubikiri_orochi=('#A02C30','#D0A050','olho',2.9,1.9,BZ,20,''), haguro_tonbo=('#26305A','#8090C8','grade',2.6,2.1,BZ,20,''),
 kazeshini=('#30508C','#E0C050','oct',2.4,2.2,BZ,20,''), gegetsuburi=('#5A5040','#B09050','quadr',2.5,2.5,BZ,18,''), shinso=('#5E7088','#B8C8D8','esse',2.7,1.8,BZ,11,'curta'),
 suzumushi=('#A06030','#F0E8D8','gota',2.7,1.9,ST,20,''), gonryomaru=('#4E4630','#A3925A','lobos',2.4,2.2,BZ,20,''), sanpo_kenju=('#E060A0','#FFD0E4','flor',2.1,2.1,BZ,19,''),
 hakkyoken=('#3C5CA8','#D8C060','',0,0,GO,18,'espelhos'), ichimonji=('#7A5432',None,'',0,0,GO,22,'pincel'), asauchi=('#2A2A30','#D0D0D8','oval',2.2,1.9,'#5A5A62',20,''))
def forma(s,u,v):
    "guard outline and cut-outs in -1..1 (u along the cutting direction)"
    r=np.hypot(u,v); a=np.arctan2(v,u); au,av=abs(u),abs(v); m=max; F_={'oval':r<1,'ret':(au<1)&(av<1),'quad':(au<1)&(av<1),'retr':(au**4+av**4)<1,'quadr':(au**4+av**4)<1,'oct':(au<1)&(av<1)&(au+av<1.5),
     'estrela':r<.36+.64*abs(np.cos(2*a))**3.4,'estrela4':r<.40+.60*abs(np.cos(2*a+.5*r))**1.6,'lobos':(np.hypot(au-.5,av-.45)<.5)|(au+av<.95),'ampulheta':(au<1)&(av<.45+.55*au**1.3),'espinhos':(r<.62)|(r<.62+.38*(np.cos(8*a)>.55)),
     'asas':(au<1)&(av<1-.75*abs(au-.55)*1.6)&(av<.35+au),'olho':(au+av**1.0*0.0<1)&(av<(1-au**1.5)),'flores':(r<.8)|(r<.8+.2*abs(np.cos(3*a))),'dentes':(au<1)&(av<1)&~((av>.62)&(abs(au-.5)<.16))&~((au>.72)&(av<.2)),
     'vaz':(au<1)&(av<1),'grade':(au<1)&(av<1),'coracao':np.hypot(au-.42,v+.35)<.58,'esse':(np.hypot(u-.35,v-.25)<.66)|(np.hypot(u+.35,v+.25)<.66),'gota':np.hypot((u+.25)/.75,v)<1,'flor':r<.68+.32*abs(np.cos(2.5*a))}
    k=F_[s]
    if s=='coracao': k=k|((v>-.35)&(au*1.02+v*.62<.62+.02)&(v<1)&(au<1-(v+.35)*.72))
    if s=='gota': k=k|((u>0)&(u<1)&(av<(1-u)*.95))
    c=np.zeros(u.shape,bool)
    if s=='vaz': c=(abs(au-.6)<.2)&(av<.62)
    if s=='grade': c=((abs(au-.66)<.14)&(abs(av-.5)<.28))|((abs(av-.72)<.1)&(au<.34))
    if s=='gota': c=(abs(av-.42)<.12)&(abs(u+.1)<.42)
    if s=='flores': c=np.hypot(au-.55,av-.45)<.13
    if s=='esse': c=(np.hypot(abs(u-.5)-.0,v-.55)<.14)|(np.hypot(u+.5,v+.55)<.14)
    if s=='espinhos': c=np.hypot(au-.3,v)<.0
    if s=='dentes': c=(abs(au-.55)<.1)&(av<.4)
    if s=='estrela': c=np.hypot(au-.58,v)<.09
    if s=='quad': c=(np.hypot(au-.62,av-.62)<.17)&(np.hypot(au-.62,av-.62)>.0)
    if s=='quadr': c=np.hypot(au-.6,av-.0)<.12
    return k&~c,k
def guarda(s,X,Z,col,y=7.0,h=.6):
    n=max(16,int(max(X,Z)*13)); w,q=int(X*13),int(Z*13); v,u=np.mgrid[0:q,0:w]; u=(u+.5)/w*2-1; v=(v+.5)/q*2-1; k,cheio=forma(s,u,v); t=np.zeros((q,w,4),np.uint8); g=(.55+.25*(u*-.6-v*.6)+.12*((np.arange(q)[:,None]*7+np.arange(w)*3)%5==0)).clip(.15,1)
    d=np.pad(k,1); borda=k&~(d[:-2,1:-1]&d[2:,1:-1]&d[1:-1,:-2]&d[1:-1,2:]); c=hx(col).astype(float); t[...,:3]=(c[:3]*(.62+.6*g[...,None])).clip(0,255); t[borda,:3]=(c[:3]*1.35).clip(0,255); t[...,3]=k*255; esc=t.copy(); esc[...,:3]=(t[...,:3]*.62).astype(np.uint8); f=[]
    for i in range(12): p=y+h*i/11; f+=box((-X,p,-Z),(X,p+.001,Z),dict(u=t if i==11 else esc,d=t if i==0 else esc))
    return f
def cabo(col,di,extra):
    w,hh=8,44; y,x=np.mgrid[0:hh,0:w]; t=np.zeros((hh,w,4),np.uint8); t[:]=mix(col,'#FFFFFF',.06); b=y%8; d=abs(x-3.5)+abs(b-3.5)*.9; t[(d>3.6)&(d<4.7)]=mix(col,'#FFFFFF',.28); t[(d>5.6)]=mix(col,'#000000',.22)
    if di: t[d<3.1]=mix(col,'#000000',.6); t[d<2.1]=hx(di); t[(d<2.1)&(b>3)]=mix(di,'#000000',.22)
    else: # plain cloth, wrapped in slanting turns
        q=(y+x//2)%6; t[q==0]=mix(col,'#000000',.38); t[q==1]=mix(col,'#FFFFFF',.3); (extra=='gasta') and t.__setitem__((q==3)&(x%3==1),mix(col,'#4A3A2A',.5))
    return t
def lamina(L,w=1.05,curva=0.,col='#C6CCD6',x0=0.,n=18,z=.18,serra=False):
    f=[]; h=L/n
    for i in range(n):
        o=x0+curva*(i/n)**2; ww=w*(1 if i<n-1 else .72); y=7.6+i*h; hh=np.zeros((12,10,4),np.uint8); hh[:]=hx(col); hh[:,6:]=mix(col,'#6A7484',.55); hh[:,:3]=mix(col,'#FFFFFF',.75); rg=np.arange(12); hh[rg,2+((rg*5+i*3)%7<3)]=mix(col,'#FFFFFF',.75)
        if serra: hh[(np.arange(12)*3+i)%5==0,:1,3]=0; hh[:,1:3]=mix(col,'#8A7A60',.35)
        g=np.tile(mix(col,'#5A6474',.6),(2,2,1)); esp_=hh[:,::-1]; f+=box((o-ww/2,y,-z),(o+ww/2,y+h+.02,z),dict(n=hh,s=esp_,e=g,w=np.tile(hx('#FFFFFF'),(2,2,1)),u=g,d=g))
    o=x0+curva; f+=box((o-w*.05,7.6+L,-z*.7),(o+w*.36,8.3+L,z*.7),{k:np.tile(mix(col,'#FFFFFF',.4),(2,2,1)) for k in 'nsewud'}); return f
def solido(a,b,c): return box(a,b,{k:np.tile(mix(c,'#FFFFFF' if k in 'u' else '#000000',.18 if k=='u' else (.0 if k=='n' else .16)),(2,2,1)) for k in 'nsewud'})
def espada(n):
    "faces of the sword, blade up"
    if n in ('benihime','senbonzakura'): return M.item2(n)
    col,di,g,X,Z,gc,L,ex=D[n]; t=cabo(col,di,ex); f=[]
    if ex=='pincel': # Ichimonji: a giant brush, not a blade (ep. 380)
        wd=cabo('#7A5432',None,''); wd[:]=hx('#7A5432'); wd[:,2:4]=hx('#A8784A'); wd[:,6:]=hx('#54361C'); f+=box((-.65,-2,-.65),(.65,17,.65),{k:wd for k in 'nsewud'})+solido((-.9,16.2,-.9),(.9,18,.9),GO)+solido((-.85,-2.4,-.85),(.85,-1.2,.85),GO)
        for i,(r,c) in enumerate(((1.0,'#E8E4D8'),(1.35,'#E0DCD0'),(1.5,'#C8C4BA'),(1.3,'#54525A'),(1.,'#1E1C24'),(.6,'#0E0C12'),(.28,'#0E0C12'))): f+=solido((-r,18+i*1.05,-r),(r,19.05+i*1.05,r),c)
        return f
    f+=box((-.68,.4,-.62),(.68,7,.62),{k:t for k in 'nsew'})+solido((-.8,0,-.74),(.8,.62,.74),gc if n not in('nozarashi','zangetsu') else col)
    if ex=='cutelo': # Zangetsu: cleaver without guard, loose cloth at the end (ch. 67)
        f+=solido((-.8,6.7,-.6),(.8,7.3,.6),'#2A2A30'); 
        for i in range(8): y=7.3+i*2.6; a,b=-1.5-.12*i,1.15; hh=np.tile(hx('#20222A'),(10,12,1)); hh[:,:3]=hx('#E4E8F0'); hh[:,3]=hx('#9AA2B0'); f+=box((a+(1.6 if i==7 else 0),y,-.25),(b,y+2.62,.25),dict(n=hh,s=hh[:,::-1],e=hh[:2,8:10],w=hh[:2,:2],u=hh[:2,8:10],d=hh[:2,8:10]))
        for i in range(7): f+=solido((-.75+.42*math.sin(i*.9)-i*.12,-i*.9-.9,-.1),(.3+.42*math.sin(i*.9)-i*.12,-i*.9,.1),'#DCD8CE' if i%2 else '#C8C4BA')
        return f
    if ex=='espelhos': # Hakkyoken: wide gold blade with diamond mirrors, red tassel (ch. 651, 654)
        f+=solido((-1.6,6.9,-.5),(1.6,7.6,.5),GO)
        for i in range(6): y=7.6+i*2.9; f+=solido((-1.35,y,-.3),(1.35,y+2.9,.3),'#D8B040' if i%2 else '#E8C458')
        for i in range(6):
            for w,h in ((.95,.35),(.65,.75),(.32,1.1)): y=9.05+i*2.9; f+=box((-w,y-h,-.33),(w,y+h,.33),dict(n=np.tile(hx('#D8F4FF' if w<.7 else '#8AB8D8'),(2,2,1))))
        for i in range(5): f+=solido((-.3,-i*.8-.8,-.25),(.3,-i*.8,.25),'#C02834')
        return f
    f+=guarda(g,X,Z,gc)+solido((-.75,6.85,-.68),(.75,7.95,.68),'#C8A860' if gc!=ST else ST)
    f+=lamina(L,1.35 if ex=='gasta' else 1.05,{'curva':3.4,'curta':.3}.get(ex,1.1),col='#AEB0B4' if ex=='gasta' else '#C6CCD6',serra=ex=='gasta')
    if ex=='gasta':
        for i in range(5): f+=solido((-.9-.3*i,-i*.7-.6,.3),(-.2-.3*i,-i*.7+.2,.42),'#A8A294')
    if ex=='par':
        q=mv(f,rot(0,0,-16),(0,7,0),(1.6,0,-1.4)); f=mv(f,rot(0,0,16),(0,7,0),(-1.6,0,1.2))+q
    return f
KW=dict(yaw=-26,pitch=34); _c={}
def img(n,k):
    if (n,k) not in _c:
        y={'benihime':0}.get(n,-26); p={'benihime':8,'zangetsu':10,'ichimonji':10,'hakkyoken':10}.get(n,34); y={'zangetsu':-14,'hakkyoken':-14}.get(n,y); f=espada(n) if n=='ichimonji' else mv(espada(n),rot(0,0,180)); k_=k*dict(ichimonji=.72,hakkyoken=.82,zangetsu=.9,nozarashi=.92,benihime=1.12).get(n,1); _c[n,k]=raster(f,k_,yaw=y,pitch=p,roll=5)[0]
    return _c[n,k]
if __name__=='__main__':
    N=['benihime','senbonzakura']+list(D); o=Image.new('RGB',(9*200,4*430),'#141C30'); from PIL import ImageDraw; d=ImageDraw.Draw(o)
    for i,n in enumerate(N): a=img(n,17); a=a.crop((0,0,a.width,min(a.height,395))); x=i%9*200+100-a.width//2; o.paste(a,(x,i//9*430+28),a); d.text((i%9*200+8,i//9*430+6),n,fill='#F4D35E')
    o.save(AQUI+'/tmp/esp.png')
