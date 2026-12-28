# 3D-модели инструментов из кубиков. Исполняется из gen_assets.py.
# Инструмент «стоит»: рукоять внизу (y≈0), рабочая часть вверху; центр x=8, z=8.

def box(x, y, z, w, h, d, color, glow=False):
    """Кубик по центру (x, z), от высоты y."""
    return ((x - w / 2, y, z - d / 2), (x + w / 2, y + h, z + d / 2), color, glow)

WOOD, LEATHER, METAL, STEEL, BLACK = (146, 100, 58), (84, 52, 34), (196, 202, 214), (96, 104, 122), (42, 40, 52)

def tool_boxes(name, color):
    light = clamp(tuple(c + 70 for c in color))
    dark = clamp(tuple(c * 0.6 for c in color))
    if name == "scoop":
        return [box(8, -4, 8, 2, 14, 2, WOOD), box(8, -2, 8, 2.6, 5, 2.6, LEATHER),
                box(8, 10, 8, 3, 2, 3, STEEL), box(8, 12, 8.8, 8, 8, 1, color),
                box(4.5, 12, 7.6, 1, 8, 2, light), box(11.5, 12, 7.6, 1, 8, 2, light), box(8, 12, 7.6, 6, 1, 2, dark)]
    if name == "jackhammer":
        return [box(8, 17, 8, 12, 2, 2, BLACK), box(2.5, 16.5, 8, 2, 3, 3, LEATHER), box(13.5, 16.5, 8, 2, 3, 3, LEATHER),
                box(8, 14, 8, 3, 3, 3, STEEL), box(8, 4, 8, 6, 10, 6, color), box(8, 11, 8, 6.6, 1.5, 6.6, BLACK),
                box(8, 6, 8, 6.6, 1.5, 6.6, BLACK), box(8, 0, 8, 4, 4, 4, STEEL), box(8, -5, 8, 2, 5, 2, METAL),
                box(8, -7, 8, 1, 2, 1, METAL)]
    if name == "pneumo_drill":
        out = [box(8, -3, 8, 2.5, 7, 2.5, LEATHER), box(10.5, 0, 8, 2.5, 1.5, 1.5, STEEL),
               box(8, 4, 8, 6, 9, 6, color), box(4.6, 5, 8, 1, 7, 2, light, True), box(8, 13, 8, 7, 2, 7, STEEL)]
        for i, size in enumerate((6, 5, 4, 3, 2, 1)):
            out.append(box(8, 15 + i * 2, 8, size, 2, size, METAL if i % 2 == 0 else STEEL))
        return out
    if name == "sticky_bomb":
        out = [box(8, -3, 8, 2.5, 7, 2.5, LEATHER), box(8, 4, 8, 7, 3, 7, STEEL), box(8, 7, 8, 5, 8, 5, BLACK)]
        for x, z in ((4, 8), (12, 8), (8, 4), (8, 12)):
            out += [box(x, 8, z, 3.5, 6, 3.5, color), box(x, 14, z, 2, 1, 2, light)]
        return out + [box(8, 15, 8, 1, 4, 1, WOOD), box(8, 19, 8, 2.4, 2.4, 2.4, (255, 215, 60), True)]
    if name == "plasma_cutter":
        return [box(8, -4, 8, 3, 8, 3, BLACK), box(8, 4, 8, 7, 2, 4, STEEL), box(8, 6, 8, 5, 6, 5, METAL),
                box(8, 7, 8, 5.6, 1, 5.6, color, True), box(8, 10, 8, 5.6, 1, 5.6, color, True),
                box(5.5, 12, 8, 1.5, 9, 3, STEEL), box(10.5, 12, 8, 1.5, 9, 3, STEEL),
                box(8, 12, 8, 2, 14, 2, light, True), box(8, 26, 8, 1, 3, 1, (255, 255, 255), True)]
    if name == "black_hole":
        out = [box(8, -4, 8, 2.5, 8, 2.5, STEEL), box(8, 4, 8, 6, 2, 4, BLACK),
               box(8, 10, 8, 8, 8, 8, (12, 4, 24)), box(8, 13, 8, 17, 1.5, 3, color, True), box(8, 13, 8, 3, 1.5, 17, color, True)]
        for x, z in ((2, 2), (14, 2), (2, 14), (14, 14)):
            out.append(box(x, 13, z, 3, 1.5, 3, light, True))
        return out + [box(3, 6, 8, 1.5, 9, 1.5, METAL), box(13, 6, 8, 1.5, 9, 1.5, METAL), box(8, 6, 8, 11, 1.5, 1.5, METAL),
                      box(8, 21, 8, 2, 2, 2, (255, 255, 255), True)]
    return [box(8, -4, 8, 3, 8, 3, BLACK), box(8, 4, 8, 6, 3, 6, STEEL), box(8, 7, 8, 4, 6, 4, color, True),
            box(8, 13, 8, 9, 5, 9, METAL), box(8, 14.5, 8, 9.6, 2, 9.6, color, True),
            box(-1, 14, 8, 9, 3, 6, (60, 100, 190)), box(17, 14, 8, 9, 3, 6, (60, 100, 190)),
            box(8, 18, 8, 3, 5, 3, STEEL), box(8, 23, 8, 7, 1.5, 7, METAL), box(8, 24.5, 8, 2, 4, 2, light, True)]

