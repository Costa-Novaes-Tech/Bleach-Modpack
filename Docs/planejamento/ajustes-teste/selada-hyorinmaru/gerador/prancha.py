from PIL import Image,ImageDraw,ImageFont
import os,math
B='/tmp/claude-0/s/306187717434/scratchpad/selada-hyorinmaru/';D='/usr/share/fonts/truetype/dejavu/';A=Image.open('/home/user/Bleach-Modpack/Docs/planejamento/ajustes-teste/selada-hyorinmaru-antes.jpg').convert('RGB');AG=Image.open(B+'../cap14/hyorinmaru.png').convert('RGB')
def F(n,b=False): return ImageFont.truetype(D+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),n)
BG=(18,20,27);CARD=(28,32,42);TX=(238,240,240);SO=(174,182,194);W=1960;M=24
P=Image.new('RGB',(W,9600),BG);d=ImageDraw.Draw(P)
def fit(i,w,h): r=max(w/i.width,h/i.height);i=i.resize((round(i.width*r),round(i.height*r)),Image.LANCZOS);x=(i.width-w)//2;y=(i.height-h)//2;return i.crop((x,y,x+w,y+h))
def hud(i):
    """Where the bar of the mod sits: what is under it does not count as seen."""
    w,h=i.size;q=ImageDraw.Draw(i,'RGBA');x0,x1,y0,y1=.24*w,.775*w,.862*h,.985*h;s=(y1-y0)*.78;q.polygon([(x0+s*.12,y0),(x1-s*.1,y0),(x1,y1),(x0-s*.1,y1)],fill=(16,18,26,150))
    for k in range(4): a=x0+s*.15+k*s*1.17;q.rectangle((a,y0+s*.02,a+s,y0+s*1.02),fill=(20,34,52,235),outline=(150,190,215,255),width=max(1,w//260))
    for k in range(5): a=x0+s*5.1+k*s*.62;q.rectangle((a,y0+s*.3,a+s*.55,y0+s*.9),fill=(22,26,36,220),outline=(70,80,96,255))
    c=(w/2,h/2);l=h*.017;q.line((c[0]-l,c[1],c[0]+l,c[1]),fill=(255,255,255,230),width=max(1,w//300));q.line((c[0],c[1]-l,c[0],c[1]+l),fill=(255,255,255,230),width=max(1,w//300));return i
def im(n,w,h=None,bar=None):
    i=Image.open(B+'p/'+n+'.png').convert('RGB');i=fit(i,w,h or round(i.height*w/i.width));bar='fp' in n or n[-1]=='f' or n[:3]=='red' or n[:5]=='nevef' if bar is None else bar;return hud(i) if bar else i
def wrap(x,y,t,f,c,w):
    for par in t.split('\n'):
        l=''
        for p in par.split(' '):
            if d.textlength((l+' '+p).strip(),font=f)>w: d.text((x,y),l,font=f,fill=c);y+=int(f.size*1.34);l=p
            else: l=(l+' '+p).strip()
        d.text((x,y),l,font=f,fill=c);y+=int(f.size*1.34)
    return y
def tag(x,y,t): q=d.textlength(t,font=F(16,1));d.rectangle((x,y,x+q+12,y+23),fill=BG);d.text((x+6,y+2),t,font=F(16,1),fill=TX)
C={1:(126,200,186),2:(196,216,236),3:(236,244,250),4:(222,190,122)}
y=20;d.text((M,y),'Hyōrinmaru selada: espada, pressa e frio',font=F(39,1),fill=TX);y+=56
y=wrap(M,y,'Nada de dragão, corrente ou cristal: isso é da Shikai. A selada só tem o frio que escapa dele: geada fina que assenta no que já existe, ar branco e bafo. Cada técnica tem um desenho só: uma linha reta, um leque varrido, o próprio corpo e um empurrão. Dano, custo, recarga, alcance e tempo do dano são os de hoje. "Hoje" é gravação do jogo; o resto é desenho nosso. A barra escura marca onde fica a do mod.',F(21),SO,W-2*M)+12
T=[(1,'1. Saque das Costas','A mão vai às costas, a bainha se desfaz em lascas verdes e a lâmina longa desce. O corte segue reto pelo chão e deixa geada.','cap. 130 e 131, ep. 47',[('Preparo','ticks 0 a 4','mão no cabo, nas costas; corpo baixo'),('Saída','ticks 4,4 a 6','a bainha se desfaz; a lâmina desce'),('Acerto','tick 6','corta quem está na linha'),('Fim','até o tick 46','ele se recompõe; a geada derrete')]),
(2,'2. Corte Amplo','Duas mãos, o corpo inteiro no golpe, da esquerda para a direita. O ar frio varre o chão num leque aberto.','cap. 593, ep. 48',[('Preparo','ticks 0 a 4','enrola o corpo; lâmina baixa à esquerda'),('Saída','ticks 4 a 6','o leque abre junto com a lâmina'),('Acerto','tick 6','corta todos dentro do leque'),('Fim','até o tick 43','braço aberto; fica a geada varrida')]),
(3,'3. Revestimento de Geada','Ele solta o frio que costuma segurar. A geada sobe pela lâmina, pelo braço e pelo corpo. Na lâmina, ela é o relógio.','cap. -16, ep. 48',[('Preparo','ticks 0 a 3','abre a espada para o lado; já protege'),('Geada','ticks 1 a 13','cobre a lâmina, a manga e os ombros'),('Golpe','quando vier','a geada estala e segura parte do dano'),('Fim','ticks 113 a 120','a lâmina está limpa; o resto cai')]),
(4,'4. Choque Frio','Lâmina atravessada, a outra mão no aço, e o corpo empurra. O frio passa do aço para um inimigo só. Não corta.','cap. 200 e 593, ep. 48',[('Preparo','ticks 0 a 4','lâmina atravessada, duas mãos'),('Saída','ticks 5,2 a 6','empurra; o ar vai no molde da lâmina'),('Acerto','tick 6','bate no mais próximo, até 5 blocos'),('Preso no frio','até o tick 66','geada no corpo; derrete das pontas')])]
HO={1:'O braço levanta. O alvo pisca vermelho.',2:'Igual ao 1: não dá para saber qual foi.',3:'Por dentro, nada muda por 6 segundos. De fora, uns flocos.',4:'O alvo recua um passo. Nada mostra o frio.'}
L=346;cw=(W-2*M-L-5*10)//4;ch=round(cw*480/760);hh=round((L-20)*216/384)
def head(t):
    global y;d.text((M,y),t,font=F(29,1),fill=TX);y+=44
for te,nome,des,fo,cap in T:
    cor=C[te];top=y;H=98+2*ch+72;d.rectangle((M-10,y,W-M+10,y+H),fill=CARD);d.rectangle((M-10,y,M-2,y+H),fill=cor);d.text((M+10,y+11),nome,font=F(30,1),fill=cor);d.text((M+10,y+53),des,font=F(20),fill=TX);s='Obra: '+fo;d.text((W-M-8-d.textlength(s,font=F(18)),y+18),s,font=F(18),fill=SO);y+=94
    x=M+10;d.text((x,y),'HOJE',font=F(21,1),fill=SO)
    for v in (0,1): yy=((te-1)*2+v)*242+26;P.paste(fit(A.crop((3*384,yy,3*384+383,yy+215)),L-20,hh),(x,y+32+v*(hh+6)))
    wrap(x,y+46+2*hh,HO[te],F(18),SO,L-24)
    for i,(a,b,c) in enumerate(cap):
        x=M+L+10+i*(cw+10);d.text((x,y),a,font=F(21,1),fill=cor);d.text((x+d.textlength(a+'  ',font=F(21,1)),y+2),b,font=F(19),fill=TX);P.paste(im(f'm{te}_fp_{i}',cw,ch),(x,y+32));P.paste(im(f'm{te}_lado_{i}',cw,ch,False),(x,y+38+ch));d.text((x,y+43+2*ch),c,font=F(17),fill=SO)
    for xx,o in ((M+10,hh+6),(M+L+10,ch+6)): tag(xx,y+32,'1ª pessoa');tag(xx,y+32+o,'de lado')
    y=top+H+16
# how much ice
head('Escolha 1: quanto gelo a espada selada pode ter?')
y=wrap(M,y,'Criança, dormindo e sem espada, ele já cobriu de geada a coberta da avó (cap. -16). Mas nas lutas com a espada selada (cap. 101, 131, 200, 329) o mangá não desenha gelo nenhum. Ice sólido só aparece depois da liberação (cap. 132).'.replace('Ice sólido','Gelo sólido'),F(20),SO,W-2*M)+8
w3=(W-2*M-32)//3;h3=round(w3*.62);e=0
for k,(n,ti,tx) in enumerate((('op1_A','A. Só frio (recomendo)','Geada fina, que só existe grudada em alguma coisa, ar branco e bafo. Nada passa da altura do tornozelo.'),('op1_B','B. Só aço','O que o mangá mostra nas lutas. É o mais fiel, mas a 3 e a 4 ficam sem ter o que mostrar, e nada diz que é a espada de gelo.'),('op1_C','C. Gelo no chão','Lê muito bem, mas é a Shikai. Quando ela chegar, não há salto.'))):
    x=M+k*(w3+16);P.paste(im(n,w3,h3,False),(x,y));sm=im(n+'f',250,150);d.rectangle((x+w3-258,y,x+w3,y+158),fill=C[1] if k==0 else SO);P.paste(sm,(x+w3-254,y+4));d.text((x,y+h3+9),ti,font=F(24,1),fill=C[1] if k==0 else TX);e=max(e,wrap(x,y+h3+44,tx,F(19),TX if k==0 else SO,w3-14))
y=e+14
d.text((M,y),'O salto que precisa sobrar (Shikai e Bankai são gravações do mod)',font=F(22,1),fill=TX);y+=34
gb=Image.open(B+'ver/b_1.8.png').convert('RGB').crop((642,30,1278,346));gd=Image.open(B+'ver/d_1.3.png').convert('RGB').crop((642,0,1278,340));hs=round(w3*.50)
for k,(i,c) in enumerate(((im('m2_lado_2',w3,hs,False),'Selada: a maior das quatro'),(fit(gb,w3,hs),'Shikai: um golpe comum, gelo azul e grosso'),(fit(gd,w3,hs),'Bankai'))): x=M+k*(w3+16);P.paste(i,(x,y));d.text((x,y+hs+6),c,font=F(19),fill=SO)
y+=hs+48
w2=(W-2*M-16)//2;h2=round(w2*.50)
def opt(t,q,a,b,c,sm=(372,214),pos='br',bar=True):
    global y;head(t);y=wrap(M,y,q,F(20),SO,W-2*M)+8;e=0
    for k,(n,ti,tx,rec) in enumerate((a,b)):
        x=M+k*(w2+16);P.paste(im(n,w2,h2,False),(x,y));sw,sh=sm;q=im(n+'f',sw,sh,bar);px=x+(0 if pos=='bl' else w2-sw-8);py=y+(h2-sh-8 if pos[0]=='b' else 0);d.rectangle((px,py,px+sw+8,py+sh+8),fill=C[c] if rec else SO);P.paste(q,(px+4,py+4))
        d.text((x,y+h2+9),ti,font=F(24,1),fill=C[c] if rec else TX);e=max(e,wrap(x,y+h2+44,tx,F(19),TX if rec else SO,w2-16))
    y=e+26
opt('Escolha 2: onde ele carrega a espada?','Na obra é sempre nas costas, presa por uma faixa verde do ombro direito (cap. 101, 102, 130, 168, 170, 316). No mod está na cintura.',
 ('op2_A','A. Nas costas, com a faixa verde (recomendo)','É a silhueta dele. O Saque das Costas só faz sentido assim: a mão vai aonde a espada está. O mod já tem espada nas costas, na Nozarashi.',True),
 ('op2_B','B. Na cintura, como hoje','Não muda nada, mas a mão sobe às costas e a bainha está no quadril. O golpe 1 fica sem explicação.',False),1,bar=False)
opt('Escolha 3: o que mostra a proteção?','A regra é a mesma: 25% menos dano por 6 segundos.',
 ('op3_A','A. Geada no corpo e na lâmina (recomendo)','Vem da coberta da avó (cap. -16). Em primeira pessoa, a manga fica branca e a geada da lâmina recua da ponta até a guarda: quando some, acabou.',True),
 ('op3_B','B. Só a luz branca do reiatsu','É o que o anime mostra no ep. 48. Lê de noite, mas de dia some no céu, parece aura de qualquer personagem e não diz quanto falta.',False),3)
opt('Escolha 4: como é o golpe que só esfria?','A técnica 4 não corta: esfria e empurra um alvo.',
 ('op4_A','A. Empurrão com a lâmina (recomendo)','É como ele segura gente muito maior: outra mão ou antebraço atrás do aço (cap. 200 e 593). Empurrar não corta, e a regra também não.',True),
 ('op4_B','B. Estocada','Ele estoca no ep. 104. Aponta melhor o alvo, mas uma lâmina que vara alguém sem ferir parece erro. E cobre a mira.',False),4,(330,190),'bl')
# sword
head('A espada dele: hoje e na proposta')
y=wrap(M,y,'Cabo verde-azulado com losangos dourados, guarda em estrela de quatro pontas afiadas, lâmina mais longa que a dos outros, bainha verde. As cores são as do mangá colorido; no anime o cabo é lilás e a bainha, azul-escura.',F(20),SO,W-2*M)+8
hs=round(w3*.56)
for k,(i,c) in enumerate(((fit(AG.crop((1010,560,1260,792)).resize((1000,928),Image.NEAREST),w3,hs),'Hoje: cabo azul listrado, guarda em cruz grossa'),(im('esp_m',w3,hs,False),'Proposta: guarda em estrela, lâmina 3 pixels maior'),(im('esp_c',w3,hs,False),'Proposta: nas costas, com a faixa verde'))): x=M+k*(w3+16);P.paste(i,(x,y));d.text((x,y+hs+6),c,font=F(19),fill=SO)
y+=hs+52
n=(W-2*M-3*10)//4;nh=round(n*.60)
def row(t,fs):
    global y
    if t: d.text((M,y),t,font=F(24,1),fill=TX);y+=36
    for i,(f,c) in enumerate(fs): x=M+i*(n+10);P.paste(im(f,n,nh),(x,y));d.text((x,y+nh+4),c,font=F(18),fill=SO)
    y+=nh+40
row('Poses de perto',[('pos1a','1. a mão no cabo, nas costas'),('pos1b','1. a bainha se desfaz'),('pos1c','1. termina baixo, braço para trás'),('pos2a','2. corpo enrolado')])
row('',[('pos2b','2. termina aberto, base larga'),('pos3','3. a espada para o lado, o frio sobe'),('pos4a','4. a outra mão atrás da lâmina'),('pos4b','4. o corpo inteiro empurra')])
row('Visto pelo alvo',[('alvo1','1. a lâmina desce na sua direção'),('alvo2','2. o ar frio vem rente ao chão'),('alvo3','3. o seu golpe só solta geada'),('alvo4','4. um arco de ar vem até você')])
row('A 24 blocos (recorte aumentado)',[('longe1','1. uma linha, e o verde nas costas'),('longe2','2. o leque inteiro'),('longe3','3. ombros brancos e bafo, discreto'),('longe4','4. o choque no alvo')])
row('De noite',[('noite1','1. o verde some, a linha fica'),('noite2','2. o leque se lê bem'),('noite3','3. a geada recebe a luz do lugar'),('noite4','4. o alvo branco se destaca')])
row('Em bioma nevado: contorno azul-escuro, porque branco no branco some',[('neve1','1. as lascas verdes ajudam'),('neve2','2. os riscos escuros seguram'),('neve3','3. o contorno separa da neve'),('nevef1','1. por dentro')])
d.text((M,y),'Movimento reduzido',font=F(24,1),fill=TX);d.text((M+3*(n+10),y),'Paleta e ícones',font=F(24,1),fill=TX);y+=36
for i,(f,c) in enumerate((('red1','1. menos pó e lascas'),('red2','2. menos pó; o leque fica'),('red4','4. menos lascas de geada'))): x=M+i*(n+10);P.paste(im(f,n,nh),(x,y));d.text((x,y+nh+4),c,font=F(18),fill=SO)
x=M+3*(n+10);yy=y
for nm,cs in (('geada',('FBFDFF','D5E6F2','93B0C6','2C4862','14202E')),('bainha',('4B8F84','26544F','3F7A5C')),('espada',('2F6B66','B9995A','2F6A66')),('luz',('BFE4F7',))):
    d.text((x,yy+7),nm,font=F(16,1),fill=TX)
    for j,c in enumerate(cs): a=x+66+j*78;d.rectangle((a,yy,a+72,yy+26),fill=tuple(int(c[k:k+2],16) for k in (0,2,4)));d.text((a,yy+27),'#'+c,font=F(14),fill=SO)
    yy+=50
for i,q in enumerate(('front_cut','wide_cut','frost_armor','duel_control')): ic=Image.open(B+'ic/'+q+'.png').resize((72,72),0);P.paste(ic,(x+66+i*96,yy+6),ic)
y+=nh+42
P=P.crop((0,0,W,y));O='/home/user/Bleach-Modpack/Docs/planejamento/ajustes-teste/selada-hyorinmaru/';os.makedirs(O,exist_ok=True);P.save(O+'prancha.jpg',quality=80,optimize=True);print(P.size,os.path.getsize(O+'prancha.jpg')/1e6)
h=P.height//5+1
for i in range(5): P.crop((0,i*h,W,min(P.height,(i+1)*h))).save(B+f'v{i}.jpg',quality=90)
