import hashlib,subprocess,sys,urllib.parse,os,re,time
O='/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/obra/q/'
for n in sys.stdin.read().strip().split('\n'):
    n=n.strip().replace(' ','_')
    if not n: continue
    h=hashlib.md5(n.encode()).hexdigest();f=O+re.sub(r"[^\w.\-]",'_',n)
    if os.path.exists(f): continue
    c=subprocess.run(['curl','-sL','-o',f,'-w','%{http_code}',f'https://static.wikia.nocookie.net/bleach/images/{h[0]}/{h[:2]}/{urllib.parse.quote(n)}/revision/latest?path-prefix=en'],capture_output=True,text=True).stdout
    if c!='200': print(c,n); os.path.exists(f) and os.remove(f)
    time.sleep(.2)
