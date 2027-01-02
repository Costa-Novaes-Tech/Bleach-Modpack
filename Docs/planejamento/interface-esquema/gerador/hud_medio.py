"""HUD at a middle size, and three ways to show the life of the enemy. 420x264 GUI points drawn at 7 px each (2940x1848, a Retina
screen) and saved at half size. FUNDO = folder with the clean captures of the client."""
import hud_compacto as K
from hud_compacto import *
U=7; K.U=U; K.W_,K.H_=W_,H_=2940,1848
def panel_full(life,rei,sta,tr):
    h=C(size=(520,140)); h.im=Image.new('RGBA',(520,140)); keep=C.text; C.text=lambda *_,**__:0
    try: bars(h,life,rei,sta,tr)
    finally: C.text=keep
    return h.im.crop((16,12,496,130))
def status(s,life,rei,sta,tr,x=14,y=16,k=2.5):
    s.art(panel_full(life,rei,sta,tr),x,y,k)
    for v,cx,cy in ((life,432,38),(rei,439,67),(sta,435,96)): s.t(f'{round(v*100)}%',x+cx*k-3,y+cy*k-13,k=4,al='c')
def mission(s,title,obj,dist,deg,new=False,y=380):
    a,b=6,5; tw=lambda t,k:sum(GLW(q) for q in t)*k
    line=obj+('   '+dist if dist and not new else ''); w=int(max(tw(title,a) if new else 0,tw(line,b)))+(250 if dist and new else 190 if dist else 130); h=214 if new else 106; x=W_-w
    fade(s,x,y,w,h,200); s.fill(W_-14,y,14,h,'#E8C547'); r=W_-((196 if new else 140) if dist else 46)
    if new: s.t(title,r,y+28,'#FFE48A',a,al='r'); s.t(obj,r,y+98,'#FFFFFF',b,al='r'); s.t(dist,r,y+152,'#E8C547',b,al='r')
    else: s.t(line,r,y+36,'#FFFFFF',b,al='r')
    if dist: needle(s,W_-(104 if new else 76),y+h//2-2,deg,7 if new else 5)
def GLW(q):
    import kit; return kit.GL.get(q,kit.GL['?'])[2]
class S2(S):
    def __init__(s,n): s.im=Image.open(BG+'/'+n+'.png').convert('RGB').resize((W_,H_),0).convert('RGBA')
def slant(s,x,y,w,h,v,k=5,lag=0,cut=True,col=('#FF5A5A','#E0142C','#8E0A20')):
    """our bar: leaning ends, dark frame, white line, red in slices; lag = what the last blow took"""
    n=h//k; lean=lambda j:(n-1-j)
    for j in range(-2,n+2): L=lean(j)*k; s.fill(x+L-2*k,y+j*k,w+4*k,k,'#050914')
    for j in range(-1,n+1): L=lean(j)*k; s.fill(x+L-k,y+j*k,w+2*k,k,'#F4F7FF')
    for j in range(n):
        L=lean(j)*k; s.fill(x+L,y+j*k,w,k,'#141A2C'); f=round(w*v/k)*k; g=round(w*(v+lag)/k)*k
        s.fill(x+L,y+j*k,g,k,'#FFE8C0'); s.fill(x+L,y+j*k,f,k,col[0] if j==0 else col[1] if j<n*.65 else col[2])
        if cut:
            for i in range(1,8): s.fill(x+L+round(w*i/8/k)*k,y+j*k,k,k,'#050914')
def over(s,cx,y,name,v,lag=0,w=330,big=False):
    """A: over the head"""
    k=6 if big else 5; h=k*(6 if big else 5)
    if big: q=int(sum(GLW(c) for c in name)*k/2)+24; s.fill(cx-q,y-7*k-k*4-14,q*2,7*k+k*4+8,'#0A0C1A',215)   # stuck to the top, over the body
    s.t(name,cx,y-7*k-k*4,'#FFFFFF',k,al='c'); slant(s,cx-w//2,y,w,h,v,k,lag)
def corner(s,name,v,lag=0):
    """B: one panel for who you are fighting, mirrored from ours, top right"""
    w=900; x=W_-w-90; y=92; s.t(name,W_-40,y-56,'#FFFFFF',6,al='r'); slant(s,x,y,w,42,v,6,lag)
def around(s,cx,cy,v,lag=0):
    """C: an arc beside the crosshair"""
    R=150; k=7
    for a in np.arange(-52,52,1.2):
        t=(52-a)/104; q=math.radians(a)
        for r in range(5):
            X=cx+math.cos(q)*(R+r*k); Y=cy+math.sin(q)*(R+r*k); s.fill(round(X/k)*k,round(Y/k)*k,k,k,'#050914' if r in(0,4) else ('#E0142C' if t<v else '#FFE8C0' if t<v+lag else '#1A2136'))
def shot(s,n): i=s.im.convert('RGB').resize((1470,924),Image.LANCZOS); i.save(OUT+n+'.jpg',quality=93,subsampling=0); print(n,os.path.getsize(OUT+n+'.jpg')//1000,'KB')
def fight(n):
    s=S2(n); cross(s); return s
def finish(s,n): combatbar(s,6); status(s,.86,.91,.64,1); mission(s,'','Hollows atraídos 1/3','',0); shot(s,n)
if __name__=='__main__':
    s=S2('fisher'); cross(s); hotbar(s); status(s,1,1,.82,0); mission(s,'Um Hollow por perto','Derrote o primeiro Hollow','Hollow, 23 m',38,True); shot(s,'hud-medio-1-explorando')
    s=fight('hollow'); over(s,1464,330,'Hollow',.62,.14); over(s,915,452,'Hollow',.9,0,240); finish(s,'vida-a-sobre-a-cabeca')
    s=fight('menos'); over(s,1464,96,'Menos Grande',.71,.06,460,True); finish(s,'vida-a-inimigo-gigante')
    s=fight('hollow'); corner(s,'Hollow',.62,.14); finish(s,'vida-b-painel')
    s=fight('hollow'); around(s,1470,924,.62,.14); finish(s,'vida-c-mira')
