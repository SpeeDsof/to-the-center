package dev.digtothecenter.game;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Vault;
import dev.digtothecenter.core.Worldgen;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;

/** Строит шахту по несколько рядов за тик, чтобы сервер не зависал. Выкопанное не восстанавливается. */
public final class ShaftGenerator {
	private static final int ROWS_PER_TICK = 4;
	/** Облицовка стен своя у каждой зоны, чтобы спуск ощущался. */
	private static final Block[] WALLS = {Blocks.PACKED_MUD, Blocks.STONE_BRICKS, Blocks.CALCITE,
			Blocks.STRIPPED_SPRUCE_WOOD, Blocks.DEEPSLATE_TILES, Blocks.RED_NETHER_BRICKS};
	private static final Block[] TRIM = {Blocks.STRIPPED_SPRUCE_WOOD, Blocks.POLISHED_ANDESITE, Blocks.AMETHYST_BLOCK,
			Blocks.DARK_OAK_LOG, Blocks.CRYING_OBSIDIAN, Blocks.GILDED_BLACKSTONE};

	private static final Worldgen.Layout[] LAYOUTS = new Worldgen.Layout[6];
	private static long layoutSeed;

	private ShaftGenerator() {
	}

	static Worldgen.Layout layout(long seed, int zone) {
		if (seed != layoutSeed) {
			layoutSeed = seed;
			java.util.Arrays.fill(LAYOUTS, null);
		}
		if (LAYOUTS[zone] == null) {
			LAYOUTS[zone] = Worldgen.zone(seed, zone);
		}
		return LAYOUTS[zone];
	}

	/** Новое прохождение: лагерь строится сразу, чтобы игроку было куда встать. */
	static void start(MinecraftServer server, ServerLevel mine) {
		Boss.reset();
		Trials.reset();
		Sites.reset();
		Decor.build(mine);
		ModData.setTeam(server, ModData.team(server).restarted(mine.getRandom().nextLong()));
	}

	static void tick(MinecraftServer server) {
		TeamData team = ModData.team(server);
		ServerLevel mine = server.getLevel(DigToTheCenter.MINE);
		if (mine == null || team.needsBuild() || team.nextRow() > Shaft.FLOOR_ROW) {
			return;
		}
		int end = Math.min(Shaft.FLOOR_ROW + 1, team.nextRow() + ROWS_PER_TICK);
		for (int row = team.nextRow(); row < end; row++) {
			buildRow(mine, team.seed(), row);
		}
		ModData.setTeam(server, team.withNextRow(end));
	}

	private static void buildRow(ServerLevel mine, long seed, int row) {
		int y = Shaft.yOf(row);
		int zone = Shaft.zoneOf(row);
		int local = row - zone * Shaft.ZONE_HEIGHT;
		boolean arena = row >= Shaft.ARENA_TOP;
		int wall = (arena ? Shaft.ARENA_RADIUS : Shaft.RADIUS) + 1;
		// Последний ряд печати заодно служит потолком широкой арены.
		int outer = row >= Shaft.ARENA_TOP - 1 ? Shaft.ARENA_RADIUS + 1 : wall;
		for (int x = -outer; x <= outer; x++) {
			for (int z = -outer; z <= outer; z++) {
				int ring = Math.max(Math.abs(x), Math.abs(z));
				BlockState state;
				if (row == Shaft.FLOOR_ROW) {
					state = arenaFloor(x, z);
				} else if (ring > wall) {
					state = Blocks.BEDROCK.defaultBlockState();
				} else if (ring == wall) {
					state = wall(zone, local, x, z, wall);
				} else if (arena) {
					state = Blocks.AIR.defaultBlockState();
				} else if (local < Shaft.ZONE_MINE) {
					Worldgen.Cell kind = layout(seed, zone).at(local, x, z);
					state = kind == Worldgen.Cell.SITE ? pedestal(seed, zone, local) : cell(kind, Zone.byIndex(zone));
				} else if (local < Shaft.ZONE_MINE + Shaft.ZONE_HALL) {
					boolean altar = row == Shaft.altarRow(zone) && x == 0 && z == 0;
					state = (altar ? ModContent.ALTAR : Blocks.AIR).defaultBlockState();
				} else {
					state = ModContent.SEAL.defaultBlockState();
				}
				mine.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS);
			}
		}
	}

	private static BlockState cell(Worldgen.Cell cell, Zone zone) {
		Block block = switch (cell) {
			case ROCK -> ModContent.ROCKS.get(zone);
			case COMMON -> ModContent.ORES.get(zone.common());
			case RARE -> ModContent.ORES.get(zone.rare());
			case AIR -> Blocks.AIR;
			case SHARD -> ModContent.SHARD;
			case RELIC -> ModContent.RELIC;
			case CHEST -> ModContent.CHEST;
			case TNT -> ModContent.TNT;
			case HAZARD -> ModContent.HAZARDS.getOrDefault(zone.hazard, ModContent.ROCKS.get(zone));
			case GLOW -> ModContent.GLOW;
			case WALL -> ModContent.VAULT;
			case SITE -> ModContent.RUNE_PEDESTAL;
		};
		return block.defaultBlockState();
	}

	private static BlockState pedestal(long seed, int zone, int row) {
		for (Vault vault : layout(seed, zone).vaults()) {
			if (vault.row() == row && vault.site().forge()) {
				return ModContent.FORGE_PEDESTAL.defaultBlockState();
			}
		}
		return ModContent.RUNE_PEDESTAL.defaultBlockState();
	}

	private static BlockState wall(int zone, int local, int x, int z, int wall) {
		boolean middle = x == 0 || z == 0;
		boolean corner = Math.abs(x) == wall && Math.abs(z) == wall;
		if (zone >= 6) {
			boolean lamp = local % 3 == 1 && (middle || corner);
			return (lamp ? Blocks.SHROOMLIGHT : corner || middle ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE_BRICKS)
					.defaultBlockState();
		}
		boolean hall = local >= Shaft.ZONE_MINE;
		// В залах светло: видно алтарь и врагов.
		if (local % 6 == 3 && (middle || hall && (Math.abs(x) == 4 || Math.abs(z) == 4))) {
			return Blocks.SHROOMLIGHT.defaultBlockState();
		}
		return (corner || local % 9 == 0 || local == Shaft.ZONE_MINE ? TRIM[zone] : WALLS[zone]).defaultBlockState();
	}

	/** Круги на полу арены помогают оценивать расстояние во время боя. */
	private static BlockState arenaFloor(int x, int z) {
		if (Math.max(Math.abs(x), Math.abs(z)) > Shaft.ARENA_RADIUS) {
			return Blocks.BEDROCK.defaultBlockState();
		}
		int ring = (int) Math.round(Math.hypot(x, z));
		Block block = ring % 4 == 2 ? Blocks.GILDED_BLACKSTONE : ring == 0 ? Blocks.SHROOMLIGHT : Blocks.POLISHED_BLACKSTONE;
		return block.defaultBlockState();
	}
}
