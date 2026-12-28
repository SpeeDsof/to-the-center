package dev.digtothecenter.game;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Shaft;

/** Постройки на площадке: лавка приёмщика и колесо фортуны. */
final class Decor {
	private static final int Y = Shaft.SURFACE_Y + 1;
	static final BlockPos WHEEL = new BlockPos(-4, Y + 1, 10);

	private Decor() {
	}

	static void ensure(ServerLevel level) {
		if (level.getBlockState(WHEEL).is(ModContent.WHEEL)) {
			return;
		}
		// Колесо на пьедестале.
		set(level, -4, Y, 10, Blocks.QUARTZ_PILLAR);
		set(level, -4, Y + 1, 10, ModContent.WHEEL);
		for (int x : new int[] {-6, -2}) {
			set(level, x, Y, 10, Blocks.GOLD_BLOCK);
			set(level, x, Y + 1, 10, Blocks.SEA_LANTERN);
		}
		// Лавка с полосатой крышей.
		for (int x : new int[] {2, 6}) {
			for (int z : new int[] {8, 10}) {
				for (int h = 0; h < 3; h++) {
					set(level, x, Y + h, z, Blocks.OAK_FENCE);
				}
			}
		}
		for (int x = 2; x <= 6; x++) {
			for (int z = 8; z <= 10; z++) {
				set(level, x, Y + 3, z, x == 4 && z == 9 ? Blocks.SEA_LANTERN : x % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
			}
		}
		set(level, 3, Y, 8, Blocks.BARREL);
		set(level, 5, Y, 8, Blocks.BARREL);
	}

	private static void set(ServerLevel level, int x, int y, int z, Block block) {
		level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_ALL);
	}
}
