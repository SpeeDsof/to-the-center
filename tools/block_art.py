# Текстуры блоков. Исполняется из gen_assets.py (есть art, ZONES, ORES, block, tr, save).
S = art.S

# число камней, вытянутость, цвет шва (None — просто тень)
STYLE = {"soil": (17, 1.0, None), "quarry": (9, 1.25, None), "crystal": (12, 1.0, (90, 200, 235)),
         "old_mine": (9, 2.3, None), "abyss": (8, 1.5, (140, 80, 235)), "mantle": (8, 1.0, (255, 150, 35))}

def rock(zone, base, seed):
    count, stretch, seam = STYLE[zone]
    img = art.stone(base, seed, count, stretch, seam)
    c = art.Canvas(S, base=img)
    r = random.Random(seed + 7)
    if zone == "soil":
        for _ in range(16):   # мелкая галька
            x, y, q = r.uniform(4, 60), r.uniform(4, 60), r.uniform(1.0, 2.4)
            c.ellipse(x, y + 0.8, q, q * 0.8, fill=(60, 40, 26, 170))
            c.ellipse(x, y, q, q * 0.8, fill=art.shift((166, 138, 108), r.randint(-25, 20)) + (255,))
    return c.done()

def ore(zone, base, zseed, color, seed):
    c = art.Canvas(S, base=rock(zone, base, zseed))
    r = random.Random(seed)
    for cx, cy, size in ((18, 19, 10), (45, 15, 7), (40, 43, 11), (14, 47, 7)):
        cx += r.uniform(-3, 3); cy += r.uniform(-3, 3)
        c.ellipse(cx + 1, cy + size * 0.55, size * 0.95, size * 0.6, fill=(10, 8, 16, 130), blur=2)
        art.crystal(c, cx, cy, size * 0.82, color, r.uniform(-0.6, 0.6))
    return c.done()

def frame(c, color, width=5):
    dark, light = art.shift(color, -60) + (255,), art.shift(color, 55) + (255,)
    c.rect(0.5, 0.5, S - 0.5, S - 0.5, outline=color + (255,), width=width, radius=4)
    c.line([(2, S - 3), (2, 2), (S - 3, 2)], light, 1.4)
    c.line([(S - 2, 3), (S - 2, S - 2), (3, S - 2)], dark, 1.6)
    c.rect(width, width, S - width, S - width, outline=dark, width=1.2, radius=2)

def rivets(c, color, inset=3.4):
    for x in (inset, S - inset):
        for y in (inset, S - inset):
            c.ellipse(x, y, 1.9, fill=art.shift(color, 90) + (255,), outline=art.shift(color, -80) + (255,), width=0.6)

def chest_texture():
    c = art.Canvas(S, base=art.stone((140, 92, 48), 201, 7, 3.0, depth=0.7))
    frame(c, (92, 60, 32), 6)
    for x in (16, 48):
        c.gradient([(x - 4, 0), (x + 4, 0), (x + 4, S), (x - 4, S)], (255, 216, 100), (170, 118, 30))
        for y in (7, 57):
            c.ellipse(x, y, 2, fill=(255, 240, 180, 255))
    c.rect(2, 25, S - 2, 30, fill=(60, 38, 20, 255))
    c.rect(24, 20, 40, 40, fill=(250, 206, 80, 255), radius=3, outline=(120, 80, 20, 255), width=1.5)
    c.ellipse(32, 28, 3.4, fill=(50, 30, 15, 255))
    c.rect(30.4, 29, 33.6, 35, fill=(50, 30, 15, 255))
    return c.done()

def tnt_texture():
    c = art.Canvas(S)
    for i in range(4):
        x = i * 16
        c.gradient([(x, 0), (x + 16, 0), (x + 16, S), (x, S)], (205, 60, 48), (140, 28, 30))
        c.line([(x + 4, 2), (x + 4, 62)], (255, 140, 120, 150), 2.5)
        c.line([(x + 15.4, 0), (x + 15.4, 64)], (80, 14, 18, 255), 1.4)
    c.rect(0, 20, 64, 44, fill=(232, 220, 190, 255))
    c.line([(0, 20.5), (64, 20.5)], (120, 90, 60, 255), 1.5)
    c.line([(0, 43.5), (64, 43.5)], (120, 90, 60, 255), 1.5)
    c.layer(lambda d: d.text((32 * c.k, 32 * c.k), "TNT", font=art.font(17 * c.k), fill=(70, 30, 24, 255), anchor="mm"))
    return c.done()

