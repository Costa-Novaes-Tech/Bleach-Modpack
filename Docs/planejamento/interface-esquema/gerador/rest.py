from zan import *
# ---------- HUD: real captures at 1280x720 (gui scale 2) ----------
class H(C):
    def __init__(s,n): s.im=capture(n).convert('RGBA'); s.a=None
    def fill(s,x,y,w,h,c,a=255): s.rect(x,y,w,h,c,a,k=2)
    def t(s,t,x,y,c='#FFFFFF',k=2,**o): return s.text(t,x,y,c,k,u=2,**o)
    def clone(s,x,y,w,h,sx,flip=True):
        p=s.im.crop((sx,y,sx+w,y+h)); s.im.paste(p.transpose(0) if flip else p,(x,y))
def compass(h,cx,cy,deg):
    for d in range(0,360,12): q=math.radians(d); h.fill(cx+round(math.sin(q)*9),cy-round(math.cos(q)*9),1,1,'#71647F')
    h.fill(cx-1,cy-11,3,2,'#FFFFFF'); a=math.radians(deg); tx,ty=cx+round(math.sin(a)*7),cy-round(math.cos(a)*7)
    def ln(x1,y1,x2,y2):
        n=max(abs(x2-x1),abs(y2-y1))
        for i in range(n+1): h.fill(round(x1+(x2-x1)*i/max(n,1)),round(y1+(y2-y1)*i/max(n,1)),1,1,'#E8C547')
    ln(cx,cy,tx,ty)
    for w in(-.65,.65): ln(tx,ty,tx-round(math.sin(a+w)*4),ty+round(math.cos(a+w)*4))
def tracker(h,compact=False):
    w=150; x=640-w-8
    if compact:
        y=170; h.fill(x,y,w,16,'#171321',179); h.fill(x,y,2,16,'#71647F'); h.t('Hollows atraídos [1/3]',x+8,y+5,'#BDB5CA',sh=False); return
    y=142; H_=76; h.fill(x,y,w,H_,'#171321',217); h.fill(x,y,2,H_,'#E8C547'); h.t('História · Acompanhada',x+8,y+6,'#E8C547',sh=False); h.t('A isca Quincy',x+8,y+20,'#FFFFFF',sh=False)
    h.t('[1/3] Derrote os Hollows',x+8,y+31,'#BDB5CA',sh=False); compass(h,x+18,y+58,38); h.t('Karakura',x+35,y+50,'#E8C547',sh=False); h.t('120 m',x+35,y+61,'#E8C547',sh=False)
def base1():
    h=H('01-explore'); b=capture('03-shikai').convert('RGBA'); h.im.paste(b.crop((0,560,656,632)),(0,560))
    strip=b.crop((225,632,400,720))
    for i,x in enumerate((0,175,350)): 
        q=strip if i%2 else strip.transpose(0); h.im.paste(q.crop((0,0,min(175,458-x),88)),(x,632))
    h.im.paste(b.crop((225,632,400,662)).transpose(0),(458,632)); h.im.paste(b.crop((225,632,255,662)),(630,632)); h.im.paste(b.crop((560,600,660,632)),(660,600)); h.im.paste(b.crop((560,600,660,618)),(740,600)); h.im.paste(h.im.crop((640,600,652,640)),(650,600)); return h
def explore():
    h=base1(); h2=H.__new__(H); h2.im=h.im.copy(); tracker(h); save(h,'01-explorando',94); save(h2,'01b-explorando-sem-fixar',94)
def octa(h,x,y,n,cut,c,a=255):
    for r in range(n): i=max(0,cut-r,cut-(n-1-r)); h.fill(x+i,y+r,n-2*i,1,c,a)
