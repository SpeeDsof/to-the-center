package dev.digtothecenter.core;

/** Способности на клавишах Z, X, C. Три уровня у каждой. */
public enum Ability {
	DYNAMITE("dynamite", 12, new Cost(150, Ore.COAL, 15), new Cost(2_500, Ore.SILVER, 25), new Cost(18_000, Ore.EMERALD, 25)),
	LASER("laser", 24, new Cost(5_000, Ore.QUARTZ, 25), new Cost(22_000, Ore.GOLD, 30), new Cost(70_000, Ore.VOIDSTONE, 30)),
	BLACK_HOLE("black_hole", 50, new Cost(20_000, Ore.GOLD, 25), new Cost(55_000, Ore.RUBY, 30), new Cost(150_000, Ore.DIAMOND, 30));

	public static final int MAX_LEVEL = 3;

	public final String id;
	public final int cooldownSeconds;
	private final Cost[] costs;

	Ability(String id, int cooldownSeconds, Cost... costs) {
		this.id = id;
		this.cooldownSeconds = cooldownSeconds;
		this.costs = costs;
	}

	/** Цена следующего уровня или null. */
	public Cost cost(int level) {
		return level < costs.length ? costs[level] : null;
	}
}
