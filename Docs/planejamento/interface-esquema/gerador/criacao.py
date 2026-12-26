"""Screens of the character creation in the mod's own style, at the user's window: 1260x792 (GUI 420x264).
Units: art pixels of a 920x528 layout, density 2, centred, exactly the rule of the Character screen (LayoutGeometry.place).
Usage: SAIDA=<dir> python3 criacao.py [race|look|sword|comfort|sheet ...]"""
import os,sys,json,math,random
AQUI=os.path.dirname(os.path.abspath(__file__)); os.environ.setdefault('SAIDA',AQUI); REPO=os.environ.get('REPO','/home/user/Bleach-Modpack'); sys.dont_write_bytecode=True
sys.path[:0]=[AQUI,REPO+'/Docs/planejamento/interface-esquema/gerador']
import numpy as np
from PIL import Image,ImageDraw,ImageFilter,ImageFont,ImageEnhance
import kit,telas_npc as N
from kit import GL,G,F,im,nine,state,rgba,tint,shift
from boneco import *; import cenas
L=N.L; W,H=1260,792; LW,LH=920,528
S=min(.5,420*.98/LW,264*.98/LH)*3; OX=round((420-LW*S/3)/2)*3; OY=round((264-LH*S/3)/2)*3
N.S,N.OX,N.OY,N.LW,N.LH=S,OX,OY,LW,LH
BODY,LINE=1.5,2.; WHITE,GREY,GOLD,YEL,CYAN,GREEN,DIM='#FFFFFF','#A9B8CC','#F4D35E','#FFE066','#A8E6FF','#9BE8A0','#8F9BAA'; EDGE='#1E6FB8'
class T(N.T):
    def __init__(s,bg): s.im=bg.convert('RGBA'); s.log=[]
    def frame(s,x,y,w,h,c,t=1):
        for r in ((x,y,w,t),(x,y+h-t,w,t),(x,y+t,t,h-2*t),(x+w-t,y+t,t,h-2*t)): s.rect(*r,c)
    def panel(s,x,y,w,h,edge=EDGE,a=150,fill='#030A1C'): s.rect(x,y,w,h,fill,a); s.frame(x,y,w,h,edge)
    def row(s,t,x,y,w,h=30,st=0,k=BODY,col=None,lock=False):
        "journal/quest_row: 0 normal, 1 hover, 2 selected (red), 4 locked"
        s.put(nine(state('journal/quest_row.png',5,st),w,42,(14,10,30,10)),x,y,w,h); tw=min(s.tw(t,k),w-24-(20 if lock else 0)); cx=x+w/2-(9 if lock else 0); s.text(t,cx,y+h/2-3.5*k,col or ('#A7B0BD' if st==4 else WHITE),k,'c',True,maxw=w-24)
        if lock: s.put('forms/lock.png',cx+tw/2+6,y+h/2-8,14,16)
    def btn(s,t,x,y,w,h=30,st=0,k=BODY,col=None): s.put(nine(state('ui/button_wide.png',4,st),w,47,(24,10,40,10)),x,y,w,h); s.text(t,x+w/2,y+h/2-3.5*k,col or ('#8C93A0' if st==3 else WHITE),k,'c',True,maxw=w-26)
    def arrow(s,x,y,h,d,on=True):
        s.put(nine(state('ui/button_wide.png',4,1 if on else 0),56,47,(18,10,18,10)),x,y,26,h); c=WHITE
        for i in range(5): s.rect(x+13+d*(3-i)-1,y+h/2-1-i*1.6,2.4,2,c); s.rect(x+13+d*(3-i)-1,y+h/2-1+i*1.6,2.4,2,c)
    def plaque(s,t): s.put('ui/header_plaque.png',240,0); s.title(t.upper(),460-min(186,tlen(t.upper()))/2,27,186)
    def window(s,fill=True):
        if fill: s.put(nine('ui/window_fill.png',910,450,(120,90,120,90)),5,47)
        s.put(nine('ui/window_frame.png',920,460,(200,40,190,40)),0,42)
    def flames(s): s.put('ui/corner_flame_left.png',0,440); s.put('ui/corner_flame_right.png',868,440)
    def titlec(s,t,cx,y,maxw,k=1.,dim=False):
        if dim: old=dict(N.TF); N.TF.update({q:(tint(g,None,0,.62),w) for q,(g,w) in old.items()}); s.titlec(t,cx,y,maxw,k); N.TF.update(old); return
        s.title(t,cx-min(maxw,tlen(t)*k)/2,y,maxw,k)
def tlen(t): k=20/N.TH; return sum((N.TF[q][1]*k-3 if q in N.TF else 6) for q in t)
def cover(p,w=W,h=H,dim=0,blur=0,top=.5,focus=.5,smooth=False):
    i=im(p).convert('RGB'); r=max(w/i.width,h/i.height); i=i.resize((math.ceil(i.width*r),math.ceil(i.height*r)),Image.LANCZOS if smooth else 0); x=int((i.width-w)*focus); y=int((i.height-h)*top); i=i.crop((x,y,x+w,y+h))
    if blur: i=i.filter(ImageFilter.GaussianBlur(blur))
    return Image.blend(i,Image.new('RGB',(w,h),(3,7,17)),dim) if dim else i
