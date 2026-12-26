from rest import *
L={'S':['.#####','##...#','##....','.####.','....##','#...##','#####.'],'T':['######','######','..##..','..##..','..##..','..##..','..##..'],'A':['.####.','##..##','##..##','######','######','##..##','##..##'],
'M':['##...##','###.###','#######','##.#.##','##...##','##...##','##...##'],'I':['##','##','##','##','##','##','##'],'N':['##..##','###.##','######','##.###','##..##','##..##','##..##']}
def panel_tex():
    p=im('hud/status_panel.png'); a=np.array(p).astype(int)
    # accents of the third label turn green: life red, reiatsu cyan, stamina green
    r=a[78:106,92:206]; red=(r[...,0]>r[...,2]+30)&(r[...,3]>0); g=np.array(tint(Image.fromarray(r.astype(np.uint8),'RGBA'),.42)); r[red]=g[red]
    # erase the old word (navy field of the plate)
    for y in range(83,95):
        for x in range(99,190):
            sh=int((94-y)*.55)
            if 99+max(0,sh-1)<=x<=181+sh: a[y,x]=(4,14,46,255)
    i=Image.fromarray(a.astype(np.uint8),'RGBA'); w=sum(len(L[c][0])+2 for c in 'STAMINA'); x=109
    for col,dx,dy in (('#000000',2,2),('#000000',1,1),('#000000',2,1),('#FFFFFF',0,0)):
        X=x
        for c in 'STAMINA':
            G_=L[c]; rows=[G_[0]]+G_+[G_[-1]] if False else G_
            for j in range(9):
                row=G_[min(6,j*7//9)]
                for k,q in enumerate(row):
                    if q=='#': i.putpixel((X+k+(8-j)//2+dx,85+j+dy if 85+j+dy<118 else 117),rgba(col))
            X+=len(G_[0])+3
    return i
PT=panel_tex()
def bars(h,life,rei,sta,tr,full=None):
    """status panel at 1:1 (gui scale 2, art density 2): the panel starts at screen px (16,12)."""
    p=PT.copy(); f=lambda n,x,y,v,i=None:(lambda t:p.alpha_composite(skew(t,v),(x,y)))(i or im(f'hud/{n}.png'))
    def skew(t,v):
        a=np.array(t); H,W=a.shape[:2]
        for y in range(H): a[y,int(max(0,W*v+(H-1-y)-6)):]=0 if v<1 else a[y,int(max(0,W*v+(H-1-y)-6)):]
        for y in range(H): a[y,:max(0,11-y)]=0
        return Image.fromarray(a,'RGBA')
    f('status_fill_health',143,31,life); f('status_fill_reiatsu',166,60,rei); f('',186,89,sta,tint('hud/status_fill_transform.png',.42,.9,.95))
    # orb: the transformation rises inside it
    a=np.array(p); cx,cy,R_=67.5,58,25.6; g=np.array(im('hud/status_fill_transform.png'))[5,8:220,:3].astype(float); top=cy+R_-2*R_*tr
    for y in range(int(cy-R_),int(cy+R_)+1):
        for x in range(int(cx-R_),int(cx+R_)+1):
            if (x-cx)**2+(y-cy)**2>R_**2: continue
            s=top+1.6*math.sin(x*.32)+.8*math.sin(x*.71)
            if y<s or tr<=0: continue
            o=a[y,x]; bright=int(o[:3].sum())>300
            if bright: continue
            k=(cy+R_-y)/(2*R_); c=g[int((1-k)*(len(g)-1))]*0+np.array([[230,20,70],[190,20,170],[110,40,240],[40,120,255]][min(3,int(k*4))] if tr<1 else [[190,16,90],[224,48,126],[246,92,160],[255,150,198]][min(3,int(k*4))])*.95
            if y<s+2: c=np.array([255,235,255])
            elif y<s+4: c=c*.4+np.array([255,170,240])*.6
            elif (x*7+y*13)%29==0: c=c*.5+127
            a[y,x,:3]=c.clip(0,255)
    p=Image.fromarray(a,'RGBA')
    if tr>=1: # full: the flames take the release colour
        b=np.array(p); t=np.array(shift(p,.90)); m=np.zeros(b.shape[:2],bool); m[:,:106]=True; yy,xx=np.mgrid[0:b.shape[0],0:b.shape[1]]; m&=((xx-cx)**2+(yy-cy)**2>R_**2)&~((xx>90)&(yy>18)&(yy<104)&((xx-cx)**2+(yy-cy)**2>37**2)); b[m]=t[m]; p=Image.fromarray(b,'RGBA')
    h.im.alpha_composite(p,(16,12))
    for v,x,y in ((life,432,38),(rei,439,67),(sta,435,96)):
        t=C(size=(150,40)); t.im=Image.new('RGBA',(150,40)); t.text(f'{round(v*100)}%',37.5,6,'#FFFFFF',3,'c',False); q=t.im.resize((75,20),Image.LANCZOS); h.im.alpha_composite(q,(16+x-37,12+y-9))
def green():
    t=im('hud/status_fill_transform.png'); r=im('hud/status_fill_reiatsu.png'); a=np.array(t); b=np.array(r.resize(t.size,0)); a2=np.array(tint(t,None,0)); y=a.copy(); lum=a[...,:3].max(-1)
    q=np.array(shift(Image.fromarray(np.dstack([b[...,:3],a[...,3]]),'RGBA'),.42)); q[lum<60,:3]=a[lum<60,:3]; return Image.fromarray(q,'RGBA')
def clear(h):
    """sky over the old panel and stamina bar"""
    c=np.array(h.im); src=c[0:172,505:545].astype(float).mean(1,keepdims=True); W=505; c[0:172,0:W]=np.repeat(src,W,1).astype(np.uint8); h.im=Image.fromarray(c,'RGBA')
def ex():
    h=base1(); clear(h); bars(h,1,1,.82,0); n=H.__new__(H); n.im=h.im.copy(); tracker(h); save(h,'01-explorando',94); save(n,'01b-explorando-sem-fixar',94)
def co():
    import rest
    old=rest.save; keep={}; rest.save=lambda h,n,q=0:keep.update(h=h); rest.combat(); rest.save=old; h=keep['h']
    boss=h.im.crop((440,0,840,34)); clear(h); h.im.paste(boss.crop((60,0,400,34)),(500,0)) if 0 else None
    b=png('gui/bars.png'); h.im.paste(capture('03-shikai').crop((500,0,830,34)),(500,0)); clear(h); h.put(b.crop((0,20,182,25)),229,12); h.put(b.crop((0,25,118,30)),229,12); h.t('Menos Grande',320,3,'#FFFFFF',al='c')
    bars(h,.86,.91,.64,1); save(h,'02-combate',94)
def strip():
    W=C(size=(1500,860)); W.im=Image.new('RGBA',(1500,860),(18,22,34,255))
    for i,(t,v) in enumerate((('Sem transformar: vazio',0),('Segurando G: enche',.55),('Transformado: cheio, com a cor da forma',1))):
        h=base1(); clear(h); bars(h,1,1-.09*(i==2),1-.18*i,v); q=h.im.crop((0,0,500,140)).resize((1000,280),0); W.im.paste(q,(20,4+i*286)); x=1050; W.text(t.split(':')[0],x,100+i*286,'#FFE066',3,u=1); W.text(t.split(':')[1].strip()[:26] if i<2 else 'cheio, com a cor da forma',x,136+i*286,'#FFFFFF',3,u=1)
    save(W,'01c-circulo-da-transformacao',93)
if __name__=='__main__':
    ex();co();strip(); h=base1(); clear(h); bars(h,1,1,.82,.55)
