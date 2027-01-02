"""Cards of the first-Zanpakuto carousel. Sleeping worlds are drawn here in the mod's neon language: navy night, one tint, glowing rims."""
import os,sys,math; AQUI=os.path.dirname(os.path.abspath(__file__)); os.environ.setdefault('SAIDA',AQUI); sys.dont_write_bytecode=True; sys.path[:0]=[AQUI,AQUI+'/../criacao']
import numpy as np
from PIL import Image,ImageDraw,ImageFilter,ImageEnhance
import criacao as C, espadas as E, titulos2 as TI
from kit import im,rgba,tint
WW,HH=315,240; X=np.arange(WW)
rgb=lambda c:np.array([int(c[i:i+2],16) for i in (1,3,5)],float); mx=lambda a,b,t:'#%02X%02X%02X'%tuple(int(v) for v in (rgb(a)*(1-t)+rgb(b)*t).clip(0,255))
class M:
    def __init__(s,cor,seed,chao=170):
        s.c=cor; s.r=np.random.default_rng(seed); a=rgb('#040818'); b=rgb(mx('#0A1638',cor,.42)); t=(np.linspace(0,1,HH)**1.5)[:,None,None]; n=s.r.random((HH,WW,1)); k=np.floor((t+.05*n)*14)/14; s.i=Image.fromarray((a*(1-k)+b*k*np.ones((HH,WW,1))).clip(0,255).astype(np.uint8),'RGB').convert('RGBA'); s.d=ImageDraw.Draw(s.i)
    def estrelas(s,n=70,y=120): [s.d.point((int(s.r.integers(WW)),int(s.r.integers(y))),fill=mx(s.c,'#FFFFFF',.5) if s.r.random()>.6 else mx('#0A1638',s.c,.6)) for _ in range(n)]
    def lua(s,x,y,r,f=.8,anel=True):
        if anel: [s.d.ellipse([x-r-q,y-r-q,x+r+q,y+r+q],fill=mx('#0A1638',s.c,v)) for q,v in ((9,.22),(5,.34))]
        s.d.ellipse([x-r,y-r,x+r,y+r],fill=mx(s.c,'#FFFFFF',.45*f+.1)); s.d.ellipse([x-r*.4,y-r*.5,x+r*.1,y],fill=mx(s.c,'#FFFFFF',.3)); s.d.ellipse([x+r*.2,y+r*.1,x+r*.55,y+r*.45],fill=mx(s.c,'#FFFFFF',.32))
    def cam(s,ys,f=.2,rim=.9,luzf=1):
        "one silhouette layer: height per column, glowing rim"
        ys=np.broadcast_to(np.asarray(ys,float),(WW,)); c=mx('#030716',s.c,f); r1=mx('#0A1638',s.c,rim); 
        for x in range(WW): y=int(ys[x]); y2=int(ys[min(x+1,WW-1)]); s.d.line([(x,y),(x,HH)],fill=c); s.d.line([(x,min(y,y2)),(x,max(y,min(y2,y+30)))],fill=r1)
        for x in range(0,WW): y=int(ys[x]); (s.r.random()<.5*luzf) and s.d.point((x,y+2+int(s.r.integers(5))),fill=mx('#030716',s.c,f+.22))
    def ruido(s,base,amp,k=1.,seed=0,dente=False):
        o=np.zeros(WW); p=np.random.default_rng(seed+11)
        for q in range(5): fr=k*2**q/90; t=(X*fr+p.random()*9); v=np.abs((t%2)-1)*2-1 if dente else np.sin(t*2*math.pi*.5+p.random()*6); o+=v*amp/1.9**q
        return base+o
    def pol(s,p,f=.12,rim=.9,w=1): s.d.polygon(p,fill=mx('#030716',s.c,f)); s.d.line(list(p)+[p[0]],fill=mx('#0A1638',s.c,rim),width=w)
    def lin(s,p,rim=.9,w=1): s.d.line(p,fill=mx('#0A1638',s.c,rim) if rim<=1 else mx(s.c,'#FFFFFF',rim-1),width=w)
    def ram(s,x,y,a,l,w,n,folha=None):
        x2,y2=x+l*math.cos(a),y+l*math.sin(a); s.lin([(x,y),(x2,y2)],.75,max(1,int(w))); 
        if n==0: folha and [s.d.rectangle([x2+dx,y2+dy,x2+dx+1,y2+dy+1],fill=mx(s.c,'#FFFFFF',.15+.5*s.r.random())) for dx,dy in s.r.integers(-folha,folha+1,(7,2))]; return
        for q in (-.5,.42)+((.05,) if n>2 else ()): s.ram(x2,y2,a+q+.2*(s.r.random()-.5),l*.74,w*.62,n-1,folha)
    def pontos(s,n,y0,y1,rim=1.4,k=1): [s.d.rectangle([x,y,x+k-1,y+k-1],fill=mx(s.c,'#FFFFFF',(rim-1)*s.r.random())) for x,y in zip(s.r.integers(0,WW,n),s.r.integers(y0,y1,n))]
    def agua(s,y0,k=1.):
        s.d.rectangle([0,y0,WW,HH],fill=mx('#040818',s.c,.2)); s.lin([(0,y0),(WW,y0)],1.2)
        for y in range(y0+3,HH,3): [s.lin([(x,y),(x+int(s.r.integers(5,26)),y)],.3+.5*s.r.random()) for x in s.r.integers(0,WW,int(7*k))]
