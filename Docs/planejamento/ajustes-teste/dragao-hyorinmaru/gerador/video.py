"""previa.mp4: real time, then half speed; at last by night with the glow. 40 pictures a second, half a tick each."""
import subprocess, os; from PIL import Image, ImageDraw, ImageFont; from brilho import glow
B = os.path.expanduser('~/bleach-rascunho/dragao/film2/'); OUT = os.path.expanduser('~/bleach-rascunho/dragao/entrega/previa.mp4'); FD = os.path.expanduser('~/Library/Fonts/')
F = lambda n, b=1: ImageFont.truetype(FD + ('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'), n); f1, f2, f3, f4 = F(22), F(17, 0), F(19), F(15)
BG, TX, SO, CY = (15, 18, 26), (238, 242, 246), (160, 172, 186), (99, 187, 228); W, H = 1288, 960
EV = [(0, 5, 'CERCA E PASSA POR ELE'), (5, 10, 'AVANÇA'), (10, 13, 'ACERTO'), (13, 17, 'AVANÇA'), (17, 19.3, 'ACERTO'), (19.3, 22.6, 'PARA E JUNTA A LUZ'), (22.6, 30, 'PARTE'), (30, 88, 'O QUE SOBRA')]
def hud(im):
    d = ImageDraw.Draw(im, 'RGBA'); w, h = im.size; s = 30; x = (w - 9 * s) // 2; y = h - s - 5
    for i in range(9): d.rectangle((x + i * s, y, x + i * s + s - 2, y + s - 2), fill=(20, 20, 24, 150), outline=(130, 130, 136, 220) if i else (240, 240, 240, 255), width=2)
    d.line((w // 2 - 8, h // 2, w // 2 + 8, h // 2), fill=(255, 255, 255, 230), width=2); d.line((w // 2, h // 2 - 8, w // 2, h // 2 + 8), fill=(255, 255, 255, 230), width=2); return im
def tag(d, x, y, t): w = d.textlength(t, font=f4); d.rectangle((x, y, x + w + 12, y + 22), fill=BG); d.text((x + 6, y + 2), t, font=f4, fill=TX)
def pic(kind, v, k):
    f = f'{B}{kind}_{v}_{k + 20:04d}'; return glow(f + '.jpg', f + '_m.png') if kind == 'night' else Image.open(f + '.jpg').convert('RGB')
def frame(kind, k, title, sub):
    im = Image.new('RGB', (W, H), BG); d = ImageDraw.Draw(im); t = k / 2; im.paste(hud(pic(kind, 'fp', k)), (0, 48)); im.paste(pic(kind, 'lado', k), (4, 536)); d.text((12, 11), title, font=f1, fill=TX); d.text((24 + d.textlength(title, font=f1), 15), sub, font=f2, fill=SO)
    im.paste(pic(kind, 'alvo', k), (776, 48)); tag(d, 776, 48, 'pelo segundo alvo')
    tag(d, 0, 48, '1ª pessoa'); tag(d, 4, 536, 'de lado'); s = f'tick {max(0, int(t))}'; d.text((W - 14 - d.textlength(s, font=f3), 13), s, font=f3, fill=TX)
    for a, b, l in EV:
        if a <= t < b: w = d.textlength(l, font=f3); hot = l in ('ACERTO', 'PARTE'); d.rectangle((W - 130 - w - 20, 8, W - 130, 40), fill=CY if hot else (40, 48, 62)); d.text((W - 140 - w, 13), l, font=f3, fill=BG if hot else TX)
    return im
p = subprocess.Popen(['ffmpeg', '-v', 'error', '-y', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', f'{W}x{H}', '-r', '40', '-i', '-', '-c:v', 'libx264', '-profile:v', 'high', '-crf', '21', '-preset', 'slow', '-pix_fmt', 'yuv420p', '-movflags', '+faststart', OUT], stdin=subprocess.PIPE); n = 0
def play(kind, a, b, rep, title, sub, h0=24, h1=30):
    global n
    for k in range(a, b):
        x = frame(kind, k, title, sub).tobytes()
        for _ in range(rep + (h0 if k == a else 0) + (h1 if k == b - 1 else 0)): p.stdin.write(x); n += 1
T = 'Dragão de gelo'
play('day', -8, 176, 1, T, 'tempo real'); play('day', -8, 130, 2, T, 'metade da velocidade'); play('night', -6, 130, 1, T, 'tempo real, de noite, com o brilho novo'); play('night', -6, 110, 2, T, 'metade da velocidade, de noite')
p.stdin.close(); p.wait(); print('VIDEO', round(os.path.getsize(OUT) / 1e6, 1), 'MB', round(n / 40, 1), 's')
