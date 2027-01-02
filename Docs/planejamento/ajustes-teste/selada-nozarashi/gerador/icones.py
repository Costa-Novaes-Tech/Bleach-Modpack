from PIL import Image
import math
B='/tmp/claude-0/s/306187717434/scratchpad/selada-nozarashi/ic/'
def px(s): s=s.lstrip('#'); return tuple(int(s[i:i+2],16) for i in(0,2,4))+(255,)
C={'K':px('0C0814'),'W':px('FBFCFF'),'P':px('BECAD9'),'S':px('8492A8'),'G':px('6B6A72'),'g':px('9A99A2'),'Y':px('FBE94C'),'y':px('CFAE1E'),'L':px('FFFFE4'),'D':px('4A3A0A'),'B':px('1D1A24'),'A':px('C99A3A'),'H':px('E6BA96'),'h':px('B98B68'),'b':px('E6E1D3')}
def out(rows,n):
    im=Image.new('RGBA',(18,18));q={}
    for y,r in enumerate(rows):
        for x,c in enumerate(r.ljust(18,'.')[:18]):
            if c!='.': q[(x,y)]=C[c]
    for (x,y) in list(q):
        for a in(-1,0,1):
            for b in(-1,0,1):
                if (x+a,y+b) not in q and 0<=x+a<18 and 0<=y+b<18: im.putpixel((x+a,y+b),C['K'])
    for (x,y),c in q.items(): im.putpixel((x,y),c)
    im.save(B+n+'.png'); return im
I={}
I['brutal_cut']=out(['',
'..............WW',
'.............WWP',
'............WPW',
'..........WWWP',
'..........WW',
'........WWWPS',
'.......WW.WP',
'......WWWPS',
'......WW',
'....WWWPS',
'...WW.PS...P',
'...WWPS..P.W..P',
'..WWPS...W.WP.W',
'..WPS..P.WPWP.WP',
'.WPS..GWGgWgGGWgG',
'.GGgGGGGgGGGgGGG',''],'brutal_cut')
I['spiritual_pressure']=out(['',
'....Y..Y..Y..Y',
'...YY.YYYYYY.YY',
'...YLYLLYLLYLYY',
'..YYLLLLLLLLLLYy',
'..YLLLLLLLLLLLLy',
'..YLLLLyLyLLLLyy',
'..yDDLLLLLLLDDy',
'..yDDDDLLLDDDDy',
'..yLDYDLDLDYDLy',
'..yLLLLDDDLLLLy',
'...yLLLLDLLLLy',
'...yyDDDDDDDyy',
'....LDLDLDLDL',
'....LDLDLDLDL',
'....yDDDDDDDy',
'.....LDLDLDL',''],'spiritual_pressure')
I['eyepatch']=out(['',
'..........Y',
'.......Y..YY',
'......YY.YLY.Y...',
'.B....YLYYLYYY..B',
'..BB..YLLYLLYYBB',
'....BBAAAAAAABB',
'...Y.ABBBBBBBA.Y',
'...YYABBWBWBBAYY',
'....YABBBBBBBAY',
'...Y.ABWBrBWBA.Y'.replace('r','A'),
'...YY.ABBBBBA.YY',
'....YY.ABBBA.YY',
'.....YYYAAAYYY',
'......YLLYLLY',
'.......YLYLY',
'........Y.Y',''],'eyepatch')
I['kendo']=out(['........WP',
'........WP',
'.......WWP',
'.......WWP',
'.......WWPS',
'.......WWPS',
'.......WWPS',
'.......WWPS',
'..P....WWPS....P',
'..W.P..WWPS..P.W',
'..WPW..WWPS..WPW',
'.gggWP.WWP..PWggg',
'.GGGgg.WWP..ggGGG',
'..GGGgg.WP.ggGGG',
'...GGGG.WP.GGGG',
'....GGG.W..GGG',
'.....GG....GG',''],'kendo')
s=Image.new('RGB',(4*190,190),(40,40,50))
for i,n in enumerate(I): q=I[n].resize((180,180),0); s.paste(q,(i*190+5,5),q)
s.save(B+'folha.png')