def rune_texture(base, glow, seed, shape):
    c = art.Canvas(S, base=art.stone(base, seed, 6, 1.0, depth=0.6))
    frame(c, art.mix(base, glow, 0.25), 6)
    rivets(c, glow)
    c.glow(32, 32, 20, glow, 150)
    white = art.mix(glow, (255, 255, 255), 0.65) + (255,)
    c.ellipse(32, 32, 19, outline=glow + (255,), width=2.6)
    if shape == "diamond":
        art.crystal(c, 32, 32, 10, glow, 0.0, glow=False)
    elif shape == "star":
        pts = [(32 + math.cos(i * math.pi / 5 - math.pi / 2) * (14 if i % 2 == 0 else 6),
                32 + math.sin(i * math.pi / 5 - math.pi / 2) * (14 if i % 2 == 0 else 6)) for i in range(10)]
        c.poly(pts, white, outline=glow + (255,), width=1.5)
    elif shape == "spiral":
        pts = [(32 + math.cos(t * 0.42) * t * 0.5, 32 + math.sin(t * 0.42) * t * 0.5) for t in range(1, 31)]
        c.line(pts, white, 2.4)
    elif shape == "shield":
        c.poly([(21, 21), (43, 21), (41, 36), (32, 46), (23, 36)], art.shift(glow, -20) + (255,), outline=white, width=2)
    elif shape == "eye":
        c.poly([(17, 32), (25, 24), (39, 24), (47, 32), (39, 40), (25, 40)], art.shift(glow, -60) + (255,), outline=white, width=2)
        c.ellipse(32, 32, 6, fill=white)
        c.ellipse(32, 32, 2.6, fill=art.shift(glow, -150) + (255,))
    for i in range(8):
        a = i * math.pi / 4 + math.pi / 8
        c.line([(32 + math.cos(a) * 21, 32 + math.sin(a) * 21), (32 + math.cos(a) * 25, 32 + math.sin(a) * 25)], white, 1.8)
    return c.done()

def glow_crystal_texture():
    c = art.Canvas(S, base=art.stone((66, 104, 128), 203, 10, 1.0, (160, 240, 255)))
    c.glow(32, 32, 26, (170, 245, 255), 170)
    for x, y, q, a in ((20, 40, 11, -0.55), (45, 38, 12, 0.5), (32, 27, 17, 0.02), (18, 17, 6, -0.9), (50, 16, 7, 0.9)):
        art.crystal(c, x, y, q, (150, 225, 250), a)
    return c.done()

def shard_texture():
    c = art.Canvas(S, base=art.stone((36, 66, 98), 212, 10, 1.0, (100, 235, 250)))
    frame(c, (80, 190, 220), 4)
    c.glow(32, 32, 24, (150, 255, 255), 200)
    art.crystal(c, 32, 31, 19, (70, 220, 240), 0.12)
    art.crystal(c, 16, 44, 7, (110, 235, 250), -0.7)
    art.crystal(c, 49, 42, 8, (110, 235, 250), 0.75)
    return c.done()

def gas_texture():
    c = art.Canvas(S, base=art.stone((88, 100, 66), 206, 9))
    r = random.Random(207)
    for _ in range(11):
        x, y, q = r.uniform(9, 55), r.uniform(9, 55), r.uniform(3, 7.5)
        c.glow(x, y, q * 1.3, (170, 245, 80), 120)
        c.ellipse(x, y, q, fill=(150, 225, 70, 235), outline=(70, 120, 30, 255), width=1.2)
        c.ellipse(x - q * 0.35, y - q * 0.35, q * 0.25, fill=(240, 255, 200, 255))
    return c.done()

def loose_texture():
    c = art.Canvas(S, base=art.stone((112, 106, 100), 214, 16, 1.0, depth=1.3))
    r = random.Random(215)
    for start in ((10, 2), (40, 0), (62, 30)):
        pts = [start]
        for _ in range(6):
            x, y = pts[-1]
            pts.append((x + r.uniform(-9, 5), y + r.uniform(4, 11)))
        c.line(pts, (28, 24, 22, 255), 2.2)
        c.line([(x + 1.4, y) for x, y in pts], (180, 172, 160, 200), 0.9)
    return c.done()

def lava_texture():
    c = art.Canvas(S, base=art.stone((70, 28, 20), 208, 9, 1.0, (255, 150, 30)))
    for x, y, q in ((20, 22, 9), (45, 40, 11), (46, 14, 5), (16, 49, 6)):
        c.glow(x, y, q * 1.5, (255, 140, 20), 190)
        c.ellipse(x, y, q, q * 0.8, fill=(255, 170, 40, 255))
        c.ellipse(x - 1, y - 1, q * 0.5, q * 0.4, fill=(255, 235, 130, 255))
    return c.done()

def seal_texture():
    c = art.Canvas(S, base=art.stone((52, 52, 70), 50, 5, 1.0, depth=0.5))
    frame(c, (40, 40, 58), 5)
    rivets(c, (80, 140, 170))
    c.glow(32, 32, 16, (90, 200, 235), 90)
    c.poly([(32, 14), (50, 32), (32, 50), (14, 32)], (38, 40, 58, 255), outline=(88, 160, 190, 255), width=2.4)
    c.poly([(32, 24), (40, 32), (32, 40), (24, 32)], (130, 220, 245, 255), outline=(220, 250, 255, 255), width=1.2)
    return c.done()

