package dev.digtothecenter.core;

/** Улучшения в лавке: у части есть требование к другому улучшению. */
public enum Upgrade {
	POWER("power", 40, 1.45, 15, null, 0),
	BACKPACK("backpack", 50, 1.45, 15, null, 0),
	INCOME("income", 150, 1.55, 15, null, 0),
	SPEED("speed", 250, 1.7, 8, POWER, 3),
	LUCK("luck", 400, 1.6, 10, INCOME, 3),
	SUIT("suit", 600, 3.0, 5, null, 0);

	private final String id;
	private final long basePrice;
	private final double growth;
	private final int maxLevel;
	private final Upgrade requires;
	private final int requiredLevel;

	Upgrade(String id, long basePrice, double growth, int maxLevel, Upgrade requires, int requiredLevel) {
		this.id = id;
		this.basePrice = basePrice;
		this.growth = growth;
		this.maxLevel = maxLevel;
		this.requires = requires;
		this.requiredLevel = requiredLevel;
	}

	public String id() {
		return id;
	}

	public int maxLevel() {
		return maxLevel;
	}

	public Upgrade requires() {
		return requires;
	}

	public int requiredLevel() {
		return requiredLevel;
	}

	public long price(int currentLevel) {
		return Math.round(basePrice * Math.pow(growth, currentLevel));
	}
}
