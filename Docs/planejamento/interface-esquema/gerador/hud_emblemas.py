"""Emblems of the status orb: one per Zanpakuto and form, plus the Quincy. All drawn here, from scratch, with numbers.
Run:  python3 hud_emblemas.py            writes emblema_*.png, opcao_b_*.png, coroa_bankai.png, anel_bankai.png and prancha.jpg in SAIDA (default: this folder)."""
import math,os,sys
import numpy as np
from PIL import Image,ImageDraw
N=38; Q=10
HERE=os.path.dirname(os.path.abspath(__file__))+'/'; OUTD=os.environ.get('SAIDA',HERE).rstrip('/')+'/'
def hx(c): c=c.lstrip('#'); return tuple(int(c[i:i+2],16) for i in(0,2,4))
# ---------- masks: shapes are drawn 10x larger and reduced by majority, so every edge is a hard pixel ----------
def M(*sh,n=N,m=None):
    """('p',points) ('e',cx,cy,rx,ry) ('l',points,width); a leading '-' subtracts. 0..n in pixels, (0,0) = top left corner."""
    i=Image.new('L',(m*Q if m else n*Q,n*Q)); d=ImageDraw.Draw(i)
    for s in sh:
        k=s[0]; f=0 if k[0]=='-' else 255; k=k.strip('-')
        if k=='p': d.polygon([(x*Q,y*Q) for x,y in s[1]],fill=f)
        elif k=='e': _,x,y,a,b=s; d.ellipse(((x-a)*Q,(y-b)*Q,(x+a)*Q,(y+b)*Q),fill=f)
        else:
            P=[(x*Q,y*Q) for x,y in s[1]]; w=s[2]*Q; d.line(P,fill=f,width=round(w),joint='curve')
            for x,y in P: d.ellipse((x-w/2,y-w/2,x+w/2,y+w/2),fill=f)
    a=np.array(i).reshape(i.height//Q,Q,i.width//Q,Q).mean((1,3)); return a>127
def curve(P,closed=True,k=6):
    """Catmull-Rom through the points"""
    n=len(P); o=[]
    for i in range(n if closed else n-1):
        g=lambda j: P[j%n] if closed else P[max(0,min(n-1,j))]
        a,b,c,d=(np.array(g(i+j),float) for j in(-1,0,1,2))
        for t in np.linspace(0,1,k,endpoint=False): o.append(tuple(.5*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3)))
    return o if closed else o+[tuple(P[-1])]
def at(P,x,y,deg=0,s=1.):
    c,q=math.cos(math.radians(deg)),math.sin(math.radians(deg)); return [(x+s*(u*c-v*q),y+s*(u*q+v*c)) for u,v in P]
def mir(P,cx=N/2): return [(2*cx-x,y) for x,y in P]
def sh(m,dx,dy):
    o=np.zeros_like(m); h,w=m.shape; o[max(0,dy):h+min(0,dy),max(0,dx):w+min(0,dx)]=m[max(0,-dy):h-max(0,dy),max(0,-dx):w-max(0,dx)]; return o
def grow(m): return m|sh(m,1,0)|sh(m,-1,0)|sh(m,0,1)|sh(m,0,-1)
class E:
    def __init__(s,ink,n=N): s.a=np.zeros((n,n,4),np.uint8); s.ink=ink
    def on(s,m,c): s.a[m]=(*hx(c),255); return s
    def part(s,m,base,light=None,dark=None,ink=None):
        """outline of 1 px, flat tone, light on the edges that face the top left, shade on the opposite ones"""
        s.on(grow(m)&~m,ink or s.ink); s.on(m,base)
        if dark: s.on(m&~(sh(m,-1,0)&sh(m,0,-1)),dark)
        if light: s.on(m&~(sh(m,1,0)&sh(m,0,1)),light)
        return m
    def px(s,c,*P):
        for x,y in P: s.a[y,x]=(*hx(c),255)
    def img(s): return Image.fromarray(s.a,'RGBA')
