"""The board. Needs the pictures of fotos.py and four crops of today's recording (h0 to h3)."""
import os, sys; sys.path.insert(0, sys.path[0]); from PIL import Image, ImageDraw, ImageFont, ImageFilter; import numpy as np; from brilho import glow
B = os.path.expanduser('~/bleach-rascunho/dragao/p2/'); OUT = os.path.expanduser('~/bleach-rascunho/dragao/entrega/prancha.jpg'); FD = os.path.expanduser('~/Library/Fonts/')
F = lambda n, b=0: ImageFont.truetype(FD + ('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'), n); BG, CARD, TX, SO, CY = (14, 18, 27), (24, 31, 44), (238, 243, 248), (164, 178, 194), (110, 200, 236); W, M = 1960, 26
P = Image.new('RGB', (W, 9000), BG); d = ImageDraw.Draw(P); y = 22
def op(n): return n if isinstance(n, Image.Image) else Image.open(B + n + '.png').convert('RGB')
def fit(i, w, h, z=1., cx=.5, cy=.5):
    i = op(i); r = max(w / i.width, h / i.height) * z; i = i.resize((round(i.width * r), round(i.height * r)), 1); x, yy = round((i.width - w) * cx), round((i.height - h) * cy); return i.crop((x, yy, x + w, yy + h))
def wrap(x, y, t, f, c, w):
    for par in t.split('\n'):
        l = ''
        for q in par.split(' '):
            if d.textlength((l + ' ' + q).strip(), font=f) > w: d.text((x, y), l, font=f, fill=c); y += int(f.size * 1.36); l = q
            else: l = (l + ' ' + q).strip()
        d.text((x, y), l, font=f, fill=c); y += int(f.size * 1.36)
    return y
def tag(x, y, t): q = d.textlength(t, font=F(16, 1)); d.rectangle((x, y, x + q + 12, y + 23), fill=BG); d.text((x + 6, y + 2), t, font=F(16, 1), fill=TX)
def head(t, s=''):
    global y; d.text((M, y), t, font=F(29, 1), fill=CY); d.text((M + d.textlength(t, font=F(29, 1)) + 16, y + 9), s, font=F(19), fill=SO); y += 46
def row(L, h, gap=10, size=18):
    global y; n = len(L); w = (W - 2 * M - (n - 1) * gap) // n; e = 0
    for i, (im, cap, *k) in enumerate(L): x = M + i * (w + gap); P.paste(fit(im, w, h, *k), (x, y)); e = max(e, wrap(x, y + h + 6, cap, F(size), SO, w - 6))
    y = e + 14
