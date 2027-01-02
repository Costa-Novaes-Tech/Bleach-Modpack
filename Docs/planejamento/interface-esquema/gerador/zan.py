from hist import *
def clean_s():
    a=np.array(Image.open(ART+'sb.png').convert('RGB')).astype(float); W=a.shape[1]; k=W/900
    x0,x1=int(415*k),int(492*k)
    for y in range(int(188*k),int(400*k)):
        l=a[y,x0-6:x0].mean(0); r=a[y,x1:x1+6].mean(0); t=np.linspace(0,1,x1-x0)[:,None]; a[y,x0:x1]=l*(1-t)+r*t
    return Image.fromarray(a.astype(np.uint8))
def clean_b():
    i=Image.open(ART+'bn.png').convert('RGB'); W,H=i.size; k=W/900; c=int(449*k); m=i.transpose(0); half=int(150*k)
    # mirror the right side over the spirit
    o=i.copy(); w=int(255*k); o.paste(i.crop((2*c-int(365*k),0,2*c-int(110*k),H)).transpose(0),(int(110*k),0))
    a=np.array(o).astype(float); x0,x1=int(385*k),int(525*k)
    for y in range(int(40*k),int(352*k)):
        l=a[y,x0-14:x0].mean(0); r=a[y,x1:x1+14].mean(0); t=np.linspace(0,1,x1-x0)[:,None]; mid=np.array([232,214,205.]); q=np.where(t<.5,l*(1-2*t)+mid*2*t,mid*(2-2*t)+r*(2*t-1)); p=(1+.05*np.sign(np.sin(np.arange(x1-x0)/(5*k)*math.pi)))[:,None]; a[y,x0:x1]=(q*p).clip(0,255)
    return Image.fromarray(a.astype(np.uint8))
def world(img,cx,w=900,h=436,focus=.5,zoom=1.,cols=96,top=0.):
    """World as art pixels, vanishing point at cx units from the left of the window."""
    r=max(w/img.width,h/img.height)*zoom; i=img.resize((round(img.width*r),round(img.height*r)),Image.LANCZOS); f=i.width*focus
    x=round(f-cx); x=max(0,min(x,i.width-w)); y=round((i.height-h)*top); return i.crop((x,y,x+w,y+h)).quantize(cols,dither=0).convert('RGBA')
def flower(R=32,cols=('#5A1238','#E0508E','#FF9CC6','#FFE1EE'),rot=-90):
    n=2*R+3; yy,xx=np.mgrid[0:n,0:n]-R-1; r=np.hypot(xx,yy); th=np.degrees(np.arctan2(yy,xx))-rot; f=((th+36)%72-36)/36
    e=R*(1-.42*np.abs(f)**2.2)*(1-.16*np.exp(-(f/.16)**2)); a=np.zeros((n,n,4),np.uint8)
    for d,c in ((0,cols[0]),(2,cols[1]),(6,cols[2])): a[r<e-d]=rgba(c)
    a[(np.abs(f)<.07)&(r<e-9)]=rgba(cols[3]); a[(np.abs(f)>.93)&(r<e-1)]=rgba(cols[0]); return Image.fromarray(a,'RGBA')
PET=[['.##','###','##.'],['##..','####','.###'],['#.','##','##'],['###.','.###'],['.###','####','###.','.#..'],['##...','####.','.####','..##.']]
def petals(c,pts,seed=1,cols=('#FFC2DC','#F88FBE','#FFE7F1','#E0609C'),o=True):
    r=random.Random(seed); a=np.zeros((540,960,4),np.uint8)
    for x,y in pts:
        s=r.choice(PET); q=rgba(r.choice(cols)); 
        for j,l in enumerate(s):
            for i,g in enumerate(l):
                X,Y=int(x)+i,int(y)+j
                if g=='#' and 0<=X<960 and 0<=Y<540: a[Y,X]=q
    c.put(Image.fromarray(a,'RGBA'),0,0)
