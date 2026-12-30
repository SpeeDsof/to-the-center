package dev.digtothecenter.core;

/** Комбо за непрерывное копание: чем длиннее серия, тем дороже добыча, максимум x2. */
public record Combo(int hits, long lastTick) {
	public static final Combo NONE = new Combo(0, 0);
	public static final int WINDOW_TICKS = 100;

	public Combo hit(long now, int window) {
		boolean alive = hits > 0 && now >= lastTick && now - lastTick <= window;
		return new Combo(alive ? hits + 1 : 1, now);
	}

	public Combo hit(long now) {
		return hit(now, WINDOW_TICKS);
	}

	public static double multiplier(int hits) {
		return 1 + Math.min(20, Math.max(0, hits - 1) / 3) * 0.05;
	}
}
