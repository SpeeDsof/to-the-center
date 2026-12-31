package dev.digtothecenter.core;

/** Ресурсы: по два на зону. Их можно продать или потратить в кузнице. */
public enum Ore {
	COAL("coal", 4, 0xFF3A3A44), COPPER("copper", 7, 0xFFE07A45),
	IRON("iron", 12, 0xFFD8D2C8), SILVER("silver", 20, 0xFFEAF4FF),
	QUARTZ("quartz", 28, 0xFFFFD6F0), SAPPHIRE("sapphire", 50, 0xFF3D7BFF),
	GOLD("gold", 65, 0xFFFFD23C), EMERALD("emerald", 100, 0xFF2EE07A),
	RUBY("ruby", 150, 0xFFFF2E55), VOIDSTONE("voidstone", 220, 0xFF9B4DFF),
	DIAMOND("diamond", 320, 0xFF7CF4F0), SUNSTONE("sunstone", 480, 0xFFFFA81F);

	public final String id;
	public final int value;
	public final int color;

	Ore(String id, int value, int color) {
		this.id = id;
		this.value = value;
		this.color = color;
	}

	public Zone zone() {
		return Zone.values()[ordinal() / 2];
	}
}
