package dev.digtothecenter.core;

/**
 * Прокачка в лавке. Каждая ветка даёт заметный эффект с уровнем, а на вехах — новое умение.
 * Стоит монет и руды всё более глубоких зон.
 */
public enum Gear {
	POWER("power", 8, 120, 1.9), BLADE("blade", 6, 150, 2.4), HEALTH("health", 5, 200, 2.9),
	BACKPACK("backpack", 6, 80, 2.6), FORTUNE("fortune", 5, 250, 3.1), GREED("greed", 5, 300, 3.0),
	CATALYST("catalyst", 5, 600, 2.9), BOOTS("boots", 3, 250, 6.0), ARMOR("armor", 4, 300, 4.3),
	SUIT("suit", 3, 4_000, 3.0);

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

	/** Уровень, на котором открывается особое умение ветки (0 — такого нет). */
	public int milestone() {
		return switch (this) {
			case POWER -> 4;
			case BLADE, HEALTH, CATALYST, FORTUNE -> 3;
			case BOOTS -> 2;
			default -> 0;
		};
	}

	/** Из какой руды куётся уровень с данным номером (с нуля). */
	private Ore ore(int level) {
		Ore[] path = switch (this) {
			case POWER -> new Ore[] {Ore.COAL, Ore.COPPER, Ore.IRON, Ore.SILVER, Ore.QUARTZ, Ore.GOLD, Ore.RUBY, Ore.DIAMOND};
			case BLADE -> new Ore[] {Ore.COPPER, Ore.IRON, Ore.SAPPHIRE, Ore.EMERALD, Ore.RUBY, Ore.DIAMOND};
			case HEALTH -> new Ore[] {Ore.COPPER, Ore.SILVER, Ore.SAPPHIRE, Ore.RUBY, Ore.VOIDSTONE};
			case BACKPACK -> new Ore[] {Ore.COAL, Ore.IRON, Ore.QUARTZ, Ore.GOLD, Ore.RUBY, Ore.DIAMOND};
			case FORTUNE -> new Ore[] {Ore.COAL, Ore.SILVER, Ore.QUARTZ, Ore.EMERALD, Ore.DIAMOND};
			case GREED -> new Ore[] {Ore.COPPER, Ore.SILVER, Ore.SAPPHIRE, Ore.EMERALD, Ore.VOIDSTONE};
			case CATALYST -> new Ore[] {Ore.IRON, Ore.QUARTZ, Ore.GOLD, Ore.RUBY, Ore.DIAMOND};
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