def gelo(m): m.estrelas(110,130); m.lua(205,52,17); m.cam(m.ruido(128,24,1.2,3,True),.28); m.cam(m.ruido(152,14,1.8,8,True),.18); m.cam(m.ruido(180,3,.7,2),.5,1.2); [m.pol([(x-4,y),(x-1,y-h),(x+2,y-h*.55),(x+5,y)],.55,1.) for x,y,h in ((70,196,22),(96,204,34),(214,200,28),(240,208,40),(166,222,16))]; m.pontos(60,20,230,1.9)
def ermo(m): m.lua(120,66,26,.5); m.cam(m.ruido(150,5,.8,4),.2); m.cam(m.ruido(172,5,1.,9),.12); [ (m.lin([(x,y),(x+t,y-h)],.95,2),) for x,y,h,t in ((60,190,34,7),(98,182,22,-4),(140,196,44,9),(196,186,28,5),(226,200,48,-9),(258,190,30,3))]; m.cam(m.ruido(202,4,1.5,3),.06,.7); [m.lin([(x,212+int(m.r.integers(16))),(x+int(m.r.integers(2,6)),200+int(m.r.integers(10)))],.6) for x in m.r.integers(0,WW,120)]
def vulcao(m): m.cam(np.minimum(m.ruido(150,6,1.,3,True),70+np.abs(X-160)*.72+m.ruido(0,2,3,2)),.2); m.d.polygon([(148,72),(172,72),(166,84),(176,112),(160,96),(150,128),(152,92)],fill=mx(m.c,'#FFFFFF',.35)); m.cam(m.ruido(182,8,1.4,6,True),.1); [m.lin([(x,200),(x+8,214),(x+2,239)],1.2,2) for x in (40,120,190,270)]; m.pontos(120,10,170,1.7)
def mata(m): m.lua(190,58,20); m.cam(m.ruido(140,9,2.,3),.22); [m.ram(x,235,-1.57+t,l,5,4) for x,t,l in ((92,.1,54),(224,-.12,60),(30,.1,50),(292,-.1,50))]; m.cam(m.ruido(204,4,2.,5),.07,.8)
def neve(m): m.estrelas(60); m.lua(116,50,18); m.cam(m.ruido(140,12,1.,2),.35); m.cam(m.ruido(176,5,.8,5),.55,1.3)
def nevada(m):
    neve(m)
    for x,y,k in ((86,186,1.),(222,184,1.2),(250,196,1.5),(62,204,1.4),(20,190,1.2),(292,188,1.1)): [m.pol([(x-q*k,y-i*10*k),(x,y-(i*10+15)*k),(x+q*k,y-i*10*k)],.3,1.1) for i,q in enumerate((13,10,7))]
    m.pontos(150,5,235,2.)
