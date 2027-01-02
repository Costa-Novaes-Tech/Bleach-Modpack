"""Small software renderer: Minecraft avatars composed exactly like SkinCompositor, and the mod's own item models. Orthographic, like InventoryScreen."""
import json,math
import numpy as np
from PIL import Image
from kit import F,rgba
from mc import png
A=F+'textures/appearance/'; CAT={p['id']:p for p in json.load(open(F[:F.index('/assets/')]+'/data/bleachmod/appearance/catalog.json'))['pieces']}
def compose(outfit='',hair='',eyes='',mouth='',skin='#F3D2B5',hc=None,ec=None):
    o=Image.new('RGBA',(128,128))
    for cat,i in (('base','default'),('outfit',outfit),('eyes',eyes),('mouth',mouth),('hair',hair)):
        if not i: continue
        p=CAT[f'{cat}:{i}']
        for l in p['layers']:
            m=np.array(Image.open(F+l['texture'].split(':')[1]).convert('RGBA').resize((128,128),0)).astype(float); t={'skin':skin,'hair':hc or p.get('defaultColor','#FFFFFF'),'eye':ec or p.get('defaultColor','#FFFFFF')}.get(l['tint'])
            if t: m[...,:3]*=np.array(rgba(t)[:3])/255
            o.alpha_composite(Image.fromarray(m.astype(np.uint8),'RGBA'))
    return o
def rot(ax,ay,az):
    a,b,c=map(math.radians,(ax,ay,az)); ca,sa,cb,sb,cc,sc=math.cos(a),math.sin(a),math.cos(b),math.sin(b),math.cos(c),math.sin(c)
    return np.array([[cc,-sc,0],[sc,cc,0],[0,0,1]])@np.array([[cb,0,sb],[0,1,0],[-sb,0,cb]])@np.array([[1,0,0],[0,ca,-sa],[0,sa,ca]])
def box(lo,hi,tex,infl=0):
    "faces of a box; tex: dict side -> RGBA array. Side names: n=front (+z, towards the viewer), s, e(+x), w(-x), u, d"
    x0,y0,z0=[a-infl for a in lo]; x1,y1,z1=[a+infl for a in hi]; X,Y,Z=x1-x0,y1-y0,z1-z0
    G=dict(n=((x0,y1,z1),(X,0,0),(0,-Y,0),(0,0,1)),s=((x1,y1,z0),(-X,0,0),(0,-Y,0),(0,0,-1)),w=((x0,y1,z0),(0,0,Z),(0,-Y,0),(-1,0,0)),e=((x1,y1,z1),(0,0,-Z),(0,-Y,0),(1,0,0)),u=((x0,y1,z0),(X,0,0),(0,0,Z),(0,1,0)),d=((x0,y0,z1),(X,0,0),(0,0,-Z),(0,-1,0)))
    return [[np.array(v,float) for v in G[k]]+[t] for k,t in tex.items() if t is not None and t.size]
def mv(fs,R=np.eye(3),piv=(0,0,0),off=(0,0,0)):
    piv=np.array(piv,float); off=np.array(off,float); return [[R@(f[0]-piv)+piv+off,R@f[1],R@f[2],R@f[3],f[4]] for f in fs]
def part(sk,u,v,w,h,d,lo,infl=0):
    s=sk.shape[0]//64; c=lambda a,b,q,r: sk[b*s:(b+r)*s,a*s:(a+q)*s]
    return box(lo,(lo[0]+w,lo[1]+h,lo[2]+d),dict(w=c(u,v+d,d,h),n=c(u+d,v+d,w,h),e=c(u+d+w,v+d,d,h),s=c(u+2*d+w,v+d,w,h),u=c(u+d,v,w,d),d=c(u+d+w,v,w,d)),infl)
def avatar(skin,ra=(0,0,-4),la=(0,0,4),head=(0,0,0),rl=(0,0,0),ll=(0,0,0),slim=False,held=None,heldl=None):
    "ra/la: arm rotations (x: forward is negative, z: opens). held: faces in hand space, attached to the right hand (viewer's left)."
    k=np.array(skin); a=3 if slim else 4; f=[]
    f+=mv(part(k,16,16,8,12,4,(-4,12,-2))+part(k,16,32,8,12,4,(-4,12,-2),.25))
    f+=mv(part(k,0,0,8,8,8,(-4,24,-4))+part(k,32,0,8,8,8,(-4,24,-4),.5),rot(*head),(0,24,0))
    r=part(k,40,16,a,12,4,(-4-a,12,-2))+part(k,40,32,a,12,4,(-4-a,12,-2),.25)+(mv(held,off=(-6,13,0)) if held else []); f+=mv(r,rot(*ra),(-5,22,0))
    l=part(k,32,48,a,12,4,(4,12,-2))+part(k,48,48,a,12,4,(4,12,-2),.25)+(mv(heldl,off=(6,13,0)) if heldl else []); f+=mv(l,rot(*la),(5,22,0))
    f+=mv(part(k,0,16,4,12,4,(-4,0,-2))+part(k,0,32,4,12,4,(-4,0,-2),.25),rot(*rl),(-2,12,0)); f+=mv(part(k,16,48,4,12,4,(0,0,-2))+part(k,0,48,4,12,4,(0,0,-2),.25),rot(*ll),(2,12,0)); return f
