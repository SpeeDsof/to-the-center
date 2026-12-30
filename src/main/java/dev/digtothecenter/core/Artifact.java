package dev.digtothecenter.core;

/** Коллекция артефактов: каждый даёт постоянный бонус и переживает перерождение. */
public enum Artifact {
	FOSSIL(Rarity.COMMON), OLD_LANTERN(Rarity.COMMON), RUSTY_GEAR(Rarity.COMMON),
	LUCKY_COIN(Rarity.RARE), LEATHER_SACK(Rarity.RARE), MINER_HELMET(Rarity.RARE),
	AMBER(Rarity.EPIC), CLOCKWORK(Rarity.EPIC), DRAGON_SCALE(Rarity.EPIC),
	METEORITE(Rarity.LEGENDARY), GOLDEN_IDOL(Rarity.LEGENDARY),
	/** Только за победу над Ядром. */
	EARTH_HEART(Rarity.MYTHIC);

	public enum Rarity {
		COMMON(55, 0xFFC8C8C8), RARE(30, 0xFF4FA8FF), EPIC(12, 0xFFC78BFF), LEGENDARY(3, 0xFFFFB020), MYTHIC(0, 0xFFFF4060);

		public final int weight;
		public final int color;

		Rarity(int weight, int color) {
			this.weight = weight;
			this.color = color;
		}

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public final Rarity rarity;

	Artifact(Rarity rarity) {
		this.rarity = rarity;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public int bit() {
		return 1 << ordinal();
	}

	/** roll и pick — числа из [0, 1): сначала редкость, потом предмет внутри неё. */
	public static Artifact drop(double roll, double pick) {
		double left = roll * 100;
		for (Rarity rarity : Rarity.values()) {
			left -= rarity.weight;
			if (left < 0) {
				Artifact[] pool = java.util.Arrays.stream(values()).filter(a -> a.rarity == rarity).toArray(Artifact[]::new);
				return pool[Math.min(pool.length - 1, (int) (pick * pool.length))];
			}
		}
		return FOSSIL;
	}
}
