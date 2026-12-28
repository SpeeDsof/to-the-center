package dev.digtothecenter.core;

/** Древо навыков: у части веток есть требование к другой ветке. */
public enum Upgrade {
	POWER("power", 25, 1.45, 30, null, 0),
	BACKPACK("backpack", 40, 1.45, 30, null, 0),
	INCOME("income", 100, 1.6, 25, null, 0),
	SPEED("speed", 200, 1.8, 10, POWER, 3),
	LUCK("luck", 500, 1.7, 20, INCOME, 3);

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
