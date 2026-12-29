package dev.digtothecenter.game;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Shaft;

/** Постройки на площадке: лавка торговца, колесо фортуны и дорожки. */
final class Decor {
	private static final int Y = Shaft.SURFACE_Y + 1;
	static final BlockPos WHEEL = new BlockPos(-4, Y + 1, 10);
	private static final BlockPos SHOPKEEPER = new BlockPos(4, Y, 9);

	private Decor() {
	}

	static void ensure(ServerLevel level) {
		if (level.getBlockState(WHEEL).is(ModContent.WHEEL) && level.getBlockState(SHOPKEEPER).is(ModContent.SHOPKEEPER)) {
			return;
		}
		int floor = Shaft.SURFACE_Y;
		// Окантовка шахты и дорожки к лавке и колесу.
		for (int i = -6; i <= 6; i++) {
			set(level, i, floor, -6, Blocks.POLISHED_BLACKSTONE);
			set(level, i, floor, 6, Blocks.POLISHED_BLACKSTONE);
			set(level, -6, floor, i, Blocks.POLISHED_BLACKSTONE);
			set(level, 6, floor, i, Blocks.POLISHED_BLACKSTONE);
		}
		for (int x : new int[] {-6, 6}) {
			for (int z : new int[] {-6, 6}) {
				set(level, x, Y, z, Blocks.POLISHED_BLACKSTONE_WALL);
				set(level, x, Y + 1, z, Blocks.LANTERN);
			}
		}
		// Сцена колеса: пурпурный ковёр, пьедестал и колонны с огнями.
		for (int x = -7; x <= -1; x++) {
			for (int z = 7; z <= 11; z++) {
				set(level, x, floor, z, (x + z) % 2 == 0 ? Blocks.PURPUR_BLOCK : Blocks.POLISHED_BLACKSTONE);
			}
		}
		set(level, -4, Y, 10, Blocks.QUARTZ_PILLAR);
		set(level, -4, Y + 1, 10, ModContent.WHEEL);
		for (int x : new int[] {-7, -1}) {
			set(level, x, Y, 10, Blocks.GOLD_BLOCK);
			set(level, x, Y + 1, 10, Blocks.PURPUR_PILLAR);
			set(level, x, Y + 2, 10, Blocks.PURPUR_PILLAR);
			set(level, x, Y + 3, 10, Blocks.SEA_LANTERN);
		}
		// Лавка с полосатой крышей.
		for (int x = 2; x <= 6; x++) {
			for (int z = 8; z <= 11; z++) {
				set(level, x, floor, z, Blocks.SPRUCE_PLANKS);
				for (int h = 0; h < 3; h++) {
					set(level, x, Y + h, z, z == 11 ? Blocks.SPRUCE_PLANKS : Blocks.AIR);
				}
				set(level, x, Y + 3, z, x % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
			}
		}
		for (int x : new int[] {2, 6}) {
			for (int h = 0; h < 3; h++) {
				set(level, x, Y + h, 8, Blocks.SPRUCE_FENCE);
			}
		}
		set(level, 2, Y, 10, Blocks.BARREL);
		set(level, 2, Y + 1, 10, Blocks.LANTERN);
		set(level, 6, Y, 10, Blocks.BARREL);
		set(level, 6, Y + 1, 10, Blocks.RAW_GOLD_BLOCK);
		set(level, 3, Y + 1, 11, Blocks.GLOWSTONE);
		set(level, 5, Y + 1, 11, Blocks.GLOWSTONE);
		for (int x = 3; x <= 5; x++) {
			set(level, x, Y, 8, ModContent.COUNTER);
		}
		set(level, SHOPKEEPER.getX(), SHOPKEEPER.getY(), SHOPKEEPER.getZ(), ModContent.SHOPKEEPER);
	}

	private static void set(ServerLevel level, int x, int y, int z, Block block) {
		level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_ALL);
	}
}
