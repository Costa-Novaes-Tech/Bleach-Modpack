"""The creation screens with the second round of title art. Usage: SAIDA=<dir> python3 telas_titulo.py"""
import os,sys; AQUI=os.path.dirname(os.path.abspath(__file__)); os.environ['SAIDA']=AQUI; sys.dont_write_bytecode=True; sys.path[:0]=[AQUI,AQUI+'/../criacao']
import criacao as C, titulos2 as TI
from PIL import Image,ImageDraw
C.MINHA=AQUI+'/tmp/skin.png'; TIT={'v':None}
def plaque(s,t): s.im.info['tit']=1
C.T.plaque=plaque
def salva(c,n,q=93):
    i=Image.open(f"{AQUI}/titulos-2/{TIT['v']}.png"); c.put(i,220,TIT.get('y',-4)); c.im.convert('RGB').save(f'{AQUI}/{n}.jpg',quality=q,subsampling=0); print(n,c.log or '')
C.salva=salva
def prancha():
    F=C.FT; w=1260; h=792; o=Image.new('RGB',(2*w+90,100+5*250+70+h+40),'#0B1020'); d=ImageDraw.Draw(o); d.text((30,22),'Títulos novos, segunda rodada: a linguagem dos menus, uma peça para cada tela',font=F(38,True),fill='#F4D35E')
    P=C.kit.im('ui/header_plaque.png').convert('RGBA'); L=[(P,'Hoje','Placa dos menus','Só para comparar; não muda.')]+[(Image.open(f'{AQUI}/titulos-2/{k}_pt_br.png'),a,b,c) for k,a,b,c in (
     ('raca','Raça','Borboleta Infernal, que guia a passagem entre os mundos','Asas pretas com crescentes vermelhos: episódio 48 (anime).'),
     ('aparencia','Aparência','O uniforme aberto: gola cruzada, mangas e punho claro','Uniforme dos shinigamis: capítulos 52 e 56.'),
     ('zanpakuto','Primeira Zanpakutō','A placa é a espada: cabo, guarda e lâmina','Katana selada: capítulo 408 e episódio 376.'),
     ('conforto','Conforto','A genciana, flor da 4ª Divisão, a que cura','Quadro das flores das Divisões. Placa arredondada, sem cortes.'))]
    for i,(m,a,b,c) in enumerate(L):
        y=100+i*250; q=m.resize((m.width*3,m.height*3),0); o.paste(q,(30+(1440-q.width)//2,y+(216-q.height)//2),q); d.text((1530,y+48),a,font=F(34,True),fill='#F4D35E'); d.text((1530,y+98),b,font=F(27),fill='#DCE6F4'); d.text((1530,y+138),c,font=F(24),fill='#A9B8CC')
        if i==0: d.line([(30,y+236),(o.width-30,y+236)],fill='#1E6FB8',width=2)
    y=100+5*250+20; d.text((30,y),'Raça, com o título novo',font=F(25),fill='#DCE6F4'); d.text((60+w,y),'Aparência, com o título novo',font=F(25),fill='#DCE6F4')
    for i,n in enumerate(('titulo-1-raca','titulo-2-aparencia')): o.paste(Image.open(f'{AQUI}/{n}.jpg'),(30+i*(w+30),y+38))
    o.save(AQUI+'/prancha-titulos-2.jpg',quality=91); print(o.size)
if __name__=='__main__':
    TIT.update(v='raca_pt_br',y=-4); C.raca('shinigami','titulo-1-raca',True)
    d=dict(outfit='rukia',hair='ichigo',eyes='ichigo',mouth='',skin='#F3D2B5',hc=None,ec=None)
    TIT.update(v='aparencia_pt_br',y=-6); C.aparencia('titulo-2-aparencia',d,'hair')
    TIT.update(v='conforto_pt_br',y=-6); C.conforto('titulo-4-conforto','flashes',dict(flashes='reduced',shake=50,motion=0,hit_pause=1,area=0,hud=43),'reduced')
    prancha()
