"""Textures of the status panel, written to the mod (or to SAIDA): panel without words, release overlay, orb, stamina and the label font.
PAINEL = the original status_panel.png with the words painted in it (git show 0b39ff9f:.../hud/status_panel.png)."""
import json,colorsys
from kit import *
src=im(os.environ['PAINEL']); T=os.environ.get('SAIDA_ARTE',R+'src/main/resources/assets/bleachmod/textures').rstrip('/')+'/'; os.makedirs(T+'gui/hud',exist_ok=True); os.makedirs(T+'font',exist_ok=True)
NAVY=(3,14,44,255)
def words_out():
    """each word sits in a leaning plate: rows y0..y1, left edge at the bottom row, right edge at the bottom row, lean per row"""
    a=np.array(src)
    for y0,y1,l,r,k in ((26,38,106,140,.62),(54,66,109,164,.62),(83,95,100,183,.62)):
        for y in range(y0,y1):
            for x in range(l,r+12):
                d=(y1-1-y)*k
                if l+d*.55<=x<=r+d: 
                    p=a[y,x].astype(int); 
                    if p[0]>p[2]+60 and p[1]<90: continue       # the red accents stay
                    if p[2]>200 and p[0]<60 and not (p[0]>150): 
                        if x<l+d+3 or x>r+d-6: continue         # and so do the blue ones
                    a[y,x]=NAVY
    # accents of the third plate: life is red, reiatsu cyan, stamina green
    z=a[78:106,92:206].copy(); red=(z[...,0].astype(int)>z[...,2].astype(int)+30)&(z[...,3]>0); g=np.array(tint(Image.fromarray(z,'RGBA'),.42)); z[red]=g[red]; a[78:106,92:206]=z
    return a
P=words_out(); CX,CY,RO=67.5,58,25.6; yy,xx=np.mgrid[0:P.shape[0],0:P.shape[1]]; D=np.hypot(xx-CX,yy-CY)
Image.fromarray(P,'RGBA').save(T+'gui/hud/status_panel.png')
# release: only the coloured part of flames and ring, in greys, to be tinted with the colour of the form
m=np.zeros(D.shape,bool); m[:,:106]=True; m&=~((xx>93)&(yy>100)); m&=(D>RO)&~((xx>90)&(yy>18)&(yy<104)&(D>37))
f=P[...,:3].astype(float); hi=f.max(-1); sat=np.where(hi>0,(hi-f.min(-1))/np.maximum(hi,1),0); rel=np.zeros(P.shape,np.uint8); rel[...,:3]=np.clip(hi*1.08,0,255)[...,None]; rel[...,3]=np.where(m&(P[...,3]>0),np.clip(sat*1.7,0,1)*P[...,3],0)
Image.fromarray(rel,'RGBA').crop((0,0,112,118)).save(T+'gui/hud/status_release.png')
# orb, 52x52 at (42,32): what fills it while charging, the same in greys when released, and the shine of the glass on top
n=52; Y,X=np.mgrid[0:n,0:n]; d=np.hypot(X+42-CX,Y+32-CY); ins=d<=RO; k=1-Y/(n-1); dots=((X*7+Y*13)%29==0)
def orb_tex(bands,name):
    o=np.zeros((n,n,4),np.uint8); q=np.array(bands,float)[np.minimum(3,(k*4).astype(int))]*np.clip(1.08-(d/RO)**3*.45,0,1.1)[...,None]; q=np.where(dots[...,None],q*.5+127,q); o[...,:3]=q.clip(0,255); o[...,3]=ins*255; Image.fromarray(o,'RGBA').save(T+'gui/hud/'+name)
orb_tex(((230,20,70),(190,20,170),(110,40,240),(40,120,255)),'status_orb_charge.png'); orb_tex(((150,)*3,(190,)*3,(225,)*3,(255,)*3),'status_orb_release.png')
g=P[32:32+n,42:42+n].copy(); lum=g[...,:3].astype(int).sum(-1); g[...,3]=np.where(ins&(lum>240),255,0); Image.fromarray(g,'RGBA').save(T+'gui/hud/status_orb_glass.png')
# stamina
t=im(G+'hud/status_fill_transform.png'); tint(t,.42,.9,.95).save(T+'gui/hud/status_fill_stamina.png'); tint(t,.06,.95,1.).save(T+'gui/hud/status_fill_stamina_low.png')
# label font: 7 rows stretched to 9, leaning, white over black
L=dict(A='.####. ##..## ##..## ###### ###### ##..## ##..##',B='#####. ##..## ##..## #####. ##..## ##..## #####.',C='.##### ##.... ##.... ##.... ##.... ##.... .#####',D='#####. ##..## ##..## ##..## ##..## ##..## #####.',E='###### ##.... ##.... #####. ##.... ##.... ######',F='###### ##.... ##.... #####. ##.... ##.... ##....',
G='.##### ##.... ##.... ##.### ##..## ##..## .#####',H='##..## ##..## ##..## ###### ##..## ##..## ##..##',I='## ## ## ## ## ## ##',J='....## ....## ....## ....## ##..## ##..## .####.',K='##..## ##.##. ####.. ###... ####.. ##.##. ##..##',L='##.... ##.... ##.... ##.... ##.... ##.... ######',
M='##...## ###.### ####### ##.#.## ##...## ##...## ##...##',N='##..## ###.## ###### ##.### ##..## ##..## ##..##',O='.####. ##..## ##..## ##..## ##..## ##..## .####.',P='#####. ##..## ##..## #####. ##.... ##.... ##....',Q='.####. ##..## ##..## ##..## ##.### ##..## .#####',R='#####. ##..## ##..## #####. ####.. ##.##. ##..##',
S='.##### ##.... ##.... .####. ....## ....## #####.',T='###### ###### ..##.. ..##.. ..##.. ..##.. ..##..',U='##..## ##..## ##..## ##..## ##..## ##..## .####.',V='##..## ##..## ##..## ##..## .####. .####. ..##..',W='##...## ##...## ##...## ##.#.## ####### ###.### ##...##',X='##..## ##..## .####. ..##.. .####. ##..## ##..##',Y='##..## ##..## .####. ..##.. ..##.. ..##.. ..##..',Z='###### ....## ...##. ..##.. .##... ##.... ######')
cw,ch=16,12; F_=Image.new('RGBA',(cw*13,ch*2)); 
for i,c in enumerate(sorted(L)):
    rows=L[c].split(); q=Image.new('RGBA',(cw,ch)); on=[(x+1+(8-y)//3,1+y) for y in range(9) for x,v in enumerate(rows[min(6,y*7//9)]) if v=='#']
    for x,y in on:
        for dx,dy in ((1,1),(1,0),(0,1),(-1,0),(0,-1)): q.putpixel((x+dx,y+dy),(0,0,0,255))
    for x,y in on: q.putpixel((x,y),(255,255,255,255))
    F_.paste(q,(i%13*cw,i//13*ch))
F_.save(T+'font/status.png')
if not os.environ.get('SAIDA_ARTE'):
    json.dump({"providers":[{"type":"bitmap","file":"bleachmod:font/status.png","height":12,"ascent":10,"chars":["ABCDEFGHIJKLM","NOPQRSTUVWXYZ"]},{"type":"space","advances":{" ":4}},{"type":"reference","id":"minecraft:include/default"}]},open(F+'font/status.json','w'),indent=2)
