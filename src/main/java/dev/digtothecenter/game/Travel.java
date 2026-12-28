package dev.digtothecenter.game;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import dev.digtothecenter.DigToTheCenter;
import dev.digtothecenter.content.ModContent;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.ToolTier;
import dev.digtothecenter.data.ModData;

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
		if (ModData.team(server).nextRow() < 0) {
			ShaftGenerator.start(server, mine);
		}
		if (!inMine(player)) {
			player.setAttached(ModData.RETURN_POS, player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
					? player.position() : null);
		}
		teleport(player, mine, 0.5, Shaft.SURFACE_Y + 1, 7.5);
		giveTool(player);
		return true;
	}

	/** Возврат в забой: на первый блок под центром шахты. */
	public static void toBottom(ServerPlayer player) {
		if (!inMine(player)) {
			return;
		}
		ServerLevel mine = player.level();
		for (int row = 0; row <= Shaft.FLOOR_ROW; row++) {
			BlockPos pos = new BlockPos(0, Shaft.SURFACE_Y - row, 0);
			if (!mine.getBlockState(pos).isAir()) {
				teleport(player, mine, 0.5, pos.getY() + 1, 0.5);
				return;
			}
		}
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

	/** Выдаёт лучший купленный инструмент, если его нет в инвентаре. */
	public static void giveTool(ServerPlayer player) {
		var item = ModContent.TOOLS.get(ToolTier.byIndex(ModData.get(player).tool()));
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			if (player.getInventory().getItem(i).is(item)) {
				return;
			}
		}
		if (!player.getInventory().add(new ItemStack(item))) {
			player.displayClientMessage(Component.translatable("message.digtothecenter.inventory_full"), false);
		}
	}
}
