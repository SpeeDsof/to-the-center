package dev.digtothecenter.core;

/** Основной инструмент: один в руке, улучшается по цепочке. */
public enum Tool {
	PICKAXE("pickaxe", 7, 1, 1, null),
	HAMMER("hammer", 9, 3, 1, new Cost(500, Ore.COPPER, 25)),
	DRILL("drill", 17, 3, 1, new Cost(3_500, Ore.IRON, 40)),
	DIAMOND_DRILL("diamond_drill", 28, 3, 2, new Cost(12_000, Ore.SAPPHIRE, 30)),
	PLASMA_DRILL("plasma_drill", 45, 3, 3, new Cost(45_000, Ore.RUBY, 40));

	public final String id;
	public final float speed;
	/** Ширина забоя: 1 или 3. */
	public final int width;
	/** Сколько слоёв в глубину за удар. */
	public final int depth;
	public final Cost cost;

	Tool(String id, float speed, int width, int depth, Cost cost) {
		this.id = id;
		this.speed = speed;
		this.width = width;
		this.depth = depth;
		this.cost = cost;
	}

	public static Tool byIndex(int i) {
		return values()[Math.clamp(i, 0, values().length - 1)];
	}
}
