"""Rice balls of the hunger bar, 9x9 cells: empty, half, full, and the same three under the Hunger effect."""
from kit import *
P=['...###...','..#www#..','..#www#..','.#wwwww#.','.#wwwww#.','#wwmnnww#','#wwnnnws#','#wsnnnss#','.#######.']
FULL={'#':'#0A0C14','w':'#FBF6E8','s':'#D3C6A6','n':'#1D3B31','m':'#2F5B4A'}; BAD={'#':'#10140A','w':'#CBD48C','s':'#94A052','n':'#2C3A18','m':'#46582A'}; VOID={'#':'#0A0C14','w':'#232A3C','s':'#1B2130','n':'#161B28','m':'#161B28'}
o=Image.new('RGBA',(54,9))
for c in range(6):
    k=c%3
    for y,row in enumerate(P):
        for x,q in enumerate(row):
            if q!='.': o.putpixel((c*9+x,y),rgba((FULL if c<3 else BAD)[q] if k==2 or k==1 and x<5 else VOID[q]))
o.save(G+'hud/food.png')
