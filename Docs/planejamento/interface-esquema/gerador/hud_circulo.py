"""Draft: the orb of the status panel with the theme of each Zanpakuto, and the hunger bar over the item belt.
JOGO = capture of the client at 1260x792 (Shikai of Senbonzakura, no sword in front). SAIDA = folder."""
from kit import *
T=G+'technique/'; H_=G+'hud/'; panel=im(H_+'status_panel.png'); rel=im(H_+'status_release.png'); orbr=im(H_+'status_orb_release.png'); glass=im(H_+'status_orb_glass.png')
def mul(i,c): a=np.array(im(i)).astype(float); a[...,:3]*=np.array(rgba(c)[:3])/255; return Image.fromarray(a.clip(0,255).astype(np.uint8),'RGBA')
KIT=dict(senbonzakura=('Senbonzakura','#FF6FB0','#FFB8E0','floral_bloom','senkei'),benihime=('Benihime','#E8203C','#FF4A6A','nake','reconstruction'),ryujin_jakka=('Ryujin Jakka','#FF7A1E','#FFC23C','flame_fan','higashi'),
 hyorinmaru=('Hyorinmaru','#3FB4FF','#9CE6FF','ice_dragon','glacial_zone'),nozarashi=('Nozarashi','#F2C01E','#FF3A2A','spiritual_pressure','fury'))
def orb(z,bankai,w=150,h=150,ox=26,oy=20):
    """art px; the release layer, the orb with a dark core, the emblem, and in Bankai a second crown of flames and a second ring"""
    n,c1,c2,s,b=KIT[z]; c=c2 if bankai else c1; o=Image.new('RGBA',(w,h))
    if bankai:
        big=mul(rel,c1); q=big.resize((round(112*1.2),round(118*1.2)),0); a=np.array(q); a[...,3]=(a[...,3]*.75).astype(np.uint8); o.alpha_composite(Image.fromarray(a,'RGBA'),(max(0,ox-14),max(0,oy-12)))
        m=np.array(big.transpose(Image.FLIP_TOP_BOTTOM)); m[:, 66:]=0; o.alpha_composite(Image.fromarray(m,'RGBA'),(ox,oy))
    o.alpha_composite(panel.crop((0,0,w-ox,118)),(ox,oy)); o.alpha_composite(mul(rel,c),(ox,oy))
    d=np.array(mul(orbr,c)).astype(float); Y,X=np.mgrid[0:52,0:52]; r=np.hypot(X-25.5,Y-26); d[...,:3]*=np.clip(.30+(r/26)**2*.75,0,1)[...,None]; o.alpha_composite(Image.fromarray(d.astype(np.uint8),'RGBA'),(ox+42,oy+32))
    if bankai:
        a=np.zeros((52,52,4),np.uint8); a[(r>21.4)&(r<23.4)]=rgba('#FFFFFF'); a[(r>=23.4)&(r<25)]=rgba(c1); o.alpha_composite(Image.fromarray(a,'RGBA'),(ox+42,oy+32))
    e=im(T+f'{z}/{b if bankai else s}.png').resize((36,36),0); o.alpha_composite(e,(ox+42+8,oy+32+8)); 
    if not bankai: o.alpha_composite(glass,(ox+42,oy+32))
    return o
def onigiri(f,k):
    """9x9, f = 0 empty, 1 half, 2 full"""
    P=['....#....','...#w#...','..#www#..','..#www#..','.#wwwww#.','.#wnnnw#.','#wwnnnww#','#wwnnnww#','.#######.']; o=Image.new('RGBA',(9,9))
    for y,row in enumerate(P):
        for x,q in enumerate(row):
            if q=='.': continue
            on=f==2 or f==1 and x>=4; o.putpixel((x,y),rgba('#0A0C14') if q=='#' else rgba('#F6F1E2' if q=='w' else '#1F4A36') if on else rgba('#2A2F40'))
    return o.resize((9*k,9*k),0)
def base():
    b=Image.open(os.environ['JOGO']).convert('RGB'); b.paste(b.crop((655,618,910,654)),(655,655)); return b.convert('RGBA')
def bar(b,x,y,w,v):
    """slanted bar in the style of the panel, 3 px per point"""
    k=3; d=ImageDraw.Draw(b); n=5
    for j in range(-2,n+2):
        L=x+(n-1-j)*k; d.rectangle((L-2*k,y+j*k,L+w+2*k-1,y+j*k+k-1),fill=rgba('#050914'))
    for j in range(-1,n+1):
        L=x+(n-1-j)*k; d.rectangle((L-k,y+j*k,L+w+k-1,y+j*k+k-1),fill=rgba('#F4F7FF'))
    for j in range(n):
        L=x+(n-1-j)*k; f=round(w*v/k)*k; d.rectangle((L,y+j*k,L+w-1,y+j*k+k-1),fill=rgba('#141A2C')); d.rectangle((L,y+j*k,L+f-1,y+j*k+k-1),fill=rgba(('#FFD27A','#F0962A','#F0962A','#D97B1C','#B45C10')[j]))
        for i in range(1,10): q=L+round(w*i/10/k)*k; d.rectangle((q,y+j*k,q+k-1,y+j*k+k-1),fill=rgba('#050914'))
def food(b,kind):
    x0,x1,y=829,1058,675
    if kind=='a':
        for i in range(10): b.alpha_composite(onigiri(2 if i<7 else 1 if i==7 else 0,3),(x0+i*23-2,y))
    else: b.alpha_composite(onigiri(2,3),(x0-4,y-1)); bar(b,x0+34,y+7,182,.75)
def put_orb(b,z,bankai):
    k=.376*3; o=orb(z,bankai); o=o.resize((round(o.width*k*2),round(o.height*k*2)),0); return b,o,(round(12-26*k),round(9-20*k))
if __name__=='__main__':
    # hunger, two ways, zoomed on the bottom of the screen
    out=Image.new('RGB',(1260,640),(16,19,30)); t=C(size=(1260,640)); t.im=out.convert('RGBA')
    for i,(k,n) in enumerate((('a','A. Bolinhos de arroz'),('b','B. Barra no nosso estilo'))):
        b=base(); food(b,k); t.im.paste(b.crop((300,560,1260,792)).resize((1150,278),Image.LANCZOS),(55,44+i*312)); t.text(n,55,12+i*312,'#FFE066',3,u=1)
    t.im.convert('RGB').save(OUT+'fome-opcoes.jpg',quality=93,subsampling=0)
    # the orbs
    k=2; c=C(size=(1600,850)); c.im=Image.new('RGBA',(1600,850),(92,138,214,255))
    for r,(bk,n) in enumerate(((False,'Shikai'),(True,'Bankai'))):
        c.text(n,20,14+r*420,'#FFFFFF',4,u=1)
        for i,z in enumerate(KIT): c.im.alpha_composite(orb(z,bk,136,150).resize((300,331),0),(12+i*318,58+r*420)); c.text(KIT[z][0],162+i*318,396+r*420,'#FFFFFF',3,'c',u=1)
    c.im.convert('RGB').save(OUT+'circulo-ideia.jpg',quality=93,subsampling=0)
