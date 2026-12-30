from PIL import Image,ImageDraw,ImageFont
import os,math
B='/tmp/claude-0/s/306187717434/scratchpad/selada-nozarashi/';D='/usr/share/fonts/truetype/dejavu/';A=Image.open('/home/user/Bleach-Modpack/Docs/planejamento/ajustes-teste/selada-nozarashi-antes.jpg').convert('RGB')
def F(n,b=False): return ImageFont.truetype(D+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),n)
BG=(20,19,26);CARD=(31,31,41);TX=(240,236,228);SO=(178,174,186);W=1960;M=24
P=Image.new('RGB',(W,12000),BG);d=ImageDraw.Draw(P)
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
C={1:(214,220,230),2:(240,222,90),3:(232,178,74),4:(196,206,226)}
y=20;d.text((M,y),'Nozarashi selada: quatro técnicas do Zaraki',font=F(39,1),fill=TX);y+=56
y=wrap(M,y,'Força e pressão, sem técnica: uma espada lascada, o chão que quebra e um reiatsu amarelo que ele não controla. Cada uma se lê por uma forma: diagonal rasgada, caveira, coluna e linha reta. Dano, custo, recarga e alcance são os de hoje; só as perguntas 6 e 7 da ficha pedem mudança de regra. "Hoje" é gravação do jogo; o resto é desenho nosso.',F(21),SO,W-2*M)+12
T=[(1,'1. Corte Brutal','A espada sai do ombro, com uma mão, e termina dentro do chão. O fio lascado rasga em vez de cortar.','Obra: cap. 108, 109, 112 e 147, ep. 38 e 53',[('Preparo','ticks 0 a 3','torce o corpo e joga a espada atrás'),('Acerto','tick 5','a lâmina passa e fere todos à frente'),('Chão','ticks 5 a 8','o golpe segue por baixo, em leque'),('Fim','ticks 11 a 20','o corpo foi junto; volta sem pressa')],2),
(2,'2. Pressão Espiritual','Ele só abaixa a espada e deixa sair. O peso ganha rosto, e quem está perto se dobra.','Obra: cap. 103, 113 e 310, ep. 39',[('Peso','tick 0','já dobra quem está a 6 blocos'),('Sobe','ticks 1 a 6','o reiatsu abre para fora; o chão racha'),('Caveira','ticks 6 a 26','atrás dele; ele a vê atrás dos alvos'),('Resto','até o tick 60','caveira some; o peso fica no alvo')],2),
(3,'3. Remover o Tapa-olho','A mão livre arranca o selo. Uma coluna sobe, e depois o reiatsu fica no corpo e no fio da espada.','Obra: cap. 112 e 113, ep. 39, 244 e 247',[('Gesto','ticks 0 a 4','a mão livre vai ao olho direito'),('Solta','ticks 5 a 20','coluna estreita com fios em volta'),('Fica','enquanto durar','chama no corpo e no fio; mira livre'),('Recoloca','ticks 0 a 9','a mão volta e a chama morre')],2),
(4,'4. Kendō a Duas Mãos','A única vez em que ele leva a sério: duas mãos, um silêncio e uma linha reta. O que era um vira dois.','Obra: cap. 311 e 312, ep. 202',[('Silêncio','ticks 7 a 11','duas mãos no alto; nada se mexe'),('Acerto','tick 12','a linha desce do céu ao chão'),('Parte','ticks 13 a 20','a linha abre em duas, e o chão também'),('Fôlego','ticks 20 a 30','duas respiradas; gastou tudo')],2)]
HO={1:'Nuvem de partículas vermelhas e crescente bege. Dano no tick 0.',2:'Dois anéis vermelhos no chão.',3:'Os mesmos dois anéis; o rosto não muda.',4:'Igual à 1, maior.'}
L=346;cw=(W-2*M-L-5*10)//4;ch=round(cw*480/760);hh=round((L-20)*216/384)
for te,nome,des,fo,cap,col in T:
    cor=C[te];top=y;H=98+2*ch+72;d.rectangle((M-10,y,W-M+10,y+H),fill=CARD);d.rectangle((M-10,y,M-2,y+H),fill=cor);d.text((M+10,y+11),nome,font=F(30,1),fill=cor);d.text((M+10,y+53),des,font=F(20),fill=TX);d.text((W-M-8-d.textlength(fo,font=F(18)),y+20),fo,font=F(18),fill=SO);y+=94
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
def opt(t,q,a,b,c,ix=None,iy=None,ins=None):
    global y;head(t);y=wrap(M,y,q,F(20),SO,W-2*M)+8;e=0
    for k,(n,ti,tx,rec) in enumerate((a,b)):
        x=M+k*(w2+16);P.paste(im(n,w2,h2),(x,y));sw,sh=(372,214);sm=im(n+'f',sw,sh);px=x+(w2-sw-8 if ix is None else ix);py=y+(h2-sh-8 if iy is None else iy);d.rectangle((px,py,px+sw+8,py+sh+8),fill=C[c] if rec else SO);P.paste(sm,(px+4,py+4))
        if ins: tag(px+4,py+4,ins)
        d.text((x,y+h2+9),ti,font=F(24,1),fill=C[c] if rec else TX);e=max(e,wrap(x,y+h2+44,tx,F(19),TX if rec else SO,w2-16))
    y=e+26
