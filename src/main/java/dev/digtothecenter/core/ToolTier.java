package dev.digtothecenter.core;

/** Инструменты по порядку покупки. */
public enum ToolTier {
	SCOOP("scoop", 0, 2.5F, 0),
	JACKHAMMER("jackhammer", 250, 5, 0),
	PNEUMO_DRILL("pneumo_drill", 2_000, 9, 0),
	STICKY_BOMB("sticky_bomb", 8_000, 12, 50),
	PLASMA_CUTTER("plasma_cutter", 30_000, 18, 60),
	BLACK_HOLE("black_hole", 100_000, 24, 100),
	ORBITAL_DRILL("orbital_drill", 350_000, 36, 200);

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
