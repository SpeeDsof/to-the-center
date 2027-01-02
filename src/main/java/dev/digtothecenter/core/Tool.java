package dev.digtothecenter.core;

/** Основной инструмент: один в руке. Новый не покупают, а забирают в кузнице глубин (см. Site). */
public enum Tool {
	PICKAXE("pickaxe", 7, 1, 1),
	HAMMER("hammer", 10, 3, 1),
	DRILL("drill", 18, 3, 1),
	DIAMOND_DRILL("diamond_drill", 30, 3, 2),
	PLASMA_DRILL("plasma_drill", 48, 3, 3);

	public final String id;
	public final float speed;
	/** Ширина забоя: 1 или 3. */
	public final int width;
	/** Сколько слоёв в глубину за удар. */
	public final int depth;

	Tool(String id, float speed, int width, int depth) {
		this.id = id;
		this.speed = speed;
		this.width = width;
		this.depth = depth;
	}

	public static Tool byIndex(int i) {
		return values()[Math.clamp(i, 0, values().length - 1)];
	}
}
