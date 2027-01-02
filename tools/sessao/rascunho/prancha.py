from onde import *
from PIL import Image,ImageDraw,ImageFont
import os,math
B=T;A=Image.open(REPO+'Docs/planejamento/ajustes-teste/selada-senbonzakura-antes.jpg').convert('RGB')
def F(n,b=False): return ImageFont.truetype(D+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),n)
BG=(20,19,26);CARD=(31,31,41);TX=(240,236,228);SO=(178,174,186);W=1960;M=24
P=Image.new('RGB',(W,9000),BG);d=ImageDraw.Draw(P)
def fit(i,w,h): r=max(w/i.width,h/i.height);i=i.resize((round(i.width*r),round(i.height*r)),Image.LANCZOS);x=(i.width-w)//2;y=(i.height-h)//2;return i.crop((x,y,x+w,y+h))
def im(n,w,h=None): i=Image.open(B+'p/'+n+'.png').convert('RGB');return fit(i,w,h or round(i.height*w/i.width))
def wrap(x,y,t,f,c,w):
    for par in t.split('\n'):
        l=''
        for p in par.split(' '):
            if d.textlength((l+' '+p).strip(),font=f)>w: d.text((x,y),l,font=f,fill=c);y+=int(f.size*1.34);l=p
            else: l=(l+' '+p).strip()
        d.text((x,y),l,font=f,fill=c);y+=int(f.size*1.34)
    return y
def tag(x,y,t): q=d.textlength(t,font=F(16,1));d.rectangle((x,y,x+q+12,y+23),fill=BG);d.text((x+6,y+2),t,font=F(16,1),fill=TX)
C={1:(206,218,236),2:(150,172,226),3:(222,208,176),4:(166,216,224)}
y=20;d.text((M,y),'Senbonzakura selada: quatro técnicas de espada',font=F(39,1),fill=TX);y+=56
y=wrap(M,y,'Sem pétalas e sem rosa: aço, ar e silêncio. Um gesto por técnica. Cada uma é uma linha diferente: deitada na altura do peito, um passo que atravessa, um anel no chão e uma lâmina em pé. Dano, custo, recarga, alcance e tempo do dano são os de hoje. "Hoje" é gravação do jogo; o resto é desenho nosso.',F(21),SO,W-2*M)+12
T=[(1,'1. Corte Único','Um braço, um corte na altura do peito, da direita para a esquerda. A linha fica no ar e só depois some.','ch. 299 e 300, ep. 197',[('Preparo','ticks 0 a 7','lâmina baixa atrás do corpo, tudo parado'),('Saída','tick 8','o corte corre o arco de 8 blocos'),('Acerto','ticks 8 a 14','fere cada um quando passa por ele'),('Fim','ticks 15 a 28','braço parado; fica uma linha no ar')],3),
(2,'2. Senka','Ele passa pelo inimigo e já está de costas, com a espada guardada. Os cortes se abrem depois.','ch. 55, 56 e 140, ep. 17 e 52',[('Preparo','ticks 0 a 12','vira a lâmina ao longo do corpo'),('Passo','tick 14','atravessa: primeiro dano'),('Abre','tick 25','de costas; o ventre abre: segundo dano'),('Abre','tick 36','o peito abre: terceiro dano')],4),
(3,'3. Corte do Tendão','Um golpe para baixo. A linha dá a volta na área e fecha nos tornozelos: ninguém sai do lugar.','ch. 300 e 301, ep. 197 (gesto)',[('Preparo','ticks 0 a 8','ergue a lâmina com uma mão'),('Saída','ticks 9 a 11','a linha dá a volta na área'),('Fecha','tick 12','corta os tornozelos: presos'),('Prisão','ticks 32 e 52','tentam levantar e o corte abre de novo')],4),
(4,'4. Lâmina Imóvel','A espada em pé, com uma mão só. O que vem de frente se divide no fio.','ch. 117 e 152, ep. 41',[('Preparo','ticks 0 a 2','a lâmina sobe; já protege'),('Guarda','até o tick 60','parado; o ar abre dos dois lados'),('Golpe','quando vier','faísca, e o golpe se divide'),('Fim','ticks 57 a 65','a lâmina desce')],4)]
HO={1:'Pétalas da Shikai com a espada inteira na mão.',2:'Três correntes de pétalas.',3:'Pétalas giram em volta; os presos flutuam.',4:'Espiral de pétalas na frente.'}
L=346;cw=(W-2*M-L-5*10)//4;ch=round(cw*480/760);hh=round((L-20)*216/384)
for te,nome,des,fo,cap,col in T:
    cor=C[te];top=y;H=98+2*ch+72;d.rectangle((M-10,y,W-M+10,y+H),fill=CARD);d.rectangle((M-10,y,M-2,y+H),fill=cor);d.text((M+10,y+11),nome,font=F(30,1),fill=cor);d.text((M+10,y+53),des,font=F(20),fill=TX);s=fo.replace('ch.','Obra: cap.');d.text((W-M-8-d.textlength(s,font=F(18)),y+20),s,font=F(18),fill=SO);y+=94
    x=M+10;d.text((x,y),'HOJE',font=F(21,1),fill=SO)
    for v in (0,1): yy=((te-1)*2+v)*242+26;P.paste(fit(A.crop((col*384,yy,col*384+383,yy+215)),L-20,hh),(x,y+32+v*(hh+6)))
    wrap(x,y+46+2*hh,HO[te],F(18),SO,L-24)
    for i,(a,b,c) in enumerate(cap):
        x=M+L+10+i*(cw+10);d.text((x,y),a,font=F(21,1),fill=cor);d.text((x+d.textlength(a+'  ',font=F(21,1)),y+2),b,font=F(19),fill=TX);P.paste(im(f'm{te}_fp_{i}',cw,ch),(x,y+32));P.paste(im(f'm{te}_lado_{i}',cw,ch),(x,y+38+ch));d.text((x,y+43+2*ch),c,font=F(17),fill=SO)
    for xx,o in ((M+10,hh+6),(M+L+10,ch+6)): tag(xx,y+32,'1ª pessoa');tag(xx,y+32+o,'de lado')
    y=top+H+16
