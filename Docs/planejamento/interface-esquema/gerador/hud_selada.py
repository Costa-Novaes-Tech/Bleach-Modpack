"""Emblems of the status orb with the Zanpakuto SEALED: the piece that only that sword has, in dull steel, with one small light of its colour.
Shapes are drawn from scratch with the same helpers of hud_emblemas.py.
Run:  python3 hud_selada.py      writes emblema_*_sealed.png, emblema_quincy_base.png, opcao_*.png and prancha.jpg in SAIDA (default: this folder)."""
import os,sys,math
HERE=os.path.dirname(os.path.abspath(__file__))+'/'; REPO=os.environ.get('REPO','/home/user/Bleach-Modpack'); GER=REPO+'/Docs/planejamento/interface-esquema/gerador'
OUTD=os.environ.get('SAIDA',HERE).rstrip('/')+'/'; os.environ['SAIDA']=OUTD; sys.dont_write_bytecode=True; sys.path[:0]=[HERE,GER]
import numpy as np
from PIL import Image
from hud_emblemas import M,E,curve,at,mir,sh,grow,hx,C,N,E_,COR,fundo,coroa,anel
# dull steel: the lightest tone stays below the whites of the Shikai
INK='#0B1018'; ST=('#8492A4','#C3CEDB','#4C5869'); DK=('#566375','#8492A4','#333D4B'); BR=('#8F8972','#C2BB9E','#575340'); WD=('#8A8278','#B9B0A2','#544D47')
STEEL='#A9B7C8'; EDGE='#6A7A90'; ORB='#74818F'
# the colour of each sword, a step darker than its Shikai
LUZ=dict(senbonzakura='#DE669C',benihime='#C81E3C',ryujin_jakka='#E0702A',hyorinmaru='#46A0DC',nozarashi='#D4AE2A',quincy='#4CC8FF')
P=lambda *p: ('p',list(p))
def slit(e,c,x=C,y=C,h=5.4,ink=INK):
    """collar and the cut of the blade seen from the front, back up and edge down; the light of the sword sleeps in the cut"""
    e.part(M(('e',x,y,3.7,h+1.3)),*ST); e.on(M(('e',x,y,2.4,h)),ink)
    if c: e.on(M(P((x-1.1,y-h+1.4),(x+1.1,y-h+1.4),(x+1.1,y+.6),(x+.3,y+h-.8),(x-.3,y+h-.8),(x-1.1,y+.6))),c)
