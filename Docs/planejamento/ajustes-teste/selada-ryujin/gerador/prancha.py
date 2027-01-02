from PIL import Image,ImageDraw,ImageFont
import os,math
B='/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/';D='/usr/share/fonts/truetype/dejavu/';A=Image.open('/home/user/Bleach-Modpack/Docs/planejamento/ajustes-teste/selada-ryujin_jakka-antes.jpg').convert('RGB')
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
C={1:(226,214,190),2:(170,196,206),3:(232,186,150),4:(214,150,130)}
AJ='/home/user/Bleach-Modpack/Docs/planejamento/ajustes-teste/'
y=20;d.text((M,y),'Ryūjin Jakka selada: o velho mestre, sem fogo',font=F(39,1),fill=TX);y+=56
y=wrap(M,y,'Dois cortes com a espada e dois golpes de mãos vazias. Pincel seco, pedra e terra. Nenhuma chama e nenhum calor: o fogo é da Shikai. A 1 e a 2 mantêm dano, custo, recarga, alcance e tick de hoje. A 3 e a 4 não existem no jogo: as regras são proposta. "Hoje" é gravação do jogo; o resto é desenho nosso.',F(21),SO,W-2*M)+12
T=[(1,'1. Nadegiri','Um corte de cima para baixo, com uma mão. O alvo se abre depois, da cabeça aos pés.','ch. 338, ep. 226 (a fenda em pé)',[('Preparo','ticks 0 a 4','ergue a lâmina, sem pressa'),('Corte','tick 6','desce reto: dano'),('Abre','tick 8','a fenda abre no corpo e no chão'),('Fim','ticks 9 a 23','lâmina baixa; a fenda vai fechando')],3),
(2,'2. Rechaço','Um braço só varre a frente, da esquerda para a direita, e levanta a terra.','ch. 155, ep. 55 (sem nome na obra)',[('Preparo','ticks 0 a 4','lâmina cruzada no quadril'),('Varre','tick 6','as linhas passam: dano em todos'),('Fim do golpe','tick 8','braço aberto, base larga'),('Fim','ticks 9 a 23','parado; as linhas se desfazem')],3),
(3,'3. Ikkotsu','A espada volta ao cinto. Um passo, um soco, e o inimigo voa.','ch. 394, ep. 294',[('Preparo','ticks 2 a 6','guarda a espada e recolhe o punho'),('Soco','tick 8','um passo; o punho encosta: dano'),('Voo','ticks 9 a 16','ele é levado e o chão responde atrás'),('Fim','ticks 17 a 29','punho parado; o alvo no chão')],0),
(4,'4. Sōkotsu','Os dois punhos juntos. Primeiro só racha. Depois quebra.','ch. 394 e 395, ep. 294',[('Preparo','ticks 2 a 8','os dois punhos recolhidos'),('Encosta','ticks 10 a 14','nada se mexe, só as rachaduras'),('Quebra','tick 14','sai pelas costas: dano'),('Fim','ticks 16 a 35','os punhos ficam onde bateram')],0)]
HO={1:'Só o balanço da espada. Nenhum efeito, e toca som de fogo.',2:'Igual à 1: não dá para saber qual foi usada.'}
L=346;cw=(W-2*M-L-5*10)//4;ch=round(cw*480/760);hh=round((L-20)*216/384)
for te,nome,des,fo,cap,col in T:
    cor=C[te];top=y;H=98+2*ch+72;d.rectangle((M-10,y,W-M+10,y+H),fill=CARD);d.rectangle((M-10,y,M-2,y+H),fill=cor);d.text((M+10,y+11),nome,font=F(30,1),fill=cor);d.text((M+10,y+53),des,font=F(20),fill=TX);s=fo.replace('ch.','Obra: cap.');d.text((W-M-8-d.textlength(s,font=F(18)),y+20),s,font=F(18),fill=SO);y+=94
    x=M+10;d.text((x,y),'HOJE',font=F(21,1),fill=SO)
    if te<3:
        for v in (0,1): yy=((te-1)*2+v)*242+26;P.paste(fit(A.crop((col*384,yy,col*384+383,yy+215)),L-20,hh),(x,y+32+v*(hh+6)))
        wrap(x,y+46+2*hh,HO[te],F(18),SO,L-24)
    else:
        d.rectangle((x,y+32,x+L-20,y+32+2*hh+6),outline=(70,70,84),width=2);d.text((x+18,y+54),'Não existe.',font=F(24,1),fill=TX);ye=wrap(x+18,y+100,'O espaço nunca foi criado e não aparece na ficha.',F(19),SO,L-60)
        ye=wrap(x+18,ye+16,'Regra proposta:',F(19,1),cor,L-60);wrap(x+18,ye+4,{3:'1 alvo, até 3,5 blocos\nDano 12 no tick 8\nCusto 15, recarga 160\nJoga a cerca de 6 blocos',4:'1 alvo, até 3 blocos\nDano 16 no tick 14\nCusto 25, recarga 280\nPrende do tick 10 ao 14'}[te],F(19),TX,L-60)
    for i,(a,b,c) in enumerate(cap):
        x=M+L+10+i*(cw+10);d.text((x,y),a,font=F(21,1),fill=cor);d.text((x+d.textlength(a+'  ',font=F(21,1)),y+2),b,font=F(19),fill=TX);P.paste(im(f'm{te}_fp_{i}',cw,ch),(x,y+32));P.paste(im(f'm{te}_lado_{i}',cw,ch),(x,y+38+ch));d.text((x,y+43+2*ch),c,font=F(17),fill=SO)
    for xx,o in ((M+10,hh+6),(M+L+10,ch+6)):
        if te>2 and xx==M+10: continue
        tag(xx,y+32,'1ª pessoa');tag(xx,y+32+o,'de lado')
    y=top+H+16
