package dev.digtothecenter.core;

/**
 * Колесо фортуны: 40 секторов с разными призами. Монетные сектора в среднем возвращают меньше ставки,
 * зато есть джекпот (копится из проигранных ставок), руда, лихорадка, реликвия и засада.
 */
public final class Wheel {
	public enum Prize {
		LOSE(0), X2(2), X3(3), X5(5), X10(10), AGAIN(1), ORE(0), RUSH(0), RELIC(0), AMBUSH(0), JACKPOT(0);

		/** Сколько ставок возвращается монетами. */
		public final int multiplier;

		Prize(int multiplier) {
			this.multiplier = multiplier;
		}
	}

	/** Со ставки меньше этой реликвия и джекпот не выпадают: вместо них x3. */
	public static final long BIG_BET = 1_000;
	public static final long MIN_BET = 50;
	/** С этого начинается банк джекпота. */
	public static final long JACKPOT_SEED = 2_000;

	private static final Prize L = Prize.LOSE;
	private static final Prize[] SECTORS = {
			Prize.X10, L, Prize.X2, L, Prize.ORE, L, Prize.X3, L, Prize.X2, L,
			Prize.RUSH, L, Prize.X2, L, Prize.AMBUSH, L, Prize.X5, L, Prize.X2, L,
			Prize.JACKPOT, L, Prize.X2, L, Prize.ORE, L, Prize.AGAIN, L, Prize.X3, L,
			Prize.RELIC, L, Prize.X2, L, L, Prize.X2, L, L, L, L};

	private Wheel() {
	}

	public static int size() {
		return SECTORS.length;
	}

	public static Prize prize(int sector) {
		return SECTORS[sector];
	}

	/** Что реально достаётся: крупные призы не выигрываются копеечной ставкой. */
	public static Prize award(int sector, long bet) {
		Prize p = SECTORS[sector];
		return bet < BIG_BET && (p == Prize.RELIC || p == Prize.JACKPOT) ? Prize.X3 : p;
	}
}