def predios(m):
    m.estrelas(40,200)
    for i in range(9): y=i*30-6; l=[150,96,128,70,110,84,140,100,120][i]; m.pol([(0,y),(l-20,y),(l-20,y+23),(0,y+23)],.16,.9); [m.d.rectangle([a,b,a+4,b+3],fill=mx(m.c,'#FFFFFF',.35) if m.r.random()>.45 else mx('#030716',m.c,.35)) for a in range(8,l-30,9) for b in (y+4,y+13)]
    for i in range(9): y=i*30-18; l=[90,130,76,120,100,140,80,124,96][i]; m.pol([(WW,y),(WW-l+34,y),(WW-l+34,y+22),(WW,y+22)],.12,.8); [m.d.rectangle([a,b,a+4,b+3],fill=mx(m.c,'#FFFFFF',.3) if m.r.random()>.5 else mx('#030716',m.c,.3)) for a in range(WW-l+42,WW-4,9) for b in (y+4,y+13)]
def lanternas(m): m.cam(m.ruido(164,5,1.,3),.16); [ (m.lin([(x,0),(x,y)],.5),m.d.ellipse([x-r-3,y-3,x+r+3,y+r*2+7],fill=mx('#0A1638',m.c,.4)),m.d.ellipse([x-r,y,x+r,y+r*2+4],fill=mx(m.c,'#FFFFFF',.32)),[m.lin([(x-r+1,y+q),(x+r-1,y+q)],.8) for q in range(4,r*2+2,4)]) for x,y,r in ((66,60,7),(98,30,9),(132,76,6),(164,42,8),(196,84,6),(218,36,10),(250,66,7),(30,40,8),(286,50,8))]; m.cam(m.ruido(200,4,1.5,6),.07,.9)
def glicinia(m):
    m.lua(160,70,24,.6); m.cam(m.ruido(178,5,1,3),.2); m.lin([(0,20),(WW,14)],.9,3)
    for x in range(4,WW,9): l=int(40+34*abs(math.sin(x*.7))+m.r.integers(20)); [m.d.rectangle([x+(q:=int(m.r.integers(-3,4)*(1-y/(l+20)))),18+y,x+q+2,19+y],fill=mx('#0A1638',m.c,.5+.5*m.r.random()) if m.r.random()>.3 else mx(m.c,'#FFFFFF',.5)) for y in range(0,l,2)]
    m.pontos(50,90,230,1.5)
def penhasco(m): m.estrelas(60); m.cam(np.where(X<118,60+m.ruido(0,3,2,2),200)+0.,.2); m.cam(np.where(X>204,84+m.ruido(0,3,2,5),210)+0.,.14); [m.pol([(112+i*3,212-i*18),(206-i*3,212-i*18),(206-i*3,HH),(112+i*3,HH)][:4],.08+.03*i,.9) for i in range(5)][::-1]; m.lua(160,66,18)
def estatuas(m): m.cam(m.ruido(150,8,1.,3),.18); m.cam(m.ruido(186,3,1.,5),.1); [ (m.d.ellipse([x-5*k,y-30*k,x+5*k,y-19*k],fill=mx('#030716',m.c,.34),outline=mx('#0A1638',m.c,1)),m.pol([(x-8*k,y),(x-6*k,y-15*k),(x-3*k,y-19*k),(x+3*k,y-19*k),(x+6*k,y-15*k),(x+8*k,y)],.26,1),m.pol([(x-6*k,y-17*k),(x+6*k,y-17*k),(x+4*k,y-11*k),(x-4*k,y-11*k)],.75,1.)) for x,y,k in ((118,186,.8),(202,186,.8),(92,202,1.2),(228,202,1.2),(60,226,1.8),(262,226,1.8))]; m.pontos(30,30,150,1.4)
def colmeia(m):
    for j in range(-1,12):
        for i in range(-1,14): x=i*26+(j%2)*13; y=j*22; r=13; v=m.r.random(); p=[(x+r*math.sin(a),y-r*math.cos(a)) for a in np.arange(6)*math.pi/3]; m.pol(p,.10+.55*(v>.8)*v+.02*j,.55+.4*v)
