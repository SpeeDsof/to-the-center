# Окна, кнопки и значки интерфейса. Исполняется из gen_assets.py.
GUI = ASSETS / "textures/gui"

def gui(name, img):
    path = GUI / f"{name}.png"
    save(path, img)
    write_json(path.with_name(path.name + ".mcmeta"), {"texture": {"blur": True, "clamp": True}})

def rounded(size, radius, top, bottom, edge=None, edge_width=2.0, gloss=0):
    c = art.Canvas(size, k=6)
    mask = art.Canvas(size, k=6)
    mask.rect(0.5, 0.5, size - 0.5, size - 0.5, fill=(255, 255, 255, 255), radius=radius)
    ys = np.linspace(0, 1, c.img.size[1])[:, None, None]
    a, b = np.array(top, float), np.array(bottom, float)
    grad = np.broadcast_to(a + (b - a) * ys, (c.img.size[1], c.img.size[0], 4))
    layer = art.Image.fromarray(grad.astype(np.uint8), "RGBA")
    alpha = np.array(layer)[..., 3].astype(float) * np.array(mask.img)[..., 3] / 255
    layer.putalpha(art.Image.fromarray(alpha.astype(np.uint8)))
    c.img.alpha_composite(layer)
    if gloss:
        c.rect(3, 2, size - 3, size * 0.16, fill=(255, 255, 255, gloss), radius=radius * 0.5, blur=1.2)
    if edge:
        c.rect(0.5, 0.5, size - 0.5, size - 0.5, outline=edge, width=edge_width, radius=radius)
    return c.done()

gui("panel", rounded(64, 14, (42, 46, 78, 244), (17, 18, 34, 246), (8, 8, 18, 255), 2.0, 16))
gui("border", rounded(64, 14, (0, 0, 0, 0), (0, 0, 0, 0), (255, 255, 255, 255), 2.4))
gui("button", rounded(64, 12, (64, 70, 112, 255), (34, 37, 64, 255), (12, 12, 26, 255), 2.0, 34))
gui("button_hover", rounded(64, 12, (92, 100, 158, 255), (48, 52, 92, 255), (12, 12, 26, 255), 2.0, 48))
gui("button_off", rounded(64, 12, (42, 44, 62, 235), (27, 28, 42, 235), (12, 12, 22, 255), 2.0, 10))
gui("pill", rounded(32, 15, (255, 255, 255, 255), (170, 170, 185, 255), None, 0, 90))

def radial(size=64):
    y, x = np.mgrid[0:size, 0:size]
    d = np.hypot(x - size / 2 + 0.5, y - size / 2 + 0.5) / (size / 2)
    rgb = np.full((size, size, 3), 255.0)
    return art.to_image(rgb, np.clip(1 - d, 0, 1) ** 1.6 * 255)

gui("glow", radial())

def icon(name, draw):
    c = art.Canvas(64, k=5)
    draw(c)
    gui("icon/" + name, c.done())

INK = (20, 16, 34, 255)
WHITE = (255, 255, 255, 255)

def shape(c, pts, top, bottom, width=3.2):
    c.gradient(pts, top, bottom)
    c.poly(pts, None, outline=INK, width=width)

def disc(c, cx, cy, r, top, bottom, width=3.2):
    pts = [(cx + math.cos(i / 40 * 2 * math.pi) * r, cy + math.sin(i / 40 * 2 * math.pi) * r) for i in range(40)]
    shape(c, pts, top, bottom, width)

def star(cx, cy, outer, inner, n=5, turn=-math.pi / 2):
    return [(cx + math.cos(i * math.pi / n + turn) * (outer if i % 2 == 0 else inner),
             cy + math.sin(i * math.pi / n + turn) * (outer if i % 2 == 0 else inner)) for i in range(n * 2)]

def coin(c, cx=32, cy=32, r=24):
    disc(c, cx, cy, r, (255, 232, 120), (205, 140, 20))
    c.ellipse(cx, cy, r * 0.68, outline=(170, 110, 10, 255), width=r * 0.1)
    c.layer(lambda d: d.text((cx * c.k, cy * c.k), "$", font=art.font(int(r * 1.05 * c.k)), fill=(140, 88, 6, 255), anchor="mm"))
    c.ellipse(cx - r * 0.42, cy - r * 0.5, r * 0.14, fill=(255, 255, 255, 220))

