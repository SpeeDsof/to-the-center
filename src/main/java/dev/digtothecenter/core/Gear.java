package dev.digtothecenter.core;

/** Прокачка снаряжения: каждый уровень стоит монет и руды всё более глубоких зон. */
public enum Gear {
	POWER("power", 8, 90, 2.1), BACKPACK("backpack", 6, 80, 2.6), GREED("greed", 5, 300, 3.0),
	BOOTS("boots", 3, 250, 6.0), ARMOR("armor", 4, 300, 4.5), SUIT("suit", 3, 4_000, 3.0);

	public final String id;
	public final int maxLevel;
	private final long base;
	private final double growth;

	Gear(String id, int maxLevel, long base, double growth) {
		this.id = id;
		this.maxLevel = maxLevel;
		this.base = base;
		this.growth = growth;
	}

	/** Из какой руды куётся уровень с данным номером (с нуля). */
	private Ore ore(int level) {
		Ore[] path = switch (this) {
			case POWER -> new Ore[] {Ore.COAL, Ore.COPPER, Ore.IRON, Ore.SILVER, Ore.QUARTZ, Ore.GOLD, Ore.RUBY, Ore.DIAMOND};
			case BACKPACK -> new Ore[] {Ore.COAL, Ore.IRON, Ore.QUARTZ, Ore.GOLD, Ore.RUBY, Ore.DIAMOND};
			case GREED -> new Ore[] {Ore.COPPER, Ore.SILVER, Ore.SAPPHIRE, Ore.EMERALD, Ore.VOIDSTONE};
			case BOOTS -> new Ore[] {Ore.COPPER, Ore.QUARTZ, Ore.VOIDSTONE};
			case ARMOR -> new Ore[] {Ore.IRON, Ore.SAPPHIRE, Ore.EMERALD, Ore.VOIDSTONE};
			case SUIT -> new Ore[] {Ore.EMERALD, Ore.RUBY, Ore.VOIDSTONE};
		};
		return path[Math.min(level, path.length - 1)];
	}

	public Cost cost(int level) {
		if (level >= maxLevel) {
			return null;
		}
		return new Cost(Math.round(base * Math.pow(growth, level)), ore(level), 10 + 3 * level);
	}
}