# ---------- the emblems ----------
C=19.
def petal(k,s=1.): return at(curve([(1.5,0),(5,-3.4),(10,-5.6),(14.4,-5),(17.6,-2.4),(14.2,0),(17.6,2.4),(14.4,5),(10,5.6),(5,3.4)]),C,C+.6,-90+72*k,s)
def sakura(e,x=C,y=C+.6,s=1.,core=True):
    ms=[M(('p',[(x+(u-C),y+(v-C-.6)) for u,v in petal(k,s)])) for k in range(5)]
    for m in ms: e.on(grow(m)&~m,e.ink)
    for k,m in enumerate(ms):
        e.on(m,'#FF9CC8'); a=math.radians(-90+72*k); inner=M(('e',x+math.cos(a)*4*s,y+math.sin(a)*4*s,5.4*s,5.4*s)); e.on(m&inner,'#F0589E')
        e.on(m&~(sh(m,-1,0)&sh(m,0,-1)),'#E0609E'); e.on(m&~(sh(m,1,0)&sh(m,0,1)),'#FFE3F0')
    seams=[M(('l',[(x+math.cos(math.radians(-54+72*k))*2.5*s,y+math.sin(math.radians(-54+72*k))*2.5*s),(x+math.cos(math.radians(-54+72*k))*9*s,y+math.sin(math.radians(-54+72*k))*9*s)],1.05)) for k in range(5)]
    for q in seams: e.on(q,e.ink)
    if core:
        for k in range(5):
            a=math.radians(-90+72*k); e.on(M(('l',[(x,y),(x+math.cos(a)*6.4*s,y+math.sin(a)*6.4*s)],1.1)),'#FFF3C4')
        e.on(M(('e',x,y,2.6*s,2.6*s)),'#B0246A'); e.on(M(('e',x,y,1.3*s,1.3*s)),'#FFE27A')
def senbonzakura_shikai():
    e=E('#3A0A26'); sakura(e); return e
def blade(x0,y0,deg,L,w=3.4,cur=1.6):
    """katana seen from the side: straight back, curved edge, slanted tip"""
    return at([(0,-w/2),(L*.55,-w/2-cur*.35),(L,-w/2+cur*.2),(L-w*1.1,w/2-.1),(L*.5,w/2-cur*.3),(0,w/2)],x0,y0,deg)
def senbonzakura_bankai():
    """the giant swords of chapter 142 rise behind the flower of the Shikai"""
    e=E('#2A0A2E'); x,y=C,25.6
    for d,L in ((-162,17),(-18,17),(-138,20.4),(-42,20.4),(-114,23),(-66,23),(-90,25)):
        f=1 if d>-90 else -1; m=M(('p',at([(3,-2),(L-4*(f<0),-2),(L-4*(f>0),2),(3,2)],x,y,d))); e.part(m,'#F2F5FD'); e.on(m&M(('p',at([(0,.2),(30,.2),(30,3),(0,3)],x,y,d))),'#8A93BC')
    sakura(e,x,y,.62); return e
def senbonzakura_bankai_b():
    """second option: the same flower, grown out of swords: five blades come out between the petals"""
    e=E('#2A0A2E')
    for k in range(5):
        d=-54+72*k; x,y=C,C+.4
        m=M(('p',at([(2,-2.3),(13.4,-2.3),(18.8,2.3),(2,2.3)],x,y,d))); e.part(m,'#EEF2FC'); e.on(m&M(('p',at([(0,-3),(20,-3),(20,-.3),(0,-.3)],x,y,d))),'#8E97BC')
    sakura(e,C,C+.4,.62); return e
def cord_bow(e,x,y,s=1.,red=('#E3203F','#FF8093','#8E0C26')):
    for f in (0,1):
        P=curve([(x+1,y),(x+4*s,y-4.6*s),(x+8.6*s,y-5.4*s),(x+10*s,y-1.8*s),(x+7*s,y+1.4*s),(x+3*s,y+1.6*s)]); P=mir(P,x) if f else P
        m=M(('p',P)); e.part(m,*red); h=M(('p',at([(3,-.2),(6.6,-2.9),(7.6,-1.9),(5.4,.2)],x,y,0,s) if not f else mir(at([(3,-.2),(6.6,-2.9),(7.6,-1.9),(5.4,.2)],x,y,0,s),x))); e.on(h,red[2])
    e.part(M(('e',x,y,2.3*s,2.4*s)),*red)
def tassel(e,x,y,L,w=2.5,red=('#E3203F','#FF8093','#8E0C26')):
    m=M(('p',[(x-1.2,y),(x+1.2,y),(x+w,y+L),(x-w,y+L)])); e.part(m,*red); e.on(M(('l',[(x,y+3),(x,y+L-1)],1))&m,red[2]); e.on(M(('p',[(x-1.6,y),(x+1.6,y),(x+1.6,y+1.6),(x-1.6,y+1.6)])),'#F2C65A')
