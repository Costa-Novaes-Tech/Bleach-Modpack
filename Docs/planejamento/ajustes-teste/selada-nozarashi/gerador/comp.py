from PIL import Image,ImageDraw,ImageFont
B='/tmp/claude-0/s/306187717434/scratchpad/selada-nozarashi/';Q=B+'obra/q/';D='/usr/share/fonts/truetype/dejavu/'
F=lambda n,b=0: ImageFont.truetype(D+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),n)
W=2160;P=Image.new('RGB',(W,6000),(20,19,26));d=ImageDraw.Draw(P);y=14
d.text((16,y),'Estudo, fora do repositório: obra (mangá e anime) x desenho nosso',font=F(28,1),fill='white');y+=48
def wrap(x,y,t,w):
    f=F(19)
    for par in t.split('\n'):
        l=''
        for p in par.split(' '):
            if d.textlength((l+' '+p).strip(),font=f)>w: d.text((x,y),l,font=f,fill=(225,222,214));y+=25;l=p
            else: l=(l+' '+p).strip()
        d.text((x,y),l,font=f,fill=(225,222,214));y+=25
    return y
R=[('1. Corte Brutal',[('108Ichigo_blocks.png','[M] 108'),('147Kenpachi_slashes.png','[M] 147'),('112Ichigo_intercepts.png','[M] 112'),('Ep38KenpachiStrikesIchigo.png','[A] 38')],['m1_lado_2','m1_fp_1','pos1c'],'FORMA: golpe de uma mão, de cima para baixo, corpo jogado junto e braço livre para trás (112, ep. 38). Igual. O leque de cinco sulcos é nosso: mostra os 90 graus da regra.\nCOR: aço branco, risco e tinta; chão em lascas brancas (112, 308). Igual.\nMATERIAL: o rasgo irregular vem das lascas do fio (ep. 39); na obra o risco de velocidade é liso (147).\nTAMANHO: na obra a lâmina e pouco mais; aqui o chão vai até 4,5 blocos, que é o alcance.'),
('2. Pressão Espiritual',[('113Kenpachi_exerts.png','[M] 113'),('310Nnoitra_experiences.png','[M] 310'),('Ep39KenpachiReiatsuSkull.png','[A] 39'),('103Kenpachi_crouches.png','[M] 103')],['alvo2','m2_fp_2','op1_B'],'FORMA: caveira de traços verticais, órbitas inclinadas, dentes longos, sem corpo (113, 310). Parecida: na obra ela é mais desfeita, só traço e clarão, e não tem línguas em volta da testa. No 113 ela está atrás dele; no 310, atrás do inimigo: por isso cada um a vê de um lado.\nCOR: amarelo no anime, violeta no mangá colorido. Pergunta 1.\nTAMANHO: no 113 ela enche o quadro, uns 10 m; aqui, 5,5 blocos atrás dele e 6,1 na visão do jogador.\nDIFERENÇA: na obra a caveira do 113 vem depois do tapa-olho; aqui ela é da técnica 2. As lascas flutuando e o alvo dobrado são leitura nossa do texto do 103.'),
('3. Remover o Tapa-olho',[('112Kenpachi_removes.png','[M] 112'),("113Kenpachi's_eyepatch.png",'[M] 113'),("113Kenpachi's_Reiatsu_surges.png",'[M] 113'),('247Kenpachi_glows.png','[A] 247')],['pos3b','m3_fp_0','m3_lado_1','pos3d'],'TAPA-OLHO: preto, borda dourada, bocas e olhos do lado de dentro (113). Igual, em pixel.\nGESTO: na obra ele puxa com a mão direita (112). Aqui é a esquerda, porque a direita segura a espada.\nCOLUNA: estreita, com fios em volta e coroa no chão (113). Igual; a do anime (ep. 39) é uma fogueira larga.\nO QUE FICA: contorno aceso no corpo e na espada (ep. 244, 247). Parecido: no anime é um clarão macio, aqui são línguas com tinta, para ler de dia. No ep. 247 ele está de tapa-olho.'),
('4. Kendō a Duas Mãos',[('E202_Kenpachi_kendo_strike.png','[A] 202'),('311Ryodan.png','[M] 311'),('Ep202KenpachiKillsNnoitra.png','[A] 202'),('311Kenpachi_splits.png','[M] 311')],['pos4b','m4_fp_1','op4_A','m4_lado_3'],'FORMA: duas mãos no alto, lâmina para trás; depois uma faixa enorme e reta, de cima a baixo (311, ep. 202). Parecida: a da obra é cheia; aqui o miolo fica vazio, para não parecer Shikai. Rocha partida ao meio com um golpe (311): aqui é o chão.\nCOR: branca no mangá, amarela no anime. Aqui, branca com o tapa-olho e amarela sem ele.\nTAMANHO: na obra a faixa passa do quadro; aqui, 3,35 blocos de raio. A Shikai tem de continuar maior.'),
('A espada, a bainha e o rosto',[('Ep39KenpachiZanpakuto.png','[A] 39'),("104Kenpachi's_Zanpakuto.png",'[M] 104'),('310Kenpachi_and_Nnoitra_clash.png','[M] 310'),('105Kenpachi_unsheathes.png','[M] 105'),('109Kenpachi_grins.png','[M] 109')],['esp_hoje','esp_nova','cin_nova'],'LÂMINA: longa, estreita, clara, com dentes no fio (ep. 39). No mod é quase preta e grossa.\nCABO: ataduras brancas com ponta solta (104, 310). No mod é marrom.\nGUARDA: fuso longo, canelado, cor de latão (310, ep. 39). No mod é uma barra fina.\nBAINHA: existe, enfaixada (104, 105, 113, ep. 38). No mod ele não tem.\nROSTO: tapa-olho no olho direito, tira na diagonal. No mod não existe.')]
h=330
for t,ob,no,tx in R:
    d.text((16,y),t,font=F(25,1),fill=(170,190,235));y+=36;x=16
    for n,c in ob: i=Image.open(Q+n).convert('RGB');i=i.resize((round(i.width*h/i.height),h),Image.LANCZOS);i=i.crop((0,0,min(i.width,430),h));P.paste(i,(x,y));d.text((x,y+h+3),c,font=F(17,1),fill=(255,220,120));x+=i.width+8
    x+=8;y2=y+h+30;x3=x
    if x+len(no)*8+sum(430 for _ in no)>W: x3=16
    yy=y if x3!=16 else y2
    for n in no:
        i=Image.open(B+'p/'+n+'.png').convert('RGB');i=i.resize((round(i.width*h/i.height),h),Image.LANCZOS);c=min(i.width,520);i=i.crop(((i.width-c)//2,0,(i.width+c)//2,h));P.paste(i,(x3,yy));d.text((x3,yy+h+3),'nosso',font=F(17,1),fill=(160,230,160));x3+=i.width+8
    if W-x3>560: e=wrap(x3+10,yy,tx,W-x3-30);y=max(yy+h+34,e+8)
    else: y=wrap(16,yy+h+30,tx,W-40)+12
P=P.crop((0,0,W,y+6));P.save(B+'obra/comparacao.jpg',quality=88);print(P.size)
