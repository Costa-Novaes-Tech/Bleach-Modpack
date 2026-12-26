"""Mock-ups of the NPC talk screens (Rukia, Yoruichi), drawn with the game's own art at 1260x792 (GUI 420x264).
Units: art pixels of the proposed layout npc_talk.json (920x568, density 2). Usage: SAIDA=<dir> python3 telas_npc.py"""
import os,sys,json,random,math
AQUI=os.path.dirname(os.path.abspath(__file__)); os.environ.setdefault('SAIDA',AQUI)
REPO=os.environ.get('REPO','/home/user/Bleach-Modpack'); sys.path.insert(0,REPO+'/Docs/planejamento/interface-esquema/gerador')
import numpy as np
from PIL import Image,ImageDraw
import kit
from kit import GL,TF,TH,G,F,im,nine,state,rgba,tint
L=json.load(open(F+'lang/pt_br.json'))
W,H=1260,792; LW,LH=920,568
S=min(.5,420*.96/LW,264*.97/LH)*3; OX=round((W-LW*S)/2); OY=round(H-36-LH*S)   # same rule as LayoutGeometry.place
INK='#3A2A1C'; META='#6B5540'; RED='#8B1A1A'; GREEN='#2D6E33'; GOLD='#F4D35E'; BODY,LINE,LARGE=1.5,2.,2.
class T:
    def __init__(s,bg): s.im=Image.open(bg).convert('RGBA').resize((W,H)); s.log=[]
    def X(s,x): return round(OX+x*S)
    def Y(s,y): return round(OY+y*S)
    def put(s,i,x,y,w=None,h=None,a=1.,smooth=False):
        i=im(i); w=i.width if w is None else w; h=i.height if h is None else h; x0,y0,x1,y1=s.X(x),s.Y(y),s.X(x+w),s.Y(y+h)
        i=i.resize((max(1,x1-x0),max(1,y1-y0)),Image.LANCZOS if smooth else 0)
        if a<1: q=np.array(i); q[...,3]=(q[...,3]*a).astype(np.uint8); i=Image.fromarray(q,'RGBA')
        s.im.alpha_composite(i,(max(0,x0),max(0,y0)))
    def rect(s,x,y,w,h,c,a=255): x0,y0,x1,y1=s.X(x),s.Y(y),s.X(x+w),s.Y(y+h); s.im.alpha_composite(Image.new('RGBA',(x1-x0,y1-y0),rgba(c,a)),(x0,y0))
    @staticmethod
    def tw(t,k=BODY): return (sum(GL.get(q,GL['?'])[2] for q in t)-1)*k
    def text(s,t,x,y,c=INK,k=BODY,al='l',sh=False,maxw=None):
        "Nearest sampling at a fractional scale, as the GPU does. y = top of the capitals."
        w=s.tw(t,k)
        if maxw and w>maxw: y+=(1-maxw/w)*3.5*k; k*=maxw/w; w=maxw
        if al=='c': x-=w/2
        if al=='r': x-=w
        f=k*S; o=Image.new('RGBA',(W,H)); d=ImageDraw.Draw(o)
        for off,col in (((f,tuple(v//4 for v in rgba(c)[:3])+(255,)),(0,rgba(c))) if sh else ((0,rgba(c)),)):
            px=OX+x*S+off; py=OY+y*S+off
            for q in t:
                g,asc,adv=GL.get(q,GL['?'])
                for yy,xx in zip(*np.where(g)):
                    b=py+(yy+7-asc)*f; a=px+xx*f; d.rectangle([round(a),round(b),round(a+f)-1,round(b+f)-1],fill=col)
                px+=adv*f
        s.im.alpha_composite(o); return x+w
    def wrap(s,t,w,k=BODY):
        out=[];cur=''
        for q in t.split(' '):
            n=(cur+' '+q).strip()
            if s.tw(n,k)>w and cur: out.append(cur);cur=q
            else: cur=n
        return out+[cur]
    def title(s,t,x,y,maxw,scale=1.,sp=-4):
        k=20/TH*scale; ws=[(TF[q][1]*k+scale+sp*scale if q in TF else 6*scale) for q in t]; w=sum(ws)
        if w>maxw: return s.title(t,x,y+(1-maxw/w)*10*scale,maxw,scale*maxw/w,sp)
        for q,v in zip(t,ws):
            if q in TF: g=TF[q][0]; s.put(g,x,y,g.width*k,g.height*k,smooth=True)
            x+=v
# ---------------- shared pieces ----------------
MARK=lambda k:state('journal/objective_marker.png',3,k)
def bits(rows,pal): 
    i=Image.new('RGBA',(len(rows[0]),len(rows)))
    for y,r in enumerate(rows):
        for x,q in enumerate(r):
            if q in pal: i.putpixel((x,y),rgba(pal[q]))
    return i
PATA=['....##..##....','...####.####..','...####.####..','.#..##...##.#.','###........###','###..####..###','.#..######..#.','...########...','..##########..','..##########..','..####..####..','...##....##...']
PATA=[r.ljust(14,'.')[:14] for r in PATA]
def pata(cheia):
    "Our own cat paw print, 14x12: full = a dodge already done, outline = one still missing."
    if cheia: return bits(PATA,{'#':'#2B1B2E'})
    a=np.array([[q=='#' for q in r] for r in PATA]); p=np.pad(a,1); n=p[:-2,1:-1]&p[2:,1:-1]&p[1:-1,:-2]&p[1:-1,2:]
    return bits([''.join('o' if v and not m else ('.' if not v else ',') for v,m in zip(r,q)) for r,q in zip(a,n)],{'o':RED,',':'#EFD9B0'})
def coelho():
    """Our own crayon note in the spirit of Rukia's explanations: a soul (rabbit with its heart) and a Hollow (a creature
    with a mask and a hole where the heart was). 132x80 art pixels."""
    i=Image.new('RGBA',(132,80)); d=ImageDraw.Draw(i); r=random.Random(5); K=(58,46,60,255)
    d.rectangle([1,2,130,78],fill='#F6F1E4'); d.line([(1,79),(130,79)],fill=(90,60,30,90))
    for x in range(6,128,6): d.rectangle([x,2,x+2,3],fill=(150,120,90,255))
    # crayon grounds
    for y in range(12,72,5):
        a=6+r.randint(0,4); b=54+r.randint(-4,2); d.line([(a,y),(b,y+r.randint(-1,1))],fill='#BFE3A6',width=3)
        a=80+r.randint(-2,3); b=124+r.randint(-3,2); d.line([(a,y),(b,y+r.randint(-1,1))],fill='#A29BD0',width=3)
    W_='#FFFDF6'
    # the soul: rabbit
    d.ellipse([22,10,28,31],fill=W_,outline=K); d.ellipse([33,9,39,31],fill=W_,outline=K); d.line([(25,15),(25,26)],fill='#F0A0B0'); d.line([(36,14),(36,26)],fill='#F0A0B0')
    d.ellipse([20,48,41,69],fill=W_,outline=K); d.ellipse([16,26,45,50],fill=W_,outline=K)
    d.line([(25,36),(25,39)],fill=K,width=2); d.line([(35,36),(35,39)],fill=K,width=2); d.point([(30,41),(31,41)],fill=K); d.line([(28,43),(30,44),(33,43)],fill=K); d.rectangle([30,45,31,47],fill='#F2C530'); [d.line([(a,34),(a+b,33)],fill=K) for a,b in ((23,1),(38,-1))]; d.point([(21,42),(22,42),(39,42),(40,42)],fill='#F0A0B0')
    h=bits(['.##.##.','#######','#######','.#####.','..###..','...#...'],{'#':'#D8344A'}); i.alpha_composite(h,(27,55))
    # arrow
    d.line([(56,42),(72,42)],fill=RED,width=2); d.line([(68,38),(73,42),(68,47)],fill=RED,width=2)
    # the Hollow: horned mask, scowl and the hole
    d.polygon([(88,24),(86,12),(96,20)],fill=W_,outline=K); d.polygon([(108,20),(118,12),(116,24)],fill=W_,outline=K)
    d.ellipse([90,46,114,71],fill='#5D5474',outline=K); d.ellipse([86,17,118,49],fill=W_,outline=K)
    d.line([(92,28),(99,32)],fill=K,width=2); d.line([(112,28),(105,32)],fill=K,width=2); d.rectangle([95,33,98,35],fill='#D8344A'); d.rectangle([106,33,109,35],fill='#D8344A')
    d.rectangle([93,40,111,44],fill=W_,outline=K); [d.line([(x,40),(x,44)],fill=K) for x in range(96,111,3)]
    d.ellipse([98,54,106,63],fill='#F6F1E4',outline=K)
    return i
def carta(c,titulo,meta,secs,note=False,mask=True,atras=False):
    "The paper is as tall as its content (never past the top of the screen) and stands on the talk box."
    h=max(200,min(408,_carta(T(RU),PX,0,PW,408,titulo,meta,secs,note,mask)+22)); y=412-h
    if atras: folha_atras(c,PX,y,PW,h)
    end=_carta(c,PX,y,PW,h,titulo,meta,secs,note,mask); c.log.append(("carta",PW,h,"sobra",round(y+h-end)))
def _carta(c,x,y,w,h,titulo,meta,secs,note=False,mask=True):
    "The mission parchment without buttons: MissionPaper.sheet + body."
    c.put(nine('ui/parchment_journal.png',w,h,(60,60,60,60)),x,y)
    if mask: m=im('ui/parchment_mask_small.png'); c.put(m,x+w-m.width-10,y+8,a=.55)
    m=im('ui/parchment_castle_small.png'); c.put(m,x+w-m.width-8,y+h-m.height-8,a=.5)
    c.put(nine('ui/title_brush.png',min(w-26,236),48,(60,4,80,4)),x+8,y+8); c.title(titulo,x+34,y+19,min(w-90,184))
    c.text(meta,x+24,y+58,RED if note else META); Y=y+73
    for t,its in secs:
        t=t.upper(); i=nine('ui/section_header_small.png',round(max(180,c.tw(t)+110)),24,(40,2,100,2)); c.put(i,x+16,Y); c.text(t,x+46,Y+9,'#5FD4FF',sh=True); Y+=29
        for q in its:
            if callable(q): Y=q(c,x+22,Y,w-44); continue
            k,t,*r=q
            if k=='t':
                for l in c.wrap(t,w-46): c.text(l,x+22,Y,r[0] if r else INK); Y+=13
            if k=='o':
                c.put(MARK(r[0]),x+22,Y-4); col=r[1] if len(r)>1 else INK
                for l in c.wrap(t,w-70): c.text(l,x+42,Y,col); Y+=13
                Y+=4
            if k=='sp': c.put('ui/icon_flame_small.png',x+22,Y-8,20,26); c.text(t,x+48,Y+1,GREEN,LARGE); Y+=22
        Y+=4
    return Y
def folha_atras(c,x,y,w,h):
    c.put(tint(nine('ui/parchment_journal.png',w,h,(60,60,60,60)),None,1,.72),x+13,y-9)
def caixa(c,nome,fala):
    x,y=150,444; c.put(nine('ui/window_fill.png',606,112,(60,40,60,40)),x+7,y+6,a=.93); c.put(nine('ui/window_frame.png',620,124,(200,40,190,40)),x,y); c.put(nine('ui/title_brush.png',288,48,(60,4,80,4)),x+18,y-28)
    k=min(3,176/c.tw(nome,1)); c.text(nome,280,440-3.5*k,'#FFD22E',k,'c',True)
    ls=c.wrap(fala,560,LINE); c.log.append(('linhas de fala',len(ls))); assert len(ls)<=3,ls
    for i,l in enumerate(ls): c.text(l,182,478+i*19,'#F2F6FF',LINE,sh=True)
RX,RW=598,320
def respostas(c,rs,sel=0):
    """rs: (text, second line, right text, enabled). One or two text lines; the block grows upwards from the box."""
    hs=[56 if r[1] else 34 for r in rs]; y=424-sum(hs)-2*(len(rs)-1)-0
    for i,((t,sub,dir_,on),h) in enumerate(zip(rs,hs)):
        st=2 if i==sel and on else (4 if not on else 0); c.put(nine(state('journal/quest_row.png',5,st),RW,42,(14,10,30,10)),RX,y,RW,h)
        ty=y+(17 if sub else h/2-5.2); d=c.tw(dir_)+14 if dir_ else 0; col='#FFFFFF' if on else '#A7B0BD'
        c.text(f'{i+1} ·',RX+20,ty,col,sh=True); c.text(t,RX+46,ty,col,sh=True,maxw=RW-46-30-d)
        if dir_: c.text(dir_,RX+RW-28,ty,GOLD if on else '#8F9BAA',al='r',sh=True)
        if sub: c.text(sub,RX+46,ty+14.5,('#FFE066' if on else '#FF9C9C'),sh=True,maxw=RW-46-30)
        if not on: c.put('forms/lock.png',RX+RW-42,y+h/2-8,14,16)
        y+=h+2
def salva(c,n,q=93):
    p=os.path.join(os.environ['SAIDA'],n+'.jpg'); c.im.convert('RGB').save(p,quality=q,subsampling=0); print(n,os.path.getsize(p)//1000,'KB',c.log)
RU,YO=(os.path.join(AQUI,f'fundo-{n}.png') for n in('rukia','yoruichi'))
PX,PW=8,344          # paper: left edge and width; it hangs from the box, bottom at 412
R0=L['bleachmod.story.sub_01.dialogue_0'].split('Rukia: ')[1]; R2=L['bleachmod.story.sub_01.dialogue_2'].split('Rukia: ')[1]
ACONT,FAZER,RECO=(L['screen.bleachmod.journal.'+k] for k in('what_happened','what_to_do','reward')); AGORA_NAO=('Agora não',None,None,True)
# ---------------- the six states ----------------
def tela1(desenho=False):
    c=T(RU); note=[]
    if desenho: note=[lambda c,x,y,w:(c.put(coelho(),x+(w-132*1.5)/2,y-3,132*1.5,80*1.5),y+121)[1]]
    secs=[(ACONT,note or [('t','Rukia sentiu um Hollow perigoso por perto. Ele ataca outras almas.')]),
          (FAZER,[('o',L['bleachmod.story.sub_01.objective'],0),('o',L['bleachmod.story.sub_01.return'],0)]),(RECO,[('sp','450 SP')])]
    carta(c,L['bleachmod.story.sub_01.name'],'Disponível · Principal',secs)
    caixa(c,'Rukia Kuchiki',R0[R0.index('Há um Hollow'):]); respostas(c,[('Aceitar',None,None,True),AGORA_NAO]); salva(c,'tela-1b-rukia-oferta-com-desenho' if desenho else 'tela-1-rukia-oferta')
def asauchi(c,x,y,w):
    i=im('hud/emblem/asauchi_sealed.png'); i=i.crop(i.getbbox()); k=25/max(i.size); c.put(i,x+10-i.width*k/2,y-3,i.width*k,i.height*k); c.text(L['item.bleachmod.asauchi'],x+26,y+3,GREEN,LARGE); return y+26
def tela2():
    c=T(RU); secs=[(FAZER,[('o',L['bleachmod.story.sub_01.meet'],1,META),('o',L['bleachmod.story.sub_01.objective'],1,META),('o',L['bleachmod.story.sub_01.return'],0)]),(RECO,[('sp','450 SP'),asauchi])]
    carta(c,L['bleachmod.story.sub_01.name'],'Pronta para concluir · Principal',secs)
    caixa(c,'Rukia Kuchiki',R2[R2.index('Ainda há'):]); respostas(c,[(L['bleachmod.story.sub_01.receive'],None,None,True),AGORA_NAO]); salva(c,'tela-2-rukia-volta')
def tela3(mais=False):
    c=T(RU)
    secs=[(ACONT,[('t',L['bleachmod.story.sub_05.desc'])]),(FAZER,[('o',L['bleachmod.story.campaign.npc_start'],0),('o','Derrotar 1 x Grand Fisher [0/1]',0)]),(RECO,[('sp','350 SP')])]
    if mais:
        carta(c,L['bleachmod.story.sub_05.name'],'Disponível · Principal',secs,atras=True); caixa(c,'Rukia Kuchiki','São vários pedidos. Escolha um de cada vez.')
        respostas(c,[('Grand Fisher','Disponível · 350 SP',None,True),('Renji, determinação na Soul Society','Em andamento',None,True),('Outros pedidos','Mais 2 · página 1 de 2',None,True)])
        return salva(c,'tela-3b-mais-de-tres')
    carta(c,L['bleachmod.story.sub_05.name'],'Disponível · Principal',secs,atras=True); caixa(c,'Rukia Kuchiki','São dois pedidos, e nenhum deles vai esperar muito. Por qual você começa?')
    respostas(c,[(L['bleachmod.story.sub_05.name'],'Disponível · 350 SP',None,True),(L['bleachmod.story.sub_02.name'],'Em andamento · 150 SP',None,True),AGORA_NAO]); salva(c,'tela-3-rukia-escolher')
def esquivas(n):
    def f(c,x,y,w):
        falta=3-n; h=62; c.rect(x-6,y-6,w+6,h,RED if falta else GREEN,26)
        for a,b,p,q in ((x-6,y-6,3,h),): c.rect(a,b,p,q,RED if falta else GREEN)
        for i in range(3): c.put(pata(i<n),x+6+i*40,y+1,35,30)
        c.text(f'{n}/3',x+w-10,y+4,RED if falta else GREEN,4,'r')
        c.text(f'Faltam {falta} esquivas' if falta>1 else ('Falta 1 esquiva' if falta else 'Esquivas prontas'),x+6,y+37,RED if falta else GREEN,LARGE); return y+h+2
    return f
def treino(c,n,sp):
    falta=3-n; meta='Falta praticar' if falta else 'Pronto para aprender'
    if falta: secs=[('O que falta',[esquivas(n),('t','Esquive no chão com Alt Esquerdo.')]),('Já está pronto',[('o','Você é Shinigami',1,META),('o',f'100 SP · você tem {sp}',1,META)])]
    else: secs=[('Requisitos',[esquivas(3),('o','Você é Shinigami',1,META),('o',f'100 SP · você tem {sp}',1,META)]),('O que você aprende',[('t','Alt Esquerdo passa a ativar o Shunpo no lugar da esquiva.')])]
    carta(c,'Treino de Shunpo',meta,secs,bool(falta),mask=False)
def tela4():
    c=T(YO); treino(c,1,450); caixa(c,'Yoruichi Shihōin','Uma só? Assim você não alcança nem a minha sombra. Faltam duas esquivas. Vá, eu espero.')
    respostas(c,[('Aprender Shunpo','Faltam 2 esquivas',None,False),('Vou treinar',None,None,True)],1); salva(c,'tela-4-yoruichi-falta')
def tela5():
    c=T(YO); treino(c,3,450); caixa(c,'Yoruichi Shihōin','Três, e nenhum tropeço. Suas pernas já entenderam. Agora vou ensinar você a sumir da vista dos outros.')
    respostas(c,[('Aprender Shunpo',None,'100 SP',True),AGORA_NAO]); salva(c,'tela-5-yoruichi-pronto')
def tela6():
    c=T(YO)
    carta(c,L['bleachmod.story.ss_prep_01.name'],'Disponível · Principal',[(ACONT,[('t',L['bleachmod.story.ss_prep_01.desc'])]),(FAZER,[('o',L['bleachmod.story.ss_prep_01.objective'],0)]),(RECO,[('t',L['screen.bleachmod.journal.advances'])])],atras=True)
    caixa(c,'Yoruichi Shihōin','Treino ou resgate? Tenho os dois para você. Escolha logo, que eu não gosto de ficar parada.')
    respostas(c,[('Treino de Shunpo','Pronto para aprender · 100 SP',None,True),(L['bleachmod.story.ss_prep_01.name'],'Missão · Disponível',None,True),AGORA_NAO],1); salva(c,'tela-6-yoruichi-treino-e-missao')
def prancha():
    from PIL import ImageFont
    f=ImageFont.truetype('DejaVuSans-Bold.ttf',30); D=os.environ['SAIDA']
    P=[('tela-1-rukia-oferta','1 · Rukia oferece a missão'),('tela-2-rukia-volta','2 · Rukia na volta'),('tela-3-rukia-escolher','3 · Mais de uma missão'),('tela-4-yoruichi-falta','4 · Yoruichi: treino incompleto'),('tela-5-yoruichi-pronto','5 · Yoruichi: tudo pronto'),('tela-6-yoruichi-treino-e-missao','6 · Yoruichi: treino e missão'),('tela-1b-rukia-oferta-com-desenho','1B · Opção: o desenho da Rukia no pergaminho'),('tela-3b-mais-de-tres','3B · Mais de três pedidos (nomes compridos)')]
    o=Image.new('RGB',(2*W+60,4*(H+66)+20),(18,20,30)); d=ImageDraw.Draw(o)
    for i,(a,t) in enumerate(P): x=20+i%2*(W+20); y=20+i//2*(H+66); d.text((x+4,y+4),t,font=f,fill=(255,210,46)); o.paste(Image.open(f'{D}/{a}.jpg'),(x,y+46))
    o.save(D+'/prancha.jpg',quality=88); print('prancha',o.size)
if __name__=='__main__':
    print('escala',S,'origem',OX,OY,'px por ponto de fonte',BODY*S,LINE*S)
    tela1(); tela1(True); tela2(); tela3(); tela3(True); tela4(); tela5(); tela6(); prancha()
def pecas(d):
    "The two new textures of the game: the paw counter (full, missing) and Rukia's note."
    i=Image.new('RGBA',(28,12)); i.paste(pata(True),(0,0)); i.paste(pata(False),(14,0)); i.save(d+'/paw.png',optimize=True); coelho().save(d+'/rukia_note.png',optimize=True)
