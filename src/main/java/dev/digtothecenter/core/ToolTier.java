package dev.digtothecenter.core;

/** Инструменты по порядку покупки. */
public enum ToolTier {
	SCOOP("scoop", 0, 1.5F, 0),
	JACKHAMMER("jackhammer", 150, 6, 0),
	PNEUMO_DRILL("pneumo_drill", 1_500, 18, 0),
	STICKY_BOMB("sticky_bomb", 8_000, 18, 60),
	PLASMA_CUTTER("plasma_cutter", 40_000, 30, 60),
	BLACK_HOLE("black_hole", 200_000, 45, 140),
	ORBITAL_DRILL("orbital_drill", 1_000_000, 60, 400);

	private final String id;
	private final long price;
	private final float speed;
	private final int cooldownTicks;

	ToolTier(String id, long price, float speed, int cooldownTicks) {
		this.id = id;
		this.price = price;
		this.speed = speed;
		this.cooldownTicks = cooldownTicks;
	}

	public String id() {
		return id;
	}

	public long price() {
		return price;
	}

	public float speed() {
		return speed;
	}

	/** Перезарядка способности по правой кнопке; 0 — способности нет. */
	public int cooldownTicks() {
		return cooldownTicks;
	}

	public static ToolTier byIndex(int index) {
		return values()[Math.clamp(index, 0, values().length - 1)];
	}
}
