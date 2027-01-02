"""Генерирует текстуры, модели, переводы и измерение. Запуск из корня проекта: python3 tools/gen_assets.py"""
import json, math, pathlib, random, re, struct, sys, zlib
import numpy as np
sys.path.insert(0, "tools")
import art

NS = "digtothecenter"
ROOT = pathlib.Path("src/main/resources")
ASSETS = ROOT / "assets" / NS

def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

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

def save(path, img):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, optimize=True)

ru, en = {}, {}
def tr(key, r, e):
    ru[key], en[key] = r, e

def block(name, img):
    save(ASSETS / "textures/block" / f"{name}.png", img)
    write_json(ASSETS / "blockstates" / f"{name}.json", {"variants": {"": {"model": f"{NS}:block/{name}"}}})
    write_json(ASSETS / "models/block" / f"{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{name}"}})
    write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/{name}"}})

def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c)

exec(pathlib.Path("tools/block_art.py").read_text(encoding="utf-8"))
exec(pathlib.Path("tools/gui_art.py").read_text(encoding="utf-8"))
save(ASSETS / "textures/block/fortune_wheel_stand.png", art.stone((124, 84, 48), 70, 5, 3.0, depth=0.7))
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

exec(pathlib.Path("tools/tool_models.py").read_text(encoding="utf-8"))
exec(pathlib.Path("tools/shop_models.py").read_text(encoding="utf-8"))

exec(pathlib.Path("tools/mob_models.py").read_text(encoding="utf-8"))
exec(pathlib.Path("tools/lang.py").read_text(encoding="utf-8"))

write_json(ASSETS / "lang/ru_ru.json", ru)
write_json(ASSETS / "lang/en_us.json", en)

# Пустой мир с параметрами обычного: шахту строит сам мод.
write_json(ROOT / "data" / NS / "dimension/mine.json", {
    "type": "minecraft:overworld",
    "generator": {"type": "minecraft:flat", "settings": {
        "biome": "minecraft:the_void", "layers": [], "features": False, "lakes": False, "structure_overrides": []}},
})
