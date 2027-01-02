package dev.digtothecenter.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Неизменяемые данные одного игрока. bag — рюкзак (ограничен), stash — склад в лагере.
 * picks — сколько реликвий ждут выбора, offer — три предложенные сейчас.
 */
public record PlayerData(long money, long earned, long blocks, int tool, List<Integer> gear, List<Integer> abilities,
		List<Integer> bag, List<Integer> stash, long relics, int picks, List<Integer> offer, int run) {
	public static final PlayerData NEW = new PlayerData(0, 0, 0, 0, List.of(), List.of(), List.of(), List.of(), 0, 0,
			List.of(), 0);

	public PlayerData {
		money = Math.max(0, money);
		tool = Math.clamp(tool, 0, Tool.values().length - 1);
		gear = List.copyOf(gear);
		abilities = List.copyOf(abilities);
		bag = List.copyOf(bag);
		stash = List.copyOf(stash);
		offer = List.copyOf(offer);
	}

	private static int get(List<Integer> list, int i) {
		return i < list.size() ? list.get(i) : 0;
	}

	private static List<Integer> set(List<Integer> list, int i, int value) {
		List<Integer> copy = new ArrayList<>(list);
		while (copy.size() <= i) {
			copy.add(0);
		}
		copy.set(i, value);
		return copy;
	}

	public int gear(Gear g) {
		return get(gear, g.ordinal());
	}

	public int ability(Ability a) {
		return get(abilities, a.ordinal());
	}

	public int bag(Ore ore) {
		return get(bag, ore.ordinal());
	}

	public int stash(Ore ore) {
		return get(stash, ore.ordinal());
	}

	/** Всего этой руды: кузница берёт и из склада, и из рюкзака. */
	public int total(Ore ore) {
		return bag(ore) + stash(ore);
	}

	public boolean has(Relic relic) {
		return (relics & relic.bit()) != 0;
	}

	private double bonus(Relic relic, double amount) {
		return has(relic) ? amount : 0;
	}

	// ---- бонусы ----

	public int bagSize() {
		return bag.stream().mapToInt(Integer::intValue).sum();
	}

	public int capacity() {
		int l = gear(Gear.BACKPACK);
		return (int) Math.round((60 + 40 * l + 8 * l * l) * (1 + bonus(Relic.SATCHEL, 0.6)));
	}

	public double sellFactor() {
		return (1 + 0.2 * gear(Gear.GREED)) * (1 + bonus(Relic.MERCHANT, 0.3));
	}

	/** Прибавка к скорости копания: 0.3 означает +30%. */
	public double powerBonus() {
		return 0.22 * gear(Gear.POWER) + bonus(Relic.DRILL_HEART, 0.35);
	}

	public double speedBonus() {
		return 0.12 * gear(Gear.BOOTS) + bonus(Relic.SPRINTER, 0.25);
	}

	public double damageFactor() {
		return 1 - 0.11 * gear(Gear.ARMOR);
	}

	/** Урон полным замахом по врагам. */
	public double attackDamage() {
		return (6 + 3.5 * tool + 3 * gear(Gear.BLADE)) * (has(Relic.WARRIOR) ? 1.6 : 1);
	}

	/** Добавочные очки здоровья (2 = сердце). */
	public int bonusHealth() {
		return 4 * gear(Gear.HEALTH) + (has(Relic.VITALITY) ? 10 : 0);
	}

	/** Шанс получить из блока руды двойную добычу. */
	public double luck() {
		return 0.09 * gear(Gear.FORTUNE) + bonus(Relic.DOUBLE_ORE, 0.25);
	}

	public double cooldownFactor() {
		return (1 - 0.08 * gear(Gear.CATALYST)) * (1 - bonus(Relic.HASTE, 0.3));
	}

	/** Множитель урона способностей. */
	public double abilityPower() {
		return 1 + 0.15 * gear(Gear.CATALYST);
	}

	public int heatShield() {
		return gear(Gear.SUIT) + (has(Relic.SALAMANDER) ? 4 : 0);
	}

	// ---- изменения ----

	/** Кладёт руду в рюкзак; что не влезло — пропадает. */
	public PlayerData collect(Ore ore, int count) {
		int fits = Math.min(count, Math.max(0, capacity() - bagSize()));
		if (fits <= 0) {
			return this;
		}
		Edit e = edit();
		e.bag = set(bag, ore.ordinal(), bag(ore) + fits);
		return e.build();
	}

	/** Прямо на склад, мимо рюкзака. */
	public PlayerData stock(Ore ore, int count) {
		Edit e = edit();
		e.stash = set(stash, ore.ordinal(), stash(ore) + count);
		return e.build();
	}

	/** Рюкзак переносится на склад. */
	public PlayerData deposit() {
		if (bagSize() == 0) {
			return this;
		}
		List<Integer> store = stash;
		for (Ore ore : Ore.values()) {
			if (bag(ore) > 0) {
				store = set(store, ore.ordinal(), get(store, ore.ordinal()) + bag(ore));
			}
		}
		Edit e = edit();
		e.stash = store;
		e.bag = List.of();
		return e.build();
	}

	/** Теряется половина рюкзака (смерть). */
	public PlayerData loseHalfBag() {
		List<Integer> half = new ArrayList<>(bag);
		half.replaceAll(v -> v / 2);
		Edit e = edit();
		e.bag = half;
		return e.build();
	}

	/** Списывает руду сначала из рюкзака, потом со склада. Проверка наличия — снаружи. */
	public PlayerData spend(Ore ore, int count) {
		int fromBag = Math.min(count, bag(ore));
		Edit e = edit();
		e.bag = set(bag, ore.ordinal(), bag(ore) - fromBag);
		e.stash = set(stash, ore.ordinal(), Math.max(0, stash(ore) - (count - fromBag)));
		return e.build();
	}

	public PlayerData mined(long count) {
		Edit e = edit();
		e.blocks += count;
		return e.build();
	}

	public PlayerData addEarned(long amount) {
		Edit e = edit();
		e.earned += amount;
		return e.build();
	}

	public PlayerData withMoney(long value) {
		Edit e = edit();
		e.money = value;
		return e.build();
	}

	public PlayerData withTool(int value) {
		Edit e = edit();
		e.tool = value;
		return e.build();
	}

	public PlayerData levelUp(Gear g) {
		Edit e = edit();
		e.gear = set(gear, g.ordinal(), gear(g) + 1);
		return e.build();
	}

	/** Инструмент и способности по захваченным местам команды. */
	public PlayerData withSites(int mask) {
		List<Integer> levels = new ArrayList<>();
		for (Ability a : Ability.values()) {
			levels.add(Site.level(a, mask));
		}
		if (mask == 0) {
			levels = List.of();
		}
		Edit e = edit();
		e.tool = Site.tool(mask);
		e.abilities = List.copyOf(levels);
		return e.build();
	}

	public PlayerData addPick(java.util.Random random) {
		Edit e = edit();
		e.picks = picks + 1;
		if (offer.isEmpty()) {
			e.offer = Relic.offer(relics, random);
			if (e.offer.isEmpty()) {
				e.picks = 0;
			}
		}
		return e.build();
	}

	/** Выбор одной из предложенных; index — номер карточки. */
	public PlayerData pick(int index, java.util.Random random) {
		if (picks <= 0 || index < 0 || index >= offer.size()) {
			return this;
		}
		Edit e = edit();
		e.relics = relics | 1L << offer.get(index);
		e.picks = picks - 1;
		e.offer = e.picks > 0 ? Relic.offer(e.relics, random) : List.of();
		if (e.offer.isEmpty()) {
			e.picks = 0;
		}
		return e.build();
	}

	private Edit edit() {
		return new Edit(this);
	}

	private static final class Edit {
		long money, earned, blocks, relics;
		int tool, picks, run;
		List<Integer> gear, abilities, bag, stash, offer;

		Edit(PlayerData d) {
			money = d.money;
			earned = d.earned;
			blocks = d.blocks;
			relics = d.relics;
			tool = d.tool;
			picks = d.picks;
			run = d.run;
			gear = d.gear;
			abilities = d.abilities;
			bag = d.bag;
			stash = d.stash;
			offer = d.offer;
		}

		PlayerData build() {
			return new PlayerData(money, earned, blocks, tool, gear, abilities, bag, stash, relics, picks, offer, run);
		}
	}

	/** Чистый лист для нового прохождения. */
	public static PlayerData fresh(int run) {
		return new PlayerData(0, 0, 0, 0, List.of(), List.of(), List.of(), List.of(), 0, 0, List.of(), run);
	}
}
