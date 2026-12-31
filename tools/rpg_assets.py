# Особые блоки: находки, ловушки, алтарь, пилоны, Ядро. Подключается из gen_assets.py.

def frame_px(px, color, width=2):
    for y in range(32):
        for x in range(32):
            if x < width or y < width or x >= 32 - width or y >= 32 - width:
                px[y][x] = color + (255,)
    return px

def rect(px, x0, y0, x1, y1, color):
    for y in range(y0, y1):
        for x in range(x0, x1):
            px[y][x] = color + (255,)

def chest_texture():
    px = texture("old_mine", (138, 92, 48), 201)
    frame_px(px, (60, 38, 20), 3)
    rect(px, 3, 12, 29, 15, (60, 38, 20))
    rect(px, 7, 0, 10, 32, (230, 190, 60))
    rect(px, 22, 0, 25, 32, (230, 190, 60))
    rect(px, 13, 10, 19, 19, (250, 215, 80))
    rect(px, 15, 13, 17, 17, (50, 30, 15))
    return px

def tnt_texture():
    px = texture("quarry", (170, 40, 35), 202)
    rect(px, 0, 10, 32, 22, (225, 215, 190))
    for x0 in (4, 13, 22):  # буквы на этикетке упрощены до полос
        rect(px, x0, 13, x0 + 6, 15, (60, 30, 25))
        rect(px, x0 + 2, 15, x0 + 4, 20, (60, 30, 25))
    return frame_px(px, (90, 25, 20), 2)

def rune_texture(base, glow, seed):
    px = texture("abyss", base, seed)
    for y in range(32):
        for x in range(32):
            d = abs(x - 15.5) + abs(y - 15.5)
            if 8 <= d < 10 or d < 3:
                px[y][x] = glow + (255,)
    return frame_px(px, tuple(c // 2 for c in glow), 2)

def shard_texture():
    px = gems(texture("crystal", (30, 60, 90), 212), (90, 235, 245), 213)
    return frame_px(px, (170, 255, 255), 1)

block("supply_chest", chest_texture())
block("seal_shard", shard_texture())
block("glow_crystal", gems(gems(texture("crystal", (90, 140, 170), 203), (190, 250, 255), 204), (255, 255, 255), 205))
block("old_tnt", tnt_texture())
block("loose_rock", spots(texture("quarry", (108, 104, 100), 214), (60, 56, 52), 14, 215))
block("unstable_crystal", gems(texture("crystal", (70, 50, 90), 216), (255, 120, 220), 217))
block("gas", gems(texture("old_mine", (86, 120, 60), 206), (170, 240, 90), 207))
block("void_pocket", rune_texture((14, 8, 26), (190, 110, 255), 218))
block("lava_pocket", texture("mantle", (70, 25, 20), 208))
block("reliquary", rune_texture((70, 52, 96), (255, 205, 90), 209))
block("seal_altar", rune_texture((36, 44, 66), (90, 230, 255), 219))
block("shield_pylon", rune_texture((40, 30, 80), (130, 230, 255), 210))
block("earth_core", rune_texture((200, 90, 20), (255, 250, 190), 211))

for name, r, e in [("supply_chest", "Ящик припасов", "Supply Crate"), ("seal_shard", "Осколок печати", "Seal Shard"),
                   ("glow_crystal", "Светящийся кристалл", "Glow Crystal"), ("old_tnt", "Старый динамит", "Old TNT"),
                   ("loose_rock", "Шаткая порода", "Loose Rock"), ("unstable_crystal", "Нестабильный кристалл", "Unstable Crystal"),
                   ("gas", "Газовый карман", "Gas Pocket"), ("void_pocket", "Пустотный разлом", "Void Rift"),
                   ("lava_pocket", "Лавовый карман", "Lava Pocket"), ("reliquary", "Реликварий", "Reliquary"),
                   ("seal_altar", "Алтарь печати", "Seal Altar"), ("shield_pylon", "Пилон щита", "Shield Pylon")]:
    tr(f"block.{NS}.{name}", r, e)