def sword(e,x,y,deg,gx,cord,blade=(4,20),hilt=(4,18),w=2.6):
    """plain sword behind a guard: u grows towards the tip"""
    t=lambda q: at(q,x,y,deg); (b0,b1),(h0,h1)=blade,hilt
    m=M(('p',t([(b0,-w),(b1-1,-w),(b1+1.4,w),(b0,w)]))); e.part(m,'#C3CEDB'); e.on(m&M(('p',t([(b0-2,-w-1),(b1+3,-w-1),(b1+3,.1),(b0-2,.1)]))),'#5F6D80')
    g=M(('p',t([(-h0,-w),(-h1,-w),(-h1,w),(-h0,w)]))); e.part(g,cord[0],None,cord[1])
    for k in range(int((h1-h0)//4.4)):
        u=-h0-3.4-k*4.4; e.on(g&M(('p',t([(u-1.5,0),(u,-1.5),(u+1.5,0),(u,1.5)]))),cord[2])
def frame(e,x,y,W,H,t=2.7,f=lambda q:q):
    q=lambda a,b:[(x-a,y-b),(x+a,y-b),(x+a,y+b),(x-a,y+b)]
    m=M(('p',f(q(W,H))),('-p',f(q(W-t,H-t))),('p',f(q(1.25,H-1))),('p',f(q(W-1,1.25)))); e.part(m,*ST); m2=M(('p',f(q(W-1.1,H-1.1))),('-p',f(q(W-1.9,H-1.9)))); e.on(m2&m,'#66748A'); return m
X,Y=18.,20. # centre of the guard when the sword goes through it: a bit low, so the blade shows more than the grip
CORD=dict(sen=('#4A5268','#2C3242','#8492A4'),hyo=('#3E5A62','#24363E','#8F8972'))
def senbonzakura():
    """guard of chapters 116, 301 and 379: an upright frame with four open panes and a collar in the middle; the sword goes through it"""
    e=E(INK); sword(e,X,Y,-45,0,CORD['sen'],(3,22.8),(3,20.6),2.5); W,H,t=9,13,2.4; q=lambda a,b:P((X-a,Y-b),(X+a,Y-b),(X+a,Y+b),(X-a,Y+b)); e.a[M(q(W-t,H-t))]=0; frame(e,X,Y,W,H,t); slit(e,LUZ['senbonzakura'],X,Y,4.6); return e
def senbonzakura_b():
    """the guard alone, larger"""
    e=E(INK); frame(e,C,C,10.6,15); slit(e,LUZ['senbonzakura']); return e
def star(R,r,x=C,y=C): return [(x+(R if i%2==0 else r)*math.cos(math.radians(45*i-90)),y+(R if i%2==0 else r)*math.sin(math.radians(45*i-90))) for i in range(8)]
def ribs(e,R,r,s=1.,C=C,y=C):
    m=M(('p',star(R,r,C,y))); e.part(m,*ST)
    for k in range(4):
        d=-90+90*k
        e.on(M(('p',at([(5.6,0),(17.6,0),(5.6,4.6)],C,y,d,s)))&m,'#66748A')
        for f in (1,-1): e.on(M(('p',at([(7.2,1.5*f),(12.2,1.3*f),(7.0,3.6*f)],C,y,d,s)))&m,INK)
def hyorinmaru():
    """guard of chapters 101, 131 and 316: a star of four points with raised ribs, cut open between them as in the anime; the sword goes through it"""
    e=E(INK); sword(e,X,Y,-45,0,CORD['hyo'],(3,22.8),(3,20.6),2.5); ribs(e,16.4,6.8,.91,X,Y); slit(e,LUZ['hyorinmaru'],X,Y,4); return e
def hyorinmaru_b():
    """the guard alone, larger"""
    e=E(INK); ribs(e,18.4,7.6); slit(e,LUZ['hyorinmaru'],h=4.6); return e
def benihime():
    """the cane of chapter 64: curved handle, a hand of blade out of the shaft"""
    e=E(INK); t=lambda q: at(q,17.6,15.4,62)
    s=M(('p',t([(10.6,-2.9),(21,-2.9),(21,2.9),(10.6,2.9)]))); e.part(s,*DK); bl=M(('p',t([(3,-1.9),(12,-1.9),(12,1.9),(3,1.9)]))); e.part(bl,'#C3CEDB'); e.on(bl&M(('p',t([(2,0),(12,0),(12,3),(2,3)]))),'#66748A')
    e.part(M(('p',t([(9.8,-3.3),(12,-3.3),(12,3.3),(9.8,3.3)]))),*ST)
    h=M(('l',curve([(6.6,18.4),(5.2,14.4),(6,9),(9.4,5.4),(13.2,5.2),(16.2,8.2),(19,15.6)],False,8),5.6)); e.part(h,*ST); e.on(M(('l',curve([(7.4,13),(8.6,8.8),(12,7.4),(14.4,9.4),(16.6,14.4)],False,6),1.5))&h,'#66748A')
    e.on(M(('p',t([(-1.6,-2.8),(.6,-2.8),(.6,2.8),(-1.6,2.8)])))&h,LUZ['benihime']); return e
def benihime_b():
    """foot of the same cane, chapter 53: metal ring with the skull in the flame, the mark that takes a soul out of the body"""
    e=E(INK); e.part(M(('e',C,C,17,17)),*DK); e.part(M(('e',C,C,14.6,14.6)),*ST)
    f=M(('p',curve([(19,31.6),(11.6,29),(8,23),(9.6,16),(12.4,18.6),(12.6,12),(18.6,6),(18,11),(21.4,13.4),(24.6,8.6),(25.4,14.6),(29.6,16),(30,23),(26.4,29)],True,6))); e.on(grow(f)&~f,INK); e.on(f,'#3E5078')
    e.on(M(('p',curve([(19,30),(13,26),(13.4,19),(19,14.6),(24.6,19),(25,26)],True,6))),LUZ['benihime']); s=M(('e',19,21.4,4.3,4.6),P((16.6,24),(21.4,24),(21,29),(17,29))); e.on(s,'#DCE4EC')
    for x,y in ((16,21),(17,21),(16,22),(17,22),(20,21),(21,21),(20,22),(21,22),(18,24),(19,24),(17,27),(17,28),(19,27),(19,28),(21,27)): e.px(INK,(x,y))
    return e
WR='#66605A'
def staff(e,t,head,knot=True):
    """the staff in its own frame: v grows from the head to the foot; the shaft thins to a point as in chapters 154 and 337"""
    m=M(('p',t(head+[(2.0,-4),(1.9,6),(1.2,19.6),(.3,22),(-.5,22),(-1.3,19.6),(-1.9,6),(-2.2,-4)]))); e.part(m,*WD)
    e.on(M(('l',t([(-.2,-6),(.1,8),(0,18)]),.9))&m,WR); return m
HEAD=curve([(-3.0,-8),(-4.0,-12),(-3.7,-17),(-2.6,-20.6),(-1,-19.8),(.4,-21.8),(2.4,-20.4),(3.8,-17),(3.9,-12.4),(3.2,-8.4)],False,5)
def ryujin_jakka_a():
    """the whole staff (chapters 154 and 337): long and straight, uneven head with a knot, thin foot"""
    e=E(INK); t=lambda q: at(q,19.2,18.8,45); m=staff(e,t,HEAD); e.on(M(('l',t([(-2.4,-18),(-2.6,-11),(-1,-5)]),.9))&m,WR)
    e.on(M(('p',t(curve([(.8,-17.6),(2.6,-14.6),(2.2,-10.6),(.6,-9),(-.9,-11.4),(-.8,-15)],True,5)))),WD[2]); e.on(M(('p',t([(.8,-15.6),(1.7,-13.6),(1.2,-11),(.2,-12),(.1,-14)]))),LUZ['ryujin_jakka']); return e
def ryujin_jakka_b():
    """the same staff in the hand of its owner (chapter 337): bare hand, white sleeve"""
    e=ryujin_jakka_a(); t=lambda q: at(q,19.2,18.8,45); S=('#B98F78','#D8B49C','#7A5646')
    e.part(M(('p',t([(-15,-3.4),(-7.4,-2),(-7.4,4.6),(-14,7.6)]))),'#A9B4C2','#CFD8E2','#6A7688'); e.part(M(('p',t(curve([(-8,-1),(-3,-2.8),(2.4,-2.8),(3.6,-1),(3.4,4),(1.6,5),(-3,4.6),(-8,3.8)],True,4)))),*S)
    for v in (-1,1,3): e.on(M(('l',t([(-1,v),(3.4,v)]),.8)),S[2])
    return e
def ryujin_jakka():
    """the wood opens and the hilt comes out (chapter 155, episode 55): splintered mouth, violet cord, an ember where the wood burns away"""
    e=E(INK); t=lambda q: at(q,18.4,19.6,45)
    h=M(('p',t([(-1.9,-9),(-1.9,-22.4),(1.9,-22.4),(1.9,-9)]))); e.part(h,'#5A4C84','#8478B4','#372E54')
    for v in (-13.4,-16.6): e.on(h&M(('p',t([(-1.2,v),(0,v-1.3),(1.2,v),(0,v+1.3)]))),BR[1])
    e.on(h&M(('p',t([(-3,-24),(3,-24),(3,-20),(-3,-20)]))),BR[0])
    H=[(-2.3,-3),(-3.6,-6.4),(-5.0,-10),(-5.6,-14),(-4.8,-17.8),(-3.6,-14.6),(-2.9,-11.6),(-1,-10.4),(1,-10.6),(2.9,-11.8),(3.8,-15),(5.4,-18.6),(5.8,-13.6),(5.0,-9.6),(3.5,-6),(2.3,-3)]
    m=staff(e,t,H); 
    for q in ([(-4.2,-13),(-3.2,-8),(-1.2,-3)],[(4.4,-13),(3.2,-8),(1.4,-3.6)]): e.on(M(('l',t(q),.9))&m,WR)
    e.on(M(('l',t([(-2.5,-10.2),(-.8,-9.2),(.8,-9.4),(2.5,-10.4)]),1.3))&m,LUZ['ryujin_jakka']); return e
def nozarashi():
    """no front view of the guard was found, so it is the sword itself (chapter 104, episode 39): long and chipped blade, ragged guard, bandaged grip"""
    e=E(INK); a=np.array; W=('#A7A9A6','#CFD1CB','#62666A'); t=lambda q: at([(u,v-(u/30)**2*2.6 if u>0 else v) for u,v in q],13.4,25.6,-45); L=27.4; h=2.2
    ed=[(1,h),(5,h),(5.8,.7),(6.8,h),(10.6,h),(11.4,.2),(13.2,.6),(13.8,h),(17.6,h),(18.4,.7),(19.4,h),(22.4,h),(23.2,.2),(24.2,1.6),(26,1.5),(L,-2)]
    bk=[(u,-h) for u in (1,7,13,19,L)]; b=M(('p',t(bk+ed[::-1]))); e.part(b,'#C3CEDB'); e.on(b&M(('p',t([(u,-6) for u in (0,8,16,24,31)]+[(u,.3) for u in (31,24,16,8,0)]))),'#5F6D80')
    g=M(('l',t([(-2,0),(-11.4,0)]),3.9)); e.part(g,*W)
    for u in (-4.6,-7.6,-10.6): e.on(g&M(('l',t([(u-.9,-3),(u+.9,3)]),1.0)),W[2])
    k=M(('p',t([(-2.8,-1.9),(-1,-3.9),(-.2,-3),(1.6,-4.4),(2,-2.8),(3.2,-2.4),(2.8,0),(3.4,2.2),(2,2.8),(1.8,4.2),(-.2,3),(-1.2,3.8),(-2.8,1.9)]))); e.part(k,*BR); e.on(M(('l',t([(.2,-3),(.2,3)]),1.0))&k,BR[2]); e.on(M(('p',t([(2.4,-1.4),(4,-1.4),(4,1.4),(2.4,1.4)]))),LUZ['nozarashi']); return e
def bent(x,y,deg=-45,c=2.8,L=26): return lambda q: at([(u,v-(u/L)**2*c*(1 if u>0 else .45)) for u,v in q],x,y,deg)
def katana_(e,t,L,h,G,w,cord=('#7F8894','#B9C2CC','#3C4553')):
    """plain curved sword seen from the side: back up, edge down, wrapped grip with dark lozenges"""
    n=[i*L/8 for i in range(8)]; b=M(('p',t([(u,-h) for u in n]+[(L,-h-.2)]+[(L-h*1.7,h)]+[(u,h) for u in n[::-1] if u<L-h*1.7]))); e.part(b,'#C3CEDB'); e.on(b&M(('p',t([(u,-9) for u in n+[L+3]]+[(u,-.1) for u in (n+[L+3])[::-1]]))),'#5F6D80')
    g=M(('p',t([(0,-w),(-G/2,-w),(-G,-w),(-G,w),(-G/2,w),(0,w)]))); e.part(g,*cord)
    for i in range(int((G-2)//3.2)+1): e.on(g&M(('p',t([(-3-i*3.2-1.3,0),(-3-i*3.2,-1.2),(-3-i*3.2+1.3,0),(-3-i*3.2,1.2)]))),'#1E2632')
    e.on(g&M(('p',t([(-G-1,-4),(-G+1.7,-4),(-G+1.7,4),(-G-1,4)]))),'#4C5869'); return b
def asauchi():
    """sword without a name, whole: plain curved blade, thin guard seen from the side as in episode 376, no light"""
    e=E(INK); t=bent(14.2,25.2,c=4.4); katana_(e,t,29.4,1.75,13.4,1.9); e.part(M(('p',t([(-1.05,-4.6),(1.05,-4.6),(1.05,4.6),(-1.05,4.6)]))),*ST); return e
def asauchi_b():
    """the same sword in its sheath, with the cord"""
    e=E(INK); t=bent(14.8,24.4); n=[i*27/8 for i in range(9)]; s_=M(('p',t([(u,-2.5) for u in n]+[(28.4,-1.4),(28.4,1.4)]+[(u,2.5) for u in n[::-1]]))); e.part(s_,'#414C5C','#7D8B9D','#242C38')
    e.on(s_&M(('p',t([(24.6,-5),(31,-5),(31,5),(24.6,5)]))),'#8492A4'); katana_(e,t,2,2.1,12.6,2.0)
    c=M(('l',curve([t([(6.4,2)])[0],(23.6,25.6),(24.4,30),(23.4,34)],False,6),1.5),('l',curve([t([(7.4,2)])[0],(26.6,24.4),(28.4,28),(28,31.4)],False,6),1.5)); e.part(c,'#A9B4C2',None,'#6A7688'); e.part(M(('p',t([(5,-3),(8.6,-3),(8.6,3),(5,3)]))),'#A9B4C2','#CFD8E2','#6A7688'); e.part(M(('p',t([(-1.3,-5.2),(1.3,-5.2),(1.3,5.2),(-1.3,5.2)]))),*ST); return e
def asauchi_c():
    """closer: broad blade and a small plain round guard, tilted"""
    e=E(INK); t=bent(13,26,c=2.2); katana_(e,t,30,3.2,11,2.5); e.part(M(('p',t([(3.2*math.cos(a),7*math.sin(a)) for a in np.linspace(0,2*math.pi,24,endpoint=False)]))),*ST); e.on(M(('p',t([(.6+1.5*math.cos(a),4.4*math.sin(a)) for a in np.linspace(0,2*math.pi,20,endpoint=False)]))),'#4C5869'); e.part(M(('p',t([(.4,-2.6),(3.6,-2.6),(3.6,2.6),(.4,2.6)]))),*ST); return e
# ---------- before the first Zanpakuto ----------
def plate(e):
    """badge of chapters 182 and 441, set upright: five sides, flat top, point down, a slot for the cord on the top edge, thick border"""
    e.part(M(P((13,2),(25,2),(26.4,8),(11.6,8))),*ST); e.on(M(P((15,4),(23,4),(23.4,6),(14.6,6))),INK)
    q=lambda k: [(C+x*k,20.6+y*k) for x,y in ((-11.8,-14),(11.8,-14),(18.2,2.4),(0,16.6),(-18.2,2.4))]
    e.part(M(('p',q(1))),*ST); m=M(('p',q(.89))); e.on(m,'#5C6A7E'); i=M(('p',q(.85))); e.on(i,'#93A1B2'); return i
SK=[(12,14.8),(15.4,13.8),(22.6,13.8),(26,14.8),(26.8,21),(25,23.8),(23,24),(22.4,27.6),(19,29.4),(15.6,27.6),(15,24),(13,23.8),(11.2,21)]
def bands(i,w): return [M(('l',[(C-f*14.5,3.6),(C,20.6),(C+f*15,34)],w))&i for f in (1,-1)]
def shinigami_s1a():
    """S1, as in the manga: black skull over two black crossed bands, on the pale plate"""
    e=E(INK); i=plate(e); K='#10151E'
    for m,n in zip(bands(i,5.6),bands(i,3.2)): e.on(m,'#3D495A'); e.on(n,'#202835')
    s_=M(('p',SK)); e.on(grow(s_),'#AEBBCA'); e.on(s_,K)
    for f in (1,-1): e.on(M(('e',C+f*4.0,18.4,2.1,2.4)),'#C3CEDB'); e.on(M(P((C+f*5,20),(C+f*6,20),(C+f*7,23),(C+f*6,23))),'#C3CEDB')
    e.on(M(P((15,23),(23,23),(23,24),(15,24))),'#C3CEDB')
    for x in (17,20): e.on(M(P((x,23),(x+1,23),(x+1,30),(x,30)))&s_,'#C3CEDB')
    return e
def shinigami_s1b():
    """S1, as in the anime (episode 110): skull and bands carved in the same material, dark sockets"""
    e=E(INK); i=plate(e)
    for m,n in zip(bands(i,5.4),bands(i,3.4)): e.on(m,'#465265'); e.on(n,'#7D8B9D')
    s_=M(('p',SK)); e.part(s_,'#B4C0CE','#D3DBE6','#76859A')
    for f in (1,-1): e.on(M(('e',C+f*4.0,18.4,2.1,2.4)),INK); e.on(M(P((C+f*5,20),(C+f*6,20),(C+f*7,23),(C+f*6,23)))&s_,INK)
    for x in (17,20): e.on(M(P((x,25),(x+1,25),(x+1,29),(x,29)))&s_,'#333D4B')
    return e
def shinigami_s2a():
    """S2: the skull in the flame of the glove (chapter 2, episode 2) and of the foot of the cane (chapter 53)"""
    e=E(INK); O=[(19,37),(10.4,34.4),(5.4,28.4),(5.2,24),(1.6,19.6),(1.4,13.8),(3.4,17.2),(7.4,17.4),(8.2,13.4),(5.8,10.4),(10.4,11.4),(13.4,9.4),(16.6,6),(17.4,.6),(21.4,4.6),(21.8,9.6),(25,13.4),(28,12.4),(28.6,8.6),(31.8,12),(31.4,17),(34.6,17.2),(36.6,13.8),(36.8,19.6),(32.8,24),(32.6,28.4),(27.6,34.4)]
    f=M(('p',curve(O,True,5))); e.part(f,'#8492A4','#C3CEDB','#66748A'); g=sh(f,1,0)&sh(f,-1,0)&sh(f,0,1)&sh(f,0,-1); g=g&sh(g,1,0)&sh(g,-1,0)&sh(g,0,1)&sh(g,0,-1); e.on(g,'#2A3342')
    s_=M(('p',curve([(19,14.6),(23.4,16.4),(25.6,21),(24.6,26),(22.8,28),(22,32.2),(19,33.2),(16,32.2),(15.2,28),(13.4,26),(12.4,21),(14.6,16.4)],True,4))); e.on(grow(s_),INK); e.on(s_,'#B4C0CE'); e.on(s_&~sh(s_,1,1),'#D3DBE6')
    for k in (1,-1): e.on(M(P((C+k*1,25.6),(C+k*2.2,20.6),(C+k*4.8,19.2),(C+k*4,25.4))),INK)
    for x in (17,20): e.on(M(P((x,29),(x+1,29),(x+1,34),(x,34))),INK)
    return e
def shinigami_s2b():
    """S2: the rhombus of the Gotei 13 (episode 60), dark corners and an open eight sided middle"""
    e=E(INK); e.part(M(P((19,5),(37.4,19),(19,33),(.6,19))),*ST); e.on(M(P((19,8),(33.4,19),(19,30),(4.6,19))),'#2E3848'); e.on(M(P((12.8,11.6),(25.2,11.6),(30.4,15.6),(30.4,22.4),(25.2,26.4),(12.8,26.4),(7.6,22.4),(7.6,15.6))),'#A9B7C8'); return e
def quincy():
    """the cross of chapter 242 alone: five arms with heavy ends and the ring, no wings; light silver, because it lies on the dark blue orb of the panel"""
    ST=('#BFCEE6','#E8F0FC','#7488B0'); DK=('#8FA6D0','#D3E0F6','#51689A')
    e=E(INK); y=C+.6; ring=M(('e',C,y,10.8,10.8),('-e',C,y,8.6,8.6)); e.part(ring,'#7F97C6','#B4C8EC','#4A6096')
    arm=[('p',at([(0,-2),(5,-1.2),(12,-1.6),(13.4,-2.7),(16,-2.3),(18.4,0),(16,2.3),(13.4,2.7),(12,1.6),(5,1.2),(0,2)],C,y,-90+72*k)) for k in range(5)]
    m=M(*arm); e.part(m,*ST)
    for k in range(5): e.on(M(('p',at([(12.4,-3),(13.5,-3),(13.5,3),(12.4,3)],C,y,-90+72*k)))&m,ST[2])
    e.part(M(('e',C,y,2.9,2.9)),*DK); e.on(M(('e',C,y,1.6,1.6)),LUZ['quincy']); return e
def dormindo(k):
    """option B1: the emblem of the Shikai asleep, as a dim grey of itself"""
    a=np.array(E_[k+'_shikai']().img()).astype(float); g=a[...,:3]@[.3,.59,.11]; g=22+g*.36; a[...,:3]=np.clip(g[...,None]*np.array([.9,1,1.16]),0,255); return Image.fromarray(a.astype(np.uint8),'RGBA')
def divisao6():
    """option B2: flower of the 6th Division, five round petals and tall stamens"""
    e=E(INK); y=C+.8; ms=[]
    for k in range(5):
        d=-90+72*k; ms.append(M(('p',at(curve([(2,-3),(6,-7),(11.4,-7.4),(14.6,-4.6),(16.6,0),(14.6,4.6),(11.4,7.4),(6,7),(2,3)],True,5),C,y,d))))
    for m in ms: e.on(grow(m)&~m,INK)
    for m in ms: e.on(m,ST[0]); e.on(m&~(sh(m,-1,0)&sh(m,0,-1)),ST[2]); e.on(m&~(sh(m,1,0)&sh(m,0,1)),ST[1])
    for k in range(5): a=math.radians(-54+72*k); e.on(M(('l',[(C+5*math.cos(a),y+5*math.sin(a)),(C+11*math.cos(a),y+11*math.sin(a))],1)),INK)
    b=M(('p',curve([(14,15),(16,13.6),(19,13),(22,13.6),(24,15),(23.4,21),(19,26),(14.6,21)],True,5))); e.on(grow(b),INK); e.on(b,'#C3CEDB')
    for x,q in ((16.4,17.4),(19,19),(21.6,20.6)): e.on(M(('l',[(x,17),(q,23)],1))&b,INK)
    return e.img()
def divisao10():
    """option B2: flower of the 10th Division, a daffodil in profile hanging from its stem"""
    e=E(INK); t=lambda *q: [(3+x*.092,1.6+y*.092) for x,y in q]
    e.part(M(('p',t((318,60),(340,60),(340,372),(318,372)))),*DK)
    for q in (t((22,92),(70,140),(140,172),(52,196)),t((50,208),(142,182),(98,268)),t((150,206),(152,250),(188,322),(112,268))): e.part(M(('p',q)),*ST)
    c=M(('p',curve(t((114,14),(92,60),(110,112),(150,152),(164,180),(160,220),(170,262),(214,286),(304,270)),False,5)+curve(t((304,270),(238,254),(214,214),(224,176)),False,4)+t((330,72),(180,118))+curve(t((160,112),(132,84),(114,14)),False,4))); e.part(c,*ST); return e.img()
def selada_camada(panel,rel):
    """112x118: status_release leaves the white hearts of the flames to the panel, so tinting it never looks asleep.
    This layer covers flames and ring whole: dark steel where status_release has colour, the steel of the project in the hearts"""
    b=panel.crop((0,0,112,118)).convert('RGBA'); b.alpha_composite(rel); p=np.array(b).astype(float); R=np.array(rel).astype(float); w=R[...,3:]/255; r=R[...,3]>0
    lo,hi=p[...,:3].min(2),p[...,:3].max(2); free=(p[...,3]>0)&(hi-lo<70)&(lo>90); Y,X_=np.mgrid[0:118,0:112]; d=np.hypot(X_-68.5,Y-58.5)
    free&=(d<38)&(d>20)|(X_<62)|((Y>94)&(X_<88+(Y-94)*.4)&(X_-Y<-10))|((Y<24)&(X_<90)); keep=np.zeros_like(free); st=[(int(x),int(y)) for y,x in np.argwhere(r&free)]
    while st:
        x,y=st.pop()
        if 0<=x<112 and 0<=y<118 and free[y,x] and not keep[y,x]: keep[y,x]=True; st+=[(x+1,y),(x-1,y),(x,y+1),(x,y-1)]
    m=keep|r; o=np.zeros((118,112,4)); o[...,:3]=(R[...,:3]/255*np.array(hx(EDGE)))*w+np.array(hx(STEEL))*(1-w); o[...,3]=m*255; return Image.fromarray(o.astype(np.uint8),'RGBA')
A=dict(senbonzakura=senbonzakura,benihime=benihime,ryujin_jakka=ryujin_jakka,hyorinmaru=hyorinmaru,nozarashi=nozarashi,asauchi=shinigami_s1a,quincy=quincy)
NM=dict(senbonzakura='Senbonzakura',benihime='Benihime',ryujin_jakka='Ryūjin Jakka',hyorinmaru='Hyōrinmaru',nozarashi='Nozarashi',asauchi='Sem Zanpakutō',quincy='Quincy')
SUB=dict(senbonzakura='guarda em janela',benihime='bengala com lâmina',ryujin_jakka='cajado que esconde a espada',hyorinmaru='guarda em estrela',nozarashi='lâmina lascada',asauchi='distintivo de substituto',quincy='cruz, chamas azuis')
def nome(k): return 'emblema_quincy_base.png' if k=='quincy' else f'emblema_{k}_sealed.png'
def prancha():
    from kit import im,G,C as Cv
    from hud_circulo import mul
    H=G+'hud/'; panel=im(H+'status_panel.png'); rel=im(H+'status_release.png'); mark=im(H+'status_orb_mark.png'); glass=im(H+'status_orb_glass.png'); crown=im(H+'status_crown.png'); ring=im(H+'status_orb_ring.png')
    sealed=selada_camada(panel,rel); sealed.save(OUTD+'status_sealed.png')
    def orb(e,mode='aco',w=112,full=False):
        """mode: 'aco' = steel, 'azul' = the panel of today, or a key of COR (Shikai and Bankai as in the game)"""
        o=Image.new('RGBA',(480 if full else w,118)); o.alpha_composite(panel if full else panel.crop((0,0,w,118)))
        if mode in('aco','tinta'): o.alpha_composite(sealed if mode=='aco' else mul(rel,STEEL)); o.alpha_composite(mul(mark,ORB),(42,32))
        elif mode!='azul':
            c1,c2=COR[mode]
            if c2: o.alpha_composite(mul(crown,c2))
            o.alpha_composite(mul(rel,c1)); o.alpha_composite(mul(mark,c1),(42,32)); o.alpha_composite(mul(ring,c2) if c2 else glass,(42,32))
        if e: o.alpha_composite(e,(49,39))
        return o
    W,HH=1800,1950; c=Cv(size=(W,HH)); c.im=Image.new('RGBA',(W,HH),(92,138,214,255)); T=lambda t,x,y,k=3,al='l',q='#FFFFFF':c.text(t,x,y,q,k,al,u=1); Y_='#FFE27A'
    def place(o,x,y,k): c.im.alpha_composite(o.resize((o.width*k,o.height*k),0),(x,y))
    e=lambda k:A[k]().img(); im_=lambda k:E_[k]().img()
    T('Selada, opção A: a peça que só aquela espada tem (recomendada)',20,12,4,q=Y_)
    for i,k in enumerate(('senbonzakura','benihime','ryujin_jakka','hyorinmaru','nozarashi')): place(orb(e(k)),14+i*358,48,3); T(NM[k],200+i*358,404,3,'c'); T(SUB[k],200+i*358,434,2,'c')
    y=474
    for i,k in enumerate(('asauchi','quincy')): place(orb(e(k),'azul' if k=='quincy' else 'aco'),14+i*358,y,3); T(NM[k],200+i*358,y+356,3,'c'); T(SUB[k],200+i*358,y+386,2,'c')
    T('Chamas: azul, aço claro ou aço apagado?',760,y-8,3,q=Y_)
    for i,(m,t,u) in enumerate((('azul','Azul de hoje','fica só com o Quincy'),('tinta','Aço por tinta','brilha mais que a Shikai'),('aco','Aço apagado','recomendado'))): place(orb(e('hyorinmaru'),m),740+i*350,y+22,3); T(t,926+i*350,y+376,3,'c'); T(u,926+i*350,y+404,2,'c')
    y=916; T('Uma espada do começo ao fim',20,y,4,q=Y_)
    for i,(o,t) in enumerate(((orb(e('hyorinmaru')),'Selada'),(orb(im_('hyorinmaru_shikai'),'hyorinmaru_shikai'),'Shikai'),(orb(im_('hyorinmaru_bankai'),'hyorinmaru_bankai'),'Bankai'))): place(o,14+i*300,y+44,2); T(t,138+i*300,y+286,3,'c')
    for i,(o,t) in enumerate(((orb(e('senbonzakura')),'Selada'),(orb(im_('senbonzakura_shikai'),'senbonzakura_shikai'),'Shikai'),(orb(im_('senbonzakura_bankai'),'senbonzakura_bankai'),'Bankai'))): place(o,914+i*300,y+44,2); T(t,1038+i*300,y+286,3,'c')
    y=1256; T('Opção B1: a Shikai apagada',20,y,3,q=Y_); T('Opção B2: a flor da divisão',620,y,3,q=Y_); T('Benihime, 2ª opção',1220,y,3,q=Y_)
    for x,o,t in ((14,dormindo('senbonzakura'),'entrega a Shikai'),(304,dormindo('hyorinmaru'),'e some no escuro'),(614,divisao6(),'6ª: parece a Shikai'),(904,divisao10(),'10ª Divisão'),(1214,benihime_b().img(),'pé da bengala')): place(orb(o),x,y+28,2); T(t,x+124,y+270,2,'c')
    y=1568; T('No jogo, tela 1260x792',20,y,3,q=Y_); real=lambda o,k:o.resize((round(o.width*k),round(o.height*k)),Image.LANCZOS)
    for i,k in enumerate(A): c.im.alpha_composite(real(orb(e(k),'azul' if k=='quincy' else 'aco',94),1.13),(14+i*150,y+30))
    c.im.alpha_composite(real(orb(im_('hyorinmaru_shikai'),'hyorinmaru_shikai',94),1.13),(1130,y+30)); c.im.alpha_composite(real(orb(im_('senbonzakura_shikai'),'senbonzakura_shikai',94),1.13),(1280,y+30)); T('Shikai',1190,y+4,2,'c'); T('Shikai',1340,y+4,2,'c')
    y=1748; T('O painel inteiro, no jogo',20,y,3,q=Y_)
    for i,k in enumerate(('senbonzakura','benihime','nozarashi')): c.im.alpha_composite(real(orb(e(k),full=True),1.13),(14+i*580,y+30))
    c.orb=orb; return c
if __name__=='__main__':
    for k,f in A.items(): f().img().save(OUTD+nome(k))
    for n,f in (('benihime_pe_da_bengala',benihime_b),('senbonzakura_so_guarda',senbonzakura_b),('hyorinmaru_so_guarda',hyorinmaru_b)): f().img().save(OUTD+f'opcao_{n}.png')
    for n,i in (('b1_senbonzakura',dormindo('senbonzakura')),('b1_hyorinmaru',dormindo('hyorinmaru')),('b2_divisao6',divisao6()),('b2_divisao10',divisao10())): i.save(OUTD+f'opcao_{n}.png')
    for n,f in (('ryujin_jakka_1_cajado',ryujin_jakka_a),('ryujin_jakka_2_mao',ryujin_jakka_b),('ryujin_jakka_3_abrindo',ryujin_jakka),('asauchi_1_katana',asauchi),('asauchi_2_bainha',asauchi_b),('asauchi_3_perto',asauchi_c)): f().img().save(OUTD+f'variacao_{n}.png')
    for n,f in (('s1a_distintivo_manga',shinigami_s1a),('s1b_distintivo_anime',shinigami_s1b),('s2a_caveira_na_chama',shinigami_s2a),('s2b_losango_gotei13',shinigami_s2b)): f().img().save(OUTD+f'opcao_shinigami_{n}.png')
    prancha().im.convert('RGB').save(OUTD+'prancha.jpg',quality=93,subsampling=0)