def mul(c,f): return tuple(int(v*f) for v in rgba(c)[:3])+(255,)
def slot(h,x,y,ic,key,col,dark,st='ready',lab=''):
    octa(h,x,y,28,5,'#060A12'); octa(h,x+1,y+1,26,4,col); octa(h,x+3,y+3,22,3,'#0A0E18')
    for r in range(11): h.fill(x+4,y+4+r*2,20,2,mul(dark,.35+.065*r))
    i=im(ic); i=tint(i,None,0,.62) if st=='cd' else i; h.put(i,x+5,y+5,18,18)
    if st=='cd': h.fill(x+4,y+4,20,11,'#040810',150); h.fill(x+4,y+15,20,1,'#FFB7D6'); h.t(lab,x+14.5,y+11,'#FFFFFF',al='c')
    w=9; h.fill(x+9,y+24,w+1,11,'#060A12'); h.fill(x+10,y+25,w-1,9,mul(col,.5)); h.t(key,x+14.5,y+26,'#FFFFFF',al='c',sh=False)
def combat():
    h=H('03-shikai'); T=G+'technique/'; bot=632
    # clear the old bar with the same grass, then draw it again with the Kidou slot
    belt=h.im.crop((790,650,975,708)); clean=h.im.crop((225,bot,400,720))
    for i,x in enumerate(range(0,1000,175)): h.im.paste(clean if i%2 else clean.transpose(0),(x,bot))
    h.im.paste(H('03-shikai').im.crop((640,615,1000,bot)),(640,615)); p=h.im.crop((420,600,600,bot)); h.im.paste(H('03-shikai').im.crop((225,600,425,bot)),(620,600)); h.im.paste(p.transpose(0),(655,600))
    ox=-20; y=320; L=253+ox
    for r in range(4,31):
        l=L-32-(r-4)*12//18 if r<=22 else L-44+(r-22)*10//8; h.fill(l,y+r,(L+34*5+4+94+8-(r-4)*6//26)-l,1,'#040810',120)
    m=im('forms/medal_shikai.png').crop((352,0,528,127)); h.put(m,L-51,y-2,47,34,smooth=True)
    for i,(ic,st,lb) in enumerate((('petal_cut','ready',''),('petal_stream','ready',''),('petal_convergence','cd','5'),('petal_guard','ready',''))): slot(h,L+i*34,y,T+'senbonzakura/'+ic+'.png',str(i+1),'#E0407E','#C03068',st,lb)
    slot(h,L+4*34+4,y,T+('benihime/byakurai.png'),'F','#3C8CE8','#2458B0')
    h.im.paste(belt,(int((L+5*34+12)*2),650))
    for i in range(10): h.put(Image.new('RGBA',(1,1)),0,0)
    # boss bar, vanilla place
    b=png('gui/bars.png'); h.put(b.crop((0,20,182,25)),229,12); h.put(b.crop((0,25,118,30)),229,12); h.t('Menos Grande',320,3,'#FFFFFF',al='c')
    tracker(h,True); cap=im('ui/title_brush_small.png'); h.put(cap,250,270,140,20,smooth=True); h.t('Senbonzakura · Shikai',316,276,'#FFB7D6',al='c'); save(h,'02-combate',94)