def salva(c,n,q=93): p=f"{os.environ['SAIDA']}/{n}.jpg"; c.im.convert('RGB').save(p,quality=q,subsampling=0); print(n,os.path.getsize(p)//1000,'KB',c.log or '')
# ======================= 1. origin =======================
OR=['shinigami','hollow','quincy','fullbringer']; ON={'shinigami','quincy'}; ART={}
DESC=dict(shinigami='Guardião das almas, de quimono preto. Luta com a Zanpakutō e segue o caminho da Soul Society.',
 hollow='Alma que perdeu o coração: máscara branca e um buraco no corpo. Caça, evolui e pode virar Arrancar.',
 quincy='Humano que junta o Reishi do ar e dispara flechas de luz. Uniforme branco e cruz de prata.',
 fullbringer='Humano que puxa a alma das coisas. O poder nasce de algo que ele tem orgulho de carregar.')
def arte(n,b=False):
    if (n,b) not in ART:
        if b: i=im('character/class_portraits.png'); k=OR.index(n); w=round(1024*196/286); ART[n,b]=i.crop((k*384+4,96,k*384+380,96+round(376*286/196))).resize((392,572),Image.LANCZOS)
        else: ART[n,b]=cenas.carta(n)
    return ART[n,b]
def apagado(i,s=.18,v=.42): 
    a=np.array(i).astype(float); g=(a[...,:3]@[.3,.59,.11])[...,None]; a[...,:3]=(g+(a[...,:3]-g)*s)*v+np.array([8,14,26]); return Image.fromarray(a.clip(0,255).astype(np.uint8),'RGBA')
def raca(foco,nome,b=False):
    c=T(cover('character/confirm_bg.png',dim=.52)); c.plaque(L['screen.bleachmod.confirm_race']); y,h=66,310
    order=[o for o in OR if o!=foco]+([foco] if foco else [])
    for n in order:
        x=2+OR.index(n)*234; on=n in ON; hi=n==foco; a=arte(n,b); z=1.03 if hi and on else 1; w2,h2=214*z,h*z; x2,y2=x+107-w2/2,y+h/2-h2/2
        a=a if on else apagado(a,.3 if n=='fullbringer' else .15,.8 if n=='fullbringer' else .42); a=ImageEnhance.Brightness(a).enhance(1. if hi or not on else .78) if not(hi and not on) else ImageEnhance.Brightness(a).enhance(1.35)
        c.rect(x2+3,y2+4,w2,h2,'#000000',120); c.put(a,x2+8*z,y2+8*z,w2-16*z,h2-16*z,smooth=True)
        g=np.zeros((90,196,4),np.uint8); g[...,:3]=(3,8,20); g[...,3]=np.linspace(0,240,90)[:,None]; c.put(Image.fromarray(g,'RGBA'),x2+8*z,y2+h2-8*z-90*z,w2-16*z,90*z)
        f=nine('character/portrait_frame.png',214,h,(56,152,56,78)); f=f if on else tint(f,None,.0,.5); c.put(f,x2,y2,w2,h2)
        t='Hollow' if n=='hollow' else L['screen.bleachmod.class_select.'+n]; c.titlec(t,x2+w2/2,y2+h2-46*z,w2-56,1.1*z,not on)
        c.row(L['screen.bleachmod.class_select.'+('available' if on else 'locked')],x+8,y+h+8,198,32,(2 if hi else 0) if on else 4,LINE,WHITE if hi else None,lock=not on)
        if hi and not on: c.frame(x2-3,y2-3,w2+6,h2+6,CYAN,2)
    bx,by=100,424; c.put(nine('ui/window_fill.png',706,76,(60,34,60,34)),bx+7,by+6,a=.93); c.put(nine('ui/window_frame.png',720,88,(200,40,190,40)),bx,by)
    ls=c.wrap(DESC[foco] if foco else 'Sua jornada começa aqui. Escolha a origem do seu personagem.',640,LINE); assert len(ls)<=2,ls
    for i,l in enumerate(ls): c.text(l,460,by+(27 if len(ls)==2 else 37)+i*20,'#F2F6FF',LINE,'c',True)
    c.text('Outras origens serão liberadas em futuras atualizações.',460,516,GREY,BODY,'c',True); salva(c,nome)
def race():
    raca('shinigami','raca-1-shinigami'); raca('quincy','raca-2-quincy'); raca('hollow','raca-3-bloqueada'); raca('shinigami','raca-1b-retratos-de-hoje',True)
# ======================= 2. appearance =======================
CJ=json.load(open(REPO+'/src/main/resources/data/bleachmod/appearance/catalog.json')); PC={k:[p['id'].split(':')[1] for p in CJ['pieces'] if p['id'].startswith(k+':')] for k in ('outfit','hair','eyes','mouth')}
SKIN,HAIR,EYE=CJ['skinColors'],CJ['hairColors'],CJ['eyeColors']; A_=lambda k:L['screen.bleachmod.appearance.'+k]; NOME=lambda i:L['appearance.bleachmod.inspired.'+i] if i else A_('none')
def cabeca(o,cat): 
    "flat front of the head (8x8) or of the torso (16x12), base and overlay: the same rectangles the game would blit"
    k=np.array(o); q=lambda x,y,w,h:Image.fromarray(k[y*2:(y+h)*2,x*2:(x+w)*2],'RGBA'); 
    if cat!='outfit': i=q(8,8,8,8); i.alpha_composite(q(40,8,8,8)); return i
    i=Image.new('RGBA',(32,24)); i.paste(q(20,20,8,12),(8,0)); i.paste(q(44,20,4,12),(0,0)); i.paste(q(36,52,4,12),(24,0))
    for a,b in (((20,36,8,12),8),((44,36,4,12),0),((52,52,4,12),24)): i.alpha_composite(q(*a),(b,0))
    return i
def mini(cat,i,look):
    l=dict(look); l[cat]=i
    if cat in('eyes','mouth'): l['hair']=''
    if cat=='outfit': l=dict(outfit=i,skin=look['skin'])
    return cabeca(compose(**l),cat)
def mundo(): return cover(kit.capture('01-explore').crop((300,180,940,582)),dim=.62,blur=2,smooth=True)
def aparencia(nome,look,foco=None,criando=True,minha=False,slim=False,yaw=-18):
    bg=cover('character/confirm_bg.png',dim=.55) if criando else mundo()
    c=T(bg); c.window(); c.plaque(A_('title') if 'screen.bleachmod.appearance.title' in L else 'Aparência')
    # the avatar
    x,y,w,h=18,74,250,350; b=im('character/portrait_bg.png'); c.put(b.crop((8,0,230,323)),x+6,y+6,w-12,h-12); c.rect(x+6,y+6,w-12,h-12,'#020817',60)
    m,(ox,oy)=raster(avatar(im(MINHA) if minha else compose(**look),slim=slim,ra=(-3,0,-4),la=(3,0,4)),8.6*S,yaw,5); m2=(OX+(x+w/2)*S-ox,OY+(y+h-46)*S-oy); c.im.alpha_composite(m,(round(m2[0]),round(m2[1])))
    c.put(nine('character/portrait_frame.png',w,h,(56,152,56,78)),x,y); c.text(A_('rotate_hint'),x+w/2,y+h+7,GREY,BODY,'c',True)
    # model and own skin
    X,WW=282,622; c.text(A_('model'),X+10,86,GREY,BODY,sh=True); c.row(A_('model.classic'),X+136,74,118,30,0 if slim else 2); c.row(A_('model.slim'),X+258,74,92,30,2 if slim else 0)
    c.row('Minha skin do Minecraft: '+('Sim' if minha else 'Não'),X+364,74,WW-364,30,2 if minha else 0)
    # pieces
    y=110
    for cat in ('outfit','hair','eyes','mouth'):
        op=([''] if cat!='base' else [])+PC[cat]; cur=op.index(look.get(cat,'')); f=foco==cat; c.panel(X,y,WW,52,CYAN if f else EDGE,170 if f else 130,'#0A2350' if f else '#030A1C')
        c.text(A_(cat),X+10,y+11,YEL if f else GREY,BODY,sh=True); c.text(f'{cur}/{len(op)-1}',X+128,y+11,DIM,BODY,'r',True); c.text(NOME(op[cur]),X+10,y+30,WHITE,BODY,sh=True,maxw=118)
        c.arrow(X+136,y+11,30,-1,f); c.arrow(X+WW-34,y+11,30,1,f)
        for k in range(-4,5):
            i=op[(cur+k)%len(op)]; bx=X+170+(k+4)*46; s=42; sel=k==0; c.rect(bx,y+5,s,s,'#0E2A55' if sel else '#07142C'); q=mini(cat,i,look); 
            if cat=='outfit': c.put(q,bx+1,y+11,40,30)
            else: c.put(q,bx+4,y+9,34,34)
            if not sel: c.rect(bx,y+5,s,s,'#030A1C',90)
            c.frame(bx,y+5,s,s,YEL if sel else '#23528C',2 if sel else 1)
        y+=56
    # colours
    for lab,key,pal,de in (('skin_color','skin',SKIN,None),('hair_color','hc',HAIR,CAT['hair:'+look['hair']].get('defaultColor','#8A8F9A') if look.get('hair') else '#777777'),('eye_color','ec',EYE,CAT['eyes:'+look['eyes']].get('defaultColor','#8A8F9A') if look.get('eyes') else '#777777')):
        f=foco==key; c.panel(X,y,WW,28,CYAN if f else EDGE,170 if f else 130,'#0A2350' if f else '#030A1C'); c.text(A_(lab),X+10,y+9,YEL if f else GREY,BODY,sh=True,maxw=122); cur=look.get(key); bx=X+140
        if de is not None:
            c.rect(bx,y+5,96,18,'#07142C'); c.rect(bx+3,y+8,14,12,de); c.text(A_('default_color'),bx+22,y+8.7,WHITE,BODY,sh=True); c.frame(bx,y+5,96,18,YEL if cur is None else '#23528C',2 if cur is None else 1); bx+=104
        for q in pal: c.rect(bx,y+5,32,18,q); c.frame(bx,y+5,32,18,YEL if cur==q else '#0B1830',2 if cur==q else 1); bx+=38
        c.text(cur or de,X+WW-12,y+8.7,DIM,BODY,'r',True); y+=32
    if minha: c.rect(X,74,356,32,'#050B18',150); c.rect(X,110,WW,316,'#050B18',150); c.panel(X+126,240,370,52,CYAN,240); c.text('Com a sua skin, peças e cores não aparecem.',X+311,262,WHITE,BODY,'c',True,maxw=350)
    for t,a,w in ((A_('random'),60,136),(A_('reset'),202,112),(A_('back') if criando else 'Cancelar',420,196)): c.btn(t,a,450,w,36,0,LINE)
    c.row(A_('confirm'),622,448,246,40,2,LINE); c.flames(); salva(c,nome)
MINHA=os.path.join(os.environ['SAIDA'],'tmp','skin.png')
def look():
    d=dict(outfit='rukia',hair='ichigo',eyes='ichigo',mouth='',skin='#F3D2B5',hc=None,ec=None); aparencia('aparencia-1-shinigami',d,'hair')
    q=dict(outfit='uryuu',hair='uryuu',eyes='uryuu',mouth='',skin='#F3D2B5',hc=None,ec=None); aparencia('aparencia-2-quincy',q,'outfit')
    aparencia('aparencia-3-editar',dict(d,outfit='renji',hair='yumichika',eyes='hitsugaya',skin='#D9A47C',hc='#F2F2F5',ec='#3E8F6A'),'hc',False,yaw=28)
    p=png('entity/player/wide/steve.png'); os.makedirs(os.path.dirname(MINHA),exist_ok=True); p.resize((128,128),0).save(MINHA); aparencia('aparencia-4-minha-skin',d,None,True,True)
# ======================= 3. first Zanpakuto =======================
Z_=lambda k:L['screen.bleachmod.first_zanpakuto.'+k]; ZN=['benihime','senbonzakura']; ZC=dict(benihime=('#F0304E','#FF9AA6'),senbonzakura=('#E0559A','#FFB7D6')); ZW={}
TAG=dict(benihime='Lâmina escondida em uma bengala',senbonzakura='Guarda em forma de janela')
def meia(n):
    if n not in ZW:
        i=im(f'missions/{n}/background.png').convert('RGB'); f=dict(benihime=404,senbonzakura=396)[n]; r=600/i.height; w=630/r; o=Image.new('RGBA',(630,H),(8,5,16,255)); o.paste(i.crop((round(f-w/2),0,round(f+w/2),i.height)).resize((630,600),0),(0,0)); ZW[n]=o
    return ZW[n]
def luz(c,m,x,y,col,r=14,a=.8):
    e=Image.new('RGBA',c.im.size); q=m.split()[3]; g=Image.new('RGBA',m.size,rgba(col)); g.putalpha(q); e.paste(g,(x,y)); e=e.filter(ImageFilter.GaussianBlur(r)); q=np.array(e).astype(float); q[...,3]=(q[...,3]*a*1.6).clip(0,255); c.im.alpha_composite(Image.fromarray(q.astype(np.uint8),'RGBA'))
def espada(c,n,cx,top,k,yaw,pitch,roll,col=None):
    m,o=raster(mv(item(n),rot(0,0,180)),k,yaw,pitch,roll); x,y=round(cx-m.width/2),round(top)
    if col: luz(c,m,x,y,col)
    e=m.split()[3].point(lambda v:255 if v>90 else 0); e2=Image.new('L',(m.width+6,m.height+6)); e2.paste(e,(3,3)); e2=e2.filter(ImageFilter.MaxFilter(5)); c.im.paste((8,6,16),(x-3,y-3),e2); c.im.alpha_composite(m,(x,y))
def primeira(nome,sel=None,armado=0.):
    c=T(Image.new('RGB',(W,H)))
    for k,n in enumerate(ZN):
        a=meia(n); on=sel in (None,n); a=ImageEnhance.Brightness(a if on else tint(a,None,.35,1)).enhance(1.02 if sel==n else (.92 if on else .3)); c.im.paste(a,(k*630,0))
    # vignette, top and bottom
    v=np.zeros((H,W,4),np.uint8); v[...,:3]=(6,4,14); yy=np.linspace(0,1,H)[:,None]; v[...,3]=(np.maximum((.24-yy)/.24,0)*190+np.maximum((yy-.6)/.16,0)*235).clip(0,235); c.im.alpha_composite(Image.fromarray(v,'RGBA'))
    # the edge between the two worlds is the awakened Asauchi
    g=Image.new('RGBA',(W,H)); d=ImageDraw.Draw(g); d.rectangle([622,0,638,H],fill=(168,230,255,150)); g=g.filter(ImageFilter.GaussianBlur(12)); ImageDraw.Draw(g).rectangle([628,0,631,H],fill=(232,250,255,235)); c.im.alpha_composite(g)
    for k,n in enumerate(ZN):
        on=sel in (None,n); cx=315+630*k; z=(16.2 if k else 13.6)*(1.03 if sel==n else 1)
        if on: espada(c,n,cx,140 if sel!=n else 132,z,-28 if k else 0,34 if k else 6,7 if k else -5,ZC[n][0] if sel==n else '#FFFFFF' )
        else: b=c.im.copy(); espada(c,n,cx,140,z,-28 if k else 0,34 if k else 6,7 if k else -5); c.im=Image.blend(b,c.im,.42)
    if sel: k=ZN.index(sel); o=Image.new('RGBA',(W,H)); d=ImageDraw.Draw(o); [d.rectangle([k*630+q,q,k*630+629-q,H-1-q],outline=rgba(ZC[sel][0])) for q in range(5)]; c.im.alpha_composite(o)
    espada(c,'asauchi',630,196,9.5,-20,8,0,'#A8E6FF')
    c.plaque(Z_('title')); None if not armado else (c.rect(320,65,280,21,'#0A0614',215),c.text('Clique de novo para selar o pacto.',460,71,YEL,BODY,'c',True))
    for k,n in enumerate(ZN):
        cx=460+(-235 if k==0 else 235); on=sel in (None,n); y=344
        c.put(nine('ui/title_brush.png',250,48,(60,4,80,4)),cx-125,y-14,a=1 if on else .45); c.titlec(L['item.bleachmod.'+n],cx-12,y,176,1.05,not on)
        if on: c.text(TAG[n],cx,y+34,ZC[n][1],BODY,'c',True)
    bx,by,bw,bh=40,398,840,126; c.put(nine('ui/window_fill.png',bw-14,bh-12,(60,40,60,40)),bx+7,by+6,a=.93); fr=nine('ui/window_frame.png',bw,bh,(200,40,190,40)); c.put(fr,bx,by)
    tx,ty=bx+34,by+27
    if not sel:
        for i,(l,q) in enumerate((('Sua Asauchi despertou.',YEL),('Quem responde ao seu chamado?',YEL),('Selecione uma Zanpakutō.',WHITE),('Fechar não custa nada: a escolha espera.',WHITE))): c.text(l,tx,ty+i*20,q,LINE,sh=True)
    else:
        nm=L['item.bleachmod.'+sel]
        for t,col in ((Z_('unique'),YEL),(Z_('mastery_zero').replace('%s',nm),WHITE),(Z_('asauchi_stays'),WHITE),(Z_('shikai_cost').replace('%s','200'),GREEN)): c.text(t,tx,ty,col,LINE,sh=True,maxw=530); ty+=20
    x,w=bx+bw-248,220
    if armado:
        c.row(Z_('confirm'),x,by+24,w,40,2,LINE); c.rect(x+8,by+64,w-16,5,'#1A0A12'); c.rect(x+8,by+64,(w-16)*armado,5,YEL)
    elif sel: c.row(Z_('choose'),x,by+24,w,40,2,LINE)
    else: c.btn(Z_('choose'),x,by+26,w,36,3,LINE)
    c.btn(Z_('back'),x,by+74,w,34,0,BODY); salva(c,nome)
def sword(): primeira('zanpakuto-1-nenhuma'); primeira('zanpakuto-2-benihime','benihime'); primeira('zanpakuto-3-confirmar','senbonzakura',.62)
# ======================= 4. visual comfort =======================
K_=lambda k:L['options.bleachmod.comfort.'+k].replace('%%','%'); PV={}
def cena(pausa=False,fx=True):
    "Preview: a blow landing, drawn once (two avatars, a street at dusk). Everything else is laid over it by code."
    w,h=208,118; sc=cenas.rua().crop((0,140,196,258)).resize((w,h),0); o=sc.resize((2*w,2*h),0)
    a,(ax,ay)=raster(avatar(compose('rukia','ichigo','ichigo'),ra=(-96,28,0),la=(20,0,8),rl=(24,0,0),ll=(-22,0,0),held=mv(item('asauchi'),rot(78,0,0)@rot(0,90,0),(0,4,0),(0,-3.5,1))),5.4,52,6)
    b,(bx,by)=raster(cenas.hollow(),5.2,-62,6); fl=2*h-16
    for m,x,y in ((b,262,fl-by),(a,96,fl-ay)):
        s=Image.new('RGBA',o.size); ImageDraw.Draw(s).ellipse([x-6,fl-8,x+m.width+2,fl+8],fill=(0,0,0,110)); o.alpha_composite(s); e=Image.new('L',(m.width+4,m.height+4)); e.paste(m.split()[3].point(lambda v:255 if v>90 else 0),(2,2)); o.paste((8,6,16),(round(x)-2,round(y)-2),e.filter(ImageFilter.MaxFilter(3))); o.alpha_composite(m,(round(x),round(y)))
    return o
P0=(252,104)
def raios(o,forca):
    "impact lines of the manga (109, 340): straight, from the point of contact"
    r=random.Random(3); g=Image.new('RGBA',o.size); d=ImageDraw.Draw(g); X,Y=P0
    for k in range(46): t=k/46*2*math.pi+r.uniform(-.05,.05); a=r.uniform(46,90); b=420; w=r.uniform(.006,.022); d.polygon([(X+a*math.cos(t),Y+a*math.sin(t)),(X+b*math.cos(t-w),Y+b*math.sin(t-w)),(X+b*math.cos(t+w),Y+b*math.sin(t+w))],fill=(255,255,255,int(210*forca)))
    o.alpha_composite(g)
def faisca(o,k=1.):
    d=ImageDraw.Draw(o); X,Y=P0; p=[(X+(38 if i%2==0 else 11)*k*math.cos(i*math.pi/8+.2),Y+(38 if i%2==0 else 11)*k*math.sin(i*math.pi/8+.2)) for i in range(16)]; d.polygon(p,fill='#FFD36B',outline='#8A2A12'); p=[(X+(a-X)*.6,Y+(b-Y)*.6) for a,b in p]; d.polygon(p,fill='#FFFFFF')
def circulo(o,alto):
    "the area warning of GroundGlyph: cells of 1/8 block, outline = the real area"
    d=ImageDraw.Draw(o); cx,cy,R=208,196,30; q=5; ink=(('#FFFFFF','#FFD400') if alto else ('#FF9AA6','#B5122B'))
    for i in range(-R,R):
        for j in range(-R,R):
            r=math.hypot(i+.5,j+.5)
            if r>R: continue
            x,y=cx+i*q,cy+j*q*.24; rim=r>R-2.6; line=abs((r%9)-4)<1.1 or abs(math.sin(math.atan2(j+.5,i+.5)*4))<.10
            if rim: d.rectangle([x,y,x+q-1,y+1],fill=ink[0])
            elif line: d.rectangle([x,y,x+q-1,y+1],fill=ink[1])
            elif alto and (i+j)%2==0: d.point((x+2,y),fill='#6A5A10')
def painel(o,pct):
    p=im('hud/status_panel.png').copy(); 
    for f,x,y,n in (('health',117,18,.8),('reiatsu',117,47,.7),('stamina',117,76,.9)):
        q=im(f'hud/status_fill_{f}.png'); p.alpha_composite(q.crop((0,0,int(q.width*n),q.height)),(x,y)) if False else None
    w=round(o.width*pct/100); p=p.resize((w,round(p.height*w/p.width)),Image.LANCZOS); o.alpha_composite(p,(5,5)); return w,p.height
def previa(op,v):
    if op=='area':
        o=cenas.rua().crop((0,140,196,258)).resize((416,236),0); d=ImageDraw.Draw(o); d.rectangle([0,152,416,236],fill='#4A3644'); [d.line([(x,152),((x-208)*2.1+208,236)],fill='#3B2A37') for x in range(-40,460,26)]; [d.line([(0,y),(416,y)],fill='#3B2A37') for y in (160,172,190,214)]; circulo(o,v)
        a,(ax,ay)=raster(avatar(compose('rukia','ichigo','ichigo'),ra=(-20,0,-6),la=(14,0,6)),4.6,200,10); o.alpha_composite(a,(round(208-ax),round(204-ay))); return o
    o=cena()
    if op=='flashes':
        raios(o,{'full':1,'reduced':.4,'off':0}[v]); q=Image.new('RGBA',o.size,(255,255,255,int(255*{'full':.62,'reduced':.25,'off':0}[v]))); o.alpha_composite(q); faisca(o)
    if op=='motion':
        faisca(o)
        if v=='full': raios(o,.7)
    if op=='hud': faisca(o); painel(o,v)
    return o
def conforto(nome,foco,vals,pv):
    c=T(cover('character/confirm_bg.png',dim=.55)); c.window(); c.plaque('Conforto visual'); X,WW=18,446; y=76
    SEG=dict(flashes=[('full',K_('flashes.full')),('reduced',K_('flashes.reduced')),('off',K_('flashes.off'))],motion=[(0,K_('motion.full')),(1,K_('motion.reduced'))],hit_pause=[(1,'Sim'),(0,'Não')],area=[(0,K_('area.normal')),(1,K_('area.high_contrast'))])
    for op,lab in (('flashes',K_('flashes')),('shake','Tremor'),('motion',K_('motion')),('hit_pause',K_('hit_pause')),('area',K_('area')),('hud','Tamanho do HUD')):
        f=op==foco; v=vals[op]; c.panel(X,y,WW,56,CYAN if f else EDGE,170 if f else 130,'#0A2350' if f else '#030A1C'); c.text(lab,X+12,y+10,YEL if f else '#D8E6F5',BODY,sh=True)
        if op in SEG:
            n=len(SEG[op]); w=(WW-20-6*(n-1))/n
            for i,(k,t) in enumerate(SEG[op]): c.row(t,X+10+i*(w+6),y+24,w,28,2 if v==k else 0)
        else:
            lo,hi=(0,100) if op=='shake' else (30,58); t=(v-lo)/(hi-lo); bx,bw=X+14,WW-28; des=op=='shake' and vals['motion']==1
            c.text(('0% · movimento reduzido' if des else f'{v}%' if op=='shake' else f'{v}% da tela'),X+WW-12,y+10,DIM if des else WHITE,BODY,'r',True)
            c.put(nine('forms/progress_bar.png',bw,19,(10,6,10,6)),bx,y+29); 
            if t>0 and not des: c.put(im('forms/progress_fill_shikai.png').resize((round((bw-8)*t),9),0),bx+4,y+34)
            k=im('journal/scroll_thumb.png'); k=k.crop((0,0,12,36)) ; kx=bx+4+(bw-8)*(0 if des else t); c.rect(kx-7,y+25,14,26,'#060A12'); c.rect(kx-5,y+27,10,22,'#5E6878' if des else ('#FFFFFF' if f else '#C9D6E6')); c.rect(kx-1,y+31,2,14,'#1E3A66')
        y+=60
    c.row('Concluído',X+113,446,220,38,2 if foco=='done' else 0,LINE)
    # how it looks
    x,w=478,424; o=previa('area' if foco=='area' else ('hud' if foco=='hud' else ('flashes' if foco=='flashes' else 'motion')),pv); c.rect(x,76,w,242,'#02060F'); c.put(o,x+4,79,w-8,236,smooth=True); c.frame(x,76,w,242,CYAN,2)
    if foco=='hud': W2=(w-8)*pv/100; c.rect(x+9,204-60,W2,2,YEL); c.rect(x+9,204-64,2,10,YEL); c.rect(x+9+W2-2,204-64,2,10,YEL); c.rect(x+9,204-56,34,17,'#0A0614',215); c.text(f'{pv}%',x+12,204-52,YEL,BODY,sh=True)
    # the paper
    px,py,pw,ph=x,322,w,164; c.put(nine('ui/parchment_journal.png',pw,ph,(60,60,60,60)),px,py); c.put(nine('ui/title_brush.png',236,44,(60,4,80,4)),px+8,py+6); t=dict(flashes='Clarões',shake='Tremor',motion='Movimento',hit_pause='Pausa no acerto',area='Aviso de área',hud='Tamanho do HUD')[foco]; c.title(t,px+34,py+16,178)
    Y=py+51; tip=TIP[foco]
    for l in c.wrap(tip,pw-56,LINE): c.text(l,px+26,Y,N.INK,LINE); Y+=18
    for k,t in (('area',K_('note.area')),('flashes',K_('note.flashes'))):
        for l in c.wrap(t,pw-52): c.text(l,px+26,Y+4,N.RED if k==foco else N.META); Y+=14
    c.log.append(('papel sobra',round(py+ph-Y))); c.flames(); salva(c,nome)
TIP=dict(flashes='Força dos clarões na tela. Reduzidos usa 40%.',shake='Força do tremor da câmera.',motion='Reduzido tira tremor, quadro de impacto e câmera dirigida. Tempos e regras não mudam.',hit_pause='Pausa visual curta quando o golpe acerta.',area='Aparência do aviso de área no chão.',hud='Largura do painel de vida, Reiatsu e stamina.')
def comfort():
    d=dict(flashes='reduced',shake=50,motion=0,hit_pause=1,area=0,hud=43); conforto('conforto-1-claroes','flashes',d,'reduced'); conforto('conforto-2-movimento','motion',dict(d,motion=1),1)
    conforto('conforto-3-aviso-de-area','area',dict(d,area=1),1); conforto('conforto-4-tamanho-do-hud','hud',d,43)
# ======================= boards =======================
FT=lambda n,b=False: ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans%s.ttf'%('-Bold' if b else ''),n)
def abre(n,w): i=Image.open(f"{os.environ['SAIDA']}/{n}.jpg"); return i.resize((w,round(i.height*w/i.width)),Image.LANCZOS)
def sheet():
    "my screens only: no frame of the work"
    G4=[('1. Escolha da raça',[('raca-1-shinigami','A (recomendada): avatares vestidos, desenho novo'),('raca-1b-retratos-de-hoje','B: retratos que o mod já tem'),('raca-2-quincy','Foco no Quincy'),('raca-3-bloqueada','Foco em origem bloqueada')]),
     ('2. Aparência',[('aparencia-1-shinigami','Criando Shinigami'),('aparencia-2-quincy','Criando Quincy, com o traje inicial proposto'),('aparencia-3-editar','Editando com o personagem já criado'),('aparencia-4-minha-skin','Usando a skin do Minecraft')]),
     ('3. Primeira Zanpakutō',[('zanpakuto-1-nenhuma','Nada selecionado'),('zanpakuto-2-benihime','Benihime selecionada'),('zanpakuto-3-confirmar','Segundo clique: a barra mostra o tempo')]),
     ('4. Conforto visual',[('conforto-1-claroes','Clarões'),('conforto-2-movimento','Movimento reduzido trava o tremor'),('conforto-3-aviso-de-area','Aviso de área em alto contraste'),('conforto-4-tamanho-do-hud','Tamanho do HUD')])]
    w=1000; h=round(w*792/1260); H2=90+sum(60+((len(v)+1)//2)*(h+46) for _,v in G4); o=Image.new('RGB',(2*w+90,H2),'#0B1020'); d=ImageDraw.Draw(o); d.text((30,22),'Criação de personagem: quatro telas no estilo do mod (janela 1260x792)',font=FT(34,True),fill='#F4D35E'); y=90
    for t,v in G4:
        d.text((30,y),t,font=FT(30,True),fill='#FFFFFF'); y+=50
        for i,(n,l) in enumerate(v): x=30+(i%2)*(w+30); yy=y+(i//2)*(h+46); d.text((x,yy),l,font=FT(20),fill='#A9B8CC'); o.paste(abre(n,w),(x,yy+30))
        y+=((len(v)+1)//2)*(h+46)+10
    o.save(os.environ['SAIDA']+'/prancha-criacao.jpg',quality=88); print('prancha',o.size)
def comparacao():
    "study only, never leaves the scratchpad: frames of the work beside ours"
    R=AQUI+'/obra/'; rec=lambda n,b:Image.open(f"{os.environ['SAIDA']}/{n}.jpg").crop(b)
    LN=[('Shinigami',['raca/1Rukia_appears.png','raca/202Rukia_s_Shinigami_form.png'],rec('raca-1-shinigami',(14,125,302,550)),
      ['Forma: a mesma ordem de peças: quimono, faixa atada, espada. Falta a manga larga.','Cor: preto com gola branca, igual. O tecido do mod tem um xadrez cinza que o mangá não tem.','Material: pano liso no mangá; textura quadriculada no mod.','Tamanho: a hakama do mangá abre na barra; no avatar a perna é reta.']),
     ('Quincy',['raca/34Uryu_s_Heilig_Bogen,_Kojaku.png','raca/34Uryu_s_Quincy_Cross.png','raca/91Uryu_s_Quincy_uniform.png'],rec('raca-2-quincy',(640,125,932,550)),
      ['Forma: arco de luz, cruz com anel no pulso. O arco do cap. 34 é mais largo e tem pontas em cruz; o nosso é fino.','Cor: branco e ciano, igual. O traje do mod usa verde-azulado escuro onde o mangá usa um fio azul.','Material: luz com borda clara. A cruz é prata.','Tamanho: a cruz está ampliada para aparecer.','Faltam os óculos: a peça de olhos do Uryū não tem.']),
     ('Hollow',['mundo2/1Fishbone_D_profile.png','trav/190Ulquiorra_s_original_Hollow_hole.png','mundo2/227Hueco_Mundo.png'],rec('raca-3-bloqueada',(326,126,620,550)),
      ['Forma: máscara de osso com dentes, corpo grande, garras. A silhueta é humana, mais simples que a do cap. 1.','Cor: apagada porque está bloqueada. Olho amarelo e listras pretas do cap. 1.','Buraco: fica no peito, onde a maioria dos Espada tem (databook UNMASKED).','Fundo: areia branca, lua fina e árvore seca do cap. 227.']),
     ('Fullbringer',['mundo2/242Sado_s_Fullbring,_Brazo_Derecha_de_Gigante.png','mundo2/39Sado_s_Fullbring,_Brazo_Derecha_de_Gigante.png','trav/432Ginjo_s_pendant.png'],rec('raca-3-bloqueada',(954,126,1246,550)),
      ['Forma: braço direito maior que o corpo, com a aba no ombro. A aba do mangá é curva; a nossa é reta.','Cor: preto, faixa vinho e borda branca, igual.','Material: placa dura no mangá; blocos lisos no nosso.','Tamanho: o braço passa da cintura, como no cap. 242.']),
     ('Benihime selada',['zan/64Urahara_s_Zanpakuto.png','zan/Ep19UraharaZanpakutō.png'],rec('zanpakuto-1-nenhuma',(160,120,480,580)),
      ['Forma: cabo curvo de bengala e lâmina fina, igual.','Cor: o modelo do mod tem gancho dourado. No mangá é marrom com ponta de aço; no anime, bege.','Material: madeira na obra; parece metal no mod.','Tamanho: proporção próxima.']),
     ('Senbonzakura selada',['zan/116Byakuya_s_Zanpakuto.png','zan/301Byakuya_s_Zanpakuto.png'],rec('zanpakuto-1-nenhuma',(790,120,1110,580)),
      ['Forma: a guarda retangular está certa, mas falta a cruz que divide a janela.','Cor: aço cinza no mangá; dourado no mod. Cabo cinza-azulado no mangá; malva no mod.','Material: metal fosco no mangá.','Conserto proposto: no modelo da espada, à parte.']),
     ('Asauchi e Mundo Interior',['zan/523Asauchi.png','zan/Ep376Zanpakuto.png','zan/63Zangetsu_declares.png','zan/Ep19InnerWorld.png'],rec('zanpakuto-1-nenhuma',(400,0,860,792)),
      ['Visto: a espada sem nome (anime 376) e o Mundo Interior do Ichigo (cap. 63, anime 19).','Não encontrei: quadro da entrega de uma Asauchi a um aluno.','Não encontrei: Mundo Interior da Benihime e da Senbonzakura. Os dois fundos são criação do mod, já aprovada no B4.','A ideia da obra que ficou: a espada divide um mundo que é de quem luta.']),
     ('Golpe na prévia do conforto',['comf/109Ichigo_and_Kenpachi_clash.png','comf/340Getsuga_Tensho.png','comf/346Ichigo_and_Ulquiorra_clash.png'],rec('conforto-1-claroes',(652,142,1226,470)),
      ['Forma: riscos retos saindo do ponto de contato, igual.','Cor: branco sobre a cena. O mangá também usa fundo todo branco ou preto.','Material: traço de pincel no mangá, reto e limpo no nosso.','Tamanho: aqui cabe em um quadro pequeno.'])]
    hh=430; o=Image.new('RGB',(2500,90+len(LN)*(hh+60)),'#0B1020'); d=ImageDraw.Draw(o); d.text((30,22),'Obra (esquerda) e tela nossa (moldura amarela). Estudo: não entra no repositório.',font=FT(34,True),fill='#F4D35E'); y=90
    for t,fs,mine,tx in LN:
        d.text((30,y),t,font=FT(26,True),fill='#FFFFFF'); x=30; Y=y+40; cap=1250/len(fs)-12
        for f in fs:
            i=Image.open(R+f).convert('RGB'); k=min((hh-26)/i.height,cap/i.width); i=i.resize((round(i.width*k),round(i.height*k)),Image.LANCZOS); o.paste(i,(x,Y)); b=os.path.basename(f); n=''.join(q for q in b.split('_')[0] if q.isdigit() or q in'Ep')[:5]; import re; n=re.match(r'(Ep)?(\d+)',b); d.text((x,Y+i.height+3),('anime ep. ' if n[1] else 'mangá cap. ')+n[2],font=FT(17),fill='#A9B8CC'); x+=i.width+12
        k=min((hh-10)/mine.height,470/mine.width); m=mine.resize((round(mine.width*k),round(mine.height*k)),Image.LANCZOS); o.paste(m,(1310,Y)); d.rectangle([1306,Y-4,1310+m.width+3,Y+m.height+3],outline='#F4D35E',width=4); yy=Y
        for p in tx:
            l=''
            for q in p.split()+[None]:
                if q is None or FT(21).getlength(l+' '+q)>640:
                    d.text((1820,yy),l,font=FT(21),fill='#E6EDF7'); yy+=27; l='   '+(q or '')
                else: l=(l+' '+q).strip() if not l.startswith('   ') else l+' '+q
            yy+=9
        assert yy<y+hh+60,(t,yy-y); y+=hh+60
    o.save(os.environ['SAIDA']+'/comparacao-criacao.jpg',quality=87); print('comparacao',o.size)
if __name__=='__main__':
    print('px por unidade',round(S,3),'| px por ponto de fonte',round(BODY*S,2),round(LINE*S,2),'| origem',OX,OY)
    for a in sys.argv[1:] or ['race','look','sword','comfort','sheet','comparacao']: globals()[a]()
