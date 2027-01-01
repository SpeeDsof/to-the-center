# 3D-модели инструментов из кубиков. Исполняется из gen_assets.py.
# Инструмент «стоит»: рукоять внизу (y≈0), рабочая часть вверху; центр x=8, z=8.

def box(x, y, z, w, h, d, color, glow=False):
    """Кубик по центру (x, z), от высоты y."""
    return ((x - w / 2, y, z - d / 2), (x + w / 2, y + h, z + d / 2), color, glow)

WOOD, LEATHER, METAL, STEEL, BLACK = (146, 100, 58), (84, 52, 34), (196, 202, 214), (96, 104, 122), (42, 40, 52)

def tool_boxes(name, color):
    light = clamp(tuple(c + 70 for c in color))
    dark = clamp(tuple(c * 0.6 for c in color))
    if name == "pickaxe":
        return [box(8, -5, 8, 2, 22, 2, WOOD), box(8, -4, 8, 2.6, 6, 2.6, LEATHER), box(8, 17, 8, 4, 3.5, 3, STEEL),
                box(4, 17.3, 8, 4, 2.6, 2.4, METAL), box(12, 17.3, 8, 4, 2.6, 2.4, METAL),
                box(0.8, 15.5, 8, 2.6, 2.6, 1.8, METAL), box(15.2, 15.5, 8, 2.6, 2.6, 1.8, METAL),
                box(-0.8, 13.8, 8, 1.4, 2.2, 1.2, METAL), box(16.8, 13.8, 8, 1.4, 2.2, 1.2, METAL)]
    if name == "hammer":
        return [box(8, -5, 8, 2.2, 20, 2.2, WOOD), box(8, -4, 8, 2.8, 7, 2.8, LEATHER), box(8, 13, 8, 3, 2, 3, BLACK),
                box(8, 15, 8, 12, 7, 7, color), box(1, 14.5, 8, 2, 8, 8, METAL), box(15, 14.5, 8, 2, 8, 8, METAL),
                box(8, 17, 8, 12.4, 1.5, 7.4, BLACK), box(8, 22, 8, 4, 1.5, 4, light)]
    body = [box(8, -5, 8, 2.8, 8, 2.8, LEATHER), box(10.8, -2, 8, 2.6, 1.6, 1.6, STEEL)]
    if name == "drill":
        out = body + [box(8, 3, 8, 7, 9, 7, color), box(4.2, 4, 8, 1, 7, 3, BLACK), box(11.8, 4, 8, 1, 7, 3, BLACK),
                      box(8, 12, 8, 8, 2, 8, BLACK)]
        for i, size in enumerate((6, 5, 4, 3, 2, 1)):
            out.append(box(8, 14 + i * 2, 8, size, 2, size, METAL if i % 2 == 0 else STEEL))
        return out
    if name == "diamond_drill":
        out = body + [box(8, 3, 8, 8, 8, 8, STEEL), box(8, 4.5, 8, 8.6, 2, 8.6, color, True),
                      box(3, 5, 8, 2, 8, 3, METAL), box(13, 5, 8, 2, 8, 3, METAL), box(8, 11, 8, 9, 2.5, 9, METAL)]
        for i, size in enumerate((7, 6, 5, 4, 3, 2)):
            out.append(box(8, 13.5 + i * 2.4, 8, size, 2.4, size, color if i % 2 == 0 else light, i % 2 == 1))
        return out + [box(8, 28, 8, 1, 2, 1, (255, 255, 255), True)]
    out = body + [box(8, 3, 8, 9, 7, 9, BLACK), box(8, 5, 8, 9.6, 1.2, 9.6, color, True), box(8, 7.5, 8, 9.6, 1.2, 9.6, color, True),
                  box(8, 10, 8, 7, 3, 7, METAL), box(2.5, 9, 8, 2.5, 13, 3.5, STEEL), box(13.5, 9, 8, 2.5, 13, 3.5, STEEL),
                  box(2.5, 22, 8, 1.5, 3, 2, color, True), box(13.5, 22, 8, 1.5, 3, 2, color, True)]
    for i, size in enumerate((5, 4, 3.4, 2.6, 1.8)):
        out.append(box(8, 13 + i * 3, 8, size, 3, size, light if i % 2 == 0 else color, True))
    return out + [box(8, 28, 8, 1.2, 4, 1.2, (255, 255, 255), True)]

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
    "firstperson_righthand": {"rotation": [0, -90, -15], "translation": [1.6, 2.0, 0.4], "scale": [0.36, 0.36, 0.36]},
    "firstperson_lefthand": {"rotation": [0, 90, 15], "translation": [1.6, 2.0, 0.4], "scale": [0.36, 0.36, 0.36]},
    "gui": {"rotation": [20, 35, -45], "translation": [0, -0.8, 0], "scale": [0.5, 0.5, 0.5]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
    "fixed": {"rotation": [0, 0, -45], "translation": [0, 0, 0], "scale": [0.55, 0.55, 0.55]},
}

for name, color, r, e, rd, ed in TOOLS:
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
    tr(f"tool.{NS}.{name}", rd, ed)