def mar(m): m.estrelas(70); m.lua(160,60,22); m.agua(128,1.2); [m.pol([(e*(-60)+160,HH),(e*(-70)+160,190),(e*(-46)+160,158),(e*(-20)+160,150),(e*(-10)+160,160),(e*(-20)+160,162),(e*(-34)+160,176),(e*(-36)+160,HH)],.4,1.3) for e in (1,-1)]
def dunas(m): m.lua(206,54,16,.6); [m.cam(m.ruido(b,a,k,q),f,1.) for b,a,k,q,f in ((140,9,.7,3,.36),(164,10,.8,7,.26),(190,9,.6,1,.16),(214,7,.9,4,.08))]; m.pontos(160,30,180,1.4)
def ameixeira(m): m.lua(200,60,22,.6); m.cam(m.ruido(170,6,1,3),.2); m.ram(100,212,-1.35,50,7,4,5); m.ram(262,216,-1.75,42,6,3,5); m.cam(m.ruido(206,3,1,5),.08); m.pontos(60,80,235,1.6,2)
def arvore(m): m.estrelas(50); m.cam(m.ruido(176,6,1,3),.22); m.d.ellipse([88,24,232,136],fill=mx('#0A1638',m.c,.28)); m.ram(160,206,-1.57,46,10,5,5); m.cam(m.ruido(202,3,1,5),.1)
def chuva(m): m.cam(m.ruido(150,14,.8,3),.2); [m.pol(p,.1,.9) for p in ([(100,150),(220,150),(204,136),(178,126),(160,118),(142,126),(116,136)],[(114,150),(206,150),(206,196),(114,196)],[(88,196),(232,196),(238,206),(82,206)])]; m.d.rectangle([150,164,170,196],fill=mx(m.c,'#FFFFFF',.25)); m.cam(m.ruido(206,2,1,5),.07); [m.lin([(x,y),(x-3,y+11)],.65) for x,y in zip(m.r.integers(0,WW,170),m.r.integers(0,HH,170))]
def torii(m): m.lua(160,84,30,.6); m.cam(m.ruido(160,7,1,3),.2); m.agua(182,.8); [m.pol(p,.22,1.2) for p in ([(108,96),(114,96),(110,206),(100,206)],[(206,96),(212,96),(220,206),(210,206)],[(100,108),(220,108),(220,115),(100,115)],[(86,84),(160,90),(234,84),(230,98),(90,98)])]; m.pontos(50,10,230,1.5,2)
def lago(m): m.lua(118,54,16); m.cam(m.ruido(126,16,.9,3),.24); m.agua(150); [ (m.d.ellipse([x-r,y-r*.3,x+r,y+r*.3],fill=mx('#030716',m.c,.42),outline=mx('#0A1638',m.c,1)), m.pol([(x-5,y-2),(x-7,y-9),(x-2,y-6),(x,y-13),(x+2,y-6),(x+7,y-9),(x+5,y-2)],.8,1.)) for x,y,r in ((88,184,16),(216,176,13),(156,206,20),(250,216,22),(48,222,20))]
def rio(m): m.estrelas(60); m.lua(200,46,14); m.cam(m.ruido(120,16,1.,6,True),.25); m.cam(m.ruido(150,8,1.2,3),.16); t=np.linspace(0,1,40); a=[(150+34*math.sin(q*7)*(.3+q)-q*60,150+q*90) for q in t]; b=[(156+34*math.sin(q*7)*(.3+q)+q*60,150+q*90) for q in t]; m.pol(a+b[::-1],.55,1.4); [m.lin([(x,y),(x+9,y)],1.4) for x,y in ((140,176),(168,196),(128,214),(180,226),(156,186))]
def invertido(m): p=m.ruido(150,6,1.4,3); m.cam(p,.2); [m.pol([(x,178),(x,178-h),(x+7,178-h-7),(x+14,178-h),(x+14,178)],.12,.9) for x,h in ((70,34),(96,54),(128,40),(170,60),(206,38),(236,50))]; m.cam(m.ruido(180,2,1,2),.08); q=m.i.crop((0,120,WW,HH)).transpose(Image.ROTATE_180); m.i.paste(q,(0,0)); m.d=ImageDraw.Draw(m.i); m.lin([(0,120),(WW,120)],1.5)
def capim(m,lu=True): m.estrelas(90); lu and m.lua(212,50,18); m.cam(m.ruido(152,6,.7,3),.24); m.cam(m.ruido(182,4,.7,5),.12); [m.lin([(x,HH),(x+4,y+14),(x+13+int(m.r.integers(6)),y)],.45+.55*m.r.random()) for x,y in zip(m.r.integers(-10,WW,190),m.r.integers(168,214,190))]
def noite(m): capim(m,False); m.lua(116,60,24); m.pontos(26,110,200,2.,2)
def montanha(m): m.lua(160,56,24,.5); [m.pol([(x-w,HH),(x-w*.35,y+h*.4),(x-w*.16,y+4),(x,y),(x+w*.2,y+7),(x+w*.38,y+h*.45),(x+w,HH)],f,1.) for x,y,w,h,f in ((104,84,62,100,.3),(222,72,70,110,.24),(160,112,64,90,.12))]; [m.lin([(x,y),(x+l,y)],.8,3) for x,y,l in ((20,140,90),(180,126,100),(90,170,130),(220,186,80),(0,196,90))]; m.cam(m.ruido(214,4,2,3),.06)
def pilares(m): m.cam(m.ruido(150,10,1.,3),.2); [m.pol([(x,HH),(x+2,y),(x+w-3,y-6),(x+w,HH)],.1+.04*(i%3),.95) for i,(x,y,w) in enumerate(((20,90,22),(62,60,26),(108,118,18),(190,104,20),(222,50,28),(268,84,24)))]; m.lua(160,70,16); m.cam(m.ruido(208,4,2,5),.06)
def junco(m): m.lua(196,60,20); m.cam(m.ruido(128,6,1,3),.22); m.agua(142); [ (m.lin([(x,HH),(x+3,y)],.8),m.d.rectangle([x+2,y,x+4,y+13],fill=mx('#030716',m.c,.6))) for x,y in zip(m.r.integers(0,WW,46),m.r.integers(120,190,46))]
def bambu(m): m.lua(160,70,26,.5); [ (m.d.rectangle([x,0,x+w,HH],fill=mx('#030716',m.c,f)),m.lin([(x,0),(x,HH)],.95*f+.35),[m.lin([(x-1,y),(x+w+1,y)],.9) for y in range(int(m.r.integers(30)),HH,34)]) for x,w,f in ((18,6,.3),(44,9,.2),(78,5,.35),(98,8,.18),(212,6,.32),(234,10,.16),(262,6,.3),(288,9,.2))]; [m.lin([(x,y),(x+11,y+5)],.9) for x,y in zip(m.r.integers(0,WW,70),m.r.integers(0,120,70))]; m.cam(m.ruido(214,3,1,5),.07)
def nuvens(m): [ [m.d.ellipse([x-r,y-r*.6,x+r,y+r*.6],fill=mx('#030716',m.c,.14+.1*q),outline=mx('#0A1638',m.c,.5+.2*q)) for x,y,r in zip(m.r.integers(-10,WW,14),m.r.integers(20+q*34,50+q*38,14),m.r.integers(18,38,14))] for q in range(3)]; m.cam(m.ruido(182,14,1.,6,True),.08); m.pontos(30,120,230,1.6)
def bosque(m): m.estrelas(50); m.lua(116,46,15); m.cam(m.ruido(168,7,.8,3),.24); [ (m.lin([(x,y),(x,y-24*k)],.9,2),m.d.ellipse([x-13*k,y-46*k,x+13*k,y-20*k],fill=mx('#030716',m.c,.42),outline=mx('#0A1638',m.c,1)),[m.d.point((x+a,y-34*k+b),fill=mx(m.c,'#FFFFFF',.7)) for a,b in m.r.integers(-7,8,(7,2))]) for x,y,k in ((84,182,1.),(214,180,1.1),(248,204,1.5),(58,210,1.6),(20,186,1.1),(292,190,1.2))]; m.cam(m.ruido(208,3,1.2,5),.1)
def espelhos(m): m.agua(178,1.); [ (m.pol([(x,y-40*k),(x+22*k,y),(x,y+40*k),(x-22*k,y)],.3+.3*k,1.3),m.lin([(x-10*k,y),(x,y-22*k)],1.7),m.lin([(x+2*k,y+18*k),(x+9*k,y+4*k)],1.4)) for x,y,k in ((62,84,.7),(98,120,.95),(160,64,.6),(222,120,.95),(258,84,.7),(20,120,.8),(296,120,.8),(160,150,.5))]
def tinta(m): m.i.paste(Image.new('RGBA',(WW,HH),mx('#050A1C',m.c,.30))); m.d=ImageDraw.Draw(m.i); [m.d.ellipse([160+92*math.cos(a)-r,116+74*math.sin(a)-r,160+92*math.cos(a)+r,116+74*math.sin(a)+r],fill=mx('#02040C',m.c,.04)) for a,r in ((q*.02-1.2,10*(1-q/330)+2) for q in range(280))]; [m.lin([(160+(92+d)*math.cos(q*.05-1.2),116+(74+d)*math.sin(q*.05-1.2)),(160+(92+d)*math.cos(q*.05-1.12),116+(74+d)*math.sin(q*.05-1.12))],.9) for q in range(0,110) for d in (-10*(1-q/130)-2,10*(1-q/130)+2)]; m.pontos(70,20,230,1.3)
# key: name, phrase, tint, light tint, world, era
Z=dict(
 benihime=('Benihime','A princesa carmesim','#F0304E','#FF9AA6',None,1), senbonzakura=('Senbonzakura','As mil cerejeiras','#E0559A','#FFB7D6',None,1),
 hyorinmaru=('Hyōrinmaru','O dragão de gelo','#58C8F0','#C8F4FF',gelo,2), nozarashi=('Nozarashi','Gasta pelo tempo','#D8B060','#FFE8B0',ermo,2), ryujin_jakka=('Ryūjin Jakka','A chama mais antiga','#FF6A28','#FFC890',vulcao,2),
 zabimaru=('Zabimaru','O babuíno e a serpente','#D05858','#FFB8A8',mata,1), sode_no_shirayuki=('Sode no Shirayuki','A manga da neve branca','#A8D8F8','#F0FAFF',nevada,1), zangetsu=('Zangetsu','A lua que corta','#6090F0','#C0D8FF',predios,1),
 hozukimaru=('Hōzukimaru','O demônio da lanterna','#F07838','#FFD0A0',lanternas,2), fuji_kujaku=('Fuji Kujaku','O pavão da glicínia','#A078F0','#E0D0FF',glicinia,2), tenken=('Tenken','O castigo do céu','#B8A060','#F0E0B0',penhasco,2), ashisogi_jizo=('Ashisogi Jizō','O Jizō que corta os pés','#C060C0','#F8C0F0',estatuas,2), suzumebachi=('Suzumebachi','A vespa','#F0C030','#FFF0A0',colmeia,2),
 sogyo_no_kotowari=('Sōgyo no Kotowari','A lei dos peixes gêmeos','#40B0E0','#B8F0FF',mar,2), haineko=('Haineko','A gata de cinza','#B098A8','#F0E0E8',dunas,2), tobiume=('Tobiume','A ameixeira que voa','#F080A0','#FFD0DC',ameixeira,2), wabisuke=('Wabisuke','Quem pede perdão','#6890B0','#C8E0F0',chuva,2), katen_kyokotsu=('Katen Kyōkotsu','Flores sobre os ossos','#E06080','#FFC8D0',torii,2), minazuki=('Minazuki','O mês sem água','#48C080','#C0FFD8',lago,2), nejibana=('Nejibana','A flor em espiral','#4890F0','#C0E0FF',rio,2),
 sakanade=('Sakanade','O mundo ao contrário','#D8A0D0','#FFE0F8',invertido,3), tachikaze=('Tachikaze','O vento que corta','#90C8A8','#E0FFF0',capim,3), kinshara=('Kinshara','A árvore dourada','#F0B840','#FFF0B0',arvore,3), tengumaru=('Tengumaru','O tengu da montanha','#E05038','#FFC0A8',montanha,3), kubikiri_orochi=('Kubikiri Orochi','A serpente gigante','#C84848','#FFB8B0',pilares,3), haguro_tonbo=('Haguro Tonbo','A libélula negra','#5078D0','#C0D0FF',junco,3), kazeshini=('Kazeshini','O vento da morte','#7088A8','#D0E0F0',noite,3), gegetsuburi=('Gegetsuburi','Pesada como ferro','#C89848','#FFE0A8',montanha,3),
 shinso=('Shinsō','A lança divina','#A0C8D8','#F0FCFF',bambu,5), suzumushi=('Suzumushi','O grilo que canta','#70B860','#D8FFC8',noite,5), gonryomaru=('Gonryōmaru','O espírito severo','#D8D050','#FFFFC0',nuvens,5), sanpo_kenju=('Sanpo Kenjū','A fera dos três passos','#F090B8','#FFE0EC',bosque,8), hakkyoken=('Hakkyōken','Os oito espelhos','#E8D060','#FFFFD0',espelhos,8), ichimonji=('Ichimonji','Uma só pincelada','#A8B0C8','#FFFFFF',tinta,8))
