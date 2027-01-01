package dev.digtothecenter.core;

/** Шесть зон шахты сверху вниз: у каждой своя порода, две руды, опасность и печать. */
public enum Zone {
	SOIL("soil", 1.0F, 1, 0xFFC08A55, Hazard.NONE),
	QUARRY("quarry", 1.6F, 2, 0xFFB9BDC6, Hazard.LOOSE_ROCK),
	CRYSTAL("crystal", 2.4F, 3, 0xFF5AD6F0, Hazard.UNSTABLE_CRYSTAL),
	OLD_MINE("old_mine", 3.2F, 5, 0xFFD9A441, Hazard.GAS),
	ABYSS("abyss", 4.0F, 8, 0xFFA374FF, Hazard.VOID_POCKET),
	MANTLE("mantle", 5.0F, 12, 0xFFFF6A2A, Hazard.LAVA_POCKET);

	public enum Hazard {
		NONE, LOOSE_ROCK, UNSTABLE_CRYSTAL, GAS, VOID_POCKET, LAVA_POCKET;

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public final String id;
	public final float hardness;
	/** Монеты за блок простой породы: платятся сразу. */
	public final int rockValue;
	public final int color;
	public final Hazard hazard;

	Zone(String id, float hardness, int rockValue, int color, Hazard hazard) {
		this.id = id;
		this.hardness = hardness;
		this.rockValue = rockValue;
		this.color = color;
		this.hazard = hazard;
	}

	public Ore common() {
		return Ore.values()[ordinal() * 2];
	}

	public Ore rare() {
		return Ore.values()[ordinal() * 2 + 1];
	}

	public static Zone byIndex(int i) {
		return values()[Math.clamp(i, 0, values().length - 1)];
	}
}
