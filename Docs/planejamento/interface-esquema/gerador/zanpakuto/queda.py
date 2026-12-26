"""Frame 5: sinking on the back, seen from the side. Three instants. Angles in degrees, same numbers as the spec sheet."""
import cartas; from carrossel import *; import cena as K; from boneco import *
# root: shoulders above the hips; head: backwards; arms/legs: x (negative = towards the surface), z (opens)
INST=dict(inicio=dict(t=44,raiz=6,cab=-6,bd=(-28,-22),be=(-44,16),pd=(-10,-5),pe=(-3,4),bal=-3,y=300,luz=1.),
          meio=dict(t=68,raiz=13,cab=-15,bd=(-66,-26),be=(-86,20),pd=(-31,-7),pe=(-19,5),bal=3,y=392,luz=.72),
          fim=dict(t=92,raiz=19,cab=-24,bd=(-94,-30),be=(-112,24),pd=(-46,-9),pe=(-31,6),bal=-2,y=470,luz=.46))
def fio(p,l,w,c,ang,n=5,cur=9):
    "a strand (hair, sash) that climbs: short boxes, each one turned a little more"
    f=[]; q=np.array(p,float); a=ang
    for i in range(n): w=w*.86; b=box((-w/2,0,-.35),(w/2,l/n+.25,.35),{k:np.tile(np.array(list(rgba(c)),np.uint8) if i%2 else (np.array(list(rgba(c)))*.88).astype(np.uint8),(2,2,1)) for k in 'nsewud'}); b_=mv(b,rot(0,0,a)); f+=mv(b_,off=q); r=rot(0,0,a)@np.array([0,l/n,0]); q=q+r; a+=cur*(-1)**(i//2)
    return f
def corpo(I):
    a=avatar(K.pele(True),ra=(I['bd'][0],0,I['bd'][1]),la=(I['be'][0],0,I['be'][1]),head=(I['cab'],-24,0),rl=(I['pd'][0],0,I['pd'][1]),ll=(I['pe'][0],0,I['pe'][1])); a=mv(a,off=(0,-12,0))
    D=np.array([[0,-1,0],[0,0,1],[-1,0,0]],float); R=rot(I['bal'],0,0)@rot(0,0,-I['raiz'])@D; g=mv(a,R); at=lambda p:R@(np.array(p,float))
    up=I['raiz']/19 # hair and sash rise more as the body goes down
    for p,l,w,c,v in (((-3.4,20,-3),4.5,1.1,'#D8641A',16),((-1.6,20.4,-1),6,1.2,'#E8741E',4),((.4,20.4,-3.5),5,1.1,'#C85812',24),((2.2,20.4,0),6.5,1.2,'#F08A2C',10),((3.6,20,-2),4.2,1.,'#D8641A',30),((-2.6,20.2,2.4),4.2,1.1,'#F08A2C',-4),((1.2,20.3,2.8),5,1.1,'#E8741E',2)): g+=fio(at(p),l*(.3+.45*up),w*1.15,c,v+8*up,5,8)
    for p,l in (((-1.2,1,2.3),7),((1.4,.6,2.3),5.5)): g+=fio(at(p),l*(.4+.7*up),1.1,'#E8EEF4',14)
    return g
def agua(luzv,desce,w=1260,h=792,seed=8):
    e=3; hh,ww=h//e,w//e; r=np.random.default_rng(seed); y=np.linspace(0,1,hh)[:,None]+desce; x=np.linspace(-1,1,ww)[None]*w/1260; n=r.random((hh,ww)); raio=(np.sin(x*9/(.35+y)+1.2)+np.sin(x*17/(.35+y)))*.5; v=(1-y).clip(0,1)**1.9*(.95-.35*np.abs(x))+.15*(raio>.35)*(1-y).clip(0,1)**1.2; v=np.floor((v*(.55+.45*luzv)+.04*n)*20)/20
    g=rgb('#020D26')*(1-v[...,None])+rgb('#7CE4FF')*v[...,None]; i=Image.fromarray(g.clip(0,255).astype(np.uint8)); d=ImageDraw.Draw(i)
    if desce<.12: # the surface seen from below
        for q in range(ww): t=int(9+3*math.sin(q/13)+2*math.sin(q/5+1)-desce*90); d.line([(q,0),(q,max(0,t))],fill='#D8F8FF'); d.point((q,max(0,t)+2),fill='#FFFFFF')
    for _ in range(90): a,b,s=r.integers(ww),r.integers(hh),int(r.integers(1,3)); d.rectangle([a,b,a+s-1,b+s-1],outline=mx('#062848','#A8E0F8',r.random()*(1-b/hh)*.8))
    return i.resize((w,h),0).convert('RGBA')
def quadro(n,w=1260,h=792,k=15,cx=None):
    I=INST[n]; i=agua(I['luz'],{'inicio':0,'meio':.2,'fim':.42}[n],w,h); cx=cx or w//2; m,o=raster(corpo(I),k,yaw=-15,pitch=21,light=(-.15,1,.42)); q=np.array(m).astype(float); a=q[...,3:]>0; yy=np.linspace(0,1,m.height)[:,None,None]; q[...,:3]=q[...,:3]*(rgb('#CDE8F8')/255)*(1.16-.42*yy)*(.62+.38*I['luz'])+rgb('#0A3A66')*.10; m=Image.fromarray(q.clip(0,255).astype(np.uint8),'RGBA'); px,py=round(cx-o[0]),round(I['y']*h/792-o[1]); f=Image.new('L',i.size); f.paste(m.split()[3],(px,py)); brl=Image.new('L',i.size); brl.paste(m.split()[3],(px,py-5)); K.brilho(i,brl,'#7CE4FF',22,.45+.35*I['luz'])
    r=np.random.default_rng(3+I['t']); d=ImageDraw.Draw(i); hx_=px+int(m.width*.14)
    def bolha(x,y,s,al=225): d.rectangle([x,y,x+s,y+s],outline=(216,248,255,al),width=3); s>9 and d.rectangle([x+3,y+3,x+5,y+5],fill=(255,255,255,al))
    for q in range(34): t=r.random()**.8; y=py+20-t*(py+10); x=hx_+math.sin(t*9+q%3)*14*(1+2*t)+r.integers(-9,10)*(1+2.4*t); bolha(int(x),int(y),int(r.integers(1,4 if t<.4 else 6))*3) # from the mouth to the surface
    for q in range(26): t=r.random(); x=px+m.width*(.25+.7*r.random()); y=py+m.height*.45-t*(py+m.height*.4); bolha(int(x),int(y),int(r.integers(1,4))*3,170) # from the clothes
    i.alpha_composite(m,(px,py)); return i
if __name__=='__main__':
    K.grav(K.vinheta(quadro('meio'),.45),'cena-5-queda')
    o=Image.new('RGB',(3*620+40,900),'#0B1020'); d=ImageDraw.Draw(o)
    for j,n in enumerate(INST): I=INST[n]; o.paste(quadro(n,620,792,13).convert('RGB'),(j*640,60)); d.text((j*640+8,14),f"{ {'inicio':'Início','meio':'Meio','fim':'Fim'}[n]}, tick {I['t']}",font=C.FT(28,True),fill='#F4D35E'); d.text((j*640+8,858),f"tronco {I['raiz']}, cabeça {I['cab']}, braços {I['bd'][0]} e {I['be'][0]}, pernas {I['pd'][0]} e {I['pe'][0]} graus",font=C.FT(17),fill='#DCE6F4')
    o.save(AQUI+'/cena-5-sequencia.jpg',quality=93)