def head(t):
    global y;d.text((M,y),t,font=F(29,1),fill=TX);y+=44
w2=(W-2*M-16)//2;h2=round(w2*.50)
def opt(t,q,a,b,c,pos=('l','l')):
    global y;head(t);y=wrap(M,y,q,F(20),SO,W-2*M)+8;e=0
    for k,(n,ti,tx,rec) in enumerate((a,b)):
        x=M+k*(w2+16);P.paste(im(n,w2,h2),(x,y));sw,sh=(340,196);sm=im(n+'f',sw,sh);px=x+(w2-sw-8 if pos[k]=='r' else 0);py=y+h2-sh-8;d.rectangle((px,py,px+sw+8,py+sh+8),fill=C[c] if rec else SO);P.paste(sm,(px+4,py+4))
        d.text((x,y+h2+9),ti,font=F(24,1),fill=C[c] if rec else TX);e=max(e,wrap(x,y+h2+44,tx,F(19),TX if rec else SO,w2-16))
    y=e+26
opt('Escolha 1: o que é a técnica 3?','As duas são do Yamamoto sem liberar a espada.',
 ('op3_A','A. Ikkotsu (recomendo)','Tem nome na obra, e ele o usa quando as chamas estão seladas (cap. 394). Tira um inimigo da luta por alguns segundos. Dano 12, custo 15, recarga 160.',True),
 ('op3_B','B. O peso do comandante','Ele abre os olhos (cap. 155) e Nanao desaba (isso eu só li). Quem está à frente se ajoelha por 1,5 s. Sem dano, custo 18, recarga 240. Bonita, mas a Nozarashi já tem uma Pressão Espiritual.',False),3)
opt('Escolha 2: o que é a técnica 4?','A mais forte da selada, contra um inimigo só.',
 ('op4_A','A. Sōkotsu (recomendo)','O golpe que despedaça o Wonderweiss (cap. 394 e 395). Um tempo de silêncio com as rachaduras, depois quebra. Dano 16, custo 25, recarga 280.',True),
 ('op4_B','B. Mão de ferro','Segura o inimigo no ar por meio segundo e o joga no chão. Segurar é da obra (Aizen, cap. 393); jogar no chão é nosso. Dano 14, custo 22, recarga 260.',False),4)
opt('Escolha 3: o Rechaço empurra?','No cap. 155 os dois capitães voam. Hoje a técnica 2 não empurra: fazer isso muda regra.',
 ('op2_A','A. Só balança (regra de hoje)','Os inimigos inclinam e ficam no lugar.',False),
 ('op2_B','B. Empurra 1,5 bloco (recomendo)','Mesmo dano, custo e recarga. Abre espaço quando ele está cercado e separa a 2 da 1. Chefes e jogadores recuam meio bloco.',True),2)
n=(W-2*M-3*10)//4;nh=round(n*.60)
def row(t,fs,gap=40):
    global y
    if t: d.text((M,y),t,font=F(24,1),fill=TX);y+=36
    for i,(f,c) in enumerate(fs):
        x=M+i*(n+10);P.paste(f if not isinstance(f,str) else im(f,n,nh),(x,y));d.text((x,y+nh+4),c,font=F(18),fill=SO)
    y+=nh+gap
