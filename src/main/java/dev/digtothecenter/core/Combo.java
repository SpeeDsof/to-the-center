package dev.digtothecenter.core;

/** Комбо за непрерывное копание: чем длиннее серия, тем дороже порода. */
public record Combo(int hits, long lastTick) {
	public static final Combo NONE = new Combo(0, 0);
	public static final int WINDOW_TICKS = 80;

	public Combo hit(long now) {
		boolean alive = hits > 0 && now >= lastTick && now - lastTick <= WINDOW_TICKS;
		return new Combo(alive ? hits + 1 : 1, now);
	}

	/** max — потолок множителя: 2, а с реликвией 4. */
	public static double multiplier(int hits, double max) {
		return Math.min(max, 1 + Math.max(0, hits - 1) / 3 * 0.05);
	}
}
