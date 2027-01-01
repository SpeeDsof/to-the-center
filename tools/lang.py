# Все тексты интерфейса и игры. Подключается из gen_assets.py.

GEAR = {
    "power": ("Мощность", "Скорость копания: %s", "Power", "Mining speed: %s"),
    "backpack": ("Рюкзак", "Вмещает руды: %s", "Backpack", "Ore capacity: %s"),
    "greed": ("Жадность", "Монеты: %s", "Greed", "Coins: %s"),
    "boots": ("Сапоги", "Бег: %s", "Boots", "Move speed: %s"),
    "armor": ("Броня", "Урон по вам: %s", "Armor", "Damage taken: %s"),
    "suit": ("Термокостюм", "Защита от жары: %s", "Heat Suit", "Heat shield: %s"),
}
for key, (r, rd, e, ed) in GEAR.items():
    tr(f"gear.{NS}.{key}", r, e)
    tr(f"gear.{NS}.{key}.desc", rd, ed)

ABILITIES = {
    "dynamite": ("Динамит", "Бросок: взрыв там, куда смотрите", "Dynamite", "Throw: blast where you look"),
    "laser": ("Лазер", "Прожигает тоннель вдоль взгляда", "Laser", "Burns a tunnel where you look"),
    "black_hole": ("Чёрная дыра", "Засасывает огромный кусок породы", "Black Hole", "Swallows a huge chunk of rock"),
}
for key, (r, rd, e, ed) in ABILITIES.items():
    tr(f"ability.{NS}.{key}", r, e)
    tr(f"ability.{NS}.{key}.desc", rd, ed)

RELICS = {
    "drill_heart": ("Сердце бура", "Скорость копания +35%", "Drill Heart", "Mining speed +35%"),
    "satchel": ("Бездонная сума", "Рюкзак +60%", "Bottomless Satchel", "Backpack +60%"),
    "merchant": ("Купеческая печать", "Все доходы +30%", "Merchant's Seal", "All income +30%"),
    "double_ore": ("Двойная жила", "25% шанс получить две руды", "Double Vein", "25% chance of double ore"),
    "vein_miner": ("Нить жилы", "Удар по руде выбирает всю жилу", "Vein Thread", "Hitting ore takes the whole vein"),
    "bomber": ("Искра подрывника", "8% шанс взрыва при ударе", "Bomber's Spark", "8% chance a hit explodes"),
    "haste": ("Часы мастера", "Перезарядка способностей -30%", "Master's Clock", "Ability cooldown -30%"),
    "big_boom": ("Большой бабах", "Динамит, лазер и дыра шире", "Big Boom", "Wider dynamite, laser and hole"),
    "courier": ("Ручной курьер", "Рюкзак сам уезжает на склад", "Courier", "Full bag ships itself to storage"),
    "salamander": ("Кожа саламандры", "Не страшны жара и лава", "Salamander Skin", "Immune to heat and lava"),
    "vitality": ("Живучесть", "+5 сердец", "Vitality", "+5 hearts"),
    "warrior": ("Клинок стража", "Урон по врагам вдвое", "Warden Blade", "Double damage to mobs"),
    "sprinter": ("Заячья лапка", "Бег +25%", "Rabbit's Foot", "Move speed +25%"),
    "midas": ("Касание Мидаса", "Каждый 40-й блок породы даёт x50", "Midas Touch", "Every 40th rock pays x50"),
    "regen": ("Слеза гаста", "Здоровье восстанавливается", "Ghast Tear", "Health regenerates"),
    "slayer": ("Звезда убийцы", "Урон по Ядру +50%", "Core Slayer", "Damage to the Core +50%"),
    "treasure": ("Карта сокровищ", "Ящики припасов вдвое богаче", "Treasure Map", "Supply crates are twice as rich"),
    "frenzy": ("Азарт", "Комбо растёт до x4 вместо x2", "Frenzy", "Combo goes up to x4 instead of x2"),
}
for key, (r, rd, e, ed) in RELICS.items():
    tr(f"relic.{NS}.{key}", r, e)
    tr(f"relic.{NS}.{key}.desc", rd, ed)

