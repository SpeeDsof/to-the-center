# Модели мобов: из одного описания получаются и геометрия на Java, и гладкие текстуры в 4 раза
# крупнее развёртки. Исполняется из gen_assets.py.
SCALE = 4
MODELS = {}

def cube(x, y, z, w, h, d, mat, face=None):
    return (x, y, z, w, h, d, mat, face)

def part(name, pivot, *cubes, rot=(0, 0, 0)):
    return (name, pivot, rot, cubes)

def model(name, *parts):
    MODELS[name] = parts

# Координаты модели: y растёт вниз, земля на y=24, лицо смотрит на -z.
CARAPACE, BELLY, HORN, FIRE = (126, 78, 52), (170, 118, 74), (226, 208, 170), (255, 150, 40)
legs = []
for i, z in enumerate((-4, 0, 4)):
    for side in (1, -1):
        n = len(legs)
        legs.append(part(f"cleg_{n}", (5 * side, 19, z), cube(0 if side > 0 else -8, -1, -1, 8, 2, 2, HORN),
                         rot=(0, 0, 0.62 * side)))
model("crawler",
      part("body", (0, 18, 0), cube(-5, -3, -5, 10, 7, 12, CARAPACE, "shell"), cube(-4, 3, -4, 8, 2, 9, BELLY),
           cube(-4, -5, -2, 2, 3, 3, FIRE, "gem"), cube(2, -5, 1, 2, 3, 3, FIRE, "gem"), cube(-1, -6, 3, 2, 4, 3, FIRE, "gem")),
      part("head", (0, 19, -5), cube(-4, -3, -5, 8, 6, 5, BELLY, "bug"), cube(-4, 1, -8, 2, 2, 3, HORN), cube(2, 1, -8, 2, 2, 3, HORN)),
      *legs)

SHIRT, PANTS, SKIN, HELM, LAMP, WOOD_, IRON_, BAG_ = (82, 104, 92), (58, 58, 82), (136, 168, 128), (220, 166, 40), (255, 250, 190), (132, 92, 56), (170, 178, 196), (112, 76, 48)
model("miner",
      part("head", (0, 0, 0), cube(-4, -8, -4, 8, 8, 8, SKIN, "undead"), cube(-5, -10, -5, 10, 4, 10, HELM, "helm"),
           cube(-2, -9, -6, 4, 3, 1, LAMP, "gem")),
      part("body", (0, 0, 0), cube(-4, 0, -2, 8, 12, 4, SHIRT, "overall"), cube(-3, 1, 2, 6, 9, 3, BAG_)),
      part("arm_0", (-5, 2, 0), cube(-3, -2, -2, 4, 12, 4, SHIRT, "hand")),
      part("arm_1", (5, 2, 0), cube(-1, -2, -2, 4, 12, 4, SHIRT, "hand"), cube(0, 8, -10, 2, 2, 9, WOOD_),
           cube(0, 4, -11, 2, 10, 2, IRON_)),
      part("leg_0", (-2, 12, 0), cube(-2, 0, -2, 4, 12, 4, PANTS, "boot")),
      part("leg_1", (2, 12, 0), cube(-2, 0, -2, 4, 12, 4, PANTS, "boot")))

ROCK_, ROCK2, CRY, DARK = (104, 110, 132), (78, 82, 104), (90, 220, 245), (52, 52, 70)
model("golem",
      part("body", (0, -2, 0), cube(-10, -10, -6, 20, 14, 12, ROCK_, "rune"), cube(-7, 4, -4, 14, 7, 8, ROCK2),
           cube(-9, -16, 1, 4, 8, 4, CRY, "gem"), cube(-3, -15, 3, 3, 6, 3, CRY, "gem"), cube(4, -17, 0, 5, 9, 5, CRY, "gem")),
      part("head", (0, -12, -3), cube(-5, -7, -6, 10, 8, 9, ROCK2, "golem")),
      part("arm_0", (-13, -8, 0), cube(-4, -3, -4, 7, 20, 8, ROCK_), cube(-6, 15, -5, 10, 11, 10, ROCK2, "rune")),
      part("arm_1", (13, -8, 0), cube(-3, -3, -4, 7, 20, 8, ROCK_), cube(-4, 15, -5, 10, 11, 10, ROCK2, "rune")),
      part("leg_0", (-5, 9, 0), cube(-4, 0, -4, 8, 15, 8, ROCK2, "boot")),
      part("leg_1", (5, 9, 0), cube(-4, 0, -4, 8, 15, 8, ROCK2, "boot")))

