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
STYLE = {"dirt": (26, 1.0, None), "clay": (14, 2.6, None), "stone": (13, 1.3, None), "granite": (34, 1.0, None),
         "slate": (16, 3.2, None), "obsidian": (9, 1.0, (130, 70, 220)), "magma": (11, 1.0, (255, 150, 30)),
         "core_crust": (10, 1.0, (255, 215, 70))}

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

for i, (name, base, ore, r, e) in enumerate(LAYERS):
    block(name, texture(name, base, i))
    block(name + "_ore", gems(texture(name, base, i), ore, i + 100))
    tr(f"layer.{NS}.{name}", r, e)
    tr(f"block.{NS}.{name}", r, e)
    tr(f"block.{NS}.{name}_ore", f"Руда: {r.lower()}", f"{e} Ore")
block("reinforced_bedrock", spots(noise((45, 45, 50), 30, 50), (120, 20, 20), 5, 51))
tr(f"block.{NS}.reinforced_bedrock", "Усиленный бедрок", "Reinforced Bedrock")
tr(f"block.{NS}.earth_core", "Ядро Земли", "Earth Core")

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

exec(pathlib.Path("tools/rpg_assets.py").read_text(encoding="utf-8"))
exec(pathlib.Path("tools/tool_models.py").read_text(encoding="utf-8"))
exec(pathlib.Path("tools/shop_models.py").read_text(encoding="utf-8"))

for key, r, e in [
    ("itemGroup.digtothecenter", "Dig To The Center", "Dig To The Center"),
    ("hud.digtothecenter.surface", "Поверхность", "Surface"),
    ("hud.digtothecenter.bag", "Рюкзак: %s/%s", "Backpack: %s/%s"),
    ("hud.digtothecenter.depth", "Глубина: %s м", "Depth: %s m"),
    ("entity.digtothecenter.shopkeeper", "§6§lСтаратель Гоша §7— скупка и лавка", "§6§lGus the Prospector §7— buy & sell"),
    ("message.digtothecenter.gadget", "Этим не копают: нажмите правую кнопку", "Gadgets don't dig: use right click"),
    ("message.digtothecenter.refilled", "Шахта восстановилась!", "The shaft has refilled!"),
    ("shop.digtothecenter.tab.lift", "Лифт", "Lift"),
    ("shop.digtothecenter.bottom", "Дно: барьер и ядро", "Bottom: barrier and core"),
    ("shop.digtothecenter.not_reached", "ещё не дошли", "not reached"),
    ("shop.digtothecenter.lift_locked", "Лифт туда пока не ходит", "The lift can't go there yet"),
    ("shop.digtothecenter.hint", "Шахта восстанавливается, пока все наверху", "The shaft refills while everyone is up"),
    ("wheel.digtothecenter.history", "Было", "Last"),
    ("wheel.digtothecenter.chances", "Шансы", "Odds"),
    ("hud.digtothecenter.combo", "Комбо %s  x%s", "Combo %s  x%s"),
    ("hud.digtothecenter.rush", "ЗОЛОТАЯ ЛИХОРАДКА x2 — %s с", "GOLD RUSH x2 — %ss"),
    ("message.digtothecenter.rush", "Золотая лихорадка! 30 секунд вся добыча стоит вдвое.", "Gold rush! All loot is worth double for 30 seconds."),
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
    ("upgrade.digtothecenter.power.desc", "Скорость копания: %s", "Mining speed: %s"),
    ("upgrade.digtothecenter.backpack.desc", "Вместимость: %s", "Capacity: %s"),
    ("upgrade.digtothecenter.income.desc", "Множитель дохода: %s", "Income multiplier: %s"),
    ("upgrade.digtothecenter.speed.desc", "Скорость бега: %s", "Move speed: %s"),
    ("upgrade.digtothecenter.luck.desc", "Шанс x5 за блок: %s", "x5 block chance: %s"),
    ("tool.digtothecenter.scoop", "1 блок", "1 block"),
    ("tool.digtothecenter.jackhammer", "3×3, камень", "3×3, stone"),
    ("tool.digtothecenter.pneumo_drill", "3×3, гранит", "3×3, granite"),
    ("tool.digtothecenter.sticky_bomb", "бросок: взрыв, сланец", "throw: blast, slate"),
    ("tool.digtothecenter.plasma_cutter", "копает + луч, обсидиан", "digs + beam, obsidian"),
    ("tool.digtothecenter.black_hole", "дыра, пробивает барьер", "void, breaks barrier"),
    ("tool.digtothecenter.orbital_drill", "удар с орбиты, бьёт Ядро", "orbital strike, hurts Core"),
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