def item(n,straight=True):
    "elements of an item model, blade up"
    j=json.load(open(F+f'models/item/{n}.json')); T=dict(j['textures']); e=j.get('elements')
    if not e: e=json.load(open(F+'models/item/'+j['parent'].split('/')[-1]+'.json'))['elements']
    def tx(t):
        t=T[t[1:]]; ns,p=t.split(':'); m=png(p+'.png') if ns=='minecraft' else Image.open(F+'textures/'+p+'.png').convert('RGBA'); return np.array(m.crop((0,0,16,16)))
    f=[]
    for q in e:
        S={}
        for a,b in (('north','s'),('south','n'),('east','e'),('west','w'),('up','u'),('down','d')):
            if a in q['faces']: S[b]=tx(q['faces'][a]['texture'])
        g=box(q['from'],q['to'],S); r=q.get('rotation')
        if r and not (straight and r['axis']=='z' and r['angle']==-45): g=mv(g,rot(*[r['angle'] if r['axis']==x else 0 for x in 'xyz']),r['origin'])
        elif r is None and straight: g=mv(g,rot(0,0,45),(8,8,8))
        f+=g
    return mv(f,off=(-8,0,-8))
def raster(fs,k,yaw=0,pitch=0,roll=0,ss=2,light=(-.28,.55,.9)):
    "k: screen px per Minecraft px. Returns the trimmed image and the (x,y) of the model origin in it."
    R=rot(pitch,0,0)@rot(0,yaw,0)@rot(0,0,roll); fs=mv(fs,R); K=k*ss; P=np.array([p for f in fs for p in (f[0],f[0]+f[1],f[0]+f[2],f[0]+f[1]+f[2])]); x0,y0=P[:,0].min(),P[:,1].max(); W=int((P[:,0].max()-x0)*K)+3; H=int((y0-P[:,1].min())*K)+3
    C=np.zeros((H,W,4),np.uint8); Z=np.full((H,W),-1e9); L=np.array(light)/np.linalg.norm(light)
    for o,u,v,n,t in fs:
        if n[2]<=1e-6: continue
        o2=np.array([(o[0]-x0)*K,(y0-o[1])*K]); U=np.array([u[0],-u[1]])*K; V=np.array([v[0],-v[1]])*K; D=U[0]*V[1]-U[1]*V[0]
        if abs(D)<1e-6: continue
        c=np.array([o2,o2+U,o2+V,o2+U+V]); a,b=np.floor(c.min(0)).astype(int),np.ceil(c.max(0)).astype(int)+1; a=np.maximum(a,0); b=np.minimum(b,(W,H))
        yy,xx=np.mgrid[a[1]:b[1],a[0]:b[0]]; px,py=xx+.5-o2[0],yy+.5-o2[1]; s=(px*V[1]-py*V[0])/D; q=(U[0]*py-U[1]*px)/D; ok=(s>=0)&(s<1)&(q>=0)&(q<1); th,tw=t.shape[:2]
        c=t[(q.clip(0,.9999)*th).astype(int),(s.clip(0,.9999)*tw).astype(int)]; z=o[2]+s*u[2]+q*v[2]; sub=np.s_[a[1]:b[1],a[0]:b[0]]; ok&=(c[...,3]>25)&(z>Z[sub]); sh=.62+.38*max(0,float(n@L))
        cc=c.astype(float); cc[...,:3]*=sh; al=cc[...,3:4]/255; old=C[sub].astype(float); new=np.concatenate([cc[...,:3]*al+old[...,:3]*(1-al)*(old[...,3:4]>0),np.maximum(cc[...,3:4],old[...,3:4])],-1); C[sub]=np.where(ok[...,None],new,old).astype(np.uint8); Z[sub]=np.where(ok,z,Z[sub])
    im=Image.fromarray(C,'RGBA'); pm=np.array(im).astype(float); pm[...,:3]*=pm[...,3:]/255; im=Image.fromarray(pm.astype(np.uint8),'RGBA').resize((max(1,W//ss),max(1,H//ss)),Image.BOX); q=np.array(im).astype(float); q[...,:3]=np.where(q[...,3:]>0,q[...,:3]*255/np.maximum(q[...,3:],1),0).clip(0,255); return Image.fromarray(q.astype(np.uint8),'RGBA'),(-x0*k,y0*k)
