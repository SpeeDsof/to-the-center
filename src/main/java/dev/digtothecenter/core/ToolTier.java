package dev.digtothecenter.core;

/** Инструменты по порядку покупки. */
public enum ToolTier {
	SCOOP("scoop", 0, 2.5F, 0),
	JACKHAMMER("jackhammer", 2_500, 5, 0),
	PNEUMO_DRILL("pneumo_drill", 80_000, 9, 0),
	STICKY_BOMB("sticky_bomb", 600_000, 12, 70),
	PLASMA_CUTTER("plasma_cutter", 1_600_000, 18, 80),
	BLACK_HOLE("black_hole", 5_000_000, 24, 160),
	ORBITAL_DRILL("orbital_drill", 25_000_000, 36, 300);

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

	/** Можно ли копать им по левой кнопке. Бомбы, дыра и орбитальный удар — только способности. */
	public boolean digs() {
		return this != STICKY_BOMB && this != BLACK_HOLE && this != ORBITAL_DRILL;
	}

	/** Перезарядка способности по правой кнопке; 0 — способности нет. */
	public int cooldownTicks() {
		return cooldownTicks;
	}

	public static ToolTier byIndex(int index) {
		return values()[Math.clamp(index, 0, values().length - 1)];
	}
}
