package dev.digtothecenter.game;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.Shaft;

/** Лагерь старателей: летающий остров с копром над шахтой, лавкой, колесом и выставкой руд. */
final class Decor {
	private static final int FLOOR = Shaft.SURFACE_Y;
	private static final int Y = FLOOR + 1;
	private static final int ISLAND = 25;
	static final BlockPos WHEEL = new BlockPos(-6, Y + 1, 14);
	static final BlockPos SHOPKEEPER = new BlockPos(5, Y, 13);

	private Decor() {
	}

	static void ensure(ServerLevel level) {
		if (!level.getBlockState(WHEEL).is(ModContent.WHEEL) || !level.getBlockState(SHOPKEEPER).is(ModContent.SHOPKEEPER)) {
			stage(level);
			stall(level);
		}
	}

	static void build(ServerLevel level) {
		island(level);
		headframe(level);
		stage(level);
		stall(level);
		museum(level);
		camp(level);
	}

	private static void island(ServerLevel level) {
		int hole = Shaft.RADIUS + 1;
		for (int x = -ISLAND; x <= ISLAND; x++) {
			for (int z = -ISLAND; z <= ISLAND; z++) {
				// Старые постройки над площадкой убираются.
				for (int h = 0; h < 14; h++) {
					set(level, x, Y + h, z, Blocks.AIR);
				}
				int ring = Math.max(Math.abs(x), Math.abs(z));
				double distance = Math.hypot(x, z);
				if (ring <= Shaft.RADIUS) {
					continue;
				}
				if (distance > ISLAND) {
					set(level, x, FLOOR, z, Blocks.AIR);
					continue;
				}
				int noise = Math.floorMod(x * 734287 + z * 912271, 17);
				Block top = ring == hole ? Blocks.POLISHED_BLACKSTONE
						: Math.abs(x) <= 1 || Math.abs(z) <= 1 ? Blocks.DIRT_PATH
						: noise < 2 ? Blocks.COARSE_DIRT : noise == 2 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
				set(level, x, FLOOR, z, top);
				if (ring <= hole) {
					continue;
				}
				int depth = 1 + (int) ((ISLAND - distance) * 0.8) + noise % 3;
				for (int d = 1; d <= depth; d++) {
					set(level, x, FLOOR - d, z, d < 3 ? Blocks.DIRT : d < 7 ? Blocks.STONE : Blocks.DEEPSLATE);
				}
				if (distance > ISLAND - 1.2) {
					set(level, x, Y, z, Blocks.SPRUCE_FENCE);
					if (noise % 5 == 0) {
						set(level, x, Y + 1, z, Blocks.LANTERN);
					}
				}
			}
		}
	}

	/** Копёр: четыре опоры и фонарь над стволом. */
	private static void headframe(ServerLevel level) {
		for (int x : new int[] {-9, 9}) {
			for (int z : new int[] {-9, 9}) {
				for (int h = 0; h < 8; h++) {
					set(level, x, Y + h, z, Blocks.SPRUCE_LOG);
				}
				set(level, x, Y + 9, z, Blocks.LANTERN);
			}
		}
		for (int i = -9; i <= 9; i++) {
			set(level, i, Y + 8, -9, Blocks.SPRUCE_PLANKS);
			set(level, i, Y + 8, 9, Blocks.SPRUCE_PLANKS);
			set(level, -9, Y + 8, i, Blocks.SPRUCE_PLANKS);
			set(level, 9, Y + 8, i, Blocks.SPRUCE_PLANKS);
			set(level, i, Y + 9, 0, Blocks.DARK_OAK_PLANKS);
		}
		set(level, 0, Y + 10, 0, Blocks.SEA_LANTERN);
	}

