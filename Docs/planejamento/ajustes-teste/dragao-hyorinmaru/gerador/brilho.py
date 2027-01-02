"""Our own glow, as the mod can do it after the shader pack: what shines is drawn apart, blurred in four widths and added. It is weaker over what is already clear, so the ice keeps its drawing."""
from PIL import Image, ImageFilter
import numpy as np
def glow(base, mask, k=1.):
    b = Image.open(base).convert('RGB'); a = np.asarray(Image.open(mask).convert('RGBA'), np.float32) / 255; rgb = a[..., :3] * a[..., 3:]; l = rgb.max(-1, keepdims=True); rgb = rgb * np.clip((l - .42) / .5, 0, 1) * np.array((.50, .80, 1.05)); m = Image.fromarray((np.clip(rgb, 0, 1) * 255).astype('uint8')).resize(b.size, 1); out = np.asarray(b, np.float32) / 255; s = b.width / 640; keep = 1 - .80 * np.clip(out.max(-1, keepdims=True) * 1.15, 0, 1)
    for r, w in ((2.5, .34), (8, .36), (22, .40), (55, .34)): out = 1 - (1 - out) * (1 - np.clip(np.asarray(m.filter(ImageFilter.GaussianBlur(r * s)), np.float32) / 255 * w * k * keep, 0, 1))
    return Image.fromarray((np.clip(out, 0, 1) * 255).astype('uint8'))
