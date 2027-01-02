import sys
from PIL import Image
Q='/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/obra/q/'
o,h,*fs=sys.argv[1:];h=int(h);r=[]
for f in fs:
    i=Image.open(Q+f).convert('RGB');r.append(i.resize((round(i.width*h/i.height),h),Image.LANCZOS))
s=Image.new('RGB',(sum(i.width+6 for i in r),h));x=0
for i in r: s.paste(i,(x,0));x+=i.width+6
s.save(Q+'../'+o,quality=88);print(s.size)
