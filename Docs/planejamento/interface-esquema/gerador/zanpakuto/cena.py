"""Storyboard of the first meditation: from sitting in jinzen to the carousel. 1260x792 frames. Usage: python3 cena.py"""
from carrossel import *
from boneco import *; import boneco as B
W_,H_=1260,792
def cam3(fs,pos,alvo,fov=50,W=W_,H=H_,fundo=None,amb=.5,luz=(-.4,.75,.5),nev=None,tom=(1,1,1)):
    "perspective rasterizer: per-pixel ray against each textured rectangle"
    pos=np.array(pos,float); f=np.array(alvo,float)-pos; f/=np.linalg.norm(f); r=np.cross(f,(0,1,0)); r/=np.linalg.norm(r); u=np.cross(r,f); k=H/2/math.tan(math.radians(fov/2)); L=np.array(luz)/np.linalg.norm(luz)
    C_=np.zeros((H,W,3)) if fundo is None else np.array(fundo.convert('RGB')).astype(float); Z_=np.full((H,W),1e9); MK=np.zeros((H,W),bool)
    for o,a,b,n,t in fs:
        if (pos-o)@n<=1e-4: continue
        P=np.array([o,o+a,o+b,o+a+b])-pos; z=P@f
        if z.max()<.5: continue
        if z.min()<.5: x0,y0,x1,y1=0,0,W,H
        else: sx=W/2+P@r/z*k; sy=H/2-P@u/z*k; x0,x1=max(0,int(sx.min())),min(W,int(sx.max())+2); y0,y1=max(0,int(sy.min())),min(H,int(sy.max())+2)
        if x0>=x1 or y0>=y1: continue
        yy,xx=np.mgrid[y0:y1,x0:x1]; d=f[None,None]+((xx+.5-W/2)/k)[...,None]*r+((H/2-yy-.5)/k)[...,None]*u; dn=d@n; q=((o-pos)@n)/np.where(np.abs(dn)<1e-9,1e-9,dn); p=pos+d*q[...,None]-o; s=p@a/(a@a); v=p@b/(b@b); sub=np.s_[y0:y1,x0:x1]
        ok=(s>=0)&(s<1)&(v>=0)&(v<1)&(q>.3)&(q<Z_[sub]); th,tw=t.shape[:2]; c=t[(v.clip(0,.9999)*th).astype(int),(s.clip(0,.9999)*tw).astype(int)]; ok&=c[...,3]>40
        cc=c[...,:3].astype(float)*(amb+(1-amb)*max(0,float(n@L)))*np.array(tom)
        if nev: g=np.clip((q-nev[1])/(nev[2]-nev[1]),0,1)[...,None]; cc=cc*(1-g)+rgb(nev[0])*g
        C_[sub]=np.where(ok[...,None],cc,C_[sub]); Z_[sub]=np.where(ok,q,Z_[sub]); MK[sub]|=ok
    proj=lambda p:(W/2+((np.array(p)-pos)@r)/((np.array(p)-pos)@f)*k,H/2-((np.array(p)-pos)@u)/((np.array(p)-pos)@f)*k)
    return Image.fromarray(C_.clip(0,255).astype(np.uint8),'RGB').convert('RGBA'),Image.fromarray((MK*255).astype(np.uint8)),proj
def pele(olhos=False):
    s=B.compose('rukia','ichigo','ichigo'); a=np.array(s)
    if olhos: # closed eyes: skin over the pupils and a dark lash line
        sk=a[31,24].copy(); a[22:30,18:30]=sk; a[28:29,18:22]=(96,58,40,255); a[28:29,26:30]=(96,58,40,255); a[29:30,19:22]=(196,156,130,255); a[29:30,26:29]=(196,156,130,255)
    return Image.fromarray(a,'RGBA')