EVENTS = {
    "rush": ("Золотая лихорадка", "30 секунд порода даёт вдвое", "Gold Rush", "Double coins for 30 seconds"),
    "reliquary": ("Реликварий!", "Выберите реликвию (R)", "Reliquary!", "Pick a relic (R)"),
    "trial": ("Испытание печати", "Переживите все волны", "Seal Trial", "Survive every wave"),
    "seal_open": ("Печать открыта!", "Путь вниз свободен. Выберите реликвию", "Seal Broken!", "The way down is open. Pick a relic"),
    "core_open": ("Последняя печать пала!", "Внизу ждёт Ядро", "The Last Seal Falls!", "The Core awaits below"),
    "rescued": ("Вас вытащили", "Половина рюкзака потеряна", "Rescued", "Half your backpack is lost"),
    "boss_start": ("Ядро пробудилось", "Сломайте четыре пилона щита", "The Core Awakens", "Break the four shield pylons"),
    "boss_open": ("Щит пал!", "Бейте по Ядру", "Shield Down!", "Hit the Core"),
    "boss_shield": ("Щит восстановлен", "Снова ломайте пилоны", "Shield Restored", "Break the pylons again"),
}
for key, (r, rd, e, ed) in EVENTS.items():
    tr(f"event.{NS}.{key}", r, e)
    tr(f"event.{NS}.{key}.desc", rd, ed)