def benihime_shikai_b():
    """second option: the hilt nobody else has (chapter 65): long gold collar, crimson cord tied in a bow, bent end with a tassel"""
    e=E('#1E040C'); K=(17.4,14.4); t=lambda P: at(P,*K,42); R=('#F0284A','#FF9AAA','#A00E2C')
    h=M(('l',t([(0,0),(11.6,0)])+[(31,22.6)],5.2)); e.part(h,'#4A4358','#A79EC0','#2A2234')
    for u in (4.6,8.4,12): e.on(M(('p',t([(u-1.4,-1.4),(u+1.4,-1.4),(u+1.4,1.4),(u-1.4,1.4)]))),'#F4E9D2')
    tassel(e,32,24.4,8.6,2.8,R); e.part(M(('p',[(29,19.6),(33.6,19.6),(34.2,24.2),(29.6,25.4)])),'#E8B94A','#FFE9A0','#9A6A1C')
    b=M(('p',t([(-21,-3.5),(-7,-3.5),(-7,3.5),(-15.4,3.5)]))); e.part(b,'#E4EAF6','#FFFFFF'); e.on(b&M(('p',t([(-24,.6),(-6,.6),(-6,4),(-24,4)]))),'#8A93AE')
    c=M(('p',t([(-10.4,-4.2),(-.6,-3.2),(-.6,3.2),(-10.4,4.2),(-8.4,1.8),(-8.4,-1.8)]))); e.part(c,'#E8B94A','#FFE9A0','#9A6A1C'); e.on(M(('l',t([(-6.4,0),(-3,0)]),1.2)),'#7A4E10')
    for P in ([(15,19),(18.4,19),(22.4,30),(19,29.4),(17.6,32)],[(14,19),(16.4,21),(12.4,33.4),(10.6,30.6),(7.4,31.4)]): e.part(M(('p',P)),*R)
    for P,H in ((curve([(16,17.6),(10.4,13.4),(4,13.8),(1.8,18),(4.6,21.4),(11,21)],True,5),[(11,17),(6,15.8),(4.4,17.8),(6.4,19.2)]),(curve([(16.4,18),(9.6,19.8),(5,24.4),(6.6,28.6),(11.4,28.2),(15.6,23)],True,5),[(12.8,21.4),(8.4,24.6),(8.6,26.4),(11,25.8)])):
        e.part(M(('p',P)),*R); e.on(M(('p',H)),'#5C0618')
    e.part(M(('l',t([(1.6,-2.6),(1.6,3.4)]),3)),*R); return e
def benihime_shikai():
    """the striped hat of the owner, over the fair hair"""
    e=E('#1E040C')
    for f in (0,1):
        P=[(8,22),(6.4,30.6),(9.6,29),(9.8,34),(13.4,30.6),(14.6,34.4),(17,22)]; e.part(M(('p',mir(P) if f else P)),'#E9CF7E','#FFF0B4','#AE8A3C')
    e.part(M(('p',[(13,24),(25,24),(24.4,30.4),(19,35),(13.6,30.4)])),'#D9A98A','#D9A98A','#9A6A58'); e.on(M(('p',[(12.6,24),(25.4,24),(24.8,29.4),(13.2,29.4)])),'#1E040C')
    top=M(('p',[(8.6,18),(10,6.6),(12.6,4),(25.4,4),(28,6.6),(29.4,18)])); e.part(top,'#F4F1E6',None,'#B9B6A4')
    for x in (10.8,16.3,21.7,27.2): e.on(top&M(('l',[(19+(x-19)*.76,3),(x,19)],2.5)),'#4E7A5A')
    br=M(('p',curve([(8.6,17.4),(19,18.2),(29.4,17.4),(33,20),(35.4,25),(28,26.6),(19,27),(10,26.6),(2.6,25),(5,20)],True,4))); e.part(br,'#F4F1E6','#FFFFFF','#B9B6A4')
    for x,q in ((10.4,5.6),(16.1,14.4),(21.9,23.6),(27.6,32.4)): e.on(br&M(('l',[(x,17),(q,28)],2.8)),'#4E7A5A')
    return e
