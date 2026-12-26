"""Mock-ups of the cannon orb (Reishuukaku) as an item: talk, icon, hand, barrier in first and third person.
Everything in the world is ray traced here with the sizes in blocks written in the spec, so the pictures can be measured.
Needs ../telas_npc.py, ../canhao/telas_canhao.py and the clean captures of the client. Usage: python3 esfera.py"""
import os,sys,math,random
AQ=os.path.dirname(os.path.abspath(__file__)); TE=os.path.dirname(AQ); SC=os.path.dirname(TE)
os.environ['SAIDA']=AQ; sys.path[:0]=[TE,TE+'/canhao']
from telas_canhao import *
import hud_compacto as K
AQ=os.path.dirname(os.path.abspath(__file__)); K.U,K.W_,K.H_=3,1260,792
WW,HH=1260,792; FOC,CX,CY=565.,630.,380.; OLHO=1.62; U16=1/16
G_,V_=np.meshgrid(np.arange(WW)+.5,np.arange(HH)+.5); DIR=np.stack([(G_-CX)/FOC,-(V_-CY)/FOC,-np.ones_like(G_)],-1)
rgb=lambda c:np.array([int(c[i:i+2],16) for i in(1,3,5)],float)
def mix(a,c,al): al=np.asarray(al)[...,None]; return a*(1-al)+np.asarray(c,float)*al
def add(a,c,al): return np.clip(a+np.asarray(c,float)*np.asarray(al)[...,None],0,255)
# ---------- clean backdrop: the same courtyard, joined from captures with somebody at different distances
def pateo():
    a=Image.open(SC+'/fundo2/fisher.png').convert('RGB').resize((WW,HH),Image.BOX); b=a.copy()
    for y in range(150,325): b.paste(a.getpixel((430,y)),(445,y,745,y+1))
    b.paste(a.crop((296,325,521,404)),(520,325)); b.paste(a.crop((745,404,970,470)),(520,404))
    s=Image.new('L',(WW,HH)); ImageDraw.Draw(s).polygon([(624,408),(636,408),(668,470),(594,470)],fill=90); b.paste((132,142,138),(0,0),s); return np.array(b,float)
