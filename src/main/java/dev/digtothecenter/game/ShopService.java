package dev.digtothecenter.game;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.core.Economy;
import dev.digtothecenter.core.Upgrade;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

/** Все проверки покупок выполняются на сервере: клиенту не доверяем. */
public final class ShopService {
	private static final long MIN_BET = 10;
	private static final long MAX_BET = 1_000_000_000_000L;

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
			case "wheel" -> spin(player, arg);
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

	/** percent — доля баланса на ставку: 10, 50 или 100. */
	private static void spin(ServerPlayer player, int percent) {
		if (percent != 10 && percent != 50 && percent != 100) {
			return;
		}
		long balance = ModData.balance(player);
		long bet = Math.min(MAX_BET, balance / 100 * percent + balance % 100 * percent / 100);
		if (bet < MIN_BET) {
			notice(player, Component.translatable("shop.digtothecenter.small_bet", MIN_BET));
			return;
		}
		int multiplier = Economy.wheelMultiplier(player.getRandom().nextDouble());
		ModData.setBalance(player, balance - bet + bet * multiplier);
		notice(player, Component.translatable("shop.digtothecenter.wheel_result", bet, multiplier, bet * multiplier));
	}

	private static void notice(ServerPlayer player, Component text) {
		ServerPlayNetworking.send(player, new Payloads.Notice(text));
	}
}
