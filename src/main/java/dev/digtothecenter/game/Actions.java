package dev.digtothecenter.game;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import dev.digtothecenter.core.Ability;
import dev.digtothecenter.core.Forge;
import dev.digtothecenter.core.Gear;
import dev.digtothecenter.core.Ore;
import dev.digtothecenter.core.Shaft;
import dev.digtothecenter.core.Wheel;
import dev.digtothecenter.core.Zone;
import dev.digtothecenter.data.ModData;
import dev.digtothecenter.mob.MobKind;
import dev.digtothecenter.mob.ModMobs;
import dev.digtothecenter.net.Payloads;

/** Команды из интерфейса. Все проверки на сервере: клиенту не доверяем. */
public final class Actions {
	/** Последний выигрыш, которым можно рискнуть: сумма и сколько раз уже удваивали. */
	private static final Map<UUID, long[]> STAKES = new HashMap<>();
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
			case "gamble" -> gamble(player);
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
			case "gear" -> {
				if (arg >= 0 && arg < Gear.values().length) {
					apply(player, Forge.buyGear(data, balance, Gear.values()[arg]), "bought");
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
		if (bet < Wheel.MIN_BET) {
			notice(player, Component.translatable("shop.digtothecenter.small_bet", Wheel.MIN_BET));
			return;
		}
		LAST_SPIN.put(player.getUUID(), now);
		var server = player.level().getServer();
		int sector = player.getRandom().nextInt(Wheel.size());
		Wheel.Prize prize = Wheel.award(sector, bet);
		long win = bet * prize.multiplier;
		if (prize == Wheel.Prize.JACKPOT) {
			win = Wheel.JACKPOT_SEED + ModData.team(server).jackpot();
			ModData.setTeam(server, ModData.team(server).withJackpot(0));
		} else if (win == 0) {
			ModData.setTeam(server, ModData.team(server).withJackpot(ModData.team(server).jackpot() + bet / 10));
		}
		ModData.setBalance(player, balance - bet + win);
		int extra = special(player, prize, bet);
		// Рискнуть можно только чистым выигрышем монетами.
		if (prize.multiplier >= 2 || prize == Wheel.Prize.JACKPOT) {
			STAKES.put(player.getUUID(), new long[] {win, 0});
		} else {
			STAKES.remove(player.getUUID());
		}
		ServerPlayNetworking.send(player, new Payloads.WheelResult(sector, bet, win, prize.ordinal(), extra));
	}

	/** Призы не монетами. Возвращает число для надписи (сколько руды). */
	private static int special(ServerPlayer player, Wheel.Prize prize, long bet) {
		var data = ModData.get(player);
		switch (prize) {
			case ORE -> {
				// Руда нужной сейчас зоны: редкая, примерно на две ставки.
				Ore ore = Zone.byIndex(ModData.team(player.level().getServer()).opened()).rare();
				int count = (int) Math.clamp(bet * 2 / ore.value, 5, 60);
				ModData.set(player, data.stock(ore, count));
				return count;
			}
			case RUSH -> Rush.start(player.level().getServer());
			case RELIC -> ModData.set(player, data.addPick(new java.util.Random()));
			case AMBUSH -> {
				ServerLevel level = player.level();
				int zone = Math.min(5, ModData.team(level.getServer()).opened());
				if (level.getDifficulty() != Difficulty.PEACEFUL) {
					for (int i = 0; i < 3; i++) {
						ModMobs.spawn(level, i == 2 ? MobKind.MINER : MobKind.CRAWLER, -4.5 + i * 2, Shaft.SURFACE_Y + 1,
								10.5, zone, 1, "dttc_wild");
					}
				}
			}
			default -> {
			}
		}
		return 0;
	}

	/** Удвоить или потерять последний выигрыш. До трёх раз подряд. */
	private static void gamble(ServerPlayer player) {
		long[] stake = STAKES.get(player.getUUID());
		if (stake == null || !Travel.atWheel(player)) {
			return;
		}
		long balance = ModData.balance(player);
		if (balance < stake[0]) {
			STAKES.remove(player.getUUID());
			return;
		}
		boolean won = player.getRandom().nextFloat() < 0.48F;
		long amount = stake[0];
		ModData.setBalance(player, won ? balance + amount : balance - amount);
		if (won && ++stake[1] < 3) {
			stake[0] = amount * 2;
		} else {
			STAKES.remove(player.getUUID());
		}
		ServerPlayNetworking.send(player, new Payloads.GambleResult(won, won ? amount * 2 : 0,
				STAKES.containsKey(player.getUUID())));
	}

	private static void notice(ServerPlayer player, Component text) {
		ServerPlayNetworking.send(player, new Payloads.Notice(text));
	}
}
