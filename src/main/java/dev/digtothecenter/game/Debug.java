package dev.digtothecenter.game;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.Offering;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Tool;
import dev.digtothecenter.data.ModData;

/** Команды оператора для проверки: прыжок в зону, выдача предметов. Используются и в автотестах. */
public final class Debug {
	private Debug() {
	}

	/** Открывает печати до зоны и переносит игрока в неё: в забой или в зал. */
	public static void zone(ServerPlayer player, int zone, boolean hall) {
		var server = player.level().getServer();
		if (ModData.team(server).needsBuild() || !Travel.inMine(player)) {
			return;
		}
		ModData.setTeam(server, ModData.team(server).withOpened(Math.clamp(zone, 0, 6)));
		if (zone >= 6) {
			Travel.lift(player, 6);
			return;
		}
		if (hall) {
			Travel.teleport(player, player.level(), 0.5, Shaft.yOf(Shaft.altarRow(zone)), 5.5, 180);
		} else {
			// Вырубленный кармашек посреди забоя, чтобы осмотреться.
			int row = zone * Shaft.ZONE_HEIGHT + 12;
			for (int x = -3; x <= 3; x++) {
				for (int z = -3; z <= 3; z++) {
					for (int h = 0; h < 4; h++) {
						player.level().setBlock(new BlockPos(x, Shaft.yOf(row) + h, z),
								net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
					}
				}
			}
			Travel.teleport(player, player.level(), 0.5, Shaft.yOf(row), 2.5, 180);
		}
	}

	/** Всё куплено — для проверки поздней игры. */
	public static void gear(ServerPlayer player, int tool) {
		PlayerData data = ModData.get(player).withTool(Math.clamp(tool, 0, Tool.values().length - 1));
		for (Ability a : Ability.values()) {
			if (data.ability(a) == 0) {
				data = data.levelUp(a);
			}
		}
		ModData.set(player, data);
		Travel.giveTool(player);
	}

	public static void shards(ServerPlayer player) {
		var server = player.level().getServer();
		ModData.setTeam(server, ModData.team(server).withShards(3));
		Zone zone = Zone.byIndex(ModData.team(server).opened());
		PlayerData data = ModData.get(player).deposit();
		for (int i = 0; i < 3; i++) {
			data = data.collect(zone.common(), Offering.COMMON).deposit().collect(zone.rare(), Offering.RARE).deposit();
		}
		ModData.set(player, data);
	}

	/** Сильный удар по Ядру, если щит снят. */
	public static void coreHit(ServerPlayer player) {
		Boss.hit(player, Ability.BLACK_HOLE);
	}

	public static void relic(ServerPlayer player) {
		ModData.set(player, ModData.get(player).addPick(new java.util.Random()));
	}
}