def benihime_bankai():
    """the princess: hair tied in loops like the bow of the Shikai, pale face, closed eyes, crimson robe"""
    e=E('#12040E'); H=('#3A2048','#7C55A0','#241030')
    robe=M(('p',curve([(2.6,31),(7,26),(13,24),(25,24),(31,26),(35.4,31),(29,35.4),(19,37),(9,35.4)],True,5))); e.part(robe,'#D21F3E','#FF7288','#860C26')
    for P in ([(11,28),(8.5,34)],[(27,28),(29.5,34)]): e.on(robe&M(('l',P,1.1)),'#860C26')
    fall=M(('p',curve([(8.4,16),(12,9),(19,7.4),(26,9),(29.6,16),(29,25),(30,32.6),(26,33.4),(24,26),(14,26),(12,33.4),(8,32.6),(9,25)],True,5))); e.part(fall,*H)
    for f in (0,1):
        g=lambda P:mir(P) if f else P
        m=M(('p',g(curve([(17,10),(12.6,7.6),(7,3.2),(2.8,5.6),(3,11),(8,13.4),(14,13)],True,5))),('-p',g(curve([(11.6,9.8),(7.4,6.8),(5.6,8),(7,10.6)],True,5)))); e.part(m,*H)
        m=M(('p',g(curve([(18.6,9.6),(14.4,6.6),(13,2.6),(16,1.2),(18.8,4)],True,5)))); e.part(m,*H)
    e.part(M(('e',19,8.6,2.5,2)),'#E3203F','#FF8093','#8E0C26')
    face=M(('p',curve([(13.2,17),(15.4,12.6),(19,11.4),(22.6,12.6),(24.8,17),(24,22.6),(19,28.2),(14,22.6)],True,6))); e.part(face,'#F6E3D6','#FFF6EE','#C9A79C')
    e.on(face&M(('p',[(19,10),(12,10),(12,18.5),(14.6,14.6)]),('p',[(19,10),(26,10),(26,18.5),(23.4,14.6)])),'#3A2048')
    for x in (15,16,17,21,22,23): e.a[19,x]=(*hx('#2A0C1C'),255)
    e.px('#2A0C1C',(14,18),(24,18)); e.px('#C9A79C',(19,21),(19,22)); e.px('#D21F3E',(18,24),(19,24),(20,24)); return e
def flame(): return curve([(19,1.2),(21.6,6.4),(27.4,9.6),(27.2,5.6),(32,12),(33.4,19.6),(36,17.6),(35,26),(29.4,33.4),(19,36.8),(8.6,33.4),(3,26),(2,17.6),(4.6,19.6),(6,12),(10.8,5.6),(10.6,9.6),(16.4,6.4)],True,4)
def katana(e,b,t=2.6,g=24.6,w=2.5):
    """upright sword: tip at the top, oval bronze guard and violet hilt (chapter 155)"""
    m=M(('p',[(C-w,g),(C-w,t+4.6),(C+w*.4,t),(C+w,t+2.6),(C+w,g)])); e.part(m,b[0],b[1],b[2])
    h=M(('p',[(C-2,g+1),(C+2,g+1),(C+2,36),(C-2,36)])); e.part(h,'#5B3A92','#8D68C8','#38205E')
    for y in (28,31,34): e.px('#F0CE6A',(18,y),(19,y),(19,y-1),(18,y+1)) if y<34 else None
    e.part(M(('e',C,g+.6,6.2,2.2)),'#C89A3A','#F7DC8C','#7E5A18'); return m
def ryujin_jakka_shikai():
    """the sword inside its own fire"""
    e=E('#3A0E06'); f=M(('p',flame())); e.part(f,'#E8401A','#FF8A3A','#A82410')
    i=M(('p',at(flame(),C*(1-.74),C*(1-.74)+4.0,0,.74))); e.on(i&f,'#FF9A24'); i=M(('p',at(flame(),C*(1-.5),C*(1-.5)+6.4,0,.5))); e.on(i&f,'#FFDE66')
    katana(e,('#FFF6D8','#FFFFFF','#FFC24A')); return e
def ryujin_jakka_bankai():
    """the fire is gone: a burnt blade in front of the sun, embers on the edge"""
    e=E('#1C0C08'); y0=18.; ray=[('p',at([(9,-2.9),(18.6 if k%2 else 15.6,0),(9,2.9)],C,y0,k*22.5)) for k in range(16)]
    r=M(*ray,('e',C,y0,11.6,11.6)); e.part(r,'#F4682A','#FF9A3E','#B93A12'); e.on(M(('e',C,y0,11.4,11.4)),'#FFC64A'); e.on(M(('e',C,y0,9.2,9.2)),'#FFF1BE')
    m=katana(e,('#3A2622','#6A4A40','#1E1210'),.6,27,3.3); e.on(m&~sh(m,1,0),'#FF5A1E')
    for x,y in ((22,8),(22,14),(22,15),(21,15),(22,22),(16,12),(15,12),(16,18),(15,18)): e.a[y,x]=(*hx('#1C0C08'),255)
    for y in (9,14,21,24): e.a[y,15]=(*hx('#FFE9A0'),255)
    e.px('#FF5A1E',(17,9),(18,10),(18,11),(19,12),(20,18),(19,19),(19,20),(18,21),(17,15)); e.px('#FFB04A',(18,11),(19,19)); return e