def swatch(color, glow):
    """Маленькая текстура материала: фаска и блик, у светящихся — яркий центр."""
    r = random.Random(sum(color))
    px = []
    for y in range(16):
        row = []
        for x in range(16):
            if glow:
                k = 45 - int(math.hypot(x - 7.5, y - 7.5) * 8)
            else:
                k = r.randint(-6, 6) + (28 if x == 0 or y == 0 else -30 if x == 15 or y == 15 else 0) + (14 if x + y in (9, 10) else 0)
            row.append(clamp(tuple(c + k for c in color)) + (255,))
        px.append(row)
    return px

DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, -90, 10], "translation": [0, 3, 0.5], "scale": [0.6, 0.6, 0.6]},
    "thirdperson_lefthand": {"rotation": [0, 90, -10], "translation": [0, 3, 0.5], "scale": [0.6, 0.6, 0.6]},
    "firstperson_righthand": {"rotation": [0, -90, -15], "translation": [1.1, 3.0, 1.1], "scale": [0.5, 0.5, 0.5]},
    "firstperson_lefthand": {"rotation": [0, 90, 15], "translation": [1.1, 3.0, 1.1], "scale": [0.5, 0.5, 0.5]},
    "gui": {"rotation": [20, 35, -45], "translation": [0, -0.8, 0], "scale": [0.5, 0.5, 0.5]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
    "fixed": {"rotation": [0, 0, -45], "translation": [0, 0, 0], "scale": [0.55, 0.55, 0.55]},
}

for name, color, r, e in TOOLS:
    textures, elements = {}, []
    for a, b, c, glow in tool_boxes(name, color):
        key = "c%02x%02x%02x%s" % (c[0], c[1], c[2], "g" if glow else "")
        if key not in textures:
            textures[key] = f"{NS}:block/tool/{key}"
            write_png(ASSETS / "textures/block/tool" / f"{key}.png", swatch(c, glow))
        assert all(-16 <= v <= 32 for v in a + b), (name, a, b)
        face = {"uv": [0, 0, 16, 16], "texture": "#" + key}
        element = {"from": list(a), "to": list(b), "faces": {f: face for f in ("north", "south", "east", "west", "up", "down")}}
        if glow:
            element["light_emission"] = 15
        elements.append(element)
    textures["particle"] = next(iter(textures.values()))
    write_json(ASSETS / "models/item" / f"{name}.json", {"textures": textures, "elements": elements, "display": DISPLAY})
    write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{name}"}})
    tr(f"item.{NS}.{name}", r, e)
