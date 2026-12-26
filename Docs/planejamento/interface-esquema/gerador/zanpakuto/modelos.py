"""Corrected sealed models. Reads the repo (never writes there) and writes modelos/assets/bleachmod/... ready to copy, plus modelos-antes-depois.jpg."""
import os,sys,json; AQUI=os.path.dirname(os.path.abspath(__file__)); os.environ['SAIDA']=AQUI; sys.dont_write_bytecode=True; sys.path[:0]=[AQUI,AQUI+'/../criacao']
import numpy as np
from PIL import Image,ImageDraw
import criacao as C, boneco as B
from boneco import *
R=F; O=AQUI+'/modelos/assets/bleachmod/'; os.makedirs(O+'models/item',exist_ok=True); os.makedirs(O+'textures/item/zanpakuto',exist_ok=True)
h=lambda c:tuple(int(c[i:i+2],16) for i in (1,3,5))+(255,)
def tex(n,f,s=16):
    i=Image.new('RGBA',(s,s)); r=np.random.default_rng(len(n)*7); [i.putpixel((x,y),h(f(x,y,r.random()))) for y in range(s) for x in range(s)]; i.save(O+f'textures/item/zanpakuto/{n}.png'); return f'bleachmod:item/zanpakuto/{n}'
def wrap(x,y,q): # 32x32; the handle uses columns 0-5: crossed cord with a grey diamond in each gap (ch. 116, 301, 379)
    a=x%6; b=y%6; d=abs(a-2.5)+abs(b-2.5)
    if d<1.6: return '#B4BAC4' if b<3 else '#868D99'
    if d<2.6: return '#202839'
    return '#7583A0' if 3.4<d<4.6 else '#525F7A'
steel=lambda x,y,q:'#C9CED6' if y<2 or x<1 else '#6D737E' if y>13 or x>14 else '#A3A9B3' if q>.8 else '#979DA8' if q>.25 else '#8B919C'
tubo=lambda x,y,q:'#46260F' if x<3 else '#70421D' if x<6 else '#946232' if x<8 else '#613818' if x<12 else '#3A1E0C'
T=dict(wrap=tex('senbonzakura_wrap',wrap,32),steel=tex('sealed_steel',steel),wood=tex('benihime_cane',lambda x,y,q:tubo(x,y,q) if q>.12 else '#543014'))
def lado(t,uv=(0,0,16,16)): return {k:{'uv':list(uv),'texture':t} for k in ('north','south','east','west','up','down')}
def el(n,a,b,t,uv=(0,0,16,16)): return dict(name=n,**{'from':a,'to':b},rotation=dict(axis='z',angle=-45,origin=[8,8,8]),faces=lado(t,uv))
def senbon(n):
    j=json.load(open(R+f'models/item/{n}.json')); e=[q for q in j['elements'] if q.get('name') not in('blue_wrapped_handle','gold_pommel','white_binding','senbon_square_guard')]
    novo=[el('wrapped_handle',[7.35,.45,7.35],[8.65,7,8.65],'#wrap',(0,0,3,15)),el('steel_pommel',[7.2,0,7.2],[8.8,.7,8.8],'#steel'),
      el('window_guard',[4.9,7,6],[5.4,7.5,10],'#steel'),el('window_guard',[10.6,7,6],[11.1,7.5,10],'#steel'),el('window_guard',[5.4,7,6],[10.6,7.5,6.5],'#steel'),el('window_guard',[5.4,7,9.5],[10.6,7.5,10],'#steel'),
      el('window_cross',[5.4,7.05,7.78],[10.6,7.45,8.22],'#steel'),el('window_cross',[7.78,7.06,6.5],[8.22,7.44,9.5],'#steel'),el('guard_washer',[7.2,6.9,7.2],[8.8,7.75,8.8],'#steel')]
    j['elements']=novo+e; j['textures'].pop('gold',None); j['textures'].update(wrap=T['wrap'],steel=T['steel']); json.dump(j,open(O+f'models/item/{n}.json','w'),indent=1); return len(j['elements'])
def beni(n):
    j=json.load(open(R+f'models/item/{n}.json')); g=0
    for q in j['elements']:
        ts={f['texture'] for f in q['faces'].values()}
        if '#gold' in ts:
            g+=1; k='#steel' if g>14 or g==19 else '#hook' # 14 pieces of brown curve, 4 of steel tip, steel ring
            for f in q['faces'].values(): f['texture']=k
    j['textures'].pop('gold',None); j['textures'].update(wood=T['wood'],hook=T['wood'],steel=T['steel']); json.dump(j,open(O+f'models/item/{n}.json','w'),indent=1); return len(j['elements'])
def item2(n,raiz=O):
    "boneco.item for the corrected files, honouring the uv"
    j=json.load(open(raiz+f'models/item/{n}.json')); T=j['textures']; f=[]
    for q in j['elements']:
        S={}
        for a,b in (('north','s'),('south','n'),('east','e'),('west','w'),('up','u'),('down','d')):
            if a not in q['faces']: continue
            t=T[q['faces'][a]['texture'][1:]]; ns,p=t.split(':'); m=B.png(p+'.png') if ns=='minecraft' else Image.open((O if os.path.exists(O+f'textures/{p}.png') else R)+f'textures/{p}.png').convert('RGBA'); k=m.width/16; u=q['faces'][a].get('uv',[0,0,16,16])
            S[b]=np.array(m.crop((int(u[0]*k),int(u[1]*k),max(int(u[0]*k)+1,int(u[2]*k)),max(int(u[1]*k)+1,int(u[3]*k)))))
        f+=box(q['from'],q['to'],S)
    return mv(f,off=(-8,0,-8))
if __name__=='__main__':
    for n in ('senbonzakura','senbonzakura_shikai','senbonzakura_bankai','senbonzakura_senkei'): print(n,senbon(n))
    for n in ('benihime','benihime_bankai'): print(n,beni(n))
    F2=C.FT; o=Image.new('RGB',(1500,1000),'#1A2338'); d=ImageDraw.Draw(o)
    for i,(n,t) in enumerate((('senbonzakura','Senbonzakura'),('benihime','Benihime'))):
        for k,(f,s) in enumerate(((item(n),'antes'),(item2(n),'depois'))):
            x=30+(i*2+k)*368; d.text((x,16),f'{t}, {s}',font=F2(24),fill='#F4D35E' if k else '#A9B8CC'); a,_=raster(f,27,yaw=28,pitch=24,ss=3); a=a.crop((0,a.height-560,a.width,a.height)) if a.height>560 else a; o.paste(a,(x+20,60),a)
            a,_=raster(f,11.5,yaw=20,pitch=0,roll=-90,ss=3); o.paste(a,(x+4,700+0*k),a) if a.width<366 else o.paste(a.resize((350,round(a.height*350/a.width)),1),(x+4,700),a.resize((350,round(a.height*350/a.width)),1))
            a,_=raster([g for g in f if g[0][1]<9],24,yaw=0,pitch=88,ss=3); o.paste(a,(x+60,800),a)
    o.save(AQUI+'/modelos-antes-depois.jpg',quality=93)