def hyorinmaru_shikai():
    """ice crystal of six arms around the four pointed star of the guard"""
    e=E('#08203E'); arms=[]
    for k in range(6):
        d=-90+60*k; A=at([(1,-1.5),(11.6,-1.5),(12.6,-3),(17.6,0),(12.6,3),(11.6,1.5),(1,1.5)],C,C,d); B=[at([(6.4,-.2),(10.8,-5.6),(13.0,-5.0),(9.4,.2)],C,C,d),at([(6.4,.2),(10.8,5.6),(13.0,5.0),(9.4,-.2)],C,C,d)]; arms.append((d,A,B))
    m=np.zeros((N,N),bool)
    for d,A,B in arms: m|=M(('p',A),('p',B[0]),('p',B[1]))
    e.part(m,'#8FDCFF')
    for d,A,B in arms:
        side=M(('p',at([(0,0),(18,0),(18,7),(0,7)],C,C,d))); e.on(m&side&M(('p',A),('p',B[1])),'#4FA8E8' if d in(-90,-30,30) else '#6CC4F6')
        e.on(m&M(('l',at([(4,-.4),(15,-.4)],C,C,d),.9)),'#FFFFFF')
    st=M(('p',[(C+(6.4 if i%2==0 else 2.2)*math.cos(math.radians(45*i-90)),C+(6.4 if i%2==0 else 2.2)*math.sin(math.radians(45*i-90))) for i in range(8)])); e.part(st,'#D9A93E','#FFE9A0','#8E6418'); e.px('#FFFFFF',(18,18)); return e
def hyorinmaru_bankai():
    """the ice dragon: facing the bars, mane of shards swept back, red eye"""
    e=E('#08203E'); s_=lambda P: M(('p',P))
    neck=s_([(9,18),(18,14),(23,22),(20,28),(25,36.4),(17,37),(11,33),(8,26)]); e.part(neck,'#4E9FD4',None,'#2C6CA8')
    for y in (27,30,33): e.on(neck&M(('l',[(16.6,y),(22.6,y+1.8)],1.1)),'#A6DDF4')
    for P in ([(15,27),(6.4,34.4),(17,33)],[(14,21),(.8,27.6),(14,28)],[(15,16),(.2,17.6),(13,23)],[(17,12),(1.8,7),(13,18)]):
        m=s_(P); e.part(m,'#7CCBEE','#E4FAFF','#3E8CC8')
    e.part(s_([(20,12),(6.6,.8),(24,8)]),'#EAFBFF','#FFFFFF','#8CC8E4'); e.part(s_([(23,10.4),(16.4,1),(26.6,8.6)]),'#EAFBFF','#FFFFFF','#8CC8E4')
    jaw=s_([(17,22),(24,24.4),(33.4,27.6),(29.4,30.8),(22,30.4),(15,27)]); e.part(jaw,'#7CCBEE','#D8F6FF','#3E8CC8')
    head=s_([(12.6,16),(17.4,11),(23.6,9),(27.4,11.4),(32,15.4),(36,16.6),(36.8,20),(34.6,23),(28,22.6),(23,24.4),(18,25.6),(20,20.6)]); e.part(head,'#A6E8F8','#F6FFFF','#58A8D6')
    e.on(head&s_([(13,17),(22,18.6),(29,18.4),(37,20.4),(34.6,24),(17,27)]),'#6CBCE4')
    for x,L in ((24.8,3),(28.4,3.2),(32.2,3.8)): e.on(s_([(x-1.3,22.4),(x+1.5,22.4),(x+.4,22.4+L)]),'#FFFFFF')
    e.on(s_([(27,27.2),(29.4,28),(28.4,24.6)]),'#FFFFFF')
    e.on(s_([(20.4,12.6),(28,16),(26.4,18),(21.6,16.6)]),'#08203E'); e.px('#FF2E63',(22,14),(23,14),(23,15),(24,15),(25,15),(25,16),(24,16)); e.px('#FFD0DC',(23,14),(24,15)); e.px('#08203E',(34,18)); return e
