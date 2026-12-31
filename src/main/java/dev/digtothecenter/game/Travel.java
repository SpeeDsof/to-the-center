package dev.digtothecenter.game;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.DrillItem;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Tool;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;

public final class Travel {
	private static final Vec3 CAMP = new Vec3(0.5, Shaft.SURFACE_Y + 1, 11.5);

	private Travel() {
	}

	public static boolean inMine(ServerPlayer player) {
		return player.level().dimension() == DigToTheCenter.MINE;
	}

	/** В лагере: можно торговать. */
	public static boolean atCamp(ServerPlayer player) {
		return inMine(player) && player.getY() >= Shaft.SURFACE_Y && player.position().distanceToSqr(CAMP) <= 20 * 20;
	}

	public static boolean atWheel(ServerPlayer player) {
		return inMine(player) && player.position().distanceToSqr(Decor.WHEEL.getCenter()) <= 8 * 8;
	}

	public static boolean toSurface(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		ServerLevel mine = server.getLevel(DigToTheCenter.MINE);
		if (mine == null) {
			player.displayClientMessage(Component.translatable("message.digtothecenter.no_mine"), false);
			return false;
		}
		if (ModData.team(server).needsBuild()) {
			ShaftGenerator.start(server, mine);
		}
		if (!inMine(player)) {
			player.setAttached(ModData.RETURN_POS, player.level().dimension() == Level.OVERWORLD ? player.position() : null);
		} else if (player.getY() < Shaft.SURFACE_Y) {
			player.setAttached(ModData.FACE_POS, player.position());
		}
		teleport(player, mine, CAMP.x, CAMP.y, CAMP.z, 180);
		giveTool(player);
		return true;
	}

	/** Обратно в забой, откуда поднялись. */
	static void toFace(ServerPlayer player) {
		Vec3 face = player.getAttached(ModData.FACE_POS);
		if (inMine(player) && face != null) {
			teleport(player, player.level(), face.x, face.y, face.z, 0);
		}
	}

	/** Лифт к началу зоны (6 — арена). Доступны только открытые зоны. */
	static void lift(ServerPlayer player, int zone) {
		TeamData team = ModData.team(player.level().getServer());
		if (!inMine(player) || zone < 0 || zone > team.opened() || team.nextRow() <= Shaft.FLOOR_ROW) {
			return;
		}
		ServerLevel mine = player.level();
		int row = zone * Shaft.ZONE_HEIGHT;
		if (zone == 6) {
			row = Shaft.FLOOR_ROW - 1;
			teleport(player, mine, 0.5, Shaft.yOf(row), 4.5, 180);
			return;
		}
		// Первый твёрдый блок в центре начиная с верха зоны.
		while (row < zone * Shaft.ZONE_HEIGHT + Shaft.ZONE_MINE && mine.getBlockState(new BlockPos(0, Shaft.yOf(row), 0)).isAir()) {
			row++;
		}
		for (int h = 0; h < 2; h++) {
			mine.setBlock(new BlockPos(0, Shaft.yOf(row) + 1 + h, 0), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		teleport(player, mine, 0.5, Shaft.yOf(row) + 1, 0.5, 0);
	}

	public static void leave(ServerPlayer player) {
		if (!inMine(player)) {
			return;
		}
		Vec3 back = player.getAttached(ModData.RETURN_POS);
		if (back == null) {
			player.displayClientMessage(Component.translatable("message.digtothecenter.no_return"), false);
			return;
		}
		teleport(player, player.level().getServer().overworld(), back.x, back.y, back.z, 0);
	}

	static void teleport(ServerPlayer player, ServerLevel level, double x, double y, double z, float yaw) {
		player.fallDistance = 0;
		player.teleportTo(level, x, y, z, Set.of(), yaw, 0.0F, true);
	}

	/** В инвентаре ровно один инструмент — лучший купленный. */
	static void giveTool(ServerPlayer player) {
		Tool tool = Tool.byIndex(ModData.get(player).tool());
		var item = ModContent.TOOLS.get(tool);
		var inventory = player.getInventory();
		int slot = -1;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).getItem() instanceof DrillItem) {
				if (slot < 0) {
					slot = i;
				} else {
					inventory.setItem(i, ItemStack.EMPTY);
				}
			}
		}
		if (slot >= 0) {
			if (!inventory.getItem(slot).is(item)) {
				inventory.setItem(slot, new ItemStack(item));
			}
		} else if (!inventory.add(new ItemStack(item))) {
			player.displayClientMessage(Component.translatable("message.digtothecenter.inventory_full"), false);
		}
	}
}
