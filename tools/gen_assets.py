"""Генерирует текстуры, модели, переводы и измерение. Запуск из корня проекта: python3 tools/gen_assets.py"""
import json, math, pathlib, random, re, struct, zlib

NS = "digtothecenter"
ROOT = pathlib.Path("src/main/resources")
ASSETS = ROOT / "assets" / NS

def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

def write_png(path, pixels):
    path.parent.mkdir(parents=True, exist_ok=True)
    raw = b"".join(b"\0" + b"".join(bytes(p) for p in row) for row in pixels)
    chunk = lambda t, d: struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d))
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", len(pixels[0]), len(pixels), 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b""))

def noise(base, amount, seed):
    r = random.Random(seed)
    out = []
    for _ in range(16):
        row = []
        for _ in range(16):
            k = r.randint(-amount, amount)
            row.append(tuple(max(0, min(255, c + k)) for c in base) + (255,))
        out.append(row)
    return out

def spots(pixels, color, count, seed):
    r = random.Random(seed)
    for _ in range(count):
        x, y = r.randint(1, 13), r.randint(1, 13)
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            pixels[y + dy][x + dx] = color + (255,)
    return pixels

# зона: цвет породы, названия
ZONES = [
    ("soil", (134, 96, 67), "Грунт", "Soil"),
    ("quarry", (128, 128, 132), "Каменоломня", "Quarry"),
    ("crystal", (66, 90, 112), "Кристальные пещеры", "Crystal Caves"),
    ("old_mine", (112, 88, 68), "Заброшенный рудник", "Old Mine"),
    ("abyss", (44, 30, 62), "Бездна", "The Abyss"),
    ("mantle", (112, 40, 26), "Мантия", "The Mantle"),
]
ORES = [
    ("coal", (52, 52, 60), "Уголь", "Coal"), ("copper", (224, 122, 69), "Медь", "Copper"),
    ("iron", (216, 210, 200), "Железо", "Iron"), ("silver", (225, 240, 255), "Серебро", "Silver"),
    ("quartz", (255, 214, 240), "Кварц", "Quartz"), ("sapphire", (61, 123, 255), "Сапфир", "Sapphire"),
    ("gold", (255, 205, 60), "Золото", "Gold"), ("emerald", (46, 224, 122), "Изумруд", "Emerald"),
    ("ruby", (255, 46, 85), "Рубин", "Ruby"), ("voidstone", (155, 77, 255), "Камень пустоты", "Voidstone"),
    ("diamond", (124, 244, 240), "Алмаз", "Diamond"), ("sunstone", (255, 168, 31), "Солнечный камень", "Sunstone"),
]
# инструмент: цвет, названия, описание
TOOLS = [
    ("pickaxe", (170, 120, 70), "Кирка старателя", "Prospector's Pick", "Один блок за удар", "One block per hit"),
    ("hammer", (120, 140, 170), "Кувалда", "Sledgehammer", "Ломает 3×3", "Breaks 3×3"),
    ("drill", (230, 180, 40), "Отбойный бур", "Power Drill", "3×3, вдвое быстрее", "3×3, twice as fast"),
    ("diamond_drill", (80, 215, 235), "Алмазный бур", "Diamond Drill", "3×3 на 2 в глубину", "3×3, 2 deep"),
    ("plasma_drill", (255, 90, 200), "Плазменный бур", "Plasma Drill", "3×3 на 3 в глубину", "3×3, 3 deep"),
]

ru, en = {}, {}
def tr(key, r, e):
    ru[key], en[key] = r, e

def block(name, pixels):
    write_png(ASSETS / "textures/block" / f"{name}.png", pixels)
    write_json(ASSETS / "blockstates" / f"{name}.json", {"variants": {"": {"model": f"{NS}:block/{name}"}}})
    write_json(ASSETS / "models/block" / f"{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{name}"}})
    write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/{name}"}})

def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c)

