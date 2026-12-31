package dev.digtothecenter.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Реликвии: после каждой печати и из реликвариев — выбор одной из трёх. */
public enum Relic {
	DRILL_HEART, SATCHEL, MERCHANT, DOUBLE_ORE, VEIN_MINER, BOMBER, HASTE, BIG_BOOM, COURIER,
	SALAMANDER, VITALITY, WARRIOR, SPRINTER, MIDAS, REGEN, SLAYER, TREASURE, FRENZY;

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public long bit() {
		return 1L << ordinal();
	}

	/** До трёх разных реликвий, которых у игрока ещё нет. */
	public static List<Integer> offer(long owned, Random random) {
		List<Integer> pool = new ArrayList<>();
		for (Relic r : values()) {
			if ((owned & r.bit()) == 0) {
				pool.add(r.ordinal());
			}
		}
		List<Integer> result = new ArrayList<>();
		while (result.size() < 3 && !pool.isEmpty()) {
			result.add(pool.remove(random.nextInt(pool.size())));
		}
		return result;
	}
}
