package dev.digtothecenter.game;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.Forge;
import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.Wheel;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.net.Payloads;

/** Команды из интерфейса. Все проверки на сервере: клиенту не доверяем. */
public final class Actions {
	private static final long MIN_BET = 10;
	private static final Map<UUID, Integer> LAST_SPIN = new HashMap<>();

	private Actions() {
	}

	public static void handle(ServerPlayer player, String action, int arg) {
		if (!Travel.inMine(player) || !player.isAlive() || player.isSpectator()) {
			return;
		}
		switch (action) {
			case "surface" -> Travel.toSurface(player);
			case "face" -> Travel.toFace(player);
			case "cast" -> {
				if (arg >= 0 && arg < Ability.values().length) {
					MineActions.cast(player, Ability.values()[arg]);
				}
			}
			case "pick" -> ModData.set(player, ModData.get(player).pick(arg, new java.util.Random()));
			case "wheel" -> spin(player, arg);
			default -> camp(player, action, arg);
		}
	}

	/** Действия, доступные только в лагере. */
	private static void camp(ServerPlayer player, String action, int arg) {
		if (!Travel.atCamp(player)) {
			notice(player, Component.translatable("message.digtothecenter.too_far"));
			return;
		}
		var data = ModData.get(player);
		long balance = ModData.balance(player);
		switch (action) {
			case "sell" -> {
				int opened = ModData.team(player.level().getServer()).opened();
				apply(player, arg >= 0 && arg < Ore.values().length ? Forge.sell(data, balance, Ore.values()[arg], opened)
						: Forge.sellAll(data, balance, opened), "sold");
			}
			case "tool" -> {
				apply(player, Forge.buyTool(data, balance), "bought");
				Travel.giveTool(player);
			}
			case "gear" -> {
				if (arg >= 0 && arg < Gear.values().length) {
					apply(player, Forge.buyGear(data, balance, Gear.values()[arg]), "bought");
				}
			}
			case "ability" -> {
				if (arg >= 0 && arg < Ability.values().length) {
					apply(player, Forge.buyAbility(data, balance, Ability.values()[arg]), "bought");
				}
			}
			case "lift" -> Travel.lift(player, arg);
			default -> {
			}
		}
	}

	private static void apply(ServerPlayer player, Forge.Result result, String ok) {
		if (!result.ok()) {
			notice(player, Component.translatable("shop.digtothecenter.cannot"));
			return;
		}
		ModData.set(player, result.data());
		ModData.setBalance(player, result.balance());
		player.level().playSound(null, player.blockPosition(),
				ok.equals("sold") ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 1.2F);
		notice(player, Component.translatable("shop.digtothecenter." + ok));
	}

	/** percent — доля баланса на ставку: 10, 25, 50 или 100. */
	private static void spin(ServerPlayer player, int percent) {
		if (percent != 10 && percent != 25 && percent != 50 && percent != 100 || !Travel.atWheel(player)) {
			return;
		}
		int now = player.level().getServer().getTickCount();
		Integer last = LAST_SPIN.get(player.getUUID());
		if (last != null && now >= last && now - last < 80) {
			return;
		}
		long balance = ModData.balance(player);
		long bet = balance / 100 * percent + balance % 100 * percent / 100;
		if (bet < MIN_BET) {
			notice(player, Component.translatable("shop.digtothecenter.small_bet", MIN_BET));
			return;
		}
		LAST_SPIN.put(player.getUUID(), now);
		int sector = player.getRandom().nextInt(Wheel.size());
		long win = bet * Wheel.multiplier(sector);
		ModData.setBalance(player, balance - bet + win);
		ServerPlayNetworking.send(player, new Payloads.WheelResult(sector, bet, win));
	}

	private static void notice(ServerPlayer player, Component text) {
		ServerPlayNetworking.send(player, new Payloads.Notice(text));
	}
}
