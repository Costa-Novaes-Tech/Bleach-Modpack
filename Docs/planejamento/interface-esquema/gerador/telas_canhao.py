"""Mock-ups of the cannon sphere tuning (Kuukaku, MAIN-SS-02) in the approved NPC talk screen. Needs ../telas_npc.py and ../fundo-rukia.png.
Usage: SAIDA=<dir> python3 telas_canhao.py"""
import os,sys,math,random
AQUI=os.path.dirname(os.path.abspath(__file__)); os.environ.setdefault('SAIDA',AQUI); sys.path.insert(0,os.path.dirname(AQUI))
import telas_npc as N
from telas_npc import *
from mc import png
def fundo():
    "The recorded courtyard with the skin this NPC has in the game today: she has no texture yet, so the renderer uses Steve."
    p=os.path.join(os.path.dirname(os.path.abspath(__file__)),'fundo-kukaku.png'); i=Image.open(RU).convert('RGB'); 
    for y in range(284,346): i.paste(i.getpixel((556,y)),(564,y,712,y+1))
    i.paste(i.crop((395,344,528,404)),(564,344)); s=png('entity/player/wide/steve.png')
    f=lambda x,y,w,h,X,Y,W_,H_,k:i.paste(Image.fromarray((np.array(s.crop((x,y,x+w,y+h)).convert('RGB').resize((W_,H_),0))*k).astype(np.uint8)),(X,Y))
    f(4,20,4,12,582,545,48,144,.86); f(20,52,4,12,630,545,49,144,.86); f(44,20,4,12,532,398,50,147,.88); f(36,52,4,12,679,398,50,147,.88); f(20,20,8,12,582,398,97,147,.9); f(8,8,8,8,577,297,107,107,.95); i.save(p); return p
VERDE,VERM,AZ='#5BE08A','#FF6B5E','#BFE0FF'
CENTRO=(84,76)
def raio(v,lo,hi):
    "The band always has the same place in the picture, whatever the numbers of the server are."
    R0,R1,R2,R3=26,40,51,70
    return R0+(R1-R0)*v/lo if v<lo else (R1+(R2-R1)*(v-lo)/max(1,hi-lo) if v<=hi else R2+7+(R3-R2-7)*(v-hi)/max(1,100-hi))
