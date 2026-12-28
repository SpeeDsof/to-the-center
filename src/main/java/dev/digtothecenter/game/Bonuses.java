package dev.digtothecenter.game;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import dev.digtothecenter.core.Combo;

/** Комбо игроков и общая золотая лихорадка. Живут только пока работает сервер. */
final class Bonuses {
	private static final int RUSH_EVERY = 20 * 60 * 4;
	private static final int RUSH_LENGTH = 20 * 30;
	private static final Map<UUID, Combo> COMBOS = new HashMap<>();
	private static MinecraftServer owner;
	private static int untilRush = RUSH_EVERY;
	private static int rushLeft;

	private Bonuses() {
	}

	/** Новый мир в той же игре начинает с чистого листа. */
	private static void bind(MinecraftServer server) {
		if (owner != server) {
			owner = server;
			COMBOS.clear();
			untilRush = RUSH_EVERY;
			rushLeft = 0;
		}
	}

	static void tick(MinecraftServer server) {
		bind(server);
		if (rushLeft > 0) {
			rushLeft--;
			return;
		}
		if (server.getPlayerList().getPlayers().stream().noneMatch(Travel::inMine) || --untilRush > 0) {
			return;
		}
		untilRush = RUSH_EVERY;
		rushLeft = RUSH_LENGTH;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (Travel.inMine(player)) {
				player.displayClientMessage(Component.translatable("message.digtothecenter.rush"), false);
				player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.6F);
			}
		}
	}

	/** Засчитывает удар и возвращает множитель ценности добычи. */
	static double hit(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		bind(server);
		Combo combo = COMBOS.getOrDefault(player.getUUID(), Combo.NONE).hit(server.getTickCount());
		COMBOS.put(player.getUUID(), combo);
		return Combo.multiplier(combo.hits()) * (rushLeft > 0 ? 2 : 1);
	}

	static int combo(ServerPlayer player) {
		Combo combo = COMBOS.getOrDefault(player.getUUID(), Combo.NONE);
		return player.level().getServer().getTickCount() - combo.lastTick() <= Combo.WINDOW_TICKS ? combo.hits() : 0;
	}

	static int rushSeconds() {
		return (rushLeft + 19) / 20;
	}
}
