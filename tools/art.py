"""Гладкая отрисовка: бесшовный шум, объёмные камни, гранёные кристаллы и фигуры со сглаживанием."""
import math, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

S = 64   # сторона текстуры блока
K = 4    # запас разрешения при рисовании фигур

def clip(a):
    return np.clip(a, 0, 255)

def value_noise(size, cells, seed):
    """Бесшовный плавный шум 0..1."""
    r = np.random.default_rng(seed)
    grid = r.random((cells, cells))
    t = np.arange(size) / size * cells
    i = t.astype(int)
    f = t - i
    f = f * f * (3 - 2 * f)
    j = (i + 1) % cells
    a = grid[np.ix_(i, i)]; b = grid[np.ix_(i, j)]
    c = grid[np.ix_(j, i)]; d = grid[np.ix_(j, j)]
    fx = f[None, :]; fy = f[:, None]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy

def fbm(size, seed, cells=4, octaves=3):
    out, weight, total = 0, 1.0, 0.0
    for o in range(octaves):
        out = out + value_noise(size, cells * 2 ** o, seed + o * 31) * weight
        total += weight
        weight *= 0.55
    return out / total

def smooth(edge0, edge1, x):
    t = np.clip((x - edge0) / (edge1 - edge0), 0, 1)
    return t * t * (3 - 2 * t)

def voronoi(seed, count, stretch=1.0, size=S):
    r = np.random.default_rng(seed)
    pts = r.random((count, 2)) * size
    y, x = np.mgrid[0:size, 0:size].astype(float)
    # искажение, чтобы грани камней не были прямыми
    x = x + (fbm(size, seed + 5, 5) - 0.5) * 7
    y = y + (fbm(size, seed + 9, 5) - 0.5) * 7
    d = []
    for px, py in pts:
        dx = np.abs((x - px) % size); dx = np.minimum(dx, size - dx) / stretch
        dy = np.abs((y - py) % size); dy = np.minimum(dy, size - dy)
        d.append(np.hypot(dx, dy))
    d = np.stack(d)
    order = np.argsort(d, axis=0)
    first = np.take_along_axis(d, order[:1], 0)[0]
    second = np.take_along_axis(d, order[1:2], 0)[0]
    return order[0], second - first

def stone(base, seed, count=13, stretch=1.0, seam=None, depth=1.0):
    """Скруглённые камни со светом сверху слева."""
    ids, edge = voronoi(seed, count, stretch)
    r = np.random.default_rng(seed + 1)
    tone = r.uniform(-11, 11, count)[ids]
    grain = (fbm(S, seed + 2, 8) - 0.5) * 26
    height = smooth(0, 7, edge) * 6 + fbm(S, seed + 3, 6) * 1.6
    shade = (height - np.roll(np.roll(height, 2, 0), 2, 1)) * 11 * depth
    rgb = np.array(base, float)[None, None, :] + (tone + grain + np.clip(shade, -34, 30))[..., None]
    gap = (1 - smooth(0.4, 2.6, edge))[..., None]
    if seam is None:
        rgb = rgb * (1 - gap * 0.34)
    else:
        glow = (1 - smooth(0.6, 6.0, edge))[..., None]
        rgb = rgb + (np.array(seam, float) - rgb) * glow * 0.35
        rgb = rgb * (1 - gap) + np.array(seam, float) * gap
    return to_image(rgb)

def to_image(rgb, alpha=None):
    a = np.full(rgb.shape[:2], 255.0) if alpha is None else alpha
    return Image.fromarray(np.dstack([clip(rgb), clip(a)]).astype(np.uint8), "RGBA")

def shift(color, k):
    return tuple(int(max(0, min(255, c + k))) for c in color[:3])

def mix(a, b, t):
    return tuple(int(x + (y - x) * t) for x, y in zip(a[:3], b[:3]))