ROBE, ROBE2, VOID_, SOUL = (74, 48, 118), (48, 30, 84), (20, 10, 38), (190, 140, 255)
model("wraith",
      part("head", (0, 2, 0), cube(-5, -9, -4, 10, 10, 9, ROBE, "hood"), cube(-2, -12, 0, 4, 3, 4, ROBE2)),
      part("body", (0, 3, 0), cube(-5, 0, -3, 10, 9, 6, ROBE, "soul")),
      part("tail_0", (0, 12, 0), cube(-4, 0, -2, 8, 4, 4, ROBE2)),
      part("tail_1", (0, 16, 0), cube(-3, 0, -2, 5, 4, 3, ROBE2)),
      part("tail_2", (0, 20, 0), cube(-1, 0, -1, 2, 4, 2, SOUL, "gem")),
      part("arm_0", (-6, 4, 0), cube(-3, -1, -2, 3, 12, 3, ROBE, "claw")),
      part("arm_1", (6, 4, 0), cube(0, -1, -2, 3, 12, 3, ROBE, "claw")),
      part("orbit_0", (0, 8, 0), cube(9, -2, -1, 3, 4, 3, SOUL, "gem")),
      part("orbit_1", (0, 11, 0), cube(9, -2, -1, 3, 4, 3, SOUL, "gem")),
      part("orbit_2", (0, 5, 0), cube(9, -2, -1, 3, 4, 3, SOUL, "gem")))

OBS, OBS2, MAGMA, GOLD_ = (54, 44, 66), (36, 30, 48), (255, 128, 30), (232, 184, 66)
model("warden",
      part("body", (0, -14, 0), cube(-16, -13, -9, 32, 24, 18, OBS, "magma"), cube(-11, 11, -7, 22, 7, 14, OBS2, "belt"),
           cube(-6, -8, -12, 12, 12, 3, MAGMA, "heart"),
           cube(-14, -22, 2, 6, 10, 6, MAGMA, "gem"), cube(-3, -20, 5, 5, 8, 5, MAGMA, "gem"), cube(8, -23, 1, 7, 11, 7, MAGMA, "gem")),
      part("head", (0, -27, -5), cube(-8, -12, -8, 16, 13, 14, OBS2, "demon"),
           cube(-12, -16, -3, 4, 10, 4, GOLD_), cube(8, -16, -3, 4, 10, 4, GOLD_),
           cube(-14, -22, -3, 3, 7, 3, GOLD_), cube(11, -22, -3, 3, 7, 3, GOLD_), cube(-6, -15, -8, 12, 3, 3, GOLD_)),
      part("arm_0", (-21, -22, 0), cube(-6, -5, -7, 11, 14, 14, OBS2, "magma"), cube(-4, 9, -5, 8, 22, 10, OBS),
           cube(-8, 30, -8, 14, 13, 16, OBS2, "magma")),
      part("arm_1", (21, -22, 0), cube(-5, -5, -7, 11, 14, 14, OBS2, "magma"), cube(-4, 9, -5, 8, 22, 10, OBS),
           cube(-6, 30, -8, 14, 13, 16, OBS2, "magma")),
      part("leg_0", (-8, 4, 0), cube(-6, -2, -6, 12, 22, 12, OBS, "boot")),
      part("leg_1", (8, 4, 0), cube(-6, -2, -6, 12, 22, 12, OBS, "boot")),
      part("orbit_0", (0, -30, 0), cube(24, -3, -3, 5, 8, 5, MAGMA, "gem")),
      part("orbit_1", (0, -14, 0), cube(26, -3, -3, 4, 7, 4, MAGMA, "gem")),
      part("orbit_2", (0, -22, 0), cube(28, -3, -3, 4, 6, 4, GOLD_, "gem")))

