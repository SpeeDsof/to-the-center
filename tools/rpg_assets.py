# Находки, пилоны, Ядро и тексты систем развития. Подключается из gen_assets.py.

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
    px = texture("slate", (138, 92, 48), 201)
    frame_px(px, (60, 38, 20), 3)
    rect(px, 3, 12, 29, 15, (60, 38, 20))
    rect(px, 7, 0, 10, 32, (230, 190, 60))
    rect(px, 22, 0, 25, 32, (230, 190, 60))
    rect(px, 13, 10, 19, 19, (250, 215, 80))
    rect(px, 15, 13, 17, 17, (50, 30, 15))
    return px

def tnt_texture():
    px = texture("clay", (170, 40, 35), 202)
    rect(px, 0, 10, 32, 22, (225, 215, 190))
    for x0 in (4, 13, 22):  # буквы на этикетке упрощены до полос
        rect(px, x0, 13, x0 + 6, 15, (60, 30, 25))
        rect(px, x0 + 2, 15, x0 + 4, 20, (60, 30, 25))
    return frame_px(px, (90, 25, 20), 2)

def rune_texture(base, glow, seed):
    px = texture("obsidian", base, seed)
    for y in range(32):
        for x in range(32):
            d = abs(x - 15.5) + abs(y - 15.5)
            if 8 <= d < 10 or d < 3:
                px[y][x] = glow + (255,)
    return frame_px(px, tuple(c // 2 for c in glow), 2)

block("chest", chest_texture())
block("crystal", gems(gems(texture("obsidian", (40, 90, 110), 203), (120, 245, 255), 204), (200, 255, 255), 205))
block("old_tnt", tnt_texture())
block("gas_pocket", gems(texture("dirt", (86, 120, 60), 206), (170, 240, 90), 207))
block("lava_pocket", texture("magma", (70, 25, 20), 208))
block("relic", rune_texture((70, 52, 96), (255, 205, 90), 209))
block("shield_pylon", rune_texture((40, 30, 80), (130, 230, 255), 210))
block("earth_core", rune_texture((200, 90, 20), (255, 250, 190), 211))

for name, r, e in [("chest", "Старый сундук", "Old Chest"), ("crystal", "Кристалл", "Crystal"),
                   ("old_tnt", "Старый динамит", "Old TNT"), ("gas_pocket", "Газовый карман", "Gas Pocket"),
                   ("lava_pocket", "Лавовый карман", "Lava Pocket"), ("relic", "Реликварий", "Reliquary"),
                   ("shield_pylon", "Пилон щита", "Shield Pylon")]:
    tr(f"block.{NS}.{name}", r, e)

SKILLS = {
    "grip": ("Крепкая хватка", "Скорость копания +20%", "Firm Grip", "Mining speed +20%"),
    "spark": ("Искра", "7% шанс взрыва вокруг сломанного блока", "Spark", "7% chance of a blast when mining"),
    "cooldown": ("Хладнокровие", "Перезарядка гаджетов -20%", "Cool Head", "Gadget cooldown -20%"),
    "ore_hunter": ("Рудознатец", "Руда стоит в 1.5 раза дороже", "Ore Hunter", "Ore is worth 1.5x"),
    "blast": ("Взрывник", "Гаджеты захватывают больше породы", "Blaster", "Gadgets reach further"),
    "aftershock": ("Землетрясение", "Каждый 60-й удар рушит всё вокруг", "Aftershock", "Every 60th hit levels the area"),
    "bargain": ("Торгаш", "Доход +15%", "Bargainer", "Income +15%"),
    "pockets": ("Глубокие карманы", "Рюкзак +40%", "Deep Pockets", "Backpack +40%"),
    "combo_master": ("Ритм", "Комбо держится вдвое дольше", "Rhythm", "Combo lasts twice as long"),
    "auto_sell": ("Скупщик на проводе", "Полный рюкзак продаётся сам за 80%", "Remote Buyer", "Full bag sells itself for 80%"),
    "lucky_wheel": ("Подкрученное колесо", "Проигрыш на колесе возвращает 35%", "Rigged Wheel", "Lost bets refund 35%"),
    "tycoon": ("Магнат", "Весь доход ещё x1.35", "Tycoon", "All income x1.35"),
    "light_feet": ("Лёгкие ноги", "Скорость бега +15%", "Light Feet", "Move speed +15%"),
    "sense": ("Чутьё", "Сундуки и кристаллы богаче в 1.5 раза", "Loot Sense", "Chests and crystals give 1.5x"),
    "heatproof": ("Жаростойкость", "Защита от жары +2", "Heatproof", "Heat shield +2"),
    "archaeologist": ("Археолог", "Артефакты в сундуках вдвое чаще", "Archaeologist", "Chest artifacts twice as often"),
    "ironskin": ("Железная шкура", "Урон от ловушек и Ядра -35%", "Ironskin", "Hazard and boss damage -35%"),
    "core_breaker": ("Губитель ядра", "Урон по Ядру +60%", "Core Breaker", "Damage to the Core +60%"),
}
for key, (r, rd, e, ed) in SKILLS.items():
    tr(f"skill.{NS}.{key}", r, e)
    tr(f"skill.{NS}.{key}.desc", rd, ed)

ARTIFACTS = {
    "fossil": ("Окаменелость", "Доход +5%", "Fossil", "Income +5%"),
    "old_lantern": ("Старый фонарь", "Скорость бега +8%", "Old Lantern", "Move speed +8%"),
    "rusty_gear": ("Ржавая шестерня", "Скорость копания +8%", "Rusty Gear", "Mining speed +8%"),
    "lucky_coin": ("Счастливая монета", "Шанс x5 за блок +2%", "Lucky Coin", "x5 block chance +2%"),
    "leather_sack": ("Мешок старателя", "Рюкзак +15%", "Prospector's Sack", "Backpack +15%"),
    "miner_helmet": ("Каска проходчика", "Урон -10%", "Miner's Helmet", "Damage -10%"),
    "amber": ("Янтарь", "Доход +12%", "Amber", "Income +12%"),
    "clockwork": ("Заводной механизм", "Перезарядка -10%", "Clockwork", "Cooldown -10%"),
    "dragon_scale": ("Чешуя дракона", "Защита от жары +1", "Dragon Scale", "Heat shield +1"),
    "meteorite": ("Осколок метеорита", "Скорость копания +20%", "Meteorite Shard", "Mining speed +20%"),
    "golden_idol": ("Золотой идол", "Доход +25%", "Golden Idol", "Income +25%"),
    "earth_heart": ("Сердце Земли", "Доход +50%. Падает только с Ядра", "Heart of the Earth", "Income +50%. Core only"),
}
for key, (r, rd, e, ed) in ARTIFACTS.items():
    tr(f"artifact.{NS}.{key}", r, e)
    tr(f"artifact.{NS}.{key}.desc", rd, ed)

EVENTS = {
    "rush": ("Золотая лихорадка", "30 секунд добыча стоит вдвое", "Gold Rush", "Double value for 30 seconds"),
    "vein": ("Кристальная жила", "Под вами проросли кристаллы", "Crystal Vein", "Crystals grew beneath you"),
    "cave_in": ("Обвал!", "Выбегайте из огненного круга", "Cave-in!", "Get out of the fire circle"),
    "relic": ("Древняя находка", "Где-то под вами реликварий", "Ancient Find", "A reliquary lies below"),
    "rescued": ("Вас вытащили", "Половина рюкзака потеряна", "Rescued", "Half your backpack is lost"),
    "boss_start": ("Ядро пробудилось", "Сломайте четыре пилона щита", "The Core Awakens", "Break the four shield pylons"),
    "boss_open": ("Щит пал!", "Бейте по Ядру", "Shield Down!", "Hit the Core"),
    "boss_shield": ("Щит восстановлен", "Снова ломайте пилоны", "Shield Restored", "Break the pylons again"),
}
for key, (r, rd, e, ed) in EVENTS.items():
    tr(f"event.{NS}.{key}", r, e)
    tr(f"event.{NS}.{key}.desc", rd, ed)

for key, r, e in [
    ("toast.digtothecenter.contract", "Задание выполнено!", "Contract complete!"),
    ("toast.digtothecenter.contract_reward", "+%s $ и очко навыка", "+$%s and a skill point"),
    ("toast.digtothecenter.artifact", "Артефакт (%s)", "Artifact (%s)"),
    ("toast.digtothecenter.duplicate", "Повтор: продано за %s $", "Duplicate: sold for $%s"),
    ("toast.digtothecenter.money", "+%s $", "+$%s"),
    ("toast.digtothecenter.level", "Уровень %s!", "Level %s!"),
    ("toast.digtothecenter.skill_point", "+1 очко навыка (J)", "+1 skill point (J)"),
    ("rarity.digtothecenter.common", "обычный", "common"),
    ("rarity.digtothecenter.rare", "редкий", "rare"),
    ("rarity.digtothecenter.epic", "эпический", "epic"),
    ("rarity.digtothecenter.legendary", "легендарный", "legendary"),
    ("rarity.digtothecenter.mythic", "мифический", "mythic"),
    ("journal.digtothecenter.title", "Журнал старателя", "Miner's Journal"),
    ("journal.digtothecenter.tab.skills", "Навыки", "Skills"),
    ("journal.digtothecenter.tab.contracts", "Задания", "Contracts"),
    ("journal.digtothecenter.tab.artifacts", "Артефакты", "Artifacts"),
    ("journal.digtothecenter.tab.rebirth", "Перерождение", "Rebirth"),
    ("journal.digtothecenter.points", "Очки: %s", "Points: %s"),
    ("journal.digtothecenter.respec", "Сбросить", "Reset"),
    ("journal.digtothecenter.branch0", "Горняк", "Miner"),
    ("journal.digtothecenter.branch1", "Торговец", "Trader"),
    ("journal.digtothecenter.branch2", "Исследователь", "Explorer"),
    ("journal.digtothecenter.skill_hint", "Очки дают уровни и задания. Сброс бесплатный, в лагере.", "Points come from levels and contracts. Free reset at camp."),
    ("journal.digtothecenter.skill_title", "%s — очков: %s", "%s — cost: %s"),
    ("journal.digtothecenter.contracts_done", "Выполнено заданий: %s", "Contracts completed: %s"),
    ("journal.digtothecenter.collected", "Собрано %s из %s. Ищите сундуки и реликварии.", "Collected %s of %s. Look for chests and reliquaries."),
    ("journal.digtothecenter.artifact_title", "%s (%s)", "%s (%s)"),
    ("journal.digtothecenter.unknown", "??? (%s)", "??? (%s)"),
    ("journal.digtothecenter.prestige", "Перерождений: %s", "Rebirths: %s"),
    ("journal.digtothecenter.rebirth_line0", "Начните шахту заново и станьте сильнее", "Start the shaft over, stronger"),
    ("journal.digtothecenter.rebirth_line1", "Каждое перерождение: доход +50% навсегда", "Each rebirth: income +50% forever"),
    ("journal.digtothecenter.rebirth_line2", "Сгорают деньги, инструменты и улучшения лавки", "Money, tools and shop upgrades are lost"),
    ("journal.digtothecenter.rebirth_line3", "Остаются уровень, навыки и артефакты", "Level, skills and artifacts stay"),
    ("journal.digtothecenter.rebirth_line4", "Ядро становится крепче. Действует на всю команду.", "The Core gets tougher. Affects the whole team."),
    ("journal.digtothecenter.rebirth", "Переродиться", "Rebirth"),
    ("journal.digtothecenter.need_core", "Сначала победите Ядро", "Defeat the Core first"),
    ("contract.digtothecenter.blocks", "Добыть блоков: %s", "Mine blocks: %s"),
    ("contract.digtothecenter.ores", "Добыть руды: %s", "Mine ore: %s"),
    ("contract.digtothecenter.finds", "Найти сокровищ: %s", "Find treasures: %s"),
    ("contract.digtothecenter.sell", "Заработать продажей: %s $", "Earn by selling: $%s"),
    ("contract.digtothecenter.combo", "Набрать комбо: %s", "Reach combo: %s"),
    ("hud.digtothecenter.heat", "Жара", "Heat"),
    ("hud.digtothecenter.journal", "J — журнал (очков: %s)", "J — journal (points: %s)"),
    ("upgrade.digtothecenter.suit", "Термокостюм", "Heat Suit"),
    ("upgrade.digtothecenter.suit.desc", "Защита от жары: %s", "Heat shield: %s"),
    ("key.digtothecenter.journal", "Открыть журнал старателя", "Open miner's journal"),
    ("boss.digtothecenter.shield", "Ядро Земли — фаза %s (под щитом)", "Earth Core — phase %s (shielded)"),
    ("boss.digtothecenter.open", "Ядро Земли — фаза %s", "Earth Core — phase %s"),
    ("message.digtothecenter.shielded", "Щит! Сначала пилоны по углам", "Shielded! Break the corner pylons"),
    ("message.digtothecenter.gas", "Газ! Отравление", "Gas! You're poisoned"),
    ("message.digtothecenter.lava", "Лавовый карман!", "Lava pocket!"),
    ("message.digtothecenter.overheat", "Перегрев! Поднимайтесь или купите термокостюм", "Overheating! Go up or buy a heat suit"),
    ("message.digtothecenter.autosold", "Автопродажа: +%s $", "Auto-sold: +$%s"),
    ("message.digtothecenter.reborn", "Мир переродился! Эпоха %s", "The world is reborn! Era %s"),
]:
    tr(key, r, e)
