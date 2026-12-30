import sys; from PIL import Image, ImageDraw
O='/tmp/claude-0/s/306187717434/scratchpad/selada-hyorinmaru/p/'; out,c,w=sys.argv[1],int(sys.argv[2]),int(sys.argv[3]); f=sys.argv[4:]; im=[Image.open(O+n+'.png').convert('RGB') for n in f]; im=[i.resize((w,i.height*w//i.width),1) for i in im]; h=max(i.height for i in im); s=Image.new('RGB',(c*w,-(-len(im)//c)*h))
for k,i in enumerate(im): s.paste(i,(k%c*w,k//c*h)); ImageDraw.Draw(s).text((k%c*w+4,k//c*h+4),f[k],fill='red')
s.save(O+out+'.jpg',quality=88)
