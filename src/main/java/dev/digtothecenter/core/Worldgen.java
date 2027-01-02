package dev.digtothecenter.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Наполнение одной зоны: жилы, пещеры, осколки печати и находки. Полностью определяется зерном. */
public final class Worldgen {
	public enum Cell {
		ROCK, COMMON, RARE, AIR, SHARD, RELIC, CHEST, TNT, HAZARD, GLOW, WALL, SITE
	}

	public static final int SIZE = Shaft.RADIUS * 2 + 1;
	public static final int SHARDS = 3;

	/** cells[ряд внутри зоны][x + R][z + R]. */
	public record Layout(Cell[][][] cells, List<int[]> shards, List<Vault> vaults) {
		public Cell at(int row, int x, int z) {
			return cells[row][x + Shaft.RADIUS][z + Shaft.RADIUS];
		}
	}

	private Worldgen() {
	}

	public static Layout zone(long seed, int zone) {
		Random random = new Random(seed * 31 + zone * 7919L);
		Cell[][][] cells = new Cell[Shaft.ZONE_MINE][SIZE][SIZE];
		for (Cell[][] row : cells) {
			for (Cell[] line : row) {
				java.util.Arrays.fill(line, Cell.ROCK);
			}
		}
		// Пещеры с рудой на стенках и огоньками.
		int caves = zone == 2 ? 7 : 4;
		for (int i = 0; i < caves; i++) {
			cave(cells, random);
		}
		for (int i = 0; i < 80; i++) {
			vein(cells, random, Cell.COMMON, 4 + random.nextInt(6));
		}
		for (int i = 0; i < 40; i++) {
			vein(cells, random, Cell.RARE, 3 + random.nextInt(5));
		}
		scatter(cells, random, Cell.CHEST, 6);
		scatter(cells, random, Cell.TNT, 12);
		if (zone > 0) {
			scatter(cells, random, Cell.HAZARD, 22);
		}
		scatter(cells, random, Cell.RELIC, 2);
		// Кузница и святилище: одна комната в верхней половине зоны, другая в нижней.
		List<Vault> vaults = new ArrayList<>();
		for (Site site : Site.of(zone)) {
			int row = vaults.isEmpty() ? 6 + random.nextInt(4) : 17 + random.nextInt(5);
			int x = 2 + random.nextInt(SIZE - 4);
			int z = 2 + random.nextInt(SIZE - 4);
			vault(cells, row, x, z);
			vaults.add(new Vault(site, row, x - Shaft.RADIUS, z - Shaft.RADIUS));
		}
		List<int[]> shards = new ArrayList<>();
		for (int i = 0; i < SHARDS; i++) {
			// По одному осколку в каждой трети зоны, но не внутри комнат.
			int band = Shaft.ZONE_MINE / SHARDS;
			int row;
			int x;
			int z;
			do {
				row = 2 + band * i + random.nextInt(band - 2);
				x = random.nextInt(SIZE);
				z = random.nextInt(SIZE);
			} while (cells[row][x][z] == Cell.WALL || cells[row][x][z] == Cell.SITE);
			cells[row][x][z] = Cell.SHARD;
			shards.add(new int[] {row, x - Shaft.RADIUS, z - Shaft.RADIUS});
		}
		return new Layout(cells, shards, vaults);
	}

	/** Каменный склеп 5x5x4 с постаментом внутри. */
	private static void vault(Cell[][][] cells, int row, int cx, int cz) {
		for (int dy = -2; dy <= 1; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					boolean shell = dy == -2 || dy == 1 || Math.abs(dx) == 2 || Math.abs(dz) == 2;
					cells[row + dy][cx + dx][cz + dz] = shell ? Cell.WALL : Cell.AIR;
				}
			}
		}
		cells[row][cx][cz] = Cell.SITE;
	}

	private static void cave(Cell[][][] cells, Random random) {
		int row = 3 + random.nextInt(Shaft.ZONE_MINE - 6);
		int x = random.nextInt(SIZE);
		int z = random.nextInt(SIZE);
		double r = 2.2 + random.nextDouble() * 1.6;
		int reach = (int) r + 2;
		for (int dy = -reach; dy <= reach; dy++) {
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					int y = row + dy;
					int a = x + dx;
					int b = z + dz;
					if (y < 1 || y >= Shaft.ZONE_MINE || a < 0 || b < 0 || a >= SIZE || b >= SIZE) {
						continue;
					}
					double d = Math.sqrt(dx * dx + dy * dy * 2.0 + dz * dz);
					if (d <= r) {
						cells[y][a][b] = Cell.AIR;
					} else if (d <= r + 1 && cells[y][a][b] == Cell.ROCK) {
						double roll = random.nextDouble();
						cells[y][a][b] = roll < 0.16 ? Cell.COMMON : roll < 0.22 ? Cell.RARE : roll < 0.245 ? Cell.GLOW : Cell.ROCK;
					}
				}
			}
		}
	}

	private static void vein(Cell[][][] cells, Random random, Cell type, int size) {
		int y = random.nextInt(Shaft.ZONE_MINE);
		int x = random.nextInt(SIZE);
		int z = random.nextInt(SIZE);
		for (int i = 0; i < size; i++) {
			if (cells[y][x][z] == Cell.ROCK) {
				cells[y][x][z] = type;
			}
			switch (random.nextInt(3)) {
				case 0 -> y = Math.clamp(y + (random.nextBoolean() ? 1 : -1), 0, Shaft.ZONE_MINE - 1);
				case 1 -> x = Math.clamp(x + (random.nextBoolean() ? 1 : -1), 0, SIZE - 1);
				default -> z = Math.clamp(z + (random.nextBoolean() ? 1 : -1), 0, SIZE - 1);
			}
		}
	}

	private static void scatter(Cell[][][] cells, Random random, Cell type, int count) {
		for (int i = 0; i < count; i++) {
			cells[1 + random.nextInt(Shaft.ZONE_MINE - 1)][random.nextInt(SIZE)][random.nextInt(SIZE)] = type;
		}
	}
}
