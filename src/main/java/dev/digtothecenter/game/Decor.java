package dev.digtothecenter.game;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.Shaft;

/** Лагерь старателей: летающий остров с копром над шахтой, лавкой, колесом и выставкой руд. */
final class Decor {
	private static final int FLOOR = Shaft.SURFACE_Y;
	private static final int Y = FLOOR + 1;
	private static final int ISLAND = 19;
	static final BlockPos WHEEL = new BlockPos(-4, Y + 1, 10);
	private static final BlockPos SHOPKEEPER = new BlockPos(4, Y, 9);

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
		for (int x : new int[] {-6, 6}) {
			for (int z : new int[] {-6, 6}) {
				for (int h = 0; h < 8; h++) {
					set(level, x, Y + h, z, Blocks.SPRUCE_LOG);
				}
				set(level, x, Y + 9, z, Blocks.LANTERN);
			}
		}
		for (int i = -6; i <= 6; i++) {
			set(level, i, Y + 8, -6, Blocks.SPRUCE_PLANKS);
			set(level, i, Y + 8, 6, Blocks.SPRUCE_PLANKS);
			set(level, -6, Y + 8, i, Blocks.SPRUCE_PLANKS);
			set(level, 6, Y + 8, i, Blocks.SPRUCE_PLANKS);
			set(level, i, Y + 9, 0, Blocks.DARK_OAK_PLANKS);
		}
		set(level, 0, Y + 10, 0, Blocks.SEA_LANTERN);
	}

	private static void stage(ServerLevel level) {
		for (int x = -7; x <= -1; x++) {
			for (int z = 7; z <= 11; z++) {
				set(level, x, FLOOR, z, (x + z) % 2 == 0 ? Blocks.PURPUR_BLOCK : Blocks.POLISHED_BLACKSTONE);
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
	}

	private static void stall(ServerLevel level) {
		for (int x = 2; x <= 6; x++) {
			for (int z = 8; z <= 11; z++) {
				set(level, x, FLOOR, z, Blocks.SPRUCE_PLANKS);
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

	/** Постаменты с образцами всех слоёв вдоль северного края. */
	private static void museum(ServerLevel level) {
		int i = 0;
		for (Layer layer : Layer.values()) {
			int x = -10 + i * 3 - (i > 3 ? 1 : 0);
			set(level, x, Y, -12, Blocks.POLISHED_ANDESITE);
			set(level, x, Y + 1, -12, ModContent.ORES.get(layer));
			i++;
		}
	}

	private static void camp(ServerLevel level) {
		set(level, 12, Y, 2, Blocks.CAMPFIRE);
		set(level, 12, Y, 4, Blocks.STRIPPED_SPRUCE_LOG);
		set(level, 14, Y, 2, Blocks.STRIPPED_SPRUCE_LOG);
		set(level, -12, Y, 2, Blocks.CRAFTING_TABLE);
		set(level, -12, Y, 3, Blocks.BARREL);
		set(level, -13, Y, 3, Blocks.BARREL);
		set(level, -12, Y + 1, 3, Blocks.LANTERN);
		for (int[] tree : new int[][] {{-13, -8}, {13, -8}, {-11, 12}, {12, 11}}) {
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
