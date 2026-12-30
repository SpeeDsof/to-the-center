package dev.digtothecenter.core;

import java.util.ArrayList;
import java.util.List;

/** Геометрия шахты. Ряд 0 — верхний слой блоков на уровне поверхности. */
public final class Shaft {
	public static final int RADIUS = 5;
	public static final int SURFACE_Y = 200;
	public static final int LAYER_HEIGHT = 30;
	public static final int MINE_ROWS = LAYER_HEIGHT * 8;
	public static final int BARRIER_ROWS = 3;
	/** Арена Ядра шире самой шахты. */
	public static final int ARENA_RADIUS = 9;
	/** Первый ряд арены; на этой глубине прогресс равен 100%. */
	public static final int CHAMBER_ROW = MINE_ROWS + BARRIER_ROWS;
	public static final int FLOOR_ROW = CHAMBER_ROW + 9;
	/** Ядро парит над пьедесталом на высоте глаз. */
	public static final int CORE_ROW = FLOOR_ROW - 2;

	public record Pos(int x, int y, int z) {
	}

	private Shaft() {
	}

	public static int rowOf(int y) {
		return SURFACE_Y - y;
	}

	public static boolean isMineable(int x, int y, int z) {
		int row = rowOf(y);
		return Math.abs(x) <= RADIUS && Math.abs(z) <= RADIUS && row >= 0 && row < MINE_ROWS;
	}

	/** То, что могут задеть способности: слои, барьер и камера ядра. */
	public static boolean isDestructible(int x, int y, int z) {
		int row = rowOf(y);
		int radius = row >= CHAMBER_ROW ? ARENA_RADIUS : RADIUS;
		return Math.abs(x) <= radius && Math.abs(z) <= radius && row >= 0 && row < FLOOR_ROW;
	}

	/** Глубина игрока в блоках: 0 — стоит на поверхности. */
	public static int depthOf(double feetY) {
		return Math.max(0, SURFACE_Y + 1 - (int) Math.floor(feetY));
	}

	public static int percent(int depth) {
		return Math.clamp(depth * 100 / CHAMBER_ROW, 0, 100);
	}

	/** Квадрат (2r+1)x(2r+1) глубиной depth вниз от цели, только внутри шахты. */
	public static List<Pos> column(Pos target, int r, int depth) {
		List<Pos> result = new ArrayList<>();
		for (int dy = 0; dy < depth; dy++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					add(result, target.x() + dx, target.y() - dy, target.z() + dz);
				}
			}
		}
		return result;
	}

	public static List<Pos> sphere(Pos target, int r) {
		List<Pos> result = new ArrayList<>();
		for (int dx = -r; dx <= r; dx++) {
			for (int dy = -r; dy <= r; dy++) {
				for (int dz = -r; dz <= r; dz++) {
					if (dx * dx + dy * dy + dz * dz <= r * r) {
						add(result, target.x() + dx, target.y() + dy, target.z() + dz);
					}
				}
			}
		}
		return result;
	}

	/** Все сечение шахты на depth рядов вниз от высоты цели. */
	public static List<Pos> slab(int topY, int depth) {
		return column(new Pos(0, topY, 0), RADIUS, depth);
	}

	private static void add(List<Pos> list, int x, int y, int z) {
		if (isDestructible(x, y, z)) {
			list.add(new Pos(x, y, z));
		}
	}
}