def vault_texture():
    c = art.Canvas(S, base=art.stone((46, 42, 60), 55, 5, 1.0, depth=0.4))
    for row, y in enumerate((0, 21, 43)):
        off = 16 if row % 2 else 0
        c.line([(0, y + 0.8), (64, y + 0.8)], (18, 14, 28, 255), 2.4)
        c.line([(0, y + 3), (64, y + 3)], (112, 100, 150, 170), 1)
        for x in (off, off + 32):
            c.line([(x + 0.8, y), (x + 0.8, y + 22)], (18, 14, 28, 255), 2.4)
    for x, y in ((16, 11), (48, 32), (16, 53)):
        c.glow(x, y, 7, (190, 120, 255), 140)
        c.poly([(x, y - 4), (x + 3, y), (x, y + 4), (x - 3, y)], (215, 170, 255, 255))
    return c.done()

def pedestal_texture(forge):
    glow = (255, 190, 60) if forge else (190, 120, 255)
    c = art.Canvas(S, base=art.stone((62, 52, 44) if forge else (52, 44, 74), 60 + forge, 6, 1.0, depth=0.5))
    frame(c, (150, 108, 40) if forge else (104, 74, 160), 7)
    rivets(c, glow, 3.8)
    c.glow(32, 32, 22, glow, 170)
    white = art.mix(glow, (255, 255, 255), 0.6) + (255,)
    if forge:   # наковальня и искры
        c.poly([(14, 25), (46, 25), (54, 28), (44, 33), (38, 34), (38, 40), (45, 47), (19, 47), (26, 40), (26, 34), (17, 31)],
               (60, 62, 76, 255), outline=white, width=1.8)
        for x, y in ((24, 16), (33, 13), (42, 18)):
            c.poly([(x, y - 4), (x + 1.6, y), (x, y + 4), (x - 1.6, y)], white)
    else:
        c.ellipse(32, 32, 18, outline=white, width=2)
        pts = [(32 + math.cos(i * 4 * math.pi / 5 - math.pi / 2) * 16, 32 + math.sin(i * 4 * math.pi / 5 - math.pi / 2) * 16)
               for i in range(5)]
        c.line(pts + pts[:1], white, 1.8)
        c.ellipse(32, 32, 4.5, fill=white)
    return c.done()

def core_texture():
    c = art.Canvas(S, base=art.stone((196, 88, 22), 211, 9, 1.0, (255, 245, 170)))
    c.glow(32, 32, 30, (255, 220, 120), 200)
    c.ellipse(32, 32, 13, fill=(255, 250, 200, 255), blur=2)
    return c.done()

for i, (name, base, r, e) in enumerate(ZONES):
    block("rock_" + name, rock(name, base, i * 13 + 3))
    tr(f"zone.{NS}.{name}", r, e)
    tr(f"block.{NS}.rock_{name}", "Порода: " + r.lower(), e + " Rock")
for i, (name, color, r, e) in enumerate(ORES):
    zone, base = ZONES[i // 2][0], ZONES[i // 2][1]
    block(name + "_ore", ore(zone, base, (i // 2) * 13 + 3, color, i + 100))
    tr(f"ore.{NS}.{name}", r, e)
    tr(f"block.{NS}.{name}_ore", "Руда: " + r.lower(), e + " Ore")
tr(f"zone.{NS}.core", "Ядро Земли", "The Core")

for name, img, r, e in [
    ("seal_rock", seal_texture(), "Камень печати", "Seal Stone"),
    ("supply_chest", chest_texture(), "Ящик припасов", "Supply Crate"),
    ("seal_shard", shard_texture(), "Осколок печати", "Seal Shard"),
    ("glow_crystal", glow_crystal_texture(), "Светящийся кристалл", "Glow Crystal"),
    ("old_tnt", tnt_texture(), "Старый динамит", "Old TNT"),
    ("loose_rock", loose_texture(), "Шаткая порода", "Loose Rock"),
    ("unstable_crystal", ore("crystal", (74, 52, 96), 216, (245, 110, 215), 217), "Нестабильный кристалл", "Unstable Crystal"),
    ("gas", gas_texture(), "Газовый карман", "Gas Pocket"),
    ("void_pocket", rune_texture((20, 12, 36), (185, 105, 255), 218, "spiral"), "Пустотный разлом", "Void Rift"),
    ("lava_pocket", lava_texture(), "Лавовый карман", "Lava Pocket"),
    ("reliquary", rune_texture((78, 56, 104), (255, 200, 80), 209, "star"), "Реликварий", "Reliquary"),
    ("seal_altar", rune_texture((40, 50, 74), (80, 225, 255), 219, "diamond"), "Алтарь печати", "Seal Altar"),
    ("shield_pylon", rune_texture((44, 34, 86), (120, 225, 255), 210, "shield"), "Пилон щита", "Shield Pylon"),
    ("earth_core", core_texture(), "Ядро Земли", "Earth Core"),
    ("vault_brick", vault_texture(), "Кладка склепа", "Vault Brick"),
    ("forge_pedestal", pedestal_texture(True), "Наковальня глубин", "Deep Anvil"),
    ("rune_pedestal", pedestal_texture(False), "Рунный постамент", "Rune Pedestal"),
]:
    block(name, img)
    tr(f"block.{NS}.{name}", r, e)