def material(w, h, color, seed, shade):
    """Гладкая поверхность грани: переход сверху вниз, мягкий шум и тень по краям."""
    y, x = np.mgrid[0:h, 0:w].astype(float)
    size = max(w, h)
    noise = art.fbm(size, seed, max(3, size // 14))[:h, :w]
    k = shade + (0.5 - y / h) * 22 + (noise - 0.5) * 34
    edge = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y))
    k = k - (1 - art.smooth(0, 5, edge)) * 30
    k = k + np.where((y >= 1) & (y < 3) & (edge >= 1), 16, 0)
    return art.to_image(np.array(color, float)[None, None, :] + k[..., None])

def decorate(face, w, h, color, img, side, seed):
    """Детали поверх грани. side: front, back, left, right, top, bottom. w, h — в точках текстуры."""
    c = art.Canvas(w, h, base=img)
    r = random.Random(seed)
    u = SCALE
    def eyes(y, gap, rx, ry, col, slant=0.0):
        for s in (-1, 1):
            cx = w / 2 + s * gap
            c.ellipse(cx, y, rx * 1.9, ry * 1.9, fill=col + (130,), blur=rx * 0.5)
            c.poly([(cx - rx, y - ry + slant * s), (cx + rx, y - ry - slant * s), (cx + rx * 0.8, y + ry), (cx - rx * 0.8, y + ry)],
                   col + (255,), outline=(20, 8, 20, 255), width=1)
            c.ellipse(cx, y, rx * 0.3, ry * 0.6, fill=(255, 255, 255, 255))
    def cracks(col, count, width=2.0):
        for _ in range(count):
            pts = [(r.uniform(0, w), r.uniform(0, h * 0.5))]
            for _ in range(4):
                px, py = pts[-1]
                pts.append((px + r.uniform(-w * 0.18, w * 0.18), py + r.uniform(h * 0.05, h * 0.2)))
            c.line(pts, col + (110,), width * 3, blur=2)
            c.line(pts, col + (255,), width)
            c.line(pts, (255, 245, 210, 255), width * 0.35)
    if face == "gem":
        c.gradient([(0, 0), (w, 0), (0, h)], art.shift(color, 90), art.shift(color, 10))
        c.gradient([(w, 0), (w, h), (0, h)], art.shift(color, 30), art.shift(color, -60))
        c.line([(w * 0.22, h * 0.14), (w * 0.22, h * 0.55)], (255, 255, 255, 220), max(1.5, w * 0.1))
        c.rect(0.5, 0.5, w - 0.5, h - 0.5, outline=art.shift(color, 100) + (255,), width=1.2)
    elif face == "shell" and side == "top":
        c.line([(w / 2, 0), (w / 2, h)], (50, 26, 18, 255), 3)
        for i in range(1, 4):
            c.line([(3, h * i / 4), (w / 2, h * i / 4 + 5), (w - 3, h * i / 4)], (60, 32, 22, 220), 2.2)
            c.line([(3, h * i / 4 + 3), (w / 2, h * i / 4 + 8), (w - 3, h * i / 4 + 3)], (196, 140, 94, 200), 1.2)
    elif face == "bug" and side == "front":
        eyes(h * 0.38, w * 0.26, 3.6, 3.2, (255, 190, 40), 1.4)
        eyes(h * 0.70, w * 0.11, 1.8, 1.6, (255, 120, 30))
    elif face == "undead" and side == "front":
        eyes(h * 0.55, w * 0.2, 3.6, 2.6, (150, 255, 120))
        c.line([(w * 0.28, h * 0.8), (w * 0.45, h * 0.77), (w * 0.6, h * 0.82), (w * 0.72, h * 0.78)], (40, 50, 38, 255), 2.4)
    elif face == "helm" and side != "bottom":
        c.rect(0, h * 0.72, w, h, fill=(120, 84, 24, 255))
        c.line([(2, h * 0.2), (w - 2, h * 0.2)], (255, 236, 150, 220), 2)
    elif face == "overall" and side in ("front", "back"):
        c.rect(w * 0.12, h * 0.42, w * 0.88, h, fill=(58, 70, 112, 255), radius=3)
        for x in (0.2, 0.72):
            c.rect(w * x, 0, w * (x + 0.09), h * 0.46, fill=(58, 70, 112, 255))
            c.ellipse(w * (x + 0.045), h * 0.46, 2.4, fill=(236, 190, 70, 255))
    elif face == "hand":
        c.rect(0, h * 0.72, w, h, fill=(136, 168, 128, 255), radius=2)
    elif face == "boot":
        c.rect(0, h * 0.74, w, h, fill=art.shift(color, -34) + (255,), radius=2)
        c.line([(0, h * 0.74), (w, h * 0.74)], art.shift(color, 46) + (255,), 2)
    elif face == "rune":
        if side in ("front", "back"):
            s = min(w, h) * 0.24
            pts = [(w / 2, h / 2 - s), (w / 2 + s * 0.8, h / 2), (w / 2, h / 2 + s), (w / 2 - s * 0.8, h / 2)]
            c.poly(pts, (120, 240, 255, 90), outline=(150, 240, 255, 255), width=2.2, blur=0)
            c.ellipse(w / 2, h / 2, s * 0.22, fill=(230, 255, 255, 255))
        cracks((90, 220, 245), 2, 1.4)
    elif face == "golem" and side == "front":
        c.rect(w * 0.1, h * 0.38, w * 0.9, h * 0.62, fill=(20, 18, 32, 255), radius=4)
        eyes(h * 0.5, w * 0.22, 5, 2.6, (110, 240, 255))
    elif face == "hood" and side == "front":
        c.ellipse(w / 2, h * 0.58, w * 0.36, h * 0.38, fill=(14, 6, 28, 255))
        eyes(h * 0.56, w * 0.16, 3.4, 2.6, (215, 170, 255), 1.2)
    elif face == "soul" and side == "front":
        c.glow(w / 2, h * 0.42, w * 0.3, (190, 140, 255), 230)
        c.ellipse(w / 2, h * 0.42, w * 0.09, fill=(240, 225, 255, 255))
        for i in (1, 2, 3):
            c.line([(w * 0.22, h * (0.55 + i * 0.12)), (w * 0.5, h * (0.6 + i * 0.12)), (w * 0.78, h * (0.55 + i * 0.12))], (28, 14, 54, 255), 2)
    elif face == "claw":
        for x in (0.15, 0.45, 0.75):
            c.poly([(w * x, h * 0.84), (w * (x + 0.14), h * 0.84), (w * (x + 0.07), h)], (220, 200, 255, 255))
    elif face == "magma":
        cracks((255, 128, 30), 3 if w > 40 else 2, 2.4)
    elif face == "belt":
        c.rect(0, h * 0.15, w, h * 0.55, fill=(190, 140, 44, 255))
        c.line([(0, h * 0.2), (w, h * 0.2)], (255, 230, 140, 255), 2)
        if side == "front":
            c.ellipse(w / 2, h * 0.36, 9, fill=(255, 214, 90, 255), outline=(90, 60, 14, 255), width=2)
    elif face == "heart":
        c.gradient([(0, 0), (w, 0), (w, h), (0, h)], (255, 190, 60), (220, 60, 20))
        if side == "front":
            c.glow(w / 2, h / 2, w * 0.42, (255, 240, 150), 255)
            c.poly([(w / 2, h * 0.2), (w * 0.72, h / 2), (w / 2, h * 0.8), (w * 0.28, h / 2)], (255, 252, 220, 255))
        c.rect(1, 1, w - 1, h - 1, outline=(90, 56, 20, 255), width=3)
    elif face == "demon" and side == "front":
        eyes(h * 0.44, w * 0.23, 8, 4.4, (255, 190, 40), 3.4)
        c.rect(w * 0.2, h * 0.68, w * 0.8, h * 0.86, fill=(255, 110, 20, 255), radius=3)
        c.glow(w / 2, h * 0.77, w * 0.24, (255, 170, 60), 170)
        for i in range(5):
            x = w * (0.23 + i * 0.12)
            c.poly([(x, h * 0.68), (x + w * 0.08, h * 0.68), (x + w * 0.04, h * 0.76)], (250, 240, 214, 255))
            c.poly([(x + w * 0.04, h * 0.86), (x + w * 0.1, h * 0.86), (x + w * 0.07, h * 0.79)], (250, 240, 214, 255))
    return c.done()