TODAS=list(Z) # the other 29 stay in the drawer
ORD=['benihime','senbonzakura','hyorinmaru','ryujin_jakka','nozarashi']; PRONTAS=('benihime','senbonzakura'); _w={}
def mundo(n):
    "315x240 art (sleeping) or the mod's own painted world (available)"
    if n not in _w:
        if n in PRONTAS: i=im(f'missions/{n}/background.png').convert('RGB'); f=dict(benihime=404,senbonzakura=396)[n]; w=i.height*WW/HH; _w[n]=i.crop((round(f-w/2),0,round(f+w/2),i.height))
        else: m=M(Z[n][2],sum(map(ord,n))); Z[n][4](m); _w[n]=m.i.convert('RGB')
    return _w[n]
def borda(w,h,cor,lig,ativa,e=3):
    "card frame in the window language, drawn at 1/3 and scaled: chamfered corners, neon line in the card's tint, red cuts on opposite corners"
    ww,hh=round(w/e),round(h/e); s=TI.P(ww,hh); c=9; p=[(c+1,2),(ww-c-1,2),(ww-2,c+1),(ww-2,hh-c-1),(ww-c-1,hh-2),(c+1,hh-2),(2,hh-c-1),(2,c+1)]; d=TI.poli(s,p); k=.5+.4*np.sin((s.X+s.Y)/29)
    s.put((d<1.9)&(d>-6),TI.OUT); s.put((d<0)&(d>-2.1),cor if ativa else mx(cor,'#0A1638',.45)); s.put((d<0)&(d>-2.1)&(k>.62),lig if ativa else mx(cor,'#0A1638',.15)); s.put((d<-3.3)&(d>-4.3),mx(cor,'#04081A',.5)); 
    fora=d>1.9
    for a,b in ((0,1),(1,0)): # corner tabs
        q=lambda x,y:((ww-x if a else x),(hh-y if b else y)); t=[q(3,34),q(3,12),q(12,3),q(38,3),q(33,9),q(15,9),q(9,15),q(9,29)]; z=TI.poli(s,t); s.put(z<1,TI.OUT); s.put(z<0,cor if ativa else mx(cor,'#0A1638',.5)); s.put(z<-1.2,'#04081A')
        for i in range(3): x=16+i*6; r=TI.poli(s,[q(x,4.2),q(x+3.6,4.2),q(x+2,7.8),q(x-1.6,7.8)]); s.put(r<0,TI.RED if ativa else '#6A1830')
    i=s.img().resize((w,h),0); mk=Image.fromarray(((~fora)*255).astype(np.uint8)).resize((w,h),0); return i,mk
