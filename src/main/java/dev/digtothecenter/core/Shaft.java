package dev.digtothecenter.core;

/**
 * Геометрия шахты. Ряд 0 — верхний слой блоков. Зона: порода, затем зал с алтарём и пол-печать.
 * Под шестью зонами — арена Ядра.
 */
public final class Shaft {
	public static final int RADIUS = 7;
	public static final int SURFACE_Y = 200;
	public static final int ZONE_MINE = 26;
	public static final int ZONE_HALL = 6;
	public static final int ZONE_SEAL = 2;
	public static final int ZONE_HEIGHT = ZONE_MINE + ZONE_HALL + ZONE_SEAL;
	public static final int ARENA_TOP = ZONE_HEIGHT * 6;
	public static final int ARENA_RADIUS = 9;
	public static final int ARENA_HEIGHT = 9;
	public static final int FLOOR_ROW = ARENA_TOP + ARENA_HEIGHT;
	public static final int CORE_ROW = FLOOR_ROW - 2;

	public record Pos(int x, int y, int z) {
	}

	private Shaft() {
	}

	public static int rowOf(int y) {
		return SURFACE_Y - y;
	}

	public static int yOf(int row) {
		return SURFACE_Y - row;
	}

	/** Глубина игрока в блоках: 0 — стоит на поверхности. */
	public static int depthOf(double feetY) {
		return Math.max(0, SURFACE_Y + 1 - (int) Math.floor(feetY));
	}

	/** Номер зоны по ряду; 6 — арена. */
	public static int zoneOf(int row) {
		return Math.clamp(row / ZONE_HEIGHT, 0, 6);
	}

	/** Ряд алтаря: последний ряд зала, стоит на печати. */
	public static int altarRow(int zone) {
		return zone * ZONE_HEIGHT + ZONE_MINE + ZONE_HALL - 1;
	}

	public static int sealRow(int zone) {
		return zone * ZONE_HEIGHT + ZONE_MINE + ZONE_HALL;
	}

	public static int percent(int depth) {
		return Math.clamp(depth * 100 / ARENA_TOP, 0, 100);
	}

	/** Область, которую вообще могут задеть инструменты и способности. */
	public static boolean isInside(int x, int y, int z) {
		int row = rowOf(y);
		int radius = row >= ARENA_TOP ? ARENA_RADIUS : RADIUS;
		return Math.abs(x) <= radius && Math.abs(z) <= radius && row >= 0 && row < FLOOR_ROW;
	}
}