# ---------- boxes with a texture, traced from the camera
def rot(ax,a): c,s=math.cos(a),math.sin(a); return np.array({'x':[[1,0,0],[0,c,-s],[0,s,c]],'y':[[c,0,s],[0,1,0],[-s,0,c]],'z':[[c,-s,0],[s,c,0],[0,0,1]]}[ax])
def traca(o,D,caixas):
    "caixas: (M world from local, origin, min, max, colour function(face,u01,v01)->rgba 0..255). Returns colour, alpha, distance."
    T=np.full(D.shape[:2],np.inf); C_=np.zeros(D.shape); A=np.zeros(D.shape[:2])
    for M,org,lo,hi,f in caixas:
        d=D@M; oo=(np.asarray(o,float)-org)@M; d=np.where(np.abs(d)<1e-9,1e-9,d); t1=(lo-oo)/d; t2=(hi-oo)/d; tn=np.minimum(t1,t2); ax=tn.argmax(-1); n=tn.max(-1); x=np.maximum(t1,t2).min(-1); ok=(n<x)&(n>.02)&(n<T)
        if not ok.any(): continue
        p=oo+d[ok]*n[ok][:,None]; q=np.clip((p-lo)/(hi-lo),0,.9999); a=ax[ok]; neg=np.take_along_axis(d[ok],a[:,None],1)[:,0]>0; face=a*2+neg   # 0:+x 1:-x 2:+y 3:-y 4:+z 5:-z
        col=np.zeros((len(p),4))
        for k in range(6):
            m=face==k
            if not m.any(): continue
            qx,qy,qz=q[m].T; u,v=((1-qz,1-qy),(qz,1-qy),(qx,qz),(qx,qz),(qx,1-qy),(1-qx,1-qy))[k]; c=f(k,u,v); nw=M[:,k//2]*(1-2*(k%2)); l=.62+.3*max(0,nw@np.array([-.2,.94,.28]))+.24*max(0,nw@np.array([.2,.3,.93])); col[m]=np.c_[np.clip(c[:,:3]*min(l,1.03),0,255),c[:,3]]
        s=col[:,3]>8; I=np.argwhere(ok)[s]; T[I[:,0],I[:,1]]=n[ok][s]; C_[I[:,0],I[:,1]]=col[s,:3]; A[I[:,0],I[:,1]]=col[s,3]/255
    return C_,A,T
def pele(tex,u,v,w,h,d):
    def f(k,a,b):
        x,y,ww,hh=((u+d+w,v+d,d,h),(u,v+d,d,h),(u+d,v,w,d),(u+d+w,v,w,d),(u+d,v+d,w,h),(u+2*d+w,v+d,w,h))[k]; return tex[(y+b*hh).astype(int),(x+a*ww).astype(int)].astype(float)
    return f
def boneco(tex,pos,yaw,pose,esc=U16*.9375):
    "vanilla player boxes; pose = (pitch, inward) of the right and of the left arm in degrees"
    R=rot('y',math.radians(yaw)); pos=np.array(pos,float); o=[]
    def parte(piv,M,lo,hi,uv,over,inf):
        dim=[hi[i]-lo[i] for i in range(3)]
        for (u,v),e in ((uv,0),(over,inf)): o.append((R@M,pos+R@(np.array(piv,float)*esc),(np.array(lo)-e)*esc,(np.array(hi)+e)*esc,pele(tex,u,v,dim[0],dim[1],dim[2])))
    I=np.eye(3); parte((0,24,0),I,(-4,0,-4),(4,8,4),(0,0),(32,0),.5); parte((0,24,0),I,(-4,-12,-2),(4,0,2),(16,16),(16,32),.25)
    parte((-1.95,12,0),I,(-2,-12,-2),(2,0,2),(0,16),(0,32),.25); parte((1.95,12,0),I,(-2,-12,-2),(2,0,2),(16,48),(0,48),.25)
    for s,(p,i),uv,ov in ((-1,pose[0],(40,16),(40,32)),(1,pose[1],(32,48),(48,48))): parte((5*s,22,0),rot('y',math.radians(-s*i))@rot('x',math.radians(-p)),(-3,-10,-2) if s<0 else (-1,-10,-2),(1,2,2) if s<0 else (3,2,2),uv,ov,.25)
    return o,R,pos,esc
VIDRO=[(6,3.4,3.4),(3.4,6,3.4),(3.4,3.4,6),(5.3,5.3,3.6),(5.3,3.6,5.3),(3.6,5.3,5.3)]
GARCA=np.array(garca()); 
def bola(org,M,u,luz=0):
    "the orb: six glass boxes, 6 units wide, with the crane on two inner planes (front and back)"
    o=[]
    for k,(a,b,c) in enumerate(VIDRO):
        h=np.array([a,b,c])/2*u
        def f(face,x,y,dim=(a,b,c)):
            w,hh=((dim[2],dim[1]),(dim[2],dim[1]),(dim[0],dim[2]),(dim[0],dim[2]),(dim[0],dim[1]),(dim[0],dim[1]))[face]; X=np.floor(x*w*2)/2-w/2; Y=np.floor(y*hh*2)/2-hh/2; r=np.hypot(X+.25,Y+.25)
            c=np.where(r[:,None]>2.45,rgb('#9DBEE2'),np.where(r[:,None]>1.9,rgb('#BCD6F2'),rgb('#D6E7FB'))); c=np.where(((X<-.9)&(X>-2.1)&(Y<-.9)&(Y>-1.9))[:,None],255.,c); c=c+(255-c)*luz
            return np.c_[c,np.full(len(x),255.)]
        o.append((M,org,-h,h,f))
    g=lambda face,x,y:GARCA[(y*29).astype(int),(x*29).astype(int)].astype(float) if face in(4,5) else np.zeros((len(x),4))
    h=np.array([2.2,2.2,3.03])*u; o.append((M,org,-h,h,g)); return o
# ---------- barrier: sizes in blocks
LO_,HI_=50,70            # example only: the numbers belong to the user
def raio_b(v): return .75+.4*v/LO_ if v<LO_ else (1.2+.3*(v-LO_)/(HI_-LO_) if v<=HI_ else 1.9+1.6*(v-HI_)/(100-HI_))
def centro(r): return max(1.05,min(r-.1,1.3))
def esf(o,D,c,r):
    oc=np.asarray(o,float)-c; a=(D**2).sum(-1); b=D@oc; q=b*b-a*(oc@oc-r*r); s=np.sqrt(np.maximum(q,0)); return q>0,(-b-s)/a,(-b+s)/a
def fita(az,el,pts,g0,g1):
    "distance to a smooth ribbon on the ball, in degrees; thickness goes from g0 to g1. >0 = inside"
    P=np.array(pts,float); n=len(P); L=[]
    for t in np.linspace(0,n-1.001,46):
        i=int(t); f=t-i; p0,p1,p2,p3=P[max(i-1,0)],P[i],P[i+1],P[min(i+2,n-1)]; L.append(.5*((2*p1)+(-p0+p2)*f+(2*p0-5*p1+4*p2-p3)*f*f+(-p0+3*p1-3*p2+p3)*f**3))
    o=np.full(az.shape,-99.)
    for k,(a,e) in enumerate(L): t=k/45; g=g0+(g1-g0)*t; o=np.maximum(o,g-np.hypot((az-a)*np.cos(np.radians(el)),el-e))
    return o
GANCHO=[(-62,-44),(-60,-8),(-48,26),(-14,46),(22,44),(34,30),(22,22)]; CAUDA=[(-54,-38),(-10,-46),(38,-42),(62,-30),(74,-14)]
def fiapos(p,q=1.4,g=1):
    "weak: the hook of ch. 81, that goes round one side and does not close. p = points of the unit ball in the body frame"
    az=np.degrees(np.arctan2(p[...,0],p[...,2])); el=np.degrees(np.arcsin(np.clip(p[...,1],-1,1))); az=np.floor(az/q)*q; el=np.floor(el/q)*q
    d=np.maximum(fita(az,el,GANCHO,7*g,11*g),fita(az,el,CAUDA,9*g,3*g)); a=np.where(d>1.6,.74,np.where(d>0,.95,0)); return a,np.where((d>1.6)[...,None],rgb('#F2F8FF'),rgb('#A9C8EE'))
def brilho(img,x,y,r,al,c='#CFE6FF'): d=np.hypot(G_-x,V_-y)/r; return add(img,rgb(c),np.clip(1-d,0,1)**2*al)
def proj(p,o): d=np.asarray(p,float)-o; return CX+d[0]/-d[2]*FOC,CY-d[1]/-d[2]*FOC
PY_=lambda n:np.array(Image.open(G.split('/textures/')[0]+'/textures/entity/'+n+'.png').convert('RGBA'))
MAOS=((52,9),(52,9)); PESO=lambda e,R,pos:pos+R@(np.array([0,22-10.2*math.cos(math.radians(52)),10.2*math.sin(math.radians(52))])*e)
NOITE=[None]
def terceira(bg,tex,z,yaw=0,v=None,maos=MAOS,esfera=True,x=0,dist=4.0,olho=OLHO,luz=None,piso=True):
    "one player seen by another: z = 0 is the player, the camera is dist blocks away"
    o=np.array([-x,olho,dist]); img=bg.copy(); tf=np.where(DIR[...,1]<-1e-4,-olho/np.minimum(DIR[...,1],-1e-4),1e9); P=o+DIR*tf[...,None]; rr=np.hypot(P[...,0],P[...,2])
    if piso: img=mix(img,(20,20,24),np.where((rr<.5)&(tf<1e8),.5*(1-rr/.5*.55),0))
    cx,R,pos,e=boneco(tex,(0,0,0),yaw,maos); 
    if esfera: org=PESO(e,R,pos); cx=cx+bola(org,R,e*1.0,0 if luz is None else luz)
    C_,A,T=traca(o,DIR,cx); st=None
    if NOITE[0] is not None: C_=C_*NOITE[0]*1.5
    if v is not None:
        st=-1 if v<LO_ else (1 if v>HI_ else 0); r=raio_b(v); c=np.array([0,centro(r),0]); hit,t1,t2=esf(o,DIR,c,r); lim=np.minimum(tf,1e9); M=R
        k=1-np.clip(((DIR*((-(DIR@(o-c)))/(DIR**2).sum(-1))[...,None]+o-c)**2).sum(-1)/r**2,0,1)          # 1 in the middle of the disc, 0 at the edge
        qx=(G_-proj(c,o)[0]); qy=(V_-proj(c,o)[1]); rp=r/math.sqrt(dist**2-r*r+(olho-c[1])**2)*FOC; qr=np.hypot(qx,qy)/rp; an=np.degrees(np.arctan2(-qy,qx))
        def casca(t,frente):
            nonlocal img
            ok=hit&(t>.02)&(t<lim)&((t<T) if frente else True)
            if st<0: a,cc=fiapos(((o+DIR*t[...,None]-c)/r)@M,1.4,1.5); img=mix(img,cc,a*ok*(1 if frente else .55))
            elif st==0: img=mix(img,rgb('#AFCDF5'),ok*(.2+.16*(1-k)))
            else: w=np.clip(k*1.9,0,1); img=img*(1-ok[...,None]*.74)+((rgb('#5FE0F7')*(1-w[...,None])+rgb('#F4FDFF')*w[...,None]))*ok[...,None]*.74
        if st>0: R0=math.sqrt(max(0,r*r-c[1]**2)); img=add(img,rgb('#4FCDF0'),np.clip(1-np.abs(rr-R0)/.45,0,1)*.55*(tf<1e8)); img=mix(img,rgb('#E9FCFF'),(np.abs(rr-R0)<.06)*.9)
        casca(t2,False)
    img=mix(img,C_,A)
    if v is not None:
        casca(t1,True); lado=t1<lim
        if st==0:
            img=mix(img,rgb('#F6FBFF'),(np.abs(qr-.987)<2.2/rp)*lado*.95); img=mix(img,rgb('#7FA6DC'),(np.abs(qr-1.002)<1.6/rp)*lado*.8)
            for a0,a1 in((112,168),(-62,-18)): m=np.clip(1-np.abs(an-(a0+a1)/2)/((a1-a0)/2),0,1); img=mix(img,rgb('#FFFFFF'),np.clip(1-np.abs(qr-.86)/(.055*np.sqrt(m)+1e-3),0,1)*(m>0)*lado*.6)
        if st>0:
            img=add(img,rgb('#4FCDF0'),np.where(qr>1,np.clip(1-(qr-1)/.17,0,1)**1.6*.85,0)*(tf>dist-r)); img=mix(img,rgb('#E9FCFF'),(np.abs(qr-.985)<2.4/rp)*lado*.9)
            rd=random.Random(3); i=Image.fromarray(img.astype(np.uint8)); d=ImageDraw.Draw(i)
            for _ in range(9):
                a=rd.random()*6.28; q=[(proj(c,o)[0]+math.cos(a+j*.05*(-1)**j)*rp*(1-.09*j),proj(c,o)[1]-math.sin(a+j*.05*(-1)**j)*rp*(1-.09*j)) for j in range(4)]; d.line(q,fill=(38,110,150),width=2)
            for _ in range(22): a=rd.random()*6.28; q=rp*(1.03+rd.random()*.13); X,Y=proj(c,o)[0]+math.cos(a)*q,proj(c,o)[1]-math.sin(a)*q; d.line([(X,Y),(X+math.cos(a)*11,Y-math.sin(a)*11)],fill='#FFE066',width=3)
            img=np.array(i,float)
        X,Y=proj(PESO(e,R,pos),o); img=brilho(img,X,Y,70*4/dist*(1.5 if st>=0 else 1),{-1:.35,0:.6,1:.9}[st]); 
    return img
def braco(tex,S_,H,u,dir_):
    "first person arm: a skin box from S_ to the hand H"
    S_,H=np.array(S_,float),np.array(H,float); y=(S_-H)/np.linalg.norm(S_-H); x=np.cross(y,[0,0,1]); x/=np.linalg.norm(x); z=np.cross(x,y); M=np.stack([x,y,z],1); uv=(40,16) if dir_ else (32,48)
    return (M,H,np.array([-2,-1.5,-2])*u,np.array([2,10.5,2])*u,pele(tex,*uv,4,12,4))
MAO_FP=np.array([0,-.40,-.98])
def primeira(bg,tex,v=None):
    img=bg.copy(); o=np.zeros(3); st=None if v is None else (-1 if v<LO_ else (1 if v>HI_ else 0))
    ang=np.degrees(np.arctan(np.hypot(G_-CX,V_-396)/FOC)); q=1.4; az=np.degrees(np.arctan((G_-CX)/FOC)); el=np.degrees(np.arctan(-(V_-396)/FOC*np.cos(np.radians(az)))); an=np.degrees(np.arctan2(-(V_-396),G_-CX)); aq=np.floor(ang/.7)*.7
    if st is not None: r=raio_b(v); cy=centro(r); tf=np.where(DIR[...,1]<-1e-4,-OLHO/np.minimum(DIR[...,1],-1e-4),1e9); P=DIR*tf[...,None]; rr=np.hypot(P[...,0],P[...,2])
    if st==-1:
        p=np.stack([np.sin(np.radians(az*1.42))*np.cos(np.radians(el*1.42)),np.sin(np.radians(el*1.42)),np.cos(np.radians(az*1.42))*np.cos(np.radians(el*1.42))],-1); a,cc=fiapos(p,1.4); img=mix(img,cc,a*.74)
    if st==0:
        img=mix(img,rgb('#BFD9FA'),.10+.24*np.clip((ang-22)/20,0,1)); img=mix(img,rgb('#F6FBFF'),(np.abs(aq-31.5)<.5)*.85); img=mix(img,rgb('#8FB4E6'),(np.abs(aq-32.6)<.5)*.6)
        for a0,a1 in((112,165),(-66,-20)): m=np.clip(1-np.abs(an-(a0+a1)/2)/((a1-a0)/2),0,1); img=mix(img,rgb('#FFFFFF'),(np.abs(aq-28)<1.7*np.sqrt(m))*.55)
    if st==1:
        R0=math.sqrt(max(0,r*r-cy*cy)); img=add(mix(img,rgb('#DDF8FF'),(np.abs(rr-R0)<.07)*.9),rgb('#4FCDF0'),np.clip(1-np.abs(rr-R0)/.5,0,1)*.5)
        gx=np.floor(G_/6)*6+3; gy=np.floor(V_/6)*6+3; ang=np.degrees(np.arctan(np.hypot(gx-CX,gy-396)/FOC)); an=np.degrees(np.arctan2(-(gy-396),gx-CX)); po=lambda z:np.ceil(z*4)/4
        w=po(np.clip((ang-14)/22,0,1)); on=1.5*np.sin(np.radians(an)*7+.6)+.9*np.sin(np.radians(an)*17); img=mix(img,rgb('#D9F7FF'),.26+.3*w); b=po(np.clip((ang-28-on)/7,0,1)); img=mix(img,rgb('#66E2F8'),b*.55); img=mix(img,rgb('#F7FEFF'),po(np.clip((ang-33-on)/6,0,1))*.8)
        i=Image.fromarray(img.astype(np.uint8)); d=ImageDraw.Draw(i); rd=random.Random(8); pt=lambda a,g:(CX+math.cos(a)*math.tan(math.radians(g))*FOC,396-math.sin(a)*math.tan(math.radians(g))*FOC)
        for a in (.35,1.0,1.75,2.5,3.25,3.9,5.6):
            q=[pt(a+(-1)**j*.045*(j>0),40-j*3.6) for j in range(5)]; d.line(q,fill='#1F6F96',width=4,joint='curve'); d.line(q,fill='#BFF3FF',width=1)
        for _ in range(26): a=rd.random()*6.28; g=24+rd.random()*9; x,y=pt(a,g); d.line([(x,y),(x+math.cos(a)*15,y-math.sin(a)*15)],fill='#FFE066',width=3)
        img=np.array(i,float)
    u=.055
    if st is None: H=np.array([.46,-.36,-.95]); C_,A,T=traca(o,DIR,[braco(tex,(.8,-1.0,-.42),H+[.035,-.19,.05],u,True)]+bola(H,rot('y',-.42)@rot('x',-.42),.046)); return mix(img,C_,A)
    luz={-1:.12,0:.35,1:.7}[st]; tre=np.array([.006,.004,0]) if st==1 else 0
    if st>=0: x,y=proj(MAO_FP,o); img=brilho(img,x,y,330,.5 if st==0 else .75)
    C_,A,T=traca(o,DIR,[braco(tex,(.60,-1.02,-.5),(.215,-.44,-.93),u,True),braco(tex,(-.60,-1.02,-.5),(-.215,-.44,-.93),u,False)]+bola(MAO_FP+tre,rot('x',-.5),.05,luz*.6)); img=mix(img,C_,A)
    x,y=proj(MAO_FP,o); return brilho(img,x,y,170,luz)
# ---------- item icon, 16x16, as the other small items of the mod
ICONE=["....kkkkkkkk....", "..kkbbbbbbbbkk..", ".kbbwwllllllbbk.", ".kbwwrrlllllllk.", "kbwwrrllllllllbk", "kbwrrllllrrlrlbk", "kblrrlllrrllrlbk", "kblrrllrlrlrrlbk", "kblrrllllrlrrlsk", "kblrrrllrrlrrlsk", "kbllrrrrrlrrrlsk", "kslllrrrrrrrllsk", ".kslllrrrrllssk.", ".ksslllllllsssk.", "..kksssssssskk..", "....kkkkkkkk...."]
def icone(): return bits(ICONE,{'k':'#2B4668','b':'#BCD6F2','w':'#FFFFFF','l':'#D6E7FB','r':'#B02A40','s':'#8FB2D8'})
# ---------- HUD: the same picture of the approved gauge, small, around the crosshair
import kit
LARG=lambda q:kit.GL.get(q,kit.GL["?"])[2]
class F(K.S):
    def __init__(s,img): s.im=Image.fromarray(np.clip(img,0,255).astype(np.uint8)).convert('RGBA')
def anel(s,R,c,a=255,a0=0,a1=360,passo=None,g=1,cx=210,cy=132):
    "circle in GUI points (3 px each)"
    n=max(8,int(R*6.4)); seen=set()
    for k in range(n+1):
        t=a0+(a1-a0)*k/n
        if passo and (t%passo)>passo*.55: continue
        for e in range(g):
            q=(round(cx+math.sin(math.radians(t))*(R+e)-.5),round(cy-math.cos(math.radians(t))*(R+e)-.5))
            if q not in seen: seen.add(q); s.fill(q[0]*3,q[1]*3,3,3,c,a)
def rato(s,x,y,on):
    "mouse with the use button lit"
    P=["..kkkkk..",".kwkbbbk.","kwwkbbbbk","kwwkbbbbk","kwwkbbbbk","kkkkkkkkk","kwwwwwwwk","kwwwwwwwk","kwwwwwwwk",".kwwwwwk.","..kkkkk.."]; s.art(bits(P,{'k':'#0A0E20','w':'#E8EEF8','b':on}),x,y,3)
def mira(s,v,est,feito=False,palavra=True):
    st=-1 if v<LO_ else (1 if v>HI_ else 0)
    R=(5+6*v/LO_) if st<0 else (12+3*(v-LO_)/(HI_-LO_) if st==0 else 18+3*(v-HI_)/(100-HI_))
    for e in (12,13,14,15): anel(s,e,'#2FBF6A',70,g=1)
    anel(s,11,'#0A2A18',150); anel(s,16,'#0A2A18',150); anel(s,11.5,VERDE,230,passo=14); anel(s,15.5,VERDE,230,passo=14)
    if st==0:
        anel(s,19,'#07160E',170,g=3); anel(s,20,VERDE,255,0,360*est); anel(s,R,'#FFFFFF')
    elif st<0:
        for a,b in((185,300),(330,372),(60,110)): anel(s,R,'#FFFFFF',255,a,b)
    else:
        for k in range(24): a=k*15; anel(s,R+(1.6 if k%2 else 0),'#8DF0FF' if k%2 else '#FFFFFF',255,a,a+15)
    if feito:
        for e in (12,13,14,15): anel(s,e,VERDE,255)
        w=sum(LARG(q) for q in 'Esfera firme!')*3; s.art(bits(['.......kk','......kgk','k....kgk.','gk..kgk..','kgkkgk...','.kggk....','..kk.....'],{'k':'#07160E','g':VERDE}),int(650-w/2-36),396+78,3); s.text('Esfera firme!',650,396+82,VERDE,3,'c',u=1)
    elif palavra:
        t,c,b={-1:('Segure','#FFFFFF','#FF4A5E'),1:('Solte','#FFD75A','#8893A8'),0:('Na medida',VERDE,'#FF4A5E')}[st]; w=sum(LARG(q) for q in t)*3; 
        if st: rato(s,int(630-w/2-22),396+76,b); s.text(t,630+18,396+82,c,3,'c',u=1)
        else: s.text(t,630,396+82,c,3,'c',u=1)
def painel(s,*vals):
    "status panel from the textures of the game"
    p=im('hud/status_panel.png').copy()
    for n,x,y,v in zip(('health','reiatsu','stamina'),(143,166,186),(31,60,89),vals):
        a=np.array(im(f'hud/status_fill_{n}.png')); h,w=a.shape[:2]
        for j in range(h): a[j,int(max(0,w*v+(h-1-j)-6)):]=0; a[j,:max(0,11-j)]=0
        p.alpha_composite(Image.fromarray(a,'RGBA'),(x,y))
    s.art(p,6,8)
    for v,cx,cy in zip(vals,(432,439,435),(31,60,89)): s.t(f'{round(v*100)}',6+cx-28,8+cy,k=2,al='c')
def hud(s,obj,alvo='',sel=1,rei=.9):
    "HUD of the mod with the orb in slot 2"
    i=png('gui/widgets.png'); x,y=357,726; s.art(i.crop((0,0,182,22)),x,y,3); s.art(i.crop((0,22,24,46)),x-3+sel*60,y-3,3); s.art(icone(),x+9+sel*60,y+9,3); painel(s,.96,rei,.8); K.mission(s,'',obj,alvo,0,False,150)
def dica(s,t,y=462): w=sum(LARG(q) for q in t)*3; s.fill(int(630-w/2)-46,y-14,int(w)+76,50,'#0A0C1A',190); rato(s,int(630-w/2)-34,y-6,'#FF4A5E'); s.text(t,630+10,y+1,'#FFFFFF',3,'c',u=1)
def estados(B,SH):
    "what the others see: three states at the same distance, and the sphere at 24 blocks"
    o=Image.new('RGB',(WW,HH)); f=lambda v,d,x0,**k:Image.fromarray(np.clip(terceira(B,SH,0,-14,v,dist=d,**k),0,255).astype(np.uint8))
    for k,(v,t) in enumerate(((30,'Fraca: não fecha'),(60,'Na medida: 2,7 blocos'),(85,'Forte demais: 5 a 7 blocos'))):
        i=f(v,8.0,0); o.paste(i.crop((420,0,840,792)),(k*420,0))
    s=F(np.array(o,float)); [s.fill(k*420-2,0,4,HH,'#0A0E20') for k in(1,2)]
    for k,t in enumerate(('Fraca: não fecha','Na medida: 2,7 blocos','Forte: 5,4 blocos')): s.fill(k*420+30,24,360,46,'#0A0C1A',200); s.text(t,k*420+210,38,'#FFFFFF',3,'c',u=1)
    for k,v in enumerate((30,60,85)): i=f(v,24.0,0).crop((560,335,700,435)).resize((280,200),0); s.fill(k*420+67,566,286,206,'#0A0E20'); s.im.paste(i.convert('RGBA'),(k*420+70,569)); s.text('a 24 blocos, ampliado 2x',k*420+210,548,'#FFFFFF',2,'c',u=1)
    return s
def folha_item(SH):
    s=F(np.full((HH,WW,3),(58,66,84),float)); s.art(icone(),40,66,20); s.text('Ícone 16x16',40,30,'#FFE48A',3,u=1)
    i=png('gui/widgets.png'); s.art(i.crop((0,0,62,22)),400,330,3); s.art(i.crop((0,22,24,46)),397,327,3); s.art(icone(),409,339,3); s.text('Na barra',400,300,'#FFE48A',2,u=1); s.art(im('hud/icon_tp.png') if 0 else icone(),420,80,6); s.text('6x',420,186,'#FFFFFF',2,u=1)
    g=np.full((HH,WW,3),(58,66,84),float); o=np.array([0,1.0,4.0])
    def vista(yaw,pose,x,y,t,duas=True,w=230):
        cx,R,p,e=boneco(SH,(0,0,0),yaw,pose); org=PESO(e,R,p) if duas else p+R@(np.array([-6,22-12.2*math.cos(math.radians(20)),12.2*math.sin(math.radians(20))+1.0])*e); cx+=bola(org,R,e*(1 if duas else .8)); C_,A,T=traca(o,DIR,cx); j=Image.fromarray(np.clip(mix(g,C_,A),0,255).astype(np.uint8)).crop((630-w//2,246,630+w//2,532)); s.im.paste(j.convert('RGBA'),(x,y)); s.text(t,x+w//2,y+292,'#FFFFFF',2,'c',u=1)
    s.text('Guardando: uma mão',700,30,'#FFE48A',3,u=1); vista(-20,((20,0),(0,0)),690,74,'frente',False); vista(70,((20,0),(0,0)),960,74,'lado',False)
    s.text('Usando: as duas mãos',40,424,'#FFE48A',3,u=1)
    for k,(a,t) in enumerate(((0,'frente'),(-35,'três quartos'),(-90,'lado'),(180,'costas'))): 
        cx=60+k*290; vista(a,MAOS,cx,456,t) 
    return s
def grava(s,n): i=s.im.convert('RGB'); i.save(f'{AQ}/{n}.jpg',quality=93,subsampling=0); print(n)
if __name__=='__main__':
    B=pateo(); Image.fromarray(B.astype(np.uint8)).save(AQ+'/fundo-pateo.png'); SH=PY_('order_shinigami'); ST=np.array(png('entity/player/wide/steve.png'))
    # 1 talk: she holds the orb out
    kk=Image.fromarray(np.clip(terceira(B,ST,0,0,None,MAOS,dist=3.0),0,255).astype(np.uint8)); kk.save(AQ+'/fundo-1.png')
    c=T(AQ+'/fundo-1.png'); carta(c,TIT,'Em andamento · Principal',[(ACONT,[('t',DESC)]),(FAZER,[('o',EST,0),('o',LAN,0)]),(RECO,[('t',L['screen.bleachmod.journal.advances'])])]); caixa(c,KK,'Esta é a esfera do canhão. Segure com as duas mãos e ponha o seu Reiryoku nela. Largou, ela apaga. Exagerou, voa tudo pelos ares.')
    respostas(c,[('Pegar a esfera',None,None,True),AGORA_NAO]); salva(c,'esfera-1-conversa')
    s=F(primeira(B,SH)); K.cross(s); hud(s,'Treine com a esfera'); dica(s,'Segure para derramar Reiryoku'); grava(s,'esfera-2-na-mao')
    for n,v,e,o in (('3-fraca',30,0,'Treine com a esfera'),('4-forte-demais',85,0,'Treine com a esfera'),('5-na-medida',60,.6,'Treine com a esfera')): s=F(primeira(B,SH,v)); K.cross(s) if v!=0 else 0; mira(s,v,e); hud(s,o); grava(s,'esfera-'+n)
    grava(folha_item(SH),'esfera-item'); grava(estados(B,SH),'esfera-6b-outro-jogador-estados')
    s=F(terceira(B,SH,0,-14,60,dist=4.0)); K.cross(s); grava(s,'esfera-6-outro-jogador')
    s=F(primeira(B,SH,60)); K.cross(s); mira(s,60,1,True); hud(s,'Fale com a Kūkaku','4 m'); grava(s,'esfera-7-pronta')
    kk=Image.fromarray(np.clip(terceira(B,ST,0,0,None,((0,0),(0,0)),False,dist=3.0),0,255).astype(np.uint8)); kk.save(AQ+'/fundo-1.png'); c=T(AQ+'/fundo-1.png')
    carta(c,TIT,'Pronta para disparar',[(FAZER,[('o',EST,1,META),('o',LAN,0)]),(RECO,[('t',L['screen.bleachmod.journal.advances'])])]); caixa(c,KK,'Até que enfim! Entre no canhão com a esfera, antes que eu perca a paciência.')
    respostas(c,[('Entrar no canhão',None,None,True),AGORA_NAO]); salva(c,'esfera-8-canhao')
    NOITE[0]=np.array([.2,.23,.34]); N=B*NOITE[0]; q=Image.new('RGB',(WW,HH))
    for k,(i,v) in enumerate(((terceira(N,SH,0,-14,60,dist=4.0),60),(primeira(N,SH,30),30),(primeira(N,SH,60),60),(primeira(N*.6+N*.4,SH,85),85))):
        s=F(i); K.cross(s); 
        if k: mira(s,v,.6 if v==60 else 0); hud(s,'Treine com a esfera')
        q.paste(s.im.convert('RGB').resize((628,395),Image.LANCZOS),(k%2*632,k//2*397))
    q.save(AQ+'/esfera-9-noite.jpg',quality=93,subsampling=0); NOITE[0]=None
    # sheet for approval, no frames of the work
    P=[('1-conversa','1 · A Kūkaku entrega a esfera'),('2-na-mao','2 · Na mão, antes de usar'),('3-fraca','3 · Fraca: segure o botão'),('4-forte-demais','4 · Forte demais: solte'),('5-na-medida','5 · Na medida: a estabilidade enche o anel'),('7-pronta','6 · Pronta'),('6-outro-jogador','7 · Como outro jogador vê'),('6b-outro-jogador-estados','8 · Os três estados vistos de fora'),('item','9 · O item'),('8-canhao','10 · De volta à Kūkaku'),('9-noite','11 · À noite')]
    from PIL import ImageFont
    f=ImageFont.truetype('DejaVuSans-Bold.ttf',28); o=Image.new('RGB',(2*1000+60,6*(629+56)+20),(18,20,30)); d=ImageDraw.Draw(o)
    for i,(a,t) in enumerate(P): x=20+i%2*1020; y=16+i//2*685; d.text((x+4,y+2),t,font=f,fill=(255,210,46)); o.paste(Image.open(f'{AQ}/esfera-{a}.jpg').resize((1000,629),Image.LANCZOS),(x,y+42))
    o.save(AQ+'/prancha-esfera.jpg',quality=88); os.remove(AQ+'/fundo-1.png')