def garca():
    "Our own crane for the orb: two raised wings that close a circle, neck between them. Drawn large and cut down to 29x29."
    k=8; i=Image.new('L',(29*k,29*k)); d=ImageDraw.Draw(i); q=lambda *p:[(x*k,y*k) for x,y in p]
    def asa(a,b,c_):                                                                  # one wing: a crescent
        w=Image.new('L',i.size); e=ImageDraw.Draw(w); e.pieslice([v*k for v in a],*b,fill=255); e.ellipse([v*k for v in c_],fill=0); i.paste(255,(0,0),w)
    asa((0,0,28,28),(88,265),(5,-1.5,32,23.5)); asa((3,2,29,28),(-55,88),(-2,-1,24.2,23.8))
    for a in ((3,19),(6,23),(23,22),(19.5,25)): d.line(q((a[0],a[1]),(a[0]+(14-a[0])*.35,a[1]-3)),fill=0,width=k//2+3)   # feathers
    d.polygon(q((8,24),(14,20.5),(20,24.5),(14.5,28)),fill=255); d.line(q((14,23),(17.5,17),(16.5,11.5),(13,10)),fill=255,width=int(2.2*k),joint='curve'); d.polygon(q((14.5,8.6),(14.2,12),(7.5,14.2)),fill=255)
    m=i.resize((29,29),Image.LANCZOS).point(lambda v:255 if v>105 else 0); o=Image.new('RGBA',(29,29),rgba('#A3283A')); o.putalpha(m); return o
def quadro(v,lo,hi,pronto=False):
    "The dark picture of the parchment, 300x152 art pixels: orb, barrier, target ring, arrow and number."
    w,h=300,152; i=Image.new('RGBA',(w,h),rgba('#081229')); d=ImageDraw.Draw(i,'RGBA'); cx,cy=CENTRO; r=raio(v,lo,hi); fora=-1 if v<lo else (1 if v>hi else 0); rd=random.Random(4)
    for _ in range(26): x,y=rd.randrange(3,w-3),rd.randrange(3,h-3); d.point([(x,y)],fill=(90,130,190,150))
    if not pronto:                                                                   # target ring
        lay=Image.new('RGBA',(w,h)); q=ImageDraw.Draw(lay); q.ellipse([cx-51,cy-51,cx+51,cy+51],fill=(70,210,120,95)); q.ellipse([cx-40,cy-40,cx+40,cy+40],fill=(0,0,0,0)); i.alpha_composite(lay)
        for R in (40,51):
            for a in range(0,360,12): d.arc([cx-R,cy-R,cx+R,cy+R],a,a+7,fill=VERDE)
    lay=Image.new('RGBA',(w,h)); q=ImageDraw.Draw(lay)
    if fora<0:                                                                       # too weak: a broken shell that does not close
        for a,b,rr in ((150,285,r+4),(20,75,r+1),(305,345,r+3)):
            for k in range(4): q.arc([cx-rr+k,cy-rr+k,cx+rr-k,cy+rr-k],a,b,fill=(235,245,255,235))
        for a in (290,12,90,130): x=cx+math.cos(math.radians(a))*(r+5); y=cy+math.sin(math.radians(a))*(r+5); q.rectangle([x,y,x+1,y+1],fill=(235,245,255,220))
    elif fora>0:                                                                     # too strong: glaring, jagged, throwing sparks
        for k,a in ((12,40),(8,60),(4,90)): q.ellipse([cx-r-k,cy-r-k,cx+r+k,cy+r+k],fill=(60,205,240,a))
        P=[(cx+math.cos(a)*(r+2.6*math.sin(a*7)),cy+math.sin(a)*(r+2.6*math.sin(a*7))) for a in (2*math.pi*k/90 for k in range(90))]; q.polygon(P,fill=(110,228,250,255)); k=r-6; q.ellipse([cx-k,cy-k,cx+k,cy+k],fill=(226,251,255,255))
        for a in (25,100,160,215,300,340): a=math.radians(a); z=[(cx+math.cos(a+b)*R,cy+math.sin(a+b)*R) for b,R in ((0,r+3),(.09,r-7),(-.05,r-13),(.06,r-20))]; q.line(z,fill='#1B4C78',width=1)
        for k in range(14): a=rd.random()*6.28; R=r+8+rd.randint(0,5); x=cx+math.cos(a)*R; y=cy+math.sin(a)*R; q.line([(x,y),(x+math.cos(a)*4,y+math.sin(a)*4)],fill='#FFE066')
        for R in (40,51):
            for a in range(0,360,12): q.arc([cx-R,cy-R,cx+R,cy+R],a,a+7,fill='#1F9A55')
    else:                                                                            # right: a calm, closed sphere
        q.ellipse([cx-r,cy-r,cx+r,cy+r],fill=(150,200,255,85),outline='#F2F9FF',width=2); q.arc([cx-r+5,cy-r+5,cx+r-5,cy+r-5],200,250,fill=(255,255,255,220),width=2)
    i.alpha_composite(lay); d=ImageDraw.Draw(i,'RGBA')
    if not fora:
        lay=Image.new('RGBA',(w,h)); q=ImageDraw.Draw(lay)
        for k,a in ((27,60),(24,110)): q.ellipse([cx-k,cy-k,cx+k,cy+k],fill=(200,232,255,a)); i.alpha_composite(lay)
    d=ImageDraw.Draw(i); d.ellipse([cx-20,cy-20,cx+20,cy+20],fill='#D6E7FB',outline='#6F9CC9'); d.arc([cx-17,cy-17,cx+17,cy+17],200,235,fill='#FFFFFF',width=2); i.alpha_composite(garca(),(cx-14,cy-14))
    ax,ay=214,50                                                                     # arrow or check
    if fora:
        s=-1 if fora<0 else 1; y0=ay+22*(-s); P=[(ax,ay+26*s),(ax+26,ay-2*s),(ax+11,ay-2*s),(ax+11,ay-24*s),(ax-11,ay-24*s),(ax-11,ay-2*s),(ax-26,ay-2*s)]
        d.polygon(P,fill=VERM,outline='#FFFFFF')
    else: d.line([(ax-22,ay+2),(ax-6,ay+18),(ax+24,ay-16)],fill=VERDE,width=9)
    d.rectangle([0,0,w-1,h-1],outline='#1E6FB8'); return i
def regua(c,x,y,w,v,lo,hi):
    "0 to 100 with the right band and a pointer."
    c.rect(x,y,w,12,'#2A1C12'); c.rect(x+1,y+1,w-2,10,'#8D7A5C'); c.rect(x+w*lo/100,y+1,w*(hi-lo)/100,10,'#2F9E54')
    ok=lo<=v<=hi; p=x+w*v/100; col='#FFFFFF'; c.rect(p-3,y-5,7,22,'#2A1C12'); c.rect(p-2,y-4,5,20,'#D9FFE4' if ok else '#FF6B5E')
def medidor(v,lo,hi,held,req):
    fora=-1 if v<lo else (1 if v>hi else 0)
    def f(c,x,y,w):
        c.put(quadro(v,lo,hi),x-2,y-4,300,152); cor=VERM if fora else VERDE
        c.text(f'{v}%',x+212,y+88,cor,3.5,'c'); c.text(f'certo: {lo} a {hi}%',x+212,y+124,'#BFD6F2',BODY,'c')
        y+=158; c.text({-1:'Fraca: aumente',1:'Forte demais: diminua',0:'Na medida: segure'}[fora],x,y,RED if fora else GREEN,2.5); y+=29
        regua(c,x,y,296,v,lo,hi); return y+20
    def g(c,x,y,w):
        k=held/req; c.rect(x,y,296,14,'#2A1C12'); c.rect(x+2,y+2,292,10,'#C9B48B'); 
        if k: c.rect(x+2,y+2,292*k,10,'#2F9E54')
        sg=lambda t:f'{t/20:.1f}'.replace('.',','); c.text(f'{sg(held)} de {sg(req)} s'if k else 'Começa ao entrar na faixa.',x,y+21,GREEN if k else META); return y+34
    return f,g
LO,HI,REQ=25,45,30      # the only numbers in the project today (AcidwireQaBootstrap); the real ones are still to be set
TIT,DESC,EST,LAN=(L['bleachmod.story.ss_02.'+k] for k in('name','desc','stabilize','launch')); KK=L['entity.bleachmod.npc_kukaku']
def antes(F_):
    c=T(F_); carta(c,TIT,'Em andamento · Principal',[(ACONT,[('t',DESC)]),(FAZER,[('o',EST,0)]),(RECO,[('t',L['screen.bleachmod.journal.advances'])])]); caixa(c,KK,'Ponha o seu Reiryoku na esfera e segure firme. Ela enfraquece sozinha. Se perder a forma lá em cima, você vira fogos de artifício.')
    respostas(c,[('Começar o treino',None,None,True),AGORA_NAO]); salva(c,'canhao-1-antes')
def regula(F_,n,v,held,fala):
    c=T(F_); f,g=medidor(v,LO,HI,held,REQ); carta(c,TIT,'Treino da esfera',[('Força da esfera',[f]),('Estabilidade',[g])],mask=False); caixa(c,KK,fala)
    respostas(c,[('Aumentar +',None,None,True),('Diminuir −',None,None,True)],0 if v<LO else (1 if v>HI else -1)); salva(c,n)
def pronta(F_):
    c=T(F_)
    def q(c,x,y,w): c.put(quadro(35,LO,HI,True),x-2,y-4,300,152); c.text('Esfera',x+212,y+88,VERDE,LARGE,'c'); c.text('estável',x+212,y+108,VERDE,LARGE,'c'); return y+154
    carta(c,TIT,'Pronta para disparar',[('Força da esfera',[q]),(FAZER,[('o',EST,1,META),('o',LAN,0)])],mask=False); caixa(c,KK,'Até que enfim! Entre no canhão antes que eu perca a paciência.')
    respostas(c,[(L['screen.bleachmod.campaign.launch'],None,None,True),AGORA_NAO]); salva(c,'canhao-5-pronta')
def folha():
    from PIL import ImageFont
    f=ImageFont.truetype('DejaVuSans-Bold.ttf',30); D=os.environ['SAIDA']; P=[('canhao-1-antes','1 · Antes de começar'),('canhao-2-fraca','2 · Fraca: falta força'),('canhao-3-forte','3 · Forte demais: sobra força'),('canhao-4-na-faixa','4 · Na faixa: estabilidade subindo'),('canhao-5-pronta','5 · Pronta para disparar')]
    o=Image.new('RGB',(2*W+60,3*(H+66)+20),(18,20,30)); d=ImageDraw.Draw(o)
    for i,(a,t) in enumerate(P): x=20+i%2*(W+20); y=20+i//2*(H+66); d.text((x+4,y+4),t,font=f,fill=(255,210,46)); o.paste(Image.open(f'{D}/{a}.jpg'),(x,y+46))
    x,y=40+W,20+2*(H+66)+60; d.text((x+30,y),'A esfera de perto',font=f,fill=(255,210,46))
    for j,(v,p,t) in enumerate(((10,0,'fraca: não fecha'),(65,0,'forte: transborda'),(35,0,'na faixa: calma'),(35,1,'pronta'))): g=quadro(v,LO,HI,bool(p)).crop((8,0,160,152)).resize((304,304),0); X=x+30+j*306; o.paste(g.convert('RGB'),(X,y+60)); d.text((X,y+374),t,font=ImageFont.truetype('DejaVuSans.ttf',24),fill='white')
    d.text((x+30,y+470),'A Kūkaku ainda não tem visual próprio no mod:\nhoje ela aparece com o boneco padrão do Minecraft.',font=ImageFont.truetype('DejaVuSans.ttf',28),fill=(230,190,180)); o.save(D+'/prancha-canhao.jpg',quality=88)
if __name__=='__main__':
    F_=fundo(); antes(F_); regula(F_,'canhao-2-fraca',10,0,'Só isso? Mais força! Com uma casquinha dessas você nem sai do chão.'); regula(F_,'canhao-3-forte',55,0,'Chega, chega! Quer derrubar a minha casa? Solte um pouco!'); regula(F_,'canhao-4-na-faixa',30,18,'Isso. Segure assim e não olhe para o lado.'); pronta(F_); folha()
