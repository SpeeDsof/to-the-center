package dev.digtothecenter.game;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Find;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;

/** Строит шахту по несколько рядов за тик, чтобы сервер не зависал. */
public final class ShaftGenerator {
	private static final int ROWS_PER_TICK = 3;
	/** Облицовка стен своя у каждого слоя, чтобы спуск ощущался. */
	private static final Block[] WALLS = {Blocks.PACKED_MUD, Blocks.TERRACOTTA, Blocks.STONE_BRICKS, Blocks.POLISHED_GRANITE,
			Blocks.DEEPSLATE_BRICKS, Blocks.OBSIDIAN, Blocks.NETHER_BRICKS, Blocks.GILDED_BLACKSTONE};

	private ShaftGenerator() {
	}

	/** Лагерь строится сразу, чтобы игроку было куда встать. */
	static void start(MinecraftServer server, ServerLevel mine, int era) {
		Boss.reset();
		refillRow = -1;
		Decor.build(mine);
		ModData.setTeam(server, ModData.team(server).rebuilt(era));
	}

	private static int refillRow = -1;
	private static int refillCount;
	private static int wait;

	/** Пока все наверху, выработанные блоки восстанавливаются. Кто-то спустился — пауза. */
	private static void refill(ServerLevel mine) {
		boolean safe = !mine.players().isEmpty() && mine.players().stream().allMatch(p -> p.getY() >= Shaft.SURFACE_Y + 1);
		if (!safe) {
			return;
		}
		if (refillRow < 0) {
			if (++wait < 200) {
				return;
			}
			wait = 0;
			refillRow = 0;
			refillCount = 0;
		}
		int wall = Shaft.RADIUS;
		RandomSource random = mine.getRandom();
		for (int end = Math.min(Shaft.MINE_ROWS, refillRow + 6); refillRow < end; refillRow++) {
			for (int x = -wall; x <= wall; x++) {
				for (int z = -wall; z <= wall; z++) {
					BlockPos pos = new BlockPos(x, Shaft.SURFACE_Y - refillRow, z);
					if (mine.getBlockState(pos).isAir()) {
						mine.setBlock(pos, rock(random, refillRow), Block.UPDATE_CLIENTS);
						refillCount++;
					}
				}
			}
		}
		if (refillRow >= Shaft.MINE_ROWS) {
			refillRow = -1;
			if (refillCount > 400) {
				mine.players().forEach(p -> p.displayClientMessage(Component.translatable("message.digtothecenter.refilled"), false));
			}
		}
	}

	private static BlockState rock(RandomSource random, int row) {
		Find find = Find.roll(random.nextDouble(), row);
		if (find != null) {
			return ModContent.FINDS.get(find).defaultBlockState();
		}
		return (random.nextFloat() < 0.04F ? ModContent.ORES : ModContent.BLOCKS).get(Layer.atRow(row)).defaultBlockState();
	}

	static void tick(MinecraftServer server) {
		TeamData team = ModData.team(server);
		ServerLevel mine = server.getLevel(DigToTheCenter.MINE);
		if (mine == null || team.needsBuild()) {
			return;
		}
		if (team.nextRow() > Shaft.FLOOR_ROW) {
			refill(mine);
			return;
		}
		int end = Math.min(Shaft.FLOOR_ROW + 1, team.nextRow() + ROWS_PER_TICK);
		for (int row = team.nextRow(); row < end; row++) {
			buildRow(mine, row);
		}
		ModData.setTeam(server, team.withNextRow(end));
	}

	private static void buildRow(ServerLevel mine, int row) {
		int y = Shaft.SURFACE_Y - row;
		boolean arena = row >= Shaft.CHAMBER_ROW;
		int radius = arena ? Shaft.ARENA_RADIUS : Shaft.RADIUS;
		int wall = radius + 1;
		// Последний ряд барьера заодно служит потолком широкой арены.
		int outer = row >= Shaft.CHAMBER_ROW - 1 ? Shaft.ARENA_RADIUS + 1 : wall;
		RandomSource random = mine.getRandom();
		for (int x = -outer; x <= outer; x++) {
			for (int z = -outer; z <= outer; z++) {
				int ring = Math.max(Math.abs(x), Math.abs(z));
				BlockState state;
				if (row == Shaft.FLOOR_ROW) {
					state = floor(x, z);
				} else if (ring > wall) {
					state = Blocks.BEDROCK.defaultBlockState();
				} else if (ring == wall) {
					state = wall(row, x, z, wall);
				} else if (row < Shaft.MINE_ROWS) {
					state = rock(random, row);
				} else if (!arena) {
					state = ModContent.BARRIER.defaultBlockState();
				} else {
					state = Blocks.AIR.defaultBlockState();
				}
				mine.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS);
			}
		}
	}

	private static BlockState wall(int row, int x, int z, int wall) {
		boolean middle = x == 0 || z == 0;
		boolean corner = Math.abs(x) == wall && Math.abs(z) == wall;
		if (row >= Shaft.CHAMBER_ROW) {
			boolean lamp = (row - Shaft.CHAMBER_ROW) % 3 == 1 && (middle || corner);
			return (lamp ? Blocks.SHROOMLIGHT : corner || middle ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE_BRICKS)
					.defaultBlockState();
		}
		if (row % 6 == 3 && middle) {
			return Blocks.SHROOMLIGHT.defaultBlockState();
		}
		int layer = Layer.atRow(row).ordinal();
		if (corner || row % 10 == 0) {
			return (layer < 4 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.POLISHED_BLACKSTONE).defaultBlockState();
		}
		return WALLS[layer].defaultBlockState();
	}

	/** Круги на полу арены помогают оценивать расстояние во время боя. */
	private static BlockState floor(int x, int z) {
		int ring = (int) Math.round(Math.hypot(x, z));
		if (Math.max(Math.abs(x), Math.abs(z)) > Shaft.ARENA_RADIUS) {
			return Blocks.BEDROCK.defaultBlockState();
		}
		Block block = ring % 4 == 2 ? Blocks.GILDED_BLACKSTONE : ring == 0 ? Blocks.SHROOMLIGHT : Blocks.POLISHED_BLACKSTONE;
		return block.defaultBlockState();
	}
}