opt('Escolha 1: de que cor é o reiatsu dele?','Hoje o mod usa vermelho, que na obra só aparece na Bankai (ep. 410). O mangá original é em preto e branco: as duas cores abaixo vêm de edições oficiais.',
 ('op1_A','A. Amarelo, do anime (recomendo)','Vi nos ep. 39, 98, 202, 244, 247 e 248. É a cor que os ícones e a barra do mod já usam para ele, e nenhuma outra espada a usa como cor principal.',True),
 ('op1_B','B. Violeta, do mangá colorido','Vi nos cap. 113 e 310. Muito bonito e menos parecido com fogo, mas o violeta já é a cor da Bankai dele na barra e lembra Hollow.',False),2,0,None,'1ª pessoa')
opt('Escolha 2: a pressão mostra a caveira?','Na imagem grande, o que o alvo vê. No quadrinho, o que o jogador vê.',
 ('op2_A','A. Com a caveira (recomendo)','Está nos cap. 113 (atrás dele) e 310 (atrás do inimigo). Cada um a vê atrás de quem está olhando. Dura um segundo e fica acima dos alvos.',True),
 ('op2_B','B. Só o peso','Riscos que caem em toda a área e chão rachado. Mais discreto e mais barato, mas perde o momento que todo mundo lembra e parece chuva.',False),2,None,None,'1ª pessoa')
opt('Escolha 3: sem o tapa-olho, onde fica o fogo em primeira pessoa?','A técnica fica ligada por muito tempo. No quadrinho, a mesma coisa com 20% de reiatsu.',
 ('op3_A','A. No fio da espada e no punho (recomendo)','A mira e o alvo ficam livres. A altura da chama é o reiatsu que resta: com pouco, ela encolhe e falha. A cada segundo uma lasca se solta: é o preço.',True),
 ('op3_B','B. Na borda da tela','Mais forte no primeiro segundo, mas cansa, tapa quem vem pelos lados e não diz nada que a barra já não diga.',False),3,8,8,'20% de reiatsu')
opt('Escolha 4: sem o tapa-olho, os golpes mudam?','Os 30% a mais de dano hoje não aparecem em lugar nenhum. No ep. 202, o Kendō dele é amarelo, e nessa hora o tapa-olho já tinha caído.',
 ('op4_A','A. Corte e rachadura ficam amarelos (recomendo)','O jogador vê o que ligou, e o inimigo sabe que o golpe vem mais forte. Mesmas malhas, só outra faixa de cor.',True),
 ('op4_B','B. Sempre brancos','Mais simples. O bônus continua invisível.',False),4,None,8,'Corte Brutal')
n=(W-2*M-3*10)//4;nh=round(n*.60)
def row(t,fs):
    global y
    if t: d.text((M,y),t,font=F(24,1),fill=TX);y+=36
    for i,(f,c) in enumerate(fs): x=M+i*(n+10);P.paste(im(f,n,nh),(x,y));d.text((x,y+nh+4),c,font=F(18),fill=SO)
    y+=nh+40
