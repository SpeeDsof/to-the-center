package dev.digtothecenter.core;

/** Слои шахты сверху вниз. */
public enum Layer {
	DIRT("dirt", 0.6F, 2, 0, 0xFFB58A5A),
	CLAY("clay", 1.0F, 3, 0, 0xFFA9B4C2),
	STONE("stone", 1.8F, 6, 1, 0xFFB8B8B8),
	GRANITE("granite", 3.0F, 11, 2, 0xFFD08A70),
	SLATE("slate", 4.0F, 20, 3, 0xFF7F8290),
	OBSIDIAN("obsidian", 6.0F, 36, 4, 0xFF9A6BFF),
	MAGMA("magma", 7.0F, 65, 5, 0xFFFF7A30),
	CORE_CRUST("core_crust", 9.0F, 110, 5, 0xFFFFD447);

	/** Тир инструмента (номер с нуля) для барьера и ядра. */
	public static final int BARRIER_TIER = 5;
	/** Ядро и пилоны берутся плазменным резаком и лучше. */
	public static final int CORE_TIER = 4;

	/** Во сколько раз рудный блок дороже обычного. */
	public static final int ORE_VALUE = 6;

	private final String id;
	private final float hardness;
	private final int value;
	private final int requiredTier;
	private final int color;

	Layer(String id, float hardness, int value, int requiredTier, int color) {
		this.id = id;
		this.hardness = hardness;
		this.value = value;
		this.requiredTier = requiredTier;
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

	/** Младший тир инструмента, которым берётся этот слой. */
	public int requiredTier() {
		return requiredTier;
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
