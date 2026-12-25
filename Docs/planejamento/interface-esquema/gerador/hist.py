from kit import *
ARCS=[('1','Shinigami Substituto',0),('2','Resgate na Soul Society',0),('◇','Bount',1),('3','Chegada dos Arrancar',0),('4','Hueco Mundo',0),('◇','Capitão Amagai',1),('5','Batalha por Karakura',0),('◇','Zanpakutōs rebeldes',1),('◇','Exército Invasor',1),('6','Agente Perdido',0),('7','Guerra Sangrenta',0)]
def arcs(c,sel,done):
    """Every row has the same size; the wheel or the bar shows the rest."""
    x,y,W,h=36,130,202,46
    for i,(n,t,f) in enumerate(ARCS[:7]):
        op=i==sel or i in done; row(c,x,y,W,h+4,2 if i==sel else 3 if i in done else 4); col='#FFFFFF' if op else '#9AA6B5'; m=y+(h+4)/2
        if n=='◇':
            for r in range(-6,7): c.rect(x+18-(6-abs(r)),m+r-.5,2*(6-abs(r))+1,1,'#B79BFF' if op else '#7C6FA0')
        else: c.title(n,x+18,m-10) if op else c.text(n,x+18,m-6.5,col,4,'c')
        L=c.wrap(t,W-62); [c.text(l,x+34,m-4.5+13*j-6.5*(len(L)>1),col) for j,l in enumerate(L)]
        if i in done: c.put(state('journal/objective_marker.png',3,1),x+W-26,m-8)
        elif not op: lockicon(c,x+W-24,m-8,15)
        y+=50.3
    tr=nine('journal/scroll_track.png',15,322,(5,12,5,12)); c.put(state('journal/scroll_up.png',4,0),x+W+3,131); c.put(tr,x+W+3,147,15,318); c.put(state('journal/scroll_down.png',4,0),x+W+3,465); th=state('journal/scroll_thumb.png',3,0); c.put(nine(th,th.width,230,(3,8,3,8)),x+W+4.5,151)
def line(c,x0,y0,x1,y1,on=True,dash=False,col=None):
    """Neon rail, stepped like the frame art."""
    n=int(max(abs(x1-x0),abs(y1-y0))); a=np.zeros((540,960,4),np.uint8); cols=col or (('#021026','#0B62C8','#38D8FF','#E6FCFF') if on else ('#050B18','#27384F','#44586F','#44586F'))
    for r,q in ((4,cols[0]),(3,cols[1]),(2,cols[2]),(1,cols[3])):
        for i in range(n+1):
            if dash and i%14>8: continue
            t=i/max(n,1); x=round(x0+(x1-x0)*t); y=round(y0+(y1-y0)*t); h=r-1
            if abs(x1-x0)>=abs(y1-y0): a[y-h:y+h+1,x]=rgba(q)
            else: a[y,x-h:x+h+1]=rgba(q)
    c.put(Image.fromarray(a,'RGBA'),0,0)
def node(c,n,x,y,st,sec=False):
    """st: done, now, open, lock."""
    if sec:
        i=Image.new('RGBA',(45,45)); d=ImageDraw.Draw(i)
        for r,q in ((21,'#050B18'),(19,'#6E6488' if st=='lock' else '#B79BFF'),(16,'#1A1030')): d.polygon([(22,22-r),(22+r,22),(22,22+r),(22-r,22)],fill=rgba(q))
        c.put(i,x-22,y-22); (lockicon(c,x-7,y-9,17) if st=='lock' else c.title(n,x,y-10)); return
    if st=='now': c.put(ORBF,x-53,y-34)
    else: c.put({'done':tint(ORB,.56,1.0,1),'open':ORB,'lock':tint(ORB,None,0,.5)}[st],x-23,y-23)
    if st=='done':
        g=Image.new('RGBA',(46,46)); ImageDraw.Draw(g).ellipse([7,7,38,38],fill=(11,86,176,255)); a=np.array(g); a[12:16,14:20]=(150,225,255,255); c.put(Image.fromarray(a),x-23,y-23)
    if st=='lock': c.text(n,x,y-7,'#76808E',4,'c')
    else: c.title(n,x-1,y-11,scale=1.1)
    if st=='done': c.put(state('journal/objective_marker.png',3,1),x+9,y+8)
def label(c,t,x,y,st,up=False,w=112):
    L=c.wrap(t,w); y=y-34-12*len(L)+4 if up else y+31
    W=max(c.tw(l) for l in L); c.rect(x-W/2-5,y-4,W+10,12*len(L)+5,'#020817',205)
    for l in L: c.text(l,x,y,{'now':'#FFE066','lock':'#93A0B0'}.get(st,'#FFFFFF'),3,'c'); y+=12.5