_k={}
def texto(t,k,cor,maxw=999):
    "game text on transparent background; k = screen px per font px"
    c=C.T(Image.new('RGBA',(1400,160))); c.text(t,10,6,cor,k/C.S if hasattr(C,'S') else k/1.342,sh=True); b=c.im.getbbox(); i=c.im.crop(b); return i if i.width<=maxw else i.resize((maxw,round(i.height*maxw/i.width)),Image.LANCZOS)
def nome(t,alt,maxw):
    i=Image.new('RGBA',(TI.W,TI.H)); TI.letras(i,t,240,20,22); b=i.getbbox(); L=TI.W; g=Image.new('RGBA',(4*480,4*72))
    k=22/TI.TH; x=40
    for q in t:
        if q=='j': x-=14
        if q in TI.TF: m=TI.TF[q][0]; g.alpha_composite(m.resize((max(1,round(m.width*k*4)),max(1,round(m.height*k*4))),Image.LANCZOS),(round(x),80)); x+=(TI.TF[q][1]*k-22*.12)*4
        else: x+=22*.36*4
    g=g.crop(g.getbbox()); f=min(alt/88,maxw/g.width); return g.resize((round(g.width*f),round(g.height*f)),Image.LANCZOS)
def carta(n,h=486,foco=True):
    if (n,h,foco) in _k: return _k[n,h,foco]
    w=round(h*.68); nm,fr,cor,lig,_,era=Z[n]; on=n in PRONTAS; o=Image.new('RGBA',(330,486)); m=mundo(n); 
    if on: e=486/m.height; m=m.resize((round(m.width*e),486),0); m=m.crop(((m.width-330)//2,0,(m.width+330)//2,486)).convert('RGBA')
    else: q=m.resize((WW*3,HH*3),0).resize((473,360),Image.LANCZOS).crop((71,0,401,360)); m=Image.new('RGBA',(330,486),(4,8,24,255)); m.paste(q,(0,0))
    v=np.zeros((486,330,4),np.uint8); v[...,:3]=(4,8,24); yy=np.linspace(0,1,486)[:,None]; v[...,3]=(np.maximum((.16-yy)/.16,0)*150+np.clip((yy-.62)/.14,0,1)*242).clip(0,242); m.alpha_composite(Image.fromarray(v,'RGBA')) if 0 else None
    a=E.img(n,17); y0=26 if n not in('zangetsu','nozarashi','hakkyoken') else 14; x0=165-a.width//2+dict(benihime=6).get(n,0); 
    t=C.T(m); C.luz(t,a,x0,y0,cor if on else mx(cor,'#0A1638',.3),r=16,a=1. if on else .75); 
    if not on: q=np.array(a).astype(float); L=q[...,:3].mean(-1,keepdims=True); q[...,:3]=(q[...,:3]*.95+L*.05)*.88+rgb(cor)*.05; a=Image.fromarray(q.clip(0,255).astype(np.uint8),'RGBA')
    z=Image.new('L',(a.width+12,a.height+12)); z.paste(a.split()[3].point(lambda v:255 if v>90 else 0),(6,6)); 
    if not on: t.im.paste(tuple(int(v) for v in rgb(cor)),(x0-6,y0-6),z.filter(ImageFilter.MaxFilter(7)))
    t.im.paste((4,6,18),(x0-6,y0-6),z.filter(ImageFilter.MaxFilter(3 if not on else 5))); t.im.alpha_composite(a,(x0,y0)); m=t.im; m.alpha_composite(Image.fromarray(v,'RGBA'))
    N_=nome(nm,34,276); m.alpha_composite(N_,(165-N_.width//2,392-N_.height//2)); F_=texto(fr,2.0,lig if on else '#A9B8CC',284); m.alpha_composite(F_,(165-F_.width//2,424))
    if not on: # the seal: a navy ribbon with red cuts, not a padlock over a grey card
        s=TI.P(116,22); d=TI.peca(s,[(8,4),(108,4),(114,11),(108,18),(8,18),(2,11)],1.3,inner=False,cor=cor); [TI.corte(s,TI.par(x,8.4,3,5,q)) for x,q in ((12,-1.5),(18,-1.5),(95,1.5),(101,1.5))]; r=s.img().resize((348,66),0).crop((9,0,339,66)); b=texto('EM BREVE',2.6,'#F6FFFF'); r.alpha_composite(b,(165-b.width//2,33-b.height//2)); m.alpha_composite(r,(0,300))
    B_,mk=borda(330,486,cor,lig,on); m.alpha_composite(B_); o.paste(m,(0,0),mk); 
    if h!=486: o=o.resize((w,h),Image.LANCZOS)
    _k[n,h,foco]=o; return o
if __name__=='__main__':
    o=Image.new('RGB',(9*232+10,4*346+10),'#0B1020')
    for i,n in enumerate(ORD): c=carta(n,336); o.paste(c,(8+i%9*232,8+i//9*346),c)
    o.save(AQUI+'/tmp/cartas.png'); carta('hyorinmaru').save(AQUI+'/tmp/c1.png')