def katana(c,x0,x1,y):
    """Hilt at the left, blade up to x1: the finished part of the line."""
    a=np.zeros((540,960,4),np.uint8)
    def r(x,yy,w,h,q): a[yy:yy+h,x:x+w]=rgba(q)
    y=int(y); x0=int(x0); x1=int(x1)
    r(x0,y-8,34,17,'#1B1030'); r(x0+1,y-7,32,15,'#8A4A60'); r(x0+1,y-7,32,3,'#A8627A')
    for i in range(4,32,7): r(x0+1+i,y-8,2,17,'#F1E9E4')
    r(x0-3,y-8,4,17,'#C99A2E'); r(x0+33,y-19,8,39,'#1B1030'); r(x0+34,y-18,6,37,'#E8B93C'); r(x0+34,y-18,2,37,'#FFE48A'); r(x0+41,y-9,5,19,'#C99A2E')
    for x in range(x0+45,x1):
        a[y-10:y+11,x]=rgba('#3B2A66'); a[y-9:y-6,x]=rgba('#6F7CBE'); a[y-6:y-3,x]=rgba('#9FB0EA'); a[y-3:y+6,x]=rgba('#CBD6FB'); a[y+7:y+10,x]=rgba('#FFFFFF')
        h=int(round(1.8*math.sin(x*.33)+.9*math.sin(x*.9))); a[y+3+h:y+7,x]=rgba('#F4F7FF')
        if (x-x0)%90<6: a[y-8:y+9,x]=rgba('#FFFFFF')
    c.put(Image.fromarray(a,'RGBA'),0,0)
def shell(sub,bg,hue,dark=70):
    c=menu(); c.put(bg,30,52); c.rect(30,52,900,436,'#080414',dark); window(c,fill=False,hue=hue); c.rect(34,66,892,62,'#060312',165); header(c,'Missões',0,hue=hue); subtabs(c,1); return c
