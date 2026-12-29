"""Рисует инструменты так, как их повернёт настройка gui. Нужен Pillow: python3 tools/preview.py out.png"""
import json, math, pathlib, sys
from PIL import Image, ImageDraw

A = pathlib.Path("src/main/resources/assets/digtothecenter")
NAMES = "scoop jackhammer pneumo_drill sticky_bomb plasma_cutter black_hole orbital_drill".split()
CELL = 256

def rotate(p, rx, ry, rz):
    x, y, z = p
    c, s = math.cos(rz), math.sin(rz); x, y = x * c - y * s, x * s + y * c
    c, s = math.cos(ry), math.sin(ry); x, z = x * c + z * s, -x * s + z * c
    c, s = math.cos(rx), math.sin(rx); y, z = y * c - z * s, y * s + z * c
    return x, y, z

def render(name):
    path = A / "models/item" / f"{name}.json"
    model = json.loads((path if path.exists() else A / "models/block" / f"{name}.json").read_text())
    view = model["display"]["gui"]
    rot = [math.radians(v) for v in view["rotation"]]
    faces = []
    for el in model["elements"]:
        (x0, y0, z0), (x1, y1, z1) = el["from"], el["to"]
        quads = {"north": [(x0, y0, z0), (x0, y1, z0), (x1, y1, z0), (x1, y0, z0)], "south": [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)],
                 "west": [(x0, y0, z0), (x0, y0, z1), (x0, y1, z1), (x0, y1, z0)], "east": [(x1, y0, z0), (x1, y1, z0), (x1, y1, z1), (x1, y0, z1)],
                 "up": [(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)], "down": [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)]}
        shade = {"north": .8, "south": .95, "west": .65, "east": .75, "up": 1.1, "down": .55}
        for face, pts in quads.items():
            key = el["faces"][face]["texture"][1:]
            tex = Image.open(A / "textures" / (model["textures"][key].split(":")[1] + ".png")).convert("RGB")
            color = tex.getpixel((5, 7))
            if not el.get("light_emission"):
                color = tuple(min(255, int(c * shade[face])) for c in color)
            out = []
            for p in pts:
                q = rotate([(p[i] - 8) * view["scale"][i] for i in range(3)], *rot)
                q = [q[i] + view["translation"][i] for i in range(3)]
                out.append(q)
            faces.append((sum(q[2] for q in out) / 4, color, out))
    img = Image.new("RGB", (CELL, CELL), (139, 139, 139))
    draw = ImageDraw.Draw(img)
    for _, color, pts in sorted(faces, key=lambda f: f[0]):
        draw.polygon([(CELL / 2 + q[0] * CELL / 16, CELL / 2 - q[1] * CELL / 16) for q in pts], fill=color, outline=tuple(c // 2 for c in color))
    draw.rectangle([0, 0, CELL - 1, CELL - 1], outline=(60, 60, 60))
    return img

sheet = Image.new("RGB", (CELL * 4, CELL * 2), (139, 139, 139))
for i, n in enumerate(NAMES):
    sheet.paste(render(n), (i % 4 * CELL, i // 4 * CELL))
L = "dirt clay stone granite slate obsidian magma core_crust".split()
for i, n in enumerate(L):
    for j, suffix in enumerate(("", "_ore")):
        t = Image.open(A / "textures/block" / f"{n}{suffix}.png").convert("RGB").resize((64, 64), Image.NEAREST)
        sheet.paste(t, (CELL * 3 + 4 + (i % 4) * 63, CELL + 4 + (i // 4 * 2 + j) * 63))
shop = Image.new("RGB", (CELL * 2, CELL), (139, 139, 139))
shop.paste(render("shopkeeper"), (0, 0)); shop.paste(render("shop_counter"), (CELL, 0))
full = Image.new("RGB", (CELL * 4, CELL * 3), (139, 139, 139))
full.paste(sheet, (0, 0)); full.paste(shop, (0, CELL * 2))
full.save(sys.argv[1])