def meia_perna(k,u,v,h0,h1,L):
    s=k.shape[0]//64; c=lambda a,q:k[(v+4+h0)*s:(v+4+h1)*s,a*s:(a+q)*s]; t=k[v*s:(v+4)*s,(u+4)*s:(u+8)*s]; e=k[v*s:(v+4)*s,(u+8)*s:(u+12)*s]
    return box((-2,-L,-2),(2,0,2),dict(w=c(u,4),n=c(u+4,4),e=c(u+8,4),s=c(u+12,4),u=t,d=e if h1==12 else c(u+4,4)[-4:]))
def sentado(olhos=True,esp='asauchi',cab=8):
    "crossed legs, sword across the lap, both hands on it (ch. 408): head, torso, arms, 2 thighs, 2 shins"
    k=np.array(pele(olhos)); f=[]; y=2.6
    f+=part(k,16,16,8,12,4,(-4,y,-2))+part(k,16,32,8,12,4,(-4,y,-2),.25); f+=mv(part(k,0,0,8,8,8,(-4,y+12,-4))+part(k,32,0,8,8,8,(-4,y+12,-4),.5),rot(cab,0,0),(0,y+12,0))
    for sg,u,v,us,vs in ((-1,40,16,40,32),(1,32,48,48,48)): f+=mv(part(k,u,v,4,12,4,(-2,-10,-2))+part(k,us,vs,4,12,4,(-2,-10,-2),.25),rot(-43,0,sg*17)@rot(0,0,0),(0,0,0),(sg*6,y+10.3,0))
    for sg,u,v,us,vs in ((-1,0,16,0,32),(1,16,48,0,48)):
        for a,b,e in ((u,v,0),):
            q=meia_perna(k,a,b,0,7,8.5); f+=mv(q,rot(0,sg*60,0)@rot(-86,0,0),(0,0,0),(sg*2,2.3,1)); kx,kz=sg*(2+8.2*math.sin(math.radians(60))),1+8.2*math.cos(math.radians(60)); R=rot(0,-sg*72,0)@rot(-91,0,0); h=1.95+(.35 if sg>0 else 0); q=meia_perna(k,a,b,0,7,8.2); f+=mv(q,R,(0,0,0),(kx,h,kz)) # loose dark hakama, only the foot shows
            q=mv(meia_perna(k,a,b,9,12,3.),np.diag([.82,1,.82])); q=[[o,A_,B_,n/np.linalg.norm(n),t] for o,A_,B_,n,t in q]; d=R@np.array([0,-8.2,0]); f+=mv(q,R,(0,0,0),(kx+d[0],h-.3+d[1],kz+d[2]))
    s=[[o*.8,a*.8,b*.8,n,t] for o,a,b,n,t in B.item(esp)]; f+=mv(s,rot(0,0,-90)@rot(0,90,0),(0,0,0),(-12.5,5.4,7.6)); return f