row('Escolha 4: a espada e a bengala',[('esp_hoje','hoje: cabo preto e vermelho, bainha preta'),('esp_obra','na obra: roxo e bronze, bainha marrom'),('esp_beng','guardada, ela é uma bengala nodosa'),('esp_tiras','ao sacar, a madeira sai em tiras')])
row('Poses de perto',[('pos1a','1. ergue com uma mão'),('pos1b','1. termina com a lâmina baixa'),('pos2a','2. lâmina cruzada no quadril'),('pos2b','2. braço aberto, como no cap. 155')])
row('',[('pos3a','3. espada no cinto, punho recolhido'),('pos3b','3. o punho fica, como no cap. 394'),('pos4a','4. os dois punhos recolhidos'),('pos4b','4. encosta e racha')])
g=lambda f,b: fit(Image.open(AJ+f).convert('RGB').crop(b),n,nh)
row('Ao lado das outras seladas, técnica 1',[(g('selada-benihime/jogo-antes-rascunho-agora.jpg',(1270,104,1890,480)),'Benihime: diagonal, para cima (jogo)'),(g('selada-senbonzakura/jogo-antes-desenho-agora.jpg',(1601,82,2120,407)),'Senbonzakura: deitado, fio limpo (jogo)'),(g('selada-nozarashi-antes.jpg',(768,26,1151,241)),'Nozarashi: sangue e impacto (jogo)'),('m1_fp_2','Ryūjin Jakka: em pé, terra aberta (desenho)')])
row('Visto pelo alvo',[('alvo1','1. uma linha em pé desce'),('alvo2','2. o leque vem do lado'),('alvo3','3. o punho chega'),('alvo4','4. os dois encostados em você')])
row('A 24 blocos (recorte aumentado)',[('longe1','1. arco em pé e trilho de terra'),('longe2','2. leque aberto'),('longe3','3. um corpo voa'),('longe4','4. estouro pelas costas')])
row('De noite',[('noite1','1. a borda clara segura a leitura'),('noite2','2. as linhas claras ficam'),('noite3','3. a poeira ainda aparece'),('noite4','4. lascas claras')])
row('Na neve',[('neve1','1. a tinta preta segura a borda'),('neve2','2. as linhas escuras aparecem mais'),('neve3','3. poeira cinza, não branca'),('neve4','4. contorno escuro nas lascas')])
row('Movimento reduzido',[('red1','1. menos terra'),('red2','2. metade das linhas'),('red3','3. menos poeira'),('red4','4. menos lascas')])
d.text((M,y),'Paleta e ícones (18×18)',font=F(24,1),fill=TX);y+=40;yy=y
for j,(nm,cs) in enumerate((('pincel',('F6F2EA','D9CDB6','A8957A','4A4238','171310')),('terra',('E4DDD0','BDB4A6','7E766C')),('espada',('43296B','B9A35A','8E7B3E','7C4231')),('bengala',('86592F','A0713F','C08F57')))):
    X=M+(j%2)*560;Y=y+(j//2)*58;d.text((X,Y+7),nm,font=F(16,1),fill=TX)
    for k,c in enumerate(cs): a=X+80+k*88;d.rectangle((a,Y,a+82,Y+26),fill=tuple(int(c[q:q+2],16) for q in (0,2,4)));d.text((a,Y+28),'#'+c,font=F(14),fill=SO)
for i,(q,t) in enumerate((('nadegiri','Nadegiri'),('rebuff','Rechaço'),('ikkotsu','Ikkotsu'),('sokotsu','Sōkotsu'))): ic=Image.open(B+'ic/'+q+'.png').resize((90,90),0);P.paste(ic,(M+1180+i*180,y-6),ic);d.text((M+1180+i*180,y+88),t,font=F(17),fill=SO)
y+=126
P=P.crop((0,0,W,y));O=AJ+'selada-ryujin/';os.makedirs(O,exist_ok=True);P.save(O+'prancha.jpg',quality=88,optimize=True);print(P.size,os.path.getsize(O+'prancha.jpg')/1e6)
h=P.height//5+1
for i in range(5): P.crop((0,i*h,W,min(P.height,(i+1)*h))).save(B+f'v{i}.jpg',quality=90)