def head(t): 
    global y;d.text((M,y),t,font=F(29,1),fill=TX);y+=44
w2=(W-2*M-16)//2;h2=round(w2*.50)
def opt(t,q,a,b,c,ix=None,iy=None):
    global y;head(t);y=wrap(M,y,q,F(20),SO,W-2*M)+8;e=0
    for k,(n,ti,tx,rec) in enumerate((a,b)):
        x=M+k*(w2+16);P.paste(im(n,w2,h2),(x,y));sw,sh=(300,173) if iy==0 else (372,214);sm=im(n+'f',sw,sh);px=x+(w2-sw-8 if ix is None else ix);py=y+(h2-sh-8 if iy is None else iy);d.rectangle((px,py,px+sw+8,py+sh+8),fill=C[c] if rec else SO);P.paste(sm,(px+4,py+4))
        d.text((x,y+h2+9),ti,font=F(24,1),fill=C[c] if rec else TX);e=max(e,wrap(x,y+h2+44,tx,F(19),TX if rec else SO,w2-16))
    y=e+26
opt('Escolha 1: na Senka, quem atravessa?','Na obra ele termina atrás do inimigo. Isso muda uma regra: hoje a técnica 2 não tira o jogador do lugar.',
 ('op2_A','A. Você atravessa (recomendo)','Com alvo na mira e Shunpo aprendido, você termina de costas para ele e a câmera vira para mostrar os cortes. Sem espaço seguro atrás, sem Shunpo ou sem alvo, vale a B.',True),
 ('op2_B','B. Vai só a sua imagem','Você não sai do lugar. A sua imagem atravessa, os cortes abrem e ela volta. Nenhuma regra muda e lê melhor de longe, mas o jogador só assiste.',False),2,440)
opt('Escolha 2: como a técnica 3 prende?','A obra não mostra o Byakuya prendendo um grupo com a espada selada. As duas são adaptação, tiradas de gestos que ele faz.',
 ('op3_A','A. Corte do Tendão (recomendo)','Ele corta o tendão da própria perna para tirar dela o controle do Zommari (cap. 300). Aqui, faz isso com quem está na área. É técnica de espada. No quadrinho, a prisão no tick 33.',True),
 ('op3_B','B. Pressão espiritual','A lâmina em pé e o peso do reiatsu branco dele sobre a área (cap. 116 e 117; branco no ep. 197). Mais espetáculo, mas não é golpe de espada e confunde com o Kidō.',False),3,None,0)
