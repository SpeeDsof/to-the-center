package dev.digtothecenter.game;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.Site;
import dev.digtothecenter.core.Offering;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.core.PlayerData;
import dev.digtothecenter.core.Shaft;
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

	/** Всё добыто до инструмента с номером tool, способности — все — для проверки поздней игры. */
	public static void gear(ServerPlayer player, int tool) {
		var server = player.level().getServer();
		int mask = 0;
		for (Site site : Site.values()) {
			if (!site.forge() || site.tool.ordinal() <= tool) {
				mask |= site.bit();
			}
		}
		ModData.setTeam(server, ModData.team(server).withClaimed(mask));
		Sites.apply(server);
	}

	public static void shards(ServerPlayer player) {
		var server = player.level().getServer();
		int mask = ModData.team(server).claimed();
		for (Site site : Site.of(ModData.team(server).opened())) {
			mask |= site.bit();
		}
		ModData.setTeam(server, ModData.team(server).withClaimed(mask));
		Sites.apply(server);
		ModData.setTeam(server, ModData.team(server).withShards(3));
		Zone zone = Zone.byIndex(ModData.team(server).opened());
		PlayerData data = ModData.get(player).deposit();
		for (int i = 0; i < 3; i++) {
			data = data.collect(zone.common(), Offering.COMMON).deposit().collect(zone.rare(), Offering.RARE).deposit();
		}
		ModData.set(player, data);
	}

	/** Телепорт к постаменту зоны (0 или 1) и вызов стража. Возвращает позицию постамента. */
	public static BlockPos site(ServerPlayer player, int zone, int index) {
		var server = player.level().getServer();
		var vault = ShaftGenerator.layout(ModData.team(server).seed(), zone).vaults().get(index);
		BlockPos pos = new BlockPos(vault.x(), Shaft.yOf(zone * Shaft.ZONE_HEIGHT + vault.row()), vault.z());
		Travel.teleport(player, player.level(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5, 180);
		return pos;
	}

	/** Сильный удар по Хранителю, если щит снят. */
	public static void coreHit(ServerPlayer player) {
		Boss.hit(player, Ability.BLACK_HOLE);
	}

	public static void relic(ServerPlayer player) {
		ModData.set(player, ModData.get(player).addPick(new java.util.Random()));
	}
}