# ---------- sheet ----------
def person():
    c=menu(); window(c); header(c,'Personagem',1); x,y=38,104
    bgp=im('character/portrait_bg.png'); c.put(bgp.crop((0,60,238,323)).resize((206,228),0),x+4,y+4); b=im(ART+'body_player.png'); b=b.crop(b.getbbox()); c.put(b,x+107-52,y+16,b.width*200/b.height,200,smooth=True)
    c.put(nine('character/portrait_frame.png',214,236,(56,152,56,78)),x,y); panel(c,x,y+240,214,134); c.title('Kaien',x+107,y+243); Y=y+266
    for a,v,k in (('Título','Substituto','#FFFFFF'),('Vida','40','#FFFFFF'),('Stamina','120','#FFFFFF'),('Reiatsu','340','#FFFFFF'),('Poder (BP)','2.180','#FFFFFF'),('Zanpakutō','Senbonzakura','#FFB7D6'),('Forma','Shikai','#CAB7FF')): c.text(a,x+10,Y,'#A9B8CC'); c.text(v,x+204,Y,k,3,'r'); Y+=15
    # heptagon
    X,W=260,332; s=im('ui/scene_night.png'); c.put(s.crop((90,0,90+W,374)),X,104); c.rect(X,104,W,374,'#020817',95); panel(c,X,104,W,374,0); cx,cy,R_=X+W/2,276,96
    A=[('Zanjutsu',14,0),('Hakuda',8,1),('Kidō',6,4),('Controle',9,6),('Reserva',12,5),('Resistência',7,3),('Vitalidade',10,2)]
    pt=lambda i,v:(cx+math.sin(i*2*math.pi/7)*R_*v/16,cy-math.cos(i*2*math.pi/7)*R_*v/16)
    o=Image.new('RGBA',(960,540)); d=ImageDraw.Draw(o)
    d.polygon([pt(i,16.8) for i in range(7)],fill=(2,10,30,170))
    for v in (4,8,12,16): d.polygon([pt(i,v) for i in range(7)],outline=rgba('#2C7FD6' if v==16 else '#1A4478'))
    for i in range(7): d.line([(cx,cy),pt(i,16)],fill=rgba('#1A4478'))
    P=[pt(i,a[1]) for i,a in enumerate(A)]; l=Image.new('RGBA',o.size); ImageDraw.Draw(l).polygon(P,fill=(20,140,255,120)); o.alpha_composite(l); d=ImageDraw.Draw(o); d.line(P+[P[0]],fill=rgba('#38D8FF'),width=3); d.line(P+[P[0]],fill=rgba('#E6FCFF'),width=1)
    n=pt(4,14); 
    for q in (P[3],P[5]):
        L=int(math.dist(q,n))
        for k in range(0,L,5): t=k/L; u=min(1,(k+3)/L); d.line([(q[0]+(n[0]-q[0])*t,q[1]+(n[1]-q[1])*t),(q[0]+(n[0]-q[0])*u,q[1]+(n[1]-q[1])*u)],fill=rgba('#FFE066'),width=2)
    for p in P: d.rectangle([p[0]-3,p[1]-3,p[0]+3,p[1]+3],fill=rgba('#021026')); d.rectangle([p[0]-2,p[1]-2,p[0]+2,p[1]+2],fill=rgba('#E6FCFF'))
    d.rectangle([n[0]-3,n[1]-3,n[0]+3,n[1]+3],fill=rgba('#FFE066')); c.put(o,0,0)
    for i,(t,v,ic) in enumerate(A):
        px,py=pt(i,20.5); px=cx+(px-cx)*1.07; ii=state('character/attribute_icons.png',7,ic); hi=i==4
        px=max(X+8+c.tw(t)/2,min(X+W-8-c.tw(t)/2,px)); py-=6 if i==0 else 0
        c.put(ii,px-14,py-22); c.text(t,px,py+8,'#D8E6F5',3,'c');
    px,py=pt(1,20.5); px=cx+(px-cx)*1.07; c.rect(px-30,py-52,60,22,'#100010',240); 
    for q in ((px-30,py-52,60,1),(px-30,py-31,60,1),(px-30,py-52,1,22),(px+29,py-52,1,22)): c.rect(*q,'#5B2BD0')
    c.text('Nível 8',px,py-46,'#FFFFFF',3,'c')
    cur=Image.new('RGBA',(12,18)); ImageDraw.Draw(cur).polygon([(0,0),(0,14),(3,11),(6,17),(8,16),(6,10),(10,10)],fill=(255,255,255,255),outline=(0,0,0,255)); c.put(cur,px+3,py-10)
    c.text('Reserva 12 › 14',cx,430,'#FFE066',3,'c'); c.text('+40 de Reiatsu máxima',cx,445,'#9BE8A0',3,'c'); c.text('O pontilhado é a figura nova.',cx,460,'#A9B8CC',3,'c')
    # attributes
    x=600; y=104
    for t,v,ic in A:
        hi=t=='Reserva'; q=nine('character/attribute_card.png',324,40,(56,14,40,14)); c.put(q,x,y); 
        if hi: c.rect(x+4,y+4,316,32,'#2E8BFF',50)
        c.put(state('character/attribute_icons.png',7,ic),x+9,y+6); c.text(t,x+50,y+9,'#FFFFFF'); c.text(('12 › 14' if hi else str(v)),x+50,y+22,'#FFE066' if hi else '#A8E6FF'); c.text({'Reserva':'2.700 SP'}.get(t,f'{(v+1)*100:,} SP'.replace(',','.')),x+248,y+15,'#9BE8A0' if hi else '#F4D35E',3,'r')
        for k,g in enumerate('−+'):
            on=(k==1 and False) or (k==0 and hi); st=1 if on else (3 if k==0 or (v+1)*100>300 else 0); st=1 if (hi and k==0) else 3
            c.put(nine(state('ui/button_wide.png',4,st),56,47,(18,10,18,10)),x+254+k*32,y+8,30,24); c.rect(x+254+k*32+10,y+19,10,2,'#FFFFFF' if st!=3 else '#7C8594'); k and c.rect(x+254+k*32+14,y+15,2,10,'#FFFFFF' if st!=3 else '#7C8594')
        y+=43
    c.text('Total: 2.700 SP',x+6,y+8,'#F4D35E'); c.text('sobram 300 SP',x+318,y+8,'#9BE8A0',3,'r'); btn(c,'Limpar',x+2,y+24,154,30); btn(c,'Confirmar',x+166,y+24,154,30,1)
    foot(c,'Nada é gasto antes de Confirmar.',False); save(c,'08-personagem')
