package dev.digtothecenter.core;

/** Правила боя с Ядром: щит держат пилоны, на 2/3 и 1/3 здоровья он поднимается снова. */
public final class BossFight {
	public enum Result {
		BLOCKED, HIT, SHIELD_UP, DEAD
	}

	private final long maxHp;
	private long hp;
	private int phase = 1;
	private boolean shield = true;

	public BossFight(int players) {
		maxHp = Math.round(9000 * (1 + 0.6 * (Math.max(1, players) - 1)));
		hp = maxHp;
	}

	public long hp() {
		return hp;
	}

	public long maxHp() {
		return maxHp;
	}

	public int phase() {
		return phase;
	}

	public boolean shield() {
		return shield;
	}

	public void breakShield() {
		shield = false;
	}

	public Result damage(long amount) {
		if (shield || hp <= 0) {
			return Result.BLOCKED;
		}
		long floor = phase == 1 ? maxHp * 2 / 3 : phase == 2 ? maxHp / 3 : 0;
		hp = Math.max(floor, hp - Math.max(1, amount));
		if (hp == 0) {
			return Result.DEAD;
		}
		if (hp == floor) {
			phase++;
			shield = true;
			return Result.SHIELD_UP;
		}
		return Result.HIT;
	}

	/** Урон ударом инструмента (ability == null) или способностью. */
	public static long damageOf(PlayerData data, Ability ability) {
		double base = ability == null ? 12 + 7 * data.tool()
				: switch (ability) {
					case DYNAMITE -> 80;
					case LASER -> 160;
					case BLACK_HOLE -> 260;
				} * data.ability(ability);
		double k = (1 + 0.08 * data.gear(Gear.POWER)) * (data.has(Relic.SLAYER) ? 1.5 : 1);
		return Math.round(base * k);
	}
}
