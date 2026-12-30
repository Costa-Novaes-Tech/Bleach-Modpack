from PIL import Image,ImageDraw,ImageFont
B='/tmp/claude-0/s/306187717434/scratchpad/selada-hyorinmaru/';Q=B+'obra/q/';D='/usr/share/fonts/truetype/dejavu/'
F=lambda n,b=0: ImageFont.truetype(D+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),n)
W=2240;P=Image.new('RGB',(W,5200),(18,20,27));d=ImageDraw.Draw(P);y=14
d.text((16,y),'Estudo, fora do repositório: obra (mangá e anime) x desenho nosso',font=F(28,1),fill='white');y+=48
def wrap(x,y,t,w):
    f=F(19)
    for par in t.split('\n'):
        l=''
        for p in par.split(' '):
            if d.textlength((l+' '+p).strip(),font=f)>w: d.text((x,y),l,font=f,fill=(225,226,222));y+=25;l=p
            else: l=(l+' '+p).strip()
        d.text((x,y),l,font=f,fill=(225,226,222));y+=25
    return y
R=[('1. Saque das Costas',[('130Hitsugaya_prepares.png','[M] 130'),('131Hitsugaya_prepares.png','[M] 131: a bainha se desfaz'),('Ep47HitsugayaPreparesKill.png','[A] 47')],['pos1a','pos1b','pos1c','m1_lado_2'],'FORMA: mão direita atrás da cabeça, corpo agachado, mão esquerda à frente ou no chão. Igual, sem cotovelo.\nMATERIAL e COR: a bainha vira lascas verdes, curvas como folhas (131). Igual. No anime é luz azul.\nTAMANHO: na obra o corte é só a lâmina. A linha de 6 blocos é nossa: mostra o alcance da regra.\nNOSSO: a geada em pena no chão.'),
('2. Corte Amplo',[('593Hitsugaya_attacks.png','[M] 593'),('Ep48GinHandspringsAway.png','[A] 48'),('592Hitsugaya_slashes_Charlotte.png','[M] 592')],['m2_lado_2','m2_fp_2','pos2b'],'FORMA: base larga, tronco torcido, braço aberto no fim (ep. 48). Igual. As rajadas do 593 são folhas largas e rasgadas, para todos os lados; as nossas são riscos finos, só para a frente e rentes ao chão.\nCOR: cinza e branco com tinta. Igual.\nTAMANHO: no 593 passam da altura dele; aqui ficam no tornozelo, para não chegar perto da Shikai.\nATENÇÃO: no 592 e 593 ele está sob controle da Giselle. Não há corrente à vista.'),
('3. Revestimento de Geada',[('../z1.png','[M] -16: geada na coberta da avó'),('Ep48HitsugayaOrdersRun.png','[A] 48, antes de liberar'),('Ep48HitsugayaDeclaresRegret.png','[A] 48')],['m3_lado_0','op3_A','m3_fp_1'],'FORMA: a geada do -16 é uma camada fina e clara por cima do pano, com pelos curtos na borda. Igual: placa nos ombros e na manga, pelos na lâmina.\nCOR: branco com azul muito claro. Igual.\nPOSE: espada aberta para o lado, cabeça baixa (ep. 48). Igual.\nNOSSO: ela virar proteção e relógio. Na obra ela machuca quem está perto; não o protege.\nDIFERENÇA: o brilho branco do anime ficou só nos primeiros 11 ticks.'),
('4. Choque Frio',[('200Hitsugaya_and_Shawlong_clash.png','[M] 200'),('593Hitsugaya_blocks.png','[M] 593'),('Ep48HitsugayaFightsGin.png','[A] 48'),('Ep104HitsugayaAttacksDalk.png','[A] 104, opção B')],['pos4a','pos4b','m4_fp_1','m4_lado_3'],'FORMA: antebraço ou mão atrás do aço, corpo baixo, contra gente muito maior (200, 593). Igual.\nCOR: na obra o choque é branco com risco de tinta; no anime, faísca laranja. Aqui é branco: não há aço do outro lado.\nNOSSO: o ar que atravessa até 5 blocos e a geada no alvo. Na obra, congelar o braço do Gin exigiu a Shikai (132), e era gelo grosso.'),
('A espada',[("131Hitsugaya's_Zanpakuto.png",'[M] 131'),("101Hitsugaya's_Zanpakuto.png",'[M] 101'),('130Hitsugaya_warns.png','[M] 130, de costas'),('Ep60HitsugayaChasesIzuru.png','[A] 60'),('102Cover.png','[M] 102')],['esp_c','esp_m'],'GUARDA: estrela de quatro pontas afiadas, com nervura no meio, bronze. No mod são duas barras cruzadas, amarelo vivo.\nCABO: verde-azulado com losangos dourados (mangá colorido); lilás no anime. No mod é azul-escuro listrado de branco.\nBAINHA: verde-azulada no mangá, azul-escura no anime. No mod a cor está perto (#1F5261); o lugar está errado.\nTAMANHO: maior que ele (1,4 m, só lido). No mod é igual à do Byakuya. Proposta: 3 pixels a mais.')]
h=330
for t,ob,no,tx in R:
    d.text((16,y),t,font=F(25,1),fill=(150,210,200));y+=36;x=16
    for n,c in ob:
        i=Image.open(Q+n).convert('RGB');i=i.resize((round(i.width*h/i.height),h),Image.LANCZOS);cw=min(i.width,520 if 'z1' not in n else 620);i=i.crop(((i.width-cw)//2,0,(i.width+cw)//2,h)) if 'z1' not in n else i.crop((130,0,130+cw,h));P.paste(i,(x,y));d.text((x,y+h+3),c,font=F(17,1),fill=(255,220,120));x+=i.width+8
    y+=h+30;x=16
    for n in no: i=Image.open(B+'p/'+n+'.png').convert('RGB');i=i.resize((round(i.width*h/i.height),h),Image.LANCZOS);cw=min(i.width,430);i=i.crop(((i.width-cw)//2,0,(i.width+cw)//2,h));P.paste(i,(x,y));d.text((x,y+h+3),'nosso',font=F(17,1),fill=(160,230,160));x+=i.width+8
    if W-x>480: y=max(y+h+34,wrap(x+10,y,tx,W-x-30)+8)
    else: y=wrap(16,y+h+30,tx,W-40)+12
P=P.crop((0,0,W,y+6));P.save(B+'obra/comparacao.jpg',quality=88);print(P.size)
