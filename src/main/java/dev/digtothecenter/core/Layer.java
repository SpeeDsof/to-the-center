package dev.digtothecenter.core;

/** Слои шахты сверху вниз. */
public enum Layer {
	DIRT("dirt", 0.6F, 1, 0xFFB58A5A),
	CLAY("clay", 1.0F, 2, 0xFFA9B4C2),
	STONE("stone", 2.0F, 4, 0xFFB8B8B8),
	GRANITE("granite", 3.0F, 8, 0xFFD08A70),
	SLATE("slate", 4.5F, 16, 0xFF7F8290),
	OBSIDIAN("obsidian", 8.0F, 32, 0xFF9A6BFF),
	MAGMA("magma", 6.0F, 64, 0xFFFF7A30),
	CORE_CRUST("core_crust", 10.0F, 128, 0xFFFFD447);

	/** Во сколько раз рудный блок дороже обычного. */
	public static final int ORE_VALUE = 8;

	private final String id;
	private final float hardness;
	private final int value;
	private final int color;

	Layer(String id, float hardness, int value, int color) {
		this.id = id;
		this.hardness = hardness;
		this.value = value;
		this.color = color;
	}

	public String id() {
		return id;
	}

	public float hardness() {
		return hardness;
	}

	public int value() {
		return value;
	}

	public int color() {
		return color;
	}

	public String translationKey() {
		return "layer.digtothecenter." + id;
	}

	public static Layer atRow(int row) {
		return values()[Math.clamp(row / Shaft.LAYER_HEIGHT, 0, values().length - 1)];
	}
}
