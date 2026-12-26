"""First-Zanpakuto carousel and pact warning, 1260x792. Usage: python3 carrossel.py"""
from cartas import *
S=1.342
def fundo(n,dim=.5,blur=7):
    m=mundo(n); r=max(1260/m.width,792/m.height); m=m.resize((math.ceil(m.width*r),math.ceil(m.height*r)),Image.LANCZOS); m=m.crop(((m.width-1260)//2,(m.height-792)//3,(m.width-1260)//2+1260,(m.height-792)//3+792)).filter(ImageFilter.GaussianBlur(blur)); m=Image.blend(m,Image.new('RGB',m.size,(3,7,20)),dim).convert('RGBA')
    v=np.zeros((792,1260,4),np.uint8); v[...,:3]=(2,5,16); yy=np.linspace(0,1,792)[:,None]; xx=np.linspace(-1,1,1260)[None]; v[...,3]=(np.clip((yy-.72)/.2,0,1)*190+np.clip((.2-yy)/.2,0,1)*120+np.abs(xx)**3*110).clip(0,225); m.alpha_composite(Image.fromarray(v,'RGBA')); return m
def poe(o,c,cx,cy,dim=0.,brilho=None):
    x,y=round(cx-c.width/2),round(cy-c.height/2)
    if brilho: g=Image.new('RGBA',o.size); g.paste(Image.new('RGBA',c.size,rgba(brilho)),(x,y),c.split()[3]); g=g.filter(ImageFilter.GaussianBlur(20)); o.alpha_composite(g)
    if dim: q=np.array(c).astype(float); q[...,:3]=q[...,:3]*(1-dim)+np.array([3,7,20])*dim; c=Image.fromarray(q.astype(np.uint8),'RGBA')
    o.alpha_composite(c,(x,y)) if x>=0 and y>=0 and x+c.width<=o.width else o.paste(c,(x,y),c)
def carrossel(n,lista=ORD,desl=0.,titulo=True):
    "desl: transition, -1..1 of one step"
    i0=lista.index(n); N=len(lista); o=fundo(n); P=[(630,486,352),(326,372,352),(98,276,352)]
    def pos(k):
        a=abs(k); q=min(a,2.6); j=int(q); f=q-j; g=lambda t:[(630,486),(319,372),(92,276),(-90,220)][min(t,3)]; u,v=g(j),g(j+1); x=u[0]+(v[0]-u[0])*f; h=u[1]+(v[1]-u[1])*f; return (x if k<=0 else 1260-x),round(h)
    # each card is drawn ONCE, at its wrapped distance from the centre: with five cards in the list none can show up twice.
    # The one that changes side fades out at the edge and fades in on the other side.
    V=[]
    for q,m in enumerate(lista): k=q-i0+desl; k=(k+N/2)%N-N/2; (abs(k)<2.5) and V.append((k,m))
    for k,m in sorted(V,key=lambda t:-abs(t[0])):
        x,h=pos(k); c=carta(m,486).resize((round(h*.68),h),Image.LANCZOS) if h!=486 else carta(m).copy(); al=min(1,(2.5-abs(k))/.5)
        if al<1: c.putalpha(c.split()[3].point(lambda v:int(v*al)))
        poe(o,c,x,372,min(.62,.30*abs(k)),Z[m][2] if abs(k)<.5 else None)
    c=C.T(o)
    if titulo: c.put(Image.open(AQUI+'/titulos-2/zanpakuto_pt_br.png'),220,-22)
    on=n in PRONTAS; cor,lig=Z[n][2:4]
    c.arrow(292,228,40,-1,True) if 0 else None
    for x,d in ((318,-1),(602,1)) if not desl else (): c.arrow(x-(14 if d<0 else 14),232,40,d,True)
    # position: one mark per card, bright for the available ones, a window of 17
    J=min(N,17); a=460-J*7
    for q in range(J): m=lista[(i0-J//2+q)%N if N>J else q]; f=m==n; z=Z[m][2]; w=10 if f else 6; X_=a+q*14+7; c.rect(X_-w/2-1,431-w/2,w+2,w+2,'#02040E',230); c.rect(X_-w/2,432-w/2,w,w,z if (m in PRONTAS or f) else mx('#0A1638',z,.45),255)
    c.text(f'{i0+1} de {N}',a+J*14+14,428,'#A9B8CC',C.BODY,sh=True)
    if on: c.row('Escolher',350,446,220,40,2,C.LINE)
    else: c.btn('Em breve',350,447,220,38,3,C.LINE)
    c.text('Setas ou roda: girar     Enter: escolher     Esc: voltar' if on else 'Setas ou roda: girar     Esc: voltar',460,500,'#A9B8CC',C.BODY,'c',True); return c
def aviso(n):
    c=carrossel(n); o=c.im; o.alpha_composite(Image.new('RGBA',o.size,(2,5,16,176))); nm,_,cor,lig,_,_=Z[n]
    k=carta(n); poe(o,k,248,372,0,cor); c=C.T(o); x,y,w,h=316,78,560,340
    c.put(C.nine('ui/window_fill.png',w-26,h-26,(60,40,60,40)),x+13,y+13,a=.97); c.put(C.nine('ui/window_frame.png',w,h,(200,60,190,60)),x,y)
    t=nome('Selar o pacto',46,560); c.im.alpha_composite(t,(round(12+(x+w/2)*S-t.width/2),round(42+(y+36)*S))); T_=lambda s,yy,col,kk=C.LINE:c.text(s,x+40,yy,col,kk,sh=True,maxw=w-76)
    T_(f'{nm} ouviu o seu chamado.',y+96,lig); yy=y+132
    for a,b in ((f'Sua Maestria com {nm}','começa do zero.'),('O que você treinou na Asauchi','fica na Asauchi.'),('Trocar será possível mais tarde,','por um caminho próprio.')):
        c.rect(x+40,yy+3,5,26,RED_); c.text(a,x+56,yy,'#F2F6FF',C.LINE,sh=True,maxw=w-96); c.text(b,x+56,yy+19,'#F2F6FF',C.LINE,sh=True,maxw=w-96); yy+=46
    c.btn('Voltar',x+40,y+h-62,200,38,0,C.LINE); c.row('Selar o pacto',x+w-280,y+h-64,240,42,2,C.LINE); return c
RED_='#F80030'
def grava(c,n): c.im.convert('RGB').save(f'{AQUI}/{n}.jpg',quality=93,subsampling=0); print(n,c.log or '')
def cinco():
    F=C.FT; o=Image.new('RGB',(5*350+30,600),'#0B1020'); d=ImageDraw.Draw(o); d.text((20,20),'As cinco cartas: duas liberadas e três em breve',font=F(34,True),fill='#F4D35E')
    for i,n in enumerate(ORD): c=carta(n); o.paste(c,(25+i*350,86),c)
    o.save(AQUI+'/cartas-cinco.jpg',quality=93)
def fundos():
    "blurred backdrop of each world, 80x50, to be stretched over the screen with linear filtering"
    os.makedirs(AQUI+'/pecas/fundos',exist_ok=True); [fundo(n).convert('RGB').resize((80,50),Image.BOX).save(f'{AQUI}/pecas/fundos/{n}.png') for n in ORD]
if __name__=='__main__':
    grava(carrossel('benihime'),'carrossel-1-benihime'); grava(carrossel('senbonzakura'),'carrossel-2-senbonzakura'); grava(carrossel('hyorinmaru'),'carrossel-3-em-breve'); grava(carrossel('senbonzakura',desl=-.45),'carrossel-5-girando'); grava(aviso('senbonzakura'),'carrossel-6-aviso'); cinco(); fundos()
