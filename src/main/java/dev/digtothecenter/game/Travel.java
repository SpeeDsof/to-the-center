package dev.digtothecenter.game;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.MineToolItem;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Layer;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;

public final class Travel {
	private Travel() {
	}

	public static boolean inMine(ServerPlayer player) {
		return player.level().dimension() == DigToTheCenter.MINE;
	}

	/** Игрок на поверхности рядом с приёмщиком. */
	public static boolean atShop(ServerPlayer player) {
		return inMine(player) && player.getY() >= Shaft.SURFACE_Y
				&& player.position().distanceToSqr(0.5, Shaft.SURFACE_Y + 1, 9.5) <= 12 * 12;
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
			ShaftGenerator.start(server, mine, ModData.team(server).era());
		}
		if (!inMine(player)) {
			player.setAttached(ModData.RETURN_POS, player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
					? player.position() : null);
		}
		teleport(player, mine, 0.5, Shaft.SURFACE_Y + 1, 7.5);
		giveTool(player);
		return true;
	}

	/** Лифт: вырубает карман в начале слоя и ставит туда игрока. index == число слоёв — дно у барьера. */
	public static boolean lift(ServerPlayer player, int index) {
		if (!inMine(player) || index < 0 || index > Layer.values().length) {
			return false;
		}
		int target = index == Layer.values().length ? Shaft.MINE_ROWS - 3 : index * Shaft.LAYER_HEIGHT;
		int tier = index == Layer.values().length ? Layer.BARRIER_TIER : Layer.values()[index].requiredTier();
		TeamData team = ModData.team(player.level().getServer());
		if (ModData.get(player).tool() < tier || team.deepest() < target || team.nextRow() <= Shaft.FLOOR_ROW) {
			return false;
		}
		ServerLevel mine = player.level();
		for (int row = target; row < target + 3; row++) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					mine.setBlock(new BlockPos(x, Shaft.SURFACE_Y - row, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
				}
			}
		}
		teleport(player, mine, 0.5, Shaft.SURFACE_Y - (target + 3) + 1, 0.5);
		return true;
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
		teleport(player, player.level().getServer().overworld(), back.x, back.y, back.z);
	}

	private static void teleport(ServerPlayer player, ServerLevel level, double x, double y, double z) {
		player.fallDistance = 0;
		player.teleportTo(level, x, y, z, Set.of(), 0.0F, 0.0F, true);
	}

	/** Убирает все инструменты шахты из инвентаря (перерождение). */
	static void takeTools(ServerPlayer player) {
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).getItem() instanceof MineToolItem) {
				inventory.setItem(i, ItemStack.EMPTY);
			}
		}
	}

	/** Лучшая купленная копалка и все купленные гаджеты; устаревшие копалки убираются. */
	public static void giveTool(ServerPlayer player) {
		int owned = ModData.get(player).tool();
		ToolTier digger = ToolTier.SCOOP;
		for (ToolTier t : ToolTier.values()) {
			if (t.ordinal() <= owned && t.digs()) {
				digger = t;
			}
		}
		var inventory = player.getInventory();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			if (inventory.getItem(i).getItem() instanceof MineToolItem tool && tool.tier().digs() && tool.tier() != digger) {
				inventory.setItem(i, ItemStack.EMPTY);
			}
		}
		for (ToolTier t : ToolTier.values()) {
			if (t.ordinal() > owned || (t.digs() && t != digger)) {
				continue;
			}
			var item = ModContent.TOOLS.get(t);
			boolean has = false;
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				has |= inventory.getItem(i).is(item);
			}
			if (!has && !inventory.add(new ItemStack(item))) {
				player.displayClientMessage(Component.translatable("message.digtothecenter.inventory_full"), false);
			}
		}
	}
}
