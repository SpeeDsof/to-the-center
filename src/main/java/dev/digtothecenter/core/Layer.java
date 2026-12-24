package dev.digtothecenter.core;

/** Слои Земли. Глубина отсчитывается в блоках вниз от поверхности. */
public enum Layer {
	SURFACE("surface", 0, 15, 1, 0xFF7CCF4F),
	TOPSOIL("topsoil", 10, 16, 1, 0xFFB58A5A),
	STONE_STRATA("stone_strata", 30, 18, 2, 0xFFB0B0B0),
	DEEP_CAVES("deep_caves", 80, 22, 3, 0xFF7F8FA6),
	IRON_DEPOSITS("iron_deposits", 160, 28, 4, 0xFFD8AF93),
	GOLD_VEINS("gold_veins", 260, 35, 6, 0xFFFFD447),
	DIAMOND_DEPOSITS("diamond_deposits", 380, 44, 8, 0xFF5CE1E6),
	DEEP_CRYSTALS("deep_crystals", 520, 55, 11, 0xFFC78BFF),
	MAGMA_CAVES("magma_caves", 700, 90, 15, 0xFFFF7A30),
	HOT_MANTLE("hot_mantle", 900, 180, 20, 0xFFFF5030),
	LOWER_MANTLE("lower_mantle", 1150, 350, 28, 0xFFE0304A),
	OUTER_CORE("outer_core", 1450, 700, 38, 0xFFFFA020),
	INNER_CORE("inner_core", 1850, 1200, 52, 0xFFFFE680),
	EARTH_CENTER("earth_center", 2400, 2000, 75, 0xFFFFFFFF);

	private final String id;
	private final int startDepth;
	private final int temperature;
	private final int xpPerBlock;
	private final int color;

	Layer(String id, int startDepth, int temperature, int xpPerBlock, int color) {
		this.id = id;
		this.startDepth = startDepth;
		this.temperature = temperature;
		this.xpPerBlock = xpPerBlock;
		this.color = color;
	}

	public String translationKey() {
		return "layer.digtothecenter." + id;
	}

	public int startDepth() {
		return startDepth;
	}

	/** Температура в начале слоя, градусы Цельсия. */
	public int temperature() {
		return temperature;
	}

	public int xpPerBlock() {
		return xpPerBlock;
	}

	public int color() {
		return color;
	}

	public static Layer atDepth(int depth) {
		Layer result = SURFACE;
		for (Layer layer : values()) {
			if (depth >= layer.startDepth) {
				result = layer;
			}
		}
		return result;
	}
}