def left(c,name,bust,bg,hue,dy=0,scale=1.):
    x,y,w,h=38,132,204,344; c.put(bg,x+8,y+8,w-16,h-16); c.rect(x+8,y+8,w-16,h-16,'#0A0418',60)
    b=im(bust); b=b.crop(b.getbbox()); H=250*scale; W=b.width*H/b.height
    o=Image.new('RGBA',(int((w-20)*2),int((h-20)*2))); q=b.resize((round(W*2),round(H*2)),Image.LANCZOS); o.alpha_composite(q.crop((max(0,(q.width-o.width)//2),0,max(0,(q.width-o.width)//2)+min(o.width,q.width),q.height)),(max(0,(o.width-q.width)//2),round((h-20-H)*2)-round(dy*2))) if True else 0
    c.put(o,x+10,y+10,w-20,h-20,smooth=True)
    g=np.zeros((90,w-16,4),np.uint8); g[...,:3]=(10,4,20); g[...,3]=np.linspace(0,235,90)[:,None]; c.put(Image.fromarray(g,'RGBA'),x+8,y+h-98)
    f=nine('character/portrait_frame.png',w,h,(56,110,56,110)); c.put(shift(f,hue),x,y)
    c.title(name,x+w/2,y+h-52,maxw=w-44,scale=1.15)
def senb():
    w=clean_s(); cx=417-30; bg=world(w,cx,focus=.505,zoom=1.12,top=.35); c=shell(1,bg,.90,60)
    lb=world(w,94,188,328,focus=.505,zoom=1.0,top=.4)
    left(c,'Senbonzakura',ART+'bust_S.png',lb,.90)
    x0,y=254,226; X=[312,392,472,550]; Y=[292,292,300,276]; r=random.Random(4); tip=438
    pts=[]
    for i in range(900):
        t=r.random()**1.1; x=tip-10+t*(596-tip); pts.append((x,y+18*t+math.sin((x-tip)*.05)*22*t+r.gauss(0,5+13*t)-1))
    petals(c,[(r.uniform(246,590),r.uniform(160,480)) for _ in range(70)],9)
    katana(c,x0,tip,y); petals(c,pts,5)
    for k in range(9): c.rect(tip+k*8,y-8+[0,7,2,9,4,0,6,1,8][k],6-k*.5,9-k*.8,'#E9EEFF'); 
    petals(c,[(tip-26+r.uniform(0,44),y+r.uniform(-10,10)) for _ in range(46)],12)
    fd=flower(33); fl=flower(30,('#160B24','#3B2A52','#54406E','#6C5688'))
    for i,(n,t,s) in enumerate((('1','A voz da espada','done'),('2','O vínculo','now'),('3','O duelo do nome','lock'),('?','???','lock'))):
        f=fd if s!='lock' else fl; o=tint(ORB,.92,1,1) if s!='lock' else tint(ORB,.76,.5,.7); yy=Y[i]
        if s=='now': c.put(flower(41,('#7A1748','#FFB7D6','#FF6FAE','#FFFFFF'),-54),X[i]-42,yy-42)
        c.put(f,X[i]-f.width/2,yy-f.height/2); c.put(o,X[i]-23,yy-23)
        c.title(n,X[i]-1,yy-11,scale=1.1) if s!='lock' else c.text(n,X[i],yy-7,'#B9A6D6',4,'c')
        if s=='done': c.put(state('journal/objective_marker.png',3,1),X[i]+13,yy+14)
        label(c,t,X[i],yy+14,s,False,72)
    c.title('O caminho de Senbonzakura',417,142,maxw=320);
    parchment(c,594,128,330,354,'O vínculo','Em andamento · Zanpakutō',[('O que aconteceu',['Lute com a espada selada, com 20 de Maestria selada. A luta contra Hollows só vale se nenhum inimigo ferir você.']),('O que fazer',[(0,'Vença lutas sem ser atingido. [1/3]')]),('Onde',['Onde houver Hollows']),('Recompensa',[lambda c,x,y:(c.put(state('forms/medal_shikai.png',4,2),x-2,y-8,40,39,smooth=True),c.text('Abre O duelo do nome',x+42,y+8,INK,3,sh=False),y+34)[-1]])],[('Acompanhar',0),('Receber',3)],.92)
    foot(c); save(c,'05-missoes-senbonzakura')
def seam(c,x0,xn,x1,y):
    """Torn seam: stitched shut up to xn, open after it."""
    a=np.zeros((540,960,4),np.uint8); r=random.Random(2); u=l=6
    for x in range(int(x0),int(x1)):
        u=max(5,min(10,u+r.choice((-1,0,0,1)))); l=max(5,min(10,l+r.choice((-1,0,0,1)))); k=0 if x<xn else min(9,(x-xn)//9)
        a[y-u-k-2:y+l+k+2,x]=rgba('#3A0A18'); a[y-u-k:y+l+k,x]=rgba('#0B0410')
        if x>=xn: a[y-u-k+3:y+l+k-3,x]=rgba('#D21F3C' if (x//5)%3 else '#F0808A')
    def ln(x,yy,X,Y,q,w):
        n=int(max(abs(X-x),abs(Y-yy)))
        for i in range(n+1):
            p=round(x+(X-x)*i/n); g=round(yy+(Y-yy)*i/n); a[g-w:g+w+1,p-w:p+w+1]=rgba(q)
    for q,w in (('#4A0614',3),('#E3173A',2),('#FF7F92',0)):
        for x in range(int(x0)+4,int(xn)-10,15): ln(x,y-13,x+11,y+13,q,w); ln(x+11,y-13,x,y+13,q,w)
    for x in range(int(xn)+34,int(x1),17):
        for s in(-1,1): a[y+s*21-1:y+s*21+2,x:x+3]=rgba('#0B0410')
    c.put(Image.fromarray(a,'RGBA'),0,0)
def needle(c,x,y,X,Y):
    a=np.zeros((540,960,4),np.uint8); n=int(max(abs(X-x),abs(Y-y))); 
    for q,e in (('#2A2F4A',2),('#C7D0EA',1),('#FFFFFF',0)):
        for i in range(n+1):
            t=i/n; w=round((1.6+e)*(1-t*.75)) if e else 0; p=round(x+(X-x)*t); g=round(y+(Y-y)*t); a[g-w:g+w+1,p-w:p+w+1]=rgba(q)
    d=Image.fromarray(a,'RGBA'); dr=ImageDraw.Draw(d); dr.ellipse([x-7,y-9,x+5,y+3],outline=rgba('#2A2F4A'),width=5); dr.ellipse([x-6,y-8,x+4,y+2],outline=rgba('#E6ECFF'),width=2); c.put(d,0,0)
def thread(c,pts):
    a=np.zeros((540,960,4),np.uint8)
    for q,w in (('#4A0614',2),('#E3173A',1),('#FF7F92',0)):
        for x,y in pts: a[int(y)-w:int(y)+w+1,int(x)-w:int(x)+w+1]=rgba(q)
    c.put(Image.fromarray(a,'RGBA'),0,0)
def knot(lock=False):
    """Round patch sewn on the cloth."""
    i=Image.new('RGBA',(76,76)); d=ImageDraw.Draw(i); a,b,e=('#1A0A18','#2A1526','#5A3A4E') if lock else ('#1A0410','#7A0F28','#FF7F92'); d.ellipse([4,4,71,71],fill=rgba(a)); d.ellipse([6,6,69,69],fill=rgba(b))
    for k in range(20):
        t=math.radians(k*18+4); d.line([37.5+27*math.cos(t),37.5+27*math.sin(t),37.5+35*math.cos(t+.1),37.5+35*math.sin(t+.1)],fill=rgba(e),width=2)
    return i
def beni():
    w=clean_b(); bg=world(w,387,focus=.499,zoom=1.1,top=.1); c=shell(1,bg,.975,64)
    b0=Image.open(ART+'bn0.png').convert('RGB'); lb=world(b0,94,188,328,focus=.86,zoom=1.0,top=.3)
    left(c,'Benihime',ART+'bust_B.png',lb,.975)
    y=290; X=[292,384,474,550]; seam(c,248,X[1],592,y)
    P=[(X[1]+t*92,y-10-t*92+22*math.sin(t*3.1)) for t in np.linspace(0,1,160)]; thread(c,P); needle(c,X[1]+96,y-104,X[1]+34,y-30)
    for i,(n,t,s) in enumerate((('1','A voz da espada','done'),('2','O vínculo','now'),('3','O duelo do nome','lock'),('?','???','lock'))):
        
        if s=='now': 
            f=tint(ORBF,.975); c.put(f,X[i]-53,y-34)
        else: c.put(tint(ORB,.975,1,1) if s=='done' else tint(ORB,.95,.35,.6),X[i]-23,y-23)
        c.title(n,X[i]-1,y-11,scale=1.1) if s!='lock' else c.text(n,X[i],y-7,'#C79AA8',4,'c')
        if s=='done': c.put(state('journal/objective_marker.png',3,1),X[i]+10,y+9)
        label(c,t,X[i],y+4,s,False,84)
    c.title('O caminho de Benihime',417,142,maxw=320);
    parchment(c,594,128,330,354,'O vínculo','Em andamento · Zanpakutō',[('O que aconteceu',['Lute com a espada selada, com 20 de Maestria selada. Cada luta contra Hollows pede 2 técnicas seladas diferentes.']),('O que fazer',[(0,'Vença lutas usando 2 técnicas seladas diferentes. [0/3]')]),('Onde',['Onde houver Hollows']),('Recompensa',[lambda c,x,y:(c.put(state('forms/medal_shikai.png',4,2),x-2,y-8,40,39,smooth=True),c.text('Abre O duelo do nome',x+42,y+8,INK,3,sh=False),y+34)[-1]])],[('Acompanhar',0),('Receber',3)],.975)
    foot(c); save(c,'06-missoes-benihime')
def locked():
    c=menu(); window(c); header(c,'Missões',0); subtabs(c,1)
    s=im('ui/scene_night.png'); W,H=880,350; c.put(s.resize((880,650),0).crop((0,60,880,410)),40,130); c.rect(40,130,W,H,'#020817',120); panel(c,40,130,W,H,0)
    sw=im(ART+'q0.png'); 
    lockicon(c,455,166,60); c.title('Você ainda não tem uma Zanpakutō',480,246,scale=1.1); c.text('O que falta: escolher a sua no Mundo Interior.',480,284,'#D8E6F5',4,'c'); c.text('A missão que leva até lá está em História.',480,306,'#A8E6FF',4,'c')
    btn(c,'Ver essa missão',376,346,208,34,0,4); foot(c); save(c,'07-missoes-sem-zanpakuto')
if __name__=='__main__': a();b();senb();beni();locked()