def cleaver(x,y,deg,L=26.,W=12.6,grip=9.5,tip=-.6,shaft=None,tas=(2.6,1.),tl=9.5,flip=1):
    """the great cleaver, u from the tip to the grip and v from the back to the edge: wide plate, thick straight back, bright edge on the belly,
    gold collar, green tassel. shaft = (points, width) in the same frame, instead of the grip in line"""
    e=E('#140C06'); t=lambda P: at([(u,v*flip) for u,v in P],x,y,deg); wrap=('#E6D9BC','#FFFBEA','#A08C64')
    S,w=shaft or ([(L+2,2.9),(L+4+grip,2.9)],4.2); g=M(('l',t(S),w)); e.part(g,*wrap); (a,b),(c,d)=S; n=math.hypot(c-a,d-b); q=math.degrees(math.atan2(d-b,c-a))
    for k in range(1,int(n//3)+1): e.on(g&M(('l',t(at([(k*3-1,-3),(k*3+.6,3)],a,b,q)),1)),wrap[2])
    belly=curve([(L+1,W-.6),(L*.72,W),(L*.42,W*.93),(L*.17,W*.62),(0,tip)],False,8)
    bl=M(('p',t([(L*.27,.9),(L*.6,.2),(L+1,0)]+belly))); e.part(bl,'#3E3C4C'); e.on(bl&~M(('p',t([(-9,1.5),(L+9,1.3),(L+9,30),(-9,30)]))),'#7C7A94')
    ed=bl&~M(('p',t([(L*.2,-4),(L+2,-4),(L+2,W*.66),(L*.72,W*.68),(L*.45,W*.56),(L*.27,W*.3)]))); e.on(ed,'#E8ECF4'); e.on(ed&sh(~ed&bl,-1,1),'#A6AEC4'); e.on(ed&~sh(bl,1,0),'#FFFFFF')
    c=M(('p',t([(L-.6,-1.4),(L+4.4,-1),(L+4.6,W*.62),(L+5,W+.8),(L-.4,W+1.2),(L+.8,W*.62)]))); e.part(c,'#E9BE4A','#FFF0AA','#98701E'); e.on(M(('l',t([(L+2.2,1.6),(L+2.3,W*.62)]),1.2)),'#98701E')
    X,Y=t([(L+tas[0],tas[1])])[0]; T=M(('p',[(X-1.4,Y),(X+1.4,Y),(X+3,Y+tl*.55),(X+2.8,Y+tl),(X+1.3,Y+tl-1.6),(X+.1,Y+tl+.8),(X-1.3,Y+tl-1.6),(X-2.8,Y+tl-.4),(X-3,Y+tl*.5)])); e.part(T,'#3F8A56','#84CC8E','#1E4E30'); e.on(T&M(('l',[(X,Y+2.4),(X,Y+tl-1.4)],1)),'#1E4E30'); return e
NOZ=dict(v1=lambda:cleaver(3,27.6,-28,27,13.6,shaft=([(29,-1.6),(3,-8.2)],3),tl=8.6,flip=-1),v2=lambda:cleaver(35.6,5.6,135,24.6,14.2,11.6,tas=(3.2,.4),tl=8.6),v3=lambda:cleaver(6.4,3.6,46,22,15,9.6,tas=(2.4,13.8),tl=5.6))
def nozarashi_shikai():
    """the cleaver: blade of chapter 577, grip in line with the back as in chapter 669"""
    return NOZ['v2']()
def nozarashi_bankai():
    """the oni: red skin, two crests, black marks, white eyes, the grin"""
    e=E('#160308')
    g=lambda P,f:mir(P) if f else P
    hair=M(('p',[(4,25),(2.4,15),(5.4,16.4),(4.4,7),(9,10),(13,3.4),(16,7),(19,1.8),(22,7),(25,3.4),(29,10),(33.6,7),(32.6,16.4),(35.6,15),(34,25),(30,31),(8,31)])); e.part(hair,'#4B2A6E','#A46CE0','#2C1444')
    for f in (0,1): e.part(M(('p',g([(8.4,17),(4.4,13.4),(5.4,20),(8.6,24)],f))),'#C23A3A','#F08A70','#7E1826')
    face=M(('p',[(8.2,12),(7.6,.8),(13.4,8.6),(16.6,7.4),(21.4,7.4),(24.6,8.6),(30.4,.8),(29.8,12),(30.4,19),(28.8,28),(24.4,34.4),(19,36.4),(13.6,34.4),(9.2,28),(7.6,19)])); e.part(face,'#D8453C','#FF9A7C','#8E1C2A')
    for f in (0,1):
        e.on(face&M(('p',g([(9,11),(12.6,13.4),(15.4,17.6),(11,16.8),(8.6,21)],f)),('p',g([(9.4,20.6),(13.4,20.8),(12,25)],f)),('p',g([(16.6,7),(19.2,7),(19.2,14.6)],f))),'#160308')
        e.on(M(('p',g([(10.6,17.0),(16.8,20.2),(12.2,19.8)],f))),'#FFFFFF')
    e.on(M(('p',[(17.4,18),(20.6,18),(21.8,23.4),(16.2,23.4)])),'#B02C32'); e.on(M(('l',[(18.4,17),(18.4,22)],1)),'#FF9A7C')
    mo=M(('p',curve([(10,24.4),(14,26.2),(19,26.6),(24,26.2),(28,24.4),(26.4,30),(22.6,33),(15.4,33),(11.6,30)],True,4))); e.on(grow(mo),'#160308'); e.on(mo,'#FFF8EA'); e.on(mo&M(('l',[(11,28.6),(15,29.9),(23,29.9),(27,28.6)],1)),'#160308')
    for x in (13,16,19,22,25): e.on(mo&M(('l',[(x-.0,24),(19+(x-19)*.86,33)],.9)),'#8C7468')
    return e
def quincy():
    """five armed cross with its ring (chapter 242) between the wings of light of the Vollstandig"""
    e=E('#0A1450')
    for f in (0,1):
        w=[(18,28),(9.4,32.6),(10,29.4),(4.4,29.4),(6,25.4),(1,23.4),(3.4,20),(.4,14.6),(4,13.4),(3,4.6),(10.4,8.4),(18,16)]
        m=M(('p',mir(w) if f else w)); e.part(m,'#5AA6FF','#C4F0FF','#2E62DC')
        for a in ([(14,18),(5.6,9)],[(14,20.6),(3.6,17)],[(14,23),(5,23.6)],[(14,25.6),(9,28.4)]): e.on(m&M(('l',mir(a) if f else a,1.2)),'#C4F0FF')
    arm=[('p',at([(0,-1.6),(11.6,-1.5),(12.6,-3),(17,0),(12.6,3),(11.6,1.5),(0,1.6)],C,C+.6,-90+72*k)) for k in range(5)]
    ring=M(('e',C,C+.6,8.4,8.4),('-e',C,C+.6,6.2,6.2)); m=M(*arm); e.part(ring,'#DCE6FA','#FFFFFF','#8FA6DC'); e.part(m,'#FFFFFF',None,'#A9BCE6'); e.part(M(('e',C,C+.6,2.1,2.1)),'#4CC8FF','#FFFFFF','#2A6AE0'); return e
E_=dict(senbonzakura_shikai=senbonzakura_shikai,senbonzakura_bankai=senbonzakura_bankai,benihime_shikai=benihime_shikai,benihime_bankai=benihime_bankai,ryujin_jakka_shikai=ryujin_jakka_shikai,ryujin_jakka_bankai=ryujin_jakka_bankai,
 hyorinmaru_shikai=hyorinmaru_shikai,hyorinmaru_bankai=hyorinmaru_bankai,nozarashi_shikai=nozarashi_shikai,nozarashi_bankai=nozarashi_bankai,quincy=quincy)
ALT=dict(senbonzakura_bankai=senbonzakura_bankai_b,benihime_shikai=benihime_shikai_b)
# colour of ring and flames, second colour (crown and inner ring, release only)
COR=dict(senbonzakura_shikai=('#FF6FB0',None),senbonzakura_bankai=('#FFC2E4','#C93AA6'),benihime_shikai=('#E0183C',None),benihime_bankai=('#B4124A','#6B3FA8'),ryujin_jakka_shikai=('#FF7A1E',None),ryujin_jakka_bankai=('#FFE7A8','#F2541B'),
 hyorinmaru_shikai=('#45B4FF',None),hyorinmaru_bankai=('#A6F2F0','#2C86D8'),nozarashi_shikai=('#EFC21A',None),nozarashi_bankai=('#9A45E6','#E0304A'),quincy=('#3D5BFF','#7FE9FF'))

# ---------- the release of the orb ----------
def tongue(P,w0,k=10):
    """a flame of the crown: spine P, wide at the first point and thin at the last"""
    L=curve(P,False,k); n=len(L); return [('e',x,y,max(.55,w0*(1-(i/(n-1))**1.5)),max(.55,w0*(1-(i/(n-1))**1.5))) for i,(x,y) in enumerate(L)]
CROWN=[([(47,32),(43.6,22),(49,13),(45,3)],6.6),([(80,25),(84,17),(91.6,12.6),(90,3)],5.6),([(24,51),(17,41),(8.6,35),(8.6,22)],6)]
def coroa(solid):
    """grey layer of 112x118, tinted by the second colour: three flames in the gaps of the present ones, never over the panel (solid = its opaque pixels)"""
    a=np.zeros((118,112,4),np.uint8)
    for P,w in CROWN:
        m=M(*tongue(P,w),n=118,m=112); i=M(*tongue(P,w-2.6),n=118,m=112)&m; o=grow(m)
        for q,v in ((o,34),(m,214),(i,255)): a[q]=(v,v,v,255)
    a[solid]=0; return Image.fromarray(a,'RGBA')
def anel():
    """52x52: thin inner ring with four studs on the diagonals, tinted by the second colour"""
    Y,X=np.mgrid[0:52,0:52]; r=np.hypot(X-25.5,Y-26); a=np.zeros((52,52,4),np.uint8); a[(r>=21.9)&(r<23)]=(24,24,24,255); a[(r>=23)&(r<24.7)]=(255,255,255,255)
    for u in (-1,1):
        for v in (-1,1): d=abs(X-(25.5+u*16.4))+abs(Y-(26+v*16.4)); a[d<=3.4]=(24,24,24,255); a[d<=2.2]=(255,255,255,255)
    return Image.fromarray(a,'RGBA')
def fundo():
    """52x52 multiplier of the orb: dark core, bright edge, so any emblem stands out"""
    Y,X=np.mgrid[0:52,0:52]; r=np.hypot(X-25.5,Y-26); return np.clip(.34+(r/26)**3*.66,0,1)
def prancha():
    """sheet with the real textures of the panel; needs the generator folder of the repository (kit.py)"""
    sys.path[:0]=[HERE,os.environ.get('KIT','/home/user/Bleach-Modpack/Docs/planejamento/interface-esquema/gerador')]; os.environ.setdefault('SAIDA',OUTD)
    from kit import im,G,C as Cv
    from hud_circulo import mul
    H=G+'hud/'; panel=im(H+'status_panel.png'); rel=im(H+'status_release.png'); orbr=im(H+'status_orb_release.png'); glass=im(H+'status_orb_glass.png')
    crown=coroa(np.array(panel)[:118,:112,3]>0); ring=anel(); crown.save(OUTD+'coroa_bankai.png'); ring.save(OUTD+'anel_bankai.png')
    def orb(k,e=None,w=112,full=False):
        c1,c2=COR[k]; o=Image.new('RGBA',(480 if full else w,118)); o.alpha_composite(panel if full else panel.crop((0,0,w,118)))
        if c2: o.alpha_composite(mul(crown,c2))
        o.alpha_composite(mul(rel,c1)); d=np.array(mul(orbr,c1)).astype(float); d[...,:3]*=fundo()[...,None]; o.alpha_composite(Image.fromarray(d.astype(np.uint8),'RGBA'),(42,32))
        if c2: o.alpha_composite(mul(ring,c2),(42,32))
        else: o.alpha_composite(glass,(42,32))
        o.alpha_composite(e or E_[k]().img(),(49,39))
        return o
    NM=dict(senbonzakura='Senbonzakura',benihime='Benihime',ryujin_jakka='Ryūjin Jakka',hyorinmaru='Hyōrinmaru',nozarashi='Nozarashi')
    c=Cv(size=(1800,1810)); c.im=Image.new('RGBA',(1800,1810),(92,138,214,255)); T=lambda t,x,y,k=3,al='l':c.text(t,x,y,'#FFFFFF',k,al,u=1)
    def place(o,x,y,k): c.im.alpha_composite(o.resize((o.width*k,o.height*k),0),(x,y))
    for r,f in enumerate(('shikai','bankai')):
        T(f.capitalize(),20,12+r*436,4)
        for i,z in enumerate(NM): place(orb(z+'_'+f),14+i*358,52+r*436,3); T(NM[z],14+i*358+198,410+r*436,3,'c')
    T('Quincy, Vollständig',20,890,3); place(orb('quincy'),14,918,3)
    T('2ª opção: Senbonzakura, Bankai',395,890,2); place(orb('senbonzakura_bankai',ALT['senbonzakura_bankai']().img()),372,918,3)
    T('2ª opção: Benihime, Shikai',753,890,2); place(orb('benihime_shikai',ALT['benihime_shikai']().img()),730,918,3)
    # real size: 480 px of art = 0,43 of the width of the screen
    def real(o,k): return o.resize((round(o.width*k),round(o.height*k)),Image.LANCZOS)
    y=1290
    for t,k,step in (('Tamanho no jogo, tela 1920x1080',1.72,162),('Tela 1260x792',1.13,162),('Reduzido para 40%',.4,162)):
        T(t,20,y,3); y+=28
        for i,q in enumerate(E_): c.im.alpha_composite(real(orb(q,w=94),k),(14+i*step,y))
        y+=round(118*k)+20
    c.orb,c.real=orb,real; return c
if __name__=='__main__':
    for k,f in E_.items(): f().img().save(OUTD+('emblema_quincy.png' if k=='quincy' else f'emblema_{k}.png'))
    for k,f in ALT.items(): f().img().save(OUTD+f'opcao_b_{k}.png')
    prancha().im.convert('RGB').save(OUTD+'prancha.jpg',quality=93,subsampling=0)
