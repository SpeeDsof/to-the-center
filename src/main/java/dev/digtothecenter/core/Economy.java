package dev.digtothecenter.core;

/** Правила покупок, продажи и колеса. Баланс передаётся снаружи: он может быть общим. */
public final class Economy {
	/** data — новые данные игрока, balance — новый баланс, ok — прошла ли операция. */
	public record Result(PlayerData data, long balance, boolean ok) {
	}

	private Economy() {
	}

	public static long sellPrice(PlayerData data, long rawValue) {
		return Math.round(rawValue * data.multiplier());
	}

	public static Result sell(PlayerData data, long balance) {
		if (data.bagCount() <= 0) {
			return new Result(data, balance, false);
		}
		long gain = sellPrice(data, data.bagValue());
		return new Result(data.emptyBag().addEarned(gain), balance + gain, true);
	}

	public static boolean unlocked(PlayerData data, Upgrade u) {
		return u.requires() == null || data.upgrade(u.requires()) >= u.requiredLevel();
	}

	public static Result buyUpgrade(PlayerData data, long balance, Upgrade u) {
		int current = data.upgrade(u);
		long price = u.price(current);
		if (current >= u.maxLevel() || !unlocked(data, u) || balance < price) {
			return new Result(data, balance, false);
		}
		return new Result(data.levelUp(u), balance - price, true);
	}

	public static Result buyNextTool(PlayerData data, long balance) {
		int next = data.tool() + 1;
		if (next >= ToolTier.values().length || balance < ToolTier.byIndex(next).price()) {
			return new Result(data, balance, false);
		}
		return new Result(data.withTool(next), balance - ToolTier.byIndex(next).price(), true);
	}

	/** Секторы колеса: 35 раз x0, 11 раз x2, 3 раза x5, 1 раз x10. В среднем возвращается 94% ставки. */
	private static final int[] WHEEL = {10, 0, 0, 2, 0, 0, 0, 2, 0, 0, 2, 0, 5, 0, 0, 0, 2, 0, 0, 0, 2, 0, 0, 0, 2, 0, 0, 2, 0, 5, 0, 0, 0, 2, 0, 0, 0, 2, 0, 0, 0, 5, 0, 0, 0, 2, 0, 0, 2, 0};

	public static int wheelSize() {
		return WHEEL.length;
	}

	public static int wheelMultiplier(int sector) {
		return WHEEL[sector];
	}
}
