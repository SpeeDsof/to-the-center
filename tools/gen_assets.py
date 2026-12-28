"""Генерирует текстуры, модели, переводы и измерение. Запуск из корня проекта: python3 tools/gen_assets.py"""
import json, pathlib, random, struct, zlib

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
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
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

for i, (name, base, ore, r, e) in enumerate(LAYERS):
    block(name, noise(base, 14, i))
    block(name + "_ore", spots(noise(base, 14, i), ore, 7, i + 100))
    tr(f"layer.{NS}.{name}", r, e)
    tr(f"block.{NS}.{name}", r, e)
    tr(f"block.{NS}.{name}_ore", f"Руда: {r.lower()}", f"{e} Ore")
block("reinforced_bedrock", spots(noise((45, 45, 50), 30, 50), (120, 20, 20), 5, 51))
block("earth_core", spots(noise((255, 190, 40), 35, 60), (255, 255, 230), 10, 61))
tr(f"block.{NS}.reinforced_bedrock", "Усиленный бедрок", "Reinforced Bedrock")
tr(f"block.{NS}.earth_core", "Ядро Земли", "Earth Core")

def tool_icon(index, color):
    px = [[(0, 0, 0, 0)] * 16 for _ in range(16)]
    def put(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16:
            px[y][x] = c + (255,)
    dark = tuple(c // 2 for c in color)
    for i in range(2, 10):                       # рукоять по диагонали
        put(i, 15 - i, (110, 80, 50)); put(i + 1, 15 - i, (70, 50, 30))
    size = 3 + min(index, 3)                     # чем выше тир, тем массивнее голова
    for dx in range(-size, size + 1):
        for dy in range(-size, size + 1):
            d = abs(dx) + abs(dy)
            if d <= size:
                put(10 + dx // 1, 5 + dy, color if d < size else dark)
    if index >= 4:
        for x, y in ((10, 5), (11, 4), (9, 6)):
            put(x, y, (255, 255, 255))
    if index == 5:
        for dx in range(-2, 3):
            for dy in range(-2, 3):
                if abs(dx) + abs(dy) <= 3:
                    put(10 + dx, 5 + dy, (10, 5, 20))
    return px

for i, (name, color, r, e) in enumerate(TOOLS):
    write_png(ASSETS / "textures/item" / f"{name}.png", tool_icon(i, color))
    write_json(ASSETS / "models/item" / f"{name}.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{NS}:item/{name}"}})
    write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{name}"}})
    tr(f"item.{NS}.{name}", r, e)

for key, r, e in [
    ("itemGroup.digtothecenter", "Dig To The Center", "Dig To The Center"),
    ("entity.digtothecenter.shopkeeper", "Приёмщик", "Ore Buyer"),
    ("hud.digtothecenter.surface", "Поверхность", "Surface"),
    ("hud.digtothecenter.depth", "Глубина: %s м", "Depth: %s m"),
    ("hud.digtothecenter.progress", "Проходка: %s%%", "Shaft progress: %s%%"),
    ("hud.digtothecenter.money", "Баланс: %s $", "Balance: $%s"),
    ("hud.digtothecenter.tool", "%s, сила %s", "%s, power %s"),
    ("hud.digtothecenter.multiplier", "Доход x%s, уровень %s", "Income x%s, level %s"),
    ("hud.digtothecenter.bag", "Рюкзак: %s/%s", "Backpack: %s/%s"),
    ("message.digtothecenter.no_mine", "Измерение шахты не найдено. Перезайдите в мир.", "Mine dimension not found. Rejoin the world."),
    ("message.digtothecenter.no_return", "Точка возврата не сохранена", "No return point saved"),
    ("message.digtothecenter.inventory_full", "Освободите слот для инструмента", "Free a slot for your tool"),
    ("message.digtothecenter.too_far", "Подойдите к приёмщику наверху", "Go to the ore buyer on the surface"),
    ("message.digtothecenter.converted", "+%s $", "+$%s"),
    ("message.digtothecenter.bag_full", "Рюкзак полон! U — наверх, продать", "Backpack full! Press U to go sell"),
    ("message.digtothecenter.victory", "%s пробил ядро Земли! Шахта пройдена!", "%s broke the Earth Core! The mine is complete!"),
    ("shop.digtothecenter.title", "Приёмщик и магазин", "Ore Buyer & Shop"),
    ("shop.digtothecenter.sell", "Продать всё (%s блоков) за %s $", "Sell all (%s blocks) for $%s"),
    ("shop.digtothecenter.upgrade", "%s %s — %s $", "%s %s — $%s"),
    ("shop.digtothecenter.maxed", "%s — максимум", "%s — maxed"),
    ("shop.digtothecenter.locked", "%s: нужно %s %s", "%s: needs %s %s"),
    ("shop.digtothecenter.tool", "%s — %s $", "%s — $%s"),
    ("shop.digtothecenter.all_tools", "Все инструменты куплены", "All tools owned"),
    ("shop.digtothecenter.wheel", "Колесо фортуны, ставка:", "Wheel of fortune, bet:"),
    ("shop.digtothecenter.bet", "%s%%", "%s%%"),
    ("shop.digtothecenter.odds", "x0 70%%  x2 22%%  x5 6%%  x10 2%%", "x0 70%%  x2 22%%  x5 6%%  x10 2%%"),
    ("shop.digtothecenter.descend", "Спуститься в забой", "Return to the dig"),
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