def hud(im):
    im = im.copy(); q = ImageDraw.Draw(im, 'RGBA'); w, h = im.size; s = w // 26; x = (w - 9 * s) // 2; yy = h - s - 4
    for i in range(9): q.rectangle((x + i * s, yy, x + i * s + s - 1, yy + s - 1), fill=(20, 20, 24, 150), outline=(140, 140, 146, 220))
    q.line((w // 2 - 9, h // 2, w // 2 + 9, h // 2), fill=(255, 255, 255, 235), width=3); q.line((w // 2, h // 2 - 9, w // 2, h // 2 + 9), fill=(255, 255, 255, 235), width=3); return im
def glow_old(n):
    """The glow of the first version, to compare."""
    a = np.asarray(Image.open(B + n + '_m.png').convert('RGBA'), np.float32) / 255; b = op(n); rgb = a[..., :3] * a[..., 3:]; l = rgb.max(-1, keepdims=True); rgb = rgb * np.clip((l - .55) / .4, 0, 1) * np.array((.72, .92, 1.08)); m = Image.fromarray((np.clip(rgb, 0, 1) * 255).astype('uint8')).resize(b.size, 1); o = np.asarray(b, np.float32) / 255; k = b.width / 640
    for r, w in ((3, .30), (9, .30), (26, .34)): o = 1 - (1 - o) * (1 - np.clip(np.asarray(m.filter(ImageFilter.GaussianBlur(r * k)), np.float32) / 255 * w, 0, 1))
    return Image.fromarray((np.clip(o, 0, 1) * 255).astype('uint8'))
def ink():
    """The picture for question D-3: one drawn frame, black and white. Made from our own render."""
    a = np.asarray(op('branco').convert('L'), np.float32); m = np.asarray(Image.open(B + 'branco_m.png').convert('RGBA').resize((a.shape[1], a.shape[0]), 1), np.float32)[..., 3] / 255; h, w = a.shape; yy, xx = np.mgrid[0:h, 0:w]; an = np.arctan2(yy - h * .50, xx - w * .70); r = np.hypot(yy - h * .5, (xx - w * .7)) / w; rng = np.random.default_rng(4); L = rng.random(720) ** 2.2; ln = L[((an + np.pi) / (2 * np.pi) * 719).astype(int)]; bg = np.where(r > .16 + .5 * (1 - ln), 245, 12); g = np.asarray(op('branco').convert('L').filter(ImageFilter.GaussianBlur(5)), np.float32); dr = np.where(a < g - 9, 10, 255); out = np.where(m > .5, dr, bg); return Image.fromarray(out.astype('uint8')).resize((w // 2, h // 2), 1).convert('RGB')
d.text((M, y), 'Dragão de gelo da Hyōrinmaru (Shikai): terceira versão', font=F(38, 1), fill=TX); y += 56
y = wrap(M, y, 'Corpo liso, azul tirado da obra, tamanho da obra e brilho próprio. Ele se forma em volta do dono, passa pelo ombro dele, engole o alvo em linha reta, para, fica branco por um instante e se parte em lascas. Dano, alcance, velocidade e tempo são os de hoje. Tudo aqui é desenho nosso; "hoje" é gravação do jogo.', F(21), SO, W - 2 * M) + 10
head('Hoje', 'gravação de 31/12'); row([('h0', 'O corpo nasce atrás do jogador e o atravessa.'), ('h1', 'Tubo de uma cor só, sem luz própria.'), ('h2', 'Flocos do Minecraft escondem quem apanha.'), ('h3', 'Termina em flocos. Nada fica no chão.')], 270)
head('Do começo ao fim', 'as mesmas seis horas nas três câmeras'); C = [('Nasce', 'tick 1'), ('Avança', 'tick 6'), ('Morde', 'tick 10'), ('Para e junta luz', 'tick 21'), ('Parte', 'tick 23'), ('O que sobra', 'tick 44')]; n = 6; w = (W - 2 * M - 50) // 6; h = round(w * .66)
for i, (a, b) in enumerate(C): x = M + i * (w + 10); d.text((x, y), a, font=F(20, 1), fill=TX); d.text((x + d.textlength(a, font=F(20, 1)) + 10, y + 3), b, font=F(16), fill=SO)
y += 32
for v, t in (('fp', '1ª pessoa'), ('lado', 'de lado'), ('alvo', 'pelo segundo alvo')):
    for i in range(6): im = op(f'm{i}_{v}'); P.paste(fit(hud(im) if v == 'fp' else im, w, h), (M + i * (w + 10), y))
    tag(M, y, t); y += h + 8
y += 10; head('De perto'); row([('cab', 'Cabeça: focinho em cunha, presas curvas, olho vermelho sob a sobrancelha, dois chifres curvos.'), ('frente', 'Boca aberta: 2 blocos. Um jogador cabe dentro, como no ep. 104.'), ('nasce', 'Nascimento: o corpo cerca o dono e a cabeça vem de trás, como no ep. 48.')], 400); row([('corpo', 'Corpo: faixas compridas que seguem o corpo e correm, com riscos brancos, como no ep. 48.'), ('ventre', 'Em pleno avanço, visto de baixo: a boca aberta e a juba deitada no pescoço.'), ('coroa', 'Fim: pontas altas no chão e o corpo em lascas no ar.')], 400)
head('Tamanho'); row([('antes_dia', 'Antes: cabeça do tamanho de um jogador, corpo de 1,1 de grossura e 9,6 de comprimento.'), ('prog', 'Agora: cabeça de 4 blocos, corpo de 2 de grossura e 17,5 de comprimento.'), ('escala', 'Em cinza, só a medida das cabeças da Bankai (16,6 de altura): ela continua maior.')], 390)
head('Cor', 'medida nos quadros dos eps. 48 e 104'); row([('corobra', 'A da obra, sem mudar: mais cinza, some no céu e na pedra.'), ('cab', 'ESCOLHIDA: a da obra com um pouco mais de azul.'), ('corazul', 'A de antes: azul demais.')], 390)
def bar(x, w, L, t):
    q = w / len(L)
    for i, c in enumerate(L): d.rectangle((x + i * q, y, x + (i + 1) * q - 2, y + 44), fill=tuple(int(c[k:k + 2], 16) for k in (0, 2, 4)))
    d.text((x, y + 50), t, font=F(17), fill=SO)
bw = (W - 2 * M - 40) // 3; bar(M, bw, ('567F97', '81A3B2', 'A0BEC7', 'BBD2D8', 'E9F3F6'), 'ep. 48, medido'); bar(M + bw + 20, bw, ('44788B', '6695A6', '85B2BD', 'A6D0D4', 'E1F4F5'), 'ep. 104, medido'); bar(M + 2 * bw + 40, bw, ('24506F', '4888AE', '86BCD4', 'BBDEEA', 'F4FBFE'), 'a nossa agora'); y += 88
head('Brilho', 'de noite'); row([(glow_old('antes_noite'), 'Antes: com shader, cada face virava uma cor só, e o chão quase não mudava.'), (glow(B + 'noite0.png', B + 'noite0_m.png'), 'Agora: o desenho inteiro, o brilho que vaza e a luz azul no chão e nas pessoas.'), (glow(B + 'noitecab.png', B + 'noitecab_m.png'), 'De perto: o gelo continua com desenho, não vira mancha branca.')], 390)
head('Neve, 24 blocos e movimento reduzido'); row([('neve0', 'Neve: o contorno azul-escuro separa.', 1.25, .4, .6), ('neve1', 'Neve: a coroa ainda lê.', 1.2, .7, .55), ('longe0', 'A 24 blocos (aumentado): metade das peças.', 1.9, .45, .60), ('longe1', 'A 24 blocos (aumentado): o fim.', 1.9, .75, .60), ('red0', 'Reduzido: o dragão é o mesmo.', 1.25, .4, .6), ('red1', 'Reduzido: menos da metade das lascas, sem faíscas.', 1.2, .7, .55)], 210, 10, 16)
head('Paleta'); L = [('F4FBFE', 'risco, ponta'), ('BBDEEA', 'face clara'), ('86BCD4', 'cor'), ('4888AE', 'sombra'), ('24506F', 'fundo, traço'), ('122E47', 'contorno'), ('8FD0EC', 'luz e halo'), ('FF2B58', 'olho'), ('FFD5DE', 'centro do olho')]; w = (W - 2 * M - 8 * 10) // 9
for i, (c, t) in enumerate(L): x = M + i * (w + 10); d.rectangle((x, y, x + w, y + 62), fill=tuple(int(c[k:k + 2], 16) for k in (0, 2, 4)), outline=(70, 84, 104)); d.text((x, y + 68), '#' + c, font=F(17, 1), fill=TX); d.text((x, y + 91), t, font=F(16), fill=SO)
y += 130; P = P.crop((0, 0, W, y)); P.save(OUT, quality=90, optimize=True); print(P.size, round(os.path.getsize(OUT) / 1e6, 2), 'MB'); q = P.height // 3 + 1
for i in range(3): P.crop((0, i * q, W, min(P.height, (i + 1) * q))).save(B + f'pr{i}.jpg', quality=88)