def bag(c):
    shape(c, [(20, 20), (44, 20), (56, 40), (54, 56), (44, 61), (20, 61), (10, 56), (8, 40)], (196, 140, 82), (116, 74, 40))
    shape(c, [(20, 6), (32, 11), (44, 6), (40, 20), (24, 20)], (210, 158, 96), (150, 100, 56))
    c.rect(19, 18, 45, 24, fill=(255, 206, 80, 255), radius=3, outline=INK, width=2)
    coin(c, 32, 43, 11)

def heart(c, cx, cy, s, top=(255, 110, 120), bottom=(190, 20, 50)):
    pts = []
    for i in range(48):
        t = i / 48 * 2 * math.pi
        pts.append((cx + 16 * math.sin(t) ** 3 * s,
                    cy - (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)) * s))
    shape(c, pts, top, bottom)
    c.ellipse(cx - 8 * s, cy - 6 * s, 3.4 * s, 2.6 * s, fill=(255, 255, 255, 200))

def pick(c, head=(200, 210, 232)):
    c.line([(16, 55), (44, 24)], INK, 10)
    c.line([(16, 55), (44, 24)], (172, 120, 70, 255), 5)
    shape(c, [(13, 16), (32, 8), (50, 15), (58, 30), (56, 46), (48, 28), (38, 21), (26, 19)], head, art.shift(head, -90))

def sword(c):
    shape(c, [(52, 6), (58, 12), (28, 44), (20, 36)], (235, 245, 255), (120, 140, 180))
    c.line([(52, 13), (27, 39)], (255, 255, 255, 200), 2)
    shape(c, [(12, 34), (18, 30), (34, 46), (30, 52)], (255, 214, 90), (170, 110, 20))
    c.line([(20, 44), (11, 53)], INK, 10)
    c.line([(20, 44), (11, 53)], (150, 90, 60, 255), 5)
    disc(c, 10, 54, 5, (255, 220, 110), (170, 110, 20))

def shield(c, top=(150, 190, 235), bottom=(60, 90, 150)):
    shape(c, [(32, 5), (55, 13), (52, 38), (32, 59), (12, 38), (9, 13)], top, bottom)
    shape(c, [(32, 13), (46, 18), (44, 36), (32, 49), (20, 36), (18, 18)], art.shift(top, 30), art.shift(bottom, 20), 2)

def bomb(c):
    disc(c, 29, 39, 21, (96, 100, 128), (22, 22, 36))
    shape(c, [(36, 14), (49, 24), (45, 29), (32, 20)], (130, 134, 160), (60, 60, 84))
    c.line([(44, 18), (50, 9), (56, 11)], (196, 150, 90, 255), 3)
    c.glow(56, 11, 11, (255, 170, 40), 220)
    c.poly(star(56, 11, 8, 3, 6), (255, 236, 140, 255))
    c.ellipse(21, 30, 6, 4.5, fill=(255, 255, 255, 150))

def laser(c):
    c.line([(8, 56), (56, 8)], (255, 60, 90, 170), 17, blur=2)
    c.line([(8, 56), (56, 8)], (255, 80, 110, 255), 10)
    c.line([(8, 56), (56, 8)], WHITE, 3.5)
    c.glow(52, 12, 13, (255, 140, 160), 230)
    c.poly(star(52, 12, 12, 3, 4, 0), WHITE)
    shape(c, [(3, 50), (14, 61), (20, 55), (9, 44)], (170, 180, 210), (80, 90, 130))

def hole(c):
    c.glow(32, 32, 30, (170, 90, 255), 200)
    for arm in range(3):
        pts = [(32 + math.cos(t * 0.17 + arm * 2.09) * (8 + t * 0.75), 32 + math.sin(t * 0.17 + arm * 2.09) * (8 + t * 0.75))
               for t in range(0, 30)]
        c.line(pts, (220, 180, 255, 255), 4.5)
    disc(c, 32, 32, 13, (24, 8, 44), (2, 0, 8), 2)
    c.ellipse(32, 32, 13, outline=(255, 220, 255, 255), width=1.8)