	private static void stage(ServerLevel level) {
		for (int x = -9; x <= -3; x++) {
			for (int z = 11; z <= 15; z++) {
				set(level, x, FLOOR, z, (x + z) % 2 == 0 ? Blocks.PURPUR_BLOCK : Blocks.POLISHED_BLACKSTONE);
			}
		}
		set(level, -6, Y, 14, Blocks.QUARTZ_PILLAR);
		set(level, -6, Y + 1, 14, ModContent.WHEEL);
		for (int x : new int[] {-9, -3}) {
			set(level, x, Y, 14, Blocks.GOLD_BLOCK);
			set(level, x, Y + 1, 14, Blocks.PURPUR_PILLAR);
			set(level, x, Y + 2, 14, Blocks.PURPUR_PILLAR);
			set(level, x, Y + 3, 14, Blocks.SEA_LANTERN);
		}
	}

	private static void stall(ServerLevel level) {
		for (int x = 3; x <= 8; x++) {
			for (int z = 11; z <= 15; z++) {
				set(level, x, FLOOR, z, Blocks.SPRUCE_PLANKS);
				for (int h = 0; h < 3; h++) {
					set(level, x, Y + h, z, z == 15 ? Blocks.SPRUCE_PLANKS : Blocks.AIR);
				}
				set(level, x, Y + 3, z, x % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
			}
		}
		for (int x : new int[] {3, 8}) {
			for (int h = 0; h < 3; h++) {
				set(level, x, Y + h, 11, Blocks.SPRUCE_FENCE);
			}
		}
		set(level, 3, Y, 14, Blocks.BARREL);
		set(level, 3, Y + 1, 14, Blocks.LANTERN);
		set(level, 8, Y, 14, Blocks.ANVIL);
		set(level, 8, Y, 13, Blocks.BLAST_FURNACE);
		set(level, 8, Y + 1, 13, Blocks.RAW_GOLD_BLOCK);
		set(level, 4, Y + 1, 15, Blocks.GLOWSTONE);
		set(level, 7, Y + 1, 15, Blocks.GLOWSTONE);
		for (int x = 4; x <= 6; x++) {
			set(level, x, Y, 11, ModContent.COUNTER);
		}
		set(level, SHOPKEEPER.getX(), SHOPKEEPER.getY(), SHOPKEEPER.getZ(), ModContent.SHOPKEEPER);
	}

	/** Постаменты с образцами всех руд вдоль северного края. */
	private static void museum(ServerLevel level) {
		for (Ore ore : Ore.values()) {
			int x = -12 + ore.ordinal() * 2 + (ore.ordinal() >= 6 ? 2 : 0);
			set(level, x, Y, -16, Blocks.POLISHED_ANDESITE);
			set(level, x, Y + 1, -16, ModContent.ORES.get(ore));
		}
	}

	private static void camp(ServerLevel level) {
		set(level, 15, Y, 2, Blocks.CAMPFIRE);
		set(level, 15, Y, 4, Blocks.STRIPPED_SPRUCE_LOG);
		set(level, 17, Y, 2, Blocks.STRIPPED_SPRUCE_LOG);
		set(level, -16, Y, 2, Blocks.CRAFTING_TABLE);
		set(level, -16, Y, 3, Blocks.BARREL);
		set(level, -17, Y, 3, Blocks.BARREL);
		set(level, -16, Y + 1, 3, Blocks.LANTERN);
		for (int[] tree : new int[][] {{-17, -11}, {17, -11}, {-15, 15}, {16, 14}}) {
			BlockState leaves = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
			for (int h = 2; h <= 6; h++) {
				int r = h >= 5 ? 1 : 2;
				for (int x = -r; x <= r; x++) {
					for (int z = -r; z <= r; z++) {
						if (Math.abs(x) + Math.abs(z) <= r) {
							level.setBlock(new BlockPos(tree[0] + x, Y + h, tree[1] + z), leaves, Block.UPDATE_ALL);
						}
					}
				}
			}
			for (int h = 0; h < 6; h++) {
				set(level, tree[0], Y + h, tree[1], Blocks.SPRUCE_LOG);
			}
		}
	}

	private static void set(ServerLevel level, int x, int y, int z, Block block) {
		level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), Block.UPDATE_ALL);
	}
}