bl=lambda n:np.array(B.png('block/'+n+'.png').convert('RGBA').crop((0,0,16,16)))
def tingir(a,c): a=a.astype(float); a[...,:3]*=rgb(c)/255; return a.clip(0,255).astype(np.uint8)
def lugar():
    "a clearing with trees and one flat rock, vanilla blocks; the avatar's origin is the top of the rock"
    r=np.random.default_rng(5); g=tingir(bl('grass_block_top'),'#7FB85A'); te=bl('dirt'); st=bl('mossy_cobblestone'); lo=bl('oak_log'); le=tingir(bl('oak_leaves'),'#5E9A44'); f=[]; bk=lambda x,y,z,t,top=None:f.extend(box((x*16-8,y*16,z*16-8),(x*16+8,y*16+16,z*16+8),dict(n=t,s=t,e=t,w=t,u=t if top is None else top,d=t)))
    for x in range(-14,15):
        for z in range(-14,9): f.extend(box((x*16-8,-24,z*16-8),(x*16+8,-16,z*16+8),dict(u=g)))
    for x in (-1,0,1):
        for z in (-1,0,1): (abs(x)+abs(z)<2) and f.extend(box((x*16-8,-16,z*16-8),(x*16+8,0 if x==0 and z==0 else -5-3*((x+z)%2),z*16+8),dict(n=st,s=st,e=st,w=st,u=st)))
    gr=tingir(bl('grass') if 0 else bl('fern'),'#7FB85A')
    for _ in range(60):
        x,z=r.integers(-12,13),r.integers(-11,5)
        if abs(x)+abs(z)>2: f.append([np.array([x*16-8.,0-16+16,z*16.]),np.array([16.,0,0]),np.array([0,-16.,0]),np.array([0,0,1.]),gr])
    for tx,tz,h in ((-7,-6,6),(-4,-10,7),(1,-11,6),(5,-8,7),(8,-4,6),(-10,-2,7),(11,-9,7),(-11,-10,6)):
        for y in range(h): bk(tx,y-1,tz,lo)
        for dy in range(4):
            R=2 if dy<2 else 1
            for dx in range(-R,R+1):
                for dz in range(-R,R+1): (abs(dx)+abs(dz)<2*R or r.random()>.6) and (dx or dz or dy>1) and bk(tx+dx,h-3+dy,tz+dz,le)
    return f
def ceu(a='#1B2A5A',b='#D88A6A',c='#F2C48A'):
    t=np.linspace(0,1,H_)[:,None,None]; g=np.where(t<.42,rgb(a)*(1-t/.42)+rgb(b)*(t/.42),rgb(b)*(1-(t-.42)/.2).clip(0,1)+rgb(c)*((t-.42)/.2).clip(0,1)); return Image.fromarray((np.floor(g/6)*6*np.ones((H_,W_,1))).clip(0,255).astype(np.uint8),'RGB')
def anel(i,p,cy=700,txt='Meditando...'):
    "the ring the HUD already draws, moved to the foot of the screen so it does not cover the hands"
    c=C.T(i); d=ImageDraw.Draw(c.im)
    for q in range(72): a=-math.pi/2+q*2*math.pi/72; x,y=630+60*math.cos(a),cy-20+60*math.sin(a); d.rectangle([x-4,y-4,x+4,y+4],fill='#F4D35E' if q<72*p else (32,32,48,255))
    c.text(txt,460,(cy+56-42)/S,'#D8D2E4',C.BODY,'c',True); return c.im
def vinheta(i,f=.6): xx=np.linspace(-1,1,W_)[None]; yy=np.linspace(-1,1,H_)[:,None]; v=np.zeros((H_,W_,4),np.uint8); v[...,:3]=(3,5,16); v[...,3]=((np.hypot(xx,yy*.9)-.45).clip(0,1)*2*f*255).clip(0,250); i.alpha_composite(Image.fromarray(v,'RGBA')); return i
def brilho(i,m,cor,r,a=1.,atras=None):
    "halo around a mask"
    g=Image.new('RGBA',i.size,rgba(cor)); g.putalpha(m.filter(ImageFilter.GaussianBlur(r)).point(lambda v:min(255,int(v*a)))); i.alpha_composite(g); return i