def unwrap(parts):
    """Раскладывает кубы на листе; возвращает список (куб, u, v) и размер листа."""
    boxes = [c for _, _, _, cubes in parts for c in cubes]
    order = sorted(range(len(boxes)), key=lambda i: -(boxes[i][5] + boxes[i][4]))
    width = 128
    while True:
        place, x, y, row = [None] * len(boxes), 0, 0, 0
        for i in order:
            w, h, d = boxes[i][3:6]
            bw, bh = 2 * (w + d), d + h
            if x + bw > width:
                x, y, row = 0, y + row, 0
            place[i] = (x, y)
            x += bw
            row = max(row, bh)
        height = 64
        while height < y + row:
            height *= 2
        if height <= width:
            return place, width, height
        width *= 2

java = []
for name, parts in MODELS.items():
    place, width, height = unwrap(parts)
    sheet = art.Image.new("RGBA", (width * SCALE, height * SCALE), (0, 0, 0, 0))
    lines = [f"\tprivate static LayerDefinition {name}() {{",
             "\t\tMeshDefinition mesh = new MeshDefinition();",
             "\t\tPartDefinition root = mesh.getRoot();"]
    index = 0
    for pname, pivot, rot, cubes in parts:
        builder = "CubeListBuilder.create()"
        for x, y, z, w, h, d, color, face in cubes:
            u, v = place[index]
            seed = index * 17 + len(name)
            # грани развёртки: положение, размер, какая это сторона и насколько она освещена
            for fx, fy, fw, fh, side, shade in ((d, 0, w, d, "top", 14), (d + w, 0, w, d, "bottom", -30),
                                                (0, d, d, h, "right", -10), (d, d, w, h, "front", 4),
                                                (d + w, d, d, h, "left", -10), (2 * d + w, d, w, h, "back", -6)):
                pw, ph = fw * SCALE, fh * SCALE
                img = material(pw, ph, color, seed + fx + fy, shade)
                if face:
                    img = decorate(face, pw, ph, color, img, side, seed)
                sheet.paste(img, ((u + fx) * SCALE, (v + fy) * SCALE))
            builder += f"\n\t\t\t\t.texOffs({u}, {v}).addBox({x}, {y}, {z}, {w}, {h}, {d})"
            index += 1
        px, py, pz = pivot
        pose = (f"PartPose.offset({px}, {py}, {pz})" if rot == (0, 0, 0)
                else f"PartPose.offsetAndRotation({px}, {py}, {pz}, {rot[0]}F, {rot[1]}F, {rot[2]}F)")
        lines.append(f'\t\troot.addOrReplaceChild("{pname}", {builder},\n\t\t\t\t{pose});')
    lines.append(f"\t\treturn LayerDefinition.create(mesh, {width}, {height});")
    lines.append("\t}")
    java.append("\n".join(lines))
    save(ASSETS / "textures/entity" / f"{name}.png", sheet)

