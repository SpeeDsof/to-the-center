package dev.digtothecenter.core;

/** Особые блоки в породе: сокровища и опасности. */
public enum Find {
	CHEST("chest", 0.0030, 0), CRYSTAL("crystal", 0.0060, 0), OLD_TNT("old_tnt", 0.0055, 20),
	GAS("gas_pocket", 0.0040, 60), LAVA("lava_pocket", 0.0040, 150), RELIC("relic", 0.0005, 30);

	public final String id;
	/** Доля блоков шахты. */
	public final double chance;
	/** С какого ряда встречается. */
	public final int fromRow;

	Find(String id, double chance, int fromRow) {
		this.id = id;
		this.chance = chance;
		this.fromRow = fromRow;
	}

	/** Что лежит на этом ряду; roll из [0, 1). null — обычная порода. */
	public static Find roll(double roll, int row) {
		double edge = 0;
		for (Find find : values()) {
			if (row < find.fromRow) {
				continue;
			}
			edge += find.chance;
			if (roll < edge) {
				return find;
			}
		}
		return null;
	}
}
