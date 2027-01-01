package dev.digtothecenter.core;

/** Покупки и продажа. Баланс передаётся снаружи: он может быть общим. */
public final class Forge {
	/** data — новые данные игрока, balance — новый баланс, ok — прошла ли операция. */
	public record Result(PlayerData data, long balance, boolean ok) {
	}

	private Forge() {
	}

	public static boolean affordable(PlayerData data, long balance, Cost cost) {
		return cost != null && balance >= cost.coins() && (cost.ore() == null || data.total(cost.ore()) >= cost.count());
	}

	private static Result pay(PlayerData data, long balance, Cost cost) {
		if (!affordable(data, balance, cost)) {
			return new Result(data, balance, false);
		}
		PlayerData paid = cost.ore() == null ? data : data.spend(cost.ore(), cost.count());
		return new Result(paid, balance - cost.coins(), true);
	}

	public static Cost toolCost(PlayerData data) {
		return data.tool() + 1 < Tool.values().length ? Tool.values()[data.tool() + 1].cost : null;
	}

	public static Result buyTool(PlayerData data, long balance) {
		Result r = pay(data, balance, toolCost(data));
		return r.ok() ? new Result(r.data().withTool(data.tool() + 1), r.balance(), true) : r;
	}

	public static Result buyGear(PlayerData data, long balance, Gear gear) {
		Result r = pay(data, balance, gear.cost(data.gear(gear)));
		return r.ok() ? new Result(r.data().levelUp(gear), r.balance(), true) : r;
	}

	public static Result buyAbility(PlayerData data, long balance, Ability ability) {
		Result r = pay(data, balance, ability.cost(data.ability(ability)));
		return r.ok() ? new Result(r.data().levelUp(ability), r.balance(), true) : r;
	}

	public static long price(PlayerData data, Ore ore, int count) {
		return Math.round((double) ore.value * count * data.sellFactor());
	}

	/** Сколько этой руды можно продать: запас для печати не трогается. */
	public static int sellable(PlayerData data, Ore ore, int opened) {
		return Math.max(0, data.total(ore) - Offering.reserve(ore, opened));
	}

	/** Сколько дадут за всю лишнюю руду. */
	public static long stockValue(PlayerData data, int opened) {
		long sum = 0;
		for (Ore ore : Ore.values()) {
			sum += price(data, ore, sellable(data, ore, opened));
		}
		return sum;
	}

	public static Result sell(PlayerData data, long balance, Ore ore, int opened) {
		int count = sellable(data, ore, opened);
		if (count <= 0) {
			return new Result(data, balance, false);
		}
		long gain = price(data, ore, count);
		return new Result(data.spend(ore, count).addEarned(gain), balance + gain, true);
	}

	public static Result sellAll(PlayerData data, long balance, int opened) {
		Result result = new Result(data, balance, false);
		for (Ore ore : Ore.values()) {
			Result r = sell(result.data(), result.balance(), ore, opened);
			if (r.ok()) {
				result = r;
			}
		}
		return result;
	}
}