def bolt(c, top=(255, 250, 150), bottom=(255, 170, 30)):
    c.glow(32, 32, 28, (120, 200, 255), 150)
    shape(c, [(36, 2), (13, 36), (28, 36), (20, 62), (51, 25), (34, 25), (46, 2)], top, bottom)

def boot(c):
    shape(c, [(20, 7), (38, 7), (38, 34), (55, 42), (57, 54), (17, 54), (19, 30)], (190, 130, 80), (100, 62, 38))
    c.rect(15, 51, 59, 60, fill=(72, 60, 64, 255), radius=3, outline=INK, width=2.4)
    for y in (17, 25):
        c.line([(21, y), (36, y)], (255, 220, 130, 255), 2.6)
    for i in range(3):
        c.line([(3, 30 + i * 9), (13, 30 + i * 9)], (170, 230, 255, 255), 2.6)

def chestplate(c):
    shape(c, [(16, 8), (26, 8), (32, 16), (38, 8), (48, 8), (60, 20), (52, 28), (50, 24), (48, 57), (16, 57), (14, 24), (12, 28), (4, 20)],
          (220, 230, 245), (112, 126, 160))
    c.line([(32, 20), (32, 52)], (110, 122, 156, 255), 2.4)
    c.rect(17, 44, 47, 49, fill=(255, 206, 80, 255), outline=INK, width=1.6)

def thermo(c):
    c.rect(24, 5, 40, 44, fill=(235, 245, 255, 255), radius=8, outline=INK, width=3)
    disc(c, 32, 47, 14, (255, 120, 60), (200, 40, 20))
    c.rect(29, 18, 35, 44, fill=(235, 70, 30, 255), radius=3)
    for y in (12, 20, 28):
        c.line([(42, y), (50, y)], WHITE, 2.4)
    c.ellipse(27, 43, 3, fill=(255, 255, 255, 180))

def flask(c, liquid=((140, 250, 220), (30, 160, 170))):
    shape(c, [(24, 6), (40, 6), (40, 22), (55, 51), (49, 60), (15, 60), (9, 51), (24, 22)], (210, 235, 255), (150, 180, 220))
    c.gradient([(19, 34), (45, 34), (52, 50), (47, 56), (17, 56), (12, 50)], *liquid)
    for x, y, r in ((26, 45, 3), (38, 50, 2.2), (33, 39, 1.8)):
        c.ellipse(x, y, r, fill=(255, 255, 255, 210))
    c.rect(21, 4, 43, 9, fill=(180, 120, 70, 255), radius=2, outline=INK, width=2)

def clover(c):
    for a in range(4):
        t = a * math.pi / 2 + math.pi / 4
        disc(c, 32 + math.cos(t) * 13, 30 + math.sin(t) * 13, 12.5, (140, 245, 110), (30, 140, 60))
    c.line([(33, 34), (42, 60)], (40, 130, 50, 255), 4.5)
    c.ellipse(32, 30, 5, fill=(230, 255, 190, 255))

def pile(c):
    for x, y in ((20, 46), (44, 46), (32, 30)):
        coin(c, x, y, 15)

def backpack(c):
    c.line([(20, 16), (24, 6), (40, 6), (44, 16)], INK, 7)
    shape(c, [(16, 14), (48, 14), (55, 26), (55, 58), (48, 61), (16, 61), (9, 58), (9, 26)], (120, 190, 240), (46, 92, 160))
    shape(c, [(17, 36), (47, 36), (47, 55), (17, 55)], (150, 210, 250), (70, 128, 196), 2.4)
    c.rect(28, 31, 36, 42, fill=(255, 206, 80, 255), radius=2, outline=INK, width=2)

def lock(c):
    c.line([(20, 30), (20, 17), (26, 9), (38, 9), (44, 17), (44, 30)], INK, 11)
    c.line([(20, 30), (20, 17), (26, 9), (38, 9), (44, 17), (44, 30)], (200, 206, 224, 255), 5)
    shape(c, [(12, 28), (52, 28), (52, 58), (12, 58)], (255, 210, 90), (180, 118, 20))
    c.ellipse(32, 40, 5, fill=INK)
    c.rect(29.5, 40, 34.5, 51, fill=INK)