CX,CY,CW,CH=262,130,342,350
def centre(c,arc):
    s=im('ui/scene_night.png'); s=s.crop(((514-CW)//2,20,(514-CW)//2+CW,20+CH)); c.put(s,CX,CY); c.rect(CX,CY,CW,CH,'#020817',70); panel(c,CX,CY,CW,CH,0); c.title(arc,CX+CW/2,CY+10,maxw=CW-30,scale=1.1)
def more(c,y,l=True,r=True):
    for on,x,t in ((l,CX+3,'‹'),(r,CX+CW-9,'›')):
        if on: c.text(t,x,y-7,'#A8E6FF',5)
def foot(c,t=None,diff=True):
    if t: c.text(t,60,512,'#B9C6D6')
    if diff: X=900-c.tw('Normal'); c.text('Normal',900,512,'#FFE066',3,'r'); c.text('Dificuldade: ',X-4,512,'#D8E6F5',3,'r')
def sp(v):
    def f(c,x,y): c.put('ui/icon_flame_small.png',x,y-8); c.text(v,x+26,y+1,'#2D6E33',4,sh=False); return y+20
    return f
PX,PW=610,314
def a():
    c=menu(); window(c); header(c,'Missões',0); subtabs(c,0); arcs(c,0,()); centre(c,'Shinigami Substituto')
    y=CY+196; x0=CX+30; d=56.4; X=[x0+d*i for i in range(6)]
    line(c,CX+2,y,X[3],y); line(c,X[3],y,CX+CW-2,y,False); V=('#0A0618','#4A3A80','#B79BFF','#E9DEFF'); u=78
    for x1,y1,x2,y2 in ((X[2],y,X[2]+18,y-u),(X[2]+18,y-u,X[3]-18,y-u),(X[3]-18,y-u,X[3],y)): line(c,x1,y1,x2,y2,True,True,V)
    xm=(X[2]+X[3])/2; node(c,'S',xm,y-u,'open',True); label(c,'Don Kanonji',xm,y-u,'open',True)
    for i,(n,t,s) in enumerate((('3','A alma no periquito','done'),('4','Uma alma fora do lugar','done'),('5','Grand Fisher','done'),('6','A isca Quincy','now'),('7','A chegada do Menos','lock'),('8','Rukia é levada','lock'))):
        node(c,n,X[i],y,s); label(c,t,X[i]+(4 if i==0 else -5 if i==5 else 0),y+(0 if i%2==0 else 46),s,False,[56,92,56,72,68,62][i])
    parchment(c,PX,128,PW,354,'A isca Quincy','Em andamento · Principal',[('O que aconteceu',['Uryū usou uma isca e atraiu Hollows a Karakura. Confirme com ele e derrote o grupo.']),('O que fazer',[(1,'Falar com Uryū'),(0,'Derrotar os Hollows atraídos [1/3]')]),('Onde',['Centro de Karakura · 120 m']),('Recompensa',[sp('150 SP')])],[('Acompanhando',1),('Receber',3)])
    foot(c); save(c,'03-missoes-historia')
def b():
    c=menu(); window(c); header(c,'Missões',0); subtabs(c,0); arcs(c,1,(0,)); centre(c,'Resgate na Soul Society')
    y=CY+190; xa,xb,xc,xd=CX+34,CX+100,CX+190,CX+286; u=88
    line(c,CX+2,y,xb,y)
    for s in(-1,1):
        line(c,xb,y,xb+34,y+s*u); line(c,xb+34,y+s*u,xc,y+s*u); line(c,xc,y+s*u,xd-34,y+s*u,False); line(c,xd-34,y+s*u,xd,y,False)
    line(c,xb,y,xc,y); line(c,xc,y,CX+CW-2,y,False)
    node(c,'2',xa,y,'done'); label(c,'Desafio no Rukongai',xa+6,y,'done',False,66); node(c,'3',xb,y,'done'); label(c,'Entrada pelos céus',xb-8,y,'done',True,66)
    for k,n,t,s in((-1,'4','Ikkaku','now'),(0,'5','Yumichika','open'),(1,'6','Jirōbō','open')): node(c,n,xc,y+k*u,s); label(c,t,xc,y+k*u-3,s)
    node(c,'7',xd,y,'lock'); label(c,'O caminho sob o Seireitei',xd,y,'lock',False,96)
    parchment(c,PX,128,PW,354,'Ikkaku','Em andamento · Principal',[('O que aconteceu',['Ikkaku intercepta a expedição no setor de chegada. Vença o confronto para avançar.']),('O que fazer',[(0,'Vencer Ikkaku neste confronto')]),('Onde',['Seireitei, setor de chegada']),('Recompensa',['Avança a história'])],[('Acompanhar',0),('Receber',3)])
    foot(c); save(c,'04-missoes-ramo')
if __name__=='__main__': a(); b()
