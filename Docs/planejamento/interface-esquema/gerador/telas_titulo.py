"""The four screens of the previous delivery with the new title art. Usage: SAIDA=<dir> python3 telas_titulo.py"""
import os,sys; AQUI=os.path.dirname(os.path.abspath(__file__)); os.environ['SAIDA']=AQUI; sys.dont_write_bytecode=True; sys.path[:0]=[AQUI,AQUI+'/../criacao']
import criacao as C, titulos as TI
from PIL import Image,ImageDraw
C.MINHA=AQUI+'/tmp/skin.png'; TIT={'v':None}
def plaque(s,t): s.im.info['tit']=1
C.T.plaque=plaque
def salva(c,n,q=93):
    i=Image.open(f"{AQUI}/titulos/{TIT['v']}.png"); c.put(i,220,TIT.get('y',-4)); c.im.convert('RGB').save(f'{AQUI}/{n}.jpg',quality=q,subsampling=0); print(n,c.log or '')
C.salva=salva
def prancha():
    F=C.FT; w=1240; h=round(w*792/1260); o=Image.new('RGB',(2*w+90,3*(h+60)+330+110),'#0B1020'); d=ImageDraw.Draw(o); d.text((30,22),'Títulos novos da criação de personagem',font=F(38,True),fill='#F4D35E')
    z='carrossel-1-benihime' if os.path.exists(AQUI+'/carrossel-1-benihime.jpg') else 'titulo-3-zanpakuto'
    L=[('titulo-1-raca','Conceito A, recomendado: lugares da Soul Society. Aqui, o portal Senkaimon'),('titulo-1b-raca-conceito-b','Conceito B: letra de capa de capítulo, preto e duas tintas'),('titulo-2-aparencia','A na Aparência: a placa da loja do Urahara, que fornece os corpos'),(z,'A na Zanpakutō: a faixa do uniforme e a espada deitada, como em jinzen'),('titulo-4-conforto','A no Conforto: o quartel da 4ª Divisão, a que cura')]
    for i,(n,t) in enumerate(L): x=30+(i%2)*(w+30); y=100+(i//2)*(h+60); d.text((x,y),t,font=F(23),fill='#DCE6F4'); o.paste(Image.open(f'{AQUI}/{n}.jpg').resize((w,h),Image.LANCZOS),(x,y+36))
    x=60+w; y=100+2*(h+60); d.text((x,y),'As peças, 2x o tamanho de uso (480x72, fundo transparente)',font=F(23),fill='#DCE6F4')
    for i,k in enumerate(('raca','aparencia','zanpakuto','conforto')): m=Image.open(f'{AQUI}/titulos/{k}_pt_br.png').resize((960,144),0); o.paste(m,(x+120,y+50+i*185),m)
    o=o.crop((0,0,o.width,100+3*(h+60))); o.save(AQUI+'/prancha-titulos.jpg',quality=89); print(o.size)
if __name__=='__main__':
    TIT.update(v='raca_pt_br',y=-4); C.raca('shinigami','titulo-1-raca',True)
    TIT.update(v='conceito_b_raca'); C.raca('shinigami','titulo-1b-raca-conceito-b',True)
    d=dict(outfit='rukia',hair='ichigo',eyes='ichigo',mouth='',skin='#F3D2B5',hc=None,ec=None)
    TIT.update(v='aparencia_pt_br',y=-6); C.aparencia('titulo-2-aparencia',d,'hair')
    TIT.update(v='conforto_pt_br',y=-6); C.conforto('titulo-4-conforto','flashes',dict(flashes='reduced',shake=50,motion=0,hit_pause=1,area=0,hud=43),'reduced')
    TIT.update(v='zanpakuto_pt_br',y=-4)
    if not os.path.exists(AQUI+'/carrossel-1-benihime.jpg'): C.primeira('titulo-3-zanpakuto')
    prancha()