opt('Escolha 3: qual é a pose da guarda?','As duas são dele: a primeira está no mangá, a segunda no anime. A proteção é a mesma.',
 ('op4_A','A. Em pé, com uma mão (recomendo)','É o Byakuya: não se esforça (cap. 117 e 152). A lâmina fica ao lado da mira e o alvo continua visível por 3 segundos.',True),
 ('op4_B','B. Deitada, com as duas mãos','Do ep. 241, contra o Renji. Lê bem de frente, mas é a guarda de quem recebe peso, e cobre o alto da tela em primeira pessoa.',False),4)
n=(W-2*M-3*10)//4;nh=round(n*.60)
def row(t,fs):
    global y;d.text((M,y),t,font=F(24,1),fill=TX);y+=36
    for i,(f,c) in enumerate(fs): x=M+i*(n+10);P.paste(im(f,n,nh),(x,y));d.text((x,y+nh+4),c,font=F(18),fill=SO)
    y+=nh+40
row('Poses de perto. A bainha é vermelho-escura, como na obra; no mod ela é quase branca (pergunta SS-5)',[('pos1a','1. lâmina baixa atrás'),('pos1b','1. um braço, na altura do ombro'),('pos1c','1. termina e não se mexe'),('pos2a','2. antes do passo')])
y-=0
for i,(f,c) in enumerate([('pos2b','2. de costas, espada guardada'),('pos3a','3. ergue com uma mão'),('pos3b','3. corta baixo, base aberta'),('pos4','4. uma mão, lâmina em pé')]): x=M+i*(n+10);P.paste(im(f,n,nh),(x,y));d.text((x,y+nh+4),c,font=F(18),fill=SO)
y+=nh+40
row('Visto pelo alvo',[('alvo1','1. a linha vem pela altura do peito'),('alvo2','2. ele sumiu da frente; o corte abre'),('alvo3','3. o anel fecha nos seus pés'),('alvo4','4. o seu golpe se divide no fio')])
row('A 24 blocos (recorte aumentado)',[('longe1','1. o arco inteiro'),('longe2','2. os dois de costas, e o corte'),('longe3','3. o anel e a marca no chão'),('longe4','4. só a lâmina em pé, discreta')])
row('De noite',[('noite1','1. aço: recebe a luz do lugar'),('noite2','2. as lascas ainda se leem'),('noite3','3. o anel e a marca aparecem bem'),('noite4','4. só a faísca tem luz própria')])
d.text((M,y),'Movimento reduzido',font=F(24,1),fill=TX);d.text((M+3*(n+10),y),'Paleta e ícones',font=F(24,1),fill=TX);y+=36
for i,(f,c) in enumerate((('red1','1. menos poeira e riscos'),('red3','3. menos poeira; a marca fica'),('red4','4. menos fios de ar'))): x=M+i*(n+10);P.paste(im(f,n,nh),(x,y));d.text((x,y+nh+4),c,font=F(18),fill=SO)
x=M+3*(n+10);yy=y
for nm,cs in (('aço',('FBFCFF','D9E1EC','9DAABC','56627A','171B26')),('poeira',('E6E5EA','BDBBC2','8F8E97')),('passo',('1E1D27','4A4854','E9EDF3')),('faísca',('FFF3D6','FFD27A','FF8A2E'))):
    d.text((x,yy+7),nm,font=F(16,1),fill=TX)
    for j,c in enumerate(cs): a=x+66+j*78;d.rectangle((a,yy,a+72,yy+26),fill=tuple(int(c[k:k+2],16) for k in (0,2,4)));d.text((a,yy+27),'#'+c,font=F(14),fill=SO)
    yy+=50
for i,q in enumerate(('single_cut','senka','tendon_cut','still_blade')): ic=Image.open(B+'ic/'+q+'.png').resize((72,72),0);P.paste(ic,(x+66+i*96,yy+6),ic)
y+=nh+42
P=P.crop((0,0,W,y));O=REPO+'Docs/planejamento/ajustes-teste/selada-senbonzakura/';os.makedirs(O,exist_ok=True);P.save(O+'prancha.jpg',quality=88,optimize=True);print(P.size,os.path.getsize(O+'prancha.jpg')/1e6)
h=P.height//4+1
for i in range(4): P.crop((0,i*h,W,min(P.height,(i+1)*h))).save(B+f'v{i}.jpg',quality=90)
