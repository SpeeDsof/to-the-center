package dev.digtothecenter.core;

/** Колесо фортуны: 35 раз x0, 11 раз x2, 3 раза x5, 1 раз x10. В среднем возвращается 94% ставки. */
public final class Wheel {
	private static final int[] WHEEL = {10, 0, 0, 2, 0, 0, 0, 2, 0, 0, 2, 0, 5, 0, 0, 0, 2, 0, 0, 0, 2, 0, 0, 0, 2, 0, 0, 2, 0, 5, 0, 0, 0, 2, 0, 0, 0, 2, 0, 0, 0, 5, 0, 0, 0, 2, 0, 0, 2, 0};

	private Wheel() {
	}

	public static int size() {
		return WHEEL.length;
	}

	public static int multiplier(int sector) {
		return WHEEL[sector];
	}
}
