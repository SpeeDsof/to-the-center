package dev.digtothecenter.game;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import dev.digtothecenter.core.Combo;
import dev.digtothecenter.core.Relic;
import dev.digtothecenter.data.ModData;

/** Комбо игроков и общая золотая лихорадка. Живут только пока работает сервер. */
final class Rush {
	private static final int EVERY = 20 * 180;
	private static final int LENGTH = 20 * 30;
	private static final Map<UUID, Combo> COMBOS = new HashMap<>();
	private static MinecraftServer owner;
	private static int untilRush = EVERY;
	private static int left;

	private Rush() {
	}

	private static void bind(MinecraftServer server) {
		if (owner != server) {
			owner = server;
			COMBOS.clear();
			untilRush = EVERY;
			left = 0;
		}
	}

	static void tick(MinecraftServer server) {
		bind(server);
		if (left > 0) {
			left--;
			return;
		}
		List<ServerPlayer> miners = server.getPlayerList().getPlayers().stream().filter(Travel::inMine).toList();
		if (miners.isEmpty() || --untilRush > 0) {
			return;
		}
		untilRush = EVERY;
		left = LENGTH;
		for (ServerPlayer player : miners) {
			Notify.event(player, "rush", 0xFFFFD447);
			player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.6F);
		}
	}

	/** Лихорадка по призу колеса. */
	static void start(MinecraftServer server) {
		bind(server);
		left = Math.max(left, LENGTH * 2);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Notify.event(player, "rush", 0xFFFFD447);
		}
	}

	/** Засчитывает удар и возвращает множитель монет за породу. */
	static double hit(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		bind(server);
		Combo combo = COMBOS.getOrDefault(player.getUUID(), Combo.NONE).hit(server.getTickCount());
		COMBOS.put(player.getUUID(), combo);
		double max = ModData.get(player).has(Relic.FRENZY) ? 4 : 2;
		return Combo.multiplier(combo.hits(), max) * (left > 0 ? 2 : 1);
	}

	static int combo(ServerPlayer player) {
		Combo combo = COMBOS.getOrDefault(player.getUUID(), Combo.NONE);
		return player.level().getServer().getTickCount() - combo.lastTick() <= Combo.WINDOW_TICKS ? combo.hits() : 0;
	}

	static int seconds() {
		return (left + 19) / 20;
	}
}