def check(c):
    disc(c, 32, 32, 26, (130, 240, 140), (30, 150, 70))
    c.line([(19, 33), (28, 43), (46, 22)], WHITE, 7)

def arrow_icon(c):
    shape(c, [(32, 2), (56, 34), (41, 32), (41, 60), (23, 60), (23, 32), (8, 34)], (255, 255, 255), (200, 210, 230), 3.6)

def anvil(c):
    shape(c, [(6, 18), (44, 18), (61, 23), (46, 32), (40, 33), (40, 42), (50, 55), (14, 55), (24, 42), (24, 33), (12, 29)],
          (150, 160, 196), (60, 64, 94))
    c.line([(10, 21), (46, 21)], (255, 255, 255, 190), 2.4)
    c.poly(star(49, 9, 9, 2.5, 4, 0), (255, 226, 120, 255))

def orb(c):
    c.glow(32, 28, 28, (190, 120, 255), 190)
    disc(c, 32, 27, 20, (230, 190, 255), (110, 50, 190))
    shape(c, [(16, 47), (48, 47), (54, 61), (10, 61)], (180, 190, 220), (80, 88, 130))
    c.ellipse(25, 20, 6, 4.5, fill=(255, 255, 255, 220))

def gem_icon(color):
    def draw(c):
        art.crystal(c, 32, 34, 22, color, 0.08)
    return draw

for name, fn in {"coin": coin, "bag": bag, "lock": lock, "check": check, "arrow": arrow_icon, "forge": anvil, "shrine": orb,
                 "gear/power": pick, "gear/blade": sword, "gear/health": lambda c: heart(c, 32, 30, 1.6),
                 "gear/backpack": backpack, "gear/fortune": clover, "gear/greed": pile, "gear/catalyst": flask,
                 "gear/boots": boot, "gear/armor": chestplate, "gear/suit": thermo,
                 "ability/dynamite": bomb, "ability/laser": laser, "ability/black_hole": hole, "ability/lightning": bolt}.items():
    icon(name, fn)
for i, (name, color, r, e) in enumerate(ORES):
    icon("ore/" + name, gem_icon(color))

def badge(top, bottom, draw):
    """Значок реликвии: медальон и рисунок внутри."""
    def paint(c):
        disc(c, 32, 32, 29, top, bottom, 3)
        c.ellipse(32, 32, 24, outline=(255, 255, 255, 110), width=2)
        inner = art.Canvas(64, k=5)
        draw(inner)
        c.img.alpha_composite(inner.img.resize((int(inner.img.width * 0.66),) * 2, art.Image.LANCZOS),
                              (int(c.img.width * 0.17),) * 2)
    return paint

def claw(c):
    for x in (14, 28, 42):
        c.line([(x + 12, 8), (x + 4, 30), (x - 4, 56)], INK, 10)
        c.line([(x + 12, 8), (x + 4, 30), (x - 4, 56)], (255, 250, 225, 255), 5)

def clock(c):
    disc(c, 32, 32, 27, (255, 250, 235), (200, 195, 215), 5)
    c.line([(32, 32), (32, 13)], INK, 5)
    c.line([(32, 32), (46, 38)], INK, 5)

def flame(c):
    shape(c, [(34, 3), (42, 20), (52, 16), (56, 40), (46, 58), (32, 62), (16, 56), (9, 40), (16, 24), (22, 32), (24, 16)],
          (255, 210, 60), (230, 60, 20))
    shape(c, [(33, 30), (42, 46), (38, 57), (27, 58), (22, 46)], (255, 255, 200), (255, 170, 40), 2)

def skull(c):
    disc(c, 32, 27, 22, (250, 250, 240), (180, 180, 190))
    shape(c, [(20, 42), (44, 42), (42, 57), (22, 57)], (235, 235, 228), (170, 170, 182))
    c.ellipse(23, 28, 7, fill=INK)
    c.ellipse(41, 28, 7, fill=INK)
    for x in (27, 32, 37):
        c.line([(x, 46), (x, 56)], INK, 2.4)

