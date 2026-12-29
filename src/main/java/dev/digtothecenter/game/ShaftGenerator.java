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
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;

/** Строит шахту по несколько рядов за тик, чтобы сервер не зависал. */
public final class ShaftGenerator {
	private static final int ROWS_PER_TICK = 3;
	private static final int PLATFORM = 12;

	private ShaftGenerator() {
	}

	/** Площадка строится сразу, чтобы игроку было куда встать. */
	static void start(MinecraftServer server, ServerLevel mine) {
		for (int x = -PLATFORM; x <= PLATFORM; x++) {
			for (int z = -PLATFORM; z <= PLATFORM; z++) {
				int ring = Math.max(Math.abs(x), Math.abs(z));
				if (ring > Shaft.RADIUS) {
					set(mine, x, Shaft.SURFACE_Y, z, Blocks.SMOOTH_STONE);
				}
				if (ring == PLATFORM) {
					set(mine, x, Shaft.SURFACE_Y + 1, z, Blocks.GLASS);
					set(mine, x, Shaft.SURFACE_Y + 2, z, (x + z) % 4 == 0 ? Blocks.SEA_LANTERN : Blocks.GLASS);
				}
			}
		}
		ModData.setTeam(server, ModData.team(server).withNextRow(0));
	}

	private static int refillRow = -1;
	private static int refillCount;
	private static int wait;

	/** Пока все наверху, выработанные блоки восстанавливаются. Кто-то спустился — пауза. */
	private static void refill(MinecraftServer server, ServerLevel mine) {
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
			Layer layer = Layer.atRow(refillRow);
			for (int x = -wall; x <= wall; x++) {
				for (int z = -wall; z <= wall; z++) {
					BlockPos pos = new BlockPos(x, Shaft.SURFACE_Y - refillRow, z);
					if (mine.getBlockState(pos).isAir()) {
						mine.setBlock(pos, (random.nextFloat() < 0.04F ? ModContent.ORES : ModContent.BLOCKS).get(layer)
								.defaultBlockState(), Block.UPDATE_CLIENTS);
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

	static void tick(MinecraftServer server) {
		TeamData team = ModData.team(server);
		if (team.nextRow() > Shaft.FLOOR_ROW) {
			ServerLevel level = server.getLevel(DigToTheCenter.MINE);
			if (level != null) {
				refill(server, level);
			}
			return;
		}
		if (team.nextRow() < 0 || team.nextRow() > Shaft.FLOOR_ROW) {
			return;
		}
		ServerLevel mine = server.getLevel(DigToTheCenter.MINE);
		if (mine == null) {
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
		int wall = Shaft.RADIUS + 1;
		RandomSource random = mine.getRandom();
		for (int x = -wall; x <= wall; x++) {
			for (int z = -wall; z <= wall; z++) {
				boolean isWall = Math.abs(x) == wall || Math.abs(z) == wall;
				if (isWall) {
					// Светильники посередине стен, чтобы было видно забой.
					boolean lamp = row % 6 == 3 && (x == 0 || z == 0);
					set(mine, x, y, z, lamp ? Blocks.GLOWSTONE : Blocks.BEDROCK);
					continue;
				}
				BlockState state;
				if (row < Shaft.MINE_ROWS) {
					Layer layer = Layer.atRow(row);
					state = (random.nextFloat() < 0.04F ? ModContent.ORES : ModContent.BLOCKS).get(layer).defaultBlockState();
				} else if (row < Shaft.CHAMBER_ROW) {
					state = ModContent.BARRIER.defaultBlockState();
				} else if (row == Shaft.FLOOR_ROW) {
					state = Blocks.BEDROCK.defaultBlockState();
				} else if (row == Shaft.CORE_ROW && x == 0 && z == 0) {
					state = ModContent.CORE.defaultBlockState();
				} else {
					state = Blocks.AIR.defaultBlockState();
				}
				mine.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS);
			}
		}
	}

	private static void set(ServerLevel level, int x, int y, int z, Block block) {
		level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
	}
}