def alma(w=W_,h=H_,lua=(630,250,120),hor=470,seed=3,ondas=True):
    "the player's own inner world before the pact: still black water, one moon, nothing else. Pixel size 3"
    e=3; ww,hh=w//e,h//e; r=np.random.default_rng(seed); y=np.arange(hh)[:,None]; hz=hor//e; n=r.random((hh,ww)); t=(y/hz).clip(0,1)**1.6; q=np.floor((t+.05*n)*16)/16; g=rgb('#030716')*(1-q[...,None])+rgb('#1C4E86')*q[...,None]; g=g*np.ones((hh,ww,1))
    i=Image.fromarray(g.clip(0,255).astype(np.uint8),'RGB'); d=ImageDraw.Draw(i); [d.point((int(r.integers(ww)),int(r.integers(hz-20))),fill=mx('#2A4A80','#FFFFFF',r.random())) for _ in range(170)]
    lx,ly,lr=[v//e for v in lua]
    for k,c in ((26,'#0E2C58'),(16,'#1C4C88'),(8,'#4C90CC')): d.ellipse([lx-lr-k,ly-lr-k,lx+lr+k,ly+lr+k],fill=c)
    d.ellipse([lx-lr,ly-lr,lx+lr,ly+lr],fill='#EAF8FF'); [d.ellipse([lx+a*lr-b*lr,ly+c*lr-b*lr*.8,lx+a*lr+b*lr,ly+c*lr+b*lr*.8],fill='#C4E4F6') for a,b,c in ((-.35,.24,-.2),(.3,.17,.3),(.4,.12,-.35),(-.1,.13,.5))]
    d.rectangle([0,hz,ww,hh],fill='#04102A'); d.line([(0,hz),(ww,hz)],fill='#5CB8F0')
    for yy in range(hz+1,hh):
        f=(yy-hz)/(hh-hz); sp=lr*(.5+1.1*f); 
        for x in range(ww):
            u=abs(x-lx)/sp; z=r.random()
            if u<1 and z<(1-u)*.75: d.point((x,yy),fill=mx('#0A2450','#D8F4FF',(1-u)*.9*z**.3))
            elif ondas and (yy-hz)%(2+int(f*5))==0 and z<.2: d.line([(x,yy),(x+int(2+9*f),yy)],fill=mx('#04102A','#3C90D0',.25+.4*z*5*.5))
    return i.resize((ww*e,hh*e),0).resize((w,h),0).convert('RGBA')
def roda(o,x,y,rx,cor='#A8ECFF',n=3): d=ImageDraw.Draw(o); [d.ellipse([x-rx*q,y-rx*q*.2,x+rx*q,y+rx*q*.2],outline=rgba(cor)[:3]+(int(230/q),),width=3) for q in range(1,n+1)]
def filme(i): c=ImageDraw.Draw(i); return i
def grav(i,n): i.convert('RGB').save(f'{AQUI}/{n}.jpg',quality=93,subsampling=0); print(n)
def feixe(o,x,y0,y1,w,cor): g=Image.new('RGBA',o.size); d=ImageDraw.Draw(g); d.rectangle([x-w,y0,x+w,y1],fill=rgba(cor)[:3]+(120,)); d.rectangle([x-w//4,y0,x+w//4,y1],fill=(240,252,255,200)); o.alpha_composite(g.filter(ImageFilter.GaussianBlur(w*.6)))
if __name__=='__main__':
    L=lugar(); A=sentado(); nv=('#C89078',170,420); bg=ceu()
    i,_,_=cam3(L+A,(46,26,66),(0,9,0),46,fundo=bg,amb=.55,nev=nv); grav(anel(vinheta(i,.45),.22),'cena-1-sentar')
    i,_,_=cam3(L+A,(6,17,54),(0,9.5,0),44,fundo=bg,amb=.55,nev=nv); grav(anel(vinheta(i,.6),.74),'cena-2-respirar')
    # 3: silence. The world loses its colour; a pale halo stands behind the body (ch. 408, 229)
    P=((0,16,46),(0,9.8,0),44); fu,_,_=cam3(L,*P,fundo=bg,amb=.55,nev=nv); q=np.array(fu).astype(float)[...,:3]; l=q.mean(-1,keepdims=True); q=(q*.12+l*.88)/255; q=rgb('#0A0820')*(1-q)+rgb('#7A5AA8')*q; fu=Image.fromarray((q*.8).clip(0,255).astype(np.uint8)).convert('RGBA')
    z=Image.new('RGB',(W_,H_)); a,m,_=cam3(A,*P,fundo=z,amb=.62); brilho(fu,m,'#B8A8F0',90,1.3); brilho(fu,m,'#F4F0FF',26,1.5); a.putalpha(m); fu.alpha_composite(a)
    b=[f for f in B.item('asauchi') if f[0][1]>8]; _,mb,_=cam3(mv([[o*.8,x*.8,y*.8,n,t] for o,x,y,n,t in b],rot(0,0,-90)@rot(0,90,0),(0,0,0),(-12.5,5.4,7.6)),*P); brilho(fu,mb,'#30C8FF',14,2.2); brilho(fu,mb,'#F0FCFF',3,1.); grav(vinheta(fu,.75),'cena-3-silencio')
    # 4: the blade opens. Last real camera, close to the hands; the slit is a screen image
    P=((0,9.5,25),(0,6.2,4),44); i,_,_=cam3(L+A,*P,fundo=bg,amb=.55); q=np.array(i).astype(float)[...,:3]; l=q.mean(-1,keepdims=True); i=Image.fromarray(((q*.25+l*.75)*.42*rgb('#A8B0FF')/255).clip(0,255).astype(np.uint8)).convert('RGBA'); al=alma(lua=(630,360,86),hor=440)
    x=np.linspace(-1,1,W_); ab=150*(1-np.abs(x)**2.2); cy=404; yy=np.arange(H_)[:,None]; m=np.abs(yy-cy)<np.floor(ab[None]/4)*4; mk=Image.fromarray((m*255).astype(np.uint8)); brilho(i,mk,'#10A8FF',44,1.); i.paste(al,(0,0),mk); ed=Image.fromarray(((np.abs(np.abs(yy-cy)-np.floor(ab[None]/4)*4)<4)*255).astype(np.uint8)); brilho(i,ed,'#10ECFF',10,1.4); i.paste((240,254,255),(0,0),ed); grav(i,'cena-4-a-lamina-abre')
    # 5: the fall through the water (ch. 409, ep. 302)
    e=3; hh,ww=H_//e,W_//e; r=np.random.default_rng(8); yq=np.linspace(0,1,hh)[:,None]; xq=np.linspace(-1,1,ww)[None]; n=r.random((hh,ww)); raio=(np.sin(xq*9/(.35+yq)+1.2)+np.sin(xq*17/(.35+yq)))*.5; v=(1-yq)**1.7*(.75-.35*np.abs(xq))+.16*(raio>.35)*(1-yq)**1.2*(1-np.abs(xq)*.6); v=np.floor((v+.04*n)*18)/18; g=rgb('#020A1E')*(1-v[...,None])+rgb('#7CE4FF')*v[...,None]; i=Image.fromarray(g.clip(0,255).astype(np.uint8)); d=ImageDraw.Draw(i)
    for _ in range(130): x,y,s_=r.integers(ww),r.integers(hh),int(r.integers(1,4)); d.rectangle([x,y,x+s_-1,y+s_-1],outline=mx('#0A3A66','#D8F8FF',r.random()*(1-y/hh*.6)))
    i=i.resize((W_,H_),0).convert('RGBA'); sk=pele(True); a=avatar(sk,ra=(-108,0,-24),la=(-96,0,30),head=(-16,0,0),rl=(-36,0,-6),ll=(-14,0,7)); m,_=raster(a,15,yaw=-34,pitch=-14,roll=62,ss=2); q=np.array(m).astype(float); q[...,:3]=q[...,:3]*rgb('#7CC4F0')/255*.92+rgb('#0A3A66')*.22; m=Image.fromarray(q.clip(0,255).astype(np.uint8),'RGBA'); px,py=640-m.width//2,400-m.height//2; f=Image.new('L',i.size); f.paste(m.split()[3],(px,py)); brilho(i,f,'#60D8FF',30,.8); i.alpha_composite(m,(px,py)); d=ImageDraw.Draw(i)
    for _ in range(26): x=px+int(r.integers(30,m.width-30)); y=py-int(r.integers(-60,190)); s_=int(r.integers(2,6))*3; d.rectangle([x,y,x+s_,y+s_],outline=(216,248,255,220),width=3)
    grav(vinheta(i,.55),'cena-5-queda')
    # 6: arrival. Swords standing in the water, waiting; two of them are awake
    i=alma(lua=(630,236,132),hor=430); PL=[('hozukimaru',86,520,7),('nozarashi',196,560,9.5),('hyorinmaru',330,500,7),('benihime',444,560,10.5),('senbonzakura',816,560,10.5),('ryujin_jakka',930,500,7),('zabimaru',1064,560,9.5),('sode_no_shirayuki',1174,520,7)]
    for n,x,y,k in sorted(PL,key=lambda t:t[2]):
        a=E.img(n,k); a=a.crop((0,0,a.width,int(k*17))); on=n in PRONTAS; cor=Z[n][2]; px=x-a.width//2-round(a.width*.05); py=y-a.height; f=Image.new('L',i.size); f.paste(a.split()[3],(px,py)); brilho(i,f,cor,16 if on else 9,1.8 if on else .9)
        if not on: q=np.array(a).astype(float); q[...,:3]=q[...,:3]*.32+rgb(cor)*.14; a=Image.fromarray(q.clip(0,255).astype(np.uint8),'RGBA')
        rf=a.transpose(Image.FLIP_TOP_BOTTOM).resize((a.width,a.height//2)); q=np.array(rf).astype(float); q[...,:3]=q[...,:3]*.5+rgb('#0A2450')*.4; q[...,3]*=np.linspace(.6,0,rf.height)[:,None]; q[::3,:,3]=0; i.alpha_composite(Image.fromarray(q.clip(0,255).astype(np.uint8),'RGBA'),(px,y)); i.alpha_composite(a,(px,py)); roda(i,x+8,y,26 if on else 16,cor,2)
    m,_=raster(avatar(pele(),ra=(4,0,-7),la=(4,0,7),rl=(0,0,-1),ll=(0,0,1)),8.6,yaw=180,pitch=6,ss=2); px,py=630-m.width//2,688-m.height; roda(i,630,682,64,'#D8F8FF',4); f=Image.new('L',i.size); f.paste(m.split()[3],(px,py)); brilho(i,f,'#BFEFFF',10,.8); q=np.array(m).astype(float); q[...,:3]*=.82; i.alpha_composite(Image.fromarray(q.astype(np.uint8),'RGBA'),(px,py)); grav(vinheta(i,.4),'cena-6-chegada')
    # 7: the swords rise and the cards close around them; the player is out of frame
    i=alma(lua=(630,190,110),hor=600,seed=4); hor=640
    for n,x,h,sub in (('hakkyoken',92,276,150),('hyorinmaru',1168,276,150),('ichimonji',319,372,150),('senbonzakura',941,372,150),('benihime',630,486,150)):
        c=carta(n,486).resize((round(h*.68),h),Image.LANCZOS); y0=372-h//2+sub; base=min(hor-(40 if h==276 else 20 if h==372 else 0),y0+h); c=c.crop((0,0,c.width,base-y0)); cor=Z[n][2]; roda(i,x,base+4,c.width*.42,cor,2); f=Image.new('L',i.size); f.paste(c.split()[3],(x-c.width//2,y0)); brilho(i,f,cor,18,1.); q=np.array(c).astype(float); q[...,:3]=q[...,:3]*(1. if h==486 else .7 if h==372 else .45); i.alpha_composite(Image.fromarray(q.astype(np.uint8),'RGBA'),(x-c.width//2,y0)); g=Image.new('RGBA',i.size); ImageDraw.Draw(g).rectangle([x-c.width//2,base-4,x+c.width//2,base+3],fill=(236,252,255,255)); brilho(i,g.split()[3],cor,14,1.6); i.alpha_composite(g)
    grav(i,'cena-7-as-cartas')