def map_icon(c):
    shape(c, [(6, 12), (22, 6), (42, 14), (58, 8), (58, 52), (42, 58), (22, 50), (6, 56)], (250, 230, 180), (200, 165, 110))
    c.line([(14, 44), (24, 30), (36, 38), (44, 26)], (170, 60, 40, 255), 3)
    c.line([(42, 20), (52, 30)], (200, 30, 30, 255), 5)
    c.line([(52, 20), (42, 30)], (200, 30, 30, 255), 5)

def wing(c):
    for i, y in enumerate((14, 28, 42)):
        shape(c, [(8 + i * 5, y + 8), (26, y - 6), (60, y - 4 + i * 2), (36, y + 10)], (240, 250, 255), (150, 190, 240), 2.6)

def crown(c):
    shape(c, [(6, 16), (20, 30), (32, 8), (44, 30), (58, 16), (52, 52), (12, 52)], (255, 235, 120), (200, 130, 20))
    for x in (20, 32, 44):
        c.ellipse(x, 44, 4, fill=(220, 40, 90, 255), outline=INK, width=1.4)

def drop(c):
    shape(c, [(32, 4), (46, 26), (52, 42), (44, 56), (32, 61), (20, 56), (12, 42), (18, 26)], (180, 250, 255), (50, 140, 220))
    c.ellipse(24, 38, 4.5, 8, fill=(255, 255, 255, 210))

def box_icon(c):
    shape(c, [(32, 6), (58, 18), (58, 46), (32, 60), (6, 46), (6, 18)], (200, 150, 220), (100, 60, 130))
    c.line([(6, 18), (32, 31), (58, 18)], INK, 3)
    c.line([(32, 31), (32, 60)], INK, 3)
    c.poly(star(32, 19, 9, 3.5), (255, 230, 120, 255))

RELIC_ART = {
    "drill_heart": ((90, 150, 230), (30, 50, 110), lambda c: heart(c, 32, 30, 1.6, (140, 240, 255), (30, 130, 200))),
    "satchel": ((190, 140, 90), (90, 56, 32), bag),
    "merchant": ((90, 210, 130), (20, 100, 60), coin),
    "double_ore": ((140, 130, 180), (60, 50, 90), lambda c: (art.crystal(c, 22, 36, 17, (255, 205, 60), -0.3),
                                                               art.crystal(c, 44, 30, 17, (255, 205, 60), 0.35))),
    "vein_miner": ((120, 190, 90), (40, 80, 30), pick),
    "bomber": ((230, 120, 60), (120, 40, 20), bomb),
    "haste": ((230, 200, 90), (130, 90, 30), clock),
    "big_boom": ((240, 90, 70), (110, 20, 30), lambda c: c.gradient(star(32, 32, 30, 14, 9), (255, 250, 150), (255, 110, 20)).poly(star(32, 32, 30, 14, 9), None, outline=INK, width=3)),
    "courier": ((160, 100, 200), (70, 30, 110), box_icon),
    "salamander": ((200, 70, 40), (90, 20, 20), flame),
    "vitality": ((250, 190, 80), (150, 90, 20), lambda c: heart(c, 32, 30, 1.6)),
    "warrior": ((170, 180, 210), (70, 76, 110), sword),
    "sprinter": ((110, 190, 240), (40, 90, 160), wing),
    "midas": ((180, 130, 40), (90, 56, 10), crown),
    "regen": ((110, 220, 220), (30, 100, 130), drop),
    "slayer": ((130, 60, 160), (50, 10, 70), skull),
    "treasure": ((170, 130, 80), (80, 54, 30), map_icon),
    "frenzy": ((250, 130, 40), (150, 30, 40), claw),
}
for name, (top, bottom, fn) in RELIC_ART.items():
    icon("relic/" + name, badge(top, bottom, fn))