def cells(seed, count, stretch=1.0):
    """Бесшовная мозаика Вороного 32x32: номер камня и расстояние до шва."""
    r = random.Random(seed)
    points = [(r.random() * 32, r.random() * 32) for _ in range(count)]
    out = {}
    for x in range(32):
        for y in range(32):
            d = sorted((math.hypot(min(abs(x - px), 32 - abs(x - px)) / stretch, min(abs(y - py), 32 - abs(y - py))), i)
                       for i, (px, py) in enumerate(points))
            out[x, y] = (d[0][1], d[1][0] - d[0][0])
    return out

# число камней, вытянутость, цвет шва (None — просто тень)
STYLE = {"soil": (26, 1.0, None), "quarry": (13, 1.3, None), "crystal": (20, 1.0, (80, 190, 220)),
         "old_mine": (14, 2.6, None), "abyss": (11, 1.6, (130, 70, 220)), "mantle": (11, 1.0, (255, 140, 30))}

def texture(name, base, seed):
    count, stretch, seam = STYLE[name]
    grid = cells(seed, count, stretch)
    r = random.Random(seed + 500)
    tone = [r.randint(-16, 16) for _ in range(count)]
    px = []
    for y in range(32):
        row = []
        for x in range(32):
            i, edge = grid[x, y]
            if edge < 1.0:
                if seam:
                    color = seam if edge < 0.55 else tuple((a + b) // 2 for a, b in zip(seam, base))
                else:
                    color = tuple(c - 34 for c in base)
            else:
                # свет сверху слева: камни выглядят объёмными
                lit = 20 if grid[(x - 1) % 32, (y - 1) % 32][1] < 1.0 else -16 if grid[(x + 1) % 32, (y + 1) % 32][1] < 1.0 else 0
                color = tuple(c + tone[i] + lit + r.randint(-5, 5) for c in base)
            row.append(clamp(color) + (255,))
        px.append(row)
    return px

def gems(px, color, seed):
    r = random.Random(seed)
    for cx, cy, size in ((8, 8, 5), (23, 6, 3), (17, 19, 4), (6, 25, 3), (26, 25, 4)):
        cx += r.randrange(-1, 2); cy += r.randrange(-1, 2)
        for dx in range(-size - 1, size + 2):
            for dy in range(-size - 1, size + 2):
                d = abs(dx) + abs(dy) * 0.8
                x, y = (cx + dx) % 32, (cy + dy) % 32
                if d <= size:
                    light = 85 if dx < 0 and dy <= 0 else 20 if dx >= 0 and dy < 0 else -25 if dx < 0 else -65
                    px[y][x] = clamp(tuple(c + light for c in color)) + (255,)
                elif d <= size + 1.3:
                    px[y][x] = clamp(tuple(c // 5 for c in color)) + (255,)
        px[(cy - size // 2) % 32][(cx - 1) % 32] = (255, 255, 255, 255)
    return px

for i, (name, base, r, e) in enumerate(ZONES):
    block("rock_" + name, texture(name, base, i))
    tr(f"zone.{NS}.{name}", r, e)
    tr(f"block.{NS}.rock_{name}", "Порода: " + r.lower(), e + " Rock")
for i, (name, color, r, e) in enumerate(ORES):
    zone, base = ZONES[i // 2][0], ZONES[i // 2][1]
    block(name + "_ore", gems(texture(zone, base, i // 2), color, i + 100))
    tr(f"ore.{NS}.{name}", r, e)
    tr(f"block.{NS}.{name}_ore", "Руда: " + r.lower(), e + " Ore")
tr(f"zone.{NS}.core", "Ядро Земли", "The Core")
def seal_texture():
    px = noise((44, 44, 56), 9, 50)
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            if x in (0, 15) or y in (0, 15):
                px[y][x] = (28, 28, 38, 255)
            elif 4 <= d < 5:
                px[y][x] = (62, 112, 138, 255)
            elif d < 2:
                px[y][x] = (110, 200, 228, 255)
    return px
block("seal_rock", seal_texture())
tr(f"block.{NS}.seal_rock", "Камень печати", "Seal Stone")
tr(f"block.{NS}.earth_core", "Ядро Земли", "Earth Core")

# колесо фортуны: секторы берутся из того же массива, что и на сервере
economy = pathlib.Path("src/main/java/dev/digtothecenter/core/Wheel.java").read_text(encoding="utf-8")
sectors = [int(v) for v in re.search(r"WHEEL = \{([^}]*)\}", economy).group(1).split(",")]

def wheel_texture(size=128):
    px = [[(0, 0, 0, 0)] * size for _ in range(size)]
    c, radius = (size - 1) / 2, size / 2 - 1
    for x in range(size):
        for y in range(size):
            d = math.hypot(x - c, y - c)
            if d > radius:
                continue
            a = math.degrees(math.atan2(x - c, c - y)) % 360   # по часовой от верха
            pos = a / (360 / len(sectors))
            i = int(pos) % len(sectors)
            m = sectors[i]
            col = {0: (58, 40, 62) if i % 2 else (88, 48, 66), 2: (60, 190, 90), 5: (70, 130, 255), 10: (255, 210, 50)}[m]
            if pos - int(pos) < 0.08:
                col = (20, 16, 30)
            if d > radius - 6:
                col = (240, 180, 50)
                if int(a / 15) % 2 == 0 and radius - 4.5 < d < radius - 1.5:
                    col = (255, 250, 220)
            if d < 14:
                col = (255, 210, 70) if d < 9 else (110, 70, 30)
            px[y][x] = col + (255,)
    return px

write_png(ASSETS / "textures/block/fortune_wheel.png", wheel_texture())
write_png(ASSETS / "textures/block/fortune_wheel_stand.png", noise((120, 80, 45), 10, 70))
disc_face = {"uv": [0, 0, 16, 16], "texture": "#wheel"}
def box(a, b, tex):
    return {"from": a, "to": b, "faces": {f: {"uv": [0, 0, 4, 4], "texture": tex} for f in ("north", "south", "east", "west", "up", "down")}}
write_json(ASSETS / "models/block/fortune_wheel.json", {
    "parent": "minecraft:block/block",
    "textures": {"wheel": f"{NS}:block/fortune_wheel", "stand": f"{NS}:block/fortune_wheel_stand", "particle": f"{NS}:block/fortune_wheel_stand"},
    "elements": [
        {"from": [-16, -16, 7], "to": [32, 32, 7.5], "faces": {"north": disc_face, "south": disc_face}},
        box([6, -16, 8], [10, 10, 11], "#stand"),
        box([6, 29, 5], [10, 32, 8], "#stand"),
    ],
})
write_json(ASSETS / "blockstates/fortune_wheel.json", {"variants": {"": {"model": f"{NS}:block/fortune_wheel"}}})
write_json(ASSETS / "items/fortune_wheel.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/fortune_wheel"}})
tr(f"block.{NS}.fortune_wheel", "Колесо фортуны", "Wheel of Fortune")

exec(pathlib.Path("tools/rpg_assets.py").read_text(encoding="utf-8"))
exec(pathlib.Path("tools/tool_models.py").read_text(encoding="utf-8"))
exec(pathlib.Path("tools/shop_models.py").read_text(encoding="utf-8"))

exec(pathlib.Path("tools/lang.py").read_text(encoding="utf-8"))

write_json(ASSETS / "lang/ru_ru.json", ru)
write_json(ASSETS / "lang/en_us.json", en)

# Пустой мир с параметрами обычного: шахту строит сам мод.
write_json(ROOT / "data" / NS / "dimension/mine.json", {
    "type": "minecraft:overworld",
    "generator": {"type": "minecraft:flat", "settings": {
        "biome": "minecraft:the_void", "layers": [], "features": False, "lakes": False, "structure_overrides": []}},
})