def sword():
    w=clean_s(); c=menu(); bg=world(w,110,focus=.505,zoom=1.12,top=.35); c.put(bg,30,52); c.rect(30,52,900,436,'#080414',110); window(c,fill=False,hue=.90); c.rect(34,66,892,38,'#060312',165); header(c,'Zanpakutō',2,hue=.90)
    lb=world(w,97,190,350,focus=.505,zoom=1.05,top=.4); x,y,W,Hh=38,110,214,366; c.put(lb,x+10,y+8); c.rect(x+8,y+8,W-16,Hh-16,'#0A0418',50)
    s=im(ART+'sw.png'); k=276/s.height; c.put(s,x+W/2-s.width*k/2,y+30,s.width*k,276,smooth=True)
    r=random.Random(3); petals(c,[(r.uniform(x+14,x+W-14),r.uniform(y+30,y+330)) for _ in range(46)],2)
    g=np.zeros((80,W-16,4),np.uint8); g[...,:3]=(10,4,20); g[...,3]=np.linspace(0,235,80)[:,None]; c.put(Image.fromarray(g,'RGBA'),x+8,y+Hh-88)
    c.put(shift(nine('character/portrait_frame.png',W,Hh,(56,110,56,110)),.90),x,y); c.title('Senbonzakura',x+W/2,y+Hh-50,maxw=W-44,scale=1.15)
    X=262; E='#C23A86'; F_='#0C0518'; panel(c,X,110,662,92,185,E,F_)
    for i,(f,t,s_,k,col) in enumerate((('sealed','Selada','adquirida',0,'#A8E6FF'),('shikai','Shikai','ativa · 34/100',2,'#FFB7D6'),('bankai','Bankai','falta a missão',3,'#8F9BAA'))):
        x=X+14+i*218; m=im(f'forms/medal_{f}.png'); m=m.crop((k*176,0,(k+1)*176,{'sealed':159,'shikai':127,'bankai':125}[f])); c.put(m,x,118,76,76*m.height/m.width if f!='sealed' else 68,smooth=True); c.title(t,x+82,130,'l',-3,1.); c.text(s_,x+82,156,col)
        if i<2: c.text('›',x+206,144,'#FFB7D6',5)
    panel(c,X,208,340,178,185,E,F_); c.text('Técnicas da Shikai',X+12,217,'#FFB7D6'); 
    for i,(ic,n,s_,st) in enumerate((('petal_cut','Corte horizontal de pétalas','Adquirida',0),('petal_stream','Corrente concentrada','Disponível · 120 SP',2),('petal_convergence','Prisão de pétalas','Maestria 34/40',4),('petal_guard','Guarda de pétalas','Maestria 34/60',4))):
        y=231+i*38; q=nine(state('journal/quest_row.png',5,st),326,42,(14,10,30,10)); c.put(q,X+7,y-3); I=im(G+f'technique/senbonzakura/{ic}.png'); I=I if st!=4 else tint(I,None,0,.6); c.put(I,X+15,y+5,26,26); c.text(n,X+48,y+6,'#FFFFFF' if st!=4 else '#A7B0BD'); c.text(s_,X+48,y+18.5,{0:'#9BE8A0',2:'#FFE066',4:'#8F9BAA'}[st]); 
        if st==4: lockicon(c,X+308,y+11,14)
        else: c.text(str(i+1),X+300,y+13,'#FFE066')
    x=X+346; c.put(nine('ui/parchment_journal.png',316,178,(60,60,60,60)),x,208); c.put(nine('ui/title_brush.png',236,48,(60,4,80,4)),x+8,213); c.title('Corrente concentrada',x+32,224,'l',-4,maxw=178); Y=264
    c.put(G+'technique/senbonzakura/petal_stream.png',x+262,218,36,36)
    for l in c.wrap('Aqui entra a explicação curta da técnica, com a prévia.',280): c.text(l,x+20,Y,INK,3,sh=False); Y+=13
    Y+=4; c.text('15 de Reiatsu · recarga de 5 s',x+20,Y,'#6B5540',3,sh=False); c.text('Você tem 3.000 SP',x+20,Y+17,'#2D6E33',3,sh=False); btn(c,'Comprar · 120 SP',x+50,348,216,28)
    panel(c,X,392,662,84,185,E,F_); section(c,'Vínculo',X+8,398,.92); c.text('Caminho da Shikai concluído. Próximo: a Bankai.',X+16,428,'#FFFFFF'); c.text('Afinidade com o espírito',X+16,444,'#D9C8E8'); c.put('forms/progress_bar.png',X+206,440); c.put(im('forms/progress_fill_shikai.png').crop((0,0,120,9)),X+210,445); btn(c,'Meditar',X+506,402,144,30); btn(c,'Ver a missão',X+506,438,144,30)
    0; save(c,'09-zanpakuto')
def talk():
    c=C(Image.open(ART+'sb.png').convert('RGB')); x,y,w,h=170,392,620,124
    c.put(nine('ui/window_fill.png',w-14,h-12,(60,40,60,40)),x+7,y+6,a=.93); c.put(nine('ui/window_frame.png',w,h,(200,40,190,40)),x,y); b=nine('ui/title_brush.png',220,48,(60,4,80,4)); c.put(b,x+18,y-28); c.text('???',x+104,y-11,'#FFD22E',6,'c')
    Y=y+34
    for l in c.wrap('Não ouviu. Não me surpreende. Um nome não se entrega a quem ainda não sabe recebê-lo.',w-60,4): c.text(l,x+32,Y,'#F2F6FF',4); Y+=19
    c.text('continuar',x+w-56,y+h-27,'#A8E6FF',3,'r'); c.put(state('journal/page_next.png',4,0),x+w-50,y+h-32,30,20)
    for i,t in enumerate(('1 · O que você quer de mim?','2 · Diga o seu nome.')): row(c,676,300+i*38,262,34,2 if i==0 else 0); c.text(t,700,312+i*38,'#FFFFFF')
    save(c,'10-conversa')
if __name__=='__main__': a();b();senb();beni();locked();person();sword();talk()