for key, r, e in [
    ("itemGroup.digtothecenter", "Dig To The Center", "Dig To The Center"),
    ("entity.digtothecenter.shopkeeper", "§6§lКузница Гоши §7— склад и прокачка", "§6§lGus's Forge §7— storage & upgrades"),
    ("hud.digtothecenter.surface", "Лагерь", "Camp"),
    ("hud.digtothecenter.bag", "Рюкзак: %s/%s", "Bag: %s/%s"),
    ("hud.digtothecenter.heat", "Жара", "Heat"),
    ("hud.digtothecenter.combo", "Комбо %s", "Combo %s"),
    ("hud.digtothecenter.rush", "ЗОЛОТАЯ ЛИХОРАДКА x2 — %s с", "GOLD RUSH x2 — %ss"),
    ("hud.digtothecenter.relic_waiting", "R — выбрать реликвию (%s)", "R — pick a relic (%s)"),
    ("hud.digtothecenter.goal.shards", "Осколки печати: %s/3", "Seal shards: %s/3"),
    ("hud.digtothecenter.goal.altar", "К алтарю под забоем!", "To the altar below!"),
    ("hud.digtothecenter.goal.core", "Уничтожьте Ядро!", "Destroy the Core!"),
    ("hud.digtothecenter.goal.done", "Ядро повержено!", "The Core is defeated!"),
    ("hud.digtothecenter.radar", "%s м%s", "%s m%s"),
    ("shop.digtothecenter.title", "Кузница Гоши", "Gus's Forge"),
    ("shop.digtothecenter.tab.stock", "Склад", "Storage"),
    ("shop.digtothecenter.tab.tool", "Инструмент", "Tool"),
    ("shop.digtothecenter.tab.gear", "Прокачка", "Gear"),
    ("shop.digtothecenter.tab.abilities", "Способности", "Abilities"),
    ("shop.digtothecenter.tab.lift", "Лифт", "Lift"),
    ("shop.digtothecenter.stock", "%s: %s", "%s: %s"),
    ("shop.digtothecenter.each", "по %s $", "$%s each"),
    ("shop.digtothecenter.kept", "%s, алтарю %s/%s", "%s, altar %s/%s"),
    ("shop.digtothecenter.sell_all", "Продать лишнее: %s $", "Sell spare: $%s"),
    ("shop.digtothecenter.price", "%s + %s %s/%s", "%s + %s %s/%s"),
    ("shop.digtothecenter.effect_price", "%s  |  %s", "%s  |  %s"),
    ("shop.digtothecenter.buy", "Выковать", "Forge"),
    ("shop.digtothecenter.need", "Не хватает", "Not enough"),
    ("shop.digtothecenter.upgrade_name", "%s  %s/%s", "%s  %s/%s"),
    ("shop.digtothecenter.ability_name", "%s  %s/%s   [%s]", "%s  %s/%s   [%s]"),
    ("shop.digtothecenter.ores", "Руды: %s, %s", "Ores: %s, %s"),
    ("shop.digtothecenter.sealed", "запечатано", "sealed"),
    ("shop.digtothecenter.sold", "Продано!", "Sold!"),
    ("shop.digtothecenter.bought", "Готово!", "Done!"),
    ("shop.digtothecenter.cannot", "Не хватает монет или руды", "Not enough coins or ore"),
    ("shop.digtothecenter.small_bet", "Ставка должна быть не меньше %s $", "Minimum bet is $%s"),
    ("relic.digtothecenter.title", "ВЫБЕРИТЕ РЕЛИКВИЮ", "CHOOSE A RELIC"),
    ("relic.digtothecenter.hint", "Она останется с вами до конца. Esc — решить позже", "It stays with you to the end. Esc to decide later"),
    ("wheel.digtothecenter.title", "Колесо фортуны", "Wheel of Fortune"),
    ("wheel.digtothecenter.history", "Было", "Last"),
    ("wheel.digtothecenter.chances", "Шансы", "Odds"),
    ("wheel.digtothecenter.spinning", "Крутится...", "Spinning..."),
    ("wheel.digtothecenter.win", "Выигрыш x%s: %s $!", "You won x%s: $%s!"),
    ("wheel.digtothecenter.lose", "Ставка %s $ сгорела", "You lost $%s"),
    ("toast.digtothecenter.chest", "+%s $ и %s: %s", "+$%s and %s %s"),
    ("toast.digtothecenter.shard", "Осколок печати %s/%s", "Seal shard %s/%s"),
    ("toast.digtothecenter.go_altar", "Все! Принесите руду к алтарю внизу", "All found! Bring ore to the altar below"),
    ("toast.digtothecenter.more_shards", "Следуйте за стрелкой слева", "Follow the arrow on the left"),
    ("boss.digtothecenter.trial", "Печать %s", "Seal %s"),
    ("boss.digtothecenter.wave", "Печать %s — волна %s/%s", "Seal %s — wave %s/%s"),
    ("boss.digtothecenter.shield", "Ядро Земли — фаза %s (под щитом)", "Earth Core — phase %s (shielded)"),
    ("boss.digtothecenter.open", "Ядро Земли — фаза %s", "Earth Core — phase %s"),
    ("message.digtothecenter.need_shards", "Алтарь молчит: не хватает осколков (%s)", "The altar is silent: %s shards missing"),
    ("message.digtothecenter.need_offering", "Алтарю мало руды: %s/%s %s, %s/%s %s", "The altar wants more: %s/%s %s, %s/%s %s"),
    ("message.digtothecenter.deposited", "Руда отправлена на склад: %s", "Ore moved to storage: %s"),
    ("message.digtothecenter.shielded", "Щит! Сначала пилоны по углам", "Shielded! Break the corner pylons"),
    ("message.digtothecenter.loose_rock", "Порода трещит! Отойдите", "The rock is cracking! Step back"),
    ("message.digtothecenter.unstable", "Кристалл сейчас взорвётся!", "The crystal is about to blow!"),
    ("message.digtothecenter.gas", "Газ! Отравление", "Gas! You're poisoned"),
    ("message.digtothecenter.void", "Пустота тянет вас вверх", "The void pulls you up"),
    ("message.digtothecenter.lava", "Лавовый карман!", "Lava pocket!"),
    ("message.digtothecenter.overheat", "Перегрев! Поднимитесь или выкуйте термокостюм", "Overheating! Go up or forge a heat suit"),
    ("message.digtothecenter.no_mine", "Измерение шахты не найдено. Перезайдите в мир.", "Mine dimension not found. Rejoin the world."),
    ("message.digtothecenter.no_return", "Точка возврата не сохранена", "No return point saved"),
    ("message.digtothecenter.inventory_full", "Освободите слот для инструмента", "Free a slot for your tool"),
    ("message.digtothecenter.too_far", "Это делается в лагере (U)", "Do this at the camp (U)"),
    ("message.digtothecenter.bag_full", "Рюкзак полон! U — в лагерь", "Bag full! Press U for camp"),
    ("message.digtothecenter.victory", "%s уничтожил Ядро Земли! Шахта пройдена!", "%s destroyed the Earth Core! The mine is complete!"),
    ("victory.digtothecenter.title", "ВЫ ДОСТИГЛИ ЦЕНТРА ЗЕМЛИ!", "YOU REACHED THE CENTER OF THE EARTH!"),
    ("victory.digtothecenter.time", "Время прохождения: %s", "Completion time: %s"),
    ("victory.digtothecenter.earned", "Заработано: %s $", "Earned: $%s"),
    ("victory.digtothecenter.blocks", "Добыто блоков: %s", "Blocks mined: %s"),
    ("victory.digtothecenter.relics", "Собрано реликвий: %s", "Relics collected: %s"),
    ("victory.digtothecenter.thanks", "Спасибо за игру!", "Thanks for playing!"),
    ("victory.digtothecenter.continue", "Продолжить", "Continue"),
    ("command.digtothecenter.reset", "Новое прохождение начато", "A new run has started"),
    ("key.digtothecenter.dynamite", "Динамит", "Dynamite"),
    ("key.digtothecenter.laser", "Лазер", "Laser"),
    ("key.digtothecenter.black_hole", "Чёрная дыра", "Black hole"),
    ("key.digtothecenter.surface", "Подняться в лагерь", "Go to camp"),
    ("key.digtothecenter.face", "Вернуться в забой", "Return to the dig face"),
    ("key.digtothecenter.relic", "Выбрать реликвию", "Pick a relic"),
    ("key.digtothecenter.toggle_hud", "Показать/скрыть панель", "Show/hide panel"),
    ("key.category.digtothecenter.main", "Dig To The Center", "Dig To The Center"),
]:
    tr(key, r, e)
