package dev.digtothecenter.core;

/** Древо навыков: у части веток есть требование к другой ветке. */
public enum Upgrade {
	POWER("power", 120, 1.55, 20, null, 0),
	BACKPACK("backpack", 150, 1.55, 25, null, 0),
	INCOME("income", 600, 1.7, 20, null, 0),
	SPEED("speed", 900, 2.0, 10, POWER, 3),
	LUCK("luck", 2_000, 1.8, 15, INCOME, 3);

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