# ---- колесо фортуны: секторы берутся из того же массива, что и на сервере ----
source = pathlib.Path("src/main/java/dev/digtothecenter/core/Wheel.java").read_text(encoding="utf-8")
body = re.search(r"SECTORS = \{(.*?)\};", source, re.S).group(1)
sectors = ["LOSE" if t.strip() == "L" else t.strip().split(".")[1] for t in body.split(",")]
assert len(sectors) == 40, len(sectors)
PRIZE = {"LOSE": ((84, 46, 74), None), "X2": ((48, 170, 92), "x2"), "X3": ((36, 160, 190), "x3"),
         "X5": ((72, 106, 235), "x5"), "X10": ((245, 170, 30), "x10"), "AGAIN": ((130, 140, 170), "↻"),
         "ORE": ((190, 110, 60), "ore"), "RUSH": ((240, 100, 40), "rush"), "RELIC": ((150, 70, 210), "relic"),
         "AMBUSH": ((150, 28, 40), "ambush"), "JACKPOT": ((255, 214, 60), "jackpot")}

def small(fn, size):
    c = art.Canvas(64, k=5)
    fn(c)
    return c.img.resize((size, size), art.Image.LANCZOS)

def wheel_image(size=512):
    k = 3
    n = size * k
    img = art.Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = art.ImageDraw.Draw(img)
    mid = n / 2
    step = 360 / len(sectors)
    r = n / 2 - 2
    d.ellipse([mid - r, mid - r, mid + r, mid + r], fill=(150, 96, 20, 255))
    d.ellipse([mid - r + 4 * k, mid - r + 4 * k, mid + r - 4 * k, mid + r - 4 * k], fill=(250, 196, 66, 255))
    inner = r - 22 * k
    for i, prize in enumerate(sectors):
        color = PRIZE[prize][0]
        if prize == "LOSE" and i % 4 == 1:
            color = art.shift(color, -22)
        a0 = i * step - 90
        # радиальный переход: светлее к ободу
        for j, shrink in enumerate((1.0, 0.86, 0.72, 0.58)):
            q = inner * shrink
            d.pieslice([mid - q, mid - q, mid + q, mid + q], a0, a0 + step, fill=art.shift(color, 22 - j * 20) + (255,))
    for i in range(len(sectors)):
        a = math.radians(i * step - 90)
        d.line([(mid, mid), (mid + math.cos(a) * inner, mid + math.sin(a) * inner)], fill=(255, 226, 140, 255), width=2 * k)
        d.ellipse([mid + math.cos(a) * inner - 4 * k, mid + math.sin(a) * inner - 4 * k,
                   mid + math.cos(a) * inner + 4 * k, mid + math.sin(a) * inner + 4 * k], fill=(255, 244, 200, 255))
    pictures = {"ore": lambda c: art.crystal(c, 32, 34, 22, (255, 190, 90), 0.1), "rush": flame,
                "relic": lambda c: c.poly(star(32, 32, 30, 13), (255, 240, 150, 255), outline=INK, width=4),
                "ambush": skull, "jackpot": crown}
    for i, prize in enumerate(sectors):
        label = PRIZE[prize][1]
        if label is None:
            continue
        tile = art.Image.new("RGBA", (n, n), (0, 0, 0, 0))
        if label in pictures:
            picture = small(pictures[label], 30 * k)
            tile.alpha_composite(picture, (int(mid - picture.width / 2), int(mid - inner + 7 * k)))
        else:
            art.ImageDraw.Draw(tile).text((mid, mid - inner + 20 * k), label, font=art.font((18 if len(label) < 3 else 14) * k),
                                          fill=(255, 255, 255, 255), anchor="mm", stroke_width=2 * k, stroke_fill=(20, 12, 30, 255))
        img.alpha_composite(tile.rotate(-(i + 0.5) * step, resample=art.Image.BICUBIC, center=(mid, mid)))
    d = art.ImageDraw.Draw(img)
    for radius, color in ((62, (110, 70, 16)), (56, (250, 200, 70)), (42, (196, 130, 30)), (36, (255, 222, 110))):
        q = radius * k
        d.ellipse([mid - q, mid - q, mid + q, mid + q], fill=color + (255,))
    d.polygon([(x * k + mid, y * k + mid) for x, y in star(0, 0, 30, 13)], fill=(255, 250, 220, 255), outline=(140, 90, 20, 255))
    return img.resize((size, size), art.Image.LANCZOS)

wheel = wheel_image()
gui("wheel", wheel)
save(ASSETS / "textures/block/fortune_wheel.png", wheel.resize((256, 256), art.Image.LANCZOS))
