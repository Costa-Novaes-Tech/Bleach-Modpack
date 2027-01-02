"""quadros.py '[["name", tick, "view", {options}], ...]' [night|snow|plain]"""
from cena import *; import time
if __name__ == '__main__':
    k = sys.argv[2:]; C = Cena('night' in k, 'snow' in k, 'plain' in k); B = os.path.expanduser('~/bleach-rascunho/dragao/p2/')
    for n, t, v, *o in json.loads(sys.argv[1]): a = time.time(); C.draw(t, v, B + n + '.png', **(o[0] if o else {})); print('T', n, C.faces, C.total, round(time.time() - a, 2), flush=True)