class Canvas:
    """Рисование в увеличенном размере; done() уменьшает со сглаживанием."""
    def __init__(self, w=S, h=None, k=K, base=None):
        h = h or w
        self.w, self.h, self.k = w, h, k
        self.img = Image.new("RGBA", (w * k, h * k), (0, 0, 0, 0))
        if base is not None:
            self.img.alpha_composite(base.resize((w * k, h * k), Image.BICUBIC))

    def _p(self, pts):
        return [(x * self.k, y * self.k) for x, y in pts]

    def layer(self, fn, blur=0):
        over = Image.new("RGBA", self.img.size, (0, 0, 0, 0))
        fn(ImageDraw.Draw(over))
        if blur:
            over = over.filter(ImageFilter.GaussianBlur(blur * self.k))
        self.img.alpha_composite(over)
        return self

    def poly(self, pts, fill, outline=None, width=1.0, blur=0):
        def fn(d):
            d.polygon(self._p(pts), fill=fill)
            if outline:
                d.line(self._p(pts + pts[:1]), fill=outline, width=max(1, int(width * self.k)), joint="curve")
        return self.layer(fn, blur)

    def line(self, pts, fill, width=1.0, blur=0):
        def fn(d):
            d.line(self._p(pts), fill=fill, width=max(1, int(width * self.k)), joint="curve")
            r = width / 2
            for x, y in (pts[0], pts[-1]):
                d.ellipse(self._p([(x - r, y - r), (x + r, y + r)]), fill=fill)
        return self.layer(fn, blur)

    def ellipse(self, cx, cy, rx, ry=None, fill=None, outline=None, width=1.0, blur=0):
        ry = rx if ry is None else ry
        box = self._p([(cx - rx, cy - ry), (cx + rx, cy + ry)])
        return self.layer(lambda d: d.ellipse(box, fill=fill, outline=outline,
                                              width=max(1, int(width * self.k))), blur)

    def rect(self, x0, y0, x1, y1, fill=None, radius=0, outline=None, width=1.0, blur=0):
        box = self._p([(x0, y0), (x1, y1)])
        return self.layer(lambda d: d.rounded_rectangle(box, radius=radius * self.k, fill=fill, outline=outline,
                                                        width=max(1, int(width * self.k))), blur)

    def glow(self, cx, cy, r, color, alpha=150):
        return self.ellipse(cx, cy, r, fill=color + (alpha,), blur=r * 0.55)

    def gradient(self, pts, top, bottom):
        """Многоугольник с вертикальным переходом цвета."""
        mask = Image.new("L", self.img.size, 0)
        ImageDraw.Draw(mask).polygon(self._p(pts), fill=255)
        y0, y1 = min(p[1] for p in pts) * self.k, max(p[1] for p in pts) * self.k
        ys = np.arange(self.img.size[1])
        t = np.clip((ys - y0) / max(1, y1 - y0), 0, 1)[:, None, None]
        a = np.array(top[:3], float); b = np.array(bottom[:3], float)
        rgb = a + (b - a) * t
        rgb = np.broadcast_to(rgb, (self.img.size[1], self.img.size[0], 3))
        grad = to_image(rgb)
        grad.putalpha(mask)
        self.img.alpha_composite(grad)
        return self

    def done(self):
        return self.img.resize((self.w, self.h), Image.LANCZOS)

def crystal(c, cx, cy, size, color, angle=0.0, glow=True):
    """Гранёный кристалл: светлая и тёмная грани, блик и тонкая обводка."""
    ca, sa = math.cos(angle), math.sin(angle)
    def p(x, y):
        return (cx + (x * ca - y * sa) * size, cy + (x * sa + y * ca) * size)
    outer = [p(0, -1.35), p(0.72, -0.55), p(0.66, 0.65), p(0, 1.15), p(-0.66, 0.65), p(-0.72, -0.55)]
    if glow:
        c.glow(cx, cy, size * 1.5, shift(color, 40), 90)
    c.poly(outer, shift(color, -10) + (255,), outline=shift(color, -110) + (255,), width=1.3)
    c.gradient([p(0, -1.2), p(-0.6, -0.5), p(-0.55, 0.55), p(0, 0.25)], shift(color, 95), shift(color, 15))
    c.gradient([p(0, -1.2), p(0.6, -0.5), p(0.55, 0.55), p(0, 0.25)], shift(color, 40), shift(color, -55))
    c.gradient([p(-0.55, 0.55), p(0, 0.25), p(0.55, 0.55), p(0, 1.02)], shift(color, -30), shift(color, -80))
    c.line([p(-0.38, -0.5), p(-0.34, 0.15)], (255, 255, 255, 220), width=max(0.8, size * 0.14))
    return c

def font(size):
    for path in ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
                 "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"):
        try:
            return ImageFont.truetype(path, size)
        except OSError:
            continue
    return ImageFont.load_default(size)