names = {name: [p[0] for p in parts] for name, parts in MODELS.items()}
pathlib.Path("src/client/java/dev/digtothecenter/client/MobShapes.java").write_text(
    """// Сгенерировано tools/mob_models.py — не править руками.
package dev.digtothecenter.client;

import java.util.List;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import dev.digtothecenter.mob.MobKind;

final class MobShapes {
	private MobShapes() {
	}

	static LayerDefinition layer(MobKind kind) {
		return switch (kind) {
""" + "".join(f"\t\t\tcase {n.upper()} -> {n}();\n" for n in MODELS) + """		};
	}

	static List<String> parts(MobKind kind) {
		return switch (kind) {
""" + "".join(f'\t\t\tcase {n.upper()} -> List.of({", ".join(chr(34) + p + chr(34) for p in ps)});\n' for n, ps in names.items()) + """		};
	}

""" + "\n\n".join(java) + "\n}\n", encoding="utf-8")

tr(f"entity.{NS}.crawler", "Пещерный жук", "Cave Crawler")
tr(f"entity.{NS}.miner", "Мёртвый шахтёр", "Dead Miner")
tr(f"entity.{NS}.golem", "Кристальный голем", "Crystal Golem")
tr(f"entity.{NS}.wraith", "Призрак бездны", "Abyss Wraith")
tr(f"entity.{NS}.warden", "Хранитель Ядра", "Core Warden")
tr(f"entity.{NS}.forge_guard", "Страж кузницы", "Forge Guardian")
tr(f"entity.{NS}.shrine_guard", "Страж святилища", "Shrine Guardian")
