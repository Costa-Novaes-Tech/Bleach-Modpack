import sys
from PIL import Image,ImageDraw
P='/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/p/';o,c,w,*n=sys.argv[1:];c,w=int(c),int(w);r=[]
for x in n: i=Image.open(P+x+'.png').convert('RGB');i=i.resize((w,round(i.height*w/i.width)));ImageDraw.Draw(i).text((4,4),x,fill='red');r.append(i)
h=max(i.height for i in r);s=Image.new('RGB',(c*w+(c-1)*4,-(-len(r)//c)*(h+4)))
for k,i in enumerate(r): s.paste(i,(k%c*(w+4),k//c*(h+4)))
s.save(P+'../'+o,quality=90)
