package dev.digtothecenter.game;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.core.Economy;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Upgrade;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.data.TeamData;
import dev.digtothecenter.net.Payloads;

/** Все проверки покупок выполняются на сервере: клиенту не доверяем. */
public final class ShopService {
	private static final long MIN_BET = 10;
	private static final long MAX_BET = 1_000_000_000_000L;

	private static final Map<UUID, Integer> LAST_SPIN = new HashMap<>();
	private static MinecraftServer lastRefresh;
	private static int refreshTick;

	private ShopService() {
	}

	public static void handle(ServerPlayer player, String action, int arg) {
		if (!Travel.inMine(player) || !player.isAlive() || player.isSpectator()) {
			return;
		}
		if (action.equals("surface")) {
			Travel.toSurface(player);
			return;
		}
		if (action.equals("wheel")) {
			spin(player, arg);
			return;
		}
		if (!Travel.atShop(player)) {
			notice(player, Component.translatable("message.digtothecenter.too_far"));
			return;
		}
		switch (action) {
			case "sell" -> {
				long before = ModData.balance(player);
				apply(player, Economy.sell(ModData.get(player), before), "sold", "nothing_to_sell");
			}
			case "upgrade" -> {
				if (arg >= 0 && arg < Upgrade.values().length) {
					apply(player, Economy.buyUpgrade(ModData.get(player), ModData.balance(player), Upgrade.values()[arg]),
							"bought", "cannot_buy");
				}
			}
			case "tool" -> {
				apply(player, Economy.buyNextTool(ModData.get(player), ModData.balance(player)), "bought", "cannot_buy");
				Travel.giveTool(player);
			}
			case "refresh" -> refresh(player);
			case "descend" -> Travel.toBottom(player);
			default -> {
			}
		}
	}

	private static void apply(ServerPlayer player, Economy.Result result, String ok, String fail) {
		if (!result.ok()) {
			notice(player, Component.translatable("shop.digtothecenter." + fail));
			return;
		}
		ModData.set(player, result.data());
		ModData.setBalance(player, result.balance());
		player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.0F);
		notice(player, Component.translatable("shop.digtothecenter." + ok));
	}

	/** Восстанавливает все слои, чтобы деньги не заканчивались. Нельзя, пока кто-то внизу. */
	private static void refresh(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		int now = server.getTickCount();
		if (lastRefresh != null && lastRefresh == server && now - refreshTick < 1200) {
			notice(player, Component.translatable("shop.digtothecenter.refresh_wait", (1200 - now + refreshTick) / 20));
			return;
		}
		boolean someoneBelow = player.level().players().stream().anyMatch(p -> p.getY() < Shaft.SURFACE_Y);
		if (someoneBelow) {
			notice(player, Component.translatable("shop.digtothecenter.refresh_busy"));
			return;
		}
		lastRefresh = server;
		refreshTick = now;
		TeamData team = ModData.team(server);
		ModData.setTeam(server, new TeamData(0, 0, false, team.money()));
		notice(player, Component.translatable("shop.digtothecenter.refreshed"));
	}

	/** percent — доля баланса на ставку: 10, 25, 50 или 100. */
	private static void spin(ServerPlayer player, int percent) {
		if (percent != 10 && percent != 25 && percent != 50 && percent != 100) {
			return;
		}
		if (!Travel.atWheel(player)) {
			return;
		}
		int now = player.level().getServer().getTickCount();
		Integer last = LAST_SPIN.get(player.getUUID());
		if (last != null && now >= last && now - last < 80) {
			return;
		}
		long balance = ModData.balance(player);
		long bet = Math.min(MAX_BET, balance / 100 * percent + balance % 100 * percent / 100);
		if (bet < MIN_BET) {
			notice(player, Component.translatable("shop.digtothecenter.small_bet", MIN_BET));
			return;
		}
		LAST_SPIN.put(player.getUUID(), now);
		int sector = player.getRandom().nextInt(Economy.wheelSize());
		long win = bet * Economy.wheelMultiplier(sector);
		ModData.setBalance(player, balance - bet + win);
		ServerPlayNetworking.send(player, new Payloads.WheelResult(sector, bet, win));
	}

	private static void notice(ServerPlayer player, Component text) {
		ServerPlayNetworking.send(player, new Payloads.Notice(text));
	}
}
