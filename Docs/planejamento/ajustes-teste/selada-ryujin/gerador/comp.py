from PIL import Image,ImageDraw,ImageFont
B='/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/';Q=B+'obra/q/';D='/usr/share/fonts/truetype/dejavu/'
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
def gif(n,k,o): g=Image.open(Q+n);g.seek(k);g.convert('RGB').resize((760,432),Image.LANCZOS).save(Q+o)
gif('HitotsumeNadegiri.gif',430,'_n1.png');gif('HitotsumeNadegiri.gif',315,'_n0.png');gif('Sōkotsu.gif',239,'_s0.png');gif('Sōkotsu.gif',515,'_s1.png');gif('Ikkotsu.gif',196,'_i0.png')
R=[('1. Nadegiri',[('_n0.png','[A] 226, recolhe a espada'),('_n1.png','[A] 226, abre'),('338Hitotsume_-_Nadegiri1.png','[M] 338')],['pos1a','m1_lado_2','m1_fp_2'],'FORMA: no ep. 226 ele já recolhe a espada quando o corpo abre no meio, em pé, com fios atravessando a fenda. Mantido: a fenda abre depois do corte.\\nNOSSO: a lâmina descendo e o arco no ar. A obra não mostra o golpe, só o resultado.\nCOR: preto dentro, borda clara. Na obra a borda é a carne do Ayon.\nDIFERENÇA GRANDE: no cap. 338 o quadro tem FOGO. No ep. 226 não tem. Ficamos com a versão sem fogo, porque é a selada.\nTAMANHO: na obra divide um gigante. Aqui a fenda tem a altura do alvo.'),
('2. Rechaço',[('155Yamamoto_repels.png','[M] 155'),('Ep55YamamotoRepelsShunsuiUkitake.png','[A] 55')],['pos2b','m2_lado_2','alvo2'],'FORMA: base muito aberta, um braço esticado para fora, linhas de lápis que seguem a lâmina, terra em pé dos dois lados. Mesma composição.\nCOR: branco e preto sobre a cor do lugar, como na obra.\nMATERIAL: traço de lápis, nunca faixa cheia.\nFALTA: o haori que voa. O jogador não usa haori; não inventei um.\nNA OBRA os dois capitães são jogados longe (escolha 3).'),
('3. Ikkotsu',[('394Yamamoto_reveals.png','[M] 394'),('294Yamamoto_prepares.png','[A] 294'),('_i0.png','[A] 294, animação')],['pos3b','m3_lado_2'],'FORMA: de lado, um braço só, punho fechado que fica parado depois. Mesma ideia, mas sem cotovelo e sem dedos: o braço reto perde força.\nCOR: nenhuma energia, só branco de impacto, tinta e poeira.\nCHÃO: as colunas de poeira que correm pela cidade viram poeira na altura do joelho.\nNOSSO: as linhas retas em volta de quem voa e o passo de até 2 blocos.\nNÃO VI o punho encostando: a obra mostra antes e depois.'),
('4. Sōkotsu',[('394Sokotsu.png','[M] 394'),('395Sokotsu1.png','[M] 395'),('_s0.png','[A] 294'),('_s1.png','[A] 294')],['pos4a','pos4b','m4_lado_2'],'FORMA: um punho alto e outro baixo no preparo; depois os dois retos, um acima do outro. Mantido.\nRACHADURA: branca, sai dos punhos, como no 395; aqui dá a volta no corpo.\nQUEBRA: pedaços do corpo. Aqui são lascas claras com tinta que saem pelas costas; o alvo continua inteiro.\nTAMANHO: na obra o alvo é muito maior que ele.\nCAMISA: na obra ele está de peito nu. Aqui, não.'),
('3 B. O peso do comandante',[('155Yamamoto_exerts.png','[M] 155'),('155Yamamoto_confronts.png','[M] 155'),('154Yamamoto_sits.png','[M] 154')],['op3_B'],'A hachura escura em pé e o olhar são da obra. O quadro da Nanao caindo eu NÃO vi, só li.\nA pose, com as duas mãos no cabo, é a do 154.'),
('A espada',[('155Yamamoto_s_Zanpakuto.png','[M] 155'),('155Yamamoto_reveals.png','[M] 155'),('Ep55YamamotoRevealsZanpakuto.png','[A] 55'),('223Yamamoto_explains.png','[M] 223')],['esp_obra','esp_tiras','esp_beng','esp_hoje'],'CABO: roxo com losangos dourados. No mod é quase preto com faixas vermelhas.\nGUARDA: oval, bronze. No mod é um retângulo cinza.\nBAINHA: marrom-avermelhada (155, ep. 55, ep. 187). No mod é quase preta.\nBENGALA: cabeça grande e nodosa, haste torta. O mod não tem.\nA madeira sai em tiras curvas (155, ep. 55, ep. 187). Mantido, com menos tiras.')]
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
P=P.crop((0,0,W,y+6));P.save(B+'obra/comparacao.jpg',quality=86);print(P.size)
