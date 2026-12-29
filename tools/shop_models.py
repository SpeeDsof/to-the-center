# Торговец и прилавок. Исполняется из gen_assets.py после tool_models.py (берёт box и swatch).
# Лицевая сторона смотрит на север (меньший z).

SKIN, BEARD, SHIRT, OVERALL, HELMET, GOLD = (224, 172, 132), (128, 76, 40), (190, 60, 52), (56, 92, 160), (255, 200, 30), (250, 205, 60)

def miner():
    return [box(5.5, 0, 8, 4, 3, 5, BLACK), box(10.5, 0, 8, 4, 3, 5, BLACK),
            box(5.8, 3, 8, 3.4, 6, 3.5, OVERALL), box(10.2, 3, 8, 3.4, 6, 3.5, OVERALL),
            box(8, 9, 8, 9, 9, 5, SHIRT), box(8, 9, 7.6, 7, 6, 5, OVERALL),
            box(6, 14, 5.3, 1.2, 4, 0.6, OVERALL), box(10, 14, 5.3, 1.2, 4, 0.6, OVERALL),
            box(6, 13.5, 4.9, 1, 1, 0.4, GOLD), box(10, 13.5, 4.9, 1, 1, 0.4, GOLD),
            box(2.2, 10, 8, 2.6, 8, 3, SHIRT), box(13.8, 10, 8, 2.6, 8, 3, SHIRT),
            box(2.2, 7.5, 8, 2.6, 2.5, 3, SKIN), box(13.8, 7.5, 8, 2.6, 2.5, 3, SKIN),
            box(8, 18, 8, 8, 8, 7, SKIN),
            box(6, 22.5, 4.3, 1.4, 1.4, 0.5, BLACK), box(10, 22.5, 4.3, 1.4, 1.4, 0.5, BLACK),
            box(8, 20.6, 4.0, 2, 2.2, 1.2, (205, 140, 105)),
            box(8, 17, 4.6, 8.4, 3.8, 2, BEARD), box(8, 15, 4.8, 5, 2, 1.6, BEARD),
            box(8, 25.5, 8, 9.4, 3.5, 8.4, HELMET), box(8, 29, 8, 7, 1.5, 6, HELMET), box(8, 25.5, 8, 11, 1, 10, HELMET),
            box(8, 26.5, 3.3, 3, 2.5, 1.2, STEEL), box(8, 27, 2.6, 2, 1.5, 0.4, (255, 250, 210), True),
            box(16, 3, 7, 1.4, 20, 1.4, WOOD), box(16, 22, 7, 9, 2, 1.8, METAL), box(12, 20.5, 7, 2, 2, 1.4, METAL),
            box(20, 20.5, 7, 2, 2, 1.4, METAL)]

def counter():
    out = [box(8, 0, 9, 16, 11, 10, (120, 82, 46)), box(8, 1, 3.8, 14, 9, 0.6, (156, 112, 66)),
           box(8, 11, 8, 16, 2.5, 14, (96, 100, 112)), box(8, 3, 3.3, 5, 5, 0.6, GOLD), box(8, 4.5, 2.9, 2, 2, 0.4, (255, 245, 170), True)]
    for x, z, h in ((3, 5, 2), (5, 6.5, 3.5), (3.5, 8, 1.2)):
        out.append(box(x, 13.5, z, 2, h, 2, GOLD))
    out += [box(11, 13.5, 6, 3.5, 3, 3.5, (80, 215, 225), True), box(13.5, 13.5, 9, 2.5, 4.5, 2.5, (180, 110, 255), True),
            box(10, 13.5, 10, 3, 2, 3, (230, 80, 70))]
    return out

for name, boxes, ru_name, en_name in (("shopkeeper", miner(), "Старатель Гоша", "Gus the Prospector"),
                                      ("shop_counter", counter(), "Прилавок", "Shop Counter")):
    textures, elements = {}, []
    for a, b, c, glow in boxes:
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
    write_json(ASSETS / "models/block" / f"{name}.json", {"parent": "minecraft:block/block", "textures": textures, "elements": elements,
        "display": {"gui": {"rotation": [15, 200, 0], "translation": [0, -2, 0], "scale": [0.45, 0.45, 0.45]}}})
    write_json(ASSETS / "blockstates" / f"{name}.json", {"variants": {"": {"model": f"{NS}:block/{name}"}}})
    write_json(ASSETS / "items" / f"{name}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:block/{name}"}})
    tr(f"block.{NS}.{name}", ru_name, en_name)
