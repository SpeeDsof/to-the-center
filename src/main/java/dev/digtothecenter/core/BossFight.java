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

	public BossFight(int players, int prestige) {
		maxHp = Math.round(3000 * (1 + 0.6 * (Math.max(1, players) - 1)) * (1 + 0.5 * prestige));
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

	/** Урон по Ядру одним ударом копалки (ability = false) или способностью. */
	public static long damageOf(ToolTier tier, PlayerData data, boolean ability) {
		double base = !ability ? 8 + 3 * tier.ordinal() : switch (tier) {
			case STICKY_BOMB -> 60;
			case PLASMA_CUTTER -> 110;
			case BLACK_HOLE -> 220;
			case ORBITAL_DRILL -> 500;
			default -> 0;
		};
		double k = (1 + 0.1 * data.upgrade(Upgrade.POWER)) * (data.has(Skill.CORE_BREAKER) ? 1.6 : 1);
		return Math.round(base * k);
	}
}