row('A espada e a bainha (pergunta 5): a do mod acerta as lascas, mas o cabo é branco e a bainha existe (cap. 104, 105, 113; ep. 39)',[('esp_hoje','hoje: cabo marrom, guarda fina e reta'),('esp_nova','proposta: ataduras, guarda longa, lâmina clara'),('cin_hoje','hoje: lâmina nua na cintura'),('cin_nova','proposta: bainha enfaixada e tapa-olho')])
d.text((M,y),'Ao lado da Shikai do mod: a selada para em 4,5 blocos; a Shikai corta 12, com uma arma três vezes maior',font=F(24,1),fill=TX);y+=36
P.paste(fit(im('escala',W-2*M),W-2*M,560),(M,y));tag(M+960,y+425,'Corte Brutal e Kendō: 4,5 blocos');tag(M+1130,y+262,'Corte Nozarashi: 12 blocos');y+=560+26
row('Poses de perto',[('pos1a','parado: espada no ombro, tapa-olho'),('pos1b','1. torce e joga atrás, uma mão'),('pos1c','1. o corpo vai junto com o golpe'),('pos2','2. braços soltos, peito aberto')])
row('',[('pos3a','3. o tapa-olho: preto, fio dourado'),('pos3b','3. a mão livre no olho direito'),('pos3c','3. arranca; o olho já queima'),('pos3d','3. o que fica: contorno aceso')])
row('',[('pos4a','4. a outra mão vem ao cabo'),('pos4b','4. duas mãos no alto'),('pos4c','4. termina no chão'),('pos4d','4. sem fôlego')])
row('Visto pelo alvo',[('alvo1','1. a diagonal e as lascas do chão'),('alvo2','2. a caveira atrás dele'),('alvo3','3. ele arranca o selo'),('alvo4','4. uma linha só, de cima a baixo')])
row('A 24 blocos (recorte aumentado)',[('longe1','1. diagonal baixa e leque'),('longe2','2. caveira'),('longe3','3. coluna'),('longe4','4. linha alta e chão partido')])
row('De noite',[('noite1','1. aço: recebe a luz do lugar'),('noite2','2. o reiatsu tem luz própria'),('noite3','3. contorno aceso'),('noite4','4. a linha ainda se lê')])
row('Na neve: a tinta escura segura o branco e o amarelo',[('neve1','1. Corte Brutal'),('neve2','2. Pressão Espiritual'),('neve3','3. sem o tapa-olho'),('neve4','4. Kendō')])
d.text((M,y),'Movimento reduzido',font=F(24,1),fill=TX);d.text((M+3*(n+10),y),'Paleta e ícones',font=F(24,1),fill=TX);y+=36
for i,(f,c) in enumerate((('red1','1. menos lascas, sem tremor'),('red2','2. caveira fica; menos chama e pedra'),('red4','4. menos lascas, sem tremor'))): x=M+i*(n+10);P.paste(im(f,n,nh),(x,y));d.text((x,y+nh+4),c,font=F(18),fill=SO)
x=M+3*(n+10);yy=y
for nm,cs in (('reiatsu',('FFFFE4','FBE94C','CFAE1E','6E570A','231C04')),('aço',('FBFCFF','D9E1EC','9DAABC','56627A','171B26')),('chão',('F1F0F2','CFCDD4','8E8D95','14131A')),('espada',('E6E1D3','A08A50','AEB6C4','434754','5A3A24'))):
    d.text((x,yy+5),nm,font=F(16,1),fill=TX)
    for j,c in enumerate(cs): a=x+76+j*78;d.rectangle((a,yy,a+72,yy+26),fill=tuple(int(c[k:k+2],16) for k in (0,2,4)));d.text((a,yy+27),'#'+c,font=F(14),fill=SO)
    yy+=50
for i,q in enumerate(('brutal_cut','spiritual_pressure','eyepatch','kendo')): ic=Image.open(B+'ic/'+q+'.png').resize((72,72),0);P.paste(ic,(x+76+i*92,yy+6),ic)
y+=nh+42
P=P.crop((0,0,W,y));O='/home/user/Bleach-Modpack/Docs/planejamento/ajustes-teste/selada-nozarashi/';os.makedirs(O,exist_ok=True);P.save(O+'prancha.jpg',quality=86,optimize=True);print(P.size,os.path.getsize(O+'prancha.jpg')/1e6)
k=6;h=P.height//k+1
for i in range(k): P.crop((0,i*h,W,min(P.height,(i+1)*h))).save(B+f'v{i}.jpg',quality=90)
