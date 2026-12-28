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

# слой: цвет породы, цвет руды, названия
LAYERS = [
    ("dirt", (134, 96, 67), (230, 180, 90), "Земля", "Dirt"),
    ("clay", (158, 164, 176), (240, 240, 255), "Глина", "Clay"),
    ("stone", (125, 125, 125), (220, 150, 110), "Камень", "Stone"),
    ("granite", (149, 103, 86), (255, 215, 60), "Гранит", "Granite"),
    ("slate", (72, 72, 80), (90, 225, 235), "Глубинный сланец", "Deep Slate"),
    ("obsidian", (28, 18, 44), (190, 120, 255), "Обсидиан", "Obsidian"),
    ("magma", (120, 40, 20), (255, 170, 30), "Магма", "Magma"),
    ("core_crust", (90, 70, 30), (255, 250, 170), "Кора ядра", "Core Crust"),
]
TOOLS = [
    ("scoop", (170, 120, 70), "Совок", "Scoop"),
    ("jackhammer", (200, 200, 60), "Отбойный молоток", "Jackhammer"),
    ("pneumo_drill", (90, 160, 220), "Пневмобур", "Pneumatic Drill"),
    ("sticky_bomb", (210, 60, 60), "Бомбы-липучки", "Sticky Bombs"),
    ("plasma_cutter", (60, 235, 200), "Плазменный резак", "Plasma Cutter"),
    ("black_hole", (130, 60, 200), "Мини-чёрная дыра", "Mini Black Hole"),
    ("orbital_drill", (255, 140, 30), "Орбитальный бур", "Orbital Drill"),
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

def texture(name, base, seed):
    px = noise(base, 7, seed)
    r = random.Random(seed + 500)
    def shade(x, y, d):
        x, y = x % 16, y % 16
        px[y][x] = clamp(tuple(c + d for c in px[y][x][:3])) + (255,)
    def paint(x, y, color):
        px[y % 16][x % 16] = color + (255,)
    def walk(color, count, length):
        for _ in range(count):
            x, y = r.randrange(16), r.randrange(16)
            for _ in range(length):
                paint(x, y, color)
                x += r.choice((-1, 0, 1)); y += r.choice((0, 1))
    if name in ("dirt", "stone", "granite"):      # камешки с тенью
        for _ in range(9):
            x, y = r.randrange(16), r.randrange(16)
            for dx in range(2 + r.randrange(2)):
                shade(x + dx, y, 28); shade(x + dx, y + 1, -28)
    if name in ("clay", "slate"):                 # пласты
        for y in (2, 7, 11, 14):
            for x in range(16):
                shade(x, y + (x // 5) % 2, -22); shade(x, y + 1 + (x // 5) % 2, 12)
    if name == "stone":
        walk((85, 85, 88), 3, 6)
    if name == "obsidian":
        walk((92, 50, 150), 5, 6)
    if name == "magma":
        walk((255, 120, 20), 6, 8); walk((255, 220, 80), 2, 5)
    if name == "core_crust":
        walk((255, 190, 40), 5, 8); walk((255, 245, 180), 2, 4)
    for i in range(16):                           # лёгкая фаска, чтобы блоки читались
        shade(i, 0, 10); shade(0, i, 10); shade(i, 15, -14); shade(15, i, -14)
    return px

def gems(px, color, seed):
    r = random.Random(seed)
    for cx, cy in ((4, 4), (11, 3), (8, 9), (3, 12), (12, 12)):
        cx += r.randrange(-1, 2); cy += r.randrange(-1, 2)
        for dx in range(-2, 3):
            for dy in range(-2, 3):
                d = abs(dx) + abs(dy)
                if d <= 1:
                    light = 60 if dx + dy < 0 else -40 if dx + dy > 0 else 0
                    px[(cy + dy) % 16][(cx + dx) % 16] = clamp(tuple(c + light for c in color)) + (255,)
                elif d == 2 and dx + dy > 0:
                    px[(cy + dy) % 16][(cx + dx) % 16] = clamp(tuple(c // 4 for c in color)) + (255,)
    return px

for i, (name, base, ore, r, e) in enumerate(LAYERS):
    block(name, texture(name, base, i))
    block(name + "_ore", gems(texture(name, base, i), ore, i + 100))
    tr(f"layer.{NS}.{name}", r, e)
    tr(f"block.{NS}.{name}", r, e)
    tr(f"block.{NS}.{name}_ore", f"Руда: {r.lower()}", f"{e} Ore")
block("reinforced_bedrock", spots(noise((45, 45, 50), 30, 50), (120, 20, 20), 5, 51))
block("earth_core", spots(noise((255, 190, 40), 35, 60), (255, 255, 230), 10, 61))
tr(f"block.{NS}.reinforced_bedrock", "Усиленный бедрок", "Reinforced Bedrock")
tr(f"block.{NS}.earth_core", "Ядро Земли", "Earth Core")

def tool_icon(name, color):
    g = {}
    light, dark = clamp(tuple(c + 60 for c in color)), clamp(tuple(c * 0.55 for c in color))
    wood, metal, steel = (125, 88, 52), (175, 182, 195), (95, 102, 118)
    def disc(cx, cy, r, c, inner=0):
        for x in range(32):
            for y in range(32):
                if inner <= math.hypot(x - cx, y - cy) <= r:
                    g[(x, y)] = c
    def line(x0, y0, x1, y1, width, c):
        for i in range(61):
            t = i / 60
            disc(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, width, c)
    if name == "scoop":
        line(4, 28, 17, 15, 1.6, wood); disc(21, 11, 7, color); disc(20, 10, 4.5, dark); disc(19, 9, 2, color)
    elif name == "jackhammer":
        line(8, 4, 18, 4, 1.4, steel); line(13, 5, 13, 9, 2, steel); line(13, 10, 13, 20, 4.5, color)
        line(11, 11, 11, 19, 1, light); line(13, 22, 13, 25, 2.4, steel); line(13, 26, 13, 30, 1.1, metal)
    elif name == "pneumo_drill":
        line(5, 27, 9, 20, 2.2, steel); line(9, 22, 18, 13, 5, color); line(9, 20, 15, 14, 1.2, light)
        for i, w in enumerate((4.2, 3.4, 2.6, 1.8, 1.0)):
            line(20 + i * 2, 11 - i * 2, 21 + i * 2, 10 - i * 2, w, metal if i % 2 == 0 else steel)
    elif name == "sticky_bomb":
        for cx, cy in ((10, 21), (22, 22), (16, 13)):
            disc(cx, cy, 6.5, color); disc(cx - 2, cy - 2, 2, light); disc(cx + 2, cy + 2, 1.5, dark)
        line(16, 7, 20, 2, 0.8, wood); disc(21, 2, 2, (255, 210, 60))
    elif name == "plasma_cutter":
        line(6, 27, 10, 21, 2.6, steel); line(9, 21, 19, 13, 3.6, metal); line(12, 20, 17, 16, 1.2, color)
        line(21, 11, 29, 3, 2.4, color); line(21, 11, 29, 3, 0.8, (255, 255, 255))
    elif name == "black_hole":
        disc(16, 16, 14, color, 11); disc(16, 16, 10, dark, 8); disc(16, 16, 7, (12, 6, 24)); disc(16, 16, 8, light, 7)
        for x, y in ((5, 8), (27, 22), (24, 6), (8, 25)):
            disc(x, y, 1.2, (255, 255, 255))
    else:  # orbital_drill
        line(2, 9, 8, 9, 3, (60, 90, 170)); line(24, 9, 30, 9, 3, (60, 90, 170)); line(8, 9, 24, 9, 1, steel)
        disc(16, 9, 7, metal); disc(16, 9, 3.5, color); disc(15, 8, 1.3, (255, 255, 255))
        line(16, 17, 16, 30, 2.2, color); line(16, 17, 16, 30, 0.7, (255, 255, 220))
        line(10, 29, 22, 29, 1, light)
    px = [[(0, 0, 0, 0)] * 32 for _ in range(32)]
    for x in range(32):
        for y in range(32):
            if (x, y) in g:
                px[y][x] = g[(x, y)] + (255,)
            elif any((x + dx, y + dy) in g for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[y][x] = (18, 14, 24, 255)
    return px

# колесо фортуны: секторы берутся из того же массива, что и на сервере
economy = pathlib.Path("src/main/java/dev/digtothecenter/core/Economy.java").read_text(encoding="utf-8")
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

for i, (name, color, r, e) in enumerate(TOOLS):
    write_png(ASSETS / "textures/item" / f"{name}.png", tool_icon(name, color))
    write_json(ASSETS / "models/item" / f"{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/{name}"}})
    write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{name}"}})
    tr(f"item.{NS}.{name}", r, e)

for key, r, e in [
    ("itemGroup.digtothecenter", "Dig To The Center", "Dig To The Center"),
    ("entity.digtothecenter.shopkeeper", "Приёмщик", "Ore Buyer"),
    ("hud.digtothecenter.surface", "Поверхность", "Surface"),
    ("hud.digtothecenter.bag", "Рюкзак: %s/%s", "Backpack: %s/%s"),
    ("hud.digtothecenter.depth", "Глубина: %s м", "Depth: %s m"),
    ("hud.digtothecenter.level", "Уровень %s", "Level %s"),
    ("message.digtothecenter.need_tool", "Слишком твёрдо! Нужен инструмент: %s", "Too hard! You need: %s"),
    ("shop.digtothecenter.tab.sell", "Продажа", "Sell"),
    ("shop.digtothecenter.tab.upgrades", "Улучшения", "Upgrades"),
    ("shop.digtothecenter.tab.tools", "Инструменты", "Tools"),
    ("shop.digtothecenter.sell", "Продать за %s $", "Sell for $%s"),
    ("shop.digtothecenter.raw", "Цена руды: %s $", "Ore value: $%s"),
    ("shop.digtothecenter.multiplier", "Множитель дохода: x%s", "Income multiplier: x%s"),
    ("shop.digtothecenter.total", "Итого: %s $", "Total: $%s"),
    ("shop.digtothecenter.upgrade_name", "%s  %s/%s", "%s  %s/%s"),
    ("shop.digtothecenter.locked", "нужно: %s %s", "needs: %s %s"),
    ("shop.digtothecenter.refresh", "Обновить шахту", "Refill the shaft"),
    ("shop.digtothecenter.refreshed", "Шахта восстанавливается!", "The shaft is refilling!"),
    ("shop.digtothecenter.refresh_busy", "Нельзя: кто-то ещё в шахте", "Someone is still down there"),
    ("shop.digtothecenter.refresh_wait", "Подождите ещё %s с", "Wait %s more seconds"),
    ("shop.digtothecenter.descend", "Спуститься в забой", "Return to the dig"),
    ("upgrade.digtothecenter.power.desc", "Скорость копания: %s", "Mining speed: %s"),
    ("upgrade.digtothecenter.backpack.desc", "Вместимость: %s", "Capacity: %s"),
    ("upgrade.digtothecenter.income.desc", "Множитель дохода: %s", "Income multiplier: %s"),
    ("upgrade.digtothecenter.speed.desc", "Скорость бега: %s", "Move speed: %s"),
    ("upgrade.digtothecenter.luck.desc", "Шанс x5 за блок: %s", "x5 block chance: %s"),
    ("tool.digtothecenter.scoop", "1 блок", "1 block"),
    ("tool.digtothecenter.jackhammer", "3×3, камень", "3×3, stone"),
    ("tool.digtothecenter.pneumo_drill", "3×3, гранит", "3×3, granite"),
    ("tool.digtothecenter.sticky_bomb", "ПКМ взрыв, сланец", "RMB blast, slate"),
    ("tool.digtothecenter.plasma_cutter", "ПКМ столб, обсидиан", "RMB beam, obsidian"),
    ("tool.digtothecenter.black_hole", "ПКМ дыра, до дна", "RMB void, to bottom"),
    ("tool.digtothecenter.orbital_drill", "ПКМ слой, ядро", "RMB strike, core"),
    ("wheel.digtothecenter.title", "Колесо фортуны", "Wheel of Fortune"),
    ("wheel.digtothecenter.all_in", "Всё", "All in"),
    ("wheel.digtothecenter.spinning", "Крутится...", "Spinning..."),
    ("wheel.digtothecenter.win", "Выигрыш x%s: %s $!", "You won x%s: $%s!"),
    ("wheel.digtothecenter.lose", "Ставка %s $ сгорела", "You lost $%s"),
    ("message.digtothecenter.no_mine", "Измерение шахты не найдено. Перезайдите в мир.", "Mine dimension not found. Rejoin the world."),
    ("message.digtothecenter.no_return", "Точка возврата не сохранена", "No return point saved"),
    ("message.digtothecenter.inventory_full", "Освободите слот для инструмента", "Free a slot for your tool"),
    ("message.digtothecenter.too_far", "Подойдите к приёмщику наверху", "Go to the ore buyer on the surface"),
    ("message.digtothecenter.converted", "+%s $", "+$%s"),
    ("message.digtothecenter.bag_full", "Рюкзак полон! U — наверх, продать", "Backpack full! Press U to go sell"),
    ("message.digtothecenter.victory", "%s пробил ядро Земли! Шахта пройдена!", "%s broke the Earth Core! The mine is complete!"),
    ("shop.digtothecenter.title", "Приёмщик и магазин", "Ore Buyer & Shop"),
    ("shop.digtothecenter.bet", "%s%%", "%s%%"),
    ("shop.digtothecenter.odds", "x0 70%%  x2 22%%  x5 6%%  x10 2%%", "x0 70%%  x2 22%%  x5 6%%  x10 2%%"),
    ("shop.digtothecenter.sold", "Продано!", "Sold!"),
    ("shop.digtothecenter.bought", "Куплено!", "Purchased!"),
    ("shop.digtothecenter.nothing_to_sell", "Рюкзак пуст", "Backpack is empty"),
    ("shop.digtothecenter.cannot_buy", "Нельзя купить: не хватает денег или условий", "Cannot buy this yet"),
    ("shop.digtothecenter.small_bet", "Ставка должна быть не меньше %s $", "Minimum bet is $%s"),
    ("shop.digtothecenter.wheel_result", "Ставка %s $, выпало x%s: получено %s $", "Bet $%s, rolled x%s: got $%s"),
    ("upgrade.digtothecenter.power", "Сила", "Power"),
    ("upgrade.digtothecenter.backpack", "Рюкзак", "Backpack"),
    ("upgrade.digtothecenter.income", "Доход", "Income"),
    ("upgrade.digtothecenter.speed", "Скорость", "Speed"),
    ("upgrade.digtothecenter.luck", "Удача", "Luck"),
    ("victory.digtothecenter.title", "ЯДРО ЗЕМЛИ ДОСТИГНУТО!", "YOU REACHED THE EARTH CORE!"),
    ("victory.digtothecenter.earned", "Вы заработали: %s $", "You earned: $%s"),
    ("victory.digtothecenter.blocks", "Добыто блоков: %s", "Blocks mined: %s"),
    ("victory.digtothecenter.level", "Уровень шахтёра: %s", "Miner level: %s"),
    ("victory.digtothecenter.continue", "Продолжить", "Continue"),
    ("command.digtothecenter.stats", "%s: уровень %s, блоков %s, заработано %s $, инструмент тира %s", "%s: level %s, blocks %s, earned $%s, tool tier %s"),
    ("command.digtothecenter.top", "Лидеры по заработку (игроки в сети):", "Top earners online:"),
    ("command.digtothecenter.top_entry", "%s. %s — %s $ (уровень %s)", "%s. %s — $%s (level %s)"),
    ("command.digtothecenter.reset", "Шахта будет построена заново", "The shaft will be rebuilt"),
    ("key.digtothecenter.toggle_hud", "Показать/скрыть панель шахтёра", "Show/hide miner panel"),
    ("key.digtothecenter.surface", "Подняться на поверхность шахты", "Go to mine surface"),
    ("key.category.digtothecenter.main", "Dig To The Center", "Dig To The Center"),
]:
    tr(key, r, e)

write_json(ASSETS / "lang/ru_ru.json", ru)
write_json(ASSETS / "lang/en_us.json", en)

# Пустой мир с параметрами обычного: шахту строит сам мод.
write_json(ROOT / "data" / NS / "dimension/mine.json", {
    "type": "minecraft:overworld",
    "generator": {"type": "minecraft:flat", "settings": {
        "biome": "minecraft:the_void", "layers": [], "features": False, "lakes": False, "structure_overrides": []}},
})
